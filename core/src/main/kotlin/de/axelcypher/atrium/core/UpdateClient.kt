package de.axelcypher.atrium.core

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import kotlinx.serialization.SerializationException

/**
 * Woher die Updates kommen: Releases des öffentlichen Repos, ohne Token lesbar. Atrium fragt nur `api.github.com` und
 * `github.com`; Downloads leitet GitHub auf seinen eigenen Speicher weiter (HTTPS), andere Hosts fragt Atrium nie.
 */
public object UpdateSource {
    public const val REPOSITORY: String = "axelcypher/atrium-launcher"
    public const val LATEST_RELEASE_URL: String = "https://api.github.com/repos/$REPOSITORY/releases/latest"
    internal const val USER_AGENT = "atrium-updater"
}

/** Eine geöffnete HTTP-Antwort; [close] gibt die Verbindung frei. */
public class HttpStream(
    public val status: Int,
    public val contentLength: Long,
    public val body: InputStream,
    private val onClose: () -> Unit = {},
) : Closeable {
    override fun close() {
        try {
            body.close()
        } finally {
            onClose()
        }
    }
}

/** Öffnet HTTPS-Anfragen; in Tests ersetzt. */
public fun interface HttpFetcher {
    public fun open(url: String, headers: Map<String, String>): HttpStream
}

/** [HttpFetcher] mit HttpURLConnection; Weiterleitungen nur innerhalb von HTTPS (so verhält sich HttpURLConnection). */
public class UrlConnectionFetcher(private val timeoutMs: Int = 20_000) : HttpFetcher {
    override fun open(url: String, headers: Map<String, String>): HttpStream {
        if (!url.startsWith("https://")) throw UpdateException("Nur HTTPS erlaubt")
        val connection = try {
            URI(url).toURL().openConnection() as HttpURLConnection
        } catch (e: IllegalArgumentException) {
            throw UpdateException("Ungültige Adresse", e)
        } catch (e: java.net.URISyntaxException) {
            throw UpdateException("Ungültige Adresse", e)
        }
        connection.connectTimeout = timeoutMs
        connection.readTimeout = timeoutMs
        connection.instanceFollowRedirects = true
        headers.forEach(connection::setRequestProperty)
        try {
            val status = connection.responseCode
            val body = if (status in 200..299) connection.inputStream else connection.errorStream ?: ByteArrayInputStream(ByteArray(0))
            return HttpStream(status, connection.contentLengthLong, body) { connection.disconnect() }
        } catch (e: IOException) {
            connection.disconnect()
            throw UpdateException("Keine Verbindung zu GitHub", e)
        }
    }
}

/** Fragt das neueste Release ab und lädt APKs mit Größen- und Prüfsummenkontrolle. Blockiert, also nie im Main-Thread. */
public class UpdateClient(private val fetcher: HttpFetcher = UrlConnectionFetcher()) {
    /** Das neueste fertige Release, oder `null`, wenn es noch keins gibt. */
    public fun latestRelease(): GitHubRelease? =
        try {
            fetcher.open(UpdateSource.LATEST_RELEASE_URL, API_HEADERS).use { response ->
                when (response.status) {
                    404 -> null
                    200 -> releaseJson.decodeFromString(
                        GitHubRelease.serializer(),
                        response.body.readLimited(MAX_JSON_BYTES).toString(Charsets.UTF_8),
                    )
                    else -> throw UpdateException("GitHub antwortet mit HTTP ${response.status}")
                }
            }
        } catch (e: SerializationException) {
            throw UpdateException("Unerwartete Antwort von GitHub", e)
        } catch (e: IllegalArgumentException) {
            throw UpdateException("Unerwartete Antwort von GitHub", e)
        } catch (e: IOException) {
            throw UpdateException("Keine Verbindung zu GitHub", e)
        }

    /**
     * Lädt [candidate] nach [target]. Bricht ab, wenn Größe oder SHA-256 nicht passen (dauerhafter Fehler,
     * [UpdateException.permanent]); dann bleibt keine Datei liegen (geschrieben wird erst `<target>.part`). Netzfehler
     * und abgerissene Downloads sind nicht dauerhaft. Die Signatur prüft danach die App (`update.ApkVerifier`).
     */
    public fun download(candidate: UpdateCandidate, target: File, onProgress: (Long) -> Unit = {}) {
        val part = File(target.parentFile, target.name + ".part")
        part.delete()
        try {
            fetcher.open(candidate.url, DOWNLOAD_HEADERS).use { response ->
                if (response.status != 200) throw UpdateException("Download fehlgeschlagen (HTTP ${response.status})")
                if (response.contentLength >= 0 && response.contentLength != candidate.size) {
                    throw UpdateException("Größe des Downloads passt nicht zum Release", permanent = true)
                }
                val digest = MessageDigest.getInstance("SHA-256")
                var total = 0L
                part.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = response.body.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > candidate.size) throw UpdateException("Download größer als angekündigt", permanent = true)
                        digest.update(buffer, 0, read)
                        out.write(buffer, 0, read)
                        onProgress(total)
                    }
                }
                if (total != candidate.size) throw UpdateException("Download unvollständig")
                candidate.sha256?.let { expected ->
                    if (digest.digest().toHex() != expected) throw UpdateException("Prüfsumme des Downloads passt nicht", permanent = true)
                }
            }
            target.delete()
            if (!part.renameTo(target)) throw UpdateException("Update konnte nicht gespeichert werden")
        } catch (e: IOException) {
            throw UpdateException("Download abgebrochen", e)
        } finally {
            part.delete()
        }
    }

    /**
     * Ob [file] schon vollständig zu [candidate] passt (Größe und, falls bekannt, SHA-256), etwa aus einem früheren
     * Prozess; dann muss sie nicht neu geladen werden. Lesefehler zählen als „passt nicht“.
     */
    public fun isComplete(candidate: UpdateCandidate, file: File): Boolean {
        if (!file.isFile || file.length() != candidate.size) return false
        val expected = candidate.sha256 ?: return true
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().toHex() == expected
        } catch (_: IOException) {
            false
        }
    }

    private companion object {
        const val MAX_JSON_BYTES = 1024 * 1024
        val API_HEADERS = mapOf(
            "Accept" to "application/vnd.github+json",
            "X-GitHub-Api-Version" to "2022-11-28",
            "User-Agent" to UpdateSource.USER_AGENT,
        )
        val DOWNLOAD_HEADERS = mapOf(
            "Accept" to "application/octet-stream",
            "User-Agent" to UpdateSource.USER_AGENT,
        )
    }
}

private fun InputStream.readLimited(limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        if (out.size() + read > limit) throw UpdateException("Antwort von GitHub zu groß")
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
