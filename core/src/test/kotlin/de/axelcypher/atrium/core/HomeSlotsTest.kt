package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plätze der Startseite ([HomeSlot], [HomeSlots], [HomeApps]). */
class HomeSlotsTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val notes = AppKey("org.example.notes", ".Notes", 0)
    private val workMail = AppKey("org.example.mail", "org.example.mail.Main", 10)

    @Test
    fun `drei Schnellzugriffe und zehn Dock-Plaetze in fester Reihenfolge`() {
        assertEquals(13, HomeSlot.ALL.size)
        assertEquals(HomeSlot.ALL.size, HomeSlot.ALL.toSet().size)
        assertEquals((0..2).map(HomeSlot::shortcut) + (0..9).map(HomeSlot::dock), HomeSlot.ALL)
        assertTrue(HomeSlot.ALL.all { it.exists })
        assertEquals(HomeSlot.Group.DOCK.size, 2 * HomeSlot.DOCK_COLUMNS)
    }

    @Test
    fun `anfangs sind alle Plaetze leer`() {
        HomeSlot.ALL.forEach { assertNull(HomeSlots.EMPTY[it]) }
    }

    @Test
    fun `Setzen belegt genau einen Platz`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(7), mail)
        assertEquals(mail, slots[HomeSlot.dock(7)])
        HomeSlot.ALL.filter { it != HomeSlot.dock(7) }.forEach { assertNull(slots[it]) }
        // Unveränderlich: das Original bleibt leer.
        assertNull(HomeSlots.EMPTY[HomeSlot.dock(7)])
    }

    @Test
    fun `Setzen ersetzt die bisherige App`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(0), mail).set(HomeSlot.shortcut(0), notes)
        assertEquals(notes, slots[HomeSlot.shortcut(0)])
    }

    @Test
    fun `dieselbe App darf auf mehreren Plaetzen liegen`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(1), mail).set(HomeSlot.dock(0), mail).set(HomeSlot.dock(9), mail)
        assertEquals(listOf(mail, mail, mail), listOf(HomeSlot.shortcut(1), HomeSlot.dock(0), HomeSlot.dock(9)).map { slots[it] })
    }

    @Test
    fun `Schnellzugriff und Dock mit gleicher Nummer sind verschiedene Plaetze`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(2), mail)
        assertNull(slots[HomeSlot.dock(2)])
    }

    @Test
    fun `Leeren nimmt nur diesen Platz`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(3), mail).set(HomeSlot.dock(4), notes)
        val cleared = slots.clear(HomeSlot.dock(3))
        assertNull(cleared[HomeSlot.dock(3)])
        assertEquals(notes, cleared[HomeSlot.dock(4)])
        assertEquals(mail, slots[HomeSlot.dock(3)])
    }

    @Test
    fun `Leeren eines leeren Platzes aendert nichts`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(3), mail)
        assertSame(slots, slots.clear(HomeSlot.dock(4)))
    }

    @Test
    fun `Plaetze ausserhalb des Bereichs werfen nicht und aendern nichts`() {
        val outside = listOf(
            HomeSlot.shortcut(-1),
            HomeSlot.shortcut(3),
            HomeSlot.dock(-1),
            HomeSlot.dock(10),
            HomeSlot.dock(Int.MAX_VALUE),
        )
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), mail)
        outside.forEach { slot ->
            assertFalse(slot.exists)
            assertSame(slots, slots.set(slot, notes))
            assertSame(slots, slots.clear(slot))
            assertNull(slots[slot])
        }
        assertEquals(HomeSlots.EMPTY, HomeSlots.of(outside.associateWith { notes }))
    }

    @Test
    fun `Gleichheit nach Inhalt`() {
        val a = HomeSlots.EMPTY.set(HomeSlot.dock(1), mail).set(HomeSlot.shortcut(0), notes)
        val b = HomeSlots.of(mapOf(HomeSlot.shortcut(0) to notes, HomeSlot.dock(1) to mail))
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(HomeSlots.EMPTY, a.clear(HomeSlot.dock(1)).clear(HomeSlot.shortcut(0)))
    }

    @Test
    fun `Aufloesen findet die Apps der Plaetze`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(0), mail).set(HomeSlot.dock(5), workMail)
        val apps = listOf("Notizen" to notes, "Mail" to mail, "Mail Arbeit" to workMail)
        val home = slots.resolve(apps) { it.second }
        assertEquals("Mail", home[HomeSlot.shortcut(0)]?.first)
        assertEquals("Mail Arbeit", home[HomeSlot.dock(5)]?.first)
        assertNull(home[HomeSlot.dock(0)])
        assertFalse(home.isAssigned(HomeSlot.dock(0)))
        assertSame(slots, home.slots)
    }

    @Test
    fun `fehlende App sieht leer aus, der Platz bleibt belegt`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(2), mail).set(HomeSlot.dock(3), notes)
        val withoutMail = slots.resolve(listOf(notes)) { it }
        assertNull(withoutMail[HomeSlot.dock(2)])
        assertTrue(withoutMail.isAssigned(HomeSlot.dock(2)))
        assertEquals(notes, withoutMail[HomeSlot.dock(3)])
        // Kommt die App zurück (z. B. nach einem Update), steht sie wieder da.
        assertEquals(mail, slots.resolve(listOf(notes, mail)) { it }[HomeSlot.dock(2)])
    }

    @Test
    fun `gleiche App in anderem Profil ist eine andere App`() {
        val home = HomeSlots.EMPTY.set(HomeSlot.dock(0), workMail).resolve(listOf(mail)) { it }
        assertNull(home[HomeSlot.dock(0)])
        assertTrue(home.isAssigned(HomeSlot.dock(0)))
    }

    @Test
    fun `Aufloesen ohne Apps oder ohne Belegung`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(1), mail)
        val noApps = slots.resolve(emptyList<AppKey>()) { it }
        assertTrue(noApps.apps.isEmpty())
        assertTrue(noApps.isAssigned(HomeSlot.shortcut(1)))
        val empty = HomeSlots.EMPTY.resolve(listOf(mail)) { it }
        HomeSlot.ALL.forEach {
            assertNull(empty[it])
            assertFalse(empty.isAssigned(it))
        }
    }
}
