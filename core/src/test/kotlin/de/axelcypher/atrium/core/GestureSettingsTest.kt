package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Einstellungen der Gesten ([GestureSettings]): Standard, Speicherform und kaputte Werte. */
class GestureSettingsTest {
    @Test
    fun `ohne Angaben ist beides an`() {
        val settings = GestureSettings()
        assertTrue(settings.swipeDown)
        assertTrue(settings.doubleTap)
        assertEquals(GestureSettings.DEFAULT, settings)
        assertTrue(settings.isOn(HomeGesture.SWIPE_DOWN))
        assertTrue(settings.isOn(HomeGesture.DOUBLE_TAP))
    }

    @Test
    fun `isOn folgt dem jeweiligen Schalter`() {
        val settings = GestureSettings(swipeDown = false, doubleTap = true)
        assertFalse(settings.isOn(HomeGesture.SWIPE_DOWN))
        assertTrue(settings.isOn(HomeGesture.DOUBLE_TAP))
        assertTrue(GestureSettings(swipeDown = true, doubleTap = false).isOn(HomeGesture.SWIPE_DOWN))
        assertFalse(GestureSettings(swipeDown = true, doubleTap = false).isOn(HomeGesture.DOUBLE_TAP))
    }

    @Test
    fun `leerer Speicher ergibt den Standard`() {
        assertEquals(GestureSettings.DEFAULT, GestureSettings.decode(emptyMap<String, Any>()))
    }

    @Test
    fun `gespeicherte Werte werden gelesen`() {
        val stored = mapOf(GestureSettings.KEY_SWIPE_DOWN to false, GestureSettings.KEY_DOUBLE_TAP to false)
        assertEquals(GestureSettings(swipeDown = false, doubleTap = false), GestureSettings.decode(stored))
        assertEquals(
            GestureSettings(swipeDown = true, doubleTap = false),
            GestureSettings.decode(mapOf(GestureSettings.KEY_DOUBLE_TAP to false)),
        )
    }

    @Test
    fun `kaputte Werte gelten als an`() {
        val stored = mapOf(
            GestureSettings.KEY_SWIPE_DOWN to "false",
            GestureSettings.KEY_DOUBLE_TAP to 0,
        )
        assertEquals(GestureSettings.DEFAULT, GestureSettings.decode(stored))
        assertEquals(GestureSettings.DEFAULT, GestureSettings.decode(mapOf(GestureSettings.KEY_SWIPE_DOWN to null)))
        assertEquals(
            GestureSettings.DEFAULT,
            GestureSettings.decode(mapOf(GestureSettings.KEY_SWIPE_DOWN to setOf("false"), GestureSettings.KEY_DOUBLE_TAP to 0L)),
        )
    }

    @Test
    fun `fremde Schluessel stoeren nicht`() {
        val stored = mapOf("menu_blur_dp" to 48, "calendar_days" to 7, GestureSettings.KEY_SWIPE_DOWN to false)
        assertEquals(GestureSettings(swipeDown = false), GestureSettings.decode(stored))
    }

    @Test
    fun `Speicherform hin und zurueck`() {
        for (swipeDown in listOf(true, false)) {
            for (doubleTap in listOf(true, false)) {
                val settings = GestureSettings(swipeDown, doubleTap)
                val encoded = settings.encode()
                assertEquals(setOf(GestureSettings.KEY_SWIPE_DOWN, GestureSettings.KEY_DOUBLE_TAP), encoded.keys)
                assertEquals(settings, GestureSettings.decode(encoded))
            }
        }
    }

    @Test
    fun `Schluessel bleiben stabil`() {
        // Andere Schlüssel lassen gespeicherte Werte nach einem Update verschwinden.
        assertEquals("gesture_swipe_down", GestureSettings.KEY_SWIPE_DOWN)
        assertEquals("gesture_double_tap", GestureSettings.KEY_DOUBLE_TAP)
    }
}
