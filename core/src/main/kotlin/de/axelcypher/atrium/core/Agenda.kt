package de.axelcypher.atrium.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

/**
 * Ein Termin für die Kalender-Listen der Startseite, ohne Android-Typen (docs/architecture.md, „Kalender“). Das Ende
 * ist jeweils exklusiv. Ein leerer [title] bleibt leer; den Ersatztext setzt die Oberfläche.
 */
public sealed interface AgendaEntry {
    public val title: String

    /** Ganztägig von [start] bis vor [end], als Datum. */
    public data class AllDay(override val title: String, val start: LocalDate, val end: LocalDate) : AgendaEntry

    /**
     * Mit Uhrzeit von [start] bis vor [end], in der Zeitzone des Geräts. Mit Zone, damit Zeitpunkte in der doppelten
     * Stunde beim Wechsel auf Winterzeit eindeutig bleiben (Reihenfolge und Ende rechnen mit dem Zeitpunkt).
     */
    public data class Timed(override val title: String, val start: ZonedDateTime, val end: ZonedDateTime) : AgendaEntry

    public companion object {
        /**
         * Eintrag aus den Werten des Kalenders (Anfang und Ende in Millisekunden seit 1970): Ganztägige Termine liegen
         * dort als UTC-Mitternacht und werden in UTC gelesen, alle anderen in [zone], der Zeitzone des Geräts.
         */
        public fun of(title: String, allDay: Boolean, beginMillis: Long, endMillis: Long, zone: ZoneId): AgendaEntry {
            val begin = Instant.ofEpochMilli(beginMillis)
            val end = Instant.ofEpochMilli(endMillis)
            // Nicht LocalDate.ofInstant: das gibt es auf Android erst ab API 34.
            return if (allDay) {
                AllDay(title, begin.atOffset(ZoneOffset.UTC).toLocalDate(), end.atOffset(ZoneOffset.UTC).toLocalDate())
            } else {
                Timed(title, ZonedDateTime.ofInstant(begin, zone), ZonedDateTime.ofInstant(end, zone))
            }
        }
    }
}

/**
 * Die beiden Listen der Startseite: oben [allDay] (ganztägig), darunter [timed] (mit Uhrzeit), jeweils sortiert und
 * gekürzt ([Agenda]).
 */
public data class AgendaLists<out T>(val allDay: List<T>, val timed: List<T>) {
    public companion object {
        private val EMPTY = AgendaLists<Nothing>(emptyList(), emptyList())

        /** Beide Listen leer. */
        public fun <T> empty(): AgendaLists<T> = EMPTY
    }
}

/**
 * Inhalt der Kalender-Listen (Entwurf A, docs/plan.md, „Annahmen“; Zeitraum und Höchstzahlen aus [AgendaOptions]). Der
 * Zeitraum ist heute und die folgenden [AgendaOptions.days] − 1 Tage, nach dem Datum, nicht [AgendaOptions.days] × 24
 * Stunden.
 *
 * - **Ganztägig:** zählt, wenn der Termin heute noch läuft oder im Zeitraum beginnt; ein mehrtägiger Termin, der vor
 *   heute begann, steht also mit seinem Anfangsdatum da. Höchstens [AgendaOptions.maxAllDay].
 * - **Mit Uhrzeit:** zählt, solange er nicht zu Ende ist ([AgendaEntry.Timed.end] nach `now`, als Zeitpunkt) und vor
 *   dem Ende des Zeitraums (Ortszeit) beginnt; ein laufender Termin bleibt bis zu seinem Ende stehen, auch wenn er vor
 *   heute begann. Höchstens [AgendaOptions.maxTimed].
 *
 * Beide Listen sind nach Anfang sortiert (mit Uhrzeit nach dem Zeitpunkt, so bleibt die doppelte Stunde beim Wechsel auf
 * Winterzeit in der richtigen Reihenfolge), dann nach Titel (ohne Unterschied von Groß- und Kleinschreibung, bei
 * Gleichheit genau).
 */
public object Agenda {
    /** Standard-Länge des Zeitraums in Tagen, heute mitgezählt ([AgendaOptions.DEFAULT_DAYS]). */
    public const val DAYS: Int = AgendaOptions.DEFAULT_DAYS

    /** Standard-Höchstzahl der ganztägigen Termine ([AgendaOptions.DEFAULT_MAX_ALL_DAY]). */
    public const val MAX_ALL_DAY: Int = AgendaOptions.DEFAULT_MAX_ALL_DAY

    /** Standard-Höchstzahl der Termine mit Uhrzeit ([AgendaOptions.DEFAULT_MAX_TIMED]). */
    public const val MAX_TIMED: Int = AgendaOptions.DEFAULT_MAX_TIMED

    private val TITLE: Comparator<String> = String.CASE_INSENSITIVE_ORDER.then(naturalOrder())

    /**
     * Die beiden Listen aus [items] zur Zeit [now] (Zeit des Geräts mit Zone, auf die Minute), mit Zeitraum und
     * Höchstzahlen aus [options]. [entry] liefert zu jedem Element seinen Termin; die Listen enthalten die Elemente selbst.
     */
    public fun <T> of(
        items: List<T>,
        now: ZonedDateTime,
        options: AgendaOptions = AgendaOptions.DEFAULT,
        entry: (T) -> AgendaEntry,
    ): AgendaLists<T> {
        val today = now.toLocalDate()
        val endDay = today.plusDays(options.days.toLong())
        val endTime: LocalDateTime = endDay.atStartOfDay()
        val instant = now.toInstant()
        val allDay = ArrayList<Pair<T, AgendaEntry.AllDay>>()
        val timed = ArrayList<Pair<T, AgendaEntry.Timed>>()
        for (item in items) {
            when (val e = entry(item)) {
                is AgendaEntry.AllDay -> if (e.start < endDay && (e.start >= today || e.end > today)) allDay += item to e
                is AgendaEntry.Timed -> if (e.start.toLocalDateTime() < endTime && e.end.toInstant() > instant) timed += item to e
            }
        }
        return AgendaLists(
            allDay = allDay
                .sortedWith(compareBy<Pair<T, AgendaEntry.AllDay>> { it.second.start }.thenBy(TITLE) { it.second.title })
                .take(options.maxAllDay)
                .map { it.first },
            timed = timed
                .sortedWith(compareBy<Pair<T, AgendaEntry.Timed>> { it.second.start.toInstant() }.thenBy(TITLE) { it.second.title })
                .take(options.maxTimed)
                .map { it.first },
        )
    }
}
