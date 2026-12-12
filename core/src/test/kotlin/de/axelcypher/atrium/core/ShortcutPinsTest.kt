package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Wie ein Lesen der angehefteten Verknüpfungen mit dem Stand im Speicher zusammengeht ([ShortcutPins.readGroup],
 * [ShortcutPins.merge], Review 17 R4). Pakete und Kennungen erfunden; als Wert genügt ein Name.
 */
class ShortcutPinsTest {
    private val call = HomeItem.Shortcut("org.example.contacts", "call-1", 0)
    private val chat = HomeItem.Shortcut("org.example.contacts", "chat-2", 0)
    private val page = HomeItem.Shortcut("org.example.browser", "page-3", 0)
    private val work = HomeItem.Shortcut("org.example.browser", "page-3", 10)

    @Test
    fun `lesbare Gruppe gilt wie gelesen, was fehlt, faellt weg`() {
        val before = mapOf(call to "Anrufen alt", chat to "Chat alt")
        val read = mapOf(call to "Anrufen")
        assertEquals(mapOf(call to "Anrufen"), ShortcutPins.readGroup(listOf(call, chat), read, before))
    }

    @Test
    fun `nicht lesbare Gruppe behaelt den vorigen Stand ihrer Verknuepfungen`() {
        val before = mapOf(call to "Anrufen", chat to "Chat", page to "Seite")
        assertEquals(mapOf(call to "Anrufen", chat to "Chat"), ShortcutPins.readGroup(listOf(call, chat), null, before))
        assertEquals(emptyMap<HomeItem.Shortcut, String>(), ShortcutPins.readGroup(listOf(work), null, before))
    }

    @Test
    fun `gelesen wird nur, was zur Gruppe gehoert`() {
        val read = mapOf(call to "Anrufen", page to "Seite")
        assertEquals(mapOf(call to "Anrufen"), ShortcutPins.readGroup(listOf(call), read, emptyMap()))
    }

    @Test
    fun `Gelesenes ersetzt den Stand im Speicher`() {
        val merged = ShortcutPins.merge(
            current = mapOf(call to "alt", chat to "Chat"),
            read = mapOf(call to "neu"),
            wanted = setOf(call, chat),
            pinning = emptySet(),
            now = setOf(call, chat),
        )
        // chat lag beim Lesen schon auf einem Platz und wurde nicht gefunden: Sein Platz zeigt leer.
        assertEquals(mapOf(call to "neu"), merged)
    }

    @Test
    fun `waehrend des Lesens gelegt bleibt, bis ein Lesen es kennt`() {
        val merged = ShortcutPins.merge(
            current = mapOf(call to "Anrufen", page to "Seite"),
            read = mapOf(call to "Anrufen"),
            wanted = setOf(call),
            pinning = emptySet(),
            now = setOf(call, page),
        )
        assertEquals(mapOf(call to "Anrufen", page to "Seite"), merged)
    }

    @Test
    fun `noch nicht angeheftet bleibt, auch wenn das Lesen es nicht fand`() {
        val merged = ShortcutPins.merge(
            current = mapOf(page to "Seite"),
            read = emptyMap(),
            wanted = setOf(page),
            pinning = setOf(page),
            now = setOf(page),
        )
        assertEquals(mapOf(page to "Seite"), merged)
    }

    @Test
    fun `gefunden ersetzt auch, was gerade angeheftet wird`() {
        val merged = ShortcutPins.merge(
            current = mapOf(page to "vorher"),
            read = mapOf(page to "System"),
            wanted = setOf(page),
            pinning = setOf(page),
            now = setOf(page),
        )
        assertEquals(mapOf(page to "System"), merged)
    }

    @Test
    fun `was auf keinem Platz mehr liegt, faellt weg`() {
        val merged = ShortcutPins.merge(
            current = mapOf(call to "Anrufen", page to "Seite"),
            read = mapOf(call to "Anrufen", chat to "Chat"),
            wanted = setOf(call, chat),
            pinning = setOf(page),
            now = setOf(chat),
        )
        assertEquals(mapOf(chat to "Chat"), merged)
    }
}
