package de.axelcypher.atrium.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.MonotonicFrameClock
import de.axelcypher.atrium.core.MenuBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Review-Test zu Schritt 15, Versuch 2: Die Feder aus `rememberMenuBlur` (dieselbe wie `fadeIn`/`fadeOut`, Standard von
 * Compose) läuft hier Frame für Frame mit 60 Bildern je Sekunde, ohne Gerät. Geprüft wird, was Hintergrundbild
 * (`WindowBlur`) und Startseite (`menuBlur`) in jedem Frame bekommen: Radius monoton, am Ende genau 0 bzw. kein Effekt,
 * gekappt auf 150 px, und wie oft sich der Effekt der Startseite während der Animation ändert.
 * Gehört nach `app/src/test/kotlin/de/axelcypher/atrium/ui/`.
 */
class MenuBlurAnimationReviewTest {
    /** Frame-Uhr mit 60 Bildern je Sekunde; zählt die Frames. */
    private class FrameClock : MonotonicFrameClock {
        var frames = 0
        private var nanos = 0L
        override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R {
            frames++
            nanos += 16_666_667L
            return onFrame(nanos)
        }
    }

    /** Wie in `Backdrop.kt` (`BlurSpring`, privat). */
    private val blurSpring = spring<Float>(stiffness = Spring.StiffnessMediumLow)

    /** Radien je Frame, wenn die Feder von [from] nach [to] läuft. */
    private fun run(backdrop: MenuBackdrop, density: Float, from: Float, to: Float): List<Int> {
        val progress = Animatable(from)
        val radii = mutableListOf(backdrop.blurRadiusPx(density, progress.value))
        runBlocking(FrameClock()) {
            progress.animateTo(to, blurSpring) { radii += backdrop.blurRadiusPx(density, value) }
        }
        radii += backdrop.blurRadiusPx(density, progress.value)
        return radii
    }

    @Test
    fun `Schliessen endet genau bei 0, die Startseite hat danach keinen Effekt`() {
        for (density in listOf(2.625f, 2.8125f, 3.5f)) {
            for (blur in MenuBackdrop.BLUR_STEPS) {
                val radii = run(MenuBackdrop(blurDp = blur), density, from = 1f, to = 0f)
                for (i in 1 until radii.size) assertTrue("$blur dp/$density: ${radii[i]} > ${radii[i - 1]}", radii[i] <= radii[i - 1])
                assertEquals(0, radii.last())
                assertNull(menuBlurEffect(radii.last()))
                assertTrue(radii.all { it in 0..MenuBackdrop.MAX_BLUR_PX })
            }
        }
    }

    @Test
    fun `Oeffnen steigt monoton bis zum gekappten Wert`() {
        val radii = run(MenuBackdrop(blurDp = 64), 3.5f, from = 0f, to = 1f)
        for (i in 1 until radii.size) assertTrue("${radii[i]} < ${radii[i - 1]}", radii[i] >= radii[i - 1])
        assertEquals(0, radii.first())
        assertEquals(MenuBackdrop.MAX_BLUR_PX, radii.last())
    }

    @Test
    fun `Unschaerfe 0 ergibt in keinem Frame einen Effekt`() {
        val radii = run(MenuBackdrop(blurDp = 0), 3.5f, from = 0f, to = 1f) + run(MenuBackdrop(blurDp = 0), 3.5f, 1f, 0f)
        assertTrue(radii.all { menuBlurEffect(it) == null })
    }

    @Test
    fun `Abbrechen mitten im Oeffnen und Schliessen endet ohne Effekt`() {
        val backdrop = MenuBackdrop.DEFAULT
        val progress = Animatable(0f)
        runBlocking(FrameClock()) {
            // Fünf Frames öffnen, dann zurück (Zurück-Taste mitten in der Animation).
            var frames = 0
            try {
                progress.animateTo(1f, blurSpring) { if (++frames == 5) throw StopOpening() }
            } catch (_: StopOpening) {
                // abgebrochen wie ein neuer LaunchedEffect(covered)
            }
            assertTrue(progress.value > 0f)
            progress.animateTo(0f, blurSpring)
        }
        assertNull(menuBlurEffect(backdrop.blurRadiusPx(3f, progress.value)))
    }

    @Test
    fun `Effekt der Startseite aendert sich nur bei neuem ganzen Pixel`() {
        // So oft bekommt die Ebene beim Schließen einen neuen Effekt (und die Darstellung filtert neu); gleiche Pixel
        // ergeben gleiche Effekte, die graphicsLayer dann nicht als geändert zählt.
        val radii = run(MenuBackdrop.DEFAULT, 2.8125f, from = 1f, to = 0f)
        val effects = radii.map(::menuBlurEffect)
        val changes = effects.zipWithNext().count { (a, b) -> a != b }
        assertEquals(radii.zipWithNext().count { (a, b) -> a != b }, changes)
        assertTrue("Animation zu lang: ${radii.size} Frames", radii.size in 10..60)
    }

    @Test
    fun `Grenze 150 px greift bei 3,5 Pixeln je dp ab 44 dp wie dokumentiert`() {
        assertEquals(140, MenuBackdrop(blurDp = 40).blurRadiusPx(3.5f, 1f))
        assertEquals(MenuBackdrop.MAX_BLUR_PX, MenuBackdrop(blurDp = 44).blurRadiusPx(3.5f, 1f))
        // Darüber ändert „+“ an der Unschärfe nichts mehr: 44 bis 64 dp sehen gleich aus.
        val capped = (44..64 step 4).map { MenuBackdrop(blurDp = it).blurRadiusPx(3.5f, 1f) }.toSet()
        assertEquals(setOf(MenuBackdrop.MAX_BLUR_PX), capped)
    }

    /** Bricht ab wie ein neuer `LaunchedEffect(covered)` (Abbruch der Koroutine). */
    private class StopOpening : CancellationException("geschlossen")
}
