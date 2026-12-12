package de.axelcypher.atrium.core

import de.axelcypher.atrium.core.AgendaPlacement.Spot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lage der Kalender-Listen auf der Startseite ([AgendaPlacement]); Maße in Pixeln, frei gewählt. */
class AgendaPlacementTest {
    private fun rows(
        heights: List<Int>,
        floor: Int = 222,
        limit: Int = 700,
        clockBottom: Int = 400,
    ) = AgendaPlacement.rows(heights, floor, limit, clockBottom)

    @Test
    fun `genug Platz - Zeilen sitzen unten und die letzte endet am Limit`() {
        assertEquals(
            listOf(Spot(643, false), Spot(662, false), Spot(681, false)),
            rows(listOf(19, 19, 19)),
        )
    }

    @Test
    fun `keine Zeilen - keine Lage`() {
        assertEquals(emptyList<Spot?>(), rows(emptyList()))
    }

    @Test
    fun `Abstand zwischen den Listen zaehlt mit - die Zeilen ruecken entsprechend nach oben`() {
        // Zwei ganztägige Zeilen, 12 Abstand, eine Zeile mit Uhrzeit.
        assertEquals(
            listOf(Spot(631, false), Spot(650, false), Spot(669, false), Spot(681, false)),
            rows(listOf(19, 19, 12, 19)),
        )
    }

    @Test
    fun `viele Zeilen mit knapp genug Platz - sie beginnen ueber dem Boden, die letzte endet am Limit`() {
        // 10 × 30 bei Limit 600 beginnen bei 300, über dem Boden 222: Er greift hier nicht (dazu „grosse Schrift“).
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
    fun `grosse Schrift - Boden gewinnt, die letzte Zeile entfaellt`() {
        assertEquals(listOf(Spot(500, false), null), rows(listOf(40, 40), floor = 500, limit = 570, clockBottom = 0))
    }

    @Test
    fun `Zeilen, die ueber dem Ende der Uhrzeit beginnen, liegen neben ihr`() {
        assertEquals(
            listOf(Spot(643, true), Spot(662, true), Spot(681, false)),
            rows(listOf(19, 19, 19), clockBottom = 681),
        )
    }

    @Test
    fun `lange Uhrzeit bei wenig Platz - die oberen Zeilen liegen neben ihr, die unteren darunter`() {
        val spots = rows(List(8) { 19 }, floor = 222, limit = 300, clockBottom = 261)
        assertEquals(listOf(true, true, true, false), spots.filterNotNull().map { it.besideClock })
        assertEquals(listOf(222, 241, 260, 279), spots.filterNotNull().map { it.y })
        assertEquals(4, spots.count { it == null })
    }

    @Test
    fun `Dock ueber dem Boden - keine Zeile passt`() {
        assertEquals(listOf(null, null), rows(listOf(19, 19), floor = 300, limit = 310))
    }

    @Test
    fun `Geraet mit 411 x 891 dp - volle Listen enden 16 ueber dem Dock`() {
        // Maße in dp (Dichte 1): sichere Fläche ohne Status- (48) und Navigationsleiste (24), Dock aus zwei Reihen zu
        // 60 mit 18 Abstand und 12 Rand unten, Schnellzugriffe 26 + 3 × 48 + 2 × 18, Datum rund 180 hoch.
        val height = 891 - 48 - 24
        val dockTop = height - (60 + 18 + 60 + 12)
        val floor = maxOf(26 + 3 * 48 + 2 * 18, 180) + 16
        val clockBottom = 180 + 36 + 7 * 29
        val heights = List(3) { 19 } + 12 + List(5) { 19 }
        val spots = AgendaPlacement.rows(heights, floor, limit = dockTop - 16, clockBottom = clockBottom)

        assertTrue(spots.all { it != null })
        val last = spots.last()!!
        assertEquals(dockTop - 16, last.y + 19)
        assertTrue(spots.first()!!.y > floor)
        assertTrue(spots.none { it!!.besideClock })
    }
}
