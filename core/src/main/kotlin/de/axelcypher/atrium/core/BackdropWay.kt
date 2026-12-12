package de.axelcypher.atrium.core

/**
 * Wie der Hintergrund unter den Ebenen über der Startseite entsteht (Schritt 21, docs/architecture.md, „Hintergrund des
 * App-Menüs“). [of] wählt den Weg aus der Einstellung, dem Zustand der Unschärfe zwischen Fenstern am Gerät und der
 * eigenen Kopie des Hintergrundbilds; [dimPercent] ist die Deckkraft der Fläche auf diesem Weg.
 */
public enum class BackdropWay {
    /** Unschärfe 0: Hintergrundbild scharf, Fläche wie eingestellt. */
    OFF,

    /** Das System verwischt das Hintergrundbild unter dem Fenster (Unschärfe zwischen Fenstern, Schritt 15). */
    SYSTEM,

    /** Atrium zeichnet seine verwischte Kopie des Hintergrundbilds über das echte (Schritt 21). */
    OWN,

    /**
     * Weder das System noch eine Kopie: Das Hintergrundbild bleibt scharf, die Fläche deckt mindestens
     * [MIN_DIM_PERCENT_SHARP], damit Text darauf lesbar bleibt.
     */
    SHARP,
    ;

    /** Deckkraft der Fläche in Prozent für [backdrop] auf diesem Weg; nur [SHARP] hebt sie auf [MIN_DIM_PERCENT_SHARP]. */
    public fun dimPercent(backdrop: MenuBackdrop): Int =
        if (this == SHARP) maxOf(backdrop.dimPercent, MIN_DIM_PERCENT_SHARP) else backdrop.dimPercent

    /** [dimPercent] von 0 bis 1. */
    public fun dimAlpha(backdrop: MenuBackdrop): Float = dimPercent(backdrop) / 100f

    public companion object {
        /**
         * Mindest-Deckkraft der Fläche, wenn die Unschärfe eingeschaltet ist, aber weder das System noch Atrium das
         * Hintergrundbild verwischen kann (Richtwert der Schritt-Datei, damit Text auf hellen Bildern lesbar bleibt).
         */
        public const val MIN_DIM_PERCENT_SHARP: Int = 75

        /**
         * Weg für [backdrop]: Unschärfe 0 heißt [OFF]; sonst verwischt das System, wenn es gerade kann
         * ([crossWindowBlur]), sonst Atrium, wenn es eine gültige Kopie des Hintergrundbilds hat ([hasCopy]), sonst
         * [SHARP]. Das System geht vor, damit mit Unschärfe zwischen Fenstern alles wie in Schritt 15 bleibt.
         */
        public fun of(backdrop: MenuBackdrop, crossWindowBlur: Boolean, hasCopy: Boolean): BackdropWay = when {
            backdrop.blurDp == 0 -> OFF
            crossWindowBlur -> SYSTEM
            hasCopy -> OWN
            else -> SHARP
        }
    }
}

/** Hinweis unter „Unschärfe“ auf der Einstellungsseite (Schritt 21), gewählt mit [of]. */
public enum class WallpaperHint {
    /** Das Gerät verwischt das Hintergrundbild: kein Hinweis, keine Wahl des Bilds in Atrium. */
    NONE,

    /** Das Gerät verwischt es nicht, Atrium verwischt seine Kopie; „Hintergrundbild wählen …“ tauscht das Bild. */
    OWN,

    /**
     * Das Gerät verwischt es nicht, eine Kopie fehlt: „Hintergrundbild wählen …“ hilft; bis dahin dunkelt Atrium stärker
     * ab ([BackdropWay.SHARP]).
     */
    CHOOSE_DIMMED,

    /**
     * Unschärfe 0 ([BackdropWay.OFF]) mit Kopie: Atrium verwischt nichts, erst mit Unschärfe über 0 seine Kopie (Review 21
     * R2: der Hinweis verspricht kein Verwischen, das gerade nicht stattfindet).
     */
    OFF_OWN,

    /** Unschärfe 0 ohne Kopie: Mit Unschärfe über 0 verwischte Atrium ein hier gewähltes Hintergrundbild selbst. */
    OFF_CHOOSE,
    ;

    public companion object {
        /** Hinweis für [backdrop], den Zustand der Unschärfe zwischen Fenstern [crossWindowBlur] und die Kopie [hasCopy]. */
        public fun of(backdrop: MenuBackdrop, crossWindowBlur: Boolean, hasCopy: Boolean): WallpaperHint = when {
            crossWindowBlur -> NONE
            backdrop.blurDp == 0 -> if (hasCopy) OFF_OWN else OFF_CHOOSE
            hasCopy -> OWN
            else -> CHOOSE_DIMMED
        }
    }
}

/**
 * Die Kopie des Hintergrundbilds, die Atrium beim Wählen behält (Schritt 21): Ihre Datei trägt die Nummer, die das System
 * dem damit gesetzten Hintergrundbild gegeben hat ([fileName], [idOf]). Sie gilt nur, solange das System noch dieses Bild
 * zeigt ([isCurrent]).
 */
public object WallpaperCopyFile {
    private const val PREFIX = "copy-"
    private const val SUFFIX = ".webp"

    /** Dateiname der Kopie zum Hintergrundbild mit der Nummer [id] (nur positive Nummern sind gültig). */
    public fun fileName(id: Int): String {
        require(id > 0) { "Nummer des Hintergrundbilds muss positiv sein" }
        return "$PREFIX$id$SUFFIX"
    }

    /** Nummer aus einem Dateinamen nach [fileName]; `null` für jeden anderen Namen (etwa eine halb geschriebene Datei). */
    public fun idOf(name: String): Int? {
        if (!name.startsWith(PREFIX) || !name.endsWith(SUFFIX)) return null
        val digits = name.substring(PREFIX.length, name.length - SUFFIX.length)
        if (digits.isEmpty() || !digits.all { it in '0'..'9' }) return null
        return digits.toIntOrNull()?.takeIf { it > 0 }
    }

    /**
     * Ob die Kopie zum Hintergrundbild [storedId] noch gilt, wenn das System jetzt [currentId] meldet
     * (`WallpaperManager.getWallpaperId`). Eine andere positive Nummer heißt: Das Bild wurde inzwischen anders gesetzt,
     * die Kopie ist veraltet. Lässt sich die Nummer nicht lesen (`null`) oder meldet das System keine (0 oder negativ),
     * bleibt die Kopie: Ohne Nummer lässt sich ein Wechsel nicht erkennen, und ohne Kopie gäbe es gar keine Unschärfe.
     */
    public fun isCurrent(storedId: Int, currentId: Int?): Boolean =
        storedId > 0 && (currentId == null || currentId <= 0 || currentId == storedId)

    /**
     * Welche Kopie gilt (Review 21 R3, aus `OwnWallpaper.readValid`): [names] sind die Dateien im Ordner der Kopie,
     * [currentId] die Nummer, die das System jetzt meldet ([isCurrent]), [shownId] die Nummer der Kopie im Speicher (0
     * ohne). Die Datei mit der höchsten Nummer gilt, wenn sie zum jetzigen Bild passt; die Kopie im Speicher bleibt, ohne
     * neu zu dekodieren, wenn sie passt und keine andere gültige Datei da ist. Meldet das System keine Nummer, geht die
     * Kopie im Speicher vor: Sie ist die zuletzt gewählte, auch wenn ihre Datei nicht geschrieben werden konnte. Alle
     * übrigen Dateien (halb geschrieben, ältere oder veraltete Kopien) sollen weg.
     */
    public fun select(names: List<String>, currentId: Int?, shownId: Int): CopyChoice {
        val stored = names.mapNotNull { name -> idOf(name)?.let { it to name } }.maxByOrNull { it.first }
        val valid = stored?.takeIf { isCurrent(it.first, currentId) }
        val known = currentId != null && currentId > 0
        val keepShown = isCurrent(shownId, currentId) && (valid == null || valid.first == shownId || !known)
        val keep = if (keepShown) names.firstOrNull { idOf(it) == shownId } else valid?.second
        return CopyChoice(
            delete = names.filter { it != keep },
            keepShown = keepShown,
            decode = if (keepShown) null else valid?.second,
        )
    }
}

/**
 * Ergebnis von [WallpaperCopyFile.select]: [delete] sind die Dateien, die weg sollen. Mit [keepShown] gilt die Kopie im
 * Speicher weiter; sonst wird die Datei [decode] gelesen, und ohne sie gibt es keine Kopie.
 */
public data class CopyChoice(val delete: List<String>, val keepShown: Boolean, val decode: String?) {
    /** Nummer der Datei [decode]; 0 ohne. */
    public val decodeId: Int get() = decode?.let(WallpaperCopyFile::idOf) ?: 0
}
