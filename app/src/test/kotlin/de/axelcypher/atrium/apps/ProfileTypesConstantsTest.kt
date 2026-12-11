package de.axelcypher.atrium.apps

import android.os.UserManager
import de.axelcypher.atrium.core.ProfileTypes
import org.junit.Assert.assertEquals
import org.junit.Test

/** `core` kennt Android nicht; hier wird geprüft, dass seine Profilarten die von `UserManager` sind. */
class ProfileTypesConstantsTest {
    @Test
    fun `Profilarten in core stimmen mit UserManager ueberein`() {
        assertEquals(UserManager.USER_TYPE_PROFILE_MANAGED, ProfileTypes.MANAGED)
        assertEquals(UserManager.USER_TYPE_PROFILE_CLONE, ProfileTypes.CLONE)
        assertEquals(UserManager.USER_TYPE_PROFILE_PRIVATE, ProfileTypes.PRIVATE)
    }
}
