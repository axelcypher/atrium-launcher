package de.axelcypher.atrium.apps

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import de.axelcypher.atrium.core.AppOverrides
import de.axelcypher.atrium.core.AppOverridesJson
import de.axelcypher.atrium.core.AppSearch
import de.axelcypher.atrium.icons.AreaIconTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Speichert eigene Namen und Symbole der Apps ([AppOverrides], Schritt 20) in den SharedPreferences `apps` unter
 * `overrides`, als JSON ([AppOverridesJson]); ohne Einträge fehlt der Wert (docs/architecture.md, „Apps“).
 *
 * Gelesen wird im Hintergrund (`Dispatchers.IO`), geschrieben auf dem Main-Thread mit `apply`, in der Reihenfolge der
 * Aufrufe (wie [de.axelcypher.atrium.settings.HomeStore]). Ein Wert, der sich nicht lesen lässt (kaputt, andere Fassung,
 * z. B. nach dem Zurückgehen auf eine ältere Version), wird nie unbesehen überschrieben: [read] legt ihn vorher unter
 * `overrides_unreadable` ab (nur der letzte) und geht leer weiter. Die Datei ist von der System-Sicherung ausgenommen
 * (`data_extraction_rules.xml`).
 */
class AppOverrideStore(context: Context) {
    private val context: Context = context.applicationContext

    // Erst im Hintergrund anlegen: Das Laden der Datei beginnt mit dem ersten Zugriff.
    private val prefs: SharedPreferences by lazy { this.context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE) }

    /** Gespeicherte Einträge; ohne Wert oder bei unlesbarem Wert [AppOverrides.EMPTY], nie eine Ausnahme. */
    suspend fun read(): AppOverrides = withContext(Dispatchers.IO) {
        val text = try {
            prefs.getString(KEY, null)
        } catch (_: ClassCastException) {
            // Anderer Typ: nicht lesbar, aber auch nichts, was sich als Text aufheben ließe.
            Log.w(TAG, "Eigene Namen und Symbole nicht lesbar (anderer Typ), es geht leer weiter")
            null
        } ?: return@withContext AppOverrides.EMPTY
        val overrides = try {
            AppOverridesJson.decode(text)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Eigene Namen und Symbole nicht lesbar: ${e.javaClass.name}")
            null
        }
        if (overrides == null) {
            // Nur die Art loggen, nie den Inhalt (Namen sind Daten des Nutzers).
            Log.w(TAG, "Eigene Namen und Symbole: Wert kaputt oder andere Fassung, aufgehoben unter $KEY_UNREADABLE")
            prefs.edit { putString(KEY_UNREADABLE, text) }
        }
        overrides ?: AppOverrides.EMPTY
    }

    /** Schreibt [overrides]; nur auf dem Main-Thread, damit die Reihenfolge der Aufrufe gilt, und erst nach [read]. */
    fun write(overrides: AppOverrides) {
        prefs.edit {
            if (overrides.isEmpty()) remove(KEY) else putString(KEY, AppOverridesJson.encode(overrides))
        }
    }

    private companion object {
        const val TAG = "Atrium"
        const val FILE_NAME = "apps"
        const val KEY = "overrides"
        const val KEY_UNREADABLE = "overrides_unreadable"
    }
}

/**
 * [apps] (alphabetisch nach dem Namen aus dem System) mit eigenen Namen und Symbolen aus [overrides], dann alphabetisch
 * nach dem angezeigten Namen ([AppSearch.sorted]). Ein App-Symbol zeigt auf die andere App mit ihrem normalen Symbol
 * ([AreaIconTarget.of]); fehlt sie, gilt das normale Symbol der App. Ohne Einträge [apps] selbst.
 */
fun applyOverrides(apps: List<InstalledApp>, overrides: AppOverrides, search: AppSearch): List<InstalledApp> {
    if (overrides.isEmpty()) return apps
    val byKey = apps.associateBy { it.entry.key }
    val shown = apps.map { app ->
        val override = overrides[app.entry.key] ?: return@map app
        app.copy(entry = overrides.apply(app.entry), customIcon = override.icon?.let { AreaIconTarget.of(it, byKey) })
    }
    val shownByKey = shown.associateBy { it.entry.key }
    return search.sorted(shown.map { it.entry }).mapNotNull { shownByKey[it.key] }
}
