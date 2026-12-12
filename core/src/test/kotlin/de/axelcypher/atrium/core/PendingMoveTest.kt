package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verschiebung, die die Startseite sofort zeigt ([HomeApps.moved], [PendingMove], Schritt 12, Review R3): kein
 * Zurückspringen nach dem Loslassen, und jeder neue Stand ersetzt die Vorschau. Apps erfunden (`org.example.*`).
 */
class PendingMoveTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val notes = AppKey("org.example.notes", ".Notes", 0)
    private val camera = AppKey("org.example.camera", ".Camera", 0)

    private val slots = HomeSlots.EMPTY
        .set(HomeSlot.shortcut(0), mail)
        .set(HomeSlot.dock(2), notes)
        .set(HomeSlot.dock(7), camera)

    /** Wie das ViewModel: Plätze gegen die App-Liste aufgelöst, die App ist ihr eigener Schlüssel. */
    private fun HomeSlots.home(apps: List<AppKey> = listOf(mail, notes, camera)) = resolve(apps) { it }

    @Test
    fun `moved auf einen leeren Platz - gleich dem neu aufgeloesten Stand`() {
        val home = slots.home()
        val moved = home.moved(HomeSlot.shortcut(0), HomeSlot.dock(4))
        assertEquals(slots.move(HomeSlot.shortcut(0), HomeSlot.dock(4)).home(), moved)
        assertNull(moved[HomeSlot.shortcut(0)])
        assertEquals(mail, moved[HomeSlot.dock(4)])
    }

    @Test
    fun `moved auf einen belegten Platz - beide tauschen, gleich dem neu aufgeloesten Stand`() {
        val home = slots.home()
        val moved = home.moved(HomeSlot.dock(2), HomeSlot.dock(7))
        assertEquals(slots.move(HomeSlot.dock(2), HomeSlot.dock(7)).home(), moved)
        assertEquals(camera, moved[HomeSlot.dock(2)])
        assertEquals(notes, moved[HomeSlot.dock(7)])
    }

    @Test
    fun `moved mit einer fehlenden App - sie bleibt fehlend, der Platz aber belegt`() {
        // Die Kamera ist gerade nicht installiert: Ihr Platz sieht leer aus und ist doch belegt.
        val home = slots.home(listOf(mail, notes))
        val moved = home.moved(HomeSlot.dock(2), HomeSlot.dock(7))
        assertEquals(slots.move(HomeSlot.dock(2), HomeSlot.dock(7)).home(listOf(mail, notes)), moved)
        assertNull(moved[HomeSlot.dock(2)])
        assertTrue(moved.isAssigned(HomeSlot.dock(2)))
        assertEquals(notes, moved[HomeSlot.dock(7)])
    }

    @Test
    fun `moved ohne Wirkung - derselbe Stand`() {
        val home = slots.home()
        assertSame(home, home.moved(HomeSlot.dock(2), HomeSlot.dock(2)))
        assertSame(home, home.moved(HomeSlot.dock(0), HomeSlot.dock(1)))
        assertSame(home, home.moved(HomeSlot.dock(2), HomeSlot.dock(10)))
    }

    @Test
    fun `bis die neue Belegung ankommt - die Vorschau zeigt den Stand schon verschoben`() {
        val before = slots.home()
        val pending = PendingMove(before, HomeSlot.dock(2), HomeSlot.shortcut(1))
        val shown = pending.shown(before)
        assertEquals(notes, shown?.get(HomeSlot.shortcut(1)))
        assertNull(shown?.get(HomeSlot.dock(2)))
    }

    @Test
    fun `die neue Belegung ist da - sie gilt, ohne ein zweites Mal zu verschieben`() {
        val before = slots.home()
        val pending = PendingMove(before, HomeSlot.dock(2), HomeSlot.dock(7))
        val arrived = slots.move(HomeSlot.dock(2), HomeSlot.dock(7)).home()
        assertSame(arrived, pending.shown(arrived))
    }

    @Test
    fun `spaeterer Stand gleich dem alten - keine Vorschau mehr (gleicher Wert, neue Instanz)`() {
        // Verschoben und über Bedienungshilfen zurückgeschoben, bevor die Vorschau vergessen ist.
        val before = slots.home()
        val pending = PendingMove(before, HomeSlot.dock(2), HomeSlot.dock(7))
        val back = slots.home()
        assertEquals(before, back)
        assertSame(back, pending.shown(back))
    }

    @Test
    fun `andere Aenderung kommt zuerst an - sie gilt, die Vorschau entfaellt`() {
        val before = slots.home()
        val pending = PendingMove(before, HomeSlot.dock(2), HomeSlot.dock(7))
        val other = slots.home(listOf(mail, notes))
        assertSame(other, pending.shown(other))
    }

    @Test
    fun `ohne Plaetze - nichts`() {
        val pending = PendingMove(slots.home(), HomeSlot.dock(2), HomeSlot.dock(7))
        assertNull(pending.shown<AppKey>(null))
    }
}
