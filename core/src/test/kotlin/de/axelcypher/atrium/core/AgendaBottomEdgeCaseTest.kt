package de.axelcypher.atrium.core

import de.axelcypher.atrium.core.AgendaPlacement.Spot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Review-Tests zu Schritt 12: untere Verankerung der Kalender-Listen ([AgendaPlacement]) an den Grenzen.
 * Aus dem Review übernommen.
 */
class AgendaBottomEdgeCaseTest {
    @Test
    fun `passt genau bis zum Boden - alle Zeilen, die erste am Boden, die letzte am Limit`() {
        val spots = AgendaPlacement.rows(listOf(19, 19, 12), floor = 250, limit = 300, clockBottom = 0)
        assertEquals(listOf(Spot(250, false), Spot(269, false), Spot(288, false)), spots)
    }

    @Test
    fun `ein Pixel zu wenig - nur die letzte Zeile entfaellt`() {
        val spots = AgendaPlacement.rows(listOf(19, 19, 12), floor = 251, limit = 300, clockBottom = 0)
        assertEquals(listOf(Spot(251, false), Spot(270, false), null), spots)
    }

    @Test
    fun `Zeile beginnt genau am Ende der Uhrzeit - nicht daneben`() {
        val spots = AgendaPlacement.rows(listOf(19, 19), floor = 0, limit = 438, clockBottom = 400)
        assertEquals(listOf(Spot(400, false), Spot(419, false)), spots)
    }

    @Test
    fun `eine Zeile Kalender freigeben sitzt unten am Limit`() {
        assertEquals(listOf(Spot(681, false)), AgendaPlacement.rows(listOf(19), floor = 222, limit = 700, clockBottom = 400))
    }

    @Test
    fun `mehr Zeilen verschieben den Anfang nach oben, das Ende bleibt am Limit`() {
        val limit = 653
        for (n in 1..8) {
            val spots = AgendaPlacement.rows(List(n) { 19 }, floor = 222, limit = limit, clockBottom = 0)
            assertTrue(spots.all { it != null })
            assertEquals(limit, spots.last()!!.y + 19)
            assertEquals(limit - n * 19, spots.first()!!.y)
        }
    }

    @Test
    fun `Boden unter dem Limit - nichts passt, nichts wird gesetzt`() {
        assertEquals(listOf<Spot?>(null), AgendaPlacement.rows(listOf(19), floor = 700, limit = 650, clockBottom = 0))
    }
}
