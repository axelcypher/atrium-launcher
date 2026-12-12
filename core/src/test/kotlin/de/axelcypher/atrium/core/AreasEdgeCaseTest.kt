package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

/** Randfälle zu Areas, AreasJson und MenuContent (aus dem Review 03-bereiche, Versuch 1). */
class AreasEdgeCaseTest {
    private fun app(label: String, pkg: String, profile: ProfileKind = ProfileKind.MAIN) =
        AppEntry(AppKey(pkg, "Main", if (profile == ProfileKind.WORK) 10 else 0), label, profile)

    // Tag-Zeichen (Cf) gehören zu Flaggen-Emoji von Untergebieten.
    @Test
    fun `Flagge Schottland bleibt erhalten`() {
        val scotland = "\uD83C\uDFF4\uDB40\uDC67\uDB40\uDC62\uDB40\uDC73\uDB40\uDC63\uDB40\uDC74\uDB40\uDC7F"
        assertEquals("Reisen $scotland", Areas.cleanName("Reisen $scotland"))
    }

    // ZWNJ (U+200C) ist in persischer und indischer Schrift Teil der Schreibung.
    @Test
    fun `ZWNJ in persischem Wort bleibt erhalten`() {
        val word = "\u0645\u06CC\u200C\u062E\u0648\u0627\u0647\u0645"
        assertEquals(word, Areas.cleanName(word))
    }

    // Ein Name nur aus unsichtbaren Zeichen, die zur Schreibung gehören, ist leer.
    @Test
    fun `Name nur aus ZWJ oder Variantenselektor gilt als leer`() {
        assertEquals(AreaError.EMPTY_NAME, Areas.EMPTY.create("\u200D").error)
        assertEquals(AreaError.EMPTY_NAME, Areas.EMPTY.create("\uFE0F").error)
    }

    @Test
    fun `Geschaeftlich als Name des Standardbereichs in der Datei wird Apps`() {
        val areas = checkNotNull(AreasJson.decode("""{"version":1,"areas":[{"id":"apps","name":"GESCHÄFTLICH"}]}"""))
        assertEquals(listOf("Apps", "Geschäftlich"), areas.list.map { it.name })
    }

    @Test
    fun `Standardbereich doppelt in der Datei steht einmal an erster Stelle seines Vorkommens`() {
        val text = """{"version":1,"areas":[{"id":"b1","name":"Medien"},{"id":"apps","name":"Alle"},{"id":"apps","name":"Zwei"}]}"""
        val areas = checkNotNull(AreasJson.decode(text))
        assertEquals(listOf("b1" to "Medien", "apps" to "Alle", "work" to "Geschäftlich"), areas.list.map { it.id to it.name })
    }

    @Test
    fun `Version als grosse Zahl oder negativ ist kaputt`() {
        assertNull(AreasJson.decode("""{"version":4294967297}"""))
        assertNull(AreasJson.decode("""{"version":-1}"""))
        assertNotNull(AreasJson.decode("""{"version":1}"""))
    }

    @Test
    fun `hin und zurueck mit Unicode-Namen und Arbeitsprofil-Zuordnung`() {
        val work = AppKey("org.example.w", "Main", 10)
        var areas = Areas.EMPTY
        val created = areas.create("Spiele \uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67 ÄÖÜ \"x\\y\"")
        areas = created.areas.assign(work, checkNotNull(created.created).id).areas.hide(work)
        val back = checkNotNull(AreasJson.decode(AreasJson.encode(areas)))
        assertEquals(areas, back)
    }

    @Test
    fun `versteckte Arbeits-App fehlt in Gruppierung und Suche, Geschaeftlich faellt weg`() {
        val w = app("Mail", "org.example.w", ProfileKind.WORK)
        val m = app("Maps", "org.example.m")
        val areas = Areas.EMPTY.hide(w.key)
        val search = AppSearch(Locale.GERMAN)
        val sorted = search.sorted(listOf(w, m))
        assertEquals(listOf("area:apps"), areas.group(sorted) { it }.map { it.key })
        assertEquals(listOf(m), MenuContent.results(sorted, areas, search, "ma") { it })
        assertEquals(listOf(w), areas.hiddenOf(sorted) { it })
    }

    @Test
    fun `Klon-App mit gleichem Namen steht im Standardbereich hinter der Haupt-App`() {
        val main = app("Chat", "org.example.c")
        val clone = AppEntry(AppKey("org.example.c", "Main", 95), "Chat", ProfileKind.CLONE)
        val sorted = AppSearch(Locale.GERMAN).sorted(listOf(clone, main))
        val sections = Areas.EMPTY.group(sorted) { it }
        assertEquals(1, sections.size)
        assertEquals(listOf(ProfileKind.MAIN, ProfileKind.CLONE), sections.single().apps.map { it.profile })
    }

    @Test
    fun `verschieben an Anfang und Ende, loeschen nach verschieben`() {
        var a = Areas.EMPTY
        val b1 = a.create("Eins").also { a = it.areas }.created!!
        val b2 = a.create("Zwei").also { a = it.areas }.created!!
        a = a.move(b2.id, 0).areas
        assertEquals(listOf(b2.id, "apps", b1.id, "work"), a.list.map { it.id })
        a = a.move("apps", 2).areas
        assertEquals(listOf(b2.id, b1.id, "apps", "work"), a.list.map { it.id })
        assertEquals(AreaError.INVALID_POSITION, a.move(b1.id, 4).error)
        assertEquals(AreaError.INVALID_POSITION, a.move(b1.id, -1).error)
        a = a.delete(b2.id).areas
        assertEquals(listOf(b1.id, "apps", "work"), a.list.map { it.id })
    }
}
