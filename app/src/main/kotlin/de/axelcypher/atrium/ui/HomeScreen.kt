package de.axelcypher.atrium.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.calendar.CalendarEvent
import de.axelcypher.atrium.core.AgendaLists
import de.axelcypher.atrium.core.AgendaPlacement
import de.axelcypher.atrium.core.HiraganaClock
import de.axelcypher.atrium.core.HiraganaTime
import de.axelcypher.atrium.core.HomeApps
import de.axelcypher.atrium.core.HomeSlot
import de.axelcypher.atrium.core.NotificationDots
import de.axelcypher.atrium.core.ProfileKind
import de.axelcypher.atrium.icons.IconSource
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale
import android.icu.text.DateFormat as IcuDateFormat
import android.icu.util.TimeZone as IcuTimeZone

/** Knopf und Symbol der Schnellzugriffe (docs/design.md, „Startseite“). */
private val SHORTCUT_BUTTON = 48.dp
private val SHORTCUT_ICON = 32.dp

/** Knopf und Symbol im Dock. */
private val DOCK_BUTTON = 52.dp
private val DOCK_ICON = 30.dp

/** Schriftgröße der senkrechten Uhrzeit; Spaltenbreite und Zeichenabstand hängen an ihr. */
private val CLOCK_SIZE = 27.sp
private const val CLOCK_COLUMN_WIDTH = 1.3f

/** Abstand der Uhrzeit zum rechten Rand und zum Datum darüber. */
private val CLOCK_END = 34.dp
private val CLOCK_TOP = 36.dp
private const val CLOCK_CHAR_GAP = 0.06f

/** Schatten der Symbole und des „+“: Weichzeichnung und Versatz nach unten. */
private val ICON_SHADOW_BLUR = 2.dp
private val SHADOW_OFFSET = 1.dp

/** Schatten des Texts: Weichzeichnung. */
private val TEXT_SHADOW_BLUR = 3.dp

/** Lage der Kalender-Listen: unter der Statusleiste und seitlich (docs/design.md, „Startseite“). */
private val AGENDA_TOP = 456.dp
private val AGENDA_SIDE = 26.dp

/** Mindestabstand der Listen unter Schnellzugriffen und Datum, über dem Dock und zu den Spalten der Uhrzeit. */
private val AGENDA_TOP_GAP = 16.dp
private val AGENDA_DOCK_GAP = 16.dp
private val AGENDA_CLOCK_GAP = 8.dp

/** Datum und Uhrzeit in der japanischen Systemschrift: Sprache des Texts Japanisch. */
private val JAPANESE = LocaleList(Locale.JAPANESE.toLanguageTag())

/**
 * Startseite nach Entwurf A (Schritt 05, docs/architecture.md, „Startseite“): rechts oben Datum und darunter die Uhrzeit
 * senkrecht in Hiragana, links oben drei Schnellzugriffe, unten das Dock mit zwei Reihen zu fünf Plätzen. Darunter links
 * die Kalender-Listen ([agenda], Schritt 06), ohne Berechtigung ([calendarAllowed]) „Kalender freigeben“.
 *
 * Tippen auf einen belegten Platz startet die App, langes Drücken öffnet das Menü des Platzes ([slotMenu]). Solange
 * [home] `null` ist (Plätze oder App-Liste noch nicht geladen), zeigen die Plätze nichts. [openApps] ist die Aktion
 * „Apps öffnen“ für Bedienungshilfen; sie hängt an Datum und Uhrzeit und an jedem Platz. Liegt eine Ebene darüber
 * ([covered]: App-Menü, Startmenü, versteckte Apps, Auswahl-Liste), ist die Startseite für Bedienungshilfen ausgeblendet,
 * sonst führte das Weiterwischen aus der Ebene auf Plätze darunter. Apps mit Benachrichtigungen ([dots]) tragen auf
 * ihrem Platz einen Punkt (Schritt 07).
 */
@Composable
fun HomeScreen(
    now: LocalDateTime,
    use24Hour: Boolean,
    covered: Boolean,
    home: HomeApps<InstalledApp>?,
    icons: IconSource,
    slotMenu: HomeSlot?,
    agenda: AgendaLists<CalendarEvent>,
    calendarAllowed: Boolean,
    dots: NotificationDots,
    actions: LauncherActions,
    openApps: CustomAccessibilityAction,
    modifier: Modifier = Modifier,
) {
    // Sichere Fläche: Abstände oben ab der Statusleiste, unten ab der Navigationsleiste.
    Box(
        modifier
            .fillMaxSize()
            .then(if (covered) Modifier.clearAndSetSemantics {} else Modifier)
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
    ) {
        val slotButton = @Composable { slot: HomeSlot, button: Dp, icon: Dp ->
            SlotButton(slot, home, button, icon, icons, dots, menuOpen = slotMenu == slot, actions, openApps)
        }
        val time = remember(now) { HiraganaClock.of(now) }
        val spoken = spokenDateTime(now, use24Hour)
        val shadow = homeTextShadow()
        val style = remember(shadow) { TextStyle(color = AtriumColors.HomeText, localeList = JAPANESE, shadow = shadow) }

        // Schnellzugriffe, Datum, Uhrzeit, Listen und Dock teilen sich die Fläche (homeLayout): Die Listen bleiben unter
        // Schnellzugriffen und Datum und weichen der Uhrzeit und dem Dock aus.
        Layout(
            contents = listOf(
                {
                    Column(
                        Modifier.padding(start = 22.dp, top = 26.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        repeat(HomeSlot.Group.SHORTCUT.size) {
                            slotButton(HomeSlot.shortcut(it), SHORTCUT_BUTTON, SHORTCUT_ICON)
                        }
                    }
                },
                { DateBlock(time, style, spoken, openApps) },
                { Clock(time, style) },
                { HomeAgenda(agenda, calendarAllowed, use24Hour, actions, openApps) },
                {
                    Column(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        (0 until HomeSlot.Group.DOCK.size).chunked(HomeSlot.DOCK_COLUMNS).forEach { row ->
                            Row(Modifier.fillMaxWidth()) {
                                row.forEach { index ->
                                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        slotButton(HomeSlot.dock(index), DOCK_BUTTON, DOCK_ICON)
                                    }
                                }
                            }
                        }
                    }
                },
            ),
            modifier = Modifier.fillMaxSize(),
            measurePolicy = homeLayout,
        )
    }
}

/**
 * Lage der Teile der Startseite: links oben die Schnellzugriffe, rechts oben das Datum und [CLOCK_TOP] darunter die
 * Uhrzeit, unten das Dock, dazwischen die Zeilen der Kalender-Listen (jede Zeile ein eigener Knoten, [HomeAgenda]). Wo
 * die Zeilen liegen, rechnet [AgendaPlacement] (in `core` getestet): ab [AGENDA_TOP] wie im Entwurf; reicht der Platz bis
 * [AGENDA_DOCK_GAP] über dem Dock nicht (kleines Gerät, große Schrift), rücken sie nach oben, aber höchstens bis
 * [AGENDA_TOP_GAP] unter Schnellzugriffe und Datum. Was dann nicht passt, entfällt. Zeilen neben der Uhrzeit (lange
 * Uhrzeiten reichen weit nach unten) enden [AGENDA_CLOCK_GAP] vor ihren Spalten, statt darunter zu laufen.
 */
private val homeLayout = MultiContentMeasurePolicy { (shortcutParts, dateParts, clockParts, rows, dockParts), constraints ->
    val loose = constraints.copy(minWidth = 0, minHeight = 0)
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val shortcuts = shortcutParts.single().measure(loose)
    val date = dateParts.single().measure(loose)
    val clock = clockParts.single().measure(loose)
    val dock = dockParts.single().measure(loose)
    val clockTop = date.height + CLOCK_TOP.roundToPx()
    val dockTop = height - dock.height

    val side = AGENDA_SIDE.roundToPx()
    val fullWidth = (width - 2 * side).coerceAtLeast(0)
    val besideClock = (width - clock.width - AGENDA_CLOCK_GAP.roundToPx() - side).coerceIn(0, fullWidth)
    val spots = AgendaPlacement.rows(
        heights = rows.map { it.minIntrinsicHeight(fullWidth) },
        preferredTop = AGENDA_TOP.roundToPx(),
        floor = maxOf(shortcuts.height, date.height) + AGENDA_TOP_GAP.roundToPx(),
        limit = dockTop - AGENDA_DOCK_GAP.roundToPx(),
        clockBottom = clockTop + clock.height,
    )
    // Zeilen ohne Platz werden nicht gemessen und nicht gesetzt.
    val placed = rows.zip(spots).mapNotNull { (row, spot) ->
        spot?.let { row.measure(Constraints(maxWidth = if (it.besideClock) besideClock else fullWidth)) to it.y }
    }

    layout(width, height) {
        shortcuts.place(0, 0)
        date.place(width - date.width, 0)
        clock.place(width - clock.width, clockTop)
        placed.forEach { (row, y) -> row.place(side, y) }
        dock.place(0, dockTop)
    }
}

/**
 * Datum rechts oben: Wochentag, Tag als Zahl und Monat, zueinander mittig. Bedienungshilfen lesen hier Datum und Uhrzeit
 * in der Gerätesprache vor ([spoken]), nicht die Hiragana; dazu die Aktion „Apps öffnen“ ([openApps]).
 */
@Composable
private fun DateBlock(time: HiraganaTime, style: TextStyle, spoken: String, openApps: CustomAccessibilityAction) {
    Column(
        Modifier
            .padding(top = 20.dp, end = 28.dp)
            .clearAndSetSemantics {
                contentDescription = spoken
                customActions = listOf(openApps)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(time.weekday, style = style.copy(fontSize = 24.sp, fontWeight = FontWeight.Medium))
        Text(
            time.day.toString(),
            style = style.copy(
                fontSize = 88.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 88.sp,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            ),
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )
        Text(time.month, style = style.copy(fontSize = 21.sp, fontWeight = FontWeight.Medium))
    }
}

/**
 * Uhrzeit unter dem Datum in zwei senkrechten Spalten: links die Stunde, rechts die Minuten. Sie spricht nicht selbst,
 * das Datum ([DateBlock]) liest sie mit vor.
 */
@Composable
private fun Clock(time: HiraganaTime, style: TextStyle) {
    Row(Modifier.padding(end = CLOCK_END).clearAndSetSemantics {}) {
        VerticalText(time.hour, style)
        VerticalText(time.minutes, style)
    }
}

/**
 * Eine senkrechte Spalte der Uhrzeit: ein Zeichen je Zeile, mittig in der Spalte (Breite 1.3 × Schriftgröße,
 * Zeichenabstand 6 % der Schriftgröße). Kleine Kana (っ, ゅ, ょ) stehen wie alle anderen mittig, nicht versetzt. Die
 * Hiragana liegen alle im Basisbereich von Unicode, ein `Char` ist also ein Zeichen (Test in `core`).
 */
@Composable
private fun VerticalText(text: String, style: TextStyle) {
    val (width, gap) = with(LocalDensity.current) {
        (CLOCK_SIZE * CLOCK_COLUMN_WIDTH).toDp() to (CLOCK_SIZE * CLOCK_CHAR_GAP).toDp()
    }
    val charStyle = style.copy(
        fontSize = CLOCK_SIZE,
        fontWeight = FontWeight.Medium,
        lineHeight = CLOCK_SIZE,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
    Column(
        Modifier.width(width),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        text.forEach { Text(it.toString(), style = charStyle) }
    }
}

/**
 * Datum und Uhrzeit in der Gerätesprache, z. B. „Freitag, 11. Dezember, 18:16“; Uhrzeit nach der 24-Stunden-Einstellung
 * ([use24Hour], vom ViewModel mit der Uhr gelesen, damit ein Umstellen sofort gilt).
 */
@Composable
private fun spokenDateTime(now: LocalDateTime, use24Hour: Boolean): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(now, locale, use24Hour) {
        "${formatSkeleton(now, "EEEEdMMMM", locale)}, ${formatSkeleton(now, timeSkeleton(use24Hour), locale)}"
    }
}

/** ICU-Skelett der Uhrzeit für Bedienungshilfen nach der 24-Stunden-Einstellung. */
internal fun timeSkeleton(use24Hour: Boolean): String = if (use24Hour) "Hm" else "hm"

/**
 * [time] nach dem ICU-Skelett [skeleton] in [locale], z. B. „Freitag, 11. Dezember“ für `EEEEdMMMM`. Die Felder von
 * [time] erscheinen unverändert: als UTC gelesen und in UTC formatiert, ohne Umweg über eine Zeitzone.
 */
internal fun formatSkeleton(time: LocalDateTime, skeleton: String, locale: Locale): String {
    val date = Date(time.toInstant(ZoneOffset.UTC).toEpochMilli())
    return IcuDateFormat.getInstanceForSkeleton(skeleton, locale).apply { timeZone = IcuTimeZone.GMT_ZONE }.format(date)
}

/** Textschatten der Startseite (Datum, Uhrzeit, Kalender-Listen): Schwarz 85 %, 1 nach unten, 3 weich. */
@Composable
internal fun homeTextShadow(): Shadow {
    val density = LocalDensity.current
    return remember(density) {
        with(density) { Shadow(AtriumColors.HomeTextShadow, Offset(0f, SHADOW_OFFSET.toPx()), TEXT_SHADOW_BLUR.toPx()) }
    }
}

/**
 * Ein Platz der Startseite: belegt das Symbol der App, leer (oder App fehlt) ein schwaches „+“. Tippen startet die App
 * (mit den Grenzen des Knopfs für die Animation), auf einem leeren Platz tut es nichts. Langes Drücken öffnet das Menü
 * am Platz: „App wählen …“, bei belegtem Platz „App-Info“ (nur wenn es die App gibt) und „Leeren“. Hat das Paket der App
 * im selben Profil Benachrichtigungen ([dots]), trägt das Symbol einen Punkt.
 */
@Composable
private fun SlotButton(
    slot: HomeSlot,
    home: HomeApps<InstalledApp>?,
    size: Dp,
    iconSize: Dp,
    icons: IconSource,
    dots: NotificationDots,
    menuOpen: Boolean,
    actions: LauncherActions,
    openApps: CustomAccessibilityAction,
) {
    if (home == null) {
        Spacer(Modifier.size(size))
        return
    }
    val app = home[slot]
    val position = remember { RowPosition() }
    val label = app?.let { appLabel(it) } ?: stringResource(R.string.slot_empty)
    val dot = app != null && dots.hasDot(app.entry.key)
    val state = appState(paused = app?.paused == true, dot = dot)
    val chooseLabel = stringResource(R.string.slot_choose)
    val editLabel = stringResource(R.string.slot_edit)
    val haptics = LocalHapticFeedback.current
    Box {
        Box(
            Modifier
                .size(size)
                .onGloballyPositioned { position.coordinates = it }
                .then(
                    if (app != null) {
                        Modifier.combinedClickable(
                            onClick = { actions.launch(app, position.screenBounds()) },
                            onLongClickLabel = editLabel,
                            onLongClick = { actions.openSlotMenu(slot) },
                        )
                    } else {
                        // Leer: nur langes Drücken. Ohne Tipp-Aktion bieten Bedienungshilfen kein wirkungsloses
                        // „Doppeltippen zum Aktivieren“ an, sondern das lange Drücken mit „App wählen …“. Die Haptik
                        // gibt combinedClickable beim belegten Platz selbst, hier von Hand.
                        Modifier
                            .pointerInput(slot) {
                                detectTapGestures(
                                    onLongPress = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        actions.openSlotMenu(slot)
                                    },
                                )
                            }
                            .semantics {
                                onLongClick(label = chooseLabel) {
                                    actions.openSlotMenu(slot)
                                    true
                                }
                            }
                    },
                )
                .semantics {
                    contentDescription = label
                    if (state != null) stateDescription = state
                    customActions = listOf(openApps)
                },
            contentAlignment = Alignment.Center,
        ) {
            // Nur der Platz spricht (Name oder „Leerer Platz“), nicht „+“ oder das Kürzel darin.
            Box(Modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                if (app != null) HomeIcon(app, icons, iconSize, dot) else EmptyMark()
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = actions::closeSlotMenu) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.slot_choose)) },
                onClick = { actions.openPicker(slot) },
            )
            if (app != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.app_menu_info)) },
                    onClick = {
                        actions.closeSlotMenu()
                        actions.showDetails(app)
                    },
                )
            }
            if (home.isAssigned(slot)) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.slot_clear)) },
                    onClick = { actions.clearSlot(slot) },
                )
            }
        }
    }
}

/** Name einer App für Bedienungshilfen, mit dem Hinweis „Arbeit“ oder „Klon“. */
@Composable
private fun appLabel(app: InstalledApp): String = when (app.entry.profile) {
    ProfileKind.MAIN -> app.entry.label
    ProfileKind.WORK -> "${app.entry.label}, ${stringResource(R.string.work_badge)}"
    ProfileKind.CLONE -> "${app.entry.label}, ${stringResource(R.string.clone_badge)}"
}

/**
 * Symbol einer App auf der Startseite ([iconLook], wie im App-Menü), ohne Kachel, mit Schatten: darunter eine schwarz
 * gefärbte, weichgezeichnete Kopie. Pausiert 40 % deckend; lässt sich gar kein Symbol zeichnen, das Kürzel. [dot] zeigt
 * den Benachrichtigungspunkt wie im App-Menü, pausiert ebenso gedämpft.
 */
@Composable
private fun HomeIcon(app: InstalledApp, icons: IconSource, size: Dp, dot: Boolean) {
    Box(if (app.paused) Modifier.alpha(PAUSED_ICON_ALPHA) else Modifier, contentAlignment = Alignment.Center) {
        when (val look = iconLook(app, icons)) {
            is IconLook.Ready -> {
                val image = remember(look.bitmap) { look.bitmap.asImageBitmap() }
                Image(
                    image,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(AtriumColors.HomeIconShadow),
                    modifier = Modifier.size(size).shadowCopy(),
                )
                Image(image, contentDescription = null, modifier = Modifier.size(size))
            }
            IconLook.Missing -> MonogramTile(app.entry.label, size)
            IconLook.Loading -> Spacer(Modifier.size(size))
        }
        if (dot) NotificationDot(size, Modifier.align(Alignment.TopEnd))
    }
}

/** „+“ eines leeren Platzes: 20 groß, dünn, Weiß 35 %, mit Schatten wie die Symbole. */
@Composable
private fun EmptyMark() {
    Box(contentAlignment = Alignment.Center) {
        Text("+", color = AtriumColors.HomeIconShadow, fontSize = 20.sp, fontWeight = FontWeight.Light, modifier = Modifier.shadowCopy())
        Text("+", color = AtriumColors.EmptySlot, fontSize = 20.sp, fontWeight = FontWeight.Light)
    }
}

/** Lage und Weichzeichnung der Schatten-Kopie unter Symbol und „+“ (2 weich, 1 nach unten). */
private fun Modifier.shadowCopy(): Modifier =
    offset(y = SHADOW_OFFSET).blur(ICON_SHADOW_BLUR, BlurredEdgeTreatment.Unbounded)
