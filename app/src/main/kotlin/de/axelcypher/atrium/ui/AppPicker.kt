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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.icons.IconSource

/**
 * Auswahl-Liste „App wählen …“ für einen Platz der Startseite, im Stil von „Versteckte Apps“ (Abdunklung, Zeilen 56 dp):
 * oben das Suchfeld wie im App-Menü, darunter [apps] (ohne Suche alle nicht versteckten alphabetisch, mit Suche die
 * Treffer). Tippen auf eine App belegt den Platz und schließt die Liste, Enter nimmt den besten Treffer. Schließen ohne
 * Änderung: Zurück, Home-Taste oder am Listenanfang nach unten ziehen.
 */
@Composable
fun AppPicker(
    apps: List<InstalledApp>,
    query: String,
    icons: IconSource,
    actions: LauncherActions,
    modifier: Modifier = Modifier,
) {
    val current by rememberUpdatedState(actions)
    // Erst leeren, wenn die Liste ganz ausgeblendet ist: sonst springt sie während der Animation.
    DisposableEffect(Unit) { onDispose { current.setPickerQuery("") } }
    val pullToClose = rememberPullToClose(actions::goHome)
    Column(
        modifier
            .fillMaxSize()
            .background(LocalMenuScrim.current)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TextInput(
            value = query,
            onValueChange = actions::setPickerQuery,
            hint = stringResource(R.string.search_hint),
            imeAction = ImeAction.Go,
            onImeAction = actions::pickBestMatch,
            clearable = true,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        if (apps.isEmpty() && query.isNotBlank()) {
            Text(
                stringResource(R.string.no_results),
                color = AtriumColors.TextDim,
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(pullToClose),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(apps, key = { it.entry.key.toString() }) { app ->
                AppRow(app, icons, onLaunch = { picked, _ -> actions.pick(picked) }, menu = null)
            }
        }
    }
}
