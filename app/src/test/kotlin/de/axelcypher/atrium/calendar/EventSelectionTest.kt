package de.axelcypher.atrium.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bedingung der Abfrage der Termine ([eventSelection], Review 08 R1): Wahl der Kalender und Status. IDs erfunden; die
 * Spaltennamen sind die Werte der Konstanten von `CalendarContract`.
 */
class EventSelectionTest {
    private val status = "(eventStatus IS NULL OR eventStatus != 2)" +
        " AND (selfAttendeeStatus IS NULL OR selfAttendeeStatus != 2)"

    /** IDs in der Klammer von `calendar_id IN (…)`, als Menge; `null`, wenn die Bedingung nicht so beginnt. */
    private fun ids(selection: String?): Set<Long>? =
        selection?.let { Regex("""^calendar_id IN \(([0-9,]+)\) AND """).find(it) }
            ?.groupValues?.get(1)?.split(",")?.map { it.toLong() }?.toSet()

    @Test
    fun `ohne eigene Auswahl - die sichtbaren Kalender, ohne abgesagte und abgelehnte Termine`() {
        assertEquals("visible = 1 AND $status", eventSelection(null))
    }

    @Test
    fun `leere Auswahl - keine Abfrage`() {
        assertNull(eventSelection(emptySet()))
    }

    @Test
    fun `ein Kalender - genau seine ID`() {
        assertEquals("calendar_id IN (7) AND $status", eventSelection(setOf(7L)))
    }

    @Test
    fun `mehrere Kalender - alle IDs, Reihenfolge egal`() {
        val selection = eventSelection(linkedSetOf(42L, 3L, 1_000_000_007L))
        assertEquals(setOf(3L, 42L, 1_000_000_007L), ids(selection))
        assertEquals(ids(selection), ids(eventSelection(linkedSetOf(1_000_000_007L, 42L, 3L))))
        assertTrue(selection.orEmpty().endsWith(" AND $status"))
    }

    @Test
    fun `in der Liste stehen nur Ziffern und Kommas, die Sichtbarkeit zaehlt dann nicht`() {
        val selection = eventSelection((1L..50L).toSet())
        assertNotNull(selection)
        val list = selection.orEmpty().substringAfter("IN (").substringBefore(")")
        assertTrue(list.all { it.isDigit() || it == ',' })
        assertEquals(50, list.split(",").size)
        assertTrue("visible" !in selection.orEmpty())
    }

    @Test
    fun `Status sind geklammert - die Wahl der Kalender gilt fuer beide`() {
        // Ohne Klammern bände „OR“ schwächer als „AND“, und abgesagte Termine aus fremden Kalendern kämen durch.
        val selection = eventSelection(setOf(5L)).orEmpty()
        assertEquals(2, Regex("""\(\w+ IS NULL OR \w+ != \d+\)""").findAll(selection).count())
    }
}
