package de.axelcypher.atrium.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import de.axelcypher.atrium.core.PixelSize
import de.axelcypher.atrium.core.WallpaperCopyFile
import de.axelcypher.atrium.core.WallpaperCrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Hintergrundbild, das der Nutzer in Atrium wählt, und Atriums Kopie davon (Schritt 21, docs/architecture.md,
 * „Hintergrund des App-Menüs“). Wo das Gerät keine Unschärfe zwischen Fenstern zeigt, kann Atrium das Bild des Systems
 * nicht lesen (`WallpaperManager.getDrawable` gibt Apps ohne Systemrecht seit Android 14 nur das Standardbild). Deshalb
 * wählt der Nutzer das Bild in Atrium ([choose], Photo Picker ohne Berechtigung); Atrium schneidet es auf den Bildschirm
 * zu, setzt es als Hintergrund des Startbildschirms (`SET_WALLPAPER`, normale Berechtigung) und behält eine verkleinerte
 * Kopie ([copy]) in `noBackupFilesDir`, die die Oberfläche verwischt.
 *
 * Die Kopie gilt nur, solange das System noch dieses Bild zeigt: Ihr Dateiname trägt die Nummer, die das System beim
 * Setzen vergeben hat ([WallpaperCopyFile]); [refresh] (in `onStart` über [start] und, solange Atrium gestartet ist, bei
 * jedem neuen Hintergrundbild) vergleicht sie mit der jetzigen und löscht eine veraltete Kopie. Alles läuft nacheinander (ein [Mutex]) auf `Dispatchers.IO` in [scope] (dem des ViewModels).
 */
class OwnWallpaper(context: Context, private val scope: CoroutineScope) {
    private val context: Context = context.applicationContext
    private val manager: WallpaperManager by lazy { WallpaperManager.getInstance(this.context) }
    private val dir: File by lazy { File(this.context.noBackupFilesDir, DIR_NAME) }
    private val lock = Mutex()

    // Nummer des Hintergrundbilds zur Kopie in [copy]; 0 ohne. Nur unter [lock].
    private var shownId = 0

    private val _copy = MutableStateFlow<ImageBitmap?>(null)
    /** Die gültige Kopie des Hintergrundbilds (unverwischt, ein Viertel so breit wie der Bildschirm); `null` ohne. */
    val copy: StateFlow<ImageBitmap?> = _copy.asStateFlow()

    private val noticeChannel = Channel<WallpaperNotice>(Channel.BUFFERED)
    /** Kurze Meldungen (Bild nicht gesetzt); die Activity zeigt sie, sobald sie zu sehen ist. */
    val notices: Flow<WallpaperNotice> = noticeChannel.receiveAsFlow()

    // Setzt eine andere App das Hintergrundbild, während Atrium zu sehen ist, meldet das System neue Farben (Review 21 R1).
    private val colorsChanged = WallpaperManager.OnColorsChangedListener { _, which ->
        if ((which and WallpaperManager.FLAG_SYSTEM) != 0) refresh()
    }
    private var watching = false

    init {
        // Beim Start die gespeicherte Kopie lesen, wenn sie noch zum Hintergrundbild passt.
        refresh()
    }

    /**
     * In `onStart`: prüft die Kopie ([refresh]) und prüft sie danach bei jedem neuen Hintergrundbild des Startbildschirms
     * erneut, bis [stop], auch wenn eine andere App es tauscht, während Atrium zu sehen ist (das System meldet dann neue
     * Farben, `OnColorsChangedListener`, ohne Berechtigung). Nur auf dem Main-Thread.
     */
    fun start() {
        if (!watching) {
            watching = true
            manager.addOnColorsChangedListener(colorsChanged, Handler(Looper.getMainLooper()))
        }
        refresh()
    }

    /** In `onStop`: keine Meldungen über neue Hintergrundbilder mehr; in [start] wird ohnehin neu geprüft. */
    fun stop() {
        if (!watching) return
        watching = false
        manager.removeOnColorsChangedListener(colorsChanged)
    }

    /**
     * Prüft, ob die Kopie noch zum Hintergrundbild des Systems passt (über [start] in `onStart` und bei neuen Farben des
     * Hintergrundbilds: Der Nutzer oder eine andere App kann es inzwischen getauscht haben), und liest sie, falls noch
     * nicht geschehen. Eine veraltete Kopie wird gelöscht; welche Datei gilt, wählt [WallpaperCopyFile.select].
     */
    fun refresh() {
        scope.launch {
            lock.withLock {
                val shown = withContext(Dispatchers.IO) { readValid() }
                _copy.value = shown
            }
        }
    }

    /**
     * „Hintergrundbild wählen …“: dekodiert das Bild [uri] aus dem Photo Picker auf die Größe des Bildschirms [screen]
     * (natürliche Lage, [WallpaperCrop.naturalSize]), schneidet es mittig zu, setzt es als Hintergrund des Startbildschirms
     * und behält die verkleinerte Kopie. Scheitert etwas, bleibt alles wie es war und es kommt eine kurze Meldung.
     */
    fun choose(uri: Uri, screen: PixelSize) {
        scope.launch {
            lock.withLock {
                val chosen = try {
                    withContext(Dispatchers.IO) { setFrom(uri, screen) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IOException) {
                    Log.w(TAG, "Hintergrundbild nicht gesetzt: ${e.javaClass.name}")
                    null
                } catch (e: RuntimeException) {
                    Log.w(TAG, "Hintergrundbild nicht gesetzt: ${e.javaClass.name}")
                    null
                }
                if (chosen == null) {
                    noticeChannel.trySend(WallpaperNotice.NOT_SET)
                } else {
                    _copy.value = chosen
                }
            }
        }
    }

    /**
     * Kopie, wenn es eine gibt und sie noch zum Hintergrundbild des Systems passt; eine veraltete wird gelöscht. Die schon
     * gelesene oder eben gewählte Kopie bleibt, ohne neu zu dekodieren (auch wenn ihre Datei nicht geschrieben werden konnte).
     */
    private fun readValid(): ImageBitmap? {
        val shown = _copy.value
        val files = dir.listFiles().orEmpty()
        // Auswahl als reine Funktion in core (Review 21 R3); hier nur Dateien und Dekodieren.
        val choice = WallpaperCopyFile.select(files.map { it.name }, currentId(), if (shown != null) shownId else 0)
        // Übrig gebliebene Dateien (halb geschrieben, ältere Kopien) und eine veraltete Kopie weg.
        files.filter { it.name in choice.delete }.forEach { it.delete() }
        if (choice.keepShown) return shown
        shownId = 0
        val file = choice.decode?.let { File(dir, it) } ?: return null
        val bitmap = BitmapFactory.decodeFile(file.path) ?: run {
            file.delete()
            return null
        }
        shownId = choice.decodeId
        return bitmap.asImageBitmap()
    }

    /** Nummer des jetzigen Hintergrundbilds des Startbildschirms; `null`, wenn das System sie nicht herausgibt. */
    private fun currentId(): Int? = try {
        manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM)
    } catch (e: SecurityException) {
        Log.w(TAG, "Nummer des Hintergrundbilds nicht lesbar: ${e.javaClass.name}")
        null
    }

    /** Dekodiert, setzt und speichert; `null`, wenn das System das Bild nicht annimmt. Nur auf `Dispatchers.IO`. */
    private fun setFrom(uri: Uri, screen: PixelSize): ImageBitmap? {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        // ImageDecoder dreht nach EXIF; die Größe in info ist schon gedreht.
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val plan = WallpaperCrop.plan(info.size.width, info.size.height, screen.width, screen.height)
            decoder.setTargetSize(plan.scaled.width, plan.scaled.height)
            decoder.crop = Rect(plan.crop.left, plan.crop.top, plan.crop.right, plan.crop.bottom)
            // Software: Das System komprimiert das Bild beim Setzen, und die Kopie wird verkleinert.
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        // Nur der Startbildschirm: Den Sperrbildschirm ersetzt Atrium nicht (docs/plan.md, „Nicht geplant“). Ohne
        // System-Sicherung des Bilds (allowBackup false, Review 21 R4): Auf einem anderen Gerät wählt man es neu, wie
        // Atrium sonst nichts in die System-Sicherung gibt.
        val id = manager.setBitmap(bitmap, null, false, WallpaperManager.FLAG_SYSTEM)
        if (id <= 0) return null
        val size = WallpaperCrop.copySize(bitmap.width, bitmap.height, screen.width)
        val copy = bitmap.scale(size.width, size.height)
        if (copy !== bitmap) bitmap.recycle()
        store(copy, id)
        shownId = id
        return copy.asImageBitmap()
    }

    /**
     * Schreibt die Kopie für das Hintergrundbild [id]: erst in eine Zwischendatei, dann umbenannt, dann die alten
     * gelöscht. Scheitert das Schreiben, gilt die Kopie bis zum nächsten Start nur im Speicher.
     */
    private fun store(copy: Bitmap, id: Int) {
        try {
            if (!dir.isDirectory && !dir.mkdirs()) throw IOException("Ordner fehlt")
            val name = WallpaperCopyFile.fileName(id)
            val temp = File(dir, "$name$TEMP_SUFFIX")
            temp.outputStream().use { out ->
                if (!copy.compress(Bitmap.CompressFormat.WEBP_LOSSY, COPY_QUALITY, out)) throw IOException("nicht kodiert")
            }
            val target = File(dir, name)
            if (!temp.renameTo(target)) throw IOException("nicht umbenannt")
            dir.listFiles().orEmpty().filter { it != target }.forEach { it.delete() }
        } catch (e: IOException) {
            Log.w(TAG, "Kopie des Hintergrundbilds nicht gespeichert: ${e.javaClass.name}")
        }
    }

    private companion object {
        const val TAG = "AtriumWallpaper"

        /** Ordner in `noBackupFilesDir`: gehört weder in die System-Sicherung noch in Atriums Sicherung. */
        const val DIR_NAME = "wallpaper"
        const val TEMP_SUFFIX = ".tmp"

        /** Qualität der verlustbehafteten Kopie; sie wird ohnehin verwischt. */
        const val COPY_QUALITY = 90
    }
}

/** Meldungen zum Hintergrundbild für die Activity. */
enum class WallpaperNotice {
    /** Das Bild ließ sich nicht lesen oder das System hat es nicht angenommen; alles bleibt, wie es war. */
    NOT_SET,
}
