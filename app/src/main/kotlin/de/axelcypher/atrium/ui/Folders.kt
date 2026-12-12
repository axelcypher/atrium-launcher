package de.axelcypher.atrium.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.HomeTile
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AppDrag
import de.axelcypher.atrium.core.AppFolder
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.DropHover
import de.axelcypher.atrium.core.FolderError
import de.axelcypher.atrium.core.Folders
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.MenuItem
import de.axelcypher.atrium.core.NotificationDots
import de.axelcypher.atrium.core.ProfileKind
import de.axelcypher.atrium.folders.FolderDialog
import de.axelcypher.atrium.folders.FolderView
import de.axelcypher.atrium.icons.IconSource
import kotlin.math.roundToInt

/** Kantenlänge eines kleinen Symbols im Ordner-Symbol im Verhältnis zur Kachel (docs/design.md). */
private const val MINI_FRACTION = 0.34f

/** Abstand zwischen den kleinen Symbolen im Verhältnis zur Kachel. */
private const val MINI_GAP_FRACTION = 0.08f

/** Ecken der Kachel eines Ordners im Verhältnis zu ihrer Kantenlänge. */
private const val FOLDER_CORNER_FRACTION = 0.3f

/** Spalten im Raster eines offenen Ordners (docs/design.md). */
private const val SHEET_COLUMNS = 4

/** Höchsthöhe des Rasters eines offenen Ordners; darüber scrollt es. */
private val SHEET_GRID_MAX_HEIGHT = 420.dp

/**
 * Symbol eines Ordners (Schritt 18, docs/design.md): Kachel [size] groß (Weiß 16 %, Ecken 30 %), darauf die Symbole der
 * ersten bis zu vier [apps] klein im Raster 2×2, oben links beginnend; pausierte Apps darin 40 % deckend. [dot]: Eine
 * seiner Apps hat Benachrichtigungen, Punkt wie bei einer App. Im App-Menü und auf der Startseite gleich.
 */
@Composable
internal fun FolderIcon(apps: List<InstalledApp>, icons: IconSource, size: Dp, dot: Boolean) {
    val mini = size * MINI_FRACTION
    val gap = size * MINI_GAP_FRACTION
    Box {
        Box(
            Modifier.size(size).background(AtriumColors.FolderTile, RoundedCornerShape(size * FOLDER_CORNER_FRACTION)),
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                repeat(2) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        repeat(2) { column ->
                            val app = apps.getOrNull(row * 2 + column)
                            if (app == null) Spacer(Modifier.size(mini)) else MiniIcon(app, icons, mini)
                        }
                    }
                }
            }
        }
        if (dot) NotificationDot(size, Modifier.align(Alignment.TopEnd))
    }
}

/** Kleines Symbol einer App im Ordner-Symbol ([iconLook]); pausiert 40 % deckend. */
@Composable
private fun MiniIcon(app: InstalledApp, icons: IconSource, size: Dp) {
    Box(if (app.paused) Modifier.alpha(PAUSED_ICON_ALPHA) else Modifier) {
        when (val look = iconLook(app, icons)) {
            is IconLook.Ready -> Image(
                remember(look.bitmap) { look.bitmap.asImageBitmap() },
                contentDescription = null,
                modifier = Modifier.size(size),
            )
            IconLook.Missing -> MonogramTile(app.entry.label, size)
            IconLook.Loading -> Spacer(Modifier.size(size))
        }
    }
}

/** Name eines Ordners für Bedienungshilfen: „Name, Ordner mit N Apps“. */
@Composable
internal fun folderDescription(name: String, count: Int): String =
    "$name, ${pluralStringResource(R.plurals.folder_app_count, count, count)}"

/** Einträge im Menü eines Ordners (langes Drücken, im App-Menü und auf der Startseite): „Umbenennen …“, „Auflösen“. */
@Composable
internal fun FolderMenuItems(id: String, actions: LauncherActions, dismiss: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.folder_rename)) },
        onClick = {
            dismiss()
            actions.openFolderRename(id)
        },
    )
    DropdownMenuItem(
        text = { Text(stringResource(R.string.folder_dissolve)) },
        onClick = {
            dismiss()
            actions.dissolveFolder(id)
        },
    )
}

/**
 * Ein Ordner im App-Menü ([item], Schritt 18): Tippen öffnet ihn ([LauncherActions.openFolder]), langes Drücken öffnet
 * sein Menü ([FolderMenuItems]). Für Bedienungshilfen „Name, Ordner mit N Apps“ mit dem Zustand wie bei Apps (pausiert,
 * wenn alle Apps pausiert sind; neue Benachrichtigungen, wenn eine einen Punkt hat).
 */
@Composable
private fun FolderTarget(
    item: MenuItem.Folder<InstalledApp>,
    dot: Boolean,
    actions: LauncherActions,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val description = folderDescription(item.folder.name, item.apps.size)
    val state = appState(paused = item.apps.all { it.paused }, dot = dot)
    Box(modifier) {
        Box(
            Modifier
                .combinedClickable(
                    onClickLabel = stringResource(R.string.folder_open),
                    onLongClickLabel = stringResource(R.string.folder_edit),
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        expanded = true
                    },
                    onClick = { actions.openFolder(item.folder.id) },
                )
                .semantics {
                    contentDescription = description
                    if (state != null) stateDescription = state
                },
        ) {
            Box(Modifier.clearAndSetSemantics {}) { content() }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FolderMenuItems(item.folder.id, actions) { expanded = false }
        }
    }
}

/** Ein Ordner als Kachel im Raster des Akkordeons, wie eine App: Symbol ([FolderIcon]) über dem Namen. */
@Composable
internal fun FolderTile(
    item: MenuItem.Folder<InstalledApp>,
    icons: IconSource,
    dots: NotificationDots,
    actions: LauncherActions,
    modifier: Modifier = Modifier,
) {
    val dot = item.apps.any { dots.hasDot(it.entry.key) }
    FolderTarget(item, dot, actions, modifier) {
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            FolderIcon(item.apps, icons, ICON_SIZE, dot)
            Spacer(Modifier.height(6.dp))
            Text(
                item.folder.name,
                color = AtriumColors.GridLabel,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Ein Ordner als Zeile (A–Z 40 dp, Leiste 44 dp), wie eine App-Zeile: Symbol ([FolderIcon]), Name und rechts außen
 * [trailing] (der Bereich in A–Z).
 */
@Composable
internal fun FolderRow(
    item: MenuItem.Folder<InstalledApp>,
    icons: IconSource,
    dots: NotificationDots,
    actions: LauncherActions,
    height: Dp,
    nameSize: TextUnit,
    trailing: String? = null,
) {
    val dot = item.apps.any { dots.hasDot(it.entry.key) }
    FolderTarget(item, dot, actions, Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(height).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FolderIcon(item.apps, icons, SMALL_ICON_SIZE, dot)
            Spacer(Modifier.width(12.dp))
            Text(
                item.folder.name,
                color = AtriumColors.Text,
                fontSize = nameSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            trailing?.let {
                Text(
                    it,
                    color = AtriumColors.TextDim,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp).widthIn(max = 120.dp),
                )
            }
        }
    }
}

/**
 * Was „In Ordner …“ im Popup einer App anbietet (Schritt 18): [folders] desselben Orts (der, in dem sie steht, mit Haken:
 * [current]), „Neuer Ordner …“ ([canCreate]) und „Aus Ordner entfernen“, wenn das Popup aus dem offenen Ordner [openIn]
 * kommt. [home]: Das Popup gehört zur Startseite (Platz oder Ordner dort); dann fehlen die Einträge des App-Menüs.
 */
internal data class FolderChoice(
    val folders: List<AppFolder>,
    val current: String?,
    val openIn: String?,
    val canCreate: Boolean,
    val home: Boolean,
) {
    /** „In Ordner …“ hat etwas anzubieten: einen anderen Ordner oder „Neuer Ordner …“. */
    val offered: Boolean get() = canCreate || folders.any { it.id != current }

    companion object {
        /**
         * Angebot für [app]: auf dem Platz [slot] oder in einem offenen Ordner der Startseite ([openIn]) die Ordner der
         * Startseite („Neuer Ordner …“ nur auf einem Platz, der Ordner entsteht dort); im App-Menü die Ordner im Bereich
         * der App.
         */
        fun of(app: InstalledApp, slot: HomeSlot?, openIn: String?, folders: Folders, areas: Areas): FolderChoice {
            val open = openIn?.let(folders::find)
            if (slot != null || open?.inMenu == false) {
                return FolderChoice(folders.home, current = open?.id, openIn = open?.id, canCreate = slot != null, home = true)
            }
            val area = if (app.entry.profile == ProfileKind.WORK) Areas.WORK_ID else areas.areaOf(app.entry.key).id
            val inArea = folders.inArea(area, areas)
            val current = folders.menuFolderOf(app.entry.key)?.id?.takeIf { id -> inArea.any { it.id == id } }
            return FolderChoice(inArea, current, openIn = open?.id, canCreate = true, home = false)
        }
    }
}

/**
 * Auswahl unter „In Ordner …“ im Popup von [app]: die Ordner aus [choice] (der aktuelle mit Haken) und, wenn möglich,
 * „Neuer Ordner …“. Wählen legt die App in den Ordner ([LauncherActions.moveToFolder]); aus dem Popup des Platzes [slot]
 * wird der Platz dabei leer.
 */
@Composable
internal fun FolderChoiceItems(
    app: InstalledApp,
    choice: FolderChoice,
    slot: HomeSlot?,
    actions: LauncherActions,
    dismiss: () -> Unit,
) {
    val currentLabel = stringResource(R.string.folder_current)
    choice.folders.forEach { folder ->
        DropdownMenuItem(
            text = { Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = if (folder.id == choice.current) {
                { Text("✓", modifier = Modifier.semantics { contentDescription = currentLabel }) }
            } else {
                null
            },
            onClick = {
                dismiss()
                if (folder.id != choice.current) actions.moveToFolder(app, folder.id, slot)
            },
        )
    }
    if (choice.canCreate) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.folder_new)) },
            onClick = {
                dismiss()
                actions.openNewFolder(app, slot)
            },
        )
    }
}

/**
 * Dialog „Neuer Ordner“ („Anlegen“ legt ihn mit der App an) bzw. „Ordner umbenennen“ (vorbelegt), wie bei Bereichen: Ein
 * ungültiger Name bleibt im Dialog stehen, mit dem Grund darunter.
 */
@Composable
internal fun FolderNameDialog(dialog: FolderDialog, actions: LauncherActions) {
    when (dialog) {
        is FolderDialog.New -> NameDialog(
            title = stringResource(R.string.folder_new_title),
            confirm = stringResource(R.string.area_create),
            initial = "",
            onConfirm = { actions.createFolder(dialog.app, it, dialog.slot) },
            errorText = { folderErrorText(it) },
            onDismiss = actions::closeFolderDialog,
            stateKey = dialog,
        )
        is FolderDialog.Rename -> NameDialog(
            title = stringResource(R.string.folder_rename_title),
            confirm = stringResource(R.string.area_rename_confirm),
            initial = dialog.name,
            onConfirm = { actions.renameFolder(dialog.id, it) },
            errorText = { folderErrorText(it) },
            onDismiss = actions::closeFolderDialog,
            stateKey = dialog,
        )
    }
}

@Composable
private fun folderErrorText(error: FolderError): String = when (error) {
    FolderError.EMPTY_NAME -> stringResource(R.string.area_error_empty)
    FolderError.NAME_TOO_LONG ->
        pluralStringResource(R.plurals.area_error_too_long, Folders.MAX_NAME_LENGTH, Folders.MAX_NAME_LENGTH)
    FolderError.UNKNOWN_FOLDER -> stringResource(R.string.folder_error_gone)
    FolderError.NO_APPS -> stringResource(R.string.folder_error_other)
}

/**
 * Ziehen im offenen Ordner (Schritt 18): welche App gezogen wird ([app]) und wo der Finger ist ([point], Wurzel), die Lage
 * der Zellen und der Fläche. Die Zelle unter dem Finger ist das Ziel ([target]).
 */
@Stable
internal class FolderDrag {
    private val cells = HashMap<AppKey, Pair<InstalledApp, Rect>>()

    /** Lage der Fläche des Ordners in der Wurzel; außerhalb heißt „aus dem Ordner gezogen“. */
    var sheet: Rect? = null
        private set

    var app: InstalledApp? by mutableStateOf(null)
        private set

    var point: Offset? by mutableStateOf(null)
        private set

    /** App der Zelle unter dem Finger (auch die gezogene selbst); `null` außerhalb aller Zellen. */
    val target: InstalledApp? by derivedStateOf { point?.let(::cellAt) }

    fun placeCell(app: InstalledApp, coordinates: LayoutCoordinates) {
        cells[app.entry.key] = app to coordinates.boundsInRoot()
    }

    fun forgetCell(key: AppKey) {
        cells.remove(key)
    }

    fun placeSheet(coordinates: LayoutCoordinates) {
        sheet = coordinates.boundsInRoot()
    }

    /** `true`, wenn [point] auf der Fläche des Ordners liegt. */
    fun inSheet(point: Offset): Boolean = sheet?.contains(point) == true

    fun cellAt(point: Offset): InstalledApp? = cells.values.firstOrNull { it.second.contains(point) }?.first

    fun start(app: InstalledApp, point: Offset) {
        this.app = app
        this.point = point
    }

    fun move(point: Offset) {
        if (app != null) this.point = point
    }

    fun end() {
        app = null
        point = null
    }
}

/**
 * Ein offener Ordner (Schritt 18, docs/design.md): Fläche über dem Inhalt (`AtriumColors.Sheet`, Ecken 24 dp) mittig
 * auf abgedunkeltem Grund, oben sein Name, darunter seine Apps im Raster mit vier Spalten (scrollt bei vielen). Tippen
 * daneben schließt ihn. In einer Zelle startet Tippen die App, langes Drücken öffnet ihr Popup (mit „Aus Ordner
 * entfernen“), Ziehen danach schließt das Popup: Loslassen über einer anderen App ordnet um ([LauncherActions.moveInFolder]);
 * aus der Fläche gezogen verlässt die App im App-Menü den Ordner, auf der Startseite ([FolderView.slot]) hängt sie dann
 * über den Plätzen und landet auf dem Platz, über dem der Finger losgelassen wird ([AppHold.dropOutOfFolder]).
 */
@Composable
internal fun FolderSheet(
    view: FolderView,
    icons: IconSource,
    dots: NotificationDots,
    actions: LauncherActions,
    hold: AppHold,
    modifier: Modifier = Modifier,
) {
    val drag = remember { FolderDrag() }
    val closeLabel = stringResource(R.string.folder_close)
    Box(
        modifier
            .fillMaxSize()
            .background(AtriumColors.DialogScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = closeLabel,
                onClick = actions::closeFolder,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .onGloballyPositioned { drag.placeSheet(it) }
                .background(AtriumColors.Sheet, RoundedCornerShape(24.dp))
                // Tippen auf die Fläche selbst schließt nicht.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(top = 18.dp, bottom = 12.dp),
        ) {
            Text(
                view.folder.name,
                color = AtriumColors.Text,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 12.dp).semantics { heading() },
            )
            Column(Modifier.heightIn(max = SHEET_GRID_MAX_HEIGHT).verticalScroll(rememberScrollState())) {
                view.apps.chunked(SHEET_COLUMNS).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        row.forEach { app -> FolderCell(app, view, icons, dots, drag, actions, hold, Modifier.weight(1f)) }
                        repeat(SHEET_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        DraggedIcon(drag, icons, dots)
    }
}

/**
 * Eine App im offenen Ordner: Symbol über dem Namen wie im Akkordeon. Die gezogene App lässt ihre Zelle frei, die Zelle
 * unter dem Finger ist hervorgehoben.
 */
@Composable
private fun FolderCell(
    app: InstalledApp,
    view: FolderView,
    icons: IconSource,
    dots: NotificationDots,
    drag: FolderDrag,
    actions: LauncherActions,
    hold: AppHold,
    modifier: Modifier,
) {
    val position = remember { RowPosition() }
    val haptics = LocalHapticFeedback.current
    val dot = dots.hasDot(app.entry.key)
    val state = appState(paused = app.paused, dot = dot)
    val holdLabel = stringResource(R.string.app_menu_open)
    val label = appLabel(app)
    val lifted = drag.app == app
    val highlighted = drag.app != null && !lifted && drag.target == app
    DisposableEffect(app.entry.key) { onDispose { drag.forgetCell(app.entry.key) } }
    Box(
        modifier
            .onGloballyPositioned {
                position.coordinates = it
                drag.placeCell(app, it)
            }
            .then(if (highlighted) Modifier.background(AtriumColors.RailSelected, RoundedCornerShape(14.dp)) else Modifier)
            .clickable { actions.launch(app, position.screenBounds()) }
            .folderHold(app, view, drag, hold, position, haptics, actions)
            .semantics {
                contentDescription = label
                if (state != null) stateDescription = state
                onLongClick(label = holdLabel) {
                    val bounds = position.rootBounds() ?: return@onLongClick false
                    actions.openAppPopup(app, bounds)
                    true
                }
            },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 6.dp).clearAndSetSemantics {}.alpha(if (lifted) 0f else 1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIcon(app, icons, ICON_SIZE, dot)
            Spacer(Modifier.height(6.dp))
            Text(
                app.entry.label,
                color = if (app.paused) AtriumColors.TextDim else AtriumColors.GridLabel,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Die im offenen Ordner gezogene App: ihr Symbol mittig unter dem Finger, für Bedienungshilfen stumm. */
@Composable
private fun BoxScope.DraggedIcon(drag: FolderDrag, icons: IconSource, dots: NotificationDots) {
    val app = drag.app ?: return
    val half = with(LocalDensity.current) { (ICON_SIZE / 2).toPx() }
    Box(
        Modifier
            .align(Alignment.TopStart)
            .offset {
                val point = drag.point ?: return@offset IntOffset.Zero
                IntOffset((point.x - half).roundToInt(), (point.y - half).roundToInt())
            }
            .clearAndSetSemantics {},
    ) {
        AppIcon(app, icons, ICON_SIZE, dots.hasDot(app.entry.key))
    }
}

/**
 * Langes Drücken auf [app] im offenen Ordner [view]: wie [tileHold] wartet es, ohne etwas zu verbrauchen (Tippen bleibt
 * beim `clickable`), öffnet dann das Popup der App und verbraucht alles Weitere. Über der Touch-Schwelle schließt das
 * Popup und die App folgt dem Finger ([FolderDrag]). Loslassen über einer anderen App ordnet um; außerhalb der Fläche
 * nimmt es sie im App-Menü aus dem Ordner. Auf der Startseite hängt sie, sobald der Finger die Fläche verlässt, über den
 * Plätzen ([AppHold.startOutOfFolder]; die Fläche ist dann ausgeblendet): Loslassen über einem Platz legt sie dort ab,
 * über einer anderen App kurz gehalten mit ihr in einen neuen Ordner. Ein vom System abgebrochenes Ziehen ändert nichts.
 */
private fun Modifier.folderHold(
    app: InstalledApp,
    view: FolderView,
    drag: FolderDrag,
    hold: AppHold,
    position: RowPosition,
    haptics: HapticFeedback,
    actions: LauncherActions,
): Modifier = pointerInput(app, view.folder.id, view.slot, drag, hold) {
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
        actions.openAppPopup(app, coordinates.boundsInRoot())
        val tile = HomeTile.App(app)
        var gesture = AppDrag(at.x, at.y)
        var inside = false
        var out = false
        var hover = DropHover()
        var last = down.uptimeMillis
        try {
            while (true) {
                // Über den Plätzen: Steht der Finger still über einer anderen App, meldet sich nach kurzer Zeit der Ordner.
                val wait = if (out) hover.remaining(last)?.takeIf { it > 0 && hold.canMerge(tile, hover.slot) } else null
                val event = if (wait != null) withTimeoutOrNull(wait) { awaitPointerEvent() } else awaitPointerEvent()
                if (event == null) {
                    if (hold.arm(hover.slot)) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    last += wait ?: 0L
                    continue
                }
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                last = change.uptimeMillis
                val point = coordinates.localToRoot(change.position)
                val wasDragging = gesture.dragging
                gesture = gesture.moveTo(point.x, point.y, viewConfiguration.touchSlop)
                if (gesture.dragging && !wasDragging) {
                    actions.closeAppPopup()
                    drag.start(app, point)
                    inside = true
                }
                if (inside && view.slot != null && !drag.inSheet(point) && hold.startOutOfFolder(tile, gesture, down.id)) {
                    inside = false
                    out = true
                    drag.end()
                }
                if (out) {
                    hover = hover.at(hold.slotAt(point), change.uptimeMillis)
                    hold.disarmUnless(hover.slot)
                }
                if (change.pressed) {
                    change.consume()
                    if (out) hold.move(gesture) else if (inside) drag.move(point)
                    continue
                }
                // Bricht das System die Berührung ab, kommt das Loslassen schon verbraucht an: dann ändert sich nichts.
                val cancelled = change.isConsumed
                change.consume()
                if (out) {
                    out = false
                    val slot = if (cancelled) null else gesture.release(hold.slotAt(point))
                    hold.dropOutOfFolder(view.folder.id, app, slot)
                } else if (inside) {
                    inside = false
                    val target = drag.cellAt(point)
                    val inSheet = drag.inSheet(point)
                    drag.end()
                    if (!cancelled) {
                        if (target != null && target != app) {
                            actions.moveInFolder(view.folder.id, app, target)
                        } else if (!inSheet && view.slot == null) {
                            actions.removeFromFolder(view.folder.id, app)
                        }
                    }
                }
                break
            }
        } finally {
            drag.end()
            if (out) hold.cancel()
            hold.disarmUnless(null)
        }
    }
}
