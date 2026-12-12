package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ordner auf der Startseite (Schritt 18): Ziehen in einen Ordner, „kurz halten“ legt einen an ([HomeDrag.release],
 * [DropHover]), Auflösen auf freie Plätze ([HomeSlots.spread]) und die sofort geleerte Stelle ([PendingClear]). Apps
 * erfunden (`org.example.*`).
 */
class FolderHomeTest {
    private val mail = AppKey("org.example.mail", "org.example.mail.Main", 0)
    private val notes = AppKey("org.example.notes", ".Notes", 0)
    private val camera = AppKey("org.example.camera", ".Camera", 0)
    private val folder = HomeItem.Folder("ordner-1")
    private val page = HomeItem.Shortcut("org.example.browser", "page-1", 0)

    private val slots = HomeSlots.EMPTY
        .set(HomeSlot.dock(0), mail)
        .set(HomeSlot.dock(1), notes)
        .set(HomeSlot.dock(2), folder)
        .set(HomeSlot.dock(3), page)
        .set(HomeSlot.dock(4), mail)

    private fun dragged(from: HomeSlot) = HomeDrag(from, 0f, 0f).moveTo(0f, 100f, slop = 10f)

    @Test
    fun `eine App ueber einem Ordner wandert in ihn, auch ohne Halten`() {
        assertEquals(HomeDrop.IntoFolder(HomeSlot.dock(0), HomeSlot.dock(2)), dragged(HomeSlot.dock(0)).release(HomeSlot.dock(2), slots))
        assertEquals(
            HomeDrop.IntoFolder(HomeSlot.dock(0), HomeSlot.dock(2)),
            dragged(HomeSlot.dock(0)).release(HomeSlot.dock(2), slots, armed = true),
        )
        // Ein Ordner oder eine Verknüpfung über einem Ordner tauscht wie bisher.
        assertEquals(HomeDrop.Move(HomeSlot.dock(2), HomeSlot.dock(0)), dragged(HomeSlot.dock(2)).release(HomeSlot.dock(0), slots, armed = true))
        assertEquals(HomeDrop.Move(HomeSlot.dock(3), HomeSlot.dock(2)), dragged(HomeSlot.dock(3)).release(HomeSlot.dock(2), slots))
    }

    @Test
    fun `ueber einer anderen App gehalten legt einen Ordner an, sonst tauschen`() {
        assertEquals(HomeDrop.NewFolder(HomeSlot.dock(0), HomeSlot.dock(1)), dragged(HomeSlot.dock(0)).release(HomeSlot.dock(1), slots, armed = true))
        assertEquals(HomeDrop.Move(HomeSlot.dock(0), HomeSlot.dock(1)), dragged(HomeSlot.dock(0)).release(HomeSlot.dock(1), slots))
        // Dieselbe App auf zwei Plätzen, Verknüpfungen und leere Plätze: kein Ordner.
        assertEquals(HomeDrop.Move(HomeSlot.dock(0), HomeSlot.dock(4)), dragged(HomeSlot.dock(0)).release(HomeSlot.dock(4), slots, armed = true))
        assertEquals(HomeDrop.Move(HomeSlot.dock(3), HomeSlot.dock(1)), dragged(HomeSlot.dock(3)).release(HomeSlot.dock(1), slots, armed = true))
        assertEquals(HomeDrop.Move(HomeSlot.dock(0), HomeSlot.dock(9)), dragged(HomeSlot.dock(0)).release(HomeSlot.dock(9), slots, armed = true))
        // Ohne Ziehen bleibt es beim Menü, über dem eigenen Platz bei nichts.
        assertEquals(HomeDrop.Menu(HomeSlot.dock(0)), HomeDrag(HomeSlot.dock(0), 0f, 0f).release(HomeSlot.dock(1), slots, armed = true))
        assertEquals(HomeDrop.None, dragged(HomeSlot.dock(0)).release(HomeSlot.dock(0), slots, armed = true))
    }

    @Test
    fun `makesFolder nur fuer zwei verschiedene Apps`() {
        assertTrue(HomeDrag.makesFolder(HomeItem.App(mail), HomeItem.App(notes)))
        assertFalse(HomeDrag.makesFolder(HomeItem.App(mail), HomeItem.App(mail)))
        assertFalse(HomeDrag.makesFolder(HomeItem.App(mail), folder))
        assertFalse(HomeDrag.makesFolder(page, HomeItem.App(mail)))
        assertFalse(HomeDrag.makesFolder(HomeItem.App(mail), null))
    }

    @Test
    fun `kurz halten - erst nach der Haltezeit ueber demselben Platz scharf`() {
        val hover = DropHover().at(HomeSlot.dock(1), now = 1_000)
        assertFalse(hover.armed(1_000 + HomeDrag.FOLDER_HOLD_MILLIS - 1))
        assertTrue(hover.armed(1_000 + HomeDrag.FOLDER_HOLD_MILLIS))
        assertEquals(HomeDrag.FOLDER_HOLD_MILLIS, hover.remaining(1_000))
        assertEquals(0L, hover.remaining(5_000))
        // Derselbe Platz behält die Zeit, ein anderer beginnt neu, außerhalb aller Plätze nie scharf.
        assertSame(hover, hover.at(HomeSlot.dock(1), now = 1_300))
        assertEquals(DropHover(HomeSlot.dock(2), 1_300), hover.at(HomeSlot.dock(2), now = 1_300))
        val outside = hover.at(null, now = 1_400)
        assertFalse(outside.armed(9_999))
        assertNull(outside.remaining(9_999))
    }

    @Test
    fun `Aufloesen - erste App auf den Platz, die uebrigen auf freie Plaetze, der Rest faellt weg`() {
        val start = HomeSlots.EMPTY.set(HomeSlot.shortcut(0), camera).set(HomeSlot.dock(5), folder)
        val spread = start.spread(HomeSlot.dock(5), listOf(HomeItem.App(mail), HomeItem.App(notes), HomeItem.App(camera)))
        assertEquals(HomeItem.App(mail), spread[HomeSlot.dock(5)])
        assertEquals(HomeItem.App(notes), spread[HomeSlot.shortcut(1)])
        assertEquals(HomeItem.App(camera), spread[HomeSlot.shortcut(2)])
        assertEquals(HomeItem.App(camera), spread[HomeSlot.shortcut(0)])
        assertEquals(emptySet<String>(), spread.folders)
        // Ohne Inhalt wird der Platz leer; einen Platz, den es nicht gibt, gibt es nicht.
        assertNull(start.spread(HomeSlot.dock(5), emptyList())[HomeSlot.dock(5)])
        assertSame(start, start.spread(HomeSlot.dock(99), listOf(HomeItem.App(mail))))
        // Alle Plätze belegt: nur der erste kommt unter.
        val full = HomeSlot.ALL.fold(HomeSlots.EMPTY) { acc, slot -> acc.set(slot, camera) }.set(HomeSlot.dock(0), folder)
        val crowded = full.spread(HomeSlot.dock(0), listOf(HomeItem.App(mail), HomeItem.App(notes)))
        assertEquals(HomeItem.App(mail), crowded[HomeSlot.dock(0)])
        assertTrue(HomeSlot.ALL.none { crowded[it] == HomeItem.App(notes) })
    }

    @Test
    fun `Ordner auf den Plaetzen und ihre Lage`() {
        assertEquals(setOf("ordner-1"), slots.folders)
        assertEquals(HomeSlot.dock(2), slots.slotOf("ordner-1"))
        assertNull(slots.slotOf("anderer"))
        assertThrows(IllegalArgumentException::class.java) { HomeItem.Folder("kaputt/id") }
        assertThrows(IllegalArgumentException::class.java) { HomeItem.Folder("") }
    }

    @Test
    fun `in einen Ordner gewandert - der Platz zeigt sofort leer, bis ein neuer Stand kommt`() {
        val home = slots.resolve(listOf(mail, notes)) { it }
        val pending = PendingClear(home, HomeSlot.dock(0))
        val shown = pending.shown(home)
        assertNull(shown?.get(HomeSlot.dock(0)))
        assertEquals(notes, shown?.get(HomeSlot.dock(1)))
        assertEquals(slots.clear(HomeSlot.dock(0)).resolve(listOf(mail, notes)) { it }, shown)
        // Ein neuer Stand (neue Instanz) ersetzt die Vorschau.
        val next = slots.resolve(listOf(mail, notes)) { it }
        assertSame(next, pending.shown(next))
        assertNull(pending.shown<AppKey>(null))
        // Ein leerer Platz bleibt, wie er ist.
        assertSame(home, home.cleared(HomeSlot.dock(9)))
    }
}
