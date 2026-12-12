package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Inhalt des App-Menüs je Layout ([MenuContent.of]) und Bereich einer App ([Areas.titleOf]). */
class MenuContentLayoutTest {
    private val search = AppSearch(Locale.GERMAN)

    private fun app(label: String, profile: ProfileKind = ProfileKind.MAIN) = AppEntry(
        AppKey("org.example." + label.filter(Char::isLetterOrDigit).lowercase(), "Main", profile.ordinal.toLong()),
        label,
        profile,
    )

    private val mail = app("Mail")
    private val music = app("Musik")
    private val maps = app("Karten")
    private val game = app("4 Gewinnt")
    private val workMail = app("Mail", ProfileKind.WORK)
    private val cloneChat = app("Chat", ProfileKind.CLONE)

    private val apps = search.sorted(listOf(mail, music, maps, game, workMail, cloneChat))

    private val created = Areas.EMPTY.create("Medien")
    private val media = created.created?.id.orEmpty()
    private val areas = created.areas.assign(music.key, media).areas

    @Test
    fun `ohne Suche Akkordeon und Leisten nach Bereichen, mit ihrem Layout`() {
        for (layout in listOf(MenuLayout.ACCORDION, MenuLayout.RAIL_LEFT, MenuLayout.RAIL_RIGHT)) {
            val content = MenuContent.of(apps, areas, search, "", layout) { it }
            assertTrue(content is MenuContent.Sections)
            assertSame(layout, content.layout)
            assertEquals(listOf("Apps", "Medien", "Geschäftlich"), (content as MenuContent.Sections).sections.map { it.title })
        }
    }

    @Test
    fun `ohne Suche A bis Z nach Anfangsbuchstaben, ohne versteckte Apps, mit Arbeitsprofil`() {
        val content = MenuContent.of(apps, areas.hide(maps.key), search, " ", MenuLayout.ALPHABET) { it }
        assertTrue(content is MenuContent.Alphabet)
        assertSame(MenuLayout.ALPHABET, content.layout)
        val sections = (content as MenuContent.Alphabet).index.sections
        assertEquals(listOf('#', 'C', 'M'), sections.map { it.letter })
        assertEquals(listOf(game), sections[0].apps.map { (it as MenuItem.App).app })
        // Gleicher Name: Haupt vor Arbeit, wie in der Suche.
        assertEquals(listOf(mail, workMail, music), sections[2].apps.map { (it as MenuItem.App).app })
    }

    @Test
    fun `mit Suche in jedem Layout dieselbe Trefferliste`() {
        val expected = MenuContent.results(apps, areas, search, "ma") { it }
        for (layout in MenuLayout.entries) {
            val content = MenuContent.of(apps, areas, search, "ma", layout) { it }
            assertEquals(MenuContent.Results(layout, expected), content)
        }
    }

    @Test
    fun `leere App-Liste ergibt leere Abschnitte`() {
        val alphabet = MenuContent.of(emptyList<AppEntry>(), areas, search, "", MenuLayout.ALPHABET) { it }
        assertTrue((alphabet as MenuContent.Alphabet).index.sections.isEmpty())
        val accordion = MenuContent.of(emptyList<AppEntry>(), areas, search, "", MenuLayout.ACCORDION) { it }
        assertTrue((accordion as MenuContent.Sections).sections.isEmpty())
    }

    @Test
    fun `Bereich einer App fuer die Zeilen von A bis Z`() {
        assertEquals("Medien", areas.titleOf(music))
        assertEquals("Apps", areas.titleOf(mail))
        assertEquals("Apps", areas.titleOf(cloneChat))
        assertEquals("Geschäftlich", areas.titleOf(workMail))
        // Auch eine (wirkungslose) Zuordnung ändert nichts an „Geschäftlich“.
        assertEquals("Geschäftlich", areas.assign(workMail.key, media).areas.titleOf(workMail))
        assertEquals("Start", areas.rename(Areas.DEFAULT_ID, "Start").areas.titleOf(mail))
    }

    @Test
    fun `nur Geschaeftlich zeigt Arbeitsprofil statt der Zahl`() {
        val sections = areas.group(apps) { it }
        assertEquals(listOf(false, false, true), sections.map { it.isWork })
        assertFalse(sections.first().isWork)
    }
}
