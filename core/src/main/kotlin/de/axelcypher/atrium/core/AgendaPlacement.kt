package de.axelcypher.atrium.core

/**
 * Lage der Kalender-Listen auf der Startseite (Schritte 06 und 12, docs/architecture.md, „Kalender“), in Pixeln und
 * ohne Android. Die Startseite (`homeLayout` in `ui/HomeScreen.kt`) misst Schnellzugriffe, Datum, Uhrzeit, Zeilen und
 * Dock und setzt die Zeilen dorthin, wo [rows] sie hinlegt.
 */
public object AgendaPlacement {
    /** Oberkante [y] einer Zeile; [besideClock], wenn sie neben den Spalten der Uhrzeit beginnt und vor ihnen endet. */
    public data class Spot(public val y: Int, public val besideClock: Boolean)

    /**
     * Lage der Zeilen mit den Höhen [heights], untereinander ohne Lücke. Sie sitzen unten: Die letzte Zeile endet an
     * [limit] (Mindestabstand über dem Dock). Reicht der Platz nicht, beginnen sie an [floor] (unter Schnellzugriffen
     * und Datum), nie darüber; eine Zeile, die dann nicht ganz über [limit] passt, entfällt (`null`), mit ihr alle
     * folgenden. Zeilen, die über [clockBottom] beginnen, liegen neben der Uhrzeit.
     */
    public fun rows(heights: List<Int>, floor: Int, limit: Int, clockBottom: Int): List<Spot?> {
        var y = (limit - heights.sum()).coerceAtLeast(floor)
        return heights.map { height ->
            val spot = if (y + height <= limit) Spot(y, besideClock = y < clockBottom) else null
            y += height
            spot
        }
    }
}
