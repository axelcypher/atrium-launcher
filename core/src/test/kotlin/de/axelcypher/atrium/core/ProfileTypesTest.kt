package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileTypesTest {
    @Test
    fun `nur ein verwaltetes Profil ist Arbeit, Klon ist Klon, privat fehlt`() {
        assertEquals(ProfileKind.WORK, ProfileTypes.kindOf(ProfileTypes.MANAGED))
        assertEquals(ProfileKind.CLONE, ProfileTypes.kindOf(ProfileTypes.CLONE))
        assertNull(ProfileTypes.kindOf(ProfileTypes.PRIVATE))
    }

    @Test
    fun `unbekannte Arten gelten wie das Hauptprofil`() {
        assertEquals(ProfileKind.MAIN, ProfileTypes.kindOf("android.os.usertype.profile.SPAETER"))
        assertEquals(ProfileKind.MAIN, ProfileTypes.kindOf(""))
    }
}
