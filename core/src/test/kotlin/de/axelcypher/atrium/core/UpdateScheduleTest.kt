package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateScheduleTest {
    private val hour = 60 * 60_000L
    private val now = 1_800_000_000_000L

    @Test
    fun `erste Prüfung sofort`() {
        assertTrue(UpdateSchedule.isDue(now, null, null))
    }

    @Test
    fun `nach Erfolg erst wieder nach sechs Stunden`() {
        assertFalse(UpdateSchedule.isDue(now, now - 5 * hour, now - 5 * hour))
        assertTrue(UpdateSchedule.isDue(now, now - 6 * hour, now - 6 * hour))
    }

    @Test
    fun `nach Fehlschlag erst wieder nach einer halben Stunde`() {
        assertFalse(UpdateSchedule.isDue(now, null, now - 29 * 60_000L))
        assertTrue(UpdateSchedule.isDue(now, null, now - 30 * 60_000L))
        // Ein gescheiterter Versuch nach einem alten Erfolg bremst ebenso.
        assertFalse(UpdateSchedule.isDue(now, now - 10 * hour, now - 10 * 60_000L))
    }

    @Test
    fun `zurückgestellte Uhr blockiert nicht`() {
        assertTrue(UpdateSchedule.isDue(now, now + 3 * hour, null))
        assertTrue(UpdateSchedule.isDue(now, now + 3 * hour, now + 3 * hour))
    }

    @Test
    fun `installiert von selbst nur im Hintergrund`() {
        assertEquals(UpdateStep.WAIT, UpdateSchedule.nextStep(foreground = true, canInstall = true, userAsked = false, onlyOnTap = false))
        assertEquals(UpdateStep.INSTALL, UpdateSchedule.nextStep(foreground = false, canInstall = true, userAsked = false, onlyOnTap = false))
    }

    @Test
    fun `auf Tippen sofort, auch vorn`() {
        assertEquals(UpdateStep.INSTALL, UpdateSchedule.nextStep(foreground = true, canInstall = true, userAsked = true, onlyOnTap = false))
        assertEquals(UpdateStep.INSTALL, UpdateSchedule.nextStep(foreground = true, canInstall = true, userAsked = true, onlyOnTap = true))
    }

    @Test
    fun `ohne Freigabe nur auf Tippen zur Einstellung`() {
        assertEquals(UpdateStep.WAIT, UpdateSchedule.nextStep(foreground = false, canInstall = false, userAsked = false, onlyOnTap = false))
        assertEquals(UpdateStep.ASK_PERMISSION, UpdateSchedule.nextStep(foreground = true, canInstall = false, userAsked = true, onlyOnTap = false))
    }

    @Test
    fun `nach verlangter Bestätigung oder Fehler nicht still erneut`() {
        assertEquals(UpdateStep.WAIT, UpdateSchedule.nextStep(foreground = false, canInstall = true, userAsked = false, onlyOnTap = true))
    }

    @Test
    fun `Eintrag im Startmenü nur, wenn es etwas zu tippen gibt`() {
        assertNull(UpdateStatus.Idle.actionableVersion())
        assertNull(UpdateStatus.Downloading("0.2.0").actionableVersion())
        assertNull(UpdateStatus.Installing("0.2.0").actionableVersion())
        assertEquals("0.2.0", UpdateStatus.Ready("0.2.0").actionableVersion())
        assertEquals("0.2.0", UpdateStatus.NeedsPermission("0.2.0").actionableVersion())
        assertEquals("0.2.0", UpdateStatus.NeedsConfirmation("0.2.0").actionableVersion())
        assertEquals("0.2.0", UpdateStatus.Failed("0.2.0", "kaputt").actionableVersion())
    }
}
