package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Speicherform [AreasJson]: hin und zurück, kaputtes und fremdes JSON. */
class AreasJsonTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val game = AppKey("org.example.game", "org.example.game.Start", 11)

    private fun sample(): Areas {
        val media = Areas.EMPTY.create("Medien")
        val games = media.areas.create("Spiele „Brett“ & \"Karten\" 🎲")
        return games.areas
            .move(Areas.DEFAULT_ID, 2).areas
            .rename(Areas.DEFAULT_ID, "Alles").areas
            .assign(game, games.created?.id.orEmpty()).areas
            .assign(mail, media.created?.id.orEmpty()).areas
            .hide(game)
            .hide(AppKey("org.example.gone", "Main", 0))
    }

    @Test
    fun `hin und zurueck ergibt denselben Zustand`() {
        val areas = sample()
        assertEquals(areas, AreasJson.decode(AreasJson.encode(areas)))
        assertEquals(Areas.EMPTY, AreasJson.decode(AreasJson.encode(Areas.EMPTY)))
    }

    @Test
    fun `gleicher Zustand ergibt gleichen Text`() {
        val areas = sample()
        val again = checkNotNull(AreasJson.decode(AreasJson.encode(areas)))
        assertEquals(AreasJson.encode(areas), AreasJson.encode(again))
    }

    @Test
    fun `Textform enthaelt Fassung, Bereiche, Zuordnungen und versteckte Apps`() {
        val text = AreasJson.encode(Areas.EMPTY.hide(mail))
        assertEquals(
            """{"version":1,"areas":[{"id":"apps","name":"Apps"},{"id":"work","name":"Geschäftlich"}],"assignments":{},""" +
                """"hidden":["org.example.mail/org.example.mail.Main#0"]}""",
            text,
        )
    }

    @Test
    fun `liest das dokumentierte Beispiel`() {
        val text = """
            {
              "version": 1,
              "areas": [
                { "id": "apps", "name": "Apps" },
                { "id": "6f1c2a9e-0d1b-4c55-9a43-2f8f5b7d1e20", "name": "Medien" }
              ],
              "assignments": {
                "org.example.mail/org.example.mail.MainActivity#0": "6f1c2a9e-0d1b-4c55-9a43-2f8f5b7d1e20"
              },
              "hidden": ["org.example.game/org.example.game.Start#0"]
            }
        """.trimIndent()
        val areas = checkNotNull(AreasJson.decode(text))
        assertEquals(listOf("Apps", "Medien", "Geschäftlich"), areas.list.map { it.name })
        assertEquals("Medien", areas.areaOf(AppKey("org.example.mail", "org.example.mail.MainActivity", 0)).name)
        assertTrue(areas.isHidden(AppKey("org.example.game", "org.example.game.Start", 0)))
    }

    @Test
    fun `kaputte Datei ergibt leeren Zustand`() {
        listOf(
            "",
            "   ",
            "{",
            "kein json",
            "null",
            "[]",
            "42",
            "\"text\"",
            """{"areas":[]}""",
            """{"version":"1","areas":[]}""",
            """{"version":1.5}""",
            """{"version":null}""",
            """{"version":2,"areas":[{"id":"b1","name":"Neu"}]}""",
            """{"version":1,"areas":[{"id":"b1","name":"Halb""",
            "\u0000\u0001",
        ).forEach { assertNull(it, AreasJson.decode(it)) }
    }

    @Test
    fun `tief verschachteltes JSON - Eintrag faellt weg, sehr tief gilt als kaputt, nie ein Absturz`() {
        fun nested(depth: Int) = "[".repeat(depth) + "]".repeat(depth)
        val some = """{"version":1,"areas":[${nested(50)},{"id":"b1","name":"Medien"}]}"""
        assertEquals(listOf("Apps", "Medien", "Geschäftlich"), checkNotNull(AreasJson.decode(some)).list.map { it.name })
        assertNull(AreasJson.decode(nested(100_000)))
        assertNull(AreasJson.decode("""{"version":1,"areas":[${nested(100_000)}]}"""))
    }

    @Test
    fun `fremde Felder zaehlen nicht`() {
        val text = """
            {"version":1,"neu":{"x":[1,2]},"areas":[{"id":"b1","name":"Medien","farbe":"#fff","extra":null}],
             "assignments":{"org.example.mail/org.example.mail.Main#0":"b1"},"hidden":[],"spaeter":true}
        """.trimIndent()
        val areas = checkNotNull(AreasJson.decode(text))
        assertEquals(listOf("Apps", "Medien", "Geschäftlich"), areas.list.map { it.name })
        assertEquals("b1", areas.areaOf(mail).id)
    }

    @Test
    fun `kaputte Eintraege fallen einzeln weg`() {
        val text = """
            {"version":1,
             "areas":[
               {"id":"b1","name":"Medien"},
               {"id":"b2"},
               {"name":"ohne Kennung"},
               {"id":"b3","name":7},
               {"id":"b4","name":null},
               "kein Objekt",
               null,
               {"id":5,"name":"Zahl als Kennung"},
               {"id":"b6","name":"medien"},
               {"id":"b7","name":"Spiele"}
             ],
             "assignments":{
               "org.example.mail/org.example.mail.Main#0":"b1",
               "kaputt":"b1",
               "org.example.a/A#0":"b2",
               "org.example.b/B#0":7,
               "org.example.c/C#0":null,
               "org.example.game/org.example.game.Start#11":"b7"
             },
             "hidden":["org.example.mail/org.example.mail.Main#0", 3, null, "kaputt", {"x":1}]
            }
        """.trimIndent()
        val areas = checkNotNull(AreasJson.decode(text))
        assertEquals(listOf("apps", "b1", "b7", "work"), areas.list.map { it.id })
        assertEquals(mapOf(mail to "b1", game to "b7"), areas.assignments)
        assertEquals(setOf(mail), areas.hidden)
    }

    @Test
    fun `falsche Typen der Listen ergeben leere Listen`() {
        val text = """{"version":1,"areas":{"id":"b1"},"assignments":[1],"hidden":"x"}"""
        val areas = checkNotNull(AreasJson.decode(text))
        assertEquals(Areas.EMPTY, areas)
    }
}
