package de.axelcypher.atrium.core

import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Unschärfe eines Bilds in ARGB-Pixeln ohne Grafik-Hardware (Schritt 21): angenähert gaußsch mit drei Box-Unschärfen je
 * Richtung, die Laufzeit hängt nicht vom Radius ab. Am Rand gilt das Randpixel weiter (wie `TileMode.Clamp`), damit der
 * Rand nicht ausbleicht. Atrium rechnet damit einmal im Hintergrund die verwischte Kopie des Hintergrundbilds, nicht in
 * jedem Bild der Animation.
 */
public object GaussBlur {
    /** Anzahl der Box-Unschärfen je Richtung. */
    private const val PASSES = 3

    /** Deckendes Alpha. */
    private const val OPAQUE = 0xFF

    /**
     * Sigma zum Radius [radius] wie Android (`RenderEffect.createBlurEffect`, Skia: 0.57735 · r + 0.5): So entspricht die
     * eigene Unschärfe der Unschärfe der Startseite mit demselben Radius. 0 bei 0 oder darunter.
     */
    public fun sigmaForRadius(radius: Float): Float = if (radius > 0f) 0.57735f * radius + 0.5f else 0f

    /**
     * Breiten der drei Boxen (ungerade, mindestens 1), deren Hintereinander ein Gauß mit [sigma] annähert (nach Kutskir,
     * „Fastest Gaussian blur“); bei 0 oder darunter drei Breiten 1, also keine Änderung.
     */
    public fun boxSizes(sigma: Float): IntArray {
        if (!(sigma > 0f)) return IntArray(PASSES) { 1 }
        val s = sigma.toDouble()
        val ideal = sqrt(12 * s * s / PASSES + 1)
        var lower = floor(ideal).toInt()
        if (lower % 2 == 0) lower--
        lower = maxOf(lower, 1)
        val upper = lower + 2
        val split = ((12 * s * s - PASSES * lower * lower - 4 * PASSES * lower - 3 * PASSES) / (-4 * lower - 4).toDouble())
            .roundToInt()
        return IntArray(PASSES) { if (it < split) lower else upper }
    }

    /**
     * Verwischt [pixels] (ARGB, Zeile für Zeile, [width] × [height]) an Ort und Stelle mit [sigma]. Ohne Wirkung bei
     * Sigma 0 oder darunter und bei leeren oder unpassenden Größen. Sind alle Pixel deckend, bleibt Alpha unberührt.
     */
    public fun blur(pixels: IntArray, width: Int, height: Int, sigma: Float) {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return
        val radii = boxSizes(sigma).map { (it - 1) / 2 }
        if (radii.all { it == 0 }) return
        val count = width * height
        var opaque = true
        for (i in 0 until count) {
            if (pixels[i] ushr 24 != OPAQUE) {
                opaque = false
                break
            }
        }
        val channel = IntArray(count)
        val scratch = IntArray(count)
        val shifts = if (opaque) intArrayOf(16, 8, 0) else intArrayOf(24, 16, 8, 0)
        val results = shifts.map { shift ->
            for (i in 0 until count) channel[i] = (pixels[i] ushr shift) and OPAQUE
            for (radius in radii) {
                horizontal(channel, scratch, width, height, radius)
                vertical(scratch, channel, width, height, radius)
            }
            channel.copyOf()
        }
        for (i in 0 until count) {
            var argb = if (opaque) OPAQUE shl 24 else 0
            shifts.forEachIndexed { index, shift -> argb = argb or (results[index][i] shl shift) }
            pixels[i] = argb
        }
    }

    /** Box-Unschärfe mit [radius] über jede Zeile, von [source] nach [target]; am Rand gilt das Randpixel weiter. */
    private fun horizontal(source: IntArray, target: IntArray, width: Int, height: Int, radius: Int) {
        val size = 2 * radius + 1
        val last = width - 1
        for (y in 0 until height) {
            val row = y * width
            var sum = 0
            for (offset in -radius..radius) sum += source[row + offset.coerceIn(0, last)]
            for (x in 0 until width) {
                target[row + x] = (sum + radius) / size
                sum += source[row + (x + radius + 1).coerceAtMost(last)] - source[row + (x - radius).coerceAtLeast(0)]
            }
        }
    }

    /** Box-Unschärfe mit [radius] über jede Spalte, von [source] nach [target]; am Rand gilt das Randpixel weiter. */
    private fun vertical(source: IntArray, target: IntArray, width: Int, height: Int, radius: Int) {
        val size = 2 * radius + 1
        val last = height - 1
        for (x in 0 until width) {
            var sum = 0
            for (offset in -radius..radius) sum += source[offset.coerceIn(0, last) * width + x]
            for (y in 0 until height) {
                target[y * width + x] = (sum + radius) / size
                sum += source[(y + radius + 1).coerceAtMost(last) * width + x] -
                    source[(y - radius).coerceAtLeast(0) * width + x]
            }
        }
    }
}
