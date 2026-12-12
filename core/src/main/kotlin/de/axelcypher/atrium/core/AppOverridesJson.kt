package de.axelcypher.atrium.core

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

/**
 * Speicherform von [AppOverrides] als JSON (docs/architecture.md, „Apps“), Fassung [VERSION]:
 *
 * ```json
 * {"version":1,"apps":{"paket/klasse#0":{"name":"Post"},"paket/klasse#10":{"icon":{"pack":"paket","drawable":"name"}}}}
 * ```
 *
 * Je App (Textform des [AppKey]) `name` und/oder `icon`; das Symbol in derselben Form wie bei Bereichen ([AreasJson]),
 * `{"pack":…,"drawable":…}`, `{"app":"paket/klasse#0"}` oder (Schritt 22) `{"lucide":"name"}`. Was fehlt, ist nicht
 * gesetzt. Eine Version vor Schritt 22 liest ein Lucide-Symbol als kaputtes Symbol (die App zeigt ihr normales Symbol).
 *
 * Lesen ist nachsichtig und wirft nie: Unbekannte Felder zählen nicht; ein kaputter Eintrag (kein Objekt, kaputter
 * Schlüssel) fällt allein weg, ein kaputter Name (kein Text, leer, zu lang) oder ein kaputtes Symbol nur mit sich selbst,
 * dazu die Regeln von [AppOverrides.of]. Eine kaputte Datei oder eine andere Fassung ergibt `null`, damit der Aufrufer sie
 * nicht unbesehen mit einem leeren Zustand überschreibt.
 */
public object AppOverridesJson {
    /** Fassung der Speicherform; eine andere liest diese Version nicht. */
    public const val VERSION: Int = 1

    private val json = Json { ignoreUnknownKeys = true }

    /** Textform von [overrides]; Apps sortiert, damit gleiche Zustände gleich aussehen. */
    public fun encode(overrides: AppOverrides): String = buildJsonObject {
        put(VERSION_KEY, VERSION)
        put(
            APPS,
            buildJsonObject {
                for ((app, entry) in overrides.entries.entries.sortedBy { it.key.toString() }) {
                    put(
                        app.toString(),
                        buildJsonObject {
                            entry.name?.let { put(NAME, it) }
                            entry.icon?.let { put(ICON, AreasJson.encodeIcon(it)) }
                        },
                    )
                }
            },
        )
    }.toString()

    /**
     * Liest [text]; einzelne Einträge, die nicht passen, fallen weg, statt den Rest mitzureißen. `null`, wenn der Text
     * als Ganzes nicht lesbar ist: kein JSON-Objekt oder eine andere Fassung als [VERSION].
     */
    public fun decode(text: String): AppOverrides? {
        val root = try {
            json.parseToJsonElement(text)
        } catch (_: SerializationException) {
            return null
        }
        if (root !is JsonObject) return null
        val version = (root[VERSION_KEY] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
        if (version != VERSION) return null
        val entries = LinkedHashMap<AppKey, AppOverride>()
        for ((key, value) in (root[APPS] as? JsonObject).orEmpty()) {
            val app = AppKey.parse(key) ?: continue
            val item = value as? JsonObject ?: continue
            // Zwei Schreibweisen desselben Schlüssels (z. B. „#01“ und „#1“): Der erste Eintrag gilt.
            if (app in entries) continue
            entries[app] = AppOverride(name = item[NAME]?.let(::string), icon = AreasJson.decodeIcon(item[ICON]))
        }
        return AppOverrides.of(entries)
    }

    private fun string(element: JsonElement): String? = (element as? JsonPrimitive)?.takeIf { it.isString }?.content

    private const val VERSION_KEY = "version"
    private const val APPS = "apps"
    private const val NAME = "name"
    private const val ICON = "icon"
}
