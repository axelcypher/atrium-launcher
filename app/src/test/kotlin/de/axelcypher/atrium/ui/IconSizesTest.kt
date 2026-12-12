package de.axelcypher.atrium.ui

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Symbole werden nur verkleinert gezeichnet (docs/design.md, „Startseite“), keins über der geladenen Größe. */
class IconSizesTest {
    @Test
    fun `Dock wie im Entwurf nachgebessert - Symbol 44, Knopf 60`() {
        assertEquals(44.dp, DOCK_ICON)
        assertEquals(60.dp, DOCK_BUTTON)
    }

    @Test
    fun `kein Symbol ist groesser als die geladenen Bitmaps`() {
        listOf(ICON_SIZE, SMALL_ICON_SIZE, SHORTCUT_ICON, DOCK_ICON).forEach {
            assertTrue("$it > $ICON_BITMAP_SIZE", it <= ICON_BITMAP_SIZE)
        }
    }
}
