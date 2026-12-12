package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.util.Locale

/** Eigene Namen im App-Menü: Sortierung, A–Z, Leiste (Bereiche) und Suche nach eigenem und Originalnamen. */
class AppOverridesMenuTest {
    private val search = AppSearch(Locale.GERMANY)

    private fun app(pkg: String, label: String, profile: ProfileKind = ProfileKind.MAIN) =
        AppEntry(AppKey("org.example.$pkg", "Main", if (profile == ProfileKind.WORK) 10 else 0), label, profile)

    private val mail = app("mail", "Mail")
    private val music = app("music", "Musik")
    private val zoo = app("zoo", "Zoo")
    private val apps = listOf(mail, music, zoo)

    private val overrides = AppOverrides.EMPTY
        .rename(zoo, "Ärzte").overrides
        .rename(mail, "Post").overrides

    /** Die gezeigte Liste wie im ViewModel ([AppOverrides.applyTo]), hier mit Einträgen statt Apps. */
    private fun shown(overrides: AppOverrides = this.overrides, list: List<AppEntry> = apps): List<AppEntry> =
        overrides.applyTo(list, search, { it }) { _, entry, _ -> entry }

    /** Element der gezeigten Liste mit eigenem Symbol, wie `InstalledApp` mit `customIcon`. */
    private data class Shown(val entry: AppEntry, val icon: AreaIcon? = null)

    @Test
    fun `sortiert nach dem eigenen Namen`() {
        assertEquals(listOf("Ärzte", "Musik", "Post"), shown().map { it.label })
    }

    @Test
    fun `A bis Z ordnet nach dem eigenen Namen`() {
        val content = MenuContent.of(shown(), Areas.EMPTY, search, "", MenuLayout.ALPHABET) { it }
        val index = (content as MenuContent.Alphabet).index
        assertEquals(listOf('A', 'M', 'P'), index.sections.map { it.letter })
        assertEquals(listOf(zoo.key), index.sections.first().apps.map { (it as MenuItem.App).app.key })
    }

    @Test
    fun `Bereiche zeigen ihre Apps nach dem eigenen Namen`() {
        val content = MenuContent.of(shown(), Areas.EMPTY, search, "", MenuLayout.RAIL_LEFT) { it }
        val section = (content as MenuContent.Sections).sections.single()
        assertEquals(listOf("Ärzte", "Musik", "Post"), section.apps.map { it.label })
    }

    @Test
    fun `Suche findet eigenen und Originalnamen`() {
        assertEquals(listOf(mail.key), MenuContent.results(shown(), Areas.EMPTY, search, "post") { it }.map { it.key })
        assertEquals(listOf(mail.key), MenuContent.results(shown(), Areas.EMPTY, search, "mail") { it }.map { it.key })
        assertEquals(listOf(zoo.key), MenuContent.results(shown(), Areas.EMPTY, search, "zoo") { it }.map { it.key })
        assertEquals(listOf(zoo.key), MenuContent.results(shown(), Areas.EMPTY, search, "arz") { it }.map { it.key })
    }

    @Test
    fun `Treffer im Originalnamen zaehlen mit ihrer Stufe`() {
        // „ma“: Der Originalname „Mail“ von „Post“ beginnt damit (Stufe 1); „Musik“ enthält es nicht.
        assertEquals(listOf(mail.key), search.filter(shown(), "ma").map { it.key })
        val renamed = AppOverrides.EMPTY.rename(music, "Klang Mail").overrides
        val entries = shown(renamed)
        // „Mail“ beginnt mit „mail“ (Stufe 1), „Klang Mail“ hat ein Wort mit „mail“ (Stufe 2).
        assertEquals(listOf(mail.key, music.key), search.filter(entries, "mail").map { it.key })
        // Umgekehrt zählt der Originalname mit seiner besseren Stufe: „Musik“ beginnt mit „mus“.
        assertEquals(listOf(music.key), search.filter(entries, "mus").map { it.key })
    }

    @Test
    fun `ohne eigenen Namen bleibt alles beim Alten`() {
        val plain = shown(AppOverrides.EMPTY)
        assertEquals(listOf("Mail", "Musik", "Zoo"), plain.map { it.label })
        assertEquals(plain.map { it.label }, plain.map { it.systemLabel })
    }

    @Test
    fun `ohne Eintraege ist die Liste dieselbe, auch in ihrer Reihenfolge`() {
        val unsorted = listOf(zoo, mail)
        assertSame(unsorted, shown(AppOverrides.EMPTY, unsorted))
    }

    @Test
    fun `eigenes Symbol nur fuer Apps mit Eintrag, die uebrigen bleiben dieselben`() {
        val note = AreaIcon.Pack("org.example.icons", "music_note")
        val withIcons = overrides.setIcon(music.key, note).overrides.setIcon(mail.key, AreaIcon.App(zoo.key)).overrides
        val list = apps.map { Shown(it) }
        val calls = mutableListOf<AppKey>()
        val result = withIcons.applyTo(list, search, Shown::entry) { app, entry, icon ->
            calls += app.entry.key
            Shown(entry, icon)
        }
        assertEquals(listOf(mail.key, music.key, zoo.key), calls)
        assertEquals(
            listOf(Shown(withIcons.apply(zoo)), Shown(music, note), Shown(withIcons.apply(mail), AreaIcon.App(zoo.key))),
            result,
        )
        // Nur das Symbol, kein Name: Der Eintrag bleibt derselbe.
        assertSame(music, result[1].entry)
    }

    @Test
    fun `Apps ohne Eintrag bleiben dieselben Elemente`() {
        val list = apps.map { Shown(it) }
        val result = overrides.applyTo(list, search, Shown::entry) { _, entry, icon -> Shown(entry, icon) }
        assertSame(list[1], result.single { it.entry.key == music.key })
        assertEquals(listOf("Zoo", "Mail"), result.filter { it.entry.key != music.key }.map { it.entry.systemLabel })
    }

    @Test
    fun `gleicher angezeigter Name ordnet Haupt vor Arbeit`() {
        val work = app("mail", "Post", ProfileKind.WORK)
        val result = shown(list = listOf(work, mail, music))
        assertEquals(listOf(music.key, mail.key, work.key), result.map { it.key })
        assertEquals(listOf("Musik", "Post", "Post"), result.map { it.label })
    }
}
