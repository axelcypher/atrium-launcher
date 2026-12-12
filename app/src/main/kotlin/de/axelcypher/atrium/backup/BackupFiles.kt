package de.axelcypher.atrium.backup

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import de.axelcypher.atrium.core.Backup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * Liest und schreibt die Datei der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“) über den Speicherzugriff des
 * Systems: Den Ort wählt der Nutzer (`ACTION_CREATE_DOCUMENT`, `ACTION_OPEN_DOCUMENT`), Atrium bekommt nur diese eine
 * Datei, ohne Berechtigung. Alles blockierende läuft auf `Dispatchers.IO`; geloggt wird nur die Art eines Fehlers.
 */
internal object BackupFiles {
    /** Ergebnis von [read]. */
    sealed interface Read {
        /** Der Inhalt, höchstens [Backup.MAX_BYTES]. */
        class Bytes(val bytes: ByteArray) : Read

        /** Größer als [Backup.MAX_BYTES]; nicht weiter gelesen. */
        data object TooLarge : Read

        /** Nicht lesbar (entfernt, keine Rechte, Fehler des Anbieters). */
        data object Failed : Read
    }

    /**
     * Liest [uri], höchstens ein Byte mehr als [Backup.MAX_BYTES] ([readAtMost]): Eine größere Datei wird nicht ganz
     * geladen.
     */
    suspend fun read(resolver: ContentResolver, uri: Uri): Read = withContext(Dispatchers.IO) {
        try {
            val input = resolver.openInputStream(uri) ?: return@withContext Read.Failed
            val bytes = input.use { readAtMost(it, Backup.MAX_BYTES) }
            if (bytes == null) Read.TooLarge else Read.Bytes(bytes)
        } catch (e: IOException) {
            Read.Failed.also { log("gelesen", e) }
        } catch (e: SecurityException) {
            Read.Failed.also { log("gelesen", e) }
        } catch (e: IllegalArgumentException) {
            Read.Failed.also { log("gelesen", e) }
        } catch (e: IllegalStateException) {
            Read.Failed.also { log("gelesen", e) }
        }
    }

    /**
     * Liest [input] bis zum Ende, aber nie mehr als [max] und ein Byte: Jeder Lesevorgang ist auf den Rest bis dahin
     * begrenzt (Review 13 R5). `null`, wenn es mehr als [max] Bytes sind. Ohne Android, deshalb ohne Gerät getestet.
     */
    fun readAtMost(input: InputStream, max: Int): ByteArray? {
        val limit = max + 1
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(CHUNK)
        while (buffer.size() < limit) {
            val count = input.read(chunk, 0, minOf(CHUNK, limit - buffer.size()))
            if (count < 0) break
            buffer.write(chunk, 0, count)
        }
        return if (buffer.size() > max) null else buffer.toByteArray()
    }

    /** Schreibt [text] als UTF-8 nach [uri] und ersetzt, was dort steht; `false`, wenn es nicht ging. */
    suspend fun write(resolver: ContentResolver, uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val output = openForWrite(resolver, uri) ?: return@withContext false
            output.use { it.write(text.encodeToByteArray()) }
            true
        } catch (e: IOException) {
            false.also { log("geschrieben", e) }
        } catch (e: SecurityException) {
            false.also { log("geschrieben", e) }
        } catch (e: IllegalArgumentException) {
            false.also { log("geschrieben", e) }
        } catch (e: IllegalStateException) {
            false.also { log("geschrieben", e) }
        }
    }

    /**
     * Größe von [uri] in Bytes, vor dem Schreiben gelesen ([Backup.discardable]): aus `COLUMN_SIZE`, und nennt der Anbieter
     * keine, 0, wenn sich kein Byte lesen lässt. `null`, wenn sie sich nicht feststellen lässt.
     */
    suspend fun size(resolver: ContentResolver, uri: Uri): Long? = withContext(Dispatchers.IO) {
        try {
            val column = DocumentsContract.Document.COLUMN_SIZE
            val listed = resolver.query(uri, arrayOf(column), null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(column)
                if (index >= 0 && cursor.moveToFirst() && !cursor.isNull(index)) cursor.getLong(index) else null
            }
            listed ?: resolver.openInputStream(uri)?.use { if (it.read() < 0) 0L else null }
        } catch (e: IOException) {
            null.also { log("gemessen", e) }
        } catch (e: RuntimeException) {
            null.also { log("gemessen", e) }
        }
    }

    /**
     * Entfernt die Datei [uri] nach einem Fehler beim Sichern, damit keine leere oder halbe Sicherung liegen bleibt; nur
     * aufrufen, wenn sie vor dem Schreiben leer war ([Backup.discardable]). Geht das nicht (der Anbieter löscht nicht),
     * bleibt sie; das kostet nichts weiter.
     */
    suspend fun discard(resolver: ContentResolver, uri: Uri) {
        withContext(Dispatchers.IO) {
            try {
                DocumentsContract.deleteDocument(resolver, uri)
            } catch (e: IOException) {
                Log.w(TAG, "Halbe Sicherung nicht entfernt: ${e.javaClass.name}")
            } catch (e: RuntimeException) {
                Log.w(TAG, "Halbe Sicherung nicht entfernt: ${e.javaClass.name}")
            }
        }
    }

    // „wt“ kürzt eine vorhandene Datei; manche Anbieter kennen nur „w“ (die eben angelegte Datei ist ohnehin leer).
    private fun openForWrite(resolver: ContentResolver, uri: Uri): OutputStream? = try {
        resolver.openOutputStream(uri, "wt")
    } catch (_: FileNotFoundException) {
        resolver.openOutputStream(uri, "w")
    } catch (_: IllegalArgumentException) {
        resolver.openOutputStream(uri, "w")
    }

    private fun log(what: String, e: Exception) {
        Log.w(TAG, "Sicherung nicht $what: ${e.javaClass.name}")
    }

    private const val TAG = "Atrium"
    private const val CHUNK = 64 * 1024
}
