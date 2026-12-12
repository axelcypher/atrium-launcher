package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Speicherform der Plätze ([HomeSlotsJson], Schritt 17): hin und zurück, Textform, die alte Form (nur Apps) und kaputte
 * Daten. Pakete und Kennungen erfunden.
 */
class HomeSlotsJsonTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.MainActivity", 0)
    private val workMail = AppKey("org.example.mail", "org.example.mail.MainActivity", 10)
    private val page = HomeItem.Shortcut("org.example.browser", "page-42", 0)

    private fun sample(): HomeSlots = HomeSlots.EMPTY
        .set(HomeSlot.shortcut(0), mail)
        .set(HomeSlot.dock(2), page)
        .set(HomeSlot.dock(9), workMail)
        .set(HomeSlot.dock(4), HomeItem.Shortcut("org.example.contacts", "kontakt \"7\" / #ä 📇", 10))

    /** JSON mit genau einem Platz `dock_0` mit dem Inhalt [item] (als JSON-Text). */
    private fun oneSlot(item: String) = """{"version":1,"slots":{"dock_0":$item}}"""

    @Test
    fun `hin und zurueck ergibt dieselbe Belegung`() {
        assertEquals(sample(), HomeSlotsJson.decode(HomeSlotsJson.encode(sample())))
        assertEquals(HomeSlots.EMPTY, HomeSlotsJson.decode(HomeSlotsJson.encode(HomeSlots.EMPTY)))
    }

    @Test
    fun `Textform in der Reihenfolge der Plaetze, nur Verweise`() {
        assertEquals(
            """{"version":1,"slots":{""" +
                """"shortcut_0":{"app":"org.example.mail/org.example.mail.MainActivity#0"},""" +
                """"dock_2":{"package":"org.example.browser","shortcut":"page-42","user":0},""" +
                """"dock_4":{"package":"org.example.contacts","shortcut":"kontakt \"7\" / #ä 📇","user":10},""" +
                """"dock_9":{"app":"org.example.mail/org.example.mail.MainActivity#10"}""" +
                """}}""",
            HomeSlotsJson.encode(sample()),
        )
        assertEquals("""{"version":1,"slots":{}}""", HomeSlotsJson.encode(HomeSlots.EMPTY))
    }

    @Test
    fun `liest das dokumentierte Beispiel`() {
        val text = """
            {
              "version": 1,
              "slots": {
                "shortcut_0": { "app": "org.example.mail/org.example.mail.MainActivity#0" },
                "dock_2": { "package": "org.example.browser", "shortcut": "page-42", "user": 0 },
                "dock_9": { "app": "org.example.mail/org.example.mail.MainActivity#10" }
              }
            }
        """.trimIndent()
        val read = HomeSlotsJson.decode(text)
        assertEquals(HomeSlots.EMPTY.set(HomeSlot.shortcut(0), mail).set(HomeSlot.dock(2), page).set(HomeSlot.dock(9), workMail), read)
    }

    @Test
    fun `Namen der Plaetze wie in der alten Form`() {
        assertEquals((0..2).map { "shortcut_$it" } + (0..9).map { "dock_$it" }, HomeSlot.ALL.map(HomeSlotsJson::nameOf))
        HomeSlot.ALL.forEach { assertEquals(it, HomeSlotsJson.slotOf(HomeSlotsJson.nameOf(it))) }
        listOf("dock_10", "shortcut_3", "dock_-1", "Dock_1", "dock_01", "", "dock").forEach { assertNull(HomeSlotsJson.slotOf(it)) }
    }

    @Test
    fun `alte Form liest sich unveraendert`() {
        val values = mapOf(
            "shortcut_0" to "org.example.mail/org.example.mail.MainActivity#0",
            "shortcut_2" to "org.example.notes/.Notes#0",
            "dock_9" to "org.example.mail/org.example.mail.MainActivity#10",
        )
        val expected = HomeSlots.EMPTY
            .set(HomeSlot.shortcut(0), mail)
            .set(HomeSlot.shortcut(2), AppKey("org.example.notes", ".Notes", 0))
            .set(HomeSlot.dock(9), workMail)
        assertEquals(expected, HomeSlotsJson.decodeLegacy(values))
        // Alle 13 Plätze.
        val full = HomeSlot.ALL.associate { HomeSlotsJson.nameOf(it) to "org.example.a${it.index}/.Main#${it.group.ordinal}" }
        val read = HomeSlotsJson.decodeLegacy(full)
        HomeSlot.ALL.forEach { assertEquals(HomeItem.App(AppKey("org.example.a${it.index}", ".Main", it.group.ordinal.toLong())), read[it]) }
        // Neu geschrieben und wieder gelesen: dieselbe Belegung.
        assertEquals(read, HomeSlotsJson.decode(HomeSlotsJson.encode(read)))
    }

    @Test
    fun `alte Form - kaputte Eintraege kosten nur ihren Platz`() {
        val values = mapOf(
            "shortcut_0" to "kein Schlüssel",
            "shortcut_1" to null,
            "dock_0" to "org.example.mail/org.example.mail.MainActivity#0",
            "dock_1" to "org.example.mail/org.example.mail.MainActivity#-1",
            "dock_2" to "",
            "dock_10" to "org.example.mail/org.example.mail.MainActivity#0",
            "fremd" to "org.example.mail/org.example.mail.MainActivity#0",
        )
        assertEquals(HomeSlots.EMPTY.set(HomeSlot.dock(0), mail), HomeSlotsJson.decodeLegacy(values))
        assertEquals(HomeSlots.EMPTY, HomeSlotsJson.decodeLegacy(emptyMap()))
    }

    @Test
    fun `kaputtes JSON oder andere Fassung ergibt null`() {
        listOf(
            "",
            "kein JSON",
            "[]",
            "42",
            "\"text\"",
            "{",
            """{"slots":{}}""",
            """{"version":2,"slots":{}}""",
            """{"version":0,"slots":{}}""",
            """{"version":"1","slots":{}}""",
            """{"version":1.5,"slots":{}}""",
            """{"version":null,"slots":{}}""",
        ).forEach { assertNull(it, HomeSlotsJson.decode(it)) }
    }

    @Test
    fun `ohne oder mit kaputter Liste der Plaetze sind alle leer`() {
        assertEquals(HomeSlots.EMPTY, HomeSlotsJson.decode("""{"version":1}"""))
        assertEquals(HomeSlots.EMPTY, HomeSlotsJson.decode("""{"version":1,"slots":[]}"""))
        assertEquals(HomeSlots.EMPTY, HomeSlotsJson.decode("""{"version":1,"slots":"dock_0"}"""))
    }

    @Test
    fun `kaputter Platz bleibt allein leer`() {
        val good = """{"app":"org.example.mail/org.example.mail.MainActivity#0"}"""
        val broken = listOf(
            "null",
            "42",
            "\"org.example.mail/org.example.mail.MainActivity#0\"",
            "[]",
            "{}",
            """{"app":"kein Schlüssel"}""",
            """{"app":42}""",
            """{"app":null}""",
            """{"package":"org.example.browser","shortcut":"page-42"}""",
            """{"shortcut":"page-42","user":0}""",
            """{"package":"org.example.browser","shortcut":"","user":0}""",
            """{"package":" ","shortcut":"page-42","user":0}""",
            """{"package":"org.example.browser","shortcut":42,"user":0}""",
            """{"package":42,"shortcut":"page-42","user":0}""",
            """{"package":"org.example.browser","shortcut":"page-42","user":"0"}""",
            """{"package":"org.example.browser","shortcut":"page-42","user":-1}""",
            """{"package":"org.example.browser","shortcut":"page-42","user":1.5}""",
            """{"package":"org.example.browser","shortcut":"page-42","user":0,"app":"org.example.mail/org.example.mail.MainActivity#0"}""",
        )
        broken.forEach { item ->
            val text = """{"version":1,"slots":{"dock_0":$item,"dock_1":$good}}"""
            val read = HomeSlotsJson.decode(text)
            assertEquals(item, HomeSlots.EMPTY.set(HomeSlot.dock(1), mail), read)
        }
    }

    @Test
    fun `unbekannte Plaetze und Felder zaehlen nicht`() {
        val text = """{"version":1,"extra":true,"slots":{"dock_10":{"app":"org.example.mail/org.example.mail.MainActivity#0"},""" +
            """"fremd":{"app":"org.example.mail/org.example.mail.MainActivity#0"},""" +
            """"dock_3":{"package":"org.example.browser","shortcut":"page-42","user":0,"label":"Seite"}}}"""
        assertEquals(HomeSlots.EMPTY.set(HomeSlot.dock(3), page), HomeSlotsJson.decode(text))
    }

    @Test
    fun `eine einzelne Verknuepfung liest sich mit grosser Profilnummer`() {
        val read = HomeSlotsJson.decode(oneSlot("""{"package":"org.example.browser","shortcut":"page-42","user":${Long.MAX_VALUE}}"""))
        assertEquals(HomeItem.Shortcut("org.example.browser", "page-42", Long.MAX_VALUE), read?.get(HomeSlot.dock(0)))
    }

    @Test
    fun `Namen oder Symbole landen nie in der Speicherform`() {
        val text = HomeSlotsJson.encode(sample())
        assertTrue(listOf("label", "name", "icon").none { "\"$it\"" in text })
    }
}
