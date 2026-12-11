package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Randfälle der Suche (aus dem unabhängigen Review zu Schritt 01 übernommen). */
class AppSearchEdgeCaseTest {
    private val search = AppSearch(Locale.GERMAN)
    private var n = 0
    private fun app(label: String, work: Boolean = false) =
        AppEntry(AppKey("p.a${n++}", "Main", if (work) 10 else 0), label, if (work) ProfileKind.WORK else ProfileKind.MAIN)

    @Test fun `sz in der Suche findet ss im Namen und umgekehrt`() {
        val apps = listOf(app("Strassenbahn"), app("Großhandel"))
        assertEquals(listOf("Strassenbahn"), search.filter(apps, "straß").map { it.label })
        assertEquals(listOf("Großhandel"), search.filter(apps, "grossh").map { it.label })
    }

    @Test fun `Bindestrich und Mehrwortsuche`() {
        val apps = listOf(app("Home-Assistant"), app("Google Hangouts"))
        assertEquals(listOf("Home-Assistant"), search.filter(apps, "home ass").map { it.label })
        assertEquals(listOf("Home-Assistant"), search.filter(apps, "home-ass").map { it.label })
        assertEquals(listOf("Google Hangouts"), search.filter(apps, "g h").map { it.label })
    }

    @Test fun `Initialen schlagen Teilwort, Wortanfang schlaegt Initialen`() {
        val apps = listOf(app("Ahab"), app("Home Assistant"), app("Banking Hamburg"))
        assertEquals(listOf("Banking Hamburg", "Home Assistant", "Ahab"), search.filter(apps, "ha").map { it.label })
    }

    @Test fun `innerhalb einer Stufe alphabetisch, Hauptprofil vor Arbeit`() {
        val apps = listOf(app("Zoom"), app("Zeit", work = true), app("Zeit"))
        val r = search.filter(apps, "z")
        assertEquals(listOf("Zeit", "Zeit", "Zoom"), r.map { it.label })
        assertEquals(listOf(ProfileKind.MAIN, ProfileKind.WORK, ProfileKind.MAIN), r.map { it.profile })
    }

    @Test fun `Grossbuchstaben-Eszett und tuerkisches I`() {
        assertEquals("strasse", AppSearch.normalize("STRAẞE"))
        assertEquals("istanbul", AppSearch.normalize("İstanbul"))
    }

    @Test fun `Akzentformen NFC und NFD gleich`() {
        assertEquals(AppSearch.normalize("Café"), AppSearch.normalize("Café"))
        assertTrue(search.filter(listOf(app("Café Bar")), "café").isNotEmpty())
    }

    @Test fun `Beobachtung - Dakuten fallen weg, oe-Schreibweise findet kein Umlaut`() {
        // Nur dokumentierend: NFD entfernt auch japanische Stimmhaftzeichen; "oe" findet "ö" nicht.
        assertEquals(AppSearch.normalize("フ"), AppSearch.normalize("ブ"))
        assertEquals(emptyList<AppEntry>(), search.filter(listOf(app("Öffi")), "oeffi"))
    }

    @Test fun `leere oder nur Satzzeichen-Suche liefert alle`() {
        val apps = listOf(app("b"), app("a"))
        assertEquals(listOf("a", "b"), search.filter(apps, "--").map { it.label })
    }
}
