package de.axelcypher.atrium.core

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Speicherform der Ordner ([Folders], Schritt 18, docs/architecture.md, „Ordner“) als JSON, Fassung [VERSION]:
 *
 * ```json
 * {"version":1,"folders":[{"id":"kennung","name":"Spiele","area":"apps","apps":["paket/klasse#0",…]},
 *                         {"id":"kennung","name":"Ordner","apps":[…]}]}
 * ```
 *
 * Je Ordner Kennung, Name, Apps in ihrer Reihenfolge (Textform von [AppKey]) und im App-Menü die Kennung seines Bereichs
 * unter `area`; ohne `area` liegt er auf der Startseite (der Platz verweist mit [HomeItem.Folder] auf ihn). Die Ordner
 * stehen in der Reihenfolge ihres Anlegens.
 *
 * Lesen ist nachsichtig und wirft nie: Unbekannte Felder zählen nicht, kaputte Ordner (falscher Typ, fehlendes Feld,
 * ungültige Kennung, ungültiger Name oder Bereich, doppelte Kennung, keine lesbare App) fallen einzeln weg, kaputte oder
 * doppelte Apps ebenso (dazu die Regeln von [Folders.of]). Ein kaputter Text oder eine andere Fassung ergibt `null`, damit
 * der Aufrufer ihn nicht unbesehen mit einem leeren Zustand überschreibt.
 */
public object FoldersJson {
    /** Fassung der Speicherform; eine andere liest diese Version nicht. */
    public const val VERSION: Int = 1

    private val json = Json { ignoreUnknownKeys = true }

    /** Textform von [folders]. */
    public fun encode(folders: Folders): String = buildJsonObject {
        put(VERSION_KEY, VERSION)
        putJsonArray(FOLDERS) {
            for (folder in folders.list) {
                add(
                    buildJsonObject {
                        put(ID, folder.id)
                        put(NAME, folder.name)
                        folder.area?.let { put(AREA, it) }
                        putJsonArray(APPS) { folder.apps.forEach { add(it.toString()) } }
                    },
                )
            }
        }
    }.toString()

    /**
     * Liest [text]; einzelne Ordner oder Apps, die nicht passen, fallen weg, statt den Rest mitzureißen. `null`, wenn der
     * Text als Ganzes nicht lesbar ist: kein JSON-Objekt oder eine andere Fassung als [VERSION].
     */
    public fun decode(text: String): Folders? {
        val root = try {
            json.parseToJsonElement(text)
        } catch (_: SerializationException) {
            return null
        }
        if (root !is JsonObject) return null
        val version = (root[VERSION_KEY] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
        if (version != VERSION) return null
        return Folders.of((root[FOLDERS] as? JsonArray).orEmpty().mapNotNull(::decodeFolder))
    }

    private fun decodeFolder(element: JsonElement): AppFolder? {
        val folder = element as? JsonObject ?: return null
        val id = folder[ID]?.let(::string) ?: return null
        val name = folder[NAME]?.let(::string) ?: return null
        val area = folder[AREA]?.let { string(it) ?: return null }
        val apps = (folder[APPS] as? JsonArray ?: return null).mapNotNull { item -> string(item)?.let(AppKey::parse) }
        return AppFolder(id, name, apps, area)
    }

    private fun string(element: JsonElement): String? = (element as? JsonPrimitive)?.takeIf { it.isString }?.content

    private const val VERSION_KEY = "version"
    private const val FOLDERS = "folders"
    private const val ID = "id"
    private const val NAME = "name"
    private const val AREA = "area"
    private const val APPS = "apps"
}
