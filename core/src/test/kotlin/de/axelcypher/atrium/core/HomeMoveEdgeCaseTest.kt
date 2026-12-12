package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Review-Tests zu Schritt 12 (Ziehen auf der Startseite): Randfälle von [HomeSlots.move], [HomeSlot.previous]/[HomeSlot.next]
 * und [HomeDrag]. Aus dem Review übernommen.
 */
class HomeMoveEdgeCaseTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val notes = AppKey("org.example.notes", ".Notes", 0)
    private val camera = AppKey("org.example.camera", ".Camera", 0)

    @Test
    fun `dieselbe App auf beiden Plaetzen - Tauschen aendert nichts, das ViewModel schreibt dann nicht`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), mail).set(HomeSlot.shortcut(2), mail)
        assertEquals(slots, slots.move(HomeSlot.dock(0), HomeSlot.shortcut(2)))
    }

    @Test
    fun `Verschieben und zurueck ergibt wieder dieselben Plaetze`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(0), mail).set(HomeSlot.dock(9), notes)
        assertEquals(slots, slots.move(HomeSlot.shortcut(0), HomeSlot.dock(4)).move(HomeSlot.dock(4), HomeSlot.shortcut(0)))
    }

    @Test
    fun `Grenze Schnellzugriffe und Dock - Nach hinten vom letzten Schnellzugriff tauscht mit Dock 1`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(2), mail).set(HomeSlot.dock(0), notes)
        val from = HomeSlot.shortcut(2)
        val to = from.next!!
        val moved = slots.move(from, to)
        assertEquals(HomeItem.App(notes), moved[HomeSlot.shortcut(2)])
        assertEquals(HomeItem.App(mail), moved[HomeSlot.dock(0)])
    }

    @Test
    fun `zwoelfmal Nach hinten verschieben fuehrt vom ersten bis zum letzten Platz, die anderen ruecken je einen vor`() {
        var slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(0), mail).set(HomeSlot.shortcut(1), notes).set(HomeSlot.dock(9), camera)
        var at = HomeSlot.shortcut(0)
        while (true) {
            val next = at.next ?: break
            slots = slots.move(at, next)
            at = next
        }
        assertEquals(HomeSlot.dock(9), at)
        assertEquals(HomeItem.App(mail), slots[HomeSlot.dock(9)])
        assertEquals(HomeItem.App(notes), slots[HomeSlot.shortcut(0)])
        assertEquals(HomeItem.App(camera), slots[HomeSlot.dock(8)])
        assertEquals(3, HomeSlot.ALL.count { slots[it] != null })
    }

    @Test
    fun `ohne Ziehen oeffnet Loslassen das Menue des eigenen Platzes, egal ueber welchem Platz`() {
        val drag = HomeDrag(HomeSlot.shortcut(1), startX = 10f, startY = 10f).moveTo(12f, 11f, slop = 8f)
        assertEquals(HomeDrop.Menu(HomeSlot.shortcut(1)), drag.release(HomeSlot.dock(0)))
    }

    @Test
    fun `negativer Versatz zaehlt wie positiver fuer die Touch-Schwelle`() {
        val start = HomeDrag(HomeSlot.dock(0), startX = 100f, startY = 100f)
        assertTrue(start.moveTo(100f, 91f, slop = 8f).dragging)
        assertTrue(start.moveTo(91f, 100f, slop = 8f).dragging)
    }

    @Test
    fun `Platz ausserhalb des Bereichs als Ziel aendert nichts`() {
        val drag = HomeDrag(HomeSlot.dock(0), 0f, 0f).moveTo(100f, 100f, slop = 8f)
        assertEquals(HomeDrop.None, drag.release(HomeSlot.shortcut(3)))
        assertEquals(HomeDrop.None, drag.release(HomeSlot.dock(-1)))
        assertNull(HomeSlot.shortcut(3).next)
    }
}
