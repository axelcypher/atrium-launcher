package de.axelcypher.atrium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateSelectorTest {
    private val base = "https://github.com/axelcypher/atrium-launcher/releases/download/v0.2.0/"
    private val sha = "a".repeat(64)

    private fun asset(name: String, size: Long = 1000, digest: String? = "sha256:$sha", url: String = base + name) =
        GitHubAsset(name = name, downloadUrl = url, size = size, digest = digest)

    private fun release(vararg assets: GitHubAsset, draft: Boolean = false, prerelease: Boolean = false) =
        GitHubRelease(tagName = "v0.2.0", draft = draft, prerelease = prerelease, assets = assets.toList())

    @Test
    fun `Dateiname hin und zurück`() {
        val name = UpdateAssetName.format("0.2.0", 57)
        assertEquals("atrium-0.2.0-57-release.apk", name)
        assertEquals(UpdateAssetName.Parsed("0.2.0", 57), UpdateAssetName.parse(name))
        assertNull(UpdateAssetName.parse("atrium-0.2.0-57-release.aab"))
        assertNull(UpdateAssetName.parse("atrium-0.2.0-57-release-unsigned.apk"))
        assertNull(UpdateAssetName.parse("atrium-0.2.0-57-debug.apk"))
        assertNull(UpdateAssetName.parse("app-release.apk"))
        assertNull(UpdateAssetName.parse("atrium-0.2-57-release.apk"))
        assertNull(UpdateAssetName.parse("atrium-0.2.0-12345678901-release.apk"))
    }

    @Test
    fun `wählt die neuere APK, nicht das AAB`() {
        val candidate = UpdateSelector.select(
            release(asset("atrium-0.2.0-57-release.aab"), asset("atrium-0.2.0-57-release.apk")),
            installedVersionCode = 40,
        )
        assertEquals(UpdateCandidate("v0.2.0", "0.2.0", 57, base + "atrium-0.2.0-57-release.apk", 1000, sha), candidate)
    }

    @Test
    fun `von mehreren passenden gewinnt der höchste Versionscode`() {
        val candidate = UpdateSelector.select(
            release(asset("atrium-0.2.0-57-release.apk"), asset("atrium-0.2.1-61-release.apk"), asset("atrium-0.2.0-59-release.apk")),
            installedVersionCode = 40,
        )
        assertEquals(61L, candidate?.versionCode)
        assertEquals("0.2.1", candidate?.versionName)
    }

    @Test
    fun `nichts bei gleicher oder älterer Version, Entwurf oder Vorabversion`() {
        val assets = arrayOf(asset("atrium-0.2.0-57-release.apk"))
        assertNull(UpdateSelector.select(release(*assets), 57))
        assertNull(UpdateSelector.select(release(*assets), 80))
        assertNull(UpdateSelector.select(release(*assets, draft = true), 1))
        assertNull(UpdateSelector.select(release(*assets, prerelease = true), 1))
        assertNull(UpdateSelector.select(release(), 1))
    }

    @Test
    fun `nur Downloads aus dem eigenen Repo über HTTPS und mit plausibler Größe`() {
        val name = "atrium-0.2.0-57-release.apk"
        assertNull(UpdateSelector.select(release(asset(name, url = "http://github.com/axelcypher/atrium-launcher/releases/download/v0.2.0/$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = "https://github.com/someone/else/releases/download/v0.2.0/$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = "https://github.com/axelcypher/atrium-launcher-fork/releases/download/v0.2.0/$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = "https://evil.example/$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = "https://github.com.example.org/axelcypher/atrium-launcher/releases/download/v0.2.0/$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = "https://github.com:8443/axelcypher/atrium-launcher/releases/download/v0.2.0/$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = "https://user@github.com/axelcypher/atrium-launcher/releases/download/v0.2.0/$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = base + "$name?x=1")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = base + "$name#x")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = base + "..%2F..%2F$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = "https://github.com/axelcypher/atrium-launcher/releases/download/$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = base + "sub/$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = base + "atrium-0.2.0-58-release.apk")), 1))
        assertNull(UpdateSelector.select(release(asset(name, url = "https://github.com/axelcypher/atrium-launcher/releases/download/../$name")), 1))
        assertNull(UpdateSelector.select(release(asset(name, size = 0)), 1))
        assertNull(UpdateSelector.select(release(asset(name, size = UpdateSelector.MAX_APK_BYTES + 1)), 1))
    }

    @Test
    fun `ohne gültigen Digest bleibt die Prüfsumme leer, Großbuchstaben werden klein`() {
        assertNull(UpdateSelector.select(release(asset("atrium-0.2.0-57-release.apk", digest = null)), 1)?.sha256)
        assertNull(UpdateSelector.select(release(asset("atrium-0.2.0-57-release.apk", digest = "md5:abc")), 1)?.sha256)
        val upper = "sha256:" + "AB".repeat(32)
        assertEquals("ab".repeat(32), UpdateSelector.select(release(asset("atrium-0.2.0-57-release.apk", digest = upper)), 1)?.sha256)
    }
}
