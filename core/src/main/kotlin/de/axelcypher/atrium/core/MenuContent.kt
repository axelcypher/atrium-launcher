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

    /** Ohne Suche, A–Z: alle sichtbaren Apps nach Anfangsbuchstaben ([AlphabetIndex]). */
    public data class Alphabet<T>(val index: AlphabetIndex<T>) : MenuContent<T> {
        override val layout: MenuLayout get() = MenuLayout.ALPHABET
    }

    /** Mit Suche: Treffer, beste zuerst ([AppSearch.filter]). */
    public data class Results<T>(override val layout: MenuLayout, val apps: List<T>) : MenuContent<T>

    public companion object {
        /** Inhalt zu [query] im Layout [layout]; [apps] schon alphabetisch sortiert ([AppSearch.sorted]). */
        public fun <T> of(
            apps: List<T>,
            areas: Areas,
            search: AppSearch,
            query: String,
            layout: MenuLayout,
            entry: (T) -> AppEntry,
        ): MenuContent<T> = when {
            query.isNotBlank() -> Results(layout, results(apps, areas, search, query, entry))
            layout == MenuLayout.ALPHABET -> Alphabet(AlphabetIndex.of(areas.visible(apps, entry)) { entry(it).label })
            else -> Sections(layout, areas.group(apps, entry))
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
