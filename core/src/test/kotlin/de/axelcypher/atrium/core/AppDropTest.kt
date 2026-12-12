package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * App aus dem App-Menü auf die Startseite legen ([AppDrag], [HomeApps.placed], [PendingPlace], Schritt 16): welcher
 * Platz, ein belegter wird ersetzt, Abbrechen ändert nichts. Pixel frei gewählt, Touch-Schwelle 10; Apps erfunden.
 */
class AppDropTest {
    private val slop = 10f
    private val start = AppDrag(startX = 300f, startY = 900f)

    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val notes = AppKey("org.example.notes", ".Notes", 0)
    private val camera = AppKey("org.example.camera", ".Camera", 0)

    private val slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(0), mail).set(HomeSlot.dock(2), notes)

    /** Wie das ViewModel: Plätze gegen die App-Liste aufgelöst, die App ist ihr eigener Schlüssel. */
    private fun HomeSlots.home(apps: List<AppKey> = listOf(mail, notes, camera)) = resolve(apps) { it }

    @Test
    fun `ohne Ziehen legt Loslassen nichts ab - das Popup bleibt`() {
        val held = start.moveTo(306f, 894f, slop)
        assertFalse(held.dragging)
        assertNull(held.release(HomeSlot.dock(0)))
        assertNull(held.release(null))
    }

    @Test
    fun `gezogen - Loslassen ueber einem Platz legt dort ab`() {
        val drag = start.moveTo(300f, 600f, slop)
        assertTrue(drag.dragging)
        assertEquals(HomeSlot.dock(4), drag.release(HomeSlot.dock(4)))
    }

    @Test
    fun `jeder der 13 Plaetze ist ein Ziel`() {
        val drag = start.moveTo(0f, 0f, slop)
        HomeSlot.ALL.forEach { assertEquals(it, drag.release(it)) }
        assertEquals(13, HomeSlot.ALL.size)
    }

    @Test
    fun `gezogen - Loslassen ausserhalb aller Plaetze aendert nichts`() {
        assertNull(start.moveTo(300f, 600f, slop).release(null))
    }

    @Test
    fun `einen Platz, den es nicht gibt, gibt es auch als Ziel nicht`() {
        assertNull(start.moveTo(300f, 600f, slop).release(HomeSlot.dock(10)))
        assertNull(start.moveTo(300f, 600f, slop).release(HomeSlot.shortcut(-1)))
    }

    @Test
    fun `einmal gezogen, bleibt es ein Ziehen, auch zurueck an der Stelle`() {
        val back = start.moveTo(340f, 900f, slop).moveTo(300f, 900f, slop)
        assertTrue(back.dragging)
        assertEquals(HomeSlot.shortcut(2), back.release(HomeSlot.shortcut(2)))
    }

    @Test
    fun `genau auf der Touch-Schwelle wird noch nicht gezogen`() {
        assertFalse(start.moveTo(310f, 900f, slop).dragging)
        assertTrue(start.moveTo(310.5f, 900f, slop).dragging)
    }

    @Test
    fun `ablegen auf einem leeren Platz - gleich dem neu aufgeloesten Stand`() {
        val placed = slots.home().placed(HomeSlot.dock(5), HomeItem.App(camera), camera)
        assertEquals(slots.set(HomeSlot.dock(5), camera).home(), placed)
        assertEquals(camera, placed[HomeSlot.dock(5)])
        assertEquals(mail, placed[HomeSlot.shortcut(0)])
    }

    @Test
    fun `ablegen auf einem belegten Platz ersetzt dessen App`() {
        val placed = slots.home().placed(HomeSlot.dock(2), HomeItem.App(camera), camera)
        assertEquals(slots.set(HomeSlot.dock(2), camera).home(), placed)
        assertEquals(camera, placed[HomeSlot.dock(2)])
        assertEquals(HomeItem.App(camera), placed.slots[HomeSlot.dock(2)])
    }

    @Test
    fun `ablegen auf einem Platz, dessen App fehlt, ersetzt sie`() {
        val home = slots.home(apps = listOf(mail, camera))
        assertNull(home[HomeSlot.dock(2)])
        assertTrue(home.isAssigned(HomeSlot.dock(2)))
        val placed = home.placed(HomeSlot.dock(2), HomeItem.App(camera), camera)
        assertEquals(slots.set(HomeSlot.dock(2), camera).home(apps = listOf(mail, camera)), placed)
    }

    @Test
    fun `dieselbe App darf zusaetzlich auf einen zweiten Platz`() {
        val placed = slots.home().placed(HomeSlot.dock(9), HomeItem.App(mail), mail)
        assertEquals(mail, placed[HomeSlot.shortcut(0)])
        assertEquals(mail, placed[HomeSlot.dock(9)])
    }

    @Test
    fun `ablegen auf einem Platz, den es nicht gibt, aendert nichts`() {
        val home = slots.home()
        assertSame(home, home.placed(HomeSlot.dock(10), HomeItem.App(camera), camera))
    }

    @Test
    fun `Vorschau zeigt die abgelegte App, bis ein neuer Stand ankommt`() {
        val before = slots.home()
        val pending = PendingPlace(before, HomeSlot.dock(5), HomeItem.App(camera), camera)
        assertEquals(camera, pending.shown(before)?.get(HomeSlot.dock(5)))
        // Der neue Stand ersetzt die Vorschau, auch wenn er gleich aussieht (andere Instanz).
        val after = slots.set(HomeSlot.dock(5), camera).home()
        assertSame(after, pending.shown(after))
        val unrelated = slots.home()
        assertNotSame(before, unrelated)
        assertSame(unrelated, pending.shown(unrelated))
        assertNull(pending.shown(null))
    }
}
