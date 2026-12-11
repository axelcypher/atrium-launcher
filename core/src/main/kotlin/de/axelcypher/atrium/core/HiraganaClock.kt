package de.axelcypher.atrium.core

import java.time.DayOfWeek
import java.time.LocalDateTime

/**
 * Datum und Uhrzeit der Startseite in Hiragana (docs/architecture.md, „Startseite“).
 *
 * @property weekday Wochentag, z. B. きんようび
 * @property day Tag im Monat als Zahl (1–31)
 * @property month Monat, z. B. じゅうにがつ
 * @property hour Stunde im 12-Stunden-Takt mit ごぜん oder ごご davor, z. B. ごごろくじ
 * @property minutes Minuten, z. B. じゅうろっぷん; zur vollen Stunde ちょうど
 */
public data class HiraganaTime(
    val weekday: String,
    val day: Int,
    val month: String,
    val hour: String,
    val minutes: String,
)

/**
 * Macht aus Datum und Uhrzeit die Hiragana der Startseite. Die Stunde zählt im 12-Stunden-Takt ab 0: Mitternacht ist
 * ごぜんれいじ, Mittag ごごれいじ (docs/plan.md, „Annahmen“). Sekunden zählen nicht.
 */
public object HiraganaClock {
    private val WEEKDAYS = mapOf(
        DayOfWeek.MONDAY to "げつようび",
        DayOfWeek.TUESDAY to "かようび",
        DayOfWeek.WEDNESDAY to "すいようび",
        DayOfWeek.THURSDAY to "もくようび",
        DayOfWeek.FRIDAY to "きんようび",
        DayOfWeek.SATURDAY to "どようび",
        DayOfWeek.SUNDAY to "にちようび",
    )

    /** Januar bis Dezember. */
    private val MONTHS = listOf(
        "いちがつ", "にがつ", "さんがつ", "しがつ", "ごがつ", "ろくがつ",
        "しちがつ", "はちがつ", "くがつ", "じゅうがつ", "じゅういちがつ", "じゅうにがつ",
    )

    /** Stunden 0 bis 11, ohne ごぜん oder ごご. */
    private val HOURS = listOf(
        "れいじ", "いちじ", "にじ", "さんじ", "よじ", "ごじ",
        "ろくじ", "しちじ", "はちじ", "くじ", "じゅうじ", "じゅういちじ",
    )

    private const val MORNING = "ごぜん"
    private const val AFTERNOON = "ごご"

    /** Zehner der Minuten vor einem Einer (10 bis 50); Index = Zehnerstelle. */
    private val TENS = listOf("", "じゅう", "にじゅう", "さんじゅう", "よんじゅう", "ごじゅう")

    /** Volle Zehner (10 bis 50); Index = Zehnerstelle. */
    private val FULL_TENS = listOf("", "じゅっぷん", "にじゅっぷん", "さんじゅっぷん", "よんじゅっぷん", "ごじゅっぷん")

    /** Einer der Minuten mit ふん bzw. ぷん; Index = Einerstelle. */
    private val ONES = listOf(
        "", "いっぷん", "にふん", "さんぷん", "よんぷん", "ごふん", "ろっぷん", "ななふん", "はっぷん", "きゅうふん",
    )

    private const val FULL_HOUR = "ちょうど"

    /** Wochentag, Tag, Monat, Stunde und Minuten von [time]. */
    public fun of(time: LocalDateTime): HiraganaTime = HiraganaTime(
        weekday = WEEKDAYS.getValue(time.dayOfWeek),
        day = time.dayOfMonth,
        month = MONTHS[time.month.ordinal],
        hour = hour(time.hour),
        minutes = minutes(time.minute),
    )

    private fun hour(hour: Int): String = (if (hour < 12) MORNING else AFTERNOON) + HOURS[hour % 12]

    private fun minutes(minute: Int): String {
        val tens = minute / 10
        val ones = minute % 10
        return when {
            minute == 0 -> FULL_HOUR
            ones == 0 -> FULL_TENS[tens]
            else -> TENS[tens] + ONES[ones]
        }
    }
}
