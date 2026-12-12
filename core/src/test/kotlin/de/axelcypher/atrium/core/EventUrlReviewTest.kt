package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Review Schritt 23: Randfälle von [EventUrl.of]. Alle Adressen erfunden. Hosts mit Umlauten (IDN) und mit Unterstrich
 * gelten bewusst nicht als URL (Review 23 R1, docs/architecture.md, „Kalender“).
 */
class EventUrlReviewTest {
    @Test
    fun `gemischte Schreibweise des Schemas wird klein`() {
        assertEquals("https://example.org/", EventUrl.of("hTtPs://example.org/"))
    }

    @Test
    fun `Nutzerangabe, Port, IPv4, IPv6 und localhost gelten`() {
        assertEquals("https://nutzer@example.org/", EventUrl.of("https://nutzer@example.org/"))
        assertEquals("http://example.org:8080/a", EventUrl.of("http://example.org:8080/a"))
        assertEquals("http://192.0.2.1/", EventUrl.of("http://192.0.2.1/"))
        assertEquals("https://[2001:db8::1]/", EventUrl.of("https://[2001:db8::1]/"))
        assertEquals("http://localhost/", EventUrl.of("http://localhost/"))
    }

    @Test
    fun `Umlaute im Pfad gelten, im Host nicht`() {
        assertEquals("https://example.org/über", EventUrl.of("https://example.org/über"))
        assertNull(EventUrl.of("https://bäckerei.example.org/"))
    }

    @Test
    fun `Host mit Unterstrich gilt nicht (java_net_URI kennt ihn nicht als Host)`() {
        assertNull(EventUrl.of("https://mein_host.example.org/"))
    }

    @Test
    fun `Leerraum aus Unicode am Rand und BOM`() {
        assertEquals("https://example.org/", EventUrl.of(" https://example.org/ "))
        assertNull(EventUrl.of("﻿https://example.org/"))
    }

    @Test
    fun `gefaehrliche Schemata auch mit Tricks`() {
        listOf(
            "javascript://example.org/%0Aalert(1)",
            " JAVASCRIPT:alert(1)",
            "intent:#Intent;action=android.intent.action.VIEW;end",
            "android-app://example.org/https/example.org",
            "FILE:///data/data/x",
            "https\u0000://example.org",
            "https\\://example.org",
            "https://example.org\\@andere.example.org/",
            "chrome://settings",
            "market://details?id=x",
        ).forEach { assertNull(it, EventUrl.of(it)) }
    }

    @Test
    fun `Fragment mit Intent-Text bleibt eine https-Adresse`() {
        val raw = "https://example.org/#Intent;scheme=intent;end"
        assertEquals(raw, EventUrl.of(raw))
    }

    @Test
    fun `Laenge zaehlt Zeichen, nicht Bytes`() {
        val prefix = "https://example.org/"
        val longest = prefix + "ä".repeat(EventUrl.MAX_LENGTH - prefix.length)
        assertEquals(longest, EventUrl.of(longest))
    }

    @Test
    fun `sehr lange Werte brechen nicht`() {
        assertNull(EventUrl.of("https://example.org/" + "a".repeat(1_000_000)))
    }
}
