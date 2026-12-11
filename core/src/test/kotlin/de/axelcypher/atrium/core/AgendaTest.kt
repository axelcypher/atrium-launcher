package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Inhalt der Kalender-Listen ([Agenda], [AgendaEntry]); alle Termine erfunden. */
class AgendaTest {
    /** Montag, 14. Dezember 2026, 18:00. */
    private val now = LocalDateTime.of(2026, 12, 14, 18, 0)

    private fun day(d: Int, month: Int = 12): LocalDate = LocalDate.of(2026, month, d)

    private fun allDay(title: String, start: LocalDate, end: LocalDate = start.plusDays(1)) =
        AgendaEntry.AllDay(title, start, end)

    /** Zone der einfachen Fälle; Fälle mit Sommer- und Winterzeit nennen ihre Zone selbst. */
    private val zone = ZoneOffset.UTC

    private fun timed(title: String, start: LocalDateTime, minutes: Long = 60) =
        AgendaEntry.Timed(title, start.atZone(zone), start.plusMinutes(minutes).atZone(zone))

    private fun at(d: Int, hour: Int, minute: Int = 0, month: Int = 12) = LocalDateTime.of(2026, month, d, hour, minute)

    private fun lists(entries: List<AgendaEntry>, at: LocalDateTime = now) = Agenda.of(entries, at.atZone(zone)) { it }

    private fun titles(entries: List<AgendaEntry>) = entries.map { it.title }

    @Test
    fun `ganztaegig oben, mit Uhrzeit unten`() {
        val urlaub = allDay("Urlaub", day(15))
        val zahnarzt = timed("Zahnarzt", at(15, 9, 30))
        val result = lists(listOf(zahnarzt, urlaub))
        assertEquals(listOf(urlaub), result.allDay)
        assertEquals(listOf(zahnarzt), result.timed)
    }

    @Test
    fun `Zeitraum endet mit dem Datum, nicht nach 7 mal 24 Stunden`() {
        // Heute ist Montag, der 14.; der letzte Tag ist Sonntag, der 20. Ab Montag, dem 21., zählt nichts mehr, auch
        // wenn 21. um 9:00 noch innerhalb von 7 × 24 Stunden ab jetzt (18:00) läge.
        val result = lists(
            listOf(
                allDay("Serie E01", day(20)),
                allDay("Serie E02", day(21)),
                timed("Kino", at(20, 23, 30)),
                timed("Lauftreff", at(21, 0, 0)),
                timed("Bäcker", at(21, 9, 0)),
            ),
        )
        assertEquals(listOf("Serie E01"), titles(result.allDay))
        assertEquals(listOf("Kino"), titles(result.timed))
    }

    @Test
    fun `Zeitraum beginnt mit dem heutigen Datum`() {
        val result = lists(
            listOf(allDay("Gestern", day(13)), allDay("Heute", day(14))),
            at = at(14, 0, 0),
        )
        assertEquals(listOf("Heute"), titles(result.allDay))
    }

    @Test
    fun `ganztaegiger Termin bleibt den ganzen Tag stehen`() {
        val heute = allDay("Feiertag", day(14))
        assertEquals(listOf(heute), lists(listOf(heute), at = at(14, 23, 59)).allDay)
        assertTrue(lists(listOf(heute), at = at(15, 0, 0)).allDay.isEmpty())
    }

    @Test
    fun `laufender ganztaegiger Termin steht mit seinem Anfangsdatum da`() {
        val reise = allDay("Reise", day(12), end = day(16))
        val vorbei = allDay("Messe", day(10), end = day(14))
        val result = lists(listOf(reise, vorbei))
        assertEquals(listOf(reise), result.allDay)
        assertEquals(day(12), (result.allDay.single() as AgendaEntry.AllDay).start)
    }

    @Test
    fun `laufender Termin mit Uhrzeit bleibt bis zu seinem Ende`() {
        val training = timed("Training", at(14, 17, 30), minutes = 60)
        assertEquals(listOf(training), lists(listOf(training), at = at(14, 18, 29)).timed)
        assertTrue(lists(listOf(training), at = at(14, 18, 30)).timed.isEmpty())
    }

    @Test
    fun `laufender Termin von gestern zaehlt bis zu seinem Ende`() {
        val nacht = timed("Nachtschicht", at(13, 22, 0), minutes = 8 * 60)
        assertEquals(listOf(nacht), lists(listOf(nacht), at = at(14, 5, 59)).timed)
        assertTrue(lists(listOf(nacht), at = at(14, 6, 0)).timed.isEmpty())
    }

    @Test
    fun `beendete Termine fallen weg`() {
        val frueh = timed("Frühstück", at(14, 8, 0))
        val gerade = timed("Telefonat", at(14, 17, 0), minutes = 60)
        val spaeter = timed("Abendessen", at(14, 19, 0))
        assertEquals(listOf(spaeter), lists(listOf(frueh, gerade, spaeter)).timed)
    }

    @Test
    fun `Termin ohne Dauer steht bis zu seiner Uhrzeit`() {
        val erinnerung = timed("Erinnerung", at(14, 18, 1), minutes = 0)
        assertEquals(listOf(erinnerung), lists(listOf(erinnerung)).timed)
        assertTrue(lists(listOf(erinnerung), at = at(14, 18, 1)).timed.isEmpty())
    }

    @Test
    fun `sortiert nach Anfang, dann Titel`() {
        val result = lists(
            listOf(
                timed("b-Termin", at(16, 10, 0)),
                timed("Zahnarzt", at(15, 9, 0)),
                timed("Arzt", at(16, 10, 0)),
                timed("Abholung", at(15, 9, 0)),
                timed("Café", at(14, 20, 0)),
                allDay("Serie E02", day(16)),
                allDay("serie E01", day(16)),
                allDay("Geburtstag", day(15)),
            ),
        )
        assertEquals(listOf("Geburtstag", "serie E01", "Serie E02"), titles(result.allDay))
        assertEquals(listOf("Café", "Abholung", "Zahnarzt", "Arzt", "b-Termin"), titles(result.timed))
    }

    @Test
    fun `gleicher Titel in anderer Schreibweise steht fest`() {
        val result = lists(listOf(allDay("serie", day(15)), allDay("Serie", day(15))))
        assertEquals(listOf("Serie", "serie"), titles(result.allDay))
    }

    @Test
    fun `hoechstens 3 ganztaegige und 5 Termine mit Uhrzeit`() {
        val allDays = (20 downTo 15).map { allDay("Ganztägig $it", day(it)) }
        val timedOnes = (8..15).reversed().map { timed("Termin $it", at(15, it)) }
        val result = lists(allDays + timedOnes)
        assertEquals(Agenda.MAX_ALL_DAY, result.allDay.size)
        assertEquals(Agenda.MAX_TIMED, result.timed.size)
        assertEquals(listOf("Ganztägig 15", "Ganztägig 16", "Ganztägig 17"), titles(result.allDay))
        assertEquals((8..12).map { "Termin $it" }, titles(result.timed))
    }

    @Test
    fun `mehrtaegige Termine stehen einmal da`() {
        val urlaub = allDay("Urlaub", day(17), end = day(24))
        val messe = timed("Messe", at(15, 9, 0), minutes = 3 * 24 * 60)
        val result = lists(listOf(urlaub, messe))
        assertEquals(listOf(urlaub), result.allDay)
        assertEquals(listOf(messe), result.timed)
    }

    @Test
    fun `mehrtaegiger Termin, der nach dem Zeitraum beginnt, fehlt`() {
        val spaeter = allDay("Urlaub", day(21), end = day(28))
        assertTrue(lists(listOf(spaeter)).allDay.isEmpty())
    }

    @Test
    fun `Listen enthalten die Elemente selbst`() {
        data class Event(val id: Long, val entry: AgendaEntry)
        val event = Event(7, timed("Zahnarzt", at(15, 9, 0)))
        val result = Agenda.of(listOf(event), now.atZone(zone)) { it.entry }
        assertSame(event, result.timed.single())
    }

    @Test
    fun `ohne Termine beide Listen leer`() {
        assertEquals(AgendaLists.empty<AgendaEntry>(), lists(emptyList()))
    }

    @Test
    fun `Sommerzeit-Wechsel im Zeitraum`() {
        // Montag, 23. März 2026, 0:30 in Berlin; am Sonntag, dem 29., wird die Uhr eine Stunde vorgestellt. Der Zeitraum
        // endet am 30. um 0:00 Ortszeit; 7 × 24 Stunden ab jetzt endeten erst um 1:30.
        val berlin = ZoneId.of("Europe/Berlin")
        val jetzt = LocalDateTime.of(2026, 3, 23, 0, 30)
        fun millis(time: LocalDateTime) = time.atZone(berlin).toInstant().toEpochMilli()
        val letzter = AgendaEntry.of("Spieleabend", false, millis(at(29, 23, 0, 3)), millis(at(29, 23, 30, 3)), berlin)
        val danach = AgendaEntry.of("Frühschicht", false, millis(at(30, 1, 0, 3)), millis(at(30, 2, 0, 3)), berlin)
        assertEquals(at(29, 23, 0, 3), (letzter as AgendaEntry.Timed).start.toLocalDateTime())
        val result = Agenda.of(listOf(letzter, danach), jetzt.atZone(berlin)) { it }
        assertEquals(listOf("Spieleabend"), titles(result.timed))
    }

    @Test
    fun `Termin ueber den Wechsel auf Winterzeit endet zur Ortszeit`() {
        // Sonntag, 25. Oktober 2026: um 3:00 wird die Uhr auf 2:00 zurückgestellt. Ein Termin von 1:00 bis 4:00 dauert
        // also vier Stunden und endet um 4:00 Ortszeit.
        val berlin = ZoneId.of("Europe/Berlin")
        val begin = at(25, 1, 0, 10).atZone(berlin).toInstant()
        val entry = AgendaEntry.of("Wartung", false, begin.toEpochMilli(), begin.plusSeconds(4 * 3600).toEpochMilli(), berlin)
        assertEquals(at(25, 4, 0, 10), (entry as AgendaEntry.Timed).end.toLocalDateTime())
        assertEquals(listOf(entry), Agenda.of(listOf(entry), at(25, 3, 59, 10).atZone(berlin)) { it }.timed)
        assertTrue(Agenda.of(listOf(entry), at(25, 4, 0, 10).atZone(berlin)) { it }.timed.isEmpty())
    }

    @Test
    fun `ganztaegige Termine werden in UTC gelesen`() {
        // Im Kalender liegt ein ganztägiger Termin als UTC-Mitternacht; in Los Angeles wäre das noch der Vortag.
        val begin = day(15).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val end = day(16).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val entry = AgendaEntry.of("Geburtstag", true, begin, end, ZoneId.of("America/Los_Angeles"))
        assertEquals(AgendaEntry.AllDay("Geburtstag", day(15), day(16)), entry)
    }

    @Test
    fun `Termine mit Uhrzeit werden in der Zone des Geraets gelesen`() {
        val begin = at(15, 8, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val berlin = ZoneId.of("Europe/Berlin")
        val entry = AgendaEntry.of("Zahnarzt", false, begin, begin + 30 * 60_000, berlin)
        assertEquals(AgendaEntry.Timed("Zahnarzt", at(15, 9, 0).atZone(berlin), at(15, 9, 30).atZone(berlin)), entry)
    }

    @Test
    fun `leerer Titel bleibt leer`() {
        val entry = timed("", at(15, 9, 0))
        assertEquals(listOf(""), titles(lists(listOf(entry)).timed))
    }
}
