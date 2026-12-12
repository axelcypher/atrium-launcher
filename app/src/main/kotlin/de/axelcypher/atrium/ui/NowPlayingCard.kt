package de.axelcypher.atrium.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.axelcypher.atrium.R
import de.axelcypher.atrium.core.MusicCard
import de.axelcypher.atrium.media.NowPlaying

/** Mindesthöhe und Ecken der Karte (docs/design.md, „Musik-Karte“); bei großer Schrift wächst sie mit. */
private val CARD_MIN_HEIGHT = 56.dp
private val CARD_CORNER = 16.dp

/** Cover 40 × 40 mit Ecken 10; in dieser Größe verkleinert das ViewModel das Bild. */
private val COVER_SIZE = NowPlaying.COVER_SIZE_DP.dp
private val COVER_CORNER = 10.dp

/** Knopf Abspielen/Pause und das Zeichen darin. */
private val BUTTON_SIZE = 44.dp
private val GLYPH_SIZE = 18.dp

/**
 * Musik-Karte im App-Menü (Schritt 07, docs/architecture.md, „Benachrichtigungen und Musik“): links das Cover (ohne Cover
 * eine Fläche mit Notensymbol), daneben der Titel und darunter „Interpret · App“ ([MusicCard.subtitle]), je eine Zeile;
 * rechts ein Knopf Abspielen bzw. Pause ([onToggle]). Tippen auf die Karte öffnet die App der Sitzung ([onOpen]).
 *
 * Für Bedienungshilfen ist die Karte ein Element: Sie liest „Titel, Interpret, App“ ([MusicCard.spoken]), Tippen heißt
 * „Öffnen“, dazu die Aktion „Abspielen“ bzw. „Pause“; Cover, Texte und Knopf sprechen nicht selbst.
 */
@Composable
internal fun NowPlayingCard(info: NowPlaying, onToggle: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val title = info.title.ifBlank { stringResource(R.string.music_untitled) }
    val subtitle = MusicCard.subtitle(info.artist, info.appName)
    val spoken = MusicCard.spoken(title, info.artist, info.appName)
    val openLabel = stringResource(R.string.music_open)
    val toggleLabel = stringResource(if (info.playing) R.string.music_pause else R.string.music_play)
    val toggle by rememberUpdatedState(onToggle)
    val toggleAction = remember(toggleLabel) {
        CustomAccessibilityAction(toggleLabel) {
            toggle()
            true
        }
    }
    val shape = RoundedCornerShape(CARD_CORNER)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = CARD_MIN_HEIGHT)
            .clip(shape)
            .background(AtriumColors.MusicCard)
            .border(1.dp, AtriumColors.MusicCardBorder, shape)
            .clickable(onClickLabel = openLabel, onClick = onOpen)
            .semantics {
                contentDescription = spoken
                customActions = listOf(toggleAction)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Nur die Karte spricht (oben); der Knopf bleibt mit dem Finger bedienbar.
        Row(
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {}
                .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Cover(info.cover)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    title,
                    color = AtriumColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        subtitle,
                        color = AtriumColors.MusicSubtitle,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .size(BUTTON_SIZE)
                    .clip(CircleShape)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                PlayPauseGlyph(playing = info.playing)
            }
        }
    }
}

/** Cover 40 × 40 mit Ecken 10, mittig zugeschnitten; ohne Cover eine Fläche `#3B3B3B` mit Notensymbol. */
@Composable
private fun Cover(cover: Bitmap?) {
    val shape = RoundedCornerShape(COVER_CORNER)
    if (cover != null) {
        Image(
            remember(cover) { cover.asImageBitmap() },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(COVER_SIZE).clip(shape),
        )
    } else {
        Box(Modifier.size(COVER_SIZE).background(AtriumColors.MusicCover, shape), contentAlignment = Alignment.Center) {
            Text("♪", color = AtriumColors.Text, fontSize = 18.sp)
        }
    }
}

/** Abspielen (Dreieck) oder, während die Sitzung spielt, Pause (zwei Balken), weiß. */
@Composable
private fun PlayPauseGlyph(playing: Boolean) {
    Canvas(Modifier.size(GLYPH_SIZE)) {
        val w = size.width
        val h = size.height
        if (playing) {
            val bar = Size(w * 0.22f, h * 0.76f)
            val corner = CornerRadius(w * 0.05f)
            drawRoundRect(AtriumColors.Text, Offset(w * 0.2f, h * 0.12f), bar, corner)
            drawRoundRect(AtriumColors.Text, Offset(w * 0.58f, h * 0.12f), bar, corner)
        } else {
            val triangle = Path().apply {
                moveTo(w * 0.24f, h * 0.1f)
                lineTo(w * 0.24f, h * 0.9f)
                lineTo(w * 0.9f, h * 0.5f)
                close()
            }
            drawPath(triangle, AtriumColors.Text)
        }
    }
}
