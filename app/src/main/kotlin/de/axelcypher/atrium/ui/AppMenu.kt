package de.axelcypher.atrium.ui

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AreaError
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.MenuContent
import de.axelcypher.atrium.core.Monogram
import de.axelcypher.atrium.core.ProfileKind
import de.axelcypher.atrium.icons.IconSource

/** Ab dieser Zugstrecke nach unten am Listenanfang schließt das App-Menü. */
private val PULL_TO_CLOSE = 96.dp

/** Kantenlänge der Symbole im App-Menü (docs/design.md). */
private val ICON_SIZE = 40.dp

/** Deckkraft der Symbole pausierter Apps (docs/design.md). */
private const val PAUSED_ICON_ALPHA = 0.4f

private const val CONTENT_HEADING = "heading"
private const val CONTENT_APP = "app"

/**
 * App-Menü (Schritte 01–03): Suche oben, darunter die Apps mit Symbol, ohne Suche nach Bereichen geordnet (eine
 * Überschrift je Bereich), mit Suche nach Treffergüte ohne Überschriften. Die Layouts 1b, 1c und 4c folgen in
 * Schritt 04 (docs/plan.md).
 *
 * Langes Drücken auf eine App: „App-Info“, „Bereich …“ (nicht für Apps aus „Geschäftlich“) und „Verstecken“.
 * Schließen: Zurück, Home-Taste oder am Listenanfang nach unten ziehen.
 */
@Composable
fun AppMenu(
    content: MenuContent<InstalledApp>,
    areas: Areas,
    icons: IconSource,
    query: String,
    actions: LauncherActions,
    modifier: Modifier = Modifier,
) {
    val current by rememberUpdatedState(actions)
    // Erst leeren, wenn das Menü ganz ausgeblendet ist: sonst springt die Liste während der Animation.
    DisposableEffect(Unit) { onDispose { current.setQuery("") } }
    val pullToClose = rememberPullToClose(actions::goHome)
    // App, für die gerade ein Bereich angelegt wird; der Dialog hängt am Menü, nicht an der (wegscrollbaren) Zeile.
    var newAreaFor by remember { mutableStateOf<InstalledApp?>(null) }

    Column(
        modifier
            .fillMaxSize()
            .background(AtriumColors.MenuScrim)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TextInput(
            value = query,
            onValueChange = actions::setQuery,
            hint = stringResource(R.string.search_hint),
            imeAction = ImeAction.Go,
            // Enter startet den besten Treffer, aber nur bei echter Suche (sonst wäre es irgendeine App).
            onImeAction = actions::launchBestMatch,
            clearable = true,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        if (content is MenuContent.Results && content.apps.isEmpty() && query.isNotBlank()) {
            Text(
                stringResource(R.string.no_results),
                color = AtriumColors.TextDim,
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
        val row: @Composable (InstalledApp) -> Unit = { app ->
            AppRow(app, icons, onLaunch = actions::launch) { dismiss ->
                AppActions(app, areas, actions, onNewArea = { newAreaFor = it }, dismiss = dismiss)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(pullToClose),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            when (content) {
                // Suche: nur Treffer, keine Überschriften.
                is MenuContent.Results ->
                    items(content.apps, key = { it.entry.key.toString() }, contentType = { CONTENT_APP }) { row(it) }
                is MenuContent.Sections -> content.sections.forEach { section ->
                    item(key = section.key, contentType = CONTENT_HEADING) { SectionHeading(section.title) }
                    items(section.apps, key = { it.entry.key.toString() }, contentType = { CONTENT_APP }) { row(it) }
                }
            }
        }
    }

    newAreaFor?.let { app ->
        NewAreaDialog(
            onCreate = { name -> actions.createArea(app, name) },
            onDismiss = { newAreaFor = null },
        )
    }
}

/**
 * Schließt über [onClose], wenn am Listenanfang weiter nach unten gezogen wird (App-Menü, versteckte Apps). Für
 * `Modifier.nestedScroll` der Liste.
 */
@Composable
internal fun rememberPullToClose(onClose: () -> Unit): NestedScrollConnection {
    val close by rememberUpdatedState(onClose)
    val pullPx = with(LocalDensity.current) { PULL_TO_CLOSE.toPx() }
    return remember(pullPx) {
        object : NestedScrollConnection {
            private var pulled = 0f

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Nur was die Liste nicht mehr verbrauchen konnte, zählt: also Ziehen nach unten am Anfang.
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    pulled += available.y
                    if (pulled >= pullPx) {
                        pulled = 0f
                        close()
                    }
                } else if (consumed.y != 0f || available.y < 0f) {
                    pulled = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                pulled = 0f
                return Velocity.Zero
            }
        }
    }
}

/** Eingabefeld im Stil der Entwürfe (Suchfeld, Name eines Bereichs). */
@Composable
private fun TextInput(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier,
    clearable: Boolean = false,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    fieldModifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(AtriumColors.Field, RoundedCornerShape(14.dp))
            .border(1.dp, AtriumColors.FieldBorder, RoundedCornerShape(14.dp))
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(hint, color = AtriumColors.TextDim, fontSize = 16.sp)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = AtriumColors.Text, fontSize = 16.sp),
                cursorBrush = SolidColor(AtriumColors.Text),
                keyboardOptions = KeyboardOptions(capitalization = capitalization, imeAction = imeAction),
                keyboardActions = KeyboardActions(onGo = { onImeAction() }, onDone = { onImeAction() }),
                modifier = fieldModifier.fillMaxWidth().semantics { contentDescription = hint },
            )
        }
        if (clearable && value.isNotEmpty()) {
            val clear = stringResource(R.string.search_clear)
            TextButton(onClick = { onValueChange("") }, modifier = Modifier.semantics { contentDescription = clear }) {
                Text("✕", color = AtriumColors.TextDim, fontSize = 16.sp)
            }
        }
    }
}

/** Überschrift eines Bereichs: schlicht, gedämpft; die Layouts aus Schritt 04 ersetzen sie. */
@Composable
private fun SectionHeading(title: String) {
    Text(
        title,
        color = AtriumColors.TextDim,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

/**
 * Menü einer App nach langem Drücken: „App-Info“, „Bereich …“ und „Verstecken“. „Bereich …“ zeigt an derselben
 * Stelle die Bereiche (der aktuelle mit Haken) und „Neuer Bereich …“; für Apps aus dem Arbeitsprofil entfällt es,
 * sie stehen immer in „Geschäftlich“.
 */
@Composable
private fun AppActions(
    app: InstalledApp,
    areas: Areas,
    actions: LauncherActions,
    onNewArea: (InstalledApp) -> Unit,
    dismiss: () -> Unit,
) {
    // Lebt nur, solange das Menü offen ist: Beim nächsten Öffnen beginnt es wieder vorn.
    var choosingArea by remember { mutableStateOf(false) }
    if (!choosingArea) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.app_menu_info)) },
            onClick = {
                dismiss()
                actions.showDetails(app)
            },
        )
        if (app.entry.profile != ProfileKind.WORK) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_menu_area)) },
                onClick = { choosingArea = true },
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.app_menu_hide)) },
            onClick = {
                dismiss()
                actions.hide(app)
            },
        )
    } else {
        val currentId = areas.areaOf(app.entry.key).id
        val currentLabel = stringResource(R.string.area_current)
        areas.list.forEach { area ->
            DropdownMenuItem(
                text = { Text(area.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                trailingIcon = if (area.id == currentId) {
                    { Text("✓", modifier = Modifier.semantics { contentDescription = currentLabel }) }
                } else {
                    null
                },
                onClick = {
                    dismiss()
                    actions.assignArea(app, area.id)
                },
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.area_new)) },
            onClick = {
                dismiss()
                onNewArea(app)
            },
        )
    }
}

/**
 * Dialog „Neuer Bereich“: Name eingeben, „Anlegen“ legt den Bereich an und ordnet die App ihm zu. Ein ungültiger
 * Name (leer, zu lang, doppelt) bleibt im Dialog stehen, mit dem Grund darunter.
 */
@Composable
private fun NewAreaDialog(onCreate: (String) -> AreaError?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<AreaError?>(null) }
    val create = {
        val result = onCreate(name)
        error = result
        if (result == null) onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AtriumColors.Sheet,
        titleContentColor = AtriumColors.Text,
        textContentColor = AtriumColors.Text,
        shape = RoundedCornerShape(24.dp),
        title = { Text(stringResource(R.string.area_new_title)) },
        text = {
            val focus = remember { FocusRequester() }
            Column {
                TextInput(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    hint = stringResource(R.string.area_name),
                    imeAction = ImeAction.Done,
                    onImeAction = create,
                    capitalization = KeyboardCapitalization.Sentences,
                    fieldModifier = Modifier.focusRequester(focus),
                )
                error?.let {
                    Text(
                        areaErrorText(it),
                        color = AtriumColors.Text,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .padding(top = 8.dp, start = 4.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            LaunchedEffect(Unit) {
                // Tastatur gleich zeigen; ist das Feld noch nicht angehängt, tippt man eben selbst hinein.
                try {
                    focus.requestFocus()
                } catch (_: IllegalStateException) {
                }
            }
        },
        confirmButton = { TextButton(onClick = create) { Text(stringResource(R.string.area_create)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.area_cancel)) } },
    )
}

@Composable
private fun areaErrorText(error: AreaError): String = when (error) {
    AreaError.EMPTY_NAME -> stringResource(R.string.area_error_empty)
    AreaError.NAME_TOO_LONG ->
        pluralStringResource(R.plurals.area_error_too_long, Areas.MAX_NAME_LENGTH, Areas.MAX_NAME_LENGTH)
    AreaError.DUPLICATE_NAME -> stringResource(R.string.area_error_duplicate)
    // Beim Anlegen nicht möglich; nur der Vollständigkeit halber.
    AreaError.UNKNOWN_AREA, AreaError.DEFAULT_AREA, AreaError.INVALID_POSITION -> stringResource(R.string.area_error_other)
}

/**
 * Eine App-Zeile (App-Menü, versteckte Apps): Symbol, Name, Hinweis „Arbeit“ oder „Klon“. Tippen startet, langes
 * Drücken öffnet ein Menü mit [menu]. Apps eines pausierten Profils erscheinen gedämpft (Text gedämpft, Symbol 40 %
 * deckend); Tippen startet sie trotzdem, das System fragt dann selbst.
 */
@Composable
internal fun AppRow(
    app: InstalledApp,
    icons: IconSource,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    menu: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    // Lage der Zeile nur merken, nicht als Compose-Zustand: sonst setzte jedes Scrollbild alle Zeilen neu zusammen.
    val position = remember { RowPosition() }
    var expanded by remember { mutableStateOf(false) }
    val pausedLabel = stringResource(R.string.paused_state)
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .onGloballyPositioned { position.coordinates = it }
                .combinedClickable(onClick = { onLaunch(app, position.screenBounds()) }, onLongClick = { expanded = true })
                .semantics { if (app.paused) stateDescription = pausedLabel }
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Box(if (app.paused) Modifier.alpha(PAUSED_ICON_ALPHA) else Modifier) { AppIcon(app, icons) }
            Spacer(Modifier.width(14.dp))
            Text(
                app.entry.label,
                color = if (app.paused) AtriumColors.TextDim else AtriumColors.Text,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            val badge = when (app.entry.profile) {
                ProfileKind.WORK -> R.string.work_badge
                ProfileKind.CLONE -> R.string.clone_badge
                ProfileKind.MAIN -> null
            }
            if (badge != null) {
                Text(
                    stringResource(badge),
                    color = AtriumColors.TextDim,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            menu { expanded = false }
        }
    }
}

/** Lage einer Zeile auf dem Bildschirm, für die Startanimation der App. */
private class RowPosition {
    var coordinates: LayoutCoordinates? = null

    fun screenBounds(): Rect? {
        val c = coordinates?.takeIf { it.isAttached } ?: return null
        val topLeft = c.localToScreen(Offset.Zero)
        return Rect(
            topLeft.x.toInt(),
            topLeft.y.toInt(),
            (topLeft.x + c.size.width).toInt(),
            (topLeft.y + c.size.height).toInt(),
        )
    }
}

/** Ladezustand eines Symbols. */
private sealed interface IconLook {
    /** Lädt noch: leere Fläche, damit nicht kurz das Kürzel aufblitzt. */
    data object Loading : IconLook

    /** Kein Symbol zeichenbar, auch keine Silhouette: Kürzel als letzte Rückfallstufe. */
    data object Missing : IconLook

    /** Gleichheit über das Bitmap: Liefert das Laden dasselbe wie der Zwischenspeicher, wird nicht neu gezeichnet. */
    data class Ready(val bitmap: Bitmap) : IconLook
}

/**
 * Symbol einer App (docs/architecture.md, „Symbole“), ohne Kachel-Hintergrund. Geladen wird im Hintergrund
 * über [IconSource]; was schon im Zwischenspeicher liegt, steht sofort da (kein Flackern beim Zurückscrollen).
 * Eine neue [IconSource] lädt neu, das bisherige Symbol bleibt bis dahin stehen.
 */
@Composable
private fun AppIcon(app: InstalledApp, icons: IconSource) {
    val sizePx = with(LocalDensity.current) { ICON_SIZE.roundToPx() }
    val initial = remember(app.entry.key, sizePx, icons) {
        icons.cached(app, sizePx)?.let(IconLook::Ready) ?: IconLook.Loading
    }
    val look by produceState(initial, app.entry.key, sizePx, icons) {
        value = icons.load(app, sizePx)?.let(IconLook::Ready) ?: IconLook.Missing
    }
    when (val current = look) {
        is IconLook.Ready -> Image(
            remember(current.bitmap) { current.bitmap.asImageBitmap() },
            contentDescription = null,
            modifier = Modifier.size(ICON_SIZE),
        )
        IconLook.Missing -> MonogramTile(app.entry.label)
        IconLook.Loading -> Spacer(Modifier.size(ICON_SIZE))
    }
}

/** Kürzel-Kachel wie in den Entwürfen; nur noch Rückfall, wenn sich gar kein Symbol zeichnen lässt. */
@Composable
private fun MonogramTile(label: String) {
    Box(
        Modifier
            .size(ICON_SIZE)
            .background(AtriumColors.Tile, RoundedCornerShape(12.dp))
            .border(1.dp, AtriumColors.TileBorder, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(Monogram.of(label), color = AtriumColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
