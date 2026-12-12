package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** Ziehen einer Zeile ([RowDrag]) und Umsetzen mit [Areas.moveAmong]. */
class RowDragTest {
    private val rows = listOf("a", "b", "c", "d")
    private val height = 100f

    @Test
    fun `unter einer halben Zeile bleibt der Platz, darueber wird getauscht`() {
        val start = RowDrag(rows, "b")
        val small = start.moveBy(50f, height)
        assertEquals(rows, small.order)
        assertEquals(50f, small.offset)
        val swapped = small.moveBy(1f, height)
        assertEquals(listOf("a", "c", "b", "d"), swapped.order)
        assertEquals(-49f, swapped.offset)
        assertEquals(1, swapped.steps(rows))
    }

    @Test
    fun `ueber mehrere Zeilen auf einmal und zurueck`() {
        // 240 nach unten: Die Mitte liegt 2.4 Zeilen tiefer, also zwei Plätze weiter, 40 darunter.
        val down = RowDrag(rows, "a").moveBy(240f, height)
        assertEquals(listOf("b", "c", "a", "d"), down.order)
        assertEquals(40f, down.offset)
        assertEquals(2, down.steps(rows))
        // 260 wären 2.6 Zeilen: der nächste Platz ist der dritte.
        assertEquals(listOf("b", "c", "d", "a"), RowDrag(rows, "a").moveBy(260f, height).order)
        val back = down.moveBy(-240f, height)
        assertEquals(rows, back.order)
        assertEquals(0f, back.offset)
        assertEquals(0, back.steps(rows))
    }

    @Test
    fun `an den Enden folgt die Zeile nur noch dem Finger`() {
        val top = RowDrag(rows, "a").moveBy(-500f, height)
        assertEquals(rows, top.order)
        assertEquals(-500f, top.offset)
        val bottom = RowDrag(rows, "d").moveBy(500f, height)
        assertEquals(rows, bottom.order)
        assertEquals(500f, bottom.offset)
    }

    @Test
    fun `unbekannte Zeile oder keine Hoehe aendert nichts`() {
        val unknown = RowDrag(rows, "x")
        assertSame(unknown, unknown.moveBy(300f, height))
        assertEquals(0, unknown.steps(rows))
        val flat = RowDrag(rows, "a")
        assertSame(flat, flat.moveBy(300f, 0f))
        assertEquals(0, RowDrag(rows, "a").steps(listOf("b")))
    }

    @Test
    fun `Ergebnis passt zu moveAmong unter den gezeigten Bereichen`() {
        var areas = Areas.EMPTY
        val ids = listOf("Medien", "Spiele", "Leer").map { name ->
            val edit = areas.create(name)
            areas = edit.areas
            checkNotNull(edit.created).id
        }
        // Gezeigt ohne „Geschäftlich“ (kein Arbeitsprofil): Apps, Medien, Spiele, Leer.
        val shown = areas.list.map { it.id }.filter { it != Areas.WORK_ID }
        val drag = RowDrag(shown, ids[2]).moveBy(-240f, height)
        assertEquals(listOf(Areas.DEFAULT_ID, ids[2], ids[0], ids[1]), drag.order)
        val moved = areas.moveAmong(ids[2], shown, drag.steps(shown)).areas
        assertEquals(drag.order + Areas.WORK_ID, moved.list.map { it.id })
    }
}
