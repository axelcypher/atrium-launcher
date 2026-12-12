package de.axelcypher.atrium.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import de.axelcypher.atrium.core.BackdropWay
import de.axelcypher.atrium.core.MenuBackdrop

/** Schwarz-weiß über dem Hintergrundbild, Designsystem „Latinum Glas“ (docs/design.md, Schritt 24). */
object AtriumColors {
    val Text = Color(0xFFF2F2F2)
    val TextDim = Color(0xFFA6A6A6)
    /** Dritte Textstufe (aus, nicht verfügbar). */
    val TextFaint = Color(0xFF6F6F6F)
    /** Schrift auf weißen Flächen (Hauptknopf, Schalter an). */
    val OnPrimary = Color(0xFF161616)
    /** Rot nur für Löschen, Deinstallieren und Feldfehler (Entscheidung des Auftraggebers vom 12.12.2026). */
    val Danger = Color(0xFFE07A7A)
    val DangerFill = Color(0xFFE07A7A).copy(alpha = 0.12f)
    val DangerBorder = Color(0xFFE07A7A).copy(alpha = 0.30f)
    /** Linie, Rand von Menüs: Weiß 10 %. */
    val Line = Color.White.copy(alpha = 0.10f)
    /** Trennlinie in Menüs und Listen: Weiß 8 %. */
    val Divider = Color.White.copy(alpha = 0.08f)
    /** Gewählte Zeile, Reiter, Knopf der Leiste: Weiß 16 %. */
    val Selected = Color.White.copy(alpha = 0.16f)
    /** Rand eines ausgeschalteten Schalters. */
    val SwitchOffBorder = Color.White.copy(alpha = 0.40f)
    /** Fläche eines Dialogs: #0C0C0C 97 %. */
    val DialogSurface = Color(0xF70C0C0C)
    val DialogBorder = Color.White.copy(alpha = 0.08f)
    /**
     * Dichter Schleier der Seiten (Einstellungen, Listen, Symbolauswahl): #161616 72 % über dem verwischten
     * Hintergrundbild, wie die Windows-Apps; Startseite und App-Menü behalten den leichten Schleier ([LocalMenuScrim]).
     */
    val DenseVeil = Color(0xB8161616)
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

/** Verbindliche Größen des Designsystems für Android (docs/design.md, „Größen“), in allen Latinum-Apps gleich. */
object AtriumSize {
    val Button = 40.dp
    val ButtonPadding = 16.dp
    val IconButton = 40.dp
    val Field = 48.dp
    val FieldSingle = 40.dp
    val ListRow = 48.dp
    val ListRowTwoLine = 60.dp
    val MenuItem = 44.dp
    val Chip = 30.dp
    val Segment = 32.dp
    val SwitchWidth = 44.dp
    val SwitchHeight = 26.dp
    val Checkbox = 18.dp
    val BottomBar = 48.dp
    val CornerControl = 12.dp
    val CornerCard = 16.dp
    val CornerSheet = 20.dp
    val PageMargin = 16.dp
    val GroupGap = 12.dp
    /** Symbole in Leisten und Listen. */
    val IconBar = 22.dp
    /** Symbole in Menüs. */
    val IconMenu = 20.dp
    /** Symbole in Knöpfen. */
    val IconInButton = 18.dp
    /** Launcher: Symbol im App-Raster und in Ordnern. */
    val GridIcon = 44.dp
    /** Launcher: Symbol einer App in Listen (A–Z, Leiste, Suche). */
    val ListAppIcon = 28.dp
}

/** Schriftgrößen des Designsystems (Roboto). */
object AtriumType {
    val Body = 15.sp
    val BodyLine = 21.sp
    val Secondary = 13.sp
    val SecondaryLine = 18.sp
    val Small13 = 13.sp
    val Small = 12.sp
    val Button = 14.sp
    val CardTitle = 15.sp
    val PageTitle = 20.sp
    /** Launcher: Name unter dem Symbol im Raster, Beschriftung der Leiste. */
    val GridLabel = 11.sp
}

private val Scheme = darkColorScheme(
    primary = AtriumColors.Text,
    onPrimary = AtriumColors.OnPrimary,
    error = AtriumColors.Danger,
    background = Color.Transparent,
    onBackground = AtriumColors.Text,
    surface = AtriumColors.Sheet,
    onSurface = AtriumColors.Text,
    onSurfaceVariant = AtriumColors.TextDim,
)

/** Material-Schriften auf die Größen des Designsystems gesetzt (Fließtext 15, Titel 20/600). */
private val AtriumTypography = Typography().run {
    copy(
        bodyLarge = bodyLarge.copy(fontSize = AtriumType.Body, lineHeight = AtriumType.BodyLine),
        bodyMedium = bodyMedium.copy(fontSize = AtriumType.Secondary),
        bodySmall = bodySmall.copy(fontSize = AtriumType.Small),
        labelLarge = labelLarge.copy(fontSize = AtriumType.Body, fontWeight = FontWeight.Normal),
        titleLarge = TextStyle(fontSize = AtriumType.PageTitle, fontWeight = FontWeight.SemiBold),
        headlineSmall = TextStyle(fontSize = AtriumType.PageTitle, fontWeight = FontWeight.SemiBold),
    )
}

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
        MaterialTheme(colorScheme = Scheme, typography = AtriumTypography, content = content)
    }
}
