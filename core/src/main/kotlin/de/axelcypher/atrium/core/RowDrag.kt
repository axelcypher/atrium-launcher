package de.axelcypher.atrium.core

/**
 * Ziehen einer Zeile in einer Liste gleich hoher Zeilen (Schritt 14, Abschnitt „Bereiche“ der Einstellungen), ohne
 * Android-Typen.
 *
 * @property order Reihenfolge der Kennungen, wie die Liste sie gerade zeigt (die gezogene an ihrem aktuellen Platz)
 * @property dragged Kennung der gezogenen Zeile
 * @property offset Verschiebung der gezogenen Zeile gegenüber ihrem aktuellen Platz, in Pixeln (positiv nach unten)
 */
public data class RowDrag(val order: List<String>, val dragged: String, val offset: Float = 0f) {
    /**
     * Nach einer Bewegung des Fingers um [dy]: Die Zeile tauscht den Platz mit ihrer Nachbarin, sobald sie mehr als eine
     * halbe [rowHeight] über deren Grenze hinaus ist (auch über mehrere Zeilen auf einmal); am Anfang und Ende der Liste
     * bleibt sie stehen und folgt dem Finger nur noch. Unbekannte Zeile oder Höhe ≤ 0: unverändert.
     */
    public fun moveBy(dy: Float, rowHeight: Float): RowDrag {
        val list = order.toMutableList()
        var index = list.indexOf(dragged)
        if (index < 0 || rowHeight <= 0f) return this
        var rest = offset + dy
        while (rest > rowHeight / 2 && index < list.lastIndex) {
            list[index] = list[index + 1]
            list[index + 1] = dragged
            index++
            rest -= rowHeight
        }
        while (rest < -rowHeight / 2 && index > 0) {
            list[index] = list[index - 1]
            list[index - 1] = dragged
            index--
            rest += rowHeight
        }
        return RowDrag(list, dragged, rest)
    }

    /**
     * Um wie viele Plätze die Zeile gegenüber [original] (der Reihenfolge vor dem Ziehen) gewandert ist, negativ nach vorn;
     * passt für [Areas.moveAmong] mit [original]. 0, wenn sie in einer der Listen fehlt.
     */
    public fun steps(original: List<String>): Int {
        val from = original.indexOf(dragged)
        val to = order.indexOf(dragged)
        return if (from < 0 || to < 0) 0 else to - from
    }
}
