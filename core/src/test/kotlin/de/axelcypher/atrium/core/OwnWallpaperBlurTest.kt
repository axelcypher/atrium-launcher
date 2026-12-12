package de.axelcypher.atrium.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Schritt 21: Weg der Unschärfe ([BackdropWay]), Mindest-Abdunklung, Hinweis ([WallpaperHint]), Kopie des
 * Hintergrundbilds ([WallpaperCopyFile]), Zuschnitt ([WallpaperCrop]) und eigene Unschärfe ([GaussBlur]).
 */
class OwnWallpaperBlurTest {
    @Test
    fun `das System geht vor, sonst die eigene Kopie, sonst scharf`() {
        val backdrop = MenuBackdrop.DEFAULT
        assertEquals(BackdropWay.SYSTEM, BackdropWay.of(backdrop, crossWindowBlur = true, hasCopy = false))
        assertEquals(BackdropWay.SYSTEM, BackdropWay.of(backdrop, crossWindowBlur = true, hasCopy = true))
        assertEquals(BackdropWay.OWN, BackdropWay.of(backdrop, crossWindowBlur = false, hasCopy = true))
        assertEquals(BackdropWay.SHARP, BackdropWay.of(backdrop, crossWindowBlur = false, hasCopy = false))
    }

    @Test
    fun `Unschaerfe 0 ist aus, gleich was das Geraet kann`() {
        val off = MenuBackdrop(blurDp = 0, dimPercent = 30)
        for (cross in listOf(true, false)) {
            for (copy in listOf(true, false)) assertEquals(BackdropWay.OFF, BackdropWay.of(off, cross, copy))
        }
        // Ohne Unschärfe bleibt die Fläche, wie eingestellt: Der Nutzer will das Bild scharf sehen.
        assertEquals(30, BackdropWay.OFF.dimPercent(off))
    }

    @Test
    fun `Mindest-Abdunklung nur ohne jede Unschaerfe des Bilds`() {
        val light = MenuBackdrop(blurDp = 48, dimPercent = 55)
        assertEquals(75, BackdropWay.MIN_DIM_PERCENT_SHARP)
        assertEquals(75, BackdropWay.SHARP.dimPercent(light))
        assertEquals(0.75f, BackdropWay.SHARP.dimAlpha(light), 0.0001f)
        // Ist schon mehr eingestellt, bleibt es.
        assertEquals(90, BackdropWay.SHARP.dimPercent(light.copy(dimPercent = 90)))
        assertEquals(75, BackdropWay.SHARP.dimPercent(light.copy(dimPercent = 0)))
        // Mit Unschärfe (System oder eigene) gilt der eingestellte Wert, auch 0.
        for (way in listOf(BackdropWay.SYSTEM, BackdropWay.OWN, BackdropWay.OFF)) {
            assertEquals(55, way.dimPercent(light))
            assertEquals(0, way.dimPercent(light.copy(dimPercent = 0)))
        }
    }

    @Test
    fun `Hinweis in den Einstellungen`() {
        val backdrop = MenuBackdrop.DEFAULT
        assertEquals(WallpaperHint.NONE, WallpaperHint.of(backdrop, crossWindowBlur = true, hasCopy = false))
        assertEquals(WallpaperHint.NONE, WallpaperHint.of(backdrop, crossWindowBlur = true, hasCopy = true))
        assertEquals(WallpaperHint.OWN, WallpaperHint.of(backdrop, crossWindowBlur = false, hasCopy = true))
        assertEquals(WallpaperHint.CHOOSE_DIMMED, WallpaperHint.of(backdrop, crossWindowBlur = false, hasCopy = false))
        // Unschärfe 0: kein stärkeres Abdunkeln, also auch kein Satz darüber, und kein Versprechen, dass Atrium jetzt
        // verwischt (Review 21 R2).
        val off = backdrop.copy(blurDp = 0)
        assertEquals(WallpaperHint.OFF_CHOOSE, WallpaperHint.of(off, crossWindowBlur = false, hasCopy = false))
        assertEquals(WallpaperHint.OFF_OWN, WallpaperHint.of(off, crossWindowBlur = false, hasCopy = true))
        assertEquals(WallpaperHint.NONE, WallpaperHint.of(off, crossWindowBlur = true, hasCopy = true))
    }

    @Test
    fun `Dateiname der Kopie traegt die Nummer des Hintergrundbilds`() {
        assertEquals("copy-42.webp", WallpaperCopyFile.fileName(42))
        assertEquals(42, WallpaperCopyFile.idOf("copy-42.webp"))
        assertEquals(Int.MAX_VALUE, WallpaperCopyFile.idOf(WallpaperCopyFile.fileName(Int.MAX_VALUE)))
        val invalid = listOf(
            "copy-42.webp.tmp", "copy-.webp", "copy-0.webp", "copy--3.webp", "copy-4x.webp", "copy-99999999999.webp", "42.webp", "",
        )
        for (name in invalid) {
            assertNull(name, WallpaperCopyFile.idOf(name))
        }
        assertThrows { WallpaperCopyFile.fileName(0) }
        assertThrows { WallpaperCopyFile.fileName(-1) }
    }

    @Test
    fun `Kopie gilt nur fuer dasselbe Hintergrundbild`() {
        assertTrue(WallpaperCopyFile.isCurrent(storedId = 7, currentId = 7))
        assertFalse(WallpaperCopyFile.isCurrent(storedId = 7, currentId = 8))
        // Nummer nicht lesbar oder keine gemeldet: Die Kopie bleibt.
        assertTrue(WallpaperCopyFile.isCurrent(storedId = 7, currentId = null))
        assertTrue(WallpaperCopyFile.isCurrent(storedId = 7, currentId = 0))
        assertTrue(WallpaperCopyFile.isCurrent(storedId = 7, currentId = -1))
        // Ohne gültige eigene Nummer nie.
        assertFalse(WallpaperCopyFile.isCurrent(storedId = 0, currentId = 0))
        assertFalse(WallpaperCopyFile.isCurrent(storedId = -1, currentId = null))
    }

    @Test
    fun `natuerliche Lage des Bildschirms`() {
        assertEquals(PixelSize(1080, 2340), WallpaperCrop.naturalSize(1080, 2340, 0))
        assertEquals(PixelSize(1080, 2340), WallpaperCrop.naturalSize(2340, 1080, 1))
        assertEquals(PixelSize(1080, 2340), WallpaperCrop.naturalSize(1080, 2340, 2))
        assertEquals(PixelSize(1080, 2340), WallpaperCrop.naturalSize(2340, 1080, 3))
    }

    @Test
    fun `mittiger Zuschnitt auf das Seitenverhaeltnis`() {
        // Breites Bild auf Hochformat: volle Höhe, Mitte.
        assertEquals(PixelRect(1460, 0, 1080, 2340), WallpaperCrop.centerCrop(4000, 2340, 1080, 2340))
        // Hohes Bild auf Hochformat: volle Breite, Mitte.
        assertEquals(PixelRect(0, 830, 1080, 2340), WallpaperCrop.centerCrop(1080, 4000, 1080, 2340))
        // Gleiches Seitenverhältnis: alles.
        assertEquals(PixelRect(0, 0, 540, 1170), WallpaperCrop.centerCrop(540, 1170, 1080, 2340))
        // Ungerader Rest: links abgerundet, Rand rechts höchstens ein Pixel breiter.
        val odd = WallpaperCrop.centerCrop(1001, 100, 1, 1)
        assertEquals(PixelRect(450, 0, 100, 100), odd)
        assertTrue(1001 - odd.right - odd.left in 0..1)
        // Ungültige Größen geben ein Pixel statt einer Ausnahme.
        assertEquals(PixelRect(0, 0, 1, 1), WallpaperCrop.centerCrop(0, -5, 0, 0))
    }

    @Test
    fun `grosses Bild wird verkleinert und auf den Bildschirm zugeschnitten`() {
        // 4000 × 3000 quer auf 1080 × 2340: so verkleinert, dass die Höhe passt, dann die Mitte.
        val plan = WallpaperCrop.plan(4000, 3000, 1080, 2340)
        assertEquals(PixelSize(3120, 2340), plan.scaled)
        assertEquals(PixelRect(1020, 0, 1080, 2340), plan.crop)
        // Hochformat mit anderem Verhältnis: die Breite passt.
        val tall = WallpaperCrop.plan(3000, 8000, 1080, 2340)
        assertEquals(PixelSize(1080, 2880), tall.scaled)
        assertEquals(PixelRect(0, 270, 1080, 2340), tall.crop)
        // Zuschnitt liegt immer im verkleinerten Bild und hat das Verhältnis des Bildschirms.
        for ((w, h) in listOf(4000 to 3000, 3000 to 8000, 1081 to 2341, 6000 to 6000, 12000 to 1000)) {
            val p = WallpaperCrop.plan(w, h, 1080, 2340)
            assertTrue(p.crop.left >= 0 && p.crop.top >= 0)
            assertTrue(p.crop.right <= p.scaled.width && p.crop.bottom <= p.scaled.height)
            assertEquals(1080.0 / 2340, p.crop.width.toDouble() / p.crop.height, 0.002)
        }
    }

    @Test
    fun `kleines Bild wird nur zugeschnitten, nicht vergroessert`() {
        val plan = WallpaperCrop.plan(800, 600, 1080, 2340)
        assertEquals(PixelSize(800, 600), plan.scaled)
        assertEquals(PixelRect(261, 0, 277, 600), plan.crop)
        // Genau Bildschirmgröße: unverändert.
        val exact = WallpaperCrop.plan(1080, 2340, 1080, 2340)
        assertEquals(PixelSize(1080, 2340), exact.scaled)
        assertEquals(PixelRect(0, 0, 1080, 2340), exact.crop)
    }

    @Test
    fun `Kopie ist ein Viertel so breit wie der Bildschirm`() {
        assertEquals(4, WallpaperCrop.COPY_DIVISOR)
        assertEquals(PixelSize(270, 585), WallpaperCrop.copySize(1080, 2340, 1080))
        // Aufgerundet: nie schmaler als ein Viertel.
        assertEquals(PixelSize(271, 587), WallpaperCrop.copySize(1081, 2341, 1081))
        // Kleiner als ein Viertel: bleibt.
        assertEquals(PixelSize(200, 400), WallpaperCrop.copySize(200, 400, 1080))
        assertEquals(PixelSize(1, 1), WallpaperCrop.copySize(0, 0, 0))
    }

    @Test
    fun `Sigma auf der Kopie wirkt wie der Radius auf dem Bildschirm`() {
        assertEquals(0f, GaussBlur.sigmaForRadius(0f), 0f)
        assertEquals(0.57735f * 150 + 0.5f, GaussBlur.sigmaForRadius(150f), 0.0001f)
        // Kopie ein Viertel so breit: ein Viertel des Sigmas.
        assertEquals(GaussBlur.sigmaForRadius(126f) / 4, WallpaperCrop.sigmaOnCopy(126, 270, 1080), 0.0001f)
        assertEquals(0f, WallpaperCrop.sigmaOnCopy(0, 270, 1080), 0f)
        assertEquals(0f, WallpaperCrop.sigmaOnCopy(126, 0, 1080), 0f)
        assertEquals(0f, WallpaperCrop.sigmaOnCopy(126, 270, 0), 0f)
    }

    @Test
    fun `Boxen naehern den Gauss an`() {
        assertArrayEquals(intArrayOf(1, 1, 1), GaussBlur.boxSizes(0f))
        assertArrayEquals(intArrayOf(1, 1, 1), GaussBlur.boxSizes(-2f))
        assertArrayEquals(intArrayOf(1, 1, 1), GaussBlur.boxSizes(Float.NaN))
        for (sigma in listOf(0.5f, 1f, 2f, 5f, 12.5f, 40f)) {
            val sizes = GaussBlur.boxSizes(sigma)
            assertEquals(3, sizes.size)
            assertTrue(sizes.all { it >= 1 && it % 2 == 1 })
            // Varianz dreier Boxen der Breite w: Summe (w² − 1) / 12; sie trifft sigma² auf etwa ein Pixel genau.
            val variance = sizes.sumOf { (it * it - 1) / 12.0 }
            assertEquals(sigma.toDouble(), kotlin.math.sqrt(variance), 0.75)
        }
    }

    @Test
    fun `gleichmaessige Flaeche bleibt, auch am Rand`() {
        val color = 0xFF336699.toInt()
        val pixels = IntArray(13 * 7) { color }
        GaussBlur.blur(pixels, 13, 7, 6f)
        assertTrue(pixels.all { it == color })
    }

    @Test
    fun `Sigma 0 aendert nichts`() {
        val pixels = IntArray(16) { (0xFF shl 24) or (it * 15) }
        val before = pixels.copyOf()
        GaussBlur.blur(pixels, 4, 4, 0f)
        assertArrayEquals(before, pixels)
        // Unpassende Größen: ebenso nichts.
        GaussBlur.blur(pixels, 5, 4, 3f)
        GaussBlur.blur(pixels, 0, 4, 3f)
        assertArrayEquals(before, pixels)
    }

    @Test
    fun `ein heller Punkt verteilt sich gleichmaessig`() {
        val size = 41
        val black = 0xFF000000.toInt()
        val pixels = IntArray(size * size) { black }
        val center = size / 2 * size + size / 2
        pixels[center] = 0xFFFFFFFF.toInt()
        GaussBlur.blur(pixels, size, size, 3f)
        fun red(x: Int, y: Int) = (pixels[y * size + x] shr 16) and 0xFF
        val mid = size / 2
        // Die Mitte ist am hellsten, nach außen wird es dunkler, symmetrisch in beide Richtungen.
        assertTrue(red(mid, mid) > red(mid + 2, mid))
        assertTrue(red(mid + 2, mid) >= red(mid + 5, mid))
        assertEquals(red(mid + 3, mid), red(mid - 3, mid))
        assertEquals(red(mid, mid + 3), red(mid, mid - 3))
        assertEquals(0, red(0, 0))
        // Grün und Blau gehen gleich, Alpha bleibt deckend.
        assertTrue(pixels.all { it ushr 24 == 0xFF })
        assertTrue(pixels.all { ((it shr 16) and 0xFF) == (it and 0xFF) && ((it shr 8) and 0xFF) == (it and 0xFF) })
    }

    @Test
    fun `Kante wird weich und bleibt geordnet`() {
        val width = 30
        val pixels = IntArray(width * 3) { i -> if (i % width < width / 2) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
        GaussBlur.blur(pixels, width, 3, 4f)
        val row = (0 until width).map { pixels[width + it] and 0xFF }
        assertEquals(row.sorted(), row)
        assertEquals(0, row.first())
        assertEquals(255, row.last())
        assertTrue(row[width / 2 - 1] in 1..254 && row[width / 2] in 1..254)
    }

    @Test
    fun `durchscheinende Pixel verwischen auch im Alpha`() {
        val pixels = IntArray(9) { 0 }
        pixels[4] = 0xFFFFFFFF.toInt()
        GaussBlur.blur(pixels, 3, 3, 2f)
        assertTrue(pixels.all { it ushr 24 in 1..254 })
    }

    private fun assertThrows(block: () -> Unit) {
        val failed = try {
            block()
            false
        } catch (_: IllegalArgumentException) {
            true
        }
        assertTrue(failed)
    }

    @Test
    fun `Auswahl der Kopie - hoechste passende Nummer, Rest weg, Kopie im Speicher ohne neues Dekodieren`() {
        val names = listOf("copy-3.webp", "copy-5.webp", "copy-5.webp.tmp", "fremd.png")
        // Ohne Kopie im Speicher: die höchste Nummer, wenn sie zum Bild passt.
        val fresh = WallpaperCopyFile.select(names, currentId = 5, shownId = 0)
        assertEquals(CopyChoice(listOf("copy-3.webp", "copy-5.webp.tmp", "fremd.png"), keepShown = false, decode = "copy-5.webp"), fresh)
        assertEquals(5, fresh.decodeId)
        // Kopie im Speicher mit derselben Nummer: bleibt, nichts dekodieren.
        assertEquals(
            CopyChoice(listOf("copy-3.webp", "copy-5.webp.tmp", "fremd.png"), keepShown = true, decode = null),
            WallpaperCopyFile.select(names, currentId = 5, shownId = 5),
        )
        // Das System zeigt ein anderes Bild: alles weg, keine Kopie.
        assertEquals(CopyChoice(names, keepShown = false, decode = null), WallpaperCopyFile.select(names, currentId = 9, shownId = 5))
        // Im Speicher eine ältere Kopie, die Datei ist neuer und passt: die Datei.
        assertEquals("copy-5.webp", WallpaperCopyFile.select(names, currentId = 5, shownId = 3).decode)
        // Leerer Ordner.
        assertEquals(CopyChoice(emptyList(), keepShown = false, decode = null), WallpaperCopyFile.select(emptyList(), 5, 0))
        assertEquals(0, CopyChoice(emptyList(), keepShown = false, decode = null).decodeId)
    }

    @Test
    fun `Auswahl der Kopie - ohne Nummer vom System geht die Kopie im Speicher vor`() {
        // Die neue Kopie (7) ließ sich nicht schreiben, auf der Platte liegt noch die alte (5): nicht die alte dekodieren
        // (Review 21 R3), und die alte soll weg.
        for (current in listOf(null, 0, -1)) {
            val choice = WallpaperCopyFile.select(listOf("copy-5.webp"), currentId = current, shownId = 7)
            assertEquals(CopyChoice(listOf("copy-5.webp"), keepShown = true, decode = null), choice)
        }
        // Ohne Kopie im Speicher gilt die Datei.
        assertEquals("copy-5.webp", WallpaperCopyFile.select(listOf("copy-5.webp"), currentId = null, shownId = 0).decode)
    }
}
