package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Kalender-IDs aus einer Sicherung ([CalendarChoice.restore], Schritt 13): nur, was es auf dem Gerät gibt. */
class CalendarRestoreTest {
    private val device = setOf(1L, 2L, 5L, 9L)

    @Test
    fun `auf demselben Geraet bleibt die Auswahl gleich`() {
        assertEquals(setOf(2L, 5L), CalendarChoice.restore(setOf(2L, 5L), device))
        assertEquals(device, CalendarChoice.restore(device, device))
    }

    @Test
    fun `IDs, die es auf dem Geraet nicht gibt, fallen weg`() {
        assertEquals(setOf(5L), CalendarChoice.restore(setOf(5L, 17L, 40L), device))
    }

    @Test
    fun `bleibt keine ID uebrig, gilt wie in der Kalender-App`() {
        assertNull(CalendarChoice.restore(setOf(17L, 40L), device))
        assertNull(CalendarChoice.restore(setOf(1L), emptySet()))
    }

    @Test
    fun `lassen sich die Kalender nicht lesen, gilt wie in der Kalender-App`() {
        assertNull(CalendarChoice.restore(setOf(1L, 2L), null))
    }

    @Test
    fun `wie in der Kalender-App und keine Kalender bleiben, wie sie sind`() {
        assertNull(CalendarChoice.restore(null, device))
        assertNull(CalendarChoice.restore(null, null))
        assertEquals(emptySet<Long>(), CalendarChoice.restore(emptySet(), device))
        assertEquals(emptySet<Long>(), CalendarChoice.restore(emptySet(), null))
    }

    @Test
    fun `Reihenfolge der Sicherung bleibt`() {
        assertEquals(listOf(9L, 1L), CalendarChoice.restore(linkedSetOf(9L, 3L, 1L), device)?.toList())
    }
}
