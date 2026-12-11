package de.axelcypher.atrium.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Schwarz-weiß über dem Hintergrundbild (docs/design.md). */
object AtriumColors {
    val Text = Color(0xFFF2F2F2)
    val TextDim = Color(0xFFA6A6A6)
    /** Abdunklung über dem Hintergrundbild im App-Menü. */
    val MenuScrim = Color.Black.copy(alpha = 0.55f)
    /** Abdunklung hinter dem Startmenü. */
    val DialogScrim = Color.Black.copy(alpha = 0.4f)
    val Tile = Color.White.copy(alpha = 0.10f)
    val TileBorder = Color.White.copy(alpha = 0.16f)
    val Field = Color.White.copy(alpha = 0.08f)
    val FieldBorder = Color.White.copy(alpha = 0.14f)
    val Sheet = Color(0xF20C0C0C)
}

private val Scheme = darkColorScheme(
    primary = Color(0xFFEFEFEF),
    onPrimary = Color(0xFF0A0A0A),
    background = Color.Transparent,
    onBackground = AtriumColors.Text,
    surface = AtriumColors.Sheet,
    onSurface = AtriumColors.Text,
    onSurfaceVariant = AtriumColors.TextDim,
)

@Composable
fun AtriumTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
