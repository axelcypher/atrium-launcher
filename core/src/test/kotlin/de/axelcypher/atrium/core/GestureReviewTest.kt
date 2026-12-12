package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Review Schritt 19: Invarianten von [GestureRoute], [HomeSwipe] und [GestureSettings] über alle Kombinationen. */
class GestureReviewTest {
    private val allSettings = listOf(true, false).flatMap { s -> listOf(true, false).map { d -> GestureSettings(s, d) } }

    @Test
    fun `Wegtabelle - Invarianten fuer jede Kombination`() {
        for (gesture in HomeGesture.entries) {
            for (settings in allSettings) {
                for (serviceOn in listOf(true, false)) {
                    val ways = GestureRoute.ways(gesture, settings, serviceOn)
                    if (!settings.isOn(gesture)) {
                        assertTrue(ways.isEmpty())
                        continue
                    }
                    // Nie leer, keine Doppelungen, der letzte wirkt immer.
                    assertTrue(ways.isNotEmpty())
                    assertEquals(ways.size, ways.toSet().size)
                    assertEquals(if (serviceOn) GestureWay.FAILED else GestureWay.HINT, ways.last())
                    // Hinweis nur ohne Dienst, Meldung nur mit Dienst, Dienst nur wenn verbunden.
                    assertEquals(!serviceOn, GestureWay.HINT in ways)
                    assertEquals(serviceOn, GestureWay.FAILED in ways)
                    assertEquals(serviceOn, GestureWay.SERVICE in ways)
                    // Reflection nur für das Benachrichtigungsfeld, nie fürs Sperren.
                    assertEquals(gesture == HomeGesture.SWIPE_DOWN, GestureWay.STATUS_BAR in ways)
                    // Dienst vor Reflection.
                    if (serviceOn && gesture == HomeGesture.SWIPE_DOWN) {
                        assertTrue(ways.indexOf(GestureWay.SERVICE) < ways.indexOf(GestureWay.STATUS_BAR))
                    }
                }
            }
        }
    }

    @Test
    fun `perform - eingeschaltet endet bei Hinweis oder Meldung, wenn sonst nichts wirkt`() {
        for (gesture in HomeGesture.entries) {
            for (serviceOn in listOf(true, false)) {
                val last = if (serviceOn) GestureWay.FAILED else GestureWay.HINT
                val tried = mutableListOf<GestureWay>()
                val taken = GestureRoute.perform(gesture, GestureSettings.DEFAULT, serviceOn) {
                    tried += it
                    it == last
                }
                assertEquals(last, taken)
                assertEquals(GestureRoute.ways(gesture, GestureSettings.DEFAULT, serviceOn), tried)
            }
        }
    }

    @Test
    fun `perform - wirkt kein Weg, ist das Ergebnis null (Vertrag fuer den Aufrufer)`() {
        assertNull(GestureRoute.perform(HomeGesture.SWIPE_DOWN, GestureSettings.DEFAULT, serviceOn = true) { false })
    }

    @Test
    fun `HomeSwipe - genau an der Schwelle in beide Richtungen`() {
        val down = HomeSwipe(64f).apply { start() }
        assertEquals(HomeSwipe.Direction.DOWN, down.drag(64f))
        val up = HomeSwipe(64f).apply { start() }
        assertEquals(HomeSwipe.Direction.UP, up.drag(-64f))
    }

    @Test
    fun `HomeSwipe - erst ein Stueck nach oben, dann nach unten zaehlt netto`() {
        val swipe = HomeSwipe(64f).apply { start() }
        assertNull(swipe.drag(-50f))
        assertNull(swipe.drag(113f))
        assertEquals(HomeSwipe.Direction.DOWN, swipe.drag(1f))
    }

    @Test
    fun `HomeSwipe - ohne start meldet eine neue Geste nichts mehr`() {
        val swipe = HomeSwipe(64f).apply { start() }
        assertEquals(HomeSwipe.Direction.UP, swipe.drag(-70f))
        // Ohne start() (onDragStart) bliebe die nächste Geste stumm; die Fläche ruft start() in onDragStart.
        assertNull(swipe.drag(-70f))
        swipe.start()
        assertEquals(HomeSwipe.Direction.UP, swipe.drag(-70f))
    }

    @Test
    fun `HomeSwipe - ausgeschaltet wird nach unten nie gemeldet`() {
        val swipe = HomeSwipe(64f, downEnabled = false).apply { start() }
        repeat(100) { assertFalse(swipe.drag(10f) == HomeSwipe.Direction.DOWN) }
    }

    @Test
    fun `GestureSettings - geboxte Booleans und gemischte Werte`() {
        val stored: Map<String, Any?> = mapOf(
            GestureSettings.KEY_SWIPE_DOWN to java.lang.Boolean.FALSE,
            GestureSettings.KEY_DOUBLE_TAP to "true",
        )
        assertEquals(GestureSettings(swipeDown = false, doubleTap = true), GestureSettings.decode(stored))
        assertEquals(GestureSettings.DEFAULT, GestureSettings.decode(mapOf(GestureSettings.KEY_DOUBLE_TAP to 1.0f)))
    }
}
