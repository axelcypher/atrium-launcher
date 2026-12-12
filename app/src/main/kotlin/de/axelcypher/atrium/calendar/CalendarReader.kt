package de.axelcypher.atrium.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Instances
import androidx.core.content.ContextCompat
import de.axelcypher.atrium.core.Agenda
import de.axelcypher.atrium.core.AgendaEntry
import java.time.LocalDate
import java.time.ZoneId

/**
 * Ein gelesener Termin (eine Instanz, Serien sind schon aufgelöst): [entry] für die Listen, dazu was zum Öffnen in der
 * Kalender-App nötig ist ([eventId], Anfang und Ende der Instanz in Millisekunden seit 1970). Liegt nur im Speicher.
 */
data class CalendarEvent(val entry: AgendaEntry, val eventId: Long, val beginMillis: Long, val endMillis: Long)

/** `true`, wenn Atrium den Kalender lesen darf (`READ_CALENDAR`). */
fun Context.canReadCalendar(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

/**
 * Liest die Termine der Kalender-Listen aus `CalendarContract.Instances` (docs/architecture.md, „Kalender“): nur aus
 * Kalendern, die im Kalender des Geräts sichtbar sind, ohne abgesagte Termine und ohne solche, denen der Nutzer selbst
 * abgesagt hat. Nur lesen, nichts speichern oder loggen.
 */
class CalendarReader(context: Context) {
    private val context: Context = context.applicationContext

    /** `true`, wenn Atrium den Kalender lesen darf (`READ_CALENDAR`). */
    fun hasPermission(): Boolean = context.canReadCalendar()

    /**
     * Termine rund um den Zeitraum ab [today] (Datum in [zone], der Zeitzone des Geräts); den genauen Schnitt macht
     * [Agenda]. Blockiert, also im Hintergrund aufrufen. Wirft [SecurityException] ohne Berechtigung.
     */
    fun read(today: LocalDate, zone: ZoneId): List<CalendarEvent> {
        // Einen Tag Rand auf jeder Seite: Ganztägige Termine liegen als UTC-Mitternacht im Kalender, der Zeitraum gilt in
        // der Zone des Geräts. Instances liefert alle Instanzen, die in das Fenster hineinreichen, auch laufende.
        val from = today.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = today.plusDays(Agenda.DAYS + 1L).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = Instances.CONTENT_URI.buildUpon()
            .also { ContentUris.appendId(it, from) }
            .also { ContentUris.appendId(it, to) }
            .build()
        val cursor = context.contentResolver.query(uri, PROJECTION, SELECTION, null, null) ?: return emptyList()
        return cursor.use {
            buildList(it.count) {
                while (it.moveToNext()) {
                    val begin = it.getLong(COLUMN_BEGIN)
                    val end = it.getLong(COLUMN_END)
                    val title = it.getString(COLUMN_TITLE).orEmpty()
                    val allDay = it.getInt(COLUMN_ALL_DAY) != 0
                    add(CalendarEvent(AgendaEntry.of(title, allDay, begin, end, zone), it.getLong(COLUMN_EVENT_ID), begin, end))
                }
            }
        }
    }

    private companion object {
        val PROJECTION = arrayOf(Instances.EVENT_ID, Instances.BEGIN, Instances.END, Instances.TITLE, Instances.ALL_DAY)
        const val COLUMN_EVENT_ID = 0
        const val COLUMN_BEGIN = 1
        const val COLUMN_END = 2
        const val COLUMN_TITLE = 3
        const val COLUMN_ALL_DAY = 4

        /**
         * Sichtbare Kalender (`Calendars.VISIBLE`, Auswahl in der Kalender-App), nicht abgesagt (`STATUS_CANCELED`), nicht
         * selbst abgelehnt (`ATTENDEE_STATUS_DECLINED`). Beide Status dürfen fehlen (`NULL`), dann zählt der Termin.
         */
        val SELECTION = "${Instances.VISIBLE} = 1" +
            " AND (${Instances.STATUS} IS NULL OR ${Instances.STATUS} != ${Instances.STATUS_CANCELED})" +
            " AND (${Instances.SELF_ATTENDEE_STATUS} IS NULL" +
            " OR ${Instances.SELF_ATTENDEE_STATUS} != ${Attendees.ATTENDEE_STATUS_DECLINED})"
    }
}
