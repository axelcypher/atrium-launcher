package de.axelcypher.atrium.notifications

import de.axelcypher.atrium.core.NotificationDots
import de.axelcypher.atrium.core.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * Weitergabe der Punkte über den [NotificationHub] (Nummern der Verbindungen). Der Hub ist prozessweit; jeder
 * Fall beginnt deshalb mit einer eigenen Verbindung. Pakete erfunden.
 */
class NotificationHubTest {
    private val dots = NotificationDots.of(listOf(NotificationInfo("org.example.mail", 0, true, false, false, false, true)))

    @Test
    fun `aktive Verbindung setzt die Punkte`() {
        val connection = NotificationHub.connect()
        NotificationHub.publish(connection, dots)
        assertEquals(dots, NotificationHub.dots.value)
        NotificationHub.disconnect()
    }

    @Test
    fun `Trennen leert die Punkte, spaetes Ergebnis faellt weg`() {
        val connection = NotificationHub.connect()
        NotificationHub.publish(connection, dots)
        NotificationHub.disconnect()
        assertSame(NotificationDots.EMPTY, NotificationHub.dots.value)
        NotificationHub.publish(connection, dots)
        assertSame(NotificationDots.EMPTY, NotificationHub.dots.value)
    }

    @Test
    fun `Ergebnis einer alten Verbindung zaehlt nach neuem Verbinden nicht`() {
        val old = NotificationHub.connect()
        NotificationHub.disconnect()
        val current = NotificationHub.connect()
        NotificationHub.publish(old, dots)
        assertSame(NotificationDots.EMPTY, NotificationHub.dots.value)
        NotificationHub.publish(current, dots)
        assertEquals(dots, NotificationHub.dots.value)
        NotificationHub.disconnect()
    }

    @Test
    fun `doppeltes Trennen schadet nicht`() {
        NotificationHub.connect()
        NotificationHub.disconnect()
        NotificationHub.disconnect()
        assertSame(NotificationDots.EMPTY, NotificationHub.dots.value)
    }
}
