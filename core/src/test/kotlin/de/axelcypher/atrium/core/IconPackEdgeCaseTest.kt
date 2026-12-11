package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Randfälle von IconPackFilter und GlyphFit (aus dem unabhängigen Review zu Schritt 02 übernommen). */
class IconPackEdgeCaseTest {
    private fun filter(block: IconPackFilter.Builder.() -> Unit) = IconPackFilter.Builder().apply(block).build()

    @Test
    fun `Rueckfall aufs Paket ueberspringt kaputten ersten Eintrag`() {
        val f = filter {
            item("ComponentInfo{com.example.a/com.example.a.Old}", "kaputt-name")
            item("ComponentInfo{com.example.a/com.example.a.Second}", "a_second")
        }
        assertEquals(IconPackSymbol.Fixed("a_second"), f.find("com.example.a", "com.example.a.Launcher"))
        // Der kaputte Eintrag blockiert die genaue Komponente nicht: Rückfall aufs Paket.
        assertEquals(IconPackSymbol.Fixed("a_second"), f.find("com.example.a", "com.example.a.Old"))
    }

    @Test
    fun `Kalender vor Item fuer dieselbe Komponente - der erste gilt`() {
        val f = filter {
            calendar("ComponentInfo{com.example.cal/com.example.cal.Main}", "cal_")
            item("ComponentInfo{com.example.cal/com.example.cal.Main}", "cal_fixed")
        }
        assertEquals("cal_17", f.find("com.example.cal", "com.example.cal.Main")?.drawableName(17))
    }

    @Test
    fun `Leerraum-Varianten und verschachtelte relative Klasse`() {
        val f = filter {
            item("\tComponentInfo{com.example.b/.ui.main.Start} ", " b_start\t")
            item("ComponentInfo{ com.example.c\t/\tcom.example.c.Main }", "c_main")
            item("COMPONENTINFO{com.example.d/com.example.d.Main}", "d_main")
            item("ComponentInfo{com.example.e2/com.example.e2.Ünïcode\$Inner}", "e_main")
        }
        assertEquals(IconPackSymbol.Fixed("b_start"), f.find("com.example.b", "com.example.b.ui.main.Start"))
        assertEquals(IconPackSymbol.Fixed("c_main"), f.find("com.example.c", "com.example.c.Main"))
        assertEquals(IconPackSymbol.Fixed("d_main"), f.find("com.example.d", "com.example.d.Main"))
        assertEquals(IconPackSymbol.Fixed("e_main"), f.find("com.example.e2", "com.example.e2.Ünïcode\$Inner"))
    }

    @Test
    fun `weitere kaputte Formate`() {
        val b = IconPackFilter.Builder()
        listOf(
            "ComponentInfo{com.example.a/com.example.a.Main}}",
            "ComponentInfo{{com.example.a/com.example.a.Main}",
            "ComponentInfo{com.example.a/..Main}",
            "ComponentInfo{com.example.a/com.example.a.}",
            "ComponentInfo{.com.example.a/com.example.a.Main}",
            "ComponentInfo{com.example.a/com example.a.Main}",
            "ComponentInfo{com.example.a/com.example.a.Main;x}",
            "",
            "   ",
        ).forEach { assertFalse(it, b.item(it, "ok")) }
        listOf("@drawable/x", "x y", "", "ä_name", "../x").forEach {
            assertFalse(it, b.item("ComponentInfo{com.example.a/com.example.a.Main}", it))
        }
        assertEquals(0, b.build().size)
    }

    @Test
    fun `grosse Datei bleibt schnell und vollstaendig`() {
        val b = IconPackFilter.Builder()
        repeat(20_000) { i -> assertTrue(b.item("ComponentInfo{com.example.p$i/.Main}", "p_$i")) }
        val f = b.build()
        assertEquals(20_000, f.size)
        assertEquals(IconPackSymbol.Fixed("p_19999"), f.find("com.example.p19999", "com.example.p19999.Other"))
    }

    @Test
    fun `GlyphFit - Inhalt bleibt im Feld und mittig, auch bei zufaelligen Rechtecken`() {
        val r = Random(2)
        repeat(5_000) {
            val size = r.nextInt(1, 300)
            val l = r.nextInt(0, size)
            val t = r.nextInt(0, size)
            val content = GlyphFit.Bounds(l, t, r.nextInt(l + 1, size + 1), r.nextInt(t + 1, size + 1))
            val fill = r.nextInt(1, 101) / 100f
            val p = GlyphFit.place(content, size, fill)
            val s = p.size.toFloat() / size
            val left = p.left + content.left * s
            val right = p.left + content.right * s
            val top = p.top + content.top * s
            val bottom = p.top + content.bottom * s
            val eps = 1f
            assertTrue("$content $size $fill $p", left >= -eps && top >= -eps && right <= size + eps && bottom <= size + eps)
            assertEquals(size / 2f, (left + right) / 2f, eps)
            assertEquals(size / 2f, (top + bottom) / 2f, eps)
            assertTrue(p.size <= (size * GlyphFit.MAX_SCALE).toInt() + 1)
        }
    }

    @Test
    fun `GlyphFit - kein Inhalt bei leerem Bild, Inhalt am letzten Pixel`() {
        assertNull(GlyphFit.contentBounds(IntArray(1), 1))
        val px = IntArray(12)
        px[11] = 0xFF000000.toInt()
        assertEquals(GlyphFit.Bounds(2, 3, 3, 4), GlyphFit.contentBounds(px, 3))
    }
}
