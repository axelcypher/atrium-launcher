package de.axelcypher.atrium.core.legacy

// Stand vor Schritt 14 (Commit 919ffde~1), unverändert bis auf Paket und Importe: nur für die Tests, ob eine ältere
// Version eine neue `areas.json` liest (AreasManageReviewTest). Nicht anpassen.

import de.axelcypher.atrium.core.AppEntry
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.AppSearch
import de.axelcypher.atrium.core.ProfileKind

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/**
 * Speicherform von [Areas] als JSON (docs/architecture.md, „Bereiche“), Fassung [VERSION]:
 *
 * ```json
 * {"version":1,"areas":[{"id":"apps","name":"Apps"},…],"assignments":{"paket/klasse#0":"kennung",…},"hidden":[…]}
 * ```
 *
 * Lesen ist nachsichtig und wirft nie: Unbekannte Felder zählen nicht, kaputte Einträge fallen einzeln weg (dazu
 * die Regeln von [Areas.of]). Eine kaputte Datei oder eine andere Fassung ergibt `null`, damit der Aufrufer sie nicht
 * unbesehen mit einem leeren Zustand überschreibt.
 */
public object AreasJson {
    /** Fassung der Speicherform; eine andere liest diese Version nicht. */
    public const val VERSION: Int = 1

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Textform von [areas]; Zuordnungen und versteckte Apps sortiert, damit gleiche Zustände gleich aussehen. */
    public fun encode(areas: Areas): String = json.encodeToString(
        FileForm.serializer(),
        FileForm(
            version = VERSION,
            areas = areas.list.map { AreaForm(it.id, it.name) },
            assignments = areas.assignments.entries.associate { (app, id) -> app.toString() to id }.toSortedMap(),
            hidden = areas.hidden.map(AppKey::toString).sorted(),
        ),
    )

    /**
     * Liest [text]; einzelne Einträge, die nicht passen, fallen weg, statt den Rest mitzureißen. `null`, wenn der Text
     * als Ganzes nicht lesbar ist: kein JSON-Objekt oder eine andere Fassung als [VERSION].
     */
    public fun decode(text: String): Areas? {
        val root = try {
            json.parseToJsonElement(text)
        } catch (_: SerializationException) {
            return null
        }
        if (root !is JsonObject) return null
        val version = (root["version"] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
        if (version != VERSION) return null
        val areas = (root["areas"] as? JsonArray).orEmpty().mapNotNull(::decodeArea)
        val assignments = (root["assignments"] as? JsonObject).orEmpty().entries.mapNotNull { (app, id) ->
            val key = AppKey.parse(app) ?: return@mapNotNull null
            key to (string(id) ?: return@mapNotNull null)
        }.toMap()
        val hidden = (root["hidden"] as? JsonArray).orEmpty().mapNotNullTo(LinkedHashSet()) { item ->
            string(item)?.let(AppKey::parse)
        }
        return Areas.of(areas, assignments, hidden)
    }

    private fun decodeArea(element: JsonElement): Area? = try {
        json.decodeFromJsonElement(AreaForm.serializer(), element).let { Area(it.id, it.name) }
    } catch (_: IllegalArgumentException) {
        // SerializationException ist eine IllegalArgumentException: falscher Typ, fehlendes Feld, null.
        null
    }

    private fun string(element: JsonElement): String? = (element as? JsonPrimitive)?.takeIf { it.isString }?.content
}

@Serializable
private class FileForm(
    val version: Int,
    val areas: List<AreaForm>,
    val assignments: Map<String, String>,
    val hidden: List<String>,
)

@Serializable
private class AreaForm(val id: String, val name: String)
