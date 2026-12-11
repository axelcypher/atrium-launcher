package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GlyphFitTest {
    /** Bild [size] × [size], in dem [rect] (links, oben, rechts, unten; rechts und unten ausschließlich) deckend ist. */
    private fun image(size: Int, rect: GlyphFit.Bounds?, alpha: Int = 255): IntArray = IntArray(size * size) { i ->
        val x = i % size
        val y = i / size
        if (rect != null && x in rect.left until rect.right && y in rect.top until rect.bottom) (alpha shl 24) or 0xFFFFFF else 0
    }

    @Test
    fun `Inhalt ausmessen`() {
        val rect = GlyphFit.Bounds(3, 5, 7, 6)
        assertEquals(rect, GlyphFit.contentBounds(image(10, rect), 10))
        val dot = GlyphFit.Bounds(9, 9, 10, 10)
        assertEquals(dot, GlyphFit.contentBounds(image(10, dot), 10))
    }

    @Test
    fun `leeres und fast durchsichtiges Bild hat keinen Inhalt`() {
        assertNull(GlyphFit.contentBounds(image(8, null), 8))
        assertNull(GlyphFit.contentBounds(image(8, GlyphFit.Bounds(0, 0, 8, 8), alpha = GlyphFit.MIN_ALPHA - 1), 8))
        assertEquals(
            GlyphFit.Bounds(0, 0, 8, 8),
            GlyphFit.contentBounds(image(8, GlyphFit.Bounds(0, 0, 8, 8), alpha = GlyphFit.MIN_ALPHA), 8),
        )
    }

    @Test
    fun `falsche Bildgroesse wird abgelehnt`() {
        assertThrows(IllegalArgumentException::class.java) { GlyphFit.contentBounds(IntArray(10), 3) }
        assertThrows(IllegalArgumentException::class.java) { GlyphFit.contentBounds(IntArray(9), 0) }
    }

    @Test
    fun `kleines Motiv in der Mitte wird vergroessert`() {
        // Wie eine einfarbige Ebene: Motiv 40 von 100 Pixeln, mittig.
        val p = GlyphFit.place(GlyphFit.Bounds(30, 30, 70, 70), size = 100, fill = 0.8f)
        assertEquals(200, p.size) // 40 → 80 Pixel: doppelt so groß
        assertEquals(-50f, p.left, 0.001f)
        assertEquals(-50f, p.top, 0.001f)
        assertDrawnAt(p, GlyphFit.Bounds(30, 30, 70, 70), 10f, 10f, 90f, 90f)
    }

    @Test
    fun `Motiv am Rand wird mittig gezogen`() {
        val content = GlyphFit.Bounds(0, 60, 20, 100)
        val p = GlyphFit.place(content, size = 100, fill = 0.8f)
        assertDrawnAt(p, content, 30f, 10f, 70f, 90f)
    }

    @Test
    fun `breites Motiv richtet sich nach der laengeren Seite und ragt nie hinaus`() {
        val content = GlyphFit.Bounds(0, 40, 100, 60)
        val p = GlyphFit.place(content, size = 100, fill = 0.8f)
        assertEquals(80, p.size)
        assertDrawnAt(p, content, 10f, 42f, 90f, 58f)
        val full = GlyphFit.place(GlyphFit.Bounds(0, 0, 100, 100), size = 100, fill = 1f)
        assertEquals(GlyphFit.Placement(0f, 0f, 100), full)
    }

    @Test
    fun `winziger Rest wird hoechstens dreifach vergroessert, bleibt aber mittig`() {
        val dot = GlyphFit.Bounds(10, 10, 11, 11)
        val p = GlyphFit.place(dot, size = 100, fill = 0.8f)
        assertEquals((100 * GlyphFit.MAX_SCALE).toInt(), p.size)
        assertDrawnAt(p, dot, 48.5f, 48.5f, 51.5f, 51.5f)
    }

    @Test
    fun `ungueltige Werte werden abgelehnt`() {
        val content = GlyphFit.Bounds(0, 0, 1, 1)
        assertThrows(IllegalArgumentException::class.java) { GlyphFit.place(content, 0, 0.8f) }
        assertThrows(IllegalArgumentException::class.java) { GlyphFit.place(content, 10, 0f) }
        assertThrows(IllegalArgumentException::class.java) { GlyphFit.place(content, 10, 1.2f) }
        assertThrows(IllegalArgumentException::class.java) { GlyphFit.Bounds(2, 0, 2, 1) }
        assertThrows(IllegalArgumentException::class.java) { GlyphFit.Bounds(-1, 0, 2, 1) }
    }

    /** Wo [content] nach dem Neuzeichnen gemäß [p] im Feld liegt. */
    private fun assertDrawnAt(p: GlyphFit.Placement, content: GlyphFit.Bounds, left: Float, top: Float, right: Float, bottom: Float) {
        val scale = p.size / 100f
        assertEquals(left, p.left + content.left * scale, 0.5f)
        assertEquals(top, p.top + content.top * scale, 0.5f)
        assertEquals(right, p.left + content.right * scale, 0.5f)
        assertEquals(bottom, p.top + content.bottom * scale, 0.5f)
    }
}
