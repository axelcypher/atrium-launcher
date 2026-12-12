package de.axelcypher.atrium.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.AppShortcut
import de.axelcypher.atrium.apps.HomeTile
import de.axelcypher.atrium.core.PopupPlacement
import kotlin.math.roundToInt

/** Breite des Popups einer App (docs/design.md, „Popup einer App“); schmaler nur, wenn der Bildschirm es verlangt. */
private val POPUP_WIDTH = 240.dp

/** Abstand des Popups zur App. */
private val POPUP_GAP = 8.dp

/** Mindestabstand des Popups zum Rand der sicheren Fläche. */
private val POPUP_MARGIN = 8.dp

private val POPUP_SHAPE = RoundedCornerShape(20.dp)

/**
 * Popup nach langem Drücken auf eine App (Schritt 16, docs/architecture.md, „App-Menü“) über der ganzen Oberfläche: an
 * [anchor] (Lage der App bzw. des Platzes in der Wurzel, Pixel), darüber oder darunter je nach Platz und nie über den Rand
 * der sicheren Fläche ([PopupPlacement]); ist es zu hoch, scrollt es. Von oben nach unten die Verknüpfungen
 * ([shortcuts], Tippen startet sie über [onShortcut] mit der Lage der Zeile; langes Drücken und Ziehen legt sie über
 * [hold] als [tileOf] auf die Startseite, Schritt 17), eine Linie und die Einträge aus [items].
 *
 * Eine Berührung daneben schließt es ([onDismiss], nur solange es [open] ist) und erreicht nichts darunter, ebenso eine
 * neue Fläche (Drehen, Tastatur, Fenstergröße): Die App läge dann woanders als [anchor]. Für
 * Bedienungshilfen ist es ein eigener Bereich mit dem Titel [title] (Name der App): Beim Öffnen wird er vorgelesen, der
 * erste Halt nennt ihn, „Schließen“ schließt es; die Ebenen darunter blendet `LauncherScreen` so lange aus.
 */
@Composable
internal fun AppPopupLayer(
    title: String,
    anchor: Rect,
    shortcuts: List<AppShortcut>,
    open: Boolean,
    onShortcut: (AppShortcut, android.graphics.Rect?) -> Unit,
    hold: AppHold,
    tileOf: (AppShortcut) -> HomeTile,
    onDismiss: () -> Unit,
    items: @Composable ColumnScope.() -> Unit,
) {
    val dismiss by rememberUpdatedState(onDismiss)
    val closeLabel = stringResource(R.string.home_menu_close)
    val insets = WindowInsets.safeDrawing
    // Fläche, in der das Popup steht (Größe der Ebene ohne die Ränder der sicheren Fläche). Ändert sie sich, solange es
    // offen ist, schließt es: Die Lage der App ist von vorher.
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val area = PopupPlacement.Box(
        left = insets.getLeft(density, direction),
        top = insets.getTop(density),
        right = size.width - insets.getRight(density, direction),
        bottom = size.height - insets.getBottom(density),
    )
    val openedIn = remember { OpenedIn() }
    SideEffect {
        val first = openedIn.area
        when {
            !open -> openedIn.area = null
            size == IntSize.Zero -> Unit
            first == null -> openedIn.area = area
            first != area -> dismiss()
        }
    }
    Box(Modifier.fillMaxSize().onSizeChanged { size = it }) {
        // Hinter dem Popup: nimmt jede Berührung daneben und schließt. Die Ebenen darunter bekommen sie nicht.
        if (open) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            dismiss()
                        }
                    },
            )
        }
        Layout(
            content = {
                Column(
                    Modifier
                        .background(AtriumColors.Sheet, POPUP_SHAPE)
                        .clip(POPUP_SHAPE)
                        // Berührungen auf dem Popup selbst (Ränder, Linie) gehen nicht an die Fläche dahinter.
                        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false) } }
                        .semantics {
                            paneTitle = title
                            contentDescription = title
                            dismiss(label = closeLabel) {
                                dismiss()
                                true
                            }
                        }
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                ) {
                    shortcuts.forEach { ShortcutRow(it, onShortcut, hold, tileOf) }
                    if (shortcuts.isNotEmpty()) {
                        Box(
                            Modifier
                                .padding(vertical = 4.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(AtriumColors.AreaDivider),
                        )
                    }
                    items()
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, constraints ->
            val margin = POPUP_MARGIN.roundToPx()
            val bounds = PopupPlacement.Box(
                left = insets.getLeft(this, layoutDirection) + margin,
                top = insets.getTop(this) + margin,
                right = constraints.maxWidth - insets.getRight(this, layoutDirection) - margin,
                bottom = constraints.maxHeight - insets.getBottom(this) - margin,
            )
            val at = PopupPlacement.Box(
                anchor.left.roundToInt(),
                anchor.top.roundToInt(),
                anchor.right.roundToInt(),
                anchor.bottom.roundToInt(),
            )
            val gap = POPUP_GAP.roundToPx()
            val width = minOf(POPUP_WIDTH.roundToPx(), bounds.width).coerceAtLeast(0)
            val maxHeight = PopupPlacement.maxHeight(at, bounds, gap)
            val card = measurables.single().measure(Constraints(width, width, 0, maxHeight))
            val spot = PopupPlacement.place(at, card.width, card.height, bounds, gap)
            layout(constraints.maxWidth, constraints.maxHeight) { card.place(spot.x, spot.y) }
        }
    }
}

/** Fläche, in der das offene Popup erschien ([AppPopupLayer]); gemerkt ohne neu zu zeichnen. */
private class OpenedIn(var area: PopupPlacement.Box? = null)

/**
 * Eine Verknüpfung im Popup: weißes Symbol (24; leer, wenn die Verknüpfung keins hat) und Name in einer Zeile,
 * mindestens 48 hoch, Text wie die Einträge darunter. Symbol und Name kommen zusammen an. Tippen startet sie mit der Lage
 * der Zeile auf dem Bildschirm. Langes Drücken und Ziehen legt sie als [tileOf] auf einen Platz der Startseite
 * ([tileHold], Schritt 17; das Popup bleibt dabei ausgeblendet offen); Bedienungshilfen bekommen dafür die Aktion „Auf
 * die Startseite“, die einen Platz wählen lässt.
 */
@Composable
private fun ShortcutRow(
    shortcut: AppShortcut,
    onStart: (AppShortcut, android.graphics.Rect?) -> Unit,
    hold: AppHold,
    tileOf: (AppShortcut) -> HomeTile,
) {
    val position = remember { RowPosition() }
    val haptics = LocalHapticFeedback.current
    val homeLabel = stringResource(R.string.app_menu_home)
    val toHome = remember(shortcut, hold, tileOf, homeLabel) {
        listOf(
            CustomAccessibilityAction(homeLabel) {
                hold.startPlacing(tileOf(shortcut))
                true
            },
        )
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onGloballyPositioned { position.coordinates = it }
            // Tippen über clickable; langes Drücken und Ziehen über tileHold, das dahinter steht und die Berührung deshalb
            // zuerst bekommt (wie appHold im App-Menü).
            .clickable { onStart(shortcut, position.screenBounds()) }
            .tileHold(tileOf(shortcut), hold, position, haptics) {}
            .semantics { customActions = toHome }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = shortcut.icon
        if (icon != null) {
            Image(
                remember(icon) { icon.asImageBitmap() },
                contentDescription = null,
                modifier = Modifier.size(AppShortcut.ICON_SIZE_DP.dp),
            )
        } else {
            Spacer(Modifier.size(AppShortcut.ICON_SIZE_DP.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            shortcut.label,
            color = AtriumColors.Text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
