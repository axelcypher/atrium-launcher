package de.axelcypher.atrium.core

/**
 * Ein Kalender des Geräts für die Auswahl in den Einstellungen (docs/architecture.md, „Einstellungen“): [id] aus dem
 * Kalender des Geräts, [name] und [account] nur zum Anzeigen, [visible] wie in der Kalender-App. Liegt nur im Speicher;
 * gespeichert wird höchstens die [id].
 */
public data class DeviceCalendar(val id: Long, val name: String, val account: String, val visible: Boolean)

/**
 * Auswahl der Kalender für die Kalender-Listen. Eine Auswahl ist `null` („Wie in der Kalender-App“: die dort sichtbaren
 * Kalender, auch neu hinzukommende) oder eine Menge von Kalender-IDs (genau diese, auch in der Kalender-App ausgeblendete;
 * leer: keine Termine).
 */
public object CalendarChoice {
    private val ORDER: Comparator<DeviceCalendar> =
        compareBy<DeviceCalendar, String>(String.CASE_INSENSITIVE_ORDER) { it.account }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            .thenBy { it.id }

    /** [calendars] in der Reihenfolge der Einstellungsseite: nach Konto, dann Name (ohne Unterschied der Schreibweise). */
    public fun sorted(calendars: List<DeviceCalendar>): List<DeviceCalendar> = calendars.sortedWith(ORDER)

    /** Ob [calendar] bei [selection] Termine liefert (Haken): ohne eigene Auswahl, wenn er in der Kalender-App sichtbar ist. */
    public fun isChecked(selection: Set<Long>?, calendar: DeviceCalendar): Boolean =
        selection?.contains(calendar.id) ?: calendar.visible

    /**
     * Auswahl nach dem Antippen des Kalenders [id] in [calendars] (den Kalendern des Geräts, wie gerade gelesen). Ohne
     * eigene Auswahl beginnt sie bei den sichtbaren; IDs, die nicht mehr in [calendars] stehen (gelöschte Kalender), fallen
     * dabei heraus. Fehlt [id] selbst in [calendars], bleibt [selection] unverändert.
     */
    public fun toggle(selection: Set<Long>?, id: Long, calendars: List<DeviceCalendar>): Set<Long>? {
        val existing = calendars.mapTo(HashSet()) { it.id }
        if (id !in existing) return selection
        val next = calendars.filter { isChecked(selection, it) }.mapTo(LinkedHashSet()) { it.id }
        if (!next.add(id)) next.remove(id)
        return next
    }

    /**
     * Auswahl [saved] aus einer Sicherung (Schritt 13) für dieses Gerät: Kalender-IDs gelten nur auf dem Gerät, auf dem
     * sie entstanden. Übernommen werden die IDs, die es in [existing] (den Kalendern des Geräts) gibt; bleibt von einer
     * eigenen Auswahl keine übrig oder lassen sich die Kalender nicht lesen ([existing] `null`, etwa ohne Berechtigung),
     * gilt „Wie in der Kalender-App“ (`null`). „Wie in der Kalender-App“ und die leere Auswahl (keine Termine) nennen
     * keinen Kalender und bleiben, wie sie sind.
     */
    public fun restore(saved: Set<Long>?, existing: Set<Long>?): Set<Long>? {
        if (saved.isNullOrEmpty()) return saved
        if (existing == null) return null
        val kept = saved.filterTo(LinkedHashSet()) { it in existing }
        return if (kept.isEmpty()) null else kept
    }
}
