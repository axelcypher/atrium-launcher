package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Layouts ([MenuLayout]), aufgeklappte Bereiche ([OpenAreas]) und Wahl der Leiste ([RailSelection]). */
class MenuLayoutTest {
    private val apps = Area(Areas.DEFAULT_ID, Areas.DEFAULT_NAME)
    private val media = Area("medien", "Medien")
    private val games = Area("spiele", "Spiele")
    private val work = Area(Areas.WORK_ID, Areas.WORK_NAME)

    private fun section(area: Area) = AreaSection(area, listOf("x"))

    private val all = listOf(section(apps), section(media), section(games), section(work))

    @Test
    fun `Kennungen sind fest und eindeutig`() {
        // Gespeichert wird die Kennung; sie darf sich nie ändern.
        assertEquals(
            listOf("accordion", "alphabet", "rail-left", "rail-right"),
            MenuLayout.entries.map { it.id },
        )
        assertEquals(MenuLayout.entries.size, MenuLayout.entries.map { it.id }.toSet().size)
    }

    @Test
    fun `Kennung ergibt das Layout zurueck`() {
        MenuLayout.entries.forEach { assertSame(it, MenuLayout.fromId(it.id)) }
    }

    @Test
    fun `ohne oder mit unbekannter Kennung gilt das Standard-Layout Akkordeon`() {
        assertSame(MenuLayout.ACCORDION, MenuLayout.DEFAULT)
        assertSame(MenuLayout.ACCORDION, MenuLayout.fromId(null))
        assertSame(MenuLayout.ACCORDION, MenuLayout.fromId(""))
        assertSame(MenuLayout.ACCORDION, MenuLayout.fromId("grid"))
        assertSame(MenuLayout.ACCORDION, MenuLayout.fromId("ALPHABET"))
        assertSame(MenuLayout.ACCORDION, MenuLayout.fromId(" alphabet"))
    }

    @Test
    fun `nur die Leisten haben das Suchfeld unten`() {
        assertEquals(
            listOf(MenuLayout.RAIL_LEFT, MenuLayout.RAIL_RIGHT),
            MenuLayout.entries.filter { it.isRail },
        )
    }

    @Test
    fun `Akkordeon zuerst mit dem ersten Bereich offen`() {
        assertEquals(setOf("area:apps"), OpenAreas().openKeys(all))
        assertEquals(emptySet<String>(), OpenAreas().openKeys(emptyList()))
    }

    @Test
    fun `ohne Eingriff folgt das Offene dem ersten Bereich`() {
        assertEquals(setOf("area:medien"), OpenAreas().openKeys(all.drop(1)))
    }

    @Test
    fun `Aufklappen laesst die anderen offen, Zuklappen schliesst nur einen`() {
        val two = OpenAreas().toggle("area:spiele", all)
        assertEquals(setOf("area:apps", "area:spiele"), two.openKeys(all))
        val one = two.toggle("area:apps", all)
        assertEquals(setOf("area:spiele"), one.openKeys(all))
        val none = one.toggle("area:spiele", all)
        assertEquals(emptySet<String>(), none.openKeys(all))
        // Alle zu bleibt alle zu, auch wenn sich der erste Bereich ändert.
        assertEquals(emptySet<String>(), none.openKeys(all.drop(1)))
    }

    @Test
    fun `Geschaeftlich klappt auf wie jeder Bereich`() {
        val open = OpenAreas().toggle("work", all)
        assertEquals(setOf("area:apps", "work"), open.openKeys(all))
    }

    @Test
    fun `offene Bereiche bleiben gemerkt, auch wenn einer kurz fehlt`() {
        val open = OpenAreas().toggle("area:medien", all)
        val without = all.filterNot { it.key == "area:medien" }
        assertEquals(setOf("area:apps"), open.openKeys(without).intersect(without.map { it.key }.toSet()))
        assertTrue("area:medien" in open.openKeys(all))
    }

    @Test
    fun `Leiste waehlt zuerst den ersten Bereich`() {
        assertEquals("Apps", RailSelection().selected(all)?.title)
        assertNull(RailSelection().selected(emptyList<AreaSection<String>>()))
    }

    @Test
    fun `Leiste zeigt den gewaehlten Bereich, auch Geschaeftlich`() {
        assertEquals("Spiele", RailSelection("area:spiele").selected(all)?.title)
        assertEquals("Geschäftlich", RailSelection("work").selected(all)?.title)
    }

    @Test
    fun `verschwindet der gewaehlte Bereich, ist wieder der erste gewaehlt`() {
        val chosen = RailSelection("area:spiele")
        val without = all.filterNot { it.key == "area:spiele" }
        assertEquals("Apps", chosen.selected(without)?.title)
        val refreshed = chosen.refresh(without)
        assertEquals(RailSelection(), refreshed)
        // Kommt er zurück, bleibt der erste gewählt.
        assertEquals("Apps", refreshed.selected(all)?.title)
    }

    @Test
    fun `solange der gewaehlte Bereich da ist, bleibt die Wahl`() {
        val chosen = RailSelection("area:medien")
        assertSame(chosen, chosen.refresh(all))
        assertSame(chosen, chosen.refresh(all.reversed()))
        val none = RailSelection()
        assertSame(none, none.refresh(emptyList()))
    }
}
