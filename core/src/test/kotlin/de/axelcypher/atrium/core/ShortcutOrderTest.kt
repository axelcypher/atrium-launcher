package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reihenfolge und Begrenzung der Verknüpfungen im Popup ([ShortcutOrder], Schritt 16); Namen erfunden. */
class ShortcutOrderTest {
    /** Verknüpfung ohne Android: Kennung, aus dem Manifest oder dynamisch, Rang. */
    private data class Fake(val id: String, val manifest: Boolean, val rank: Int)

    private fun pick(vararg shortcuts: Fake): List<String> =
        ShortcutOrder.pick(shortcuts.toList(), Fake::manifest, Fake::rank).map { it.id }

    private fun manifest(id: String, rank: Int) = Fake(id, manifest = true, rank = rank)

    private fun dynamic(id: String, rank: Int) = Fake(id, manifest = false, rank = rank)

    @Test
    fun `keine Verknuepfungen - leere Liste`() {
        assertTrue(pick().isEmpty())
    }

    @Test
    fun `Manifest vor dynamisch, dann nach Rang`() {
        assertEquals(
            listOf("m0", "m1", "d0", "d1"),
            pick(dynamic("d1", 1), manifest("m1", 1), dynamic("d0", 0), manifest("m0", 0)),
        )
    }

    @Test
    fun `gleicher Rang - Reihenfolge des Systems bleibt`() {
        assertEquals(listOf("a", "b", "c"), pick(manifest("a", 0), manifest("b", 0), manifest("c", 0)))
    }

    @Test
    fun `hoechstens vier - nur aus dem Manifest die vier mit dem kleinsten Rang`() {
        assertEquals(
            listOf("m0", "m1", "m2", "m3"),
            pick(manifest("m5", 5), manifest("m3", 3), manifest("m0", 0), manifest("m4", 4), manifest("m1", 1), manifest("m2", 2)),
        )
    }

    @Test
    fun `hoechstens vier - nur dynamische die vier mit dem kleinsten Rang`() {
        assertEquals(
            listOf("d0", "d1", "d2", "d3"),
            pick(dynamic("d4", 4), dynamic("d3", 3), dynamic("d2", 2), dynamic("d1", 1), dynamic("d0", 0)),
        )
    }

    @Test
    fun `mehr als vier - zwei dynamische verdraengen die letzten aus dem Manifest`() {
        assertEquals(
            listOf("m0", "m1", "d0", "d1"),
            pick(
                manifest("m0", 0), manifest("m1", 1), manifest("m2", 2), manifest("m3", 3), manifest("m4", 4),
                dynamic("d0", 0), dynamic("d1", 1), dynamic("d2", 2),
            ),
        )
    }

    @Test
    fun `mehr als vier - eine dynamische verdraengt nur die letzte aus dem Manifest`() {
        assertEquals(
            listOf("m0", "m1", "m2", "d0"),
            pick(manifest("m0", 0), manifest("m1", 1), manifest("m2", 2), manifest("m3", 3), dynamic("d0", 0)),
        )
    }

    @Test
    fun `mehr als vier mit schon dynamischen unter den ersten vier - hoechstens zwei dynamische`() {
        assertEquals(
            listOf("m0", "m1", "d0", "d1"),
            pick(manifest("m0", 0), manifest("m1", 1), manifest("m2", 2), dynamic("d0", 0), dynamic("d1", 1), dynamic("d2", 2)),
        )
    }

    @Test
    fun `bis zu vier bleiben alle, auch drei dynamische`() {
        assertEquals(
            listOf("m0", "d0", "d1", "d2"),
            pick(dynamic("d2", 2), dynamic("d0", 0), manifest("m0", 7), dynamic("d1", 1)),
        )
        assertEquals(4, ShortcutOrder.MAX)
        assertEquals(2, ShortcutOrder.MAX_DYNAMIC)
    }
}
