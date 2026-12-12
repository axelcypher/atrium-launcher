package de.axelcypher.atrium.notifications

import de.axelcypher.atrium.core.NotificationDots
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Prozessweite Ablage zwischen [NotificationService] und dem ViewModel (docs/architecture.md, „Benachrichtigungen und
 * Musik“). Hält nur Paket, Profil und Anzahl ([NotificationDots]), keinen Inhalt; nichts davon verlässt den Speicher.
 *
 * Jede Verbindung des Dienstes bekommt eine Nummer ([connect]). Ergebnisse einer älteren Verbindung ([publish] mit
 * alter Nummer) fallen weg, so setzt ein Zählen, das beim Trennen noch lief, keine Punkte mehr.
 */
object NotificationHub {
    private val lock = Any()
    private var connection = 0L
    private var connected = false

    private val _dots = MutableStateFlow(NotificationDots.EMPTY)
    /** Punkte der aktiven Verbindung; ohne Verbindung leer. */
    val dots: StateFlow<NotificationDots> = _dots.asStateFlow()

    /** Neue Verbindung des Dienstes; die Nummer gehört zu [publish]. */
    fun connect(): Long = synchronized(lock) {
        connection++
        connected = true
        connection
    }

    /** Setzt die Punkte, wenn [connection] noch die aktive Verbindung ist. */
    fun publish(connection: Long, dots: NotificationDots) = synchronized(lock) {
        if (connected && connection == this.connection) _dots.value = dots
    }

    /** Dienst getrennt: alle Punkte weg, laufende Ergebnisse zählen nicht mehr. */
    fun disconnect() = synchronized(lock) {
        connection++
        connected = false
        _dots.value = NotificationDots.EMPTY
    }
}
