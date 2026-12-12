package de.axelcypher.atrium.apps

import android.content.pm.ApplicationInfo
import de.axelcypher.atrium.core.AppRemoval
import org.junit.Assert.assertEquals
import org.junit.Test

/** `core` kennt Android nicht; hier wird geprüft, dass die Flags von [AppRemoval] die von `ApplicationInfo` sind. */
class AppRemovalConstantsTest {
    @Test
    fun `Flags in core stimmen mit ApplicationInfo ueberein`() {
        assertEquals(ApplicationInfo.FLAG_SYSTEM, AppRemoval.FLAG_SYSTEM)
        assertEquals(ApplicationInfo.FLAG_UPDATED_SYSTEM_APP, AppRemoval.FLAG_UPDATED_SYSTEM_APP)
    }
}
