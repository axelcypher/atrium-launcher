package de.axelcypher.atrium.core.legacy

// Stand vor Schritt 14 (Commit 919ffde~1), unverändert bis auf Paket und Importe: nur für die Tests, ob eine ältere
// Version eine neue `areas.json` liest (AreasManageReviewTest). Nicht anpassen.

import de.axelcypher.atrium.core.AppEntry
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.AppSearch
import de.axelcypher.atrium.core.ProfileKind

import java.text.Normalizer
import java.util.UUID

/**
 * Ein Bereich des App-Menüs (docs/architecture.md, „Bereiche“).
 *
 * @property id stabile Kennung, unabhängig vom Namen: 1–64 Zeichen aus Buchstaben, Ziffern, `-` und `_`
 * @property name angezeigter Name, schon bereinigt ([Areas.cleanName])
 */
public data class Area(val id: String, val name: String)

/** Warum eine Änderung an [Areas] abgewiesen wurde. */
public enum class AreaError {
    /** Der Name ist leer (auch: nur Leerzeichen). */
    EMPTY_NAME,

    /** Der Name ist länger als [Areas.MAX_NAME_LENGTH] Zeichen. */
    NAME_TOO_LONG,

    /** Den Namen gibt es schon (ohne Rücksicht auf Groß- und Kleinschreibung), auch [Areas.WORK_NAME]. */
    DUPLICATE_NAME,

    /** Keinen Bereich mit dieser Kennung. */
    UNKNOWN_AREA,

    /** Der Standardbereich lässt sich nicht löschen. */
    DEFAULT_AREA,

    /** Die Zielposition liegt außerhalb der Liste. */
    INVALID_POSITION,
}

/**
 * Ergebnis einer Änderung an [Areas]. Bei einem [error] ist [areas] unverändert der vorige Zustand.
 *
 * @property created der neu angelegte Bereich, nur bei [Areas.create]
 */
public data class AreaEdit(val areas: Areas, val error: AreaError? = null, val created: Area? = null)

/**
 * Ein Abschnitt des App-Menüs: ein Bereich mit seinen Apps oder, bei [area] `null`, „Geschäftlich“ (das
 * Arbeitsprofil, wird nicht gespeichert).
 */
public data class AreaSection<T>(val area: Area?, val apps: List<T>) {
    /** Überschrift: Name des Bereichs oder [Areas.WORK_NAME]. */
    val title: String get() = area?.name ?: Areas.WORK_NAME

    /** „Geschäftlich“ (das Arbeitsprofil): zeigt in den Layouts „Arbeitsprofil“ statt der Zahl der Apps. */
    val isWork: Boolean get() = area == null

    /** Eindeutig unter allen Abschnitten, für Listen-Schlüssel; passt nie zur Textform eines [AppKey]. */
    val key: String get() = area?.let { "area:${it.id}" } ?: "work"
}

/**
 * Bereiche des App-Menüs, Zuordnung App → Bereich und versteckte Apps (docs/architecture.md, „Bereiche“).
 *
 * Unveränderlich: Jede Änderung liefert einen neuen Wert. Ungültige Eingaben (leerer, zu langer oder doppelter
 * Name, unbekannte Kennung, Löschen des Standardbereichs) werden mit einem [AreaError] abgewiesen, der Zustand
 * bleibt dann gleich.
 *
 * Es gilt immer: [list] enthält den Standardbereich ([DEFAULT_ID]) genau einmal, Kennungen und Namen sind
 * eindeutig; [assignments] zeigen nur auf Bereiche aus [list], nie auf den Standardbereich (eine App ohne
 * Zuordnung steht dort). Zuordnungen und versteckte Apps dürfen Apps nennen, die es gerade nicht gibt: Sie bleiben
 * erhalten (die App kann zurückkommen) und stören nicht.
 */
public class Areas private constructor(
    /** Alle Bereiche in ihrer Reihenfolge, mit dem Standardbereich; ohne „Geschäftlich“. */
    public val list: List<Area>,
    /** Zuordnung App → Kennung des Bereichs. */
    public val assignments: Map<AppKey, String>,
    /** Versteckte Apps. */
    public val hidden: Set<AppKey>,
) {
    /** Der Standardbereich „Apps“ (vielleicht umbenannt). */
    public val default: Area = list.first { it.id == DEFAULT_ID }

    /** Bereich mit der Kennung [id], sonst `null`. */
    public fun find(id: String): Area? = list.firstOrNull { it.id == id }

    /** Bereich, in dem [app] steht; ohne Zuordnung der Standardbereich. */
    public fun areaOf(app: AppKey): Area = assignments[app]?.let(::find) ?: default

    public fun isHidden(app: AppKey): Boolean = app in hidden

    /** Name des Bereichs, in dem [app] im Menü steht: für Apps aus dem Arbeitsprofil [WORK_NAME], sonst [areaOf]. */
    public fun titleOf(app: AppEntry): String = if (app.profile == ProfileKind.WORK) WORK_NAME else areaOf(app.key).name

    /** Legt einen Bereich mit dem Namen [name] am Ende an; die Kennung ist neu und zufällig. */
    public fun create(name: String): AreaEdit {
        val clean = cleanName(name)
        nameError(clean, list, exceptId = null)?.let { return reject(it) }
        var id: String
        do {
            id = UUID.randomUUID().toString()
        } while (find(id) != null)
        val area = Area(id, clean)
        return AreaEdit(Areas(list + area, assignments, hidden), created = area)
    }

    /** Benennt den Bereich [id] um (auch den Standardbereich); die Kennung bleibt. */
    public fun rename(id: String, name: String): AreaEdit {
        if (find(id) == null) return reject(AreaError.UNKNOWN_AREA)
        val clean = cleanName(name)
        nameError(clean, list, exceptId = id)?.let { return reject(it) }
        return accept(Areas(list.map { if (it.id == id) it.copy(name = clean) else it }, assignments, hidden))
    }

    /** Löscht den Bereich [id]; seine Apps stehen danach im Standardbereich. */
    public fun delete(id: String): AreaEdit {
        if (id == DEFAULT_ID) return reject(AreaError.DEFAULT_AREA)
        if (find(id) == null) return reject(AreaError.UNKNOWN_AREA)
        return accept(Areas(list.filterNot { it.id == id }, assignments.filterValues { it != id }, hidden))
    }

    /** Verschiebt den Bereich [id] an die Stelle [toIndex] (0 = ganz vorn) in [list]. */
    public fun move(id: String, toIndex: Int): AreaEdit {
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) return reject(AreaError.UNKNOWN_AREA)
        if (toIndex !in list.indices) return reject(AreaError.INVALID_POSITION)
        val moved = list.toMutableList().apply { add(toIndex, removeAt(from)) }
        return accept(Areas(moved, assignments, hidden))
    }

    /**
     * Ordnet [app] dem Bereich [areaId] zu; jede App steht in genau einem Bereich. Apps aus dem Arbeitsprofil stehen
     * immer in „Geschäftlich“, eine Zuordnung bleibt für sie wirkungslos.
     */
    public fun assign(app: AppKey, areaId: String): AreaEdit {
        if (find(areaId) == null) return reject(AreaError.UNKNOWN_AREA)
        val next = if (areaId == DEFAULT_ID) assignments - app else assignments + (app to areaId)
        return accept(Areas(list, next, hidden))
    }

    /** Versteckt [app]; die Zuordnung zum Bereich bleibt für das Wiederzeigen erhalten. */
    public fun hide(app: AppKey): Areas = Areas(list, assignments, hidden + app)

    /** Zeigt [app] wieder. */
    public fun show(app: AppKey): Areas = Areas(list, assignments, hidden - app)

    /**
     * Abschnitte für das App-Menü: die Bereiche in ihrer Reihenfolge, darin die Apps in der Reihenfolge von [apps]
     * (also schon alphabetisch sortiert übergeben, [AppSearch.sorted]); „Geschäftlich“ (alle Apps mit
     * [ProfileKind.WORK]) zuletzt. Versteckte Apps und leere Bereiche fehlen.
     */
    public fun <T> group(apps: List<T>, entry: (T) -> AppEntry): List<AreaSection<T>> {
        val byArea = HashMap<String, MutableList<T>>()
        val work = ArrayList<T>()
        for (app in apps) {
            val e = entry(app)
            when {
                e.key in hidden -> Unit
                e.profile == ProfileKind.WORK -> work += app
                else -> byArea.getOrPut(assignments[e.key] ?: DEFAULT_ID, ::ArrayList) += app
            }
        }
        val sections = list.mapNotNullTo(ArrayList()) { area -> byArea[area.id]?.let { AreaSection(area, it) } }
        if (work.isNotEmpty()) sections += AreaSection(null, work)
        return sections
    }

    /** [apps] ohne die versteckten, Reihenfolge bleibt. */
    public fun <T> visible(apps: List<T>, entry: (T) -> AppEntry): List<T> = apps.filterNot { entry(it).key in hidden }

    /** Nur die versteckten unter [apps], Reihenfolge bleibt. */
    public fun <T> hiddenOf(apps: List<T>, entry: (T) -> AppEntry): List<T> = apps.filter { entry(it).key in hidden }

    private fun accept(next: Areas) = AreaEdit(next)

    private fun reject(error: AreaError) = AreaEdit(this, error)

    override fun equals(other: Any?): Boolean =
        other is Areas && list == other.list && assignments == other.assignments && hidden == other.hidden

    override fun hashCode(): Int = (list.hashCode() * 31 + assignments.hashCode()) * 31 + hidden.hashCode()

    override fun toString(): String = "Areas(list=$list, assignments=${assignments.size}, hidden=${hidden.size})"

    public companion object {
        /** Kennung des Standardbereichs „Apps“: jede App ohne Zuordnung steht dort, er lässt sich nicht löschen. */
        public const val DEFAULT_ID: String = "apps"

        /** Name des Standardbereichs, solange er nicht umbenannt ist. */
        public const val DEFAULT_NAME: String = "Apps"

        /** Überschrift des Arbeitsprofils; als Name eines Bereichs vergeben. */
        public const val WORK_NAME: String = "Geschäftlich"

        /** Höchstlänge eines Namens in Zeichen (Unicode-Codepunkten). */
        public const val MAX_NAME_LENGTH: Int = 40

        private val ID = Regex("[A-Za-z0-9_-]{1,64}")
        private val SPACES = Regex("[\\p{Z}\\p{Cc}]+")
        // Unsichtbare Zeichen ohne Aufgabe in der Schrift: weiches Trennzeichen, Null-Breite-Leerzeichen, Wortverbinder,
        // Richtungssteuerung, BOM. ZWJ, ZWNJ und die Tag-Zeichen von Flaggen bleiben, sie gehören zur Schreibung.
        private val INVISIBLE = Regex("[\\u00AD\\u061C\\u200B\\u200E\\u200F\\u202A-\\u202E\\u2060-\\u2064\\u2066-\\u2069\\uFEFF]+")

        /** Nur der Standardbereich, nichts zugeordnet, nichts versteckt. */
        public val EMPTY: Areas = Areas(listOf(Area(DEFAULT_ID, DEFAULT_NAME)), emptyMap(), emptySet())

        /**
         * Bereinigter Name: Unicode NFC, unsichtbare Zeichen ohne Aufgabe in der Schrift (z. B. Null-Breite-Leerzeichen,
         * Richtungssteuerung) entfernt, Leerraum und Steuerzeichen als ein Leerzeichen, ohne Rand.
         */
        public fun cleanName(name: String): String =
            Normalizer.normalize(name, Normalizer.Form.NFC).replace(INVISIBLE, "").replace(SPACES, " ").trim()

        /**
         * Zustand aus gelesenen Daten (Datei, später die Sicherung aus Schritt 08); was nicht passt, fällt einzeln weg:
         * Bereiche mit ungültiger Kennung oder ungültigem Namen, spätere Doppel (Kennung oder Name), Zuordnungen zum
         * Standardbereich oder zu unbekannten Bereichen. Der Standardbereich steht dort, wo er in [areas] zuerst
         * vorkommt, sonst vorn; ist sein Name ungültig, heißt er [DEFAULT_NAME].
         */
        public fun of(areas: List<Area>, assignments: Map<AppKey, String>, hidden: Set<AppKey>): Areas {
            val givenName = areas.firstOrNull { it.id == DEFAULT_ID }?.name?.let(::cleanName)
            val default = Area(DEFAULT_ID, givenName?.takeIf { nameError(it, emptyList(), null) == null } ?: DEFAULT_NAME)
            // Der Standardbereich belegt seinen Namen von Anfang an, auch wenn er weiter hinten steht.
            val taken = mutableListOf(default)
            val result = ArrayList<Area>()
            for (area in areas) {
                if (area.id == DEFAULT_ID) {
                    if (default !in result) result += default
                    continue
                }
                val name = cleanName(area.name)
                if (!ID.matches(area.id) || taken.any { it.id == area.id } || nameError(name, taken, null) != null) continue
                val kept = Area(area.id, name)
                result += kept
                taken += kept
            }
            if (default !in result) result.add(0, default)
            val ids = result.mapTo(HashSet()) { it.id }
            return Areas(result, assignments.filterValues { it != DEFAULT_ID && it in ids }, hidden.toSet())
        }

        // Sichtbar ist alles außer Formatzeichen (ZWJ, Tag-Zeichen), Zeichen, die sich nur an andere hängen
        // (Variantenselektoren, Akzente), Steuerzeichen und Leerraum.
        private fun isVisible(codePoint: Int): Boolean = when (Character.getType(codePoint).toByte()) {
            Character.FORMAT, Character.NON_SPACING_MARK, Character.ENCLOSING_MARK, Character.CONTROL,
            Character.SPACE_SEPARATOR, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR, Character.UNASSIGNED,
            -> false
            else -> true
        }

        private fun nameError(clean: String, existing: List<Area>, exceptId: String?): AreaError? = when {
            clean.codePoints().noneMatch(::isVisible) -> AreaError.EMPTY_NAME
            clean.codePointCount(0, clean.length) > MAX_NAME_LENGTH -> AreaError.NAME_TOO_LONG
            clean.equals(WORK_NAME, ignoreCase = true) -> AreaError.DUPLICATE_NAME
            existing.any { it.id != exceptId && it.name.equals(clean, ignoreCase = true) } -> AreaError.DUPLICATE_NAME
            else -> null
        }
    }
}
