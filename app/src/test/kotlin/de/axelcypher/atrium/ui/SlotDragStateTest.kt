package de.axelcypher.atrium.ui

import androidx.compose.ui.input.pointer.PointerId
import de.axelcypher.atrium.core.AppDrag
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.HomeDrag
import de.axelcypher.atrium.core.HomeItem
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.HomeSlots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [SlotDragState] ohne Oberfläche (Schritt 16, Review-Befunde R1 und R4): Ziehen aus dem App-Menü, Ausblenden und
 * Sperren des App-Menüs, sofort gezeigtes Ablegen. Apps sind hier Paketnamen (erfundene Daten).
 */
class SlotDragStateTest {
    private fun key(app: String) = AppKey(app, ".Main", 0)

    private fun state() = SlotDragState<String> { HomeItem.App(key(it)) }

    private val finger = PointerId(1)
    private val other = PointerId(2)
    private val at = AppDrag(10f, 20f)

    @Test
    fun `Ziehen aus dem App-Menue blendet es aus und laesst nur den ziehenden Finger durch`() {
        val state = state()
        assertFalse(state.blocksMenuTouch(finger))
        assertFalse(state.blocksMenuTouch(other))

        assertTrue(state.startIncoming("org.example.a", at, finger))
        assertTrue(state.active)
        assertTrue(state.menuHidden)
        assertEquals("org.example.a", state.incomingTile)
        assertFalse(state.blocksMenuTouch(finger))
        assertTrue(state.blocksMenuTouch(other))
    }

    @Test
    fun `nach dem Ablegen bleibt das Menue ausgeblendet und nimmt nichts an, bis es zu ist`() {
        val state = state()
        state.startIncoming("org.example.a", at, finger)
        state.endIncoming()
        assertFalse(state.active)
        assertNull(state.incomingTile)
        assertNull(state.incoming)
        assertTrue(state.menuHidden)
        assertTrue(state.blocksMenuTouch(finger))
        assertTrue(state.blocksMenuTouch(other))

        state.menuClosed()
        assertFalse(state.menuHidden)
        assertFalse(state.blocksMenuTouch(other))
    }

    @Test
    fun `wieder geoeffnet nach dem Ziehen ist es zu sehen, waehrend des Ziehens nicht`() {
        val state = state()
        state.startIncoming("org.example.a", at, finger)
        state.menuOpened()
        assertTrue(state.menuHidden)

        state.endIncoming()
        state.menuOpened()
        assertFalse(state.menuHidden)
        assertFalse(state.blocksMenuTouch(other))
    }

    @Test
    fun `nur ein Ziehen zugleich - aus dem App-Menue oder von einem Platz`() {
        val state = state()
        assertTrue(state.startIncoming("org.example.a", at, finger))
        assertFalse(state.startIncoming("org.example.b", at, other))
        assertFalse(state.start(HomeDrag(HomeSlot.dock(0), 0f, 0f)))
        assertEquals("org.example.a", state.incomingTile)

        val home = state()
        assertTrue(home.start(HomeDrag(HomeSlot.dock(0), 0f, 0f)))
        assertFalse(home.startIncoming("org.example.a", at, finger))
        assertFalse(home.menuHidden)
        assertNull(home.incomingTile)
    }

    @Test
    fun `Lage des Fingers nur waehrend des Ziehens`() {
        val state = state()
        state.moveIncoming(AppDrag(1f, 2f))
        assertNull(state.incoming)
        state.startIncoming("org.example.a", at, finger)
        val moved = AppDrag(10f, 20f, 300f, 400f, dragging = true)
        state.moveIncoming(moved)
        assertEquals(moved, state.incoming)
    }

    @Test
    fun `Ende eines anderen Platzes beendet das Ziehen nicht`() {
        val state = state()
        state.start(HomeDrag(HomeSlot.dock(0), 0f, 0f))
        state.end(HomeSlot.dock(1))
        assertTrue(state.active)
        state.end(HomeSlot.dock(0))
        assertFalse(state.active)
    }

    @Test
    fun `Ablegen zeigt die App sofort, bis ein neuer Stand ankommt`() {
        val state = state()
        val apps = listOf("org.example.a", "org.example.b")
        val before = HomeSlots.EMPTY.set(HomeSlot.dock(0), key("org.example.a")).resolve(apps, ::key)
        state.placed(before, HomeSlot.dock(1), "org.example.b")
        assertEquals("org.example.b", state.shown(before)?.get(HomeSlot.dock(1)))
        assertEquals("org.example.a", state.shown(before)?.get(HomeSlot.dock(0)))

        val next = HomeSlots.EMPTY.resolve(apps, ::key)
        assertSame(next, state.shown(next))
        assertNull(state.shown(null))
    }

    @Test
    fun `Verschieben ersetzt ein gezeigtes Ablegen`() {
        val state = state()
        val apps = listOf("org.example.a", "org.example.b")
        val before = HomeSlots.EMPTY.set(HomeSlot.dock(0), key("org.example.a")).resolve(apps, ::key)
        state.placed(before, HomeSlot.dock(1), "org.example.b")
        state.moved(before, HomeSlot.dock(0), HomeSlot.dock(2))
        val shown = state.shown(before)
        assertNull(shown?.get(HomeSlot.dock(1)))
        assertNull(shown?.get(HomeSlot.dock(0)))
        assertEquals("org.example.a", shown?.get(HomeSlot.dock(2)))
    }
}
