package de.axelcypher.atrium.calendar

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract

/**
 * Meldet, wenn sich etwas im Kalender des Geräts ändert (docs/architecture.md, „Kalender“): `ContentObserver` auf
 * `CalendarContract.CONTENT_URI` mit allen Nachfahren, also Termine und auch die Kalender selbst (für die Auswahl auf
 * der Einstellungsseite). Die Meldung sagt nur „geändert“, keine Inhalte.
 *
 * Angemeldet nur zwischen [start] und [stop] (`onStart` bis `onStop` der Activity, wie
 * [de.axelcypher.atrium.clock.ClockSource]) und nur mit Berechtigung: Ohne `READ_CALENDAR` tut [start] nichts; wird sie
 * später erteilt, ruft die Activity [start] erneut. Meldungen kommen auf dem Main-Thread. Nur auf dem Main-Thread
 * benutzen.
 */
class CalendarSource(context: Context, private val onCalendarChange: () -> Unit) {
    private val context: Context = context.applicationContext
    private var registered = false

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = onCalendarChange()
    }

    /** Meldet sich an, wenn Atrium den Kalender lesen darf; ein zweiter Aufruf ohne [stop] tut nichts. */
    fun start() {
        if (registered) return
        if (!context.canReadCalendar()) return
        try {
            context.contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
            registered = true
        } catch (_: SecurityException) {
            // Berechtigung gerade entzogen: nicht angemeldet; das nächste onStart versucht es wieder.
        }
    }

    /** Meldet sich ab; ohne [start] tut es nichts. */
    fun stop() {
        if (!registered) return
        context.contentResolver.unregisterContentObserver(observer)
        registered = false
    }
}
