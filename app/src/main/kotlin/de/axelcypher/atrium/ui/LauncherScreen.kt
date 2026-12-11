package de.axelcypher.atrium.ui

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AreaError
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.MenuContent
import de.axelcypher.atrium.icons.IconSource

/** Ab dieser Zugstrecke nach oben öffnet sich das App-Menü. */
private val SWIPE_TO_OPEN = 64.dp

/** Was der Startbildschirm anzeigt; alles kommt aus dem [de.axelcypher.atrium.LauncherViewModel]. */
data class LauncherState(
    /** Inhalt des App-Menüs: Abschnitte nach Bereichen oder Suchtreffer, ohne versteckte Apps. */
    val menu: MenuContent<InstalledApp>,
    /** Bereiche für „Bereich …“ (Auswahl und aktueller Bereich einer App). */
    val areas: Areas,
    /** Versteckte Apps, alphabetisch. */
    val hiddenApps: List<InstalledApp>,
    val icons: IconSource,
    val query: String,
    val menuOpen: Boolean,
    val homeMenuOpen: Boolean,
    val hiddenOpen: Boolean,
    val versionLabel: String,
)

/** Alles, was der Startbildschirm auslösen kann. */
interface LauncherActions {
    fun openMenu()
    fun openHomeMenu()
    fun closeHomeMenu()
    fun goHome()
    fun setQuery(value: String)
    fun launch(app: InstalledApp, bounds: Rect?)
    /** Enter im Suchfeld: startet den besten Treffer der aktuellen Suche, falls es einen gibt. */
    fun launchBestMatch()
    fun showDetails(app: InstalledApp)
    fun changeWallpaper()
    fun chooseHomeApp()
    /** Öffnet die Liste der versteckten Apps. */
    fun openHidden()
    /** Ordnet [app] dem Bereich [areaId] zu. */
    fun assignArea(app: InstalledApp, areaId: String)
    /** Legt den Bereich [name] an und ordnet [app] ihm zu; bei ungültigem Namen der Grund, dann ändert sich nichts. */
    fun createArea(app: InstalledApp, name: String): AreaError?
    fun hide(app: InstalledApp)
    fun unhide(app: InstalledApp)
}

/**
 * Startbildschirm (Schritt 01): Hintergrundbild, Wischen nach oben oder der Griff unten öffnet das App-Menü,
 * langes Drücken das Startmenü (mit den versteckten Apps, Schritt 03). Widgets, Schnellzugriffe und Dock folgen in
 * Schritt 05 (docs/plan.md).
 */
@Composable
fun LauncherScreen(state: LauncherState, actions: LauncherActions) {
    BackHandler(enabled = state.menuOpen || state.homeMenuOpen || state.hiddenOpen) { actions.goHome() }

    Box(Modifier.fillMaxSize()) {
        HomeSurface(onOpenMenu = actions::openMenu, onHomeMenu = actions::openHomeMenu)

        AnimatedVisibility(
            visible = state.menuOpen,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            AppMenu(
                content = state.menu,
                areas = state.areas,
                icons = state.icons,
                query = state.query,
                actions = actions,
            )
        }

        AnimatedVisibility(
            visible = state.hiddenOpen,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            HiddenApps(apps = state.hiddenApps, icons = state.icons, actions = actions)
        }

        AnimatedVisibility(visible = state.homeMenuOpen, enter = fadeIn(), exit = fadeOut()) {
            HomeMenu(
                versionLabel = state.versionLabel,
                onWallpaper = actions::changeWallpaper,
                onHomeApp = actions::chooseHomeApp,
                onHidden = actions::openHidden,
                onClose = actions::closeHomeMenu,
            )
        }
    }
}

@Composable
private fun HomeSurface(onOpenMenu: () -> Unit, onHomeMenu: () -> Unit) {
    val open by rememberUpdatedState(onOpenMenu)
    val longPress by rememberUpdatedState(onHomeMenu)
    val threshold = with(LocalDensity.current) { SWIPE_TO_OPEN.toPx() }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(threshold) {
                var dragged = 0f
                var fired = false // höchstens einmal je Geste öffnen
                detectVerticalDragGestures(
                    onDragStart = {
                        dragged = 0f
                        fired = false
                    },
                    onVerticalDrag = { change, dy ->
                        change.consume()
                        dragged += dy
                        if (!fired && dragged <= -threshold) {
                            fired = true
                            open()
                        }
                    },
                )
            }
            .pointerInput(Unit) { detectTapGestures(onLongPress = { longPress() }) },
    ) {
        val label = stringResource(R.string.open_apps)
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 8.dp)
                .size(width = 96.dp, height = 40.dp)
                .clickable(role = Role.Button, onClick = onOpenMenu)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(width = 40.dp, height = 5.dp)
                    .background(AtriumColors.Text.copy(alpha = 0.6f), RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
private fun HomeMenu(
    versionLabel: String,
    onWallpaper: () -> Unit,
    onHomeApp: () -> Unit,
    onHidden: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(AtriumColors.DialogScrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(AtriumColors.Sheet, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                // Klicks auf das Blatt selbst sollen es nicht schließen.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .navigationBarsPadding()
                .padding(vertical = 12.dp),
        ) {
            MenuEntry(stringResource(R.string.home_menu_wallpaper)) {
                onClose()
                onWallpaper()
            }
            MenuEntry(stringResource(R.string.home_menu_home_app)) {
                onClose()
                onHomeApp()
            }
            // Schließt das Startmenü selbst (LauncherViewModel.openHidden).
            MenuEntry(stringResource(R.string.home_menu_hidden), onHidden)
            MenuEntry(stringResource(R.string.home_menu_close), onClose)
            Text(
                versionLabel,
                color = AtriumColors.TextDim,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun MenuEntry(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = AtriumColors.Text,
        fontSize = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
    )
}
