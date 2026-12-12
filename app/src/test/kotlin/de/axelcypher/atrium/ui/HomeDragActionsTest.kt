package de.axelcypher.atrium.ui

import de.axelcypher.atrium.apps.HomeTile
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.HomeApps
import de.axelcypher.atrium.core.HomeDrag
import de.axelcypher.atrium.core.HomeItem
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.HomeSlots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

/**
 * [HomeDragActions] (Schritte 12 und 16, Review-Befund R4 aus Schritt 16): Während gezogen wird, kommt nichts durch;
 * beim Wählen eines Platzes bricht eine Berührung, die sonst etwas öffnete, das Wählen ab. Aktionen mit einer
 * `InstalledApp` oder `HomeTile` (Android-Typen) sind hier nicht prüfbar.
 */
class HomeDragActionsTest {
    private val calls = mutableListOf<String>()

    /** Was Aktionen mit Rückgabe `Boolean` melden (angenommen oder nicht). */
    private var accepted = true

    /** Zeichnet die Namen der aufgerufenen Aktionen auf. */
    private val recorder = Proxy.newProxyInstance(
        LauncherActions::class.java.classLoader,
        arrayOf(LauncherActions::class.java),
    ) { _, method, _ ->
        when (method.name) {
            "hashCode" -> 0
            "equals" -> false
            "toString" -> "LauncherActions"
            else -> {
                calls += method.name
                if (method.returnType == Boolean::class.javaPrimitiveType) accepted else null
            }
        }
    } as LauncherActions

    private val drag = SlotDragState<HomeTile> { it.item }
    private var placing = false
    private var home: HomeApps<HomeTile>? = null
    private val actions = HomeDragActions(recorder, drag, { placing }) { home }

    private fun touchAll() {
        actions.openMenu()
        actions.openHomeMenu()
        actions.openSlotMenu(HomeSlot.dock(0))
        actions.openClock()
        actions.allowCalendar()
        actions.moveSlot(HomeSlot.dock(0), HomeSlot.dock(1))
    }

    @Test
    fun `ohne Ziehen geht alles durch`() {
        touchAll()
        assertEquals(listOf("openMenu", "openHomeMenu", "openSlotMenu", "openClock", "allowCalendar", "moveSlot"), calls)
    }

    /** Gilt ebenso, solange eine App aus dem App-Menü gezogen wird ([SlotDragState.active], `SlotDragStateTest`). */
    @Test
    fun `waehrend ein Symbol angehoben ist, kommt nichts durch`() {
        drag.start(HomeDrag(HomeSlot.dock(2), 0f, 0f))
        touchAll()
        assertEquals(emptyList<String>(), calls)
        drag.end(HomeSlot.dock(2))
        actions.openClock()
        assertEquals(listOf("openClock"), calls)
    }

    @Test
    fun `beim Waehlen eines Platzes bricht eine Beruehrung das Waehlen ab`() {
        placing = true
        actions.openHomeMenu()
        actions.openSlotMenu(HomeSlot.dock(0))
        actions.openClock()
        actions.allowCalendar()
        assertEquals(List(4) { "goHome" }, calls)
    }

    /** Schritt 18: Ordner öffnen und Apps in Ordner ziehen nehmen dieselben Regeln. */
    @Test
    fun `Ordner - waehrend des Ziehens nichts, beim Waehlen eines Platzes Abbruch`() {
        actions.openFolder("ordner-1")
        actions.moveIntoFolder(HomeSlot.dock(0), HomeSlot.dock(1))
        actions.mergeIntoFolder(HomeSlot.dock(0), HomeSlot.dock(2))
        assertEquals(listOf("openFolder", "moveIntoFolder", "mergeIntoFolder"), calls)
        calls.clear()
        drag.start(HomeDrag(HomeSlot.dock(2), 0f, 0f))
        actions.openFolder("ordner-1")
        actions.moveIntoFolder(HomeSlot.dock(0), HomeSlot.dock(1))
        actions.mergeIntoFolder(HomeSlot.dock(0), HomeSlot.dock(2))
        assertEquals(emptyList<String>(), calls)
        drag.end(HomeSlot.dock(2))
        placing = true
        actions.openFolder("ordner-1")
        assertEquals(listOf("goHome"), calls)
    }

    /**
     * Code-Review: Ein Platz sieht nach dem Wandern seiner App in einen Ordner nur dann sofort leer aus, wenn das ViewModel
     * es annimmt; lehnt es ab, käme kein neuer Stand, der die Vorschau ersetzte, und der Platz sähe leer aus.
     */
    @Test
    fun `in einen Ordner - Platz nur leer gezeigt, wenn angenommen`() {
        val app = HomeItem.App(AppKey("org.example.mail", "org.example.mail.Main", 0))
        val before = HomeApps<HomeTile>(
            HomeSlots.EMPTY.set(HomeSlot.dock(0), app).set(HomeSlot.dock(1), HomeItem.Folder("ordner-1"))
                .set(HomeSlot.dock(2), app),
            emptyMap(),
        )
        home = before
        accepted = false
        assertFalse(actions.moveIntoFolder(HomeSlot.dock(0), HomeSlot.dock(1)))
        assertFalse(actions.mergeIntoFolder(HomeSlot.dock(0), HomeSlot.dock(2)))
        assertSame(before, drag.shown(before))

        accepted = true
        assertTrue(actions.moveIntoFolder(HomeSlot.dock(0), HomeSlot.dock(1)))
        assertFalse(drag.shown(before)?.isAssigned(HomeSlot.dock(0)) ?: true)
        assertTrue(actions.mergeIntoFolder(HomeSlot.dock(2), HomeSlot.dock(1)))
        assertFalse(drag.shown(before)?.isAssigned(HomeSlot.dock(2)) ?: true)
        assertEquals(listOf("moveIntoFolder", "mergeIntoFolder", "moveIntoFolder", "mergeIntoFolder"), calls)
    }
}
