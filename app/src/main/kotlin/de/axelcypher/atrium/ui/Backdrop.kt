package de.axelcypher.atrium.ui

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toIntSize
import androidx.core.graphics.createBitmap
import de.axelcypher.atrium.core.BackdropWay
import de.axelcypher.atrium.core.GaussBlur
import de.axelcypher.atrium.core.MenuBackdrop
import de.axelcypher.atrium.core.PixelRect
import de.axelcypher.atrium.core.WallpaperCrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.function.Consumer

/**
 * Abdunklung der Ebenen über der Startseite (App-Menü, „Versteckte Apps“, Einstellungen, „App wählen …“) als Farbe mit
 * Deckkraft; kommt aus [AtriumTheme] und folgt der Einstellung (docs/architecture.md, „Hintergrund des App-Menüs“).
 */
val LocalMenuScrim = compositionLocalOf { MenuBackdrop.DEFAULT.scrimColor() }

/**
 * Farbe der Abdunklung: [MenuBackdrop.DIM_RGB] mit der Deckkraft auf dem Weg [way] (Schritt 21: ohne jede Unschärfe des
 * Hintergrundbilds mindestens [BackdropWay.MIN_DIM_PERCENT_SHARP], sonst wie eingestellt).
 */
fun MenuBackdrop.scrimColor(way: BackdropWay = BackdropWay.SYSTEM): Color =
    Color(OPAQUE or MenuBackdrop.DIM_RGB).copy(alpha = way.dimAlpha(this))

/**
 * Wie das Hintergrundbild unter den Ebenen verwischt wird (Schritt 21, aus [AtriumTheme]): Weg [way], ob das Gerät gerade
 * Unschärfe zwischen Fenstern zeigt ([crossWindowBlur]) und Atriums Kopie des Hintergrundbilds ([copy], nur auf dem Weg
 * [BackdropWay.OWN] gezeichnet).
 */
@Immutable
class MenuWallpaper(val way: BackdropWay, val crossWindowBlur: Boolean, val copy: ImageBitmap?)

/** [MenuWallpaper] der Oberfläche; gesetzt in [AtriumTheme]. */
val LocalMenuWallpaper = compositionLocalOf { MenuWallpaper(BackdropWay.SYSTEM, crossWindowBlur = true, copy = null) }

/** Deckender Alpha-Anteil einer ARGB-Farbe. */
private const val OPAQUE = 0xFF shl 24

/**
 * Dieselbe Feder wie `fadeIn()`/`fadeOut()` ohne Angabe (Standard von Compose): So folgt die Unschärfe der Abdunklung, die
 * mit ihrer Ebene ein- und ausblendet.
 */
private val BlurSpring = spring<Float>(stiffness = Spring.StiffnessMediumLow)

/**
 * Unschärfe unter den Ebenen, solange eine abdunkelnde Ebene offen ist ([rememberMenuBlur]): [progress] läuft mit einer
 * Feder beim Ein- und Ausblenden von 0 bis 1 und zurück, [radiusPx] ist der Radius dazu ([MenuBackdrop.blurRadiusPx],
 * höchstens [MenuBackdrop.MAX_BLUR_PX]), [fullRadiusPx] der Radius bei offener Ebene. Hintergrundbild ([WindowBlur] bzw.
 * [OwnWallpaperBlur]) und Startseite ([menuBlur]) nutzen dieselben Werte, verwischen also gleich stark und gleichzeitig.
 * Die Werte lesen Animation und Einstellung erst beim Zugriff: In `snapshotFlow`, `graphicsLayer` oder beim Zeichnen
 * gelesen, löst ein neuer Wert weder Neuaufbau noch neues Layout aus.
 */
@Stable
class MenuBlur internal constructor(
    private val progressOf: () -> Float,
    private val backdropOf: () -> MenuBackdrop,
    private val density: Float,
) {
    /** Anteil der Einblendung: 0 geschlossen, 1 offen. */
    val progress: Float get() = progressOf().coerceIn(0f, 1f)

    /** Radius jetzt, in ganzen Pixeln; geschlossen 0. */
    val radiusPx: Int get() = backdropOf().blurRadiusPx(density, progressOf())

    /** Radius bei offener Ebene, in ganzen Pixeln; 0 bei Unschärfe 0. */
    val fullRadiusPx: Int get() = backdropOf().blurRadiusPx(density, 1f)
}

/**
 * [MenuBlur] für die Ebenen, solange eine abdunkelnde Ebene offen ist ([covered]), mit den Werten aus [backdrop]; die
 * Feder ist dieselbe wie bei `fadeIn`/`fadeOut`.
 */
@Composable
fun rememberMenuBlur(covered: Boolean, backdrop: MenuBackdrop): MenuBlur {
    val density = LocalDensity.current.density
    val current by rememberUpdatedState(backdrop)
    val progress = remember { Animatable(if (covered) 1f else 0f) }
    LaunchedEffect(covered) { progress.animateTo(if (covered) 1f else 0f, BlurSpring) }
    return remember(progress, density) { MenuBlur({ progress.value }, { current }, density) }
}

/**
 * Unschärfe des Hintergrundbilds unter dem Fenster von Atrium mit dem Radius aus [blur] ([rememberMenuBlur]):
 * `Window.setBackgroundBlurRadius`. Gesetzt wird nur, wenn sich der Radius in ganzen Pixeln ändert; das kostet keinen
 * Aufruf beim Fenster-Manager (der Radius geht mit dem nächsten Frame an die Darstellung). Ist Unschärfe zwischen
 * Fenstern am Gerät aus oder nicht unterstützt, setzt das System selbst 0; dann bleibt das Hintergrundbild scharf.
 * Geschlossen ist der Radius 0, ohne Unschärfe und ohne Kosten.
 */
@Composable
fun WindowBlur(blur: MenuBlur) {
    val window = LocalActivity.current?.window ?: return
    LaunchedEffect(window, blur) {
        // snapshotFlow meldet nur geänderte Werte.
        snapshotFlow { blur.radiusPx }.collect { window.setBackgroundBlurRadius(it) }
    }
}

/**
 * Atriums eigene Unschärfe des Hintergrundbilds (Schritt 21), wo das Gerät keine Unschärfe zwischen Fenstern zeigt: Auf
 * dem Weg [BackdropWay.OWN] ([LocalMenuWallpaper]) zeichnet sie die verwischte Kopie des Hintergrundbilds über das echte,
 * mittig zugeschnitten wie das Bild beim System ([WallpaperCrop.centerCrop]; Atrium hat es beim Setzen schon auf den
 * Bildschirm zugeschnitten). Verwischt wird einmal im Hintergrund ([blurCopy]), neu nur bei anderer Kopie, anderem Radius
 * oder anderer Größe, nicht in jedem Bild; bis dahin bleibt die vorige. Ein- und ausgeblendet wird sie mit
 * [MenuBlur.progress], also mit derselben Feder wie die Ebenen und die Startseite; geschlossen zeichnet sie nichts. Gehört
 * als Erstes unter die Startseite.
 */
@Composable
fun OwnWallpaperBlur(blur: MenuBlur) {
    val wallpaper = LocalMenuWallpaper.current
    val copy = wallpaper.copy?.takeIf { wallpaper.way == BackdropWay.OWN } ?: return
    var size by remember { mutableStateOf(IntSize.Zero) }
    val radius = blur.fullRadiusPx
    val blurred by produceState<BlurredCopy?>(null, copy, radius, size) {
        if (size.width > 0 && size.height > 0) value = withContext(Dispatchers.Default) { blurCopy(copy, radius, size) }
    }
    Spacer(
        Modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .drawBehind {
                val shown = blurred ?: return@drawBehind
                val alpha = blur.progress
                if (alpha <= 0f) return@drawBehind
                val crop = shown.crop
                drawImage(
                    shown.image,
                    srcOffset = IntOffset(crop.left, crop.top),
                    srcSize = IntSize(crop.width, crop.height),
                    dstSize = this.size.toIntSize(),
                    alpha = alpha,
                )
            },
    )
}

/** Verwischte Kopie [image] und ihr Ausschnitt [crop] für die Fläche, für die sie gerechnet wurde. */
private class BlurredCopy(val image: ImageBitmap, val crop: PixelRect)

/**
 * Verwischt [copy] so, dass sie auf der Fläche [view] wie der Radius [radiusPx] wirkt ([WallpaperCrop.sigmaOnCopy]), mit
 * [GaussBlur] ohne Grafik-Hardware. Nicht auf dem Main-Thread.
 */
private fun blurCopy(copy: ImageBitmap, radiusPx: Int, view: IntSize): BlurredCopy {
    val crop = WallpaperCrop.centerCrop(copy.width, copy.height, view.width, view.height)
    val pixels = IntArray(copy.width * copy.height)
    copy.readPixels(pixels)
    GaussBlur.blur(pixels, copy.width, copy.height, WallpaperCrop.sigmaOnCopy(radiusPx, crop.width, view.width))
    val bitmap = createBitmap(copy.width, copy.height)
    bitmap.setPixels(pixels, 0, copy.width, 0, 0, copy.width, copy.height)
    return BlurredCopy(bitmap.asImageBitmap(), crop)
}

/**
 * Verwischt diesen Inhalt (die Startseite unter den Ebenen) mit dem Radius aus [blur] ([rememberMenuBlur]), wie das
 * Benachrichtigungsfeld alles darunter verwischt. Das ist Zeichnen in Atrium selbst (`RenderEffect`, ab API 31): Es
 * wirkt auch, wenn Unschärfe zwischen Fenstern am Gerät aus ist. Der Radius wird nur in der Ebene gelesen; ändert er
 * sich, bekommt nur sie einen neuen Effekt, ohne Neuaufbau und ohne neues Layout. Bei 0 hat die Ebene keinen Effekt
 * ([menuBlurEffect]), der Inhalt ist scharf wie ohne sie.
 */
fun Modifier.menuBlur(blur: MenuBlur): Modifier = graphicsLayer { renderEffect = menuBlurEffect(blur.radiusPx) }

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
 * Wechsel meldet der Listener, solange der Aufrufer Teil der Oberfläche ist (seit Schritt 21 [AtriumTheme], also die
 * ganze Zeit).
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
