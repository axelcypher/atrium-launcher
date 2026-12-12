package de.axelcypher.atrium.core

/**
 * Inhalt des App-Menüs (docs/architecture.md, „Bereiche“ und „App-Menü“): ohne Suche je nach [MenuLayout] Abschnitte
 * nach Bereichen oder nach Anfangsbuchstaben, mit Suche in jedem Layout die Treffer nach Güte ohne Abschnitte.
 * Versteckte Apps fehlen überall.
 *
 * [T] ist der Typ der Apps in der Oberfläche; `entry` liefert dazu den [AppEntry].
 */
public sealed interface MenuContent<T> {
    /** Layout, für das der Inhalt gerechnet ist; die Oberfläche zeichnet nach ihm, nicht nach der neuesten Wahl. */
    public val layout: MenuLayout

    /** Ohne Suche, Akkordeon und Leiste: Abschnitte nach [Areas.group]. */
    public data class Sections<T>(override val layout: MenuLayout, val sections: List<AreaSection<T>>) : MenuContent<T>

    /**
     * Ohne Suche, A–Z: alle sichtbaren Apps nach Anfangsbuchstaben ([AlphabetIndex]); seit Schritt 18 stehen Apps in
     * Ordnern im Ordner, und der Ordner steht unter dem Anfangsbuchstaben seines Namens ([MenuItem]).
     */
    public data class Alphabet<T>(val index: AlphabetIndex<MenuItem<T>>) : MenuContent<T> {
        override val layout: MenuLayout get() = MenuLayout.ALPHABET
    }

    /** Mit Suche: Treffer, beste zuerst ([AppSearch.filter]). */
    public data class Results<T>(override val layout: MenuLayout, val apps: List<T>) : MenuContent<T>

    public companion object {
        /**
         * Inhalt zu [query] im Layout [layout]; [apps] schon alphabetisch sortiert ([AppSearch.sorted]). Ohne Suche stehen
         * Apps in den Ordnern aus [folders] (Schritt 18, [Folders.arrange]); die Suche findet sie wie alle anderen und zeigt
         * die App, nicht den Ordner.
         */
        public fun <T> of(
            apps: List<T>,
            areas: Areas,
            search: AppSearch,
            query: String,
            layout: MenuLayout,
            folders: Folders = Folders.EMPTY,
            entry: (T) -> AppEntry,
        ): MenuContent<T> = when {
            query.isNotBlank() -> Results(layout, results(apps, areas, search, query, entry))
            layout == MenuLayout.ALPHABET -> Alphabet(alphabet(apps, areas, search, folders, entry))
            else -> Sections(layout, folders.arrange(areas.group(apps, entry), areas, search, entry))
        }

        /** Name eines Eintrags: der App bzw. des Ordners. */
        public fun <T> labelOf(item: MenuItem<T>, entry: (T) -> AppEntry): String = when (item) {
            is MenuItem.App -> entry(item.app).label
            is MenuItem.Folder -> item.folder.name
        }

        /**
         * A–Z: die sichtbaren Apps außerhalb von Ordnern und die Ordner (wie in [Folders.arrange], je Bereich gebildet)
         * nach ihrem Namen, unter ihrem Anfangsbuchstaben.
         */
        private fun <T> alphabet(
            apps: List<T>,
            areas: Areas,
            search: AppSearch,
            folders: Folders,
            entry: (T) -> AppEntry,
        ): AlphabetIndex<MenuItem<T>> {
            val visible = areas.visible(apps, entry)
            val items = if (folders.list.none { it.inMenu }) {
                visible.map { MenuItem.App(it) }
            } else {
                val shown = folders.arrange(areas.group(apps, entry), areas, search, entry)
                    .flatMap { section -> section.items.filterIsInstance<MenuItem.Folder<T>>() }
                val inFolders = shown.flatMapTo(HashSet()) { folder -> folder.apps.map { entry(it).key } }
                Folders.merge(visible.filter { entry(it).key !in inFolders }, shown, search, entry)
            }
            return AlphabetIndex.of(items) { labelOf(it, entry) }
        }

        /** Treffer zu [query] ohne versteckte Apps, beste zuerst; leere Suche = alle sichtbaren, alphabetisch. */
        public fun <T> results(
            apps: List<T>,
            areas: Areas,
            search: AppSearch,
            query: String,
            entry: (T) -> AppEntry,
        ): List<T> {
            val visible = areas.visible(apps, entry)
            val byKey = visible.associateBy { entry(it).key }
            // Ist die Liste schon sortiert, kostet das Sortieren in filter nur einen Durchlauf.
            return search.filter(visible.map(entry), query).mapNotNull { byKey[it.key] }
        }
    }
}
