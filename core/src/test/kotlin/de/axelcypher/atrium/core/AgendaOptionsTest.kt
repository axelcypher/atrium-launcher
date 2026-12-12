package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

/** Einstellungen der Kalender-Listen ([AgendaOptions]) und ihre Wirkung in [Agenda.of]; alle Termine erfunden. */
class AgendaOptionsTest {
    /** Montag, 14. Dezember 2026, 18:00. */
    private val now = LocalDateTime.of(2026, 12, 14, 18, 0).atZone(ZoneOffset.UTC)

    private fun day(d: Int, month: Int = 12, year: Int = 2026): LocalDate = LocalDate.of(year, month, d)

    private fun allDay(title: String, start: LocalDate) = AgendaEntry.AllDay(title, start, start.plusDays(1))

    private fun timed(title: String, start: LocalDateTime) =
        AgendaEntry.Timed(title, start.atZone(ZoneOffset.UTC), start.plusHours(1).atZone(ZoneOffset.UTC))

    private fun at(d: Int, hour: Int, month: Int = 12, year: Int = 2026) = LocalDateTime.of(year, month, d, hour, 0)

    private fun lists(entries: List<AgendaEntry>, options: AgendaOptions) = Agenda.of(entries, now, options) { it }

    private fun titles(entries: List<AgendaEntry>) = entries.map { it.title }

    @Test
    fun `Standardwerte wie in Entwurf A`() {
        val options = AgendaOptions()
        assertEquals(7, options.days)
        assertEquals(3, options.maxAllDay)
        assertEquals(5, options.maxTimed)
        assertEquals(AgendaOptions.DEFAULT, options)
        assertEquals(Agenda.DAYS, options.days)
        assertEquals(Agenda.MAX_ALL_DAY, options.maxAllDay)
        assertEquals(Agenda.MAX_TIMED, options.maxTimed)
    }

    @Test
    fun `Werte ausserhalb werden auf die Grenzen gezogen`() {
        assertEquals(AgendaOptions(1, 0, 0), AgendaOptions(days = 0, maxAllDay = -1, maxTimed = Int.MIN_VALUE))
        assertEquals(AgendaOptions(31, 10, 10), AgendaOptions(days = 32, maxAllDay = 11, maxTimed = Int.MAX_VALUE))
        val low = AgendaOptions(days = -5, maxAllDay = -5, maxTimed = -5)
        assertEquals(AgendaOptions.MIN_DAYS, low.days)
        assertEquals(AgendaOptions.MIN_COUNT, low.maxAllDay)
        assertEquals(AgendaOptions.MIN_COUNT, low.maxTimed)
    }

    @Test
    fun `Grenzen selbst bleiben`() {
        val low = AgendaOptions(days = 1, maxAllDay = 0, maxTimed = 0)
        assertEquals(listOf(1, 0, 0), listOf(low.days, low.maxAllDay, low.maxTimed))
        val high = AgendaOptions(days = 31, maxAllDay = 10, maxTimed = 10)
        assertEquals(listOf(31, 10, 10), listOf(high.days, high.maxAllDay, high.maxTimed))
    }

    @Test
    fun `copy zieht ebenfalls auf die Grenzen`() {
        val options = AgendaOptions.DEFAULT.copy(days = 40)
        assertEquals(31, options.days)
        assertEquals(AgendaOptions.DEFAULT.maxAllDay, options.maxAllDay)
        assertEquals(0, AgendaOptions.DEFAULT.copy(maxTimed = -1).maxTimed)
    }

    @Test
    fun `gleich nach Werten`() {
        assertEquals(AgendaOptions(14, 2, 4), AgendaOptions(14, 2, 4))
        assertEquals(AgendaOptions(14, 2, 4).hashCode(), AgendaOptions(14, 2, 4).hashCode())
        assertNotEquals(AgendaOptions(14, 2, 4), AgendaOptions(14, 4, 2))
        assertEquals("AgendaOptions(days=14, maxAllDay=2, maxTimed=4)", AgendaOptions(14, 2, 4).toString())
    }

    @Test
    fun `ohne Angabe gelten in Agenda die Standardwerte`() {
        val entries = (15..21).map { allDay("Ganztägig $it", day(it)) } + (8..16).map { timed("Termin $it", at(15, it)) }
        assertEquals(lists(entries, AgendaOptions.DEFAULT), Agenda.of(entries, now) { it })
    }

    @Test
    fun `0 blendet eine Liste aus`() {
        val entries = listOf(allDay("Feiertag", day(15)), timed("Zahnarzt", at(15, 9)))
        val noAllDay = lists(entries, AgendaOptions(maxAllDay = 0))
        assertTrue(noAllDay.allDay.isEmpty())
        assertEquals(listOf("Zahnarzt"), titles(noAllDay.timed))
        val noTimed = lists(entries, AgendaOptions(maxTimed = 0))
        assertEquals(listOf("Feiertag"), titles(noTimed.allDay))
        assertTrue(noTimed.timed.isEmpty())
        assertEquals(AgendaLists.empty<AgendaEntry>(), lists(entries, AgendaOptions(maxAllDay = 0, maxTimed = 0)))
    }

    @Test
    fun `Hoechstzahlen nach Einstellung`() {
        val allDays = (15..26).map { allDay("Ganztägig $it", day(it)) }
        val timedOnes = (6..20).map { timed("Termin $it", at(15, it)) }
        val one = lists(allDays + timedOnes, AgendaOptions(days = 31, maxAllDay = 1, maxTimed = 2))
        assertEquals(listOf("Ganztägig 15"), titles(one.allDay))
        assertEquals(listOf("Termin 6", "Termin 7"), titles(one.timed))
        val ten = lists(allDays + timedOnes, AgendaOptions(days = 31, maxAllDay = 10, maxTimed = 10))
        assertEquals((15..24).map { "Ganztägig $it" }, titles(ten.allDay))
        assertEquals((6..15).map { "Termin $it" }, titles(ten.timed))
    }

    @Test
    fun `Zeitraum von einem Tag ist nur heute`() {
        val entries = listOf(
            allDay("Heute", day(14)),
            allDay("Morgen", day(15)),
            timed("Abendessen", at(14, 19)),
            timed("Frühstück", at(15, 8)),
        )
        val result = lists(entries, AgendaOptions(days = 1))
        assertEquals(listOf("Heute"), titles(result.allDay))
        assertEquals(listOf("Abendessen"), titles(result.timed))
    }

    @Test
    fun `Zeitraum von 14 Tagen endet mit dem Datum`() {
        // Heute ist Montag, der 14.; mit 14 Tagen ist Sonntag, der 27., der letzte Tag.
        val entries = listOf(
            allDay("Serie E01", day(27)),
            allDay("Serie E02", day(28)),
            timed("Kino", at(27, 23)),
            timed("Lauftreff", at(28, 0)),
        )
        val result = lists(entries, AgendaOptions(days = 14))
        assertEquals(listOf("Serie E01"), titles(result.allDay))
        assertEquals(listOf("Kino"), titles(result.timed))
        // Mit dem Standard (7 Tage) fehlt beides.
        assertEquals(AgendaLists.empty<AgendaEntry>(), lists(entries, AgendaOptions.DEFAULT))
    }

    @Test
    fun `Zeitraum von 31 Tagen ueber den Jahreswechsel`() {
        // Letzter Tag ist Mittwoch, der 13. Januar 2027.
        val entries = listOf(
            allDay("Neujahr", day(1, 1, 2027)),
            allDay("Letzter Tag", day(13, 1, 2027)),
            allDay("Danach", day(14, 1, 2027)),
            timed("Treffen", at(13, 22, 1, 2027)),
            timed("Zu spät", at(14, 0, 1, 2027)),
        )
        val result = lists(entries, AgendaOptions(days = 31))
        assertEquals(listOf("Neujahr", "Letzter Tag"), titles(result.allDay))
        assertEquals(listOf("Treffen"), titles(result.timed))
    }

    @Test
    fun `laufende Termine bleiben auch bei einem Tag Zeitraum`() {
        val reise = AgendaEntry.AllDay("Reise", day(12), day(16))
        val nacht = AgendaEntry.Timed("Nachtschicht", at(14, 12).atZone(ZoneOffset.UTC), at(15, 2).atZone(ZoneOffset.UTC))
        val result = lists(listOf(reise, nacht), AgendaOptions(days = 1))
        assertEquals(listOf(reise), result.allDay)
        assertEquals(listOf(nacht), result.timed)
    }
}
