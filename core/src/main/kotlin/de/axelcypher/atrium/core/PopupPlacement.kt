package de.axelcypher.atrium.core

/**
 * Lage des Popups nach langem Drücken auf eine App (Schritt 16, docs/design.md, „Popup einer App“), ohne Android. Alle
 * Werte in Pixeln im selben Bezug (die Oberfläche nimmt die Wurzel); [Box] ist ein Rechteck mit linker oberer Ecke
 * innen und rechter unterer außen.
 *
 * Senkrecht: über der App mit [gap] Abstand, wenn das Popup dort ganz in den erlaubten Bereich passt, sonst darunter,
 * wenn es dort passt; passt es nirgends ganz, auf der Seite mit mehr Platz, dort begrenzt (es scrollt dann,
 * [maxHeight]). Der Platz je Seite zählt von der in den Bereich geklemmten App aus: Ragt die App über den Rand (eine
 * Zeile schon in der Gestenleiste), ist das Popup trotzdem nie höher als der Bereich. Waagrecht: Liegt die Mitte der App in der linken Hälfte des Bereichs (oder genau in der Mitte), beginnt
 * das Popup an ihrer linken Kante, sonst endet es an ihrer rechten; dann in den Bereich geschoben.
 */
public object PopupPlacement {
    /** Rechteck in Pixeln. */
    public data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        public val width: Int get() = right - left
        public val height: Int get() = bottom - top
    }

    /** Ergebnis: linke obere Ecke des Popups und ob es über der App liegt. */
    public data class Spot(val x: Int, val y: Int, val above: Boolean)

    /**
     * Größte Höhe, die das Popup an [anchor] in [bounds] haben darf: der Platz der größeren Seite ohne [gap], nie mehr
     * als die Höhe von [bounds].
     */
    public fun maxHeight(anchor: Box, bounds: Box, gap: Int): Int {
        val (top, bottom) = clampedEdges(anchor, bounds)
        return maxOf(top - gap - bounds.top, bounds.bottom - bottom - gap, 0)
    }

    /** Lage eines Popups der Größe [width] × [height] an [anchor] im erlaubten Bereich [bounds]. */
    public fun place(anchor: Box, width: Int, height: Int, bounds: Box, gap: Int): Spot {
        val (top, bottom) = clampedEdges(anchor, bounds)
        val spaceAbove = top - gap - bounds.top
        val spaceBelow = bounds.bottom - bottom - gap
        val above = when {
            height <= spaceAbove -> true
            height <= spaceBelow -> false
            else -> spaceAbove > spaceBelow
        }
        val wantedY = if (above) top - gap - height else bottom + gap
        val y = wantedY.coerceIn(bounds.top, maxOf(bounds.top, bounds.bottom - height))
        val anchorCenter = anchor.left + anchor.width / 2f
        val boundsCenter = bounds.left + bounds.width / 2f
        val wantedX = if (anchorCenter <= boundsCenter) anchor.left else anchor.right - width
        val x = wantedX.coerceIn(bounds.left, maxOf(bounds.left, bounds.right - width))
        return Spot(x, y, above)
    }

    /** Ober- und Unterkante von [anchor], in [bounds] geklemmt (senkrecht). */
    private fun clampedEdges(anchor: Box, bounds: Box): Pair<Int, Int> {
        val bottomLimit = maxOf(bounds.top, bounds.bottom)
        return anchor.top.coerceIn(bounds.top, bottomLimit) to anchor.bottom.coerceIn(bounds.top, bottomLimit)
    }
}
