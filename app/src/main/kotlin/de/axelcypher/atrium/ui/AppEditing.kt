package de.axelcypher.atrium.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AppOverrideError
import de.axelcypher.atrium.core.AppOverrides

/**
 * Dialog „App umbenennen“ (Schritt 20, docs/design.md): Namensfeld mit dem angezeigten Namen vorbelegt (Cursor am Ende),
 * darunter der Name aus dem System als Hinweis. „Umbenennen“ übernimmt den Namen, ein leeres Feld oder der Name aus dem
 * System setzt zurück; „Zurücksetzen“ (nur bei eigenem Namen) stellt sofort den Namen aus dem System wieder her. Ein
 * Fehler (zu lang, zu viele eigene Namen und Symbole) lässt den Dialog offen und nennt den Grund unter dem Feld, wie
 * „Neuer Bereich“.
 */
@Composable
internal fun AppNameDialog(app: InstalledApp, actions: LauncherActions) {
    val initial = app.entry.label
    // Am Schlüssel, nicht an der App: Lädt die Liste neu, während der Dialog offen ist, bleibt die Eingabe stehen.
    var name by remember(app.entry.key) { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    var error by remember(app.entry.key) { mutableStateOf<AppOverrideError?>(null) }
    val renamed = app.entry.label != app.entry.systemLabel
    val save = { text: String ->
        val result = actions.renameApp(app, text)
        error = result
        if (result == null) actions.closeAppRename()
    }
    AlertDialog(
        onDismissRequest = actions::closeAppRename,
        containerColor = AtriumColors.Sheet,
        titleContentColor = AtriumColors.Text,
        textContentColor = AtriumColors.Text,
        shape = RoundedCornerShape(24.dp),
        title = { Text(stringResource(R.string.app_rename_title)) },
        text = {
            val focus = remember { FocusRequester() }
            Column {
                TextInput(
                    value = name,
                    onValueChange = {
                        // Nur geänderter Text nimmt den Hinweis weg, nicht Cursor oder Auswahl.
                        if (it.text != name.text) error = null
                        name = it
                    },
                    hint = stringResource(R.string.area_name),
                    imeAction = ImeAction.Done,
                    onImeAction = { save(name.text) },
                    capitalization = KeyboardCapitalization.Sentences,
                    fieldModifier = Modifier.focusRequester(focus),
                )
                Text(
                    stringResource(R.string.app_rename_original, app.entry.systemLabel),
                    color = AtriumColors.TextDim,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                )
                error?.let {
                    Text(
                        appErrorText(it),
                        color = AtriumColors.Text,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .padding(top = 8.dp, start = 4.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            LaunchedEffect(Unit) {
                // Tastatur gleich zeigen; ist das Feld noch nicht angehängt, tippt man eben selbst hinein.
                try {
                    focus.requestFocus()
                } catch (_: IllegalStateException) {
                }
            }
        },
        confirmButton = { TextButton(onClick = { save(name.text) }) { Text(stringResource(R.string.area_rename_confirm)) } },
        dismissButton = {
            Row {
                if (renamed) TextButton(onClick = { save("") }) { Text(stringResource(R.string.app_rename_reset)) }
                TextButton(onClick = actions::closeAppRename) { Text(stringResource(R.string.area_cancel)) }
            }
        },
    )
}

/** Grund, warum ein eigener Name oder ein eigenes Symbol nicht gespeichert wurde. */
@Composable
private fun appErrorText(error: AppOverrideError): String = when (error) {
    AppOverrideError.NAME_TOO_LONG ->
        pluralStringResource(R.plurals.area_error_too_long, AppOverrides.MAX_NAME_LENGTH, AppOverrides.MAX_NAME_LENGTH)
    AppOverrideError.TOO_MANY -> stringResource(R.string.app_overrides_full)
}
