package de.axelcypher.atrium.clock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import java.time.DateTimeException
import java.time.ZoneId

/**
 * Meldet, wann die Uhr der Startseite neu gelesen werden muss (docs/architecture.md, „Startseite“): jede Minute
 * (`ACTION_TIME_TICK`), wenn Uhrzeit, Zeitzone oder Datum gestellt werden (`ACTION_TIME_CHANGED`,
 * `ACTION_TIMEZONE_CHANGED`, `ACTION_DATE_CHANGED`).
 *
 * Angemeldet nur zwischen [start] und [stop] (`onStart` bis `onStop` der Activity): Ist die Startseite nicht zu sehen,
 * weckt Atrium nichts. Wer [start] aufruft, liest die Zeit danach selbst frisch; die Zeit selbst liest [onTick] immer
 * neu vom System, hier wird nichts zwischengespeichert. Nur auf dem Main-Thread benutzen.
 *
 * Bei `ACTION_TIMEZONE_CHANGED` bekommt [onTick] die neue Zone aus dem Broadcast (`EXTRA_TIMEZONE`): Die Standard-Zone
 * des Prozesses setzt das System unabhängig davon zurück, sie kann beim Eintreffen noch die alte sein. Sonst `null`.
 */
class ClockSource(context: Context, private val onTick: (zone: ZoneId?) -> Unit) {
    private val context: Context = context.applicationContext
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val changedZone = intent.action == Intent.ACTION_TIMEZONE_CHANGED
            onTick(if (changedZone) zoneOf(intent.getStringExtra(Intent.EXTRA_TIMEZONE)) else null)
        }
    }

    /** Meldet sich an; ein zweiter Aufruf ohne [stop] tut nichts. */
    fun start() {
        if (registered) return
        val filter = IntentFilter().apply { ACTIONS.forEach(::addAction) }
        // Nur System-Broadcasts: für andere Apps nicht sichtbar.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        registered = true
    }

    /** Meldet sich ab; ohne [start] tut es nichts. */
    fun stop() {
        if (!registered) return
        context.unregisterReceiver(receiver)
        registered = false
    }

    private companion object {
        /** Zone aus dem Broadcast; fehlt sie oder ist sie unbekannt, `null` (dann gilt die Standard-Zone). */
        fun zoneOf(id: String?): ZoneId? = try {
            id?.let(ZoneId::of)
        } catch (_: DateTimeException) {
            null
        }

        val ACTIONS = listOf(
            Intent.ACTION_TIME_TICK,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
        )
    }
}
