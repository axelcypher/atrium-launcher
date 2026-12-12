package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Modell der Ordner ([Folders], Schritt 18): Anlegen, Ändern, Grenzen und nachsichtiges Lesen. Namen erfunden. */
class FoldersTest {
    private fun key(name: String, user: Long = 0) = AppKey("org.example.$name", "org.example.$name.Main", user)

    private val mail = key("mail")
    private val chat = key("chat")
    private val maps = key("maps")
    private val notes = key("notes")

    /** Legt einen Ordner an und liefert Zustand und Kennung. */
    private fun Folders.withFolder(name: String, apps: List<AppKey>, area: String? = Areas.DEFAULT_ID): Pair<Folders, String> {
        val edit = create(name, apps, area)
        return edit.folders to requireNotNull(edit.created).id
    }

    @Test
    fun `Anlegen bereinigt den Namen und vergibt eine gueltige Kennung`() {
        val edit = Folders.EMPTY.create("  Spiele \n", listOf(mail, chat, mail), Areas.DEFAULT_ID)
        val created = requireNotNull(edit.created)
        assertNull(edit.error)
        assertEquals("Spiele", created.name)
        assertEquals(listOf(mail, chat), created.apps)
        assertTrue(Folders.isId(created.id))
        assertTrue(created.inMenu)
        assertEquals(listOf(created), edit.folders.list)
    }

    @Test
    fun `Anlegen weist leere und zu lange Namen und leere Ordner ab`() {
        assertEquals(FolderError.EMPTY_NAME, Folders.EMPTY.create(" \t ", listOf(mail)).error)
        assertEquals(FolderError.NAME_TOO_LONG, Folders.EMPTY.create("x".repeat(41), listOf(mail)).error)
        assertNull(Folders.EMPTY.create("x".repeat(40), listOf(mail)).error)
        // Zeichen zählen als Codepunkte: 40 Emoji sind erlaubt.
        assertNull(Folders.EMPTY.create("🎮".repeat(40), listOf(mail)).error)
        assertEquals(FolderError.NO_APPS, Folders.EMPTY.create("Leer", emptyList()).error)
        assertSame(Folders.EMPTY, Folders.EMPTY.create("", listOf(mail)).folders)
    }

    @Test
    fun `eine App steht hoechstens in einem Ordner je Ort`() {
        val (first, a) = Folders.EMPTY.withFolder("Eins", listOf(mail, chat))
        val (second, b) = first.withFolder("Zwei", listOf(chat))
        assertEquals(listOf(mail), second.find(a)?.apps)
        assertEquals(listOf(chat), second.find(b)?.apps)
        // Auf der Startseite darf dieselbe App zugleich in einem Ordner stehen.
        val (home, h) = second.withFolder("Start", listOf(chat, mail), area = null)
        assertEquals(listOf(chat, mail), home.find(h)?.apps)
        assertEquals(a, home.menuFolderOf(mail)?.id)
        assertEquals(h, home.homeFolderOf(mail)?.id)
        assertEquals(listOf(home.find(h)), home.home)
    }

    @Test
    fun `wird ein Ordner leer, verschwindet er, mit einer App bleibt er`() {
        val (folders, a) = Folders.EMPTY.withFolder("Eins", listOf(mail, chat))
        val one = folders.remove(a, mail).folders
        assertEquals(listOf(chat), one.find(a)?.apps)
        assertNull(one.remove(a, chat).folders.find(a))
        // Ein anderer Ordner nimmt die letzte App: der erste verschwindet.
        val (taken, b) = one.withFolder("Zwei", listOf(chat))
        assertNull(taken.find(a))
        assertNotNull(taken.find(b))
        // Eine App, die nicht drin ist: nichts ändert sich.
        assertSame(one, one.remove(a, maps).folders)
    }

    @Test
    fun `Hinzufuegen ans Ende, an eine Stelle und Umordnen`() {
        val (folders, a) = Folders.EMPTY.withFolder("Eins", listOf(mail, chat))
        assertEquals(listOf(mail, chat, maps), folders.add(a, maps).folders.find(a)?.apps)
        assertEquals(listOf(maps, mail, chat), folders.add(a, maps, 0).folders.find(a)?.apps)
        assertEquals(listOf(mail, chat, maps), folders.add(a, maps, 99).folders.find(a)?.apps)
        // Steht sie schon darin, rückt sie an die Stelle.
        val three = folders.add(a, maps).folders
        assertEquals(listOf(maps, mail, chat), three.add(a, maps, 0).folders.find(a)?.apps)
        assertEquals(listOf(chat, maps, mail), three.add(a, mail, 2).folders.find(a)?.apps)
        assertEquals(FolderError.UNKNOWN_FOLDER, folders.add("weg", maps).error)
    }

    @Test
    fun `Hinzufuegen nimmt die App aus einem anderen Ordner desselben Orts`() {
        val (first, a) = Folders.EMPTY.withFolder("Eins", listOf(mail))
        val (second, b) = first.withFolder("Zwei", listOf(chat))
        val moved = second.add(b, mail).folders
        assertNull(moved.find(a))
        assertEquals(listOf(chat, mail), moved.find(b)?.apps)
        val (home, h) = moved.withFolder("Start", listOf(notes), area = null)
        // Ein Ordner der Startseite lässt die Ordner im App-Menü in Ruhe.
        assertEquals(listOf(chat, mail), home.add(h, mail).folders.find(b)?.apps)
    }

    @Test
    fun `Umbenennen, Aufloesen, nur Ordner auf Plaetzen behalten`() {
        val (first, a) = Folders.EMPTY.withFolder("Eins", listOf(mail))
        val (folders, h) = first.withFolder("Start", listOf(chat), area = null)
        assertEquals("Neu", folders.rename(a, " Neu ").folders.find(a)?.name)
        assertEquals(FolderError.EMPTY_NAME, folders.rename(a, "  ").error)
        assertEquals(FolderError.NAME_TOO_LONG, folders.rename(a, "y".repeat(41)).error)
        assertEquals(FolderError.UNKNOWN_FOLDER, folders.rename("weg", "Neu").error)
        assertNull(folders.dissolve(a).folders.find(a))
        assertEquals(FolderError.UNKNOWN_FOLDER, folders.dissolve("weg").error)
        assertSame(folders, folders.keepHome(setOf(h)))
        val kept = folders.keepHome(emptySet())
        assertNull(kept.find(h))
        assertNotNull(kept.find(a))
        assertEquals(kept, folders.removeApp(chat, inMenu = false))
    }

    @Test
    fun `Bereich eines Ordners faellt auf den Standardbereich, wenn es ihn nicht mehr gibt`() {
        val edit = Areas.EMPTY.create("Medien")
        val areas = edit.areas
        val media = requireNotNull(edit.created).id
        val folder = AppFolder("f1", "Spiele", listOf(mail), media)
        assertEquals(media, Folders.areaOf(folder, areas))
        assertEquals(Areas.DEFAULT_ID, Folders.areaOf(folder, areas.delete(media).areas))
        assertNull(Folders.areaOf(folder.copy(area = null), areas))
        assertEquals(listOf(folder), Folders.of(listOf(folder)).inArea(Areas.DEFAULT_ID, areas.delete(media).areas))
    }

    @Test
    fun `nachsichtiges Lesen laesst nur Unpassendes weg`() {
        val menu = Areas.DEFAULT_ID
        val read = Folders.of(
            listOf(
                AppFolder("ok", " Spiele ", listOf(mail, chat, mail), menu),
                AppFolder("ok", "Doppelte Kennung", listOf(maps), menu),
                AppFolder("kaputt/id", "Kennung", listOf(maps), menu),
                AppFolder("leer", "   ", listOf(maps), menu),
                AppFolder("lang", "z".repeat(41), listOf(maps), menu),
                AppFolder("bereich", "Bereich", listOf(maps), area = "kein bereich"),
                AppFolder("vergeben", "Vergeben", listOf(chat), menu),
                AppFolder("start", "Start", listOf(chat), area = null),
                AppFolder("rest", "Rest", listOf(chat, notes), menu),
            ),
        )
        assertEquals(listOf("ok", "start", "rest"), read.list.map { it.id })
        assertEquals("Spiele", read.find("ok")?.name)
        assertEquals(listOf(mail, chat), read.find("ok")?.apps)
        assertEquals(listOf(notes), read.find("rest")?.apps)
        assertEquals(listOf(chat), read.find("start")?.apps)
        assertEquals(false, read.find("start")?.inMenu)
    }

    @Test
    fun `offener Ordner zeigt im App-Menue nur sichtbare Apps seines Bereichs, auf der Startseite alle`() {
        val apps = listOf(
            AppEntry(mail, "Mail", ProfileKind.MAIN),
            AppEntry(chat, "Chat", ProfileKind.MAIN),
            AppEntry(key("mail", 10), "Mail", ProfileKind.WORK),
        )
        val edit = Areas.EMPTY.create("Medien")
        val media = requireNotNull(edit.created).id
        val areas = edit.areas.hide(mail).assign(chat, media).areas
        val keys = listOf(mail, chat, key("mail", 10), maps)
        val menu = AppFolder("m", "Menü", keys, Areas.DEFAULT_ID)
        assertEquals(emptyList<AppEntry>(), Folders.shown(menu, apps, areas) { it })
        assertEquals(listOf("Chat"), Folders.shown(menu.copy(area = media), apps, areas) { it }.map { it.label })
        assertEquals(listOf(key("mail", 10)), Folders.shown(menu.copy(area = Areas.WORK_ID), apps, areas) { it }.map { it.key })
        // Startseite: auch die versteckte, in der Reihenfolge des Ordners; fehlende Apps bleiben weg.
        assertEquals(listOf(mail, chat, key("mail", 10)), Folders.shown(menu.copy(area = null), apps, areas) { it }.map { it.key })
    }

    @Test
    fun `Textform ohne Namen`() {
        val (folders, _) = Folders.EMPTY.withFolder("Geheimer Name", listOf(mail))
        assertEquals("Folders(1)", folders.toString())
        assertFalse(folders.toString().contains("Geheim"))
    }
}
