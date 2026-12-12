package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Filter und Zählung der Benachrichtigungspunkte ([NotificationDots]); alle Pakete erfunden. */
class NotificationDotsTest {
    private val mail = "org.example.mail"
    private val chat = "org.example.chat"

    /** Eine Benachrichtigung, die zählt; die Fälle ändern nur, was sie prüfen. */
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
    fun `gewoehnliche Benachrichtigung zaehlt`() {
        assertTrue(NotificationDots.isCounted(info()))
    }

    @Test
    fun `ohne Erlaubnis fuer Punkte zaehlt nichts`() {
        assertFalse(NotificationDots.isCounted(info(canShowBadge = false)))
    }

    @Test
    fun `Gruppen-Zusammenfassung zaehlt nicht, die Einzelnen schon`() {
        val dots = NotificationDots.of(listOf(info(groupSummary = true), info(), info()))
        assertEquals(2, dots.count(app()))
    }

    @Test
    fun `ohne Titel und Text zaehlt nichts`() {
        assertFalse(NotificationDots.isCounted(info(hasContent = false)))
    }

    @Test
    fun `dauerhaft im Standard-Kanal zaehlt nicht, sonst schon`() {
        assertFalse(NotificationDots.isCounted(info(ongoing = true, defaultChannel = true)))
        // Dauerhaft in einem eigenen Kanal (z. B. laufende Wiedergabe) oder nicht dauerhaft im Standard-Kanal: zählt.
        assertTrue(NotificationDots.isCounted(info(ongoing = true, defaultChannel = false)))
        assertTrue(NotificationDots.isCounted(info(ongoing = false, defaultChannel = true)))
    }

    @Test
    fun `Zaehlung je Paket und Profil`() {
        val dots = NotificationDots.of(
            listOf(
                info(mail, 0),
                info(mail, 0),
                info(mail, 10),
                info(chat, 0),
                info(chat, 0, canShowBadge = false),
            ),
        )
        assertEquals(
            mapOf(DotKey(mail, 0) to 2, DotKey(mail, 10) to 1, DotKey(chat, 0) to 1),
            dots.counts,
        )
    }

    @Test
    fun `Punkt an allen Eintraegen des Pakets im selben Profil, nicht im anderen`() {
        val dots = NotificationDots.of(listOf(info(mail, 0)))
        assertTrue(dots.hasDot(app(mail, "$mail.Inbox", 0)))
        assertTrue(dots.hasDot(app(mail, "$mail.Compose", 0)))
        assertFalse(dots.hasDot(app(mail, "$mail.Inbox", 10)))
        assertFalse(dots.hasDot(app(chat)))
        assertEquals(0, dots.count(app(chat)))
    }

    @Test
    fun `ohne zaehlende Benachrichtigung leer`() {
        assertSame(NotificationDots.EMPTY, NotificationDots.of(emptyList()))
        assertSame(NotificationDots.EMPTY, NotificationDots.of(listOf(info(hasContent = false), info(groupSummary = true))))
        assertFalse(NotificationDots.EMPTY.hasDot(app()))
    }

    @Test
    fun `gleiche Zaehlung ist gleich`() {
        // Der StateFlow im ViewModel gibt dann nichts Neues weiter.
        assertEquals(NotificationDots.of(listOf(info(), info(chat))), NotificationDots.of(listOf(info(chat), info())))
    }
}
