package de.axelcypher.atrium.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import de.axelcypher.atrium.core.BackdropWay
import de.axelcypher.atrium.core.MenuBackdrop

/** Schwarz-weiß über dem Hintergrundbild (docs/design.md). */
object AtriumColors {
    val Text = Color(0xFFF2F2F2)
    val TextDim = Color(0xFFA6A6A6)
    /** Abdunklung hinter dem Startmenü. */
    val DialogScrim = Color.Black.copy(alpha = 0.4f)
    val Tile = Color.White.copy(alpha = 0.10f)
    val TileBorder = Color.White.copy(alpha = 0.16f)
    val Field = Color.White.copy(alpha = 0.08f)
    val FieldBorder = Color.White.copy(alpha = 0.14f)
    val Sheet = Color(0xF20C0C0C)
    /** Name unter dem Symbol im Raster des Akkordeons. */
    val GridLabel = Color(0xFFDCDCDC)
    /** Kachel mit dem Kürzel eines Bereichs (Akkordeon). */
    val AreaTile = Color.White.copy(alpha = 0.08f)
    /** Linie zwischen den Bereichen im Akkordeon. */
    val AreaDivider = Color.White.copy(alpha = 0.08f)
    val ChevronOpen = Color(0xFFCFCFCF)
    val ChevronClosed = Color(0xFF8C8C8C)
    /** Buchstabe der Leiste ohne Apps (A–Z). */
    val LetterOff = Color(0xFF6F6F6F)
    /** Feste Überschrift in A–Z, solange sie oben steht: wie das Blatt, damit keine Zeile durchscheint. */
    val PinnedHeading = Sheet
    /** Gewählter Knopf der Leiste (4c). */
    val RailSelected = Color.White.copy(alpha = 0.16f)
    /** Linie neben der Leiste (4c). */
    val RailLine = Color.White.copy(alpha = 0.10f)
    /** Kachel eines Ordners unter seinen kleinen Symbolen (Schritt 18). */
    val FolderTile = Color.White.copy(alpha = 0.16f)
    /** Platz, über dem Loslassen einen Ordner anlegt (Schritt 18): stärker als die Hervorhebung beim Ziehen. */
    val SlotArmed = Color.White.copy(alpha = 0.34f)
    /** Datum und Uhrzeit der Startseite. */
    val HomeText = Color.White
    /** Schatten unter Datum und Uhrzeit der Startseite. */
    val HomeTextShadow = Color.Black.copy(alpha = 0.85f)
    /** Schatten unter Symbolen und „+“ der Startseite (schwarz gefärbte Kopie). */
    val HomeIconShadow = Color.Black.copy(alpha = 0.80f)
    /** „+“ eines leeren Platzes der Startseite. */
    val EmptySlot = Color.White.copy(alpha = 0.35f)
    /** Wochentag und Datum bzw. Uhrzeit der Kalender-Listen; der Titel ist [HomeText]. */
    val AgendaMeta = Color(0xFFE8E8E8)
    /** Benachrichtigungspunkt an einem Symbol. */
    val Dot = Color.White
    /** Rand des Punkts, damit er auf weißen Symbolen und hellem Hintergrund lesbar bleibt. */
    val DotRing = Color.Black.copy(alpha = 0.60f)
    /** Fläche der Musik-Karte. */
    val MusicCard = Color(0xFF262626).copy(alpha = 0.92f)
    /** Rand der Musik-Karte. */
    val MusicCardBorder = Color.White.copy(alpha = 0.12f)
    /** Fläche statt Cover auf der Musik-Karte. */
    val MusicCover = Color(0xFF3B3B3B)
    /** Zweite Zeile der Musik-Karte („Interpret · App“). */
    val MusicSubtitle = Color(0xFFA8A8A8)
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

/**
 * Farben von Atrium; [menuBackdrop] bestimmt Unschärfe und Abdunklung der Ebenen über der Startseite. Der Weg der
 * Unschärfe (Schritt 21, [BackdropWay]) hängt davon ab, ob das Gerät gerade Unschärfe zwischen Fenstern zeigt
 * ([rememberCrossWindowBlur], Wechsel meldet das System) und ob es Atriums Kopie des Hintergrundbilds gibt
 * ([wallpaperCopy]); er bestimmt die Abdunklung ([LocalMenuScrim]) und steht mit der Kopie in [LocalMenuWallpaper].
 */
@Composable
fun AtriumTheme(
    menuBackdrop: MenuBackdrop = MenuBackdrop.DEFAULT,
    wallpaperCopy: ImageBitmap? = null,
    content: @Composable () -> Unit,
) {
    val crossWindowBlur = rememberCrossWindowBlur()
    val way = BackdropWay.of(menuBackdrop, crossWindowBlur, hasCopy = wallpaperCopy != null)
    CompositionLocalProvider(
        LocalMenuScrim provides menuBackdrop.scrimColor(way),
        LocalMenuWallpaper provides MenuWallpaper(way, crossWindowBlur, wallpaperCopy),
    ) {
        MaterialTheme(colorScheme = Scheme, content = content)
    }
}
