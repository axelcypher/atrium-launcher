package de.axelcypher.atrium.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import de.axelcypher.atrium.R

/*
 * Bausteine des Designsystems „Latinum Glas“ (Schritt 24, docs/design.md): Dialog, Knöpfe, Menü, Abschnittstitel,
 * Seitentitel, Schalter und Segment in den verbindlichen Größen ([AtriumSize]) und Farben ([AtriumColors]). Alle
 * Flächen der App nutzen diese Bausteine statt eigener Werte, damit Atrium wie die anderen Latinum-Apps aussieht.
 */

/** Art eines Knopfs: weiß mit dunkler Schrift (Hauptaktion), Fläche, nur Text, Text in Rot (Löschen, Deinstallieren). */
internal enum class ButtonKind { Primary, Secondary, Ghost, Danger }

/** Knopf, 40 hoch, Ecken 12, Schrift 14/500; [ButtonKind.Primary] ist weiß mit dunkler Schrift (Weiß ist der Akzent). */
@Composable
internal fun AtriumButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Secondary,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(AtriumSize.CornerControl)
    val (fill, border, content) = when (kind) {
        ButtonKind.Primary -> Triple(AtriumColors.Text, AtriumColors.Text, AtriumColors.OnPrimary)
        ButtonKind.Secondary -> Triple(AtriumColors.Field, AtriumColors.FieldBorder, AtriumColors.Text)
        ButtonKind.Ghost -> Triple(Color.Transparent, Color.Transparent, AtriumColors.Text)
        ButtonKind.Danger -> Triple(AtriumColors.DangerFill, AtriumColors.DangerBorder, AtriumColors.Danger)
    }
    Box(
        modifier = modifier
            .heightIn(min = AtriumSize.Button)
            .background(fill, shape)
            .border(1.dp, border, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = AtriumSize.ButtonPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) content else content.copy(alpha = 0.45f),
            fontSize = AtriumType.Button,
            fontWeight = if (kind == ButtonKind.Primary) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/**
 * Dialog: Fläche #0C0C0C 97 %, Ecken 20, Rand Weiß 8 %, Innenabstand 24, Titel 20/600, Inhalt in [content],
 * Knöpfe rechtsbündig in [buttons] (Abstand 8). [width] bleibt 24 vom Rand des Bildschirms entfernt.
 */
@Composable
internal fun AtriumDialog(
    title: String,
    onDismiss: () -> Unit,
    buttons: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Dialog(onDismissRequest = onDismiss) {
        AtriumDialogSurface {
            Text(title, fontSize = AtriumType.PageTitle, fontWeight = FontWeight.SemiBold, color = AtriumColors.Text)
            content()
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                content = buttons,
            )
        }
    }
}

/** Fläche eines Dialogs ohne Titel und Knöpfe (für Dialoge mit eigenem Aufbau, z. B. Lizenztext). */
@Composable
internal fun AtriumDialogSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(AtriumSize.CornerSheet)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AtriumColors.DialogSurface, shape)
            .border(1.dp, AtriumColors.DialogBorder, shape)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

/** Fließtext in Dialogen: 15, gedimmt. */
@Composable
internal fun DialogText(text: String) {
    Text(text, fontSize = AtriumType.Body, color = AtriumColors.TextDim, lineHeight = AtriumType.BodyLine)
}

/** Popup-Menü: Fläche #0C0C0C 95 %, Ecken 16, Rand Weiß 10 %, 4 innen oben und unten. */
@Composable
internal fun AtriumMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        shape = RoundedCornerShape(AtriumSize.CornerCard),
        containerColor = AtriumColors.Sheet,
        tonalElevation = 0.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, AtriumColors.Line),
        content = content,
    )
}

/**
 * Eintrag eines Menüs: 44 hoch, Schrift 15, Symbol 20 gedimmt links (Lucide aus `res/drawable/lu_*`), optional rechts
 * [trailing] (z. B. „›“ für ein Untermenü oder ✓). [danger] färbt Text und Symbol rot (Löschen, Deinstallieren).
 * [leading] ersetzt das Symbol (z. B. Symbol einer App-Verknüpfung, 20 groß, weiß).
 */
@Composable
internal fun AtriumMenuItem(
    text: String,
    onClick: () -> Unit,
    @DrawableRes icon: Int? = null,
    danger: Boolean = false,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    // Eigener Eintrag statt Materials DropdownMenuItem, das mindestens 48 hoch ist (Designsystem: 44).
    val color = when {
        !enabled -> AtriumColors.TextFaint
        danger -> AtriumColors.Danger
        else -> AtriumColors.Text
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AtriumSize.MenuItem)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            leading != null -> leading()
            icon != null -> LineIcon(icon, AtriumSize.IconMenu, if (danger) AtriumColors.Danger else AtriumColors.TextDim)
        }
        Text(
            text,
            modifier = Modifier.weight(1f, fill = false),
            fontSize = AtriumType.Body,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            trailing()
        }
    }
}

/** Untermenü-Pfeil rechts in einem Menüeintrag. */
@Composable
internal fun MenuChevron() = LineIcon(R.drawable.lu_chevron_right, 16.dp, AtriumColors.TextDim)

/** Haken rechts in einem Menüeintrag (gewählte Option). */
@Composable
internal fun MenuCheck() = LineIcon(R.drawable.lu_check, 18.dp, AtriumColors.Text)

/** Trennlinie im Menü: Weiß 8 %, 4 Abstand. */
@Composable
internal fun MenuDivider() {
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(AtriumColors.Divider))
}

/** Lucide-Liniensymbol aus `res/drawable/lu_*` in [size], getönt mit [tint]. */
@Composable
internal fun LineIcon(@DrawableRes icon: Int, size: androidx.compose.ui.unit.Dp, tint: Color = AtriumColors.Text) {
    Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(size))
}

/** Seitentitel (Einstellungen, Listen, Symbolauswahl): 20/600, Rand 16, einzeilig mit „…“. */
@Composable
internal fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = AtriumSize.PageMargin, end = AtriumSize.PageMargin, top = 16.dp, bottom = 8.dp),
        fontSize = AtriumType.PageTitle,
        fontWeight = FontWeight.SemiBold,
        color = AtriumColors.Text,
    )
}

/** Abschnittstitel: 12/600 gedimmt, Rand 16, oben 14, unten 6. */
@Composable
internal fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(start = AtriumSize.PageMargin, end = AtriumSize.PageMargin, top = 14.dp, bottom = 6.dp),
        fontSize = AtriumType.Small,
        fontWeight = FontWeight.SemiBold,
        color = AtriumColors.TextDim,
    )
}

/** Schalter 44 × 26: an = weiße Fläche mit dunklem Knopf, aus = Rand Weiß 40 % mit grauem Knopf. */
@Composable
internal fun AtriumSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(13.dp)
    val track = if (checked) {
        Modifier.background(AtriumColors.Text, shape)
    } else {
        Modifier.border(2.dp, AtriumColors.SwitchOffBorder, shape)
    }
    val toggle = if (onCheckedChange != null) {
        Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
    } else {
        Modifier
    }
    Box(modifier.then(toggle).width(AtriumSize.SwitchWidth).height(AtriumSize.SwitchHeight).then(track)) {
        if (checked) {
            Box(
                Modifier.align(Alignment.CenterStart).offset(x = 22.dp).size(18.dp)
                    .background(AtriumColors.OnPrimary, CircleShape),
            )
        } else {
            Box(
                Modifier.align(Alignment.CenterStart).offset(x = 7.dp).size(12.dp)
                    .background(AtriumColors.TextDim, CircleShape),
            )
        }
    }
}

/** Segment (z. B. Reiter der Symbolauswahl): 32 hoch, Schrift 13, Rand Weiß 16 %, Ecken 12; gewählt Weiß 16 %. */
@Composable
internal fun AtriumSegment(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(AtriumSize.CornerControl)
    Row(modifier.border(1.dp, AtriumColors.TileBorder, shape).padding(1.dp)) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(AtriumSize.Segment - 2.dp)
                    .background(if (on) AtriumColors.Selected else Color.Transparent, RoundedCornerShape(11.dp))
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontSize = AtriumType.Small13,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) AtriumColors.Text else AtriumColors.TextDim,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Reiter (Symbolauswahl): einzeln mit 8 Abstand, 32 hoch, Schrift 13, Ecken 12, ohne Rand; gewählt Weiß 16 %. */
@Composable
internal fun AtriumTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(AtriumSize.Segment)
                    .background(if (on) AtriumColors.Selected else Color.Transparent, RoundedCornerShape(AtriumSize.CornerControl))
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontSize = AtriumType.Small13,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) AtriumColors.Text else AtriumColors.TextDim,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Abstandhalter in der Höhe der Statusleiste der Mockups (Seiten ohne App-Leiste). */
@Composable
internal fun ColumnScope.Gap(height: androidx.compose.ui.unit.Dp) = Spacer(Modifier.height(height))

/** Mindestgröße einer Listenzeile (48) für eigene Zeilen. */
internal fun Modifier.listRow(): Modifier = defaultMinSize(minHeight = AtriumSize.ListRow)
    .padding(horizontal = AtriumSize.PageMargin)

/**
 * Hintergrund der Seiten (Einstellungen, Versteckte Apps, App wählen, Symbolauswahl): dichter Schleier
 * [AtriumColors.DenseVeil] über dem verwischten Hintergrundbild, wenn Atrium oder das System verwischt
 * ([BackdropWay.SYSTEM], [BackdropWay.OWN]); sonst (scharf oder Unschärfe 0) die fast deckende Blatt-Fläche, damit
 * Text lesbar bleibt (Rückmeldung zu 0.2.0, Schritt 21).
 */
@Composable
internal fun pageVeil(): Color = when (LocalMenuWallpaper.current.way) {
    de.axelcypher.atrium.core.BackdropWay.SYSTEM, de.axelcypher.atrium.core.BackdropWay.OWN -> AtriumColors.DenseVeil
    else -> AtriumColors.Sheet
}
