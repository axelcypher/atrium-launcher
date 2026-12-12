package de.axelcypher.atrium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.icons.IconSource

/**
 * Versteckte Apps (Eintrag im Startmenü) als Seite (Schleier [pageVeil], Titel [PageTitle], Zeilen [AppRow] 48):
 * Tippen startet eine App, langes Drücken bietet „Wieder zeigen“. Schließen: Zurück, Home-Taste oder am Listenanfang
 * nach unten ziehen.
 */
@Composable
fun HiddenApps(
    apps: List<InstalledApp>,
    icons: IconSource,
    actions: LauncherActions,
    modifier: Modifier = Modifier,
) {
    val pullToClose = rememberPullToClose(actions::goHome)
    Column(
        modifier
            .fillMaxSize()
            .background(pageVeil())
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        PageTitle(stringResource(R.string.hidden_title), Modifier.semantics { heading() })
        if (apps.isEmpty()) PageEmptyText(stringResource(R.string.hidden_empty))
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(pullToClose),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(apps, key = { it.entry.key.toString() }) { app ->
                AppRow(app, icons, onLaunch = actions::launch) { dismiss ->
                    AtriumMenuItem(stringResource(R.string.app_menu_unhide), icon = R.drawable.lu_eye, onClick = {
                        dismiss()
                        actions.unhide(app)
                    })
                }
            }
        }
    }
}

/** Leer-Text einer Seite („Keine versteckten Apps“, „Keine App gefunden“, „Kein Symbol gefunden“): 15 gedimmt, mittig. */
@Composable
internal fun PageEmptyText(text: String) {
    Text(
        text,
        color = AtriumColors.TextDim,
        fontSize = AtriumType.Body,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 32.dp),
    )
}
