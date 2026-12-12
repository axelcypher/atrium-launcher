package de.axelcypher.atrium.ui

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
 * Hintergrund; auf [AtriumDialogSurface] mit Titel 20/600, Text 13 gedimmt (scrollt) und „OK“ als Hauptknopf. Ist er
 * nicht lesbar (darf nicht vorkommen, er gehört zur App), steht dort ein Hinweis.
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
    Dialog(onDismissRequest = onDismiss) {
        AtriumDialogSurface {
            Text(
                stringResource(R.string.license_lucide),
                fontSize = AtriumType.PageTitle,
                fontWeight = FontWeight.SemiBold,
                color = AtriumColors.Text,
            )
            // Der Text ist lang: er scrollt, Titel und Knopf bleiben sichtbar.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Text(
                    text.orEmpty(),
                    fontSize = AtriumType.Secondary,
                    lineHeight = AtriumType.SecondaryLine,
                    color = AtriumColors.TextDim,
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
                AtriumButton(stringResource(R.string.license_close), onDismiss, kind = ButtonKind.Primary)
            }
        }
    }
}
