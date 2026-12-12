package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Review-Tests zu Schritt 08: Randfälle von [AgendaOptions], [Agenda.of] mit Optionen und [CalendarChoice]. Alle Termine,
 * Kalender und Konten erfunden (example.org). Aus dem Review übernommen.
 */
class SettingsEdgeCaseTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    @Test
    fun `extreme Werte werden gezogen`() {
        val low = AgendaOptions(Int.MIN_VALUE, Int.MIN_VALUE, Int.MIN_VALUE)
        assertEquals(AgendaOptions(AgendaOptions.MIN_DAYS, AgendaOptions.MIN_COUNT, AgendaOptions.MIN_COUNT), low)
        val high = AgendaOptions(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE)
        assertEquals(AgendaOptions(AgendaOptions.MAX_DAYS, AgendaOptions.MAX_COUNT, AgendaOptions.MAX_COUNT), high)
    }

    @Test
    fun `Schritt um eins an der Grenze bleibt an der Grenze`() {
        // Wie die Oberfläche rechnet: value ± 1; auch ohne ausgegrauten Knopf entsteht kein ungültiger Wert.
        val max = AgendaOptions(days = AgendaOptions.MAX_DAYS)
        assertEquals(AgendaOptions.MAX_DAYS, max.copy(days = max.days + 1).days)
        val min = AgendaOptions(maxTimed = 0)
        assertEquals(0, min.copy(maxTimed = min.maxTimed - 1).maxTimed)
    }

    @Test
    fun `Ende des Zeitraums ueber die Sommerzeit-Umstellung, Ortszeit Mitternacht`() {
        // Heute 10.03.2027 in Berlin, 31 Tage: letzter Tag 09.04.2027, Umstellung am 28.03.2027 liegt dazwischen.
        val now = LocalDateTime.of(2027, 3, 10, 12, 0).atZone(berlin)
        fun timed(title: String, start: LocalDateTime) =
            AgendaEntry.Timed(title, start.atZone(berlin), start.plusHours(1).atZone(berlin))
        val entries = listOf(
            timed("Spät am letzten Tag", LocalDateTime.of(2027, 4, 9, 23, 59)),
            timed("Mitternacht danach", LocalDateTime.of(2027, 4, 10, 0, 0)),
            AgendaEntry.AllDay("Letzter Tag", LocalDate.of(2027, 4, 9), LocalDate.of(2027, 4, 10)),
            AgendaEntry.AllDay("Tag danach", LocalDate.of(2027, 4, 10), LocalDate.of(2027, 4, 11)),
        )
        val result = Agenda.of(entries, now, AgendaOptions(days = 31)) { it }
        assertEquals(listOf("Spät am letzten Tag"), result.timed.map { it.title })
        assertEquals(listOf("Letzter Tag"), result.allDay.map { it.title })
    }

    @Test
    fun `kuerzerer Zeitraum aus laenger gelesenen Terminen ist sofort richtig`() {
        // Das ViewModel rechnet nach einer Änderung erst mit den alten Terminen; bei kürzerem Zeitraum sind sie eine
        // Obermenge, das Ergebnis muss also schon vor dem neuen Lesen stimmen.
        val now = LocalDateTime.of(2026, 12, 14, 9, 0).atZone(berlin)
        val entries = (14..30).map { d -> AgendaEntry.AllDay("Tag $d", LocalDate.of(2026, 12, d), LocalDate.of(2026, 12, d).plusDays(1)) }
        val three = Agenda.of(entries, now, AgendaOptions(days = 3, maxAllDay = 10)) { it }
        assertEquals(listOf("Tag 14", "Tag 15", "Tag 16"), three.allDay.map { it.title })
    }

    private val a = DeviceCalendar(1, "Alpha", "eins@example.org", visible = true)
    private val b = DeviceCalendar(2, "Beta", "eins@example.org", visible = false)
    private val c = DeviceCalendar(3, "Gamma", "zwei@example.org", visible = false)

    @Test
    fun `einzigen sichtbaren abwaehlen ergibt leere Auswahl`() {
        val result = CalendarChoice.toggle(null, 1, listOf(a, b, c))
        assertEquals(emptySet<Long>(), result)
        assertTrue(listOf(a, b, c).none { CalendarChoice.isChecked(result, it) })
    }

    @Test
    fun `leere Auswahl bekommt mit einem Haken genau diesen Kalender`() {
        assertEquals(setOf(3L), CalendarChoice.toggle(emptySet(), 3, listOf(a, b, c)))
    }

    @Test
    fun `zweimal derselbe Haken stellt die Auswahl wieder her, aber nicht null`() {
        val once = CalendarChoice.toggle(null, 2, listOf(a, b, c))
        assertEquals(setOf(1L, 2L), once)
        val twice = CalendarChoice.toggle(once, 2, listOf(a, b, c))
        // Zurück zu „Wie in der Kalender-App“ geht nur über den eigenen Eintrag (Vorgabe).
        assertEquals(setOf(1L), twice)
    }

    @Test
    fun `leere Kalenderliste aendert eine eigene Auswahl nicht`() {
        assertEquals(setOf(1L, 2L), CalendarChoice.toggle(setOf(1L, 2L), 1, emptyList()))
    }

    @Test
    fun `Sortierung bei leerem Konto und leerem Namen`() {
        val leer = DeviceCalendar(7, "", "", visible = true)
        val sorted = CalendarChoice.sorted(listOf(c, a, leer, b))
        assertEquals(listOf(7L, 1L, 2L, 3L), sorted.map { it.id })
    }
}
