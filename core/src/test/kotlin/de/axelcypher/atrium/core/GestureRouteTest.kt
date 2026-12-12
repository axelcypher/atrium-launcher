package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Welcher Weg eine Geste ausführt ([GestureRoute]): Dienst, Reflection, Hinweis oder Meldung. */
class GestureRouteTest {
    private val on = GestureSettings.DEFAULT
    private val off = GestureSettings(swipeDown = false, doubleTap = false)

    @Test
    fun `nach unten wischen mit Dienst - erst Dienst, dann Reflection, dann Meldung`() {
        assertEquals(
            listOf(GestureWay.SERVICE, GestureWay.STATUS_BAR, GestureWay.FAILED),
            GestureRoute.ways(HomeGesture.SWIPE_DOWN, on, serviceOn = true),
        )
    }

    @Test
    fun `nach unten wischen ohne Dienst - Reflection, dann Hinweis`() {
        assertEquals(
            listOf(GestureWay.STATUS_BAR, GestureWay.HINT),
            GestureRoute.ways(HomeGesture.SWIPE_DOWN, on, serviceOn = false),
        )
    }

    @Test
    fun `Doppeltippen mit Dienst - Dienst, dann Meldung`() {
        assertEquals(
            listOf(GestureWay.SERVICE, GestureWay.FAILED),
            GestureRoute.ways(HomeGesture.DOUBLE_TAP, on, serviceOn = true),
        )
    }

    @Test
    fun `Doppeltippen ohne Dienst - nur der Hinweis, nie die Reflection`() {
        assertEquals(listOf(GestureWay.HINT), GestureRoute.ways(HomeGesture.DOUBLE_TAP, on, serviceOn = false))
    }

    @Test
    fun `ausgeschaltete Gesten haben keinen Weg`() {
        for (gesture in HomeGesture.entries) {
            for (serviceOn in listOf(true, false)) {
                assertEquals(emptyList<GestureWay>(), GestureRoute.ways(gesture, off, serviceOn))
            }
        }
        // Nur die eine Geste aus: die andere bleibt.
        val onlyTap = GestureSettings(swipeDown = false, doubleTap = true)
        assertEquals(emptyList<GestureWay>(), GestureRoute.ways(HomeGesture.SWIPE_DOWN, onlyTap, serviceOn = true))
        assertEquals(listOf(GestureWay.HINT), GestureRoute.ways(HomeGesture.DOUBLE_TAP, onlyTap, serviceOn = false))
    }

    @Test
    fun `jede eingeschaltete Geste endet in Hinweis oder Meldung`() {
        for (gesture in HomeGesture.entries) {
            assertEquals(GestureWay.HINT, GestureRoute.ways(gesture, on, serviceOn = false).last())
            assertEquals(GestureWay.FAILED, GestureRoute.ways(gesture, on, serviceOn = true).last())
        }
    }

    @Test
    fun `der Dienst wird nur versucht, wenn er verbunden ist`() {
        for (gesture in HomeGesture.entries) {
            assertEquals(false, GestureWay.SERVICE in GestureRoute.ways(gesture, on, serviceOn = false))
            assertEquals(GestureWay.SERVICE, GestureRoute.ways(gesture, on, serviceOn = true).first())
        }
    }

    @Test
    fun `perform hoert beim ersten Weg auf, der wirkt`() {
        val tried = mutableListOf<GestureWay>()
        val taken = GestureRoute.perform(HomeGesture.SWIPE_DOWN, on, serviceOn = true) {
            tried += it
            true
        }
        assertEquals(GestureWay.SERVICE, taken)
        assertEquals(listOf(GestureWay.SERVICE), tried)
    }

    @Test
    fun `Dienst scheitert - die Reflection oeffnet die Benachrichtigungen`() {
        val tried = mutableListOf<GestureWay>()
        val taken = GestureRoute.perform(HomeGesture.SWIPE_DOWN, on, serviceOn = true) {
            tried += it
            it == GestureWay.STATUS_BAR
        }
        assertEquals(GestureWay.STATUS_BAR, taken)
        assertEquals(listOf(GestureWay.SERVICE, GestureWay.STATUS_BAR), tried)
    }

    @Test
    fun `ohne Dienst scheitert die Reflection - der Hinweis kommt`() {
        val tried = mutableListOf<GestureWay>()
        val taken = GestureRoute.perform(HomeGesture.SWIPE_DOWN, on, serviceOn = false) {
            tried += it
            it == GestureWay.HINT
        }
        assertEquals(GestureWay.HINT, taken)
        assertEquals(listOf(GestureWay.STATUS_BAR, GestureWay.HINT), tried)
    }

    @Test
    fun `mit Dienst scheitert alles - die Meldung kommt`() {
        val taken = GestureRoute.perform(HomeGesture.SWIPE_DOWN, on, serviceOn = true) { it == GestureWay.FAILED }
        assertEquals(GestureWay.FAILED, taken)
        assertEquals(GestureWay.FAILED, GestureRoute.perform(HomeGesture.DOUBLE_TAP, on, serviceOn = true) { it == GestureWay.FAILED })
    }

    @Test
    fun `Doppeltippen ohne Dienst versucht nichts anderes als den Hinweis`() {
        val tried = mutableListOf<GestureWay>()
        val taken = GestureRoute.perform(HomeGesture.DOUBLE_TAP, on, serviceOn = false) {
            tried += it
            true
        }
        assertEquals(GestureWay.HINT, taken)
        assertEquals(listOf(GestureWay.HINT), tried)
    }

    @Test
    fun `ausgeschaltet wird nichts versucht`() {
        val tried = mutableListOf<GestureWay>()
        assertNull(GestureRoute.perform(HomeGesture.DOUBLE_TAP, off, serviceOn = true) { tried += it; true })
        assertNull(GestureRoute.perform(HomeGesture.SWIPE_DOWN, off, serviceOn = false) { tried += it; true })
        assertEquals(emptyList<GestureWay>(), tried)
    }
}
