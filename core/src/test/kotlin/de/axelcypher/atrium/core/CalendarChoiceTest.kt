package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Auswahl der Kalender ([CalendarChoice]); Kalender und Konten erfunden. */
class CalendarChoiceTest {
    private val privat = DeviceCalendar(1, "Privat", "konto@example.org", visible = true)
    private val arbeit = DeviceCalendar(2, "Arbeit", "konto@example.org", visible = true)
    private val serien = DeviceCalendar(5, "Serien", "release@example.org", visible = false)
    private val feiertage = DeviceCalendar(9, "Feiertage", "Lokal", visible = true)
    private val all = listOf(privat, arbeit, serien, feiertage)

    @Test
    fun `ohne eigene Auswahl sind die sichtbaren angehakt`() {
        assertEquals(listOf(true, true, false, true), all.map { CalendarChoice.isChecked(null, it) })
    }

    @Test
    fun `mit eigener Auswahl genau die gewaehlten, auch ausgeblendete`() {
        val selection = setOf(5L, 9L)
        assertEquals(listOf(false, false, true, true), all.map { CalendarChoice.isChecked(selection, it) })
        assertTrue(all.none { CalendarChoice.isChecked(emptySet(), it) })
    }

    @Test
    fun `erster Haken beginnt bei den sichtbaren`() {
        assertEquals(setOf(1L, 9L), CalendarChoice.toggle(null, 2, all))
        assertEquals(setOf(1L, 2L, 5L, 9L), CalendarChoice.toggle(null, 5, all))
    }

    @Test
    fun `Haken setzen und wegnehmen`() {
        val one = CalendarChoice.toggle(setOf(1L), 2, all)
        assertEquals(setOf(1L, 2L), one)
        assertEquals(setOf(2L), CalendarChoice.toggle(one, 1, all))
        assertEquals(emptySet<Long>(), CalendarChoice.toggle(setOf(1L), 1, all))
    }

    @Test
    fun `neue Kalender sind bei eigener Auswahl nicht dabei`() {
        val neu = DeviceCalendar(12, "Neu", "konto@example.org", visible = true)
        val selection = setOf(1L)
        assertFalse(CalendarChoice.isChecked(selection, neu))
        assertEquals(setOf(1L, 2L), CalendarChoice.toggle(selection, 2, all + neu))
    }

    @Test
    fun `geloeschte Kalender fallen heraus`() {
        // Kalender 7 gibt es nicht mehr: Er zählt nicht und verschwindet mit der nächsten Änderung aus der Auswahl.
        assertEquals(setOf(1L, 5L), CalendarChoice.toggle(setOf(1L, 7L), 5, all))
    }

    @Test
    fun `unbekannter Kalender aendert nichts`() {
        assertNull(CalendarChoice.toggle(null, 7, all))
        assertEquals(setOf(1L, 7L), CalendarChoice.toggle(setOf(1L, 7L), 8, all))
        assertNull(CalendarChoice.toggle(null, 1, emptyList()))
    }

    @Test
    fun `sortiert nach Konto, dann Name`() {
        val klein = DeviceCalendar(3, "arbeit", "Konto@example.org", visible = true)
        val sorted = CalendarChoice.sorted(listOf(serien, feiertage, privat, klein, arbeit))
        assertEquals(listOf(2L, 3L, 1L, 9L, 5L), sorted.map { it.id })
    }
}
