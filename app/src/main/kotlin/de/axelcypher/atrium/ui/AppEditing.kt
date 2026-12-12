package de.axelcypher.atrium.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AppOverrideError
import de.axelcypher.atrium.core.AppOverrides

/**
 * Dialog „App umbenennen“ (Schritt 20, docs/design.md): Namensfeld mit dem angezeigten Namen vorbelegt (Cursor am Ende),
 * darunter der Name aus dem System als Hinweis. „Umbenennen“ übernimmt den Namen, ein leeres Feld oder der Name aus dem
 * System setzt zurück; „Zurücksetzen“ (nur bei eigenem Namen) stellt sofort den Namen aus dem System wieder her. Ein
 * Fehler (zu lang, zu viele eigene Namen und Symbole) lässt den Dialog offen und nennt den Grund unter dem Feld, wie
 * „Neuer Bereich“ ([NameDialog]).
 */
@Composable
internal fun AppNameDialog(app: InstalledApp, actions: LauncherActions) {
    NameDialog(
        title = stringResource(R.string.app_rename_title),
        confirm = stringResource(R.string.area_rename_confirm),
        initial = app.entry.label,
        onConfirm = { actions.renameApp(app, it) },
        errorText = { appErrorText(it) },
        onDismiss = actions::closeAppRename,
        note = stringResource(R.string.app_rename_original, app.entry.systemLabel),
        reset = if (app.entry.label != app.entry.systemLabel) stringResource(R.string.app_rename_reset) else null,
        // Am Schlüssel, nicht an der App: Lädt die Liste neu, während der Dialog offen ist, bleibt die Eingabe stehen.
        stateKey = app.entry.key,
    )
}

/** Grund, warum ein eigener Name oder ein eigenes Symbol nicht gespeichert wurde. */
@Composable
private fun appErrorText(error: AppOverrideError): String = when (error) {
    AppOverrideError.NAME_TOO_LONG ->
        pluralStringResource(R.plurals.area_error_too_long, AppOverrides.MAX_NAME_LENGTH, AppOverrides.MAX_NAME_LENGTH)
    AppOverrideError.TOO_MANY -> stringResource(R.string.app_overrides_full)
}
