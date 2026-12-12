package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aus dem Review von Schritt 14: Suche und Liste der Symbol-Auswahl mit großen und fremden Eingaben. */
class IconChoiceReviewTest {
    @Test
    fun `Suche mit Sonderzeichen wirft nicht`() {
        val index = IconChoice.Index(listOf("a_b", "c_d", "plus_one"))
        listOf("(", "[", ".*", "\\", "\$", "a.b(", "ä", "​", "+").forEach { q ->
            index.filter(q)
        }
        assertEquals(listOf("plus_one"), index.filter("plus one"))
    }

    @Test
    fun `Suche in der Hoechstzahl der Zeichnungen bleibt schnell genug fuer jede Eingabe`() {
        val names = List(IconChoice.MAX_DRAWABLES) { "icon_${it}_example_name" }
        // Angepasst an die Behebung von R6: Die Vergleichsformen entstehen einmal mit dem Index, gemessen wird die Suche.
        val index = IconChoice.Index(names)
        index.filter("warm")
        val start = System.nanoTime()
        val hits = index.filter("example")
        val ms = (System.nanoTime() - start) / 1_000_000
        println("IconChoice.Index.filter mit ${names.size} Namen: $ms ms")
        assertEquals(names.size, hits.size)
        // Grob: auf dem JVM-Rechner deutlich unter einer Sekunde (auf dem Gerät langsamer).
        assertTrue("$ms ms", ms < 1_000)
    }

    @Test
    fun `Liste bleibt bei sehr vielen Eintraegen begrenzt, auch mit Doppeln und Muell dazwischen`() {
        val builder = IconChoice.Builder()
        repeat(IconChoice.MAX_DRAWABLES * 2) { i ->
            builder.item(if (i % 3 == 0) "bad/$i" else "n${i % (IconChoice.MAX_DRAWABLES + 5)}")
        }
        assertEquals(IconChoice.MAX_DRAWABLES, builder.build().size)
        assertTrue(builder.build().all { Regex("[A-Za-z0-9_]{1,255}").matches(it) })
    }
}
