package de.axelcypher.atrium.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.core.GestureSettings
import de.axelcypher.atrium.core.HomeGesture

/** Was Startseite und Einstellungen zu den Gesten brauchen (Schritt 19, docs/architecture.md, „Gesten“). */
data class Gestures(
    /** Schalter der Gesten; bis sie gelesen sind, der Standard. */
    val settings: GestureSettings,
    /** Die Bedienungshilfe „Atrium-Gesten“ ist verbunden („an“). */
    val serviceOn: Boolean,
    /** Geste, für die der Hinweis „Bedienungshilfe für Gesten einschalten“ offen ist. */
    val hint: HomeGesture?,
)

/**
 * Abschnitt „Gesten“ der Einstellungsseite (Schritt 19): die Schalter „Nach unten wischen: Benachrichtigungen“ und
 * „Doppeltippen: Bildschirm sperren“ ([AtriumSwitch], für Bedienungshilfen Schalter), darunter „Bedienungshilfe“ mit dem
 * Zustand des Dienstes („an“/„aus“); Tippen öffnet die Bedienungshilfen des Systems.
 */
internal fun LazyListScope.gestureSection(gestures: Gestures, actions: LauncherActions) {
    val settings = gestures.settings
    item(key = "gestures_heading") { SectionHeading(stringResource(R.string.settings_gestures)) }
    item(key = "gesture_swipe_down") {
        SwitchRow(stringResource(R.string.gesture_swipe_down), settings.swipeDown) {
            actions.setGestureSettings(settings.copy(swipeDown = it))
        }
    }
    item(key = "gesture_double_tap") {
        SwitchRow(stringResource(R.string.gesture_double_tap), settings.doubleTap) {
            actions.setGestureSettings(settings.copy(doubleTap = it))
        }
    }
    item(key = "gesture_service") { ServiceRow(gestures.serviceOn, actions::openGestureService) }
}

/**
 * Schalter einer Geste: Name (15, lange Namen umbrechen nach zwei Zeilen) und rechts [AtriumSwitch]; die ganze Zeile ist
 * für Bedienungshilfen ein Schalter, das Bild des Schalters selbst trägt keine eigene Bedienung.
 */
@Composable
private fun SwitchRow(text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = AtriumSize.ListRow)
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = AtriumSize.PageMargin, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            color = AtriumColors.Text,
            fontSize = AtriumType.Body,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        AtriumSwitch(checked = on, onCheckedChange = null, modifier = Modifier.padding(start = 12.dp))
    }
}

/**
 * „Bedienungshilfe“ mit Erklärung darunter (zweizeilig, 60 hoch) und dem Zustand rechts („an“/„aus“); die ganze Zeile ist
 * ein Knopf zur Einstellung des Systems. Bedienungshilfen lesen den Zustand als Zustand des Knopfs.
 */
@Composable
private fun ServiceRow(on: Boolean, onClick: () -> Unit) {
    val state = stringResource(if (on) R.string.gesture_service_on else R.string.gesture_service_off)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = AtriumSize.ListRowTwoLine)
            .clickable(onClickLabel = stringResource(R.string.gesture_service_open), role = Role.Button, onClick = onClick)
            .semantics { stateDescription = state }
            .padding(horizontal = AtriumSize.PageMargin, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.gesture_service), color = AtriumColors.Text, fontSize = AtriumType.Body)
            Text(
                stringResource(R.string.gesture_service_detail),
                color = AtriumColors.TextDim,
                fontSize = AtriumType.Secondary,
                lineHeight = AtriumType.SecondaryLine,
            )
        }
        Text(
            state,
            color = AtriumColors.Text,
            fontSize = AtriumType.Body,
            modifier = Modifier.padding(start = 12.dp).clearAndSetSemantics {},
        )
    }
}

/**
 * Hinweis „Bedienungshilfe für Gesten einschalten“ (Schritt 19), wenn eine Geste [gesture] nur mit der Bedienungshilfe
 * wirkt und sie aus ist: erklärt kurz, warum, und dass sie nichts liest; „Zur Einstellung“ (Hauptknopf) öffnet die
 * Bedienungshilfen des Systems, „Abbrechen“ schließt ([AtriumDialog]).
 */
@Composable
internal fun GestureHintDialog(gesture: HomeGesture, actions: LauncherActions) {
    val text = when (gesture) {
        HomeGesture.SWIPE_DOWN -> R.string.gesture_hint_notifications
        HomeGesture.DOUBLE_TAP -> R.string.gesture_hint_lock
    }
    AtriumDialog(
        title = stringResource(R.string.gesture_hint_title),
        onDismiss = actions::closeGestureHint,
        buttons = {
            AtriumButton(stringResource(R.string.area_cancel), actions::closeGestureHint, kind = ButtonKind.Ghost)
            AtriumButton(
                stringResource(R.string.gesture_hint_open),
                onClick = {
                    actions.closeGestureHint()
                    actions.openGestureService()
                },
                kind = ButtonKind.Primary,
            )
        },
    ) {
        DialogText(stringResource(text))
    }
}
