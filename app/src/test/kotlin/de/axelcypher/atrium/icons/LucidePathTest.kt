package de.axelcypher.atrium.icons

import androidx.compose.ui.graphics.vector.PathParser
import de.axelcypher.atrium.core.LucideCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Die mitgelieferte Datei der Lucide-Symbole (Schritt 22) lässt sich mit dem Parser lesen, mit dem [LucideIcons] zeichnet:
 * Jeder Abschnitt jedes Symbols wird zu genau einem Befehl (das Skript schreibt vor jeden Abschnitt seinen Buchstaben),
 * keiner fällt still weg.
 */
class LucidePathTest {
    @Test
    fun `alle Pfade sind fuer den Parser lesbar`() {
        val file = File("src/main/assets/lucide/icons.txt")
        val catalog = file.useLines { LucideCatalog.parse(it) }
        assertTrue(catalog.symbols.size > 1500)
        for (symbol in catalog.symbols) {
            val nodes = PathParser().parsePathString(symbol.path).toNodes()
            assertEquals(symbol.name, symbol.path.count { it.isLetter() }, nodes.size)
        }
    }
}
