package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Senkrechtes Wischen auf der Startseite ([HomeSwipe]); Schwelle 64 Pixel, nach oben negativ. */
class HomeSwipeTest {
    private fun swipe(downEnabled: Boolean = true) = HomeSwipe(64f, downEnabled).apply { start() }

    @Test
    fun `nach oben ab der Schwelle`() {
        val swipe = swipe()
        assertNull(swipe.drag(-30f))
        assertNull(swipe.drag(-33f))
        assertEquals(HomeSwipe.Direction.UP, swipe.drag(-1f))
    }

    @Test
    fun `nach unten mit derselben Schwelle`() {
        val swipe = swipe()
        assertNull(swipe.drag(63f))
        assertEquals(HomeSwipe.Direction.DOWN, swipe.drag(1f))
    }

    @Test
    fun `hoechstens einmal je Geste`() {
        val swipe = swipe()
        assertEquals(HomeSwipe.Direction.DOWN, swipe.drag(80f))
        assertNull(swipe.drag(80f))
        // Zurück nach oben über beide Schwellen: Die Geste hat schon gewirkt.
        assertNull(swipe.drag(-400f))
    }

    @Test
    fun `eine neue Geste beginnt von vorn`() {
        val swipe = swipe()
        assertEquals(HomeSwipe.Direction.UP, swipe.drag(-100f))
        swipe.start()
        assertNull(swipe.drag(40f))
        assertEquals(HomeSwipe.Direction.DOWN, swipe.drag(30f))
    }

    @Test
    fun `Zittern um den Anfang wirkt nicht`() {
        val swipe = swipe()
        repeat(50) {
            assertNull(swipe.drag(40f))
            assertNull(swipe.drag(-40f))
        }
    }

    @Test
    fun `ausgeschaltet zaehlt nach unten nicht - nach oben wirkt weiter`() {
        val swipe = swipe(downEnabled = false)
        assertNull(swipe.drag(200f))
        // Die Strecke zählt weiter: erst nach unten, dann nach oben bis 64 über den Anfang.
        assertNull(swipe.drag(-200f))
        assertEquals(HomeSwipe.Direction.UP, swipe.drag(-64f))
    }

    @Test
    fun `NaN aendert nichts`() {
        val swipe = swipe()
        assertNull(swipe.drag(Float.NaN))
        assertEquals(HomeSwipe.Direction.DOWN, swipe.drag(64f))
    }
}
