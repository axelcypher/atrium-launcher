package de.axelcypher.atrium.gestures

import android.accessibilityservice.AccessibilityService
import de.axelcypher.atrium.core.HomeGesture
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verbindung zum Dienst über [GestureBridge] (Schritt 19, Review R3): welche globale Aktion je Geste, Ergebnis des
 * Systems, Trennen und die Regel „ein neuerer, schon verbundener Dienst bleibt“. Die Brücke ist prozessweit; jeder Fall
 * trennt seine Dienste danach wieder.
 */
class GestureBridgeTest {
    /** Ersatz für [GestureService]: merkt sich die angeforderten Aktionen und antwortet mit [accepts]. */
    private class FakeService(private val accepts: Boolean = true) : GlobalActions {
        val actions = mutableListOf<Int>()

        override fun performGlobalAction(action: Int): Boolean {
            actions += action
            return accepts
        }
    }

    private val attached = mutableListOf<FakeService>()

    private fun connect(service: FakeService): FakeService {
        attached += service
        GestureBridge.attach(service)
        return service
    }

    @After
    fun disconnectAll() {
        attached.forEach(GestureBridge::detach)
    }

    @Test
    fun `ohne Dienst nicht verbunden, keine Geste wirkt`() {
        assertFalse(GestureBridge.connected.value)
        assertFalse(GestureBridge.perform(HomeGesture.SWIPE_DOWN))
        assertFalse(GestureBridge.perform(HomeGesture.DOUBLE_TAP))
    }

    @Test
    fun `verbundener Dienst bekommt je Geste genau ihre globale Aktion`() {
        val service = connect(FakeService())
        assertTrue(GestureBridge.connected.value)
        assertTrue(GestureBridge.perform(HomeGesture.SWIPE_DOWN))
        assertTrue(GestureBridge.perform(HomeGesture.DOUBLE_TAP))
        assertEquals(
            listOf(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN),
            service.actions,
        )
    }

    @Test
    fun `lehnt das System ab, ist das Ergebnis false`() {
        val service = connect(FakeService(accepts = false))
        assertFalse(GestureBridge.perform(HomeGesture.DOUBLE_TAP))
        assertEquals(listOf(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN), service.actions)
    }

    @Test
    fun `nach dem Trennen nicht mehr verbunden, der Dienst wird nicht mehr gerufen`() {
        val service = connect(FakeService())
        GestureBridge.detach(service)
        assertFalse(GestureBridge.connected.value)
        assertFalse(GestureBridge.perform(HomeGesture.SWIPE_DOWN))
        assertTrue(service.actions.isEmpty())
    }

    @Test
    fun `trennt sich ein aelterer Dienst, bleibt der neuere verbunden`() {
        val older = connect(FakeService())
        val newer = connect(FakeService())
        GestureBridge.detach(older)
        assertTrue(GestureBridge.connected.value)
        assertTrue(GestureBridge.perform(HomeGesture.SWIPE_DOWN))
        assertTrue(older.actions.isEmpty())
        assertEquals(listOf(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS), newer.actions)
        GestureBridge.detach(newer)
        assertFalse(GestureBridge.connected.value)
    }

    @Test
    fun `doppeltes Trennen aendert nichts`() {
        val service = connect(FakeService())
        GestureBridge.detach(service)
        GestureBridge.detach(service)
        assertFalse(GestureBridge.connected.value)
        val next = connect(FakeService())
        GestureBridge.detach(service)
        assertTrue(GestureBridge.connected.value)
        assertTrue(GestureBridge.perform(HomeGesture.DOUBLE_TAP))
        assertEquals(listOf(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN), next.actions)
    }
}
