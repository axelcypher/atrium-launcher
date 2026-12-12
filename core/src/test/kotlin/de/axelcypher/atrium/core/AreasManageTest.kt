package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Bereiche verwalten (Schritt 14): „Geschäftlich“ gespeichert und verschiebbar, Symbole, Verschieben unter gezeigten. */
class AreasManageTest {
    private val search = AppSearch(Locale.GERMAN)
    private val mail = AppEntry(AppKey("org.example.mail", "Main", 0), "Mail", ProfileKind.MAIN)
    private val game = AppEntry(AppKey("org.example.game", "Main", 0), "Spiel", ProfileKind.MAIN)
    private val music = AppEntry(AppKey("org.example.music", "Main", 0), "Musik", ProfileKind.MAIN)
    private val workChat = AppEntry(AppKey("org.example.chat", "Main", 10), "Chat", ProfileKind.WORK)
    private val apps = search.sorted(listOf(mail, game, music, workChat))
    private val pack = AreaIcon.Pack("org.example.icons", "music_note")

    /** „Apps“, „Medien“, „Spiele“, „Geschäftlich“; Musik in Medien, Spiel in Spiele. */
    private val areas: Areas
    private val media: String
    private val games: String

    init {
        val one = Areas.EMPTY.create("Medien")
        val two = one.areas.create("Spiele")
        media = checkNotNull(one.created).id
        games = checkNotNull(two.created).id
        areas = two.areas.assign(music.key, media).areas.assign(game.key, games).areas
    }

    private fun titles(state: Areas) = state.group(apps) { it }.map { it.title }

    @Test
    fun `alte Datei ohne Symbol und ohne Geschaeftlich liest sich unveraendert, Geschaeftlich zuletzt`() {
        val old = """
            {"version":1,
             "areas":[{"id":"b1","name":"Medien"},{"id":"apps","name":"Alles"},{"id":"b2","name":"Spiele"}],
             "assignments":{"org.example.music/Main#0":"b1","org.example.game/Main#0":"b2"},
             "hidden":[]}
        """.trimIndent()
        val read = checkNotNull(AreasJson.decode(old))
        assertEquals(listOf("b1", "apps", "b2", "work"), read.list.map { it.id })
        assertEquals(listOf("Medien", "Alles", "Spiele", "Geschäftlich"), titles(read))
        assertTrue(read.list.all { it.icon == null })
        assertEquals("Geschäftlich", read.titleOf(workChat))
        // Gespeichert wird „Geschäftlich“ danach mit, an derselben Stelle.
        assertEquals(read, AreasJson.decode(AreasJson.encode(read)))
    }

    @Test
    fun `Geschaeftlich laesst sich verschieben, die Lage bleibt ueber Speichern und Lesen`() {
        val front = areas.move(Areas.WORK_ID, 0)
        assertNull(front.error)
        assertEquals(listOf("Geschäftlich", "Apps", "Medien", "Spiele"), titles(front.areas))
        val back = checkNotNull(AreasJson.decode(AreasJson.encode(front.areas)))
        assertEquals(listOf(Areas.WORK_ID, Areas.DEFAULT_ID, media, games), back.list.map { it.id })
        // Ein neuer Bereich kommt dann ans Ende, nicht vor „Geschäftlich“.
        val created = back.create("Neu")
        assertEquals(checkNotNull(created.created).id, created.areas.list.last().id)
    }

    @Test
    fun `Geschaeftlich laesst sich umbenennen, aber nicht loeschen und nicht zuordnen`() {
        val renamed = areas.rename(Areas.WORK_ID, " Firma ")
        assertNull(renamed.error)
        assertEquals("Firma", renamed.areas.work.name)
        assertEquals("Firma", renamed.areas.titleOf(workChat))
        assertEquals("Firma", renamed.areas.group(apps) { it }.last().title)
        assertTrue(renamed.areas.group(apps) { it }.last().isWork)
        // Der neue Name ist vergeben; der alte bleibt dem Arbeitsprofil vorbehalten (ältere Versionen verwürfen den Bereich).
        assertEquals(AreaError.RESERVED_NAME, renamed.areas.create("Geschäftlich").error)
        assertEquals(AreaError.DUPLICATE_NAME, renamed.areas.create("firma").error)
        assertEquals(AreaError.DUPLICATE_NAME, areas.rename(media, "GESCHÄFTLICH").error)

        val delete = areas.delete(Areas.WORK_ID)
        assertEquals(AreaError.WORK_AREA, delete.error)
        assertSame(areas, delete.areas)
        val assign = areas.assign(mail.key, Areas.WORK_ID)
        assertEquals(AreaError.WORK_AREA, assign.error)
        assertSame(areas, assign.areas)
        assertFalse(areas.canDelete(Areas.WORK_ID))
        assertFalse(areas.canDelete(Areas.DEFAULT_ID))
        assertFalse(areas.canDelete("gibt-es-nicht"))
        assertTrue(areas.canDelete(media))
        assertEquals(listOf(Areas.DEFAULT_ID, media, games), areas.assignable.map { it.id })
    }

    @Test
    fun `loeschen schiebt die Apps in den Standardbereich`() {
        val withMail = areas.assign(mail.key, games).areas
        val deleted = withMail.delete(games)
        assertNull(deleted.error)
        assertEquals(Areas.DEFAULT_ID, deleted.areas.areaOf(game.key).id)
        assertEquals(Areas.DEFAULT_ID, deleted.areas.areaOf(mail.key).id)
        assertEquals(mapOf(music.key to media), deleted.areas.assignments)
        assertEquals(listOf("Mail", "Spiel"), deleted.areas.group(apps) { it }.first().apps.map { it.label })
        assertEquals(listOf("Apps", "Medien", "Geschäftlich"), titles(deleted.areas))
    }

    @Test
    fun `Symbol setzen, behalten und entfernen`() {
        val set = areas.setIcon(media, pack)
        assertNull(set.error)
        assertEquals(pack, set.areas.find(media)?.icon)
        // Umbenennen und Verschieben behalten das Symbol.
        val renamed = set.areas.rename(media, "Musik").areas.move(media, 0).areas
        assertEquals(pack, renamed.find(media)?.icon)
        val appIcon = AreaIcon.App(mail.key)
        val both = renamed.setIcon(Areas.WORK_ID, appIcon).areas.setIcon(Areas.DEFAULT_ID, pack).areas
        assertEquals(appIcon, both.work.icon)
        assertEquals(pack, both.default.icon)
        assertEquals(both, AreasJson.decode(AreasJson.encode(both)))
        val cleared = both.setIcon(media, null)
        assertNull(cleared.error)
        assertNull(cleared.areas.find(media)?.icon)
        val plain = cleared.areas.setIcon(Areas.WORK_ID, null).areas.setIcon(Areas.DEFAULT_ID, null).areas
        assertEquals(areas.rename(media, "Musik").areas.move(media, 0).areas, plain)
        val unknown = areas.setIcon("gibt-es-nicht", pack)
        assertEquals(AreaError.UNKNOWN_AREA, unknown.error)
        assertSame(areas, unknown.areas)
    }

    @Test
    fun `Symbole in der Textform`() {
        val state = Areas.EMPTY.setIcon(Areas.DEFAULT_ID, pack).areas.setIcon(Areas.WORK_ID, AreaIcon.App(mail.key)).areas
        assertEquals(
            """{"version":1,"areas":[""" +
                """{"id":"apps","name":"Apps","icon":{"pack":"org.example.icons","drawable":"music_note"}},""" +
                """{"id":"work","name":"Geschäftlich","icon":{"app":"org.example.mail/Main#0"}}""" +
                """],"assignments":{},"hidden":[]}""",
            AreasJson.encode(state),
        )
    }

    @Test
    fun `kaputte Symbole fallen einzeln weg, der Bereich bleibt`() {
        val text = """
            {"version":1,"areas":[
              {"id":"b1","name":"Eins","icon":{"pack":"org.example.icons","drawable":"ok_1"}},
              {"id":"b2","name":"Zwei","icon":{"pack":"org.example.icons","drawable":"android:drawable/x"}},
              {"id":"b3","name":"Drei","icon":{"pack":"org/example","drawable":"x"}},
              {"id":"b4","name":"Vier","icon":{"pack":"org.example.icons"}},
              {"id":"b5","name":"Fünf","icon":{"app":"kaputt"}},
              {"id":"b6","name":"Sechs","icon":"text"},
              {"id":"b7","name":"Sieben","icon":{"pack":7,"drawable":true}},
              {"id":"b8","name":"Acht","icon":null},
              {"id":"b9","name":"Neun","icon":{"app":"org.example.mail/Main#0"}},
              {"id":"b10","name":"Zehn","icon":{"pack":"org.example.icons","drawable":"${"x".repeat(256)}"}}
            ]}
        """.trimIndent()
        val read = checkNotNull(AreasJson.decode(text))
        assertEquals(
            listOf("apps", "b1", "b2", "b3", "b4", "b5", "b6", "b7", "b8", "b9", "b10", "work"),
            read.list.map { it.id },
        )
        assertEquals(
            mapOf("b1" to AreaIcon.Pack("org.example.icons", "ok_1"), "b9" to AreaIcon.App(mail.key)),
            read.list.filter { it.icon != null }.associate { it.id to it.icon },
        )
    }

    @Test
    fun `ungueltige Verweise lassen sich nicht bauen`() {
        listOf("", "a/b", "a b", "a.", ".a", "a..b", "x".repeat(256)).forEach { bad ->
            assertThrows(bad, IllegalArgumentException::class.java) { AreaIcon.Pack(bad, "ok") }
        }
        listOf("", "a.b", "android:drawable/x", "a-b", "ä", "x".repeat(256)).forEach { bad ->
            assertThrows(bad, IllegalArgumentException::class.java) { AreaIcon.Pack("org.example.icons", bad) }
        }
        assertEquals("x".repeat(255), AreaIcon.Pack("org.example.icons", "x".repeat(255)).drawable)
        assertEquals(null, AreaIcon.Pack.of("org.example.icons", "x".repeat(256)))
        assertEquals(null, AreaIcon.Pack.of("org/example", "ok"))
        assertEquals(pack, AreaIcon.Pack.of("org.example.icons", "music_note"))
    }

    @Test
    fun `Geschaeftlich in der Datei - Name, Lage, Doppel und Zuordnungen`() {
        val text = """
            {"version":1,"areas":[
              {"id":"work","name":"Firma"},
              {"id":"apps","name":"Apps"},
              {"id":"b1","name":"firma"},
              {"id":"work","name":"Noch einmal"},
              {"id":"b2","name":"Geschäftlich"}
            ],"assignments":{"org.example.mail/Main#0":"work","org.example.game/Main#0":"b2"}}
        """.trimIndent()
        val read = checkNotNull(AreasJson.decode(text))
        // Ein eigener Bereich namens „Geschäftlich“ fällt weg (Name vorbehalten), seine Apps stehen in „Apps“.
        assertEquals(listOf("work" to "Firma", "apps" to "Apps"), read.list.map { it.id to it.name })
        assertEquals(emptyMap<AppKey, String>(), read.assignments)

        // Heißen beide festen Bereiche gleich, behält „Geschäftlich“ den Namen, der Standardbereich weicht aus.
        val clash = Areas.of(listOf(Area(Areas.WORK_ID, "Apps"), Area(Areas.DEFAULT_ID, "apps")), emptyMap(), emptySet())
        assertEquals(listOf("Apps", "Geschäftlich"), clash.list.map { it.name })
        assertEquals(listOf(Areas.WORK_ID, Areas.DEFAULT_ID), clash.list.map { it.id })
        // Ungültiger Name von „Geschäftlich“: der Standardname.
        val invalid = Areas.of(listOf(Area(Areas.WORK_ID, " ")), emptyMap(), emptySet())
        assertEquals(listOf("Apps", "Geschäftlich"), invalid.list.map { it.name })
    }

    @Test
    fun `verschieben unter den gezeigten Bereichen ueberspringt leere`() {
        // „Leer“ hat keine Apps und fehlt im Menü: Ein Schritt nach vorn springt über ihn hinweg.
        val created = areas.create("Leer")
        val empty = checkNotNull(created.created).id
        val withEmpty = created.areas.move(empty, 2).areas
        assertEquals(listOf(Areas.DEFAULT_ID, media, empty, games, Areas.WORK_ID), withEmpty.list.map { it.id })
        val shown = withEmpty.group(apps) { it }.map { it.area.id }
        assertEquals(listOf(Areas.DEFAULT_ID, media, games, Areas.WORK_ID), shown)

        val forward = withEmpty.moveAmong(games, shown, -1)
        assertNull(forward.error)
        assertEquals(listOf(Areas.DEFAULT_ID, games, media, empty, Areas.WORK_ID), forward.areas.list.map { it.id })
        val backward = withEmpty.moveAmong(Areas.DEFAULT_ID, shown, 1)
        assertEquals(listOf(media, Areas.DEFAULT_ID, empty, games, Areas.WORK_ID), backward.areas.list.map { it.id })
        // Ziehen über mehrere Zeilen: Geschäftlich ganz nach vorn.
        val drag = withEmpty.moveAmong(Areas.WORK_ID, shown, -3)
        assertEquals(listOf(Areas.WORK_ID, Areas.DEFAULT_ID, media, empty, games), drag.areas.list.map { it.id })
        assertEquals(listOf("Geschäftlich", "Apps", "Medien", "Spiele"), titles(drag.areas))
    }

    @Test
    fun `verschieben unter den gezeigten weist Raender und Unbekanntes ab`() {
        val shown = areas.list.map { it.id }
        listOf(
            areas.moveAmong(Areas.DEFAULT_ID, shown, -1) to AreaError.INVALID_POSITION,
            areas.moveAmong(Areas.WORK_ID, shown, 1) to AreaError.INVALID_POSITION,
            areas.moveAmong(media, shown, 0) to AreaError.INVALID_POSITION,
            areas.moveAmong(media, shown, 9) to AreaError.INVALID_POSITION,
            areas.moveAmong("gibt-es-nicht", shown + "gibt-es-nicht", -1) to AreaError.UNKNOWN_AREA,
            areas.moveAmong(media, listOf(media, "weg"), 1) to AreaError.UNKNOWN_AREA,
            areas.moveAmong(media, emptyList(), 1) to AreaError.UNKNOWN_AREA,
        ).forEach { (edit, error) ->
            assertEquals(error, edit.error)
            assertSame(areas, edit.areas)
        }
    }

    @Test
    fun `Abschnitt Geschaeftlich traegt die Kennung, der Schluessel bleibt`() {
        val section = areas.group(apps) { it }.last()
        assertEquals(Areas.WORK_ID, section.area.id)
        assertEquals("work", section.key)
        assertEquals("area:$media", areas.group(apps) { it }[1].key)
    }
}
