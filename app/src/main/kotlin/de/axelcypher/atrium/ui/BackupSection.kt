package de.axelcypher.atrium.ui

import android.icu.text.ListFormatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.backup.BackupDialog
import de.axelcypher.atrium.backup.BackupPreview
import de.axelcypher.atrium.backup.BackupProblem
import de.axelcypher.atrium.backup.BackupText
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Abschnitt „Sicherung“ am Ende der Einstellungsseite (Schritt 13, docs/architecture.md, „Sicherung“): „Sichern …“ und
 * „Wiederherstellen …“ öffnen die Dateiauswahl des Systems; wo die Datei liegt, wählt der Nutzer.
 */
internal fun LazyListScope.backupSection(actions: LauncherActions) {
    item(key = "backup_heading") { SectionHeading(stringResource(R.string.settings_backup)) }
    item(key = "backup_save") { ActionRow(stringResource(R.string.backup_save), actions::saveBackup) }
    item(key = "backup_restore") { ActionRow(stringResource(R.string.backup_restore), actions::restoreBackup) }
}

/**
 * Dialog der Sicherung (Schritt 13), gestaltet wie die Dialoge der Bereiche: die Rückfrage „Einrichtung
 * wiederherstellen?“ mit Übersicht ([BackupDialog.Confirm]) oder der Grund, warum Sichern bzw. Wiederherstellen nicht
 * ging ([BackupDialog.Failed]).
 */
@Composable
internal fun BackupPrompt(dialog: BackupDialog, actions: LauncherActions) {
    when (dialog) {
        is BackupDialog.Confirm -> BackupAlert(
            title = stringResource(R.string.backup_confirm_title),
            lines = previewLines(dialog.preview),
            confirm = stringResource(R.string.backup_confirm),
            onConfirm = actions::confirmRestore,
            dismiss = stringResource(R.string.area_cancel),
            actions = actions,
        )
        is BackupDialog.Failed -> BackupAlert(
            title = stringResource(if (dialog.problem.saving) R.string.backup_save_failed else R.string.backup_restore_failed),
            lines = listOfNotNull(
                stringResource(problemText(dialog.problem)),
                if (dialog.problem.saving) null else stringResource(R.string.backup_unchanged),
            ),
            confirm = stringResource(R.string.backup_close),
            onConfirm = actions::closeBackupDialog,
            dismiss = null,
            actions = actions,
        )
    }
}

@Composable
private fun BackupAlert(
    title: String,
    lines: List<String>,
    confirm: String,
    onConfirm: () -> Unit,
    dismiss: String?,
    actions: LauncherActions,
) {
    AlertDialog(
        onDismissRequest = actions::closeBackupDialog,
        containerColor = AtriumColors.Sheet,
        titleContentColor = AtriumColors.Text,
        textContentColor = AtriumColors.Text,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title) },
        text = {
            // Die Übersicht kann bei großer Schrift lang werden: dann scrollt sie, die Knöpfe bleiben sichtbar.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lines.forEach { Text(it) }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = dismiss?.let { { TextButton(onClick = actions::closeBackupDialog) { Text(it) } } },
    )
}

/**
 * Zeilen der Übersicht: Zeitpunkt (in der Zeitzone und Sprache des Geräts) und App-Version der Sicherung, was sie enthält
 * („9 Bereiche, 11 Plätze, 4 eigene Namen …“), was bleibt, wie es ist, und dass die jetzige Einrichtung ersetzt wird.
 */
@Composable
private fun previewLines(preview: BackupPreview): List<String> {
    val locale = LocalConfiguration.current.locales[0]
    val list = ListFormatter.getInstance(locale)
    val created = preview.created?.let {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale)
            .format(it.atZone(ZoneId.systemDefault()))
    }
    val version = preview.appVersion
    val from = when {
        created != null && version != null -> stringResource(R.string.backup_from_version, created, version)
        created != null -> stringResource(R.string.backup_from, created)
        version != null -> stringResource(R.string.backup_undated_version, version)
        else -> stringResource(R.string.backup_undated)
    }
    val contents = preview.contents.map { text ->
        when (text) {
            is BackupText.Count -> pluralStringResource(text.res, text.count, text.count)
            is BackupText.Name -> stringResource(text.res)
        }
    }
    val broken = preview.broken.map { stringResource(it) }
    val missing = preview.missing.map { stringResource(it) }
    return listOfNotNull(
        from,
        stringResource(R.string.backup_contents, list.format(contents)),
        broken.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.backup_broken, list.format(it)) },
        missing.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.backup_missing, list.format(it)) },
        if (preview.newer) stringResource(R.string.backup_newer_parts) else null,
        stringResource(R.string.backup_replaces),
    )
}

/** Grund im Fehler-Dialog. */
private fun problemText(problem: BackupProblem): Int = when (problem) {
    BackupProblem.WRITE_FAILED -> R.string.backup_error_write
    BackupProblem.SAVE_TOO_LARGE -> R.string.backup_error_save_too_large
    BackupProblem.READ_FAILED -> R.string.backup_error_read
    BackupProblem.TOO_LARGE -> R.string.backup_error_too_large
    BackupProblem.NOT_A_BACKUP -> R.string.backup_error_foreign
    BackupProblem.NEWER_VERSION -> R.string.backup_error_newer
    BackupProblem.NOTHING_TO_RESTORE -> R.string.backup_error_empty
    BackupProblem.APPLY_FAILED -> R.string.backup_error_apply
}
