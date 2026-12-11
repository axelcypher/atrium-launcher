package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

/**
 * Review-Test zu Befund R2 (Schritt 06): In der doppelten Stunde beim Wechsel auf Winterzeit sind Ortszeiten mehrdeutig.
 * Mit `LocalDateTime` kam ein beendeter Termin wieder und die Reihenfolge kippte; seit `now` und die Termine eine Zone
 * tragen, rechnet `Agenda` mit Zeitpunkten.
 */
class AgendaDstFallBackTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    // 25. Oktober 2026: um 3:00 MESZ wird die Uhr auf 2:00 MEZ zurückgestellt.
    private fun utcMillis(hour: Int, minute: Int) =
        LocalDateTime.of(2026, 10, 25, hour, minute).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun `beendeter Termin kommt in der doppelten Stunde nicht wieder`() {
        // 2:00–2:30 MESZ (0:00–0:30 UTC). Jetzt ist 2:10 MEZ (1:10 UTC), also nach seinem Ende.
        val wartung = AgendaEntry.of("Wartung", false, utcMillis(0, 0), utcMillis(0, 30), berlin)
        val now = ZonedDateTime.ofInstant(LocalDateTime.of(2026, 10, 25, 1, 10).toInstant(ZoneOffset.UTC), berlin)
        assertTrue(Agenda.of(listOf(wartung), now) { it }.timed.isEmpty())
    }

    @Test
    fun `Reihenfolge in der doppelten Stunde nach dem Zeitpunkt`() {
        // A um 2:40 MESZ (0:40 UTC) liegt vor B um 2:20 MEZ (1:20 UTC).
        val a = AgendaEntry.of("A", false, utcMillis(0, 40), utcMillis(0, 50), berlin)
        val b = AgendaEntry.of("B", false, utcMillis(1, 20), utcMillis(1, 30), berlin)
        val now = LocalDateTime.of(2026, 10, 25, 0, 0).atZone(berlin)
        assertEquals(listOf("A", "B"), Agenda.of(listOf(b, a), now) { it }.timed.map { it.title })
    }
}
