package de.axelcypher.atrium.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import androidx.core.graphics.createBitmap
import de.axelcypher.atrium.core.LucideCatalog
import java.io.IOException

/**
 * Die Lucide-Symbole, die Atrium mitbringt (Schritt 22, docs/architecture.md, „Symbole“, „Lucide“): Datei
 * `assets/lucide/icons.txt` (erzeugt von `tools/lucide/build_lucide.py`), Lizenz in `assets/lucide/LICENSE.txt`.
 *
 * Die Datei wird einmal je Prozess gelesen, wenn sie zum ersten Mal gebraucht wird (Symbol-Auswahl oder ein Symbol, das
 * gezeichnet wird), immer im Hintergrund; danach bleibt der Katalog im Speicher. Gezeichnet wird wie in Lucide vorgesehen:
 * Strich in Weiß, 24er Raster auf die verlangte Größe skaliert, Strichbreite 2 im Raster, runde Enden und Ecken. Die
 * Pfade werden einmal geparst und zwischengespeichert.
 */
object LucideIcons {
    private const val TAG = "Atrium"
    private const val ASSET = "lucide/icons.txt"

    /** Lizenztext von Lucide (ISC, für die aus Feather übernommenen Symbole MIT) für „Lizenzen“ in den Einstellungen. */
    const val LICENSE_ASSET = "lucide/LICENSE.txt"

    /** Raster und Strich der Lucide-Vorgabe (`viewBox="0 0 24 24"`, `stroke-width="2"`). */
    private const val GRID = 24f
    private const val STROKE = 2f

    /** Geparste Pfade: genug für die sichtbaren Zellen der Auswahl und alle Symbole von Bereichen und Apps. */
    private const val PATH_CACHE = 256

    private val lock = Any()

    @Volatile
    private var loaded: LucideCatalog? = null

    private val paths = LruCache<String, Path>(PATH_CACHE)

    /**
     * Der Katalog, beim ersten Aufruf aus der Datei gelesen; nur im Hintergrund aufrufen (blockiert beim ersten Mal).
     * Ist die Datei nicht lesbar (darf nicht vorkommen, sie gehört zur App), gibt es keine Lucide-Symbole.
     */
    fun catalog(context: Context): LucideCatalog {
        loaded?.let { return it }
        synchronized(lock) {
            loaded?.let { return it }
            val read = try {
                context.applicationContext.assets.open(ASSET).bufferedReader().useLines { LucideCatalog.parse(it) }
            } catch (e: IOException) {
                Log.w(TAG, "Lucide-Symbole nicht lesbar", e)
                LucideCatalog.EMPTY
            }
            loaded = read
            return read
        }
    }

    /**
     * Symbol [name] als weißer Strich auf einem Feld der Kantenlänge [sizePx]; `null`, wenn es den Namen in dieser Fassung
     * von Lucide nicht gibt (dann gilt: kein Symbol). Nur im Hintergrund aufrufen.
     */
    fun render(context: Context, name: String, sizePx: Int): Bitmap? {
        if (sizePx <= 0) return null
        val symbol = catalog(context).find(name) ?: return null
        // Ein Pfad, den der Parser nicht versteht (etwa nach einem fehlerhaften Neubau von icons.txt), gilt wie ein
        // unbekannter Name: kein Symbol statt eines Absturzes im Hintergrund (Code-Review 0.3.0).
        val path = paths.get(name) ?: try {
            PathParser().parsePathString(symbol.path).toPath().asAndroidPath().also { paths.put(name, it) }
        } catch (e: RuntimeException) {
            Log.w(TAG, "Lucide-Symbol nicht lesbar", e)
            return null
        }
        val bitmap = createBitmap(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val scale = sizePx / GRID
        canvas.scale(scale, scale)
        // Je Aufruf ein eigener Pinsel: Es zeichnen bis zu zwei Threads gleichzeitig.
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeWidth = STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(path, paint)
        return bitmap
    }
}
