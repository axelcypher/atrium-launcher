package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random
import de.axelcypher.atrium.core.legacy.AreasJson as LegacyAreasJson

/**
 * Aus dem Review von Schritt 14: Abwärtskompatibilität (eine Version vor Schritt 14 liest die neue Datei, Quellen unter
 * `legacy/` aus Commit 919ffde~1), Ziehen + `moveAmong` mit zufälligen Listen und Sonderfälle der Namen.
 */
class AreasManageReviewTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val game = AppKey("org.example.game", "org.example.game.Main", 0)
    private val pack = AreaIcon.Pack("org.example.icons", "music_note")

    @Test
    fun `aeltere Version liest neue Datei - Symbole uebergangen, Geschaeftlich verworfen, Zuordnungen bleiben`() {
        val created = Areas.EMPTY.create("Medien")
        val media = checkNotNull(created.created).id
        val state = created.areas.assign(mail, media).areas
            .setIcon(media, pack).areas
            .setIcon(Areas.WORK_ID, AreaIcon.App(mail)).areas
            .move(Areas.WORK_ID, 0).areas
        val old = checkNotNull(LegacyAreasJson.decode(AreasJson.encode(state)))
        assertEquals(listOf(Areas.DEFAULT_ID, media), old.list.map { it.id })
        assertEquals(media, old.areaOf(mail).id)
    }

    @Test
    fun `aeltere Version - umbenanntes Geschaeftlich steht als leerer Bereich da, zurueck bleibt es Geschaeftlich`() {
        val state = Areas.EMPTY.rename(Areas.WORK_ID, "Firma").areas
        val old = checkNotNull(LegacyAreasJson.decode(AreasJson.encode(state)))
        assertEquals(listOf("apps" to "Apps", "work" to "Firma"), old.list.map { it.id to it.name })
        // Die alte Version schreibt, die neue liest wieder: Name und Lage bleiben, Symbole wären weg.
        val back = checkNotNull(AreasJson.decode(LegacyAreasJson.encode(old)))
        assertEquals(state, back)
    }

    @Test
    fun `eigener Bereich heisst nie Geschaeftlich - so verwirft eine aeltere Version keinen Bereich`() {
        // Befund R3: Ein eigener Bereich durfte „Geschäftlich“ heißen, sobald es umbenannt war; eine ältere Version
        // verwarf ihn samt Zuordnungen. Seither ist der Name eigenen Bereichen verwehrt (angepasst an die Behebung).
        val renamed = Areas.EMPTY.rename(Areas.WORK_ID, "Firma").areas
        assertEquals(AreaError.RESERVED_NAME, renamed.create("Geschäftlich").error)
        val created = renamed.create("Spiele")
        val id = checkNotNull(created.created).id
        val state = created.areas.assign(game, id).areas
        assertEquals(AreaError.RESERVED_NAME, state.rename(id, "GESCHÄFTLICH").error)
        // „Apps“ darf so heißen: Die ältere Version zeigt ihn wieder als „Apps“, Bereiche und Zuordnungen bleiben.
        val default = state.rename(Areas.DEFAULT_ID, "Geschäftlich")
        assertNull(default.error)
        val old = checkNotNull(LegacyAreasJson.decode(AreasJson.encode(default.areas)))
        assertEquals(listOf("apps" to "Apps", id to "Spiele", "work" to "Firma"), old.list.map { it.id to it.name })
        assertEquals(id, old.areaOf(game).id)
        // Eine Datei mit einem solchen Bereich (von Hand) lesen beide Versionen gleich: Er fällt samt Zuordnung weg.
        val text = """
            {"version":1,"areas":[{"id":"apps","name":"Apps"},{"id":"b1","name":"Geschäftlich"},{"id":"work","name":"Firma"}],
             "assignments":{"$game":"b1"}}
        """.trimIndent()
        val read = checkNotNull(AreasJson.decode(text))
        assertEquals(listOf(Areas.DEFAULT_ID, Areas.WORK_ID), read.list.map { it.id })
        assertEquals(Areas.DEFAULT_ID, read.areaOf(game).id)
        val readOld = checkNotNull(LegacyAreasJson.decode(text))
        assertEquals(listOf("apps", "work"), readOld.list.map { it.id })
        assertEquals("apps", readOld.areaOf(game).id)
    }

    @Test
    fun `Ziehen und moveAmong - gezeigte wie gezogen, alle anderen behalten ihre Reihenfolge (zufaellig)`() {
        val rnd = Random(14)
        var checked = 0
        repeat(3000) {
            var state = Areas.EMPTY
            repeat(rnd.nextInt(0, 7)) { i -> state = state.create("Bereich $i").areas }
            repeat(rnd.nextInt(0, 8)) {
                state = state.move(state.list[rnd.nextInt(state.list.size)].id, rnd.nextInt(state.list.size)).areas
            }
            val ids = state.list.map { it.id }
            val shown = ids.filter { rnd.nextInt(3) != 0 }
            if (shown.size < 2) return@repeat
            val dragged = shown[rnd.nextInt(shown.size)]
            var drag = RowDrag(shown, dragged)
            repeat(rnd.nextInt(1, 5)) { drag = drag.moveBy(rnd.nextFloat() * 700f - 350f, 100f) }
            val steps = drag.steps(shown)
            val edit = state.moveAmong(dragged, shown, steps)
            if (steps == 0) {
                assertEquals(AreaError.INVALID_POSITION, edit.error)
                return@repeat
            }
            assertNull(edit.error)
            val after = edit.areas.list.map { it.id }
            assertEquals(drag.order, after.filter { it in shown })
            assertEquals(ids.filter { it != dragged }, after.filter { it != dragged })
            // Speichern und Lesen ändert die Reihenfolge nicht.
            assertEquals(after, checkNotNull(AreasJson.decode(AreasJson.encode(edit.areas))).list.map { it.id })
            checked++
        }
        assertTrue(checked > 1000)
    }

    @Test
    fun `Schritte der Bedienungshilfen - einzeln nach oben und unten bis an die Enden`() {
        var state = Areas.EMPTY
        repeat(3) { i -> state = state.create("B$i").areas }
        val shown = state.list.map { it.id }
        // Den letzten („Geschäftlich“) schrittweise ganz nach vorn: jeder Schritt sichtbar, am Anfang abgewiesen.
        var current = state
        repeat(shown.size - 1) {
            val visible = current.list.map { it.id }
            val edit = current.moveAmong(Areas.WORK_ID, visible, -1)
            assertNull(edit.error)
            assertTrue(edit.areas.list.indexOfFirst { it.id == Areas.WORK_ID } < visible.indexOf(Areas.WORK_ID))
            current = edit.areas
        }
        assertEquals(Areas.WORK_ID, current.list.first().id)
        assertEquals(AreaError.INVALID_POSITION, current.moveAmong(Areas.WORK_ID, current.list.map { it.id }, -1).error)
    }

    @Test
    fun `ohne Arbeitsprofil bleibt der Name Geschaeftlich vergeben`() {
        // „Geschäftlich“ steht ohne Arbeitsprofil weder im Menü noch in den Einstellungen, belegt aber seinen Namen.
        assertEquals(AreaError.DUPLICATE_NAME, Areas.EMPTY.create("Geschäftlich").error)
        assertEquals(AreaError.DUPLICATE_NAME, Areas.EMPTY.rename(Areas.DEFAULT_ID, "geschäftlich").error)
    }

    @Test
    fun `Loeschen eines Bereichs mit Symbol - die anderen behalten ihre Symbole und Lage`() {
        var state = Areas.EMPTY
        val a = checkNotNull(state.create("A").also { state = it.areas }.created).id
        val b = checkNotNull(state.create("B").also { state = it.areas }.created).id
        state = state.setIcon(a, pack).areas.setIcon(b, AreaIcon.App(mail)).areas.assign(game, a).areas
        val deleted = state.delete(a)
        assertNull(deleted.error)
        assertEquals(listOf(Areas.DEFAULT_ID, b, Areas.WORK_ID), deleted.areas.list.map { it.id })
        assertEquals(AreaIcon.App(mail), deleted.areas.find(b)?.icon)
        assertEquals(Areas.DEFAULT_ID, deleted.areas.areaOf(game).id)
        assertEquals(deleted.areas, AreasJson.decode(AreasJson.encode(deleted.areas)))
    }

    @Test
    fun `Symbol in der Datei - App-Verweis kein Text faellt auf das Pack zurueck, kaputter Text nicht`() {
        val text = """
            {"version":1,"areas":[
              {"id":"b1","name":"Eins","icon":{"app":7,"pack":"org.example.icons","drawable":"ok"}},
              {"id":"b2","name":"Zwei","icon":{"app":"kaputt","pack":"org.example.icons","drawable":"ok"}}
            ]}
        """.trimIndent()
        val read = checkNotNull(AreasJson.decode(text))
        assertEquals(AreaIcon.Pack("org.example.icons", "ok"), read.find("b1")?.icon)
        assertNull(read.find("b2")?.icon)
    }
}
