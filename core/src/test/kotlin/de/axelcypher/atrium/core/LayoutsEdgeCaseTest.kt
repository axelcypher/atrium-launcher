package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Randfälle zu A–Z, Leiste, Akkordeon und Leiste der Bereiche (aus dem Review 04-layouts, Versuch 1). */
class LayoutsEdgeCaseTest {
    private val search = AppSearch(Locale.GERMAN)

    private fun entry(label: String, profile: ProfileKind = ProfileKind.MAIN, n: Int = 0) =
        AppEntry(AppKey("org.example.a${label.hashCode().toUInt()}x$n", "Main", profile.ordinal.toLong()), label, profile)

    @Test
    fun `headerIndexAt passt zu headerIndex fuer jede Zeile jedes Abschnitts`() {
        val labels = listOf("Zoom", "Ärzte", "Amazon", "4 Bilder", "Edge", "\u03A9mega", "\u00C9clair", "Bank", "Mail", "Musik", "Maps")
        val sorted = search.sorted(labels.mapIndexed { i, l -> entry(l, n = i) })
        val index = AlphabetIndex.of(sorted) { it.label }
        var flat = 0
        for (section in index.sections) {
            val header = index.headerIndex(section.letter)
            assertEquals(flat, header)
            for (k in 0..section.apps.size) assertEquals(header, index.headerIndexAt(flat + k))
            flat += 1 + section.apps.size
        }
        assertNull(index.headerIndexAt(flat))
        assertEquals(sorted.size, index.sections.sumOf { it.apps.size })
    }

    @Test
    fun `Randfaelle der Anfangsbuchstaben`() {
        // Kombinierendes Zeichen am Anfang, Thorn, Kleinbuchstaben-Digraph, türkisches I, Emoji, Tab.
        assertEquals('#', AlphabetIndex.letterOf("\u0301abc"))
        assertEquals('#', AlphabetIndex.letterOf("\u00DEing"))
        assertEquals('D', AlphabetIndex.letterOf("\u01C6emo"))
        assertEquals('I', AlphabetIndex.letterOf("\u0130stanbul"))
        assertEquals('#', AlphabetIndex.letterOf("\uD83D\uDE00 Smile"))
        assertEquals('T', AlphabetIndex.letterOf("\tTab"))
        assertEquals('S', AlphabetIndex.letterOf("\u1E9E"))
    }

    @Test
    fun `Leiste trifft jeden Buchstaben in der Mitte seines Felds`() {
        AlphabetIndex.BAR.forEachIndexed { i, letter ->
            assertEquals(letter, AlphabetIndex.barLetterAt((i + 0.5f) / AlphabetIndex.BAR.size))
        }
    }

    @Test
    fun `A bis Z enthaelt dieselben Apps wie die Bereiche, Geschaeftlich mit`() {
        val apps = search.sorted(listOf(entry("Mail"), entry("Mail", ProfileKind.WORK), entry("Chat", ProfileKind.CLONE), entry("1Password")))
        val created = Areas.EMPTY.create("Medien")
        val areas = created.areas.hide(apps.first { it.label == "Chat" }.key)
        val alphabet = MenuContent.of(apps, areas, search, "", MenuLayout.ALPHABET) { it } as MenuContent.Alphabet
        val sections = MenuContent.of(apps, areas, search, "", MenuLayout.ACCORDION) { it } as MenuContent.Sections
        assertEquals(
            sections.sections.flatMap { it.apps }.toSet(),
            alphabet.index.sections.flatMap { it.apps }.map { (it as MenuItem.App).app }.toSet(),
        )
        assertTrue(sections.sections.last().isWork)
    }

    @Test
    fun `Akkordeon - Toggle ohne Abschnitte und unbekannter Schluessel`() {
        assertEquals(setOf("x"), OpenAreas().toggle("x", emptyList()).openKeys(emptyList()))
        val s = listOf(AreaSection(Area(Areas.DEFAULT_ID, Areas.DEFAULT_NAME), listOf(1)))
        assertEquals(setOf("area:apps", "work"), OpenAreas().toggle("work", s).openKeys(s))
    }

    @Test
    fun `Leiste - leere Abschnitte und Rueckfall`() {
        val chosen = RailSelection("area:weg")
        assertEquals(RailSelection(), chosen.refresh(emptyList()))
        assertNull(chosen.selected(emptyList<AreaSection<Int>>()))
    }
}
