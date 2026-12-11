package de.axelcypher.atrium.core

/**
 * Inhalt des App-Menüs (docs/architecture.md, „Bereiche“): ohne Suche Abschnitte nach Bereichen, mit Suche die
 * Treffer nach Güte ohne Abschnitte. Versteckte Apps fehlen in beiden.
 *
 * [T] ist der Typ der Apps in der Oberfläche; `entry` liefert dazu den [AppEntry].
 */
public sealed interface MenuContent<T> {
    /** Ohne Suche: Abschnitte nach [Areas.group]. */
    public data class Sections<T>(val sections: List<AreaSection<T>>) : MenuContent<T>

    /** Mit Suche: Treffer, beste zuerst ([AppSearch.filter]). */
    public data class Results<T>(val apps: List<T>) : MenuContent<T>

    public companion object {
        /** Inhalt zu [query]; [apps] schon alphabetisch sortiert ([AppSearch.sorted]). */
        public fun <T> of(
            apps: List<T>,
            areas: Areas,
            search: AppSearch,
            query: String,
            entry: (T) -> AppEntry,
        ): MenuContent<T> =
            if (query.isBlank()) Sections(areas.group(apps, entry)) else Results(results(apps, areas, search, query, entry))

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
