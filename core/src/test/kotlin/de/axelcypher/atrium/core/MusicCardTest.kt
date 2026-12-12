package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** Wahl der Sitzung und Texte der Musik-Karte ([MusicCard]); Pakete, Titel und Interpreten erfunden. */
class MusicCardTest {
    private val player = PlayerSession("org.example.player", PlayerState.PAUSED)
    private val radio = PlayerSession("org.example.radio", PlayerState.PLAYING)
    private val podcast = PlayerSession("org.example.podcast", PlayerState.PLAYING)
    private val books = PlayerSession("org.example.books", PlayerState.PAUSED)
    private val stopped = PlayerSession("org.example.video", PlayerState.OTHER)

    private fun choose(vararg sessions: PlayerSession) = MusicCard.choose(sessions.toList()) { it }

    @Test
    fun `die erste, die spielt`() {
        assertSame(radio, choose(player, radio, podcast))
        assertSame(podcast, choose(podcast, radio))
    }

    @Test
    fun `spielt keine, die erste pausierte`() {
        assertSame(books, choose(books, player))
        assertSame(player, choose(stopped, player))
    }

    @Test
    fun `gestoppte Sitzungen zeigt die Karte nicht`() {
        assertNull(choose(stopped))
        assertSame(radio, choose(stopped, radio))
    }

    @Test
    fun `ohne Sitzung keine Karte`() {
        assertNull(choose())
    }

    @Test
    fun `waehlt die Elemente selbst`() {
        // Wie Agenda: Die Oberfläche bekommt ihr eigenes Element zurück, nicht die Sitzung ohne Android-Typen.
        val items = listOf("pausiert" to player, "spielt" to radio)
        assertEquals("spielt", MusicCard.choose(items) { it.second }?.first)
    }

    @Test
    fun `zweite Zeile Interpret und App`() {
        assertEquals("Die Erfundenen · Player", MusicCard.subtitle("Die Erfundenen", "Player"))
    }

    @Test
    fun `ohne Interpret nur die App`() {
        assertEquals("Player", MusicCard.subtitle(null, "Player"))
        assertEquals("Player", MusicCard.subtitle("", "Player"))
        assertEquals("Player", MusicCard.subtitle("  ", "Player"))
    }

    @Test
    fun `Leerraum am Rand faellt weg, ohne App nur der Interpret`() {
        assertEquals("Die Erfundenen · Player", MusicCard.subtitle(" Die Erfundenen ", " Player"))
        assertEquals("Die Erfundenen", MusicCard.subtitle("Die Erfundenen", " "))
        assertEquals("", MusicCard.subtitle(null, ""))
    }

    @Test
    fun `Bedienungshilfen lesen Titel, Interpret, App`() {
        assertEquals("Testlied, Die Erfundenen, Player", MusicCard.spoken("Testlied", "Die Erfundenen", "Player"))
        assertEquals("Testlied, Player", MusicCard.spoken("Testlied", null, "Player"))
        assertEquals("Die Erfundenen, Player", MusicCard.spoken(" ", "Die Erfundenen", "Player"))
    }
}
