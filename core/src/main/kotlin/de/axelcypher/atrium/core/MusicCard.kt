package de.axelcypher.atrium.core

/** Zustand einer Mediensitzung, soweit die Musik-Karte ihn braucht. */
public enum class PlayerState {
    /** Spielt, auch puffernd oder spulend. */
    PLAYING,

    /** Pausiert. */
    PAUSED,

    /** Alles andere: ohne Zustand, gestoppt, Fehler. Solche Sitzungen zeigt die Karte nicht. */
    OTHER,
}

/**
 * Eine Mediensitzung, wie die Musik-Karte sie zur Wahl braucht: ohne Android-Typen.
 *
 * @property packageName Paket der App, der die Sitzung gehört
 * @property state Zustand der Wiedergabe
 */
public data class PlayerSession(val packageName: String, val state: PlayerState)

/**
 * Logik der Musik-Karte im App-Menü (docs/architecture.md, „Benachrichtigungen und Musik“): welche Sitzung sie zeigt und
 * ihre Texte. Die Karte zeigt nur, was das System gerade meldet; gespeichert wird nichts.
 */
public object MusicCard {
    /** Trenner zwischen Interpret und App in der zweiten Zeile. */
    public const val SEPARATOR: String = " · "

    /**
     * Die Sitzung, die die Karte zeigt: aus [sessions] in der Reihenfolge des Systems die erste, die spielt, sonst die
     * erste pausierte; `null`, wenn keine spielt oder pausiert ist (dann keine Karte, auch wenn eine App ihre gestoppte
     * Sitzung offen hält). [session] liefert zu jedem Element seine Sitzung.
     */
    public fun <T> choose(sessions: List<T>, session: (T) -> PlayerSession): T? =
        sessions.firstOrNull { session(it).state == PlayerState.PLAYING }
            ?: sessions.firstOrNull { session(it).state == PlayerState.PAUSED }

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
