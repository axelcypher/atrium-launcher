package de.axelcypher.atrium.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.os.UserHandle
import android.os.UserManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import de.axelcypher.atrium.core.NotificationDots
import de.axelcypher.atrium.core.NotificationInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Benachrichtigungs-Zugriff von Atrium (docs/architecture.md, „Benachrichtigungen und Musik“). Den Zugriff schaltet nur
 * der Nutzer in den Einstellungen frei; dann bindet das System diesen Dienst im Prozess von Atrium.
 *
 * Bei [onListenerConnected] liest er alle aktiven Benachrichtigungen, danach bei jeder neuen, entfernten oder neu
 * eingestuften erneut, und gibt nur Paket, Profil und Anzahl an den [NotificationHub] ([NotificationDots]). Titel und
 * Text werden nur auf „vorhanden“ geprüft und nicht behalten; gespeichert, geloggt oder verschickt wird nichts. Gelesen
 * wird im Hintergrund; viele Meldungen kurz hintereinander ergeben höchstens ein weiteres Lesen (Kanal mit `CONFLATED`).
 * Bei [onListenerDisconnected] sind alle Punkte weg.
 *
 * Die Mediensitzungen der Musik-Karte liest nicht dieser Dienst, sondern [de.axelcypher.atrium.media.MediaSource] mit
 * seiner Komponente ([NotificationAccess.component]).
 */
class NotificationService : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Signale zum neu Zählen für die aktive Verbindung; nur auf dem Main-Thread (Rückrufe des Dienstes).
    private var updates: Channel<Unit>? = null

    override fun onListenerConnected() {
        updates?.close()
        val connection = NotificationHub.connect()
        val channel = Channel<Unit>(Channel.CONFLATED)
        updates = channel
        scope.launch {
            for (signal in channel) recount(connection)
        }
        channel.trySend(Unit)
    }

    override fun onListenerDisconnected() = disconnect()

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        updates?.trySend(Unit)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        updates?.trySend(Unit)
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        updates?.trySend(Unit)
    }

    override fun onDestroy() {
        disconnect()
        scope.cancel()
        super.onDestroy()
    }

    private fun disconnect() {
        updates?.close()
        updates = null
        NotificationHub.disconnect()
    }

    /** Liest und zählt; das Ergebnis zählt nur, solange [connection] die aktive Verbindung ist. */
    private fun recount(connection: Long) {
        val dots = try {
            read() ?: return
        } catch (e: RuntimeException) {
            // Vorige Punkte behalten; die nächste Meldung liest erneut. Nur die Art des Fehlers loggen: Meldung und Stack
            // können Inhalte tragen.
            Log.w(TAG, "Benachrichtigungen konnten nicht gelesen werden: ${e.javaClass.name}")
            return
        }
        NotificationHub.publish(connection, dots)
    }

    /** Alle aktiven Benachrichtigungen als [NotificationDots]; `null`, wenn der Dienst gerade nicht verbunden ist. */
    private fun read(): NotificationDots? {
        val active = activeNotifications ?: return null
        val rankings = currentRanking ?: return null
        val users = getSystemService(UserManager::class.java)
        val serials = HashMap<UserHandle, Long>()
        val infos = active.mapNotNull { sbn ->
            // Seriennummer wie bei den Apps (AppKey.userSerial); ein Profil ohne Nummer gibt es für Atrium nicht.
            val serial = serials.getOrPut(sbn.user) { users.getSerialNumberForUser(sbn.user) }
            if (serial < 0) return@mapNotNull null
            val ranking = Ranking().takeIf { rankings.getRanking(sbn.key, it) }
            try {
                info(sbn, serial, ranking)
            } catch (_: RuntimeException) {
                // Unlesbare Extras (z. B. fremde Parcelables): Diese eine zählt nicht, die anderen schon.
                null
            }
        }
        return NotificationDots.of(infos)
    }

    /**
     * Die Merkmale von [sbn] für den Filter ([NotificationDots.counts]). Ohne Einstufung ([ranking] `null`) kein Punkt.
     * Titel und Text werden nur auf „vorhanden“ geprüft.
     */
    private fun info(sbn: StatusBarNotification, serial: Long, ranking: Ranking?): NotificationInfo {
        val notification = sbn.notification
        val extras = notification.extras
        val hasContent = !extras?.getCharSequence(Notification.EXTRA_TITLE).isNullOrEmpty() ||
            !extras?.getCharSequence(Notification.EXTRA_TEXT).isNullOrEmpty()
        return NotificationInfo(
            packageName = sbn.packageName,
            userSerial = serial,
            canShowBadge = ranking?.canShowBadge() == true,
            groupSummary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            ongoing = notification.flags and Notification.FLAG_ONGOING_EVENT != 0,
            defaultChannel = ranking?.channel?.id == NotificationChannel.DEFAULT_CHANNEL_ID,
            hasContent = hasContent,
        )
    }

    private companion object {
        const val TAG = "Atrium"
    }
}
