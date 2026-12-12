package de.axelcypher.atrium.core

/**
 * Ein Lucide-Symbol (Schritt 22) aus der Datei, die `tools/lucide/build_lucide.py` erzeugt.
 *
 * @property name Name wie in Lucide („train-front“), passt zu [AreaIcon.Lucide]
 * @property tags Suchbegriffe von Lucide (englisch)
 * @property path SVG-Pfaddaten im 24er Raster: alle Elemente des Symbols als ein Pfad, gezeichnet nur als Strich
 */
public class LucideSymbol(public val name: String, public val tags: List<String>, public val path: String)

/**
 * Die Lucide-Symbole, die Atrium mitbringt (Schritt 22, docs/architecture.md, „Symbole“), und die Suche darin. Gebaut
 * wird der Katalog einmal im Hintergrund ([parse]). Die Vergleichsformen von Namen und Suchbegriffen bildet er erst bei
 * der ersten Suche ([filter], danach vergleicht jede Eingabe nur noch): Wer nur zeichnet ([find]), hält sie nicht im
 * Speicher (Review 22 R1).
 */
public class LucideCatalog private constructor(public val symbols: List<LucideSymbol>) {
    private val byName = symbols.associateBy { it.name }

    // Erst bei der ersten Suche gebildet, threadsicher (lazy).
    private val forms by lazy { SearchForms(symbols) }

    /** Vergleichsformen für [filter]. */
    private class SearchForms(symbols: List<LucideSymbol>) {
        /** Namen in Vergleichsform ([AppSearch.normalize], `-` als Leerzeichen) und ohne Leerzeichen. */
        val names = symbols.map { AppSearch.normalize(it.name) }
        val compactNames = names.map { it.replace(" ", "") }

        /**
         * Suchbegriffe je Symbol in Vergleichsform, mit „ | “ verbunden und vorn ein Leerzeichen: So findet „ suche“ jeden
         * Wortanfang in jedem Begriff, aber nie über zwei Begriffe hinweg (die Vergleichsform enthält kein `|`).
         */
        val tagWords = symbols.map { s -> s.tags.joinToString(" | ", prefix = " ") { AppSearch.normalize(it) } }
        val compactTags = symbols.map { s -> s.tags.joinToString("|") { AppSearch.normalize(it).replace(" ", "") } }
    }

    /** Symbol mit dem Namen [name]; `null`, wenn es diese Fassung von Lucide nicht kennt (dann gilt: kein Symbol). */
    public fun find(name: String): LucideSymbol? = byName[name]

    /**
     * Symbole, die zur Suche [query] passen, in fünf Stufen, innerhalb einer Stufe in der Reihenfolge des Katalogs (nach
     * Namen): Der Name beginnt mit der Suche, ein Wort im Namen beginnt mit ihr, sie steckt im Namen (ohne Leerzeichen
     * gezählt), ein Wort eines Suchbegriffs beginnt mit ihr, sie steckt in einem Suchbegriff. Verglichen wird wie bei den
     * Apps in der Vergleichsform ([AppSearch.normalize]: klein, ohne Akzente, Satzzeichen als Leerzeichen). Ohne Suche
     * alle.
     */
    public fun filter(query: String): List<LucideSymbol> {
        val q = AppSearch.normalize(query)
        if (q.isEmpty()) return symbols
        val word = " $q"
        val compactQuery = q.replace(" ", "")
        val stages = List(STAGES) { ArrayList<LucideSymbol>() }
        val f = forms
        for (i in symbols.indices) {
            val stage = when {
                f.names[i].startsWith(q) -> 0
                " ${f.names[i]}".contains(word) -> 1
                f.compactNames[i].contains(compactQuery) -> 2
                f.tagWords[i].contains(word) -> 3
                f.compactTags[i].contains(compactQuery) -> 4
                else -> continue
            }
            stages[stage] += symbols[i]
        }
        return stages.flatten()
    }

    public companion object {
        private const val STAGES = 5

        /** Kein Symbol (Datei fehlt oder ist nicht lesbar). */
        public val EMPTY: LucideCatalog = LucideCatalog(emptyList())

        /**
         * Liest die Zeilen der Datei: je Symbol `name<TAB>suchbegriffe<TAB>pfaddaten`, Suchbegriffe durch Kommas getrennt;
         * leere Zeilen und solche mit `#` vorn zählen nicht. Eine Zeile, die nicht passt (andere Zahl an Feldern,
         * ungültiger Name, keine Pfaddaten), fällt allein weg; bei doppelten Namen gilt die erste. Wirft nie.
         */
        public fun parse(lines: Sequence<String>): LucideCatalog {
            val symbols = LinkedHashMap<String, LucideSymbol>()
            for (line in lines) {
                if (line.isBlank() || line.startsWith("#")) continue
                val fields = line.split('\t')
                if (fields.size != FIELDS) continue
                val (name, tags, path) = fields
                if (AreaIcon.Lucide.of(name) == null || path.isBlank() || name in symbols) continue
                symbols[name] = LucideSymbol(name, tags.split(',').map(String::trim).filter(String::isNotEmpty), path.trim())
            }
            return LucideCatalog(symbols.values.sortedBy { it.name })
        }

        private const val FIELDS = 3

        /** Lesbarer Name für das Raster und für Bedienungshilfen: `-` als Leerzeichen („train-front“ → „train front“). */
        public fun label(name: String): String = name.replace('-', ' ')
    }
}
