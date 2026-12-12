package de.axelcypher.atrium.media

import android.graphics.Bitmap
import android.media.session.MediaSession
import kotlin.math.roundToInt

/**
 * Was die Musik-Karte im App-Menü zeigt (docs/architecture.md, „Benachrichtigungen und Musik“); nur im Speicher.
 *
 * @property session Sitzung, die die Karte zeigt: Knopf und Tippen wirken nur auf sie, auch wenn [MediaSource] inzwischen
 *   eine andere gewählt hat
 * @property appName Name der App, der die Sitzung gehört
 * @property title Titel aus den Metadaten; leer, wenn er fehlt (die Oberfläche zeigt dann „(Ohne Titel)“)
 * @property artist Interpret aus den Metadaten; `null`, wenn er fehlt
 * @property playing die Sitzung spielt (Knopf „Pause“), sonst „Abspielen“
 * @property cover von [MediaSource] das Bild der Metadaten wie geliefert; das ViewModel ersetzt es durch die auf
 *   [COVER_SIZE_DP] verkleinerte Fassung ([CoverCache])
 */
data class NowPlaying(
    val session: MediaSession.Token,
    val appName: String,
    val title: String,
    val artist: String?,
    val playing: Boolean,
    val cover: Bitmap?,
) {
    companion object {
        /** Kantenlänge des Covers auf der Karte (docs/design.md); auf diese Größe wird es verkleinert. */
        const val COVER_SIZE_DP = 40f
    }
}

/**
 * Verkleinert Cover auf die Größe der Karte und merkt sich das letzte: Bei Abspielen und Pause bleibt das Bild der
 * Metadaten dasselbe Objekt und wird nicht noch einmal verkleinert. Hält nur das zuletzt gezeigte Bild, nur im Speicher.
 * Nicht threadsicher: nur nacheinander benutzen (im ViewModel innerhalb eines `mapLatest`).
 */
class CoverCache {
    private var source: Bitmap? = null
    private var sizePx = 0
    private var scaled: Bitmap? = null

    /**
     * [cover] so verkleinert, dass die kürzere Seite [sizePx] misst (die Karte schneidet mittig zu); kleinere bleiben,
     * wie sie sind. `null` ohne Cover oder wenn das Verkleinern scheitert (dann zeigt die Karte das Notensymbol).
     */
    fun scaled(cover: Bitmap?, sizePx: Int): Bitmap? {
        if (cover !== source || sizePx != this.sizePx) {
            source = cover
            this.sizePx = sizePx
            scaled = cover?.let { scale(it, sizePx) }
        }
        return scaled
    }

    private fun scale(cover: Bitmap, sizePx: Int): Bitmap? = try {
        val shorter = minOf(cover.width, cover.height)
        when {
            shorter <= 0 || sizePx <= 0 -> null
            shorter <= sizePx -> cover
            else -> {
                val factor = sizePx.toFloat() / shorter
                val width = (cover.width * factor).roundToInt().coerceAtLeast(1)
                val height = (cover.height * factor).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(cover, width, height, true)
            }
        }
    } catch (_: RuntimeException) {
        null
    } catch (_: OutOfMemoryError) {
        // Riesiges Bild: nur das Cover fehlt, nicht die Karte.
        null
    }
}
