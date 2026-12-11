package de.axelcypher.atrium.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Lage weißer Symbole im Feld (docs/architecture.md, Abschnitt „Symbole“).
 *
 * Einfarbige Ebenen und Silhouetten bringen unterschiedlich viel leeren Rand mit (eine Ebene eines
 * adaptiven Symbols ist 108 dp groß, sichtbar sind 72 dp, das Motiv ist oft noch kleiner). Atrium misst
 * deshalb den sichtbaren Inhalt aus und zeichnet ihn mittig neu, sodass seine längere Seite einen festen
 * Anteil des Felds füllt: nie abgeschnitten, nie winzig.
 */
public object GlyphFit {
    /** Ab diesem Alpha (0–255) zählt ein Pixel als Inhalt; Kantenglättung und Hauch-Schatten nicht. */
    public const val MIN_ALPHA: Int = 24

    /**
     * Höchstens so stark wird vergrößert: Ein winziger Rest (etwa ein fast leeres, kaputtes Symbol) wird nicht
     * riesig, und das Neuzeichnen braucht nie ein übergroßes Bild.
     */
    public const val MAX_SCALE: Float = 3f

    /** Rechteck in Pixeln; [right] und [bottom] gehören nicht mehr dazu. */
    public data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        init {
            require(left in 0..<right && top in 0..<bottom) { "Leeres Rechteck: $this" }
        }

        public val width: Int get() = right - left
        public val height: Int get() = bottom - top
    }

    /** Ein quadratisches Bild wird links oben bei ([left], [top]) mit der Kantenlänge [size] gezeichnet. */
    public data class Placement(val left: Float, val top: Float, val size: Int)

    /**
     * Kleinstes Rechteck um alle Pixel mit Alpha ≥ [minAlpha]; `null`, wenn keins sichtbar ist.
     * [argb] enthält das Bild zeilenweise (Format von `Bitmap.getPixels`), jede Zeile [width] Pixel.
     */
    public fun contentBounds(argb: IntArray, width: Int, minAlpha: Int = MIN_ALPHA): Bounds? {
        require(width > 0 && argb.size % width == 0) { "Bildgröße passt nicht: ${argb.size} Pixel, Breite $width" }
        val height = argb.size / width
        var left = width
        var top = -1
        var right = -1
        var bottom = -1
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                if (argb[row + x] ushr 24 < minAlpha) continue
                if (x < left) left = x
                if (x > right) right = x
                if (top < 0) top = y
                bottom = y
            }
        }
        return if (right < 0) null else Bounds(left, top, right + 1, bottom + 1)
    }

    /**
     * Ein quadratisches Bild der Kantenlänge [size] hat seinen Inhalt in [content]. Ergebnis: wo dasselbe Bild
     * neu gezeichnet wird, damit die längere Seite des Inhalts [fill] × [size] misst und der Inhalt mittig im
     * Feld [size] × [size] liegt, vergrößert um höchstens [MAX_SCALE]. Da [fill] höchstens 1 ist, ragt der
     * Inhalt nie über das Feld hinaus.
     */
    public fun place(content: Bounds, size: Int, fill: Float): Placement {
        require(size > 0) { "Ungültige Größe: $size" }
        require(fill > 0f && fill <= 1f) { "Ungültiger Anteil: $fill" }
        val side = max(content.width, content.height)
        val scaled = (size.toFloat() * min(fill * size / side, MAX_SCALE)).roundToInt().coerceAtLeast(1)
        // Mit dem gerundeten Maß weiterrechnen, damit die Mitte genau stimmt.
        val scale = scaled.toFloat() / size
        val centerX = (content.left + content.right) / 2f
        val centerY = (content.top + content.bottom) / 2f
        return Placement(left = size / 2f - centerX * scale, top = size / 2f - centerY * scale, size = scaled)
    }
}
