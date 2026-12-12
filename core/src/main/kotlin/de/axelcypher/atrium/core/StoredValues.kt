package de.axelcypher.atrium.core

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * Werte eines Stores in SharedPreferences als JSON-Objekt, für seinen Abschnitt der Sicherung ([BackupSection], Schritt
 * 13): je Schlüssel ein Text, ein Wahrheitswert oder eine ganze Zahl, wie der Store sie schreibt. So bleibt die Speicherform
 * des Stores (seine Schlüssel und sein Lesen über `SharedPreferences.getAll`) auch die Form seines Abschnitts.
 */
public object StoredValues {
    /**
     * JSON-Objekt aus [values]: [String], [Boolean], [Int] und [Long]; `null` heißt „kein Eintrag“ und fehlt. Wirft
     * [IllegalArgumentException] bei einem anderen Typ (Fehler im Store).
     */
    public fun encode(values: Map<String, Any?>): String = buildJsonObject {
        for ((key, value) in values.entries.sortedBy { it.key }) {
            when (value) {
                null -> Unit
                is String -> put(key, value)
                is Boolean -> put(key, value)
                is Int -> put(key, value)
                is Long -> put(key, value)
                else -> throw IllegalArgumentException("Typ von '$key' nicht unterstützt: ${value.javaClass.name}")
            }
        }
    }.toString()

    /**
     * Werte aus [text] wie `SharedPreferences.getAll`: Text als [String], `true`/`false` als [Boolean], ganze Zahlen als
     * [Int], wenn sie passen, sonst als [Long]. Andere Werte (Kommazahlen, `null`, Listen, Objekte) fehlen; dann gilt beim
     * Store wie beim eigenen Lesen sein Standard. `null`, wenn [text] kein JSON-Objekt ist.
     */
    public fun decode(text: String): Map<String, Any>? {
        val root = try {
            Json.parseToJsonElement(text)
        } catch (_: SerializationException) {
            return null
        }
        if (root !is JsonObject) return null
        val values = LinkedHashMap<String, Any>()
        for ((key, element) in root) {
            val primitive = element as? JsonPrimitive ?: continue
            val value: Any = when {
                primitive.isString -> primitive.content
                else -> primitive.booleanOrNull ?: primitive.intOrNull ?: primitive.longOrNull ?: continue
            }
            values[key] = value
        }
        return values
    }
}
