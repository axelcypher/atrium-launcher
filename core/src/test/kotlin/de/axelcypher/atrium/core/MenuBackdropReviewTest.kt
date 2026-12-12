package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Review-Tests zu Schritt 15 ([MenuBackdrop]): Durchlaufen der Schritte wie „−“/„+“ der Einstellungsseite, Radius beim
 * Ein- und Ausblenden und die Pixelwerte bei üblichen Dichten (Richtwert der Android-Doku: höchstens etwa 150 px).
 * Aus dem Review übernommen; der letzte Test belegte Befund R2 (keine Obergrenze) und prüft jetzt die Kappung auf
 * [MenuBackdrop.MAX_BLUR_PX].
 */
class MenuBackdropReviewTest {
    @Test
    fun `plus von 0 aus trifft jeden Schritt und bleibt an der Grenze`() {
        var backdrop = MenuBackdrop(0, 0)
        val blurSeen = mutableListOf(backdrop.blurDp)
        val dimSeen = mutableListOf(backdrop.dimPercent)
        repeat(25) {
            backdrop = backdrop.copy(
                blurDp = backdrop.blurDp + MenuBackdrop.BLUR_STEPS.step,
                dimPercent = backdrop.dimPercent + MenuBackdrop.DIM_STEPS.step,
            )
            if (blurSeen.last() != backdrop.blurDp) blurSeen += backdrop.blurDp
            if (dimSeen.last() != backdrop.dimPercent) dimSeen += backdrop.dimPercent
        }
        assertEquals(MenuBackdrop.BLUR_STEPS.toList(), blurSeen)
        assertEquals(MenuBackdrop.DIM_STEPS.toList(), dimSeen)
        assertEquals(MenuBackdrop(64, 90), backdrop)
    }

    @Test
    fun `minus vom Hoechstwert aus endet bei 0`() {
        var backdrop = MenuBackdrop(64, 90)
        repeat(25) {
            backdrop = backdrop.copy(
                blurDp = backdrop.blurDp - MenuBackdrop.BLUR_STEPS.step,
                dimPercent = backdrop.dimPercent - MenuBackdrop.DIM_STEPS.step,
            )
        }
        assertEquals(MenuBackdrop(0, 0), backdrop)
    }

    @Test
    fun `geschlossen ist der Radius fuer jeden Wert und jede Dichte 0, offen nie negativ`() {
        val densities = listOf(0.75f, 1f, 2f, 2.625f, 2.8125f, 3f, 3.5f, 4f)
        for (blur in MenuBackdrop.BLUR_STEPS) {
            val backdrop = MenuBackdrop(blurDp = blur)
            for (density in densities) {
                assertEquals(0, backdrop.blurRadiusPx(density, 0f))
                assertEquals(0, backdrop.blurRadiusPx(density, -0.3f))
                assertTrue(backdrop.blurRadiusPx(density, 1f) >= 0)
            }
        }
    }

    @Test
    fun `Radius steigt beim Einblenden nie wieder ab`() {
        val backdrop = MenuBackdrop.DEFAULT
        var last = -1
        for (i in 0..1000) {
            val px = backdrop.blurRadiusPx(2.8125f, i / 1000f)
            assertTrue("$px < $last bei ${i / 1000f}", px >= last)
            last = px
        }
        assertEquals(135, last)
    }

    @Test
    fun `Pixelwerte bei ueblichen Dichten - ueber 150 px wird gekappt`() {
        // FHD+ (420 bzw. 450 dpi) und WQHD+ (560 dpi), offen.
        assertEquals(126, MenuBackdrop.DEFAULT.blurRadiusPx(2.625f, 1f))
        assertEquals(135, MenuBackdrop.DEFAULT.blurRadiusPx(2.8125f, 1f))
        assertEquals(150, MenuBackdrop.DEFAULT.blurRadiusPx(3.5f, 1f)) // ungekappt 168
        val max = MenuBackdrop(blurDp = MenuBackdrop.MAX_BLUR_DP)
        assertEquals(150, max.blurRadiusPx(2.8125f, 1f)) // ungekappt 180
        assertEquals(150, max.blurRadiusPx(3.5f, 1f)) // ungekappt 224
        // Befund R2 behoben: Die Android-Doku („Window blurs“) rät von Radien über 150 px ab.
        assertTrue(max.blurRadiusPx(2.8125f, 1f) <= 150)
    }
}
