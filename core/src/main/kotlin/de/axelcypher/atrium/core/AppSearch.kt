package de.axelcypher.atrium.core

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/**
 * Sortierung und Suche im App-Menü (docs/architecture.md, Abschnitt „Suche“).
 *
 * Die Suche ignoriert Groß- und Kleinschreibung, Akzente und Umlaute (`ä` findet `a` und umgekehrt),
 * `ß` gilt als `ss`, Satzzeichen als Worttrenner. Treffer werden nach Güte gereiht:
 * 1. der Name beginnt mit der Suche,
 * 2. ein Wort im Namen beginnt mit der Suche,
 * 3. die Anfangsbuchstaben der Wörter beginnen mit der Suche („ha“ findet „Home Assistant“),
 * 4. die Suche steckt irgendwo im Namen, Leerzeichen nicht mitgezählt („homeass“).
 * Innerhalb einer Stufe gilt die alphabetische Reihenfolge aus [sorted]. Hat eine App einen eigenen Namen (Schritt 20),
 * zählen er und der Name aus dem System ([AppEntry.systemLabel]); es gilt die bessere Stufe.
 */
public class AppSearch(locale: Locale) {
    private val collator: Collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }

    /**
     * Alphabetisch nach dem angezeigten Namen ([AppEntry.label], also dem eigenen, wenn es einen gibt); bei gleichem Namen
     * nach Profil (Haupt, Klon, Arbeit), dann nach Schlüssel.
     */
    public fun sorted(apps: Collection<AppEntry>): List<AppEntry> =
        apps.sortedWith(
            compareBy<AppEntry, String>(collator) { it.label }
                .thenBy { it.profile.ordinal }
                .thenBy { it.key.toString() },
        )

    /** Vergleicht zwei Namen wie [sorted] (Sprache des Geräts): für Ordner zwischen den Apps (Schritt 18). */
    public fun compareLabels(a: String, b: String): Int = collator.compare(a, b)

    /** Apps, die zu [query] passen, beste Treffer zuerst; leere Suche = alle, alphabetisch. */
    public fun filter(apps: Collection<AppEntry>, query: String): List<AppEntry> {
        val q = normalize(query)
        if (q.isEmpty()) return sorted(apps)
        val compactQuery = q.replace(" ", "")
        return sorted(apps)
            .mapNotNull { app -> rankOf(app, q, compactQuery)?.let { it to app } }
            .sortedBy { it.first } // stabil: innerhalb einer Stufe bleibt die alphabetische Reihenfolge
            .map { it.second }
    }

    /** Bessere Stufe aus angezeigtem Namen und Namen aus dem System; `null`, wenn keiner passt. */
    private fun rankOf(app: AppEntry, query: String, compactQuery: String): Int? {
        val shown = rank(normalize(app.label), query, compactQuery)
        if (app.systemLabel == app.label || shown == 0) return shown
        val system = rank(normalize(app.systemLabel), query, compactQuery) ?: return shown
        return if (shown == null) system else minOf(shown, system)
    }

    private fun rank(label: String, query: String, compactQuery: String): Int? {
        val words = label.split(' ').filter(String::isNotEmpty)
        return when {
            label.startsWith(query) -> 0
            words.any { it.startsWith(query) } -> 1
            words.size > 1 && words.joinToString("") { it.take(1) }.startsWith(compactQuery) -> 2
            label.replace(" ", "").contains(compactQuery) -> 3
            else -> null
        }
    }

    public companion object {
        private val MARKS = Regex("\\p{Mn}+")
        private val SEPARATORS = Regex("[^\\p{L}\\p{N}]+")

        /** Vergleichsform: klein, ohne Akzente, `ß` → `ss`, Satzzeichen → ein Leerzeichen, getrimmt. */
        public fun normalize(text: String): String =
            Normalizer.normalize(text.lowercase(Locale.ROOT).replace("ß", "ss"), Normalizer.Form.NFD)
                .replace(MARKS, "")
                .replace(SEPARATORS, " ")
                .trim()
    }
}
