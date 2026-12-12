package de.axelcypher.atrium.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import de.axelcypher.atrium.R
import de.axelcypher.atrium.core.Area
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.RowDrag
import de.axelcypher.atrium.icons.AreaIconTarget
import de.axelcypher.atrium.icons.IconSource

/** Höhe einer Zeile im Abschnitt „Bereiche“; fest, damit das Ziehen in ganzen Zeilen rechnet (docs/design.md). */
private val AREA_ROW_HEIGHT = 56.dp

/** Rand oben und unten in der Liste, in dem das Ziehen sie mitscrollt, und wie weit sie dort höchstens je Bild scrollt. */
private val AUTO_SCROLL_EDGE = 56.dp
private val AUTO_SCROLL_STEP = 10.dp

/** Schlüssel des Listeneintrags mit den Zeilen; das Mitscrollen sucht darüber ihre Lage. */
private const val ROWS_KEY = "areas_rows"

/**
 * Was der Abschnitt „Bereiche“ der Einstellungsseite braucht (Schritt 14).
 *
 * @property ready die Bereiche sind gelesen; vorher steht nur die Überschrift da (nichts zu verwalten, was noch kommt)
 * @property workProfile es gibt ein Arbeitsprofil; nur dann steht „Geschäftlich“ in der Liste
 * @property areaIcons aufgelöste Symbole der Bereiche; ohne Eintrag das Kürzel
 */
data class AreaSettings(
    val areas: Areas,
    val ready: Boolean,
    val workProfile: Boolean,
    val areaIcons: Map<String, AreaIconTarget>,
    val icons: IconSource,
)

/**
 * Abschnitt „Bereiche“ der Einstellungsseite (Schritt 14, docs/architecture.md, „Einstellungen“), direkt nach „App-Menü“:
 * alle Bereiche in ihrer Reihenfolge (auch „Geschäftlich“, wenn es ein Arbeitsprofil gibt) mit Symbol oder Kürzel, Name
 * und Griff; langes Drücken auf den Griff und Ziehen ordnet um. Tippen öffnet das Menü des Bereichs ([AreaMenuItems]).
 * Darunter „Neuer Bereich …“. Die Dialoge zeigt [AreaDialogs] mit demselben [editor] außerhalb der Liste. Bis die
 * Bereiche gelesen sind ([AreaSettings.ready], Kaltstart), steht nur die Überschrift da. [list] ist der Zustand der
 * Seite, die beim Ziehen am Rand mitscrollt.
 */
internal fun LazyListScope.areaSettings(
    settings: AreaSettings,
    editor: AreaEditor,
    actions: LauncherActions,
    list: LazyListState,
) {
    item(key = "areas_heading") { SectionHeading(stringResource(R.string.settings_areas)) }
    if (!settings.ready) return
    item(key = ROWS_KEY) { AreaRows(settings, editor, actions, list) }
    item(key = "areas_new") { ActionRow(stringResource(R.string.area_new), onClick = { editor.creating = true }) }
}

/**
 * Die Zeilen der Bereiche. Beim Ziehen hält die Liste ihre eigene Reihenfolge ([RowDrag]): Die gezogene Zeile folgt dem
 * Finger und tauscht den Platz, sobald sie eine halbe Zeile über die Nachbarin hinaus ist. Beim Loslassen wird einmal
 * verschoben ([LauncherActions.moveArea] unter den gezeigten Zeilen); die erreichte Reihenfolge gilt, bis die geänderten
 * Bereiche ankommen, damit nichts zurückspringt. Steht die gezogene Zeile am oberen oder unteren Rand der Seite und liegen
 * dort noch Zeilen verborgen, scrollt [list] mit ([RowDrag.autoScroll]), und die Zeile bleibt unter dem Finger.
 */
@Composable
private fun AreaRows(settings: AreaSettings, editor: AreaEditor, actions: LauncherActions, list: LazyListState) {
    val rows = settings.areas.list.filter { it.id != Areas.WORK_ID || settings.workProfile }
    val ids = rows.map { it.id }
    var drag by remember { mutableStateOf<RowDrag?>(null) }
    var settled by remember { mutableStateOf<List<String>?>(null) }
    // Die gespeicherte Reihenfolge hat sich geändert (Verschieben angekommen): wieder sie zeigen.
    LaunchedEffect(ids) { settled = null }
    val order = (drag?.order ?: settled)?.takeIf { it.toSet() == ids.toSet() } ?: ids
    val currentIds by rememberUpdatedState(ids)
    val currentOrder by rememberUpdatedState(order)
    val density = LocalDensity.current
    val rowHeight = with(density) { AREA_ROW_HEIGHT.toPx() }
    val haptics = LocalHapticFeedback.current
    val byId = rows.associateBy { it.id }

    val dragging = drag != null
    LaunchedEffect(dragging, rowHeight) {
        if (!dragging) return@LaunchedEffect
        val edge = with(density) { AUTO_SCROLL_EDGE.toPx() }
        val step = with(density) { AUTO_SCROLL_STEP.toPx() }
        // Je Bild einmal: Lage der Zeilen in der Seite, dann so weit scrollen, wie RowDrag sagt; die Zeile rückt um das
        // Gescrollte nach, damit sie unter dem Finger bleibt. Endet mit dem Ziehen (drag wird null, der Effekt bricht ab).
        while (true) {
            withFrameNanos { }
            val current = drag ?: break
            val info = list.layoutInfo
            val block = info.visibleItemsInfo.firstOrNull { it.key == ROWS_KEY } ?: continue
            val by = current.autoScroll(
                top = block.offset.toFloat(),
                rowHeight = rowHeight,
                viewStart = info.viewportStartOffset.toFloat(),
                viewEnd = info.viewportEndOffset.toFloat(),
                edge = edge,
                maxStep = step,
            )
            if (by == 0f) continue
            val scrolled = list.scrollBy(by)
            if (scrolled != 0f) drag = drag?.moveBy(scrolled, rowHeight)
        }
    }

    fun finish() {
        val done = drag ?: return
        drag = null
        val steps = done.steps(currentIds)
        if (steps != 0 && actions.moveArea(done.dragged, currentIds, steps)) settled = done.order
    }

    Column {
        order.forEachIndexed { index, id ->
            val area = byId[id] ?: return@forEachIndexed
            key(id) {
                AreaRow(
                    area = area,
                    settings = settings,
                    editor = editor,
                    actions = actions,
                    dragging = drag?.dragged == id,
                    offset = { drag?.takeIf { it.dragged == id }?.offset ?: 0f },
                    moveUp = if (index > 0) ({ actions.moveArea(id, currentIds, -1) }) else null,
                    moveDown = if (index < order.lastIndex) ({ actions.moveArea(id, currentIds, 1) }) else null,
                    handleKey = rowHeight,
                    onHandle = {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                drag = RowDrag(currentOrder, id)
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                drag = drag?.moveBy(amount.y, rowHeight)
                            },
                            onDragEnd = ::finish,
                            // Abgebrochen: nichts speichern, die Zeile springt zurück.
                            onDragCancel = { drag = null },
                        )
                    },
                )
            }
        }
    }
}

/**
 * Eine Zeile eines Bereichs, 56 dp hoch: Kachel mit Symbol oder Kürzel ([AreaTile]), Name (bei „Geschäftlich“ darunter
 * „Arbeitsprofil“) und rechts der Griff. Gezogen liegt sie über den anderen, um [offset] verschoben und hell hinterlegt.
 * Für Bedienungshilfen ein Knopf „Bereich bearbeiten“ mit den Aktionen [moveUp] und [moveDown] statt des Ziehens; der
 * Griff selbst ist stumm. [onHandle] nimmt die Gesten des Griffs; neu gestartet wird es nur mit einem anderen Bereich oder
 * [handleKey] (Zeilenhöhe), nicht bei jedem neuen Zeichnen während des Ziehens.
 */
@Composable
private fun AreaRow(
    area: Area,
    settings: AreaSettings,
    editor: AreaEditor,
    actions: LauncherActions,
    dragging: Boolean,
    offset: () -> Float,
    moveUp: (() -> Boolean)?,
    moveDown: (() -> Boolean)?,
    handleKey: Any,
    onHandle: suspend PointerInputScope.() -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val editLabel = stringResource(R.string.area_edit)
    val upLabel = stringResource(R.string.area_move_up)
    val downLabel = stringResource(R.string.area_move_down)
    val moves = listOfNotNull(
        moveUp?.let { CustomAccessibilityAction(upLabel, it) },
        moveDown?.let { CustomAccessibilityAction(downLabel, it) },
    )
    Box(
        Modifier
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { translationY = offset() },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(AREA_ROW_HEIGHT)
                .padding(horizontal = 8.dp)
                .background(if (dragging) AtriumColors.RailSelected else Color.Transparent, RoundedCornerShape(14.dp))
                .clickable(onClickLabel = editLabel, role = Role.Button) { menuOpen = true }
                .semantics { customActions = moves }
                .padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AreaTile(area.name, settings.areaIcons[area.id], settings.icons)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(area.name, color = AtriumColors.Text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (area.id == Areas.WORK_ID) {
                    Text(stringResource(R.string.work_profile), color = AtriumColors.TextDim, fontSize = 13.sp, maxLines = 1)
                }
            }
            Box(
                Modifier.size(48.dp).pointerInput(area.id, handleKey, block = onHandle).clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                DragHandle()
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            AreaMenuItems(area, settings.areas, editor, actions, shown = null) { menuOpen = false }
        }
    }
}

/** Griff zum Ziehen: drei waagerechte Linien, 18 × 12, gedämpft. */
@Composable
private fun DragHandle() {
    Canvas(Modifier.size(width = 18.dp, height = 12.dp)) {
        val stroke = 1.6.dp.toPx()
        listOf(0.1f, 0.5f, 0.9f).forEach { y ->
            drawLine(
                AtriumColors.TextDim,
                Offset(0f, size.height * y),
                Offset(size.width, size.height * y),
                stroke,
                StrokeCap.Round,
            )
        }
    }
}
