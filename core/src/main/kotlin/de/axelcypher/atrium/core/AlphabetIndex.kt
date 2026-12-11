package de.axelcypher.atrium.core

import java.text.Normalizer

/**
 * Abschnitt des Layouts A–Z: alle Apps mit demselben Anfangsbuchstaben ([AlphabetIndex.letterOf]).
 *
 * @property letter `A`–`Z` oder [AlphabetIndex.OTHER]
 */
public data class LetterSection<T>(val letter: Char, val apps: List<T>) {
    /** Eindeutig unter allen Abschnitten, für Listen-Schlüssel; passt nie zur Textform eines [AppKey] (ohne `/`). */
    val key: String get() = "letter:$letter"
}

/**
 * Abschnitte und Buchstabenleiste des Layouts A–Z ([MenuLayout.ALPHABET], docs/architecture.md, „App-Menü“).
 *
 * Die Abschnitte stehen in der Reihenfolge der Leiste ([BAR]: [OTHER] vorn, dann `A`–`Z`); leere fehlen. In der Liste
 * folgt auf jeden Abschnitt eine Überschrift und dann seine Apps; [headerIndex] und [headerIndexAt] rechnen in dieser
 * flachen Zählung (Überschrift und Apps je Abschnitt).
 */
public data class AlphabetIndex<T>(val sections: List<LetterSection<T>>) {
    // Lage der Überschriften in der flachen Liste, aufsteigend.
    private val headers: IntArray = IntArray(sections.size).also { starts ->
        var index = 0
        sections.forEachIndexed { i, section ->
            starts[i] = index
            index += 1 + section.apps.size
        }
    }

    private val headerByLetter: Map<Char, Int> = sections.indices.associate { sections[it].letter to headers[it] }

    /** Buchstaben der Leiste, zu denen es Apps gibt; die übrigen sind gedämpft und ohne Funktion. */
    val letters: Set<Char> get() = headerByLetter.keys

    /** Lage der Überschrift zu [letter] in der flachen Liste; `null`, wenn es dazu keine App gibt. */
    public fun headerIndex(letter: Char): Int? = headerByLetter[letter]

    /** Lage der Überschrift des Abschnitts, zu dem der Eintrag [index] der flachen Liste gehört; `null` außerhalb. */
    public fun headerIndexAt(index: Int): Int? {
        if (index < 0 || headers.isEmpty()) return null
        val last = headers.last()
        if (index > last + sections.last().apps.size) return null
        // Größte Überschrift <= index (binäre Suche).
        val found = headers.binarySearch(index)
        return headers[if (found >= 0) found else -found - 2]
    }

    public companion object {
        /** Abschnitt für alles ohne lateinischen Grundbuchstaben (Ziffern, Satzzeichen, andere Schriften). */
        public const val OTHER: Char = '#'

        /** Buchstaben der Leiste von oben nach unten: [OTHER], dann `A`–`Z`. */
        public val BAR: List<Char> = listOf(OTHER) + ('A'..'Z')

        // Lateinische Buchstaben ohne Zerlegung in Grundbuchstabe und Zeichen, die trotzdem einen haben.
        private val UNDECOMPOSED = mapOf('æ' to 'a', 'ø' to 'o', 'œ' to 'o', 'ł' to 'l', 'đ' to 'd', 'ð' to 'd', 'ı' to 'i')

        /**
         * Anfangsbuchstabe von [label] für die Abschnitte: das erste sichtbare Zeichen (Leer- und Formatzeichen am Anfang
         * zählen nicht), in Kompatibilitätsform (NFKD), groß und ohne Akzente wie in [AppSearch.normalize] („Ärzte“ → `A`,
         * „ß“ → `S`, „Øre“ → `O`, Ligatur „ﬁ“ → `F`).
         * Ziffern, Satzzeichen, Symbole und Zeichen anderer Schriften ergeben [OTHER], ebenso ein leerer Name.
         */
        public fun letterOf(label: String): Char {
            val first = label.codePoints().filter { !isSkipped(it) }.findFirst()
            if (!first.isPresent) return OTHER
            // NFKD zerlegt auch Kompatibilitätszeichen: Ligaturen („ﬁ“ → „fi“), Vollbreite („Ｍ“ → „M“), Digraphen.
            val text = Normalizer.normalize(String(Character.toChars(first.asInt)), Normalizer.Form.NFKD)
            val base = AppSearch.normalize(text).firstOrNull()
                ?: return OTHER
            val latin = UNDECOMPOSED[base] ?: base
            return if (latin in 'a'..'z') latin.uppercaseChar() else OTHER
        }

        /**
         * Abschnitte aus [apps]; innerhalb eines Abschnitts bleibt die Reihenfolge von [apps] (also schon sortiert
         * übergeben, [AppSearch.sorted]). [label] liefert den Namen einer App.
         */
        public fun <T> of(apps: List<T>, label: (T) -> String): AlphabetIndex<T> {
            val byLetter = HashMap<Char, MutableList<T>>()
            for (app in apps) byLetter.getOrPut(letterOf(label(app)), ::ArrayList) += app
            return AlphabetIndex(BAR.mapNotNull { letter -> byLetter[letter]?.let { LetterSection(letter, it) } })
        }

        /**
         * Buchstabe der Leiste an der Stelle [fraction] (0 = oben, 1 = unten), gleichmäßig verteilt; Werte außerhalb
         * zählen als oberster bzw. unterster Buchstabe.
         */
        public fun barLetterAt(fraction: Float): Char {
            val index = if (fraction.isNaN()) 0 else (fraction * BAR.size).toInt()
            return BAR[index.coerceIn(0, BAR.lastIndex)]
        }

        private fun isSkipped(codePoint: Int): Boolean =
            Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint) ||
                when (Character.getType(codePoint).toByte()) {
                    Character.FORMAT, Character.CONTROL -> true
                    else -> false
                }
    }
}
