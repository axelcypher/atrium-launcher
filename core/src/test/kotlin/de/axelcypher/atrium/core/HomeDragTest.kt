package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ziehen eines Symbols der Startseite ([HomeDrag], [HomeDrop]); Pixel frei gewählt, Touch-Schwelle 10. */
class HomeDragTest {
    private val slop = 10f
    private val start = HomeDrag(HomeSlot.dock(3), startX = 100f, startY = 800f)

    @Test
    fun `nach dem langen Druecken wird noch nicht gezogen`() {
        assertFalse(start.dragging)
        assertEquals(0f, start.dx)
        assertEquals(0f, start.dy)
    }

    @Test
    fun `unter der Touch-Schwelle - Loslassen oeffnet das Menue des Platzes`() {
        val drag = start.moveTo(106f, 792f, slop)
        assertFalse(drag.dragging)
        assertEquals(HomeDrop.Menu(HomeSlot.dock(3)), drag.release(HomeSlot.dock(3)))
        assertEquals(HomeDrop.Menu(HomeSlot.dock(3)), drag.release(null))
    }

    @Test
    fun `ueber der Touch-Schwelle wird gezogen - der Versatz folgt dem Finger`() {
        val drag = start.moveTo(100f, 600f, slop)
        assertTrue(drag.dragging)
        assertEquals(0f, drag.dx)
        assertEquals(-200f, drag.dy)
    }

    @Test
    fun `einmal gezogen, bleibt es ein Ziehen - kein Menue, auch zurueck an der Stelle`() {
        val back = start.moveTo(140f, 800f, slop).moveTo(100f, 800f, slop)
        assertTrue(back.dragging)
        assertEquals(HomeDrop.None, back.release(HomeSlot.dock(3)))
    }

    @Test
    fun `Loslassen ueber einem anderen Platz verschiebt, auch in die Schnellzugriffe`() {
        val drag = start.moveTo(40f, 100f, slop)
        assertEquals(HomeDrop.Move(HomeSlot.dock(3), HomeSlot.shortcut(0)), drag.release(HomeSlot.shortcut(0)))
        assertEquals(HomeDrop.Move(HomeSlot.dock(3), HomeSlot.dock(8)), drag.release(HomeSlot.dock(8)))
    }

    @Test
    fun `Loslassen ueber dem eigenen Platz oder ausserhalb aller Plaetze aendert nichts`() {
        val drag = start.moveTo(300f, 400f, slop)
        assertEquals(HomeDrop.None, drag.release(HomeSlot.dock(3)))
        assertEquals(HomeDrop.None, drag.release(null))
        assertEquals(HomeDrop.None, drag.release(HomeSlot.dock(10)))
    }

    @Test
    fun `genau auf der Schwelle ist noch kein Ziehen`() {
        assertFalse(start.moveTo(106f, 808f, slop).dragging)
        assertTrue(start.moveTo(106f, 808.1f, slop).dragging)
    }
}
