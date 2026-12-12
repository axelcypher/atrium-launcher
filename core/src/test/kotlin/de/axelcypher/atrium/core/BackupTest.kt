package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * Sicherung als Datei ([Backup], Schritt 13): Format, Versionen, unbekannte, kaputte und fehlende Abschnitte, Größe. Die
 * Abschnitte nutzen wie in der App die Speicherform ihrer Stores ([AreasJson], [AppOverridesJson], [StoredValues]).
 */
class BackupTest {
    private val areas = BackupSection("areas", AreasJson::encode, AreasJson::decode)
    private val overrides = BackupSection("app_overrides", AppOverridesJson::encode, AppOverridesJson::decode)
    private val gestures = BackupSection(
        "gestures",
        { settings: GestureSettings -> StoredValues.encode(settings.encode()) },
        { text -> StoredValues.decode(text)?.let(GestureSettings::decode) },
    )
    private val layout = BackupSection(
        "menu_layout",
        { value: MenuLayout -> StoredValues.encode(mapOf("menu_layout" to value.id)) },
        { text -> StoredValues.decode(text)?.let { MenuLayout.fromId(it["menu_layout"] as? String) } },
    )
    private val sections = listOf(areas, overrides, gestures, layout)

    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val game = AppKey("org.example.game", "org.example.game.Start", 0)
    private val info = BackupInfo("0.2.0", 42, Instant.parse("2026-12-12T13:05:00Z"))

    // Einmal angelegt: Die Kennung eines neuen Bereichs ist zufällig.
    private val sampleAreas: Areas = Areas.EMPTY.create("Medien").let { created ->
        created.areas.assign(mail, checkNotNull(created.created).id).areas.hide(game)
    }

    private fun sampleOverrides(): AppOverrides =
        AppOverrides.EMPTY.rename(AppEntry(mail, "Mail", ProfileKind.MAIN), "Post").overrides

    private fun sample(): String = checkNotNull(
        Backup.encode(
            info,
            listOf(
                BackupPart(areas, sampleAreas),
                BackupPart(overrides, sampleOverrides()),
                BackupPart(gestures, GestureSettings(swipeDown = false, doubleTap = true)),
                BackupPart(layout, MenuLayout.RAIL_RIGHT),
            ),
        ),
    )

    private fun restorable(read: BackupRead): BackupRead.Restorable {
        assertTrue("Erwartet einspielbar, war $read", read is BackupRead.Restorable)
        return read as BackupRead.Restorable
    }

    private fun failed(text: String): BackupError? = (Backup.decode(text, sections) as? BackupRead.Failed)?.error

    @Test
    fun `hin und zurueck ergibt dieselben Zustaende und Angaben`() {
        val read = restorable(Backup.decode(sample().encodeToByteArray(), sections))
        assertEquals(sampleAreas, read[areas])
        assertEquals(sampleOverrides(), read[overrides])
        assertEquals(GestureSettings(swipeDown = false, doubleTap = true), read[gestures])
        assertEquals(MenuLayout.RAIL_RIGHT, read[layout])
        assertEquals(info, read.info)
        assertEquals(listOf("areas", "app_overrides", "gestures", "menu_layout"), read.parts.map { it.section.key })
        assertEquals(emptyList<String>(), read.broken + read.missing + read.unknown)
    }

    @Test
    fun `Datei traegt Kennung, Fassung, App-Version, Zeit und die Speicherform der Stores`() {
        val text = sample()
        assertTrue(text.contains("\"format\": \"atrium-backup\""))
        assertTrue(text.contains("\"version\": 1"))
        assertTrue(text.contains("\"appVersion\": \"0.2.0\""))
        assertTrue(text.contains("\"appBuild\": 42"))
        assertTrue(text.contains("\"created\": \"2026-12-12T13:05:00Z\""))
        // Der Abschnitt ist die Speicherform des Stores, nicht eine eigene: hier die von AreasJson mit ihrer Fassung.
        val raw = BackupSection("areas", { it: String -> it }, { it })
        val read = restorable(Backup.decode(text, listOf(raw)))
        assertEquals(sampleAreas, AreasJson.decode(checkNotNull(read[raw])))
        assertTrue(text.contains("\"gesture_swipe_down\": false"))
        assertTrue(text.contains("\"menu_layout\": \"rail-right\""))
    }

    @Test
    fun `Zeit wird auf die Sekunde geschrieben und fehlende Angaben fehlen`() {
        val precise = BackupInfo(null, null, Instant.parse("2026-12-12T13:05:07.123456Z"))
        val text = checkNotNull(Backup.encode(precise, listOf(BackupPart(layout, MenuLayout.ALPHABET))))
        assertEquals(BackupInfo(null, null, Instant.parse("2026-12-12T13:05:07Z")), restorable(Backup.decode(text, sections)).info)
        assertTrue(!text.contains("appVersion") && !text.contains("appBuild"))
    }

    @Test
    fun `kaputte Angaben kosten nur sich selbst`() {
        val text = """{"format":"atrium-backup","version":1,"appVersion":7,"appBuild":"42","created":"gestern",
            "sections":{"menu_layout":{"menu_layout":"alphabet"}}}"""
        val read = restorable(Backup.decode(text, sections))
        assertEquals(BackupInfo(null, null, null), read.info)
        assertEquals(MenuLayout.ALPHABET, read[layout])
    }

    @Test
    fun `fremde Dateien werden abgelehnt`() {
        for (text in listOf(
            "",
            "kein JSON",
            "[1, 2, 3]",
            "\"atrium-backup\"",
            "{}",
            """{"version":1,"sections":{}}""",
            """{"format":"nova-backup","version":1,"sections":{}}""",
            """{"format":"ATRIUM-BACKUP","version":1,"sections":{}}""",
            """{"format":["atrium-backup"],"version":1}""",
            """{"version":1,"areas":[]}""",
        )) {
            assertEquals(text, BackupError.NOT_A_BACKUP, failed(text))
        }
    }

    @Test
    fun `Formatversion muss eine ganze Zahl ab 1 sein`() {
        for (version in listOf("0", "-1", "\"1\"", "1.5", "null", "true", "{}")) {
            val text = """{"format":"atrium-backup","version":$version,"sections":{"menu_layout":{}}}"""
            assertEquals(version, BackupError.NOT_A_BACKUP, failed(text))
        }
        assertEquals(BackupError.NOT_A_BACKUP, failed("""{"format":"atrium-backup","sections":{"menu_layout":{}}}"""))
    }

    @Test
    fun `neuere Formatversion wird abgelehnt, auch mit lesbaren Abschnitten`() {
        val text = sample().replace("\"version\": 1", "\"version\": 2")
        assertEquals(BackupError.NEWER_VERSION, failed(text))
        assertEquals(BackupError.NEWER_VERSION, failed("""{"format":"atrium-backup","version":99}"""))
    }

    @Test
    fun `Formatversion jenseits von Int ist neuer, nicht kaputt`() {
        // Review 13 R4.
        for (version in listOf("2147483648", "4294967296", "9223372036854775808", "123456789012345678901234567890")) {
            val text = """{"format":"atrium-backup","version":$version,"sections":{"menu_layout":{}}}"""
            assertEquals(version, BackupError.NEWER_VERSION, failed(text))
        }
        assertEquals(BackupError.NOT_A_BACKUP, failed("""{"format":"atrium-backup","version":-9223372036854775809}"""))
    }

    @Test
    fun `unbekannte Abschnitte aus neueren Versionen werden uebersprungen`() {
        val text = """{"format":"atrium-backup","version":1,"sections":{
            "folders":{"version":3,"list":[]},
            "menu_layout":{"menu_layout":"rail-left"},
            "widgets":[1,2]}}"""
        val read = restorable(Backup.decode(text, sections))
        assertEquals(MenuLayout.RAIL_LEFT, read[layout])
        assertEquals(listOf("folders", "widgets"), read.unknown)
        assertEquals(listOf("areas", "app_overrides", "gestures"), read.missing)
        assertEquals(emptyList<String>(), read.broken)
    }

    @Test
    fun `kaputte Abschnitte kosten nur sich selbst`() {
        val text = """{"format":"atrium-backup","version":1,"sections":{
            "areas":{"version":2,"areas":[]},
            "app_overrides":"kaputt",
            "gestures":[true],
            "menu_layout":{"menu_layout":"accordion"}}}"""
        val read = restorable(Backup.decode(text, sections))
        assertEquals(MenuLayout.ACCORDION, read[layout])
        assertNull(read[areas])
        assertNull(read[overrides])
        assertNull(read[gestures])
        assertEquals(listOf("areas", "app_overrides", "gestures"), read.broken)
        assertEquals(emptyList<String>(), read.missing)
    }

    @Test
    fun `kaputte Eintraege in einem Abschnitt fallen einzeln weg wie beim Store`() {
        val text = """{"format":"atrium-backup","version":1,"sections":{
            "gestures":{"gesture_swipe_down":"nein","gesture_double_tap":false},
            "areas":{"version":1,"areas":[{"id":"apps","name":"Apps"},{"id":"x"},{"id":"m","name":"Medien"}],
              "assignments":{"kaputt":"m","org.example.mail/org.example.mail.Main#0":"m"},"hidden":[3]}}}"""
        val read = restorable(Backup.decode(text, sections))
        assertEquals(GestureSettings(swipeDown = true, doubleTap = false), read[gestures])
        val restored = checkNotNull(read[areas])
        assertEquals(listOf("apps", "m", Areas.WORK_ID), restored.list.map { it.id })
        assertEquals(mapOf(mail to "m"), restored.assignments)
        assertEquals(emptySet<AppKey>(), restored.hidden)
    }

    @Test
    fun `eine Ausnahme des Stores kostet nur seinen Abschnitt`() {
        val throwing = BackupSection<String>("menu_backdrop", { it }, { error("kaputt") })
        val text = """{"format":"atrium-backup","version":1,"sections":{"menu_backdrop":{},"menu_layout":{}}}"""
        val read = restorable(Backup.decode(text, listOf(throwing, layout)))
        assertEquals(listOf("menu_backdrop"), read.broken)
        assertEquals(MenuLayout.DEFAULT, read[layout])
    }

    @Test
    fun `ohne lesbaren bekannten Abschnitt gibt es nichts zu uebernehmen`() {
        for (sectionsJson in listOf("{}", "[]", "\"x\"", """{"folders":{}}""", """{"areas":"kaputt","gestures":7}""")) {
            val text = """{"format":"atrium-backup","version":1,"sections":$sectionsJson}"""
            assertEquals(sectionsJson, BackupError.NOTHING_TO_RESTORE, failed(text))
        }
        assertEquals(BackupError.NOTHING_TO_RESTORE, failed("""{"format":"atrium-backup","version":1}"""))
    }

    @Test
    fun `zu grosse Dateien werden abgelehnt, bevor sie gelesen werden`() {
        val big = ByteArray(Backup.MAX_BYTES + 1) { ' '.code.toByte() }
        assertEquals(BackupRead.Failed(BackupError.TOO_LARGE), Backup.decode(big, sections))
        val padded = sample().padEnd(Backup.MAX_BYTES + 1)
        assertEquals(BackupError.TOO_LARGE, failed(padded))
        // Genau an der Grenze geht es noch (Leerraum nach dem Objekt ist erlaubt).
        val exact = sample().encodeToByteArray().let { it + ByteArray(Backup.MAX_BYTES - it.size) { ' '.code.toByte() } }
        restorable(Backup.decode(exact, sections))
    }

    @Test
    fun `eine Sicherung ueber der Grenze entsteht gar nicht erst`() {
        val text = BackupSection("menu_backdrop", { it: String -> it }, { it })
        val huge = "\"" + "x".repeat(Backup.MAX_BYTES) + "\""
        assertNull(Backup.encode(info, listOf(BackupPart(text, huge))))
    }

    @Test
    fun `Byte-Order-Mark vorn ist erlaubt, kaputtes UTF-8 nicht`() {
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        restorable(Backup.decode(bom + sample().encodeToByteArray(), sections))
        val broken = sample().encodeToByteArray().copyOf().also { it[it.size / 2] = 0xC3.toByte(); it[it.size / 2 + 1] = 0x28 }
        assertEquals(BackupRead.Failed(BackupError.NOT_A_BACKUP), Backup.decode(broken, sections))
    }

    @Test
    fun `Abschnitte mit gleichem Namen sind ein Fehler im Aufrufer`() {
        val twice = listOf(layout, BackupSection("menu_layout", { it: String -> it }, { it }))
        assertThrows(IllegalArgumentException::class.java) { Backup.decode(sample(), twice) }
        assertThrows(IllegalArgumentException::class.java) {
            Backup.encode(info, listOf(BackupPart(layout, MenuLayout.ALPHABET), BackupPart(layout, MenuLayout.ACCORDION)))
        }
    }

    @Test
    fun `ein Store ohne JSON ist ein Fehler im Store`() {
        val broken = BackupSection("menu_backdrop", { _: Int -> "kein JSON" }, { 1 })
        assertThrows(IllegalArgumentException::class.java) { Backup.encode(info, listOf(BackupPart(broken, 1))) }
    }

    @Test
    fun `Namen der Abschnitte sind fest begrenzt`() {
        for (key in listOf("", "Areas", "1areas", "areas-x", "areas.x", "a".repeat(65), "ä")) {
            assertThrows(key, IllegalArgumentException::class.java) { BackupSection(key, { it: String -> it }, { it }) }
        }
        BackupSection("a".repeat(64), { it: String -> it }, { it })
        BackupSection("app_overrides_2", { it: String -> it }, { it })
    }

    @Test
    fun `gelesene Teile gehoeren zu genau ihrem Abschnitt`() {
        val read = restorable(Backup.decode(sample(), sections))
        val other = BackupSection("menu_layout", { value: MenuLayout -> value.id }, { MenuLayout.fromId(it) })
        assertNull(read[other])
        assertSame(layout, read.parts.last().section)
    }

    @Test
    fun `Beispiel aus der Doku liest sich`() {
        val text = """
            {
              "format": "atrium-backup",
              "version": 1,
              "appVersion": "0.2.0",
              "appBuild": 42,
              "created": "2026-12-12T13:05:00Z",
              "sections": {
                "areas": { "version": 1, "areas": [ { "id": "apps", "name": "Apps" } ], "assignments": {}, "hidden": [] },
                "home": { "dock_0": "org.example.mail/org.example.mail.Main#0" },
                "menu_layout": { "menu_layout": "accordion" },
                "menu_backdrop": { "menu_blur_dp": 48, "menu_dim_percent": 55 },
                "calendar": { "calendar_days": 7, "calendar_ids": "3,7", "calendar_max_all_day": 3, "calendar_max_timed": 5 },
                "gestures": { "gesture_double_tap": true, "gesture_swipe_down": true },
                "app_overrides": { "version": 1, "apps": { "org.example.mail/org.example.mail.Main#0": { "name": "Post" } } }
              }
            }
        """.trimIndent()
        val read = restorable(Backup.decode(text, sections))
        assertEquals(listOf("areas", "app_overrides", "gestures", "menu_layout"), read.parts.map { it.section.key })
        assertEquals(listOf("home", "menu_backdrop", "calendar"), read.unknown)
        assertEquals("Post", read[overrides]?.entries?.get(mail)?.name)
    }

    @Test
    fun onlyAnEmptyTargetMayBeDiscarded() {
        assertTrue(Backup.discardable(0))
        assertFalse(Backup.discardable(1))
        assertFalse(Backup.discardable(Backup.MAX_BYTES.toLong()))
        assertFalse(Backup.discardable(null))
    }
}
