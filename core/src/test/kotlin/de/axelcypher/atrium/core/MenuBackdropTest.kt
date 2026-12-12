package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Hintergrund der Ebenen über der Startseite ([MenuBackdrop]): Standard, Grenzen, Schritte und Radius beim Einblenden. */
class MenuBackdropTest {
    @Test
    fun `Standardwerte wie das Benachrichtigungsfeld`() {
        val backdrop = MenuBackdrop()
        assertEquals(48, backdrop.blurDp)
        assertEquals(55, backdrop.dimPercent)
        assertEquals(0.55f, backdrop.dimAlpha, 0.0001f)
        assertEquals(0x383838, MenuBackdrop.DIM_RGB)
        assertEquals(MenuBackdrop.DEFAULT, backdrop)
        assertTrue(backdrop.isDefault)
    }

    @Test
    fun `Werte ausserhalb werden auf die Grenzen gezogen`() {
        assertEquals(MenuBackdrop(0, 0), MenuBackdrop(blurDp = -4, dimPercent = -1))
        assertEquals(MenuBackdrop(64, 90), MenuBackdrop(blurDp = 65, dimPercent = 100))
        assertEquals(MenuBackdrop(0, 0), MenuBackdrop(Int.MIN_VALUE, Int.MIN_VALUE))
        assertEquals(MenuBackdrop(64, 90), MenuBackdrop(Int.MAX_VALUE, Int.MAX_VALUE))
    }

    @Test
    fun `Grenzen selbst bleiben`() {
        val low = MenuBackdrop(MenuBackdrop.MIN_BLUR_DP, MenuBackdrop.MIN_DIM_PERCENT)
        assertEquals(listOf(0, 0), listOf(low.blurDp, low.dimPercent))
        val high = MenuBackdrop(MenuBackdrop.MAX_BLUR_DP, MenuBackdrop.MAX_DIM_PERCENT)
        assertEquals(listOf(64, 90), listOf(high.blurDp, high.dimPercent))
    }

    @Test
    fun `Werte zwischen zwei Schritten gehen auf den naechsten`() {
        assertEquals(48, MenuBackdrop(blurDp = 49).blurDp)
        assertEquals(52, MenuBackdrop(blurDp = 50).blurDp) // genau in der Mitte: nach oben
        assertEquals(52, MenuBackdrop(blurDp = 51).blurDp)
        assertEquals(0, MenuBackdrop(blurDp = 1).blurDp)
        assertEquals(4, MenuBackdrop(blurDp = 2).blurDp)
        assertEquals(64, MenuBackdrop(blurDp = 63).blurDp)
        assertEquals(55, MenuBackdrop(dimPercent = 57).dimPercent)
        assertEquals(60, MenuBackdrop(dimPercent = 58).dimPercent)
        assertEquals(0, MenuBackdrop(dimPercent = 2).dimPercent)
        assertEquals(5, MenuBackdrop(dimPercent = 3).dimPercent)
        assertEquals(90, MenuBackdrop(dimPercent = 89).dimPercent)
    }

    @Test
    fun `Schritte und Grenzen fuer die Einstellungsseite`() {
        assertEquals((0..64 step 4).toList(), MenuBackdrop.BLUR_STEPS.toList())
        assertEquals((0..90 step 5).toList(), MenuBackdrop.DIM_STEPS.toList())
        assertEquals(17, MenuBackdrop.BLUR_STEPS.count())
        assertEquals(19, MenuBackdrop.DIM_STEPS.count())
        // Jeder erlaubte Wert bleibt, wie er ist.
        for (blur in MenuBackdrop.BLUR_STEPS) assertEquals(blur, MenuBackdrop(blurDp = blur).blurDp)
        for (dim in MenuBackdrop.DIM_STEPS) assertEquals(dim, MenuBackdrop(dimPercent = dim).dimPercent)
        // Der Standard liegt auf den Schritten.
        assertTrue(MenuBackdrop.DEFAULT_BLUR_DP in MenuBackdrop.BLUR_STEPS)
        assertTrue(MenuBackdrop.DEFAULT_DIM_PERCENT in MenuBackdrop.DIM_STEPS)
    }

    @Test
    fun `ein Schritt weiter mit copy`() {
        val start = MenuBackdrop.DEFAULT
        assertEquals(MenuBackdrop(52, 55), start.copy(blurDp = start.blurDp + MenuBackdrop.BLUR_STEP_DP))
        assertEquals(MenuBackdrop(48, 50), start.copy(dimPercent = start.dimPercent - MenuBackdrop.DIM_STEP_PERCENT))
        // Über die Grenze hinaus bleibt es an der Grenze.
        assertEquals(64, MenuBackdrop(blurDp = 64).copy(blurDp = 68).blurDp)
        assertEquals(0, MenuBackdrop(dimPercent = 0).copy(dimPercent = -5).dimPercent)
        assertFalse(start.copy(blurDp = 0).isDefault)
        assertTrue(MenuBackdrop(0, 0).copy(blurDp = 48, dimPercent = 55).isDefault)
    }

    @Test
    fun `gleich nach Werten`() {
        assertEquals(MenuBackdrop(16, 30), MenuBackdrop(16, 30))
        assertEquals(MenuBackdrop(16, 30).hashCode(), MenuBackdrop(16, 30).hashCode())
        assertEquals(MenuBackdrop(16, 30), MenuBackdrop(17, 31)) // gleiche Schritte
        assertNotEquals(MenuBackdrop(16, 30), MenuBackdrop(20, 30))
        assertEquals("MenuBackdrop(blurDp=16, dimPercent=30)", MenuBackdrop(16, 30).toString())
    }

    @Test
    fun `Radius folgt dem Einblenden`() {
        val backdrop = MenuBackdrop.DEFAULT
        assertEquals(0, backdrop.blurRadiusPx(density = 3f, progress = 0f))
        assertEquals(144, backdrop.blurRadiusPx(density = 3f, progress = 1f))
        assertEquals(72, backdrop.blurRadiusPx(density = 3f, progress = 0.5f))
        assertEquals(48, backdrop.blurRadiusPx(density = 1f, progress = 1f))
        // Gerundet auf ganze Pixel.
        assertEquals(66, MenuBackdrop(blurDp = 44).blurRadiusPx(density = 2.625f, progress = 0.571f))
    }

    @Test
    fun `Radius ausserhalb des Einblendens wird gezogen`() {
        val backdrop = MenuBackdrop.DEFAULT
        // Federn schwingen leicht über: nie mehr als der volle und nie weniger als kein Radius.
        assertEquals(144, backdrop.blurRadiusPx(density = 3f, progress = 1.02f))
        assertEquals(0, backdrop.blurRadiusPx(density = 3f, progress = -0.01f))
        assertEquals(0, backdrop.blurRadiusPx(density = 3f, progress = Float.NaN))
    }

    @Test
    fun `ohne Unschaerfe oder ohne Dichte kein Radius`() {
        assertEquals(0, MenuBackdrop(blurDp = 0).blurRadiusPx(density = 3f, progress = 1f))
        assertEquals(0, MenuBackdrop.DEFAULT.blurRadiusPx(density = 0f, progress = 1f))
        assertEquals(0, MenuBackdrop.DEFAULT.blurRadiusPx(density = -1f, progress = 1f))
        assertEquals(0, MenuBackdrop.DEFAULT.blurRadiusPx(density = Float.NaN, progress = 1f))
    }

    @Test
    fun `Radius hoechstens 150 px wie von der Android-Doku empfohlen`() {
        assertEquals(150, MenuBackdrop.MAX_BLUR_PX)
        // 48 dp bei 3.5 Pixeln je dp wären 168 px, 64 dp 224 px.
        assertEquals(150, MenuBackdrop.DEFAULT.blurRadiusPx(density = 3.5f, progress = 1f))
        assertEquals(150, MenuBackdrop(blurDp = 64).blurRadiusPx(density = 3.5f, progress = 1f))
        assertEquals(150, MenuBackdrop(blurDp = 64).blurRadiusPx(density = 4f, progress = 1.02f))
        // Knapp darunter bleibt der Wert, wie er ist.
        assertEquals(140, MenuBackdrop(blurDp = 40).blurRadiusPx(density = 3.5f, progress = 1f))
        assertEquals(144, MenuBackdrop.DEFAULT.blurRadiusPx(density = 3f, progress = 1f))
    }

    @Test
    fun `gekappter Radius laeuft ueber die ganze Animation`() {
        val max = MenuBackdrop(blurDp = 64)
        // Anteilig vom gekappten Wert, nicht vom vollen (224 px): bei der Hälfte 75 px statt schon 112 px.
        assertEquals(75, max.blurRadiusPx(density = 3.5f, progress = 0.5f))
        assertEquals(15, max.blurRadiusPx(density = 3.5f, progress = 0.1f))
        assertEquals(0, max.blurRadiusPx(density = 3.5f, progress = 0f))
        var last = 0
        for (i in 0..1000) {
            val px = max.blurRadiusPx(density = 3.5f, progress = i / 1000f)
            assertTrue("$px < $last bei ${i / 1000f}", px >= last)
            last = px
        }
        assertEquals(150, last)
    }

    @Test
    fun `kein Wert und keine Dichte ueberschreitet die Grenze`() {
        val densities = listOf(0.75f, 1f, 2f, 2.625f, 2.8125f, 3f, 3.5f, 4f, 10f)
        for (blur in MenuBackdrop.BLUR_STEPS) {
            for (density in densities) {
                val px = MenuBackdrop(blurDp = blur).blurRadiusPx(density, 1f)
                assertTrue("$blur dp bei $density: $px px", px in 0..MenuBackdrop.MAX_BLUR_PX)
            }
        }
    }
}
