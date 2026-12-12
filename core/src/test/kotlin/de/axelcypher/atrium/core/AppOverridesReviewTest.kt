package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Review Schritt 20: Randfälle von AppOverrides, AppOverridesJson und der Suche nach beiden Namen. */
class AppOverridesReviewTest {
    private val search = AppSearch(Locale.GERMANY)

    private fun entry(pkg: String, label: String, serial: Long = 0, kind: ProfileKind = ProfileKind.MAIN) =
        AppEntry(AppKey("org.example.$pkg", "Main", serial), label, kind)

    @Test
    fun `langer Systemname zuruecksetzen ist kein Fehler`() {
        val long = entry("long", "L".repeat(60))
        val named = AppOverrides.EMPTY.rename(long, "Kurz").overrides
        val reset = named.rename(long, "L".repeat(60))
        assertNull(reset.error)
        assertTrue(reset.overrides.isEmpty())
    }

    @Test
    fun `Systemname in anderer Normalform setzt zurueck`() {
        val cafe = entry("cafe", "Café")
        val named = AppOverrides.EMPTY.rename(cafe, "Kaffee").overrides
        assertTrue(named.rename(cafe, "Café").overrides.isEmpty())
    }

    @Test
    fun `Symbol auf sich selbst in anderer Schreibweise faellt beim Lesen weg`() {
        val read = checkNotNull(
            AppOverridesJson.decode("""{"version":1,"apps":{"org.example.a/A#0":{"name":"Eins","icon":{"app":"org.example.a/A#00"}}}}"""),
        )
        assertEquals(AppOverride(name = "Eins"), read[AppKey("org.example.a", "A", 0)])
    }

    @Test
    fun `Name null und Zeichnung mit Pfad fallen einzeln weg`() {
        val read = checkNotNull(
            AppOverridesJson.decode(
                """{"version":1,"apps":{
                  "org.example.a/A#0":{"name":null,"icon":{"pack":"org.example.icons","drawable":"a"}},
                  "org.example.b/B#0":{"name":"Zwei","icon":{"pack":"org.example.icons","drawable":"../b"}}
                }}""",
            ),
        )
        assertEquals(AppOverride(icon = AreaIcon.Pack("org.example.icons", "a")), read[AppKey("org.example.a", "A", 0)])
        assertEquals(AppOverride(name = "Zwei"), read[AppKey("org.example.b", "B", 0)])
    }

    @Test
    fun `50 Emoji ueberstehen Speichern und Lesen`() {
        val app = entry("emoji", "Emoji")
        val name = "🎲".repeat(AppOverrides.MAX_NAME_LENGTH)
        val saved = AppOverrides.EMPTY.rename(app, name).overrides
        assertEquals(name, AppOverridesJson.decode(AppOverridesJson.encode(saved))?.get(app.key)?.name)
    }

    @Test
    fun `veraltete Fristen fuer Apps ohne Eintrag verschwinden`() {
        val music = AppKey("org.example.music", "Main", 0)
        val overrides = AppOverrides.EMPTY.setIcon(music, AreaIcon.Pack("org.example.icons", "m")).overrides
        val stale = mapOf(AppKey("org.example.gone", "Main", 0) to 0L)
        val sweep = overrides.sweep(listOf(AppKey("org.example.mail", "Main", 0)), stale, now = 5, seen = setOf(music))
        assertEquals(mapOf(music to 5L), sweep.missingSince)
        assertSame(overrides, sweep.overrides)
    }

    @Test
    fun `Treffer nur im Originalnamen stehen nach besseren Treffern im eigenen Namen`() {
        val maps = entry("maps", "Maps")
        val post = entry("mail", "Mail")
        val overrides = AppOverrides.EMPTY.rename(post, "Post").overrides.rename(maps, "Mail Karte").overrides
        val shown = search.sorted(listOf(maps, post).map(overrides::apply))
        // „Mail Karte“ beginnt mit „mail“ (Stufe 1), „Post“ nur über den Originalnamen „Mail“ (auch Stufe 1):
        // gleiche Stufe, also alphabetisch nach dem angezeigten Namen.
        assertEquals(listOf("Mail Karte", "Post"), search.filter(shown, "mail").map { it.label })
        // „kar“: nur „Mail Karte“ (Wortanfang).
        assertEquals(listOf("Mail Karte"), search.filter(shown, "kar").map { it.label })
    }

    @Test
    fun `gleicher eigener Name ordnet nach Profil, dann Schluessel`() {
        val work = entry("a", "A", serial = 10, kind = ProfileKind.WORK)
        val main = entry("b", "B")
        val overrides = AppOverrides.EMPTY.rename(work, "Gleich").overrides.rename(main, "Gleich").overrides
        assertEquals(listOf(main.key, work.key), search.sorted(listOf(work, main).map(overrides::apply)).map { it.key })
    }

    @Test
    fun `Eintrag mit nur unsichtbarem Namen und ohne Symbol faellt beim Lesen weg`() {
        val read = checkNotNull(AppOverridesJson.decode("""{"version":1,"apps":{"org.example.a/A#0":{"name":"‍​"}}}"""))
        assertTrue(read.isEmpty())
    }
}
