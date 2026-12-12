package de.axelcypher.atrium.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.core.Area
import de.axelcypher.atrium.core.AreaIcon
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.icons.AreaIconTarget
import de.axelcypher.atrium.icons.IconSource

/** Einträge des Menüs eines Bereichs (langes Drücken auf Kopfzeile oder Knopf der Leiste); `dismiss` schließt es. */
internal typealias AreaMenu = @Composable ColumnScope.(area: Area, dismiss: () -> Unit) -> Unit

/**
 * Symbol eines Bereichs an der Stelle des Kürzels (Kopfzeile im Akkordeon, Knopf der Leiste, Einstellungen; Schritt 14):
 * das gewählte Symbol ([target]) [size] groß, weiß wie alle Symbole. Ohne Symbol, oder wenn es sich nicht zeichnen lässt
 * (Pack deinstalliert, Zeichnung oder App weg), steht das Kürzel ([monogram]); solange es lädt, bleibt die Fläche leer.
 */
@Composable
internal fun AreaGlyph(target: AreaIconTarget?, icons: IconSource, size: Dp, monogram: @Composable () -> Unit) {
    val look = when (target) {
        null -> IconLook.Missing
        is AreaIconTarget.App -> iconLook(target.app, icons)
        is AreaIconTarget.Drawable -> drawableLook(target.icon, icons)
        is AreaIconTarget.Lucide -> lucideLook(target.icon, icons)
    }
    when (look) {
        is IconLook.Ready -> Image(
            remember(look.bitmap) { look.bitmap.asImageBitmap() },
            contentDescription = null,
            modifier = Modifier.size(size),
        )
        IconLook.Missing -> monogram()
        IconLook.Loading -> Spacer(Modifier.size(size))
    }
}

/**
 * Ladezustand einer Zeichnung des Icon-Packs, wie [iconLook] für Apps: im Hintergrund in [ICON_BITMAP_SIZE], aus dem
 * Zwischenspeicher sofort; eine neue [IconSource] (Pack neu gelesen) lädt neu.
 */
@Composable
internal fun drawableLook(icon: AreaIcon.Pack, icons: IconSource): IconLook {
    val sizePx = with(LocalDensity.current) { ICON_BITMAP_SIZE.roundToPx() }
    val initial = remember(icon, sizePx, icons) {
        icons.cachedDrawable(icon, sizePx)?.let(IconLook::Ready) ?: IconLook.Loading
    }
    val look by produceState(initial, icon, sizePx, icons) {
        value = icons.loadDrawable(icon, sizePx)?.let(IconLook::Ready) ?: IconLook.Missing
    }
    return look
}

/**
 * Ladezustand eines Lucide-Symbols (Schritt 22), wie [drawableLook]: im Hintergrund in [ICON_BITMAP_SIZE], aus dem
 * Zwischenspeicher sofort; ein Name, den diese Fassung von Lucide nicht kennt, ergibt [IconLook.Missing].
 */
@Composable
internal fun lucideLook(icon: AreaIcon.Lucide, icons: IconSource): IconLook {
    val sizePx = with(LocalDensity.current) { ICON_BITMAP_SIZE.roundToPx() }
    val initial = remember(icon, sizePx, icons) {
        icons.cachedLucide(icon, sizePx)?.let(IconLook::Ready) ?: IconLook.Loading
    }
    val look by produceState(initial, icon, sizePx, icons) {
        value = icons.loadLucide(icon, sizePx)?.let(IconLook::Ready) ?: IconLook.Missing
    }
    return look
}

/**
 * Welcher Dialog zu einem Bereich offen ist („Umbenennen …“, „Löschen“, „Neuer Bereich …“). Hängt an der Seite bzw. am
 * App-Menü, nicht an der Zeile, damit er beim Scrollen und nach dem Schließen des Menüs bleibt.
 */
@Stable
internal class AreaEditor {
    var renaming by mutableStateOf<Area?>(null)
    var deleting by mutableStateOf<Area?>(null)
    var creating by mutableStateOf(false)
}

@Composable
internal fun rememberAreaEditor(): AreaEditor = remember { AreaEditor() }

/**
 * Menü eines Bereichs (Schritt 14): „Umbenennen …“, „Symbol …“, „Symbol entfernen“ (nur mit Symbol), mit [shown]
 * „Nach vorn“ und „Nach hinten“ (Verschieben unter den gezeigten Bereichen, an den Enden ohne), „Löschen“ (nicht bei
 * „Apps“ und „Geschäftlich“, mit Rückfrage). [shown] ist `null` in den Einstellungen, dort ordnet das Ziehen.
 */
@Composable
internal fun ColumnScope.AreaMenuItems(
    area: Area,
    areas: Areas,
    editor: AreaEditor,
    actions: LauncherActions,
    shown: List<String>?,
    dismiss: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.area_rename)) },
        onClick = {
            dismiss()
            editor.renaming = area
        },
    )
    DropdownMenuItem(
        text = { Text(stringResource(R.string.area_icon)) },
        onClick = {
            dismiss()
            actions.openIconPicker(area.id)
        },
    )
    if (area.icon != null) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.area_icon_clear)) },
            onClick = {
                dismiss()
                actions.clearAreaIcon(area.id)
            },
        )
    }
    val position = shown?.indexOf(area.id) ?: -1
    if (shown != null && position > 0) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.area_move_forward)) },
            onClick = {
                dismiss()
                actions.moveArea(area.id, shown, -1)
            },
        )
    }
    if (shown != null && position >= 0 && position < shown.lastIndex) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.area_move_back)) },
            onClick = {
                dismiss()
                actions.moveArea(area.id, shown, 1)
            },
        )
    }
    if (areas.canDelete(area.id)) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.area_delete)) },
            onClick = {
                dismiss()
                editor.deleting = area
            },
        )
    }
}

/**
 * Die Dialoge aus [editor]: „Bereich umbenennen“ (wie „Neuer Bereich“, Name vorbelegt, dieselben Prüfungen), „Neuer
 * Bereich“ ohne App (Einstellungen) und die Rückfrage vor dem Löschen („„Spiele“ löschen?“, die Apps gehen nach „Apps“).
 */
@Composable
internal fun AreaDialogs(editor: AreaEditor, areas: Areas, actions: LauncherActions) {
    editor.renaming?.let { area ->
        AreaNameDialog(
            title = stringResource(R.string.area_rename_title),
            confirm = stringResource(R.string.area_rename_confirm),
            initial = area.name,
            onConfirm = { name -> actions.renameArea(area.id, name) },
            onDismiss = { editor.renaming = null },
        )
    }
    if (editor.creating) {
        AreaNameDialog(
            title = stringResource(R.string.area_new_title),
            confirm = stringResource(R.string.area_create),
            initial = "",
            onConfirm = actions::addArea,
            onDismiss = { editor.creating = false },
        )
    }
    editor.deleting?.let { area ->
        val close = { editor.deleting = null }
        AlertDialog(
            onDismissRequest = close,
            containerColor = AtriumColors.Sheet,
            titleContentColor = AtriumColors.Text,
            textContentColor = AtriumColors.Text,
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.area_delete_title, area.name)) },
            text = { Text(stringResource(R.string.area_delete_text, areas.default.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        close()
                        actions.deleteArea(area.id)
                    },
                ) { Text(stringResource(R.string.area_delete)) }
            },
            dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.area_cancel)) } },
        )
    }
}
