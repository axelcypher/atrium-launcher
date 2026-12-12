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
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import de.axelcypher.atrium.apps.AppShortcut
import de.axelcypher.atrium.apps.HomeTile
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.calendar.CalendarEvent
import de.axelcypher.atrium.core.AppDrag
import de.axelcypher.atrium.core.HoldStep
import de.axelcypher.atrium.core.HoldTimer
import de.axelcypher.atrium.core.HomeApps
import de.axelcypher.atrium.core.HomeDrag
import de.axelcypher.atrium.core.HomeDrop
import de.axelcypher.atrium.core.HomeItem
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.HomeSlots
import de.axelcypher.atrium.core.PendingClear
import de.axelcypher.atrium.core.PendingMove
import de.axelcypher.atrium.core.PendingPlace

/**
 * Ziehen der Symbole auf der Startseite (Schritt 12, docs/architecture.md, „Startseite“): Lage der Plätze, das gerade
 * gezogene Symbol ([drag], gerechnet in [HomeDrag]) und der Platz unter dem Finger ([target]). Alle Lagen in Pixeln in
 * der Wurzel der Oberfläche. Eine Instanz je Startbildschirm (`LauncherScreen`): Solange gezogen wird ([active]),
 * nimmt die Startseite keine Aktion an ([HomeDragActions]), auch nicht von einem zweiten Finger. Nach dem Loslassen
 * zeigen die Plätze die Verschiebung sofort ([shown]), nicht erst, wenn die neue Belegung aus dem ViewModel ankommt.
 *
 * Seit Schritt 16 ebenso eine App, die aus dem App-Menü auf die Startseite gezogen wird ([incomingTile], [incoming]),
 * seit Schritt 17 auch eine Verknüpfung aus dem Popup einer App: Das App-Menü ist dann ausgeblendet ([menuHidden]) und
 * nimmt außer dem ziehenden Finger nichts an ([blocksMenuTouch]), die Plätze sind die Ziele, Ablegen zeigt die
 * Startseite sofort.
 *
 * Seit Schritt 18: Wandert eine App in einen Ordner, zeigt ihr Platz sofort leer ([cleared]); steht der Finger beim
 * Ziehen lange genug über einer anderen App, ist dieser Platz „scharf“ ([armed]): Loslassen dort legt einen Ordner an.
 *
 * [A] ist der Inhalt eines Platzes (in der Oberfläche [HomeTile], in Tests ein einfacher Typ), [keyOf] sein Verweis.
 */
@Stable
class SlotDragState<A : Any>(private val keyOf: (A) -> HomeItem) {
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

    /**
     * App oder Verknüpfung, die aus dem App-Menü oder einem Popup auf die Startseite gezogen wird (Schritte 16 und 17);
     * ändert sich nur zu Beginn und am Ende.
     */
    var incomingTile: A? by mutableStateOf(null)
        private set

    /** Finger, der aus dem App-Menü zieht; nur er erreicht das ausgeblendete App-Menü ([blocksMenuTouch]). */
    private var incomingPointer: PointerId? = null

    /** Lage des Fingers beim Ziehen aus dem App-Menü ([AppDrag]); `null`, solange keine App von dort gezogen wird. */
    var incoming: AppDrag? by mutableStateOf(null)
        private set

    /**
     * Das App-Menü ist ausgeblendet, weil eine App aus ihm gezogen wird; bleibt es, bis das App-Menü ganz geschlossen ist
     * ([menuClosed]) oder nach dem Ziehen wieder geöffnet wird ([menuOpened]), damit es beim Schließen nicht kurz wieder
     * erscheint.
     */
    var menuHidden: Boolean by mutableStateOf(false)
        private set

    /** Platz unter dem Finger, hervorgehoben; auch der eigene (Loslassen dort ändert nichts). */
    val target: HomeSlot? by derivedStateOf {
        drag?.let { slotAt(Offset(it.x, it.y)) } ?: incoming?.let { slotAt(Offset(it.x, it.y)) }
    }

    /** `true`, solange ein Symbol angehoben ist oder eine App aus dem App-Menü gezogen wird. */
    val active: Boolean get() = drag != null || incoming != null

    /** Zuletzt ausgelöste Verschiebung, bis ein neuer Stand der Plätze ankommt ([PendingMove]). */
    private var pending: PendingMove? by mutableStateOf(null)

    /** Zuletzt abgelegte App oder Verknüpfung, bis ein neuer Stand der Plätze ankommt ([PendingPlace], Schritt 16). */
    private var pendingPlace: PendingPlace<A>? by mutableStateOf(null)

    /** Zuletzt in einen Ordner gewanderte App, bis ein neuer Stand der Plätze ankommt ([PendingClear], Schritt 18). */
    private var pendingClear: PendingClear? by mutableStateOf(null)

    /**
     * Platz, über dem der Finger beim Ziehen einer App lange genug über einer anderen App steht (Schritt 18,
     * [HomeDrag.FOLDER_HOLD_MILLIS]): Loslassen dort legt mit beiden einen Ordner an; stärker hervorgehoben.
     */
    var armed: HomeSlot? by mutableStateOf(null)
        private set

    /** Zeigt die Verschiebung von [from] nach [to] auf dem Stand [before] sofort, bis ein neuer Stand ankommt. */
    fun moved(before: HomeApps<A>?, from: HomeSlot, to: HomeSlot) {
        pending = before?.let { PendingMove(it, from, to) }
        pendingPlace = null
        pendingClear = null
    }

    /** Zeigt [tile] auf [slot] auf dem Stand [before] sofort, bis ein neuer Stand ankommt. */
    fun placed(before: HomeApps<A>?, slot: HomeSlot, tile: A) {
        pendingPlace = before?.let { PendingPlace(it, slot, keyOf(tile), tile) }
        pending = null
        pendingClear = null
    }

    /** Zeigt [slot] auf dem Stand [before] sofort leer (seine App ist in einen Ordner gewandert), bis ein neuer Stand ankommt. */
    fun cleared(before: HomeApps<A>?, slot: HomeSlot) {
        pendingClear = before?.let { PendingClear(it, slot) }
        pending = null
        pendingPlace = null
    }

    /** Was die Plätze zeigen: [home], nach einer Verschiebung oder Ablage bis zur Ankunft des neuen Stands schon mit ihr. */
    fun shown(home: HomeApps<A>?): HomeApps<A>? =
        pending?.shown(home) ?: pendingPlace?.shown(home) ?: pendingClear?.shown(home) ?: home

    /** [slot] wird scharf ([armed]); `true`, wenn er es eben erst wurde (dann gibt es Haptik). */
    fun arm(slot: HomeSlot?): Boolean {
        if (slot == null || armed == slot) return false
        armed = slot
        return true
    }

    /** Nimmt [armed] zurück, wenn der Finger nicht mehr über diesem Platz steht ([slot]). */
    fun disarmUnless(slot: HomeSlot?) {
        if (armed != null && armed != slot) armed = null
    }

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

    /** Beginnt [drag]; `false`, wenn schon ein anderes Symbol angehoben ist (oder eine App aus dem App-Menü kommt). */
    fun start(drag: HomeDrag): Boolean {
        if (active) return false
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

    /**
     * Beginnt das Ziehen von [tile] mit dem Finger [pointer] und blendet das App-Menü aus, wenn es offen ist ([hideMenu];
     * aus dem Popup eines Platzes ist es zu); `false`, wenn schon etwas gezogen wird.
     */
    fun startIncoming(tile: A, drag: AppDrag, pointer: PointerId, hideMenu: Boolean = true): Boolean {
        if (active) return false
        incomingTile = tile
        incoming = drag
        incomingPointer = pointer
        if (hideMenu) menuHidden = true
        return true
    }

    /** Neue Lage des Fingers für das, was auf die Startseite gezogen wird. */
    fun moveIncoming(drag: AppDrag) {
        if (incoming != null) incoming = drag
    }

    /** Ende des Ziehens aus App-Menü oder Popup (Loslassen oder Abbruch); das App-Menü bleibt ausgeblendet ([menuHidden]). */
    fun endIncoming() {
        incoming = null
        incomingTile = null
        incomingPointer = null
    }

    /**
     * `true`, wenn das App-Menü die Berührung des Fingers [pointer] nicht annimmt: solange es ausgeblendet ist
     * ([menuHidden]), jeden Finger außer dem, der gerade die App zieht; nach dem Ablegen jeden.
     */
    fun blocksMenuTouch(pointer: PointerId): Boolean = menuHidden && pointer != incomingPointer

    /** Das App-Menü ist ganz geschlossen: Beim nächsten Öffnen ist es wieder zu sehen. */
    fun menuClosed() {
        menuHidden = false
    }

    /**
     * Das App-Menü ist (wieder) offen: Wird es nach dem Ziehen geöffnet, bevor es ganz geschlossen war (etwa über „Apps
     * öffnen“ der Bedienungshilfen), ist es wieder zu sehen. Während des Ziehens ändert sich nichts.
     */
    fun menuOpened() {
        if (incoming == null) menuHidden = false
    }
}

/**
 * Nimmt dem App-Menü jede Berührung, die es nach [SlotDragState.blocksMenuTouch] nicht annehmen darf (Schritt 16): Sie
 * wird vor dem Inhalt verbraucht, also startet kein Tippen eine App, kein langes Drücken öffnet ein zweites Popup und
 * nichts scrollt, auch nicht mit einem zweiten Finger. Der ziehende Finger bleibt beim Ziehen ([appHold]).
 */
internal fun Modifier.blockWhileHidden(state: SlotDragState<*>): Modifier = pointerInput(state) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change ->
                if (state.blocksMenuTouch(change.id)) change.consume()
            }
        }
    }
}

/**
 * Langes Drücken auf den belegten Platz [slot] öffnet sein Popup ([LauncherActions.openSlotMenu], Schritt 16) und hebt
 * das Symbol an (Haptik wie beim Startmenü). Bewegt sich der Finger danach über die Touch-Schwelle, schließt das Popup
 * und Ziehen verschiebt das Symbol ([HomeDrag]): Loslassen über einem anderen Platz verschiebt bzw. tauscht
 * ([LauncherActions.moveSlot]); ohne Ziehen bleibt das Popup nach dem Loslassen offen.
 *
 * Steht im Modifier hinter dem `clickable` des Platzes und bekommt die Berührungen deshalb vor ihm. Bis das lange Drücken
 * erkannt ist, verbraucht es nichts: Tippen bleibt beim `clickable`, Wischen nach oben bei der Fläche (die dann alles
 * verbraucht, das lange Drücken entfällt). Danach verbraucht es jede Bewegung und das Loslassen: Das `clickable` startet
 * die App nicht, und die Fläche öffnet weder App-Menü noch Startmenü. Beim Loslassen endet das Ziehen vor seiner Folge,
 * denn solange es läuft, nehmen die [actions] (die [HomeDragActions] der Startseite) nichts an. [position] liefert die
 * Lage des Knopfs, in dem die Berührung gemessen wird.
 *
 * Schritt 18 ([slots] ist die aktuelle Belegung): Eine App über einem Ordner losgelassen wandert in ihn
 * ([LauncherActions.moveIntoFolder]); steht der Finger mit einer App kurz still über einer anderen App, wird deren Platz
 * scharf ([SlotDragState.armed], Haptik), und Loslassen dort legt mit beiden einen Ordner an
 * ([LauncherActions.mergeIntoFolder]).
 */
internal fun Modifier.slotDrag(
    slot: HomeSlot,
    state: SlotDragState<HomeTile>,
    position: RowPosition,
    haptics: HapticFeedback,
    actions: LauncherActions,
    slots: () -> HomeSlots?,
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
        // Das Popup vor dem Anheben: Solange angehoben ist, nähmen die Aktionen es nicht an (auch nicht, wenn schon ein
        // anderer Finger zieht; dann öffnet es gar nicht).
        if (coordinates != null && lifted != null) actions.openSlotMenu(slot)
        if (coordinates == null || lifted == null || !state.start(lifted)) {
            // Zieht schon ein anderer Finger (oder der Knopf ist nicht gesetzt): Die Berührung bewirkt nichts, auch
            // kein Tippen beim Loslassen.
            consumeUntilUp(down.id)
            return@awaitEachGesture
        }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        var drag: HomeDrag = lifted
        val timer = HoldTimer(down.uptimeMillis)
        try {
            while (true) {
                // Steht der Finger still über einer anderen App, wird ihr Platz nach kurzer Zeit scharf (Schritt 18).
                val event = awaitHolding(
                    timer,
                    haptics,
                    canArm = { drag.dragging && HomeDrag.makesFolder(slots()?.get(slot), slots()?.get(it)) },
                    arm = state::arm,
                )
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val point = coordinates.localToRoot(change.position)
                val wasDragging = drag.dragging
                drag = drag.moveTo(point.x, point.y, viewConfiguration.touchSlop)
                // Ab hier wird gezogen: Das Popup schließt, das Symbol folgt dem Finger wie in Schritt 12.
                if (drag.dragging && !wasDragging) actions.closeSlotMenu()
                val target = state.slotAt(point)
                timer.moved(target, change.uptimeMillis)
                state.disarmUnless(target)
                if (change.pressed) {
                    change.consume()
                    state.update(drag)
                    continue
                }
                // Bricht das System die Berührung ab, kommt das Loslassen schon verbraucht an: dann ändert sich nichts.
                val drop = if (change.isConsumed) {
                    HomeDrop.None
                } else {
                    drag.release(target, slots() ?: HomeSlots.EMPTY, armed = target != null && state.armed == target)
                }
                change.consume()
                // Erst beenden, dann die Folge auslösen: Während des Ziehens nähmen die Aktionen sie nicht an.
                state.end(slot)
                state.disarmUnless(null)
                when (drop) {
                    // Nicht gezogen: Das Popup ist seit dem langen Drücken offen und bleibt es.
                    is HomeDrop.Menu, HomeDrop.None -> Unit
                    is HomeDrop.Move -> actions.moveSlot(drop.from, drop.to)
                    is HomeDrop.IntoFolder -> actions.moveIntoFolder(drop.from, drop.to)
                    is HomeDrop.NewFolder -> actions.mergeIntoFolder(drop.from, drop.to)
                }
                break
            }
        } finally {
            state.end(slot)
            state.disarmUnless(null)
        }
    }
}

/**
 * Aktionen der Startseite während des Ziehens (Schritt 12): Solange ein Symbol angehoben ist ([SlotDragState.active]),
 * öffnet nichts das Startmenü, das App-Menü oder das Menü eines Platzes, und nichts startet eine App, einen Termin, die
 * Uhr oder „Kalender freigeben“; das gilt für jede Berührung, auch einen zweiten Finger auf Uhrzeit, Terminzeilen oder
 * einem anderen Platz; ebenso öffnet kein zweites Popup ([openAppPopup]). Das Ziehen selbst endet vor seiner Folge
 * ([slotDrag]), die deshalb durchkommt. Verschieben zeigt
 * die neue Belegung sofort ([SlotDragState.moved] auf dem Stand [home]), ebenso Ablegen ([SlotDragState.placed],
 * Schritt 16; nur wenn es angenommen wurde) und das Wandern einer App in einen Ordner ([SlotDragState.cleared], Schritt
 * 18; ebenso nur wenn angenommen). Wählt die Startseite gerade einen Platz ([placing], „Auf die Startseite“),
 * bricht jede dieser Berührungen außerhalb der Plätze das Wählen ab, statt etwas zu öffnen; ebenso das Tippen auf eine
 * Verknüpfung (Schritt 17). Alles andere reicht es an [actions] weiter.
 */
internal class HomeDragActions(
    private val actions: LauncherActions,
    private val drag: SlotDragState<HomeTile>,
    private val placing: () -> Boolean,
    private val home: () -> HomeApps<HomeTile>?,
) : LauncherActions by actions {
    /** Führt [action] nur aus, solange kein Symbol angehoben ist. */
    private inline fun unlessDragging(action: () -> Unit) {
        if (!drag.active) action()
    }

    /** Wie [unlessDragging]; beim Wählen eines Platzes bricht es das Wählen ab, statt [action] auszuführen. */
    private inline fun unlessBusy(action: () -> Unit) = unlessDragging {
        if (placing()) actions.goHome() else action()
    }

    override fun openMenu() = unlessDragging { actions.openMenu() }

    override fun openHomeMenu() = unlessBusy { actions.openHomeMenu() }

    override fun openSlotMenu(slot: HomeSlot) = unlessBusy { actions.openSlotMenu(slot) }

    override fun openAppPopup(app: InstalledApp, anchor: Rect) = unlessDragging { actions.openAppPopup(app, anchor) }

    override fun launch(app: InstalledApp, bounds: android.graphics.Rect?) =
        unlessBusy { actions.launch(app, bounds) }

    override fun startShortcut(shortcut: AppShortcut, bounds: android.graphics.Rect?) =
        unlessBusy { actions.startShortcut(shortcut, bounds) }

    override fun openEvent(event: CalendarEvent) = unlessBusy { actions.openEvent(event) }

    override fun openClock() = unlessBusy { actions.openClock() }

    override fun allowCalendar() = unlessBusy { actions.allowCalendar() }

    override fun moveSlot(from: HomeSlot, to: HomeSlot) = unlessDragging {
        drag.moved(home(), from, to)
        actions.moveSlot(from, to)
    }

    // Eine App auf einem Ordner wandert in ihn (Schritt 18): Der Platz zeigt dann weiter den Ordner, keine Vorschau.
    override fun place(tile: HomeTile, slot: HomeSlot): Boolean {
        if (drag.active) return false
        val before = home()
        val intoFolder = before?.slots?.get(slot) is HomeItem.Folder
        return actions.place(tile, slot).also { placed -> if (placed && !intoFolder) drag.placed(before, slot, tile) }
    }

    override fun openFolder(id: String) = unlessBusy { actions.openFolder(id) }

    override fun moveIntoFolder(from: HomeSlot, to: HomeSlot): Boolean = clearedIf(from) { actions.moveIntoFolder(from, to) }

    override fun mergeIntoFolder(from: HomeSlot, to: HomeSlot): Boolean = clearedIf(from) { actions.mergeIntoFolder(from, to) }

    /**
     * Führt [action] aus, solange kein Symbol angehoben ist; zeigt [from] sofort leer ([SlotDragState.cleared]), nur wenn
     * sie angenommen wurde. Lehnt das ViewModel ab, kommt kein neuer Stand, der die Vorschau wieder ersetzte.
     */
    private inline fun clearedIf(from: HomeSlot, action: () -> Boolean): Boolean {
        if (drag.active) return false
        val before = home()
        return action().also { done -> if (done) drag.cleared(before, from) }
    }

    override fun placeAsFolder(tile: HomeTile, slot: HomeSlot): Boolean = !drag.active && actions.placeAsFolder(tile, slot)

    override fun takeOutOfFolder(id: String, app: InstalledApp, slot: HomeSlot, asFolder: Boolean): Boolean {
        if (drag.active) return false
        val before = home()
        val intoFolder = asFolder || before?.slots?.get(slot) is HomeItem.Folder
        return actions.takeOutOfFolder(id, app, slot, asFolder).also { placed ->
            if (placed && !intoFolder) drag.placed(before, slot, HomeTile.App(app))
        }
    }
}

/**
 * Langes Drücken auf eine App im App-Menü (Schritt 16, docs/architecture.md, „App-Menü“): öffnet ihr Popup, Ziehen legt
 * sie auf die Startseite ([appHold]); ebenso Ziehen einer Verknüpfung aus einem Popup (Schritt 17, [tileHold]). [actions]
 * sind die [HomeDragActions] der Startseite, damit das Ablegen sofort zu sehen ist; [menuOpen] sagt, ob das App-Menü
 * offen ist (nur dann blendet es beim Ziehen aus). Seit Schritt 18 ebenso eine App, die aus einem offenen Ordner der
 * Startseite gezogen wird ([startOutOfFolder]); [home] ist die Belegung der Plätze (über einer anderen App kurz gehalten
 * legt Loslassen einen Ordner an, [canMerge]).
 */
@Stable
class AppHold internal constructor(
    private val state: SlotDragState<HomeTile>,
    private val actions: LauncherActions,
    private val menuOpen: () -> Boolean,
    private val home: () -> HomeApps<HomeTile>?,
) {
    /** Öffnet das Popup von [app] an [anchor] (Lage der App in der Wurzel). */
    fun open(app: InstalledApp, anchor: Rect) = actions.openAppPopup(app, anchor)

    /** Platz unter [point] (Wurzel); `null` außerhalb aller Plätze. */
    fun slotAt(point: Offset): HomeSlot? = state.slotAt(point)

    /**
     * Der Finger [pointer] hat die Touch-Schwelle überschritten: [tile] hängt am Finger, ein offenes App-Menü blendet aus
     * und nimmt nur noch diesen Finger an. Bei einer App schließt ihr Popup; bei einer Verknüpfung bleibt es, denn ihre
     * Zeile darin misst die Berührung weiter (`LauncherScreen` blendet es so lange aus).
     */
    fun start(tile: HomeTile, drag: AppDrag, pointer: PointerId): Boolean {
        if (tile is HomeTile.App) actions.closeAppPopup()
        return state.startIncoming(tile, drag, pointer, hideMenu = menuOpen())
    }

    fun move(drag: AppDrag) = state.moveIncoming(drag)

    /**
     * Loslassen: legt [tile] auf [slot] (ein belegter Platz wird ersetzt, auf einem Ordner wandert eine App in ihn; ist
     * [slot] scharf, entsteht ein Ordner), ohne Platz ändert sich nichts; danach sind App-Menü und Popup zu. Erst endet das
     * Ziehen, sonst nähmen die Aktionen das Ablegen nicht an.
     */
    fun drop(tile: HomeTile, slot: HomeSlot?) {
        val armed = slot != null && state.armed == slot
        state.endIncoming()
        state.disarmUnless(null)
        if (slot != null) {
            if (armed) actions.placeAsFolder(tile, slot) else actions.place(tile, slot)
        }
        actions.goHome()
    }

    /** `true`, wenn [tile] über [slot] gehalten einen Ordner anlegen kann (zwei verschiedene Apps, Schritt 18). */
    fun canMerge(tile: HomeTile, slot: HomeSlot?): Boolean =
        slot != null && HomeDrag.makesFolder(tile.item, home()?.slots?.get(slot))

    /** [slot] wird scharf ([SlotDragState.armed]); `true`, wenn er es eben erst wurde. */
    fun arm(slot: HomeSlot?): Boolean = state.arm(slot)

    /** Nimmt die Schärfe zurück, wenn der Finger nicht mehr über diesem Platz steht. */
    fun disarmUnless(slot: HomeSlot?) = state.disarmUnless(slot)

    /**
     * Der Finger [pointer] hat [tile] aus der Fläche eines offenen Ordners der Startseite gezogen (Schritt 18): Ab hier
     * hängt die App über den Plätzen (die Fläche blendet `LauncherScreen` so lange aus).
     */
    fun startOutOfFolder(tile: HomeTile, drag: AppDrag, pointer: PointerId): Boolean =
        state.startIncoming(tile, drag, pointer, hideMenu = false)

    /**
     * Loslassen der aus dem Ordner [folder] gezogenen [app] über [slot]: Sie liegt danach dort und verlässt den Ordner
     * ([LauncherActions.takeOutOfFolder]); ohne Platz ändert sich nichts. Danach ist alles zu.
     */
    fun dropOutOfFolder(folder: String, app: InstalledApp, slot: HomeSlot?) {
        val armed = slot != null && state.armed == slot
        state.endIncoming()
        state.disarmUnless(null)
        if (slot != null) actions.takeOutOfFolder(folder, app, slot, asFolder = armed)
        actions.goHome()
    }

    /** Abbruch mitten im Ziehen (die Zeile verschwindet): nichts ändert sich, App-Menü und Popup schließen. */
    fun cancel() {
        if (state.incomingTile == null) return
        state.endIncoming()
        actions.goHome()
    }

    /** „Auf die Startseite“ an einer Verknüpfung im Popup (Aktion der Bedienungshilfen): Platz wählen für [tile]. */
    fun startPlacing(tile: HomeTile) = actions.startPlacing(tile)

    /** Das App-Menü ist ganz geschlossen ([SlotDragState.menuClosed]). */
    fun menuClosed() = state.menuClosed()
}

/**
 * Langes Drücken auf [app] im App-Menü ([hold]): öffnet das Popup an der App, Ziehen legt sie auf die Startseite
 * ([tileHold]).
 */
internal fun Modifier.appHold(app: InstalledApp, hold: AppHold, position: RowPosition, haptics: HapticFeedback): Modifier =
    tileHold(HomeTile.App(app), hold, position, haptics) { hold.open(app, it) }

/**
 * Langes Drücken auf [tile] (App im App-Menü, Verknüpfung im Popup): wartet die Zeit für langes Drücken ab, ohne etwas
 * zu verbrauchen (Tippen bleibt beim `clickable` dahinter, Scrollen bei der Liste), ruft dann [onLongPress] mit der Lage
 * der Zeile (bei einer App: ihr Popup öffnen; Haptik wie beim Ziehen) und verbraucht jede Bewegung und das Loslassen.
 * Über der Touch-Schwelle ([AppDrag]) hängt [tile] am Finger über der Startseite ([AppHold.start]); Loslassen über einem
 * Platz legt es dort ab, anderswo ändert sich nichts. Ein vom System abgebrochenes Ziehen ändert ebenso nichts.
 * [position] liefert die Lage der Zeile, in der die Berührung gemessen wird.
 */
internal fun Modifier.tileHold(
    tile: HomeTile,
    hold: AppHold,
    position: RowPosition,
    haptics: HapticFeedback,
    onLongPress: (Rect) -> Unit,
): Modifier = pointerInput(tile, hold) {
    awaitEachGesture {
        val down = awaitFirstDown()
        var ended = false
        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            waitForUpOrCancellation()
            ended = true
        }
        if (ended) return@awaitEachGesture
        val coordinates = position.coordinates?.takeIf { it.isAttached }
        if (coordinates == null) {
            consumeUntilUp(down.id)
            return@awaitEachGesture
        }
        val at = coordinates.localToRoot(currentEvent.changes.firstOrNull { it.id == down.id }?.position ?: down.position)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onLongPress(coordinates.boundsInRoot())
        var drag = AppDrag(at.x, at.y)
        var started = false
        val timer = HoldTimer(down.uptimeMillis)
        try {
            while (true) {
                // Über einer anderen App kurz still gehalten, wird ihr Platz scharf (Schritt 18): Loslassen legt einen Ordner an.
                val event = awaitHolding(timer, haptics, canArm = { started && hold.canMerge(tile, it) }, arm = hold::arm)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val point = coordinates.localToRoot(change.position)
                val wasDragging = drag.dragging
                drag = drag.moveTo(point.x, point.y, viewConfiguration.touchSlop)
                if (drag.dragging && !wasDragging) started = hold.start(tile, drag, down.id)
                if (started) {
                    timer.moved(hold.slotAt(point), change.uptimeMillis)
                    hold.disarmUnless(timer.slot)
                }
                if (change.pressed) {
                    change.consume()
                    if (started) hold.move(drag)
                    continue
                }
                // Bricht das System die Berührung ab, kommt das Loslassen schon verbraucht an: dann ändert sich nichts.
                val target = if (change.isConsumed) null else drag.release(hold.slotAt(point))
                change.consume()
                if (started) {
                    started = false
                    hold.drop(tile, target)
                }
                break
            }
        } finally {
            if (started) hold.cancel()
            hold.disarmUnless(null)
        }
    }
}

/**
 * Nächstes Ereignis eines Ziehens über die Plätze, mit der Haltezeit für „kurz halten“ (Schritt 18): Ruht der Finger lange
 * genug über einem Platz, der scharf werden kann ([canArm]), wird er scharf ([arm]; `true`, wenn er es eben erst wurde,
 * dann Haptik), auch wenn erst ein Ereignis zeigt, dass die Haltezeit um ist. Eine Schleife für alle drei Gesten (Platz,
 * App-Menü, offener Ordner; Review 18 R2), die Logik in [HoldTimer]; jedes Ereignis meldet der Aufrufer mit
 * [HoldTimer.moved].
 */
internal suspend fun AwaitPointerEventScope.awaitHolding(
    timer: HoldTimer,
    haptics: HapticFeedback,
    canArm: (HomeSlot) -> Boolean,
    arm: (HomeSlot) -> Boolean,
): PointerEvent {
    while (true) {
        when (val step = timer.next(canArm = timer.slot?.let(canArm) == true)) {
            HoldStep.Await -> return awaitPointerEvent()
            is HoldStep.Arm -> if (arm(step.slot)) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            is HoldStep.Wait -> {
                withTimeoutOrNull(step.millis) { awaitPointerEvent() }?.let { return it }
                timer.elapsed(step.millis)
            }
        }
    }
}

/** Verbraucht alles des Fingers [pointer] bis zum Loslassen. */
internal suspend fun AwaitPointerEventScope.consumeUntilUp(pointer: PointerId) {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == pointer } ?: return
        change.consume()
        if (!change.pressed) return
    }
}
