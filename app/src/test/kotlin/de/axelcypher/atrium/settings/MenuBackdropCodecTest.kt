package de.axelcypher.atrium.settings

import de.axelcypher.atrium.core.MenuBackdrop
import org.junit.Assert.assertEquals
import org.junit.Test

/** Speicherform von Unschärfe und Abdunklung ([MenuBackdropCodec]). */
class MenuBackdropCodecTest {
    @Test
    fun `ohne gespeicherte Werte gilt der Standard`() {
        assertEquals(MenuBackdrop.DEFAULT, MenuBackdropCodec.decode(emptyMap<String, Any?>()))
    }

    @Test
    fun `Schluessel wie in der Schritt-Datei`() {
        assertEquals(
            mapOf("menu_blur_dp" to 48, "menu_dim_percent" to 55),
            MenuBackdropCodec.encode(MenuBackdrop.DEFAULT),
        )
    }

    @Test
    fun `fremde Schluessel stoeren nicht`() {
        val values = mapOf("menu_layout" to "rail-left", "calendar_days" to 14, "calendar_asked" to true)
        assertEquals(MenuBackdrop.DEFAULT, MenuBackdropCodec.decode(values))
    }

    @Test
    fun `gespeicherte Werte werden gelesen`() {
        val values = mapOf("menu_blur_dp" to 0, "menu_dim_percent" to 90)
        assertEquals(MenuBackdrop(0, 90), MenuBackdropCodec.decode(values))
    }

    @Test
    fun `hin und zurueck bleibt gleich`() {
        val all = MenuBackdrop.BLUR_STEPS.flatMap { blur -> MenuBackdrop.DIM_STEPS.map { dim -> MenuBackdrop(blur, dim) } }
        for (value in all) assertEquals(value, MenuBackdropCodec.decode(MenuBackdropCodec.encode(value)))
    }

    @Test
    fun `unlesbare Werte gelten je Wert als Standard`() {
        val wrongType = mapOf("menu_blur_dp" to "48", "menu_dim_percent" to 30)
        assertEquals(MenuBackdrop(48, 30), MenuBackdropCodec.decode(wrongType))
        val wrongDim = mapOf("menu_blur_dp" to 16, "menu_dim_percent" to 0.5f)
        assertEquals(MenuBackdrop(16, 55), MenuBackdropCodec.decode(wrongDim))
        val nulls = mapOf("menu_blur_dp" to null, "menu_dim_percent" to 40L)
        assertEquals(MenuBackdrop.DEFAULT, MenuBackdropCodec.decode(nulls))
        val sets = mapOf("menu_blur_dp" to setOf("1"), "menu_dim_percent" to true)
        assertEquals(MenuBackdrop.DEFAULT, MenuBackdropCodec.decode(sets))
    }

    @Test
    fun `Zahlen ausserhalb oder zwischen den Schritten werden gezogen`() {
        assertEquals(MenuBackdrop(64, 90), MenuBackdropCodec.decode(mapOf("menu_blur_dp" to 500, "menu_dim_percent" to 100)))
        assertEquals(MenuBackdrop(0, 0), MenuBackdropCodec.decode(mapOf("menu_blur_dp" to -8, "menu_dim_percent" to -5)))
        assertEquals(MenuBackdrop(12, 35), MenuBackdropCodec.decode(mapOf("menu_blur_dp" to 13, "menu_dim_percent" to 36)))
    }
}
