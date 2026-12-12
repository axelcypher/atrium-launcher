package de.axelcypher.atrium.ui

import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import de.axelcypher.atrium.core.MenuBackdrop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unschärfe der Startseite unter den Ebenen ([menuBlurEffect]): kein Effekt bei 0, sonst derselbe Radius wie am
 * Fenster.
 */
class MenuBlurEffectTest {
    @Test
    fun `ohne Radius kein Effekt - die Startseite ist scharf`() {
        assertNull(menuBlurEffect(0))
        assertNull(menuBlurEffect(-1))
        // Geschlossen und bei Unschärfe 0 liefert MenuBackdrop 0.
        assertNull(menuBlurEffect(MenuBackdrop.DEFAULT.blurRadiusPx(density = 3f, progress = 0f)))
        assertNull(menuBlurEffect(MenuBackdrop(blurDp = 0).blurRadiusPx(density = 3f, progress = 1f)))
    }

    @Test
    fun `Radius in beiden Richtungen, Rand fortgesetzt`() {
        assertEquals(BlurEffect(144f, 144f, TileMode.Clamp), menuBlurEffect(144))
        assertEquals(BlurEffect(1f, 1f, TileMode.Clamp), menuBlurEffect(1))
        assertNotEquals(menuBlurEffect(144), menuBlurEffect(143))
    }

    @Test
    fun `gleicher Radius ergibt gleichen Effekt - die Ebene bleibt unveraendert`() {
        assertEquals(menuBlurEffect(72), menuBlurEffect(72))
        assertEquals(menuBlurEffect(72).hashCode(), menuBlurEffect(72).hashCode())
    }

    @Test
    fun `Startseite hoechstens mit 150 px wie das Hintergrundbild`() {
        val max = MenuBackdrop(blurDp = MenuBackdrop.MAX_BLUR_DP).blurRadiusPx(density = 3.5f, progress = 1f)
        assertEquals(BlurEffect(150f, 150f, TileMode.Clamp), menuBlurEffect(max))
    }
}
