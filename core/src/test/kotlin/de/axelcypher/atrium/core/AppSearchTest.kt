package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class AppSearchTest {
    private val search = AppSearch(Locale.GERMAN)

    private fun app(label: String, pkg: String = "p." + label.filter(Char::isLetterOrDigit).lowercase(), work: Boolean = false) =
        AppEntry(AppKey(pkg.ifEmpty { "p.x" }, "Main", if (work) 10 else 0), label, work)

    @Test
    fun `normalize ignoriert Schreibung, Akzente und Satzzeichen`() {
        assertEquals("kalender", AppSearch.normalize("Kälender"))
        assertEquals("strasse", AppSearch.normalize("Straße"))
        assertEquals("home assistant", AppSearch.normalize("  Home-Assistant! "))
        assertEquals("cafe", AppSearch.normalize("Café"))
        assertEquals("", AppSearch.normalize(" .,- "))
    }

    @Test
    fun `sortiert deutsch mit Umlauten neben dem Grundbuchstaben`() {
        val sorted = search.sorted(listOf(app("Zoom"), app("Ärzte"), app("Amazon"), app("bring")))
        assertEquals(listOf("Amazon", "Ärzte", "bring", "Zoom"), sorted.map { it.label })
    }

    @Test
    fun `gleicher Name - Hauptprofil vor Arbeitsprofil`() {
        val sorted = search.sorted(listOf(app("Chrome", work = true), app("Chrome")))
        assertEquals(listOf(false, true), sorted.map { it.isWork })
    }

    @Test
    fun `leere Suche liefert alle alphabetisch`() {
        val result = search.filter(listOf(app("b"), app("a")), "   ")
        assertEquals(listOf("a", "b"), result.map { it.label })
    }

    @Test
    fun `reiht Anfang vor Wortanfang vor Initialen vor Teilwort`() {
        val apps = listOf(
            app("Shazam"),            // enthält "ha" mitten im Wort
            app("Home Assistant"),    // Initialen "ha"
            app("Google Hangouts"),   // Wort beginnt mit "ha"
            app("Halo"),              // Name beginnt mit "ha"
        )
        assertEquals(
            listOf("Halo", "Google Hangouts", "Home Assistant", "Shazam"),
            search.filter(apps, "ha").map { it.label },
        )
    }

    @Test
    fun `findet ohne Leerzeichen und ohne Umlaut`() {
        val apps = listOf(app("Home Assistant"), app("Mähroboter"))
        assertEquals(listOf("Home Assistant"), search.filter(apps, "homeass").map { it.label })
        assertEquals(listOf("Mähroboter"), search.filter(apps, "mahro").map { it.label })
        assertEquals(listOf("Mähroboter"), search.filter(apps, "MÄH").map { it.label })
    }

    @Test
    fun `kein Treffer liefert leere Liste`() {
        assertEquals(emptyList<AppEntry>(), search.filter(listOf(app("Spotify")), "xyz"))
    }

    @Test
    fun `AppKey Textform hin und zurueck`() {
        val key = AppKey("com.example.app", "com.example.app.MainActivity", 11)
        assertEquals("com.example.app/com.example.app.MainActivity#11", key.toString())
        assertEquals(key, AppKey.parse(key.toString()))
    }

    @Test
    fun `AppKey parse lehnt kaputte Texte ab`() {
        listOf("", "nur", "/Klasse#1", "paket/#1", "paket/Klasse#", "paket/Klasse#x", "paket/Klasse#-1", "pa#ket/K#1")
            .forEach { assertNull(it, AppKey.parse(it)) }
    }
}
