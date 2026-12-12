package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Review Schritt 21: Randfälle von [GaussBlur], [WallpaperCrop], [BackdropWay] und [WallpaperHint]. Übernommen nach der
 * Behebung; der Test zu R2 prüft jetzt den Hinweis ohne Versprechen.
 */
class OwnWallpaperReviewTest {
    @Test
    fun `Unschaerfe erhaelt den Mittelwert eines Zufallsbilds`() {
        val random = Random(21)
        val width = 90
        val height = 160
        val pixels = IntArray(width * height) { (0xFF shl 24) or random.nextInt(0x1000000) }
        fun mean(shift: Int) = pixels.sumOf { ((it shr shift) and 0xFF).toDouble() } / pixels.size
        val before = listOf(16, 8, 0).map(::mean)
        GaussBlur.blur(pixels, width, height, 12f)
        val after = listOf(16, 8, 0).map(::mean)
        for (i in before.indices) assertEquals(before[i], after[i], 2.0)
        assertTrue(pixels.all { it ushr 24 == 0xFF })
    }

    @Test
    fun `Streuung eines Punkts entspricht etwa Sigma`() {
        for (sigma in listOf(3f, 6f, 10f)) {
            val size = 121
            val pixels = IntArray(size * size) { 0xFF000000.toInt() }
            val mid = size / 2
            pixels[mid * size + mid] = 0xFFFFFFFF.toInt()
            // Ein einzelnes Pixel verschwindet bei Rundung auf 8 Bit; daher eine Zeile mit 255 an der Mitte prüfen.
            val line = IntArray(size * 3) { i -> if (i % size == mid) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() }
            GaussBlur.blur(line, size, 3, sigma)
            val row = (0 until size).map { (line[size + it] and 0xFF).toDouble() }
            val total = row.sum()
            val variance = row.withIndex().sumOf { (x, v) -> v * (x - mid) * (x - mid) } / total
            val measured = sqrt(variance)
            assertTrue("sigma $sigma gemessen $measured", abs(measured - sigma) / sigma < 0.2)
        }
    }

    @Test
    fun `Radius groesser als das Bild bricht nicht`() {
        val pixels = IntArray(5 * 4) { i -> if (i % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() }
        GaussBlur.blur(pixels, 5, 4, 40f)
        val reds = pixels.map { (it shr 16) and 0xFF }
        assertTrue(reds.max() - reds.min() <= 40)
    }

    @Test
    fun `Laufzeit bleibt klein bei grosser Kopie und hohem Radius`() {
        val width = 360
        val height = 780
        val random = Random(1)
        val pixels = IntArray(width * height) { (0xFF shl 24) or random.nextInt(0x1000000) }
        // Aufwärmen
        GaussBlur.blur(pixels.copyOf(), width, height, WallpaperCrop.sigmaOnCopy(150, width, 1440))
        val start = System.nanoTime()
        GaussBlur.blur(pixels, width, height, WallpaperCrop.sigmaOnCopy(150, width, 1440))
        val millis = (System.nanoTime() - start) / 1_000_000
        assertTrue("$millis ms", millis < 1000)
    }

    @Test
    fun `extreme Seitenverhaeltnisse geben gueltigen Zuschnitt`() {
        val cases = listOf(10000 to 1, 1 to 10000, 1 to 1, 50000 to 30000, 2 to 3)
        for ((w, h) in cases) {
            val plan = WallpaperCrop.plan(w, h, 1080, 2340)
            assertTrue(plan.scaled.width >= 1 && plan.scaled.height >= 1)
            assertTrue(plan.crop.width >= 1 && plan.crop.height >= 1)
            assertTrue(plan.crop.left >= 0 && plan.crop.top >= 0)
            assertTrue(plan.crop.right <= plan.scaled.width && plan.crop.bottom <= plan.scaled.height)
            // Nie größer als nötig: höchstens der Bildschirm (oder kleiner, wenn das Bild kleiner ist).
            assertTrue(plan.crop.width <= max(1080, 1) && plan.crop.height <= 2340)
        }
    }

    @Test
    fun `Hochformat zeigt die ganze Kopie, kein Versatz zum System`() {
        val screens = listOf(1080 to 2340, 1440 to 3120, 1080 to 2400, 720 to 1600, 1344 to 2992)
        val sources = listOf(4000 to 3000, 3000 to 4000, 1080 to 1920, 6000 to 6000, 900 to 2000)
        for ((sw, sh) in screens) for ((w, h) in sources) {
            val plan = WallpaperCrop.plan(w, h, sw, sh)
            val copy = WallpaperCrop.copySize(plan.crop.width, plan.crop.height, sw)
            val shown = WallpaperCrop.centerCrop(copy.width, copy.height, sw, sh)
            // Höchstens ein Pixel der Kopie fehlt am Rand (Rundung), das ist auf dem Bildschirm unter einem Viertel eines
            // Kopie-Pixels Versatz nach dem Verwischen.
            assertTrue("$sw×$sh $w×$h: $copy $shown", copy.width - shown.width <= 1 && copy.height - shown.height <= 1)
        }
    }

    @Test
    fun `Querformat zeigt dieselbe Mitte wie ein mittig zuschneidendes System`() {
        val natural = PixelSize(1080, 2340)
        val plan = WallpaperCrop.plan(3000, 6000, natural.width, natural.height)
        val wallpaper = PixelSize(plan.crop.width, plan.crop.height)
        val copy = WallpaperCrop.copySize(wallpaper.width, wallpaper.height, natural.width)
        // Querformat: Fläche 2340 × 1080.
        val system = WallpaperCrop.centerCrop(wallpaper.width, wallpaper.height, 2340, 1080)
        val own = WallpaperCrop.centerCrop(copy.width, copy.height, 2340, 1080)
        val scale = wallpaper.width.toDouble() / copy.width
        assertEquals(system.top.toDouble(), own.top * scale, scale + 1)
        assertEquals(system.height.toDouble(), own.height * scale, scale + 1)
    }

    @Test
    fun `Hinweis mit Unschaerfe 0 und Kopie verspricht kein Verwischen, wenn der Weg OFF ist`() {
        // Befund R2 (Niedrig, behoben): „Atrium verwischt das hier gewählte selbst“ erschien auch bei Unschärfe 0.
        val off = MenuBackdrop.DEFAULT.copy(blurDp = 0)
        assertEquals(BackdropWay.OFF, BackdropWay.of(off, crossWindowBlur = false, hasCopy = true))
        assertEquals(WallpaperHint.OFF_OWN, WallpaperHint.of(off, crossWindowBlur = false, hasCopy = true))
        assertEquals(WallpaperHint.OFF_CHOOSE, WallpaperHint.of(off, crossWindowBlur = false, hasCopy = false))
    }
}
