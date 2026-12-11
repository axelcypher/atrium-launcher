package de.axelcypher.atrium.core

/**
 * Lage der Kalender-Listen auf der Startseite (Schritt 06, docs/architecture.md, „Kalender“), in Pixeln und ohne Android.
 * Die Startseite (`homeLayout` in `ui/HomeScreen.kt`) misst Schnellzugriffe, Datum, Uhrzeit, Zeilen und Dock und setzt
 * die Zeilen dorthin, wo [rows] sie hinlegt.
 */
public object AgendaPlacement {
    /** Oberkante [y] einer Zeile; [besideClock], wenn sie neben den Spalten der Uhrzeit beginnt und vor ihnen endet. */
    public data class Spot(public val y: Int, public val besideClock: Boolean)

    /**
     * Lage der Zeilen mit den Höhen [heights], untereinander ohne Lücke. Sie beginnen bei [preferredTop] wie im Entwurf;
     * reicht der Platz bis [limit] (Mindestabstand über dem Dock) nicht, rücken sie nach oben, aber nie über [floor]
     * (unter Schnellzugriffen und Datum). Eine Zeile, die dann nicht ganz über [limit] passt, entfällt (`null`), mit ihr
     * alle folgenden. Zeilen, die über [clockBottom] beginnen, liegen neben der Uhrzeit.
     */
    public fun rows(heights: List<Int>, preferredTop: Int, floor: Int, limit: Int, clockBottom: Int): List<Spot?> {
        var y = minOf(preferredTop, limit - heights.sum()).coerceAtLeast(floor)
        return heights.map { height ->
            val spot = if (y + height <= limit) Spot(y, besideClock = y < clockBottom) else null
            y += height
            spot
        }
    }
}
