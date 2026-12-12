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
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.calendar.CalendarEvent
import de.axelcypher.atrium.core.HomeApps
import de.axelcypher.atrium.core.HomeDrag
import de.axelcypher.atrium.core.HomeDrop
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.PendingMove

/**
 * Ziehen der Symbole auf der Startseite (Schritt 12, docs/architecture.md, „Startseite“): Lage der Plätze, das gerade
 * gezogene Symbol ([drag], gerechnet in [HomeDrag]) und der Platz unter dem Finger ([target]). Alle Lagen in Pixeln in
 * der Wurzel der Oberfläche. Eine Instanz je Startbildschirm (`LauncherScreen`): Solange gezogen wird ([active]),
 * nimmt die Startseite keine Aktion an ([HomeDragActions]), auch nicht von einem zweiten Finger. Nach dem Loslassen
 * zeigen die Plätze die Verschiebung sofort ([shown]), nicht erst, wenn die neue Belegung aus dem ViewModel ankommt.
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

    /** Zuletzt ausgelöste Verschiebung, bis ein neuer Stand der Plätze ankommt ([PendingMove]). */
    private var pending: PendingMove? by mutableStateOf(null)

    /** Zeigt die Verschiebung von [from] nach [to] auf dem Stand [before] sofort, bis ein neuer Stand ankommt. */
    fun moved(before: HomeApps<*>?, from: HomeSlot, to: HomeSlot) {
        pending = before?.let { PendingMove(it, from, to) }
    }

    /** Was die Plätze zeigen: [home], nach einer Verschiebung bis zur Ankunft des neuen Stands schon mit ihr. */
    fun <T> shown(home: HomeApps<T>?): HomeApps<T>? = pending?.shown(home) ?: home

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
 * die App nicht, und die Fläche öffnet weder App-Menü noch Startmenü. Beim Loslassen endet das Ziehen vor seiner Folge,
 * denn solange es läuft, nehmen die [actions] (die [HomeDragActions] der Startseite) nichts an. [position] liefert die
 * Lage des Knopfs, in dem die Berührung gemessen wird.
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
                val drop = if (change.isConsumed) HomeDrop.None else drag.release(state.slotAt(point))
                change.consume()
                // Erst beenden, dann die Folge auslösen: Während des Ziehens nähmen die Aktionen sie nicht an.
                state.end(slot)
                when (drop) {
                    is HomeDrop.Menu -> actions.openSlotMenu(drop.slot)
                    is HomeDrop.Move -> actions.moveSlot(drop.from, drop.to)
                    HomeDrop.None -> Unit
                }
                break
            }
        } finally {
            state.end(slot)
        }
    }
}

/**
 * Aktionen der Startseite während des Ziehens (Schritt 12): Solange ein Symbol angehoben ist ([SlotDragState.active]),
 * öffnet nichts das Startmenü, das App-Menü oder das Menü eines Platzes, und nichts startet eine App, einen Termin, die
 * Uhr oder „Kalender freigeben“; das gilt für jede Berührung, auch einen zweiten Finger auf Uhrzeit, Terminzeilen oder
 * einem anderen Platz. Das Ziehen selbst endet vor seiner Folge ([slotDrag]), die deshalb durchkommt. Verschieben zeigt
 * die neue Belegung sofort ([SlotDragState.moved] auf dem Stand [home]). Alles andere reicht es an [actions] weiter.
 */
internal class HomeDragActions(
    private val actions: LauncherActions,
    private val drag: SlotDragState,
    private val home: () -> HomeApps<*>?,
) : LauncherActions by actions {
    /** Führt [action] nur aus, solange kein Symbol angehoben ist. */
    private inline fun unlessDragging(action: () -> Unit) {
        if (!drag.active) action()
    }

    override fun openMenu() = unlessDragging { actions.openMenu() }

    override fun openHomeMenu() = unlessDragging { actions.openHomeMenu() }

    override fun openSlotMenu(slot: HomeSlot) = unlessDragging { actions.openSlotMenu(slot) }

    override fun launch(app: InstalledApp, bounds: android.graphics.Rect?) =
        unlessDragging { actions.launch(app, bounds) }

    override fun openEvent(event: CalendarEvent) = unlessDragging { actions.openEvent(event) }

    override fun openClock() = unlessDragging { actions.openClock() }

    override fun allowCalendar() = unlessDragging { actions.allowCalendar() }

    override fun moveSlot(from: HomeSlot, to: HomeSlot) = unlessDragging {
        drag.moved(home(), from, to)
        actions.moveSlot(from, to)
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
