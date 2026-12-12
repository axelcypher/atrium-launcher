package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Änderungen an [Areas]: anlegen, umbenennen, löschen, verschieben, zuordnen, verstecken. */
class AreasTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val game = AppKey("org.example.game", "org.example.game.Start", 0)

    /** Legt einen Bereich an und liefert Zustand und Kennung; der Test bricht ab, wenn es nicht klappt. */
    private fun Areas.with(name: String): Pair<Areas, String> {
        val edit = create(name)
        return edit.areas to created(edit).id
    }

    private fun created(edit: AreaEdit): Area {
        assertNull(edit.error)
        return edit.created ?: throw AssertionError("Bereich nicht angelegt")
    }

    private fun assertRejected(before: Areas, edit: AreaEdit, error: AreaError) {
        assertEquals(error, edit.error)
        assertSame(before, edit.areas)
        assertNull(edit.created)
    }

    @Test
    fun `leer gibt es nur den Standardbereich`() {
        val areas = Areas.EMPTY
        assertEquals(listOf(Area(Areas.DEFAULT_ID, Areas.DEFAULT_NAME), Area(Areas.WORK_ID, Areas.WORK_NAME)), areas.list)
        assertEquals(areas.default, areas.areaOf(mail))
        assertTrue(areas.assignments.isEmpty())
        assertTrue(areas.hidden.isEmpty())
    }

    @Test
    fun `anlegen haengt hinten vor Geschaeftlich an, bereinigt den Namen und vergibt eine neue Kennung`() {
        val first = Areas.EMPTY.create("  Medien \n  und\tMusik ")
        val created = created(first)
        assertEquals("Medien und Musik", created.name)
        assertEquals(listOf(Areas.DEFAULT_ID, created.id, Areas.WORK_ID), first.areas.list.map { it.id })
        val second = first.areas.create("Spiele")
        assertNotEquals(created.id, second.created?.id)
        assertEquals(listOf("Apps", "Medien und Musik", "Spiele", "Geschäftlich"), second.areas.list.map { it.name })
        // Der Ausgangszustand bleibt unverändert.
        assertEquals(2, Areas.EMPTY.list.size)
    }

    @Test
    fun `anlegen weist leere, zu lange und doppelte Namen ab`() {
        val (areas, _) = Areas.EMPTY.with("Spiele")
        assertRejected(areas, areas.create(""), AreaError.EMPTY_NAME)
        assertRejected(areas, areas.create(" \t\n "), AreaError.EMPTY_NAME)
        assertRejected(areas, areas.create("x".repeat(41)), AreaError.NAME_TOO_LONG)
        assertRejected(areas, areas.create("spiele"), AreaError.DUPLICATE_NAME)
        assertRejected(areas, areas.create(" SPIELE "), AreaError.DUPLICATE_NAME)
        assertRejected(areas, areas.create("apps"), AreaError.DUPLICATE_NAME)
        assertRejected(areas, areas.create("geschäftlich"), AreaError.DUPLICATE_NAME)
    }

    @Test
    fun `Namenslaenge zaehlt Zeichen, nicht UTF-16-Einheiten, und genau 40 geht`() {
        assertNull(Areas.EMPTY.create("x".repeat(40)).error)
        assertNull(Areas.EMPTY.create("🎵".repeat(40)).error) // 40 Noten-Emoji, 80 UTF-16-Einheiten
        assertEquals(AreaError.NAME_TOO_LONG, Areas.EMPTY.create("🎵".repeat(41)).error)
    }

    @Test
    fun `unsichtbare Formatzeichen zaehlen nicht, ZWJ in Emoji bleibt`() {
        assertEquals(AreaError.EMPTY_NAME, Areas.EMPTY.create("\u200B\u200E\uFEFF").error)
        assertEquals(AreaError.DUPLICATE_NAME, Areas.EMPTY.create("Apps\u200B").error)
        assertEquals(AreaError.DUPLICATE_NAME, Areas.EMPTY.create("Geschäft\u200Blich").error)
        assertEquals("Medien", Areas.cleanName("Me\u2060dien"))
        val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67" // Familie aus drei Emoji, mit ZWJ verbunden
        assertEquals(family, Areas.cleanName(family))
    }

    @Test
    fun `gleiche Namen in NFC und NFD gelten als doppelt`() {
        val (areas, _) = Areas.EMPTY.with("Café")
        assertEquals(AreaError.DUPLICATE_NAME, areas.create("Café").error)
    }

    @Test
    fun `umbenennen behaelt Kennung und Zuordnungen`() {
        val (created, id) = Areas.EMPTY.with("Spiele")
        val areas = created.assign(game, id).areas
        val renamed = areas.rename(id, " Games ")
        assertNull(renamed.error)
        assertEquals(Area(id, "Games"), renamed.areas.find(id))
        assertEquals(Area(id, "Games"), renamed.areas.areaOf(game))
    }

    @Test
    fun `umbenennen erlaubt andere Schreibweise des eigenen Namens und den Standardbereich`() {
        val (areas, id) = Areas.EMPTY.with("Spiele")
        assertEquals("SPIELE", areas.rename(id, "SPIELE").areas.find(id)?.name)
        val renamed = areas.rename(Areas.DEFAULT_ID, "Alles")
        assertNull(renamed.error)
        assertEquals("Alles", renamed.areas.default.name)
    }

    @Test
    fun `umbenennen weist ungueltige Eingaben ab`() {
        val (one, id) = Areas.EMPTY.with("Spiele")
        val (areas, _) = one.with("Medien")
        assertRejected(areas, areas.rename(id, "medien"), AreaError.DUPLICATE_NAME)
        assertRejected(areas, areas.rename(id, "  "), AreaError.EMPTY_NAME)
        assertRejected(areas, areas.rename(id, "y".repeat(41)), AreaError.NAME_TOO_LONG)
        assertRejected(areas, areas.rename(id, "Geschäftlich"), AreaError.DUPLICATE_NAME)
        assertRejected(areas, areas.rename("gibt-es-nicht", "Neu"), AreaError.UNKNOWN_AREA)
    }

    @Test
    fun `loeschen schiebt die Apps zurueck in den Standardbereich`() {
        val (created, id) = Areas.EMPTY.with("Spiele")
        val areas = created.assign(game, id).areas.hide(game)
        val deleted = areas.delete(id)
        assertNull(deleted.error)
        assertNull(deleted.areas.find(id))
        assertEquals(deleted.areas.default, deleted.areas.areaOf(game))
        assertTrue(deleted.areas.assignments.isEmpty())
        assertTrue(deleted.areas.isHidden(game)) // Verstecken hängt nicht am Bereich
    }

    @Test
    fun `loeschen weist Standardbereich und unbekannte Kennung ab`() {
        val (areas, _) = Areas.EMPTY.with("Spiele")
        assertRejected(areas, areas.delete(Areas.DEFAULT_ID), AreaError.DEFAULT_AREA)
        assertRejected(areas, areas.delete("gibt-es-nicht"), AreaError.UNKNOWN_AREA)
    }

    @Test
    fun `verschieben aendert nur die Reihenfolge`() {
        val (a, spiele) = Areas.EMPTY.with("Spiele")
        val (areas, medien) = a.with("Medien")
        val front = areas.move(medien, 0)
        assertNull(front.error)
        assertEquals(listOf("Medien", "Apps", "Spiele", "Geschäftlich"), front.areas.list.map { it.name })
        assertEquals(listOf("Apps", "Medien", "Spiele", "Geschäftlich"), areas.move(spiele, 2).areas.list.map { it.name })
        assertEquals(
            listOf("Spiele", "Medien", "Apps", "Geschäftlich"),
            areas.move(Areas.DEFAULT_ID, 2).areas.list.map { it.name },
        )
        assertEquals(areas, areas.move(spiele, 1).areas)
    }

    @Test
    fun `verschieben weist unbekannte Kennung und Position ausserhalb ab`() {
        val (areas, id) = Areas.EMPTY.with("Spiele")
        assertRejected(areas, areas.move("gibt-es-nicht", 0), AreaError.UNKNOWN_AREA)
        assertRejected(areas, areas.move(id, -1), AreaError.INVALID_POSITION)
        assertRejected(areas, areas.move(id, 3), AreaError.INVALID_POSITION)
    }

    @Test
    fun `zuordnen - jede App steht in genau einem Bereich`() {
        val (a, spiele) = Areas.EMPTY.with("Spiele")
        val (areas, medien) = a.with("Medien")
        val first = areas.assign(game, spiele).areas
        assertEquals(spiele, first.areaOf(game).id)
        val moved = first.assign(game, medien).areas
        assertEquals(medien, moved.areaOf(game).id)
        assertEquals(mapOf(game to medien), moved.assignments)
        // Zurück in den Standardbereich heißt: keine Zuordnung mehr.
        val back = moved.assign(game, Areas.DEFAULT_ID)
        assertNull(back.error)
        assertTrue(back.areas.assignments.isEmpty())
        assertEquals(Areas.EMPTY.default, back.areas.areaOf(game))
    }

    @Test
    fun `zuordnen weist unbekannten Bereich ab`() {
        val areas = Areas.EMPTY
        assertRejected(areas, areas.assign(game, "gibt-es-nicht"), AreaError.UNKNOWN_AREA)
    }

    @Test
    fun `verstecken und zeigen behalten die Zuordnung`() {
        val (created, id) = Areas.EMPTY.with("Spiele")
        val areas = created.assign(game, id).areas
        val hidden = areas.hide(game)
        assertTrue(hidden.isHidden(game))
        assertFalse(hidden.isHidden(mail))
        assertEquals(hidden, hidden.hide(game)) // zweimal verstecken ändert nichts
        val shown = hidden.show(game)
        assertFalse(shown.isHidden(game))
        assertEquals(id, shown.areaOf(game).id)
        assertEquals(areas, shown)
        assertEquals(areas, areas.show(mail)) // nicht versteckte App zeigen ändert nichts
    }

    @Test
    fun `gleiche Zustaende sind gleich`() {
        val a = Areas.EMPTY.hide(mail)
        val b = Areas.EMPTY.hide(mail)
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, Areas.EMPTY)
    }

    @Test
    fun `of laesst Ungueltiges einzeln weg und ergaenzt den Standardbereich`() {
        val areas = Areas.of(
            listOf(
                Area("b1", "Spiele"),
                Area("b1", "Doppelte Kennung"),
                Area("b2", "spiele"),
                Area("b3", "  "),
                Area("b4", "z".repeat(41)),
                Area("b/5", "Ungültige Kennung"),
                Area("b6", "Geschäftlich"),
                Area("b7", "Apps"),
                Area("b8", " Medien "),
            ),
            assignments = mapOf(game to "b1", mail to "b2", AppKey("org.example.x", "X", 0) to Areas.DEFAULT_ID),
            hidden = setOf(mail),
        )
        assertEquals(
            listOf(Area("apps", "Apps"), Area("b1", "Spiele"), Area("b8", "Medien"), Area("work", "Geschäftlich")),
            areas.list,
        )
        assertEquals(mapOf(game to "b1"), areas.assignments)
        assertEquals(setOf(mail), areas.hidden)
    }

    @Test
    fun `of behaelt Lage und Namen des Standardbereichs, ungueltiger Name wird Apps`() {
        val kept = Areas.of(
            listOf(Area("b1", "Spiele"), Area(Areas.DEFAULT_ID, "Alles"), Area("b2", "alles")),
            emptyMap(),
            emptySet(),
        )
        assertEquals(listOf("Spiele", "Alles", "Geschäftlich"), kept.list.map { it.name })
        val fallback = Areas.of(listOf(Area("b1", "Spiele"), Area(Areas.DEFAULT_ID, "")), emptyMap(), emptySet())
        assertEquals(
            listOf(Area("b1", "Spiele"), Area(Areas.DEFAULT_ID, "Apps"), Area(Areas.WORK_ID, Areas.WORK_NAME)),
            fallback.list,
        )
    }
}
