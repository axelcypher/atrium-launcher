package de.axelcypher.atrium.core

/**
 * Symbol-Auswahl der Bereiche (Schritt 14, docs/architecture.md, „Symbole“), ohne Android-Typen: die Liste der
 * Zeichnungen eines Icon-Packs und die Suche darin.
 */
public object IconChoice {
    /** Höchstzahl der Zeichnungen aus einer Liste; mehr liest die Auswahl nicht (fremde Datei, Speicher). */
    public const val MAX_DRAWABLES: Int = 20_000

    /** Nur Buchstaben, Ziffern und Unterstrich, wie bei [IconPackFilter] und [AreaIcon.Pack]. */
    private val RESOURCE = Regex("[A-Za-z0-9_]{1,255}")
    private val SPACES = Regex(" +")

    /**
     * Lesbarer Name einer Zeichnung für das Raster und für Bedienungshilfen: Unterstriche als Leerzeichen, mehrere als
     * eines, ohne Rand („google_maps“ → „google maps“); ohne lesbare Zeichen der Name selbst.
     */
    public fun label(drawable: String): String = drawable.replace('_', ' ').trim().replace(SPACES, " ").ifEmpty { drawable }

    /**
     * Zeichnungen aus [names], deren Name zur Suche [query] passt, in drei Stufen wie die Suche der Apps ([AppSearch]):
     * Der Name beginnt mit der Suche, ein Wort im Namen beginnt mit ihr, sie steckt im Namen (ohne Leerzeichen gezählt).
     * Verglichen wird in der Form von [AppSearch.normalize] (Unterstriche als Leerzeichen, ohne Akzente, klein); innerhalb
     * einer Stufe bleibt die Reihenfolge von [names]. Ohne Suche alle.
     */
    public fun filter(names: List<String>, query: String): List<String> {
        val q = AppSearch.normalize(query)
        if (q.isEmpty()) return names
        val compact = q.replace(" ", "")
        val stages = List(3) { ArrayList<String>() }
        for (name in names) {
            val n = AppSearch.normalize(name)
            when {
                n.startsWith(q) -> stages[0] += name
                " $n".contains(" $q") -> stages[1] += name
                n.replace(" ", "").contains(compact) -> stages[2] += name
            }
        }
        return stages.flatten()
    }

    /**
     * Sammelt die Zeichnungen einer Liste wie `res/xml/drawable.xml` (`<item drawable="…"/>`) in Reihenfolge der Datei.
     * Die Werte kommen ungeprüft aus fremden Dateien: Fehlende und unzulässige Namen fallen weg, Doppel zählen einmal,
     * über [MAX_DRAWABLES] hinaus wird nichts mehr aufgenommen.
     */
    public class Builder {
        private val names = LinkedHashSet<String>()

        /** Eintrag `<item drawable="…">`; `false`, wenn er kaputt, doppelt oder zu viel ist und übersprungen wurde. */
        public fun item(drawable: String?): Boolean {
            val name = drawable?.trim()?.takeIf(RESOURCE::matches) ?: return false
            if (names.size >= MAX_DRAWABLES) return false
            return names.add(name)
        }

        public fun build(): List<String> = names.toList()
    }
}
