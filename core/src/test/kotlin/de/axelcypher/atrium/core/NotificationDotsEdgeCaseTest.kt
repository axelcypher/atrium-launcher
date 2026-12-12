package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Randfälle von Filter und Zählung der Benachrichtigungspunkte (aus Review 07); alle Pakete erfunden. */
class NotificationDotsEdgeCaseTest {
    private val mail = "org.example.mail"
    private val chat = "org.example.chat"

    private fun info(
        packageName: String = mail,
        userSerial: Long = 0,
        canShowBadge: Boolean = true,
        groupSummary: Boolean = false,
        ongoing: Boolean = false,
        defaultChannel: Boolean = false,
        hasContent: Boolean = true,
    ) = NotificationInfo(packageName, userSerial, canShowBadge, groupSummary, ongoing, defaultChannel, hasContent)

    private fun app(packageName: String = mail, className: String = "$packageName.Main", userSerial: Long = 0) =
        AppKey(packageName, className, userSerial)

    @Test
    fun `jede Sperre allein verhindert den Punkt`() {
        assertFalse(NotificationDots.isCounted(info(canShowBadge = false)))
        assertFalse(NotificationDots.isCounted(info(groupSummary = true)))
        assertFalse(NotificationDots.isCounted(info(hasContent = false)))
        assertFalse(NotificationDots.isCounted(info(ongoing = true, defaultChannel = true)))
    }

    @Test
    fun `nur eine Gruppen-Zusammenfassung ergibt keinen Punkt`() {
        assertSame(NotificationDots.EMPTY, NotificationDots.of(listOf(info(groupSummary = true))))
    }

    @Test
    fun `dauerhaft im eigenen Kanal braucht trotzdem Titel oder Text und die Erlaubnis`() {
        assertFalse(NotificationDots.isCounted(info(ongoing = true, hasContent = false)))
        assertFalse(NotificationDots.isCounted(info(ongoing = true, canShowBadge = false)))
        assertTrue(NotificationDots.isCounted(info(ongoing = true)))
    }

    @Test
    fun `Klon- und Arbeitsprofil sind vom Hauptprofil getrennt`() {
        val dots = NotificationDots.of(listOf(info(mail, 11), info(chat, 10)))
        assertTrue(dots.hasDot(app(mail, userSerial = 11)))
        assertFalse(dots.hasDot(app(mail, userSerial = 0)))
        assertFalse(dots.hasDot(app(mail, userSerial = 10)))
        assertTrue(dots.hasDot(app(chat, userSerial = 10)))
        assertFalse(dots.hasDot(app(chat, userSerial = 0)))
    }

    @Test
    fun `alle Eintraege eines Pakets im Profil sehen dieselbe Anzahl`() {
        val dots = NotificationDots.of(listOf(info(), info(), info()))
        assertEquals(3, dots.count(app(className = "$mail.Inbox")))
        assertEquals(3, dots.count(app(className = "$mail.Compose")))
    }

    @Test
    fun `Paketname muss genau passen`() {
        val dots = NotificationDots.of(listOf(info("org.example.mail.beta")))
        assertFalse(dots.hasDot(app(mail)))
        assertTrue(dots.hasDot(app("org.example.mail.beta")))
    }

    @Test
    fun `Punkt verschwindet mit der letzten zaehlenden Benachrichtigung`() {
        val before = NotificationDots.of(listOf(info(), info(groupSummary = true)))
        val after = NotificationDots.of(listOf(info(groupSummary = true)))
        assertTrue(before.hasDot(app()))
        assertFalse(after.hasDot(app()))
        assertNotEquals(before, after)
    }

    @Test
    fun `nimmt jedes Iterable und haelt nur Paket, Profil und Anzahl`() {
        val dots = NotificationDots.of(sequenceOf(info(), info(chat, 10)).asIterable())
        assertEquals(mapOf(DotKey(mail, 0) to 1, DotKey(chat, 10) to 1), dots.counts)
        assertEquals(dots.hashCode(), NotificationDots.of(listOf(info(chat, 10), info())).hashCode())
    }
}
