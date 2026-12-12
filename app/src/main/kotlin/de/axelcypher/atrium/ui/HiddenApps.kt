package de.axelcypher.atrium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.icons.IconSource

/**
 * Versteckte Apps (Eintrag im Startmenü), im Stil des App-Menüs: Tippen startet eine App, langes Drücken bietet
 * „Wieder zeigen“. Schließen: Zurück, Home-Taste oder am Listenanfang nach unten ziehen.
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
            .background(AtriumColors.MenuScrim)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Text(
            stringResource(R.string.hidden_title),
            color = AtriumColors.Text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .semantics { heading() },
        )
        if (apps.isEmpty()) {
            Text(
                stringResource(R.string.hidden_empty),
                color = AtriumColors.TextDim,
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(pullToClose),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(apps, key = { it.entry.key.toString() }) { app ->
                AppRow(app, icons, onLaunch = actions::launch) { dismiss ->
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.app_menu_unhide)) },
                        onClick = {
                            dismiss()
                            actions.unhide(app)
                        },
                    )
                }
            }
        }
    }
}
