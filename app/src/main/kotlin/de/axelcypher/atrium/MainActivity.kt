package de.axelcypher.atrium

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import de.axelcypher.atrium.apps.AppShortcut
import de.axelcypher.atrium.apps.HomeTile
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.backup.BackupNotice
import de.axelcypher.atrium.calendar.CalendarEvent
import de.axelcypher.atrium.calendar.CalendarSource
import de.axelcypher.atrium.clock.ClockSource
import de.axelcypher.atrium.core.AgendaOptions
import de.axelcypher.atrium.core.AreaError
import de.axelcypher.atrium.core.AreaIcon
import de.axelcypher.atrium.core.AreaSection
import de.axelcypher.atrium.core.FolderError
import de.axelcypher.atrium.core.GestureRoute
import de.axelcypher.atrium.core.GestureSettings
import de.axelcypher.atrium.core.GestureWay
import de.axelcypher.atrium.core.HomeGesture
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.MenuBackdrop
import de.axelcypher.atrium.core.MenuLayout
import de.axelcypher.atrium.core.PixelSize
import de.axelcypher.atrium.core.WallpaperCrop
import de.axelcypher.atrium.gestures.GestureBridge
import de.axelcypher.atrium.gestures.NotificationPanel
import de.axelcypher.atrium.media.MediaSource
import de.axelcypher.atrium.media.NowPlaying
import de.axelcypher.atrium.notifications.NotificationAccess
import de.axelcypher.atrium.ui.AtriumTheme
import de.axelcypher.atrium.ui.Gestures
import de.axelcypher.atrium.ui.LauncherActions
import de.axelcypher.atrium.ui.LauncherScreen
import de.axelcypher.atrium.ui.LauncherState
import de.axelcypher.atrium.update.AtriumUpdates
import de.axelcypher.atrium.wallpaper.WallpaperNotice
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Einzige Activity: der Startbildschirm (Kategorie HOME). Oberfläche in [LauncherScreen]. */
class MainActivity : ComponentActivity() {
    private val model: LauncherViewModel by viewModels()

    // Uhr der Startseite: Broadcasts nur zwischen onStart und onStop.
    private val clock by lazy { ClockSource(this) { zone -> model.refreshClock(zone) } }

    // Änderungen im Kalender: nur zwischen onStart und onStop und nur mit Berechtigung.
    private val calendarChanges by lazy { CalendarSource(this) { model.refreshCalendar() } }

    // Mediensitzungen der Musik-Karte: nur zwischen onStart und onStop und nur mit Benachrichtigungs-Zugriff.
    private val media by lazy { MediaSource(this) { model.setNowPlaying(it) } }

    /** Antwort auf die Frage nach `READ_CALENDAR` (nur auf Tippen auf „Kalender freigeben“, [LauncherActions.allowCalendar]). */
    private val calendarPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) calendarChanges.start()
        model.refreshCalendar()
    }

    /** Ort der Sicherung, vom Nutzer angelegt (Schritt 13, „Sichern …“); ohne Wahl nichts. */
    private val backupTarget = registerForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_TYPE)) { uri ->
        if (uri != null) model.backups.save(uri)
    }

    /** Gewählte Sicherung (Schritt 13, „Wiederherstellen …“); ohne Wahl nichts. */
    private val backupSource = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) model.backups.open(uri)
    }

    /** Im Photo Picker gewähltes Hintergrundbild (Schritt 21, „Hintergrundbild wählen …“, ohne Berechtigung); ohne Wahl nichts. */
    private val wallpaperSource = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) model.wallpaper.choose(uri, naturalScreenSize())
    }

    private val actions = object : LauncherActions {
        override fun openMenu() = model.openMenu()
        override fun openHomeMenu() = model.openHomeMenu()
        override fun closeHomeMenu() = model.closeHomeMenu()
        override fun goHome() = model.goHome()
        override fun setQuery(value: String) {
            model.query = value
        }

        override fun launch(app: InstalledApp, bounds: Rect?) {
            if (!model.launch(app, bounds)) toast(getString(R.string.launch_failed, app.entry.label))
        }

        override fun launchBestMatch() {
            model.bestMatch()?.let { launch(it, null) }
        }

        override fun showDetails(app: InstalledApp) {
            if (!model.showDetails(app)) toast(getString(R.string.launch_failed, app.entry.label))
        }

        override fun changeWallpaper() =
            startSafely(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), getString(R.string.home_menu_wallpaper)))

        override fun chooseHomeApp() = startSafely(Intent(Settings.ACTION_HOME_SETTINGS))

        override fun openHidden() = model.openHidden()
        override fun assignArea(app: InstalledApp, areaId: String) = model.assignArea(app, areaId)
        override fun createArea(app: InstalledApp, name: String): AreaError? = model.createArea(app, name)
        override fun hide(app: InstalledApp) = model.hide(app)
        override fun unhide(app: InstalledApp) = model.unhide(app)
        override fun setLayout(layout: MenuLayout) = model.setLayout(layout)
        override fun setMenuBackdrop(backdrop: MenuBackdrop) = model.setMenuBackdrop(backdrop)
        override fun chooseWallpaper() = launchSafely {
            wallpaperSource.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        override fun toggleArea(key: String, sections: List<AreaSection<*>>) = model.toggleArea(key, sections)
        override fun openSettings() = model.openSettings()
        override fun setAgendaOptions(options: AgendaOptions) = model.setAgendaOptions(options)
        override fun toggleCalendar(id: Long) = model.toggleCalendar(id)
        override fun followCalendarApp() = model.followCalendarApp()
        override fun selectArea(key: String) = model.selectArea(key)
        override fun addArea(name: String): AreaError? = model.addArea(name)
        override fun renameArea(id: String, name: String): AreaError? = model.renameArea(id, name)
        override fun deleteArea(id: String) = model.deleteArea(id)
        override fun moveArea(id: String, shown: List<String>, steps: Int): Boolean = model.moveArea(id, shown, steps)
        override fun clearAreaIcon(id: String) = model.clearAreaIcon(id)
        override fun openIconPicker(id: String) = model.openIconPicker(id)
        override fun closeIconPicker() = model.closeIconPicker()
        override fun setIconQuery(value: String) {
            model.iconQuery = value
        }
        override fun chooseIcon(icon: AreaIcon?) {
            if (model.chooseIcon(icon) != null) toast(getString(R.string.app_overrides_full))
        }

        override fun openAppRename(app: InstalledApp) = model.openAppRename(app)
        override fun closeAppRename() = model.closeAppRename()
        override fun renameApp(app: InstalledApp, name: String) = model.renameApp(app, name)
        override fun openAppIconPicker(app: InstalledApp) = model.openAppIconPicker(app)
        override fun openSlotMenu(slot: HomeSlot) = model.openSlotMenu(slot)
        override fun closeSlotMenu() = model.closeSlotMenu()
        override fun openPicker(slot: HomeSlot) = model.openPicker(slot)
        override fun setPickerQuery(value: String) {
            model.pickerQuery = value
        }

        override fun pick(app: InstalledApp) = model.pick(app)
        override fun pickBestMatch() = model.pickBestMatch()
        override fun clearSlot(slot: HomeSlot) = model.clearSlot(slot)
        override fun moveSlot(from: HomeSlot, to: HomeSlot) = model.moveSlot(from, to)
        override fun openAppPopup(app: InstalledApp, anchor: androidx.compose.ui.geometry.Rect) = model.openAppPopup(app, anchor)
        override fun closeAppPopup() = model.closeAppPopup()
        override fun startPlacing(tile: HomeTile) = model.startPlacing(tile)
        override fun place(tile: HomeTile, slot: HomeSlot): Boolean = model.place(tile, slot)

        // Schritt 18: Ordner.
        override fun openFolder(id: String) = model.openFolder(id)
        override fun closeFolder() = model.closeFolder()
        override fun moveToFolder(app: InstalledApp, id: String, slot: HomeSlot?) = model.moveToFolder(app, id, slot)
        override fun openNewFolder(app: InstalledApp, slot: HomeSlot?) = model.openNewFolder(app, slot)
        override fun createFolder(app: InstalledApp, name: String, slot: HomeSlot?): FolderError? =
            model.createFolder(app, name, slot)
        override fun removeFromFolder(id: String, app: InstalledApp) = model.removeFromFolder(id, app)
        override fun openFolderRename(id: String) = model.openFolderRename(id)
        override fun renameFolder(id: String, name: String): FolderError? = model.renameFolder(id, name)
        override fun closeFolderDialog() = model.closeFolderDialog()
        override fun dissolveFolder(id: String) = model.dissolveFolder(id)
        override fun moveInFolder(id: String, app: InstalledApp, target: InstalledApp) = model.moveInFolder(id, app, target)
        override fun moveIntoFolder(from: HomeSlot, to: HomeSlot): Boolean = model.moveIntoFolder(from, to)
        override fun mergeIntoFolder(from: HomeSlot, to: HomeSlot): Boolean = model.mergeIntoFolder(from, to)
        override fun placeAsFolder(tile: HomeTile, slot: HomeSlot): Boolean = model.placeAsFolder(tile, slot)
        override fun takeOutOfFolder(id: String, app: InstalledApp, slot: HomeSlot, asFolder: Boolean): Boolean =
            model.takeOutOfFolder(id, app, slot, asFolder)

        override fun startShortcut(shortcut: AppShortcut, bounds: Rect?) {
            if (!model.startShortcut(shortcut, bounds)) toast(getString(R.string.shortcut_failed))
        }

        /**
         * „Deinstallieren“ (Schritt 16): der Dialog des Systems für das Paket im Profil der App (`EXTRA_USER`, auch im
         * Arbeitsprofil), wie in Launcher3 in eigener Aufgabe. Bestätigt der Nutzer, lädt die Liste über die Meldung von
         * `LauncherApps` neu.
         */
        override fun uninstall(app: InstalledApp) {
            val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.component.packageName, null))
                .putExtra(Intent.EXTRA_USER, app.user)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
            startSafely(intent)
        }

        /**
         * Fragt nach `READ_CALENDAR`. Hat Atrium schon einmal gefragt und erwartet das System keine Begründung, sind weitere
         * Nachfragen gesperrt (zweimal abgelehnt) oder der erste Dialog wurde weggewischt: dann die App-Info von Atrium,
         * dort lässt sich die Berechtigung erteilen. So öffnet sich die App-Info nie ungefragt nach einer Antwort.
         */
        override fun allowCalendar() {
            val prefs = getSharedPreferences(PREFS_SETTINGS, MODE_PRIVATE)
            val asked = prefs.getBoolean(KEY_CALENDAR_ASKED, false)
            if (asked && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
                startSafely(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
            } else {
                prefs.edit { putBoolean(KEY_CALENDAR_ASKED, true) }
                calendarPermission.launch(Manifest.permission.READ_CALENDAR)
            }
        }

        /**
         * „Benachrichtigungen freigeben“: die Einstellung des Zugriffs für Atrium, gibt es die nicht, die Liste aller
         * Dienste mit Zugriff. Ob er erteilt ist, bestimmt das nächste `onStart`.
         */
        override fun allowNotifications() {
            val activity = this@MainActivity
            try {
                startActivity(NotificationAccess.detailSettings(activity))
            } catch (_: ActivityNotFoundException) {
                startSafely(NotificationAccess.listSettings())
            } catch (_: SecurityException) {
                startSafely(NotificationAccess.listSettings())
            }
        }

        override fun togglePlayback(shown: NowPlaying) = media.togglePlayback(shown.session)

        override fun openNowPlaying(shown: NowPlaying) {
            // Wie beim Start einer App: Gelingt es, schließt das App-Menü, sonst eine kurze Meldung.
            if (media.open(this@MainActivity, shown.session)) {
                model.goHome()
            } else {
                toast(getString(R.string.launch_failed, shown.appName))
            }
        }

        /**
         * „Update auf … installieren“ (Schritt 11): fehlt die Freigabe „Unbekannte Apps installieren“, deren Einstellung
         * mit kurzem Hinweis; verlangt Android eine Bestätigung, deren Dialog; sonst startet die Installation.
         */
        override fun installUpdate() {
            AtriumUpdates.onUserInstall(this@MainActivity)?.let(::openUpdateIntent)
        }

        override fun openEvent(event: CalendarEvent) {
            // Mit URL (Schritt 23) öffnet sie der Browser bzw. eine passende App, nur Ziele für Links aus dem Web
            // (CATEGORY_BROWSABLE); Atrium ruft sie nie selbst ab. Beides in eigener Aufgabe, nicht in der des
            // Startbildschirms.
            event.url?.let { url ->
                val link = Intent(Intent.ACTION_VIEW, url.toUri())
                    .addCategory(Intent.CATEGORY_BROWSABLE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startSafely(link, getString(R.string.event_link_failed))
                return
            }
            val intent = Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.eventId))
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.beginMillis)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endMillis)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startSafely(intent, getString(R.string.event_open_failed))
        }

        override fun openClock() {
            // Wecker der Uhr-App, wie beim Termin in eigener Aufgabe. Ohne SET_ALARM lehnt die Uhr-App von Android ab.
            val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startSafely(intent, getString(R.string.clock_open_failed))
        }

        /**
         * Geste der Startseite (Schritt 19): Die Wege und ihre Reihenfolge bestimmt [GestureRoute] (`core`); hier werden
         * sie versucht. Bis die Schalter gelesen sind, wirkt keine Geste.
         */
        override fun runGesture(gesture: HomeGesture) {
            val settings = model.storedGestureSettings ?: return
            GestureRoute.perform(gesture, settings, GestureBridge.connected.value) { way ->
                when (way) {
                    GestureWay.SERVICE -> GestureBridge.perform(gesture)
                    GestureWay.STATUS_BAR -> NotificationPanel.expand(this@MainActivity)
                    GestureWay.HINT -> true.also { model.showGestureHint(gesture) }
                    GestureWay.FAILED -> true.also {
                        val failed = when (gesture) {
                            HomeGesture.SWIPE_DOWN -> R.string.gesture_notifications_failed
                            HomeGesture.DOUBLE_TAP -> R.string.gesture_lock_failed
                        }
                        toast(getString(failed))
                    }
                }
            }
        }

        override fun setGestureSettings(settings: GestureSettings) = model.setGestureSettings(settings)
        override fun openGestureService() = startSafely(GestureBridge.settingsIntent())
        override fun closeGestureHint() = model.closeGestureHint()

        // Sicherung (Schritt 13): Vorschlag atrium-JJJJ-MM-TT.json; ohne Dateiauswahl des Systems eine kurze Meldung.
        override fun saveBackup() = launchSafely { backupTarget.launch("atrium-${LocalDate.now()}.json") }
        override fun restoreBackup() = launchSafely { backupSource.launch(BACKUP_OPEN_TYPES) }
        override fun confirmRestore() = model.backups.confirm()
        override fun closeBackupDialog() = model.backups.close()
    }

    /** Öffnet die Einstellung „Unbekannte Apps installieren“ (mit Hinweis, danach noch einmal zu tippen) oder den Dialog. */
    private fun openUpdateIntent(intent: Intent) {
        if (intent.action == Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES) toast(getString(R.string.update_allow))
        startSafely(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Helle Symbole in Status- und Navigationsleiste: Das Hintergrundbild ist meist dunkel (docs/design.md).
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Zurück auf dem leeren Startbildschirm darf die Activity nicht beenden; offene Menüs schließen
        // die BackHandler in LauncherScreen, die Vorrang haben.
        onBackPressedDispatcher.addCallback(this) { model.goHome() }
        val versionLabel = getString(R.string.version_label, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
        // Was nach einem Tippen auf „Update …“ später kommt (Bestätigungsdialog von Android, Einstellung nach einem neuen
        // Download): AtriumUpdates stellt es nur bereit, solange Atrium vorn ist; geöffnet wird es nur im Zustand STARTED.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AtriumUpdates.launchRequest.filterNotNull().collect { intent ->
                    AtriumUpdates.consumeLaunch(intent)
                    openUpdateIntent(intent)
                }
            }
        }
        // Hinweise des ViewModels (Schritt 17: Verknüpfung nicht ablegbar), nur solange Atrium zu sehen ist.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.notices.collect { notice ->
                    when (notice) {
                        Notice.SHORTCUT_NOT_PLACED -> toast(getString(R.string.shortcut_place_failed))
                    }
                }
            }
        }
        // Anfrage einer anderen App, eine Verknüpfung abzulegen (Schritt 17), als Startgrund: nur beim ersten Aufbau, nicht
        // nach einem Neuaufbau mit demselben Intent.
        if (savedInstanceState == null) placeShortcutFrom(intent)
        // Schritt 21: Ließ sich das gewählte Hintergrundbild nicht setzen, eine kurze Meldung, sobald Atrium zu sehen ist.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.wallpaper.notices.collect { notice ->
                    when (notice) {
                        WallpaperNotice.NOT_SET -> toast(getString(R.string.wallpaper_not_set))
                    }
                }
            }
        }
        // Meldungen der Sicherung (Schritt 13) erst, wenn Atrium zu sehen ist (nach der Dateiauswahl des Systems).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.backups.notices.collect { notice ->
                    toast(
                        getString(
                            when (notice) {
                                BackupNotice.SAVED -> R.string.backup_saved
                                BackupNotice.RESTORED -> R.string.backup_restored
                                BackupNotice.BUSY -> R.string.backup_busy
                            },
                        ),
                    )
                }
            }
        }
        setContent {
            val menu by model.menu.collectAsStateWithLifecycle()
            val areas by model.areas.collectAsStateWithLifecycle()
            val layout by model.layout.collectAsStateWithLifecycle()
            val openAreas by model.openAreas.collectAsStateWithLifecycle()
            val railSelection by model.railSelection.collectAsStateWithLifecycle()
            val hiddenApps by model.hiddenApps.collectAsStateWithLifecycle()
            val menuOpen by model.menuOpen.collectAsStateWithLifecycle()
            val homeMenuOpen by model.homeMenuOpen.collectAsStateWithLifecycle()
            val hiddenOpen by model.hiddenOpen.collectAsStateWithLifecycle()
            val settingsOpen by model.settingsOpen.collectAsStateWithLifecycle()
            val icons by model.iconSource.collectAsStateWithLifecycle()
            val now by model.now.collectAsStateWithLifecycle()
            val use24Hour by model.use24Hour.collectAsStateWithLifecycle()
            val home by model.home.collectAsStateWithLifecycle()
            val slotMenu by model.slotMenu.collectAsStateWithLifecycle()
            val pickerSlot by model.pickerSlot.collectAsStateWithLifecycle()
            val pickerApps by model.pickerApps.collectAsStateWithLifecycle()
            val agenda by model.agenda.collectAsStateWithLifecycle()
            val calendarAllowed by model.calendarAllowed.collectAsStateWithLifecycle()
            val calendarSettings by model.calendarSettings.collectAsStateWithLifecycle()
            val calendars by model.calendars.collectAsStateWithLifecycle()
            val calendarsUnreadable by model.calendarsUnreadable.collectAsStateWithLifecycle()
            val notificationAccess by model.notificationAccess.collectAsStateWithLifecycle()
            val dots by model.dots.collectAsStateWithLifecycle()
            val nowPlaying by model.nowPlaying.collectAsStateWithLifecycle()
            val update by AtriumUpdates.status.collectAsStateWithLifecycle()
            val areaIcons by model.areaIcons.collectAsStateWithLifecycle()
            val workProfile by model.workProfile.collectAsStateWithLifecycle()
            val areasReady by model.areasReady.collectAsStateWithLifecycle()
            val iconPicker by model.iconPicker.collectAsStateWithLifecycle()
            val iconChoices by model.iconChoices.collectAsStateWithLifecycle()
            val menuBackdrop by model.menuBackdrop.collectAsStateWithLifecycle()
            val wallpaperCopy by model.wallpaper.copy.collectAsStateWithLifecycle()
            val appPopup by model.appPopup.collectAsStateWithLifecycle()
            val popupShortcuts by model.popupShortcuts.collectAsStateWithLifecycle()
            val placing by model.placing.collectAsStateWithLifecycle()
            val gestureSettings by model.gestureSettings.collectAsStateWithLifecycle()
            val gestureService by GestureBridge.connected.collectAsStateWithLifecycle()
            val gestureHint by model.gestureHint.collectAsStateWithLifecycle()
            val appRename by model.appRename.collectAsStateWithLifecycle()
            val backup by model.backups.dialog.collectAsStateWithLifecycle()
            val folders by model.folders.collectAsStateWithLifecycle()
            val openFolder by model.openFolder.collectAsStateWithLifecycle()
            val folderDialog by model.folderDialog.collectAsStateWithLifecycle()
            AtriumTheme(menuBackdrop, wallpaperCopy) {
                LauncherScreen(
                    LauncherState(
                        menu = menu,
                        layout = layout,
                        openAreas = openAreas,
                        railSelection = railSelection,
                        areas = areas,
                        hiddenApps = hiddenApps,
                        icons = icons,
                        query = model.query,
                        menuOpen = menuOpen,
                        homeMenuOpen = homeMenuOpen,
                        hiddenOpen = hiddenOpen,
                        settingsOpen = settingsOpen,
                        versionLabel = versionLabel,
                        now = now.toLocalDateTime(),
                        use24Hour = use24Hour,
                        home = home,
                        slotMenu = slotMenu,
                        pickerSlot = pickerSlot,
                        pickerApps = pickerApps,
                        pickerQuery = model.pickerQuery,
                        agenda = agenda,
                        calendarAllowed = calendarAllowed,
                        calendarSettings = calendarSettings,
                        calendars = calendars,
                        calendarsUnreadable = calendarsUnreadable,
                        notificationAccess = notificationAccess,
                        dots = dots,
                        nowPlaying = nowPlaying,
                        update = update,
                        areaIcons = areaIcons,
                        workProfile = workProfile,
                        areasReady = areasReady,
                        iconPicker = iconPicker,
                        iconChoices = iconChoices,
                        iconQuery = model.iconQuery,
                        menuBackdrop = menuBackdrop,
                        appPopup = appPopup,
                        popupShortcuts = popupShortcuts,
                        placing = placing,
                        gestures = Gestures(gestureSettings, gestureService, gestureHint),
                        appRename = appRename,
                        backup = backup,
                        folders = folders,
                        openFolder = openFolder,
                        folderDialog = folderDialog,
                    ),
                    actions,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home-Taste, während Atrium schon vorn ist: zurück zum leeren Startbildschirm.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) model.goHome()
        placeShortcutFrom(intent)
    }

    /**
     * Anfrage einer anderen App, eine Verknüpfung auf die Startseite zu legen, weitergereicht von [PinShortcutActivity]
     * (Schritt 17): Die Startseite lässt einen Platz wählen. Die Anfrage selbst liegt nur im Prozess; der Intent trägt
     * eine Marke, ohne passende bewirkt er nichts ([PinShortcutActivity.take], Review 17 R1).
     */
    private fun placeShortcutFrom(intent: Intent) {
        PinShortcutActivity.take(intent)?.let(model::startPinRequest)
    }

    override fun onStart() {
        super.onStart()
        model.refreshIfLocaleChanged()
        // Erst anmelden, dann frisch lesen: So geht kein Wechsel dazwischen verloren. Der Startbildschirm kommt bei jedem
        // Zurückkehren und nach dem Einschalten des Bildschirms nach vorn; refreshClock setzt auch den Tag der
        // Kalendersymbole.
        clock.start()
        model.refreshClock()
        // Ebenso beim Kalender: erst anmelden, dann lesen. Die Berechtigung wird dabei jedes Mal neu geprüft; fehlt sie,
        // meldet sich die Quelle nicht an und die Startseite zeigt „Kalender freigeben“.
        calendarChanges.start()
        model.refreshCalendar()
        // Benachrichtigungs-Zugriff jedes Mal neu bestimmen (der Nutzer schaltet ihn in den Einstellungen). Die Punkte
        // kommen vom Dienst, den das System mit dem Zugriff bindet; die Mediensitzungen meldet die Quelle sich hier an und
        // liest sie einmal, ohne Zugriff meldet sie „keine Karte“.
        model.refreshNotificationAccess()
        media.start()
        // Verknüpfungen der Plätze (Schritt 17): Ist Atrium inzwischen Standard-Startbildschirm oder ein Profil wieder
        // aktiv, erscheinen sie; andere Änderungen meldet das System.
        model.refreshShortcuts()
        // Schritt 21: Hat der Nutzer das Hintergrundbild inzwischen anders gesetzt, gilt Atriums Kopie nicht mehr; bis
        // onStop prüft sie auch ein neues Bild, das eine andere App setzt, während Atrium zu sehen ist (Review 21 R1).
        model.wallpaper.start()
        // Auto-Update (Schritt 11): prüft, wenn fällig; eine bereite APK installiert es erst nach onStop.
        AtriumUpdates.onStart(this)
    }

    override fun onStop() {
        // Neuaufbau (etwa Sprache geändert) heißt nicht „nicht zu sehen“: dann nicht installieren.
        if (!isChangingConfigurations) AtriumUpdates.onStop(this)
        media.stop()
        calendarChanges.stop()
        clock.stop()
        model.wallpaper.stop()
        super.onStop()
    }

    private fun startSafely(intent: Intent, failure: String = getString(R.string.action_failed)) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            toast(failure)
        } catch (_: SecurityException) {
            toast(failure)
        }
    }

    /** Größe des Bildschirms in seiner natürlichen Lage, nach der das System das Hintergrundbild ausrichtet (Schritt 21). */
    private fun naturalScreenSize(): PixelSize {
        val bounds = windowManager.maximumWindowMetrics.bounds
        return WallpaperCrop.naturalSize(bounds.width(), bounds.height(), display.rotation)
    }

    /** Startet eine Dateiauswahl des Systems; gibt es keine (oder lehnt das System ab), eine kurze Meldung. */
    private fun launchSafely(launch: () -> Unit) {
        try {
            launch()
        } catch (_: ActivityNotFoundException) {
            toast(getString(R.string.action_failed))
        } catch (_: SecurityException) {
            toast(getString(R.string.action_failed))
        }
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}

/** Dateiart der Sicherung (Schritt 13). */
private const val BACKUP_TYPE = "application/json"

/** Dateiarten beim Wiederherstellen: JSON, und weil manche Anbieter `.json` nicht erkennen, Text und „unbekannt“. */
private val BACKUP_OPEN_TYPES = arrayOf(BACKUP_TYPE, "text/plain", "application/octet-stream")

/** SharedPreferences `settings` (wie `MenuLayoutStore`): ob Atrium schon einmal nach `READ_CALENDAR` gefragt hat. */
private const val PREFS_SETTINGS = "settings"
private const val KEY_CALENDAR_ASKED = "calendar_asked"
