package de.axelcypher.atrium.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

/**
 * Speicherform von [Areas] als JSON (docs/architecture.md, „Bereiche“), Fassung [VERSION]:
 *
 * ```json
 * {"version":1,"areas":[{"id":"apps","name":"Apps"},…,{"id":"work","name":"Geschäftlich"}],
 *  "assignments":{"paket/klasse#0":"kennung",…},"hidden":[…]}
 * ```
 *
 * Ein Bereich mit Symbol (Schritt 14) trägt zusätzlich `"icon":{"pack":"paket","drawable":"name"}` oder
 * `"icon":{"app":"paket/klasse#0"}`; ohne Symbol fehlt das Feld. Die Fassung bleibt 1: Alte Dateien ohne `icon` und ohne
 * „Geschäftlich“ lesen sich wie bisher ([Areas.of] hängt es hinten an), und eine Version vor Schritt 14 liest eine neue
 * Datei weiter, mit allen eigenen Bereichen und Zuordnungen. Speichert sie danach, sind verloren: alle Symbole (sie
 * übergeht `icon`), die Lage von „Geschäftlich“ (sie verwirft es, der Name ist dort vergeben; umbenannt zeigt sie es als
 * leeren Bereich, und es kommt mit Name und Lage zurück) und der Name eines Standardbereichs „Geschäftlich“ (dort „Apps“).
 * Einen eigenen Bereich namens „Geschäftlich“, den sie verwürfe, gibt es nicht ([AreaError.RESERVED_NAME]).
 * Seit Schritt 22 auch `"icon":{"lucide":"name"}` (Lucide-Symbol); eine Version davor liest es als kaputtes Symbol (der
 * Bereich bleibt, mit dem Kürzel).
 *
 * Lesen ist nachsichtig und wirft nie: Unbekannte Felder zählen nicht, kaputte Einträge fallen einzeln weg (dazu
 * die Regeln von [Areas.of]), ein kaputtes Symbol nur mit sich selbst (der Bereich bleibt, mit dem Kürzel). Eine
 * kaputte Datei oder eine andere Fassung ergibt `null`, damit der Aufrufer sie nicht unbesehen mit einem leeren Zustand
 * überschreibt.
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
            areas = areas.list.map(::encodeArea),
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

    private fun encodeArea(area: Area): JsonObject = buildJsonObject {
        put("id", area.id)
        put("name", area.name)
        area.icon?.let { put("icon", encodeIcon(it)) }
    }

    /**
     * Textform eines Symbols: `{"pack":"paket","drawable":"name"}`, `{"app":"paket/klasse#0"}` oder (Schritt 22)
     * `{"lucide":"name"}`; auch für eigene Symbole von Apps ([AppOverridesJson]).
     */
    internal fun encodeIcon(icon: AreaIcon): JsonObject = when (icon) {
        is AreaIcon.Pack -> buildJsonObject {
            put(PACK, icon.pack)
            put(DRAWABLE, icon.drawable)
        }
        is AreaIcon.App -> buildJsonObject { put(APP, icon.app.toString()) }
        is AreaIcon.Lucide -> buildJsonObject { put(LUCIDE, icon.name) }
    }

    private fun decodeArea(element: JsonElement): Area? = try {
        json.decodeFromJsonElement(AreaForm.serializer(), element).let {
            Area(it.id, it.name, decodeIcon((element as? JsonObject)?.get("icon")))
        }
    } catch (_: IllegalArgumentException) {
        // SerializationException ist eine IllegalArgumentException: falscher Typ, fehlendes Feld, null.
        null
    }

    /**
     * Symbol aus seiner Textform ([encodeIcon]); `null`, wenn es fehlt oder nicht passt (dann zeigt der Bereich sein
     * Kürzel, die App ihr normales Symbol).
     */
    internal fun decodeIcon(element: JsonElement?): AreaIcon? {
        val icon = element as? JsonObject ?: return null
        val app = icon[APP]?.let(::string)
        if (app != null) return AppKey.parse(app)?.let(AreaIcon::App)
        val lucide = icon[LUCIDE]?.let(::string)
        // Lesen prüft nur die Form; einen Namen, den diese Fassung von Lucide nicht kennt, zeigt das Zeichnen als kein Symbol.
        if (lucide != null) return AreaIcon.Lucide.of(lucide)
        val pack = icon[PACK]?.let(::string) ?: return null
        val drawable = icon[DRAWABLE]?.let(::string) ?: return null
        // Paket und Namen prüft der Konstruktor; was nicht passt, fällt weg.
        return AreaIcon.Pack.of(pack, drawable)
    }

    private fun string(element: JsonElement): String? = (element as? JsonPrimitive)?.takeIf { it.isString }?.content

    private const val PACK = "pack"
    private const val DRAWABLE = "drawable"
    private const val APP = "app"
    private const val LUCIDE = "lucide"
}

@Serializable
private class FileForm(
    val version: Int,
    val areas: List<JsonObject>,
    val assignments: Map<String, String>,
    val hidden: List<String>,
)

@Serializable
private class AreaForm(val id: String, val name: String)
