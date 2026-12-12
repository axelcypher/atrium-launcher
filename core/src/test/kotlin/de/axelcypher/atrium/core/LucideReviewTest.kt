package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Review Schritt 22: Grenzfälle von Verweis, Speicherform, Suche; Speicherbedarf und Dauer mit der echten Datei
 * (`app/src/main/assets/lucide/icons.txt`). Die Vergleichsformen der Suche bildet der Katalog seit Review 22 R1 erst bei
 * der ersten Suche; die Speichermessung zählt sie deshalb nicht mit.
 */
class LucideReviewTest {
    private val asset = listOf("../app/src/main/assets/lucide/icons.txt", "app/src/main/assets/lucide/icons.txt")
        .map(::File).first { it.isFile }

    @Test
    fun `Symbol mit app und lucide zugleich - app gewinnt, kaputtes lucide faellt nicht auf pack zurueck`() {
        val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
        val text = """{"version":1,"areas":[
            {"id":"apps","name":"Apps","icon":{"app":"$mail","lucide":"bus"}},
            {"id":"a","name":"A","icon":{"lucide":"Bus","pack":"org.example.icons","drawable":"bus"}},
            {"id":"b","name":"B","icon":{"lucide":"bus","pack":"org.example.icons","drawable":"bus"}}
        ],"assignments":{},"hidden":[]}"""
        val areas = checkNotNull(AreasJson.decode(text))
        assertEquals(AreaIcon.App(mail), areas.find("apps")?.icon)
        assertNull(areas.find("a")?.icon)
        assertEquals(AreaIcon.Lucide("bus"), areas.find("b")?.icon)
    }

    @Test
    fun `echte Datei - Suche nach typischen Bereichen`() {
        val catalog = asset.useLines { LucideCatalog.parse(it) }
        fun first(q: String) = catalog.filter(q).take(5).map { it.name }
        println("train: ${first("train")}")
        println("shopping: ${first("shopping")}")
        println("cart: ${first("cart")}")
        println("travel: ${first("travel")}")
        println("bus: ${first("bus")}")
        println("Zug: ${first("Zug")}")
        assertEquals("shopping-bag", first("shopping").first())
        assertTrue(first("cart").contains("shopping-cart"))
        assertTrue(catalog.filter("transport").isNotEmpty())
        // Jeder Name der Datei passt zum Verweis.
        assertTrue(catalog.symbols.all { AreaIcon.Lucide.of(it.name) != null })
    }

    @Test
    fun `echte Datei - Speicherbedarf und Dauer`() {
        val rt = Runtime.getRuntime()
        fun used(): Long {
            repeat(5) { System.gc(); Thread.sleep(50) }
            return rt.totalMemory() - rt.freeMemory()
        }
        val before = used()
        val catalog = asset.useLines { LucideCatalog.parse(it) }
        val after = used()
        println("Katalog im Speicher (JVM, grob): ${(after - before) / 1024} KB, ${catalog.symbols.size} Symbole")
        val start = System.nanoTime()
        var hits = 0
        for (q in listOf("a", "ar", "arr", "arro", "arrow", "t", "tr", "tra", "trai", "train", "s", "sh", "sho", "shop")) {
            hits += catalog.filter(q).size
        }
        println("14 Suchen: ${(System.nanoTime() - start) / 1_000_000} ms, $hits Treffer")
        assertTrue(catalog.symbols.size == 2184)
    }
}
