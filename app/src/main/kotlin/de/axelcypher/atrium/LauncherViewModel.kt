package de.axelcypher.atrium

import android.app.Application
import android.graphics.Rect
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.apps.InstalledApps
import de.axelcypher.atrium.core.AppSearch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Zustand des Startbildschirms: App-Liste, Suche, ob App-Menü oder Startmenü offen sind.
 *
 * Die App-Liste wird im Hintergrund geladen: beim Start, bei jeder Änderung an Apps oder Profilen und
 * wenn sich die Gerätesprache geändert hat (Namen und Sortierung hängen von ihr ab). Auch die Suche
 * läuft im Hintergrund, nie im Hauptthread.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val installed = InstalledApps(application)
    private val reloads = Channel<Unit>(Channel.CONFLATED)

    /** Mit diesen Apps und dieser Sprache wurde zuletzt erfolgreich geladen. */
    private data class Loaded(val apps: List<InstalledApp>, val locale: Locale?)

    private val loaded = MutableStateFlow(Loaded(emptyList(), null))

    private val _menuOpen = MutableStateFlow(false)
    /** App-Menü offen. */
    val menuOpen: StateFlow<Boolean> = _menuOpen.asStateFlow()

    private val _homeMenuOpen = MutableStateFlow(false)
    /** Startmenü (langes Drücken auf den Startbildschirm) offen. */
    val homeMenuOpen: StateFlow<Boolean> = _homeMenuOpen.asStateFlow()

    private val _query = MutableStateFlow("")
    /** Suchtext im App-Menü. */
    val query: StateFlow<String> = _query.asStateFlow()

    /** Apps zur aktuellen Suche, beste Treffer zuerst; ohne Suche alle alphabetisch. */
    val shown: StateFlow<List<InstalledApp>> = combine(loaded, _query) { state, query -> state to query }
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
            val sorted = withContext(Dispatchers.Default) {
                val apps = installed.load()
                val byKey = apps.associateBy { it.entry.key }
                AppSearch(locale).sorted(apps.map { it.entry }).mapNotNull { byKey[it.key] }
            }
            loaded.value = Loaded(sorted, locale)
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
        return AppSearch(state.locale ?: Locale.getDefault())
            .filter(state.apps.map { it.entry }, query)
            .mapNotNull { byKey[it.key] }
    }

    /** Lädt neu, falls die Gerätesprache nicht die der geladenen Liste ist. */
    fun refreshIfLocaleChanged() {
        val locale = loaded.value.locale
        if (locale != null && locale != Locale.getDefault()) reloads.trySend(Unit)
    }

    fun setQuery(value: String) {
        _query.value = value
    }

    fun openMenu() {
        _homeMenuOpen.value = false
        _menuOpen.value = true
    }

    fun openHomeMenu() {
        if (!_menuOpen.value) _homeMenuOpen.value = true
    }

    /** Zurück zum leeren Startbildschirm: Menüs zu, Suche leer (Home-Taste, nach dem Start einer App). */
    fun goHome() {
        _menuOpen.value = false
        _homeMenuOpen.value = false
        _query.value = ""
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
    }
}
