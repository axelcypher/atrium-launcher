package de.axelcypher.atrium.core

import java.util.UUID

/**
 * Ein Ordner (Schritt 18, docs/architecture.md, „Ordner“): Apps in fester Reihenfolge unter einem Namen, im App-Menü in
 * einem Bereich ([area]) oder auf einem Platz der Startseite ([HomeItem.Folder], [area] `null`).
 *
 * @property id stabile Kennung wie bei Bereichen: 1–64 Zeichen aus Buchstaben, Ziffern, `-` und `_`
 * @property name bereinigter Name ([Areas.cleanName]), 1–40 Zeichen; anders als bei Bereichen nicht eindeutig (wie in Nova)
 * @property apps Apps in ihrer Reihenfolge, jede einmal, nie leer
 * @property area Kennung des Bereichs im App-Menü; `null` auf der Startseite
 */
public data class AppFolder(val id: String, val name: String, val apps: List<AppKey>, val area: String? = null) {
    /** Liegt im App-Menü (in einem Bereich), sonst auf der Startseite. */
    public val inMenu: Boolean get() = area != null
}

/** Warum eine Änderung an [Folders] abgewiesen wurde. */
public enum class FolderError {
    /** Der Name ist leer (auch: nur Leerzeichen). */
    EMPTY_NAME,

    /** Der Name ist länger als [Folders.MAX_NAME_LENGTH] Zeichen. */
    NAME_TOO_LONG,

    /** Keinen Ordner mit dieser Kennung (inzwischen aufgelöst oder leer geworden). */
    UNKNOWN_FOLDER,

    /** Ein Ordner braucht mindestens eine App. */
    NO_APPS,
}

/**
 * Ergebnis einer Änderung an [Folders]. Bei einem [error] ist [folders] unverändert der vorige Zustand.
 *
 * @property created der neu angelegte Ordner, nur bei [Folders.create]
 */
public data class FolderEdit(val folders: Folders, val error: FolderError? = null, val created: AppFolder? = null)

/**
 * Was das App-Menü in einem Abschnitt zeigt (Schritt 18): eine App oder einen Ordner mit den Apps, die er dort zeigt.
 */
public sealed interface MenuItem<out T> {
    /** Eine App, die in keinem Ordner steht. */
    public data class App<out T>(val app: T) : MenuItem<T>

    /**
     * Der Ordner [folder] mit [apps]: seine Apps in seiner Reihenfolge, nur die sichtbaren im Bereich des Ordners (nie leer).
     */
    public data class Folder<out T>(val folder: AppFolder, val apps: List<T>) : MenuItem<T> {
        /** Eindeutig unter allen Einträgen, für Listen-Schlüssel; passt nie zur Textform eines [AppKey] (ohne `/`). */
        val key: String get() = "folder:${folder.id}"
    }
}

/**
 * Alle Ordner (Schritt 18, docs/architecture.md, „Ordner“): im App-Menü je in einem Bereich, auf der Startseite je auf
 * einem Platz ([HomeItem.Folder]). Unveränderlich: Jede Änderung liefert einen neuen Wert; Ungültiges (leerer oder zu
 * langer Name, unbekannte Kennung, keine App) wird mit einem [FolderError] abgewiesen, der Zustand bleibt dann gleich.
 *
 * Es gilt immer: Kennungen sind eindeutig, kein Ordner ist leer, und eine App steht höchstens in einem Ordner je Ort
 * (einmal im App-Menü, einmal auf der Startseite). Wird ein Ordner leer, verschwindet er; einer mit einer App bleibt (wie
 * in Nova). Apps, die es gerade nicht gibt, bleiben in ihrem Ordner stehen (die App kann zurückkommen) und stören nicht.
 */
public class Folders private constructor(
    /** Alle Ordner, in der Reihenfolge ihres Anlegens. */
    public val list: List<AppFolder>,
) {
    /** Ordner mit der Kennung [id], sonst `null`. */
    public fun find(id: String): AppFolder? = list.firstOrNull { it.id == id }

    /** Ordner im App-Menü, in dem [app] steht; `null`, wenn sie dort in keinem steht. */
    public fun menuFolderOf(app: AppKey): AppFolder? = list.firstOrNull { it.inMenu && app in it.apps }

    /** Ordner der Startseite, in dem [app] steht; `null`, wenn sie dort in keinem steht. */
    public fun homeFolderOf(app: AppKey): AppFolder? = list.firstOrNull { !it.inMenu && app in it.apps }

    /** Ordner der Startseite. */
    public val home: List<AppFolder> get() = list.filter { !it.inMenu }

    /** Ordner im App-Menü, die im Bereich [areaId] stehen ([areaOf]), in der Reihenfolge ihres Anlegens. */
    public fun inArea(areaId: String, areas: Areas): List<AppFolder> = list.filter { areaOf(it, areas) == areaId }

    /**
     * Legt einen Ordner [name] mit [apps] an (doppelte zählen einmal), im App-Menü im Bereich [area], mit `null` auf der
     * Startseite. Die Apps verlassen dabei andere Ordner desselben Orts (leere verschwinden). Die Kennung ist neu und
     * zufällig.
     */
    public fun create(name: String, apps: List<AppKey>, area: String? = null): FolderEdit {
        val clean = Areas.cleanName(name)
        nameError(clean)?.let { return reject(it) }
        val members = apps.distinct()
        if (members.isEmpty()) return reject(FolderError.NO_APPS)
        var id: String
        do {
            id = UUID.randomUUID().toString()
        } while (find(id) != null)
        val folder = AppFolder(id, clean, members, area)
        return FolderEdit(Folders(without(members, folder.inMenu, keep = null) + folder), created = folder)
    }

    /**
     * Legt [app] in den Ordner [id] an die Stelle [index] (ohne: ans Ende; außerhalb: an den nächsten Rand). Steht sie
     * schon darin, rückt sie an diese Stelle (Ordnen im Ordner). Aus anderen Ordnern desselben Orts nimmt es sie heraus
     * (leere verschwinden). Ob die App in den Bereich des Ordners passt, prüft der Aufrufer.
     */
    public fun add(id: String, app: AppKey, index: Int? = null): FolderEdit {
        val folder = find(id) ?: return reject(FolderError.UNKNOWN_FOLDER)
        val others = folder.apps - app
        val at = (index ?: others.size).coerceIn(0, others.size)
        val moved = folder.copy(apps = others.toMutableList().apply { add(at, app) })
        val next = Folders(list.map { if (it.id == id) moved else it })
        return FolderEdit(Folders(next.without(listOf(app), folder.inMenu, keep = id)))
    }

    /** Nimmt [app] aus dem Ordner [id] („Aus Ordner entfernen“); wird er leer, verschwindet er. */
    public fun remove(id: String, app: AppKey): FolderEdit {
        val folder = find(id) ?: return reject(FolderError.UNKNOWN_FOLDER)
        if (app !in folder.apps) return FolderEdit(this)
        val rest = folder.apps - app
        return FolderEdit(Folders(if (rest.isEmpty()) list - folder else list.map { if (it.id == id) it.copy(apps = rest) else it }))
    }

    /** Nimmt [app] aus jedem Ordner im App-Menü ([inMenu]) bzw. auf der Startseite; leere verschwinden. */
    public fun removeApp(app: AppKey, inMenu: Boolean): Folders = Folders(without(listOf(app), inMenu, keep = null))

    /** Benennt den Ordner [id] um; Kennung und Apps bleiben. */
    public fun rename(id: String, name: String): FolderEdit {
        if (find(id) == null) return reject(FolderError.UNKNOWN_FOLDER)
        val clean = Areas.cleanName(name)
        nameError(clean)?.let { return reject(it) }
        return FolderEdit(Folders(list.map { if (it.id == id) it.copy(name = clean) else it }))
    }

    /** Löst den Ordner [id] auf („Auflösen“): Er verschwindet, seine Apps bleiben, wo sie sonst stünden. */
    public fun dissolve(id: String): FolderEdit {
        val folder = find(id) ?: return reject(FolderError.UNKNOWN_FOLDER)
        return FolderEdit(Folders(list - folder))
    }

    /**
     * Nur noch die Ordner der Startseite, die auf einem Platz liegen ([ids], [HomeSlots.folders]); die übrigen verschwinden
     * (vom Platz verdrängt). Die Ordner im App-Menü bleiben.
     */
    public fun keepHome(ids: Set<String>): Folders =
        if (list.all { it.inMenu || it.id in ids }) this else Folders(list.filter { it.inMenu || it.id in ids })

    /**
     * Abschnitte des App-Menüs mit Ordnern ([AreaSection.items]): [sections] wie aus [Areas.group] (Apps schon sortiert);
     * je Abschnitt stehen die Apps, die in einem seiner Ordner stehen, in diesem Ordner, die übrigen einzeln. Ein Ordner
     * steht wie eine App alphabetisch nach seinem Namen ([AppSearch.compareLabels]) und zeigt nur die sichtbaren Apps
     * seines Bereichs; ohne solche fehlt er. Eine App, die inzwischen in einem anderen Bereich steht, steht dort einzeln.
     * [AreaSection.apps] bleibt: alle sichtbaren Apps des Bereichs, auch die in Ordnern (für die Zahl der Apps).
     */
    public fun <T> arrange(
        sections: List<AreaSection<T>>,
        areas: Areas,
        search: AppSearch,
        entry: (T) -> AppEntry,
    ): List<AreaSection<T>> {
        if (list.none { it.inMenu }) return sections
        return sections.map { section ->
            val folders = inArea(section.area.id, areas)
            if (folders.isEmpty()) {
                section
            } else {
                val folderOf = HashMap<AppKey, AppFolder>()
                folders.forEach { folder -> folder.apps.forEach { folderOf.putIfAbsent(it, folder) } }
                val loose = ArrayList<T>()
                val inFolders = HashMap<AppKey, T>()
                for (app in section.apps) {
                    val key = entry(app).key
                    if (key in folderOf) inFolders[key] = app else loose += app
                }
                val shown = folders.mapNotNull { folder ->
                    folder.apps.mapNotNull(inFolders::get).takeIf { it.isNotEmpty() }?.let { MenuItem.Folder(folder, it) }
                }
                section.copy(items = merge(loose, shown, search, entry))
            }
        }
    }

    override fun equals(other: Any?): Boolean = other is Folders && list == other.list

    override fun hashCode(): Int = list.hashCode()

    // Ohne Namen und Apps: Namen sind Daten des Nutzers.
    override fun toString(): String = "Folders(${list.size})"

    private fun reject(error: FolderError) = FolderEdit(this, error)

    /**
     * [list] ohne [apps] in den Ordnern des Orts [inMenu] außer [keep]; leere fallen weg, die Reihenfolge bleibt.
     */
    private fun without(apps: Collection<AppKey>, inMenu: Boolean, keep: String?): List<AppFolder> {
        val gone = apps.toSet()
        return list.mapNotNull { folder ->
            if (folder.inMenu != inMenu || folder.id == keep || folder.apps.none { it in gone }) {
                folder
            } else {
                (folder.apps - gone).takeIf { it.isNotEmpty() }?.let { folder.copy(apps = it) }
            }
        }
    }

    public companion object {
        /** Höchstlänge eines Namens in Zeichen (Unicode-Codepunkten), wie bei Bereichen. */
        public const val MAX_NAME_LENGTH: Int = Areas.MAX_NAME_LENGTH

        /** Keine Ordner. */
        public val EMPTY: Folders = Folders(emptyList())

        private val ID = Regex("[A-Za-z0-9_-]{1,64}")

        /** `true`, wenn [id] die Form einer Kennung hat (wie bei Bereichen). */
        public fun isId(id: String): Boolean = ID.matches(id)

        /**
         * Bereich, in dem [folder] im App-Menü steht: [AppFolder.area]; gibt es den Bereich nicht mehr (gelöscht), der
         * Standardbereich, wohin auch seine Apps gefallen sind. `null` für einen Ordner der Startseite.
         */
        public fun areaOf(folder: AppFolder, areas: Areas): String? =
            folder.area?.let { if (areas.find(it) != null) it else Areas.DEFAULT_ID }

        /**
         * Zustand aus gelesenen Daten (Speicher, Sicherung); was nicht passt, fällt einzeln weg: Ordner mit ungültiger
         * Kennung, ungültigem Namen ([Areas.cleanName], 1–40 Zeichen) oder ungültigem Bereich, spätere Doppel einer
         * Kennung, Apps, die schon in einem früheren Ordner desselben Orts oder doppelt im selben stehen, und Ordner, die
         * dadurch leer sind.
         */
        public fun of(folders: List<AppFolder>): Folders {
            val ids = HashSet<String>()
            val menuApps = HashSet<AppKey>()
            val homeApps = HashSet<AppKey>()
            val result = ArrayList<AppFolder>()
            for (folder in folders) {
                val name = Areas.cleanName(folder.name)
                if (!isId(folder.id) || folder.id in ids || nameError(name) != null) continue
                if (folder.area != null && !isId(folder.area)) continue
                val taken = if (folder.inMenu) menuApps else homeApps
                val apps = folder.apps.filter { taken.add(it) }
                if (apps.isEmpty()) continue
                ids += folder.id
                result += folder.copy(name = name, apps = apps)
            }
            return Folders(result)
        }

        /**
         * Apps, die [folder] zeigt, wenn er offen ist, in seiner Reihenfolge; [apps] sind alle Apps, die es gibt. Im
         * App-Menü wie in [arrange]: nur sichtbare Apps, die im Bereich des Ordners stehen ([areaOf]; Apps des
         * Arbeitsprofils in „Geschäftlich“). Auf der Startseite jede App, die es gibt, auch eine versteckte (wie auf einem
         * Platz).
         */
        public fun <T> shown(folder: AppFolder, apps: List<T>, areas: Areas, entry: (T) -> AppEntry): List<T> {
            val byKey = apps.associateBy { entry(it).key }
            val present = folder.apps.mapNotNull(byKey::get)
            val area = areaOf(folder, areas) ?: return present
            return present.filter { app ->
                val e = entry(app)
                val inArea = if (e.profile == ProfileKind.WORK) Areas.WORK_ID else areas.areaOf(e.key).id
                !areas.isHidden(e.key) && inArea == area
            }
        }

        /** Grund, warum [clean] kein Name eines Ordners sein kann (Grenzen wie bei Bereichen), sonst `null`. */
        private fun nameError(clean: String): FolderError? = when {
            clean.codePoints().noneMatch { Areas.isVisible(it) } -> FolderError.EMPTY_NAME
            clean.codePointCount(0, clean.length) > MAX_NAME_LENGTH -> FolderError.NAME_TOO_LONG
            else -> null
        }

        /**
         * Einträge eines Abschnitts: [apps] (sortiert) einzeln, dazwischen [folders] alphabetisch nach ihrem Namen, wie
         * eine App gleichen Namens (bei gleichem Namen die App zuerst).
         */
        internal fun <T> merge(
            apps: List<T>,
            folders: List<MenuItem.Folder<T>>,
            search: AppSearch,
            entry: (T) -> AppEntry,
        ): List<MenuItem<T>> {
            val sorted = folders.sortedWith { a, b -> search.compareLabels(a.folder.name, b.folder.name) }
            val result = ArrayList<MenuItem<T>>(apps.size + sorted.size)
            var next = 0
            for (app in apps) {
                val label = entry(app).label
                while (next < sorted.size && search.compareLabels(sorted[next].folder.name, label) < 0) result += sorted[next++]
                result += MenuItem.App(app)
            }
            while (next < sorted.size) result += sorted[next++]
            return result
        }
    }
}
