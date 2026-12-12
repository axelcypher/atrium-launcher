package de.axelcypher.atrium.core

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.math.BigInteger
import java.nio.charset.CharacterCodingException
import java.time.Instant
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/**
 * Ein Abschnitt der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“): der Inhalt eines Stores unter dem Namen
 * [key], als JSON-Text in der Speicherform dieses Stores. Der Store gibt beides vor: [encode] macht aus seinem Zustand den
 * Text, [decode] liest ihn zurück, nachsichtig wie beim eigenen Lesen. So entstehen neue Felder nur an einer Stelle, und
 * die Sicherung selbst kennt kein Format eines Stores.
 *
 * @property key Name des Abschnitts in der Datei: Kleinbuchstaben, Ziffern und `_`, mit einem Buchstaben vorn, höchstens 64
 *   Zeichen; einmal vergeben, bleibt er (ältere Sicherungen tragen ihn).
 */
public class BackupSection<T : Any>(
    public val key: String,
    private val write: (T) -> String,
    private val read: (String) -> T?,
) {
    init {
        require(KEY.matches(key)) { "Ungültiger Name eines Abschnitts: '$key'" }
    }

    /** Textform von [value]; muss JSON sein (Objekt, Liste oder Wert). */
    public fun encode(value: T): String = write(value)

    /**
     * Zustand aus [text]; `null`, wenn der Abschnitt als Ganzes nicht lesbar ist (dann bleibt der jetzige Zustand). Wirft
     * nie: Auch eine Ausnahme des Stores kostet nur diesen Abschnitt.
     */
    public fun decode(text: String): T? = try {
        read(text)
    } catch (_: RuntimeException) {
        null
    }

    override fun toString(): String = "BackupSection($key)"

    private companion object {
        val KEY = Regex("[a-z][a-z0-9_]{0,63}")
    }
}

/** Ein Abschnitt mit seinem Zustand, zum Schreiben ([Backup.encode]) oder gelesen ([BackupRead.Restorable]). */
public class BackupPart<T : Any>(public val section: BackupSection<T>, public val value: T) {
    internal fun encode(): String = section.encode(value)

    override fun toString(): String = "BackupPart(${section.key})"
}

/**
 * Angaben zur Sicherung, nur zur Anzeige: Version der App ([appVersion], [appBuild]) und Zeitpunkt ([created], auf die
 * Sekunde). Beim Lesen fehlt, was nicht lesbar ist; das kostet nie die Sicherung.
 */
public data class BackupInfo(val appVersion: String?, val appBuild: Int?, val created: Instant?)

/** Warum sich eine Datei nicht einspielen lässt; dann wird nichts übernommen. */
public enum class BackupError {
    /** Größer als [Backup.MAX_BYTES]. */
    TOO_LARGE,

    /** Kein JSON-Objekt, nicht UTF-8, ohne Kennung `"format": "atrium-backup"` oder ohne gültige Formatversion. */
    NOT_A_BACKUP,

    /** Formatversion größer als [Backup.VERSION], auch jenseits von [Int]: aus einer neueren Version von Atrium. */
    NEWER_VERSION,

    /** Kein Abschnitt, den diese Version kennt und lesen kann. */
    NOTHING_TO_RESTORE,
}

/** Ergebnis von [Backup.decode]. */
public sealed interface BackupRead {
    /**
     * Die Datei lässt sich einspielen: [parts] sind die lesbaren Abschnitte (in der Reihenfolge der übergebenen Abschnitte),
     * [broken] die Namen der bekannten, aber nicht lesbaren, [missing] die der bekannten, die in der Datei fehlen (ältere
     * Version), [unknown] die der unbekannten (neuere Version), die übersprungen werden.
     */
    public class Restorable internal constructor(
        public val info: BackupInfo,
        public val parts: List<BackupPart<*>>,
        public val broken: List<String>,
        public val missing: List<String>,
        public val unknown: List<String>,
    ) : BackupRead {
        /** Gelesener Zustand des Abschnitts [section]; `null`, wenn er fehlt oder nicht lesbar ist. */
        public operator fun <T : Any> get(section: BackupSection<T>): T? {
            val part = parts.firstOrNull { it.section === section } ?: return null
            // Sicher: Ein Teil trägt den Zustand, den genau dieser Abschnitt gelesen hat.
            @Suppress("UNCHECKED_CAST")
            return part.value as T
        }
    }

    /** Die Datei lässt sich nicht einspielen, aus [error]; nichts wird übernommen. */
    public data class Failed(val error: BackupError) : BackupRead
}

/**
 * Format der Sicherung als Datei (Schritt 13, docs/architecture.md, „Sicherung“), Fassung [VERSION]:
 *
 * ```json
 * {"format":"atrium-backup","version":1,"appVersion":"0.2.0","appBuild":42,"created":"2026-12-12T13:05:00Z",
 *  "sections":{"areas":{…},"home":{…},…}}
 * ```
 *
 * Je Abschnitt der Inhalt eines Stores in dessen Speicherform ([BackupSection]). Unbekannte Abschnitte (aus neueren
 * Versionen) werden übersprungen, nicht lesbare kosten nur sich; fehlende lassen den jetzigen Zustand stehen. `format`
 * und `version` bleiben in jeder Fassung; eine neue Fassung bekommt eine neue Nummer, ältere Versionen lehnen sie dann mit
 * [BackupError.NEWER_VERSION] ab.
 */
public object Backup {
    /** Kennung im Feld `format`. */
    public const val FORMAT: String = "atrium-backup"

    /** Fassung des Formats; eine größere liest diese Version nicht. */
    public const val VERSION: Int = 1

    /** Größte Datei in Bytes (1 MiB): weit mehr als jede Einrichtung, begrenzt fremde Dateien. */
    public const val MAX_BYTES: Int = 1 shl 20

    private val json = Json { prettyPrint = true }

    /**
     * Ob Atrium die Zieldatei nach einem gescheiterten Sichern entfernen darf (Code-Review): nur, wenn sie vor dem
     * Schreiben leer war ([sizeBefore] 0, eben von der Dateiauswahl angelegt). Manche Anbieter geben bei einem schon
     * vorhandenen Namen die bestehende Datei zurück; eine ältere Sicherung darin bleibt. Größe unbekannt (`null`) zählt
     * wie eine fremde Datei.
     */
    public fun discardable(sizeBefore: Long?): Boolean = sizeBefore == 0L

    /**
     * Textform der Sicherung mit [info] und [parts] (je Abschnitt höchstens einer). `null`, wenn sie größer als [MAX_BYTES]
     * würde: Sie ließe sich dann nicht wieder einspielen. Wirft [IllegalArgumentException], wenn ein Abschnitt doppelt
     * vorkommt oder kein JSON liefert (Fehler im Store).
     */
    public fun encode(info: BackupInfo, parts: List<BackupPart<*>>): String? {
        requireDistinct(parts.map { it.section })
        val root = buildJsonObject {
            put(FORMAT_KEY, FORMAT)
            put(VERSION_KEY, VERSION)
            info.appVersion?.let { put(APP_VERSION, it) }
            info.appBuild?.let { put(APP_BUILD, it) }
            info.created?.let { put(CREATED, it.truncatedTo(ChronoUnit.SECONDS).toString()) }
            put(
                SECTIONS,
                buildJsonObject {
                    for (part in parts) put(part.section.key, parse(part.encode(), part.section.key))
                },
            )
        }
        val text = json.encodeToString(JsonElement.serializer(), root)
        return text.takeIf { it.encodeToByteArray().size <= MAX_BYTES }
    }

    /**
     * Liest die Datei [bytes] (UTF-8, ein Byte-Order-Mark vorn ist erlaubt) mit den Abschnitten [sections], die diese
     * Version kennt. Wirft nie, außer wenn [sections] einen Namen doppelt tragen (Fehler im Aufrufer).
     */
    public fun decode(bytes: ByteArray, sections: List<BackupSection<*>>): BackupRead {
        requireDistinct(sections)
        if (bytes.size > MAX_BYTES) return BackupRead.Failed(BackupError.TOO_LARGE)
        val text = try {
            bytes.decodeToString(throwOnInvalidSequence = true)
        } catch (_: CharacterCodingException) {
            return BackupRead.Failed(BackupError.NOT_A_BACKUP)
        }
        return read(text, sections)
    }

    /** Wie [decode] für Bytes, aus dem Text [text] (gemessen in UTF-8). */
    public fun decode(text: String, sections: List<BackupSection<*>>): BackupRead = decode(text.encodeToByteArray(), sections)

    private fun read(text: String, sections: List<BackupSection<*>>): BackupRead {
        val root = try {
            json.parseToJsonElement(text.removePrefix(BOM))
        } catch (_: SerializationException) {
            return BackupRead.Failed(BackupError.NOT_A_BACKUP)
        }
        if (root !is JsonObject || string(root[FORMAT_KEY]) != FORMAT) return BackupRead.Failed(BackupError.NOT_A_BACKUP)
        // Als ganze Zahl jeder Größe: Auch eine Fassung jenseits von Int ist neuer, nicht kaputt (Review 13 R4).
        val version = (root[VERSION_KEY] as? JsonPrimitive)?.takeUnless { it.isString }?.content?.toBigIntegerOrNull()
        when {
            version == null || version < BigInteger.ONE -> return BackupRead.Failed(BackupError.NOT_A_BACKUP)
            version > BigInteger.valueOf(VERSION.toLong()) -> return BackupRead.Failed(BackupError.NEWER_VERSION)
        }
        val content = root[SECTIONS] as? JsonObject ?: JsonObject(emptyMap())
        val parts = ArrayList<BackupPart<*>>()
        val broken = ArrayList<String>()
        val missing = ArrayList<String>()
        for (section in sections) {
            val element = content[section.key]
            when {
                element == null -> missing += section.key
                else -> readPart(section, element)?.let(parts::add) ?: broken.add(section.key)
            }
        }
        if (parts.isEmpty()) return BackupRead.Failed(BackupError.NOTHING_TO_RESTORE)
        val known = sections.mapTo(HashSet()) { it.key }
        val unknown = content.keys.filter { it !in known }
        return BackupRead.Restorable(readInfo(root), parts, broken, missing, unknown)
    }

    private fun <T : Any> readPart(section: BackupSection<T>, element: JsonElement): BackupPart<T>? =
        section.decode(element.toString())?.let { BackupPart(section, it) }

    private fun readInfo(root: JsonObject): BackupInfo {
        val build = (root[APP_BUILD] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
        val created = string(root[CREATED])?.let {
            try {
                Instant.parse(it)
            } catch (_: DateTimeParseException) {
                null
            }
        }
        return BackupInfo(string(root[APP_VERSION])?.takeIf { it.isNotBlank() }, build, created)
    }

    private fun parse(text: String, key: String): JsonElement = try {
        json.parseToJsonElement(text)
    } catch (e: SerializationException) {
        throw IllegalArgumentException("Abschnitt '$key' liefert kein JSON", e)
    }

    private fun requireDistinct(sections: List<BackupSection<*>>) {
        val keys = sections.map { it.key }
        require(keys.toSet().size == keys.size) { "Abschnitt doppelt: $keys" }
    }

    private fun string(element: JsonElement?): String? = (element as? JsonPrimitive)?.takeIf { it.isString }?.content

    private const val BOM = "\uFEFF"
    private const val FORMAT_KEY = "format"
    private const val VERSION_KEY = "version"
    private const val APP_VERSION = "appVersion"
    private const val APP_BUILD = "appBuild"
    private const val CREATED = "created"
    private const val SECTIONS = "sections"
}
