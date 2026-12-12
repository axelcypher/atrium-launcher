package de.axelcypher.atrium.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.HomeTile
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
import kotlin.math.roundToInt
import android.icu.text.DateFormat as IcuDateFormat
import android.icu.util.TimeZone as IcuTimeZone

/*
 * Maße der Startseite (Schritt 24, kompakt wie alle Latinum-Apps, docs/design.md, „Startseite“), in der sicheren Fläche:
 * oben ab der Unterkante der Statusleiste, unten ab der Oberkante der Navigationsleiste.
 */

/** Knopf und Symbol der Schnellzugriffe. */
private val SHORTCUT_BUTTON = 40.dp
internal val SHORTCUT_ICON = 26.dp

/** Abstand der Schnellzugriffe zueinander, zum linken Rand und nach oben. */
private val SHORTCUT_GAP = 12.dp
private val SHORTCUT_START = 20.dp
private val SHORTCUT_TOP = 22.dp

/** Platz und Symbol im Dock; geladen wird in [ICON_BITMAP_SIZE] (AppMenu.kt), nie hochskaliert. */
internal val DOCK_BUTTON = 52.dp
internal val DOCK_ICON = 40.dp

/** Abstand der Reihen im Dock und seitlicher Rand. */
private val DOCK_ROW_GAP = 12.dp
private val DOCK_SIDE = 20.dp

/** Abstand des Docks über der Navigationsleiste (im Entwurf 28 vom unteren Rand samt Navigationsleiste). */
private val DOCK_BOTTOM = 12.dp

/** Hervorhebung eines Platzes (Ziehen, „Platz wählen“): Ecken 12 wie die Bedienelemente. */
private val SLOT_HIGHLIGHT = RoundedCornerShape(AtriumSize.CornerControl)

/** Hinweis „Platz wählen“: Fläche wie ein Popup (Ecken 16). */
private val PLACE_HINT_SHAPE = RoundedCornerShape(AtriumSize.CornerCard)

/** Innenabstand des Hinweises „Platz wählen“, Abstand neben dem Symbol und zwischen den Zeilen. */
private val PLACE_HINT_PADDING_H = 20.dp
private val PLACE_HINT_PADDING_V = 12.dp
private val PLACE_HINT_ICON_GAP = 10.dp
private val PLACE_HINT_LINE_GAP = 4.dp

/** Größte Breite des Hinweises „Platz wählen“ mit einer Verknüpfung (Schritt 17); ein langer Name wird gekürzt. */
private val PLACE_HINT_WIDTH = 280.dp

/** „+“ eines leeren Platzes. */
private val EMPTY_MARK_SIZE = 18.sp

/** Abstand des Datums zum rechten Rand und nach oben. */
private val DATE_END = 24.dp
private val DATE_TOP = 16.dp

/** Schriftgrößen des Datums: Wochentag, Tag als Zahl, Monat. */
private val DATE_WEEKDAY_SIZE = 18.sp
private val DATE_DAY_SIZE = 64.sp
private val DATE_MONTH_SIZE = 16.sp

/** Abstand über und unter dem Tag als Zahl. */
private val DATE_DAY_ABOVE = 2.dp
private val DATE_DAY_BELOW = 6.dp

/** Schriftgröße der senkrechten Uhrzeit; Spaltenbreite (26) und Zeichenabstand hängen an ihr. */
private val CLOCK_SIZE = 20.sp
private const val CLOCK_COLUMN_WIDTH = 1.3f

/** Abstand der Uhrzeit zum rechten Rand und zum Datum darüber. */
private val CLOCK_END = 26.dp
private val CLOCK_TOP = 27.dp

/** Abstand der Zeichen einer Spalte: Zeilenhöhe 1.12 im Entwurf. */
private const val CLOCK_CHAR_GAP = 0.12f

/** Schatten der Symbole und des „+“: Weichzeichnung und Versatz nach unten. */
private val ICON_SHADOW_BLUR = 2.dp
private val SHADOW_OFFSET = 1.dp

/** Schatten des Texts: Weichzeichnung. */
private val TEXT_SHADOW_BLUR = 3.dp

/** Seitlicher Abstand der Kalender-Listen. */
private val AGENDA_SIDE = 22.dp

/** Mindestabstand der Listen unter Schnellzugriffen und Datum, über dem Dock und zu den Spalten der Uhrzeit. */
private val AGENDA_TOP_GAP = 16.dp
private val AGENDA_DOCK_GAP = 14.dp
private val AGENDA_CLOCK_GAP = 8.dp

/** Datum und Uhrzeit in der japanischen Systemschrift: Sprache des Texts Japanisch. */
private val JAPANESE = LocaleList(Locale.JAPANESE.toLanguageTag())

/**
 * Startseite nach Entwurf A (Schritt 05, docs/architecture.md, „Startseite“): rechts oben Datum und darunter die Uhrzeit
 * senkrecht in Hiragana, links oben drei Schnellzugriffe, unten das Dock mit zwei Reihen zu fünf Plätzen. Darunter links
 * die Kalender-Listen ([agenda], Schritt 06), ohne Berechtigung ([calendarAllowed]) „Kalender freigeben“.
 *
 * Tippen auf einen belegten Platz startet die App oder (Schritt 17) die Verknüpfung, langes Drücken öffnet sein Popup
 * (Schritt 16, gezeichnet in `LauncherScreen`) und hebt das Symbol an; Ziehen schließt das Popup und verschiebt den
 * Inhalt ([slotDrag], Schritt 12). Wählt die Startseite einen Platz für eine App oder Verknüpfung ([placing], „Auf die
 * Startseite“), sind alle Plätze hervorgehoben, darüber steht „Platz wählen“, und Tippen auf einen Platz legt sie dort
 * ab. Tippen auf die Uhr öffnet die
 * Uhr-App. Solange [home] `null` ist (Plätze oder App-Liste noch nicht geladen), zeigen die Plätze nichts. [openApps]
 * ist die Aktion „Apps öffnen“ für Bedienungshilfen; sie hängt an Datum und Uhrzeit und an jedem Platz. Liegt eine
 * Ebene darüber ([covered]: App-Menü, Startmenü, versteckte Apps, Auswahl-Liste, Popup), ist die Startseite für Bedienungshilfen
 * ausgeblendet, sonst führte das Weiterwischen aus der Ebene auf Plätze darunter. Apps mit Benachrichtigungen ([dots])
 * tragen auf ihrem Platz einen Punkt (Schritt 07).
 */
@Composable
fun HomeScreen(
    now: LocalDateTime,
    use24Hour: Boolean,
    covered: Boolean,
    home: HomeApps<HomeTile>?,
    icons: IconSource,
    placing: HomeTile?,
    agenda: AgendaLists<CalendarEvent>,
    calendarAllowed: Boolean,
    dots: NotificationDots,
    slotDrag: SlotDragState<HomeTile>,
    actions: LauncherActions,
    openApps: CustomAccessibilityAction,
    modifier: Modifier = Modifier,
) {
    // Sichere Fläche: Abstände oben ab der Statusleiste, unten ab der Navigationsleiste.
    Box(
        modifier
            .fillMaxSize()
            .then(if (covered) Modifier.clearAndSetSemantics {} else Modifier)
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .onGloballyPositioned { slotDrag.placeHome(it) },
    ) {
        val slotButton = @Composable { slot: HomeSlot, button: Dp, icon: Dp ->
            SlotButton(slot, home, button, icon, icons, dots, placing, slotDrag, actions, openApps)
        }
        val time = remember(now) { HiraganaClock.of(now) }
        val spoken = spokenDateTime(now, use24Hour)
        val clockLabel = stringResource(R.string.clock_open)
        val openClock = remember(clockLabel, actions) {
            CustomAccessibilityAction(clockLabel) {
                actions.openClock()
                true
            }
        }
        val shadow = homeTextShadow()
        val style = remember(shadow) { TextStyle(color = AtriumColors.HomeText, localeList = JAPANESE, shadow = shadow) }

        // Schnellzugriffe, Datum, Uhrzeit, Listen und Dock teilen sich die Fläche (homeLayout): Die Listen bleiben unter
        // Schnellzugriffen und Datum und weichen der Uhrzeit und dem Dock aus.
        Layout(
            contents = listOf(
                {
                    Column(
                        Modifier.padding(start = SHORTCUT_START, top = SHORTCUT_TOP),
                        verticalArrangement = Arrangement.spacedBy(SHORTCUT_GAP),
                    ) {
                        repeat(HomeSlot.Group.SHORTCUT.size) {
                            slotButton(HomeSlot.shortcut(it), SHORTCUT_BUTTON, SHORTCUT_ICON)
                        }
                    }
                },
                { DateBlock(time, style, spoken, openApps, openClock) },
                { Clock(time, style, actions) },
                { HomeAgenda(agenda, calendarAllowed, use24Hour, actions, openApps) },
                {
                    Column(
                        Modifier.fillMaxWidth().padding(start = DOCK_SIDE, end = DOCK_SIDE, bottom = DOCK_BOTTOM),
                        verticalArrangement = Arrangement.spacedBy(DOCK_ROW_GAP),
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
        // „Auf die Startseite“ (Schritt 16): Hinweis in der Mitte, solange ein Platz gewählt wird.
        if (placing != null) PlaceHint(placing, Modifier.align(Alignment.Center))
        // Über allem: das angehobene Symbol, das dem Finger folgt.
        LiftedIcon(slotDrag, home, icons, dots)
    }
}

/**
 * Hinweis „Platz wählen“, solange die Startseite einen Platz für [placing] wählen lässt: Fläche wie ein Popup (Blatt,
 * Ecken 16), Innenabstand 20/12, 15 sp. Bei einer Verknüpfung (Schritt 17, oft aus einer anderen App) steht darüber, was
 * abgelegt wird: ihr Symbol (20, Menü-Symbolgröße) und ihr Name in einer Zeile, darunter „Platz wählen“ in 13 sp gedimmt,
 * beides linksbündig. Bedienungshilfen lesen ihn beim Erscheinen vor.
 */
@Composable
private fun PlaceHint(placing: HomeTile, modifier: Modifier) {
    val hint = stringResource(R.string.slot_place_hint)
    val box = modifier
        .background(AtriumColors.Sheet, PLACE_HINT_SHAPE)
        .padding(horizontal = PLACE_HINT_PADDING_H, vertical = PLACE_HINT_PADDING_V)
    if (placing !is HomeTile.Shortcut) {
        Text(
            hint,
            color = AtriumColors.Text,
            fontSize = AtriumType.Body,
            modifier = box.semantics { liveRegion = LiveRegionMode.Polite },
        )
        return
    }
    val spoken = "${tileLabel(placing)}, $hint"
    Column(
        box.widthIn(max = PLACE_HINT_WIDTH).clearAndSetSemantics {
            contentDescription = spoken
            liveRegion = LiveRegionMode.Polite
        },
        horizontalAlignment = Alignment.Start,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon = placing.shortcut.icon
            if (icon != null) {
                Image(
                    remember(icon) { icon.asImageBitmap() },
                    contentDescription = null,
                    modifier = Modifier.size(AtriumSize.IconMenu),
                )
                Spacer(Modifier.width(PLACE_HINT_ICON_GAP))
            }
            Text(placing.label, color = AtriumColors.Text, fontSize = AtriumType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.size(PLACE_HINT_LINE_GAP))
        Text(hint, color = AtriumColors.TextDim, fontSize = AtriumType.Secondary)
    }
}

/**
 * Lage der Teile der Startseite: links oben die Schnellzugriffe, rechts oben das Datum und [CLOCK_TOP] darunter die
 * Uhrzeit, unten das Dock, dazwischen die Zeilen der Kalender-Listen (jede Zeile ein eigener Knoten, [HomeAgenda]). Wo
 * die Zeilen liegen, rechnet [AgendaPlacement] (in `core` getestet): unten, die letzte Zeile endet [AGENDA_DOCK_GAP] über
 * dem Dock (Schritt 12); reicht der Platz nicht (kleines Gerät, große Schrift), beginnen sie [AGENDA_TOP_GAP] unter
 * Schnellzugriffen und Datum, nie höher. Was dann nicht passt, entfällt. Zeilen neben der Uhrzeit (lange Uhrzeiten
 * reichen weit nach unten) enden [AGENDA_CLOCK_GAP] vor ihren Spalten, statt darunter zu laufen.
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
 * in der Gerätesprache vor ([spoken]), nicht die Hiragana; dazu die Aktionen „Uhr öffnen“ ([openClock], für die stumme
 * Uhrzeit) und „Apps öffnen“ ([openApps]). Tippen auf das Datum selbst tut nichts.
 */
@Composable
private fun DateBlock(
    time: HiraganaTime,
    style: TextStyle,
    spoken: String,
    openApps: CustomAccessibilityAction,
    openClock: CustomAccessibilityAction,
) {
    Column(
        Modifier
            .padding(top = DATE_TOP, end = DATE_END)
            .clearAndSetSemantics {
                contentDescription = spoken
                customActions = listOf(openClock, openApps)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(time.weekday, style = style.copy(fontSize = DATE_WEEKDAY_SIZE, fontWeight = FontWeight.Medium))
        Text(
            time.day.toString(),
            style = style.copy(
                fontSize = DATE_DAY_SIZE,
                fontWeight = FontWeight.Bold,
                lineHeight = DATE_DAY_SIZE,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            ),
            modifier = Modifier.padding(top = DATE_DAY_ABOVE, bottom = DATE_DAY_BELOW),
        )
        Text(time.month, style = style.copy(fontSize = DATE_MONTH_SIZE, fontWeight = FontWeight.Medium))
    }
}

/**
 * Uhrzeit unter dem Datum in zwei senkrechten Spalten: links die Stunde, rechts die Minuten. Sie spricht nicht selbst,
 * das Datum ([DateBlock]) liest sie mit vor und bietet „Uhr öffnen“. Tippen öffnet die Uhr-App
 * ([LauncherActions.openClock]), langes Drücken wie daneben das Startmenü (die Uhr nimmt es selbst, weil sie das Tippen
 * verbraucht); Wischen nach oben geht an die Fläche weiter. Ohne Kräuseln: Über den hohen Spalten sähe es wie ein Kasten
 * aus.
 */
@Composable
private fun Clock(time: HiraganaTime, style: TextStyle, actions: LauncherActions) {
    Row(
        Modifier
            .padding(end = CLOCK_END)
            .clearAndSetSemantics {}
            .combinedClickable(
                interactionSource = null,
                indication = null,
                onLongClick = actions::openHomeMenu,
                onClick = actions::openClock,
            ),
    ) {
        VerticalText(time.hour, style)
        VerticalText(time.minutes, style)
    }
}

/**
 * Eine senkrechte Spalte der Uhrzeit: ein Zeichen je Zeile, mittig in der Spalte (Breite 1.3 × Schriftgröße,
 * Zeichenabstand 12 % der Schriftgröße). Kleine Kana (っ, ゅ, ょ) stehen wie alle anderen mittig, nicht versetzt. Die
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
 * Ein Platz der Startseite: belegt das Symbol der App oder (Schritt 17) der Verknüpfung, leer (oder Inhalt fehlt) ein
 * schwaches „+“. Tippen startet App bzw. Verknüpfung (mit den Grenzen des Knopfs für die Animation), auf einem leeren
 * Platz tut es nichts. Langes Drücken öffnet das Popup des Platzes (Schritt 16, `LauncherScreen`): mit App ihre
 * Verknüpfungen und Aktionen, mit Verknüpfung „Vom Platz entfernen“, sonst „App wählen …“ und, wenn der Platz belegt
 * ist, „Vom Platz entfernen“. Auf einem belegten Platz hebt es zugleich das Symbol an ([slotDrag]); mit
 * Ziehen schließt das Popup, das Symbol folgt dem Finger ([LiftedIcon]) und Loslassen über einem anderen Platz
 * verschiebt bzw. tauscht. Hat das Paket der App im selben Profil Benachrichtigungen ([dots]), trägt das Symbol einen
 * Punkt. Beim Wählen eines Platzes ([placing]) ist jeder Platz hervorgehoben und Tippen legt die App ab („Hier ablegen“).
 *
 * Beim Ziehen ist der Platz unter dem Finger hervorgehoben; der eigene zeigt sein Symbol so lange nicht. Bedienungshilfen
 * bekommen an einem belegten Platz statt des Ziehens „Nach vorn verschieben“ und „Nach hinten verschieben“ (ein Platz in
 * der Reihenfolge Schnellzugriffe, dann Dock; tauscht mit dem Nachbarn; fehlt am ersten bzw. letzten Platz).
 */
@Composable
private fun SlotButton(
    slot: HomeSlot,
    home: HomeApps<HomeTile>?,
    size: Dp,
    iconSize: Dp,
    icons: IconSource,
    dots: NotificationDots,
    placing: HomeTile?,
    slotDrag: SlotDragState<HomeTile>,
    actions: LauncherActions,
    openApps: CustomAccessibilityAction,
) {
    if (home == null) {
        Spacer(Modifier.size(size))
        return
    }
    val app = home[slot]
    val position = remember { RowPosition() }
    // Für das Ziehen (Schritt 18): die Belegung, wie sie gerade ist, nicht wie beim Anlegen der Berührung.
    val currentHome by rememberUpdatedState(home)
    val label = when (app) {
        null -> stringResource(R.string.slot_empty)
        is HomeTile.Folder -> folderDescription(app.folder.name, app.apps.size)
        else -> tileLabel(app)
    }
    val dot = app != null && hasDot(app, dots)
    val state = appState(paused = app?.paused == true, dot = dot)
    val chooseLabel = stringResource(R.string.slot_choose)
    val editLabel = stringResource(R.string.slot_edit)
    val forwardLabel = stringResource(R.string.slot_move_forward)
    val backLabel = stringResource(R.string.slot_move_back)
    val placeLabel = stringResource(R.string.slot_place_here)
    val a11yActions = remember(slot, app != null, placing != null, openApps, forwardLabel, backLabel, actions) {
        listOf(openApps) + if (app == null || placing != null) {
            emptyList()
        } else {
            listOfNotNull(
                slot.previous?.let { to -> moveAction(forwardLabel) { actions.moveSlot(slot, to) } },
                slot.next?.let { to -> moveAction(backLabel) { actions.moveSlot(slot, to) } },
            )
        }
    }
    val lifted = slotDrag.lifted == slot
    val highlighted = slotDrag.target == slot || placing != null
    // Schritt 18: Über diesem Platz lange genug gehalten, legt Loslassen einen Ordner an.
    val armed = slotDrag.armed == slot
    val openFolderLabel = stringResource(R.string.folder_open)
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(size)
            .onGloballyPositioned {
                position.coordinates = it
                slotDrag.place(slot, it)
            }
            .then(
                when {
                    armed -> Modifier.background(AtriumColors.SlotArmed, SLOT_HIGHLIGHT)
                    highlighted -> Modifier.background(AtriumColors.RailSelected, SLOT_HIGHLIGHT)
                    else -> Modifier
                },
            )
            .then(
                if (placing != null) {
                    // „Auf die Startseite“: jeder Platz ist ein Ziel, ein belegter wird ersetzt.
                    Modifier.clickable(onClickLabel = placeLabel) { actions.place(placing, slot) }
                } else if (app != null) {
                    // Tippen über clickable; langes Drücken und Ziehen über slotDrag, das dahinter steht und die
                    // Berührung deshalb zuerst bekommt.
                    Modifier
                        .clickable(
                            onClickLabel = openFolderLabel.takeIf { app is HomeTile.Folder },
                            onClick = { start(app, position.screenBounds(), actions) },
                        )
                        .slotDrag(slot, slotDrag, position, haptics, actions) { currentHome.slots }
                        .semantics {
                            onLongClick(label = editLabel) {
                                actions.openSlotMenu(slot)
                                true
                            }
                        }
                } else {
                    // Leer: nur langes Drücken. Ohne Tipp-Aktion bieten Bedienungshilfen kein wirkungsloses
                    // „Doppeltippen zum Aktivieren“ an, sondern das lange Drücken mit „App wählen …“.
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
                customActions = a11yActions
            },
        contentAlignment = Alignment.Center,
    ) {
        // Nur der Platz spricht (Name oder „Leerer Platz“), nicht „+“ oder das Kürzel darin. Angehoben liegt das
        // Symbol über der Startseite (LiftedIcon), hier bleibt der Platz so lange frei.
        Box(Modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            when {
                lifted -> Unit
                app != null -> TileIcon(app, icons, iconSize, dot)
                else -> EmptyMark()
            }
        }
    }
}

/** Aktion für Bedienungshilfen, die [move] ausführt. */
private fun moveAction(label: String, move: () -> Unit) = CustomAccessibilityAction(label) {
    move()
    true
}

/**
 * Das angehobene Symbol beim Ziehen ([SlotDragState.lifted]): liegt über der Startseite, so groß wie auf seinem Platz,
 * mit Schatten und Punkt, und folgt dem Finger um dessen Versatz seit dem langen Drücken. Für Bedienungshilfen stumm.
 * Die Lage liest erst das Setzen (`offset` mit Lambda): Jede Bewegung setzt neu, ohne neu zu zeichnen.
 */
@Composable
private fun LiftedIcon(
    slotDrag: SlotDragState<HomeTile>,
    home: HomeApps<HomeTile>?,
    icons: IconSource,
    dots: NotificationDots,
) {
    val slot = slotDrag.lifted ?: return
    val app = home?.get(slot) ?: return
    val (button, icon) = when (slot.group) {
        HomeSlot.Group.SHORTCUT -> SHORTCUT_BUTTON to SHORTCUT_ICON
        HomeSlot.Group.DOCK -> DOCK_BUTTON to DOCK_ICON
    }
    Box(
        Modifier
            .offset {
                val bounds = slotDrag.boundsOf(slot)
                val drag = slotDrag.drag
                if (bounds == null || drag == null) {
                    IntOffset.Zero
                } else {
                    IntOffset(
                        (bounds.left - slotDrag.origin.x + drag.dx).roundToInt(),
                        (bounds.top - slotDrag.origin.y + drag.dy).roundToInt(),
                    )
                }
            }
            .size(button)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        TileIcon(app, icons, icon, hasDot(app, dots))
    }
}

/**
 * Was aus dem App-Menü oder einem Popup auf die Startseite gezogen wird ([SlotDragState.incomingTile], Schritte 16 und
 * 17): so groß wie im Dock, mit Schatten und Punkt, mittig unter dem Finger. Liegt über allen Ebenen (`LauncherScreen`),
 * für Bedienungshilfen stumm; die Lage liest erst das Setzen wie bei [LiftedIcon].
 */
@Composable
internal fun IncomingIcon(slotDrag: SlotDragState<HomeTile>, icons: IconSource, dots: NotificationDots) {
    val app = slotDrag.incomingTile ?: return
    Box(
        Modifier
            .offset {
                val drag = slotDrag.incoming
                val half = DOCK_BUTTON.toPx() / 2
                if (drag == null) IntOffset.Zero else IntOffset((drag.x - half).roundToInt(), (drag.y - half).roundToInt())
            }
            .size(DOCK_BUTTON)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        TileIcon(app, icons, DOCK_ICON, hasDot(app, dots))
    }
}

/**
 * Startet den Inhalt eines Platzes: die App oder (Schritt 17) die Verknüpfung, mit [bounds] für die Animation; ein Ordner
 * (Schritt 18) öffnet sich.
 */
private fun start(tile: HomeTile, bounds: android.graphics.Rect?, actions: LauncherActions) = when (tile) {
    is HomeTile.App -> actions.launch(tile.app, bounds)
    is HomeTile.Shortcut -> actions.startShortcut(tile.shortcut, bounds)
    is HomeTile.Folder -> actions.openFolder(tile.folder.id)
}

/**
 * Benachrichtigungspunkt an Apps und an Ordnern, wenn eine ihrer Apps einen hat (Schritt 18); eine Verknüpfung trägt
 * keinen (Schritt 17).
 */
private fun hasDot(tile: HomeTile, dots: NotificationDots): Boolean = when (tile) {
    is HomeTile.App -> dots.hasDot(tile.app.entry.key)
    is HomeTile.Shortcut -> false
    is HomeTile.Folder -> tile.apps.any { dots.hasDot(it.entry.key) }
}

/** Name des Inhalts eines Platzes für Bedienungshilfen, mit dem Hinweis „Arbeit“ oder „Klon“ ([appLabel]). */
@Composable
internal fun tileLabel(tile: HomeTile): String = when (tile) {
    is HomeTile.App -> appLabel(tile.app)
    is HomeTile.Shortcut -> when (tile.profile) {
        ProfileKind.MAIN -> tile.label
        ProfileKind.WORK -> "${tile.label}, ${stringResource(R.string.work_badge)}"
        ProfileKind.CLONE -> "${tile.label}, ${stringResource(R.string.clone_badge)}"
    }
    is HomeTile.Folder -> tile.label
}

/**
 * Symbol des Inhalts eines Platzes: eine App wie [HomeIcon], eine Verknüpfung (Schritt 17) mit ihrem weißen Symbol und
 * demselben Schatten, ohne Symbol ihr Kürzel; pausiert 40 % deckend, ohne Punkt. Ein Ordner (Schritt 18) wie im App-Menü
 * ([FolderIcon]).
 */
@Composable
private fun TileIcon(tile: HomeTile, icons: IconSource, size: Dp, dot: Boolean) {
    when (tile) {
        is HomeTile.App -> HomeIcon(tile.app, icons, size, dot)
        is HomeTile.Shortcut -> Box(if (tile.paused) Modifier.alpha(PAUSED_ICON_ALPHA) else Modifier) {
            val bitmap = tile.shortcut.icon
            if (bitmap == null) {
                MonogramTile(tile.label, size)
            } else {
                ShadowedIcon(remember(bitmap) { bitmap.asImageBitmap() }, size)
            }
        }
        is HomeTile.Folder -> FolderIcon(tile.apps, icons, size, dot)
    }
}

/** Name einer App für Bedienungshilfen, mit dem Hinweis „Arbeit“ oder „Klon“. */
@Composable
internal fun appLabel(app: InstalledApp): String = when (app.entry.profile) {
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
            is IconLook.Ready -> ShadowedIcon(remember(look.bitmap) { look.bitmap.asImageBitmap() }, size)
            IconLook.Missing -> MonogramTile(app.entry.label, size)
            IconLook.Loading -> Spacer(Modifier.size(size))
        }
        if (dot) NotificationDot(size, Modifier.align(Alignment.TopEnd))
    }
}

/** [image] in [size] mit Schatten: darunter eine schwarz gefärbte, weichgezeichnete Kopie. */
@Composable
private fun ShadowedIcon(image: ImageBitmap, size: Dp) {
    Box(contentAlignment = Alignment.Center) {
        Image(
            image,
            contentDescription = null,
            colorFilter = ColorFilter.tint(AtriumColors.HomeIconShadow),
            modifier = Modifier.size(size).shadowCopy(),
        )
        Image(image, contentDescription = null, modifier = Modifier.size(size))
    }
}

/** „+“ eines leeren Platzes: 18 groß, dünn, Weiß 35 %, mit Schatten wie die Symbole. */
@Composable
private fun EmptyMark() {
    Box(contentAlignment = Alignment.Center) {
        Text(
            "+",
            color = AtriumColors.HomeIconShadow,
            fontSize = EMPTY_MARK_SIZE,
            fontWeight = FontWeight.Light,
            modifier = Modifier.shadowCopy(),
        )
        Text("+", color = AtriumColors.EmptySlot, fontSize = EMPTY_MARK_SIZE, fontWeight = FontWeight.Light)
    }
}

/** Lage und Weichzeichnung der Schatten-Kopie unter Symbol und „+“ (2 weich, 1 nach unten). */
private fun Modifier.shadowCopy(): Modifier =
    offset(y = SHADOW_OFFSET).blur(ICON_SHADOW_BLUR, BlurredEdgeTreatment.Unbounded)
