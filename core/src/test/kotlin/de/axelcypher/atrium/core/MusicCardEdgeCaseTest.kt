package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * Randfälle von Wahl der Sitzung und Texten der Musik-Karte (aus Review 07); Pakete, Titel und Interpreten erfunden.
 */
class MusicCardEdgeCaseTest {
    private fun session(name: String, state: PlayerState) = PlayerSession("org.example.$name", state)

    private fun choose(vararg sessions: PlayerSession) = MusicCard.choose(sessions.toList()) { it }

    @Test
    fun `nur gestoppte oder andere Sitzungen ergeben keine Karte`() {
        assertNull(choose(session("a", PlayerState.OTHER), session("b", PlayerState.OTHER)))
    }

    @Test
    fun `spielende hinter vielen pausierten gewinnt`() {
        val playing = session("d", PlayerState.PLAYING)
        assertSame(
            playing,
            choose(
                session("a", PlayerState.PAUSED),
                session("b", PlayerState.OTHER),
                session("c", PlayerState.PAUSED),
                playing,
            ),
        )
    }

    @Test
    fun `bei mehreren gleichen gilt die Reihenfolge des Systems`() {
        val first = session("a", PlayerState.PAUSED)
        val second = session("a", PlayerState.PAUSED)
        // Gleiche Werte, verschiedene Elemente: die Wahl liefert das erste.
        val items = listOf("eins" to first, "zwei" to second)
        assertEquals("eins", MusicCard.choose(items) { it.second }?.first)
    }

    @Test
    fun `Leerraum aller Art am Rand faellt weg`() {
        assertEquals("Die Erfundenen" + MusicCard.SEPARATOR + "Player", MusicCard.subtitle("\tDie Erfundenen\n", "Player\n"))
        assertEquals("Player", MusicCard.subtitle("\u00A0", "Player"))
    }

    @Test
    fun `Bedienungshilfen ohne Interpret und App nur der Titel, sonst leer`() {
        assertEquals("Testlied", MusicCard.spoken("Testlied", null, ""))
        assertEquals("", MusicCard.spoken(" ", " ", " "))
    }

    @Test
    fun `Trenner ist Mittelpunkt mit Leerzeichen`() {
        assertEquals(" \u00B7 ", MusicCard.SEPARATOR)
    }
}
