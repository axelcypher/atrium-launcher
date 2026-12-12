package de.axelcypher.atrium.settings

import de.axelcypher.atrium.core.AgendaOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Speicherform der Kalender-Einstellungen ([CalendarSettingsCodec]); IDs erfunden. */
class CalendarSettingsCodecTest {
    @Test
    fun `ohne gespeicherte Werte gilt der Standard`() {
        assertEquals(CalendarSettings(AgendaOptions.DEFAULT, null), CalendarSettingsCodec.decode(emptyMap<String, Any?>()))
    }

    @Test
    fun `fremde Schluessel stoeren nicht`() {
        val values = mapOf("menu_layout" to "rail-left", "calendar_asked" to true)
        assertEquals(CalendarSettings(), CalendarSettingsCodec.decode(values))
    }

    @Test
    fun `gespeicherte Werte werden gelesen`() {
        val values = mapOf(
            "calendar_days" to 14,
            "calendar_max_all_day" to 0,
            "calendar_max_timed" to 10,
            "calendar_ids" to "3,12,7",
        )
        assertEquals(CalendarSettings(AgendaOptions(14, 0, 10), setOf(3L, 7L, 12L)), CalendarSettingsCodec.decode(values))
    }

    @Test
    fun `hin und zurueck bleibt gleich`() {
        val settings = listOf(
            CalendarSettings(),
            CalendarSettings(AgendaOptions(1, 0, 0), emptySet()),
            CalendarSettings(AgendaOptions(31, 10, 10), setOf(42L, 1L, Long.MAX_VALUE)),
        )
        for (value in settings) assertEquals(value, CalendarSettingsCodec.decode(CalendarSettingsCodec.encode(value)))
    }

    @Test
    fun `geschrieben werden nur Zahlen und IDs`() {
        val encoded = CalendarSettingsCodec.encode(CalendarSettings(AgendaOptions(10, 2, 4), setOf(9L, 2L)))
        assertEquals(
            mapOf("calendar_days" to 10, "calendar_max_all_day" to 2, "calendar_max_timed" to 4, "calendar_ids" to "2,9"),
            encoded,
        )
    }

    @Test
    fun `wie in der Kalender-App entfernt den Schluessel`() {
        val encoded = CalendarSettingsCodec.encode(CalendarSettings())
        assertEquals(true, encoded.containsKey("calendar_ids"))
        assertNull(encoded["calendar_ids"])
    }

    @Test
    fun `leere Auswahl ist leerer Text`() {
        assertEquals("", CalendarSettingsCodec.encodeIds(emptySet()))
        assertEquals(emptySet<Long>(), CalendarSettingsCodec.decodeIds(""))
    }

    @Test
    fun `unlesbare Werte gelten als Standard`() {
        val values = mapOf(
            "calendar_days" to "14",
            "calendar_max_all_day" to 2L,
            "calendar_max_timed" to null,
            "calendar_ids" to 5,
        )
        assertEquals(CalendarSettings(), CalendarSettingsCodec.decode(values))
    }

    @Test
    fun `kaputter Text der IDs gilt als wie in der Kalender-App`() {
        for (text in listOf("1,,2", "1;2", "a", ",", " 1", "1,2,", "99999999999999999999")) {
            assertNull(text, CalendarSettingsCodec.decodeIds(text))
            assertNull(text, CalendarSettingsCodec.decode(mapOf("calendar_ids" to text)).calendars)
        }
    }

    @Test
    fun `Zahlen ausserhalb der Grenzen werden gezogen`() {
        val values = mapOf("calendar_days" to 0, "calendar_max_all_day" to 99, "calendar_max_timed" to -3)
        assertEquals(AgendaOptions(1, 10, 0), CalendarSettingsCodec.decode(values).options)
    }
}
