package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Prüfung der URL eines Termins ([EventUrl], Schritt 23). Alle Adressen erfunden. */
class EventUrlTest {
    @Test
    fun `http und https mit Host gelten unverändert`() {
        assertEquals("https://example.org", EventUrl.of("https://example.org"))
        assertEquals("http://example.org/termin", EventUrl.of("http://example.org/termin"))
        assertEquals(
            "https://kalender.example.org:8443/a/b?c=1&d=%C3%A4#e",
            EventUrl.of("https://kalender.example.org:8443/a/b?c=1&d=%C3%A4#e"),
        )
    }

    @Test
    fun `Schema wird klein geschrieben, der Rest bleibt`() {
        assertEquals("https://Example.org/Pfad", EventUrl.of("HTTPS://Example.org/Pfad"))
        assertEquals("http://example.org", EventUrl.of("Http://example.org"))
    }

    @Test
    fun `Leerraum am Rand fällt weg`() {
        assertEquals("https://example.org/x", EventUrl.of("  https://example.org/x\n"))
        assertEquals("https://example.org/x", EventUrl.of("\thttps://example.org/x "))
    }

    @Test
    fun `fehlender oder leerer Wert - keine URL`() {
        assertNull(EventUrl.of(null))
        assertNull(EventUrl.of(""))
        assertNull(EventUrl.of("   "))
    }

    @Test
    fun `andere Schemata - keine URL`() {
        listOf(
            "mailto:termin@example.org",
            "tel:+490000000",
            "file:///sdcard/termin.html",
            "content://com.android.calendar/events/1",
            "intent://example.org#Intent;scheme=https;end",
            "javascript:alert(1)",
            "ftp://example.org/datei",
            "data:text/html,hallo",
            "geo:0,0?q=example",
            "httpx://example.org",
        ).forEach { assertNull(it, EventUrl.of(it)) }
    }

    @Test
    fun `ohne Schema oder ohne Host - keine URL`() {
        listOf(
            "example.org",
            "www.example.org/termin",
            "//example.org/termin",
            "/termin",
            "https:",
            "https://",
            "https:///termin",
            "https:example.org",
            "http://:8080/termin",
        ).forEach { assertNull(it, EventUrl.of(it)) }
    }

    @Test
    fun `kaputte Werte - keine URL`() {
        listOf(
            "https://exa mple.org",
            "https://example.org/ein termin",
            "https://example.org/a\nb",
            "https://example.org/a\u0000b",
            "https://example.org/<b>",
            "https://[example.org/",
            "ht tp://example.org",
            "https://example.org/%zz",
        ).forEach { assertNull(it, EventUrl.of(it)) }
    }

    @Test
    fun `Host mit Umlauten nur als Punycode`() {
        assertNull(EventUrl.of("https://bäckerei.example.org/"))
        assertEquals("https://xn--bckerei-cxa.example.org/", EventUrl.of("https://xn--bckerei-cxa.example.org/"))
    }

    @Test
    fun `Länge - bis MAX_LENGTH gilt, darüber nicht`() {
        val prefix = "https://example.org/"
        val longest = prefix + "a".repeat(EventUrl.MAX_LENGTH - prefix.length)
        assertEquals(longest, EventUrl.of(longest))
        assertNull(EventUrl.of(longest + "a"))
        // Leerraum am Rand zählt nicht mit.
        assertEquals(longest, EventUrl.of(" $longest "))
    }
}
