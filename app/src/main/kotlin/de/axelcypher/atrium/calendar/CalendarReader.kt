package de.axelcypher.atrium.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.ExtendedProperties
import android.provider.CalendarContract.Instances
import android.util.Log
import androidx.core.content.ContextCompat
import de.axelcypher.atrium.core.Agenda
import de.axelcypher.atrium.core.AgendaEntry
import de.axelcypher.atrium.core.DeviceCalendar
import de.axelcypher.atrium.core.EventUrl
import java.time.LocalDate
import java.time.ZoneId

/**
 * Ein gelesener Termin (eine Instanz, Serien sind schon aufgelöst): [entry] für die Listen, dazu was zum Öffnen in der
 * Kalender-App nötig ist ([eventId], Anfang und Ende der Instanz in Millisekunden seit 1970) und die geprüfte URL des
 * Termins ([url], Feld `URL` aus ICSx5 und ähnlichen Sync-Apps, sonst `null`; Schritt 23). Liegt nur im Speicher.
 */
data class CalendarEvent(
    val entry: AgendaEntry,
    val eventId: Long,
    val beginMillis: Long,
    val endMillis: Long,
    val url: String? = null,
)

/** `true`, wenn Atrium den Kalender lesen darf (`READ_CALENDAR`). */
fun Context.canReadCalendar(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

/**
 * Liest die Termine der Kalender-Listen aus `CalendarContract.Instances` (docs/architecture.md, „Kalender“): aus den
 * gewählten Kalendern (ohne eigene Auswahl die im Kalender des Geräts sichtbaren), ohne abgesagte Termine und ohne
 * solche, denen der Nutzer selbst abgesagt hat, je Termin mit seiner URL aus `ExtendedProperties`. Dazu die Kalender
 * des Geräts für die Auswahl in den Einstellungen ([calendars]). Nur lesen, nichts speichern oder loggen.
 */
class CalendarReader(context: Context) {
    private val context: Context = context.applicationContext

    /** `true`, wenn Atrium den Kalender lesen darf (`READ_CALENDAR`). */
    fun hasPermission(): Boolean = context.canReadCalendar()

    /**
     * Termine rund um den Zeitraum von [days] Tagen ab [today] (Datum in [zone], der Zeitzone des Geräts); den genauen
     * Schnitt macht [Agenda]. [calendars]: `null` liest die sichtbaren Kalender (`VISIBLE = 1`), sonst genau die mit diesen
     * IDs (leer: keine Termine, ohne Abfrage); die Bedingung baut [eventSelection]. Die URLs der Termine kommen danach
     * in einer Abfrage für alle gelesenen Termine dazu ([urls]). Blockiert, also im Hintergrund aufrufen. Wirft
     * [SecurityException] ohne Berechtigung.
     */
    fun read(today: LocalDate, zone: ZoneId, days: Int, calendars: Set<Long>?): List<CalendarEvent> {
        val selection = eventSelection(calendars) ?: return emptyList()
        // Einen Tag Rand auf jeder Seite: Ganztägige Termine liegen als UTC-Mitternacht im Kalender, der Zeitraum gilt in
        // der Zone des Geräts. Instances liefert alle Instanzen, die in das Fenster hineinreichen, auch laufende.
        val from = today.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = today.plusDays(days + 1L).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = Instances.CONTENT_URI.buildUpon()
            .also { ContentUris.appendId(it, from) }
            .also { ContentUris.appendId(it, to) }
            .build()
        val cursor = context.contentResolver.query(uri, PROJECTION, selection, null, null) ?: return emptyList()
        val events = cursor.use {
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
        val urls = urls(events.mapTo(HashSet()) { it.eventId })
        return if (urls.isEmpty()) events else events.map { event -> urls[event.eventId]?.let { event.copy(url = it) } ?: event }
    }

    /**
     * Geprüfte URLs ([EventUrl.of]) der Termine mit den IDs [eventIds], in einer Abfrage auf `ExtendedProperties` mit dem
     * Namen [EXTNAME_URL] (Bedingung: [urlSelection]). Termine ohne gültige URL fehlen in der Zuordnung; hat ein Termin
     * mehrere Zeilen, gilt die erste gültige nach `_ID` (die zuerst abgelegte). [eventIds] sind alle gelesenen Termine des
     * Zeitraums, nicht nur die gezeigten; auch Tausende bleiben eine Abfrage weit unter den Grenzen von SQLite. Schlägt die Abfrage fehl (außer ohne Berechtigung), bleiben die Termine
     * ohne URL und öffnen sich wie bisher; geloggt wird nur die Art des Fehlers, nie ein Wert.
     */
    private fun urls(eventIds: Set<Long>): Map<Long, String> {
        val selection = urlSelection(eventIds) ?: return emptyMap()
        return try {
            val cursor = context.contentResolver.query(
                ExtendedProperties.CONTENT_URI,
                URL_PROJECTION,
                selection,
                arrayOf(EXTNAME_URL),
                // Feste Reihenfolge für „die erste gültige“ (Review 23 R5): in der Reihenfolge des Ablegens.
                "${ExtendedProperties._ID} ASC",
            ) ?: return emptyMap()
            cursor.use {
                buildMap {
                    while (it.moveToNext()) {
                        val id = it.getLong(COLUMN_URL_EVENT_ID)
                        if (id in this) continue
                        EventUrl.of(it.getString(COLUMN_URL_VALUE))?.let { url -> put(id, url) }
                    }
                }
            }
        } catch (e: SecurityException) {
            throw e
        } catch (e: RuntimeException) {
            Log.w(TAG, "URLs der Termine konnten nicht gelesen werden: ${e.javaClass.name}")
            emptyMap()
        }
    }

    /**
     * Alle Kalender des Geräts (`CalendarContract.Calendars`) für die Auswahl in den Einstellungen, ungeordnet; gelesen
     * werden nur ID, Anzeigename, Konto und „sichtbar“. Blockiert, also im Hintergrund aufrufen. Wirft [SecurityException]
     * ohne Berechtigung.
     */
    fun calendars(): List<DeviceCalendar> {
        val cursor = context.contentResolver.query(Calendars.CONTENT_URI, CALENDAR_PROJECTION, null, null, null)
            ?: return emptyList()
        return cursor.use {
            buildList(it.count) {
                while (it.moveToNext()) {
                    add(
                        DeviceCalendar(
                            id = it.getLong(COLUMN_CALENDAR_ID),
                            name = it.getString(COLUMN_CALENDAR_NAME).orEmpty(),
                            account = it.getString(COLUMN_CALENDAR_ACCOUNT).orEmpty(),
                            visible = it.getInt(COLUMN_CALENDAR_VISIBLE) != 0,
                        ),
                    )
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

        val URL_PROJECTION = arrayOf(ExtendedProperties.EVENT_ID, ExtendedProperties.VALUE)
        const val COLUMN_URL_EVENT_ID = 0
        const val COLUMN_URL_VALUE = 1
        const val TAG = "Atrium"

        val CALENDAR_PROJECTION = arrayOf(Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME, Calendars.VISIBLE)
        const val COLUMN_CALENDAR_ID = 0
        const val COLUMN_CALENDAR_NAME = 1
        const val COLUMN_CALENDAR_ACCOUNT = 2
        const val COLUMN_CALENDAR_VISIBLE = 3
    }
}
