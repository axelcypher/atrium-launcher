package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Review Schritt 16 (unabhängiger Review-Agent): Gegenprüfung von [ShortcutOrder] gegen eine wörtliche Übertragung von
 * Launcher3 `PopupPopulator.sortAndFilterShortcuts`, Invarianten von [PopupPlacement] und [HomeApps.placed] für alle
 * Plätze. Erfundene Daten.
 */
class AppLongPressReviewTest {
    private data class S(val id: Int, val manifest: Boolean, val rank: Int)

    /** Launcher3: Collections.sort mit SHORTCUT_RANK_COMPARATOR, dann Filter mit MAX_SHORTCUTS = 4, NUM_DYNAMIC = 2. */
    private fun launcher3(input: List<S>): List<S> {
        val shortcuts = input.toMutableList()
        java.util.Collections.sort(shortcuts) { a, b ->
            when {
                a.manifest && !b.manifest -> -1
                !a.manifest && b.manifest -> 1
                else -> Integer.compare(a.rank, b.rank)
            }
        }
        if (shortcuts.size <= 4) return shortcuts
        val filtered = ArrayList<S>(4)
        var numDynamic = 0
        for (shortcut in shortcuts) {
            val filteredSize = filtered.size
            if (filteredSize < 4) {
                filtered.add(shortcut)
                if (!shortcut.manifest) numDynamic++
                continue
            }
            if (!shortcut.manifest && numDynamic < 2) {
                numDynamic++
                val lastStaticIndex = filteredSize - numDynamic
                filtered.removeAt(lastStaticIndex)
                filtered.add(shortcut)
            }
        }
        return filtered
    }

    @Test
    fun `ShortcutOrder gleicht Launcher3 in 20000 Zufallsfaellen`() {
        val random = Random(16)
        repeat(20_000) {
            val n = random.nextInt(0, 12)
            val input = List(n) { S(it, random.nextBoolean(), random.nextInt(0, 5)) }
            assertEquals(input.toString(), launcher3(input), ShortcutOrder.pick(input, S::manifest, S::rank))
        }
    }

    @Test
    fun `PopupPlacement - passt es auf eine Seite, liegt es ganz im Bereich und nicht ueber der App`() {
        val random = Random(42)
        repeat(20_000) {
            val bounds = PopupPlacement.Box(24, 100, 1056, 2300)
            val left = random.nextInt(-50, 1100)
            // Die App liegt (zumindest mit ihrer Oberkante) in der sicheren Fläche: nur so lässt sie sich berühren.
            val top = random.nextInt(bounds.top - 40, bounds.bottom)
            val anchor = PopupPlacement.Box(left, top, left + random.nextInt(10, 1080), top + random.nextInt(10, 300))
            val gap = 16
            val maxHeight = PopupPlacement.maxHeight(anchor, bounds, gap)
            val height = random.nextInt(0, maxHeight + 1)
            val width = random.nextInt(0, bounds.width + 1)
            val spot = PopupPlacement.place(anchor, width, height, bounds, gap)
            val msg = "anchor=$anchor h=$height w=$width spot=$spot"
            assertTrue(msg, spot.y >= bounds.top && spot.y + height <= bounds.bottom)
            assertTrue(msg, spot.x >= bounds.left && spot.x + width <= bounds.right)
            if (height > 0) {
                val overlaps = spot.y < anchor.bottom + gap && spot.y + height > anchor.top - gap
                assertTrue(msg, !overlaps)
            }
        }
    }

    /**
     * Befund: Liegt die App unterhalb der sicheren Fläche (z. B. eine Zeile, deren Oberkante schon in der Gestenleiste
     * steht), ist [PopupPlacement.maxHeight] größer als der Bereich, und das Popup ragt unten hinaus. Erwartet: nie
     * höher als der Bereich. Schlug mit dem Stand 6671732 fehl, behoben in Versuch 1.
     */
    @Test
    fun `maxHeight nie groesser als der Bereich`() {
        val bounds = PopupPlacement.Box(24, 100, 1056, 2300)
        val anchor = PopupPlacement.Box(217, 2371, 414, 2382)
        val max = PopupPlacement.maxHeight(anchor, bounds, 16)
        val spot = PopupPlacement.place(anchor, 600, max, bounds, 16)
        assertTrue("max=$max spot=$spot", spot.y + max <= bounds.bottom)
    }

    @Test
    fun `placed gleicht dem neu aufgeloesten Stand fuer jeden Platz und jede Belegung`() {
        val apps = List(6) { AppKey("org.example.a$it", ".Main", 0) }
        val random = Random(7)
        repeat(500) {
            var slots = HomeSlots.EMPTY
            HomeSlot.ALL.forEach { if (random.nextBoolean()) slots = slots.set(it, apps[random.nextInt(apps.size)]) }
            val present = apps.filter { random.nextInt(4) != 0 }
            val home = slots.resolve(present) { it }
            val app = present.firstOrNull() ?: return@repeat
            HomeSlot.ALL.forEach { slot ->
                assertEquals(slots.set(slot, app).resolve(present) { it }, home.placed(slot, HomeItem.App(app), app))
            }
        }
    }
}
