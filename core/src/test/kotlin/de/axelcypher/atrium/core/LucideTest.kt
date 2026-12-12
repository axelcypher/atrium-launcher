package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant

/**
 * Lucide-Symbole (Schritt 22): Verweis [AreaIcon.Lucide], Speicherformate von Bereichen und eigenen Symbolen der Apps
 * (auch in der Sicherung), Datei der Symbole ([LucideCatalog.parse]) und Suche ([LucideCatalog.filter]).
 */
class LucideTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val train = AreaIcon.Lucide("train-front")

    private val file = """
        # Lucide 0.0.0, Kommentar
        bus	transport,vehicle,public transport	M4 6h16v10H4z
        train-front	railway,metro,subway,underground,locomotive	M8 3.1V7a4 4 0 0 0 8 0V3.1
        shopping-cart	trolley,cart,basket,e-commerce,store,purchase,products,items,ingredients	M8 21a1 1 0 1 0 2 0a1 1 0 1 0-2 0z
        plane	plane,travel,trip,transport	M17.8 19.2L16 11l3.5-3.5
        tram-front	light rail,public transport,bus	M8 3.1V7
        luggage	baggage,travel,suitcase	M6 20a2 2 0 0 1-2-2V8
    """.trimIndent()

    private val catalog = LucideCatalog.parse(file.lineSequence())

    private fun names(query: String) = catalog.filter(query).map { it.name }

    @Test
    fun `Verweis nimmt nur Namen in der Form von Lucide`() {
        assertEquals("train-front", train.name)
        for (name in listOf("x", "a-arrow-down", "circle-dot-dashed", "rotate-3d", "a".repeat(255))) {
            assertEquals(name, AreaIcon.Lucide.of(name)?.name)
        }
        for (name in listOf("", "Train", "train_front", "-train", "train-", "train--front", "train front", "zug/ä", "a".repeat(256))) {
            assertNull(name, AreaIcon.Lucide.of(name))
            assertThrows(IllegalArgumentException::class.java) { AreaIcon.Lucide(name) }
        }
    }

    @Test
    fun `Bereiche speichern ein Lucide-Symbol und lesen es wieder`() {
        val created = Areas.EMPTY.create("Reisen")
        val id = checkNotNull(created.created).id
        val areas = created.areas.setIcon(id, train).areas.setIcon(Areas.DEFAULT_ID, AreaIcon.Lucide("shopping-cart")).areas
        val text = AreasJson.encode(areas)
        assertTrue(text, text.contains("""{"lucide":"train-front"}"""))
        val again = checkNotNull(AreasJson.decode(text))
        assertEquals(areas, again)
        assertEquals(train, again.find(id)?.icon)
    }

    @Test
    fun `eigene Symbole von Apps speichern ein Lucide-Symbol und lesen es wieder`() {
        val overrides = AppOverrides.EMPTY.setIcon(mail, AreaIcon.Lucide("mail-open")).overrides
        val text = AppOverridesJson.encode(overrides)
        assertEquals("""{"version":1,"apps":{"${mail}":{"icon":{"lucide":"mail-open"}}}}""", text)
        assertEquals(overrides, AppOverridesJson.decode(text))
    }

    @Test
    fun `kaputter Name kostet nur das Symbol, unbekannter Name bleibt als Verweis`() {
        val text = """{"version":1,"areas":[
            {"id":"apps","name":"Apps","icon":{"lucide":"Train Front"}},
            {"id":"a","name":"A","icon":{"lucide":7}},
            {"id":"b","name":"B","icon":{"lucide":"gibt-es-nicht-1"}},
            {"id":"c","name":"C","icon":{"lucide":""}}
        ],"assignments":{},"hidden":[]}"""
        val areas = checkNotNull(AreasJson.decode(text))
        assertEquals(listOf("apps", "a", "b", "c", Areas.WORK_ID), areas.list.map { it.id })
        assertNull(areas.find("apps")?.icon)
        assertNull(areas.find("a")?.icon)
        // Ob es den Namen gibt, entscheidet erst das Zeichnen (andere Fassung von Lucide): Der Verweis bleibt.
        assertEquals(AreaIcon.Lucide("gibt-es-nicht-1"), areas.find("b")?.icon)
        assertNull(areas.find("c")?.icon)
        assertNull(catalog.find("gibt-es-nicht-1"))

        val apps = checkNotNull(
            AppOverridesJson.decode("""{"version":1,"apps":{"$mail":{"name":"Post","icon":{"lucide":"MAIL"}}}}"""),
        )
        assertEquals(AppOverride(name = "Post"), apps[mail])
    }

    @Test
    fun `alte Daten ohne Lucide lesen sich unveraendert`() {
        val areas = """{"version":1,"areas":[{"id":"apps","name":"Apps"},
            {"id":"m","name":"Medien","icon":{"pack":"org.example.icons","drawable":"music_note"}},
            {"id":"w","name":"Web","icon":{"app":"$mail"}}],"assignments":{"$mail":"m"},"hidden":[]}"""
        val read = checkNotNull(AreasJson.decode(areas))
        assertEquals(AreaIcon.Pack("org.example.icons", "music_note"), read.find("m")?.icon)
        assertEquals(AreaIcon.App(mail), read.find("w")?.icon)
        val apps = """{"version":1,"apps":{"$mail":{"icon":{"pack":"org.example.icons","drawable":"mail"}}}}"""
        assertEquals(AreaIcon.Pack("org.example.icons", "mail"), AppOverridesJson.decode(apps)?.get(mail)?.icon)
    }

    @Test
    fun `Sicherung traegt Lucide-Symbole von Bereichen und Apps`() {
        val areasSection = BackupSection("areas", AreasJson::encode, AreasJson::decode)
        val overridesSection = BackupSection("app_overrides", AppOverridesJson::encode, AppOverridesJson::decode)
        val areas = Areas.EMPTY.setIcon(Areas.DEFAULT_ID, train).areas
        val overrides = AppOverrides.EMPTY.setIcon(mail, AreaIcon.Lucide("mail")).overrides
        val text = checkNotNull(
            Backup.encode(
                BackupInfo("0.2.0", 1, Instant.parse("2026-12-12T12:00:00Z")),
                listOf(BackupPart(areasSection, areas), BackupPart(overridesSection, overrides)),
            ),
        )
        val read = Backup.decode(text.encodeToByteArray(), listOf(areasSection, overridesSection))
        assertTrue("$read", read is BackupRead.Restorable)
        read as BackupRead.Restorable
        assertEquals(train, read[areasSection]?.find(Areas.DEFAULT_ID)?.icon)
        assertEquals(AreaIcon.Lucide("mail"), read[overridesSection]?.get(mail)?.icon)
    }

    @Test
    fun `Datei - Kommentare, kaputte und doppelte Zeilen`() {
        val read = LucideCatalog.parse(
            sequenceOf(
                "# Kopf",
                "",
                "zebra\tanimal\tM1 1h2",
                "Bad-Name\tx\tM1 1h2",
                "no-path\tx\t  ",
                "two-fields\tM1 1h2",
                "four\tx\tM1 1h2\textra",
                "alpha\t, a , ,b,\tM2 2h2 ",
                "zebra\tother\tM9 9h9",
                "no-tags\t\tM3 3h3",
            ),
        )
        assertEquals(listOf("alpha", "no-tags", "zebra"), read.symbols.map { it.name })
        val alpha = checkNotNull(read.find("alpha"))
        assertEquals(listOf("a", "b"), alpha.tags)
        assertEquals("M2 2h2", alpha.path)
        assertEquals(emptyList<String>(), read.find("no-tags")?.tags)
        assertEquals("M1 1h2", read.find("zebra")?.path)
        assertNull(read.find("Bad-Name"))
        assertEquals(emptyList<LucideSymbol>(), LucideCatalog.parse(emptySequence()).symbols)
        assertEquals(emptyList<LucideSymbol>(), LucideCatalog.EMPTY.filter("train"))
    }

    @Test
    fun `lesbarer Name ersetzt Bindestriche`() {
        assertEquals("train front", LucideCatalog.label("train-front"))
        assertEquals("bus", LucideCatalog.label("bus"))
    }

    @Test
    fun `ohne Suche alle nach Namen`() {
        assertEquals(listOf("bus", "luggage", "plane", "shopping-cart", "train-front", "tram-front"), names(""))
        assertEquals(names(""), names("  - "))
    }

    @Test
    fun `Suche im Namen vor den Suchbegriffen, in Stufen`() {
        // Name beginnt, Wort im Namen beginnt, im Namen enthalten, Wortanfang in einem Begriff, in einem Begriff enthalten.
        assertEquals(listOf("train-front"), names("train"))
        assertEquals(listOf("train-front", "tram-front"), names("front"))
        assertEquals(listOf("train-front"), names("Train Front"))
        assertEquals(listOf("train-front"), names("trainfront"))
        assertEquals(listOf("shopping-cart"), names("pingcart"))
        assertEquals(listOf("bus", "tram-front"), names("public"))
        assertEquals(listOf("luggage", "plane"), names("travel"))
        assertEquals(listOf("bus", "plane", "tram-front"), names("trans"))
        assertEquals(listOf("train-front", "tram-front"), names("rail"))
        assertEquals(listOf("shopping-cart"), names("commerce"))
        assertEquals(listOf("shopping-cart"), names("E-COMMERCE"))
        assertEquals(emptyList<String>(), names("zug"))
    }

    @Test
    fun `Suche geht nie ueber zwei Suchbegriffe hinweg`() {
        // „vehicle“ und „public transport“ stehen nebeneinander, gehören aber zu zwei Begriffen.
        assertEquals(emptyList<String>(), names("vehicle public"))
        assertEquals(emptyList<String>(), names("vehiclepublic"))
        assertEquals(listOf("bus", "tram-front"), names("public transport"))
    }

    @Test
    fun `liest die mitgelieferte Datei`() {
        val asset = listOf("../app/src/main/assets/lucide/icons.txt", "app/src/main/assets/lucide/icons.txt")
            .map(::File).firstOrNull { it.isFile }
        assertNotNull("Datei der Lucide-Symbole fehlt", asset)
        val read = checkNotNull(asset).useLines { LucideCatalog.parse(it) }
        val lines = asset.readLines().count { it.isNotBlank() && !it.startsWith("#") }
        assertEquals("jede Zeile lesbar", lines, read.symbols.size)
        assertTrue(read.symbols.size > 1500)
        for (name in listOf("train-front", "shopping-cart", "plane", "bus", "luggage", "house", "camera")) {
            assertNotNull(name, read.find(name))
        }
        assertTrue(read.symbols.all { it.path.startsWith("M") })
        assertTrue(read.filter("train").any { it.name == "train-front" })
        assertEquals("train-front", read.filter("train-front").first().name)
    }
}
