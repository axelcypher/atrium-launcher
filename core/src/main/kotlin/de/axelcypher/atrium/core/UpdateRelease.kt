package de.axelcypher.atrium.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Ausschnitt aus der GitHub-API `GET /repos/{owner}/{repo}/releases/latest` (Auto-Update, Schritt 11). */
@Serializable
public data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
public data class GitHubAsset(
    val name: String,
    @SerialName("browser_download_url") val downloadUrl: String,
    val size: Long = 0,
    /** `sha256:<hex>`, von GitHub für jedes hochgeladene Asset berechnet; kann bei alten Releases fehlen. */
    val digest: String? = null,
)

internal val releaseJson = Json { ignoreUnknownKeys = true }

/** Fehler beim Prüfen, Laden oder Installieren eines Updates; die Nachricht ist für die Anzeige. */
public class UpdateException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Name der APK im GitHub-Release: `atrium-<X.Y.Z>-<versionCode>-release.apk`. So benennt AGP die Ausgabe, weil
 * `app/build.gradle.kts` `base.archivesName` auf `atrium-<X.Y.Z>-<versionCode>` setzt (docs/releasing.md); der Updater
 * liest den Versionscode aus dem Namen. Unsignierte Builds (`-release-unsigned.apk`) passen nicht.
 */
public object UpdateAssetName {
    private val PATTERN = Regex("""^atrium-(\d+\.\d+\.\d+)-(\d{1,10})-release\.apk$""")

    public data class Parsed(val versionName: String, val versionCode: Long)

    public fun format(versionName: String, versionCode: Long): String = "atrium-$versionName-$versionCode-release.apk"

    public fun parse(name: String): Parsed? {
        val match = PATTERN.matchEntire(name) ?: return null
        val code = match.groupValues[2].toLongOrNull() ?: return null
        return Parsed(match.groupValues[1], code)
    }
}

/** Ein Update, das neuer ist als die installierte App. */
public data class UpdateCandidate(
    val tag: String,
    val versionName: String,
    val versionCode: Long,
    val url: String,
    val size: Long,
    /** SHA-256 in Kleinbuchstaben-Hex aus dem `digest` des Assets, sonst `null`. */
    val sha256: String?,
)

/** Wählt aus einem Release das passende Asset; reine Logik ohne Netz. */
public object UpdateSelector {
    /** Obergrenze für eine APK; schützt den Speicher vor einem kaputten oder fremden Asset. */
    public const val MAX_APK_BYTES: Long = 200L * 1024 * 1024

    private val SHA256 = Regex("^sha256:([0-9a-fA-F]{64})$")

    /**
     * Liefert das Update, wenn das Release fertig ist (kein Entwurf, keine Vorabversion) und eine APK mit höherem
     * Versionscode als [installedVersionCode] enthält. Von mehreren passenden gewinnt der höchste Versionscode.
     */
    public fun select(release: GitHubRelease, installedVersionCode: Long): UpdateCandidate? {
        if (release.draft || release.prerelease) return null
        return release.assets
            .mapNotNull { asset -> UpdateAssetName.parse(asset.name)?.let { asset to it } }
            .filter { (asset, parsed) ->
                parsed.versionCode > installedVersionCode &&
                    asset.size in 1..MAX_APK_BYTES &&
                    isGitHubDownload(asset.downloadUrl)
            }
            .maxByOrNull { (_, parsed) -> parsed.versionCode }
            ?.let { (asset, parsed) ->
                UpdateCandidate(
                    tag = release.tagName,
                    versionName = parsed.versionName,
                    versionCode = parsed.versionCode,
                    url = asset.downloadUrl,
                    size = asset.size,
                    sha256 = asset.digest?.let { SHA256.matchEntire(it)?.groupValues?.get(1)?.lowercase() },
                )
            }
    }

    /** Nur Downloads aus den Releases dieses Repos über HTTPS; GitHub leitet von dort auf seinen Speicher weiter. */
    internal fun isGitHubDownload(url: String): Boolean = url.startsWith("https://github.com/${UpdateSource.REPOSITORY}/releases/download/")
}
