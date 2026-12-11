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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.Monogram
import de.axelcypher.atrium.icons.IconSource

/** Ab dieser Zugstrecke nach unten am Listenanfang schließt das App-Menü. */
private val PULL_TO_CLOSE = 96.dp

/** Kantenlänge der Symbole im App-Menü (docs/design.md). */
private val ICON_SIZE = 40.dp

/**
 * App-Menü, erste Fassung (Schritt 01): Suche oben, darunter alle Apps als Liste mit Symbol (Schritt 02). Die
 * Layouts 1b, 1c und 4c folgen in Schritt 04 (docs/plan.md).
 *
 * Schließen: Zurück, Home-Taste oder am Listenanfang nach unten ziehen.
 */
@Composable
fun AppMenu(
    apps: List<InstalledApp>,
    icons: IconSource,
    query: String,
    onQueryChange: (String) -> Unit,
    onGo: () -> Unit,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    onDetails: (InstalledApp) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val close by rememberUpdatedState(onClose)
    val queryChange by rememberUpdatedState(onQueryChange)
    // Erst leeren, wenn das Menü ganz ausgeblendet ist: sonst springt die Liste während der Animation.
    DisposableEffect(Unit) { onDispose { queryChange("") } }
    val pullPx = with(LocalDensity.current) { PULL_TO_CLOSE.toPx() }
    val pullToClose = remember(pullPx) {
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

    Column(
        modifier
            .fillMaxSize()
            .background(AtriumColors.MenuScrim)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SearchField(
            value = query,
            onValueChange = onQueryChange,
            // Enter startet den besten Treffer, aber nur bei echter Suche (sonst wäre es irgendeine App).
            onGo = onGo,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        if (apps.isEmpty() && query.isNotBlank()) {
            Text(
                stringResource(R.string.no_results),
                color = AtriumColors.TextDim,
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(pullToClose),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(apps, key = { it.entry.key.toString() }) { app ->
                AppRow(app, icons, onLaunch = onLaunch, onDetails = onDetails)
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onGo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hint = stringResource(R.string.search_hint)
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
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onGo() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
            )
        }
        if (value.isNotEmpty()) {
            val clear = stringResource(R.string.search_clear)
            TextButton(onClick = { onValueChange("") }, modifier = Modifier.semantics { contentDescription = clear }) {
                Text("✕", color = AtriumColors.TextDim, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun AppRow(
    app: InstalledApp,
    icons: IconSource,
    onLaunch: (InstalledApp, Rect?) -> Unit,
    onDetails: (InstalledApp) -> Unit,
) {
    // Lage der Zeile nur merken, nicht als Compose-Zustand: sonst setzte jedes Scrollbild alle Zeilen neu zusammen.
    val position = remember { RowPosition() }
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .onGloballyPositioned { position.coordinates = it }
                .combinedClickable(onClick = { onLaunch(app, position.screenBounds()) }, onLongClick = { menu = true })
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            AppIcon(app, icons)
            Spacer(Modifier.width(14.dp))
            Text(
                app.entry.label,
                color = AtriumColors.Text,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (app.entry.isWork) {
                Text(
                    stringResource(R.string.work_badge),
                    color = AtriumColors.TextDim,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_menu_info)) },
                onClick = {
                    menu = false
                    onDetails(app)
                },
            )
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
