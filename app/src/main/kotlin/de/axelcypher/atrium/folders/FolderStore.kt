package de.axelcypher.atrium.folders

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import de.axelcypher.atrium.core.BackupSection
import de.axelcypher.atrium.core.Folders
import de.axelcypher.atrium.core.FoldersJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Speichert die Ordner ([Folders], Schritt 18) in den SharedPreferences `folders` unter `folders`, als JSON
 * ([FoldersJson]); ohne Ordner fehlt der Wert (docs/architecture.md, „Ordner“).
 *
 * Gelesen wird im Hintergrund (`Dispatchers.IO`), geschrieben auf dem Main-Thread mit `apply`, in der Reihenfolge der
 * Aufrufe (wie [de.axelcypher.atrium.apps.AppOverrideStore]). Ein Wert, der sich nicht lesen lässt (kaputt, andere
 * Fassung, z. B. nach dem Zurückgehen auf eine ältere Version), wird nie unbesehen überschrieben: [read] legt ihn vorher
 * unter `folders_unreadable` ab (nur der letzte) und geht leer weiter. Die Datei ist von der System-Sicherung
 * ausgenommen (`data_extraction_rules.xml`).
 */
class FolderStore(context: Context) {
    private val context: Context = context.applicationContext

    // Erst im Hintergrund anlegen: Das Laden der Datei beginnt mit dem ersten Zugriff.
    private val prefs: SharedPreferences by lazy { this.context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE) }

    /** Gespeicherte Ordner; ohne Wert oder bei unlesbarem Wert [Folders.EMPTY], nie eine Ausnahme. */
    suspend fun read(): Folders = withContext(Dispatchers.IO) {
        val text = try {
            prefs.getString(KEY, null)
        } catch (_: ClassCastException) {
            // Anderer Typ: nicht lesbar, aber auch nichts, was sich als Text aufheben ließe.
            Log.w(TAG, "Ordner nicht lesbar (anderer Typ), es geht leer weiter")
            null
        } ?: return@withContext Folders.EMPTY
        val folders = try {
            FoldersJson.decode(text)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Ordner nicht lesbar: ${e.javaClass.name}")
            null
        }
        if (folders == null) {
            // Nur die Art loggen, nie den Inhalt (Namen sind Daten des Nutzers).
            Log.w(TAG, "Ordner: Wert kaputt oder andere Fassung, aufgehoben unter $KEY_UNREADABLE")
            prefs.edit { putString(KEY_UNREADABLE, text) }
        }
        folders ?: Folders.EMPTY
    }

    /** Schreibt [folders]; nur auf dem Main-Thread, damit die Reihenfolge der Aufrufe gilt, und erst nach [read]. */
    fun write(folders: Folders) {
        prefs.edit {
            if (folders.list.isEmpty()) remove(KEY) else putString(KEY, FoldersJson.encode(folders))
        }
    }

    companion object {
        /**
         * Abschnitt „folders“ der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“): dieselbe Speicherform wie der
         * Wert `folders` ([FoldersJson]), auch ohne Ordner. Ordner im App-Menü und auf der Startseite in einem Abschnitt;
         * die Plätze verweisen aus dem Abschnitt „home“ auf ihre Ordner.
         */
        val BACKUP: BackupSection<Folders> = BackupSection("folders", FoldersJson::encode, FoldersJson::decode)

        private const val TAG = "Atrium"
        private const val FILE_NAME = "folders"
        private const val KEY = "folders"
        private const val KEY_UNREADABLE = "folders_unreadable"
    }
}
