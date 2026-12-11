package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Layout A–Z: Anfangsbuchstaben, Abschnitte, Buchstabenleiste ([AlphabetIndex]). */
class AlphabetIndexTest {
    private val search = AppSearch(Locale.GERMAN)

    private fun letters(vararg labels: String) = labels.map { AlphabetIndex.letterOf(it) }

    private fun index(vararg labels: String): AlphabetIndex<String> {
        val entries = labels.mapIndexed { i, label -> AppEntry(AppKey("org.example.app$i", "Main", 0), label, ProfileKind.MAIN) }
        return AlphabetIndex.of(search.sorted(entries).map { it.label }) { it }
    }

    @Test
    fun `Anfangsbuchstabe gross, Umlaute und Akzente zaehlen zum Grundbuchstaben`() {
        assertEquals(listOf('M', 'M', 'A', 'O', 'U', 'E', 'C', 'S'), letters("Mail", "mail", "Ärzte", "öffi", "Über", "Éclair", "Ça va", "ßtraße"))
    }

    @Test
    fun `lateinische Buchstaben ohne Zerlegung zaehlen zu ihrem Grundbuchstaben`() {
        assertEquals(listOf('O', 'A', 'O', 'L', 'D', 'I', 'I'), letters("Ørsted", "Æble", "Œuvre", "Łódź", "Đakovo", "ılık", "İzmir"))
    }

    @Test
    fun `Ziffern, Satzzeichen, Symbole und andere Schriften stehen unter Raute`() {
        assertEquals(
            List(8) { AlphabetIndex.OTHER },
            letters("4 Bilder", "1Password", "#Home", "(Beta)", "€ Rechner", "Ωmega", "Почта", "地図"),
        )
    }

    @Test
    fun `Leer- und Formatzeichen am Anfang zaehlen nicht, leerer Name ist Raute`() {
        assertEquals(listOf('K', 'K', 'K'), letters("  Karten", "\u200EKarten", "\u00A0Karten"))
        assertEquals(listOf('#', '#', '#'), letters("", "   ", "\u200B"))
    }

    @Test
    fun `Abschnitte in Reihenfolge der Leiste, Raute vorn, Reihenfolge der Apps bleibt`() {
        val index = index("Zoom", "Ärzte", "Amazon", "4 Bilder", "Edge", "Ωmega", "Éclair", "Bank")
        assertEquals(listOf('#', 'A', 'B', 'E', 'Z'), index.sections.map { it.letter })
        assertEquals(listOf("4 Bilder", "Ωmega"), index.sections[0].apps)
        // Sortiert wie die Suche: „Ärzte“ steht neben „Amazon“, „Éclair“ neben „Edge“.
        assertEquals(listOf("Amazon", "Ärzte"), index.sections[1].apps)
        assertEquals(listOf("Éclair", "Edge"), index.sections[3].apps)
    }

    @Test
    fun `Raute steht vorn, auch wenn die Sortierung andere Schriften hinten einordnet`() {
        val index = index("Почта", "Mail")
        assertEquals(listOf('#', 'M'), index.sections.map { it.letter })
        assertEquals(0, index.headerIndex('#'))
        assertEquals(2, index.headerIndex('M'))
    }

    @Test
    fun `leere Liste ergibt keine Abschnitte und keine Buchstaben`() {
        val index = AlphabetIndex.of(emptyList<String>()) { it }
        assertTrue(index.sections.isEmpty())
        assertTrue(index.letters.isEmpty())
        AlphabetIndex.BAR.forEach { assertNull(index.headerIndex(it)) }
        assertNull(index.headerIndexAt(0))
    }

    @Test
    fun `Buchstaben ohne Apps haben keinen Abschnitt`() {
        val index = index("Mail", "Musik", "Karten", "1Password")
        assertEquals(setOf('#', 'K', 'M'), index.letters)
        assertNull(index.headerIndex('A'))
        assertNull(index.headerIndex('Z'))
    }

    @Test
    fun `Lage der Ueberschriften in der flachen Liste`() {
        // # (Überschrift 0, eine App), K (2, eine App), M (4, zwei Apps): 7 Einträge.
        val index = index("Mail", "Musik", "Karten", "1Password")
        assertEquals(0, index.headerIndex('#'))
        assertEquals(2, index.headerIndex('K'))
        assertEquals(4, index.headerIndex('M'))
        assertEquals(listOf(0, 0, 2, 2, 4, 4, 4), (0..6).map { index.headerIndexAt(it) })
        assertNull(index.headerIndexAt(7))
        assertNull(index.headerIndexAt(-1))
    }

    @Test
    fun `Leiste hat Raute und A bis Z, gleichmaessig verteilt`() {
        assertEquals(27, AlphabetIndex.BAR.size)
        assertEquals('#', AlphabetIndex.BAR.first())
        assertEquals('Z', AlphabetIndex.BAR.last())
        assertEquals('#', AlphabetIndex.barLetterAt(0f))
        assertEquals('#', AlphabetIndex.barLetterAt(0.5f / 27))
        assertEquals('A', AlphabetIndex.barLetterAt(1.5f / 27))
        assertEquals('M', AlphabetIndex.barLetterAt(13.5f / 27))
        assertEquals('Z', AlphabetIndex.barLetterAt(0.9999f))
    }

    @Test
    fun `Leiste ausserhalb zaehlt als oberster oder unterster Buchstabe`() {
        assertEquals('#', AlphabetIndex.barLetterAt(-0.3f))
        assertEquals('Z', AlphabetIndex.barLetterAt(1f))
        assertEquals('Z', AlphabetIndex.barLetterAt(7f))
        assertEquals('#', AlphabetIndex.barLetterAt(Float.NaN))
        assertEquals('#', AlphabetIndex.barLetterAt(Float.NEGATIVE_INFINITY))
        assertEquals('Z', AlphabetIndex.barLetterAt(Float.POSITIVE_INFINITY))
    }

    @Test
    fun `Schluessel der Abschnitte passen nie zu einer App`() {
        val index = index("Mail", "1Password")
        index.sections.forEach { assertNull(AppKey.parse(it.key)) }
        assertEquals(listOf("letter:#", "letter:M"), index.sections.map { it.key })
    }

    @Test
    fun `Kompatibilitaetszeichen zaehlen zu ihrem Grundbuchstaben`() {
        assertEquals('F', AlphabetIndex.letterOf("\uFB01nanzblick")) // Ligatur fi
        assertEquals('M', AlphabetIndex.letterOf("\uFF2Dail")) // Vollbreite M
        assertEquals('D', AlphabetIndex.letterOf("\u01C5emo")) // Digraph Dz
    }
}
