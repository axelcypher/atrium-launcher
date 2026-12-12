package de.axelcypher.atrium.settings

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import de.axelcypher.atrium.core.BackupSection
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.HomeSlots
import de.axelcypher.atrium.core.HomeSlotsJson
import de.axelcypher.atrium.core.StoredValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Speichert die Plätze der Startseite ([HomeSlots]) in den SharedPreferences `home`, seit Schritt 17 als JSON mit
 * Fassung unter `slots` ([HomeSlotsJson]; Apps und Verknüpfungen, docs/architecture.md, „Startseite“). Bis Schritt 16
 * lag je Platz die Textform eines `AppKey` unter `shortcut_0` … `shortcut_2` und `dock_0` … `dock_9`; ohne `slots`
 * liest [read] diese alte Form unverändert, das erste Schreiben ersetzt sie.
 *
 * Gelesen wird im Hintergrund (`Dispatchers.IO`), geschrieben auf dem Main-Thread mit `apply`, wie in
 * [MenuLayoutStore]. Die Datei ist von der System-Sicherung ausgenommen (`data_extraction_rules.xml`).
 */
class HomeStore(context: Context) {
    private val context: Context = context.applicationContext

    // Erst im Hintergrund anlegen: Das Laden der Datei beginnt mit dem ersten Zugriff.
    private val prefs: SharedPreferences by lazy { this.context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE) }

    /**
     * Gespeicherte Plätze, nie eine Ausnahme; gelesen mit [decode] wie der Abschnitt der Sicherung. Ein kaputter Platz
     * bleibt allein leer ([HomeSlotsJson.decode]). Ist `slots` als Ganzes unlesbar (anderer Typ, kein JSON, andere
     * Fassung), bleibt der Text unter `slots_unreadable` liegen, statt beim nächsten Schreiben verloren zu gehen, und alle
     * Plätze sind leer; geloggt wird nur das, nie ein Wert.
     */
    suspend fun read(): HomeSlots = withContext(Dispatchers.IO) {
        val values = prefs.all
        if (unreadable(values)) {
            Log.w(TAG, "Plätze der Startseite nicht lesbar, sie gelten als leer")
            (values[SLOTS] as? String)?.let { text -> prefs.edit { putString(UNREADABLE, text) } }
        }
        decode(values)
    }

    /**
     * Schreibt alle Plätze aus [slots] in einem Zug ([encode], wie der Abschnitt der Sicherung) und entfernt dabei die
     * Einträge der alten Form. Nur auf dem Main-Thread, damit die Reihenfolge der Aufrufe gilt; erst nach [read] aufrufen
     * (das ViewModel ändert vorher keinen Platz).
     */
    fun write(slots: HomeSlots) {
        prefs.edit {
            for ((key, value) in encode(slots)) putString(key, value)
            HomeSlot.ALL.forEach { remove(HomeSlotsJson.nameOf(it)) }
        }
    }

    /** Ersetzt alle Plätze durch [slots] (Wiederherstellen, Schritt 13). Nur auf dem Main-Thread und erst nach [read]. */
    fun replace(slots: HomeSlots) = write(slots)

    companion object {
        /**
         * Abschnitt „home“ der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“): die Werte dieses Stores
         * ([encode]) als JSON-Objekt, gelesen wie aus den SharedPreferences ([decode]), alte und neue Form.
         */
        val BACKUP: BackupSection<HomeSlots> = BackupSection(
            "home",
            { slots -> StoredValues.encode(encode(slots)) },
            { text -> StoredValues.decode(text)?.let(::decode) },
        )

        private const val TAG = "Atrium"
        private const val FILE_NAME = "home"
        private const val SLOTS = "slots"
        private const val UNREADABLE = "slots_unreadable"

        /**
         * Plätze aus den gespeicherten Werten [values] (`SharedPreferences.getAll`, Speichern und Sicherung): mit `slots`
         * die Form seit Schritt 17 (ganz unlesbar: alle leer, [unreadable]), sonst die alte Form je Platz. Ein unlesbarer
         * Wert gilt als leerer Platz, fremde Schlüssel zählen nicht.
         */
        internal fun decode(values: Map<String, *>): HomeSlots =
            if (values.containsKey(SLOTS)) {
                (values[SLOTS] as? String)?.let(HomeSlotsJson::decode) ?: HomeSlots.EMPTY
            } else {
                HomeSlotsJson.decodeLegacy(HomeSlot.ALL.associate { HomeSlotsJson.nameOf(it) to values[HomeSlotsJson.nameOf(it)] as? String })
            }

        /** `slots` steht in [values], lässt sich aber als Ganzes nicht lesen (anderer Typ, kein JSON, andere Fassung). */
        internal fun unreadable(values: Map<String, *>): Boolean =
            values.containsKey(SLOTS) && (values[SLOTS] as? String)?.let(HomeSlotsJson::decode) == null

        /** Die gespeicherten Werte zu [slots] (Speichern und Sicherung): die Form seit Schritt 17 unter `slots`. */
        internal fun encode(slots: HomeSlots): Map<String, String> = mapOf(SLOTS to HomeSlotsJson.encode(slots))
    }
}
