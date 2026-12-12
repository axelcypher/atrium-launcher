package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lage des Popups einer App ([PopupPlacement], Schritt 16); Bildschirm 1080 × 2400, Rand 24, Abstand 16. */
class PopupPlacementTest {
    private val bounds = PopupPlacement.Box(24, 100, 1056, 2300)
    private val gap = 16

    private fun place(anchor: PopupPlacement.Box, width: Int = 600, height: Int = 500) =
        PopupPlacement.place(anchor, width, height, bounds, gap)

    @Test
    fun `mit Platz darueber liegt es ueber der App, links buendig mit ihr`() {
        val spot = place(PopupPlacement.Box(100, 1500, 260, 1660))
        assertTrue(spot.above)
        assertEquals(1500 - 16 - 500, spot.y)
        assertEquals(100, spot.x)
    }

    @Test
    fun `ohne Platz darueber liegt es darunter`() {
        val spot = place(PopupPlacement.Box(100, 300, 260, 460))
        assertFalse(spot.above)
        assertEquals(460 + 16, spot.y)
    }

    @Test
    fun `App in der rechten Haelfte - das Popup endet an ihrer rechten Kante`() {
        val spot = place(PopupPlacement.Box(800, 1500, 960, 1660))
        assertEquals(960 - 600, spot.x)
    }

    @Test
    fun `ganze Zeile - links buendig`() {
        val spot = place(PopupPlacement.Box(0, 1500, 1080, 1556))
        assertEquals(24, spot.x)
    }

    @Test
    fun `nie ueber den Rand - links und rechts hineingeschoben`() {
        assertEquals(24, place(PopupPlacement.Box(0, 1500, 100, 1600)).x)
        assertEquals(1056 - 600, place(PopupPlacement.Box(1000, 1500, 1080, 1600)).x)
    }

    @Test
    fun `passt es nirgends ganz, liegt es auf der Seite mit mehr Platz, im Bereich`() {
        val anchor = PopupPlacement.Box(100, 1400, 260, 1560)
        val spot = place(anchor, height = 2000)
        assertTrue(spot.above)
        assertEquals(100, spot.y)
        val low = PopupPlacement.Box(100, 600, 260, 760)
        val below = place(low, height = 2000)
        assertFalse(below.above)
        assertTrue(below.y >= bounds.top)
    }

    @Test
    fun `Hoechsthoehe ist der Platz der groesseren Seite`() {
        val anchor = PopupPlacement.Box(100, 1400, 260, 1560)
        assertEquals(1400 - 16 - 100, PopupPlacement.maxHeight(anchor, bounds, gap))
        assertEquals(2300 - 760 - 16, PopupPlacement.maxHeight(PopupPlacement.Box(100, 600, 260, 760), bounds, gap))
        assertEquals(0, PopupPlacement.maxHeight(PopupPlacement.Box(0, 0, 1080, 2400), bounds, gap))
    }

    @Test
    fun `breiter als der Bereich - beginnt am linken Rand`() {
        assertEquals(24, place(PopupPlacement.Box(800, 1500, 960, 1660), width = 2000).x)
    }
}
