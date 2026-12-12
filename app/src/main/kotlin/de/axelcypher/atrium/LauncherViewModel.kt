package de.axelcypher.atrium

import android.app.Application
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.SystemClock
import android.text.format.DateFormat
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Rect as RootRect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.axelcypher.atrium.apps.AppOverrideStore
import de.axelcypher.atrium.apps.AppPopup
import de.axelcypher.atrium.apps.AppShortcut
import de.axelcypher.atrium.apps.AppShortcuts
import de.axelcypher.atrium.apps.HomeTile
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.apps.InstalledApps
import de.axelcypher.atrium.apps.PinOffer
import de.axelcypher.atrium.apps.PopupShortcuts
import de.axelcypher.atrium.apps.applyOverrides
import de.axelcypher.atrium.areas.AreaStore
import de.axelcypher.atrium.backup.BackupEntry
import de.axelcypher.atrium.backup.BackupText
import de.axelcypher.atrium.backup.Backups
import de.axelcypher.atrium.calendar.CalendarEvent
import de.axelcypher.atrium.calendar.CalendarReader
import de.axelcypher.atrium.core.Agenda
import de.axelcypher.atrium.core.AgendaLists
import de.axelcypher.atrium.core.AgendaOptions
import de.axelcypher.atrium.core.AppFolder
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.AppOverrideEdit
import de.axelcypher.atrium.core.AppOverrideError
import de.axelcypher.atrium.core.AppOverrides
import de.axelcypher.atrium.core.AppSearch
import de.axelcypher.atrium.core.AreaEdit
import de.axelcypher.atrium.core.AreaError
import de.axelcypher.atrium.core.AreaIcon
import de.axelcypher.atrium.core.AreaSection
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.CalendarChoice
import de.axelcypher.atrium.core.DeviceCalendar
import de.axelcypher.atrium.core.FolderEdit
import de.axelcypher.atrium.core.FolderError
import de.axelcypher.atrium.core.Folders
import de.axelcypher.atrium.core.GestureSettings
import de.axelcypher.atrium.core.HomeApps
import de.axelcypher.atrium.core.HomeDrag
import de.axelcypher.atrium.core.HomeGesture
import de.axelcypher.atrium.core.HomeItem
import de.axelcypher.atrium.core.HomeLayout
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.HomeSlots
import de.axelcypher.atrium.core.IconChoice
import de.axelcypher.atrium.core.LucideCatalog
import de.axelcypher.atrium.core.LucideSymbol
import de.axelcypher.atrium.core.MenuBackdrop
import de.axelcypher.atrium.core.MenuContent
import de.axelcypher.atrium.core.MenuLayout
import de.axelcypher.atrium.core.NotificationDots
import de.axelcypher.atrium.core.OpenAreas
import de.axelcypher.atrium.core.ProfileKind
import de.axelcypher.atrium.core.RailSelection
import de.axelcypher.atrium.core.ShortcutPins
import de.axelcypher.atrium.folders.FolderDialog
import de.axelcypher.atrium.folders.FolderStore
import de.axelcypher.atrium.folders.FolderView
import de.axelcypher.atrium.icons.AppIcons
import de.axelcypher.atrium.icons.AreaIconTarget
import de.axelcypher.atrium.icons.IconPacks
import de.axelcypher.atrium.icons.IconSource
import de.axelcypher.atrium.icons.LucideIcons
import de.axelcypher.atrium.icons.PackDrawables
import de.axelcypher.atrium.media.CoverCache
import de.axelcypher.atrium.media.NowPlaying
import de.axelcypher.atrium.notifications.NotificationAccess
import de.axelcypher.atrium.notifications.NotificationHub
import de.axelcypher.atrium.settings.CalendarSettings
import de.axelcypher.atrium.settings.CalendarSettingsStore
import de.axelcypher.atrium.settings.GestureStore
import de.axelcypher.atrium.settings.HomeStore
import de.axelcypher.atrium.settings.MenuBackdropStore
import de.axelcypher.atrium.settings.MenuLayoutStore
import de.axelcypher.atrium.wallpaper.OwnWallpaper
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Zustand des Startbildschirms: App-Liste, Bereiche, Symbole, Suche, welche Menüs offen sind.
 *
 * Die App-Liste wird im Hintergrund geladen: beim Start, bei jeder Änderung an Apps oder Profilen und
 * wenn sich die Gerätesprache geändert hat (Namen und Sortierung hängen von ihr ab). Mit jedem Laden wird
 * auch das Icon-Pack neu gelesen und der Zwischenspeicher der Symbole geleert. Auch die Suche und das
 * Einteilen in Bereiche laufen im Hintergrund, nie im Hauptthread. Der Suchtext ist Compose-Zustand statt
 * Flow, damit das Textfeld beim Tippen synchron bleibt (keine verlorenen Zeichen, kein springender Cursor).
 *
 * Bereiche, Zuordnungen und versteckte Apps ([areas]) kommen beim Start aus dem [AreaStore] und werden nach
 * jeder Änderung dort gespeichert (docs/architecture.md, „Bereiche“). Ebenso eigene Namen und Symbole der Apps
 * ([AppOverrideStore], Schritt 20); sie gelten in der App-Liste selbst, also überall (docs/architecture.md, „Apps“).
 * Ebenso das Layout des App-Menüs ([layout], [MenuLayoutStore]); welche Bereiche im Akkordeon offen sind und welcher in der Leiste gewählt ist, gilt nur, solange
 * das ViewModel lebt (docs/architecture.md, „App-Menü“). Unschärfe und Abdunklung der Ebenen über der Startseite
 * ([menuBackdrop], [MenuBackdropStore]) kommen ebenso beim Start aus dem Speicher (docs/architecture.md, „Hintergrund des
 * App-Menüs“), ebenso die Schalter der Gesten ([gestureSettings], [GestureStore], docs/architecture.md, „Gesten“).
 *
 * Die Plätze der Startseite ([home], [HomeStore]) kommen beim Start aus dem Speicher; jede Änderung wird sofort
 * geschrieben. Verknüpfungen auf Plätzen (Schritt 17) heftet das ViewModel an und ab; Name und Symbol liest es nur in
 * den Speicher ([refreshShortcuts]). Die Uhr ([now]) liest [refreshClock] frisch vom System (docs/architecture.md,
 * „Startseite“).
 *
 * Die Termine der Kalender-Listen ([agenda]) liest [refreshCalendar] im Hintergrund; sie liegen nur hier im Speicher,
 * nie in Dateien oder Logs (docs/architecture.md, „Kalender“). Zeitraum, Höchstzahlen und Auswahl der Kalender
 * ([calendarSettings], [CalendarSettingsStore]) kommen beim Start aus dem Speicher; die Kalender des Geräts für die
 * Auswahl ([calendars]) liest das ViewModel nur, solange die Einstellungsseite offen ist (docs/architecture.md,
 * „Einstellungen“).
 *
 * Punkte ([dots]) und Musik-Karte ([nowPlaying]) gibt es nur mit Benachrichtigungs-Zugriff ([notificationAccess], in
 * jedem `onStart` neu über [refreshNotificationAccess]); auch sie liegen nur im Speicher (docs/architecture.md,
 * „Benachrichtigungen und Musik“).
 *
 * Sichern und Wiederherstellen als Datei ([backups], Schritt 13) gehen über die Abschnitte der Stores, angemeldet in
 * [backupEntries] (docs/architecture.md, „Sicherung“).
 *
 * Ordner im App-Menü und auf der Startseite ([folders], [FolderStore], Schritt 18) kommen beim Start aus dem Speicher;
 * jede Änderung wird sofort geschrieben (docs/architecture.md, „Ordner“).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val installed = InstalledApps(application)
    private val areaStore = AreaStore(application)
    private val layoutStore = MenuLayoutStore(application)
    private val homeStore = HomeStore(application)
    private val calendarStore = CalendarSettingsStore(application)
    private val backdropStore = MenuBackdropStore(application)
    private val gestureStore = GestureStore(application)
    private val overrideStore = AppOverrideStore(application)
    private val folderStore = FolderStore(application)
    private val icons = AppIcons(application, viewModelScope)
    private val calendar = CalendarReader(application)
    private val appShortcuts = AppShortcuts(application)
    private val reloads = Channel<Unit>(Channel.CONFLATED)
    private val calendarReads = Channel<Unit>(Channel.CONFLATED)
    private val calendarListReads = Channel<Unit>(Channel.CONFLATED)

    /** Mit diesen Apps und dieser Sprache wurde zuletzt erfolgreich geladen; [search] passt zur Sprache. */
    private class Loaded(val apps: List<InstalledApp>, val locale: Locale?, val search: AppSearch)

    // Zuletzt geladene Apps mit den Namen aus dem System; gezeigt wird [loaded].
    private val installedApps = MutableStateFlow(Loaded(emptyList(), null, AppSearch(Locale.getDefault())))

    // null, bis die eigenen Namen und Symbole gelesen sind (Schritt 20); ändern nur über editOverrides und sweepMissing.
    private val overrides = MutableStateFlow<AppOverrides?>(null)

    /**
     * Apps wie gezeigt: mit eigenen Namen und Symbolen, nach dem angezeigten Namen sortiert (Schritt 20). Erst wenn auch die
     * eigenen Namen gelesen sind; vorher keine App, damit nach einem Kaltstart nicht kurz die Namen aus dem System stehen.
     */
    private val loaded: StateFlow<Loaded> =
        combine(installedApps, overrides.filterNotNull()) { state, overrides ->
            Loaded(applyOverrides(state.apps, overrides, state.search), state.locale, state.search)
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, Loaded(emptyList(), null, AppSearch(Locale.getDefault())))

    private val _menuOpen = MutableStateFlow(false)
    /** App-Menü offen. */
    val menuOpen: StateFlow<Boolean> = _menuOpen.asStateFlow()

    private val _homeMenuOpen = MutableStateFlow(false)
    /** Startmenü (langes Drücken auf den Startbildschirm) offen. */
    val homeMenuOpen: StateFlow<Boolean> = _homeMenuOpen.asStateFlow()

    private val _hiddenOpen = MutableStateFlow(false)
    /** Liste der versteckten Apps (aus dem Startmenü) offen. */
    val hiddenOpen: StateFlow<Boolean> = _hiddenOpen.asStateFlow()

    private val _settingsOpen = MutableStateFlow(false)
    /** Einstellungsseite (aus dem Startmenü) offen. */
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

    private val _areas = MutableStateFlow(Areas.EMPTY)
    /**
     * Bereiche, Zuordnungen und versteckte Apps; ändern nur über [assignArea], [createArea], [hide], [unhide] und die
     * Verwaltung der Bereiche ([addArea], [renameArea], [deleteArea], [moveArea], [clearAreaIcon], [chooseIcon]).
     */
    val areas: StateFlow<Areas> = _areas.asStateFlow()

    // null, bis das gespeicherte Layout gelesen ist: Das Menü rechnet erst danach, damit es nach einem Kaltstart nicht
    // kurz im Standard-Layout erscheint.
    private val _layout = MutableStateFlow<MenuLayout?>(null)
    /** Gewähltes Layout des App-Menüs; ändern nur über [setLayout]. */
    val layout: StateFlow<MenuLayout> =
        _layout.filterNotNull().stateIn(viewModelScope, SharingStarted.Eagerly, MenuLayout.DEFAULT)

    // Wahl schon vor dem Ende des Lesens getroffen: Das Gelesene darf sie nicht überschreiben. Nur auf dem Main-Thread.
    private var layoutChosen = false

    private val _openAreas = MutableStateFlow(OpenAreas())
    /** Aufgeklappte Bereiche im Akkordeon (1b); nicht gespeichert. */
    val openAreas: StateFlow<OpenAreas> = _openAreas.asStateFlow()

    private val _railSelection = MutableStateFlow(RailSelection())
    /** Gewählter Bereich der Leiste (4c); nicht gespeichert. */
    val railSelection: StateFlow<RailSelection> = _railSelection.asStateFlow()

    // Zeitzone, in der now gilt; nur auf dem Main-Thread. Die Termine mit Uhrzeit werden in ihr gelesen.
    private var clockZone: ZoneId = ZoneId.systemDefault()

    private val _now = MutableStateFlow(currentMinute(clockZone))
    /**
     * Uhrzeit der Startseite auf die Minute, mit Zone: In der doppelten Stunde beim Wechsel auf Winterzeit bleibt so
     * eindeutig, welche Uhrzeit gilt (Kalender-Listen). Neu über [refreshClock].
     */
    val now: StateFlow<ZonedDateTime> = _now.asStateFlow()

    private val _use24Hour = MutableStateFlow(DateFormat.is24HourFormat(application))
    /** 24-Stunden-Einstellung des Systems, nur für das Vorlesen der Uhrzeit; neu über [refreshClock]. */
    val use24Hour: StateFlow<Boolean> = _use24Hour.asStateFlow()

    private val _iconSource = MutableStateFlow(IconSource(icons, _now.value.dayOfMonth, generation = 0))
    /** Symbole für die Oberfläche; neu nach jedem Laden der App-Liste und an einem neuen Tag (Kalendersymbole). */
    val iconSource: StateFlow<IconSource> = _iconSource.asStateFlow()

    /** Suchtext im App-Menü; die Oberfläche setzt ihn direkt. */
    var query: String by mutableStateOf("")

    // null, bis die Ordner gelesen sind (Schritt 18): Vorher rechnen App-Menü und Startseite nicht, damit Apps nach einem
    // Kaltstart nicht kurz außerhalb ihrer Ordner stehen. Ändern nur über commitHome (editHome, editFolders, updateSlots).
    private val _folders = MutableStateFlow<Folders?>(null)

    /** Ordner im App-Menü und auf der Startseite (Schritt 18); leer, bis sie gelesen sind. */
    val folders: StateFlow<Folders> = _folders.filterNotNull().stateIn(viewModelScope, SharingStarted.Eagerly, Folders.EMPTY)

    /**
     * Inhalt des App-Menüs im gewählten Layout: ohne Suche Abschnitte nach Bereichen oder Anfangsbuchstaben, mit Suche
     * Treffer; ohne versteckte Apps. Trägt das Layout, für das er gerechnet ist.
     */
    val menu: StateFlow<MenuContent<InstalledApp>> =
        combine(loaded, _areas, snapshotFlow { query }, _layout.filterNotNull(), _folders.filterNotNull(), ::MenuInput)
            .mapLatest { (state, areas, query, layout, folders) ->
                MenuContent.of(state.apps, areas, state.search, query, layout, folders) { it.entry }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, MenuContent.Sections(MenuLayout.DEFAULT, emptyList()))

    private data class MenuInput(
        val state: Loaded,
        val areas: Areas,
        val query: String,
        val layout: MenuLayout,
        val folders: Folders,
    )

    /** Versteckte Apps, die es gerade gibt, alphabetisch. */
    val hiddenApps: StateFlow<List<InstalledApp>> =
        combine(loaded, _areas) { state, areas -> areas.hiddenOf(state.apps) { it.entry } }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // null, bis die gespeicherten Plätze gelesen sind: Vorher zeigt die Startseite keinen Platz und ändert keinen.
    private val _slots = MutableStateFlow<HomeSlots?>(null)

    // Schritt 17: Aufrufe zum An- und Abheften, das Annehmen von Anfragen anderer Apps und das Lesen der angehefteten
    // Verknüpfungen laufen nacheinander im Hintergrund. So überholt ein Abheften nie das Anheften derselben Verknüpfung,
    // kein pinShortcuts verliert eine eben angenommene, und das Lesen sieht ihren Stand danach.
    private val pinWork = Dispatchers.IO.limitedParallelism(1)
    private val pinnedReads = Channel<Unit>(Channel.CONFLATED)

    // Angeheftete Verknüpfungen der Plätze mit Name und Symbol, nur im Speicher; null bis zum ersten Lesen. Nur auf dem
    // Main-Thread geändert.
    private val pinned = MutableStateFlow<Map<HomeItem.Shortcut, AppShortcut>?>(null)

    // Aus dem Popup auf einen Platz gelegt, aber noch nicht angeheftet: Das Lesen behält sie bis dahin. Nur Main-Thread.
    private val pinning = mutableSetOf<HomeItem.Shortcut>()

    /**
     * Plätze der Startseite, aufgelöst gegen die App-Liste und die angehefteten Verknüpfungen; `null`, bis Plätze,
     * App-Liste und Verknüpfungen zum ersten Mal geladen sind (sonst zeigten belegte Plätze nach einem Kaltstart kurz das
     * „+“ leerer Plätze).
     */
    val home: StateFlow<HomeApps<HomeTile>?> =
        combine(loaded, _slots, pinned, _folders) { state, slots, pinned, folders ->
            if (state.locale == null || slots == null || pinned == null || folders == null) {
                null
            } else {
                resolveHome(slots, state.apps, pinned, folders)
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _slotMenu = MutableStateFlow<HomeSlot?>(null)
    /** Platz, dessen Menü (langes Drücken) offen ist. */
    val slotMenu: StateFlow<HomeSlot?> = _slotMenu.asStateFlow()

    private val _pickerSlot = MutableStateFlow<HomeSlot?>(null)
    /** Platz, für den die Auswahl-Liste („App wählen …“) offen ist. */
    val pickerSlot: StateFlow<HomeSlot?> = _pickerSlot.asStateFlow()

    /** Suchtext der Auswahl-Liste; die Oberfläche setzt ihn direkt (wie [query]). */
    var pickerQuery: String by mutableStateOf("")

    /** Apps der Auswahl-Liste: ohne Suche alle nicht versteckten alphabetisch, mit Suche die Treffer. */
    val pickerApps: StateFlow<List<InstalledApp>> =
        combine(loaded, _areas, snapshotFlow { pickerQuery }) { state, areas, query ->
            MenuContent.results(state.apps, areas, state.search, query) { it.entry }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Schritt 16: Popup einer App, Verknüpfungen und „Auf die Startseite“ (docs/architecture.md, „App-Menü“).

    private val _appPopup = MutableStateFlow<AppPopup?>(null)
    /** Popup einer App im App-Menü (langes Drücken); das Popup eines Platzes ist [slotMenu]. */
    val appPopup: StateFlow<AppPopup?> = _appPopup.asStateFlow()

    private val _placing = MutableStateFlow<HomeTile?>(null)
    /**
     * App oder Verknüpfung, für die die Startseite gerade einen Platz wählen lässt („Auf die Startseite“, Anfrage einer
     * anderen App); `null` sonst.
     */
    val placing: StateFlow<HomeTile?> = _placing.asStateFlow()

    private val _openFolder = MutableStateFlow<String?>(null)
    /**
     * Offener Ordner (Schritt 18) mit den Apps, die er zeigt; `null`, wenn keiner offen ist. Zeigt er nichts mehr (aufgelöst,
     * leer, seine Apps verschwunden), schließt er ganz (siehe `init`).
     */
    val openFolder: StateFlow<FolderView?> =
        combine(_openFolder, _folders, loaded, _areas, _slots) { id, folders, state, areas, slots ->
            id?.let { folders?.find(it) }?.let { viewOf(it, state.apps, areas, slots) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _folderDialog = MutableStateFlow<FolderDialog?>(null)
    /** Dialog „Neuer Ordner“ oder „Ordner umbenennen“ (Schritt 18); überlebt das Popup, aus dem er kommt. */
    val folderDialog: StateFlow<FolderDialog?> = _folderDialog.asStateFlow()

    /** Anfrage einer anderen App (Schritt 17) zu [tile], die das Platz-Wählen gerade beantwortet. */
    private class PinRequest(val request: LauncherApps.PinItemRequest, val tile: HomeTile.Shortcut)

    // Nur auf dem Main-Thread; null, sobald das Platz-Wählen endet (dann verfällt die Anfrage).
    private var pinRequest: PinRequest? = null
    private var pinRequestRead: Job? = null

    private val _notices = Channel<Notice>(Channel.BUFFERED)
    /** Hinweise für einen Toast; `MainActivity` zeigt sie, solange sie sichtbar ist. */
    val notices: Flow<Notice> = _notices.receiveAsFlow()

    /**
     * Verknüpfungen der App des offenen Popups (App-Menü oder belegter Platz), im Hintergrund gelesen, mit weißen
     * Symbolen. Nur im Speicher und nur, solange das Popup offen ist; schließt es, ist die Liste leer.
     */
    val popupShortcuts: StateFlow<PopupShortcuts> =
        combine(_appPopup, _slotMenu, home) { popup, slot, home ->
            popup?.app ?: slot?.let { (home?.get(it) as? HomeTile.App)?.app }
        }
            .distinctUntilChanged()
            .mapLatest { app -> if (app == null) PopupShortcuts.NONE else PopupShortcuts(app.entry.key, readShortcuts(app)) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, PopupShortcuts.NONE)

    private val _calendarAllowed = MutableStateFlow(calendar.hasPermission())
    /** Atrium darf den Kalender lesen; sonst zeigt die Startseite „Kalender freigeben“. Neu über [refreshCalendar]. */
    val calendarAllowed: StateFlow<Boolean> = _calendarAllowed.asStateFlow()

    // Zuletzt gelesene Termine, nur im Speicher; ohne Berechtigung leer.
    private val events = MutableStateFlow<List<CalendarEvent>>(emptyList())

    // null, bis die gespeicherten Einstellungen gelesen sind: Vorher liest das ViewModel keine Termine und ändert keine
    // Einstellung.
    private val _calendarSettings = MutableStateFlow<CalendarSettings?>(null)
    /**
     * Zeitraum, Höchstzahlen und Auswahl der Kalender; bis sie gelesen sind, der Standard. Ändern nur über
     * [setAgendaOptions], [toggleCalendar] und [followCalendarApp].
     */
    val calendarSettings: StateFlow<CalendarSettings> =
        _calendarSettings.filterNotNull().stateIn(viewModelScope, SharingStarted.Eagerly, CalendarSettings())

    // null, bis die gespeicherten Werte gelesen sind: Vorher ändert das ViewModel sie nicht (wie bei den Kalendern).
    private val _menuBackdrop = MutableStateFlow<MenuBackdrop?>(null)
    /** Unschärfe und Abdunklung der Ebenen über der Startseite; bis sie gelesen sind, der Standard ([setMenuBackdrop]). */
    val menuBackdrop: StateFlow<MenuBackdrop> =
        _menuBackdrop.filterNotNull().stateIn(viewModelScope, SharingStarted.Eagerly, MenuBackdrop.DEFAULT)

    // Gesten (Schritt 19): null, bis die gespeicherten Werte gelesen sind; bis dahin wirkt keine Geste.
    private val _gestureSettings = MutableStateFlow<GestureSettings?>(null)
    /** Schalter der Gesten für Startseite und Einstellungen; bis sie gelesen sind, der Standard (beides an). */
    val gestureSettings: StateFlow<GestureSettings> =
        _gestureSettings.filterNotNull().stateIn(viewModelScope, SharingStarted.Eagerly, GestureSettings.DEFAULT)

    /** Die gelesenen Schalter für das Ausführen einer Geste; `null`, solange sie nicht gelesen sind. */
    val storedGestureSettings: GestureSettings? get() = _gestureSettings.value

    private val _gestureHint = MutableStateFlow<HomeGesture?>(null)
    /** Geste, für die der Hinweis „Bedienungshilfe für Gesten einschalten“ offen ist. */
    val gestureHint: StateFlow<HomeGesture?> = _gestureHint.asStateFlow()

    private val _calendars = MutableStateFlow<List<DeviceCalendar>?>(null)
    /**
     * Kalender des Geräts für die Auswahl auf der Einstellungsseite, sortiert ([CalendarChoice.sorted]); `null`, solange
     * die Seite zu ist oder noch liest. Nur im Speicher, beim Schließen der Seite vergessen.
     */
    val calendars: StateFlow<List<DeviceCalendar>?> = _calendars.asStateFlow()

    private val _calendarsUnreadable = MutableStateFlow(false)
    /**
     * Die Kalender des Geräts ließen sich nicht lesen, und es gibt noch keine Liste ([calendars] `null`): Die
     * Einstellungsseite zeigt dann einen Hinweis statt einer leeren Liste. Beim Schließen der Seite zurückgesetzt.
     */
    val calendarsUnreadable: StateFlow<Boolean> = _calendarsUnreadable.asStateFlow()

    /**
     * Die beiden Kalender-Listen der Startseite; mit jeder Minute ([now]) und jeder Änderung der Einstellungen neu
     * gefiltert, ohne neu zu lesen.
     */
    val agenda: StateFlow<AgendaLists<CalendarEvent>> =
        combine(events, _now, _calendarSettings.filterNotNull()) { events, now, settings ->
            Agenda.of(events, now, settings.options) { it.entry }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, AgendaLists.empty())

    private val _notificationAccess = MutableStateFlow(NotificationAccess.granted(application))
    /**
     * Der Nutzer hat den Benachrichtigungs-Zugriff freigeschaltet; sonst keine Punkte, keine Musik-Karte und im Startmenü
     * „Benachrichtigungen freigeben“. Neu über [refreshNotificationAccess].
     */
    val notificationAccess: StateFlow<Boolean> = _notificationAccess.asStateFlow()

    /** Benachrichtigungspunkte je Paket und Profil aus dem [NotificationHub]; ohne Zugriff keine. */
    val dots: StateFlow<NotificationDots> =
        combine(NotificationHub.dots, _notificationAccess) { dots, access -> if (access) dots else NotificationDots.EMPTY }
            .stateIn(viewModelScope, SharingStarted.Eagerly, NotificationDots.EMPTY)

    // Zuletzt gemeldete Sitzung der MediaSource, mit dem Cover wie geliefert; nur im Speicher.
    private val media = MutableStateFlow<NowPlaying?>(null)

    // Nur innerhalb von mapLatest in nowPlaying benutzt, also nacheinander.
    private val covers = CoverCache()

    /** Musik-Karte des App-Menüs mit verkleinertem Cover; `null` ohne Sitzung oder ohne Zugriff. */
    val nowPlaying: StateFlow<NowPlaying?> =
        combine(media, _notificationAccess) { media, access -> media.takeIf { access } }
            .mapLatest { current ->
                val sizePx = (NowPlaying.COVER_SIZE_DP * getApplication<Application>().resources.displayMetrics.density).roundToInt()
                // Auch ohne Karte fragen: Dann vergisst der Speicher das letzte Cover.
                val cover = covers.scaled(current?.cover, sizePx)
                current?.copy(cover = cover)
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Schritt 14: Bereiche verwalten und Symbol-Auswahl (docs/architecture.md, „Bereiche“ und „Symbole“).

    /** Es gibt Apps im Arbeitsprofil: Nur dann steht „Geschäftlich“ in den Einstellungen (im Menü ohnehin nur dann). */
    val workProfile: StateFlow<Boolean> =
        loaded.map { state -> state.apps.any { it.entry.profile == ProfileKind.WORK } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Symbole der Bereiche, aufgelöst gegen die App-Liste; ohne Eintrag zeigt ein Bereich sein Kürzel. */
    val areaIcons: StateFlow<Map<String, AreaIconTarget>> =
        combine(loaded, _areas) { state, areas -> AreaIconTarget.resolve(areas, state.apps) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _iconPicker = MutableStateFlow<IconTarget?>(null)
    /**
     * Wofür die Symbol-Auswahl offen ist, ein Bereich oder (Schritt 20) eine App, mit Name und gewähltem Symbol; `null`, wenn
     * sie zu ist oder der Bereich verschwunden ist. Verschwindet die App, schließt sie ganz (siehe `init`).
     */
    val iconPicker: StateFlow<IconPickerTarget?> =
        combine(_iconPicker, _areas, loaded, overrides) { target, areas, state, overrides ->
            when (target) {
                null -> null
                is IconTarget.Area -> areas.find(target.id)?.let { IconPickerTarget("area:${it.id}", it.name, it.icon, original = null) }
                is IconTarget.App -> state.apps.firstOrNull { it.entry.key == target.key }?.let { app ->
                    IconPickerTarget("app:${app.entry.key}", app.entry.label, overrides?.get(app.entry.key)?.icon, app.withOwnIcon())
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Wofür die Symbol-Auswahl offen ist: Kennung eines Bereichs oder Schlüssel einer App. */
    private sealed interface IconTarget {
        data class Area(val id: String) : IconTarget

        data class App(val key: AppKey) : IconTarget
    }

    // Zeichnungen des Packs für die offene Auswahl, nur im Speicher und nur solange sie offen ist.
    private val packDrawables = MutableStateFlow<PackDrawables?>(null)
    private var packDrawablesRead: Job? = null

    // Lucide-Symbole (Schritt 22): beim ersten Öffnen der Auswahl im Hintergrund gelesen, danach im Speicher (LucideIcons).
    private val lucide = MutableStateFlow<LucideCatalog?>(null)
    private var lucideRead: Job? = null

    /** Suchtext der Symbol-Auswahl; die Oberfläche setzt ihn direkt (wie [query]). */
    var iconQuery: String by mutableStateOf("")

    /**
     * Inhalt der Symbol-Auswahl: Zeichnungen des Packs, Lucide-Symbole (Schritt 22) und Apps (ohne versteckte, mit ihrem
     * normalen Symbol, denn darauf zeigt die Wahl), alle nach [iconQuery] gefiltert ([IconChoice.Index.filter],
     * [LucideCatalog.filter], [MenuContent.results]); [IconChoices.CLOSED], solange sie zu ist.
     */
    val iconChoices: StateFlow<IconChoices> =
        combine(packDrawables, lucide, loaded, _areas, snapshotFlow { iconQuery }) { source, symbols, state, areas, query ->
            if (source == null) {
                IconChoices.CLOSED
            } else {
                IconChoices(
                    pack = source.pack,
                    packOffered = source.pack != null && source.index?.names?.isEmpty() != true,
                    drawables = source.index?.filter(query),
                    lucide = symbols?.filter(query),
                    apps = MenuContent.results(state.apps, areas, state.search, query) { it.entry }.map(InstalledApp::withOwnIcon),
                )
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, IconChoices.CLOSED)

    private val _appRename = MutableStateFlow<AppKey?>(null)
    /**
     * App, deren Dialog „App umbenennen“ (Schritt 20) offen ist, wie gezeigt; `null`, wenn er zu ist. Verschwindet die App,
     * schließt er ganz (siehe `init`).
     */
    val appRename: StateFlow<InstalledApp?> =
        combine(_appRename, loaded) { key, state -> key?.let { k -> state.apps.firstOrNull { it.entry.key == k } } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Seit wann Apps mit eigenem Namen oder Symbol in der Liste fehlen; nur im Speicher und nur auf dem Main-Thread.
    private var overridesMissing: Map<AppKey, Long> = emptyMap()

    // Apps, die in dieser Sitzung schon in einer geladenen Liste standen: Nur ihre Einträge räumt sweepMissing auf (Review
    // 13 R1). Nur im Speicher und nur auf dem Main-Thread.
    private val overridesSeen = HashSet<AppKey>()
    private var overridesRecheck: Job? = null

    private val stopWatching = installed.watch { reloads.trySend(Unit) }
    private val stopWatchingShortcuts = appShortcuts.watch { pinnedReads.trySend(Unit) }

    // Zuletzt an den Speicher gegebene Fassung, null bis die Datei gelesen ist; nur auf dem Main-Thread.
    private var handedOver: Areas? = null

    private val _areasReady = MutableStateFlow(false)
    /**
     * Die Bereiche sind gelesen: Erst dann bietet die Oberfläche ihre Verwaltung an (Einstellungen, Symbol-Auswahl), damit
     * keine Änderung abgewiesen werden muss oder das Lesen sie überschriebe.
     */
    val areasReady: StateFlow<Boolean> = _areasReady.asStateFlow()

    /**
     * Abschnitte der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“), je Store einer, in der Reihenfolge der
     * Übersicht vor dem Einspielen. Ein neuer Store meldet sich hier mit seinem Abschnitt an: Format vom Store
     * (`BACKUP`), dazu jetziger Zustand (wartet, bis der Store gelesen ist), Übersicht und Setzen wie eine Änderung in der
     * Oberfläche (gilt sofort, wird gespeichert).
     */
    private val backupEntries: List<BackupEntry<*>> = listOf(
        BackupEntry(
            AreaStore.BACKUP,
            R.string.backup_section_areas,
            summary = { areas ->
                // „Geschäftlich“ nur mit Arbeitsprofil, wie in den Einstellungen.
                val shown = areas.list.count { it.id != Areas.WORK_ID || workProfile.value }
                listOfNotNull(
                    BackupText.Count(R.plurals.backup_areas, shown),
                    areas.hidden.size.takeIf { it > 0 }?.let { BackupText.Count(R.plurals.backup_hidden, it) },
                )
            },
            current = {
                _areasReady.first { it }
                _areas.value
            },
            apply = { _areas.value = it },
        ),
        BackupEntry(
            HomeStore.BACKUP,
            R.string.backup_section_home,
            summary = { slots -> listOf(BackupText.Count(R.plurals.backup_slots, HomeSlot.ALL.count { slots[it] != null })) },
            current = { _slots.filterNotNull().first() },
            apply = ::restoreSlots,
        ),
        BackupEntry(
            FolderStore.BACKUP,
            R.string.backup_section_folders,
            summary = { folders ->
                listOfNotNull(folders.list.size.takeIf { it > 0 }?.let { BackupText.Count(R.plurals.backup_folders, it) })
            },
            current = { _folders.filterNotNull().first() },
            // Unverändert gesetzt; die Regel zu den Plätzen stellt settleHome nach allen Abschnitten her (Review 18 R6).
            apply = {
                _folders.value = it
                folderStore.write(it)
            },
        ),
        BackupEntry(
            AppOverrideStore.BACKUP,
            R.string.backup_section_apps,
            summary = { stored ->
                val icons = stored.entries.values.count { it.icon != null }
                listOfNotNull(
                    BackupText.Count(R.plurals.backup_names, stored.entries.values.count { it.name != null }),
                    icons.takeIf { it > 0 }?.let { BackupText.Count(R.plurals.backup_icons, it) },
                )
            },
            current = { overrides.filterNotNull().first() },
            apply = {
                overrides.value = it
                overrideStore.write(it)
                // Review 13 R1: Eingespielte Einträge von Apps, die gerade fehlen (neues Gerät), bleiben, bis die App
                // einmal erscheint; erst danach räumt sweepMissing sie auf, wenn sie wieder verschwindet.
                overridesSeen.retainAll(installedApps.value.apps.mapTo(HashSet()) { it.entry.key })
                overridesMissing = emptyMap()
            },
        ),
        BackupEntry(
            MenuLayoutStore.BACKUP,
            R.string.backup_section_layout,
            summary = { listOf(BackupText.Name(R.string.backup_section_layout)) },
            current = { _layout.filterNotNull().first() },
            apply = ::setLayout,
        ),
        BackupEntry(
            MenuBackdropStore.BACKUP,
            R.string.backup_section_backdrop,
            summary = { listOf(BackupText.Name(R.string.backup_section_backdrop)) },
            current = { _menuBackdrop.filterNotNull().first() },
            apply = ::setMenuBackdrop,
        ),
        BackupEntry(
            CalendarSettingsStore.BACKUP,
            R.string.backup_section_calendar,
            summary = { listOf(BackupText.Name(R.string.backup_section_calendar)) },
            current = { _calendarSettings.filterNotNull().first() },
            // Kalender-IDs gelten nur auf dem Gerät, auf dem sie entstanden: nur, was es hier gibt, sonst „alle“.
            prepare = { stored ->
                val saved = stored.calendars
                if (saved.isNullOrEmpty()) stored else stored.copy(calendars = CalendarChoice.restore(saved, deviceCalendarIds()))
            },
            apply = { restored -> updateCalendarSettings { restored } },
        ),
        BackupEntry(
            GestureStore.BACKUP,
            R.string.backup_section_gestures,
            summary = { listOf(BackupText.Name(R.string.backup_section_gestures)) },
            current = { _gestureSettings.filterNotNull().first() },
            apply = ::setGestureSettings,
        ),
    )

    /** Sichern und Wiederherstellen als Datei (Schritt 13); Dialog und Meldungen für die Oberfläche. */
    val backups = Backups(application, viewModelScope, backupEntries, afterRestore = ::settleHome)

    /** In Atrium gewähltes Hintergrundbild und seine Kopie für die eigene Unschärfe (Schritt 21, nicht in der Sicherung). */
    val wallpaper = OwnWallpaper(application, viewModelScope)

    init {
        viewModelScope.launch {
            // Erst die gespeicherten Bereiche, dann die App-Liste: Bis die Liste steht, zeigt die Oberfläche keine App,
            // also gibt es vorher keine Änderung, die das Lesen überschreiben könnte.
            val stored = areaStore.read()
            _areas.value = stored
            handedOver = stored
            _areasReady.value = true
            // Einziger Schreiber: Der StateFlow gibt die Fassungen der Reihe nach ab (bei schnellen Änderungen nur die
            // neueste), geschrieben wird eine nach der anderen. UNDISPATCHED meldet sich sofort an, drop(1) überspringt
            // genau die eben gelesene Fassung. Ein begonnenes Schreiben läuft auch beim Schließen zu Ende.
            launch(start = CoroutineStart.UNDISPATCHED) {
                _areas.drop(1).collect {
                    handedOver = it
                    withContext(NonCancellable) { areaStore.write(it) }
                }
            }
            // CONFLATED: Viele Änderungen kurz hintereinander (z. B. App-Update) ergeben höchstens einen weiteren Ladevorgang.
            reloads.receiveAsFlow().collect { reload() }
        }
        reloads.trySend(Unit)
        viewModelScope.launch {
            val stored = layoutStore.read()
            if (!layoutChosen) _layout.value = stored
        }
        viewModelScope.launch { _slots.value = homeStore.read() }
        viewModelScope.launch {
            // Schritt 17: Liegen andere Verknüpfungen auf den Plätzen, liest das ViewModel sie neu (auch beim Start).
            _slots.filterNotNull().map { it.shortcuts }.distinctUntilChanged().collect { pinnedReads.trySend(Unit) }
        }
        viewModelScope.launch { pinnedReads.receiveAsFlow().collect { readPinned() } }
        viewModelScope.launch { _calendarSettings.value = calendarStore.read() }
        viewModelScope.launch { _menuBackdrop.value = backdropStore.read() }
        viewModelScope.launch { _gestureSettings.value = gestureStore.read() }
        viewModelScope.launch { overrides.value = overrideStore.read() }
        viewModelScope.launch { _folders.value = folderStore.read() }
        viewModelScope.launch {
            // Erst wenn beide gelesen sind: Kein Platz zeigt danach auf einen Ordner, den es nicht gibt (Ordner unlesbar).
            // Jede spätere Änderung stellte die Regel ohnehin her; bis dahin nähme so ein Platz aber nichts an.
            _slots.filterNotNull().first()
            _folders.filterNotNull().first()
            settleHome()
        }
        viewModelScope.launch {
            // Schritt 18: Zeigt der offene Ordner nichts mehr (aufgelöst, leer, Apps verschwunden), schließt er ganz, statt
            // beim Zurückkommen der Apps ungefragt wieder zu erscheinen.
            openFolder.collect { if (it == null) _openFolder.value = null }
        }
        // CONFLATED wie bei der App-Liste: Viele Meldungen kurz hintereinander ergeben höchstens ein weiteres Lesen.
        viewModelScope.launch { calendarReads.receiveAsFlow().collect { readCalendar() } }
        viewModelScope.launch { calendarListReads.receiveAsFlow().collect { readCalendarList() } }
        viewModelScope.launch {
            // Verschwindet der gewählte Bereich der Leiste (leer, versteckt, gelöscht), ist wieder der erste gewählt; geprüft
            // bei jeder Änderung von Apps und Bereichen, gleich welches Layout und welche Suche gerade gilt.
            combine(loaded, _areas) { state, areas -> areas.group(state.apps) { it.entry } }
                .flowOn(Dispatchers.Default)
                .collect { sections -> _railSelection.update { it.refresh(sections) } }
        }
        viewModelScope.launch {
            // Schritt 20: Verschwindet eine App, während ihre Symbol-Auswahl oder ihr Dialog „App umbenennen“ offen ist,
            // schließen beide ganz, statt beim Zurückkommen der App ungefragt wieder zu erscheinen.
            loaded.collect { state ->
                val picked = (_iconPicker.value as? IconTarget.App)?.key
                if (picked != null && state.apps.none { it.entry.key == picked }) closeIconPicker()
                val renamed = _appRename.value
                if (renamed != null && state.apps.none { it.entry.key == renamed }) _appRename.value = null
            }
        }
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
            installedApps.value = Loaded(sorted, locale, search)
            // Eine App weg oder ein Profil pausiert: Ihre Verknüpfungen auf den Plätzen ändern sich mit.
            pinnedReads.trySend(Unit)
            sweepOverrides(sorted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: RuntimeException) {
            // Vorherige Liste behalten; die nächste Meldung lädt erneut.
            Log.w(TAG, "App-Liste konnte nicht geladen werden", e)
        }
        // Sprache während des Ladens gewechselt: gleich noch einmal, sonst blieben alte Namen stehen.
        if (Locale.getDefault() != locale) reloads.trySend(Unit)
    }

    /**
     * Bester Treffer zum aktuellen Suchtext, frisch berechnet (Enter im Suchfeld), nie eine versteckte App; `null`
     * ohne Suche oder Treffer. Nicht aus [menu], das dem letzten Tastendruck kurz nachlaufen kann.
     */
    fun bestMatch(): InstalledApp? {
        if (query.isBlank()) return null
        val state = loaded.value
        return MenuContent.results(state.apps, _areas.value, state.search, query) { it.entry }.firstOrNull()
    }

    /** Verknüpfungen von [app] mit ihren Symbolen (weiß wie die Stufen 2–3 aus „Symbole“), im Hintergrund. */
    private suspend fun readShortcuts(app: InstalledApp): List<AppShortcut> = withContext(Dispatchers.IO) {
        appShortcuts.load(app).mapNotNull { info ->
            ensureActive()
            shortcutOf(info)
        }
    }

    /**
     * [info] mit Verweis für einen Platz, Namen [label] und weißem Symbol in [AppShortcut.BITMAP_SIZE_DP]; `null` ohne
     * Namen oder ohne Profil. Hat sich die Verknüpfung seit [before] nicht geändert, bleibt es bei ihr (kein neues
     * Symbol). Im Hintergrund. Wirft nie: Auch eine Verknüpfung aus einer gefälschten Anfrage kostet höchstens sich selbst
     * (Review 17 R1).
     */
    private fun shortcutOf(
        info: ShortcutInfo,
        before: Map<HomeItem.Shortcut, AppShortcut> = emptyMap(),
        label: String? = appShortcuts.labelOf(info),
    ): AppShortcut? = try {
        val item = appShortcuts.itemOf(info)
        val name = label
        val old = item?.let(before::get)
        when {
            item == null || name == null -> null
            old != null && old.label == name && old.info.lastChangedTimestamp == info.lastChangedTimestamp -> old
            else -> AppShortcut(info, item, name, shortcutIcon(info))
        }
    } catch (e: RuntimeException) {
        Log.w(TAG, "Verknüpfung nicht lesbar: ${e.javaClass.name}")
        null
    }

    private fun shortcutIcon(info: ShortcutInfo): Bitmap? {
        val metrics = getApplication<Application>().resources.displayMetrics
        val sizePx = (AppShortcut.BITMAP_SIZE_DP * metrics.density).roundToInt()
        return appShortcuts.icon(info, metrics.densityDpi)?.let { icons.whiteIcon(it, sizePx) }
    }

    /** Name einer Verknüpfung auf einem Platz: ohne kurzen und langen Namen (oder unlesbar) „(Ohne Namen)“. */
    private fun pinnedLabel(info: ShortcutInfo): String =
        appShortcuts.labelOf(info) ?: getApplication<Application>().getString(R.string.shortcut_unnamed)

    /**
     * Liest die Verknüpfungen der Plätze neu (Schritt 17): nur angeheftete und aktive, mit Name und weißem Symbol, im
     * Hintergrund nacheinander mit dem An- und Abheften. Je App und Profil eine Abfrage; lässt sich eine gerade nicht
     * lesen (Profil pausiert oder gesperrt, Atrium nicht Standard-Startbildschirm), behält sie, was sie zuletzt hatte.
     * Was fehlt (entfernt, deaktiviert, Profil weg), zeigt sein Platz leer.
     */
    private suspend fun readPinned() {
        val wanted = _slots.filterNotNull().first().shortcuts
        val before = pinned.value.orEmpty()
        val read = if (wanted.isEmpty()) {
            emptyMap()
        } else {
            withContext(pinWork) {
                val found = HashMap<HomeItem.Shortcut, AppShortcut>()
                for ((group, items) in wanted.groupBy { it.packageName to it.userSerial }) {
                    ensureActive()
                    // Profil entfernt: Seine Verknüpfungen gibt es nicht mehr.
                    val user = appShortcuts.userOf(group.second) ?: continue
                    val infos = appShortcuts.pinned(group.first, items.map { it.id }, user)
                    val shortcuts = infos?.filter { it.isEnabled }
                        ?.mapNotNull { info -> shortcutOf(info, before, pinnedLabel(info)) }
                        ?.associateBy { it.item }
                    found += ShortcutPins.readGroup(items, shortcuts, before)
                }
                found
            }
        }
        // Während des Lesens gelegt oder noch nicht angeheftet: behalten, bis ein Lesen sie findet (ShortcutPins.merge).
        val now = _slots.value?.shortcuts.orEmpty()
        pinned.value = ShortcutPins.merge(pinned.value.orEmpty(), read, wanted, pinning, now)
    }

    /**
     * Liest die Verknüpfungen der Plätze neu (in `onStart`): Ist Atrium inzwischen Standard-Startbildschirm oder ein Profil
     * wieder aktiv, erscheinen sie; Änderungen meldet sonst das System.
     */
    fun refreshShortcuts() {
        pinnedReads.trySend(Unit)
    }

    /**
     * Liest die Termine im Hintergrund neu (in `onStart`, nach der Antwort auf die Frage nach der Berechtigung und bei
     * jeder Meldung der [de.axelcypher.atrium.calendar.CalendarSource]), bei offener Einstellungsseite auch die Kalender
     * des Geräts. Ohne Berechtigung leert es die Listen.
     */
    fun refreshCalendar() {
        calendarReads.trySend(Unit)
        if (_settingsOpen.value) calendarListReads.trySend(Unit)
    }

    private suspend fun readCalendar() {
        // Erst nach den gespeicherten Einstellungen: Zeitraum und Auswahl der Kalender hängen an ihnen.
        val settings = _calendarSettings.filterNotNull().first()
        if (!calendar.hasPermission()) {
            forgetCalendar()
            return
        }
        _calendarAllowed.value = true
        val today = _now.value.toLocalDate()
        val zone = clockZone
        try {
            events.value = withContext(Dispatchers.IO) { calendar.read(today, zone, settings.options.days, settings.calendars) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            // Berechtigung während des Lesens entzogen.
            forgetCalendar()
        } catch (e: RuntimeException) {
            // Vorherige Termine behalten; die nächste Meldung liest erneut. Nur die Art des Fehlers loggen: Meldung und
            // Stack können Inhalte des Kalenders tragen.
            Log.w(TAG, "Kalender konnte nicht gelesen werden: ${e.javaClass.name}")
        }
    }

    private fun forgetCalendar() {
        _calendarAllowed.value = false
        events.value = emptyList()
    }

    /** Liest die Kalender des Geräts für die Einstellungsseite, nur solange sie offen ist. */
    private suspend fun readCalendarList() {
        if (!_settingsOpen.value) return
        if (!calendar.hasPermission()) {
            forgetCalendar()
            _calendars.value = null
            return
        }
        try {
            val list = withContext(Dispatchers.IO) { CalendarChoice.sorted(calendar.calendars()) }
            // Inzwischen geschlossen: nichts behalten.
            if (_settingsOpen.value) {
                _calendars.value = list
                _calendarsUnreadable.value = false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            forgetCalendar()
            _calendars.value = null
        } catch (e: RuntimeException) {
            // Vorige Liste behalten, ohne Liste ein Hinweis; nur die Art des Fehlers loggen (Namen und Konten nie).
            Log.w(TAG, "Kalender des Geräts konnten nicht gelesen werden: ${e.javaClass.name}")
            if (_settingsOpen.value && _calendars.value == null) _calendarsUnreadable.value = true
        }
    }

    /**
     * Bestimmt den Benachrichtigungs-Zugriff neu (in jedem `onStart`); ohne Zugriff verschwinden Punkte und Musik-Karte.
     */
    fun refreshNotificationAccess() {
        _notificationAccess.value = NotificationAccess.granted(getApplication())
    }

    /** Neue Sitzung der Musik-Karte aus der [de.axelcypher.atrium.media.MediaSource]; `null`: keine Karte. */
    fun setNowPlaying(value: NowPlaying?) {
        media.value = value
    }

    /** Lädt neu, falls die Gerätesprache nicht die der geladenen Liste ist. */
    fun refreshIfLocaleChanged() {
        val locale = installedApps.value.locale
        if (locale != null && locale != Locale.getDefault()) reloads.trySend(Unit)
    }

    /**
     * Liest Uhrzeit, Zeitzone und 24-Stunden-Einstellung frisch vom System (in `onStart` und bei jeder Meldung der
     * [de.axelcypher.atrium.clock.ClockSource]); wechselt das Datum, auch den Tag der Kalendersymbole. [zone] ist die
     * neue Zone aus einem Zeitzonen-Wechsel, sonst gilt die Standard-Zone. Wechseln Datum oder Zone, liest es auch die
     * Termine neu (Zeitraum und Umrechnung hängen an ihnen).
     */
    fun refreshClock(zone: ZoneId? = null) {
        val newZone = zone ?: ZoneId.systemDefault()
        val now = currentMinute(newZone)
        val moved = now.toLocalDate() != _now.value.toLocalDate() || newZone != clockZone
        clockZone = newZone
        _now.value = now
        _use24Hour.value = DateFormat.is24HourFormat(getApplication())
        refreshCalendarDay(now.dayOfMonth)
        if (moved) refreshCalendar()
    }

    /** Setzt den Tag für Kalendersymbole; die Oberfläche lädt nur, wenn er sich geändert hat (gleicher Wert: kein neuer). */
    private fun refreshCalendarDay(day: Int) {
        _iconSource.update { it.copy(day = day) }
    }

    fun openMenu() {
        _homeMenuOpen.value = false
        _hiddenOpen.value = false
        closeIconPicker()
        _appRename.value = null
        _openFolder.value = null
        _folderDialog.value = null
        closeSettings()
        _slotMenu.value = null
        _pickerSlot.value = null
        _appPopup.value = null
        stopPlacing()
        _menuOpen.value = true
    }

    fun openHomeMenu() {
        // Ein Platz nimmt sein langes Drücken selbst (Menü des Platzes); dann nicht zusätzlich das Startmenü.
        if (_menuOpen.value || _hiddenOpen.value || _pickerSlot.value != null || _slotMenu.value != null) return
        if (_settingsOpen.value || _appPopup.value != null || _placing.value != null || _openFolder.value != null) return
        _homeMenuOpen.value = true
    }

    /** Öffnet die Einstellungsseite (Eintrag im Startmenü) und liest dafür die Kalender des Geräts. */
    fun openSettings() {
        _homeMenuOpen.value = false
        _menuOpen.value = false
        _hiddenOpen.value = false
        _settingsOpen.value = true
        calendarListReads.trySend(Unit)
    }

    /**
     * Schließt die Einstellungsseite und vergisst die Kalender des Geräts; die Seite zeigt sie beim Ausblenden noch aus
     * ihrer eigenen Composition (`LauncherScreen`, docs/architecture.md, „Einstellungen“).
     */
    private fun closeSettings() {
        _settingsOpen.value = false
        _calendars.value = null
        _calendarsUnreadable.value = false
    }

    /** Öffnet die Liste der versteckten Apps (Eintrag im Startmenü). */
    fun openHidden() {
        _homeMenuOpen.value = false
        _menuOpen.value = false
        _hiddenOpen.value = true
    }

    /**
     * Zurück zum leeren Startbildschirm: Menüs zu (Home-Taste, Zurück, nach dem Start einer App). Die Suche leert
     * das App-Menü selbst, sobald es ganz ausgeblendet ist, damit die Liste beim Ausblenden nicht springt.
     */
    fun goHome() {
        backups.close()
        _menuOpen.value = false
        _homeMenuOpen.value = false
        _hiddenOpen.value = false
        closeIconPicker()
        _appRename.value = null
        _openFolder.value = null
        _folderDialog.value = null
        closeSettings()
        _slotMenu.value = null
        _pickerSlot.value = null
        _appPopup.value = null
        stopPlacing()
        _gestureHint.value = null
    }

    fun closeHomeMenu() {
        _homeMenuOpen.value = false
    }

    /** Wählt das Layout des App-Menüs; gilt sofort und wird gespeichert. */
    fun setLayout(layout: MenuLayout) {
        layoutChosen = true
        _layout.value = layout
        layoutStore.write(layout)
    }

    /**
     * Unschärfe und Abdunklung der Ebenen über der Startseite; gilt sofort und wird gespeichert, erst nachdem die
     * gespeicherten Werte gelesen sind (sonst ändert sich nichts).
     */
    fun setMenuBackdrop(backdrop: MenuBackdrop) {
        val current = _menuBackdrop.value ?: return
        if (backdrop == current) return
        _menuBackdrop.value = backdrop
        backdropStore.write(backdrop)
    }

    /** Schalter der Gesten; gilt sofort und wird gespeichert, erst nachdem sie gelesen sind (sonst ändert sich nichts). */
    fun setGestureSettings(settings: GestureSettings) {
        val current = _gestureSettings.value ?: return
        if (settings == current) return
        _gestureSettings.value = settings
        gestureStore.write(settings)
    }

    /** Zeigt den Hinweis „Bedienungshilfe für Gesten einschalten“ für [gesture] (der Dienst ist aus). */
    fun showGestureHint(gesture: HomeGesture) {
        _gestureHint.value = gesture
    }

    fun closeGestureHint() {
        _gestureHint.value = null
    }

    /** Zeitraum und Höchstzahlen der Kalender-Listen; gilt sofort und wird gespeichert. */
    fun setAgendaOptions(options: AgendaOptions) {
        updateCalendarSettings { it.copy(options = options) }
    }

    /** Setzt oder nimmt den Haken am Kalender [id]; ab dann gilt die eigene Auswahl ([CalendarChoice.toggle]). */
    fun toggleCalendar(id: Long) {
        val list = _calendars.value ?: return
        updateCalendarSettings { it.copy(calendars = CalendarChoice.toggle(it.calendars, id, list)) }
    }

    /** „Wie in der Kalender-App“: wieder die dort sichtbaren Kalender. */
    fun followCalendarApp() {
        updateCalendarSettings { it.copy(calendars = null) }
    }

    /**
     * Ändert die Einstellungen der Kalender-Listen und schreibt sie; erst nachdem sie gelesen sind, sonst ändert sich
     * nichts. Die Höchstzahlen rechnet [agenda] allein neu; ändern sich Zeitraum oder Auswahl, wird neu gelesen (das
     * Fenster hängt am Zeitraum).
     */
    private fun updateCalendarSettings(change: (CalendarSettings) -> CalendarSettings) {
        val current = _calendarSettings.value ?: return
        val next = change(current)
        if (next == current) return
        _calendarSettings.value = next
        calendarStore.write(next)
        if (next.options.days != current.options.days || next.calendars != current.calendars) calendarReads.trySend(Unit)
    }

    /**
     * Klappt im Akkordeon den Abschnitt [key] auf oder zu ([de.axelcypher.atrium.core.AreaSection.key]); [sections] sind
     * die Abschnitte, die die Oberfläche gerade zeigt (für den Standard „erster offen“).
     */
    fun toggleArea(key: String, sections: List<AreaSection<*>>) {
        _openAreas.update { it.toggle(key, sections) }
    }

    /** Wählt in der Leiste den Abschnitt [key] ([de.axelcypher.atrium.core.AreaSection.key]). */
    fun selectArea(key: String) {
        _railSelection.value = RailSelection(key)
    }

    /**
     * Öffnet das Popup des Platzes [slot] (langes Drücken, Schritt 16). Erst wenn die Plätze gelesen sind und kein anderes
     * Menü offen ist und solange kein Platz gewählt wird; sonst ändert sich nichts.
     */
    fun openSlotMenu(slot: HomeSlot) {
        if (_slots.value == null || _menuOpen.value || _hiddenOpen.value || _homeMenuOpen.value || _settingsOpen.value) return
        if (_pickerSlot.value != null || _placing.value != null || _openFolder.value != null) return
        _slotMenu.value = slot
    }

    fun closeSlotMenu() {
        _slotMenu.value = null
    }

    /** „App wählen …“: schließt das Menü des Platzes und öffnet die Auswahl-Liste für [slot]. */
    fun openPicker(slot: HomeSlot) {
        _slotMenu.value = null
        if (_slots.value == null || !slot.exists) return
        // Neu öffnen beginnt ohne Suche, auch wenn die vorige Liste noch ausblendet (dann läuft ihr onDispose nicht).
        pickerQuery = ""
        _pickerSlot.value = slot
    }

    /** Belegt den Platz der offenen Auswahl-Liste mit [app] und schließt die Liste. */
    fun pick(app: InstalledApp) {
        val slot = _pickerSlot.value ?: return
        _pickerSlot.value = null
        updateSlots { it.set(slot, app.entry.key) }
    }

    /** Enter in der Auswahl-Liste: belegt den Platz mit dem besten Treffer der Suche, frisch berechnet wie [bestMatch]. */
    fun pickBestMatch() {
        if (pickerQuery.isBlank()) return
        val state = loaded.value
        MenuContent.results(state.apps, _areas.value, state.search, pickerQuery) { it.entry }.firstOrNull()?.let(::pick)
    }

    /**
     * „Vom Platz entfernen“: [slot] wird leer, auch wenn sein Inhalt gerade fehlt. Eine Verknüpfung, die auf keinem
     * anderen Platz liegt, heftet Atrium ab ([updateSlots]).
     */
    fun clearSlot(slot: HomeSlot) {
        _slotMenu.value = null
        updateSlots { it.clear(slot) }
    }

    /**
     * Ziehen oder „Nach vorn/hinten verschieben“: der Inhalt von [from] nach [to], ist [to] belegt, tauschen beide
     * ([HomeSlots.move]).
     */
    fun moveSlot(from: HomeSlot, to: HomeSlot) {
        updateSlots { it.move(from, to) }
    }

    /**
     * Öffnet das Popup von [app] an [anchor] (langes Drücken im App-Menü, Schritt 16); nur bei offenem App-Menü oder (Schritt
     * 18) offenem Ordner, dann mit dessen Kennung, und ohne Symbol-Auswahl darüber.
     */
    fun openAppPopup(app: InstalledApp, anchor: RootRect) {
        val folder = _openFolder.value
        if ((!_menuOpen.value && folder == null) || _iconPicker.value != null) return
        _appPopup.value = AppPopup(app, anchor, folder)
    }

    fun closeAppPopup() {
        _appPopup.value = null
    }

    /**
     * „Auf die Startseite“ für eine App oder (Schritt 17) eine Verknüpfung aus dem Popup: schließt Popups und App-Menü, die
     * Startseite lässt einen Platz für [tile] wählen ([place]); Zurück, die Home-Taste und jede Berührung der Startseite,
     * die sonst etwas öffnete (langes Drücken, Uhr, Termine; `HomeDragActions`), brechen ab ([goHome]). Tippen auf eine
     * freie Stelle ändert nichts. Erst wenn die Plätze gelesen sind.
     */
    fun startPlacing(tile: HomeTile) {
        _appPopup.value = null
        _slotMenu.value = null
        if (_slots.value == null) return
        _menuOpen.value = false
        _openFolder.value = null
        stopPlacing()
        _placing.value = tile
    }

    /**
     * Anfrage [offer] einer anderen App, eine Verknüpfung auf die Startseite zu legen (von `PinShortcutActivity` im Prozess
     * übergeben, Schritt 17; nur gültige Anfragen für Verknüpfungen, [AppShortcuts.pinRequest]): liest Name und Symbol im
     * Hintergrund, schließt dann alles und lässt einen Platz wählen. Tippen auf einen Platz nimmt die Anfrage an
     * ([place]); Zurück und alles andere, was das Platz-Wählen beendet, lehnt sie ab (sie verfällt). Name und Symbol
     * kommen hier aus der Anfrage und können bei einer gefälschten erfunden sein; abgelegt wird nur, was das System nach
     * dem Annehmen als angeheftet meldet ([acceptLater]).
     */
    fun startPinRequest(offer: PinOffer) {
        val info = offer.info
        pinRequestRead?.cancel()
        pinRequestRead = viewModelScope.launch {
            // Erst wenn Plätze und Verknüpfungen gelesen sind (Kaltstart über die Anfrage).
            _slots.filterNotNull().first()
            pinned.filterNotNull().first()
            val shortcut = withContext(Dispatchers.IO) { shortcutOf(info, label = pinnedLabel(info)) } ?: return@launch
            val tile = tileOf(shortcut, loaded.value.apps.associateBy { it.entry.key.userSerial })
            goHome()
            _placing.value = tile
            pinRequest = PinRequest(offer.request, tile)
        }
    }

    /** Beendet das Platz-Wählen; eine offene Anfrage einer anderen App verfällt (abgelehnt). */
    private fun stopPlacing() {
        _placing.value = null
        pinRequest = null
    }

    /**
     * Legt [tile] auf [slot] (Tippen beim Platz-Wählen oder Ziehen aus App-Menü oder Popup); ein belegter Platz wird ersetzt
     * ([HomeSlots.set]). Beendet das Platz-Wählen. Eine Verknüpfung aus dem Popup heftet Atrium im Hintergrund selbst an,
     * und gelingt das nicht, wird ihr Platz wieder leer ([pinLater]). Rückgabe `true`: [tile] liegt jetzt auf [slot] (die
     * Startseite darf es sofort zeigen). `false`: nichts abgelegt (Plätze nicht gelesen, Platz gibt es nicht) oder noch
     * nicht: Die Anfrage einer anderen App nimmt Atrium im Hintergrund an und legt erst ab, was das System danach als
     * angeheftet meldet ([acceptLater]); bis dahin zeigt der Platz, was vorher dort lag.
     */
    fun place(tile: HomeTile, slot: HomeSlot): Boolean {
        // Schritt 18: Eine App auf einem Ordner wandert in ihn; Verknüpfungen kommen nicht in Ordner, der Platz bleibt (beim
        // Platz-Wählen lässt sich ein anderer wählen).
        val folder = _slots.value?.get(slot) as? HomeItem.Folder
        if (folder != null && tile !is HomeTile.App) return false
        val request = pinRequest?.takeIf { it.tile == tile }
        stopPlacing()
        if (_slots.value == null || pinned.value == null || !slot.exists) return false
        if (request != null) {
            acceptLater(request, slot)
            return false
        }
        if (folder != null && tile is HomeTile.App) return addToHomeFolder(folder.id, tile.app.entry.key)
        if (tile is HomeTile.Shortcut) {
            val shortcut = tile.shortcut
            pinLater(setOf(shortcut.item))
            pinned.update { it?.plus(shortcut.item to shortcut) }
        }
        updateSlots { it.set(slot, tile.item) }
        return true
    }

    /**
     * Nimmt die Anfrage [request] einer anderen App an und legt ihre Verknüpfung auf [slot] (Review 17 R1, R2): Annehmen
     * und Nachlesen laufen auf `pinWork`, nacheinander mit dem An- und Abheften aus dem Popup, sodass kein `pinShortcuts`
     * desselben Pakets die eben angenommene Verknüpfung wieder abheftet. Abgelegt wird nur, was das System danach als
     * angeheftet meldet, mit Name und Symbol vom System; eine gefälschte Anfrage, die das Annehmen nur behauptet, legt
     * nichts ab. Sonst bleibt der Platz, wie er ist, und ein Hinweis erscheint.
     */
    private fun acceptLater(request: PinRequest, slot: HomeSlot) {
        val item = request.tile.shortcut.item
        viewModelScope.launch {
            val shortcut = withContext(pinWork) {
                appShortcuts.accept(request.request, item)?.let { info -> shortcutOf(info, label = pinnedLabel(info)) }
            }
            if (shortcut == null || shortcut.item != item || _slots.value == null) {
                _notices.trySend(Notice.SHORTCUT_NOT_PLACED)
                return@launch
            }
            pinned.update { it?.plus(item to shortcut) }
            updateSlots { it.set(slot, item) }
        }
    }

    /**
     * Heftet [items] im Hintergrund an (aus dem Popup auf einen Platz gelegt oder aus einer Sicherung eingespielt). Was das
     * System ablehnt oder danach nicht als angeheftet meldet ([AppShortcuts.pin]: App fehlt, Verknüpfung unbekannt), wird
     * auf jedem Platz wieder leer, und ein Hinweis erscheint (einer für alle, nur wenn noch ein Platz sie trug); danach
     * werden die Verknüpfungen neu gelesen.
     */
    private fun pinLater(items: Set<HomeItem.Shortcut>) {
        if (items.isEmpty()) return
        pinning += items
        viewModelScope.launch {
            val failed = withContext(pinWork) { items.filterNotTo(HashSet()) { appShortcuts.pin(it) } }
            pinning -= items
            val shown = _slots.value?.shortcuts.orEmpty().intersect(failed)
            if (shown.isNotEmpty()) {
                _notices.trySend(Notice.SHORTCUT_NOT_PLACED)
                updateSlots { slots -> slots.items.filterValues { it in shown }.keys.fold(slots, HomeSlots::clear) }
            }
            pinnedReads.trySend(Unit)
        }
    }

    /** Heftet [item] im Hintergrund ab, wenn es dann auf keinem Platz mehr liegt (etwa gleich zurückgelegt). */
    private fun unpinLater(item: HomeItem.Shortcut) {
        viewModelScope.launch(pinWork) {
            if (_slots.value?.shortcuts?.contains(item) != true) appShortcuts.unpin(item)
        }
    }

    /** Startet die Verknüpfung [shortcut] und schließt alles; `false`, wenn das System ablehnt. */
    fun startShortcut(shortcut: AppShortcut, bounds: Rect?): Boolean {
        val ok = appShortcuts.start(shortcut.info, bounds)
        if (ok) goHome()
        return ok
    }

    /**
     * Ändert die Plätze und schreibt sie; erst nachdem die Plätze gelesen sind, sonst ändert sich nichts. Verknüpfungen,
     * die danach auf keinem Platz mehr liegen, heftet Atrium ab ([HomeSlots.droppedShortcuts]).
     */
    private fun updateSlots(change: (HomeSlots) -> HomeSlots) {
        val current = _slots.value ?: return
        val folders = _folders.value
        val before = HomeLayout(current, folders ?: Folders.EMPTY)
        val next = change(current)
        // Schritt 18: Ein Ordner der Startseite besteht, solange ein Platz ihn trägt (ersetzt, aufgelöst, leer geworden);
        // vor dem Lesen der Ordner ändern sich nur die Plätze.
        commitHome(before, if (folders == null) HomeLayout(next, before.folders) else before.withSlots(next))
    }

    /**
     * Ändert Plätze und Ordner in einem Zug ([HomeLayout], Review 18 R1 und R3), erst nachdem beide gelesen sind (sonst
     * `false`, nichts ändert sich). [change] liefert den neuen Stand oder `null`, wenn der Übergang nicht geht. `true`, wenn
     * er ging.
     */
    private fun editHome(change: (HomeLayout) -> HomeLayout?): Boolean {
        val slots = _slots.value ?: return false
        val folders = _folders.value ?: return false
        val before = HomeLayout(slots, folders)
        commitHome(before, change(before) ?: return false)
        return true
    }

    /**
     * Übernimmt [next] nach [before] und schreibt, was sich geändert hat. Verknüpfungen, die danach auf keinem Platz mehr
     * liegen, heftet Atrium ab ([HomeSlots.droppedShortcuts]).
     */
    private fun commitHome(before: HomeLayout, next: HomeLayout) {
        if (next.folders != before.folders) {
            _folders.value = next.folders
            folderStore.write(next.folders)
        }
        if (next.slots != before.slots) {
            _slots.value = next.slots
            homeStore.write(next.slots)
            before.slots.droppedShortcuts(next.slots).forEach(::unpinLater)
        }
    }

    /**
     * Setzt die Plätze aus einer Sicherung (Abschnitt `home`) über [commitHome] wie jede Änderung (Code-Review):
     * Verknüpfungen, die danach auf keinem Platz mehr liegen, heftet Atrium ab; die, die vorher auf keinem Platz lagen, heftet
     * es an ([pinLater]), sonst fände das Lesen (`FLAG_MATCH_PINNED`) sie nie. Was sich nicht anheften lässt, wird leer, mit
     * einem Hinweis. Die Ordner bleiben, wie sie sind; die Regel zwischen Plätzen und Ordnern stellt [settleHome] nach allen
     * Abschnitten her (Review 18 R6).
     */
    private fun restoreSlots(restored: HomeSlots) {
        val before = HomeLayout(_slots.value ?: HomeSlots.EMPTY, _folders.value ?: Folders.EMPTY)
        commitHome(before, HomeLayout(restored, before.folders))
        pinLater(restored.shortcuts - before.slots.shortcuts)
    }

    /** Startet [app] und schließt das Menü; `false`, wenn das System ablehnt. */
    fun launch(app: InstalledApp, bounds: Rect?): Boolean {
        val ok = installed.launch(app, bounds)
        if (ok) goHome()
        return ok
    }

    fun showDetails(app: InstalledApp): Boolean = installed.showDetails(app)

    /**
     * Ordnet [app] dem Bereich [areaId] zu. Apps aus dem Arbeitsprofil bleiben in „Geschäftlich“. Steht sie in einem Ordner
     * eines anderen Bereichs, verlässt sie ihn (Schritt 18).
     */
    fun assignArea(app: InstalledApp, areaId: String) {
        if (app.entry.profile == ProfileKind.WORK) return
        _areas.update { it.assign(app.entry.key, areaId).areas }
        leaveForeignFolder(app)
    }

    /**
     * Legt den Bereich [name] an und ordnet [app] ihm zu. Bei ungültigem Namen (leer, zu lang, doppelt) der Grund;
     * dann ändert sich nichts.
     */
    fun createArea(app: InstalledApp, name: String): AreaError? {
        var error: AreaError? = null
        _areas.update { current ->
            val edit = current.create(name)
            error = edit.error
            val created = edit.created
            if (created == null || app.entry.profile == ProfileKind.WORK) edit.areas
            else edit.areas.assign(app.entry.key, created.id).areas
        }
        leaveForeignFolder(app)
        return error
    }

    // Schritt 18: Ordner im App-Menü und auf der Startseite (docs/architecture.md, „Ordner“).

    /**
     * Öffnet den Ordner [id] (Tippen auf ihn) als Fläche über dem Inhalt: einen Ordner im App-Menü nur bei offenem
     * App-Menü, einen der Startseite nur ohne andere Ebene darüber; nur wenn er etwas zeigt. Schließt offene Popups.
     */
    fun openFolder(id: String) {
        val folder = _folders.value?.find(id) ?: return
        val blocked = if (folder.inMenu) {
            !_menuOpen.value
        } else {
            _menuOpen.value || _hiddenOpen.value || _homeMenuOpen.value || _settingsOpen.value ||
                _pickerSlot.value != null || _placing.value != null
        }
        if (blocked || _iconPicker.value != null) return
        if (viewOf(folder, loaded.value.apps, _areas.value, _slots.value) == null) return
        _appPopup.value = null
        _slotMenu.value = null
        _openFolder.value = id
    }

    /** Schließt den offenen Ordner (Zurück, Tippen daneben) und das Popup einer seiner Apps; das App-Menü bleibt. */
    fun closeFolder() {
        if (_appPopup.value?.folder != null) _appPopup.value = null
        _openFolder.value = null
    }

    /**
     * „In Ordner …“ im Popup von [app]: legt sie in den Ordner [id] (aus einem anderen Ordner desselben Orts wandert sie
     * hinüber). Im App-Menü nur in einen Ordner ihres Bereichs. Aus dem Popup des Platzes [slot] wird der Platz dabei
     * leer, die App ist ja in den Ordner gewandert.
     */
    fun moveToFolder(app: InstalledApp, id: String, slot: HomeSlot?) {
        _appPopup.value = null
        _slotMenu.value = null
        val folder = _folders.value?.find(id) ?: return
        if (folder.inMenu && Folders.areaOf(folder, _areas.value) != menuAreaOf(app)) return
        editHome { it.moveToFolder(app.entry.key, id, slot) }
    }

    /** „Neuer Ordner …“ im Popup von [app] (im App-Menü oder auf dem Platz [slot]): öffnet den Dialog für den Namen. */
    fun openNewFolder(app: InstalledApp, slot: HomeSlot?) {
        _appPopup.value = null
        _slotMenu.value = null
        _folderDialog.value = FolderDialog.New(app, slot)
    }

    /**
     * Legt den Ordner [name] mit [app] an: im App-Menü in ihrem Bereich (sie verlässt ihren bisherigen Ordner dort), mit
     * [slot] auf diesem Platz der Startseite an ihrer Stelle. Bei ungültigem Namen der Grund, dann ändert sich nichts.
     * Liegt die App inzwischen nicht mehr auf [slot], ändert sich ebenfalls nichts (der Dialog schließt).
     */
    fun createFolder(app: InstalledApp, name: String, slot: HomeSlot?): FolderError? {
        var error: FolderError? = null
        editHome { layout ->
            val edit = layout.createFolder(app.entry.key, name, menuAreaOf(app), slot)
            error = edit.error
            edit.layout
        }
        return error
    }

    /**
     * „Aus Ordner entfernen“ bzw. aus dem Ordner gezogen: [app] verlässt den Ordner [id]. Im App-Menü steht sie danach
     * einzeln in ihrem Bereich, auf der Startseite ist sie nur noch dort, wo sie sonst liegt (wie in Nova). Wird der
     * Ordner leer, verschwindet er, auf der Startseite mit seinem Platz.
     */
    fun removeFromFolder(id: String, app: InstalledApp) {
        _appPopup.value = null
        editFolders { it.remove(id, app.entry.key) }
    }

    /** „Umbenennen …“ eines Ordners (langes Drücken auf ihn): öffnet den Dialog, vorbelegt mit seinem Namen. */
    fun openFolderRename(id: String) {
        _slotMenu.value = null
        val folder = _folders.value?.find(id) ?: return
        _folderDialog.value = FolderDialog.Rename(id, folder.name)
    }

    /** Benennt den Ordner [id] um; bei ungültigem Namen (oder Ordner inzwischen weg) der Grund, dann ändert sich nichts. */
    fun renameFolder(id: String, name: String): FolderError? =
        (editFolders { it.rename(id, name) } ?: return FolderError.UNKNOWN_FOLDER).error

    fun closeFolderDialog() {
        _folderDialog.value = null
    }

    /**
     * „Auflösen“: Der Ordner [id] verschwindet. Im App-Menü stehen seine Apps danach einzeln in ihrem Bereich; auf der
     * Startseite liegt die erste App, die es gibt, auf seinem Platz, die übrigen auf freien Plätzen ([HomeSlots.spread]),
     * was keinen Platz findet, bleibt nur im App-Menü.
     */
    fun dissolveFolder(id: String) {
        _slotMenu.value = null
        val present = loaded.value.apps.mapTo(HashSet()) { it.entry.key }
        editHome { it.dissolveFolder(id, present) }
    }

    /** Ziehen im offenen Ordner [id]: [app] rückt an die Stelle von [target] (dieser zur alten Stelle hin). */
    fun moveInFolder(id: String, app: InstalledApp, target: InstalledApp) {
        val folder = _folders.value?.find(id) ?: return
        val index = folder.apps.indexOf(target.entry.key)
        if (index < 0 || app.entry.key !in folder.apps || app == target) return
        editFolders { it.add(id, app.entry.key, index) }
    }

    /**
     * Ziehen auf der Startseite: die App auf [from] wandert in den Ordner auf [to], [from] wird leer. `false`, wenn sich
     * nichts änderte (Plätze oder Ordner nicht gelesen, auf [from] keine App, auf [to] kein Ordner, den es gibt).
     */
    fun moveIntoFolder(from: HomeSlot, to: HomeSlot): Boolean = editHome { it.moveIntoFolder(from, to) }

    /**
     * Ziehen auf der Startseite, über der App auf [to] kurz gehalten ([HomeDrag.FOLDER_HOLD_MILLIS]): Beide Apps kommen in
     * einen neuen Ordner auf [to] (Name „Ordner“), [from] wird leer. `false`, wenn sich nichts änderte (wie
     * [moveIntoFolder]).
     */
    fun mergeIntoFolder(from: HomeSlot, to: HomeSlot): Boolean =
        editHome { it.mergeIntoFolder(from, to, defaultFolderName()) }

    /**
     * Wie [place], aber über der App auf [slot] kurz gehalten (Ziehen aus App-Menü oder Ordner): Beide kommen in einen neuen
     * Ordner auf [slot], Plätze und Ordner in einem Zug: Leert das einen anderen Ordner, bleibt der neue trotzdem (Review 18
     * R1). Liegt dort keine andere App, legt es [tile] ab wie [place]. `false`, wenn nichts abgelegt wurde.
     */
    fun placeAsFolder(tile: HomeTile, slot: HomeSlot): Boolean {
        val target = _slots.value?.get(slot)
        if (tile !is HomeTile.App || !HomeDrag.makesFolder(tile.item, target)) return place(tile, slot)
        stopPlacing()
        return editHome { it.placeAsFolder(tile.app.entry.key, slot, defaultFolderName()) }
    }

    /**
     * Aus dem offenen Ordner [id] der Startseite auf den Platz [slot] gezogen: [app] liegt danach dort (auf einem Ordner in
     * ihm, mit [asFolder] wie [placeAsFolder]) und verlässt den Ordner, alles in einem Zug ([HomeLayout.takeOutOfFolder]).
     * Auf dem Platz des Ordners selbst ändert sich nichts.
     */
    fun takeOutOfFolder(id: String, app: InstalledApp, slot: HomeSlot, asFolder: Boolean): Boolean {
        stopPlacing()
        return editHome { it.takeOutOfFolder(id, app.entry.key, slot, asFolder, defaultFolderName()) }
    }

    /**
     * Legt [app] in den Ordner [id] der Startseite (auf seinen Platz gezogen oder dort abgelegt). `false`, wenn nichts
     * geschah (Ordner nicht gelesen oder unbekannt).
     */
    private fun addToHomeFolder(id: String, app: AppKey): Boolean =
        editFolders { it.add(id, app) }?.let { it.error == null } == true

    /** Name eines Ordners, der durch Ziehen entsteht. */
    private fun defaultFolderName(): String = getApplication<Application>().getString(R.string.folder_default_name)

    /** Bereich, in dem [app] im App-Menü steht (Apps des Arbeitsprofils in „Geschäftlich“). */
    private fun menuAreaOf(app: InstalledApp): String =
        if (app.entry.profile == ProfileKind.WORK) Areas.WORK_ID else _areas.value.areaOf(app.entry.key).id

    /** Steht [app] im App-Menü in einem Ordner, der nicht (mehr) in ihrem Bereich steht, verlässt sie ihn. */
    private fun leaveForeignFolder(app: InstalledApp) {
        val folder = _folders.value?.menuFolderOf(app.entry.key) ?: return
        if (Folders.areaOf(folder, _areas.value) != menuAreaOf(app)) editFolders { it.remove(folder.id, app.entry.key) }
    }

    /**
     * Ändert die Ordner und schreibt sie, erst nachdem sie gelesen sind (sonst `null`, nichts ändert sich); bei einem
     * Fehler bleibt alles, wie es ist.
     */
    private fun editFolders(change: (Folders) -> FolderEdit): FolderEdit? {
        val current = _folders.value ?: return null
        val edit = change(current)
        if (edit.error != null || edit.folders == current) return edit
        val slots = _slots.value
        val before = HomeLayout(slots ?: HomeSlots.EMPTY, current)
        // Ein Platz, dessen Ordner es danach nicht mehr gibt (leer geworden), wird leer; vor dem Lesen der Plätze ändern sich
        // nur die Ordner.
        commitHome(before, if (slots == null) HomeLayout(before.slots, edit.folders) else before.withFolders(edit.folders))
        return edit
    }

    /**
     * Stellt nach dem Einspielen einer Sicherung die Regel zwischen Plätzen und Ordnern her ([HomeLayout.settled], Review
     * 18 R6): Beide Abschnitte setzen ihren Stand unverändert, erst danach wird ein Platz ohne Ordner leer und ein Ordner
     * der Startseite ohne Platz verschwindet, auch wenn die Sicherung keinen lesbaren Abschnitt `folders` hat. Ebenso
     * beim Start, sobald Plätze und Ordner gelesen sind (etwa Ordner unlesbar, [FolderStore.read]).
     */
    private fun settleHome() {
        editHome { it.settled() }
    }

    /** Versteckt [app]: fehlt danach im App-Menü und in der Suche, steht in den versteckten Apps. */
    fun hide(app: InstalledApp) = _areas.update { it.hide(app.entry.key) }

    /** Zeigt [app] wieder im App-Menü, in seinem bisherigen Bereich. */
    fun unhide(app: InstalledApp) = _areas.update { it.show(app.entry.key) }

    /** Legt den Bereich [name] an (Einstellungen, ohne App); bei ungültigem Namen der Grund, dann ändert sich nichts. */
    fun addArea(name: String): AreaError? = editAreas { it.create(name) }

    /** Benennt den Bereich [id] um (auch „Apps“ und „Geschäftlich“); bei ungültigem Namen der Grund. */
    fun renameArea(id: String, name: String): AreaError? = editAreas { it.rename(id, name) }

    /** Löscht den Bereich [id]; seine Apps stehen danach im Standardbereich. „Apps“ und „Geschäftlich“ bleiben. */
    fun deleteArea(id: String) {
        editAreas { it.delete(id) }
    }

    /**
     * Verschiebt den Bereich [id] um [steps] Plätze unter den gezeigten Bereichen [shown] ([Areas.moveAmong]): Ziehen in
     * den Einstellungen, „Nach vorn“/„Nach hinten“ im App-Menü, Aktionen der Bedienungshilfen. `false`, wenn es nicht ging.
     */
    fun moveArea(id: String, shown: List<String>, steps: Int): Boolean = editAreas { it.moveAmong(id, shown, steps) } == null

    /** „Symbol entfernen“: Der Bereich [id] zeigt wieder sein Kürzel. */
    fun clearAreaIcon(id: String) {
        editAreas { it.setIcon(id, null) }
    }

    /**
     * „Symbol …“: öffnet die Symbol-Auswahl für den Bereich [id] und liest dafür im Hintergrund die Zeichnungen des Packs
     * (nur im Speicher, beim Schließen vergessen). Ohne Pack bietet sie Lucide- und App-Symbole. Vor dem Lesen der Bereiche
     * ([areasReady]) öffnet sie nicht; die Oberfläche bietet „Symbol …“ dann ohnehin nicht an.
     */
    fun openIconPicker(id: String) {
        if (!_areasReady.value || _areas.value.find(id) == null) return
        startIconPicker(IconTarget.Area(id))
    }

    /**
     * Öffnet die Symbol-Auswahl für [target] und liest die Zeichnungen des Packs (siehe [openIconPicker]), beim ersten Mal
     * auch die Lucide-Symbole.
     */
    private fun startIconPicker(target: IconTarget) {
        iconQuery = ""
        _iconPicker.value = target
        val pack = icons.packName()
        packDrawables.value = PackDrawables(pack, if (pack == null) IconChoice.Index.EMPTY else null)
        packDrawablesRead?.cancel()
        if (lucide.value == null && lucideRead?.isActive != true) {
            // Nicht beim Schließen abgebrochen: Die Datei gehört zur App, liest sich schnell und bleibt ohnehin im Speicher.
            lucideRead = viewModelScope.launch {
                lucide.value = withContext(Dispatchers.IO) { LucideIcons.catalog(getApplication()) }
            }
        }
        if (pack == null) return
        packDrawablesRead = viewModelScope.launch {
            // Schließen bricht das Lesen ab (auch mitten in der Datei); was dann noch ankommt, zählt nicht.
            val read = withContext(Dispatchers.IO) { icons.drawables() }
            if (_iconPicker.value != null) packDrawables.value = read
        }
    }

    /** Schließt die Symbol-Auswahl ohne Änderung, bricht das Lesen ab und vergisst die Zeichnungen des Packs. */
    fun closeIconPicker() {
        _iconPicker.value = null
        packDrawablesRead?.cancel()
        packDrawablesRead = null
        packDrawables.value = null
    }

    /**
     * Setzt [icon] als Symbol des Bereichs oder der App der offenen Auswahl (nur ein Verweis; `null` bei einer App:
     * „Originalsymbol“) und schließt sie. Bei einem Fehler (zu viele eigene Namen und Symbole) der Grund, dann ändert sich
     * nichts.
     */
    fun chooseIcon(icon: AreaIcon?): AppOverrideError? {
        val target = _iconPicker.value ?: return null
        closeIconPicker()
        return when (target) {
            is IconTarget.Area -> {
                editAreas { it.setIcon(target.id, icon) }
                null
            }
            // Inzwischen verschwunden: nichts für eine App speichern, die es nicht gibt.
            is IconTarget.App -> if (loaded.value.apps.none { it.entry.key == target.key }) null else editOverrides { it.setIcon(target.key, icon) }
        }
    }

    // Schritt 20: eigener Name und eigenes Symbol je App (docs/architecture.md, „Apps“ und „Symbole“).

    /** „Umbenennen …“ im Menü einer App: öffnet den Dialog „App umbenennen“. */
    fun openAppRename(app: InstalledApp) {
        if (overrides.value == null) return
        _appRename.value = app.entry.key
    }

    fun closeAppRename() {
        _appRename.value = null
    }

    /**
     * Gibt [app] den Namen [name] ([AppOverrides.rename]); leer oder der Name aus dem System setzt zurück. Gilt sofort überall
     * und wird gespeichert. Bei einem Fehler (zu lang, zu viele Einträge) der Grund, dann ändert sich nichts.
     */
    fun renameApp(app: InstalledApp, name: String): AppOverrideError? = editOverrides { it.rename(app.entry, name) }

    /** „Symbol ändern …“ im Menü einer App: öffnet die Symbol-Auswahl für [app], „Originalsymbol“ als erste Wahl. */
    fun openAppIconPicker(app: InstalledApp) {
        if (overrides.value == null) return
        startIconPicker(IconTarget.App(app.entry.key))
    }

    /**
     * Ändert die eigenen Namen und Symbole und schreibt sie, erst nachdem sie gelesen sind (vorher zeigt das Menü keine App,
     * also kommt keine Änderung); Rückgabe: der Grund, wenn [change] abgewiesen hat.
     */
    private fun editOverrides(change: (AppOverrides) -> AppOverrideEdit): AppOverrideError? {
        val current = overrides.value ?: return null
        val edit = change(current)
        if (edit.overrides != current) {
            overrides.value = edit.overrides
            overrideStore.write(edit.overrides)
        }
        return edit.error
    }

    /**
     * Nach jedem vollständigen Laden von [apps]: Einträge verschwundener Apps fallen weg ([AppOverrides.sweep], nur aus
     * gelesenen Profilen und nach einer Frist), sobald die eigenen Namen und Symbole gelesen sind.
     */
    private suspend fun sweepOverrides(apps: List<InstalledApp>) {
        overrides.filterNotNull().first()
        sweepMissing(apps.map { it.entry.key })
    }

    /**
     * [AppOverrides.sweep] mit [present] (Apps der zuletzt geladenen Liste); nur auf dem Main-Thread. Fehlt eine App noch
     * nicht lange genug, räumt es nach der Frist mit der dann zuletzt geladenen Liste noch einmal auf (ohne neu zu laden),
     * damit ihr Eintrag nicht bis zur nächsten Änderung an den Apps liegen bleibt. Kommt sie vorher zurück, lädt die
     * Meldung des Systems die Liste neu und räumt dabei auf.
     */
    private fun sweepMissing(present: List<AppKey>) {
        val current = overrides.value ?: return
        overridesSeen += present
        val sweep = current.sweep(present, overridesMissing, SystemClock.elapsedRealtime(), overridesSeen)
        overridesMissing = sweep.missingSince
        if (sweep.overrides != current) {
            overrides.value = sweep.overrides
            overrideStore.write(sweep.overrides)
        }
        overridesRecheck?.cancel()
        overridesRecheck = if (sweep.missingSince.isEmpty()) {
            null
        } else {
            viewModelScope.launch {
                delay(AppOverrides.MISSING_GRACE_MILLIS)
                overridesRecheck = null
                sweepMissing(installedApps.value.apps.map { it.entry.key })
            }
        }
    }

    /**
     * Ändert die Bereiche, erst nachdem sie gelesen sind (vorher überschriebe das Lesen die Änderung); Rückgabe: der Grund,
     * wenn [change] abgewiesen hat, sonst `null`. Vorher bietet die Oberfläche keine dieser Aktionen an (Einstellungen
     * zeigen die Bereiche erst mit [areasReady], das App-Menü hat bis dahin keine Apps und damit keine Kopfzeilen); kommt
     * doch eine, ändert sich nichts.
     */
    private fun editAreas(change: (Areas) -> AreaEdit): AreaError? {
        if (!_areasReady.value) return AreaError.UNKNOWN_AREA
        var error: AreaError? = null
        _areas.update { current ->
            val edit = change(current)
            error = edit.error
            edit.areas
        }
        return error
    }

    /** IDs der Kalender des Geräts für das Einspielen einer Sicherung; `null`, wenn sie sich nicht lesen lassen. */
    private suspend fun deviceCalendarIds(): Set<Long>? {
        if (!calendar.hasPermission()) return null
        return try {
            withContext(Dispatchers.IO) { calendar.calendars().mapTo(HashSet()) { it.id } }
        } catch (e: CancellationException) {
            throw e
        } catch (e: RuntimeException) {
            // Auch SecurityException (Berechtigung gerade entzogen); nur die Art loggen, wie beim Lesen der Termine.
            Log.w(TAG, "Kalender für die Sicherung nicht lesbar: ${e.javaClass.name}")
            null
        }
    }

    override fun onCleared() {
        // Eine Änderung kurz vor dem Schließen, die der Sammler nicht mehr abgeholt hat, noch schreiben; die Sperre im
        // Speicher reiht sie hinter ein laufendes Schreiben.
        val last = _areas.value
        val given = handedOver
        if (given != null && given != last) areaStore.writeDetached(last)
        stopWatching()
        stopWatchingShortcuts()
        reloads.close()
        pinnedReads.close()
        _notices.close()
        calendarReads.close()
        calendarListReads.close()
    }

    private companion object {
        const val TAG = "Atrium"

        /** Jetzt in [zone], auf die Minute: Uhrzeit jedes Mal neu vom System, nichts zwischengespeichert. */
        fun currentMinute(zone: ZoneId): ZonedDateTime = ZonedDateTime.now(zone).truncatedTo(ChronoUnit.MINUTES)

        /**
         * Löst [slots] auf: Apps gegen [apps], Verknüpfungen gegen [pinned], Ordner (Schritt 18) gegen [folders] mit den
         * Apps, die es gibt; was fehlt (auch ein Ordner ohne eine App, die es gibt), zeigt der Platz leer.
         */
        fun resolveHome(
            slots: HomeSlots,
            apps: List<InstalledApp>,
            pinned: Map<HomeItem.Shortcut, AppShortcut>,
            folders: Folders,
        ): HomeApps<HomeTile> {
            val byKey = apps.associateBy { it.entry.key }
            val bySerial by lazy(LazyThreadSafetyMode.NONE) { apps.associateBy { it.entry.key.userSerial } }
            return slots.resolve { item ->
                when (item) {
                    is HomeItem.App -> byKey[item.key]?.let(HomeTile::App)
                    is HomeItem.Shortcut -> pinned[item]?.let { tileOf(it, bySerial) }
                    is HomeItem.Folder -> folders.find(item.id)?.takeIf { !it.inMenu }?.let { folder ->
                        folder.apps.mapNotNull(byKey::get).takeIf { it.isNotEmpty() }?.let { HomeTile.Folder(folder, it) }
                    }
                }
            }
        }

        /**
         * Offener Ordner [folder] mit den Apps, die er zeigt ([Folders.shown]); auf der Startseite mit seinem Platz in
         * [slots]. `null`, wenn er nichts zeigt oder (Startseite) auf keinem Platz liegt.
         */
        fun viewOf(folder: AppFolder, apps: List<InstalledApp>, areas: Areas, slots: HomeSlots?): FolderView? {
            val slot = if (folder.inMenu) null else slots?.slotOf(folder.id) ?: return null
            val shown = Folders.shown(folder, apps, areas) { it.entry }
            return if (shown.isEmpty()) null else FolderView(folder, shown, slot)
        }

        /** [shortcut] als Inhalt eines Platzes; Profil und Pause wie bei den Apps desselben Profils ([bySerial]). */
        fun tileOf(shortcut: AppShortcut, bySerial: Map<Long, InstalledApp>): HomeTile.Shortcut {
            val app = bySerial[shortcut.item.userSerial]
            return HomeTile.Shortcut(shortcut, app?.entry?.profile ?: ProfileKind.MAIN, app?.paused == true)
        }
    }
}

/** Hinweis des ViewModels, den die Oberfläche als Toast zeigt ([LauncherViewModel.notices]). */
enum class Notice {
    /** Eine Verknüpfung ließ sich nicht auf die Startseite legen (Schritt 17). */
    SHORTCUT_NOT_PLACED,
}

/**
 * Inhalt der Symbol-Auswahl eines Bereichs (Schritt 14) oder einer App (Schritt 20).
 *
 * @property pack Paket des Icon-Packs, aus dem [drawables] stammen; `null` ohne Pack
 * @property packOffered die Auswahl bietet Zeichnungen des Packs an (Pack geladen, Liste nicht leer oder noch nicht gelesen)
 * @property drawables Zeichnungen des Packs, gefiltert; `null`, solange sie gelesen werden
 * @property lucide Lucide-Symbole (Schritt 22), gefiltert; `null`, solange die Datei gelesen wird
 * @property apps Apps (ohne versteckte), alphabetisch oder nach Güte der Suche
 */
data class IconChoices(
    val pack: String?,
    val packOffered: Boolean,
    val drawables: List<String>?,
    val lucide: List<LucideSymbol>?,
    val apps: List<InstalledApp>,
) {
    companion object {
        /** Auswahl zu: nichts. */
        val CLOSED =
            IconChoices(pack = null, packOffered = false, drawables = emptyList(), lucide = emptyList(), apps = emptyList())
    }
}

/**
 * Wofür die Symbol-Auswahl offen ist: ein Bereich (Schritt 14) oder eine App (Schritt 20).
 *
 * @property key eindeutig je Bereich bzw. App; für ein anderes Ziel beginnt die Auswahl wieder vorn
 * @property name Name im Titel: der des Bereichs bzw. der angezeigte Name der App
 * @property current gewähltes Symbol (hell hinterlegt); `null` ohne eigenes
 * @property original nur bei Apps: die App mit ihrem normalen Symbol für die erste Wahl „Originalsymbol“
 */
data class IconPickerTarget(val key: String, val name: String, val current: AreaIcon?, val original: InstalledApp?) {
    /**
     * [icon] ist das gewählte Symbol (hell hinterlegt). Bei einer App ohne eigenes Symbol gilt auch ihr eigenes Symbol im
     * Reiter „Apps“ als gewählt, wie „Originalsymbol“: Beide Wahlen bedeuten dasselbe ([AppOverrides.setIcon]).
     */
    fun isCurrent(icon: AreaIcon): Boolean =
        icon == current || (current == null && original != null && icon == AreaIcon.App(original.entry.key))
}
