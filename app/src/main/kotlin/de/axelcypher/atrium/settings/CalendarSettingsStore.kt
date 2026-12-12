package de.axelcypher.atrium.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import de.axelcypher.atrium.core.AgendaOptions
import de.axelcypher.atrium.core.BackupSection
import de.axelcypher.atrium.core.StoredValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Einstellungen der Kalender-Listen (docs/architecture.md, „Einstellungen“): Zeitraum und Höchstzahlen ([options]) und die
 * Auswahl der Kalender ([calendars]: `null` heißt „Wie in der Kalender-App“, sonst genau diese IDs, leer: keine Termine).
 */
data class CalendarSettings(val options: AgendaOptions = AgendaOptions.DEFAULT, val calendars: Set<Long>? = null)

/**
 * Speichert die [CalendarSettings] in den SharedPreferences `settings` (wie [MenuLayoutStore]): nur Zahlen und IDs, nie
 * Namen oder Konten (Speicherform in [CalendarSettingsCodec]). Gelesen wird im Hintergrund (`Dispatchers.IO`),
 * geschrieben auf dem Main-Thread mit `apply`. Die Datei ist von der System-Sicherung ausgenommen
 * (`data_extraction_rules.xml`).
 */
class CalendarSettingsStore(context: Context) {
    private val context: Context = context.applicationContext

    // Erst im Hintergrund anlegen: Das Laden der Datei beginnt mit dem ersten Zugriff.
    private val prefs: SharedPreferences by lazy { this.context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE) }

    /** Gespeicherte Einstellungen; fehlende oder unlesbare Werte gelten als Standard, nie eine Ausnahme. */
    suspend fun read(): CalendarSettings = withContext(Dispatchers.IO) { CalendarSettingsCodec.decode(prefs.all) }

    /** Schreibt [settings]; nur auf dem Main-Thread, damit die Reihenfolge der Aufrufe gilt. */
    fun write(settings: CalendarSettings) {
        prefs.edit {
            for ((key, value) in CalendarSettingsCodec.encode(settings)) {
                when (value) {
                    is Int -> putInt(key, value)
                    is String -> putString(key, value)
                    null -> remove(key)
                }
            }
        }
    }

    companion object {
        /**
         * Abschnitt „calendar“ der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“): die Werte dieses Stores
         * ([CalendarSettingsCodec]) als JSON-Objekt, gelesen wie aus den SharedPreferences. Die Kalender-IDs gelten nur auf
         * dem Gerät, auf dem sie entstanden; beim Einspielen zieht der Aufrufer sie mit
         * [de.axelcypher.atrium.core.CalendarChoice.restore] auf die Kalender des Geräts.
         */
        val BACKUP: BackupSection<CalendarSettings> = BackupSection(
            "calendar",
            { settings -> StoredValues.encode(CalendarSettingsCodec.encode(settings)) },
            { text -> StoredValues.decode(text)?.let(CalendarSettingsCodec::decode) },
        )

        private const val FILE_NAME = "settings"
    }
}

/**
 * Speicherform der [CalendarSettings] in den SharedPreferences `settings`, ohne Android und deshalb ohne Gerät getestet:
 * `calendar_days`, `calendar_max_all_day` und `calendar_max_timed` als Zahl, `calendar_ids` als Text mit den IDs,
 * aufsteigend und durch Kommas getrennt (leer: keine Kalender). Fehlt `calendar_ids`, gilt „Wie in der Kalender-App“.
 */
internal object CalendarSettingsCodec {
    const val KEY_DAYS = "calendar_days"
    const val KEY_MAX_ALL_DAY = "calendar_max_all_day"
    const val KEY_MAX_TIMED = "calendar_max_timed"
    const val KEY_IDS = "calendar_ids"

    /**
     * Einstellungen aus den gespeicherten Werten [values] (`SharedPreferences.getAll`). Fehlt ein Wert oder ist er nicht
     * lesbar (anderer Typ, kaputter Text, z. B. aus einer anderen Version), gilt für ihn der Standard; Zahlen außerhalb der
     * Grenzen zieht [AgendaOptions] auf die Grenzen.
     */
    fun decode(values: Map<String, *>): CalendarSettings {
        val defaults = AgendaOptions.DEFAULT
        val options = AgendaOptions(
            days = values[KEY_DAYS] as? Int ?: defaults.days,
            maxAllDay = values[KEY_MAX_ALL_DAY] as? Int ?: defaults.maxAllDay,
            maxTimed = values[KEY_MAX_TIMED] as? Int ?: defaults.maxTimed,
        )
        return CalendarSettings(options, (values[KEY_IDS] as? String)?.let(::decodeIds))
    }

    /** Die zu schreibenden Werte: [Int] oder [String], `null` heißt Schlüssel entfernen. */
    fun encode(settings: CalendarSettings): Map<String, Any?> = mapOf(
        KEY_DAYS to settings.options.days,
        KEY_MAX_ALL_DAY to settings.options.maxAllDay,
        KEY_MAX_TIMED to settings.options.maxTimed,
        KEY_IDS to settings.calendars?.let(::encodeIds),
    )

    /** IDs als Text, aufsteigend und durch Kommas getrennt; die leere Menge als leerer Text. */
    fun encodeIds(ids: Set<Long>): String = ids.sorted().joinToString(",")

    /** IDs aus dem Text von [encodeIds]; `null`, wenn er nicht lesbar ist (dann gilt „Wie in der Kalender-App“). */
    fun decodeIds(text: String): Set<Long>? {
        if (text.isEmpty()) return emptySet()
        val ids = LinkedHashSet<Long>()
        for (part in text.split(',')) ids += part.toLongOrNull() ?: return null
        return ids
    }
}
