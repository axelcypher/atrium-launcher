package de.axelcypher.atrium.core

import kotlin.math.hypot

/**
 * Ziehen eines Symbols der Startseite (Schritt 12, docs/architecture.md, „Startseite“), ohne Android: beginnt mit
 * langem Drücken auf einen belegten Platz [from] an der Stelle ([startX], [startY]); ([x], [y]) ist die Stelle des
 * Fingers.
 * Pixel in einem frei gewählten, aber festen Bezug (die Startseite nimmt die Wurzel der Oberfläche).
 *
 * Solange der Finger nicht weiter als die Touch-Schwelle von der Stelle des langen Drückens wegkommt, wird nicht
 * gezogen ([dragging]); ist sie einmal überschritten, bleibt es bis zum Loslassen ein Ziehen, auch wenn der Finger
 * zurückkehrt.
 */
public data class HomeDrag(
    val from: HomeSlot,
    val startX: Float,
    val startY: Float,
    val x: Float = startX,
    val y: Float = startY,
    val dragging: Boolean = false,
) {
    /** Waagrechter Versatz des Fingers seit dem langen Drücken; um ihn folgt das Symbol. */
    public val dx: Float get() = x - startX

    /** Senkrechter Versatz des Fingers seit dem langen Drücken. */
    public val dy: Float get() = y - startY

    /** Finger an ([x], [y]); [slop] ist die Touch-Schwelle in Pixeln. */
    public fun moveTo(x: Float, y: Float, slop: Float): HomeDrag =
        copy(x = x, y = y, dragging = dragging || hypot(x - startX, y - startY) > slop)

    /** Was Loslassen über dem Platz [target] bewirkt; `null` heißt außerhalb aller Plätze. */
    public fun release(target: HomeSlot?): HomeDrop = when {
        !dragging -> HomeDrop.Menu(from)
        target == null || target == from || !target.exists -> HomeDrop.None
        else -> HomeDrop.Move(from, target)
    }
}

/** Ergebnis des Loslassens ([HomeDrag.release]). */
public sealed interface HomeDrop {
    /** Nicht gezogen (unter der Touch-Schwelle): das Menü des Platzes öffnet sich. */
    public data class Menu(val slot: HomeSlot) : HomeDrop

    /** Auf einen anderen Platz gezogen: verschieben bzw. tauschen ([HomeSlots.move]). */
    public data class Move(val from: HomeSlot, val to: HomeSlot) : HomeDrop

    /** Über dem eigenen Platz oder außerhalb aller Plätze losgelassen: nichts ändert sich. */
    public data object None : HomeDrop
}
