package de.axelcypher.atrium.core

/**
 * Kürzel aus höchstens zwei Zeichen für Apps ohne eigenes Symbol (docs/design.md): erster Buchstabe groß
 * (Titelschreibung eines einzelnen Zeichens, „ß“ bleibt also ein Zeichen), zweiter wie im Namen.
 * Satzzeichen und Leerzeichen zählen nicht („Home Assistant“ → „Ho“, „ntfy“ → „Nt“). Gezählt wird nach
 * Unicode-Zeichen, nicht nach UTF-16-Einheiten, damit auch Zeichen außerhalb der Grundebene gehen.
 */
public object Monogram {
    public fun of(label: String): String {
        val points = label.codePoints().filter(Character::isLetterOrDigit).limit(2).toArray()
        if (points.isEmpty()) return "?"
        return buildString {
            appendCodePoint(Character.toTitleCase(points[0]))
            if (points.size > 1) appendCodePoint(points[1])
        }
    }
}
