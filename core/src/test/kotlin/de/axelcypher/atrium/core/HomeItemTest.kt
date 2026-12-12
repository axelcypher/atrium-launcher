package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Plätze mit Apps und Verknüpfungen ([HomeItem], Schritt 17): Setzen, Leeren, Verschieben, Auflösen, Ablegen und welche
 * Verknüpfungen danach abgeheftet werden. Pakete und Kennungen erfunden.
 */
class HomeItemTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val notes = AppKey("org.example.notes", ".Notes", 0)
    private val page = HomeItem.Shortcut("org.example.browser", "page-42", 0)
    private val contact = HomeItem.Shortcut("org.example.contacts", "contact/7#a", 0)
    private val workPage = HomeItem.Shortcut("org.example.browser", "page-42", 10)

    /** Was ein Platz in diesen Tests zeigt: der Name der App bzw. der Verknüpfung. */
    private val shown = mapOf(HomeItem.App(mail) to "Mail", HomeItem.App(notes) to "Notizen", page to "Seite", contact to "Kontakt")

    private fun HomeSlots.home(present: Map<HomeItem, String> = shown) = resolve { present[it] }

    @Test
    fun `Verknuepfung braucht Paket, Kennung und gueltiges Profil`() {
        assertThrows(IllegalArgumentException::class.java) { HomeItem.Shortcut(" ", "id", 0) }
        assertThrows(IllegalArgumentException::class.java) { HomeItem.Shortcut("org.example.a", "", 0) }
        assertThrows(IllegalArgumentException::class.java) { HomeItem.Shortcut("org.example.a", "id", -1) }
        // Jedes Zeichen in der Kennung ist erlaubt, auch Leerzeichen, „/“ und „#“.
        assertEquals(" /#ä\"", HomeItem.Shortcut("org.example.a", " /#ä\"", 0).id)
    }

    @Test
    fun `Textform einer Verknuepfung nennt die Kennung nicht`() {
        val text = HomeItem.Shortcut("org.example.contacts", "Kontakt Erika Beispiel", 10).toString()
        assertFalse(text.contains("Erika"))
        assertTrue(text.contains("org.example.contacts"))
    }

    @Test
    fun `gleiche Kennung in anderem Paket oder Profil ist eine andere Verknuepfung`() {
        assertFalse(page == workPage)
        assertFalse(page == HomeItem.Shortcut("org.example.other", "page-42", 0))
        assertEquals(page, HomeItem.Shortcut("org.example.browser", "page-42", 0))
    }

    @Test
    fun `Setzen, Leeren und Verschieben gelten fuer Verknuepfungen wie fuer Apps`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), mail).set(HomeSlot.dock(1), page)
        assertEquals(page, slots[HomeSlot.dock(1)])
        assertEquals(HomeItem.App(mail), slots[HomeSlot.dock(0)])
        val swapped = slots.move(HomeSlot.dock(1), HomeSlot.dock(0))
        assertEquals(page, swapped[HomeSlot.dock(0)])
        assertEquals(HomeItem.App(mail), swapped[HomeSlot.dock(1)])
        val moved = slots.move(HomeSlot.dock(1), HomeSlot.shortcut(2))
        assertEquals(page, moved[HomeSlot.shortcut(2)])
        assertNull(moved[HomeSlot.dock(1)])
        assertEquals(HomeSlots.EMPTY.set(HomeSlot.dock(0), mail), slots.clear(HomeSlot.dock(1)))
        // Eine Verknüpfung ersetzt eine App und umgekehrt.
        assertEquals(contact, slots.set(HomeSlot.dock(0), contact)[HomeSlot.dock(0)])
        assertEquals(HomeItem.App(notes), slots.set(HomeSlot.dock(1), notes)[HomeSlot.dock(1)])
    }

    @Test
    fun `dieselbe Verknuepfung erneut setzen aendert nichts`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(3), page)
        assertSame(slots, slots.set(HomeSlot.dock(3), HomeItem.Shortcut("org.example.browser", "page-42", 0)))
        assertSame(slots, slots.set(HomeSlot.dock(10), contact))
    }

    @Test
    fun `Aufloesen zeigt vorhandene Verknuepfungen, fehlende sehen leer aus und bleiben belegt`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), mail).set(HomeSlot.dock(1), page).set(HomeSlot.dock(2), contact)
        val home = slots.home(shown - contact)
        assertEquals("Mail", home[HomeSlot.dock(0)])
        assertEquals("Seite", home[HomeSlot.dock(1)])
        assertNull(home[HomeSlot.dock(2)])
        assertTrue(home.isAssigned(HomeSlot.dock(2)))
        // Kommt sie zurück (wieder aktiviert), steht sie wieder da.
        assertEquals("Kontakt", slots.home()[HomeSlot.dock(2)])
    }

    @Test
    fun `Aufloesen nur gegen Apps zeigt Verknuepfungen als leer`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), mail).set(HomeSlot.dock(1), page)
        val home = slots.resolve(listOf(mail, notes)) { it }
        assertEquals(mail, home[HomeSlot.dock(0)])
        assertNull(home[HomeSlot.dock(1)])
        assertTrue(home.isAssigned(HomeSlot.dock(1)))
    }

    @Test
    fun `Verknuepfungen der Plaetze, jede einmal`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), page).set(HomeSlot.dock(5), page).set(HomeSlot.shortcut(0), contact)
            .set(HomeSlot.dock(1), mail)
        assertEquals(setOf(page, contact), slots.shortcuts)
        assertTrue(HomeSlots.EMPTY.set(HomeSlot.dock(0), mail).shortcuts.isEmpty())
    }

    @Test
    fun `Leeren heftet ab, wenn kein anderer Platz die Verknuepfung traegt`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), page).set(HomeSlot.dock(5), page).set(HomeSlot.dock(2), contact)
        val once = slots.clear(HomeSlot.dock(0))
        assertTrue(slots.droppedShortcuts(once).isEmpty())
        assertEquals(setOf(page), once.droppedShortcuts(once.clear(HomeSlot.dock(5))))
        assertEquals(setOf(contact), slots.droppedShortcuts(slots.clear(HomeSlot.dock(2))))
    }

    @Test
    fun `Ersetzen durch Ablegen heftet die verdraengte Verknuepfung ab`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(2), contact)
        assertEquals(setOf(contact), slots.droppedShortcuts(slots.set(HomeSlot.dock(2), mail)))
        assertEquals(setOf(contact), slots.droppedShortcuts(slots.set(HomeSlot.dock(2), page)))
        assertTrue(slots.droppedShortcuts(slots.set(HomeSlot.dock(3), page)).isEmpty())
    }

    @Test
    fun `Verschieben und Tauschen heften nichts ab`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), page).set(HomeSlot.dock(1), contact).set(HomeSlot.dock(2), mail)
        assertTrue(slots.droppedShortcuts(slots.move(HomeSlot.dock(0), HomeSlot.dock(1))).isEmpty())
        assertTrue(slots.droppedShortcuts(slots.move(HomeSlot.dock(0), HomeSlot.dock(9))).isEmpty())
        assertTrue(slots.droppedShortcuts(slots.move(HomeSlot.dock(2), HomeSlot.dock(0))).isEmpty())
    }

    @Test
    fun `Ablegen einer Verknuepfung gleicht dem neu aufgeloesten Stand`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), mail).set(HomeSlot.dock(1), contact)
        HomeSlot.ALL.forEach { slot ->
            assertEquals(slots.set(slot, page).home(), slots.home().placed(slot, page, "Seite"))
        }
        // Auch über einer App oder einer Verknüpfung, die gerade fehlt.
        val missing = slots.home(shown - contact)
        assertEquals(slots.set(HomeSlot.dock(1), page).home(shown - contact), missing.placed(HomeSlot.dock(1), page, "Seite"))
        assertSame(missing, missing.placed(HomeSlot.dock(10), page, "Seite"))
    }

    @Test
    fun `Vorschau zeigt die abgelegte Verknuepfung, bis ein neuer Stand ankommt`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), mail)
        val before = slots.home()
        val pending = PendingPlace(before, HomeSlot.dock(4), page, "Seite")
        assertEquals("Seite", pending.shown(before)?.get(HomeSlot.dock(4)))
        assertEquals(page, pending.shown(before)?.slots?.get(HomeSlot.dock(4)))
        val after = slots.set(HomeSlot.dock(4), page).home()
        assertNotSame(before, after)
        assertSame(after, pending.shown(after))
    }

    @Test
    fun `Ziehen verschiebt eine Verknuepfung wie eine App`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(0), page).set(HomeSlot.dock(4), mail)
        val home = slots.home()
        assertEquals(slots.move(HomeSlot.shortcut(0), HomeSlot.dock(4)).home(), home.moved(HomeSlot.shortcut(0), HomeSlot.dock(4)))
        val drop = HomeDrag(HomeSlot.shortcut(0), 0f, 0f).moveTo(100f, 0f, 10f).release(HomeSlot.dock(4))
        assertEquals(HomeDrop.Move(HomeSlot.shortcut(0), HomeSlot.dock(4)), drop)
    }

    @Test
    fun `Anheften behaelt die uebrigen Kennungen des Pakets`() {
        assertEquals(listOf("a", "b", "c"), ShortcutPins.pin(listOf("a", "b"), "c"))
        assertEquals(listOf("c"), ShortcutPins.pin(emptyList(), "c"))
        assertNull(ShortcutPins.pin(listOf("a", "c"), "c"))
        // Doppelte Kennungen aus dem System kommen nur einmal zurück.
        assertEquals(listOf("a", "c"), ShortcutPins.pin(listOf("a", "a"), "c"))
    }

    @Test
    fun `Abheften nimmt nur diese Kennung`() {
        assertEquals(listOf("a", "c"), ShortcutPins.unpin(listOf("a", "b", "c"), "b"))
        assertEquals(emptyList<String>(), ShortcutPins.unpin(listOf("b"), "b"))
        assertNull(ShortcutPins.unpin(listOf("a"), "b"))
        assertEquals(listOf("a"), ShortcutPins.unpin(listOf("a", "b", "b"), "b"))
    }
}
