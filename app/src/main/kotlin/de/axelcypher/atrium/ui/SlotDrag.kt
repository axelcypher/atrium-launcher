package de.axelcypher.atrium.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import de.axelcypher.atrium.core.HomeDrag
import de.axelcypher.atrium.core.HomeDrop
import de.axelcypher.atrium.core.HomeSlot

/**
 * Ziehen der Symbole auf der Startseite (Schritt 12, docs/architecture.md, „Startseite“): Lage der Plätze, das gerade
 * gezogene Symbol ([drag], gerechnet in [HomeDrag]) und der Platz unter dem Finger ([target]). Alle Lagen in Pixeln in
 * der Wurzel der Oberfläche. Eine Instanz je Startbildschirm (`LauncherScreen`): Solange gezogen wird ([active]), öffnen
 * Wischen nach oben und langes Drücken der Fläche nichts, auch nicht mit einem zweiten Finger.
 */
@Stable
class SlotDragState {
    /** Lage der Plätze, von jedem Platz bei jeder Platzierung gemeldet ([place]); nur beim Ziehen gelesen. */
    private val bounds = HashMap<HomeSlot, Rect>()

    /** Ursprung der Startseite (oben links der sicheren Fläche), für das Symbol, das dem Finger folgt. */
    var origin: Offset = Offset.Zero
        private set

    /** Das gerade gezogene Symbol; `null`, solange nicht gezogen wird. */
    var drag: HomeDrag? by mutableStateOf(null)
        private set

    /** Platz, dessen Symbol angehoben ist; ändert sich nur zu Beginn und am Ende (die Plätze zeichnen nur dann neu). */
    val lifted: HomeSlot? by derivedStateOf { drag?.from }

    /** Platz unter dem Finger, hervorgehoben; auch der eigene (Loslassen dort ändert nichts). */
    val target: HomeSlot? by derivedStateOf { drag?.let { slotAt(Offset(it.x, it.y)) } }

    /** `true`, solange ein Symbol angehoben ist. */
    val active: Boolean get() = drag != null

    /** Meldet die Lage von [slot] (`onGloballyPositioned` des Knopfs). */
    fun place(slot: HomeSlot, coordinates: LayoutCoordinates) {
        bounds[slot] = coordinates.boundsInRoot()
    }

    /** Meldet die Lage der Startseite, in der das gezogene Symbol liegt. */
    fun placeHome(coordinates: LayoutCoordinates) {
        origin = coordinates.positionInRoot()
    }

    /** Lage von [slot] in der Wurzel, falls er schon gemeldet ist. */
    fun boundsOf(slot: HomeSlot): Rect? = bounds[slot]

    /** Platz, in dessen Knopf [point] liegt; `null` außerhalb aller Plätze. */
    fun slotAt(point: Offset): HomeSlot? = bounds.entries.firstOrNull { it.value.contains(point) }?.key

    /** Beginnt [drag]; `false`, wenn schon ein anderes Symbol angehoben ist. */
    fun start(drag: HomeDrag): Boolean {
        if (this.drag != null) return false
        this.drag = drag
        return true
    }

    /** Neue Lage des Fingers für das angehobene Symbol. */
    fun update(drag: HomeDrag) {
        if (this.drag?.from == drag.from) this.drag = drag
    }

    /** Ende des Ziehens von [slot] (Loslassen, Abbruch oder der Platz verschwindet). */
    fun end(slot: HomeSlot) {
        if (drag?.from == slot) drag = null
    }
}

/**
 * Langes Drücken auf den belegten Platz [slot] hebt sein Symbol an (Haptik wie beim Startmenü), Ziehen verschiebt es
 * ([HomeDrag]): Loslassen über einem anderen Platz verschiebt bzw. tauscht ([LauncherActions.moveSlot]), ohne Ziehen
 * öffnet Loslassen das Menü des Platzes ([LauncherActions.openSlotMenu]).
 *
 * Steht im Modifier hinter dem `clickable` des Platzes und bekommt die Berührungen deshalb vor ihm. Bis das lange Drücken
 * erkannt ist, verbraucht es nichts: Tippen bleibt beim `clickable`, Wischen nach oben bei der Fläche (die dann alles
 * verbraucht, das lange Drücken entfällt). Danach verbraucht es jede Bewegung und das Loslassen: Das `clickable` startet
 * die App nicht, und die Fläche öffnet weder App-Menü noch Startmenü. [position] liefert die Lage des Knopfs, in dem die
 * Berührung gemessen wird.
 */
internal fun Modifier.slotDrag(
    slot: HomeSlot,
    state: SlotDragState,
    position: RowPosition,
    haptics: HapticFeedback,
    actions: LauncherActions,
): Modifier = pointerInput(slot, state) {
    awaitEachGesture {
        val down = awaitFirstDown()
        var ended = false
        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            waitForUpOrCancellation()
            ended = true
        }
        // Losgelassen (Tippen) oder abgebrochen (Wischen, Finger außerhalb des Knopfs): nichts weiter.
        if (ended) return@awaitEachGesture
        val coordinates = position.coordinates?.takeIf { it.isAttached }
        val at = currentEvent.changes.firstOrNull { it.id == down.id }?.position ?: down.position
        val lifted = coordinates?.localToRoot(at)?.let { HomeDrag(slot, it.x, it.y) }
        if (coordinates == null || lifted == null || !state.start(lifted)) {
            // Zieht schon ein anderer Finger (oder der Knopf ist nicht gesetzt): Die Berührung bewirkt nichts, auch
            // kein Tippen beim Loslassen.
            consumeUntilUp(down.id)
            return@awaitEachGesture
        }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        var drag: HomeDrag = lifted
        try {
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                val point = coordinates.localToRoot(change.position)
                drag = drag.moveTo(point.x, point.y, viewConfiguration.touchSlop)
                if (change.pressed) {
                    change.consume()
                    state.update(drag)
                    continue
                }
                // Bricht das System die Berührung ab, kommt das Loslassen schon verbraucht an: dann ändert sich nichts.
                val cancelled = change.isConsumed
                change.consume()
                if (!cancelled) {
                    when (val drop = drag.release(state.slotAt(point))) {
                        is HomeDrop.Menu -> actions.openSlotMenu(drop.slot)
                        is HomeDrop.Move -> actions.moveSlot(drop.from, drop.to)
                        HomeDrop.None -> Unit
                    }
                }
                break
            }
        } finally {
            state.end(slot)
        }
    }
}

/** Verbraucht alles des Fingers [pointer] bis zum Loslassen. */
private suspend fun AwaitPointerEventScope.consumeUntilUp(pointer: PointerId) {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == pointer } ?: return
        change.consume()
        if (!change.pressed) return
    }
}
