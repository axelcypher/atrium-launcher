package de.axelcypher.atrium.core

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Review-Tests zu Schritt 11 (Auto-Update), Bericht docs/reviews/11-auto-update-attempt-1.md (R4: Punktsegmente). */
class UpdateEdgeCaseTest {
    private val apk = ByteArray(150_000) { (it % 241).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(apk).joinToString("") { "%02x".format(it) }
    private val base = "https://github.com/axelcypher/atrium-launcher/releases/download/v0.2.0/"
    private val name = "atrium-0.2.0-57-release.apk"

    private fun candidate(sha256: String? = sha) = UpdateCandidate("v0.2.0", "0.2.0", 57, base + name, apk.size.toLong(), sha256)

    private fun tempDir(): File = Files.createTempDirectory("atrium-review").toFile()

    /** Liefert [bytes] Bytes und wirft dann eine IOException, wie eine abgerissene Verbindung. */
    private class BrokenStream(private val bytes: Int) : InputStream() {
        private var sent = 0
        override fun read(): Int {
            if (sent >= bytes) throw IOException("Verbindung abgerissen")
            sent++
            return 0
        }
    }

    @Test
    fun `abgerissene Verbindung mitten im Download hinterlässt keine Datei`() {
        val dir = tempDir()
        val target = File(dir, "update.apk")
        val client = UpdateClient { _, _ -> HttpStream(200, apk.size.toLong(), BrokenStream(70_000)) }
        expectFailure { client.download(candidate(), target) }
        assertFalse(target.exists())
        assertEquals(0, dir.listFiles()?.size)
    }

    @Test
    fun `Fehler beim Öffnen der Verbindung wird zur UpdateException`() {
        val dir = tempDir()
        val client = UpdateClient { _, _ -> throw IOException("kein Netz") }
        expectFailure { client.latestRelease() }
        expectFailure { client.download(candidate(), File(dir, "update.apk")) }
        assertEquals(0, dir.listFiles()?.size)
    }

    @Test
    fun `abgerissene Antwort der API wird zur UpdateException`() {
        val client = UpdateClient { _, _ -> HttpStream(200, -1, BrokenStream(10)) }
        expectFailure { client.latestRelease() }
    }

    @Test
    fun `ohne Content-Length mit passender Größe und Prüfsumme gelingt der Download`() {
        val target = File(tempDir(), "update.apk")
        UpdateClient { _, _ -> HttpStream(200, -1, ByteArrayInputStream(apk)) }.download(candidate(), target)
        assertEquals(apk.size.toLong(), target.length())
        assertFalse(File(target.parentFile, "update.apk.part").exists())
    }

    @Test
    fun `fehlender Zielordner wird zur UpdateException`() {
        val target = File(File(tempDir(), "fehlt"), "update.apk")
        val client = UpdateClient { _, _ -> HttpStream(200, apk.size.toLong(), ByteArrayInputStream(apk)) }
        expectFailure { client.download(candidate(), target) }
        assertFalse(target.exists())
    }

    @Test
    fun `Download-Anfrage geht an die Adresse des Assets mit User-Agent und ohne weitere Daten`() {
        var asked: String? = null
        var headers: Map<String, String> = emptyMap()
        val client = UpdateClient { u, h ->
            asked = u
            headers = h
            HttpStream(200, apk.size.toLong(), ByteArrayInputStream(apk))
        }
        client.download(candidate(), File(tempDir(), "update.apk"))
        assertEquals(base + name, asked)
        assertEquals(setOf("Accept", "User-Agent"), headers.keys)
        assertEquals("atrium-updater", headers["User-Agent"])
    }

    @Test
    fun `Asset-Name mit führenden Nullen und Name ohne Pfad`() {
        assertEquals(57L, UpdateAssetName.parse("atrium-0.2.0-057-release.apk")?.versionCode)
        assertNull(UpdateAssetName.parse("../atrium-0.2.0-57-release.apk"))
        assertNull(UpdateAssetName.parse("atrium-0.2.0-57-release.apk.part"))
        assertNull(UpdateAssetName.parse("Atrium-0.2.0-57-release.apk"))
    }

    @Test
    fun `Entwurf oder Vorabversion verworfen, auch wenn höchster Code`() {
        val asset = GitHubAsset(name, base + name, 1000, "sha256:$sha")
        assertNull(UpdateSelector.select(GitHubRelease("v0.2.0", draft = true, prerelease = true, assets = listOf(asset)), 1))
    }

    @Test
    fun `Asset-Größe genau an den Grenzen`() {
        fun sel(size: Long) = UpdateSelector.select(GitHubRelease("v0.2.0", assets = listOf(GitHubAsset(name, base + name, size, null))), 1)
        assertEquals(1L, sel(1)?.size)
        assertEquals(UpdateSelector.MAX_APK_BYTES, sel(UpdateSelector.MAX_APK_BYTES)?.size)
        assertNull(sel(-1))
    }

    @Test
    fun `Adresse mit Punktsegmenten verlässt das eigene Repo nicht`() {
        // HttpURLConnection auf Android (OkHttp) löst ".." auf; die Anfrage ginge an ein anderes Repo.
        val url = base + "../../../../../example/other/releases/download/v1/$name"
        assertFalse(UpdateSelector.isGitHubDownload(url))
    }

    @Test
    fun `Uhr in der Zukunft blockiert auch den Wiederholungsabstand nicht`() {
        val now = 1_800_000_000_000L
        assertTrue(UpdateSchedule.isDue(now, null, now + 60_000L))
        assertTrue(UpdateSchedule.isDue(now, now - 7 * 3_600_000L, now + 60_000L))
        assertFalse(UpdateSchedule.isDue(now, now - 7 * 3_600_000L, now - 60_000L))
    }

    @Test
    fun `nach Fehler und ohne Freigabe auf Tippen zur Einstellung, nicht installieren`() {
        assertEquals(UpdateStep.ASK_PERMISSION, UpdateSchedule.nextStep(foreground = false, canInstall = false, userAsked = true, onlyOnTap = true))
        assertEquals(UpdateStep.WAIT, UpdateSchedule.nextStep(foreground = true, canInstall = true, userAsked = false, onlyOnTap = true))
    }

    private fun expectFailure(block: () -> Unit) {
        try {
            block()
        } catch (_: UpdateException) {
            return
        }
        fail("UpdateException erwartet")
    }
}
