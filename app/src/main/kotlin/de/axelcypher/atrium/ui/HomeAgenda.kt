package de.axelcypher.atrium.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.calendar.CalendarEvent
import de.axelcypher.atrium.core.AgendaEntry
import de.axelcypher.atrium.core.AgendaLists
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.format.TextStyle as JavaTextStyle

/**
 * Maße der Kalender-Listen (Schritt 24, kompakt, docs/design.md, „Startseite“): Zeile 17 hoch, 10 zwischen den Listen,
 * 6 zwischen den Spalten, Schrift 12.
 */
private val ROW_HEIGHT = 17.dp
private val LIST_GAP = 10.dp
private val COLUMN_GAP = 6.dp
private val TEXT_SIZE = 12.sp

/**
 * Breite der Spalten Wochentag (26 dp) und Datum/Uhrzeit (40 dp) im Entwurf, als Vielfaches der Schriftgröße: So wachsen
 * sie mit der Schrift des Systems und schneiden bei großer Schrift nichts ab.
 */
private const val WEEKDAY_EM = 26f / 12f
private const val STAMP_EM = 40f / 12f

/** Datum ganztägiger Termine und Uhrzeit der übrigen, fest wie im Entwurf. */
private val DATE = DateTimeFormatter.ofPattern("dd/MM")
private val TIME = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Kalender-Listen der Startseite (Schritt 06, docs/architecture.md, „Kalender“): oben die ganztägigen Termine, darunter
 * die mit Uhrzeit, je Termin eine Zeile mit Wochentag, Datum bzw. Uhrzeit und Titel. Eine leere Liste nimmt keinen Platz
 * ein und zeigt keinen Hinweis. Ohne Berechtigung ([allowed]) steht an ihrer Stelle „Kalender freigeben“.
 *
 * Jede Zeile und der Abstand zwischen den Listen sind eigene Knoten ohne gemeinsamen Rahmen: Die Startseite legt sie
 * selbst untereinander und gibt jeder Zeile ihre Breite (neben der Uhrzeit schmaler, `homeLayout` in HomeScreen.kt).
 *
 * Tippen öffnet die URL des Termins (Schritt 23, für Bedienungshilfen „Link öffnen“), ohne URL den Termin, bzw. fragt
 * nach der Berechtigung; langes Drücken öffnet wie neben den Plätzen das Startmenü
 * (für Bedienungshilfen „Startmenü öffnen“),
 * Wischen nach oben wie überall das App-Menü (die Zeilen geben das Ziehen an die Fläche weiter). [openApps] ist die
 * Aktion „Apps öffnen“ für Bedienungshilfen, wie an Datum, Uhrzeit und Plätzen.
 */
@Composable
fun HomeAgenda(
    agenda: AgendaLists<CalendarEvent>,
    allowed: Boolean,
    use24Hour: Boolean,
    actions: LauncherActions,
    openApps: CustomAccessibilityAction,
) {
    val shadow = homeTextShadow()
    val styles = remember(shadow) { AgendaStyles(shadow) }
    val density = LocalDensity.current
    val widths = remember(density) {
        with(density) { ColumnWidths((TEXT_SIZE.toPx() * WEEKDAY_EM).toDp(), (TEXT_SIZE.toPx() * STAMP_EM).toDp()) }
    }
    if (!allowed) {
        AllowRow(styles, actions, openApps)
        return
    }
    listOf(agenda.allDay, agenda.timed).filter { it.isNotEmpty() }.forEachIndexed { index, events ->
        if (index > 0) Spacer(Modifier.height(LIST_GAP))
        events.forEach { EventRow(it, use24Hour, styles, widths, actions, openApps) }
    }
}

/** Breite der Spalten Wochentag und Datum/Uhrzeit, aus der Schriftgröße gerechnet. */
private class ColumnWidths(val weekday: Dp, val stamp: Dp)

/** Schriften der Listen: 12 sp mit dem Textschatten der Startseite. */
private class AgendaStyles(shadow: Shadow) {
    /** Wochentag. */
    val weekday = TextStyle(color = AtriumColors.AgendaMeta, fontSize = TEXT_SIZE, shadow = shadow)

    /** Datum bzw. Uhrzeit, Ziffern gleich breit. */
    val stamp = weekday.copy(fontFeatureSettings = "tnum")

    /** Titel, halbfett. */
    val title = TextStyle(color = AtriumColors.HomeText, fontSize = TEXT_SIZE, fontWeight = FontWeight.SemiBold, shadow = shadow)
}

/** Was eine Zeile zeigt und vorliest. */
private class RowText(val weekday: String, val stamp: String, val spoken: String)

/**
 * Ein Termin: Wochentag kurz („Mo.“), Datum `TT/MM` (ganztägig, Anfangsdatum) bzw. Uhrzeit `HH:mm`, Titel in einer Zeile
 * mit „…“. Bedienungshilfen lesen Wochentag ausgeschrieben, Datum bzw. Uhrzeit und Titel vor.
 */
@Composable
private fun EventRow(
    event: CalendarEvent,
    use24Hour: Boolean,
    styles: AgendaStyles,
    widths: ColumnWidths,
    actions: LauncherActions,
    openApps: CustomAccessibilityAction,
) {
    val locale = LocalConfiguration.current.locales[0]
    val untitled = stringResource(R.string.event_untitled)
    val title = event.entry.title.ifBlank { untitled }
    val text = remember(event.entry, title, locale, use24Hour) { rowText(event.entry, title, locale, use24Hour) }
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .combinedClickable(
                onClickLabel = stringResource(if (event.url != null) R.string.event_open_link else R.string.event_open),
                onClick = { actions.openEvent(event) },
                onLongClickLabel = stringResource(R.string.home_menu_open),
                onLongClick = actions::openHomeMenu,
            )
            .semantics {
                contentDescription = text.spoken
                customActions = listOf(openApps)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Nur die Zeile spricht, nicht die einzelnen Spalten.
        Row(
            Modifier.clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text.weekday, style = styles.weekday, maxLines = 1, softWrap = false, modifier = Modifier.width(widths.weekday))
            Text(text.stamp, style = styles.stamp, maxLines = 1, softWrap = false, modifier = Modifier.width(widths.stamp))
            Text(
                title,
                style = styles.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

/** Anzeige und Vorlesetext eines Termins in [locale]; die Uhrzeit wird nach [use24Hour] vorgelesen. */
private fun rowText(entry: AgendaEntry, title: String, locale: Locale, use24Hour: Boolean): RowText = when (entry) {
    is AgendaEntry.AllDay -> {
        val start = entry.start.atStartOfDay()
        RowText(
            weekday = entry.start.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale),
            stamp = DATE.format(entry.start),
            spoken = "${formatSkeleton(start, "EEEEdMMMM", locale)}, $title",
        )
    }
    is AgendaEntry.Timed -> RowText(
        weekday = entry.start.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale),
        stamp = TIME.format(entry.start),
        spoken = "${formatSkeleton(entry.start.toLocalDateTime(), "EEEE", locale)}, " +
            "${formatSkeleton(entry.start.toLocalDateTime(), timeSkeleton(use24Hour), locale)}, $title",
    )
}

/** „Kalender freigeben“ an der Stelle der Listen, im Stil eines Titels. Tippen fragt nach der Berechtigung. */
@Composable
private fun AllowRow(styles: AgendaStyles, actions: LauncherActions, openApps: CustomAccessibilityAction) {
    Box(
        Modifier
            .heightIn(min = ROW_HEIGHT)
            .combinedClickable(
                onClick = actions::allowCalendar,
                onLongClickLabel = stringResource(R.string.home_menu_open),
                onLongClick = actions::openHomeMenu,
            )
            .semantics {
                role = Role.Button
                customActions = listOf(openApps)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(stringResource(R.string.calendar_allow), style = styles.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
