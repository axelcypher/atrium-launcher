package de.axelcypher.atrium.core

/**
 * Einstellungen der Kalender-Listen (docs/architecture.md, „Einstellungen“): Zeitraum [days] in Tagen, heute mitgezählt,
 * und die Höchstzahlen [maxAllDay] (ganztägig) und [maxTimed] (mit Uhrzeit); 0 blendet eine Liste aus. Werte außerhalb
 * der Grenzen werden auf die Grenzen gezogen, jede Instanz ist also gültig. Ohne Angaben gelten die Werte aus Entwurf A
 * ([DEFAULT]: 7 Tage, 3 und 5).
 */
public class AgendaOptions(
    days: Int = DEFAULT_DAYS,
    maxAllDay: Int = DEFAULT_MAX_ALL_DAY,
    maxTimed: Int = DEFAULT_MAX_TIMED,
) {
    /** Länge des Zeitraums in Tagen, heute mitgezählt; [MIN_DAYS] bis [MAX_DAYS]. */
    public val days: Int = days.coerceIn(MIN_DAYS, MAX_DAYS)

    /** Höchstzahl der ganztägigen Termine; [MIN_COUNT] bis [MAX_COUNT]. */
    public val maxAllDay: Int = maxAllDay.coerceIn(MIN_COUNT, MAX_COUNT)

    /** Höchstzahl der Termine mit Uhrzeit; [MIN_COUNT] bis [MAX_COUNT]. */
    public val maxTimed: Int = maxTimed.coerceIn(MIN_COUNT, MAX_COUNT)

    /** Kopie mit geänderten Werten, ebenfalls auf die Grenzen gezogen. */
    public fun copy(days: Int = this.days, maxAllDay: Int = this.maxAllDay, maxTimed: Int = this.maxTimed): AgendaOptions =
        AgendaOptions(days, maxAllDay, maxTimed)

    override fun equals(other: Any?): Boolean =
        other is AgendaOptions && days == other.days && maxAllDay == other.maxAllDay && maxTimed == other.maxTimed

    override fun hashCode(): Int = (days * 31 + maxAllDay) * 31 + maxTimed

    override fun toString(): String = "AgendaOptions(days=$days, maxAllDay=$maxAllDay, maxTimed=$maxTimed)"

    public companion object {
        /** Kürzester Zeitraum: nur heute. */
        public const val MIN_DAYS: Int = 1

        /** Längster Zeitraum in Tagen. */
        public const val MAX_DAYS: Int = 31

        /** Standard-Zeitraum: heute und die folgenden 6 Tage. */
        public const val DEFAULT_DAYS: Int = 7

        /** Kleinste Höchstzahl einer Liste: 0 blendet sie aus. */
        public const val MIN_COUNT: Int = 0

        /** Größte Höchstzahl einer Liste. */
        public const val MAX_COUNT: Int = 10

        /** Standard-Höchstzahl der ganztägigen Termine. */
        public const val DEFAULT_MAX_ALL_DAY: Int = 3

        /** Standard-Höchstzahl der Termine mit Uhrzeit. */
        public const val DEFAULT_MAX_TIMED: Int = 5

        /** Die Standardwerte (Entwurf A). */
        public val DEFAULT: AgendaOptions = AgendaOptions()
    }
}
