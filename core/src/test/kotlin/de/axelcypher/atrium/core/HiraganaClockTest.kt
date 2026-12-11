package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Datum und Uhrzeit in Hiragana ([HiraganaClock]). */
class HiraganaClockTest {
    private fun at(hour: Int, minute: Int) = HiraganaClock.of(LocalDateTime.of(2026, 12, 11, hour, minute))

    @Test
    fun `Beispiel der Startseite`() {
        // Freitag, 11. Dezember 2026, 18:16
        assertEquals(
            HiraganaTime(weekday = "きんようび", day = 11, month = "じゅうにがつ", hour = "ごごろくじ", minutes = "じゅうろっぷん"),
            HiraganaClock.of(LocalDateTime.of(2026, 12, 11, 18, 16, 42)),
        )
    }

    @Test
    fun `alle Wochentage`() {
        val expected = listOf("げつようび", "かようび", "すいようび", "もくようび", "きんようび", "どようび", "にちようび")
        // 7. bis 13. Dezember 2026: Montag bis Sonntag
        val actual = (7..13).map { HiraganaClock.of(LocalDate.of(2026, 12, it).atTime(9, 0)).weekday }
        assertEquals(expected, actual)
    }

    @Test
    fun `alle Monate`() {
        val expected = listOf(
            "いちがつ", "にがつ", "さんがつ", "しがつ", "ごがつ", "ろくがつ",
            "しちがつ", "はちがつ", "くがつ", "じゅうがつ", "じゅういちがつ", "じゅうにがつ",
        )
        assertEquals(expected, (1..12).map { HiraganaClock.of(LocalDateTime.of(2026, it, 1, 9, 0)).month })
    }

    @Test
    fun `Tag als Zahl`() {
        assertEquals(1, HiraganaClock.of(LocalDateTime.of(2026, 3, 1, 0, 0)).day)
        assertEquals(31, HiraganaClock.of(LocalDateTime.of(2026, 12, 31, 23, 59)).day)
    }

    @Test
    fun `alle Stunden`() {
        val expected = listOf(
            "ごぜんれいじ", "ごぜんいちじ", "ごぜんにじ", "ごぜんさんじ", "ごぜんよじ", "ごぜんごじ",
            "ごぜんろくじ", "ごぜんしちじ", "ごぜんはちじ", "ごぜんくじ", "ごぜんじゅうじ", "ごぜんじゅういちじ",
            "ごごれいじ", "ごごいちじ", "ごごにじ", "ごごさんじ", "ごごよじ", "ごごごじ",
            "ごごろくじ", "ごごしちじ", "ごごはちじ", "ごごくじ", "ごごじゅうじ", "ごごじゅういちじ",
        )
        assertEquals(expected, (0..23).map { at(it, 0).hour })
    }

    @Test
    fun `alle Minuten`() {
        val expected = listOf(
            "ちょうど", "いっぷん", "にふん", "さんぷん", "よんぷん",
            "ごふん", "ろっぷん", "ななふん", "はっぷん", "きゅうふん",
            "じゅっぷん", "じゅういっぷん", "じゅうにふん", "じゅうさんぷん", "じゅうよんぷん",
            "じゅうごふん", "じゅうろっぷん", "じゅうななふん", "じゅうはっぷん", "じゅうきゅうふん",
            "にじゅっぷん", "にじゅういっぷん", "にじゅうにふん", "にじゅうさんぷん", "にじゅうよんぷん",
            "にじゅうごふん", "にじゅうろっぷん", "にじゅうななふん", "にじゅうはっぷん", "にじゅうきゅうふん",
            "さんじゅっぷん", "さんじゅういっぷん", "さんじゅうにふん", "さんじゅうさんぷん", "さんじゅうよんぷん",
            "さんじゅうごふん", "さんじゅうろっぷん", "さんじゅうななふん", "さんじゅうはっぷん", "さんじゅうきゅうふん",
            "よんじゅっぷん", "よんじゅういっぷん", "よんじゅうにふん", "よんじゅうさんぷん", "よんじゅうよんぷん",
            "よんじゅうごふん", "よんじゅうろっぷん", "よんじゅうななふん", "よんじゅうはっぷん", "よんじゅうきゅうふん",
            "ごじゅっぷん", "ごじゅういっぷん", "ごじゅうにふん", "ごじゅうさんぷん", "ごじゅうよんぷん",
            "ごじゅうごふん", "ごじゅうろっぷん", "ごじゅうななふん", "ごじゅうはっぷん", "ごじゅうきゅうふん",
        )
        assertEquals(60, expected.size)
        assertEquals(expected, (0..59).map { at(10, it).minutes })
    }

    @Test
    fun `Beispiele der Schritt-Datei`() {
        assertEquals("ごごろくじ", at(18, 16).hour)
        assertEquals("ごぜんれいじ", at(0, 30).hour)
        assertEquals("ごごれいじ", at(12, 5).hour)
        assertEquals("じゅうろっぷん", at(18, 16).minutes)
        assertEquals("にじゅういっぷん", at(9, 21).minutes)
        assertEquals("よんじゅっぷん", at(9, 40).minutes)
        assertEquals("ちょうど", at(7, 0).minutes)
    }

    @Test
    fun `Mitternacht und Mittag`() {
        assertEquals(HiraganaTime("きんようび", 11, "じゅうにがつ", "ごぜんれいじ", "ちょうど"), at(0, 0))
        assertEquals(HiraganaTime("きんようび", 11, "じゅうにがつ", "ごごれいじ", "ちょうど"), at(12, 0))
        assertEquals("ごごじゅういちじ", at(23, 59).hour)
        assertEquals("ごじゅうきゅうふん", at(23, 59).minutes)
    }

    @Test
    fun `nur Zeichen aus dem Hiragana-Block`() {
        // Die senkrechte Uhr setzt ein Zeichen je Zeile; jedes muss ein einzelnes Hiragana (U+3041 bis U+309F) sein.
        val texts = (0..23).flatMap { h -> (0..59).map { m -> at(h, m) } }.flatMap { listOf(it.hour, it.minutes) }
        texts.forEach { text -> text.forEach { assertTrue(text, it.code in 0x3041..0x309F) } }
    }
}
