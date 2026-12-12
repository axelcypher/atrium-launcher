package de.axelcypher.atrium.settings

import de.axelcypher.atrium.core.AgendaOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** Review-Tests zu Schritt 08: Randfälle der Speicherform; IDs erfunden. Aus dem Review übernommen. */
class CalendarSettingsCodecEdgeCaseTest {
    @Test
    fun `doppelte IDs im Text werden zu einer`() {
        assertEquals(setOf(4L), CalendarSettingsCodec.decodeIds("4,4"))
    }

    @Test
    fun `nur Zahlen im gespeicherten Text, nie andere Zeichen`() {
        val text = CalendarSettingsCodec.encodeIds(setOf(Long.MAX_VALUE, 0L, 17L))
        assertEquals("0,17,${Long.MAX_VALUE}", text)
        assertFalse(text.any { it != ',' && !it.isDigit() })
    }

    @Test
    fun `ein unlesbarer Wert betrifft nur sich selbst`() {
        val values = mapOf("calendar_days" to "kaputt", "calendar_max_all_day" to 1, "calendar_max_timed" to 2, "calendar_ids" to "x")
        val decoded = CalendarSettingsCodec.decode(values)
        assertEquals(AgendaOptions(AgendaOptions.DEFAULT_DAYS, 1, 2), decoded.options)
        assertNull(decoded.calendars)
    }

    @Test
    fun `geschrieben werden immer alle vier Schluessel`() {
        assertEquals(
            setOf("calendar_days", "calendar_max_all_day", "calendar_max_timed", "calendar_ids"),
            CalendarSettingsCodec.encode(CalendarSettings(AgendaOptions(3, 1, 1), null)).keys,
        )
    }
}
