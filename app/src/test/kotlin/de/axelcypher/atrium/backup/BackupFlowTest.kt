package de.axelcypher.atrium.backup

import de.axelcypher.atrium.core.Backup
import de.axelcypher.atrium.core.BackupInfo
import de.axelcypher.atrium.core.BackupPart
import de.axelcypher.atrium.core.BackupRead
import de.axelcypher.atrium.core.BackupSection
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.time.Instant

/**
 * Ablauf des Wiederherstellens ohne Android (Review 13 R3, R5, R7): vorbereiten, dann in einem Zug setzen, bei einem
 * Fehler zurück auf den Stand vorher; Übersicht; Lesen der Datei mit Grenze. Werte erfunden.
 */
class BackupFlowTest {
    private val words = BackupSection("words", { it }, { text -> text.takeIf { it.startsWith("\"") } })
    private val numbers = BackupSection("numbers", { it.toString() }, { it.toIntOrNull() })
    private val other = BackupSection("other", { it }, { text -> text.takeIf { it.startsWith("\"") } })

    /** Ein Store im Speicher: Zustand, Setzen (wirft auf Wunsch) und wie oft gesetzt wurde. */
    private class Store<T : Any>(var value: T, private val failOn: T? = null) {
        val applied = ArrayList<T>()

        fun apply(next: T) {
            applied += next
            if (next == failOn) throw IllegalStateException("Store wirft")
            value = next
        }
    }

    private fun <T : Any> entry(section: BackupSection<T>, store: Store<T>, prepare: suspend (T) -> T = { it }) =
        BackupEntry(
            section,
            name = section.key.length,
            summary = { listOf(BackupText.Name(section.key.length)) },
            current = { store.value },
            prepare = prepare,
            apply = store::apply,
        )

    private fun read(vararg parts: BackupPart<*>, sections: List<BackupSection<*>>): BackupRead.Restorable {
        val text = checkNotNull(Backup.encode(BackupInfo("0.2.0", 42, Instant.parse("2026-12-12T13:05:00Z")), parts.toList()))
        return Backup.decode(text, sections) as BackupRead.Restorable
    }

    @Test
    fun `vorbereiten aendert nichts, setzen setzt alles`() = runBlocking {
        val text = Store("\"jetzt\"")
        val count = Store(1)
        val entries = listOf(entry(words, text), entry(numbers, count) { it * 10 })
        val read = read(BackupPart(words, "\"alt\""), BackupPart(numbers, 7), sections = listOf(words, numbers))
        val prepared = entries.mapNotNull { it.prepared(read) }
        assertEquals("\"jetzt\"", text.value)
        assertEquals(1, count.value)
        assertNull(applyAll(prepared))
        assertEquals("\"alt\"", text.value)
        assertEquals(70, count.value)
    }

    @Test
    fun `fehlt ein Abschnitt in der Datei, bleibt sein Store, wie er ist`() = runBlocking {
        val count = Store(1)
        val read = read(BackupPart(words, "\"alt\""), sections = listOf(words, numbers))
        assertNull(entry(numbers, count).prepared(read))
        assertEquals(1, count.value)
    }

    @Test
    fun `wirft ein Abschnitt beim Setzen, kommt der Stand vorher zurueck`() = runBlocking {
        val first = Store("\"vorher\"")
        val failing = Store(1, failOn = 7)
        val last = Store("\"bleibt\"")
        val entries = listOf(entry(words, first), entry(numbers, failing), entry(other, last))
        val read = read(
            BackupPart(words, "\"neu\""),
            BackupPart(numbers, 7),
            BackupPart(other, "\"neu\""),
            sections = listOf(words, numbers, other),
        )
        val error = applyAll(entries.mapNotNull { it.prepared(read) })
        assertTrue(error is IllegalStateException)
        assertEquals("\"vorher\"", first.value)
        assertEquals(listOf("\"neu\"", "\"vorher\""), first.applied)
        // Der werfende Abschnitt wird mit dem Stand vorher noch einmal gesetzt, der Abschnitt danach gar nicht.
        assertEquals(listOf(7, 1), failing.applied)
        assertEquals(1, failing.value)
        assertTrue(last.applied.isEmpty())
    }

    @Test
    fun `wirft auch das Zuruecksetzen, werden die uebrigen trotzdem zurueckgesetzt`() {
        val undone = ArrayList<String>()
        val sections = listOf(
            PreparedSection(apply = {}, undo = { undone += "a" }),
            PreparedSection(apply = {}, undo = { throw IllegalArgumentException("undo") }),
            PreparedSection(apply = { throw UnsupportedOperationException("apply") }, undo = { undone += "c" }),
        )
        val error = applyAll(sections)
        assertTrue(error is UnsupportedOperationException)
        assertEquals(listOf("c", "a"), undone)
    }

    @Test
    fun `ohne Abschnitte gibt es nichts zu tun`() {
        assertNull(applyAll(emptyList()))
    }

    @Test
    fun `Uebersicht nennt Inhalt, Zeit, Version, Fehlendes und Kaputtes`() {
        val entries = listOf(entry(words, Store("\"a\"")), entry(numbers, Store(1)), entry(other, Store("\"b\"")))
        val text = """{"format":"atrium-backup","version":1,"appVersion":"0.2.0","created":"2026-12-12T13:05:00Z",
            "sections":{"words":"neu","numbers":"kaputt","neu_in_2":{}}}"""
        val read = Backup.decode(text, listOf(words, numbers, other)) as BackupRead.Restorable
        val preview = previewOf(entries, read)
        assertEquals(Instant.parse("2026-12-12T13:05:00Z"), preview.created)
        assertEquals("0.2.0", preview.appVersion)
        assertEquals(listOf(BackupText.Name(words.key.length)), preview.contents)
        assertEquals(listOf(numbers.key.length), preview.broken)
        assertEquals(listOf(other.key.length), preview.missing)
        assertTrue(preview.newer)
    }

    @Test
    fun `Uebersicht ohne Teile aus neueren Versionen`() {
        val entries = listOf(entry(words, Store("\"a\"")))
        val read = read(BackupPart(words, "\"neu\""), sections = listOf(words))
        assertFalse(previewOf(entries, read).newer)
    }

    /** Zählt, wie viele Bytes gelesen wurden. */
    private class Counting(private val source: InputStream) : InputStream() {
        var total = 0L

        override fun read(): Int = source.read().also { if (it >= 0) total++ }

        override fun read(b: ByteArray, off: Int, len: Int): Int = source.read(b, off, len).also { if (it > 0) total += it }
    }

    @Test
    fun `Datei bis zur Grenze wird ganz gelesen`() {
        val bytes = ByteArray(Backup.MAX_BYTES) { (it % 251).toByte() }
        assertArrayEquals(bytes, BackupFiles.readAtMost(ByteArrayInputStream(bytes), Backup.MAX_BYTES))
        assertArrayEquals(ByteArray(0), BackupFiles.readAtMost(ByteArrayInputStream(ByteArray(0)), Backup.MAX_BYTES))
    }

    @Test
    fun `groessere Datei wird hoechstens bis ein Byte ueber der Grenze gelesen`() {
        val input = Counting(ByteArrayInputStream(ByteArray(Backup.MAX_BYTES + 200_000)))
        assertNull(BackupFiles.readAtMost(input, Backup.MAX_BYTES))
        assertEquals(Backup.MAX_BYTES + 1L, input.total)
    }

    @Test
    fun `kleine Grenze mit kleinen Happen`() {
        val input = Counting(ByteArrayInputStream(ByteArray(10)))
        assertNull(BackupFiles.readAtMost(input, 3))
        assertEquals(4L, input.total)
        assertNull(BackupFiles.readAtMost(ByteArrayInputStream(ByteArray(4)), 3))
        assertEquals(3, BackupFiles.readAtMost(ByteArrayInputStream(ByteArray(3)), 3)?.size)
    }
}
