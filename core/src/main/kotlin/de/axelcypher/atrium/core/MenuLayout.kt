package de.axelcypher.atrium.core

/**
 * Layout des App-Menüs (docs/architecture.md, „App-Menü“). Die Layouts unterscheiden sich nur ohne Suche; mit
 * Suchtext zeigen alle dieselbe Trefferliste.
 *
 * @property id feste Kennung zum Speichern; ändert sich nie, auch wenn der Wert umbenannt wird
 */
public enum class MenuLayout(public val id: String) {
    /** 1b: je Bereich eine Kopfzeile zum Auf- und Zuklappen, aufgeklappt ein Raster mit fünf Spalten. */
    ACCORDION("accordion"),

    /** 1c: alle Apps in einer Liste mit Abschnitten je Anfangsbuchstabe und Buchstabenleiste rechts. */
    ALPHABET("alphabet"),

    /** 4c: Leiste der Bereiche links, daneben die Apps des gewählten Bereichs; Suchfeld unten. */
    RAIL_LEFT("rail-left"),

    /** 4c mit der Leiste rechts; Liste und Zeilen wie bei [RAIL_LEFT] (Symbol links, linksbündig). */
    RAIL_RIGHT("rail-right"),
    ;

    /** Layout mit Leiste der Bereiche (4c): Suchfeld unten statt oben. */
    public val isRail: Boolean get() = this == RAIL_LEFT || this == RAIL_RIGHT

    public companion object {
        /** Layout ohne gespeicherte Wahl: das erste der Vorgabe (docs/plan.md, „Annahmen“). */
        public val DEFAULT: MenuLayout = ACCORDION

        /** Layout mit der Kennung [id]; fehlt sie oder ist sie unbekannt (z. B. aus einer neueren Version), [DEFAULT]. */
        public fun fromId(id: String?): MenuLayout = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * Aufgeklappte Bereiche im Layout [MenuLayout.ACCORDION], gemerkt über die Schlüssel der Abschnitte
 * ([AreaSection.key]). Solange niemand auf- oder zugeklappt hat ([keys] `null`), ist der erste Abschnitt offen.
 *
 * Schlüssel von Abschnitten, die es gerade nicht gibt, bleiben stehen und stören nicht: Kommt der Bereich zurück, ist
 * er wieder offen.
 */
public data class OpenAreas(val keys: Set<String>? = null) {
    /** Schlüssel der offenen Abschnitte unter [sections]. */
    public fun openKeys(sections: List<AreaSection<*>>): Set<String> =
        keys ?: setOfNotNull(sections.firstOrNull()?.key)

    /** Klappt den Abschnitt [key] auf oder zu; die übrigen bleiben, wie sie unter [sections] gerade sind. */
    public fun toggle(key: String, sections: List<AreaSection<*>>): OpenAreas {
        val open = openKeys(sections)
        return OpenAreas(if (key in open) open - key else open + key)
    }
}

/**
 * Gewählter Bereich der Leiste in den Layouts [MenuLayout.RAIL_LEFT] und [MenuLayout.RAIL_RIGHT], gemerkt über den
 * Schlüssel des Abschnitts ([AreaSection.key]). Ohne Wahl ([key] `null`) ist der erste Abschnitt gewählt.
 */
public data class RailSelection(val key: String? = null) {
    /** Gewählter Abschnitt unter [sections]: der mit [key], sonst der erste; `null` nur ohne Abschnitte. */
    public fun <T> selected(sections: List<AreaSection<T>>): AreaSection<T>? =
        sections.firstOrNull { it.key == key } ?: sections.firstOrNull()

    /**
     * Wahl nach einer Änderung der Abschnitte: Ist der gewählte Bereich verschwunden, ist wieder der erste gewählt,
     * auch wenn der verschwundene später zurückkommt.
     */
    public fun refresh(sections: List<AreaSection<*>>): RailSelection =
        if (key != null && sections.none { it.key == key }) RailSelection() else this
}
