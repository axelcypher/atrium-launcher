package de.axelcypher.atrium.ui

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.calendar.CalendarEvent
import de.axelcypher.atrium.core.AgendaLists
import de.axelcypher.atrium.core.AreaError
import de.axelcypher.atrium.core.AreaSection
import de.axelcypher.atrium.core.Areas
import de.axelcypher.atrium.core.HomeApps
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.MenuContent
import de.axelcypher.atrium.core.MenuLayout
import de.axelcypher.atrium.core.NotificationDots
import de.axelcypher.atrium.core.OpenAreas
import de.axelcypher.atrium.core.RailSelection
import de.axelcypher.atrium.core.UpdateStatus
import de.axelcypher.atrium.core.actionableVersion
import de.axelcypher.atrium.icons.IconSource
import de.axelcypher.atrium.media.NowPlaying
import java.time.LocalDateTime

/** Ab dieser Zugstrecke nach oben öffnet sich das App-Menü. */
private val SWIPE_TO_OPEN = 64.dp

/** Was der Startbildschirm anzeigt; alles kommt aus dem [de.axelcypher.atrium.LauncherViewModel]. */
data class LauncherState(
    /** Inhalt des App-Menüs im Layout, für das er gerechnet ist; ohne versteckte Apps. */
    val menu: MenuContent<InstalledApp>,
    /** Gewähltes Layout (Haken im Startmenü); das App-Menü zeichnet nach [MenuContent.layout]. */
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
    /** Startmenü zeigt die Auswahl der Layouts. */
    val choosingLayout: Boolean,
    val hiddenOpen: Boolean,
    val versionLabel: String,
    /** Uhrzeit der Startseite auf die Minute. */
    val now: LocalDateTime,
    /** 24-Stunden-Einstellung des Systems, für das Vorlesen der Uhrzeit. */
    val use24Hour: Boolean,
    /** Plätze der Startseite mit ihren Apps; `null`, bis Plätze und App-Liste geladen sind. */
    val home: HomeApps<InstalledApp>?,
    /** Platz, dessen Menü offen ist. */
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
    /** Benachrichtigungs-Zugriff freigeschaltet; sonst steht im Startmenü „Benachrichtigungen freigeben“. */
    val notificationAccess: Boolean,
    /** Benachrichtigungspunkte je Paket und Profil (ohne Zugriff keine). */
    val dots: NotificationDots,
    /** Musik-Karte des App-Menüs; `null` ohne Sitzung oder ohne Zugriff. */
    val nowPlaying: NowPlaying?,
    /** Auto-Update (Schritt 11); ist etwas zu tippen, steht im Startmenü „Update auf … installieren“. */
    val update: UpdateStatus,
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
    /** Wählt das Layout des App-Menüs (Startmenü). */
    fun setLayout(layout: MenuLayout)
    /** Klappt im Akkordeon den Abschnitt [key] auf oder zu; [sections] wie gerade gezeigt. */
    fun toggleArea(key: String, sections: List<AreaSection<*>>)
    /** Zeigt im Startmenü die Auswahl der Layouts. */
    fun chooseLayout()
    /** Zurück von der Auswahl der Layouts zu den Einträgen des Startmenüs. */
    fun leaveLayoutChoice()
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
    /** „Leeren“: [slot] wird leer. */
    fun clearSlot(slot: HomeSlot)
    /** Ziehen oder „Nach vorn/hinten verschieben“: die App von [from] nach [to]; ist [to] belegt, tauschen beide. */
    fun moveSlot(from: HomeSlot, to: HomeSlot)
    /** „Kalender freigeben“: fragt nach `READ_CALENDAR`, ist das gesperrt, öffnet es die App-Info von Atrium. */
    fun allowCalendar()
    /** Öffnet [event] in der Kalender-App; gibt es keine, eine kurze Meldung. */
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
}

/**
 * Startbildschirm: Hintergrundbild mit der Startseite (Schritt 05: Datum, Uhrzeit, Schnellzugriffe, Dock; Schritt 06:
 * Kalender-Listen). Wischen nach oben öffnet überall das App-Menü, langes Drücken außerhalb der Plätze das Startmenü
 * (mit den versteckten Apps, Schritt 03, dem Layout des App-Menüs, Schritt 04, und ohne Zugriff „Benachrichtigungen
 * freigeben“, Schritt 07). Darüber liegen App-Menü (mit Punkten und Musik-Karte), versteckte Apps und die Auswahl-Liste
 * der Plätze.
 */
@Composable
fun LauncherScreen(state: LauncherState, actions: LauncherActions) {
    val anyOpen = state.menuOpen || state.homeMenuOpen || state.hiddenOpen ||
        state.slotMenu != null || state.pickerSlot != null
    BackHandler(enabled = anyOpen) { actions.goHome() }
    // Später angemeldet, hat also Vorrang: aus der Auswahl der Layouts zurück zu den Einträgen.
    BackHandler(enabled = state.homeMenuOpen && state.choosingLayout) { actions.leaveLayoutChoice() }

    // Ziehen auf der Startseite (Schritt 12): Solange ein Symbol angehoben ist, öffnet die Fläche nichts.
    val slotDrag = remember { SlotDragState() }
    Box(Modifier.fillMaxSize()) {
        HomeSurface(
            onOpenMenu = { if (!slotDrag.active) actions.openMenu() },
            onHomeMenu = { if (!slotDrag.active) actions.openHomeMenu() },
        ) { openApps ->
            HomeScreen(
                now = state.now,
                use24Hour = state.use24Hour,
                covered = state.menuOpen || state.homeMenuOpen || state.hiddenOpen || state.pickerSlot != null,
                home = state.home,
                icons = state.icons,
                slotMenu = state.slotMenu,
                agenda = state.agenda,
                calendarAllowed = state.calendarAllowed,
                dots = state.dots,
                slotDrag = slotDrag,
                actions = actions,
                openApps = openApps,
            )
        }

        AnimatedVisibility(
            visible = state.menuOpen,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            AppMenu(
                content = state.menu,
                areas = state.areas,
                icons = state.icons,
                query = state.query,
                openAreas = state.openAreas,
                railSelection = state.railSelection,
                dots = state.dots,
                nowPlaying = state.nowPlaying,
                actions = actions,
                modifier = Modifier.blockTouchesBelow(),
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

        AnimatedVisibility(visible = state.homeMenuOpen, enter = fadeIn(), exit = fadeOut()) {
            HomeMenu(
                versionLabel = state.versionLabel,
                layout = state.layout,
                choosingLayout = state.choosingLayout,
                notificationAccess = state.notificationAccess,
                update = state.update,
                onChooseLayout = actions::chooseLayout,
                onWallpaper = actions::changeWallpaper,
                onHomeApp = actions::chooseHomeApp,
                onHidden = actions::openHidden,
                onLayout = actions::setLayout,
                onAllowNotifications = actions::allowNotifications,
                onUpdate = actions::installUpdate,
                onClose = actions::closeHomeMenu,
            )
        }
    }
}

/**
 * Macht eine Ebene über der Startseite auf ihrer ganzen Fläche zum Ziel für Berührungen: Teile ohne eigene Bedienung
 * (Titel, Ränder, „Keine App gefunden“) reichen ein Tippen sonst an die Plätze der Startseite darunter weiter. Wartet
 * nur und verbraucht nichts, die Bedienelemente der Ebene bekommen alles wie bisher.
 */
private fun Modifier.blockTouchesBelow(): Modifier = pointerInput(Unit) {
    awaitEachGesture { awaitFirstDown(requireUnconsumed = false) }
}

/**
 * Fläche der Startseite: Wischen nach oben öffnet das App-Menü, überall, auch über Dock und Schnellzugriffen (die Plätze
 * geben das Ziehen weiter, solange kein Symbol angehoben ist). Langes Drücken öffnet das Startmenü, wo kein Platz es
 * selbst nimmt. [content] bekommt die Aktion „Apps öffnen“ für Bedienungshilfen und hängt sie an seine Elemente: Eine
 * Fläche ohne eigenen Text erreichen Bedienungshilfen nicht.
 */
@Composable
private fun HomeSurface(
    onOpenMenu: () -> Unit,
    onHomeMenu: () -> Unit,
    content: @Composable BoxScope.(openApps: CustomAccessibilityAction) -> Unit,
) {
    val open by rememberUpdatedState(onOpenMenu)
    val longPress by rememberUpdatedState(onHomeMenu)
    val threshold = with(LocalDensity.current) { SWIPE_TO_OPEN.toPx() }
    val label = stringResource(R.string.open_apps)
    val openApps = remember(label) {
        CustomAccessibilityAction(label) {
            open()
            true
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(threshold) {
                var dragged = 0f
                var fired = false // höchstens einmal je Geste öffnen
                detectVerticalDragGestures(
                    onDragStart = {
                        dragged = 0f
                        fired = false
                    },
                    onVerticalDrag = { change, dy ->
                        change.consume()
                        dragged += dy
                        if (!fired && dragged <= -threshold) {
                            fired = true
                            open()
                        }
                    },
                )
            }
            .pointerInput(Unit) { detectTapGestures(onLongPress = { longPress() }) },
    ) {
        content(openApps)
    }
}

/**
 * Startmenü: Hintergrund, Standard-Startbildschirm, versteckte Apps und „Layout des App-Menüs“. Dieser Eintrag zeigt an
 * derselben Stelle die vier Layouts, das aktive mit Haken; die Wahl gilt sofort und schließt das Menü. Die
 * Einstellungsseite (Schritt 08) übernimmt diese Auswahl. Ohne Benachrichtigungs-Zugriff ([notificationAccess]) folgt
 * „Benachrichtigungen freigeben“ (öffnet die Einstellung des Zugriffs); mit Zugriff fehlt der Eintrag. Gibt es beim
 * Auto-Update etwas zu tippen ([update], Schritt 11), steht „Update auf X.Y.Z installieren“ (nach einem Fehler „… erneut
 * versuchen“) als erster Eintrag.
 */
@Composable
private fun HomeMenu(
    versionLabel: String,
    layout: MenuLayout,
    choosingLayout: Boolean,
    notificationAccess: Boolean,
    update: UpdateStatus,
    onChooseLayout: () -> Unit,
    onWallpaper: () -> Unit,
    onHomeApp: () -> Unit,
    onHidden: () -> Unit,
    onLayout: (MenuLayout) -> Unit,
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
                .background(AtriumColors.Sheet, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                // Klicks auf das Blatt selbst sollen es nicht schließen.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .navigationBarsPadding()
                .padding(vertical = 12.dp),
        ) {
            if (choosingLayout) {
                Text(
                    stringResource(R.string.home_menu_layout),
                    color = AtriumColors.TextDim,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
                )
                Column(Modifier.selectableGroup()) {
                    MenuLayout.entries.forEach { option ->
                        LayoutEntry(layoutName(option), selected = option == layout) {
                            onLayout(option)
                            onClose()
                        }
                    }
                }
            } else {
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
                // Schließt das Startmenü selbst (LauncherViewModel.openHidden).
                MenuEntry(stringResource(R.string.home_menu_hidden), onHidden)
                MenuEntry(stringResource(R.string.home_menu_layout), onClick = onChooseLayout)
                if (!notificationAccess) {
                    MenuEntry(stringResource(R.string.notifications_allow)) {
                        onClose()
                        onAllowNotifications()
                    }
                }
            }
            MenuEntry(stringResource(R.string.home_menu_close), onClose)
            Text(
                versionLabel,
                color = AtriumColors.TextDim,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun MenuEntry(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = AtriumColors.Text,
        fontSize = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
    )
}

/** Ein Layout zur Wahl im Startmenü, das aktive mit Haken; für Bedienungshilfen ein Auswahlknopf. */
@Composable
private fun LayoutEntry(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = AtriumColors.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
        if (selected) Text("✓", color = AtriumColors.Text, fontSize = 16.sp, modifier = Modifier.clearAndSetSemantics {})
    }
}

/** Name eines Layouts in der Auswahl. */
@Composable
private fun layoutName(layout: MenuLayout): String = stringResource(
    when (layout) {
        MenuLayout.ACCORDION -> R.string.layout_accordion
        MenuLayout.ALPHABET -> R.string.layout_alphabet
        MenuLayout.RAIL_LEFT -> R.string.layout_rail_left
        MenuLayout.RAIL_RIGHT -> R.string.layout_rail_right
    },
)
