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
 * Bei [onListenerConnected] liest er einmal alle aktiven Benachrichtigungen, danach führt er nur nach: Eine neue oder
 * geänderte ersetzt ihren Eintrag, eine entfernte fällt weg, eine neue Einstufung ([RankingMap]) gilt für alle. So liest
 * er nicht bei jeder Meldung alle Benachrichtigungen mit ihren Bildern neu (eine Fortschrittsanzeige meldet sich oft).
 * Je Benachrichtigung behält er nur Paket, Profil und die Merkmale für den Filter, nicht Titel oder Text, und gibt nur
 * Paket, Profil und Anzahl an den [NotificationHub] ([NotificationDots]). Gespeichert, geloggt oder verschickt wird
 * nichts. Gezählt wird im Hintergrund, die Meldungen der Reihe nach. Bei [onListenerDisconnected] sind alle Punkte weg.
 *
 * Die Mediensitzungen der Musik-Karte liest nicht dieser Dienst, sondern [de.axelcypher.atrium.media.MediaSource] mit
 * seiner Komponente ([NotificationAccess.component]).
 */
class NotificationService : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Meldungen an die Zählung der aktiven Verbindung; nur auf dem Main-Thread (Rückrufe des Dienstes).
    private var events: Channel<Event>? = null

    override fun onListenerConnected() {
        events?.close()
        val counter = Counter(NotificationHub.connect())
        val channel = Channel<Event>(Channel.UNLIMITED)
        events = channel
        scope.launch {
            for (event in channel) counter.handle(event)
        }
        channel.trySend(Event.Reload)
    }

    override fun onListenerDisconnected() = disconnect()

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        if (sbn != null) events?.trySend(Event.Posted(sbn, rankingMap))
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        if (sbn != null) events?.trySend(Event.Removed(sbn.key, rankingMap))
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        if (rankingMap != null) events?.trySend(Event.Ranked(rankingMap))
    }

    override fun onDestroy() {
        disconnect()
        scope.cancel()
        super.onDestroy()
    }

    private fun disconnect() {
        events?.close()
        events = null
        NotificationHub.disconnect()
    }

    /** Meldungen des Dienstes an die Zählung, in ihrer Reihenfolge. */
    private sealed interface Event {
        /** Alles lesen (beim Verbinden). */
        data object Reload : Event

        /** Neue oder geänderte Benachrichtigung. */
        class Posted(val sbn: StatusBarNotification, val rankings: RankingMap?) : Event

        /** Entfernte Benachrichtigung (nur ihr Schlüssel). */
        class Removed(val key: String, val rankings: RankingMap?) : Event

        /** Neue Einstufung aller Benachrichtigungen. */
        class Ranked(val rankings: RankingMap) : Event
    }

    /** Was von einer Benachrichtigung bleibt: Paket, Profil und Merkmale ohne Einstufung; kein Titel, kein Text. */
    private data class Entry(
        val packageName: String,
        val userSerial: Long,
        val groupSummary: Boolean,
        val ongoing: Boolean,
        val hasContent: Boolean,
    )

    /**
     * Zählung einer Verbindung ([connection]): Einträge je Schlüssel der Benachrichtigung und die letzte Einstufung. Nur
     * nacheinander benutzt (eine Coroutine liest den Kanal). Ihre Ergebnisse zählen nur, solange [connection] die aktive
     * Verbindung ist.
     */
    private inner class Counter(private val connection: Long) {
        private val entries = HashMap<String, Entry>()
        private var rankings: RankingMap? = null
        private val serials = HashMap<UserHandle, Long>()
        private val users by lazy { getSystemService(UserManager::class.java) }

        // Ob die Einträge einmal vollständig gelesen sind; bis dahin liest jede Meldung erst alles.
        private var loaded = false

        fun handle(event: Event) {
            try {
                if (!loaded) {
                    // Das vollständige Lesen enthält schon, was die Meldung sagt.
                    loaded = reload()
                    if (loaded) NotificationHub.publish(connection, dots())
                    return
                }
                when (event) {
                    Event.Reload -> Unit
                    is Event.Posted -> {
                        put(event.sbn)
                        event.rankings?.let { rankings = it }
                    }
                    is Event.Removed -> {
                        entries.remove(event.key)
                        event.rankings?.let { rankings = it }
                    }
                    is Event.Ranked -> rankings = event.rankings
                }
            } catch (e: RuntimeException) {
                // Vorige Punkte behalten. Nur die Art des Fehlers loggen: Meldung und Stack können Inhalte tragen.
                Log.w(TAG, "Benachrichtigungen konnten nicht gelesen werden: ${e.javaClass.name}")
                return
            }
            NotificationHub.publish(connection, dots())
        }

        /** Liest alle aktiven Benachrichtigungen neu; `false`, wenn der Dienst gerade nicht verbunden ist. */
        private fun reload(): Boolean {
            val active = activeNotifications ?: return false
            val current = currentRanking ?: return false
            entries.clear()
            active.forEach(::put)
            rankings = current
            return true
        }

        /** Nimmt [sbn] auf oder ersetzt ihren Eintrag; unlesbare Extras oder ein Profil ohne Nummer: kein Eintrag. */
        private fun put(sbn: StatusBarNotification) {
            val entry = try {
                entry(sbn)
            } catch (_: RuntimeException) {
                // Unlesbare Extras (z. B. fremde Parcelables): Diese eine zählt nicht, die anderen schon.
                null
            }
            if (entry == null) entries.remove(sbn.key) else entries[sbn.key] = entry
        }

        /** Merkmale von [sbn] für den Filter; Titel und Text werden nur auf „vorhanden“ geprüft und nicht behalten. */
        private fun entry(sbn: StatusBarNotification): Entry? {
            // Seriennummer wie bei den Apps (AppKey.userSerial); ein Profil ohne Nummer gibt es für Atrium nicht.
            val serial = serials.getOrPut(sbn.user) { users.getSerialNumberForUser(sbn.user) }
            if (serial < 0) return null
            val notification = sbn.notification
            val extras = notification.extras
            return Entry(
                packageName = sbn.packageName,
                userSerial = serial,
                groupSummary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
                ongoing = notification.flags and Notification.FLAG_ONGOING_EVENT != 0,
                hasContent = !extras?.getCharSequence(Notification.EXTRA_TITLE).isNullOrEmpty() ||
                    !extras?.getCharSequence(Notification.EXTRA_TEXT).isNullOrEmpty(),
            )
        }

        /**
         * Punkte aus den Einträgen mit der letzten Einstufung (Filter: [NotificationDots.isCounted]). Ohne Einstufung
         * einer Benachrichtigung kein Punkt für sie.
         */
        private fun dots(): NotificationDots {
            val ranking = Ranking()
            return NotificationDots.of(
                entries.map { (key, entry) ->
                    val ranked = rankings?.getRanking(key, ranking) == true
                    NotificationInfo(
                        packageName = entry.packageName,
                        userSerial = entry.userSerial,
                        canShowBadge = ranked && ranking.canShowBadge(),
                        groupSummary = entry.groupSummary,
                        ongoing = entry.ongoing,
                        defaultChannel = ranked && ranking.channel?.id == NotificationChannel.DEFAULT_CHANNEL_ID,
                        hasContent = entry.hasContent,
                    )
                },
            )
        }
    }

    private companion object {
        const val TAG = "Atrium"
    }
}
