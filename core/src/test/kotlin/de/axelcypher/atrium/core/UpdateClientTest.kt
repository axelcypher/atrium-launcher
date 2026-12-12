package de.axelcypher.atrium.core

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class UpdateClientTest {
    private val apk = ByteArray(200_000) { (it % 251).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(apk).joinToString("") { "%02x".format(it) }
    private val url = "https://github.com/axelcypher/atrium-launcher/releases/download/v0.2.0/atrium-0.2.0-57-release.apk"

    private fun candidate(size: Long = apk.size.toLong(), sha256: String? = sha) =
        UpdateCandidate("v0.2.0", "0.2.0", 57, url, size, sha256)

    private fun fetcher(status: Int = 200, body: ByteArray, length: Long = body.size.toLong()) =
        HttpFetcher { _, _ -> HttpStream(status, length, ByteArrayInputStream(body)) }

    private fun tempDir(): File = Files.createTempDirectory("atrium-update").toFile()

    @Test
    fun `fragt nur die Releases des eigenen Repos ab, mit User-Agent`() {
        var asked: String? = null
        var headers: Map<String, String> = emptyMap()
        UpdateClient { u, h ->
            asked = u
            headers = h
            HttpStream(404, 0, ByteArrayInputStream(ByteArray(0)))
        }.latestRelease()
        assertEquals("https://api.github.com/repos/axelcypher/atrium-launcher/releases/latest", asked)
        assertEquals("atrium-updater", headers["User-Agent"])
    }

    @Test
    fun `liest das neueste Release und ignoriert unbekannte Felder`() {
        val json = """{"tag_name":"v0.2.0","draft":false,"prerelease":false,"html_url":"x",
            "assets":[{"name":"atrium-0.2.0-57-release.apk","browser_download_url":"$url","size":5,"digest":"sha256:$sha","uploader":{}}]}"""
        val release = UpdateClient(fetcher(body = json.toByteArray())).latestRelease()
        assertEquals("v0.2.0", release?.tagName)
        assertEquals("sha256:$sha", release?.assets?.single()?.digest)
    }

    @Test
    fun `ohne Release null, andere Fehler als UpdateException`() {
        assertNull(UpdateClient(fetcher(404, ByteArray(0))).latestRelease())
        expectFailure { UpdateClient(fetcher(403, ByteArray(0))).latestRelease() }
        expectFailure { UpdateClient(fetcher(200, "kein json".toByteArray())).latestRelease() }
        expectFailure { UpdateClient(fetcher(200, """{"draft":false}""".toByteArray())).latestRelease() }
        expectFailure { UpdateClient(fetcher(200, ByteArray(2 * 1024 * 1024) { 'a'.code.toByte() })).latestRelease() }
    }

    @Test
    fun `nur HTTPS`() {
        expectFailure { UrlConnectionFetcher().open("http://github.com/axelcypher/atrium-launcher", emptyMap()) }
    }

    @Test
    fun `Download mit passender Größe und Prüfsumme`() {
        val target = File(tempDir(), "update.apk")
        var progress = 0L
        UpdateClient(fetcher(body = apk)).download(candidate(), target) { progress = it }
        assertArrayEquals(apk, target.readBytes())
        assertEquals(apk.size.toLong(), progress)
        assertFalse(File(target.parentFile, "update.apk.part").exists())
    }

    @Test
    fun `falsche Prüfsumme, falsche Größe oder Abbruch hinterlassen keine Datei`() {
        val dir = tempDir()
        val target = File(dir, "update.apk")
        expectFailure { UpdateClient(fetcher(body = apk)).download(candidate(sha256 = "0".repeat(64)), target) }
        expectFailure { UpdateClient(fetcher(body = apk)).download(candidate(size = apk.size - 1L), target) }
        expectFailure { UpdateClient(fetcher(body = apk, length = -1)).download(candidate(size = apk.size + 1L), target) }
        expectFailure { UpdateClient(fetcher(body = apk, length = -1)).download(candidate(size = apk.size - 1L), target) }
        expectFailure { UpdateClient(fetcher(status = 500, body = ByteArray(0))).download(candidate(), target) }
        assertFalse(target.exists())
        assertEquals(0, dir.listFiles()?.size)
    }

    @Test
    fun `ein gescheiterter Download lässt eine ältere Datei am Ziel nicht halb überschrieben`() {
        val dir = tempDir()
        val target = File(dir, "update.apk").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        expectFailure { UpdateClient(fetcher(body = apk)).download(candidate(sha256 = "0".repeat(64)), target) }
        assertTrue(target.readBytes().contentEquals(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun `ohne Digest reicht die Größe`() {
        val target = File(tempDir(), "update.apk")
        UpdateClient(fetcher(body = apk)).download(candidate(sha256 = null), target)
        assertEquals(apk.size.toLong(), target.length())
    }

    @Test
    fun `Größe und Prüfsumme sind dauerhafte Fehler, Netz und Abbruch nicht`() {
        val target = File(tempDir(), "update.apk")
        assertTrue(expectFailure { UpdateClient(fetcher(body = apk)).download(candidate(sha256 = "0".repeat(64)), target) }.permanent)
        assertTrue(expectFailure { UpdateClient(fetcher(body = apk)).download(candidate(size = apk.size - 1L), target) }.permanent)
        assertTrue(expectFailure { UpdateClient(fetcher(body = apk, length = -1)).download(candidate(size = apk.size - 1L), target) }.permanent)
        assertFalse(expectFailure { UpdateClient(fetcher(body = apk, length = -1)).download(candidate(size = apk.size + 1L), target) }.permanent)
        assertFalse(expectFailure { UpdateClient(fetcher(status = 500, body = ByteArray(0))).download(candidate(), target) }.permanent)
        assertFalse(expectFailure { UpdateClient { _, _ -> throw IOException("kein Netz") }.download(candidate(), target) }.permanent)
        assertFalse(expectFailure { UpdateClient { _, _ -> throw IOException("kein Netz") }.latestRelease() }.permanent)
    }

    @Test
    fun `eine vollständige Datei aus einem früheren Lauf wird erkannt`() {
        val dir = tempDir()
        val file = File(dir, "update.apk")
        val client = UpdateClient { _, _ -> error("kein Netz nötig") }
        assertFalse(client.isComplete(candidate(), file))
        file.writeBytes(apk)
        assertTrue(client.isComplete(candidate(), file))
        assertTrue(client.isComplete(candidate(sha256 = null), file))
        assertFalse(client.isComplete(candidate(sha256 = "0".repeat(64)), file))
        assertFalse(client.isComplete(candidate(size = apk.size + 1L), file))
        file.writeBytes(apk.copyOf(apk.size - 1))
        assertFalse(client.isComplete(candidate(), file))
        assertFalse(client.isComplete(candidate(), dir))
    }

    private fun expectFailure(block: () -> Unit): UpdateException {
        try {
            block()
        } catch (e: UpdateException) {
            return e
        }
        fail("UpdateException erwartet")
        throw AssertionError()
    }
}
