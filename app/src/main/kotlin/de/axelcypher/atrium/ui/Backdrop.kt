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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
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
 * Radius der Unschärfe unter den Ebenen in Pixeln, solange eine abdunkelnde Ebene offen ist ([covered]): Er läuft mit
 * einer Feder beim Ein- und Ausblenden von 0 bis zum vollen Wert aus [backdrop] ([MenuBackdrop.blurRadiusPx], höchstens
 * [MenuBackdrop.MAX_BLUR_PX]) und zurück; geschlossen ist er 0. Hintergrundbild ([WindowBlur]) und Startseite
 * ([menuBlur]) nutzen denselben Wert, verwischen also gleich stark und gleichzeitig. Geliefert wird eine Funktion, die
 * Animation und Einstellung erst beim Aufruf liest: In `snapshotFlow` bzw. `graphicsLayer` gelesen, löst ein neuer Wert
 * weder Neuaufbau noch neues Layout aus.
 */
@Composable
fun rememberMenuBlur(covered: Boolean, backdrop: MenuBackdrop): () -> Int {
    val density = LocalDensity.current.density
    val current by rememberUpdatedState(backdrop)
    val progress = remember { Animatable(if (covered) 1f else 0f) }
    LaunchedEffect(covered) { progress.animateTo(if (covered) 1f else 0f, BlurSpring) }
    return remember(progress, density) { { current.blurRadiusPx(density, progress.value) } }
}

/**
 * Unschärfe des Hintergrundbilds unter dem Fenster von Atrium mit dem Radius aus [radiusPx] ([rememberMenuBlur]):
 * `Window.setBackgroundBlurRadius`. Gesetzt wird nur, wenn sich der Radius in ganzen Pixeln ändert; das kostet keinen
 * Aufruf beim Fenster-Manager (der Radius geht mit dem nächsten Frame an die Darstellung). Ist Unschärfe zwischen
 * Fenstern am Gerät aus oder nicht unterstützt, setzt das System selbst 0; dann bleibt das Hintergrundbild scharf.
 * Geschlossen ist der Radius 0, ohne Unschärfe und ohne Kosten.
 */
@Composable
fun WindowBlur(radiusPx: () -> Int) {
    val window = LocalActivity.current?.window ?: return
    LaunchedEffect(window, radiusPx) {
        // snapshotFlow meldet nur geänderte Werte.
        snapshotFlow(radiusPx).collect { window.setBackgroundBlurRadius(it) }
    }
}

/**
 * Verwischt diesen Inhalt (die Startseite unter den Ebenen) mit dem Radius aus [radiusPx] ([rememberMenuBlur]), wie das
 * Benachrichtigungsfeld alles darunter verwischt. Das ist Zeichnen in Atrium selbst (`RenderEffect`, ab API 31): Es
 * wirkt auch, wenn Unschärfe zwischen Fenstern am Gerät aus ist. Der Radius wird nur in der Ebene gelesen; ändert er
 * sich, bekommt nur sie einen neuen Effekt, ohne Neuaufbau und ohne neues Layout. Bei 0 hat die Ebene keinen Effekt
 * ([menuBlurEffect]), der Inhalt ist scharf wie ohne sie.
 */
fun Modifier.menuBlur(radiusPx: () -> Int): Modifier = graphicsLayer { renderEffect = menuBlurEffect(radiusPx()) }

/**
 * Effekt zum Radius [px]: keiner bei 0 oder darunter, sonst Unschärfe mit dem Radius in beiden Richtungen; an den
 * Rändern gilt der Randpixel weiter (`TileMode.Clamp`, wie bei `Modifier.blur`), damit der Rand nicht ausbleicht.
 * Gleiche Radien ergeben gleiche Effekte, die Ebene ändert sich dann nicht.
 */
fun menuBlurEffect(px: Int): RenderEffect? =
    if (px > 0) BlurEffect(px.toFloat(), px.toFloat(), TileMode.Clamp) else null

/**
 * Ob das Gerät gerade Unschärfe zwischen Fenstern zeigt (`WindowManager.isCrossWindowBlurEnabled`); aus z. B. im
 * Energiesparmodus, mit „Transparenz und Unschärfe reduzieren“ oder dauerhaft, wenn das Gerät sie nicht unterstützt.
 * Wechsel meldet der Listener, solange der Aufrufer angezeigt wird.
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
