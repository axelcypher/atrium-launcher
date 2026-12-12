package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Modell [AppOverrides]: umbenennen, zurücksetzen, Symbol, Grenzen, Lesen fremder Werte und Wegfallen. */
class AppOverridesTest {
    private val mail = AppEntry(AppKey("org.example.mail", "org.example.mail.Main", 0), "Mail", ProfileKind.MAIN)
    private val music = AppKey("org.example.music", "org.example.music.Player", 0)
    private val pack = AreaIcon.Pack("org.example.icons", "mail_alt")

    @Test
    fun `umbenennen setzt den bereinigten Namen und laesst den Namen aus dem System stehen`() {
        val edit = AppOverrides.EMPTY.rename(mail, "  Post\u200B  eingang ")
        assertNull(edit.error)
        assertEquals(AppOverride(name = "Post eingang"), edit.overrides[mail.key])
        val shown = edit.overrides.apply(mail)
        assertEquals("Post eingang", shown.label)
        assertEquals("Mail", shown.systemLabel)
        assertEquals(mail.key, shown.key)
    }

    @Test
    fun `leerer Name und Name aus dem System setzen zurueck`() {
        val named = AppOverrides.EMPTY.rename(mail, "Post").overrides
        assertTrue(named.rename(mail, "").overrides.isEmpty())
        assertTrue(named.rename(mail, "   ").overrides.isEmpty())
        // Nur unsichtbare Zeichen (Wortverbinder bleibt beim Bereinigen) gelten als leer.
        assertTrue(named.rename(mail, "\u200D").overrides.isEmpty())
        assertTrue(named.rename(mail, " Mail ").overrides.isEmpty())
        // Zurücksetzen auf einen umbenannten Eintrag nimmt den Systemnamen aus dem Eintrag, nicht den angezeigten.
        assertTrue(named.rename(named.apply(mail), "Mail").overrides.isEmpty())
    }

    @Test
    fun `zurueckgesetzter Name behaelt das eigene Symbol`() {
        val both = AppOverrides.EMPTY.rename(mail, "Post").overrides.setIcon(mail.key, pack).overrides
        val reset = both.rename(mail, "").overrides
        assertEquals(AppOverride(icon = pack), reset[mail.key])
        assertEquals("Mail", reset.apply(mail).label)
    }

    @Test
    fun `Namen bis 50 Zeichen, laengere werden abgewiesen`() {
        val fifty = "x".repeat(AppOverrides.MAX_NAME_LENGTH)
        assertEquals(fifty, AppOverrides.EMPTY.rename(mail, fifty).overrides[mail.key]?.name)
        val tooLong = AppOverrides.EMPTY.rename(mail, fifty + "y")
        assertEquals(AppOverrideError.NAME_TOO_LONG, tooLong.error)
        assertTrue(tooLong.overrides.isEmpty())
        // Gezählt werden Zeichen, nicht UTF-16-Einheiten: 50 Emoji passen.
        val emoji = "🎲".repeat(AppOverrides.MAX_NAME_LENGTH)
        assertNull(AppOverrides.EMPTY.rename(mail, emoji).error)
    }

    @Test
    fun `gleicher Name aendert nichts`() {
        val named = AppOverrides.EMPTY.rename(mail, "Post").overrides
        assertSame(named, named.rename(mail, "Post").overrides)
        assertSame(AppOverrides.EMPTY, AppOverrides.EMPTY.rename(mail, "").overrides)
    }

    @Test
    fun `Symbol setzen, ersetzen und als Originalsymbol entfernen`() {
        val withPack = AppOverrides.EMPTY.setIcon(mail.key, pack).overrides
        assertEquals(AppOverride(icon = pack), withPack[mail.key])
        val withApp = withPack.setIcon(mail.key, AreaIcon.App(music)).overrides
        assertEquals(AppOverride(icon = AreaIcon.App(music)), withApp[mail.key])
        assertTrue(withApp.setIcon(mail.key, null).overrides.isEmpty())
        // Das Symbol der App selbst ist ihr Originalsymbol.
        assertTrue(withApp.setIcon(mail.key, AreaIcon.App(mail.key)).overrides.isEmpty())
    }

    @Test
    fun `Zahl der Eintraege ist begrenzt, vorhandene lassen sich weiter aendern`() {
        var overrides = AppOverrides.EMPTY
        repeat(AppOverrides.MAX_ENTRIES) { i ->
            overrides = overrides.setIcon(AppKey("org.example.app$i", "Main", 0), pack).overrides
        }
        assertEquals(AppOverrides.MAX_ENTRIES, overrides.entries.size)
        val full = overrides.rename(mail, "Post")
        assertEquals(AppOverrideError.TOO_MANY, full.error)
        assertSame(overrides, full.overrides)
        assertEquals(AppOverrideError.TOO_MANY, overrides.setIcon(mail.key, pack).error)
        val first = AppEntry(AppKey("org.example.app0", "Main", 0), "App 0", ProfileKind.MAIN)
        assertNull(overrides.rename(first, "Erste").error)
        assertEquals(AppOverrides.MAX_ENTRIES - 1, overrides.setIcon(first.key, null).overrides.entries.size)
    }

    @Test
    fun `of laesst Kaputtes einzeln weg`() {
        val clone = AppKey("org.example.mail", "org.example.mail.Main", 10)
        val read = AppOverrides.of(
            linkedMapOf(
                mail.key to AppOverride(name = " Post "),
                music to AppOverride(name = "x".repeat(51), icon = pack),
                clone to AppOverride(name = "   "),
                AppKey("org.example.self", "Main", 0) to AppOverride(icon = AreaIcon.App(AppKey("org.example.self", "Main", 0))),
            ),
        )
        assertEquals(AppOverride(name = "Post"), read[mail.key])
        assertEquals(AppOverride(icon = pack), read[music])
        assertNull(read[clone])
        assertEquals(2, read.entries.size)
    }

    @Test
    fun `of nimmt hoechstens die ersten Eintraege`() {
        val many = (0..AppOverrides.MAX_ENTRIES).associate { AppKey("org.example.app$it", "Main", 0) to AppOverride(name = "App $it") }
        val read = AppOverrides.of(many)
        assertEquals(AppOverrides.MAX_ENTRIES, read.entries.size)
        assertNull(read[AppKey("org.example.app${AppOverrides.MAX_ENTRIES}", "Main", 0)])
    }

    @Test
    fun `Eintrag faellt erst nach der Frist weg, und nur aus gelesenen Profilen`() {
        val work = AppKey("org.example.mail", "org.example.mail.Main", 10)
        val overrides = AppOverrides.EMPTY.setIcon(mail.key, pack).overrides
            .setIcon(music, pack).overrides
            .setIcon(work, pack).overrides
        // Nur das Hauptprofil ist gelesen; die Musik-App fehlt darin, das Arbeitsprofil fehlt ganz.
        val present = listOf(mail.key, AppKey("org.example.other", "Main", 0))
        val seen = setOf(mail.key, music, work)
        val first = overrides.sweep(present, emptyMap(), now = 1_000, seen = seen)
        assertSame(overrides, first.overrides)
        assertEquals(mapOf(music to 1_000L), first.missingSince)
        val early = overrides.sweep(present, first.missingSince, now = 1_000 + AppOverrides.MISSING_GRACE_MILLIS - 1, seen = seen)
        assertSame(overrides, early.overrides)
        val late = overrides.sweep(present, first.missingSince, now = 1_000 + AppOverrides.MISSING_GRACE_MILLIS, seen = seen)
        assertNull(late.overrides[music])
        assertEquals(setOf(mail.key, work), late.overrides.entries.keys)
        assertTrue(late.missingSince.isEmpty())
    }

    @Test
    fun `kehrt die App zurueck, beginnt die Frist neu`() {
        val overrides = AppOverrides.EMPTY.setIcon(music, pack).overrides
        val seen = setOf(mail.key, music)
        val missing = overrides.sweep(listOf(mail.key), emptyMap(), now = 0, seen = seen)
        val back = overrides.sweep(listOf(mail.key, music), missing.missingSince, now = 10, seen = seen)
        assertTrue(back.missingSince.isEmpty())
        val again = overrides.sweep(listOf(mail.key), back.missingSince, now = AppOverrides.MISSING_GRACE_MILLIS, seen = seen)
        assertSame(overrides, again.overrides)
        assertEquals(mapOf(music to AppOverrides.MISSING_GRACE_MILLIS), again.missingSince)
    }

    @Test
    fun `leere Liste loescht nichts`() {
        val overrides = AppOverrides.EMPTY.setIcon(music, pack).overrides
        val sweep = overrides.sweep(emptyList(), emptyMap(), now = Long.MAX_VALUE, seen = setOf(music))
        assertSame(overrides, sweep.overrides)
        assertTrue(sweep.missingSince.isEmpty())
    }

    @Test
    fun `Eintrag einer App, die es hier noch nie gab, bleibt ueber die Frist hinaus`() {
        // Review 13 R1: aus einer Sicherung auf einem neuen Gerät, die App ist noch nicht installiert.
        val overrides = AppOverrides.EMPTY.setIcon(music, pack).overrides
        val present = listOf(mail.key)
        val first = overrides.sweep(present, emptyMap(), now = 0, seen = present.toSet())
        assertTrue(first.missingSince.isEmpty())
        val later = overrides.sweep(present, first.missingSince, now = 10 * AppOverrides.MISSING_GRACE_MILLIS, seen = present.toSet())
        assertSame(overrides, later.overrides)
        assertTrue(later.missingSince.isEmpty())
    }

    @Test
    fun `erscheint die App einmal und verschwindet dann, faellt ihr Eintrag nach der Frist weg`() {
        val overrides = AppOverrides.EMPTY.setIcon(music, pack).overrides
        val seen = HashSet<AppKey>()
        fun sweep(present: List<AppKey>, missing: Map<AppKey, Long>, now: Long): AppOverrideSweep {
            seen += present
            return overrides.sweep(present, missing, now, seen)
        }
        val before = sweep(listOf(mail.key), emptyMap(), now = 0)
        assertTrue(before.missingSince.isEmpty())
        // Installiert: Ab jetzt gilt die App als gesehen.
        val installed = sweep(listOf(mail.key, music), before.missingSince, now = 1_000)
        assertSame(overrides, installed.overrides)
        val gone = sweep(listOf(mail.key), installed.missingSince, now = 2_000)
        assertEquals(mapOf(music to 2_000L), gone.missingSince)
        val late = sweep(listOf(mail.key), gone.missingSince, now = 2_000 + AppOverrides.MISSING_GRACE_MILLIS)
        assertNull(late.overrides[music])
    }
}
