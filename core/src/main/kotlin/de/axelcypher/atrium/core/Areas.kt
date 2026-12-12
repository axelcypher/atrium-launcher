package de.axelcypher.atrium.core

import java.text.Normalizer
import java.util.UUID

/**
 * Ein Bereich des App-Menüs (docs/architecture.md, „Bereiche“).
 *
 * @property id stabile Kennung, unabhängig vom Namen: 1–64 Zeichen aus Buchstaben, Ziffern, `-` und `_`
 * @property name angezeigter Name, schon bereinigt ([Areas.cleanName])
 * @property icon eigenes Symbol statt des Kürzels; `null`: das Kürzel des Namens
 */
public data class Area(val id: String, val name: String, val icon: AreaIcon? = null)

/**
 * Symbol eines Bereichs (Schritt 14, docs/architecture.md, „Bereiche“): nur ein Verweis, nie eine Bitmap. Fehlt das Ziel
 * (Pack deinstalliert, Zeichnung oder App weg), zeigt die Oberfläche wieder das Kürzel. Ungültige Werte lassen sich nicht
 * bauen (der Konstruktor wirft); [AreasJson] lässt sie beim Lesen einzeln weg.
 */
public sealed interface AreaIcon {
    /**
     * Zeichnung [drawable] aus dem Icon-Pack [pack] (Paketname). Nur Buchstaben, Ziffern und `_` im Namen, damit er beim
     * Nachschlagen nie auf einen anderen Typ oder ein anderes Paket zeigt (wie bei [IconPackFilter]).
     */
    public data class Pack(val pack: String, val drawable: String) : AreaIcon {
        init {
            require(pack.length <= MAX_REFERENCE && PACKAGE_NAME.matches(pack)) { "Ungültiges Paket: '$pack'" }
            require(drawable.length <= MAX_REFERENCE && DRAWABLE_NAME.matches(drawable)) { "Ungültige Zeichnung: '$drawable'" }
        }

        public companion object {
            /** Verweis aus ungeprüften Werten (Datei, Liste des Packs); `null`, wenn Paket oder Name nicht passen. */
            public fun of(pack: String, drawable: String): Pack? = try {
                Pack(pack, drawable)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }

    /** Symbol der App [app], so wie Atrium es im App-Menü zeichnet (Whicons, sonst weiß). */
    public data class App(val app: AppKey) : AreaIcon

    /**
     * Strich-Symbol [name] aus Lucide (Schritt 22, [LucideCatalog]), z. B. „train-front“: Kleinbuchstaben und Ziffern,
     * Wörter durch `-` getrennt. Ob es den Namen gibt, zeigt erst das Zeichnen; ein unbekannter (andere Fassung von Lucide)
     * gilt dort als kein Symbol, der Verweis bleibt.
     */
    public data class Lucide(val name: String) : AreaIcon {
        init {
            require(name.length <= MAX_REFERENCE && LUCIDE_NAME.matches(name)) { "Ungültiges Lucide-Symbol: '$name'" }
        }

        public companion object {
            /** Verweis aus ungeprüften Werten (Datei); `null`, wenn der Name nicht passt. */
            public fun of(name: String): Lucide? =
                name.takeIf { it.length <= MAX_REFERENCE && LUCIDE_NAME.matches(it) }?.let(::Lucide)
        }
    }
}

/** Höchstlänge von Paket- und Zeichnungsnamen eines [AreaIcon.Pack] und von Namen eines [AreaIcon.Lucide]. */
private const val MAX_REFERENCE = 255
private val PACKAGE_NAME = Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)*")
private val DRAWABLE_NAME = Regex("[A-Za-z0-9_]+")
private val LUCIDE_NAME = Regex("[a-z0-9]+(-[a-z0-9]+)*")

/** Warum eine Änderung an [Areas] abgewiesen wurde. */
public enum class AreaError {
    /** Der Name ist leer (auch: nur Leerzeichen). */
    EMPTY_NAME,

    /** Der Name ist länger als [Areas.MAX_NAME_LENGTH] Zeichen. */
    NAME_TOO_LONG,

    /** Den Namen gibt es schon (ohne Rücksicht auf Groß- und Kleinschreibung), auch als Name von „Geschäftlich“. */
    DUPLICATE_NAME,

    /**
     * Ein eigener Bereich soll [Areas.WORK_NAME] heißen, obwohl „Geschäftlich“ umbenannt ist: Der Name bleibt dem
     * Arbeitsprofil vorbehalten, weil Versionen vor Schritt 14 einen solchen Bereich samt Zuordnungen verwürfen.
     */
    RESERVED_NAME,

    /** Keinen Bereich mit dieser Kennung. */
    UNKNOWN_AREA,

    /** Der Standardbereich lässt sich nicht löschen. */
    DEFAULT_AREA,

    /** Die Zielposition liegt außerhalb der Liste. */
    INVALID_POSITION,

    /** „Geschäftlich“ lässt sich nicht löschen, und Apps lassen sich ihm nicht zuordnen (es ist das Arbeitsprofil). */
    WORK_AREA,
}

/**
 * Ergebnis einer Änderung an [Areas]. Bei einem [error] ist [areas] unverändert der vorige Zustand.
 *
 * @property created der neu angelegte Bereich, nur bei [Areas.create]
 */
public data class AreaEdit(val areas: Areas, val error: AreaError? = null, val created: Area? = null)

/**
 * Ein Abschnitt des App-Menüs: ein Bereich mit seinen Apps; bei [Areas.WORK_ID] „Geschäftlich“ mit allen Apps des
 * Arbeitsprofils. [items] ist, was der Abschnitt zeigt: seit Schritt 18 Apps einzeln und Ordner ([Folders.arrange]), ohne
 * Ordner jede App einzeln; [apps] bleiben alle sichtbaren Apps des Bereichs, auch die in Ordnern.
 */
public data class AreaSection<T>(
    val area: Area,
    val apps: List<T>,
    val items: List<MenuItem<T>> = apps.map { MenuItem.App(it) },
) {
    /** Überschrift: Name des Bereichs (auch „Geschäftlich“ lässt sich umbenennen). */
    val title: String get() = area.name

    /** „Geschäftlich“ (das Arbeitsprofil): zeigt in den Layouts „Arbeitsprofil“ statt der Zahl der Apps. */
    val isWork: Boolean get() = area.id == Areas.WORK_ID

    /** Eindeutig unter allen Abschnitten, für Listen-Schlüssel; passt nie zur Textform eines [AppKey]. */
    val key: String get() = if (isWork) "work" else "area:${area.id}"
}

/**
 * Bereiche des App-Menüs, Zuordnung App → Bereich und versteckte Apps (docs/architecture.md, „Bereiche“).
 *
 * Unveränderlich: Jede Änderung liefert einen neuen Wert. Ungültige Eingaben (leerer, zu langer oder doppelter
 * Name, unbekannte Kennung, Löschen des Standardbereichs oder von „Geschäftlich“) werden mit einem [AreaError]
 * abgewiesen, der Zustand bleibt dann gleich.
 *
 * Es gilt immer: [list] enthält den Standardbereich ([DEFAULT_ID]) und „Geschäftlich“ ([WORK_ID]) je genau einmal,
 * Kennungen und Namen sind eindeutig; [assignments] zeigen nur auf Bereiche aus [list], nie auf den Standardbereich
 * (eine App ohne Zuordnung steht dort) und nie auf „Geschäftlich“ (dort stehen genau die Apps des Arbeitsprofils).
 * Zuordnungen und versteckte Apps dürfen Apps nennen, die es gerade nicht gibt: Sie bleiben erhalten (die App kann
 * zurückkommen) und stören nicht.
 */
public class Areas private constructor(
    /** Alle Bereiche in ihrer Reihenfolge, mit dem Standardbereich und „Geschäftlich“ (Schritt 14, vorher fest zuletzt). */
    public val list: List<Area>,
    /** Zuordnung App → Kennung des Bereichs. */
    public val assignments: Map<AppKey, String>,
    /** Versteckte Apps. */
    public val hidden: Set<AppKey>,
) {
    /** Der Standardbereich „Apps“ (vielleicht umbenannt). */
    public val default: Area = list.first { it.id == DEFAULT_ID }

    /** „Geschäftlich“, der Bereich des Arbeitsprofils (vielleicht umbenannt); im Menü nur, wenn es Arbeits-Apps gibt. */
    public val work: Area = list.first { it.id == WORK_ID }

    /** Bereiche, denen sich Apps zuordnen lassen („Bereich …“): alle außer „Geschäftlich“, in ihrer Reihenfolge. */
    public val assignable: List<Area> get() = list.filter { it.id != WORK_ID }

    /** Ob sich der Bereich [id] löschen lässt: nicht der Standardbereich, nicht „Geschäftlich“, nicht unbekannt. */
    public fun canDelete(id: String): Boolean = id != DEFAULT_ID && id != WORK_ID && find(id) != null

    /** Bereich mit der Kennung [id], sonst `null`. */
    public fun find(id: String): Area? = list.firstOrNull { it.id == id }

    /** Bereich, in dem [app] steht; ohne Zuordnung der Standardbereich. */
    public fun areaOf(app: AppKey): Area = assignments[app]?.let(::find) ?: default

    public fun isHidden(app: AppKey): Boolean = app in hidden

    /** Name des Bereichs, in dem [app] im Menü steht: für Apps aus dem Arbeitsprofil der von [work], sonst [areaOf]. */
    public fun titleOf(app: AppEntry): String = if (app.profile == ProfileKind.WORK) work.name else areaOf(app.key).name

    /**
     * Legt einen Bereich mit dem Namen [name] am Ende an, aber vor „Geschäftlich“, solange das zuletzt steht (so bleibt es
     * ohne Eingriff zuletzt); die Kennung ist neu und zufällig.
     */
    public fun create(name: String): AreaEdit {
        val clean = cleanName(name)
        nameError(clean, list, exceptId = null, own = true)?.let { return reject(it) }
        var id: String
        do {
            id = UUID.randomUUID().toString()
        } while (find(id) != null)
        val area = Area(id, clean)
        val next = if (list.last().id == WORK_ID) list.dropLast(1) + area + list.last() else list + area
        return AreaEdit(Areas(next, assignments, hidden), created = area)
    }

    /** Benennt den Bereich [id] um (auch den Standardbereich und „Geschäftlich“); Kennung und Symbol bleiben. */
    public fun rename(id: String, name: String): AreaEdit {
        if (find(id) == null) return reject(AreaError.UNKNOWN_AREA)
        val clean = cleanName(name)
        nameError(clean, list, exceptId = id, own = id != DEFAULT_ID && id != WORK_ID)?.let { return reject(it) }
        return accept(Areas(list.map { if (it.id == id) it.copy(name = clean) else it }, assignments, hidden))
    }

    /** Löscht den Bereich [id]; seine Apps stehen danach im Standardbereich. */
    public fun delete(id: String): AreaEdit {
        if (id == DEFAULT_ID) return reject(AreaError.DEFAULT_AREA)
        if (id == WORK_ID) return reject(AreaError.WORK_AREA)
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
     * Verschiebt den Bereich [id] um [steps] Plätze unter den gezeigten Bereichen [shown] (Kennungen in ihrer Reihenfolge:
     * die Abschnitte des Menüs oder die Zeilen der Einstellungen; negativ nach vorn). Er landet direkt vor bzw. hinter dem
     * Bereich, der dort an der Zielstelle steht; Bereiche, die gerade nicht gezeigt werden (leer, ohne Arbeitsprofil),
     * behalten ihre Lage zu den übrigen. So bewirkt jeder Schritt eine sichtbare Änderung.
     */
    public fun moveAmong(id: String, shown: List<String>, steps: Int): AreaEdit {
        val from = shown.indexOf(id)
        if (from < 0 || find(id) == null) return reject(AreaError.UNKNOWN_AREA)
        val target = shown.getOrNull(from + steps)?.takeIf { steps != 0 } ?: return reject(AreaError.INVALID_POSITION)
        val to = list.indexOfFirst { it.id == target }
        if (to < 0) return reject(AreaError.UNKNOWN_AREA)
        // [move] nimmt [id] heraus und setzt es an die Stelle des Ziels: Lag das Ziel dahinter, steht [id] danach hinter
        // ihm, sonst davor.
        return move(id, to)
    }

    /** Setzt das Symbol des Bereichs [id] auf [icon] oder nimmt es mit `null` weg (auch beim Standardbereich und „Geschäftlich“). */
    public fun setIcon(id: String, icon: AreaIcon?): AreaEdit {
        if (find(id) == null) return reject(AreaError.UNKNOWN_AREA)
        return accept(Areas(list.map { if (it.id == id) it.copy(icon = icon) else it }, assignments, hidden))
    }

    /**
     * Ordnet [app] dem Bereich [areaId] zu; jede App steht in genau einem Bereich. Apps aus dem Arbeitsprofil stehen
     * immer in „Geschäftlich“, eine Zuordnung bleibt für sie wirkungslos.
     */
    public fun assign(app: AppKey, areaId: String): AreaEdit {
        if (areaId == WORK_ID) return reject(AreaError.WORK_AREA)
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
     * (also schon alphabetisch sortiert übergeben, [AppSearch.sorted]); „Geschäftlich“ mit allen Apps mit
     * [ProfileKind.WORK] an seiner Stelle (ohne Eingriff zuletzt). Versteckte Apps und leere Bereiche fehlen.
     */
    public fun <T> group(apps: List<T>, entry: (T) -> AppEntry): List<AreaSection<T>> {
        val byArea = HashMap<String, MutableList<T>>()
        for (app in apps) {
            val e = entry(app)
            val areaId = when {
                e.key in hidden -> continue
                e.profile == ProfileKind.WORK -> WORK_ID
                else -> assignments[e.key] ?: DEFAULT_ID
            }
            byArea.getOrPut(areaId, ::ArrayList) += app
        }
        return list.mapNotNull { area -> byArea[area.id]?.let { AreaSection(area, it) } }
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

        /**
         * Kennung von „Geschäftlich“, dem Bereich des Arbeitsprofils: Er lässt sich umbenennen, verschieben und mit einem
         * Symbol versehen, aber nicht löschen, und Apps lassen sich ihm nicht zuordnen.
         */
        public const val WORK_ID: String = "work"

        /** Name von „Geschäftlich“, solange er nicht umbenannt ist. */
        public const val WORK_NAME: String = "Geschäftlich"

        /** Höchstlänge eines Namens in Zeichen (Unicode-Codepunkten). */
        public const val MAX_NAME_LENGTH: Int = 40

        private val ID = Regex("[A-Za-z0-9_-]{1,64}")
        private val SPACES = Regex("[\\p{Z}\\p{Cc}]+")
        // Unsichtbare Zeichen ohne Aufgabe in der Schrift: weiches Trennzeichen, Null-Breite-Leerzeichen, Wortverbinder,
        // Richtungssteuerung, BOM. ZWJ, ZWNJ und die Tag-Zeichen von Flaggen bleiben, sie gehören zur Schreibung.
        private val INVISIBLE = Regex("[\\u00AD\\u061C\\u200B\\u200E\\u200F\\u202A-\\u202E\\u2060-\\u2064\\u2066-\\u2069\\uFEFF]+")

        /** Nur der Standardbereich und „Geschäftlich“ (zuletzt), nichts zugeordnet, nichts versteckt. */
        public val EMPTY: Areas =
            Areas(listOf(Area(DEFAULT_ID, DEFAULT_NAME), Area(WORK_ID, WORK_NAME)), emptyMap(), emptySet())

        /**
         * Bereinigter Name: Unicode NFC, unsichtbare Zeichen ohne Aufgabe in der Schrift (z. B. Null-Breite-Leerzeichen,
         * Richtungssteuerung) entfernt, Leerraum und Steuerzeichen als ein Leerzeichen, ohne Rand.
         */
        public fun cleanName(name: String): String =
            Normalizer.normalize(name, Normalizer.Form.NFC).replace(INVISIBLE, "").replace(SPACES, " ").trim()

        /**
         * Zustand aus gelesenen Daten (Datei, später die Sicherung aus Schritt 13); was nicht passt, fällt einzeln weg:
         * Bereiche mit ungültiger Kennung oder ungültigem Namen (auch eigene namens [WORK_NAME], [AreaError.RESERVED_NAME]),
         * spätere Doppel (Kennung oder Name), Zuordnungen zum Standardbereich, zu „Geschäftlich“ oder zu unbekannten
         * Bereichen. Symbole bleiben, wie sie sind.
         *
         * Der Standardbereich steht dort, wo er in [areas] zuerst vorkommt, sonst vorn; „Geschäftlich“ ebenso, sonst
         * zuletzt (Dateien vor Schritt 14 kennen es nicht). Beide belegen ihre Namen zuerst: „Geschäftlich“ heißt wie
         * gelesen, sonst [WORK_NAME]; der Standardbereich wie gelesen, sonst [DEFAULT_NAME], und weicht bei gleichem Namen
         * aus (eine alte Datei mit dem Standardbereich „Geschäftlich“ liest sich also wie bisher als „Apps“).
         */
        public fun of(areas: List<Area>, assignments: Map<AppKey, String>, hidden: Set<AppKey>): Areas {
            fun given(id: String) = areas.firstOrNull { it.id == id }?.name?.let(::cleanName)
            fun valid(name: String?) = name != null && nameError(name, emptyList(), null, own = false) == null
            val workName = given(WORK_ID).takeIf(::valid) ?: WORK_NAME
            // Höchstens einer der beiden Ersatznamen kann wie „Geschäftlich“ heißen; es bleibt also immer einer.
            val defaultName = listOfNotNull(given(DEFAULT_ID), DEFAULT_NAME, WORK_NAME)
                .first { valid(it) && !it.equals(workName, ignoreCase = true) }
            val fixed = listOf(
                Area(DEFAULT_ID, defaultName, areas.firstOrNull { it.id == DEFAULT_ID }?.icon),
                Area(WORK_ID, workName, areas.firstOrNull { it.id == WORK_ID }?.icon),
            )
            // Beide festen Bereiche belegen ihre Namen von Anfang an, auch wenn sie weiter hinten stehen.
            val taken = fixed.toMutableList()
            val result = ArrayList<Area>()
            for (area in areas) {
                val known = fixed.firstOrNull { it.id == area.id }
                if (known != null) {
                    if (known !in result) result += known
                    continue
                }
                val name = cleanName(area.name)
                if (!ID.matches(area.id) || taken.any { it.id == area.id } || nameError(name, taken, null, own = true) != null) {
                    continue
                }
                val kept = Area(area.id, name, area.icon)
                result += kept
                taken += kept
            }
            if (fixed[0] !in result) result.add(0, fixed[0])
            if (fixed[1] !in result) result += fixed[1]
            val ids = result.mapTo(HashSet()) { it.id }
            val kept = assignments.filterValues { it != DEFAULT_ID && it != WORK_ID && it in ids }
            return Areas(result, kept, hidden.toSet())
        }

        // Sichtbar ist alles außer Formatzeichen (ZWJ, Tag-Zeichen), Zeichen, die sich nur an andere hängen
        // (Variantenselektoren, Akzente), Steuerzeichen und Leerraum. Auch für eigene Namen von Apps ([AppOverrides]).
        internal fun isVisible(codePoint: Int): Boolean = when (Character.getType(codePoint).toByte()) {
            Character.FORMAT, Character.NON_SPACING_MARK, Character.ENCLOSING_MARK, Character.CONTROL,
            Character.SPACE_SEPARATOR, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR, Character.UNASSIGNED,
            -> false
            else -> true
        }

        /**
         * Grund, warum [clean] kein Name sein kann; [own] für eigene Bereiche (nicht „Apps“, nicht „Geschäftlich“): Sie
         * dürfen nie [WORK_NAME] heißen, auch wenn „Geschäftlich“ umbenannt ist ([AreaError.RESERVED_NAME]).
         */
        private fun nameError(clean: String, existing: List<Area>, exceptId: String?, own: Boolean): AreaError? = when {
            clean.codePoints().noneMatch(::isVisible) -> AreaError.EMPTY_NAME
            clean.codePointCount(0, clean.length) > MAX_NAME_LENGTH -> AreaError.NAME_TOO_LONG
            existing.any { it.id != exceptId && it.name.equals(clean, ignoreCase = true) } -> AreaError.DUPLICATE_NAME
            own && clean.equals(WORK_NAME, ignoreCase = true) -> AreaError.RESERVED_NAME
            else -> null
        }
    }
}
