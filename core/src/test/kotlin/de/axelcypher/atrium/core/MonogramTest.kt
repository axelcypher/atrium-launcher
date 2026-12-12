package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MonogramTest {
    @Test
    fun `zwei Zeichen, erstes gross`() {
        assertEquals("Ho", Monogram.of("Home Assistant"))
        assertEquals("Nt", Monogram.of("ntfy"))
        assertEquals("Ä1", Monogram.of("ä1"))
    }

    @Test
    fun `Satzzeichen zaehlen nicht, Sonderfaelle`() {
        assertEquals("Wh", Monogram.of("  -WhatsApp"))
        assertEquals("X", Monogram.of("X"))
        assertEquals("?", Monogram.of(" .- "))
    }

    @Test
    fun `hoechstens zwei Zeichen, auch bei sz und ausserhalb der Grundebene`() {
        assertEquals("ßt", Monogram.of("ßtest"))
        assertEquals("\uD835\uDD4F", Monogram.of("\uD835\uDD4F")) // mathematisches X, ein Zeichen aus zwei UTF-16-Einheiten
        assertEquals("ǅa", Monogram.of("ǆa")) // Titelschreibung statt Großschreibung (DŽ wäre falsch)
    }
}
