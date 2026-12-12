package de.axelcypher.atrium.core

/**
 * Eine Mediensitzung, wie die Musik-Karte sie zur Wahl braucht: ohne Android-Typen.
 *
 * @property packageName Paket der App, der die Sitzung gehört
 * @property playing die Sitzung spielt gerade (auch puffernd oder spulend)
 */
public data class PlayerSession(val packageName: String, val playing: Boolean)

/**
 * Logik der Musik-Karte im App-Menü (docs/architecture.md, „Benachrichtigungen und Musik“): welche Sitzung sie zeigt und
 * ihre Texte. Die Karte zeigt nur, was das System gerade meldet; gespeichert wird nichts.
 */
public object MusicCard {
    /** Trenner zwischen Interpret und App in der zweiten Zeile. */
    public const val SEPARATOR: String = " · "

    /**
     * Die Sitzung, die die Karte zeigt: aus [sessions] in der Reihenfolge des Systems die erste, die spielt, sonst die
     * erste überhaupt; `null` ohne Sitzung (dann keine Karte). [session] liefert zu jedem Element seine Sitzung.
     */
    public fun <T> choose(sessions: List<T>, session: (T) -> PlayerSession): T? =
        sessions.firstOrNull { session(it).playing } ?: sessions.firstOrNull()

    /**
     * Zweite Zeile der Karte: „Interpret · App“. Fehlt der Interpret (leer oder nur Leerraum), nur die App; fehlt auch
     * die, bleibt sie leer. Leerraum am Rand fällt weg.
     */
    public fun subtitle(artist: String?, app: String): String = parts(artist, app).joinToString(SEPARATOR)

    /**
     * Was Bedienungshilfen an der Karte lesen: „Titel, Interpret, App“; leere Teile fallen weg. [title] ist der
     * angezeigte Titel (ohne Titel der Ersatztext der Oberfläche).
     */
    public fun spoken(title: String, artist: String?, app: String): String =
        (listOf(title.trim()).filter { it.isNotEmpty() } + parts(artist, app)).joinToString(", ")

    private fun parts(artist: String?, app: String): List<String> =
        listOfNotNull(artist?.trim(), app.trim()).filter { it.isNotEmpty() }
}
