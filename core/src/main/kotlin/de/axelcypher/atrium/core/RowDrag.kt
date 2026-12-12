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
     * Wie weit die Liste beim Ziehen mitscrollen soll, in Pixeln (positiv nach unten), damit sich die Zeile über den
     * sichtbaren Ausschnitt hinaus ziehen lässt. [top] ist die Lage der ersten Zeile, [viewStart] bis [viewEnd] der
     * Ausschnitt, alles in derselben Achse. Ragt die gezogene Zeile oben oder unten in den Rand der Breite [edge] und
     * liegen in dieser Richtung noch Zeilen außerhalb, ist es umso mehr, je tiefer sie im Rand steht: höchstens [maxStep]
     * und nie mehr, als in dieser Richtung verborgen ist. Sonst (oder bei unbekannter Zeile, Höhe oder Rand ≤ 0) 0.
     */
    public fun autoScroll(top: Float, rowHeight: Float, viewStart: Float, viewEnd: Float, edge: Float, maxStep: Float): Float {
        val index = order.indexOf(dragged)
        if (index < 0 || rowHeight <= 0f || edge <= 0f) return 0f
        val rowTop = top + index * rowHeight + offset
        val hiddenAbove = viewStart - top
        val hiddenBelow = top + order.size * rowHeight - viewEnd
        val intoTop = viewStart + edge - rowTop
        val intoBottom = rowTop + rowHeight - (viewEnd - edge)
        return when {
            intoTop > 0f && hiddenAbove > 0f -> -minOf(maxStep * minOf(intoTop / edge, 1f), hiddenAbove)
            intoBottom > 0f && hiddenBelow > 0f -> minOf(maxStep * minOf(intoBottom / edge, 1f), hiddenBelow)
            else -> 0f
        }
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
