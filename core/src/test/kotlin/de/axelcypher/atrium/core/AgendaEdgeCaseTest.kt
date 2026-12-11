package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Review-Tests (übernommen) zu Schritt 06 ([Agenda], [AgendaEntry]); alle Termine erfunden. */
class AgendaEdgeCaseTest {
    private fun lists(entries: List<AgendaEntry>, now: LocalDateTime) = Agenda.of(entries, now.atZone(ZoneOffset.UTC)) { it }

    /** Termin mit Uhrzeit in UTC (die Fälle hier brauchen keine Sommerzeit). */
    private fun timed(title: String, start: LocalDateTime, end: LocalDateTime) =
        AgendaEntry.Timed(title, start.atZone(ZoneOffset.UTC), end.atZone(ZoneOffset.UTC))

    private fun titles(entries: List<AgendaEntry>) = entries.map { it.title }

    @Test
    fun `Zeitraum ueber den Jahreswechsel`() {
        // Montag, 28. Dezember 2026; der letzte Tag ist Sonntag, der 3. Januar 2027.
        val now = LocalDateTime.of(2026, 12, 28, 10, 0)
        val result = lists(
            listOf(
                AgendaEntry.AllDay("Neujahr", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 2)),
                AgendaEntry.AllDay("Zu spät", LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 5)),
                timed("Brunch", LocalDateTime.of(2027, 1, 3, 23, 0), LocalDateTime.of(2027, 1, 4, 1, 0)),
                timed("Zu spät", LocalDateTime.of(2027, 1, 4, 0, 0), LocalDateTime.of(2027, 1, 4, 1, 0)),
            ),
            now,
        )
        assertEquals(listOf("Neujahr"), titles(result.allDay))
        assertEquals(listOf("Brunch"), titles(result.timed))
    }

    @Test
    fun `letzte Minute des Tages verschiebt den Zeitraum noch nicht`() {
        val now = LocalDateTime.of(2026, 12, 14, 23, 59)
        val letzter = AgendaEntry.AllDay("Letzter Tag", LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 21))
        val danach = AgendaEntry.AllDay("Danach", LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22))
        assertEquals(listOf("Letzter Tag"), titles(lists(listOf(letzter, danach), now).allDay))
        // Eine Minute später ist der 21. im Zeitraum.
        assertEquals(
            listOf("Letzter Tag", "Danach"),
            titles(lists(listOf(letzter, danach), now.plusMinutes(1)).allDay),
        )
    }

    @Test
    fun `laufende ganztaegige Termine stehen vorn und zaehlen zur Hoechstzahl`() {
        val now = LocalDateTime.of(2026, 12, 14, 9, 0)
        val reise = AgendaEntry.AllDay("Reise", LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 20))
        val heute = AgendaEntry.AllDay("Heute", LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 15))
        val spaeter = (15..18).map { AgendaEntry.AllDay("Tag $it", LocalDate.of(2026, 12, it), LocalDate.of(2026, 12, it + 1)) }
        val result = lists(spaeter + heute + reise, now)
        assertEquals(listOf("Reise", "Heute", "Tag 15"), titles(result.allDay))
    }

    @Test
    fun `Termin mit Uhrzeit ueber den ganzen Zeitraum hinweg steht da`() {
        val now = LocalDateTime.of(2026, 12, 14, 9, 0)
        val lang = timed("Projektwoche", LocalDateTime.of(2026, 12, 1, 8, 0), LocalDateTime.of(2027, 1, 31, 18, 0))
        assertEquals(listOf(lang), lists(listOf(lang), now).timed)
    }

    @Test
    fun `gleiche Termine aus zwei Kalendern stehen beide da`() {
        val now = LocalDateTime.of(2026, 12, 14, 9, 0)
        val a = timed("Abstimmung", LocalDateTime.of(2026, 12, 15, 10, 0), LocalDateTime.of(2026, 12, 15, 11, 0))
        val b = a.copy()
        assertEquals(2, lists(listOf(a, b), now).timed.size)
    }

    @Test
    fun `ganztaegig bleibt das Kalenderdatum, auch weit oestlich von UTC`() {
        // Pacific/Kiritimati ist UTC+14: Dort ist UTC-Mitternacht des 15. schon 14:00 am 15., der Termin bleibt am 15.
        val begin = LocalDate.of(2026, 12, 15).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val end = LocalDate.of(2026, 12, 16).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val entry = AgendaEntry.of("Geburtstag", true, begin, end, ZoneId.of("Pacific/Kiritimati"))
        assertEquals(AgendaEntry.AllDay("Geburtstag", LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 16)), entry)
        // Ortszeit dort am 16. um 1:00 (noch der 15. in UTC): Der Termin ist vorbei, er gilt nach Datum, nicht nach UTC.
        assertTrue(lists(listOf(entry), LocalDateTime.of(2026, 12, 16, 1, 0)).allDay.isEmpty())
    }
}
