package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Abschnitte des App-Menüs ([Areas.group]) und Suche ohne versteckte Apps ([MenuContent]). */
class AreaGroupingTest {
    private val search = AppSearch(Locale.GERMAN)

    private fun app(label: String, profile: ProfileKind = ProfileKind.MAIN) = AppEntry(
        AppKey("org.example." + label.filter(Char::isLetterOrDigit).lowercase(), "Main", profile.ordinal.toLong()),
        label,
        profile,
    )

    private val mail = app("Mail")
    private val music = app("Musik")
    private val maps = app("Karten")
    private val chess = app("Schach")
    private val workMail = app("Mail", ProfileKind.WORK)
    private val workChat = app("Chat", ProfileKind.WORK)
    private val cloneChat = app("Chat", ProfileKind.CLONE)

    /** Alle Apps, sortiert wie im ViewModel. */
    private val apps = search.sorted(listOf(mail, music, maps, chess, workMail, workChat, cloneChat))

    /** Bereiche „Apps“, „Medien“, „Spiele“ in dieser Reihenfolge. */
    private val areas: Areas
    private val media: String
    private val games: String

    init {
        val one = Areas.EMPTY.create("Medien")
        val two = one.areas.create("Spiele")
        areas = two.areas
        media = one.created?.id.orEmpty()
        games = two.created?.id.orEmpty()
    }

    private fun titles(sections: List<AreaSection<AppEntry>>) = sections.map { it.title }
    private fun labels(section: AreaSection<AppEntry>) = section.apps.map { it.label }

    @Test
    fun `ohne Zuordnung steht alles in Apps, Geschaeftlich zuletzt, leere Bereiche fehlen`() {
        val sections = areas.group(apps) { it }
        assertEquals(listOf("Apps", "Geschäftlich"), titles(sections))
        assertEquals(listOf("Chat", "Karten", "Mail", "Musik", "Schach"), labels(sections[0]))
        assertEquals(listOf(ProfileKind.CLONE), sections[0].apps.filter { it.label == "Chat" }.map { it.profile })
        assertEquals(listOf("Chat", "Mail"), labels(sections[1]))
        assertEquals(Areas.WORK_ID, sections[1].area.id)
        assertTrue(sections[1].isWork)
    }

    @Test
    fun `Bereiche in ihrer Reihenfolge, darin alphabetisch`() {
        val assigned = areas.assign(chess.key, games).areas
            .assign(music.key, media).areas
            .assign(maps.key, media).areas
        val sections = assigned.group(apps) { it }
        assertEquals(listOf("Apps", "Medien", "Spiele", "Geschäftlich"), titles(sections))
        assertEquals(listOf("Chat", "Mail"), labels(sections[0]))
        assertEquals(listOf("Karten", "Musik"), labels(sections[1]))
        assertEquals(listOf("Schach"), labels(sections[2]))

        val moved = assigned.move(games, 0).areas.group(apps) { it }
        assertEquals(listOf("Spiele", "Apps", "Medien", "Geschäftlich"), titles(moved))
    }

    @Test
    fun `leerer Standardbereich fehlt, nur Geschaeftlich bleibt`() {
        val all = apps.filter { it.profile != ProfileKind.WORK }
            .fold(areas) { acc, app -> acc.assign(app.key, media).areas }
        assertEquals(listOf("Medien", "Geschäftlich"), titles(all.group(apps) { it }))
    }

    @Test
    fun `versteckte Apps fehlen, auch aus dem Arbeitsprofil, und ihr Bereich faellt weg, wenn er leer wird`() {
        val state = areas.assign(chess.key, games).areas.hide(chess.key).hide(workMail.key).hide(workChat.key)
        val sections = state.group(apps) { it }
        assertEquals(listOf("Apps"), titles(sections))
        assertTrue(sections.flatMap { it.apps }.none { state.isHidden(it.key) })
        // Liste der versteckten Apps: Reihenfolge der (sortierten) App-Liste.
        assertEquals(listOf(workChat, workMail, chess), state.hiddenOf(apps) { it })
    }

    @Test
    fun `ohne Arbeitsprofil fehlt Geschaeftlich`() {
        val sections = areas.group(apps.filter { it.profile != ProfileKind.WORK }) { it }
        assertEquals(listOf("Apps"), titles(sections))
    }

    @Test
    fun `Zuordnung einer App aus dem Arbeitsprofil wirkt nicht`() {
        val sections = areas.assign(workMail.key, games).areas.group(apps) { it }
        assertEquals(listOf("Apps", "Geschäftlich"), titles(sections))
        assertEquals(listOf("Chat", "Mail"), labels(sections.last()))
    }

    @Test
    fun `Klon-App laesst sich wie eine aus dem Hauptprofil zuordnen`() {
        val sections = areas.assign(cloneChat.key, media).areas.group(apps) { it }
        assertEquals(listOf("Apps", "Medien", "Geschäftlich"), titles(sections))
        assertEquals(listOf(cloneChat), sections[1].apps)
    }

    @Test
    fun `verwaiste Zuordnungen bleiben erhalten und stoeren nicht`() {
        val gone = AppKey("org.example.gone", "Main", 0)
        val state = areas.assign(gone, games).areas.hide(AppKey("org.example.away", "Main", 0))
        val sections = state.group(apps) { it }
        assertEquals(listOf("Apps", "Geschäftlich"), titles(sections))
        assertEquals(games, state.areaOf(gone).id)
        // Kommt die App zurück, steht sie wieder in ihrem Bereich.
        val back = AppEntry(gone, "Zurück", ProfileKind.MAIN)
        assertEquals(listOf("Apps", "Spiele", "Geschäftlich"), titles(state.group(search.sorted(apps + back)) { it }))
    }

    @Test
    fun `Schluessel der Abschnitte sind eindeutig`() {
        val sections = areas.assign(chess.key, games).areas.group(apps) { it }
        val keys = sections.map { it.key } + sections.flatMap { s -> s.apps.map { it.key.toString() } }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `Menue ohne Suche gruppiert, mit Suche nach Treffern ohne Abschnitte`() {
        val state = areas.assign(music.key, media).areas
        val grouped = MenuContent.of(apps, state, search, "  ", MenuLayout.ACCORDION) { it }
        assertTrue(grouped is MenuContent.Sections)
        assertEquals(listOf("Apps", "Medien", "Geschäftlich"), titles((grouped as MenuContent.Sections).sections))

        val found = MenuContent.of(apps, state, search, "ma", MenuLayout.ACCORDION) { it }
        assertTrue(found is MenuContent.Results)
        // Nach Güte: Name beginnt mit „ma“ (beide Mail) vor Wortanfang; Bereiche spielen keine Rolle.
        assertEquals(listOf(mail, workMail), (found as MenuContent.Results).apps)
    }

    @Test
    fun `Suche findet keine versteckten Apps`() {
        val state = areas.hide(mail.key).hide(workChat.key)
        assertEquals(listOf(workMail), MenuContent.results(apps, state, search, "mail") { it })
        assertEquals(listOf(cloneChat), MenuContent.results(apps, state, search, "chat") { it })
        assertEquals(apps - mail - workChat, MenuContent.results(apps, state, search, "--") { it })
    }

    @Test
    fun `Gruppierung arbeitet mit eigenen Typen der Oberflaeche`() {
        data class Row(val entry: AppEntry, val paused: Boolean)
        val rows = apps.map { Row(it, it.profile == ProfileKind.WORK) }
        val sections = areas.group(rows) { it.entry }
        assertEquals(listOf(true, true), sections.last().apps.map { it.paused })
        assertEquals(rows.filter { it.entry.label == "Musik" }, MenuContent.results(rows, areas, search, "mus") { it.entry })
    }
}
