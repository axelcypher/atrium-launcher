package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Speicherform [AppOverridesJson]: hin und zurück, Textform, kaputtes und fremdes JSON. */
class AppOverridesJsonTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val music = AppKey("org.example.music", "org.example.music.Player", 0)
    private val notes = AppKey("org.example.notes", "org.example.notes.Main", 10)

    private fun sample(): AppOverrides {
        val entry = AppEntry(notes, "Notes", ProfileKind.WORK)
        return AppOverrides.EMPTY
            .rename(AppEntry(mail, "Mail", ProfileKind.MAIN), "Post „Eingang“ & \"Ausgang\" 📬").overrides
            .setIcon(music, AreaIcon.Pack("org.example.icons", "music_note")).overrides
            .rename(entry, "Notizen").overrides
            .setIcon(notes, AreaIcon.App(mail)).overrides
    }

    @Test
    fun `hin und zurueck ergibt denselben Zustand`() {
        val overrides = sample()
        assertEquals(overrides, AppOverridesJson.decode(AppOverridesJson.encode(overrides)))
        assertEquals(AppOverrides.EMPTY, AppOverridesJson.decode(AppOverridesJson.encode(AppOverrides.EMPTY)))
    }

    @Test
    fun `Textform ist sortiert und enthaelt nur Gesetztes`() {
        assertEquals(
            """{"version":1,"apps":{""" +
                """"org.example.mail/org.example.mail.Main#0":{"name":"Post „Eingang“ & \"Ausgang\" 📬"},""" +
                """"org.example.music/org.example.music.Player#0":{"icon":{"pack":"org.example.icons","drawable":"music_note"}},""" +
                """"org.example.notes/org.example.notes.Main#10":{"name":"Notizen","icon":{"app":"org.example.mail/org.example.mail.Main#0"}}""" +
                """}}""",
            AppOverridesJson.encode(sample()),
        )
        assertEquals("""{"version":1,"apps":{}}""", AppOverridesJson.encode(AppOverrides.EMPTY))
    }

    @Test
    fun `liest das dokumentierte Beispiel`() {
        val text = """
            {
              "version": 1,
              "apps": {
                "org.example.mail/org.example.mail.MainActivity#0": { "name": "Post" },
                "org.example.music/org.example.music.Player#0": {
                  "icon": { "pack": "org.example.icons", "drawable": "music_note" } },
                "org.example.notes/org.example.notes.Main#10": {
                  "name": "Notizen", "icon": { "app": "org.example.notes/org.example.notes.Main#0" } }
              }
            }
        """.trimIndent()
        val read = checkNotNull(AppOverridesJson.decode(text))
        assertEquals(AppOverride(name = "Post"), read[AppKey("org.example.mail", "org.example.mail.MainActivity", 0)])
        assertEquals(AppOverride(icon = AreaIcon.Pack("org.example.icons", "music_note")), read[music])
        assertEquals(
            AppOverride(name = "Notizen", icon = AreaIcon.App(AppKey("org.example.notes", "org.example.notes.Main", 0))),
            read[notes],
        )
    }

    @Test
    fun `kaputte oder fremde Datei ergibt null`() {
        assertNull(AppOverridesJson.decode(""))
        assertNull(AppOverridesJson.decode("kein json"))
        assertNull(AppOverridesJson.decode("""["version",1]"""))
        assertNull(AppOverridesJson.decode("""{"apps":{}}"""))
        assertNull(AppOverridesJson.decode("""{"version":2,"apps":{}}"""))
        assertNull(AppOverridesJson.decode("""{"version":"1","apps":{}}"""))
        assertNull(AppOverridesJson.decode("""{"version":1.5,"apps":{}}"""))
    }

    @Test
    fun `fehlende oder falsche Liste ergibt keinen Eintrag`() {
        assertEquals(AppOverrides.EMPTY, AppOverridesJson.decode("""{"version":1}"""))
        assertEquals(AppOverrides.EMPTY, AppOverridesJson.decode("""{"version":1,"apps":[1,2]}"""))
    }

    @Test
    fun `kaputte Eintraege kosten nur sich selbst`() {
        val text = """
            {"version":1,"unbekannt":true,"apps":{
              "kein Schlüssel":{"name":"Weg"},
              "org.example.a/A#0":"kein Objekt",
              "org.example.b/B#0":{"name":42,"icon":{"pack":"org.example.icons","drawable":"b"}},
              "org.example.c/C#0":{"name":"Drei","icon":{"pack":"kein paket!","drawable":"c"}},
              "org.example.d/D#0":{"name":"   ","icon":{"app":"kaputt"}},
              "org.example.e/E#0":{"name":"${"x".repeat(51)}"},
              "org.example.f/F#0":{"name":"Sechs","icon":"falsch","neu":1},
              "org.example.g/G#0":{"icon":{"app":"org.example.g/G#0"}},
              "org.example.h/H#0":null
            }}
        """.trimIndent()
        val read = checkNotNull(AppOverridesJson.decode(text))
        assertEquals(
            mapOf(
                AppKey("org.example.b", "B", 0) to AppOverride(icon = AreaIcon.Pack("org.example.icons", "b")),
                AppKey("org.example.c", "C", 0) to AppOverride(name = "Drei"),
                AppKey("org.example.f", "F", 0) to AppOverride(name = "Sechs"),
            ),
            read.entries,
        )
    }

    @Test
    fun `zwei Schreibweisen desselben Schluessels zaehlen einmal`() {
        val read = checkNotNull(
            AppOverridesJson.decode("""{"version":1,"apps":{"org.example.a/A#01":{"name":"Erst"},"org.example.a/A#1":{"name":"Dann"}}}"""),
        )
        assertEquals(mapOf(AppKey("org.example.a", "A", 1) to AppOverride(name = "Erst")), read.entries)
    }

    @Test
    fun `Namen werden beim Lesen bereinigt`() {
        val read = checkNotNull(AppOverridesJson.decode("""{"version":1,"apps":{"org.example.a/A#0":{"name":"  Zwei   Worte "}}}"""))
        assertEquals("Zwei Worte", read[AppKey("org.example.a", "A", 0)]?.name)
        assertTrue(read.entries.size == 1)
    }
}
