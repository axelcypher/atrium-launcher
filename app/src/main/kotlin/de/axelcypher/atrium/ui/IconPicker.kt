package de.axelcypher.atrium.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.IconChoices
import de.axelcypher.atrium.IconPickerTarget
import de.axelcypher.atrium.R
import de.axelcypher.atrium.core.AreaIcon
import de.axelcypher.atrium.core.IconChoice
import de.axelcypher.atrium.core.LucideCatalog
import de.axelcypher.atrium.icons.IconSource

/**
 * Symbol-Auswahl eines Bereichs (Schritt 14) oder einer App (Schritt 20, [target], docs/architecture.md, „Symbole“), im
 * Stil der Einstellungsseite: Titel „Symbol für „Name““, darunter die Reiter „Whicons“ (die Zeichnungen, die das Pack
 * anbietet; ohne Pack fehlt der Reiter), „Lucide“ (die mitgelieferten Strich-Symbole, Schritt 22) und „Apps“ (die Symbole
 * der Apps, ohne versteckte). Darunter das Suchfeld (Name der Zeichnung, Name und Suchbegriffe des Lucide-Symbols, auf
 * Englisch, bzw. Name der App) und das Raster; für eine App steht ohne Suche in jedem Reiter zuerst „Originalsymbol“.
 * Tippen wählt das Symbol und schließt die Auswahl; gespeichert wird nur ein Verweis. Das gewählte ist hell hinterlegt
 * ([IconPickerTarget.isCurrent]; ohne eigenes Symbol einer App auch ihre eigene Zelle unter „Apps“).
 * Schließen ohne Änderung: Zurück, Home-Taste oder am Rasteranfang nach unten ziehen.
 */
@Composable
fun IconPicker(
    target: IconPickerTarget?,
    choices: IconChoices,
    query: String,
    icons: IconSource,
    open: Boolean,
    actions: LauncherActions,
    modifier: Modifier = Modifier,
) {
    val current by rememberUpdatedState(actions)
    // Erst leeren, wenn die Auswahl ganz ausgeblendet ist: sonst springt das Raster während der Animation.
    DisposableEffect(Unit) { onDispose { current.setIconQuery("") } }
    // Über dem App-Menü oder der Einstellungsseite: Zurück schließt nur die Auswahl.
    BackHandler(enabled = open) { actions.closeIconPicker() }
    val pullToClose = rememberPullToClose(actions::closeIconPicker)
    // Gewählter Reiter; ohne Wahl der des aktuellen Symbols, sonst der erste (Whicons, ohne Pack Lucide).
    var chosenTab by remember(target?.key) { mutableStateOf<IconTab?>(null) }
    val tab = (chosenTab ?: IconTab.startFor(target?.current))
        .let { if (it == IconTab.PACK && !choices.packOffered) IconTab.LUCIDE else it }
    Column(
        modifier
            .fillMaxSize()
            // Deckend: Die Auswahl liegt über App-Menü oder Einstellungsseite, die sonst durchscheinen.
            .background(AtriumColors.Sheet.copy(alpha = 1f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Text(
            stringResource(R.string.icon_picker_title, target?.name.orEmpty()),
            color = AtriumColors.Text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .semantics { heading() },
        )
        // Gerade geöffnet, der Inhalt rechnet noch: erst nur der Titel, damit die Reiter nicht nachträglich auftauchen.
        if (choices == IconChoices.CLOSED) return@Column
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (choices.packOffered) {
                SourceTab(stringResource(R.string.icon_source_pack), selected = tab == IconTab.PACK, Modifier.weight(1f)) {
                    chosenTab = IconTab.PACK
                }
            }
            SourceTab(stringResource(R.string.icon_source_lucide), selected = tab == IconTab.LUCIDE, Modifier.weight(1f)) {
                chosenTab = IconTab.LUCIDE
            }
            SourceTab(stringResource(R.string.icon_source_apps), selected = tab == IconTab.APPS, Modifier.weight(1f)) {
                chosenTab = IconTab.APPS
            }
        }
        TextInput(
            value = query,
            onValueChange = actions::setIconQuery,
            // Lucide hat nur englische Namen und Suchbegriffe.
            hint = stringResource(if (tab == IconTab.LUCIDE) R.string.icon_search_hint_lucide else R.string.icon_search_hint),
            imeAction = ImeAction.Done,
            onImeAction = {},
            clearable = true,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        val drawables = choices.drawables
        val pack = choices.pack
        val lucide = choices.lucide
        val empty = when (tab) {
            IconTab.PACK -> drawables?.isEmpty() == true
            IconTab.LUCIDE -> lucide?.isEmpty() == true
            IconTab.APPS -> choices.apps.isEmpty()
        }
        if (empty && query.isNotBlank()) {
            Text(
                stringResource(R.string.icon_none),
                color = AtriumColors.TextDim,
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(72.dp),
            modifier = Modifier.fillMaxSize().nestedScroll(pullToClose),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Nur bei einer App: ihr normales Symbol als erste Wahl, ohne Suche in jedem Reiter.
            val original = target?.original
            if (original != null && query.isBlank()) {
                item(key = "original") {
                    IconCell(stringResource(R.string.icon_original), selected = target.current == null, onClick = { actions.chooseIcon(null) }) {
                        CellImage(iconLook(original, icons))
                    }
                }
            }
            if (tab == IconTab.APPS) {
                items(choices.apps, key = { "app:${it.entry.key}" }) { app ->
                    val icon = AreaIcon.App(app.entry.key)
                    IconCell(app.entry.label, selected = target?.isCurrent(icon) == true, onClick = { actions.chooseIcon(icon) }) {
                        val look = iconLook(app, icons)
                        CellImage(look)
                    }
                }
            } else if (tab == IconTab.LUCIDE && lucide != null) {
                items(lucide, key = { "lucide:${it.name}" }) { symbol ->
                    // Namen sind schon geprüft (LucideCatalog.parse); passt einer doch nicht, bleibt die Zelle leer.
                    val icon = remember(symbol.name) { AreaIcon.Lucide.of(symbol.name) } ?: return@items
                    IconCell(LucideCatalog.label(symbol.name), selected = target?.isCurrent(icon) == true, onClick = { actions.chooseIcon(icon) }) {
                        CellImage(lucideLook(icon, icons))
                    }
                }
            } else if (tab == IconTab.PACK && drawables != null && pack != null) {
                items(drawables, key = { "drawable:$it" }) { name ->
                    // Namen sind schon geprüft (IconChoice.Builder); passt einer doch nicht, bleibt die Zelle leer.
                    val icon = remember(pack, name) { AreaIcon.Pack.of(pack, name) } ?: return@items
                    IconCell(IconChoice.label(name), selected = target?.isCurrent(icon) == true, onClick = { actions.chooseIcon(icon) }) {
                        CellImage(drawableLook(icon, icons))
                    }
                }
            }
        }
    }
}

/** Quelle der Symbole, je ein Reiter (Schritt 22: drei statt zwei). */
private enum class IconTab {
    PACK,
    LUCIDE,
    APPS,
    ;

    companion object {
        /**
         * Reiter beim Öffnen: der des aktuellen Symbols, ohne Symbol der erste ([PACK]; ohne Pack zeigt die Auswahl
         * stattdessen [LUCIDE], bei Bereichen wie bei Apps).
         */
        fun startFor(current: AreaIcon?): IconTab = when (current) {
            is AreaIcon.App -> APPS
            is AreaIcon.Lucide -> LUCIDE
            is AreaIcon.Pack, null -> PACK
        }
    }
}

/** Reiter „Whicons“, „Lucide“ oder „Apps“: 40 dp hoch, Ecken 14; gewählt Weiß 16 %, Text weiß und fett, sonst gedämpft. */
@Composable
private fun SourceTab(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) AtriumColors.RailSelected else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) AtriumColors.Text else AtriumColors.TextDim,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/**
 * Ein Symbol im Raster: 40 dp über dem Namen (10.5 sp, eine Zeile), Ecken 14; das gewählte hell hinterlegt. Für
 * Bedienungshilfen ein Knopf „Wählen“ mit dem Namen (der Zeichnung bzw. der App) und dem Zustand „gewählt“.
 */
@Composable
private fun IconCell(label: String, selected: Boolean, onClick: () -> Unit, image: @Composable () -> Unit) {
    val chooseLabel = stringResource(R.string.icon_choose)
    val selectedLabel = stringResource(R.string.icon_current)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) AtriumColors.RailSelected else Color.Transparent)
            .clickable(onClickLabel = chooseLabel, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                if (selected) stateDescription = selectedLabel
            }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(ICON_SIZE).clearAndSetSemantics {}, contentAlignment = Alignment.Center) { image() }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            color = AtriumColors.GridLabel,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        )
    }
}

/** Bild einer Zelle: fertig das Symbol, sonst leer (auch wenn es sich nicht zeichnen lässt; kein Kürzel im Raster). */
@Composable
private fun CellImage(look: IconLook) {
    if (look is IconLook.Ready) {
        Image(
            remember(look.bitmap) { look.bitmap.asImageBitmap() },
            contentDescription = null,
            modifier = Modifier.size(ICON_SIZE),
        )
    }
}
