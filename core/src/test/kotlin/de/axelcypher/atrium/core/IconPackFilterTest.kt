package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class IconPackFilterTest {
    private fun filter(block: IconPackFilter.Builder.() -> Unit) = IconPackFilter.Builder().apply(block).build()

    private fun fixed(name: String) = IconPackSymbol.Fixed(name)

    @Test
    fun `genaue Komponente`() {
        val f = filter {
            item("ComponentInfo{com.example.mail/com.example.mail.MainActivity}", "example_mail")
            item("ComponentInfo{com.example.mail/com.example.mail.Compose}", "example_mail_compose")
        }
        assertEquals(fixed("example_mail"), f.find("com.example.mail", "com.example.mail.MainActivity"))
        assertEquals(fixed("example_mail_compose"), f.find("com.example.mail", "com.example.mail.Compose"))
        assertEquals(2, f.size)
    }

    @Test
    fun `relative Klasse und Leerzeichen am Rand`() {
        val f = filter {
            item("ComponentInfo{com.example.notes/.Start}", "example_notes")
            item("  ComponentInfo{ com.example.maps / .ui.Map }\n", " example_maps ")
            item("componentinfo{com.example.clock/com.example.clock.Main}", "example_clock")
        }
        assertEquals(fixed("example_notes"), f.find("com.example.notes", "com.example.notes.Start"))
        assertEquals(fixed("example_maps"), f.find("com.example.maps", "com.example.maps.ui.Map"))
        assertEquals(fixed("example_clock"), f.find("com.example.clock", "com.example.clock.Main"))
    }

    @Test
    fun `Rueckfall auf den ersten Eintrag des Pakets`() {
        val f = filter {
            item("ComponentInfo{com.example.shop/com.example.shop.Old}", "shop_old")
            item("ComponentInfo{com.example.shop/com.example.shop.Older}", "shop_older")
            item("ComponentInfo{com.example.shop/com.example.shop.Main}", "shop_main")
        }
        // Andere Start-Activity als im Pack: erster Eintrag des Pakets in Reihenfolge der Datei.
        assertEquals(fixed("shop_old"), f.find("com.example.shop", "com.example.shop.Launcher"))
        // Genaue Activity schlägt den Rückfall, auch wenn sie später in der Datei steht.
        assertEquals(fixed("shop_main"), f.find("com.example.shop", "com.example.shop.Main"))
    }

    @Test
    fun `Kalendersymbol mit Tag`() {
        val f = filter {
            calendar("ComponentInfo{com.example.calendar/com.example.calendar.Main}", "example_calendar_")
        }
        val symbol = f.find("com.example.calendar", "com.example.calendar.Main")
        assertEquals(IconPackSymbol.Calendar("example_calendar_"), symbol)
        assertEquals("example_calendar_1", symbol?.drawableName(1))
        assertEquals("example_calendar_31", symbol?.drawableName(31))
        assertThrows(IllegalArgumentException::class.java) { symbol?.drawableName(0) }
        assertThrows(IllegalArgumentException::class.java) { symbol?.drawableName(32) }
        // Rückfall auf das Paket gilt auch für Kalendersymbole; feste Symbole ignorieren den Tag.
        assertEquals(symbol, f.find("com.example.calendar", "com.example.calendar.Other"))
        assertEquals("x", fixed("x").drawableName(0))
    }

    @Test
    fun `doppelte Eintraege - der erste gilt`() {
        val f = filter {
            item("ComponentInfo{com.example.chat/com.example.chat.Main}", "chat_first")
            item("ComponentInfo{com.example.chat/com.example.chat.Main}", "chat_second")
            calendar("ComponentInfo{com.example.chat/com.example.chat.Main}", "chat_calendar_")
        }
        assertEquals(fixed("chat_first"), f.find("com.example.chat", "com.example.chat.Main"))
        assertEquals(1, f.size)
    }

    @Test
    fun `kaputte Eintraege werden uebersprungen`() {
        val b = IconPackFilter.Builder()
        val broken = listOf(
            null to "fehlende_komponente",
            "ComponentInfo{com.example.a/com.example.a.Main}" to null,
            "ComponentInfo{com.example.a/com.example.a.Main}" to "  ",
            "com.example.a/com.example.a.Main" to "ohne_rahmen",
            "ComponentInfo{com.example.a/com.example.a.Main" to "ohne_klammer_zu",
            "ComponentInfo{:LAUNCHER_ACTION_APP_DRAWER}" to "ohne_schraegstrich",
            "ComponentInfo{com.example.a/com.example.a.Main/x}" to "zwei_schraegstriche",
            "ComponentInfo{/com.example.a.Main}" to "ohne_paket",
            "ComponentInfo{com.example.a/}" to "ohne_klasse",
            "ComponentInfo{com.example.a/.}" to "nur_punkt",
            "ComponentInfo{com example.a/com.example.a.Main}" to "leerzeichen_im_paket",
            "ComponentInfo{com.example..a/com.example.a.Main}" to "doppelter_punkt_im_paket",
            "ComponentInfo{com.example.a/com.example.a.Main}" to "android:drawable/sym_def_app_icon",
            "ComponentInfo{com.example.a/com.example.a.Main}" to "ordner/name",
            "ComponentInfo{com.example.a/com.example.a.Main}" to "name.png",
        )
        broken.forEach { (component, drawable) -> assertFalse("$component -> $drawable", b.item(component, drawable)) }
        assertFalse(b.calendar("ComponentInfo{com.example.a/com.example.a.Main}", null))
        assertFalse(b.calendar("ComponentInfo{com.example.a/com.example.a.Main}", "kalender-"))
        // Nach kaputten Einträgen geht es normal weiter.
        assertTrue(b.item("ComponentInfo{com.example.a/com.example.a.Main}", "example_a"))
        assertTrue(b.item("ComponentInfo{com.example.b/com.example.b.Outer\$Inner}", "example_b"))
        val f = b.build()
        assertEquals(fixed("example_a"), f.find("com.example.a", "com.example.a.Main"))
        assertEquals(fixed("example_b"), f.find("com.example.b", "com.example.b.Outer\$Inner"))
        assertEquals(2, f.size)
    }

    @Test
    fun `keine Zuordnung`() {
        val f = filter { item("ComponentInfo{com.example.mail/com.example.mail.Main}", "example_mail") }
        assertNull(f.find("com.example.other", "com.example.other.Main"))
        // Kein Präfix-Treffer: ein anderes Paket mit gleichem Anfang zählt nicht.
        assertNull(f.find("com.example.mailer", "com.example.mail.Main"))
        assertNull(filter {}.find("com.example.mail", "com.example.mail.Main"))
        assertEquals(0, filter {}.size)
    }

    @Test
    fun `Komponente lesen`() {
        assertEquals(
            IconPackFilter.Component("com.example.notes", "com.example.notes.Start"),
            IconPackFilter.parseComponent("ComponentInfo{com.example.notes/.Start}"),
        )
        assertNull(IconPackFilter.parseComponent(""))
        assertNull(IconPackFilter.parseComponent("ComponentInfo{}"))
    }
}
