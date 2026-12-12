package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Review Schritt 18 (unabhängiger Review-Agent), übernommen nach der Behebung. Teil 1 belegte R1 mit einem Nachbau der
 * Aufrufe im ViewModel; die Übergänge stehen jetzt als [HomeLayout] in `core`, die Tests prüfen dieselbe Aussage dort.
 * Teil 2 belegte R2 mit einem Nachbau der Warte-Schleife für „kurz halten“; die Logik steht jetzt in [HoldTimer], der
 * Nachbau treibt sie mit denselben Ereignissen. Apps erfunden.
 */
class FoldersReviewTest {
    private fun key(name: String) = AppKey("org.example.$name", "org.example.$name.Main", 0)

    private val a = key("a")
    private val b = key("b")
    private val c = key("c")

    /** Jeder Ordner-Verweis auf einem Platz zeigt auf einen Ordner der Startseite, den es gibt. */
    private fun HomeLayout.assertNoDanglingFolder() {
        slots.items.values.filterIsInstance<HomeItem.Folder>().forEach { ref ->
            assertNotNull("Platz verweist auf einen Ordner, den es nicht gibt", folders.find(ref.id))
        }
    }

    @Test
    fun `aus einem Ordner mit einer App auf eine andere App gezogen und gehalten - neuer Ordner bleibt`() {
        // Ordner F auf dock_0 mit nur App a (ein Ordner mit einer App bleibt, wie Nova); App b auf dock_1.
        val f = requireNotNull(Folders.EMPTY.create("F", listOf(a), null).created)
        val layout = HomeLayout(
            HomeSlots.EMPTY.set(HomeSlot.dock(0), HomeItem.Folder(f.id)).set(HomeSlot.dock(1), HomeItem.App(b)),
            Folders.of(listOf(f)),
        )
        // Ordner öffnen, a herausziehen, über b kurz halten, loslassen.
        val next = requireNotNull(layout.takeOutOfFolder(f.id, a, HomeSlot.dock(1), asFolder = true, name = "Ordner"))
        next.assertNoDanglingFolder()
        val onSlot = next.slots[HomeSlot.dock(1)] as? HomeItem.Folder
        assertNotNull(onSlot)
        assertEquals(listOf(b, a), next.folders.find(requireNotNull(onSlot).id)?.apps)
    }

    @Test
    fun `Neuer Ordner aus dem Popup eines Platzes, die App ist einzige App eines anderen Ordners - der neue bleibt`() {
        val f = requireNotNull(Folders.EMPTY.create("F", listOf(a), null).created)
        val layout = HomeLayout(
            HomeSlots.EMPTY.set(HomeSlot.dock(0), HomeItem.Folder(f.id)).set(HomeSlot.dock(1), HomeItem.App(a)),
            Folders.of(listOf(f)),
        )
        val next = layout.createFolder(a, "Neu", area = "apps", slot = HomeSlot.dock(1)).layout
        next.assertNoDanglingFolder()
        assertTrue(next.slots[HomeSlot.dock(1)] is HomeItem.Folder)
    }

    @Test
    fun `ohne geleerten anderen Ordner geht es gut (Gegenprobe)`() {
        val f = requireNotNull(Folders.EMPTY.create("F", listOf(a, c), null).created)
        val layout = HomeLayout(
            HomeSlots.EMPTY.set(HomeSlot.dock(0), HomeItem.Folder(f.id)).set(HomeSlot.dock(1), HomeItem.App(b)),
            Folders.of(listOf(f)),
        )
        val next = requireNotNull(layout.takeOutOfFolder(f.id, a, HomeSlot.dock(1), asFolder = true, name = "Ordner"))
        next.assertNoDanglingFolder()
        assertEquals(listOf(c), next.folders.find(f.id)?.apps)
    }

    /**
     * Nachbau der Warte-Schleife (`awaitHolding` in `ui/SlotDrag.kt`) mit [HoldTimer]: [events] sind Paare aus
     * Zeitstempel (`uptimeMillis`) und Ankunft (Uhr der Coroutine). Liefert, ob der Platz scharf wurde, solange der Finger
     * über demselben Platz steht.
     */
    private fun armedAfter(events: List<Pair<Long, Long>>): Boolean {
        val slot = HomeSlot.dock(1)
        val timer = HoldTimer(0L)
        var now = 0L
        var armed = false
        var i = 0
        while (true) {
            when (val step = timer.next(canArm = true)) {
                is HoldStep.Arm -> armed = true
                is HoldStep.Wait -> {
                    val (stamp, arrival) = events.getOrNull(i) ?: (Long.MAX_VALUE to Long.MAX_VALUE)
                    if (arrival >= now + step.millis) {
                        // Zeitgeber läuft zuerst ab.
                        now += step.millis
                        timer.elapsed(step.millis)
                    } else {
                        now = maxOf(now, arrival)
                        timer.moved(slot, stamp)
                        i++
                    }
                }
                HoldStep.Await -> {
                    val (stamp, arrival) = events.getOrNull(i) ?: return armed
                    now = maxOf(now, arrival)
                    timer.moved(slot, stamp)
                    i++
                }
            }
        }
    }

    @Test
    fun `Haltezeit - ein Ereignis knapp nach Ablauf, aber vor dem Zeitgeber, verhindert das Scharfwerden nicht`() {
        // Finger kommt bei 1000 über den Platz (verarbeitet bei 1008), ruht mit leichtem Zittern: Ereignisse alle 16 ms,
        // je 2–8 ms Verzögerung bis zur Verarbeitung. Das Ereignis mit Zeitstempel 1500 kommt bei 1502 an, der Zeitgeber
        // (gestellt bei 1492 auf 16 ms) liefe erst bei 1508 ab.
        val events = buildList {
            add(1000L to 1008L)
            var t = 1004L
            while (t < 1484L) {
                add(t to t + 2)
                t += 16
            }
            add(1484L to 1492L)
            add(1500L to 1502L)
            var u = 1516L
            while (u < 2500L) {
                add(u to u + 2)
                u += 16
            }
        }
        assertTrue("über eine Sekunde still gehalten, aber nie scharf", armedAfter(events))
    }

    @Test
    fun `Haltezeit - ruhender Finger ohne Ereignisse wird scharf (Gegenprobe)`() {
        assertTrue(armedAfter(listOf(1000L to 1008L, 2500L to 2502L)))
    }

    @Test
    fun `Platz mit ungueltiger Ordner-Kennung bleibt leer`() {
        // HomeItem.Folder prüft die Kennung mit require; Aufrufer müssen sie vorher prüfen (HomeSlotsJson tut es).
        assertNull(HomeSlotsJson.decode("""{"version":1,"slots":{"dock_0":{"folder":"a/b"}}}""")?.get(HomeSlot.dock(0)))
    }
}
