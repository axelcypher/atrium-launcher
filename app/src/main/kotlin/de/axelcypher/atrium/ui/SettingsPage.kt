package de.axelcypher.atrium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.core.AgendaOptions
import de.axelcypher.atrium.core.CalendarChoice
import de.axelcypher.atrium.core.DeviceCalendar
import de.axelcypher.atrium.core.MenuLayout
import de.axelcypher.atrium.settings.CalendarSettings

/**
 * Einstellungsseite (Eintrag „Einstellungen“ im Startmenü, docs/architecture.md, „Einstellungen“), im Stil der versteckten
 * Apps: Abschnitt „App-Menü“ mit den vier Layouts, Abschnitt „Kalender“ mit Zeitraum, Höchstzahlen und der Auswahl der
 * Kalender ([calendars], ohne Berechtigung stattdessen „Kalender freigeben“; ließen sie sich nicht lesen,
 * [calendarsUnreadable], ein Hinweis). Kalender ohne Anzeigenamen heißen „(Ohne Namen)“. Nach „App-Menü“ steht der
 * Abschnitt „Bereiche“ ([areaSettings], Schritt 14). Jede Änderung gilt sofort.
 * Schließen: Zurück, Home-Taste oder am Listenanfang nach unten ziehen.
 */
@Composable
fun SettingsPage(
    layout: MenuLayout,
    calendarSettings: CalendarSettings,
    calendars: List<DeviceCalendar>?,
    calendarsUnreadable: Boolean,
    calendarAllowed: Boolean,
    areaSettings: AreaSettings,
    actions: LauncherActions,
    modifier: Modifier = Modifier,
) {
    val pullToClose = rememberPullToClose(actions::goHome)
    val areaEditor = rememberAreaEditor()
    val list = rememberLazyListState()
    val options = calendarSettings.options
    val selection = calendarSettings.calendars
    Column(
        modifier
            .fillMaxSize()
            .background(AtriumColors.MenuScrim)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Text(
            stringResource(R.string.settings_title),
            color = AtriumColors.Text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .semantics { heading() },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(pullToClose),
            state = list,
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            item(key = "menu") { SectionHeading(stringResource(R.string.settings_menu)) }
            item(key = "layouts") {
                Column(Modifier.selectableGroup()) {
                    MenuLayout.entries.forEach { option ->
                        ChoiceRow(layoutName(option), selected = option == layout) { actions.setLayout(option) }
                    }
                }
            }
            areaSettings(areaSettings, areaEditor, actions, list)
            item(key = "calendar") { SectionHeading(stringResource(R.string.settings_calendar)) }
            // Zahlen vor der Liste der Kalender: Die Liste kann lang werden, so bleiben sie ohne Scrollen erreichbar.
            item(key = "days") {
                NumberRow(
                    label = stringResource(R.string.settings_days),
                    value = options.days,
                    range = AgendaOptions.MIN_DAYS..AgendaOptions.MAX_DAYS,
                    less = stringResource(R.string.settings_days_less),
                    more = stringResource(R.string.settings_days_more),
                ) { actions.setAgendaOptions(options.copy(days = it)) }
            }
            item(key = "all_day") {
                NumberRow(
                    label = stringResource(R.string.settings_max_all_day),
                    value = options.maxAllDay,
                    range = AgendaOptions.MIN_COUNT..AgendaOptions.MAX_COUNT,
                    less = stringResource(R.string.settings_max_all_day_less),
                    more = stringResource(R.string.settings_max_all_day_more),
                ) { actions.setAgendaOptions(options.copy(maxAllDay = it)) }
            }
            item(key = "timed") {
                NumberRow(
                    label = stringResource(R.string.settings_max_timed),
                    value = options.maxTimed,
                    range = AgendaOptions.MIN_COUNT..AgendaOptions.MAX_COUNT,
                    less = stringResource(R.string.settings_max_timed_less),
                    more = stringResource(R.string.settings_max_timed_more),
                ) { actions.setAgendaOptions(options.copy(maxTimed = it)) }
            }
            if (!calendarAllowed) {
                // Wie auf der Startseite: fragt nach der Berechtigung oder öffnet die App-Info.
                item(key = "allow") { ActionRow(stringResource(R.string.calendar_allow), actions::allowCalendar) }
            } else {
                item(key = "follow") {
                    // Abwählen geht nur über einen Haken an einem Kalender; Antippen im gesetzten Zustand ändert nichts.
                    CheckRow(stringResource(R.string.settings_calendar_follow), detail = null, checked = selection == null) {
                        if (it) actions.followCalendarApp()
                    }
                }
                if (calendars == null && calendarsUnreadable) {
                    item(key = "unreadable") { NoteRow(stringResource(R.string.settings_calendars_unreadable)) }
                }
                items(calendars.orEmpty(), key = { "calendar_${it.id}" }) { calendar ->
                    // Der Anzeigename darf fehlen (manche lokalen Kalender); dann ein Ersatz wie bei Terminen.
                    val name = calendar.name.ifBlank { stringResource(R.string.settings_calendar_unnamed) }
                    CheckRow(name, calendar.account, checked = CalendarChoice.isChecked(selection, calendar)) {
                        actions.toggleCalendar(calendar.id)
                    }
                }
            }
        }
    }
    AreaDialogs(areaEditor, areaSettings.areas, actions)
}

/** Überschrift eines Abschnitts, für Bedienungshilfen eine Überschrift. */
@Composable
internal fun SectionHeading(text: String) {
    Text(
        text,
        color = AtriumColors.TextDim,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

/** Eine Wahl aus mehreren (Layout), die gewählte mit Haken; für Bedienungshilfen ein Auswahlknopf. */
@Composable
private fun ChoiceRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = AtriumColors.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
        CheckMark(selected)
    }
}

/** Ein Haken zum Setzen und Wegnehmen, darunter [detail] gedämpft (Konto); für Bedienungshilfen ein Kontrollkästchen. */
@Composable
private fun CheckRow(text: String, detail: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text, color = AtriumColors.Text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) {
                Text(detail, color = AtriumColors.TextDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        CheckMark(checked)
    }
}

/** Haken rechts in einer Zeile; den Zustand lesen Bedienungshilfen aus der Rolle der Zeile, nicht aus dem Zeichen. */
@Composable
private fun CheckMark(shown: Boolean) {
    Box(Modifier.padding(start = 12.dp).width(24.dp), contentAlignment = Alignment.CenterEnd) {
        if (shown) Text("✓", color = AtriumColors.Text, fontSize = 16.sp, modifier = Modifier.clearAndSetSemantics {})
    }
}

/** Eine Zeile, die etwas auslöst („Kalender freigeben“, „Neuer Bereich …“); für Bedienungshilfen ein Knopf. */
@Composable
internal fun ActionRow(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, color = AtriumColors.Text, fontSize = 16.sp)
    }
}

/** Ein Hinweis ohne Bedienung an der Stelle einer Liste („Kalender lassen sich gerade nicht lesen“), gedämpft. */
@Composable
private fun NoteRow(text: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, color = AtriumColors.TextDim, fontSize = 16.sp)
    }
}

/**
 * Eine Zahl mit „−“ und „+“: links [label], rechts die Knöpfe mit dem Wert dazwischen; an den Grenzen von [range] ist der
 * Knopf ausgegraut und ohne Wirkung. Bedienungshilfen lesen Name und Wert zusammen vor (auch nach jeder Änderung) und die
 * Knöpfe mit ihren Namen [less] und [more].
 */
@Composable
private fun NumberRow(label: String, value: Int, range: IntRange, less: String, more: String, onChange: (Int) -> Unit) {
    val spoken = stringResource(R.string.settings_value, label, value)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = AtriumColors.Text,
            fontSize = 16.sp,
            modifier = Modifier
                .weight(1f)
                .semantics {
                    contentDescription = spoken
                    liveRegion = LiveRegionMode.Polite
                },
        )
        StepButton("−", less, enabled = value > range.first) { onChange(value - 1) }
        Text(
            value.toString(),
            color = AtriumColors.Text,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            modifier = Modifier.width(32.dp).clearAndSetSemantics {},
        )
        StepButton("+", more, enabled = value < range.last) { onChange(value + 1) }
    }
}

/** Knopf „−“ oder „+“ mit 48 dp Tippfläche; ausgeschaltet gedämpft. */
@Composable
private fun StepButton(symbol: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol,
            color = if (enabled) AtriumColors.Text else AtriumColors.LetterOff,
            fontSize = 20.sp,
            modifier = Modifier.clearAndSetSemantics {},
        )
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
