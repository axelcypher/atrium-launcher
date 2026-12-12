package de.axelcypher.atrium.core

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * Speicherform der Plätze der Startseite ([HomeSlots]) als JSON (Schritt 17, docs/architecture.md, „Startseite“),
 * Fassung [VERSION]:
 *
 * ```json
 * {"version":1,"slots":{"shortcut_0":{"app":"paket/klasse#0"},"dock_2":{"package":"paket","shortcut":"kennung","user":0}}}
 * ```
 *
 * Je belegtem Platz ([nameOf]: Schnellzugriffe `shortcut_0` … `shortcut_2`, Dock `dock_0` … `dock_9`) sein Inhalt: eine
 * App als Textform ihres [AppKey] unter `app`, eine Verknüpfung mit Paket, Kennung und Profilnummer. Ein leerer Platz
 * fehlt. Gespeichert wird nur der Verweis, nie Name oder Symbol einer Verknüpfung (oft persönlich, etwa ein Kontakt).
 *
 * Lesen ist nachsichtig und wirft nie: Unbekannte Felder zählen nicht; ein kaputter Platz (unbekannter Name, kein Objekt,
 * kaputter Schlüssel, beide Arten oder keine) bleibt allein leer. Eine kaputte Datei oder eine andere Fassung ergibt
 * `null`, damit der Aufrufer sie nicht unbesehen mit einem leeren Zustand überschreibt.
 *
 * Bis Schritt 16 lagen die Plätze einzeln unter ihrem Namen, je die Textform eines [AppKey] ([decodeLegacy]).
 */
public object HomeSlotsJson {
    /** Fassung der Speicherform; eine andere liest diese Version nicht. */
    public const val VERSION: Int = 1

    private val json = Json { ignoreUnknownKeys = true }

    /** Name von [slot] in der Speicherform, z. B. `dock_3` (wie die Einträge der alten Form). */
    public fun nameOf(slot: HomeSlot): String = when (slot.group) {
        HomeSlot.Group.SHORTCUT -> "shortcut_${slot.index}"
        HomeSlot.Group.DOCK -> "dock_${slot.index}"
    }

    /** Platz mit dem Namen [name] ([nameOf]); `null` für einen unbekannten Namen. */
    public fun slotOf(name: String): HomeSlot? = HomeSlot.ALL.firstOrNull { nameOf(it) == name }

    /** Textform von [slots]; Plätze in der Reihenfolge von [HomeSlot.ALL], damit gleiche Zustände gleich aussehen. */
    public fun encode(slots: HomeSlots): String = buildJsonObject {
        put(VERSION_KEY, VERSION)
        put(
            SLOTS,
            buildJsonObject {
                for (slot in HomeSlot.ALL) {
                    val item = slots[slot] ?: continue
                    put(nameOf(slot), encodeItem(item))
                }
            },
        )
    }.toString()

    /**
     * Liest [text]; einzelne Plätze, die nicht passen, bleiben leer, statt den Rest mitzureißen. `null`, wenn der Text als
     * Ganzes nicht lesbar ist: kein JSON-Objekt oder eine andere Fassung als [VERSION].
     */
    public fun decode(text: String): HomeSlots? {
        val root = try {
            json.parseToJsonElement(text)
        } catch (_: SerializationException) {
            return null
        }
        if (root !is JsonObject) return null
        val version = (root[VERSION_KEY] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
        if (version != VERSION) return null
        val items = LinkedHashMap<HomeSlot, HomeItem>()
        for ((name, value) in (root[SLOTS] as? JsonObject).orEmpty()) {
            val slot = slotOf(name) ?: continue
            items[slot] = decodeItem(value) ?: continue
        }
        return HomeSlots.of(items)
    }

    /**
     * Liest die alte Form (bis Schritt 16): je Platz unter seinem Namen ([nameOf]) die Textform eines [AppKey]; [values]
     * enthält die gelesenen Werte (`null` oder fehlend: leer). Ein unlesbarer Wert kostet nur seinen Platz.
     */
    public fun decodeLegacy(values: Map<String, String?>): HomeSlots =
        HomeSlots.of(
            HomeSlot.ALL.mapNotNull { slot ->
                values[nameOf(slot)]?.let(AppKey::parse)?.let { slot to HomeItem.App(it) }
            }.toMap(),
        )

    private fun encodeItem(item: HomeItem): JsonObject = when (item) {
        is HomeItem.App -> buildJsonObject { put(APP, item.key.toString()) }
        is HomeItem.Shortcut -> buildJsonObject {
            put(PACKAGE, item.packageName)
            put(SHORTCUT, item.id)
            put(USER, item.userSerial)
        }
    }

    private fun decodeItem(element: JsonElement): HomeItem? {
        val item = element as? JsonObject ?: return null
        val app = item[APP]
        val shortcut = item[SHORTCUT]
        return when {
            app != null && shortcut == null -> string(app)?.let(AppKey::parse)?.let(HomeItem::App)
            shortcut != null && app == null -> {
                val id = string(shortcut) ?: return null
                val packageName = item[PACKAGE]?.let(::string) ?: return null
                val user = (item[USER] as? JsonPrimitive)?.takeUnless { it.isString }?.longOrNull ?: return null
                // Paket, Kennung und Profilnummer prüft der Konstruktor; was nicht passt, bleibt leer.
                runCatching { HomeItem.Shortcut(packageName, id, user) }.getOrNull()
            }
            else -> null
        }
    }

    private fun string(element: JsonElement): String? = (element as? JsonPrimitive)?.takeIf { it.isString }?.content

    private const val VERSION_KEY = "version"
    private const val SLOTS = "slots"
    private const val APP = "app"
    private const val PACKAGE = "package"
    private const val SHORTCUT = "shortcut"
    private const val USER = "user"
}

/**
 * Welche Verknüpfungen eines Pakets Atrium angeheftet hält (Schritt 17), ohne Android: `LauncherApps.pinShortcuts` ersetzt
 * alle angehefteten Kennungen des Pakets auf einmal; die übrigen müssen also mitgegeben werden.
 */
public object ShortcutPins {
    /** Kennungen nach dem Anheften von [id] zu [pinned]; `null`, wenn [id] schon dabei ist (nichts zu tun). */
    public fun pin(pinned: Collection<String>, id: String): List<String>? =
        if (id in pinned) null else pinned.distinct() + id

    /** Kennungen nach dem Abheften von [id] aus [pinned]; `null`, wenn [id] nicht dabei ist (nichts zu tun). */
    public fun unpin(pinned: Collection<String>, id: String): List<String>? =
        if (id !in pinned) null else pinned.distinct() - id
}
