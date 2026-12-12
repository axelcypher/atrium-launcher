package de.axelcypher.atrium.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import de.axelcypher.atrium.core.BackupSection
import de.axelcypher.atrium.core.GestureSettings
import de.axelcypher.atrium.core.StoredValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Speichert die Schalter der Gesten ([GestureSettings], Schritt 19) in den SharedPreferences `settings` (wie
 * [MenuBackdropStore]); Schlüssel, Standard und das Lesen kaputter Werte stehen in [GestureSettings] (`core`, dort
 * getestet). Gelesen wird im Hintergrund (`Dispatchers.IO`), geschrieben auf dem Main-Thread mit `apply`. Die Datei ist
 * von der System-Sicherung ausgenommen (`data_extraction_rules.xml`).
 */
class GestureStore(context: Context) {
    private val context: Context = context.applicationContext

    // Erst im Hintergrund anlegen: Das Laden der Datei beginnt mit dem ersten Zugriff.
    private val prefs: SharedPreferences by lazy { this.context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE) }

    /** Gespeicherte Werte; fehlende oder unlesbare Werte gelten als an, nie eine Ausnahme. */
    suspend fun read(): GestureSettings = withContext(Dispatchers.IO) { GestureSettings.decode(prefs.all) }

    /** Schreibt [settings]; nur auf dem Main-Thread, damit die Reihenfolge der Aufrufe gilt. */
    fun write(settings: GestureSettings) {
        prefs.edit {
            for ((key, value) in settings.encode()) putBoolean(key, value)
        }
    }

    companion object {
        /**
         * Abschnitt „gestures“ der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“): die Werte dieses Stores
         * ([GestureSettings.encode]) als JSON-Objekt, gelesen wie aus den SharedPreferences.
         */
        val BACKUP: BackupSection<GestureSettings> = BackupSection(
            "gestures",
            { settings -> StoredValues.encode(settings.encode()) },
            { text -> StoredValues.decode(text)?.let(GestureSettings::decode) },
        )

        private const val FILE_NAME = "settings"
    }
}
