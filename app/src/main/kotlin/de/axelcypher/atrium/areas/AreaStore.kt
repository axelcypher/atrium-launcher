package de.axelcypher.atrium.areas

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.AreasJson
import de.axelcypher.atrium.core.BackupSection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException

/**
 * Speichert Bereiche, Zuordnungen und versteckte Apps ([Areas]) in `areas.json` in `filesDir`
 * (docs/architecture.md, „Bereiche“).
 *
 * Geschrieben wird atomar über [AtomicFile]: erst in die Nachbardatei `areas.json.new`, dann umbenennen; bricht das
 * Schreiben ab, bleibt die vorige Fassung stehen. Lesen und Schreiben laufen im Hintergrund (`Dispatchers.IO`) und nie
 * gleichzeitig (Mutex). Dass keine ältere Fassung eine neuere überschreibt, sichert der Aufrufer: Es gibt genau einen
 * Schreiber ([de.axelcypher.atrium.LauncherViewModel]), der die Fassungen der Reihe nach abgibt.
 *
 * Eine Datei, die sich nicht lesen lässt (Lesefehler, kaputt, andere Fassung, z. B. nach dem Zurückgehen auf eine
 * ältere Version), wird nie unbesehen überschrieben: [read] legt erst eine Kopie `areas.json.broken-<Zeit>` daneben.
 * Gleiche Kopien entstehen nicht doppelt, es bleiben höchstens [MAX_COPIES]. Gelingt die Kopie nicht, wird in diesem
 * Prozess nichts mehr gespeichert, damit der nächste Start es erneut versuchen kann.
 *
 * Sperre und dieser Schalter gelten für den ganzen Prozess, nicht je Instanz: Ein neues ViewModel (Activity neu
 * erzeugt) liest so nie, während das alte noch schreibt.
 */
class AreaStore(context: Context) {
    private val context: Context = context.applicationContext

    // Erst im Hintergrund anlegen: filesDir kann beim ersten Aufruf den Ordner anlegen (Plattenzugriff).
    private val file: AtomicFile by lazy { AtomicFile(File(this.context.filesDir, FILE_NAME)) }

    /** Gespeicherter Zustand; ohne Datei oder bei unlesbarer Datei [Areas.EMPTY], nie eine Ausnahme. */
    suspend fun read(): Areas = lock.withLock {
        withContext(Dispatchers.IO) {
            val text = try {
                file.readFully().decodeToString()
            } catch (_: FileNotFoundException) {
                return@withContext Areas.EMPTY
            } catch (e: IOException) {
                Log.w(TAG, "Bereiche nicht lesbar", e)
                null
            }
            val areas = text?.let(::decode)
            if (areas == null) keepUnreadable()
            areas ?: Areas.EMPTY
        }
    }

    /** Schreibt [areas]. Ein Fehler (z. B. Speicher voll) kostet nur diese Fassung; die vorige bleibt stehen. */
    suspend fun write(areas: Areas) {
        lock.withLock {
            if (!writable) {
                Log.w(TAG, "Bereiche nicht gespeichert: unlesbare Datei ohne Sicherung")
                return
            }
            withContext(Dispatchers.IO) {
                val bytes = AreasJson.encode(areas).encodeToByteArray()
                var out: FileOutputStream? = null
                try {
                    out = file.startWrite()
                    out.write(bytes)
                    file.finishWrite(out)
                } catch (e: IOException) {
                    if (out != null) file.failWrite(out)
                    Log.w(TAG, "Bereiche nicht gespeichert", e)
                }
            }
        }
    }

    private fun decode(text: String): Areas? = try {
        AreasJson.decode(text).also { if (it == null) Log.w(TAG, "Bereiche: Datei kaputt oder andere Fassung") }
    } catch (e: RuntimeException) {
        Log.w(TAG, "Bereiche nicht lesbar", e)
        null
    }

    /** Wie [write], aber unabhängig vom Aufrufer: läuft auch weiter, wenn dessen Bereich endet (beim Schließen). */
    fun writeDetached(areas: Areas) {
        detached.launch { write(areas) }
    }

    // Kopie der unlesbaren Datei neben das Original, bevor eine spätere Änderung sie ersetzt. Nur unter lock.
    private fun keepUnreadable() {
        val source = file.baseFile
        val dir = source.parentFile ?: run {
            writable = false
            return
        }
        writable = try {
            val bytes = source.readBytes()
            val copies = dir.listFiles { f -> f.name.startsWith(COPY_PREFIX) }.orEmpty().sortedBy { it.name }
            if (copies.none { it.readBytes().contentEquals(bytes) }) {
                copies.dropLast(MAX_COPIES - 1).forEach { it.delete() }
                val copy = File(dir, COPY_PREFIX + System.currentTimeMillis())
                copy.writeBytes(bytes)
                Log.w(TAG, "Unlesbare Bereiche gesichert als ${copy.name}, es geht leer weiter")
            }
            true
        } catch (e: IOException) {
            Log.w(TAG, "Unlesbare Bereiche nicht gesichert, es wird nicht gespeichert", e)
            false
        }
    }

    companion object {
        /**
         * Abschnitt „areas“ der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“): dieselbe Speicherform wie
         * `areas.json` ([AreasJson]), gelesen ebenso nachsichtig.
         */
        val BACKUP: BackupSection<Areas> = BackupSection("areas", AreasJson::encode, AreasJson::decode)

        private const val TAG = "Atrium"
        private const val FILE_NAME = "areas.json"
        private const val COPY_PREFIX = "$FILE_NAME.broken-"
        private const val MAX_COPIES = 3

        // Für den ganzen Prozess (siehe Klassenbeschreibung).
        private val lock = Mutex()
        private val detached = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        // Nur unter lock: false, wenn eine unlesbare Datei nicht gesichert werden konnte.
        private var writable = true
    }
}
