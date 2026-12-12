package de.axelcypher.atrium.backup

import de.axelcypher.atrium.apps.AppOverrideStore
import de.axelcypher.atrium.areas.AreaStore
import de.axelcypher.atrium.folders.FolderStore
import de.axelcypher.atrium.core.AgendaOptions
import de.axelcypher.atrium.core.AppFolder
import de.axelcypher.atrium.core.AppEntry
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.AppOverrides
import de.axelcypher.atrium.core.AreaIcon
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.Backup
import de.axelcypher.atrium.core.BackupInfo
import de.axelcypher.atrium.core.BackupPart
import de.axelcypher.atrium.core.BackupRead
import de.axelcypher.atrium.core.Folders
import de.axelcypher.atrium.core.GestureSettings
import de.axelcypher.atrium.core.HomeItem
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.HomeSlots
import de.axelcypher.atrium.core.MenuBackdrop
import de.axelcypher.atrium.core.MenuLayout
import de.axelcypher.atrium.core.ProfileKind
import de.axelcypher.atrium.settings.CalendarSettings
import de.axelcypher.atrium.settings.CalendarSettingsStore
import de.axelcypher.atrium.settings.GestureStore
import de.axelcypher.atrium.settings.HomeStore
import de.axelcypher.atrium.settings.MenuBackdropStore
import de.axelcypher.atrium.settings.MenuLayoutStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * Abschnitte der Sicherung, wie die Stores sie vorgeben (Schritt 13): Sichern und Wiederherstellen ergibt dieselbe
 * Einrichtung, je Abschnitt in der Speicherform seines Stores. Apps und Kalender erfunden.
 */
class StoreSectionsTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val notes = AppKey("org.example.notes", "org.example.notes.Main", 10)
    private val game = AppKey("org.example.game", "org.example.game.Start", 0)

    private val sections = listOf(
        AreaStore.BACKUP,
        HomeStore.BACKUP,
        FolderStore.BACKUP,
        AppOverrideStore.BACKUP,
        MenuLayoutStore.BACKUP,
        MenuBackdropStore.BACKUP,
        CalendarSettingsStore.BACKUP,
        GestureStore.BACKUP,
    )

    private val areas: Areas = Areas.EMPTY.create("Medien").let { created ->
        val id = checkNotNull(created.created).id
        created.areas.assign(mail, id).areas.hide(game).setIcon(id, AreaIcon.Pack("org.example.icons", "music_note")).areas
    }
    private val slots = HomeSlots.EMPTY.set(HomeSlot.shortcut(0), mail).set(HomeSlot.dock(9), notes).set(HomeSlot.dock(3), game)
        .set(HomeSlot.dock(5), HomeItem.Folder("start-1"))
    private val folders = Folders.of(
        listOf(AppFolder("menu-1", "Spiele", listOf(game, mail), Areas.DEFAULT_ID), AppFolder("start-1", "Start", listOf(notes, mail))),
    )
    private val overrides = AppOverrides.EMPTY
        .rename(AppEntry(mail, "Mail", ProfileKind.MAIN), "Post").overrides
        .setIcon(notes, AreaIcon.App(mail)).overrides
    private val calendar = CalendarSettings(AgendaOptions(days = 14, maxAllDay = 0, maxTimed = 10), setOf(7L, 3L))

    private fun backup(): String = checkNotNull(
        Backup.encode(
            BackupInfo("0.2.0", 42, Instant.parse("2026-12-12T13:05:00Z")),
            listOf(
                BackupPart(AreaStore.BACKUP, areas),
                BackupPart(HomeStore.BACKUP, slots),
                BackupPart(FolderStore.BACKUP, folders),
                BackupPart(AppOverrideStore.BACKUP, overrides),
                BackupPart(MenuLayoutStore.BACKUP, MenuLayout.RAIL_LEFT),
                BackupPart(MenuBackdropStore.BACKUP, MenuBackdrop(blurDp = 24, dimPercent = 70)),
                BackupPart(CalendarSettingsStore.BACKUP, calendar),
                BackupPart(GestureStore.BACKUP, GestureSettings(swipeDown = true, doubleTap = false)),
            ),
        ),
    )

    @Test
    fun `Sichern und Wiederherstellen ergibt dieselbe Einrichtung`() {
        val read = Backup.decode(backup(), sections) as BackupRead.Restorable
        assertEquals(areas, read[AreaStore.BACKUP])
        assertEquals(slots, read[HomeStore.BACKUP])
        assertEquals(folders, read[FolderStore.BACKUP])
        assertEquals(overrides, read[AppOverrideStore.BACKUP])
        assertEquals(MenuLayout.RAIL_LEFT, read[MenuLayoutStore.BACKUP])
        assertEquals(MenuBackdrop(blurDp = 24, dimPercent = 70), read[MenuBackdropStore.BACKUP])
        // Die IDs kommen unverändert zurück; auf das Gerät gezogen werden sie erst beim Einspielen (CalendarChoice.restore).
        assertEquals(calendar, read[CalendarSettingsStore.BACKUP])
        assertEquals(GestureSettings(swipeDown = true, doubleTap = false), read[GestureStore.BACKUP])
        assertTrue(read.broken.isEmpty() && read.missing.isEmpty() && read.unknown.isEmpty())
    }

    @Test
    fun `Standardwerte und leere Zustaende kommen ebenso zurueck`() {
        val text = checkNotNull(
            Backup.encode(
                BackupInfo(null, null, null),
                listOf(
                    BackupPart(AreaStore.BACKUP, Areas.EMPTY),
                    BackupPart(HomeStore.BACKUP, HomeSlots.EMPTY),
                    BackupPart(FolderStore.BACKUP, Folders.EMPTY),
                    BackupPart(AppOverrideStore.BACKUP, AppOverrides.EMPTY),
                    BackupPart(CalendarSettingsStore.BACKUP, CalendarSettings()),
                    BackupPart(MenuBackdropStore.BACKUP, MenuBackdrop.DEFAULT),
                ),
            ),
        )
        val read = Backup.decode(text, sections) as BackupRead.Restorable
        assertEquals(Areas.EMPTY, read[AreaStore.BACKUP])
        assertEquals(HomeSlots.EMPTY, read[HomeStore.BACKUP])
        assertEquals(Folders.EMPTY, read[FolderStore.BACKUP])
        assertEquals(AppOverrides.EMPTY, read[AppOverrideStore.BACKUP])
        assertEquals(CalendarSettings(), read[CalendarSettingsStore.BACKUP])
        assertNull(read[CalendarSettingsStore.BACKUP]?.calendars)
        assertEquals(MenuBackdrop.DEFAULT, read[MenuBackdropStore.BACKUP])
        assertEquals(listOf("menu_layout", "gestures"), read.missing)
    }

    @Test
    fun `Namen der Abschnitte bleiben fest`() {
        assertEquals(
            listOf("areas", "home", "folders", "app_overrides", "menu_layout", "menu_backdrop", "calendar", "gestures"),
            sections.map { it.key },
        )
    }

    @Test
    fun `Abschnitte stehen in der Speicherform ihrer Stores`() {
        val text = backup()
        // Startseite seit Schritt 17: die Speicherform von HomeStore unter `slots` (JSON als Text).
        assertTrue(text.contains("\"slots\": "))
        assertTrue(text.contains("org.example.mail/org.example.mail.Main#0"))
        assertTrue(text.contains("org.example.notes/org.example.notes.Main#10"))
        assertTrue(text.contains("\"menu_layout\": \"rail-left\""))
        assertTrue(text.contains("\"menu_blur_dp\": 24"))
        assertTrue(text.contains("\"calendar_ids\": \"3,7\""))
        assertTrue(text.contains("\"gesture_double_tap\": false"))
        assertTrue(text.contains("\"music_note\""))
        // Ordner seit Schritt 18: eigener Abschnitt in der Speicherform von FolderStore, der Platz verweist auf ihn.
        assertTrue(text.contains("\"folders\": {"))
        assertTrue(text.contains("\"id\": \"menu-1\""))
    }

    @Test
    fun `Startseite liest kaputte Plaetze wie der Store als leer`() {
        val text = """{"format":"atrium-backup","version":1,"sections":{"home":{
            "shortcut_0":"org.example.mail/org.example.mail.Main#0","dock_1":"kaputt","dock_2":7,"dock_12":"org.example.a/org.example.a.B#0",
            "fremd":"org.example.b/org.example.b.C#0"}}}"""
        val read = Backup.decode(text, sections) as BackupRead.Restorable
        assertEquals(HomeSlots.EMPTY.set(HomeSlot.shortcut(0), mail), read[HomeStore.BACKUP])
    }

    @Test
    fun `Einstellungen lesen kaputte Werte wie der Store als Standard`() {
        val text = """{"format":"atrium-backup","version":1,"sections":{
            "menu_layout":{"menu_layout":"spirale"},
            "menu_backdrop":{"menu_blur_dp":"viel","menu_dim_percent":200},
            "calendar":{"calendar_days":99,"calendar_ids":"1,x"}}}"""
        val read = Backup.decode(text, sections) as BackupRead.Restorable
        assertEquals(MenuLayout.DEFAULT, read[MenuLayoutStore.BACKUP])
        assertEquals(MenuBackdrop(dimPercent = MenuBackdrop.MAX_DIM_PERCENT), read[MenuBackdropStore.BACKUP])
        assertEquals(CalendarSettings(AgendaOptions(days = AgendaOptions.MAX_DAYS), null), read[CalendarSettingsStore.BACKUP])
    }
}
