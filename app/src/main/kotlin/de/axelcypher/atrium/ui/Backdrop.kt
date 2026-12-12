package de.axelcypher.atrium.ui

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import de.axelcypher.atrium.core.MenuBackdrop
import java.util.function.Consumer

/**
 * Abdunklung der Ebenen über der Startseite (App-Menü, „Versteckte Apps“, Einstellungen, „App wählen …“) als Farbe mit
 * Deckkraft; kommt aus [AtriumTheme] und folgt der Einstellung (docs/architecture.md, „Hintergrund des App-Menüs“).
 */
val LocalMenuScrim = compositionLocalOf { MenuBackdrop.DEFAULT.scrimColor() }

/** Farbe der Abdunklung: [MenuBackdrop.DIM_RGB] mit der eingestellten Deckkraft. */
fun MenuBackdrop.scrimColor(): Color = Color(OPAQUE or MenuBackdrop.DIM_RGB).copy(alpha = dimAlpha)

/** Deckender Alpha-Anteil einer ARGB-Farbe. */
private const val OPAQUE = 0xFF shl 24

/**
 * Dieselbe Feder wie `fadeIn()`/`fadeOut()` ohne Angabe (Standard von Compose): So folgt die Unschärfe der Abdunklung, die
 * mit ihrer Ebene ein- und ausblendet.
 */
private val BlurSpring = spring<Float>(stiffness = Spring.StiffnessMediumLow)

/**
 * Unschärfe des Hintergrundbilds unter dem Fenster von Atrium, solange eine abdunkelnde Ebene offen ist ([covered]):
 * `Window.setBackgroundBlurRadius` mit dem Radius aus [backdrop], der beim Ein- und Ausblenden von 0 bis zum vollen Wert
 * mitläuft. Gesetzt wird nur, wenn sich der Radius in ganzen Pixeln ändert; das kostet keinen Aufruf beim Fenster-Manager
 * (der Radius geht mit dem nächsten Frame an die Darstellung). Ist Unschärfe am Gerät aus, setzt das System selbst 0;
 * dann wirkt nur die Abdunklung. Geschlossen ist der Radius 0, die Startseite also scharf und ohne Kosten.
 */
@Composable
fun WindowBlur(covered: Boolean, backdrop: MenuBackdrop) {
    val window = LocalActivity.current?.window ?: return
    val density = LocalDensity.current.density
    val current by rememberUpdatedState(backdrop)
    val progress = remember { Animatable(if (covered) 1f else 0f) }
    LaunchedEffect(covered) { progress.animateTo(if (covered) 1f else 0f, BlurSpring) }
    LaunchedEffect(window, density) {
        // snapshotFlow meldet nur geänderte Werte.
        snapshotFlow { current.blurRadiusPx(density, progress.value) }.collect { window.setBackgroundBlurRadius(it) }
    }
}

/**
 * Ob das Gerät gerade Unschärfe zwischen Fenstern zeigt (`WindowManager.isCrossWindowBlurEnabled`); aus z. B. im
 * Energiesparmodus oder mit „Transparenz und Unschärfe reduzieren“. Wechsel meldet der Listener, solange der Aufrufer
 * angezeigt wird.
 */
@Composable
fun rememberCrossWindowBlur(): Boolean {
    val context = LocalContext.current
    val windowManager = remember(context) { context.getSystemService(WindowManager::class.java) }
    var enabled by remember(windowManager) { mutableStateOf(windowManager?.isCrossWindowBlurEnabled ?: false) }
    DisposableEffect(windowManager) {
        val listener = Consumer<Boolean> { enabled = it }
        // Meldet sich sofort einmal mit dem aktuellen Zustand, dann bei jedem Wechsel (auf dem Main-Thread).
        windowManager?.addCrossWindowBlurEnabledListener(listener)
        onDispose { windowManager?.removeCrossWindowBlurEnabledListener(listener) }
    }
    return enabled
}
