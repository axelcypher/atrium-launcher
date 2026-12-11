package de.axelcypher.atrium

import android.app.Application
import android.graphics.Rect
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.apps.InstalledApps
import de.axelcypher.atrium.core.AppSearch
import de.axelcypher.atrium.icons.AppIcons
import de.axelcypher.atrium.icons.IconPacks
import de.axelcypher.atrium.icons.IconSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

/**
 * Zustand des Startbildschirms: App-Liste, Symbole, Suche, ob App-Menü oder Startmenü offen sind.
 *
 * Die App-Liste wird im Hintergrund geladen: beim Start, bei jeder Änderung an Apps oder Profilen und
 * wenn sich die Gerätesprache geändert hat (Namen und Sortierung hängen von ihr ab). Mit jedem Laden wird
 * auch das Icon-Pack neu gelesen und der Zwischenspeicher der Symbole geleert. Auch die Suche
 * läuft im Hintergrund, nie im Hauptthread. Der Suchtext ist Compose-Zustand statt Flow, damit das
 * Textfeld beim Tippen synchron bleibt (keine verlorenen Zeichen, kein springender Cursor).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val installed = InstalledApps(application)
    private val icons = AppIcons(application, viewModelScope)
    private val reloads = Channel<Unit>(Channel.CONFLATED)

    /** Mit diesen Apps und dieser Sprache wurde zuletzt erfolgreich geladen; [search] passt zur Sprache. */
    private class Loaded(val apps: List<InstalledApp>, val locale: Locale?, val search: AppSearch)

    private val loaded = MutableStateFlow(Loaded(emptyList(), null, AppSearch(Locale.getDefault())))

    private val _menuOpen = MutableStateFlow(false)
    /** App-Menü offen. */
    val menuOpen: StateFlow<Boolean> = _menuOpen.asStateFlow()

    private val _homeMenuOpen = MutableStateFlow(false)
    /** Startmenü (langes Drücken auf den Startbildschirm) offen. */
    val homeMenuOpen: StateFlow<Boolean> = _homeMenuOpen.asStateFlow()

    private val _iconSource = MutableStateFlow(IconSource(icons, today(), generation = 0))
    /** Symbole für die Oberfläche; neu nach jedem Laden der App-Liste und an einem neuen Tag (Kalendersymbole). */
    val iconSource: StateFlow<IconSource> = _iconSource.asStateFlow()

    /** Suchtext im App-Menü; die Oberfläche setzt ihn direkt. */
    var query: String by mutableStateOf("")

    /** Apps zur aktuellen Suche, beste Treffer zuerst; ohne Suche alle alphabetisch. */
    val shown: StateFlow<List<InstalledApp>> = combine(loaded, snapshotFlow { query }) { state, query -> state to query }
        .mapLatest { (state, query) -> filter(state, query) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val stopWatching = installed.watch { reloads.trySend(Unit) }

    init {
        // CONFLATED: Viele Änderungen kurz hintereinander (z. B. App-Update) ergeben höchstens einen weiteren Ladevorgang.
        viewModelScope.launch { reloads.receiveAsFlow().collect { reload() } }
        reloads.trySend(Unit)
    }

    private suspend fun reload() {
        val locale = Locale.getDefault()
        try {
            val search = AppSearch(locale)
            val (sorted, iconGeneration) = withContext(Dispatchers.Default) {
                // Icon-Pack neu lesen (auch ein Update des Packs kommt als App-Änderung an), parallel zur Liste.
                val iconReload = async { icons.reload(IconPacks.WHICONS) }
                val apps = installed.load()
                val byKey = apps.associateBy { it.entry.key }
                search.sorted(apps.map { it.entry }).mapNotNull { byKey[it.key] } to iconReload.await()
            }
            _iconSource.update { it.copy(generation = iconGeneration) }
            loaded.value = Loaded(sorted, locale, search)
        } catch (e: CancellationException) {
            throw e
        } catch (e: RuntimeException) {
            // Vorherige Liste behalten; die nächste Meldung lädt erneut.
            Log.w(TAG, "App-Liste konnte nicht geladen werden", e)
        }
        // Sprache während des Ladens gewechselt: gleich noch einmal, sonst blieben alte Namen stehen.
        if (Locale.getDefault() != locale) reloads.trySend(Unit)
    }

    private fun filter(state: Loaded, query: String): List<InstalledApp> {
        if (query.isBlank()) return state.apps
        val byKey = state.apps.associateBy { it.entry.key }
        // Die Liste ist schon sortiert; das Sortieren in filter kostet dann nur einen Durchlauf.
        return state.search.filter(state.apps.map { it.entry }, query).mapNotNull { byKey[it.key] }
    }

    /**
     * Bester Treffer zum aktuellen Suchtext, frisch berechnet (Enter im Suchfeld); `null` ohne Suche oder
     * Treffer. Nicht aus [shown], das dem letzten Tastendruck kurz nachlaufen kann.
     */
    fun bestMatch(): InstalledApp? = if (query.isBlank()) null else filter(loaded.value, query).firstOrNull()

    /** Lädt neu, falls die Gerätesprache nicht die der geladenen Liste ist. */
    fun refreshIfLocaleChanged() {
        val locale = loaded.value.locale
        if (locale != null && locale != Locale.getDefault()) reloads.trySend(Unit)
    }

    /** Bestimmt den Tag für Kalendersymbole neu; die Oberfläche lädt nur, wenn er sich geändert hat. */
    fun refreshCalendarDay() {
        _iconSource.update { it.copy(day = today()) }
    }

    fun openMenu() {
        _homeMenuOpen.value = false
        _menuOpen.value = true
    }

    fun openHomeMenu() {
        if (!_menuOpen.value) _homeMenuOpen.value = true
    }

    /**
     * Zurück zum leeren Startbildschirm: Menüs zu (Home-Taste, nach dem Start einer App). Die Suche leert
     * das App-Menü selbst, sobald es ganz ausgeblendet ist, damit die Liste beim Ausblenden nicht springt.
     */
    fun goHome() {
        _menuOpen.value = false
        _homeMenuOpen.value = false
    }

    fun closeHomeMenu() {
        _homeMenuOpen.value = false
    }

    /** Startet [app] und schließt das Menü; `false`, wenn das System ablehnt. */
    fun launch(app: InstalledApp, bounds: Rect?): Boolean {
        val ok = installed.launch(app, bounds)
        if (ok) goHome()
        return ok
    }

    fun showDetails(app: InstalledApp): Boolean = installed.showDetails(app)

    override fun onCleared() {
        stopWatching()
        reloads.close()
    }

    private companion object {
        const val TAG = "Atrium"

        fun today(): Int = LocalDate.now().dayOfMonth
    }
}
