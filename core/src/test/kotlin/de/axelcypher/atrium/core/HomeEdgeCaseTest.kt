package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Review-Tests zu Schritt 05 (Startseite): unabhängige Herleitung der Hiragana, Grenzfälle der Plätze und der
 * Textform, in der `settings.HomeStore` die Plätze speichert. Aus dem Review übernommen.
 */
class HomeEdgeCaseTest {
    // --- HiraganaClock, unabhängig hergeleitet ---------------------------------------------------------------

    private val onesStem = listOf("", "いっ", "に", "さん", "よん", "ご", "ろっ", "なな", "はっ", "きゅう")
    private val onesCounter = listOf("", "ぷん", "ふん", "ぷん", "ぷん", "ふん", "ぷん", "ふん", "ぷん", "ふん")
    private val tensStem = listOf("", "じゅう", "にじゅう", "さんじゅう", "よんじゅう", "ごじゅう")

    /** Minuten nach der Regel der Schritt-Datei, anders gebaut als im Produktcode (Stamm + Zählwort). */
    private fun expectedMinutes(m: Int): String {
        val tens = m / 10
        val ones = m % 10
        return when {
            m == 0 -> "ちょうど"
            ones == 0 -> tensStem[tens].dropLast(1) + "っぷん" // じゅう → じゅっぷん
            else -> tensStem[tens] + onesStem[ones] + onesCounter[ones]
        }
    }

    private val hourNames = listOf(
        "れいじ", "いちじ", "にじ", "さんじ", "よじ", "ごじ", "ろくじ", "しちじ", "はちじ", "くじ", "じゅうじ", "じゅういちじ",
    )

    @Test
    fun `jede Minute des Tages stimmt mit der unabhaengigen Herleitung`() {
        for (h in 0..23) for (m in 0..59) {
            val t = HiraganaClock.of(LocalDateTime.of(2026, 12, 11, h, m))
            val prefix = if (h < 12) "ごぜん" else "ごご"
            assertEquals("$h:$m", prefix + hourNames[h % 12], t.hour)
            assertEquals("$h:$m", expectedMinutes(m), t.minutes)
        }
    }

    @Test
    fun `alle 1440 Uhrzeiten sind verschieden`() {
        val all = (0..23).flatMap { h -> (0..59).map { m -> HiraganaClock.of(LocalDateTime.of(2026, 1, 1, h, m)) } }
            .map { it.hour + "|" + it.minutes }
        assertEquals(1440, all.toSet().size)
    }

    @Test
    fun `Sekunden und Nanosekunden zaehlen nicht`() {
        val a = HiraganaClock.of(LocalDateTime.of(2026, 12, 31, 23, 59, 0, 0))
        val b = HiraganaClock.of(LocalDateTime.of(2026, 12, 31, 23, 59, 59, 999_999_999))
        assertEquals(a, b)
    }

    @Test
    fun `Schalttag und Jahreswechsel`() {
        val leap = HiraganaClock.of(LocalDate.of(2028, 2, 29).atTime(12, 0))
        assertEquals(29, leap.day)
        assertEquals("にがつ", leap.month)
        assertEquals("かようび", leap.weekday) // 29.02.2028 ist ein Dienstag
        val newYear = HiraganaClock.of(LocalDate.of(2027, 1, 1).atTime(0, 0))
        assertEquals("いちがつ", newYear.month)
        assertEquals("きんようび", newYear.weekday) // 01.01.2027 ist ein Freitag
        assertEquals("ごぜんれいじ", newYear.hour)
        assertEquals("ちょうど", newYear.minutes)
    }

    @Test
    fun `alle Tage eines Jahres liefern Tag 1 bis 31 und keinen Fehler`() {
        var d = LocalDate.of(2026, 1, 1)
        while (d.year == 2026) {
            val t = HiraganaClock.of(d.atTime(9, 41))
            assertEquals(d.dayOfMonth, t.day)
            d = d.plusDays(1)
        }
    }

    // --- HomeSlots: Grenzfälle --------------------------------------------------------------------------------

    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val notes = AppKey("org.example.notes", ".Notes", 0)

    @Test
    fun `Setzen derselben App liefert dieselbe Instanz`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(1), mail)
        assertSame(slots, slots.set(HomeSlot.dock(1), mail))
    }

    @Test
    fun `of filtert ungueltige Plaetze und behaelt gueltige`() {
        val slots = HomeSlots.of(mapOf(HomeSlot.dock(10) to mail, HomeSlot.shortcut(2) to notes, HomeSlot.shortcut(-5) to mail).mapValues { HomeItem.App(it.value) })
        assertEquals(HomeSlots.EMPTY.set(HomeSlot.shortcut(2), notes), slots)
    }

    @Test
    fun `Aufloesen mit doppelten Eintraegen in der App-Liste stuerzt nicht ab`() {
        val slots = HomeSlots.EMPTY.set(HomeSlot.dock(0), mail)
        val home = slots.resolve(listOf("a" to mail, "b" to mail)) { it.second }
        assertNotNull(home[HomeSlot.dock(0)])
    }

    @Test
    fun `Aufloesen nach Leeren aller Plaetze ergibt keine Apps`() {
        var slots = HomeSlot.ALL.fold(HomeSlots.EMPTY) { acc, s -> acc.set(s, mail) }
        HomeSlot.ALL.forEach { assertEquals(HomeItem.App(mail), slots[it]) }
        slots = HomeSlot.ALL.fold(slots) { acc, s -> acc.clear(s) }
        assertEquals(HomeSlots.EMPTY, slots)
        assertTrue(slots.resolve(listOf(mail)) { it }.apps.isEmpty())
    }

    // --- Textform des AppKey, wie HomeStore sie speichert --------------------------------------------------------

    @Test
    fun `Textform uebersteht den Rundweg auch mit inneren Klassen und relativen Namen`() {
        val keys = listOf(
            AppKey("org.example.a", "org.example.a.Main\$Inner", 0),
            AppKey("org.example.b", ".Start", 10),
            AppKey("org.example.c", "org.example.c.Main", Long.MAX_VALUE),
            AppKey("org.example.ü", "org.example.ü.Ä", 150),
        )
        keys.forEach { assertEquals(it, AppKey.parse(it.toString())) }
    }

    @Test
    fun `kaputte gespeicherte Werte gelten als leer statt zu werfen`() {
        val broken = listOf(
            "", " ", "#", "/", "a/b", "a/b#", "a/b#x", "a/b#-1", "/b#0", "a/#0", "a//b#0", "a/b#0#1x",
            "a/b#99999999999999999999", "  /  #0", "a/b c#1\n", "\u0000/\u0000#0",
        )
        broken.forEach { text ->
            val parsed = runCatching { AppKey.parse(text) }
            assertTrue("parse warf bei '$text'", parsed.isSuccess)
            if (text in listOf("", " ", "#", "/", "a/b", "a/b#", "a/b#x", "a/b#-1", "/b#0", "a/#0", "a/b#99999999999999999999", "  /  #0")) {
                assertNull("'$text' darf kein Schlüssel sein", parsed.getOrNull())
            }
        }
    }
}
