package de.axelcypher.atrium.settings

import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.HomeItem
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.HomeSlots
import de.axelcypher.atrium.core.HomeSlotsJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Speicherform der Plätze in den SharedPreferences ([HomeStore.decode], [HomeStore.encode], Review 17 R4): Übergang von
 * der alten Form (nur Apps, bis Schritt 16) zur neuen, kaputte Werte und dieselbe Speicherform für Speichern und
 * Sicherung (Review 13 R2). Apps und Verknüpfungen erfunden.
 */
class HomeStoreCodecTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val notes = AppKey("org.example.notes", "org.example.notes.Main", 10)
    private val call = HomeItem.Shortcut("org.example.contacts", "call-1", 0)

    @Test
    fun `alte Form liest sich unveraendert`() {
        val values = mapOf("shortcut_0" to mail.toString(), "dock_9" to notes.toString())
        val expected = HomeSlots.EMPTY.set(HomeSlot.shortcut(0), mail).set(HomeSlot.dock(9), notes)
        assertEquals(expected, HomeStore.decode(values))
        assertFalse(HomeStore.unreadable(values))
    }

    @Test
    fun `alte Form, kaputte Werte kosten nur ihren Platz`() {
        val values = mapOf(
            "shortcut_0" to mail.toString(),
            "shortcut_1" to 7,
            "dock_0" to "kaputt",
            "dock_12" to notes.toString(),
            "fremd" to notes.toString(),
        )
        assertEquals(HomeSlots.EMPTY.set(HomeSlot.shortcut(0), mail), HomeStore.decode(values))
    }

    @Test
    fun `neue Form gilt vor der alten, auch wenn beide da sind`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(2), call).set(HomeSlot.shortcut(1), mail)
        val values = HomeStore.encode(slots) + ("dock_0" to notes.toString())
        assertEquals(slots, HomeStore.decode(values))
    }

    @Test
    fun `Schreiben ergibt nur die neue Form unter slots`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(2), call)
        val values = HomeStore.encode(slots)
        assertEquals(setOf("slots"), values.keys)
        assertEquals(HomeSlotsJson.encode(slots), values["slots"])
    }

    @Test
    fun `hin und zurueck bleibt gleich`() {
        val slots = HomeSlots.EMPTY
            .set(HomeSlot.shortcut(0), mail)
            .set(HomeSlot.dock(3), call)
            .set(HomeSlot.dock(9), notes)
        assertEquals(slots, HomeStore.decode(HomeStore.encode(slots)))
        assertEquals(HomeSlots.EMPTY, HomeStore.decode(HomeStore.encode(HomeSlots.EMPTY)))
    }

    @Test
    fun `ganz unlesbare neue Form ergibt leere Plaetze und gilt als unlesbar`() {
        for (bad in listOf<Any>("kein json", "[]", """{"version":99,"slots":{}}""", 42, true)) {
            val values = mapOf("slots" to bad, "dock_0" to mail.toString())
            assertEquals(bad.toString(), HomeSlots.EMPTY, HomeStore.decode(values))
            assertTrue(bad.toString(), HomeStore.unreadable(values))
        }
    }

    @Test
    fun `ohne Werte sind alle Plaetze leer`() {
        assertEquals(HomeSlots.EMPTY, HomeStore.decode(emptyMap<String, Any>()))
        assertFalse(HomeStore.unreadable(emptyMap<String, Any>()))
    }

    @Test
    fun `aufgehobener unlesbarer Text stoert nicht`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(1), mail)
        val values = HomeStore.encode(slots) + ("slots_unreadable" to "kein json")
        assertEquals(slots, HomeStore.decode(values))
        assertFalse(HomeStore.unreadable(values))
    }
}
