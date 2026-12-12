package de.axelcypher.atrium.settings

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.HomeSlots
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Speichert die Plätze der Startseite ([HomeSlots]) in den SharedPreferences `home`, je Platz die Textform des
 * [AppKey] unter `shortcut_0` … `shortcut_2` und `dock_0` … `dock_9`; ein leerer Platz hat keinen Eintrag
 * (docs/architecture.md, „Startseite“).
 *
 * Gelesen wird im Hintergrund (`Dispatchers.IO`), geschrieben auf dem Main-Thread mit `apply`, wie in
 * [MenuLayoutStore]. Die Datei ist von der System-Sicherung ausgenommen (`data_extraction_rules.xml`).
 */
class HomeStore(context: Context) {
    private val context: Context = context.applicationContext

    // Erst im Hintergrund anlegen: Das Laden der Datei beginnt mit dem ersten Zugriff.
    private val prefs: SharedPreferences by lazy { this.context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE) }

    /**
     * Gespeicherte Plätze. Ein unlesbarer Wert (anderer Typ, kein gültiger Schlüssel, z. B. aus einer anderen Version)
     * gilt als leerer Platz, nie als Ausnahme; geloggt wird nur der Name des Platzes, nie der Wert.
     */
    suspend fun read(): HomeSlots = withContext(Dispatchers.IO) {
        val keys = HomeSlot.ALL.mapNotNull { slot ->
            val name = keyOf(slot)
            val text = try {
                prefs.getString(name, null)
            } catch (_: ClassCastException) {
                null
            }
            val app = text?.let(AppKey::parse)
            if (app == null && prefs.contains(name)) Log.w(TAG, "Platz $name nicht lesbar, er gilt als leer")
            app?.let { slot to it }
        }
        HomeSlots.of(keys.toMap())
    }

    /**
     * Schreibt die Plätze aus [slots] in einem Zug (beim Verschieben beide geänderten): je Platz die App oder, bei
     * `null`, leer. Plätze, die es nicht gibt, fallen weg. Nur auf dem Main-Thread, damit die Reihenfolge der Aufrufe
     * gilt; erst nach [read] aufrufen (das ViewModel ändert vorher keinen Platz).
     */
    fun write(slots: Map<HomeSlot, AppKey?>) {
        val valid = slots.filterKeys { it.exists }
        if (valid.isEmpty()) return
        prefs.edit {
            valid.forEach { (slot, app) ->
                if (app == null) remove(keyOf(slot)) else putString(keyOf(slot), app.toString())
            }
        }
    }

    private companion object {
        const val TAG = "Atrium"
        const val FILE_NAME = "home"

        /** Name des Eintrags, z. B. `dock_3`. */
        fun keyOf(slot: HomeSlot): String = when (slot.group) {
            HomeSlot.Group.SHORTCUT -> "shortcut_${slot.index}"
            HomeSlot.Group.DOCK -> "dock_${slot.index}"
        }
    }
}
