package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Speicherform der Ordner ([FoldersJson]) und Ordner auf den Plätzen ([HomeSlotsJson], Schritt 18): hin und zurück,
 * Textform, alte Daten ohne Ordner und kaputte Daten. Pakete, Kennungen und Namen erfunden.
 */
class FoldersJsonTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val chat = AppKey("org.example.chat", "org.example.chat.Main", 0)
    private val workMail = AppKey("org.example.mail", "org.example.mail.Main", 10)

    private val sample = Folders.of(
        listOf(
            AppFolder("f-1", "Spiele \"Retro\" ä", listOf(mail, chat), Areas.DEFAULT_ID),
            AppFolder("f_2", "Start", listOf(workMail, mail)),
        ),
    )

    @Test
    fun `hin und zurueck ergibt dieselben Ordner`() {
        assertEquals(sample, FoldersJson.decode(FoldersJson.encode(sample)))
        assertEquals(Folders.EMPTY, FoldersJson.decode(FoldersJson.encode(Folders.EMPTY)))
    }

    @Test
    fun `Textform mit Bereich nur im App-Menue`() {
        assertEquals(
            """{"version":1,"folders":[""" +
                """{"id":"f-1","name":"Spiele \"Retro\" ä","area":"apps",""" +
                """"apps":["org.example.mail/org.example.mail.Main#0","org.example.chat/org.example.chat.Main#0"]},""" +
                """{"id":"f_2","name":"Start",""" +
                """"apps":["org.example.mail/org.example.mail.Main#10","org.example.mail/org.example.mail.Main#0"]}""" +
                """]}""",
            FoldersJson.encode(sample),
        )
        assertEquals("""{"version":1,"folders":[]}""", FoldersJson.encode(Folders.EMPTY))
    }

    @Test
    fun `kaputter Text oder andere Fassung ergibt null`() {
        assertNull(FoldersJson.decode(""))
        assertNull(FoldersJson.decode("{kaputt"))
        assertNull(FoldersJson.decode("[]"))
        assertNull(FoldersJson.decode("""{"folders":[]}"""))
        assertNull(FoldersJson.decode("""{"version":"1","folders":[]}"""))
        assertNull(FoldersJson.decode("""{"version":2,"folders":[]}"""))
    }

    @Test
    fun `kaputte Ordner und Apps fallen einzeln weg`() {
        val app = "\"org.example.mail/org.example.mail.Main#0\""
        val chatText = "\"org.example.chat/org.example.chat.Main#0\""
        val text = """{"version":1,"neu":true,"folders":[""" +
            """"kein Objekt",""" +
            """{"name":"Ohne Kennung","apps":[$app]},""" +
            """{"id":"x","name":7,"apps":[$app]},""" +
            """{"id":"y","name":"Bereich kein Text","area":3,"apps":[$app]},""" +
            """{"id":"z","name":"Ohne Apps"},""" +
            """{"id":"gut","name":"Gut","area":"apps","farbe":"rot","apps":[7,"kaputt",$app,$app,$chatText]},""" +
            """{"id":"leer","name":"Nur Kaputtes","apps":["kaputt"]}""" +
            """]}"""
        val read = FoldersJson.decode(text)
        assertEquals(listOf("gut"), read?.list?.map { it.id })
        assertEquals(listOf(mail, chat), read?.find("gut")?.apps)
        assertEquals(Areas.DEFAULT_ID, read?.find("gut")?.area)
    }

    @Test
    fun `Platz mit Ordner hin und zurueck`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), mail).set(HomeSlot.dock(3), HomeItem.Folder("f_2"))
        val text = HomeSlotsJson.encode(slots)
        assertEquals(
            """{"version":1,"slots":{"dock_0":{"app":"org.example.mail/org.example.mail.Main#0"},"dock_3":{"folder":"f_2"}}}""",
            text,
        )
        assertEquals(slots, HomeSlotsJson.decode(text))
    }

    @Test
    fun `alte Plaetze ohne Ordner lesen sich unveraendert`() {
        // Speicherform vor Schritt 18 (Fassung 1): dieselbe Nummer, dieselben Plätze.
        val old = """{"version":1,"slots":{"shortcut_0":{"app":"org.example.mail/org.example.mail.Main#0"},""" +
            """"dock_2":{"package":"org.example.browser","shortcut":"page-42","user":0}}}"""
        val slots = HomeSlotsJson.decode(old)
        assertEquals(HomeItem.App(mail), slots?.get(HomeSlot.shortcut(0)))
        assertEquals(HomeItem.Shortcut("org.example.browser", "page-42", 0), slots?.get(HomeSlot.dock(2)))
        assertEquals(emptySet<String>(), slots?.folders)
        assertEquals(old, slots?.let(HomeSlotsJson::encode))
    }

    @Test
    fun `kaputter Platz mit Ordner bleibt allein leer`() {
        val text = """{"version":1,"slots":{""" +
            """"dock_0":{"folder":"kaputt/id"},""" +
            """"dock_1":{"folder":7},""" +
            """"dock_2":{"folder":"f1","app":"org.example.mail/org.example.mail.Main#0"},""" +
            """"dock_3":{"folder":""},""" +
            """"dock_4":{"folder":"f1"}""" +
            """}}"""
        val slots = HomeSlotsJson.decode(text)
        (0..3).forEach { assertNull(slots?.get(HomeSlot.dock(it))) }
        assertEquals(HomeItem.Folder("f1"), slots?.get(HomeSlot.dock(4)))
        assertEquals(setOf("f1"), slots?.folders)
        assertEquals(HomeSlot.dock(4), slots?.slotOf("f1"))
    }
}
