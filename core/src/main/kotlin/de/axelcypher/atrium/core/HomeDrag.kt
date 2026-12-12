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

    /**
     * Was Loslassen über dem Platz [target] bewirkt; `null` heißt außerhalb aller Plätze. Mit der Belegung [slots] (Schritt
     * 18): Eine App über einem Ordner wandert in ihn ([HomeDrop.IntoFolder]); eine App, die über einer anderen App lange
     * genug gehalten wurde ([armed], [DropHover]), legt mit ihr einen Ordner an ([HomeDrop.NewFolder]). Sonst verschieben
     * bzw. tauschen.
     */
    public fun release(target: HomeSlot?, slots: HomeSlots = HomeSlots.EMPTY, armed: Boolean = false): HomeDrop = when {
        !dragging -> HomeDrop.Menu(from)
        target == null || target == from || !target.exists -> HomeDrop.None
        slots[from] is HomeItem.App && slots[target] is HomeItem.Folder -> HomeDrop.IntoFolder(from, target)
        armed && makesFolder(slots[from], slots[target]) -> HomeDrop.NewFolder(from, target)
        else -> HomeDrop.Move(from, target)
    }

    public companion object {
        /** Wie lange eine App über einer anderen gehalten werden muss, damit Loslassen einen Ordner anlegt (Schritt 18). */
        public const val FOLDER_HOLD_MILLIS: Long = 500L

        /**
         * `true`, wenn Halten von [moving] über [target] einen Ordner anlegt: zwei verschiedene Apps (Verknüpfungen und
         * Ordner kommen nicht in Ordner, Ordner nicht in Ordner).
         */
        public fun makesFolder(moving: HomeItem?, target: HomeItem?): Boolean =
            moving is HomeItem.App && target is HomeItem.App && moving != target
    }
}

/**
 * Wie lange der Finger beim Ziehen schon über demselben Platz steht (Schritt 18, „kurz halten“ legt einen Ordner an):
 * [slot] ist der Platz unter dem Finger (`null` außerhalb aller Plätze), [since] seit wann (Millisekunden einer
 * monotonen Uhr).
 */
public data class DropHover(val slot: HomeSlot? = null, val since: Long = 0L) {
    /** Der Finger steht zur Zeit [now] über [target]; ein anderer Platz beginnt neu. */
    public fun at(target: HomeSlot?, now: Long): DropHover = if (target == slot) this else DropHover(target, now)

    /** Über [slot] lange genug gehalten ([HomeDrag.FOLDER_HOLD_MILLIS]). */
    public fun armed(now: Long): Boolean = slot != null && now - since >= HomeDrag.FOLDER_HOLD_MILLIS

    /** Millisekunden bis [armed]; 0, wenn es schon so weit ist, `null` außerhalb aller Plätze. */
    public fun remaining(now: Long): Long? = slot?.let { (since + HomeDrag.FOLDER_HOLD_MILLIS - now).coerceAtLeast(0L) }
}

/**
 * Warte-Schleife für „kurz halten“ beim Ziehen über die Plätze (Schritt 18, Review 18 R2), als reine Logik für alle
 * Gesten, die einen Ordner anlegen können (Platz, App-Menü, offener Ordner): Die Geste meldet jedes Ereignis mit
 * [moved] und fragt vor dem Warten auf das nächste [next]. Gilt für einen Finger; [start] ist die Zeit des Aufsetzens.
 *
 * Die Zeit ist die der Ereignisse (`uptimeMillis`); läuft der Zeitgeber aus [HoldStep.Wait] ab, rückt sie um seine Dauer
 * vor ([elapsed]). Scharf wird ein Platz, sobald die Haltezeit erreicht ist, auch wenn das erst ein Ereignis zeigt, das
 * vor dem Zeitgeber ankam (leichtes Zittern des Fingers); vorher wartete die Schleife dann nie mehr.
 */
public class HoldTimer(start: Long) {
    private var hover = DropHover()
    private var now = start

    // Platz, der zuletzt scharf wurde, solange der Finger über ihm bleibt: nicht zweimal.
    private var fired: HomeSlot? = null

    /** Platz unter dem Finger; `null` außerhalb aller Plätze. */
    public val slot: HomeSlot? get() = hover.slot

    /** Ein Ereignis mit dem Zeitstempel [at] über [target] (`null`: über keinem Platz); ein anderer Platz beginnt neu. */
    public fun moved(target: HomeSlot?, at: Long) {
        hover = hover.at(target, at)
        now = maxOf(now, at)
        if (fired != target) fired = null
    }

    /** Der Zeitgeber aus [HoldStep.Wait] lief nach [millis] ab, ohne dass ein Ereignis kam. */
    public fun elapsed(millis: Long) {
        now += millis
    }

    /**
     * Was die Geste jetzt tut, wenn der Platz unter dem Finger scharf werden kann ([canArm], etwa zwei verschiedene
     * Apps): [HoldStep.Arm], sobald die Haltezeit ([HomeDrag.FOLDER_HOLD_MILLIS]) erreicht ist (danach nicht wieder, bis
     * der Finger den Platz wechselt), sonst [HoldStep.Wait] mit der Restzeit oder, ohne Platz, ohne [canArm] oder schon
     * scharf, [HoldStep.Await].
     */
    public fun next(canArm: Boolean): HoldStep {
        val slot = hover.slot
        if (slot == null || !canArm || fired == slot) return HoldStep.Await
        if (hover.armed(now)) {
            fired = slot
            return HoldStep.Arm(slot)
        }
        return HoldStep.Wait(hover.remaining(now) ?: HomeDrag.FOLDER_HOLD_MILLIS)
    }
}

/** Schritt der Warte-Schleife ([HoldTimer.next]). */
public sealed interface HoldStep {
    /** Jetzt wird [slot] scharf (einmal je Platz, solange der Finger über ihm bleibt). */
    public data class Arm(val slot: HomeSlot) : HoldStep

    /** Höchstens [millis] (immer über 0) auf das nächste Ereignis warten, danach [HoldTimer.elapsed]. */
    public data class Wait(val millis: Long) : HoldStep

    /** Ohne Zeitgeber auf das nächste Ereignis warten. */
    public data object Await : HoldStep
}

/** Ergebnis des Loslassens ([HomeDrag.release]). */
public sealed interface HomeDrop {
    /** Nicht gezogen (unter der Touch-Schwelle): das Menü des Platzes öffnet sich. */
    public data class Menu(val slot: HomeSlot) : HomeDrop

    /** Auf einen anderen Platz gezogen: verschieben bzw. tauschen ([HomeSlots.move]). */
    public data class Move(val from: HomeSlot, val to: HomeSlot) : HomeDrop

    /** Eine App auf einen Ordner gezogen (Schritt 18): Sie wandert in ihn, ihr Platz wird leer. */
    public data class IntoFolder(val from: HomeSlot, val to: HomeSlot) : HomeDrop

    /** Eine App über einer anderen gehalten (Schritt 18): Beide kommen in einen neuen Ordner auf [to], [from] wird leer. */
    public data class NewFolder(val from: HomeSlot, val to: HomeSlot) : HomeDrop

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

/**
 * Geleerter Platz, den die Startseite sofort zeigt (Schritt 18: eine App wandert aus ihrem Platz in einen Ordner), wie
 * [PendingMove]: Bis die neue Belegung aus dem ViewModel ankommt, zeigt [shown] den Stand [before] schon ohne den Inhalt
 * von [slot] ([HomeApps.cleared]); jeder neue Stand (eine neue Instanz) ersetzt die Vorschau.
 */
public class PendingClear(private val before: HomeApps<*>, public val slot: HomeSlot) {
    /** Was die Plätze zeigen: [home] ohne den Inhalt von [slot], solange es noch der Stand [before] ist, sonst [home]. */
    public fun <T> shown(home: HomeApps<T>?): HomeApps<T>? =
        if (home != null && home === before) home.cleared(slot) else home
}

/**
 * Ziehen einer App aus dem App-Menü auf die Startseite (Schritt 16, docs/architecture.md, „App-Menü“): beginnt mit
 * langem Drücken an der Stelle ([startX], [startY]); ([x], [y]) ist die Stelle des Fingers, im selben Bezug wie die
 * Plätze. Wie bei [HomeDrag] wird erst jenseits der Touch-Schwelle gezogen ([dragging]) und dann bis zum Loslassen.
 */
public data class AppDrag(
    val startX: Float,
    val startY: Float,
    val x: Float = startX,
    val y: Float = startY,
    val dragging: Boolean = false,
) {
    /** Finger an ([x], [y]); [slop] ist die Touch-Schwelle in Pixeln. */
    public fun moveTo(x: Float, y: Float, slop: Float): AppDrag =
        copy(x = x, y = y, dragging = dragging || hypot(x - startX, y - startY) > slop)

    /**
     * Platz, auf den Loslassen über [target] die App legt (ein belegter Platz wird ersetzt, [HomeApps.placed]); `null`
     * heißt, nichts ändert sich: nicht gezogen (das Popup bleibt offen) oder außerhalb aller Plätze losgelassen.
     */
    public fun release(target: HomeSlot?): HomeSlot? = target?.takeIf { dragging && it.exists }
}

/**
 * Abgelegte App oder Verknüpfung, die die Startseite sofort zeigt (Schritt 16, seit Schritt 17 jeder [HomeItem]), wie
 * [PendingMove] für das Verschieben: Bis die neue Belegung aus dem ViewModel ankommt, zeigt [shown] den Stand [before]
 * schon mit [tile] (Inhalt [item]) auf [slot] ([HomeApps.placed]); jeder neue Stand (eine neue Instanz) ersetzt die
 * Vorschau.
 */
public class PendingPlace<T>(
    private val before: HomeApps<T>,
    public val slot: HomeSlot,
    public val item: HomeItem,
    public val tile: T,
) {
    /** Was die Plätze zeigen: [home] mit dem abgelegten Inhalt, solange es noch der Stand [before] ist, sonst [home]. */
    public fun shown(home: HomeApps<T>?): HomeApps<T>? =
        if (home != null && home === before) home.placed(slot, item, tile) else home
}
