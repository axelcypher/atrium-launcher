package de.axelcypher.atrium.ui

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AlphabetIndex
import de.axelcypher.atrium.core.AreaSection
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.Folders
import de.axelcypher.atrium.core.MenuItem
import de.axelcypher.atrium.core.Monogram
import de.axelcypher.atrium.core.NotificationDots
import de.axelcypher.atrium.core.OpenAreas
import de.axelcypher.atrium.core.RailSelection
import de.axelcypher.atrium.icons.AreaIconTarget
import de.axelcypher.atrium.icons.IconSource
import kotlinx.coroutines.launch

/** Mindesthöhe je Buchstabe der Leiste in A–Z (11 sp Text); darunter fällt die Leiste weg. */
private val LETTER_MIN_HEIGHT = 14.dp

/** Spalten im Raster des Akkordeons (docs/design.md). */
private const val GRID_COLUMNS = 5

private const val CONTENT_HEADER = "header"
private const val CONTENT_GRID_ROW = "grid-row"
private const val CONTENT_LETTER = "letter"
private const val CONTENT_ROW = "row"

/** Zeile einer App oder eines Ordners in A–Z (Mockup 03: 32 hoch, Schrift 13). */
private val ALPHABET_ROW = 32.dp

/** Kachel eines Bereichs (32, Ecken 10) und Pfeil der Kopfzeile im Akkordeon (12). */
private val AREA_TILE = 32.dp
private val AREA_TILE_CORNER = 10.dp
private val CHEVRON_SIZE = 12.dp

/** Kürzel eines Bereichs ohne Symbol im Knopf der Leiste (16, Zeilenhöhe wie das Symbol). */
private val RAIL_MONOGRAM = 16.sp

/**
 * 1b Akkordeon (docs/architecture.md, „App-Menü“): je Bereich eine Kopfzeile, Tippen klappt auf und zu; aufgeklappt
 * ein Raster mit fünf Spalten. Welche offen sind, steht in [openAreas] (ohne Eingriff der erste Bereich). Apps mit
 * Benachrichtigungen ([dots]) tragen einen Punkt. Langes Drücken auf eine Kopfzeile öffnet das Menü des Bereichs
 * ([areaMenu]); Bereiche mit Symbol ([areaIcons]) zeigen es statt des Kürzels. Ordner (Schritt 18) stehen im Raster
 * wie Apps ([AreaSection.items], [FolderTile]); Tippen öffnet sie über [actions].
 */
@Composable
internal fun AccordionLayout(
    sections: List<AreaSection<InstalledApp>>,
    openAreas: OpenAreas,
    icons: IconSource,
    areaIcons: Map<String, AreaIconTarget>,
    areaMenu: AreaMenu,
    dots: NotificationDots,
    onToggle: (String) -> Unit,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    hold: AppHold,
    actions: LauncherActions,
    modifier: Modifier,
) {
    val open = openAreas.openKeys(sections)
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 16.dp)) {
        sections.forEachIndexed { position, section ->
            val expanded = section.key in open
            item(key = section.key, contentType = CONTENT_HEADER) {
                AccordionHeader(
                    section,
                    expanded,
                    divider = position > 0,
                    glyph = areaIcons[section.area.id],
                    icons = icons,
                    menu = areaMenu,
                    onToggle = { onToggle(section.key) },
                )
            }
            if (expanded) {
                val rows = section.items.chunked(GRID_COLUMNS)
                itemsIndexed(
                    rows,
                    // Abschnitts-Schlüssel haben kein „/“, passen also nie zu einer App.
                    key = { row, _ -> "${section.key}:$row" },
                    contentType = { _, _ -> CONTENT_GRID_ROW },
                ) { row, items ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = if (row == rows.lastIndex) 14.dp else 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items.forEach { item ->
                            when (item) {
                                is MenuItem.App -> AppTile(
                                    item.app,
                                    icons,
                                    dot = dots.hasDot(item.app.entry.key),
                                    onLaunch = onLaunch,
                                    hold = hold,
                                    modifier = Modifier.weight(1f),
                                )
                                is MenuItem.Folder -> FolderTile(item, icons, dots, actions, Modifier.weight(1f))
                            }
                        }
                        repeat(GRID_COLUMNS - items.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/**
 * Kopfzeile eines Bereichs im Akkordeon, 48 dp hoch: Kachel mit dem Symbol ([glyph], 20 dp) oder dem Kürzel, Name 15, Zahl
 * der Apps (bei „Geschäftlich“ „Arbeitsprofil“) und ein Pfeil. Langes Drücken öffnet das Menü des Bereichs ([menu]). Für
 * Bedienungshilfen eine Überschrift mit dem Zustand „aufgeklappt“ oder „zugeklappt“ und der Aktion „Bereich bearbeiten“.
 */
@Composable
private fun AccordionHeader(
    section: AreaSection<InstalledApp>,
    expanded: Boolean,
    divider: Boolean,
    glyph: AreaIconTarget?,
    icons: IconSource,
    menu: AreaMenu,
    onToggle: () -> Unit,
) {
    val state = stringResource(if (expanded) R.string.area_expanded else R.string.area_collapsed)
    val clickLabel = stringResource(if (expanded) R.string.area_collapse else R.string.area_expand)
    val editLabel = stringResource(R.string.area_edit)
    var menuOpen by remember { mutableStateOf(false) }
    val count = section.apps.size
    val countText = if (section.isWork) stringResource(R.string.work_profile) else count.toString()
    val countDescription =
        if (section.isWork) countText else pluralStringResource(R.plurals.app_count, count, count)
    Column {
        if (divider) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(AtriumColors.AreaDivider))
        }
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(AtriumSize.ListRow)
                    .combinedClickable(
                        onClickLabel = clickLabel,
                        role = Role.Button,
                        onLongClickLabel = editLabel,
                        onLongClick = { menuOpen = true },
                        onClick = onToggle,
                    )
                    .semantics {
                        heading()
                        stateDescription = state
                    }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AreaTile(section.title, glyph, icons)
                Spacer(Modifier.width(12.dp))
                Text(
                    section.title,
                    color = AtriumColors.Text,
                    fontSize = AtriumType.Body,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    countText,
                    color = AtriumColors.TextDim,
                    fontSize = AtriumType.Small,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp).semantics { contentDescription = countDescription },
                )
                Spacer(Modifier.width(12.dp))
                Chevron(up = expanded, color = if (expanded) AtriumColors.ChevronOpen else AtriumColors.ChevronClosed)
            }
            AtriumMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                menu(section.area) { menuOpen = false }
            }
        }
    }
}

/**
 * Kachel eines Bereichs, 32 × 32 (Ecken 10, Weiß 8 %): das Symbol ([glyph], 20 dp, weiß) oder das Kürzel des Namens
 * (13 sp, halbfett). Kopfzeile im Akkordeon und Zeilen der Einstellungen; für Bedienungshilfen stumm (der Name steht
 * daneben).
 */
@Composable
internal fun AreaTile(title: String, glyph: AreaIconTarget?, icons: IconSource) {
    Box(
        Modifier
            .size(AREA_TILE)
            .background(AtriumColors.AreaTile, RoundedCornerShape(AREA_TILE_CORNER))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        AreaGlyph(glyph, icons, AREA_TILE_GLYPH) {
            Text(Monogram.of(title), color = AtriumColors.Text, fontSize = AtriumType.Small13, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Größe eines Bereichssymbols in der Kachel (32 dp) und im Knopf der Leiste (docs/design.md). */
private val AREA_TILE_GLYPH = AtriumSize.IconMenu
private val AREA_RAIL_GLYPH = AtriumSize.IconBar

/** Pfeil der Kopfzeile (Lucide): offen nach oben, zu nach unten. */
@Composable
private fun Chevron(up: Boolean, color: Color) {
    LineIcon(if (up) R.drawable.lu_chevron_up else R.drawable.lu_chevron_down, CHEVRON_SIZE, color)
}

/**
 * 1c A–Z (docs/architecture.md, „App-Menü“): alle sichtbaren Apps in Abschnitten je Anfangsbuchstabe mit fester
 * Überschrift, rechts die Buchstabenleiste. Jede Zeile nennt rechts den Bereich der App; Apps mit Benachrichtigungen
 * ([dots]) tragen einen Punkt. Ordner (Schritt 18) stehen nach ihrem Namen einsortiert wie Apps ([FolderRow], rechts ihr
 * Bereich); ihre Apps stehen nur in ihnen.
 */
@Composable
internal fun AlphabetLayout(
    index: AlphabetIndex<MenuItem<InstalledApp>>,
    areas: Areas,
    icons: IconSource,
    dots: NotificationDots,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    hold: AppHold,
    actions: LauncherActions,
    modifier: Modifier,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Überschrift, die gerade oben festsitzt (die Liste ist unter ihr weitergescrollt); nur sie bekommt eine Fläche.
    val pinned by remember(index, listState) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            index.headerIndexAt(first)?.takeIf { first > it || listState.firstVisibleItemScrollOffset > 0 }
        }
    }
    Row(modifier) {
        LazyColumn(Modifier.weight(1f).fillMaxHeight(), state = listState, contentPadding = PaddingValues(bottom = 16.dp)) {
            index.sections.forEach { section ->
                val header = index.headerIndex(section.letter)
                stickyHeader(key = section.key, contentType = CONTENT_LETTER) { _ ->
                    LetterHeading(section.letter, pinned = header != null && header == pinned)
                }
                items(section.apps, key = ::itemKey, contentType = { CONTENT_ROW }) { item ->
                    when (item) {
                        is MenuItem.App -> ListRow(
                            item.app,
                            icons,
                            height = ALPHABET_ROW,
                            iconSize = SMALL_ICON_SIZE,
                            nameSize = AtriumType.Small13,
                            onLaunch = onLaunch,
                            menu = null,
                            hold = hold,
                            trailing = areas.titleOf(item.app.entry),
                            dot = dots.hasDot(item.app.entry.key),
                        )
                        is MenuItem.Folder -> FolderRow(
                            item,
                            icons,
                            dots,
                            actions,
                            height = ALPHABET_ROW,
                            nameSize = AtriumType.Small13,
                            trailing = Folders.areaOf(item.folder, areas)?.let(areas::find)?.name,
                        )
                    }
                }
            }
        }
        LetterBar(
            letters = index.letters,
            onJump = { letter -> index.headerIndex(letter)?.let { scope.launch { listState.scrollToItem(it) } } },
            modifier = Modifier.width(24.dp).fillMaxHeight(),
        )
    }
}

/** Feste Überschrift eines Abschnitts in A–Z (13 sp, fett, weiß, Rand 16/6); oben festsitzend mit Fläche. */
@Composable
private fun LetterHeading(letter: Char, pinned: Boolean) {
    val other = stringResource(R.string.alphabet_other)
    Text(
        letter.toString(),
        color = AtriumColors.Text,
        fontSize = AtriumType.Small13,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pinned) AtriumColors.PinnedHeading else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .semantics {
                heading()
                if (letter == AlphabetIndex.OTHER) contentDescription = other
            },
    )
}

/**
 * Buchstabenleiste in A–Z: `#` und A–Z gleichmäßig über die Höhe verteilt. Tippen oder Ziehen springt zum Abschnitt;
 * Buchstaben ohne Apps sind gedämpft und ohne Funktion. Für Bedienungshilfen ist jeder Buchstabe ein Knopf.
 */
@Composable
private fun LetterBar(letters: Set<Char>, onJump: (Char) -> Unit, modifier: Modifier) {
    // Zu wenig Höhe (z. B. Tastatur offen): Die Buchstaben passten nicht mehr, die Leiste fällt weg.
    BoxWithConstraints(modifier) {
        if (maxHeight >= LETTER_MIN_HEIGHT * AlphabetIndex.BAR.size) LetterColumn(letters, onJump)
    }
}

@Composable
private fun LetterColumn(letters: Set<Char>, onJump: (Char) -> Unit) {
    val available by rememberUpdatedState(letters)
    val jump by rememberUpdatedState(onJump)
    val other = stringResource(R.string.alphabet_other)
    val jumpLabel = stringResource(R.string.alphabet_jump)
    val empty = stringResource(R.string.alphabet_empty)
    Column(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                var last: Char? = null
                val onBar = { y: Float ->
                    val letter = AlphabetIndex.barLetterAt(y / size.height)
                    // Nur bei einem neuen Buchstaben mit Apps springen; gedämpfte haben keine Funktion.
                    if (letter != last && letter in available) {
                        last = letter
                        jump(letter)
                    }
                }
                val down = awaitFirstDown()
                down.consume()
                onBar(down.position.y)
                drag(down.id) { change ->
                    change.consume()
                    onBar(change.position.y)
                }
            }
        },
    ) {
        AlphabetIndex.BAR.forEach { letter ->
            val enabled = letter in letters
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        if (letter == AlphabetIndex.OTHER) contentDescription = other
                        role = Role.Button
                        if (enabled) {
                            onClick(label = jumpLabel) {
                                onJump(letter)
                                true
                            }
                        } else {
                            stateDescription = empty
                            disabled()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    letter.toString(),
                    color = if (enabled) AtriumColors.Text else AtriumColors.LetterOff,
                    fontSize = AtriumType.GridLabel,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 4c Leiste links oder ([railOnRight]) rechts (docs/architecture.md, „App-Menü“): je Bereich ein Knopf in der Leiste,
 * daneben die Apps des gewählten Bereichs ([selection], ohne Wahl der erste). Nur die Leiste wechselt die Seite; Liste
 * und Überschrift bleiben linksbündig mit dem Symbol links (Auftraggeber 12.12.2026). Apps mit Benachrichtigungen ([dots])
 * tragen einen Punkt, die Knöpfe der Leiste nicht. Die Musik-Karte ([music]) steht oben über dem Namen des Bereichs,
 * nur wenn der erste Bereich gewählt ist. Langes Drücken auf einen Knopf öffnet das Menü des Bereichs ([areaMenu]);
 * Bereiche mit Symbol ([areaIcons]) zeigen es statt des Kürzels. Ordner (Schritt 18) stehen in der Liste wie Apps
 * ([FolderRow]); Tippen öffnet sie über [actions].
 */
@Composable
internal fun RailLayout(
    sections: List<AreaSection<InstalledApp>>,
    selection: RailSelection,
    railOnRight: Boolean,
    icons: IconSource,
    areaIcons: Map<String, AreaIconTarget>,
    areaMenu: AreaMenu,
    dots: NotificationDots,
    music: MusicSlot?,
    onSelect: (String) -> Unit,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    hold: AppHold,
    actions: LauncherActions,
    modifier: Modifier,
) {
    val selected = selection.selected(sections) ?: return
    val railState = rememberLazyListState()
    val selectedIndex = sections.indexOfFirst { it.key == selected.key }
    // Der gewählte Knopf bleibt sichtbar, auch beim erneuten Öffnen mit vielen Bereichen.
    LaunchedEffect(selected.key) {
        val visible = railState.layoutInfo.visibleItemsInfo
        if (selectedIndex >= 0 && visible.none { it.index == selectedIndex && it.offset >= 0 }) {
            railState.scrollToItem(selectedIndex)
        }
    }
    Row(modifier) {
        val rail = @Composable {
            LazyColumn(
                state = railState,
                modifier = Modifier
                    // Für Bedienungshilfen eine Reiterliste (Zahl und Lage der Reiter werden angesagt).
                    .selectableGroup()
                    .padding(start = if (railOnRight) 0.dp else 6.dp, end = if (railOnRight) 6.dp else 0.dp)
                    .width(76.dp)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(sections, key = { it.key }, contentType = { CONTENT_HEADER }) { section ->
                    RailButton(
                        section,
                        section.key == selected.key,
                        glyph = areaIcons[section.area.id],
                        icons = icons,
                        menu = areaMenu,
                        onClick = { onSelect(section.key) },
                    )
                }
            }
        }
        val line = @Composable { Box(Modifier.width(1.dp).fillMaxHeight().background(AtriumColors.RailLine)) }
        val area = @Composable {
            SelectedArea(
                selected,
                icons = icons,
                dots = dots,
                music = music.takeIf { selected.key == sections.first().key },
                onLaunch = onLaunch,
                hold = hold,
                actions = actions,
                modifier = Modifier.weight(1f),
            )
        }
        if (railOnRight) {
            area()
            line()
            rail()
        } else {
            rail()
            line()
            area()
        }
    }
}

/**
 * Knopf eines Bereichs in der Leiste, 72 × 48 dp (Ecken 12): Symbol ([glyph], 22 dp, weiß) oder Kürzel (16, weiß) über
 * dem Namen (11, gedimmt); gewählt mit Fläche Weiß 16 %, Name weiß und halbfett. Langes Drücken öffnet das Menü des Bereichs ([menu]). Für Bedienungshilfen ein
 * Reiter mit dem Namen des Bereichs und der Aktion „Bereich bearbeiten“.
 */
@Composable
private fun RailButton(
    section: AreaSection<InstalledApp>,
    selected: Boolean,
    glyph: AreaIconTarget?,
    icons: IconSource,
    menu: AreaMenu,
    onClick: () -> Unit,
) {
    val color = if (selected) AtriumColors.Text else AtriumColors.TextDim
    val weight = if (selected) FontWeight.SemiBold else FontWeight.Normal
    val editLabel = stringResource(R.string.area_edit)
    var menuOpen by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .width(72.dp)
                .heightIn(min = AtriumSize.ListRow)
                .clip(RoundedCornerShape(AtriumSize.CornerControl))
                .background(if (selected) AtriumColors.RailSelected else Color.Transparent)
                .combinedClickable(
                    role = Role.Tab,
                    onLongClickLabel = editLabel,
                    onLongClick = { menuOpen = true },
                    onClick = onClick,
                )
                .semantics { this.selected = selected }
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                AreaGlyph(glyph, icons, AREA_RAIL_GLYPH) {
                    Text(
                        Monogram.of(section.title),
                        color = AtriumColors.Text,
                        fontSize = RAIL_MONOGRAM,
                        lineHeight = AREA_RAIL_GLYPH.value.sp,
                        maxLines = 1,
                    )
                }
            }
            Text(
                section.title,
                color = color,
                fontSize = AtriumType.GridLabel,
                fontWeight = weight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        AtriumMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            menu(section.area) { menuOpen = false }
        }
    }
}

/**
 * Der gewählte Bereich neben der Leiste: Überschrift mit Namen und „N Apps“ (bei „Geschäftlich“ „Arbeitsprofil“),
 * darunter seine Apps als Zeilen 48 dp hoch (Symbol 28, Name 15). Jeder Bereich beginnt oben. Mit [music] steht die Musik-Karte über dem
 * Namen (8 oben, 16 seitlich).
 */
@Composable
private fun SelectedArea(
    section: AreaSection<InstalledApp>,
    icons: IconSource,
    dots: NotificationDots,
    music: MusicSlot?,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    hold: AppHold,
    actions: LauncherActions,
    modifier: Modifier,
) {
    val count = section.apps.size
    Column(modifier.fillMaxHeight()) {
        music?.invoke(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)) {
            Text(
                section.title,
                color = AtriumColors.Text,
                fontSize = AtriumType.PageTitle,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
            )
            Text(
                if (section.isWork) stringResource(R.string.work_profile) else pluralStringResource(R.plurals.app_count, count, count),
                color = AtriumColors.TextDim,
                fontSize = AtriumType.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // Eigener Listenzustand je Bereich: Ein anderer Bereich beginnt oben.
        key(section.key) {
            LazyColumn(
                Modifier.fillMaxSize(),
                state = rememberLazyListState(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(section.items, key = ::itemKey, contentType = { CONTENT_ROW }) { item ->
                    when (item) {
                        is MenuItem.App -> ListRow(
                            item.app,
                            icons,
                            height = AtriumSize.ListRow,
                            iconSize = SMALL_ICON_SIZE,
                            nameSize = AtriumType.Body,
                            onLaunch = onLaunch,
                            menu = null,
                            hold = hold,
                            dot = dots.hasDot(item.app.entry.key),
                        )
                        is MenuItem.Folder ->
                            FolderRow(item, icons, dots, actions, height = AtriumSize.ListRow, nameSize = AtriumType.Body)
                    }
                }
            }
        }
    }
}

/** Listen-Schlüssel eines Eintrags: die App bzw. der Ordner ([MenuItem.Folder.key] passt nie zu einer App). */
private fun itemKey(item: MenuItem<InstalledApp>): String = when (item) {
    is MenuItem.App -> item.app.entry.key.toString()
    is MenuItem.Folder -> item.key
}
