package de.axelcypher.atrium.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import de.axelcypher.atrium.core.BackupSection
import de.axelcypher.atrium.core.MenuBackdrop
import de.axelcypher.atrium.core.StoredValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Speichert Unschärfe und Abdunklung der Ebenen über der Startseite ([MenuBackdrop]) in den SharedPreferences `settings`
 * (wie [CalendarSettingsStore]; Speicherform in [MenuBackdropCodec]). Gelesen wird im Hintergrund (`Dispatchers.IO`),
 * geschrieben auf dem Main-Thread mit `apply`. Die Datei ist von der System-Sicherung ausgenommen
 * (`data_extraction_rules.xml`).
 */
class MenuBackdropStore(context: Context) {
    private val context: Context = context.applicationContext

    // Erst im Hintergrund anlegen: Das Laden der Datei beginnt mit dem ersten Zugriff.
    private val prefs: SharedPreferences by lazy { this.context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE) }

    /** Gespeicherte Werte; fehlende oder unlesbare Werte gelten als Standard, nie eine Ausnahme. */
    suspend fun read(): MenuBackdrop = withContext(Dispatchers.IO) { MenuBackdropCodec.decode(prefs.all) }

    /** Schreibt [backdrop]; nur auf dem Main-Thread, damit die Reihenfolge der Aufrufe gilt. */
    fun write(backdrop: MenuBackdrop) {
        prefs.edit {
            for ((key, value) in MenuBackdropCodec.encode(backdrop)) putInt(key, value)
        }
    }

    companion object {
        /**
         * Abschnitt „menu_backdrop“ der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“): die Werte dieses
         * Stores ([MenuBackdropCodec]) als JSON-Objekt, gelesen wie aus den SharedPreferences.
         */
        val BACKUP: BackupSection<MenuBackdrop> = BackupSection(
            "menu_backdrop",
            { backdrop -> StoredValues.encode(MenuBackdropCodec.encode(backdrop)) },
            { text -> StoredValues.decode(text)?.let(MenuBackdropCodec::decode) },
        )

        private const val FILE_NAME = "settings"
    }
}

/**
 * Speicherform des [MenuBackdrop] in den SharedPreferences `settings`, ohne Android und deshalb ohne Gerät getestet:
 * `menu_blur_dp` und `menu_dim_percent` als Zahl.
 */
internal object MenuBackdropCodec {
    const val KEY_BLUR = "menu_blur_dp"
    const val KEY_DIM = "menu_dim_percent"

    /**
     * Werte aus den gespeicherten Werten [values] (`SharedPreferences.getAll`). Fehlt ein Wert oder ist er nicht lesbar
     * (anderer Typ, z. B. aus einer anderen Version), gilt für ihn der Standard; Zahlen außerhalb der Grenzen oder zwischen
     * zwei Schritten zieht [MenuBackdrop] auf die Grenzen bzw. den nächsten Schritt.
     */
    fun decode(values: Map<String, *>): MenuBackdrop = MenuBackdrop(
        blurDp = values[KEY_BLUR] as? Int ?: MenuBackdrop.DEFAULT_BLUR_DP,
        dimPercent = values[KEY_DIM] as? Int ?: MenuBackdrop.DEFAULT_DIM_PERCENT,
    )

    /** Die zu schreibenden Werte, beide als [Int]. */
    fun encode(backdrop: MenuBackdrop): Map<String, Int> = mapOf(
        KEY_BLUR to backdrop.blurDp,
        KEY_DIM to backdrop.dimPercent,
    )
}
