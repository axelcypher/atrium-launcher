package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Ordner im App-Menü (Schritt 18, [Folders.arrange], [MenuContent]): Stelle im Bereich, nur sichtbare Apps, A–Z, Leiste
 * und Suche. Apps und Namen erfunden.
 */
class FolderMenuTest {
    private val search = AppSearch(Locale.GERMAN)

    private fun entry(label: String, profile: ProfileKind = ProfileKind.MAIN) = AppEntry(
        AppKey("org.example.${label.lowercase()}", "org.example.Main", if (profile == ProfileKind.WORK) 10 else 0),
        label,
        profile,
    )

    private val bank = entry("Bank")
    private val chat = entry("Chat")
    private val maps = entry("Maps")
    private val mail = entry("Mail")
    private val zoom = entry("Zoom")
    private val workMail = entry("Mail", ProfileKind.WORK)
    private val apps = search.sorted(listOf(bank, chat, maps, mail, zoom, workMail))

    private val mediaEdit = Areas.EMPTY.create("Medien")
    private val media = requireNotNull(mediaEdit.created).id
    private val areas = mediaEdit.areas.assign(zoom.key, media).areas

    private fun folders(vararg folders: AppFolder) = Folders.of(folders.toList())

    private fun sections(folders: Folders, areas: Areas = this.areas, layout: MenuLayout = MenuLayout.ACCORDION) =
        (MenuContent.of(apps, areas, search, "", layout, folders) { it } as MenuContent.Sections).sections

    private fun labels(items: List<MenuItem<AppEntry>>) = items.map { MenuContent.labelOf(it) { e: AppEntry -> e } }

    @Test
    fun `ohne Ordner zeigt jeder Abschnitt seine Apps einzeln`() {
        val plain = sections(Folders.EMPTY)
        plain.forEach { section -> assertEquals(section.apps.map { MenuItem.App(it) }, section.items) }
    }

    @Test
    fun `ein Ordner steht alphabetisch nach seinem Namen, seine Apps nur in ihm`() {
        val shown = sections(folders(AppFolder("f", "Kommunikation", listOf(mail.key, chat.key), Areas.DEFAULT_ID)))
        val default = shown.first { it.area.id == Areas.DEFAULT_ID }
        assertEquals(listOf("Bank", "Kommunikation", "Maps"), labels(default.items))
        val folder = default.items[1] as MenuItem.Folder
        // In der Reihenfolge des Ordners, nicht alphabetisch.
        assertEquals(listOf(mail, chat), folder.apps)
        assertEquals("folder:f", folder.key)
        // Die Zahl der Apps zählt die Apps in Ordnern mit.
        assertEquals(listOf(bank, chat, mail, maps), default.apps)
    }

    @Test
    fun `gleicher Name - die App vor dem Ordner, ein Ordner am Ende`() {
        val shown = sections(
            folders(
                AppFolder("a", "Maps", listOf(chat.key), Areas.DEFAULT_ID),
                AppFolder("b", "Zzz", listOf(bank.key), Areas.DEFAULT_ID),
            ),
        )
        assertEquals(listOf("Mail", "Maps", "Maps", "Zzz"), labels(shown.first { it.area.id == Areas.DEFAULT_ID }.items))
        assertTrue(shown.first { it.area.id == Areas.DEFAULT_ID }.items[2] is MenuItem.Folder)
    }

    @Test
    fun `nur sichtbare Apps seines Bereichs, ohne solche fehlt der Ordner`() {
        val hidden = areas.hide(mail.key)
        val shown = sections(folders(AppFolder("f", "Post", listOf(mail.key, zoom.key, chat.key), Areas.DEFAULT_ID)), hidden)
        val default = shown.first { it.area.id == Areas.DEFAULT_ID }
        assertEquals(listOf(chat), (default.items.single { it is MenuItem.Folder } as MenuItem.Folder).apps)
        // Zoom steht in „Medien“, also dort einzeln.
        assertEquals(listOf(MenuItem.App(zoom)), shown.first { it.area.id == media }.items)
        val gone = sections(folders(AppFolder("f", "Post", listOf(mail.key), Areas.DEFAULT_ID)), hidden)
        assertTrue(gone.flatMap { it.items }.none { it is MenuItem.Folder })
    }

    @Test
    fun `Ordner eines geloeschten Bereichs steht im Standardbereich, Geschaeftlich hat eigene Ordner`() {
        val deleted = areas.delete(media).areas
        val shown = sections(
            folders(
                AppFolder("f", "Medien", listOf(zoom.key), media),
                AppFolder("w", "Arbeit", listOf(workMail.key), Areas.WORK_ID),
            ),
            deleted,
        )
        assertEquals(listOf("Bank", "Chat", "Mail", "Maps", "Medien"), labels(shown.first { it.area.id == Areas.DEFAULT_ID }.items))
        val work = shown.first { it.isWork }
        assertEquals(listOf("Arbeit"), labels(work.items))
        assertEquals(listOf(workMail), work.apps)
    }

    @Test
    fun `Leiste wie Akkordeon`() {
        val folders = folders(AppFolder("f", "Kommunikation", listOf(mail.key, chat.key), Areas.DEFAULT_ID))
        assertEquals(sections(folders), sections(folders, layout = MenuLayout.RAIL_LEFT))
    }

    @Test
    fun `A bis Z - Ordner unter dem Anfangsbuchstaben seines Namens, seine Apps nicht einzeln`() {
        val folders = folders(
            AppFolder("f", "Kommunikation", listOf(mail.key, chat.key), Areas.DEFAULT_ID),
            AppFolder("w", "Arbeit", listOf(workMail.key), Areas.WORK_ID),
        )
        val index = (MenuContent.of(apps, areas, search, "", MenuLayout.ALPHABET, folders) { it } as MenuContent.Alphabet).index
        assertEquals(listOf('A', 'B', 'K', 'M', 'Z'), index.sections.map { it.letter })
        assertEquals(listOf("Arbeit", "Bank", "Kommunikation", "Maps", "Zoom"), index.sections.flatMap { labels(it.apps) })
    }

    @Test
    fun `die Suche findet Apps in Ordnern und zeigt die App`() {
        val folders = folders(AppFolder("f", "Kommunikation", listOf(mail.key, chat.key), Areas.DEFAULT_ID))
        val results = MenuContent.of(apps, areas, search, "chat", MenuLayout.ACCORDION, folders) { it } as MenuContent.Results
        assertEquals(listOf(chat), results.apps)
        val mails = MenuContent.of(apps, areas, search, "mail", MenuLayout.ALPHABET, folders) { it } as MenuContent.Results
        assertEquals(listOf(mail, workMail), mails.apps)
        // Der Name des Ordners ist kein Treffer.
        val byName = MenuContent.of(apps, areas, search, "Kommunikation", MenuLayout.RAIL_RIGHT, folders) { it }
        assertEquals(emptyList<AppEntry>(), (byName as MenuContent.Results).apps)
    }

    @Test
    fun `Ordner der Startseite aendern das App-Menue nicht`() {
        val home = folders(AppFolder("h", "Start", listOf(mail.key, chat.key)))
        assertEquals(sections(Folders.EMPTY), sections(home))
    }
}
