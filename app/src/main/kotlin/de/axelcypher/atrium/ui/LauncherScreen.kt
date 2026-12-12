package de.axelcypher.atrium.ui

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect as RootRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import de.axelcypher.atrium.IconChoices
import de.axelcypher.atrium.IconPickerTarget
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.AppPopup
import de.axelcypher.atrium.apps.AppShortcut
import de.axelcypher.atrium.apps.HomeTile
import de.axelcypher.atrium.backup.BackupDialog
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.apps.PopupShortcuts
import de.axelcypher.atrium.calendar.CalendarEvent
import de.axelcypher.atrium.core.AgendaLists
import de.axelcypher.atrium.core.AgendaOptions
import de.axelcypher.atrium.core.AppOverrideError
import de.axelcypher.atrium.core.AreaError
import de.axelcypher.atrium.core.AreaIcon
import de.axelcypher.atrium.core.AreaSection
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.DeviceCalendar
import de.axelcypher.atrium.core.FolderError
import de.axelcypher.atrium.core.Folders
import de.axelcypher.atrium.core.GestureSettings
import de.axelcypher.atrium.core.HomeApps
import de.axelcypher.atrium.core.HomeGesture
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.HomeSwipe
import de.axelcypher.atrium.core.MenuBackdrop
import de.axelcypher.atrium.core.MenuContent
import de.axelcypher.atrium.core.MenuLayout
import de.axelcypher.atrium.core.NotificationDots
import de.axelcypher.atrium.core.OpenAreas
import de.axelcypher.atrium.core.ProfileKind
import de.axelcypher.atrium.core.RailSelection
import de.axelcypher.atrium.core.UpdateStatus
import de.axelcypher.atrium.core.actionableVersion
import de.axelcypher.atrium.folders.FolderDialog
import de.axelcypher.atrium.folders.FolderView
import de.axelcypher.atrium.icons.AreaIconTarget
import de.axelcypher.atrium.icons.IconSource
import de.axelcypher.atrium.media.NowPlaying
import de.axelcypher.atrium.settings.CalendarSettings
import java.time.LocalDateTime

/** Ab dieser Zugstrecke nach oben öffnet sich das App-Menü, nach unten das Benachrichtigungsfeld (Schritt 19). */
private val SWIPE_TO_OPEN = 64.dp

/** Was der Startbildschirm anzeigt; alles kommt aus dem [de.axelcypher.atrium.LauncherViewModel]. */
data class LauncherState(
    /** Inhalt des App-Menüs im Layout, für das er gerechnet ist; ohne versteckte Apps. */
    val menu: MenuContent<InstalledApp>,
    /** Gewähltes Layout (Haken auf der Einstellungsseite); das App-Menü zeichnet nach [MenuContent.layout]. */
    val layout: MenuLayout,
    /** Aufgeklappte Bereiche im Akkordeon. */
    val openAreas: OpenAreas,
    /** Gewählter Bereich der Leiste. */
    val railSelection: RailSelection,
    /** Bereiche für „Bereich …“ (Auswahl und aktueller Bereich einer App). */
    val areas: Areas,
    /** Versteckte Apps, alphabetisch. */
    val hiddenApps: List<InstalledApp>,
    val icons: IconSource,
    val query: String,
    val menuOpen: Boolean,
    val homeMenuOpen: Boolean,
    val hiddenOpen: Boolean,
    /** Einstellungsseite offen. */
    val settingsOpen: Boolean,
    val versionLabel: String,
    /** Uhrzeit der Startseite auf die Minute. */
    val now: LocalDateTime,
    /** 24-Stunden-Einstellung des Systems, für das Vorlesen der Uhrzeit. */
    val use24Hour: Boolean,
    /** Plätze der Startseite mit Apps und Verknüpfungen; `null`, bis Plätze, App-Liste und Verknüpfungen geladen sind. */
    val home: HomeApps<HomeTile>?,
    /** Platz, dessen Popup offen ist (langes Drücken, Schritt 16). */
    val slotMenu: HomeSlot?,
    /** Platz, für den die Auswahl-Liste offen ist. */
    val pickerSlot: HomeSlot?,
    /** Apps der Auswahl-Liste (ohne versteckte), alphabetisch oder Treffer der Suche. */
    val pickerApps: List<InstalledApp>,
    val pickerQuery: String,
    /** Kalender-Listen der Startseite (ganztägig, mit Uhrzeit). */
    val agenda: AgendaLists<CalendarEvent>,
    /** Atrium darf den Kalender lesen; sonst steht an der Stelle der Listen „Kalender freigeben“. */
    val calendarAllowed: Boolean,
    /** Zeitraum, Höchstzahlen und Auswahl der Kalender (Einstellungsseite). */
    val calendarSettings: CalendarSettings,
    /** Kalender des Geräts für die Einstellungsseite; `null`, solange sie zu ist oder noch liest. */
    val calendars: List<DeviceCalendar>?,
    /** Die Kalender des Geräts ließen sich nicht lesen (und es gibt keine Liste): Hinweis statt leerer Liste. */
    val calendarsUnreadable: Boolean,
    /** Benachrichtigungs-Zugriff freigeschaltet; sonst steht im Startmenü „Benachrichtigungen freigeben“. */
    val notificationAccess: Boolean,
    /** Benachrichtigungspunkte je Paket und Profil (ohne Zugriff keine). */
    val dots: NotificationDots,
    /** Musik-Karte des App-Menüs; `null` ohne Sitzung oder ohne Zugriff. */
    val nowPlaying: NowPlaying?,
    /** Auto-Update (Schritt 11); ist etwas zu tippen, steht im Startmenü „Update auf … installieren“. */
    val update: UpdateStatus,
    /** Symbole der Bereiche, aufgelöst (Schritt 14); ohne Eintrag zeigt ein Bereich sein Kürzel. */
    val areaIcons: Map<String, AreaIconTarget>,
    /** Es gibt ein Arbeitsprofil: Nur dann steht „Geschäftlich“ in den Einstellungen. */
    val workProfile: Boolean,
    /** Die Bereiche sind gelesen; vorher zeigen die Einstellungen sie nicht (nichts zu verwalten, was noch kommt). */
    val areasReady: Boolean,
    /** Bereich oder App (Schritt 20), für den die Symbol-Auswahl offen ist. */
    val iconPicker: IconPickerTarget?,
    /** Inhalt der Symbol-Auswahl: Zeichnungen des Packs und Apps, nach [iconQuery] gefiltert. */
    val iconChoices: IconChoices,
    val iconQuery: String,
    /** Unschärfe und Abdunklung der Ebenen über der Startseite (Einstellungsseite); bis sie gelesen sind, der Standard. */
    val menuBackdrop: MenuBackdrop,
    /** Popup einer App im App-Menü (Schritt 16); das Popup eines Platzes ist [slotMenu]. */
    val appPopup: AppPopup?,
    /** Verknüpfungen der App des offenen Popups; gezeigt nur, wenn sie zu ihr gehören. */
    val popupShortcuts: PopupShortcuts,
    /** App oder Verknüpfung, für die die Startseite einen Platz wählen lässt („Auf die Startseite“, Schritte 16 und 17). */
    val placing: HomeTile?,
    /** Gesten der Startseite (Schritt 19): Schalter, Zustand der Bedienungshilfe, offener Hinweis. */
    val gestures: Gestures,
    /** App, deren Dialog „App umbenennen“ offen ist (Schritt 20). */
    val appRename: InstalledApp?,
    /** Dialog der Sicherung (Schritt 13): Rückfrage vor dem Einspielen oder Fehler. */
    val backup: BackupDialog?,
    /** Ordner im App-Menü und auf der Startseite (Schritt 18), für „In Ordner …“. */
    val folders: Folders = Folders.EMPTY,
    /** Offener Ordner mit den Apps, die er zeigt (Schritt 18). */
    val openFolder: FolderView? = null,
    /** Dialog „Neuer Ordner“ oder „Ordner umbenennen“ (Schritt 18). */
    val folderDialog: FolderDialog? = null,
)

/** Alles, was der Startbildschirm auslösen kann. */
interface LauncherActions {
    fun openMenu()
    fun openHomeMenu()
    fun closeHomeMenu()
    fun goHome()
    fun setQuery(value: String)
    fun launch(app: InstalledApp, bounds: Rect?)
    /** Enter im Suchfeld: startet den besten Treffer der aktuellen Suche, falls es einen gibt. */
    fun launchBestMatch()
    fun showDetails(app: InstalledApp)
    fun changeWallpaper()
    fun chooseHomeApp()
    /** Öffnet die Liste der versteckten Apps. */
    fun openHidden()
    /** Ordnet [app] dem Bereich [areaId] zu. */
    fun assignArea(app: InstalledApp, areaId: String)
    /** Legt den Bereich [name] an und ordnet [app] ihm zu; bei ungültigem Namen der Grund, dann ändert sich nichts. */
    fun createArea(app: InstalledApp, name: String): AreaError?
    fun hide(app: InstalledApp)
    fun unhide(app: InstalledApp)
    /** Wählt das Layout des App-Menüs (Einstellungsseite). */
    fun setLayout(layout: MenuLayout)
    /** Unschärfe und Abdunklung der Ebenen über der Startseite (Einstellungsseite). */
    fun setMenuBackdrop(backdrop: MenuBackdrop)
    /** „Hintergrundbild wählen …“ (Einstellungsseite, Schritt 21): Photo Picker; Atrium setzt das Bild und verwischt es selbst. */
    fun chooseWallpaper()
    /** Klappt im Akkordeon den Abschnitt [key] auf oder zu; [sections] wie gerade gezeigt. */
    fun toggleArea(key: String, sections: List<AreaSection<*>>)
    /** Öffnet die Einstellungsseite (Eintrag im Startmenü). */
    fun openSettings()
    /** Zeitraum und Höchstzahlen der Kalender-Listen (Einstellungsseite). */
    fun setAgendaOptions(options: AgendaOptions)
    /** Setzt oder nimmt den Haken am Kalender [id] (Einstellungsseite); ab dann gilt die eigene Auswahl. */
    fun toggleCalendar(id: Long)
    /** „Wie in der Kalender-App“ (Einstellungsseite): wieder die dort sichtbaren Kalender. */
    fun followCalendarApp()
    /** Wählt in der Leiste den Abschnitt [key]. */
    fun selectArea(key: String)
    /** Öffnet das Menü des Platzes [slot] (langes Drücken). */
    fun openSlotMenu(slot: HomeSlot)
    fun closeSlotMenu()
    /** „App wählen …“: öffnet die Auswahl-Liste für [slot]. */
    fun openPicker(slot: HomeSlot)
    fun setPickerQuery(value: String)
    /** Belegt den Platz der Auswahl-Liste mit [app] und schließt sie. */
    fun pick(app: InstalledApp)
    /** Enter in der Auswahl-Liste: nimmt den besten Treffer der Suche, falls es einen gibt. */
    fun pickBestMatch()
    /** „Vom Platz entfernen“: [slot] wird leer. */
    fun clearSlot(slot: HomeSlot)
    /** Ziehen oder „Nach vorn/hinten verschieben“: die App von [from] nach [to]; ist [to] belegt, tauschen beide. */
    fun moveSlot(from: HomeSlot, to: HomeSlot)
    /** „Kalender freigeben“: fragt nach `READ_CALENDAR`, ist das gesperrt, öffnet es die App-Info von Atrium. */
    fun allowCalendar()
    /** Öffnet die URL von [event], ohne URL den Termin in der Kalender-App; gibt es keine passende App, eine kurze Meldung. */
    fun openEvent(event: CalendarEvent)
    /** Tippen auf die Uhr: öffnet die Uhr-App des Systems; gibt es keine, eine kurze Meldung. */
    fun openClock()
    /** „Benachrichtigungen freigeben“: öffnet die Einstellung des Benachrichtigungs-Zugriffs. */
    fun allowNotifications()
    /** Knopf der Musik-Karte: Abspielen oder Pause der Sitzung, die [shown] zeigt. */
    fun togglePlayback(shown: NowPlaying)
    /** Tippen auf die Musik-Karte: öffnet die App der Sitzung, die [shown] zeigt; geht das nicht, eine kurze Meldung. */
    fun openNowPlaying(shown: NowPlaying)
    /** „Update auf … installieren“: installiert, öffnet die Freigabe oder den Bestätigungsdialog von Android. */
    fun installUpdate()
    /** „Neuer Bereich …“ in den Einstellungen: legt den Bereich [name] an; bei ungültigem Namen der Grund. */
    fun addArea(name: String): AreaError?
    /** Benennt den Bereich [id] um; bei ungültigem Namen der Grund, dann ändert sich nichts. */
    fun renameArea(id: String, name: String): AreaError?
    /** Löscht den Bereich [id]; seine Apps stehen danach in „Apps“. */
    fun deleteArea(id: String)
    /** Verschiebt den Bereich [id] um [steps] Plätze unter den gezeigten [shown]; `false`, wenn es nicht ging. */
    fun moveArea(id: String, shown: List<String>, steps: Int): Boolean
    /** „Symbol entfernen“: Der Bereich [id] zeigt wieder sein Kürzel. */
    fun clearAreaIcon(id: String)
    /** „Symbol …“: öffnet die Symbol-Auswahl für den Bereich [id]. */
    fun openIconPicker(id: String)
    /** Schließt die Symbol-Auswahl ohne Änderung. */
    fun closeIconPicker()
    fun setIconQuery(value: String)
    /** Langes Drücken auf [app] im App-Menü (Schritt 16): öffnet ihr Popup an [anchor] (Lage der App in der Wurzel). */
    fun openAppPopup(app: InstalledApp, anchor: RootRect)
    fun closeAppPopup()
    /** Startet eine Verknüpfung (Popup oder Platz) mit der Lage der Zeile bzw. des Platzes; geht das nicht, eine kurze Meldung. */
    fun startShortcut(shortcut: AppShortcut, bounds: Rect?)
    /** „Deinstallieren“: öffnet den Dialog des Systems für [app] in ihrem Profil. */
    fun uninstall(app: InstalledApp)
    /** „Auf die Startseite“: schließt Popup und App-Menü, die Startseite lässt einen Platz für [tile] wählen. */
    fun startPlacing(tile: HomeTile)
    /**
     * Legt [tile] auf [slot] (Platz gewählt oder aus App-Menü bzw. Popup gezogen); ein belegter Platz wird ersetzt.
     * `false`, wenn nichts abgelegt wurde oder erst später (Anfrage einer anderen App, nach der Antwort des Systems); dann
     * zeigt die Startseite keine Vorschau.
     */
    fun place(tile: HomeTile, slot: HomeSlot): Boolean
    /** Geste der Startseite (Schritt 19): Benachrichtigungen bzw. Sperren, sonst Hinweis oder kurze Meldung. */
    fun runGesture(gesture: HomeGesture)
    /** Schalter der Gesten (Einstellungsseite). */
    fun setGestureSettings(settings: GestureSettings)
    /** Öffnet die Bedienungshilfen des Systems, wo der Nutzer „Atrium-Gesten“ einschaltet. */
    fun openGestureService()
    /** Schließt den Hinweis „Bedienungshilfe für Gesten einschalten“. */
    fun closeGestureHint()
    /** Wählt [icon] für den Bereich oder die App der offenen Symbol-Auswahl und schließt sie; `null`: „Originalsymbol“. */
    fun chooseIcon(icon: AreaIcon?)
    /** „Umbenennen …“ im Menü einer App: öffnet den Dialog „App umbenennen“ (Schritt 20). */
    fun openAppRename(app: InstalledApp)
    fun closeAppRename()
    /** Gibt [app] den Namen [name]; leer setzt zurück. Bei einem Fehler der Grund, dann ändert sich nichts. */
    fun renameApp(app: InstalledApp, name: String): AppOverrideError?
    /** „Symbol ändern …“ im Menü einer App: öffnet die Symbol-Auswahl für [app]. */
    fun openAppIconPicker(app: InstalledApp)
    /** „Sichern …“ (Schritt 13): lässt den Nutzer eine Datei anlegen und schreibt die Einrichtung hinein. */
    fun saveBackup()
    /** „Wiederherstellen …“ (Schritt 13): lässt den Nutzer eine Sicherung wählen und zeigt die Rückfrage. */
    fun restoreBackup()
    /** „Wiederherstellen“ in der Rückfrage: spielt die gewählte Sicherung ein. */
    fun confirmRestore()
    /** Schließt Rückfrage oder Fehler der Sicherung ohne Änderung. */
    fun closeBackupDialog()

    // Schritt 18: Ordner (docs/architecture.md, „Ordner“).

    /** Tippen auf einen Ordner: öffnet ihn als Fläche über dem Inhalt. */
    fun openFolder(id: String)
    /** Schließt den offenen Ordner (Zurück, Tippen daneben). */
    fun closeFolder()
    /** „In Ordner …“: legt [app] in den Ordner [id]; aus dem Popup des Platzes [slot] wird der Platz leer. */
    fun moveToFolder(app: InstalledApp, id: String, slot: HomeSlot?)
    /** „Neuer Ordner …“ im Popup von [app] (im App-Menü oder auf [slot]): öffnet den Dialog für den Namen. */
    fun openNewFolder(app: InstalledApp, slot: HomeSlot?)
    /** Legt den Ordner [name] mit [app] an (im App-Menü in ihrem Bereich, sonst auf [slot]); bei ungültigem Namen der Grund. */
    fun createFolder(app: InstalledApp, name: String, slot: HomeSlot?): FolderError?
    /** „Aus Ordner entfernen“ bzw. aus dem Ordner gezogen: [app] verlässt den Ordner [id]. */
    fun removeFromFolder(id: String, app: InstalledApp)
    /** „Umbenennen …“ eines Ordners: öffnet den Dialog. */
    fun openFolderRename(id: String)
    /** Benennt den Ordner [id] um; bei ungültigem Namen der Grund, dann ändert sich nichts. */
    fun renameFolder(id: String, name: String): FolderError?
    fun closeFolderDialog()
    /** „Auflösen“: Der Ordner [id] verschwindet, seine Apps stehen wieder einzeln. */
    fun dissolveFolder(id: String)
    /** Ziehen im offenen Ordner [id]: [app] rückt an die Stelle von [target]. */
    fun moveInFolder(id: String, app: InstalledApp, target: InstalledApp)
    /** Ziehen auf der Startseite: die App auf [from] wandert in den Ordner auf [to]; `false`, wenn sich nichts änderte. */
    fun moveIntoFolder(from: HomeSlot, to: HomeSlot): Boolean
    /** Ziehen auf der Startseite, über der App auf [to] kurz gehalten: neuer Ordner mit beiden auf [to]; `false` wie oben. */
    fun mergeIntoFolder(from: HomeSlot, to: HomeSlot): Boolean
    /** Wie [place], über der App auf [slot] kurz gehalten: neuer Ordner mit beiden; `false`, wenn nichts abgelegt wurde. */
    fun placeAsFolder(tile: HomeTile, slot: HomeSlot): Boolean
    /** Aus dem offenen Ordner [id] der Startseite auf [slot] gezogen: [app] liegt dort und verlässt den Ordner. */
    fun takeOutOfFolder(id: String, app: InstalledApp, slot: HomeSlot, asFolder: Boolean): Boolean
}

/**
 * Startbildschirm: Hintergrundbild mit der Startseite (Schritt 05: Datum, Uhrzeit, Schnellzugriffe, Dock; Schritt 06:
 * Kalender-Listen). Wischen nach oben öffnet überall das App-Menü, langes Drücken außerhalb der Plätze das Startmenü
 * (mit den versteckten Apps, Schritt 03, den Einstellungen, Schritt 08, und ohne Zugriff „Benachrichtigungen
 * freigeben“, Schritt 07). Wischen nach unten und Doppeltippen auf eine freie Stelle sind Gesten (Schritt 19). Darüber
 * liegen App-Menü (mit Punkten und Musik-Karte), versteckte Apps, Einstellungsseite, die Auswahl-Liste der Plätze und
 * das Popup einer App (Schritt 16).
 */
@Composable
fun LauncherScreen(state: LauncherState, actions: LauncherActions) {
    val anyOpen = state.menuOpen || state.homeMenuOpen || state.hiddenOpen || state.settingsOpen ||
        state.slotMenu != null || state.pickerSlot != null || state.placing != null
    BackHandler(enabled = anyOpen) { actions.goHome() }
    // Zurück in einem offenen Ordner (Schritt 18) schließt nur ihn, das App-Menü bleibt.
    BackHandler(enabled = state.openFolder != null) { actions.closeFolder() }
    // Zurück im Popup einer App schließt nur das Popup, das App-Menü bleibt (später angemeldet, daher zuerst gefragt).
    BackHandler(enabled = state.appPopup != null) { actions.closeAppPopup() }

    // Ziehen auf der Startseite (Schritt 12): Fläche und Startseite bekommen die Aktionen nur über HomeDragActions, die
    // nichts annehmen, solange ein Symbol angehoben ist; nach dem Loslassen zeigen die Plätze die Verschiebung sofort.
    // Seit Schritt 16 ebenso Apps, die aus dem App-Menü gezogen werden (AppHold), und das Wählen eines Platzes, seit
    // Schritt 17 auch Verknüpfungen aus einem Popup.
    val slotDrag = remember { SlotDragState<HomeTile> { it.item } }
    val home by rememberUpdatedState(state.home)
    val placing by rememberUpdatedState(state.placing != null)
    val menuOpen by rememberUpdatedState(state.menuOpen)
    val homeActions = remember(actions, slotDrag) { HomeDragActions(actions, slotDrag, { placing }) { home } }
    val hold = remember(homeActions, slotDrag) { AppHold(slotDrag, homeActions, { menuOpen }) { home } }
    // Wird eine App aus dem App-Menü gezogen, ist es so lange ausgeblendet; die Unschärfe geht mit. Wird es nach dem
    // Ziehen wieder geöffnet, bevor es ganz geschlossen war, ist es wieder zu sehen.
    val menuShown = state.menuOpen && !slotDrag.menuHidden
    LaunchedEffect(state.menuOpen) { if (state.menuOpen) slotDrag.menuOpened() }
    val menuAlpha by animateFloatAsState(
        targetValue = if (slotDrag.menuHidden) 0f else 1f,
        animationSpec = if (slotDrag.menuHidden) tween(durationMillis = 150) else snap(),
        label = "menuAlpha",
    )
    // Die Tastatur der Suche verdeckte beim Ziehen sonst das Dock.
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(slotDrag.menuHidden) { if (slotDrag.menuHidden) keyboard?.hide() }
    // Was die Plätze zeigen, nach einer Verschiebung oder Ablage schon mit ihr (auch für das Popup eines Platzes).
    val shownHome = slotDrag.shown(state.home)
    val slotPopup = state.slotMenu?.let { slot -> slotDrag.boundsOf(slot)?.let { slot to it } }
    val popupOpen = state.appPopup != null || slotPopup != null
    // Wird eine Verknüpfung aus dem Popup gezogen (Schritt 17), bleibt es offen (ihre Zeile misst die Berührung), ist aber
    // unsichtbar, und das bis es ganz zu ist (wie das App-Menü), damit es beim Schließen nicht kurz wieder erscheint.
    val draggingOut = slotDrag.incomingTile is HomeTile.Shortcut
    var hiddenByDrag by remember { mutableStateOf(false) }
    LaunchedEffect(draggingOut, popupOpen) {
        if (draggingOut) hiddenByDrag = true else if (!popupOpen) hiddenByDrag = false
    }
    val popupHidden = draggingOut || hiddenByDrag

    // Unschärfe unter den Ebenen mit Abdunklung (Schritt 15), nicht unter Startmenü und Popup eines Platzes:
    // Hintergrundbild (Fenster) und Startseite (eigene Ebene) mit demselben Radius und derselben Feder.
    val menuBlur = rememberMenuBlur(
        covered = menuShown || state.hiddenOpen || state.settingsOpen || state.pickerSlot != null || state.iconPicker != null,
        backdrop = state.menuBackdrop,
    )
    WindowBlur(menuBlur)
    // Die Symbol-Auswahl ist eine Seite mit durchscheinendem Schleier (pageVeil): App-Menü, Einstellungsseite und offener
    // Ordner darunter blenden aus, während sie einblendet, damit nur das verwischte Hintergrundbild durchscheint.
    val underPicker by animateFloatAsState(
        targetValue = if (state.iconPicker != null) 0f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "underPicker",
    )
    val homeBlur = remember(menuBlur) { Modifier.menuBlur(menuBlur) }
    // App, für die gerade ein Bereich angelegt wird („Neuer Bereich …“ im Popup); der Dialog überlebt das Popup.
    var newAreaFor by remember { mutableStateOf<InstalledApp?>(null) }
    Box(Modifier.fillMaxSize()) {
        // Ohne Unschärfe zwischen Fenstern verwischt Atrium seine Kopie des Hintergrundbilds selbst (Schritt 21).
        OwnWallpaperBlur(menuBlur)
        HomeSurface(
            onOpenMenu = homeActions::openMenu,
            onHomeMenu = homeActions::openHomeMenu,
            gestures = state.gestures.settings,
            // Wie alles auf der Startseite nicht, solange ein Symbol angehoben ist.
            onGesture = { if (!slotDrag.active) actions.runGesture(it) },
            modifier = homeBlur,
        ) { openApps ->
            HomeScreen(
                now = state.now,
                use24Hour = state.use24Hour,
                covered = menuShown || state.homeMenuOpen || state.hiddenOpen || state.settingsOpen ||
                    state.pickerSlot != null || state.iconPicker != null || popupOpen || state.openFolder != null,
                home = shownHome,
                icons = state.icons,
                placing = state.placing,
                agenda = state.agenda,
                calendarAllowed = state.calendarAllowed,
                dots = state.dots,
                slotDrag = slotDrag,
                actions = homeActions,
                openApps = openApps,
            )
        }

        AnimatedVisibility(
            visible = state.menuOpen,
            enter = fadeIn() + slideInVertically { it / 8 },
            // Nach dem Ziehen ist es schon ausgeblendet: Es verschwindet sofort, statt die Startseite unsichtbar noch für
            // die Dauer der Animation zu verdecken.
            exit = if (slotDrag.menuHidden) ExitTransition.None else fadeOut() + slideOutVertically { it / 8 },
        ) {
            AppMenu(
                content = state.menu,
                areas = state.areas,
                areaIcons = state.areaIcons,
                icons = state.icons,
                query = state.query,
                openAreas = state.openAreas,
                railSelection = state.railSelection,
                dots = state.dots,
                nowPlaying = state.nowPlaying,
                actions = actions,
                hold = hold,
                // Unter der offenen Symbol-Auswahl und dem Popup einer App für TalkBack verborgen, ebenso ausgeblendet beim
                // Ziehen; dann nimmt es außer dem ziehenden Finger auch keine Berührung an.
                modifier = Modifier
                    .graphicsLayer { alpha = menuAlpha * underPicker }
                    .blockTouchesBelow()
                    .blockWhileHidden(slotDrag)
                    .hiddenUnder(
                        state.iconPicker != null || state.appPopup != null || slotDrag.menuHidden || state.openFolder != null,
                    ),
            )
        }

        AnimatedVisibility(
            visible = state.hiddenOpen,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            HiddenApps(apps = state.hiddenApps, icons = state.icons, actions = actions, modifier = Modifier.blockTouchesBelow())
        }

        AnimatedVisibility(
            visible = state.settingsOpen,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            SettingsPage(
                layout = state.layout,
                menuBackdrop = state.menuBackdrop,
                calendarSettings = state.calendarSettings,
                // Beim Schließen vergisst das ViewModel die Kalender sofort; beim Ausblenden zeigt die Seite die
                // zuletzt gezeigten weiter, sonst verschwänden ihre Zeilen mitten in der Animation.
                calendars = keptWhileClosing(state.calendars, open = state.settingsOpen),
                calendarsUnreadable = state.calendarsUnreadable,
                calendarAllowed = state.calendarAllowed,
                areaSettings = AreaSettings(state.areas, state.areasReady, state.workProfile, state.areaIcons, state.icons),
                gestures = state.gestures,
                actions = actions,
                // Unter der offenen Symbol-Auswahl für TalkBack verborgen.
                modifier = Modifier
                    .graphicsLayer { alpha = underPicker }
                    .blockTouchesBelow()
                    .hiddenUnder(state.iconPicker != null),
            )
        }

        AnimatedVisibility(
            visible = state.pickerSlot != null,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            AppPicker(
                apps = state.pickerApps,
                query = state.pickerQuery,
                icons = state.icons,
                actions = actions,
                modifier = Modifier.blockTouchesBelow(),
            )
        }

        // Offener Ordner (Schritt 18) über App-Menü bzw. Startseite, unter dem Popup seiner Apps. Wird etwas aus ihm (oder aus
        // dem Popup einer seiner Apps) über die Plätze gezogen, ist er so lange ausgeblendet, bleibt aber offen: Seine Zelle
        // misst die Berührung weiter.
        AnimatedVisibility(
            visible = state.openFolder != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
        ) {
            val shownFolder = keptWhileClosing(state.openFolder, state.openFolder != null) ?: return@AnimatedVisibility
            val draggedOut = slotDrag.incomingTile != null
            FolderSheet(
                view = shownFolder,
                icons = state.icons,
                dots = state.dots,
                actions = homeActions,
                hold = hold,
                modifier = Modifier
                    .graphicsLayer { alpha = if (draggedOut) 0f else underPicker }
                    .blockTouchesBelow()
                    .hiddenUnder(state.iconPicker != null || state.appPopup != null || draggedOut),
            )
        }

        // Symbol-Auswahl eines Bereichs (Schritt 14) oder einer App (Schritt 20), über App-Menü und Einstellungsseite.
        AnimatedVisibility(
            visible = state.iconPicker != null,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            // Beim Ausblenden bleiben Ziel und Raster stehen, statt mitten in der Animation zu verschwinden.
            val open = state.iconPicker != null
            IconPicker(
                target = keptWhileClosing(state.iconPicker, open),
                choices = keptWhileClosing(state.iconChoices, open),
                query = state.iconQuery,
                icons = state.icons,
                open = open,
                actions = actions,
                modifier = Modifier.blockTouchesBelow(),
            )
        }

        // Popup nach langem Drücken auf eine App (Schritt 16): im App-Menü an der App, auf der Startseite am Platz. Beim
        // Ausblenden bleibt der Inhalt stehen. Während eine seiner Verknüpfungen gezogen wird (popupHidden), schließt eine
        // Berührung daneben es nicht.
        AnimatedVisibility(
            visible = popupOpen,
            enter = fadeIn(),
            exit = if (popupHidden) ExitTransition.None else fadeOut(),
        ) {
            val current = state.appPopup?.let { ShownPopup(HomeTile.App(it.app), null, it.anchor, folder = it.folder) }
                ?: slotPopup?.let { (slot, anchor) -> ShownPopup(shownHome?.get(slot), slot, anchor) }
            val shortcuts = state.popupShortcuts.takeIf { current?.app != null && it.app == current.app.entry.key }
            val shown = keptWhileClosing(current?.copy(shortcuts = shortcuts?.shortcuts.orEmpty()), popupOpen)
                ?: return@AnimatedVisibility
            val dismiss = if (shown.slot == null) actions::closeAppPopup else actions::closeSlotMenu
            // Je Inhalt und Platz neu: „Bereich …“ beginnt beim nächsten Popup wieder vorn.
            key(shown.tile?.item, shown.slot) {
                Box(Modifier.graphicsLayer { alpha = if (popupHidden) 0f else 1f }.hiddenUnder(popupHidden)) {
                    AppPopupLayer(
                        title = shown.tile?.let { tileLabel(it) } ?: stringResource(R.string.slot_empty),
                        anchor = shown.anchor,
                        shortcuts = shown.shortcuts,
                        open = popupOpen,
                        onShortcut = actions::startShortcut,
                        hold = hold,
                        tileOf = { HomeTile.Shortcut(it, shown.app?.entry?.profile ?: ProfileKind.MAIN, shown.app?.paused == true) },
                        onDismiss = { if (!slotDrag.active) dismiss() },
                    ) {
                        when {
                            shown.app != null -> AppActions(
                                app = shown.app,
                                areas = state.areas,
                                actions = actions,
                                onNewArea = { newAreaFor = it },
                                dismiss = dismiss,
                                slot = shown.slot,
                                folder = FolderChoice.of(shown.app, shown.slot, shown.folder, state.folders, state.areas),
                            )
                            shown.tile is HomeTile.Shortcut && shown.slot != null -> ShortcutSlotActions(shown.slot, actions)
                            // Ordner auf einem Platz (Schritt 18): „Umbenennen …“, „Auflösen“.
                            shown.tile is HomeTile.Folder && shown.slot != null ->
                                FolderMenuItems(shown.tile.folder.id, actions, dismiss)
                            shown.slot != null ->
                                EmptySlotActions(shown.slot, shownHome?.isAssigned(shown.slot) == true, actions)
                        }
                    }
                }
            }
        }
        newAreaFor?.let { app ->
            AreaNameDialog(
                title = stringResource(R.string.area_new_title),
                confirm = stringResource(R.string.area_create),
                initial = "",
                onConfirm = { name -> actions.createArea(app, name) },
                onDismiss = { newAreaFor = null },
            )
        }

        // Die App oder Verknüpfung, die aus dem App-Menü oder einem Popup gezogen wird, über allem.
        IncomingIcon(slotDrag, state.icons, state.dots)
        // Dialog „App umbenennen“ (Schritt 20), aus dem Menü einer App, auch auf der Startseite.
        state.appRename?.let { app -> AppNameDialog(app, actions) }
        // Dialog „Neuer Ordner“ oder „Ordner umbenennen“ (Schritt 18).
        state.folderDialog?.let { FolderNameDialog(it, actions) }

        AnimatedVisibility(visible = state.homeMenuOpen, enter = fadeIn(), exit = fadeOut()) {
            HomeMenu(
                versionLabel = state.versionLabel,
                notificationAccess = state.notificationAccess,
                update = state.update,
                onWallpaper = actions::changeWallpaper,
                onHomeApp = actions::chooseHomeApp,
                onHidden = actions::openHidden,
                onSettings = actions::openSettings,
                onAllowNotifications = actions::allowNotifications,
                onUpdate = actions::installUpdate,
                onClose = actions::closeHomeMenu,
            )
        }

        // Hinweis „Bedienungshilfe für Gesten einschalten“ (Schritt 19), eigenes Fenster über allem.
        state.gestures.hint?.let { GestureHintDialog(it, actions) }
        // Rückfrage und Fehler der Sicherung (Schritt 13), ebenso.
        state.backup?.let { BackupPrompt(it, actions) }
    }
}

/**
 * Inhalt des Popups: [tile] (App oder Verknüpfung; `null`: Platz ohne Inhalt), auf der Startseite sein [slot], Lage und
 * die Verknüpfungen einer App.
 */
private data class ShownPopup(
    val tile: HomeTile?,
    val slot: HomeSlot?,
    val anchor: RootRect,
    val shortcuts: List<AppShortcut> = emptyList(),
    /** Offener Ordner, aus dem das Popup einer App kommt (Schritt 18). */
    val folder: String? = null,
) {
    /** Die App des Popups; `null` ohne Inhalt und bei einer Verknüpfung. */
    val app: InstalledApp? = (tile as? HomeTile.App)?.app
}

/**
 * Popup einer Verknüpfung auf einem Platz (Schritt 17): nur „Vom Platz entfernen“. Liegt sie auf keinem anderen Platz,
 * heftet Atrium sie dabei ab.
 */
@Composable
private fun ShortcutSlotActions(slot: HomeSlot, actions: LauncherActions) {
    AtriumMenuItem(stringResource(R.string.slot_clear), onClick = { actions.clearSlot(slot) }, icon = R.drawable.lu_x)
}

/** Popup eines Platzes ohne App (leer oder App fehlt): „App wählen …“ und, wenn er belegt ist, „Vom Platz entfernen“. */
@Composable
private fun EmptySlotActions(slot: HomeSlot, assigned: Boolean, actions: LauncherActions) {
    AtriumMenuItem(stringResource(R.string.slot_choose), onClick = { actions.openPicker(slot) }, icon = R.drawable.lu_app_window)
    if (assigned) {
        AtriumMenuItem(stringResource(R.string.slot_clear), onClick = { actions.clearSlot(slot) }, icon = R.drawable.lu_x)
    }
}

/**
 * [value], solange die Ebene [open] ist; beim Ausblenden danach der zuletzt gezeigte Wert. Gemerkt wird er nur im
 * Inhalt der Ebene (nicht im ViewModel, nicht in Dateien) und mit ihm vergessen, sobald das Ausblenden endet.
 */
@Composable
private fun <T> keptWhileClosing(value: T, open: Boolean): T {
    val shown = remember { Kept(value) }
    SideEffect { if (open) shown.value = value }
    return if (open) value else shown.value
}

/** Hält einen Wert über Compositions hinweg, ohne neu zu zeichnen ([keptWhileClosing]). */
private class Kept<T>(var value: T)

/**
 * Macht eine Ebene über der Startseite auf ihrer ganzen Fläche zum Ziel für Berührungen: Teile ohne eigene Bedienung
 * (Titel, Ränder, „Keine App gefunden“) reichen ein Tippen sonst an die Plätze der Startseite darunter weiter. Wartet
 * nur und verbraucht nichts, die Bedienelemente der Ebene bekommen alles wie bisher.
 */
/** Nimmt eine Ebene aus der Bedienungshilfe, solange eine andere Ebene sie ganz verdeckt. */
private fun Modifier.hiddenUnder(covered: Boolean): Modifier = if (covered) clearAndSetSemantics {} else this

private fun Modifier.blockTouchesBelow(): Modifier = pointerInput(Unit) {
    awaitEachGesture { awaitFirstDown(requireUnconsumed = false) }
}

/**
 * Fläche der Startseite: Wischen nach oben öffnet das App-Menü, überall, auch über Dock und Schnellzugriffen (die Plätze
 * geben das Ziehen weiter, solange kein Symbol angehoben ist). Langes Drücken öffnet das Startmenü, wo kein Platz es
 * selbst nimmt. [content] bekommt die Aktion „Apps öffnen“ für Bedienungshilfen und hängt sie an seine Elemente: Eine
 * Fläche ohne eigenen Text erreichen Bedienungshilfen nicht. [modifier] liegt außen (hier die Unschärfe unter den
 * Ebenen).
 *
 * Gesten (Schritt 19, je nach [gestures]): Wischen nach unten (gleiche Schwelle, ebenso überall, höchstens eine Richtung
 * je Geste, [HomeSwipe]) und Doppeltippen, wo kein Platz, keine Uhr und kein Termin das Tippen selbst nimmt, melden
 * [onGesture]. Ein Tippen auf die Fläche selbst bewirkt nichts; deshalb verzögert das Warten auf ein zweites Tippen
 * nichts, und Plätze, Uhr und Termine nehmen ihr Tippen wie bisher sofort.
 */
@Composable
private fun HomeSurface(
    onOpenMenu: () -> Unit,
    onHomeMenu: () -> Unit,
    gestures: GestureSettings,
    onGesture: (HomeGesture) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(openApps: CustomAccessibilityAction) -> Unit,
) {
    val open by rememberUpdatedState(onOpenMenu)
    val longPress by rememberUpdatedState(onHomeMenu)
    val gesture by rememberUpdatedState(onGesture)
    val threshold = with(LocalDensity.current) { SWIPE_TO_OPEN.toPx() }
    val label = stringResource(R.string.open_apps)
    val openApps = remember(label) {
        CustomAccessibilityAction(label) {
            open()
            true
        }
    }
    Box(
        modifier
            .fillMaxSize()
            .pointerInput(threshold, gestures.swipeDown) {
                val swipe = HomeSwipe(threshold, downEnabled = gestures.swipeDown)
                detectVerticalDragGestures(
                    onDragStart = { swipe.start() },
                    onVerticalDrag = { change, dy ->
                        change.consume()
                        when (swipe.drag(dy)) {
                            HomeSwipe.Direction.UP -> open()
                            HomeSwipe.Direction.DOWN -> gesture(HomeGesture.SWIPE_DOWN)
                            null -> Unit
                        }
                    },
                )
            }
            .pointerInput(gestures.doubleTap) {
                // Ohne die Geste wartet die Fläche nicht auf ein zweites Tippen.
                val doubleTap: ((Offset) -> Unit)? = if (gestures.doubleTap) {
                    { gesture(HomeGesture.DOUBLE_TAP) }
                } else {
                    null
                }
                detectTapGestures(onDoubleTap = doubleTap, onLongPress = { longPress() })
            },
    ) {
        content(openApps)
    }
}

/**
 * Startmenü: Hintergrund, Standard-Startbildschirm, versteckte Apps und „Einstellungen“ (öffnet die Einstellungsseite,
 * dort auch das Layout des App-Menüs). Ohne Benachrichtigungs-Zugriff ([notificationAccess]) folgt „Benachrichtigungen
 * freigeben“ (öffnet die Einstellung des Zugriffs); mit Zugriff fehlt der Eintrag. Gibt es beim Auto-Update etwas zu
 * tippen ([update], Schritt 11), steht „Update auf X.Y.Z installieren“ (nach einem Fehler „… erneut versuchen“) als
 * erster Eintrag. Blatt unten mit Ecken 20, Einträge 48 hoch mit Schrift 15, darunter die Version 12 gedimmt.
 */
@Composable
private fun HomeMenu(
    versionLabel: String,
    notificationAccess: Boolean,
    update: UpdateStatus,
    onWallpaper: () -> Unit,
    onHomeApp: () -> Unit,
    onHidden: () -> Unit,
    onSettings: () -> Unit,
    onAllowNotifications: () -> Unit,
    onUpdate: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(AtriumColors.DialogScrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(AtriumColors.Sheet, RoundedCornerShape(topStart = AtriumSize.CornerSheet, topEnd = AtriumSize.CornerSheet))
                // Klicks auf das Blatt selbst sollen es nicht schließen.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .navigationBarsPadding()
                .padding(vertical = 12.dp),
        ) {
            update.actionableVersion()?.let { version ->
                val label = if (update is UpdateStatus.Failed) R.string.update_retry else R.string.update_install
                MenuEntry(stringResource(label, version)) {
                    onClose()
                    onUpdate()
                }
            }
            MenuEntry(stringResource(R.string.home_menu_wallpaper)) {
                onClose()
                onWallpaper()
            }
            MenuEntry(stringResource(R.string.home_menu_home_app)) {
                onClose()
                onHomeApp()
            }
            // Schließen das Startmenü selbst (LauncherViewModel.openHidden, openSettings).
            MenuEntry(stringResource(R.string.home_menu_hidden), onHidden)
            MenuEntry(stringResource(R.string.settings_title), onSettings)
            if (!notificationAccess) {
                MenuEntry(stringResource(R.string.notifications_allow)) {
                    onClose()
                    onAllowNotifications()
                }
            }
            MenuEntry(stringResource(R.string.home_menu_close), onClose)
            Text(
                versionLabel,
                color = AtriumColors.TextDim,
                fontSize = AtriumType.Small,
                modifier = Modifier.padding(horizontal = MENU_ENTRY_PADDING, vertical = 8.dp),
            )
        }
    }
}

/** Rand links und rechts der Einträge des Startmenüs (Mockup: 24). */
private val MENU_ENTRY_PADDING = 24.dp

/** Eintrag des Startmenüs: mindestens 48 hoch (zweizeilig bei großer Schrift höher), Schrift 15. */
@Composable
private fun MenuEntry(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = AtriumSize.ListRow)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = MENU_ENTRY_PADDING, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, color = AtriumColors.Text, fontSize = AtriumType.Body)
    }
}
