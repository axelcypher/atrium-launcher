package de.axelcypher.atrium.icons

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.util.Log
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.AreaIcon
import de.axelcypher.atrium.core.GlyphFit
import de.axelcypher.atrium.core.IconChoice
import de.axelcypher.atrium.core.IconPackSymbol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

/**
 * Was die Oberfläche zum Zeichnen der Symbole braucht. Ein neuer Wert (anderer Tag, App-Liste neu geladen)
 * lädt die sichtbaren Symbole neu; bis dahin bleiben die alten stehen.
 *
 * @property day Tag im Monat für Kalendersymbole
 * @property generation Ladestand von [AppIcons]; steigt bei jedem Leeren des Zwischenspeichers
 */
// Immutable: Ändert sich etwas, kommt ein neuer Wert (Tag, Ladestand); so kann Compose unveränderte Zeilen überspringen.
@Immutable
data class IconSource(private val icons: AppIcons, val day: Int, val generation: Int) {
    /** Fertiges Symbol aus dem Zwischenspeicher, ohne zu laden; darf im Hauptthread laufen. */
    fun cached(app: InstalledApp, sizePx: Int): Bitmap? = icons.cached(app, sizePx, day)

    /** Symbol von [app] mit [sizePx] Pixeln Kantenlänge; `null`, wenn sich keins zeichnen lässt. */
    suspend fun load(app: InstalledApp, sizePx: Int): Bitmap? = icons.load(app, sizePx, day)

    /** Fertige Zeichnung [icon] aus dem Zwischenspeicher, ohne zu laden (Symbol eines Bereichs, Symbol-Auswahl). */
    fun cachedDrawable(icon: AreaIcon.Pack, sizePx: Int): Bitmap? = icons.cachedDrawable(icon, sizePx)

    /** Zeichnung [icon] aus dem Icon-Pack; `null`, wenn das Pack nicht geladen ist oder sie fehlt (dann das Kürzel). */
    suspend fun loadDrawable(icon: AreaIcon.Pack, sizePx: Int): Bitmap? = icons.loadDrawable(icon, sizePx)

    /** Fertiges Lucide-Symbol [icon] aus dem Zwischenspeicher, ohne zu laden (Schritt 22). */
    fun cachedLucide(icon: AreaIcon.Lucide, sizePx: Int): Bitmap? = icons.cachedLucide(icon, sizePx)

    /** Lucide-Symbol [icon]; `null`, wenn diese Fassung von Lucide den Namen nicht kennt (dann das Kürzel). */
    suspend fun loadLucide(icon: AreaIcon.Lucide, sizePx: Int): Bitmap? = icons.loadLucide(icon, sizePx)
}

/**
 * Zeichnungen des geladenen Icon-Packs für die Symbol-Auswahl der Bereiche.
 *
 * @property pack Paket des Packs; `null` ohne Pack (dann bietet die Auswahl Lucide- und App-Symbole, Lucide vorn)
 * @property index Namen der Zeichnungen ([IconPack.drawableNames]) mit ihren Vergleichsformen; `null`, solange sie noch
 *   gelesen werden
 */
data class PackDrawables(val pack: String?, val index: IconChoice.Index?)

/**
 * Lädt App-Symbole und Zeichnungen des Icon-Packs (Symbole der Bereiche, Schritt 14) als Bitmap (docs/architecture.md,
 * Abschnitt „Symbole“). App-Symbole in dieser Reihenfolge:
 * 1. das eigene Symbol der App (Schritt 20, [InstalledApp.customIcon]), sonst das Symbol aus dem Icon-Pack, falls dessen
 *    Filter eins nennt und das Drawable existiert;
 * 2. sonst die einfarbige Ebene des App-Symbols in Weiß;
 * 3. sonst eine weiße Silhouette: bei adaptiven Symbolen die des Vordergrunds, sonst die des ganzen Symbols.
 * Jeder Fehler (Pack entfernt, Ressource kaputt) führt zur nächsten Stufe; `null` erst, wenn alle scheitern.
 *
 * Gezeichnet wird im Hintergrund in [scope], nie im Hauptthread. Gleichzeitige Anfragen desselben Symbols teilen
 * sich einen Ladevorgang; wartet niemand mehr darauf (Zeile weggescrollt), wird er abgebrochen, solange er
 * noch nicht läuft. Fertige Symbole liegen in einem [LruCache], bis [reload] ihn leert; Zeichnungen des Packs in einem
 * eigenen, kleineren, damit das Durchblättern der Symbol-Auswahl die App-Symbole nicht verdrängt.
 */
class AppIcons(context: Context, private val scope: CoroutineScope) {
    private val context: Context = context.applicationContext
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val packs = IconPacks(context)

    /** Bei jedem Zeichnen neu gelesen: Eine geänderte Anzeigegröße gilt ab dem nächsten Symbol. */
    private val density: Int get() = context.resources.displayMetrics.densityDpi

    /** Schützt [pack], [generation], [running] und den Zugriff auf [cache] und [drawableCache] samt Schlüssel. */
    private val lock = Any()
    private var pack: IconPack? = null
    private var generation = 0
    private val running = HashMap<Any, Running>()
    private val cache = bitmapCache(CACHE_BYTES)
    private val drawableCache = bitmapCache(DRAWABLE_CACHE_BYTES)

    /**
     * Ein Ladevorgang, wie viele Zeilen auf ihn warten und ob er schon zeichnet (alles nur unter [lock] ändern).
     * Ein Vorgang, der schon zeichnet, bleibt stehen, auch wenn niemand mehr wartet: Abbrechen hielte das
     * Zeichnen nicht an, und kommt die Zeile zurück, wartet sie auf ihn statt einen zweiten zu starten.
     */
    private class Running {
        lateinit var task: Deferred<Bitmap?>
        var waiters = 0
        var started = false
    }

    /**
     * Schlüssel im Zwischenspeicher; [day] nur bei Kalendersymbolen, sonst 0. [custom] ist der Verweis des eigenen Symbols:
     * Ändert er sich, lädt die App ihr Symbol neu.
     */
    private data class IconKey(val app: AppKey, val sizePx: Int, val day: Int, val custom: AreaIcon?)

    /** Schlüssel einer Zeichnung des Packs im eigenen Zwischenspeicher. */
    private data class DrawableKey(val pack: String, val drawable: String, val sizePx: Int)

    /** Schlüssel eines Lucide-Symbols (Schritt 22), im selben Zwischenspeicher wie die Zeichnungen des Packs. */
    private data class LucideKey(val name: String, val sizePx: Int)

    /**
     * Liest das Icon-Pack [packageName] neu und leert den Zwischenspeicher; nur im Hintergrund aufrufen.
     * Ladevorgänge, die vorher begonnen haben, landen nicht mehr im Zwischenspeicher. Rückgabe: neuer Ladestand.
     */
    fun reload(packageName: String): Int {
        // Ein kaputtes oder gerade aktualisiertes Pack darf das Neuladen der App-Liste nie aufhalten: dann
        // vorerst ohne Pack (alles weiß); das Update des Packs meldet sich als App-Änderung und lädt erneut.
        val next = try {
            packs.load(packageName)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Icon-Pack nicht lesbar", e)
            null
        }
        synchronized(lock) {
            pack = next
            generation++
            // Was noch nicht zeichnet, fällt weg; die Zeilen laden mit dem neuen Ladestand ohnehin neu.
            running.values.forEach { if (!it.started) it.task.cancel() }
            running.clear()
            cache.evictAll()
            drawableCache.evictAll()
            return generation
        }
    }

    /** Paket des geladenen Icon-Packs; `null` ohne Pack. */
    fun packName(): String? = synchronized(lock) { pack?.packageName }

    /**
     * Zeichnungen des geladenen Packs zur Auswahl ([IconPack.drawableNames]) samt ihren Vergleichsformen für die Suche;
     * nur im Hintergrund aufrufen (blockiert). Wird der Aufrufer abgebrochen (Auswahl geschlossen), hört das Lesen auf und
     * die Funktion wirft [CancellationException]. Jeder andere Fehler aus der fremden Datei, auch ein `Error` wie
     * `OutOfMemoryError`, ergibt eine leere Liste statt eines Absturzes.
     */
    suspend fun drawables(): PackDrawables {
        val current = synchronized(lock) { pack } ?: return PackDrawables(null, IconChoice.Index.EMPTY)
        val context = currentCoroutineContext()
        val names = try {
            current.drawableNames { context.isActive }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "Zeichnungen des Icon-Packs nicht lesbar", e)
            emptyList()
        }
        context.ensureActive()
        return PackDrawables(current.packageName, IconChoice.Index(names))
    }

    /** Siehe [IconSource.cached]. */
    fun cached(app: InstalledApp, sizePx: Int, day: Int): Bitmap? = synchronized(lock) { cache.get(keyOf(app, sizePx, day)) }

    /** Siehe [IconSource.cachedDrawable]. */
    fun cachedDrawable(icon: AreaIcon.Pack, sizePx: Int): Bitmap? =
        synchronized(lock) { drawableCache.get(DrawableKey(icon.pack, icon.drawable, sizePx)) }

    /** Siehe [IconSource.cachedLucide]. */
    fun cachedLucide(icon: AreaIcon.Lucide, sizePx: Int): Bitmap? =
        synchronized(lock) { drawableCache.get(LucideKey(icon.name, sizePx)) }

    /** Siehe [IconSource.load]. */
    suspend fun load(app: InstalledApp, sizePx: Int, day: Int): Bitmap? = loadShared(cache, app.component.packageName) {
        val key = keyOf(app, sizePx, day)
        key to { pack: IconPack? -> render(app, pack, sizePx, key.day) }
    }

    /**
     * Siehe [IconSource.loadDrawable]. Gezeichnet wird nur aus dem geladenen Pack; ein Verweis auf ein anderes (oder ohne
     * Pack) ergibt `null`.
     */
    suspend fun loadDrawable(icon: AreaIcon.Pack, sizePx: Int): Bitmap? = loadShared(drawableCache, icon.drawable) {
        DrawableKey(icon.pack, icon.drawable, sizePx) to { pack: IconPack? ->
            pack?.takeIf { it.packageName == icon.pack }?.let { drawableIcon(it, icon.drawable, sizePx) }
        }
    }

    /** Siehe [IconSource.loadLucide]. Zeichnet unabhängig vom Pack (Lucide gehört zu Atrium). */
    suspend fun loadLucide(icon: AreaIcon.Lucide, sizePx: Int): Bitmap? = loadShared(drawableCache, icon.name) {
        LucideKey(icon.name, sizePx) to { _: IconPack? -> LucideIcons.render(context, icon.name, sizePx) }
    }

    /**
     * Gemeinsamer Ladevorgang für App-Symbole und Zeichnungen. [prepare] läuft unter [lock] und nennt den Schlüssel in
     * [target] und das Zeichnen mit dem dann geladenen Pack; [label] steht nur im Log, wenn das Zeichnen scheitert.
     */
    private suspend fun loadShared(
        target: LruCache<Any, Bitmap>,
        label: String,
        prepare: () -> Pair<Any, (IconPack?) -> Bitmap?>,
    ): Bitmap? {
        val key: Any
        val entry: Running
        synchronized(lock) {
            val (k, render) = prepare()
            key = k
            target.get(key)?.let { return it }
            entry = running.getOrPut(key) { start(key, target, label, pack, generation, render) }
            entry.waiters++
        }
        try {
            return entry.task.await()
        } catch (e: CancellationException) {
            // Zeile weggescrollt: Wartet niemand mehr und zeichnet der Vorgang noch nicht (schnelles Scrollen,
            // Warteschlange voll), läuft er gar nicht erst; die sichtbaren Zeilen kommen schneller dran.
            synchronized(lock) {
                entry.waiters--
                if (entry.waiters == 0 && !entry.started && running[key] === entry) {
                    running.remove(key)
                    entry.task.cancel()
                }
            }
            throw e
        }
    }

    /**
     * Nur unter [lock]: Ob ein Symbol vom Tag abhängt, sagt der Filter des aktuellen Packs, für die App selbst und für die
     * App ihres eigenen Symbols (beide können gezeichnet werden).
     */
    private fun keyOf(app: InstalledApp, sizePx: Int, day: Int): IconKey {
        val custom = app.customIcon
        val calendar = listOfNotNull(app, (custom as? AreaIconTarget.App)?.app).any {
            pack?.filter?.find(it.component.packageName, it.component.className) is IconPackSymbol.Calendar
        }
        return IconKey(app.entry.key, sizePx, if (calendar) day else 0, custom?.reference)
    }

    /**
     * Nur unter [lock]. Der Ladevorgang gehört [scope], nicht dem Aufrufer; abgebrochen wird er nur über [load]
     * oder [reload], und nur solange er noch nicht zeichnet. Das Ergebnis landet in [target].
     */
    private fun start(
        key: Any,
        target: LruCache<Any, Bitmap>,
        label: String,
        pack: IconPack?,
        startedIn: Int,
        render: (IconPack?) -> Bitmap?,
    ): Running {
        val entry = Running()
        // Der Block wartet zuerst auf [lock], den der Aufrufer hält; task ist also gesetzt, bevor er sie braucht.
        entry.task = scope.async(RENDER) {
            synchronized(lock) {
                ensureActive() // knapp vorher abgebrochen: nicht mehr zeichnen
                entry.started = true
            }
            var bitmap: Bitmap? = null
            try {
                bitmap = try {
                    render(pack)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    // Fremde Ressourcen (riesiges Drawable, kaputte Datei, z. B. OutOfMemoryError oder
                    // StackOverflowError): diese eine App ohne Symbol, kein Absturz in der wartenden Zeile.
                    Log.w(TAG, "Symbol nicht zeichenbar: $label", e)
                    null
                }
                bitmap
            } finally {
                synchronized(lock) {
                    // Nach reload gehört der Schlüssel schon einem neuen Ladevorgang; dann nichts anfassen.
                    if (generation == startedIn) {
                        if (running[key] === entry) running.remove(key)
                        bitmap?.let { target.put(key, it) }
                    }
                }
            }
        }
        return entry
    }

    /**
     * Zuerst das eigene Symbol (Schritt 20): eine Zeichnung aus dem geladenen Pack, ein Lucide-Symbol (Schritt 22) oder das
     * normale Symbol einer anderen App; fehlt es oder lässt es sich nicht zeichnen, das normale Symbol der App ([renderOwn]).
     */
    private fun render(app: InstalledApp, pack: IconPack?, sizePx: Int, day: Int): Bitmap? {
        when (val custom = app.customIcon) {
            is AreaIconTarget.Drawable -> pack?.takeIf { it.packageName == custom.icon.pack }
                ?.let { attempt(app) { drawableIcon(it, custom.icon.drawable, sizePx) } }
            is AreaIconTarget.App -> renderOwn(custom.app, pack, sizePx, day)
            is AreaIconTarget.Lucide -> attempt(app) { LucideIcons.render(context, custom.icon.name, sizePx) }
            null -> null
        }?.let { return it }
        return renderOwn(app, pack, sizePx, day)
    }

    /** Das normale Symbol von [app] in den Stufen 1–3, ohne ihr eigenes. */
    private fun renderOwn(app: InstalledApp, pack: IconPack?, sizePx: Int, day: Int): Bitmap? {
        if (pack != null) attempt(app) { packIcon(app, pack, sizePx, day) }?.let { return it }
        val icon = attempt(app) { appIcon(app) } ?: return null
        return whiteStages(icon, sizePx) { stage -> attempt(app, stage) }
    }

    /**
     * Stufen 2 und 3 für ein fremdes Symbol, z. B. das einer Verknüpfung im Popup (Schritt 16): einfarbige Ebene weiß,
     * sonst die weiße Silhouette des Vordergrunds bzw. des ganzen Symbols, [sizePx] groß. `null`, wenn nichts zu sehen
     * ist; jeder Fehler, auch ein `Error` wie `OutOfMemoryError`, ergibt `null` statt eines Absturzes. Nur im Hintergrund
     * aufrufen; nichts landet im Zwischenspeicher.
     */
    fun whiteIcon(icon: Drawable, sizePx: Int): Bitmap? = try {
        whiteStages(icon.mutate(), sizePx) { stage ->
            try {
                stage()
            } catch (e: Exception) {
                // Nur die Art des Fehlers: Ein Symbol einer Verknüpfung kann zu persönlichen Daten gehören.
                Log.w(TAG, "Symbol einer Verknüpfung: Stufe übersprungen (${e.javaClass.name})")
                null
            }
        }
    } catch (e: Throwable) {
        Log.w(TAG, "Symbol einer Verknüpfung nicht zeichenbar: ${e.javaClass.name}")
        null
    }

    /**
     * Stufen 2 und 3 für [icon]: bei adaptiven Symbolen die einfarbige Ebene, dann der Vordergrund, sonst das ganze
     * Symbol, jeweils weiß. [attempt] führt eine Stufe aus; `null` heißt, weiter mit der nächsten.
     */
    private fun whiteStages(icon: Drawable, sizePx: Int, attempt: (() -> Bitmap?) -> Bitmap?): Bitmap? {
        if (icon is AdaptiveIconDrawable) {
            icon.monochrome?.let { layer -> attempt { whiteLayer(icon, layer, sizePx) } }?.let { return it }
            icon.foreground?.let { layer -> attempt { whiteLayer(icon, layer, sizePx) } }?.let { return it }
        }
        return attempt {
            whiteGlyph(sizePx) { canvas, size ->
                icon.fitInto(size)
                icon.draw(canvas)
            }
        }
    }

    /** Stufe 1: Symbol aus dem Pack, unverändert; `null`, wenn das Pack keins vorsieht oder es leer ist. */
    private fun packIcon(app: InstalledApp, pack: IconPack, sizePx: Int, day: Int): Bitmap? {
        val symbol = pack.filter.find(app.component.packageName, app.component.className) ?: return null
        return drawableIcon(pack, symbol.drawableName(day), sizePx)
    }

    /** Zeichnung [name] aus dem Pack, unverändert, mittig und unverzerrt; `null`, wenn sie fehlt oder leer ist. */
    private fun drawableIcon(pack: IconPack, name: String, sizePx: Int): Bitmap? {
        // mutate: Dasselbe Drawable kann gleichzeitig für zwei Apps gezeichnet werden; nichts teilen.
        val drawable = pack.drawable(name, density)?.mutate() ?: return null
        val bitmap = paint(sizePx) { canvas, size ->
            drawable.fitInto(size)
            drawable.draw(canvas)
        }
        return bitmap.takeIf { contentOf(it) != null }
    }

    /**
     * Symbol der Activity in ihrem Profil (auch Arbeitsprofil), ohne Profil-Abzeichen. Eigener Zustand
     * (`mutate`), weil Haupt- und Arbeitsprofil dieselbe App gleichzeitig zeichnen können.
     */
    private fun appIcon(app: InstalledApp): Drawable? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component)
        return launcherApps.resolveActivity(intent, app.user)?.getIcon(density)?.mutate()
    }

    /**
     * Stufen 2 und 3 bei adaptiven Symbolen: [layer] (einfarbige Ebene oder Vordergrund) weiß. Ebenen sind
     * 108 dp groß, sichtbar sind die mittleren 72 dp: Die Ebene ragt deshalb je ein Viertel über das Feld
     * hinaus und wird auf die Maske beschnitten, so wie das System sie zeigt. Erst danach wird ausgemessen.
     */
    private fun whiteLayer(icon: AdaptiveIconDrawable, layer: Drawable, sizePx: Int): Bitmap? =
        whiteGlyph(sizePx) { canvas, size ->
            icon.setBounds(0, 0, size, size)
            val outset = size / 4
            layer.setBounds(-outset, -outset, size + outset, size + outset)
            canvas.withClip(icon.iconMask) { layer.draw(this) }
        }

    /**
     * Zeichnet mit [draw] auf ein Feld der Kantenlänge [sizePx], misst den sichtbaren Inhalt aus und zeichnet
     * ihn mittig neu, sodass er [GLYPH_FILL] des Felds füllt ([GlyphFit]); dann alles weiß, Alpha bleibt.
     * `null`, wenn nichts zu sehen ist.
     */
    private fun whiteGlyph(sizePx: Int, draw: (Canvas, Int) -> Unit): Bitmap? {
        val bitmap = paint(sizePx, draw)
        val content = contentOf(bitmap) ?: return null
        val place = GlyphFit.place(content, sizePx, GLYPH_FILL)
        bitmap.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(bitmap)
        canvas.withTranslation(place.left, place.top) { draw(this, place.size) }
        canvas.drawColor(Color.WHITE, PorterDuff.Mode.SRC_IN)
        return bitmap
    }

    private fun paint(sizePx: Int, draw: (Canvas, Int) -> Unit): Bitmap {
        val bitmap = createBitmap(sizePx, sizePx)
        draw(Canvas(bitmap), sizePx)
        return bitmap
    }

    private fun contentOf(bitmap: Bitmap): GlyphFit.Bounds? {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return GlyphFit.contentBounds(pixels, bitmap.width)
    }

    /** Fremder Code (Packs, App-Ressourcen): Jede Ausnahme bedeutet nur „diese Stufe geht nicht“. */
    private inline fun <T> attempt(app: InstalledApp, block: () -> T?): T? = try {
        block()
    } catch (e: Exception) {
        Log.w(TAG, "Symbol von ${app.component.packageName}: Stufe übersprungen", e)
        null
    }

    private companion object {
        const val TAG = "Atrium"

        /** Anteil des Felds, den weiße Symbole füllen (docs/design.md). */
        const val GLYPH_FILL = 0.8f

        /**
         * Höchstens ein Achtel des Heaps für Symbole. Geladen wird in 48 dp (`ICON_BITMAP_SIZE` in `ui/AppMenu.kt`): Bei
         * 256 MB Heap und 420 dpi (126 px, 62 KB je Symbol) sind das rund 520, bei 640 dpi (192 px, 144 KB) rund 220.
         */
        val CACHE_BYTES = (Runtime.getRuntime().maxMemory() / 8).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

        /** Zeichnungen des Packs (Symbol-Auswahl, Symbole der Bereiche): ein Sechzehntel des Heaps, rund 260 bei 420 dpi. */
        val DRAWABLE_CACHE_BYTES = (Runtime.getRuntime().maxMemory() / 16).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

        fun bitmapCache(bytes: Int) = object : LruCache<Any, Bitmap>(bytes) {
            override fun sizeOf(key: Any, value: Bitmap) = value.allocationByteCount
        }

        /** Zwei Threads: genug für flüssiges Scrollen, Suche und Oberfläche behalten Luft. */
        val RENDER = Dispatchers.Default.limitedParallelism(2)
    }
}

/** Legt das Drawable mittig und unverzerrt in das Feld [size] × [size]. */
private fun Drawable.fitInto(size: Int) {
    val w = intrinsicWidth
    val h = intrinsicHeight
    when {
        w <= 0 || h <= 0 || w == h -> setBounds(0, 0, size, size)
        w > h -> {
            val height = (size * h.toFloat() / w).roundToInt()
            val top = (size - height) / 2
            setBounds(0, top, size, top + height)
        }
        else -> {
            val width = (size * w.toFloat() / h).roundToInt()
            val left = (size - width) / 2
            setBounds(left, 0, left + width, size)
        }
    }
}
