package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Symbol-Auswahl der Bereiche ([IconChoice]) und die Zeichnungen eines Packs aus `appfilter.xml`. */
class IconChoiceTest {
    private val names = listOf("music", "google_maps", "maps_alt", "camera", "music_note", "smart_home")

    @Test
    fun `lesbarer Name ersetzt Unterstriche`() {
        assertEquals("google maps", IconChoice.label("google_maps"))
        assertEquals("a b", IconChoice.label("__a___b_"))
        assertEquals("___", IconChoice.label("___"))
        assertEquals("camera2", IconChoice.label("camera2"))
    }

    @Test
    fun `ohne Suche alle in ihrer Reihenfolge`() {
        assertEquals(names, IconChoice.filter(names, ""))
        assertEquals(names, IconChoice.filter(names, "  _ "))
    }

    @Test
    fun `Suche in Stufen - Anfang, Wortanfang, enthalten`() {
        assertEquals(listOf("maps_alt", "google_maps"), IconChoice.filter(names, "maps"))
        assertEquals(listOf("music", "music_note"), IconChoice.filter(names, "MUS"))
        assertEquals(listOf("music_note"), IconChoice.filter(names, "note"))
        assertEquals(listOf("google_maps"), IconChoice.filter(names, "Google Maps"))
        assertEquals(listOf("google_maps"), IconChoice.filter(names, "lemaps"))
        assertEquals(listOf("smart_home"), IconChoice.filter(names, "smart-home"))
        assertEquals(emptyList<String>(), IconChoice.filter(names, "xyz"))
    }

    @Test
    fun `Liste aus drawable_xml - kaputte und doppelte fallen weg`() {
        val builder = IconChoice.Builder()
        assertTrue(builder.item("music"))
        assertTrue(builder.item(" camera "))
        assertFalse(builder.item("music"))
        assertFalse(builder.item(null))
        assertFalse(builder.item(""))
        assertFalse(builder.item("android:drawable/x"))
        assertFalse(builder.item("a.b"))
        assertFalse(builder.item("x".repeat(256)))
        assertEquals(listOf("music", "camera"), builder.build())
    }

    @Test
    fun `Liste aus drawable_xml ist begrenzt`() {
        val builder = IconChoice.Builder()
        repeat(IconChoice.MAX_DRAWABLES) { assertTrue(builder.item("i$it")) }
        assertFalse(builder.item("noch_eins"))
        assertEquals(IconChoice.MAX_DRAWABLES, builder.build().size)
    }

    @Test
    fun `Zeichnungen aus appfilter - Reihenfolge der Datei, ohne Doppel und ohne Kalender`() {
        val builder = IconPackFilter.Builder()
        builder.item("ComponentInfo{org.example.b/.Main}", "b_icon")
        builder.item("ComponentInfo{org.example.a/.Main}", "a_icon")
        builder.item("ComponentInfo{org.example.c/.Main}", "b_icon")
        builder.item("kaputt", "kaputt_icon")
        builder.item("ComponentInfo{org.example.d/.Main}", "bad/name")
        builder.calendar("ComponentInfo{org.example.cal/.Main}", "calendar_")
        assertEquals(listOf("b_icon", "a_icon"), builder.build().drawables)
    }
}
