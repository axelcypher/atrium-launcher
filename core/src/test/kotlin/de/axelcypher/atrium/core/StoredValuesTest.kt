package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** Werte eines Stores als Abschnitt der Sicherung ([StoredValues], Schritt 13). */
class StoredValuesTest {
    @Test
    fun `hin und zurueck mit allen Typen der Stores`() {
        val values = mapOf("calendar_days" to 14, "calendar_ids" to "3,7", "gesture_swipe_down" to false, "big" to 5_000_000_000L)
        assertEquals(values, StoredValues.decode(StoredValues.encode(values)))
    }

    @Test
    fun `null heisst kein Eintrag, die Schluessel stehen sortiert`() {
        assertEquals("""{"a":1,"b":"x"}""", StoredValues.encode(mapOf("b" to "x", "calendar_ids" to null, "a" to 1)))
        assertEquals("{}", StoredValues.encode(emptyMap()))
    }

    @Test
    fun `andere Typen sind ein Fehler im Store`() {
        assertThrows(IllegalArgumentException::class.java) { StoredValues.encode(mapOf("x" to 1.5f)) }
        assertThrows(IllegalArgumentException::class.java) { StoredValues.encode(mapOf("x" to setOf("a"))) }
    }

    @Test
    fun `Typen kommen wie aus SharedPreferences zurueck`() {
        val values = StoredValues.decode("""{"text":"true","flag":true,"small":-3,"large":-9000000000,"zero":0}""")
        assertEquals(mapOf("text" to "true", "flag" to true, "small" to -3, "large" to -9_000_000_000L, "zero" to 0), values)
        assertEquals(Int::class.javaObjectType, values?.get("small")?.javaClass)
        assertEquals(Long::class.javaObjectType, values?.get("large")?.javaClass)
    }

    @Test
    fun `andere Werte fehlen und lassen dem Store seinen Standard`() {
        val values = StoredValues.decode(
            """{"komma":1.5,"leer":null,"liste":[1],"objekt":{"a":1},"riesig":123456789012345678901234567890,"ok":7}""",
        )
        assertEquals(mapOf("ok" to 7), values)
    }

    @Test
    fun `kein JSON-Objekt ist nicht lesbar`() {
        for (text in listOf("", "kein JSON", "[]", "7", "\"x\"", "null", "{\"a\":")) {
            assertNull(text, StoredValues.decode(text))
        }
    }

    @Test
    fun `die Codecs der Stores lesen ihre Werte zurueck`() {
        val gestures = GestureSettings(swipeDown = false, doubleTap = true)
        assertEquals(gestures, StoredValues.decode(StoredValues.encode(gestures.encode()))?.let(GestureSettings::decode))
    }
}
