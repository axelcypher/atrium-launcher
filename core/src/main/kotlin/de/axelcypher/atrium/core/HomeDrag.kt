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

/**
 * Verschiebung, die die Startseite sofort zeigt (Schritt 12): Nach dem Loslassen kommt die neue Belegung aus dem
 * ViewModel erst einen Wechsel der Threads später an; bis dahin zeigten die Plätze den alten Stand, und das Symbol
 * spränge kurz an seinen Platz zurück. [shown] zeigt den Stand [before], auf dem verschoben wurde, schon mit der
 * Verschiebung ([HomeApps.moved]); jeder neue Stand ersetzt die Vorschau, ob er die Verschiebung trägt oder eine
 * andere Änderung.
 *
 * „Derselbe Stand“ heißt dieselbe Instanz, nicht ein gleicher Wert: Ein späterer Stand kann dem alten gleichen (etwa
 * zurückgeschoben über Bedienungshilfen) und bekäme sonst die Verschiebung ein zweites Mal. Ein neuer Stand ist immer
 * eine neue Instanz; ändert die Verschiebung nichts (dieselbe App auf beiden Plätzen), bleibt der alte, und die
 * Vorschau zeigt ihn unverändert.
 */
public class PendingMove(private val before: HomeApps<*>, public val from: HomeSlot, public val to: HomeSlot) {
    /** Was die Plätze zeigen: [home] mit der Verschiebung, solange es noch der Stand [before] ist, sonst [home]. */
    public fun <T> shown(home: HomeApps<T>?): HomeApps<T>? =
        if (home != null && home === before) home.moved(from, to) else home
}
