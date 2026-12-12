package de.axelcypher.atrium.media

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import de.axelcypher.atrium.core.MusicCard
import de.axelcypher.atrium.core.PlayerSession
import de.axelcypher.atrium.core.PlayerState
import de.axelcypher.atrium.notifications.NotificationAccess

/**
 * Mediensitzungen für die Musik-Karte (docs/architecture.md, „Benachrichtigungen und Musik“):
 * `MediaSessionManager.getActiveSessions` mit der Komponente des [de.axelcypher.atrium.notifications.NotificationService].
 * Welche Sitzung die Karte zeigt, wählt [MusicCard.choose]; [onChange] bekommt sie als [NowPlaying] oder `null` (keine
 * Sitzung, kein Zugriff, abgemeldet).
 *
 * Angemeldet (`OnActiveSessionsChangedListener` und je Sitzung ein `MediaController.Callback`) nur zwischen [start] und
 * [stop], also von `onStart` bis `onStop` der Activity wie [de.axelcypher.atrium.calendar.CalendarSource], und nur mit
 * Benachrichtigungs-Zugriff. Metadaten und Wiedergabe merkt sich die Quelle aus den Rückrufen, statt sie bei jeder
 * Meldung neu über das System zu holen. Gespeichert, geloggt oder verschickt wird nichts; [stop] vergisst alles.
 * Meldungen kommen auf dem Main-Thread. Nur auf dem Main-Thread benutzen.
 */
class MediaSource(context: Context, private val onChange: (NowPlaying?) -> Unit) {
    private val context: Context = context.applicationContext
    private val manager = this.context.getSystemService(MediaSessionManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var started = false

    // Aktive Sitzungen in der Reihenfolge des Systems und die gerade gezeigte.
    private var sessions: List<Session> = emptyList()
    private var shown: Session? = null

    // Namen der Apps je Paket, solange angemeldet.
    private val appNames = HashMap<String, String>()

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        if (started) track(controllers.orEmpty())
    }

    /** Meldet sich an und liest einmal, wenn Atrium den Benachrichtigungs-Zugriff hat; ein zweiter Aufruf ohne [stop] tut nichts. */
    fun start() {
        if (started) return
        if (!NotificationAccess.granted(context)) {
            onChange(null)
            return
        }
        val component = NotificationAccess.component(context)
        try {
            manager.addOnActiveSessionsChangedListener(sessionsChanged, component, handler)
            started = true
            track(manager.getActiveSessions(component))
        } catch (_: SecurityException) {
            // Zugriff gerade entzogen: nicht angemeldet; das nächste onStart versucht es wieder.
            stop()
            onChange(null)
        }
    }

    /** Meldet sich ab und vergisst alle Sitzungen (die Karte verschwindet); ohne [start] tut es nichts. */
    fun stop() {
        if (!started) return
        started = false
        manager.removeOnActiveSessionsChangedListener(sessionsChanged)
        untrack()
        appNames.clear()
        onChange(null)
    }

    /**
     * Knopf der Karte: pausiert die Sitzung [token], wenn sie spielt, sonst setzt er sie fort. Ist sie nicht mehr die
     * gezeigte (eine andere App hat gerade übernommen, die Karte zeigt es noch nicht), tut er nichts.
     */
    fun togglePlayback(token: MediaSession.Token) {
        val session = shown(token) ?: return
        val controls = session.controller.transportControls
        if (session.playing) controls.pause() else controls.play()
    }

    /**
     * Öffnet die App der Sitzung [token]: ihre `sessionActivity`, sonst ihren Start-Intent in eigener Aufgabe. `false`,
     * wenn sie nicht mehr die gezeigte ist oder das System ablehnt. [activity] ist die sichtbare Activity: Ihre
     * Sichtbarkeit erlaubt der App den Start aus dem Hintergrund.
     */
    fun open(activity: Context, token: MediaSession.Token): Boolean {
        val session = shown(token) ?: return false
        session.controller.sessionActivity?.let { pending ->
            try {
                pending.send(activity, 0, null, null, null, null, sendOptions())
                return true
            } catch (_: PendingIntent.CanceledException) {
                // Weiter mit dem Start-Intent.
            }
        }
        val launch = context.packageManager.getLaunchIntentForPackage(session.controller.packageName) ?: return false
        return try {
            activity.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun shown(token: MediaSession.Token): Session? = shown?.takeIf { it.controller.sessionToken == token }

    /**
     * Übernimmt die aktiven Sitzungen [controllers]. Bekannte Sitzungen (gleiches Token) behalten ihren Rückruf und ihre
     * Metadaten, damit Cover und Karte gleich bleiben, wenn nur eine andere App eine Sitzung öffnet oder schließt.
     */
    private fun track(controllers: List<MediaController>) {
        val known = sessions.associateBy { it.controller.sessionToken }
        val next = controllers.map { known[it.sessionToken] ?: Session(it) }
        (sessions - next.toSet()).forEach { it.controller.unregisterCallback(it) }
        (next - sessions.toSet()).forEach { it.controller.registerCallback(it, handler) }
        sessions = next
        publish()
    }

    private fun untrack() {
        sessions.forEach { it.controller.unregisterCallback(it) }
        sessions = emptyList()
        shown = null
    }

    private fun publish() {
        val chosen = MusicCard.choose(sessions) { it.player() }
        shown = chosen
        onChange(chosen?.nowPlaying())
    }

    /** Name der App von [packageName] für die Karte; ohne Auskunft das Paket. */
    private fun appName(packageName: String): String = appNames.getOrPut(packageName) {
        val packages = context.packageManager
        try {
            val info = packages.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            packages.getApplicationLabel(info).toString().trim().ifEmpty { packageName }
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }
    }

    /** Eine aktive Sitzung mit den zuletzt gemeldeten Metadaten und der Wiedergabe. */
    private inner class Session(val controller: MediaController) : MediaController.Callback() {
        private var metadata: MediaMetadata? = controller.metadata
        private var state: PlaybackState? = controller.playbackState

        /** Spielt, puffert oder spult (`PlaybackState.isActive`). */
        val playing: Boolean get() = state?.isActive == true

        fun player() = PlayerSession(
            controller.packageName,
            when {
                playing -> PlayerState.PLAYING
                state?.state == PlaybackState.STATE_PAUSED -> PlayerState.PAUSED
                else -> PlayerState.OTHER
            },
        )

        fun nowPlaying(): NowPlaying {
            val data = metadata
            return NowPlaying(
                session = controller.sessionToken,
                appName = appName(controller.packageName),
                title = data?.text(MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty(),
                artist = data?.text(MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
                playing = playing,
                cover = data?.let {
                    it.getBitmap(MediaMetadata.METADATA_KEY_ART)
                        ?: it.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                        ?: it.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                },
            )
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            this.metadata = metadata
            if (this in sessions) publish()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            this.state = state
            if (this in sessions) publish()
        }

        override fun onSessionDestroyed() {
            // Die Liste der aktiven Sitzungen meldet das auch; so verschwindet die Karte ohne Warten.
            if (this !in sessions) return
            controller.unregisterCallback(this)
            sessions = sessions - this
            publish()
        }
    }

    private companion object {
        /** Erster nicht leerer Text unter [keys]; `null`, wenn keiner da ist. */
        fun MediaMetadata.text(vararg keys: String): String? =
            keys.firstNotNullOfOrNull { key -> getText(key)?.toString()?.trim()?.takeIf { it.isNotEmpty() } }

        /**
         * Erlaubt der App der Sitzung, ihre Activity zu starten, solange Atrium sichtbar ist. Ab Android 14 muss der
         * Sender das ausdrücklich erlauben; unter Android 14 gilt es ohne Angabe (`null`).
         */
        fun sendOptions(): Bundle? {
            val options = ActivityOptions.makeBasic()
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA ->
                    options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE)
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> allowBeforeBaklava(options)
                else -> return null
            }
            return options.toBundle()
        }

        /** Android 14 und 15 kennen nur „erlaubt“; seit Android 16 ersetzt durch „erlaubt, wenn sichtbar“. */
        @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        @Suppress("DEPRECATION")
        fun allowBeforeBaklava(options: ActivityOptions) {
            options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
        }
    }
}
