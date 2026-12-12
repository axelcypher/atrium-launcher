package de.axelcypher.atrium.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Ein Rechteck in ganzen Pixeln: links oben [left], [top], Größe [width] × [height]. */
public data class PixelRect(val left: Int, val top: Int, val width: Int, val height: Int) {
    /** Rechter Rand (ausschließlich). */
    val right: Int get() = left + width

    /** Unterer Rand (ausschließlich). */
    val bottom: Int get() = top + height
}

/** Größe in ganzen Pixeln. */
public data class PixelSize(val width: Int, val height: Int)

/**
 * Zuschnitt des Hintergrundbilds, das Atrium selbst setzt, und seiner Kopie (Schritt 21, docs/architecture.md,
 * „Hintergrund des App-Menüs“). Atrium schneidet das gewählte Bild schon vor dem Setzen mittig auf das Seitenverhältnis
 * des Bildschirms zu ([plan]): Dann hat das System nichts mehr zuzuschneiden, und das Bild liegt beim System genau so wie
 * Atriums verwischte Kopie, die mit [centerCrop] auf dieselbe Fläche gezogen wird; beim Einblenden springt nichts.
 */
public object WallpaperCrop {
    /** Die Kopie ist in jeder Richtung höchstens ein [COPY_DIVISOR]-tel so groß wie der Bildschirm (sie wird verwischt). */
    public const val COPY_DIVISOR: Int = 4

    /**
     * Größe des Bildschirms in seiner natürlichen Lage (wie bei Drehung 0), aus der jetzigen Größe [width] × [height] und
     * der Drehung in Vierteldrehungen [quarterTurns] (`Display.getRotation`: 0–3). Das System richtet das Hintergrundbild
     * nach dieser Lage aus.
     */
    public fun naturalSize(width: Int, height: Int, quarterTurns: Int): PixelSize =
        if (quarterTurns % 2 != 0) PixelSize(height, width) else PixelSize(width, height)

    /**
     * Größtes Rechteck mit dem Seitenverhältnis [aspectWidth]:[aspectHeight] mittig in einem Bild der Größe
     * [width] × [height] (wie `ContentScale.Crop` mit Mitte). Mindestens 1 × 1; ungültige Größen (0 oder negativ) gelten
     * als 1.
     */
    public fun centerCrop(width: Int, height: Int, aspectWidth: Int, aspectHeight: Int): PixelRect {
        val w = max(width, 1)
        val h = max(height, 1)
        val aw = max(aspectWidth, 1).toLong()
        val ah = max(aspectHeight, 1).toLong()
        return if (w.toLong() * ah > h.toLong() * aw) {
            // Breiter als das Ziel: volle Höhe, Breite angepasst.
            val cropWidth = ((h.toLong() * aw + ah / 2) / ah).toInt().coerceIn(1, w)
            PixelRect((w - cropWidth) / 2, 0, cropWidth, h)
        } else {
            val cropHeight = ((w.toLong() * ah + aw / 2) / aw).toInt().coerceIn(1, h)
            PixelRect(0, (h - cropHeight) / 2, w, cropHeight)
        }
    }

    /**
     * Wie ein Bild der Größe [sourceWidth] × [sourceHeight] für einen Bildschirm der Größe [screenWidth] ×
     * [screenHeight] (natürliche Lage, [naturalSize]) dekodiert wird: erst als Ganzes auf [Plan.scaled] verkleinert,
     * sodass es den Bildschirm gerade füllt, dann mittig auf [Plan.crop] zugeschnitten (Seitenverhältnis des Bildschirms).
     * Kleinere Bilder werden nicht vergrößert, nur zugeschnitten; das Vergrößern übernimmt das System beim Zeigen.
     */
    public fun plan(sourceWidth: Int, sourceHeight: Int, screenWidth: Int, screenHeight: Int): Plan {
        val sw = max(sourceWidth, 1)
        val sh = max(sourceHeight, 1)
        val tw = max(screenWidth, 1)
        val th = max(screenHeight, 1)
        val fill = max(tw.toDouble() / sw, th.toDouble() / sh)
        val scaled = if (fill >= 1.0) {
            PixelSize(sw, sh)
        } else {
            PixelSize(max((sw * fill).roundToInt(), 1), max((sh * fill).roundToInt(), 1))
        }
        return Plan(scaled, centerCrop(scaled.width, scaled.height, tw, th))
    }

    /**
     * Größe der Kopie eines zugeschnittenen Bilds der Größe [width] × [height] für einen Bildschirm der Breite
     * [screenWidth]: so verkleinert, dass sie höchstens ein [COPY_DIVISOR]-tel des Bildschirms breit ist, mit gleichem
     * Seitenverhältnis; ist das Bild schon kleiner, bleibt es so groß. Mindestens 1 × 1.
     */
    public fun copySize(width: Int, height: Int, screenWidth: Int): PixelSize {
        val w = max(width, 1)
        val h = max(height, 1)
        val maxWidth = max((max(screenWidth, 1) + COPY_DIVISOR - 1) / COPY_DIVISOR, 1)
        if (w <= maxWidth) return PixelSize(w, h)
        val scale = maxWidth.toDouble() / w
        return PixelSize(maxWidth, max((h * scale).roundToInt(), 1))
    }

    /**
     * Stärke der Unschärfe (Sigma) auf der Kopie, damit sie auf dem Bildschirm wie der Radius [radiusPx] in
     * Bildschirm-Pixeln wirkt: Sigma wie Android aus dem Radius ([GaussBlur.sigmaForRadius]), verkleinert um das
     * Verhältnis des gezeigten Ausschnitts der Kopie [cropWidth] zur Breite der Fläche [viewWidth].
     */
    public fun sigmaOnCopy(radiusPx: Int, cropWidth: Int, viewWidth: Int): Float {
        if (radiusPx <= 0 || cropWidth <= 0 || viewWidth <= 0) return 0f
        return GaussBlur.sigmaForRadius(radiusPx.toFloat()) * min(cropWidth.toFloat() / viewWidth, 1f)
    }

    /** Ergebnis von [plan]: Größe des verkleinerten ganzen Bilds und der Zuschnitt darin. */
    public data class Plan(val scaled: PixelSize, val crop: PixelRect)
}
