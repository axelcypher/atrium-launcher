package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Übergabe innerhalb des Prozesses ([Handoff], Review 17 R1): nur mit passender Marke und nur einmal. */
class HandoffTest {
    @Test
    fun `mit der Marke kommt der Wert genau einmal`() {
        val handoff = Handoff<String>()
        val token = handoff.put("Anfrage")
        assertEquals("Anfrage", handoff.take(token))
        assertNull(handoff.take(token))
    }

    @Test
    fun `ohne oder mit fremder Marke kommt nichts, der Wert bleibt liegen`() {
        val handoff = Handoff<String>()
        val token = handoff.put("Anfrage")
        assertNull(handoff.take(null))
        assertNull(handoff.take(""))
        assertNull(handoff.take("gefaelscht"))
        assertEquals("Anfrage", handoff.take(token))
    }

    @Test
    fun `ohne abgelegten Wert kommt nichts`() {
        assertNull(Handoff<String>().take("irgendwas"))
    }

    @Test
    fun `ein neuer Wert ersetzt den vorigen, dessen Marke dann nichts mehr gilt`() {
        val handoff = Handoff<String>()
        val first = handoff.put("erste")
        val second = handoff.put("zweite")
        assertNotEquals(first, second)
        assertNull(handoff.take(first))
        assertEquals("zweite", handoff.take(second))
    }

    @Test
    fun `Marken sind zufaellig`() {
        val handoff = Handoff<Int>()
        val tokens = (1..100).map { handoff.put(it) }.toSet()
        assertEquals(100, tokens.size)
    }

    @Test
    fun `Marken kommen von der uebergebenen Quelle`() {
        var next = 0
        val handoff = Handoff<String> { "marke-${next++}" }
        assertEquals("marke-0", handoff.put("a"))
        assertNull(handoff.take("marke-1"))
        assertEquals("a", handoff.take("marke-0"))
    }
}
