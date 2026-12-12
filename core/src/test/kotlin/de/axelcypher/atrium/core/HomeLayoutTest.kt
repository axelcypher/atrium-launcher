package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Übergänge zwischen Plätzen und Ordnern ([HomeLayout], Schritt 18, Review 18 R1 und R3): Jeder ändert beide in einem
 * Zug, danach gilt die Regel (kein Ordner der Startseite ohne Platz, kein Platz ohne Ordner). Dazu „kurz halten“
 * ([HoldTimer], R2). Apps erfunden (`org.example.*`).
 */
class HomeLayoutTest {
    private fun key(name: String) = AppKey("org.example.$name", "org.example.$name.Main", 0)

    private val mail = key("mail")
    private val notes = key("notes")
    private val camera = key("camera")
    private val maps = key("maps")
    private val dock0 = HomeSlot.dock(0)
    private val dock1 = HomeSlot.dock(1)
    private val dock2 = HomeSlot.dock(2)

    /** Ein Ordner der Startseite mit [apps] und ein Ordner im App-Menü mit [camera]. */
    private fun folders(vararg apps: AppKey): Pair<Folders, AppFolder> {
        val home = Folders.EMPTY.create("Start", apps.toList())
        val menu = home.folders.create("Menü", listOf(camera), "apps").folders
        return menu to requireNotNull(home.created)
    }

    /** Die Regel: Jeder Ordner der Startseite liegt auf genau einem Platz, jeder Ordner-Platz zeigt auf einen davon. */
    private fun HomeLayout.assertSettled() {
        val refs = slots.items.values.filterIsInstance<HomeItem.Folder>().map { it.id }
        refs.forEach { id -> assertEquals("Platz ohne Ordner der Startseite", false, folders.find(id)?.inMenu ?: true) }
        folders.home.forEach { assertTrue("Ordner der Startseite ohne Platz", it.id in refs) }
        assertEquals(this, settled())
    }

    @Test
    fun `settled - Ordner ohne Platz verschwindet, Platz ohne Ordner wird leer, Menue-Ordner bleiben`() {
        val (all, home) = folders(mail, notes)
        val menu = all.list.first { it.inMenu }
        val slots = HomeSlots.EMPTY
            .set(dock0, HomeItem.Folder("weg"))
            .set(dock1, HomeItem.Folder(menu.id))
            .set(dock2, HomeItem.App(maps))
        val settled = HomeLayout(slots, all).settled()
        assertNull(settled.folders.find(home.id))
        assertEquals(menu, settled.folders.find(menu.id))
        assertEquals(HomeSlots.EMPTY.set(dock2, HomeItem.App(maps)), settled.slots)
        // Schon geregelt: derselbe Wert.
        val ok = HomeLayout(HomeSlots.EMPTY.set(dock0, HomeItem.Folder(home.id)), all)
        assertSame(ok, ok.settled())
    }

    /**
     * Code-Review: Ordner unlesbar (leer gelesen), die Plätze zeigen noch auf einen: Ziehen auf diesen Platz geht nicht
     * (`null`, die Startseite zeigt dann keine Vorschau); [HomeLayout.settled] beim Start leert ihn, die übrigen bleiben.
     */
    @Test
    fun `Ordner unlesbar - Ziehen auf seinen Platz geht nicht, settled leert ihn`() {
        val layout = HomeLayout(
            HomeSlots.EMPTY.set(dock0, HomeItem.Folder("weg")).set(dock1, HomeItem.App(notes)).set(dock2, HomeItem.App(maps)),
            Folders.EMPTY,
        )
        assertNull(layout.moveIntoFolder(dock1, dock0))
        val settled = layout.settled()
        assertEquals(HomeSlots.EMPTY.set(dock1, HomeItem.App(notes)).set(dock2, HomeItem.App(maps)), settled.slots)
        assertEquals(Folders.EMPTY, settled.folders)
        settled.assertSettled()
    }

    @Test
    fun `withSlots - ein vom Platz verdraengter Ordner verschwindet, ein verschobener bleibt`() {
        val (all, home) = folders(mail, notes)
        val layout = HomeLayout(HomeSlots.EMPTY.set(dock0, HomeItem.Folder(home.id)), all)
        val moved = layout.withSlots(layout.slots.move(dock0, dock1))
        assertEquals(home, moved.folders.find(home.id))
        val replaced = layout.withSlots(layout.slots.set(dock0, HomeItem.App(maps)))
        assertNull(replaced.folders.find(home.id))
        replaced.assertSettled()
    }

    @Test
    fun `withFolders - ein leer gewordener Ordner nimmt seinen Platz mit`() {
        val (all, home) = folders(mail)
        val layout = HomeLayout(HomeSlots.EMPTY.set(dock0, HomeItem.Folder(home.id)).set(dock1, HomeItem.App(notes)), all)
        val next = layout.withFolders(all.remove(home.id, mail).folders)
        assertEquals(HomeSlots.EMPTY.set(dock1, HomeItem.App(notes)), next.slots)
        next.assertSettled()
    }

    @Test
    fun `In Ordner - aus dem Popup eines Platzes wird der Platz leer, ein geleerter Ordner verschwindet mit seinem Platz`() {
        val start = Folders.EMPTY.create("A", listOf(mail)).let { requireNotNull(it.created) to it.folders }
        val target = start.second.create("B", listOf(notes)).let { requireNotNull(it.created) to it.folders }
        val layout = HomeLayout(
            HomeSlots.EMPTY.set(dock0, HomeItem.Folder(start.first.id))
                .set(dock1, HomeItem.Folder(target.first.id))
                .set(dock2, HomeItem.App(mail)),
            target.second,
        )
        val next = requireNotNull(layout.moveToFolder(mail, target.first.id, dock2))
        assertEquals(listOf(notes, mail), next.folders.find(target.first.id)?.apps)
        assertNull(next.slots[dock2])
        // Ordner A hatte nur mail: weg, mit seinem Platz.
        assertNull(next.folders.find(start.first.id))
        assertNull(next.slots[dock0])
        next.assertSettled()
        assertNull(layout.moveToFolder(mail, "unbekannt", dock2))
    }

    @Test
    fun `Neuer Ordner - im App-Menue im Bereich, auf einem Platz an der Stelle der App, sonst nichts`() {
        val layout = HomeLayout(HomeSlots.EMPTY.set(dock0, HomeItem.App(mail)), Folders.EMPTY)
        val menu = layout.createFolder(mail, "Post", area = "apps", slot = null)
        assertEquals("apps", menu.created?.area)
        assertEquals(layout.slots, menu.layout.slots)
        val home = layout.createFolder(mail, "Post", area = "apps", slot = dock0)
        val created = requireNotNull(home.created)
        assertNull(created.area)
        assertEquals(HomeItem.Folder(created.id), home.layout.slots[dock0])
        home.layout.assertSettled()
        // Ungültiger Name: der Grund, sonst nichts.
        assertEquals(HomeLayoutEdit(layout, FolderError.EMPTY_NAME), layout.createFolder(mail, " ", "apps", dock0))
        // Liegt die App nicht mehr auf dem Platz, ändert sich nichts (ohne Grund).
        assertEquals(HomeLayoutEdit(layout), layout.createFolder(notes, "Post", "apps", dock0))
    }

    @Test
    fun `Aufloesen - erste vorhandene App auf den Platz, die uebrigen auf freie Plaetze`() {
        val (all, home) = folders(mail, notes, maps)
        val layout = HomeLayout(HomeSlots.EMPTY.set(dock1, HomeItem.Folder(home.id)), all)
        val next = requireNotNull(layout.dissolveFolder(home.id, present = setOf(notes, maps)))
        assertNull(next.folders.find(home.id))
        assertEquals(HomeItem.App(notes), next.slots[dock1])
        assertEquals(HomeItem.App(maps), next.slots[HomeSlot.ALL.first { it != dock1 }])
        next.assertSettled()
        // Im App-Menü: nur der Ordner verschwindet.
        val menu = all.list.first { it.inMenu }
        assertEquals(layout.slots, layout.dissolveFolder(menu.id, setOf(camera))?.slots)
        assertNull(layout.dissolveFolder("unbekannt", emptySet()))
    }

    @Test
    fun `Ziehen in einen Ordner und kurz halten ueber einer App`() {
        val (all, home) = folders(mail)
        val layout = HomeLayout(
            HomeSlots.EMPTY.set(dock0, HomeItem.Folder(home.id)).set(dock1, HomeItem.App(notes)).set(dock2, HomeItem.App(maps)),
            all,
        )
        val into = requireNotNull(layout.moveIntoFolder(dock1, dock0))
        assertEquals(listOf(mail, notes), into.folders.find(home.id)?.apps)
        assertNull(into.slots[dock1])
        assertNull(layout.moveIntoFolder(dock1, dock2))

        val merged = requireNotNull(layout.mergeIntoFolder(dock1, dock2, "Ordner"))
        val created = merged.slots[dock2] as HomeItem.Folder
        assertEquals(listOf(maps, notes), merged.folders.find(created.id)?.apps)
        assertNull(merged.slots[dock1])
        merged.assertSettled()
        assertNull(layout.mergeIntoFolder(dock1, dock0, "Ordner"))
    }

    @Test
    fun `kurz halten - neuer Ordner bleibt, auch wenn er die einzige App eines anderen Ordners nimmt (R1)`() {
        val (all, home) = folders(mail)
        // mail liegt im Ordner auf dock0 und zusätzlich einzeln auf dock1; notes auf dock2.
        val layout = HomeLayout(
            HomeSlots.EMPTY.set(dock0, HomeItem.Folder(home.id)).set(dock1, HomeItem.App(mail)).set(dock2, HomeItem.App(notes)),
            all,
        )
        val merged = requireNotNull(layout.mergeIntoFolder(dock1, dock2, "Ordner"))
        val created = merged.slots[dock2] as HomeItem.Folder
        assertEquals(listOf(notes, mail), merged.folders.find(created.id)?.apps)
        assertNull(merged.slots[dock0])
        merged.assertSettled()
        // Ebenso von außen (aus dem App-Menü gezogen).
        val placed = requireNotNull(layout.placeAsFolder(mail, dock2, "Ordner"))
        assertNotNull(placed.folders.find((placed.slots[dock2] as HomeItem.Folder).id))
        assertNull(placed.slots[dock0])
        placed.assertSettled()
        // Über derselben App oder einem leeren Platz kein Ordner.
        assertNull(layout.placeAsFolder(mail, dock1, "Ordner"))
        assertNull(layout.placeAsFolder(mail, HomeSlot.dock(3), "Ordner"))
    }

    @Test
    fun `aus einem Ordner gezogen - auf einen Platz, in einen anderen Ordner, nie auf den eigenen`() {
        val first = Folders.EMPTY.create("A", listOf(mail, notes)).let { requireNotNull(it.created) to it.folders }
        val second = first.second.create("B", listOf(maps)).let { requireNotNull(it.created) to it.folders }
        val layout = HomeLayout(
            HomeSlots.EMPTY.set(dock0, HomeItem.Folder(first.first.id)).set(dock1, HomeItem.Folder(second.first.id)),
            second.second,
        )
        val placed = requireNotNull(layout.takeOutOfFolder(first.first.id, mail, dock2, asFolder = false, name = "Ordner"))
        assertEquals(HomeItem.App(mail), placed.slots[dock2])
        assertEquals(listOf(notes), placed.folders.find(first.first.id)?.apps)
        val other = requireNotNull(layout.takeOutOfFolder(first.first.id, mail, dock1, asFolder = true, name = "Ordner"))
        assertEquals(listOf(maps, mail), other.folders.find(second.first.id)?.apps)
        assertEquals(listOf(notes), other.folders.find(first.first.id)?.apps)
        other.assertSettled()
        assertNull(layout.takeOutOfFolder(first.first.id, mail, dock0, asFolder = false, name = "Ordner"))
        assertNull(layout.takeOutOfFolder(first.first.id, mail, HomeSlot(HomeSlot.Group.DOCK, 99), asFolder = false, name = "Ordner"))
        // Die letzte App heraus: Der Ordner verschwindet mit seinem Platz.
        val last = requireNotNull(layout.takeOutOfFolder(second.first.id, maps, dock2, asFolder = false, name = "Ordner"))
        assertNull(last.folders.find(second.first.id))
        assertNull(last.slots[dock1])
        last.assertSettled()
    }

    @Test
    fun `HoldTimer - scharf nach der Haltezeit, einmal je Platz, ein anderer Platz beginnt neu`() {
        val timer = HoldTimer(0L)
        assertEquals(HoldStep.Await, timer.next(canArm = true))
        timer.moved(dock1, 100L)
        assertEquals(HoldStep.Await, timer.next(canArm = false))
        assertEquals(HoldStep.Wait(HomeDrag.FOLDER_HOLD_MILLIS), timer.next(canArm = true))
        timer.moved(dock1, 400L)
        assertEquals(HoldStep.Wait(200L), timer.next(canArm = true))
        timer.elapsed(200L)
        assertEquals(HoldStep.Arm(dock1), timer.next(canArm = true))
        // Scharf: nicht noch einmal, auch nicht nach weiteren Ereignissen über demselben Platz.
        timer.moved(dock1, 700L)
        assertEquals(HoldStep.Await, timer.next(canArm = true))
        // Ein anderer Platz beginnt neu.
        timer.moved(dock2, 710L)
        assertEquals(HoldStep.Wait(HomeDrag.FOLDER_HOLD_MILLIS), timer.next(canArm = true))
        // Ein Ereignis jenseits der Haltezeit macht gleich scharf (Review 18 R2).
        timer.moved(dock2, 1300L)
        assertEquals(HoldStep.Arm(dock2), timer.next(canArm = true))
        timer.moved(null, 1310L)
        assertEquals(HoldStep.Await, timer.next(canArm = true))
    }
}
