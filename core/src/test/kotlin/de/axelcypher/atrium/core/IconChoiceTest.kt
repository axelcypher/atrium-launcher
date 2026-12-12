package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Symbol-Auswahl der Bereiche ([IconChoice]) und die Zeichnungen eines Packs aus `appfilter.xml`. */
class IconChoiceTest {
    private val names = listOf("music", "google_maps", "maps_alt", "camera", "music_note", "smart_home")
    private val index = IconChoice.Index(names)

    @Test
    fun `lesbarer Name ersetzt Unterstriche`() {
        assertEquals("google maps", IconChoice.label("google_maps"))
        assertEquals("a b", IconChoice.label("__a___b_"))
        assertEquals("___", IconChoice.label("___"))
        assertEquals("camera2", IconChoice.label("camera2"))
    }

    @Test
    fun `ohne Suche alle in ihrer Reihenfolge`() {
        assertEquals(names, index.filter(""))
        assertEquals(names, index.filter("  _ "))
    }

    @Test
    fun `Suche in Stufen - Anfang, Wortanfang, enthalten`() {
        assertEquals(listOf("maps_alt", "google_maps"), index.filter("maps"))
        assertEquals(listOf("music", "music_note"), index.filter("MUS"))
        assertEquals(listOf("music_note"), index.filter("note"))
        assertEquals(listOf("google_maps"), index.filter("Google Maps"))
        assertEquals(listOf("google_maps"), index.filter("lemaps"))
        assertEquals(listOf("smart_home"), index.filter("smart-home"))
        assertEquals(emptyList<String>(), index.filter("xyz"))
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
        repeat(IconChoice.MAX_DRAWABLES) {
            assertFalse(builder.isFull)
            assertTrue(builder.item("i$it"))
        }
        // Voll: Das Lesen hört hier auf, jeder weitere Eintrag wird übersprungen.
        assertTrue(builder.isFull)
        assertFalse(builder.item("noch_eins"))
        assertEquals(IconChoice.MAX_DRAWABLES, builder.build().size)
    }

    @Test
    fun `leerer Index findet nichts`() {
        assertEquals(emptyList<String>(), IconChoice.Index.EMPTY.filter(""))
        assertEquals(emptyList<String>(), IconChoice.Index.EMPTY.filter("music"))
        assertSame(names, index.names)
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
