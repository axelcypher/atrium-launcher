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
import de.axelcypher.atrium.core.GlyphFit
import de.axelcypher.atrium.core.IconPackSymbol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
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
}

/**
 * Lädt App-Symbole als Bitmap (docs/architecture.md, Abschnitt „Symbole“), in dieser Reihenfolge:
 * 1. das Symbol aus dem Icon-Pack, falls dessen Filter eins nennt und das Drawable existiert;
 * 2. sonst die einfarbige Ebene des App-Symbols in Weiß;
 * 3. sonst eine weiße Silhouette: bei adaptiven Symbolen die des Vordergrunds, sonst die des ganzen Symbols.
 * Jeder Fehler (Pack entfernt, Ressource kaputt) führt zur nächsten Stufe; `null` erst, wenn alle scheitern.
 *
 * Gezeichnet wird im Hintergrund in [scope], nie im Hauptthread. Gleichzeitige Anfragen derselben App teilen
 * sich einen Ladevorgang; wartet niemand mehr darauf (Zeile weggescrollt), wird er abgebrochen, solange er
 * noch nicht läuft. Fertige Symbole liegen in einem [LruCache], bis [reload] ihn leert.
 */
class AppIcons(context: Context, private val scope: CoroutineScope) {
    private val context: Context = context.applicationContext
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val packs = IconPacks(context)

    /** Bei jedem Zeichnen neu gelesen: Eine geänderte Anzeigegröße gilt ab dem nächsten Symbol. */
    private val density: Int get() = context.resources.displayMetrics.densityDpi

    /** Schützt [pack], [generation], [running] und den Zugriff auf [cache] samt Schlüssel. */
    private val lock = Any()
    private var pack: IconPack? = null
    private var generation = 0
    private val running = HashMap<IconKey, Running>()
    private val cache = object : LruCache<IconKey, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: IconKey, value: Bitmap) = value.allocationByteCount
    }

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

    /** Schlüssel im Zwischenspeicher; [day] nur bei Kalendersymbolen, sonst 0. */
    private data class IconKey(val app: AppKey, val sizePx: Int, val day: Int)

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
            return generation
        }
    }

    /** Siehe [IconSource.cached]. */
    fun cached(app: InstalledApp, sizePx: Int, day: Int): Bitmap? = synchronized(lock) { cache.get(keyOf(app, sizePx, day)) }

    /** Siehe [IconSource.load]. */
    suspend fun load(app: InstalledApp, sizePx: Int, day: Int): Bitmap? {
        val key: IconKey
        val entry: Running
        synchronized(lock) {
            key = keyOf(app, sizePx, day)
            cache.get(key)?.let { return it }
            entry = running.getOrPut(key) { start(key, app, pack, generation) }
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

    /** Nur unter [lock]: Ob ein Symbol vom Tag abhängt, sagt der Filter des aktuellen Packs. */
    private fun keyOf(app: InstalledApp, sizePx: Int, day: Int): IconKey {
        val symbol = pack?.filter?.find(app.component.packageName, app.component.className)
        return IconKey(app.entry.key, sizePx, if (symbol is IconPackSymbol.Calendar) day else 0)
    }

    /**
     * Nur unter [lock]. Der Ladevorgang gehört [scope], nicht dem Aufrufer; abgebrochen wird er nur über [load]
     * oder [reload], und nur solange er noch nicht zeichnet.
     */
    private fun start(key: IconKey, app: InstalledApp, pack: IconPack?, startedIn: Int): Running {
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
                    render(app, pack, key.sizePx, key.day)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    // Fremde Ressourcen (riesiges Drawable, kaputte Datei, z. B. OutOfMemoryError oder
                    // StackOverflowError): diese eine App ohne Symbol, kein Absturz in der wartenden Zeile.
                    Log.w(TAG, "Symbol nicht zeichenbar: ${app.component.packageName}", e)
                    null
                }
                bitmap
            } finally {
                synchronized(lock) {
                    // Nach reload gehört der Schlüssel schon einem neuen Ladevorgang; dann nichts anfassen.
                    if (generation == startedIn) {
                        if (running[key] === entry) running.remove(key)
                        bitmap?.let { cache.put(key, it) }
                    }
                }
            }
        }
        return entry
    }

    private fun render(app: InstalledApp, pack: IconPack?, sizePx: Int, day: Int): Bitmap? {
        if (pack != null) attempt(app) { packIcon(app, pack, sizePx, day) }?.let { return it }
        val icon = attempt(app) { appIcon(app) } ?: return null
        if (icon is AdaptiveIconDrawable) {
            icon.monochrome?.let { layer -> attempt(app) { whiteLayer(icon, layer, sizePx) } }?.let { return it }
            icon.foreground?.let { layer -> attempt(app) { whiteLayer(icon, layer, sizePx) } }?.let { return it }
        }
        return attempt(app) {
            whiteGlyph(sizePx) { canvas, size ->
                icon.fitInto(size)
                icon.draw(canvas)
            }
        }
    }

    /** Stufe 1: Symbol aus dem Pack, unverändert; `null`, wenn das Pack keins vorsieht oder es leer ist. */
    private fun packIcon(app: InstalledApp, pack: IconPack, sizePx: Int, day: Int): Bitmap? {
        val symbol = pack.filter.find(app.component.packageName, app.component.className) ?: return null
        // mutate: Dasselbe Drawable kann gleichzeitig für zwei Apps gezeichnet werden; nichts teilen.
        val drawable = pack.drawable(symbol.drawableName(day), density)?.mutate() ?: return null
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
