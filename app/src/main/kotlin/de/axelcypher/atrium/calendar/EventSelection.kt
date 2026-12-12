package de.axelcypher.atrium.calendar

import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.ExtendedProperties
import android.provider.CalendarContract.Instances

/**
 * Bedingung (`selection`) der Abfrage der Termine in [CalendarReader.read], als reine Funktion ohne Android-Aufrufe
 * testbar (die Spaltennamen und Status sind Konstanten): zuerst die Wahl der Kalender, ohne eigene Auswahl
 * ([calendars] `null`) die im Kalender des Geräts sichtbaren (`VISIBLE = 1`), sonst genau die mit diesen IDs
 * (`CALENDAR_ID IN (…)`); dann ohne abgesagte und selbst abgelehnte Termine. `null` für eine leere Auswahl: Es gibt
 * nichts zu lesen, die Abfrage entfällt.
 *
 * Die IDs stehen direkt in der Abfrage, ohne Platzhalter (so gibt es keine Grenze für deren Zahl); weil sie Zahlen
 * sind, stehen in der Klammer nur Ziffern und Kommas, nichts anderes kann in die Abfrage gelangen.
 */
internal fun eventSelection(calendars: Set<Long>?): String? {
    val which = when {
        calendars == null -> "${Instances.VISIBLE} = 1"
        calendars.isEmpty() -> return null
        else -> "${Instances.CALENDAR_ID} IN (${calendars.joinToString(",")})"
    }
    return "$which AND $STATUS"
}

/**
 * Nicht abgesagt (`STATUS_CANCELED`), nicht selbst abgelehnt (`ATTENDEE_STATUS_DECLINED`). Beide Status dürfen fehlen
 * (`NULL`), dann zählt der Termin.
 */
private const val STATUS = "(${Instances.STATUS} IS NULL OR ${Instances.STATUS} != ${Instances.STATUS_CANCELED})" +
    " AND (${Instances.SELF_ATTENDEE_STATUS} IS NULL" +
    " OR ${Instances.SELF_ATTENDEE_STATUS} != ${Attendees.ATTENDEE_STATUS_DECLINED})"

/**
 * Name (`ExtendedProperties.NAME`), unter dem ICSx5 und DAVx⁵ (Bibliothek ical4android bzw. synctools von bitfire) das
 * Feld `URL` eines Termins ablegen, den Wert unverändert in `ExtendedProperties.VALUE`. Dort heißt er `EXTNAME_URL`
 * (`ContentResolver.CURSOR_ITEM_BASE_TYPE + "/vnd.ical4android.url"`); Beleg in docs/architecture.md, „Kalender“.
 */
internal const val EXTNAME_URL = "vnd.android.cursor.item/vnd.ical4android.url"

/**
 * Bedingung der Abfrage der URLs in [CalendarReader.read] auf `ExtendedProperties`: der Name als Platzhalter (Wert
 * [EXTNAME_URL]), dazu genau die Termine mit den IDs [eventIds], wie bei [eventSelection] als Zahlen direkt in der
 * Abfrage. `null` ohne Termine: Die Abfrage entfällt.
 */
internal fun urlSelection(eventIds: Set<Long>): String? =
    if (eventIds.isEmpty()) {
        null
    } else {
        "${ExtendedProperties.NAME} = ? AND ${ExtendedProperties.EVENT_ID} IN (${eventIds.joinToString(",")})"
    }
