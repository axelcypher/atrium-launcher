package de.axelcypher.atrium.settings

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import de.axelcypher.atrium.core.BackupSection
import de.axelcypher.atrium.core.MenuLayout
import de.axelcypher.atrium.core.StoredValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Speichert das gewählte Layout des App-Menüs ([MenuLayout]) in den SharedPreferences `settings`, Schlüssel
 * `menu_layout`, als feste Kennung ([MenuLayout.id]) (docs/architecture.md, „App-Menü“).
 *
 * Gelesen wird im Hintergrund (`Dispatchers.IO`): Das erste Lesen lädt die Datei von der Platte. Geschrieben wird
 * auf dem Main-Thread mit `apply`: sofort im Speicher, in der Reihenfolge der Aufrufe, auf die Platte im Hintergrund
 * (das System schreibt ausstehende Änderungen spätestens beim Pausieren der Activity). Die Datei ist von der
 * System-Sicherung ausgenommen (`data_extraction_rules.xml`).
 */
class MenuLayoutStore(context: Context) {
    private val context: Context = context.applicationContext

    // Erst im Hintergrund anlegen: Das Laden der Datei beginnt mit dem ersten Zugriff.
    private val prefs: SharedPreferences by lazy { this.context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE) }

    /**
     * Gespeichertes Layout ([decode], wie der Abschnitt der Sicherung); ohne Wahl, bei unbekannter Kennung oder bei einem
     * Wert anderen Typs (z. B. aus einer anderen Version) [MenuLayout.DEFAULT], nie eine Ausnahme.
     */
    suspend fun read(): MenuLayout = withContext(Dispatchers.IO) {
        val values = prefs.all
        if (values[KEY_LAYOUT].let { it != null && it !is String }) {
            Log.w(TAG, "Layout des App-Menüs nicht lesbar, es gilt das Standard-Layout")
        }
        decode(values)
    }

    /**
     * Schreibt [layout] ([encode], wie der Abschnitt der Sicherung); nur auf dem Main-Thread, damit die Reihenfolge der
     * Aufrufe gilt. Wartet höchstens auf das erste Laden der Datei, das [read] beim Start schon angestoßen hat.
     */
    fun write(layout: MenuLayout) {
        prefs.edit {
            for ((key, value) in encode(layout)) putString(key, value)
        }
    }

    companion object {
        /**
         * Abschnitt „menu_layout“ der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“): der Wert dieses Stores
         * als JSON-Objekt (`{"menu_layout":"accordion"}`); eine unbekannte Kennung gilt wie beim Lesen als Standard.
         */
        val BACKUP: BackupSection<MenuLayout> = BackupSection(
            "menu_layout",
            { layout -> StoredValues.encode(encode(layout)) },
            { text -> StoredValues.decode(text)?.let(::decode) },
        )

        /**
         * Layout aus den gespeicherten Werten [values] (`SharedPreferences.getAll`, Speichern und Sicherung); fehlt die
         * Kennung, ist sie unbekannt oder kein Text, gilt [MenuLayout.DEFAULT]. Fremde Schlüssel zählen nicht.
         */
        internal fun decode(values: Map<String, *>): MenuLayout = MenuLayout.fromId(values[KEY_LAYOUT] as? String)

        /** Die gespeicherten Werte zu [layout] (Speichern und Sicherung): die feste Kennung unter `menu_layout`. */
        internal fun encode(layout: MenuLayout): Map<String, String> = mapOf(KEY_LAYOUT to layout.id)

        private const val TAG = "Atrium"
        private const val FILE_NAME = "settings"
        private const val KEY_LAYOUT = "menu_layout"
    }
}
