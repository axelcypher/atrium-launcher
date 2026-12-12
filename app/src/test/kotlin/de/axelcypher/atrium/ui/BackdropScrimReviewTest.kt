package de.axelcypher.atrium.ui

import androidx.compose.ui.graphics.toArgb
import de.axelcypher.atrium.core.MenuBackdrop
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Review-Test zu Schritt 15: Farbe der Abdunklung ([scrimColor]) für alle Schritte der Deckkraft, immer `#383838`.
 * Aus dem Review übernommen.
 */
class BackdropScrimReviewTest {
    @Test
    fun `Standard ist 383838 zu 55 Prozent`() {
        assertEquals(0x8C383838.toInt(), MenuBackdrop.DEFAULT.scrimColor().toArgb())
    }

    @Test
    fun `jede Deckkraft behaelt die Farbe und rundet den Alpha-Wert`() {
        for (dim in MenuBackdrop.DIM_STEPS) {
            val argb = MenuBackdrop(dimPercent = dim).scrimColor().toArgb()
            assertEquals("Farbe bei $dim %", 0x383838, argb and 0xFFFFFF)
            assertEquals("Alpha bei $dim %", Math.round(dim * 2.55f), argb ushr 24)
        }
        assertEquals(0, MenuBackdrop(dimPercent = 0).scrimColor().toArgb() ushr 24)
    }
}
