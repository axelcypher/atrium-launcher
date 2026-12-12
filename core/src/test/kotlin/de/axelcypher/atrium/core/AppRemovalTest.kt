package de.axelcypher.atrium.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Deinstallierbarkeit einer App ([AppRemoval], Schritt 16). */
class AppRemovalTest {
    @Test
    fun `eine installierte App laesst sich deinstallieren`() {
        assertTrue(AppRemoval.canUninstall(0))
    }

    @Test
    fun `eine System-App ohne Update nicht`() {
        assertFalse(AppRemoval.canUninstall(AppRemoval.FLAG_SYSTEM))
    }

    @Test
    fun `eine System-App mit Update schon (das System entfernt dann das Update)`() {
        assertTrue(AppRemoval.canUninstall(AppRemoval.FLAG_SYSTEM or AppRemoval.FLAG_UPDATED_SYSTEM_APP))
    }

    @Test
    fun `andere Flags aendern nichts`() {
        val other = (1 shl 2) or (1 shl 8) or (1 shl 23)
        assertTrue(AppRemoval.canUninstall(other))
        assertFalse(AppRemoval.canUninstall(other or AppRemoval.FLAG_SYSTEM))
        assertTrue(AppRemoval.canUninstall(other or AppRemoval.FLAG_SYSTEM or AppRemoval.FLAG_UPDATED_SYSTEM_APP))
    }
}
