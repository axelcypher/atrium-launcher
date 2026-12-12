package de.axelcypher.atrium.settings

import de.axelcypher.atrium.core.MenuLayout
import org.junit.Assert.assertEquals
import org.junit.Test

/** Speicherform des Layouts ([MenuLayoutStore.decode], [MenuLayoutStore.encode]), für Speichern und Sicherung gleich. */
class MenuLayoutCodecTest {
    @Test
    fun `hin und zurueck bleibt gleich`() {
        for (layout in MenuLayout.entries) assertEquals(layout, MenuLayoutStore.decode(MenuLayoutStore.encode(layout)))
    }

    @Test
    fun `Schluessel und Kennung wie bisher`() {
        assertEquals(mapOf("menu_layout" to MenuLayout.RAIL_LEFT.id), MenuLayoutStore.encode(MenuLayout.RAIL_LEFT))
    }

    @Test
    fun `fehlend, unbekannt oder anderer Typ ergibt den Standard`() {
        assertEquals(MenuLayout.DEFAULT, MenuLayoutStore.decode(emptyMap<String, Any>()))
        assertEquals(MenuLayout.DEFAULT, MenuLayoutStore.decode(mapOf("menu_layout" to "spirale")))
        assertEquals(MenuLayout.DEFAULT, MenuLayoutStore.decode(mapOf("menu_layout" to 3)))
    }

    @Test
    fun `fremde Schluessel stoeren nicht`() {
        val values = mapOf("menu_layout" to MenuLayout.RAIL_LEFT.id, "menu_blur_dp" to 24, "calendar_asked" to true)
        assertEquals(MenuLayout.RAIL_LEFT, MenuLayoutStore.decode(values))
    }
}
