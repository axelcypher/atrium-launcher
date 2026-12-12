package de.axelcypher.atrium.ui

import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.icons.LucideIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Abschnitt „Lizenzen“ am Ende der Einstellungsseite (Schritt 22, docs/architecture.md, „Einstellungen“): „Lucide-Symbole“
 * öffnet den Lizenztext der mitgelieferten Lucide-Symbole ([LicenseDialog]).
 */
internal fun LazyListScope.licenseSection(onShowLucide: () -> Unit) {
    item(key = "licenses_heading") { SectionHeading(stringResource(R.string.settings_licenses)) }
    item(key = "license_lucide") { ActionRow(stringResource(R.string.license_lucide), onShowLucide) }
}

/**
 * Lizenztext von Lucide (ISC, für die aus Feather übernommenen Symbole MIT) aus `assets/lucide/LICENSE.txt`, gelesen im
 * Hintergrund; gestaltet wie die Dialoge der Sicherung, der Text scrollt. Ist er nicht lesbar (darf nicht vorkommen, er
 * gehört zur App), steht dort ein Hinweis.
 */
@Composable
internal fun LicenseDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val unreadable = stringResource(R.string.license_unreadable)
    val text by produceState<String?>(null) {
        value = withContext(Dispatchers.IO) {
            try {
                context.assets.open(LucideIcons.LICENSE_ASSET).bufferedReader().use { it.readText() }
            } catch (e: IOException) {
                Log.w("Atrium", "Lizenztext nicht lesbar", e)
                unreadable
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AtriumColors.Sheet,
        titleContentColor = AtriumColors.Text,
        textContentColor = AtriumColors.Text,
        shape = RoundedCornerShape(24.dp),
        title = { Text(stringResource(R.string.license_lucide)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(text.orEmpty(), fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.license_close)) } },
    )
}
