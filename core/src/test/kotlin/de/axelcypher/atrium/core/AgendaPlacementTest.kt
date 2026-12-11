package de.axelcypher.atrium.core

import de.axelcypher.atrium.core.AgendaPlacement.Spot
import org.junit.Assert.assertEquals
import org.junit.Test

/** Lage der Kalender-Listen auf der Startseite ([AgendaPlacement]); Maße in Pixeln, frei gewählt. */
class AgendaPlacementTest {
    private fun rows(
        heights: List<Int>,
        preferredTop: Int = 456,
        floor: Int = 222,
        limit: Int = 700,
        clockBottom: Int = 400,
    ) = AgendaPlacement.rows(heights, preferredTop, floor, limit, clockBottom)

    @Test
    fun `genug Platz - Zeilen beginnen wie im Entwurf und liegen untereinander`() {
        assertEquals(
            listOf(Spot(456, false), Spot(475, false), Spot(494, false)),
            rows(listOf(19, 19, 19)),
        )
    }

    @Test
    fun `keine Zeilen - keine Lage`() {
        assertEquals(emptyList<Spot?>(), rows(emptyList()))
    }

    @Test
    fun `zu wenig Platz - Listen ruecken nach oben, bis die letzte Zeile am Limit endet`() {
        val spots = rows(List(10) { 30 }, limit = 600)
        assertEquals(300, spots.first()?.y)
        assertEquals(570, spots.last()?.y)
        assertEquals(10, spots.filterNotNull().size)
    }

    @Test
    fun `nie ueber Schnellzugriffe und Datum - was dann nicht passt, entfaellt mit allen folgenden`() {
        val spots = rows(listOf(19, 19, 12, 19, 19, 19), floor = 250, limit = 320, clockBottom = 0)
        assertEquals(
            listOf(Spot(250, false), Spot(269, false), Spot(288, false), Spot(300, false), null, null),
            spots,
        )
    }

    @Test
    fun `grosse Schrift - Boden unter dem Entwurf gewinnt`() {
        assertEquals(listOf(Spot(500, false)), rows(listOf(40), preferredTop = 456, floor = 500, clockBottom = 0))
    }

    @Test
    fun `Zeilen, die ueber dem Ende der Uhrzeit beginnen, liegen neben ihr`() {
        assertEquals(
            listOf(Spot(456, true), Spot(475, true), Spot(494, false)),
            rows(listOf(19, 19, 19), clockBottom = 494),
        )
    }

    @Test
    fun `Dock ueber dem Boden - keine Zeile passt`() {
        assertEquals(listOf(null, null), rows(listOf(19, 19), floor = 300, limit = 310))
    }
}
