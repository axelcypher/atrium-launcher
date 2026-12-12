package de.axelcypher.atrium.core

/**
 * Symbol-Auswahl der Bereiche (Schritt 14, docs/architecture.md, „Symbole“), ohne Android-Typen: die Liste der
 * Zeichnungen eines Icon-Packs ([Builder]) und die Suche darin ([Index]).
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
     * Zeichnungen eines Packs mit ihren Vergleichsformen ([AppSearch.normalize]: Unterstriche als Leerzeichen, ohne
     * Akzente, klein), einmal gebildet, wenn die Liste gelesen ist (im Hintergrund): Die Suche vergleicht bei jeder
     * Eingabe nur noch, statt bis zu [MAX_DRAWABLES] Namen jedes Mal neu umzuformen.
     */
    public class Index(public val names: List<String>) {
        private val forms = names.map(AppSearch::normalize)
        private val compact = forms.map { it.replace(" ", "") }

        /**
         * Zeichnungen, deren Name zur Suche [query] passt, in drei Stufen wie die Suche der Apps ([AppSearch]): Der Name
         * beginnt mit der Suche, ein Wort im Namen beginnt mit ihr, sie steckt im Namen (ohne Leerzeichen gezählt).
         * Verglichen wird in der Vergleichsform; innerhalb einer Stufe bleibt die Reihenfolge von [names]. Ohne Suche alle.
         */
        public fun filter(query: String): List<String> {
            val q = AppSearch.normalize(query)
            if (q.isEmpty()) return names
            val word = " $q"
            val compactQuery = q.replace(" ", "")
            val stages = List(3) { ArrayList<String>() }
            for (i in names.indices) {
                val n = forms[i]
                when {
                    n.startsWith(q) -> stages[0] += names[i]
                    " $n".contains(word) -> stages[1] += names[i]
                    compact[i].contains(compactQuery) -> stages[2] += names[i]
                }
            }
            return stages.flatten()
        }

        public companion object {
            /** Keine Zeichnungen (kein Pack, leere Liste). */
            public val EMPTY: Index = Index(emptyList())
        }
    }

    /**
     * Sammelt die Zeichnungen einer Liste wie `res/xml/drawable.xml` (`<item drawable="…"/>`) in Reihenfolge der Datei.
     * Die Werte kommen ungeprüft aus fremden Dateien: Fehlende und unzulässige Namen fallen weg, Doppel zählen einmal,
     * über [MAX_DRAWABLES] hinaus wird nichts mehr aufgenommen.
     */
    public class Builder {
        private val names = LinkedHashSet<String>()

        /** Die Höchstzahl ist erreicht: Jeder weitere Eintrag wird übersprungen, Lesen lohnt nicht mehr. */
        public val isFull: Boolean get() = names.size >= MAX_DRAWABLES

        /** Eintrag `<item drawable="…">`; `false`, wenn er kaputt, doppelt oder zu viel ist und übersprungen wurde. */
        public fun item(drawable: String?): Boolean {
            val name = drawable?.trim()?.takeIf(RESOURCE::matches) ?: return false
            if (isFull) return false
            return names.add(name)
        }

        public fun build(): List<String> = names.toList()
    }
}
