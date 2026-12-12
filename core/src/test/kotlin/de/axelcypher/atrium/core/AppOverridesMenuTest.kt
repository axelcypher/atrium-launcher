package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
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

    /** Wie das ViewModel: eigene Namen anwenden, dann nach dem angezeigten Namen sortieren. */
    private fun shown(): List<AppEntry> = search.sorted(apps.map(overrides::apply))

    @Test
    fun `sortiert nach dem eigenen Namen`() {
        assertEquals(listOf("Ärzte", "Musik", "Post"), shown().map { it.label })
    }

    @Test
    fun `A bis Z ordnet nach dem eigenen Namen`() {
        val content = MenuContent.of(shown(), Areas.EMPTY, search, "", MenuLayout.ALPHABET) { it }
        val index = (content as MenuContent.Alphabet).index
        assertEquals(listOf('A', 'M', 'P'), index.sections.map { it.letter })
        assertEquals(listOf(zoo.key), index.sections.first().apps.map { it.key })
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
        val entries = search.sorted(apps.map(renamed::apply))
        // „Mail“ beginnt mit „mail“ (Stufe 1), „Klang Mail“ hat ein Wort mit „mail“ (Stufe 2).
        assertEquals(listOf(mail.key, music.key), search.filter(entries, "mail").map { it.key })
        // Umgekehrt zählt der Originalname mit seiner besseren Stufe: „Musik“ beginnt mit „mus“.
        assertEquals(listOf(music.key), search.filter(entries, "mus").map { it.key })
    }

    @Test
    fun `ohne eigenen Namen bleibt alles beim Alten`() {
        val plain = search.sorted(apps.map(AppOverrides.EMPTY::apply))
        assertEquals(listOf("Mail", "Musik", "Zoo"), plain.map { it.label })
        assertEquals(plain.map { it.label }, plain.map { it.systemLabel })
    }
}
