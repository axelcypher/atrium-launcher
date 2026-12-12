package de.axelcypher.atrium.ui

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.HomeTile
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AreaError
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.MenuContent
import de.axelcypher.atrium.core.MenuLayout
import de.axelcypher.atrium.core.Monogram
import de.axelcypher.atrium.core.NotificationDots
import de.axelcypher.atrium.core.OpenAreas
import de.axelcypher.atrium.core.ProfileKind
import de.axelcypher.atrium.core.RailSelection
import de.axelcypher.atrium.icons.AreaIconTarget
import de.axelcypher.atrium.icons.IconSource
import de.axelcypher.atrium.media.NowPlaying

/** Ab dieser Zugstrecke nach unten am Listenanfang schließt das App-Menü. */
private val PULL_TO_CLOSE = 96.dp

/** Kantenlänge der Symbole im Raster des App-Menüs und der Ordner (docs/design.md). */
internal val ICON_SIZE = AtriumSize.GridIcon

/**
 * Kantenlänge, in der alle Symbole geladen werden (ein Zwischenspeicher für App-Menü und Startseite). Mindestens so groß
 * wie das größte gezeichnete Symbol (Raster 44 dp): Symbole werden nur verkleinert, nie hochskaliert.
 */
internal val ICON_BITMAP_SIZE = 48.dp

/** Deckkraft der Symbole pausierter Apps (docs/design.md), auch auf der Startseite. */
internal const val PAUSED_ICON_ALPHA = 0.4f

private const val CONTENT_APP = "app"

/** Kantenlänge der kleinen Symbole in den Zeilen von A–Z, der Leiste und der Treffer (docs/design.md). */
internal val SMALL_ICON_SIZE = AtriumSize.ListAppIcon

/** Abstand zwischen Symbol und Name in allen Zeilen des App-Menüs. */
internal val ROW_ICON_GAP = 14.dp

/** Höchstbreite der gedämpften Angaben rechts in einer Zeile (Hinweis, Bereich in A–Z). */
private val TRAILING_MAX_WIDTH = 120.dp

/** Durchmesser des Benachrichtigungspunkts im Verhältnis zur Symbolgröße (docs/design.md). */
private const val DOT_FRACTION = 0.22f

/** Rand des Punkts in Schwarz 60 %, außen um die weiße Fläche. */
private val DOT_RING = 1.5.dp

/** Die Musik-Karte an ihrem Platz im Layout; der Modifier setzt die Abstände. */
internal typealias MusicSlot = @Composable (Modifier) -> Unit

/**
 * App-Menü (Schritte 01–04) im Layout von [content] ([MenuContent.layout], docs/architecture.md, „App-Menü“): 1b
 * Akkordeon und 1c A–Z mit dem Suchfeld oben, 4c Leiste links oder rechts mit dem Suchfeld unten. Mit Suchtext zeigen
 * alle Layouts dieselbe Trefferliste nach Güte, ohne Überschriften.
 *
 * Langes Drücken auf eine App öffnet ihr Popup mit Verknüpfungen und [AppActions], Ziehen legt sie auf die Startseite
 * ([hold], Schritt 16; gezeichnet in `LauncherScreen`). Langes Drücken auf die Kopfzeile eines Bereichs (Akkordeon) oder
 * seinen Knopf (Leiste) öffnet das Menü des Bereichs ([AreaMenuItems], Schritt 14); wo sonst das Kürzel steht, zeigen
 * Bereiche ihr Symbol ([areaIcons]).
 * Schließen: Zurück, Home-Taste oder am Listenanfang nach unten ziehen.
 *
 * Apps mit Benachrichtigungen ([dots]) tragen einen Punkt, in jedem Layout und in den Treffern (Schritt 07). Die
 * Musik-Karte ([nowPlaying]) steht in 1b und 1c fest unter dem Suchfeld, auch beim Suchen; in 4c oben über dem Namen
 * des gewählten Bereichs, in jedem Bereich (Rückmeldung zu 0.3.0), nicht bei Treffern.
 */
@Composable
fun AppMenu(
    content: MenuContent<InstalledApp>,
    areas: Areas,
    areaIcons: Map<String, AreaIconTarget>,
    icons: IconSource,
    query: String,
    openAreas: OpenAreas,
    railSelection: RailSelection,
    dots: NotificationDots,
    nowPlaying: NowPlaying?,
    actions: LauncherActions,
    hold: AppHold,
    modifier: Modifier = Modifier,
) {
    val current by rememberUpdatedState(actions)
    // Erst leeren, wenn das Menü ganz ausgeblendet ist: sonst springt die Liste während der Animation. Ebenso ist es erst
    // dann wieder zu sehen, wenn eine App aus ihm gezogen wurde (Schritt 16).
    DisposableEffect(hold) {
        onDispose {
            current.setQuery("")
            hold.menuClosed()
        }
    }
    val pullToClose = rememberPullToClose(actions::goHome)
    // Menü eines Bereichs; verschoben wird unter den Abschnitten, die das Menü gerade zeigt.
    val areaEditor = rememberAreaEditor()
    val shownAreas = (content as? MenuContent.Sections)?.sections?.map { it.area.id }
    val areaMenu: AreaMenu = { area, dismiss ->
        AreaMenuItems(area, areas, areaEditor, actions, shown = shownAreas, dismiss = dismiss)
    }
    val searchAtBottom = content.layout.isRail
    val search = @Composable { padding: PaddingValues ->
        TextInput(
            value = query,
            onValueChange = actions::setQuery,
            hint = stringResource(R.string.search_hint),
            imeAction = ImeAction.Go,
            // Enter startet den besten Treffer, aber nur bei echter Suche (sonst wäre es irgendeine App).
            onImeAction = actions::launchBestMatch,
            clearable = true,
            modifier = Modifier.padding(padding),
        )
    }
    val music: MusicSlot? = nowPlaying?.let { playing ->
        { cardModifier ->
            NowPlayingCard(
                playing,
                onToggle = { actions.togglePlayback(playing) },
                onOpen = { actions.openNowPlaying(playing) },
                modifier = cardModifier,
            )
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(LocalMenuScrim.current)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (!searchAtBottom) {
            // Mit Karte: 10 unter dem Suchfeld, darunter wie sonst unter dem Suchfeld 12 bis zur Liste.
            search(PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (music != null) 10.dp else 12.dp))
            music?.invoke(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // Pull-to-close: Die Listen jedes Layouts melden ihr Scrollen nach oben weiter.
            val listModifier = Modifier.fillMaxSize().nestedScroll(pullToClose)
            when (content) {
                // Suche: in jedem Layout nur Treffer, keine Überschriften.
                is MenuContent.Results -> Column {
                    if (content.apps.isEmpty() && query.isNotBlank()) {
                        Text(
                            stringResource(R.string.no_results),
                            color = AtriumColors.TextDim,
                            fontSize = AtriumType.Body,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 32.dp),
                        )
                    }
                    LazyColumn(listModifier, contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(content.apps, key = { it.entry.key.toString() }, contentType = { CONTENT_APP }) { app ->
                            AppRow(app, icons, dot = dots.hasDot(app.entry.key), onLaunch = actions::launch, hold = hold, menu = null)
                        }
                    }
                }
                is MenuContent.Alphabet -> AlphabetLayout(
                    index = content.index,
                    areas = areas,
                    icons = icons,
                    dots = dots,
                    onLaunch = actions::launch,
                    hold = hold,
                    actions = actions,
                    modifier = listModifier,
                )
                is MenuContent.Sections -> if (content.layout.isRail) {
                    RailLayout(
                        sections = content.sections,
                        selection = railSelection,
                        railOnRight = content.layout == MenuLayout.RAIL_RIGHT,
                        icons = icons,
                        areaIcons = areaIcons,
                        areaMenu = areaMenu,
                        dots = dots,
                        music = music,
                        onSelect = actions::selectArea,
                        onLaunch = actions::launch,
                        hold = hold,
                        actions = actions,
                        modifier = listModifier,
                    )
                } else {
                    AccordionLayout(
                        sections = content.sections,
                        openAreas = openAreas,
                        icons = icons,
                        areaIcons = areaIcons,
                        areaMenu = areaMenu,
                        dots = dots,
                        onToggle = { key -> actions.toggleArea(key, content.sections) },
                        onLaunch = actions::launch,
                        hold = hold,
                        actions = actions,
                        modifier = listModifier,
                    )
                }
            }
        }
        if (searchAtBottom) search(PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 24.dp))
    }

    AreaDialogs(areaEditor, areas, actions)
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

/**
 * Suchfeld (App-Menü, Auswahl-Liste, Symbol-Auswahl): links das Liniensymbol [icon] (Lupe, 20 gedimmt), [hint] im leeren
 * Feld.
 */
@Composable
internal fun TextInput(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier,
    clearable: Boolean = false,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    fieldModifier: Modifier = Modifier,
    @DrawableRes icon: Int? = R.drawable.lu_search,
) {
    TextInputFrame(
        hint,
        empty = value.isEmpty(),
        modifier,
        onClear = if (clearable) ({ onValueChange("") }) else null,
        icon = icon,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = inputTextStyle(),
            cursorBrush = SolidColor(AtriumColors.Text),
            keyboardOptions = KeyboardOptions(capitalization = capitalization, imeAction = imeAction),
            keyboardActions = KeyboardActions(onGo = { onImeAction() }, onDone = { onImeAction() }),
            modifier = fieldModifier.fillMaxWidth().semantics { contentDescription = hint },
        )
    }
}

/**
 * Eingabefeld eines Dialogs mit Auswahl und Cursor ([TextFieldValue]), z. B. für einen vorbelegten Namen mit dem Cursor am
 * Ende („Bereich umbenennen“); [hint] steht klein über dem Text, ohne Knopf zum Leeren. [isError]: Rand rot (Feldfehler).
 */
@Composable
internal fun TextInput(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    hint: String,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    fieldModifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    TextInputFrame(hint, empty = value.text.isEmpty(), modifier, onClear = null, label = true, isError = isError) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = inputTextStyle(),
            cursorBrush = SolidColor(AtriumColors.Text),
            keyboardOptions = KeyboardOptions(capitalization = capitalization, imeAction = imeAction),
            keyboardActions = KeyboardActions(onGo = { onImeAction() }, onDone = { onImeAction() }),
            modifier = fieldModifier.fillMaxWidth().semantics { contentDescription = hint },
        )
    }
}

private fun inputTextStyle() = TextStyle(color = AtriumColors.Text, fontSize = AtriumType.Body)

/**
 * Rahmen der Eingabefelder: 48 hoch, Ecken 12, Fläche Weiß 8 % mit Rand Weiß 14 % (bei [isError] rot), Schrift 15. Mit
 * [icon] links ein gedimmtes Liniensymbol 20. [hint] steht im leeren Feld oder mit [label] immer klein (12) über dem Text.
 * Mit [onClear] rechts ein „✕“, solange das Feld nicht leer ist. [field] ist das eigentliche Textfeld.
 */
@Composable
private fun TextInputFrame(
    hint: String,
    empty: Boolean,
    modifier: Modifier,
    onClear: (() -> Unit)?,
    @DrawableRes icon: Int? = null,
    label: Boolean = false,
    isError: Boolean = false,
    field: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(AtriumSize.CornerControl)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = AtriumSize.Field)
            .background(AtriumColors.Field, shape)
            .border(1.dp, if (isError) AtriumColors.Danger else AtriumColors.FieldBorder, shape)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) LineIcon(icon, AtriumSize.IconMenu, AtriumColors.TextDim)
        if (label) {
            Column(Modifier.weight(1f).padding(vertical = 5.dp)) {
                Text(hint, color = AtriumColors.TextDim, fontSize = AtriumType.Small, maxLines = 1)
                field()
            }
        } else {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (empty) Text(hint, color = AtriumColors.TextDim, fontSize = AtriumType.Body, maxLines = 1)
                field()
            }
        }
        if (onClear != null && !empty) {
            val clear = stringResource(R.string.search_clear)
            Box(
                Modifier
                    .minimumInteractiveComponentSize()
                    .size(AtriumSize.IconButton)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onClear)
                    .semantics { contentDescription = clear },
                contentAlignment = Alignment.Center,
            ) {
                Text("✕", color = AtriumColors.TextDim, fontSize = AtriumType.Body)
            }
        }
    }
}

/** Platz eines Menüsymbols (20) vor Einträgen ohne Symbol, damit ihr Text mit den übrigen Einträgen fluchtet. */
@Composable
internal fun MenuIconSpace() = Spacer(Modifier.size(AtriumSize.IconMenu))

/** Haken der gewählten Option eines Menüs ([MenuCheck]); für Bedienungshilfen [label] („aktuell“). */
@Composable
internal fun CurrentCheck(label: String) {
    Box(Modifier.semantics { contentDescription = label }) { MenuCheck() }
}

/**
 * Aktionen einer App im Popup nach langem Drücken (Schritt 16), unter ihren Verknüpfungen; dieselbe Liste im App-Menü
 * und auf der Startseite. Immer „App-Info“, „Umbenennen …“ und „Symbol ändern …“ (Schritt 20); im App-Menü dazu
 * „Bereich …“, „Verstecken“, „Auf die Startseite“ und „Deinstallieren“, auf dem Platz [slot] der Startseite „Vom Platz
 * entfernen“ und „Deinstallieren“. „Bereich …“ zeigt an derselben Stelle die Bereiche (der aktuelle mit Haken) und
 * „Neuer Bereich …“; für Apps aus dem Arbeitsprofil entfällt es, sie stehen immer in „Geschäftlich“. „Deinstallieren“
 * fehlt bei System-Apps ohne Update ([InstalledApp.removable]).
 *
 * Schritt 18 ([folder]): „In Ordner …“ zeigt an derselben Stelle die Ordner desselben Orts und „Neuer Ordner …“
 * ([FolderChoiceItems]); kommt das Popup aus einem offenen Ordner, folgt „Aus Ordner entfernen“. Aus einem Ordner der
 * Startseite fehlen „Bereich …“, „Verstecken“ und „Auf die Startseite“ (sie gehören zum App-Menü).
 */
@Composable
internal fun AppActions(
    app: InstalledApp,
    areas: Areas,
    actions: LauncherActions,
    onNewArea: (InstalledApp) -> Unit,
    dismiss: () -> Unit,
    slot: HomeSlot? = null,
    folder: FolderChoice? = null,
) {
    // Leben nur, solange das Menü offen ist: Beim nächsten Öffnen beginnt es wieder vorn.
    var choosingArea by remember { mutableStateOf(false) }
    var choosingFolder by remember { mutableStateOf(false) }
    if (choosingFolder && folder != null) {
        FolderChoiceItems(app, folder, slot, actions, dismiss)
    } else if (!choosingArea) {
        AtriumMenuItem(
            text = stringResource(R.string.app_menu_info),
            icon = R.drawable.lu_info,
            onClick = {
                dismiss()
                actions.showDetails(app)
            },
        )
        AtriumMenuItem(
            text = stringResource(R.string.app_menu_rename),
            icon = R.drawable.lu_pencil,
            onClick = {
                dismiss()
                actions.openAppRename(app)
            },
        )
        AtriumMenuItem(
            text = stringResource(R.string.app_menu_icon),
            icon = R.drawable.lu_image,
            onClick = {
                dismiss()
                actions.openAppIconPicker(app)
            },
        )
        if (folder != null && folder.offered) {
            AtriumMenuItem(
                text = stringResource(R.string.folder_menu),
                icon = R.drawable.lu_folder,
                trailing = { MenuChevron() },
                onClick = { choosingFolder = true },
            )
        }
        folder?.openIn?.let { id ->
            AtriumMenuItem(
                text = stringResource(R.string.folder_remove_app),
                icon = R.drawable.lu_folder_output,
                onClick = {
                    dismiss()
                    actions.removeFromFolder(id, app)
                },
            )
        }
        if (slot == null && folder?.home != true) {
            if (app.entry.profile != ProfileKind.WORK) {
                AtriumMenuItem(
                    text = stringResource(R.string.app_menu_area),
                    icon = R.drawable.lu_layout_grid,
                    trailing = { MenuChevron() },
                    onClick = { choosingArea = true },
                )
            }
            AtriumMenuItem(
                text = stringResource(R.string.app_menu_hide),
                icon = R.drawable.lu_eye_off,
                onClick = {
                    dismiss()
                    actions.hide(app)
                },
            )
            AtriumMenuItem(
                text = stringResource(R.string.app_menu_home),
                icon = R.drawable.lu_house,
                onClick = {
                    dismiss()
                    actions.startPlacing(HomeTile.App(app))
                },
            )
        } else if (slot != null) {
            AtriumMenuItem(
                text = stringResource(R.string.slot_clear),
                icon = R.drawable.lu_x,
                onClick = {
                    dismiss()
                    actions.clearSlot(slot)
                },
            )
        }
        if (app.removable) {
            AtriumMenuItem(
                text = stringResource(R.string.app_menu_uninstall),
                icon = R.drawable.lu_trash,
                danger = true,
                onClick = {
                    dismiss()
                    actions.uninstall(app)
                },
            )
        }
    } else {
        val currentId = areas.areaOf(app.entry.key).id
        val currentLabel = stringResource(R.string.area_current)
        // „Geschäftlich“ fehlt: Ihm lassen sich keine Apps zuordnen (es ist das Arbeitsprofil).
        val assignable = areas.assignable
        assignable.forEach { area ->
            AtriumMenuItem(
                text = area.name,
                leading = { MenuIconSpace() },
                trailing = if (area.id == currentId) {
                    { CurrentCheck(currentLabel) }
                } else {
                    null
                },
                onClick = {
                    dismiss()
                    actions.assignArea(app, area.id)
                },
            )
        }
        if (assignable.isNotEmpty()) MenuDivider()
        AtriumMenuItem(
            text = stringResource(R.string.area_new),
            icon = R.drawable.lu_plus,
            onClick = {
                dismiss()
                onNewArea(app)
            },
        )
    }
}

/**
 * Dialog für den Namen eines Bereichs: „Neuer Bereich“ („Anlegen“ legt ihn an, aus dem Menü einer App ordnet es sie ihm
 * zu) und „Bereich umbenennen“ (Schritt 14, mit [initial] vorbelegt, der Cursor am Ende). Ein ungültiger Name (leer, zu
 * lang, doppelt, „Geschäftlich“ für einen eigenen Bereich) bleibt im Dialog stehen, mit dem Grund darunter.
 */
@Composable
internal fun AreaNameDialog(
    title: String,
    confirm: String,
    initial: String,
    onConfirm: (String) -> AreaError?,
    onDismiss: () -> Unit,
) {
    NameDialog(title, confirm, initial, onConfirm, { areaErrorText(it) }, onDismiss)
}

/**
 * Dialog mit einem Namensfeld, mit [initial] vorbelegt, der Cursor am Ende (Bereiche, Schritt 14; Apps, Schritt 20).
 * [confirm] übernimmt den Namen über [onConfirm]; liefert das einen Fehler, bleibt der Dialog offen und nennt ihn unter
 * dem Feld ([errorText]), sonst schließt er. [note] steht als Hinweis unter dem Feld. [reset] beschriftet einen dritten
 * Knopf, der einen leeren Namen übernimmt (zurücksetzen); `null`: keiner. Die Eingabe hängt an [stateKey]: Ändert sich
 * nur der Rest (z. B. die App-Liste lädt neu), bleibt sie stehen.
 */
@Composable
internal fun <E : Any> NameDialog(
    title: String,
    confirm: String,
    initial: String,
    onConfirm: (String) -> E?,
    errorText: @Composable (E) -> String,
    onDismiss: () -> Unit,
    note: String? = null,
    reset: String? = null,
    stateKey: Any? = null,
) {
    var name by remember(stateKey) { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    var error by remember(stateKey) { mutableStateOf<E?>(null) }
    val submit = { text: String ->
        val result = onConfirm(text)
        error = result
        if (result == null) onDismiss()
    }
    val focus = remember { FocusRequester() }
    AtriumDialog(
        title = title,
        onDismiss = onDismiss,
        buttons = {
            val cancel = @Composable {
                AtriumButton(stringResource(R.string.area_cancel), onClick = onDismiss, kind = ButtonKind.Ghost)
            }
            val ok = @Composable { AtriumButton(confirm, onClick = { submit(name.text) }, kind = ButtonKind.Primary) }
            if (reset == null) {
                cancel()
                ok()
            } else {
                // „Zurücksetzen“ in eigener Zeile links, darunter Abbrechen und die Hauptaktion rechts (Mockup 05).
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AtriumButton(reset, onClick = { submit("") }, kind = ButtonKind.Ghost)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        cancel()
                        ok()
                    }
                }
            }
        },
    ) {
        Column {
            TextInput(
                value = name,
                onValueChange = {
                    // Nur geänderter Text nimmt den Hinweis weg, nicht Cursor, Auswahl oder das Ende einer Eingabe der Tastatur.
                    if (it.text != name.text) error = null
                    name = it
                },
                hint = stringResource(R.string.area_name),
                imeAction = ImeAction.Done,
                onImeAction = { submit(name.text) },
                capitalization = KeyboardCapitalization.Sentences,
                fieldModifier = Modifier.focusRequester(focus),
                isError = error != null,
            )
            note?.let {
                Text(
                    it,
                    color = AtriumColors.TextDim,
                    fontSize = AtriumType.Secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                )
            }
            error?.let {
                Text(
                    errorText(it),
                    color = AtriumColors.Danger,
                    fontSize = AtriumType.Secondary,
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
    }
}

@Composable
private fun areaErrorText(error: AreaError): String = when (error) {
    AreaError.EMPTY_NAME -> stringResource(R.string.area_error_empty)
    AreaError.NAME_TOO_LONG ->
        pluralStringResource(R.plurals.area_error_too_long, Areas.MAX_NAME_LENGTH, Areas.MAX_NAME_LENGTH)
    AreaError.DUPLICATE_NAME -> stringResource(R.string.area_error_duplicate)
    AreaError.RESERVED_NAME -> stringResource(R.string.area_error_reserved)
    // Beim Umbenennen, wenn der Bereich inzwischen gelöscht ist.
    AreaError.UNKNOWN_AREA -> stringResource(R.string.area_error_gone)
    // Beim Anlegen und Umbenennen nicht möglich; nur der Vollständigkeit halber.
    AreaError.DEFAULT_AREA, AreaError.INVALID_POSITION, AreaError.WORK_AREA -> stringResource(R.string.area_error_other)
}

/**
 * Eine App-Zeile (Suchtreffer, versteckte Apps, Auswahl-Liste der Startseite): Symbol 28, Name 15, Hinweis „Arbeit“
 * oder „Klon“, 48 dp hoch. Tippen ruft [onLaunch], langes Drücken öffnet ein Menü mit [menu] bzw. mit [hold] das Popup der App
 * (ohne beides nichts). [dot] zeigt den Benachrichtigungspunkt (nur bei den Suchtreffern des App-Menüs).
 */
@Composable
internal fun AppRow(
    app: InstalledApp,
    icons: IconSource,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    dot: Boolean = false,
    hold: AppHold? = null,
    menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)?,
) {
    ListRow(
        app,
        icons,
        height = AtriumSize.ListRow,
        iconSize = SMALL_ICON_SIZE,
        nameSize = AtriumType.Body,
        onLaunch = onLaunch,
        menu = menu,
        dot = dot,
        hold = hold,
    )
}

/**
 * Eine App-Zeile in allen Größen (Suchtreffer, versteckte Apps und Leiste 48 dp, A–Z 32 dp): Symbol, 14 Abstand, Name,
 * Hinweis „Arbeit“ oder „Klon“ (12 sp, gedämpft) und rechts außen [trailing] (der Bereich in A–Z, 11 sp, gedämpft).
 * [dot] zeigt den Benachrichtigungspunkt am Symbol; langes Drücken wie bei [LaunchTarget].
 */
@Composable
internal fun ListRow(
    app: InstalledApp,
    icons: IconSource,
    height: Dp,
    iconSize: Dp,
    nameSize: TextUnit,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)?,
    trailing: String? = null,
    horizontalPadding: Dp = AtriumSize.PageMargin,
    dot: Boolean = false,
    hold: AppHold? = null,
) {
    LaunchTarget(app, dot, onLaunch, menu, hold) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(height)
                .padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val badge = badgeOf(app)?.let { stringResource(it) }
            val icon = @Composable { AppIcon(app, icons, iconSize, dot) }
            val gap = @Composable { Spacer(Modifier.width(ROW_ICON_GAP)) }
            val hint = @Composable { text: String, size: TextUnit, start: Dp, end: Dp ->
                Text(
                    text,
                    color = AtriumColors.TextDim,
                    fontSize = size,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // Ein langer Bereichsname (bis 40 Zeichen) darf den Namen der App nicht verdrängen.
                    modifier = Modifier.padding(start = start, end = end).widthIn(max = TRAILING_MAX_WIDTH),
                )
            }
            icon()
            gap()
            AppName(app, nameSize, TextAlign.Start, Modifier.weight(1f))
            badge?.let { hint(it, AtriumType.Small, 8.dp, 0.dp) }
            trailing?.let { hint(it, AtriumType.GridLabel, 8.dp, 0.dp) }
        }
    }
}

/**
 * Eine App als Kachel im Raster des Akkordeons: Symbol 44 über dem Namen (11 sp, eine Zeile). Der Hinweis „Arbeit“
 * oder „Klon“ steht hier nur für Bedienungshilfen, sichtbar ist kein Platz dafür. [dot] zeigt den
 * Benachrichtigungspunkt am Symbol.
 */
@Composable
internal fun AppTile(
    app: InstalledApp,
    icons: IconSource,
    dot: Boolean,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    hold: AppHold,
    modifier: Modifier = Modifier,
) {
    val badge = badgeOf(app)?.let { stringResource(it) }
    LaunchTarget(app, dot, onLaunch, menu = null, hold = hold, modifier = modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIcon(app, icons, ICON_SIZE, dot)
            Spacer(Modifier.height(6.dp))
            Text(
                app.entry.label,
                color = if (app.paused) AtriumColors.TextDim else AtriumColors.GridLabel,
                fontSize = AtriumType.GridLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { if (badge != null) contentDescription = "${app.entry.label}, $badge" },
            )
        }
    }
}

/** Name einer App in einer Zeile; gedämpft, wenn ihr Profil pausiert ist. */
@Composable
private fun AppName(app: InstalledApp, size: TextUnit, align: TextAlign, modifier: Modifier) {
    Text(
        app.entry.label,
        color = if (app.paused) AtriumColors.TextDim else AtriumColors.Text,
        fontSize = size,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = align,
        modifier = modifier,
    )
}

/** Hinweis zur Profilart: „Arbeit“, „Klon“ oder keiner. */
private fun badgeOf(app: InstalledApp): Int? = when (app.entry.profile) {
    ProfileKind.WORK -> R.string.work_badge
    ProfileKind.CLONE -> R.string.clone_badge
    ProfileKind.MAIN -> null
}

/**
 * Startbare Fläche einer App in jedem Layout: Tippen startet, langes Drücken öffnet im App-Menü ([hold], Schritt 16) das
 * Popup der App und Ziehen legt sie auf die Startseite ([appHold]); sonst öffnet es ein kleines Menü mit [menu] (ohne
 * beides tut es nichts). Für Bedienungshilfen heißen Apps eines pausierten Profils „pausiert“ und Apps mit Punkt ([dot])
 * „neue Benachrichtigungen“; das lange Drücken heißt dort „Menü öffnen“. Tippen startet pausierte Apps trotzdem, das
 * System fragt dann selbst.
 */
@Composable
private fun LaunchTarget(
    app: InstalledApp,
    dot: Boolean,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)?,
    hold: AppHold?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // Lage nur merken, nicht als Compose-Zustand: sonst setzte jedes Scrollbild alle Zeilen neu zusammen.
    val position = remember { RowPosition() }
    var expanded by remember { mutableStateOf(false) }
    val state = appState(paused = app.paused, dot = dot)
    val haptics = LocalHapticFeedback.current
    val holdLabel = stringResource(R.string.app_menu_open)
    Box(modifier) {
        Box(
            Modifier
                .onGloballyPositioned { position.coordinates = it }
                .then(
                    if (hold != null) {
                        // Tippen über clickable; langes Drücken und Ziehen über appHold, das dahinter steht und die
                        // Berührung deshalb zuerst bekommt (wie slotDrag auf der Startseite).
                        Modifier
                            .clickable { onLaunch(app, position.screenBounds()) }
                            .appHold(app, hold, position, haptics)
                            .semantics {
                                onLongClick(label = holdLabel) {
                                    val bounds = position.rootBounds() ?: return@onLongClick false
                                    hold.open(app, bounds)
                                    true
                                }
                            }
                    } else {
                        Modifier.combinedClickable(
                            onClick = { onLaunch(app, position.screenBounds()) },
                            onLongClick = if (menu != null) ({ expanded = true }) else null,
                        )
                    },
                )
                .semantics { if (state != null) stateDescription = state },
        ) {
            content()
        }
        if (menu != null) {
            AtriumMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                menu { expanded = false }
            }
        }
    }
}

/** Lage einer Zeile oder eines Platzes der Startseite auf dem Bildschirm, für die Startanimation der App. */
internal class RowPosition {
    var coordinates: LayoutCoordinates? = null

    /** Lage in der Wurzel der Oberfläche (für das Popup, Schritt 16); `null`, solange nicht gesetzt. */
    fun rootBounds(): androidx.compose.ui.geometry.Rect? = coordinates?.takeIf { it.isAttached }?.boundsInRoot()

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
internal sealed interface IconLook {
    /** Lädt noch: leere Fläche, damit nicht kurz das Kürzel aufblitzt. */
    data object Loading : IconLook

    /** Kein Symbol zeichenbar, auch keine Silhouette: Kürzel als letzte Rückfallstufe. */
    data object Missing : IconLook

    /** Gleichheit über das Bitmap: Liefert das Laden dasselbe wie der Zwischenspeicher, wird nicht neu gezeichnet. */
    data class Ready(val bitmap: Bitmap) : IconLook
}

/**
 * Ladezustand des Symbols von [app] (docs/architecture.md, „Symbole“). Geladen wird im Hintergrund über [IconSource],
 * immer in der Größe [ICON_BITMAP_SIZE] (ein Zwischenspeicher für alle Layouts und die Startseite, alle Symbole werden
 * verkleinert gezeichnet); was schon im Zwischenspeicher liegt, steht sofort da (kein Flackern beim Zurückscrollen).
 * Eine neue [IconSource] oder ein anderes eigenes Symbol ([InstalledApp.customIcon], Schritt 20) lädt neu, das bisherige
 * Symbol bleibt bis dahin stehen.
 */
@Composable
internal fun iconLook(app: InstalledApp, icons: IconSource): IconLook {
    val sizePx = with(LocalDensity.current) { ICON_BITMAP_SIZE.roundToPx() }
    val custom = app.customIcon?.reference
    val initial = remember(app.entry.key, custom, sizePx, icons) {
        icons.cached(app, sizePx)?.let(IconLook::Ready) ?: IconLook.Loading
    }
    val look by produceState(initial, app.entry.key, custom, sizePx, icons) {
        value = icons.load(app, sizePx)?.let(IconLook::Ready) ?: IconLook.Missing
    }
    return look
}

/**
 * Zustand einer App oder eines Platzes für Bedienungshilfen: „pausiert“, „neue Benachrichtigungen“, beides oder `null`.
 */
@Composable
internal fun appState(paused: Boolean, dot: Boolean): String? {
    val pausedLabel = stringResource(R.string.paused_state)
    val dotLabel = stringResource(R.string.notifications_state)
    return listOfNotNull(pausedLabel.takeIf { paused }, dotLabel.takeIf { dot }).joinToString(", ").ifEmpty { null }
}

/**
 * Symbol einer App ([iconLook]), ohne Kachel-Hintergrund, [size] groß; pausiert 40 % deckend, der Punkt ([dot]) ebenso.
 */
@Composable
internal fun AppIcon(app: InstalledApp, icons: IconSource, size: Dp, dot: Boolean) {
    val look = iconLook(app, icons)
    Box(if (app.paused) Modifier.alpha(PAUSED_ICON_ALPHA) else Modifier) {
        when (val current = look) {
            is IconLook.Ready -> Image(
                remember(current.bitmap) { current.bitmap.asImageBitmap() },
                contentDescription = null,
                modifier = Modifier.size(size),
            )
            IconLook.Missing -> MonogramTile(app.entry.label, size)
            IconLook.Loading -> Spacer(Modifier.size(size))
        }
        if (dot) NotificationDot(size, Modifier.align(Alignment.TopEnd))
    }
}

/**
 * Benachrichtigungspunkt oben rechts an einem Symbol der Größe [iconSize] (docs/design.md): weiß, ohne Zahl, Durchmesser
 * 22 % des Symbols, außen ein Rand von 1.5 dp in Schwarz 60 %, damit er auch auf weißen Symbolen und hellem Hintergrund
 * lesbar bleibt. Liegt mit dem Rand in der Ecke des Symbols.
 */
@Composable
internal fun NotificationDot(iconSize: Dp, modifier: Modifier = Modifier) {
    val diameter = iconSize * DOT_FRACTION
    Canvas(modifier.size(diameter + DOT_RING * 2)) {
        val center = Offset(size.width / 2, size.height / 2)
        drawCircle(AtriumColors.DotRing, radius = size.minDimension / 2, center = center)
        drawCircle(AtriumColors.Dot, radius = diameter.toPx() / 2, center = center)
    }
}

/** Kürzel-Kachel wie in den Entwürfen; nur noch Rückfall, wenn sich gar kein Symbol zeichnen lässt. */
@Composable
internal fun MonogramTile(label: String, size: Dp) {
    // Ecken und Schrift wachsen mit der Kachel (44 dp: Ecken 12 dp, 14 sp).
    val scale = size / ICON_SIZE
    Box(
        Modifier
            .size(size)
            .background(AtriumColors.Tile, RoundedCornerShape(AtriumSize.CornerControl * scale))
            .border(1.dp, AtriumColors.TileBorder, RoundedCornerShape(AtriumSize.CornerControl * scale)),
        contentAlignment = Alignment.Center,
    ) {
        Text(Monogram.of(label), color = AtriumColors.Text, fontSize = 14.sp * scale, fontWeight = FontWeight.SemiBold)
    }
}
