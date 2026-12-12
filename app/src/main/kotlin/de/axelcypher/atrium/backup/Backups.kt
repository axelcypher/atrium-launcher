package de.axelcypher.atrium.backup

import android.content.Context
import android.net.Uri
import android.util.Log
import de.axelcypher.atrium.BuildConfig
import de.axelcypher.atrium.core.Backup
import de.axelcypher.atrium.core.BackupError
import de.axelcypher.atrium.core.BackupInfo
import de.axelcypher.atrium.core.BackupRead
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Sichern und Wiederherstellen der Einrichtung als Datei (Schritt 13, docs/architecture.md, „Sicherung“), mit den
 * Abschnitten [entries] (je Store einer, angemeldet im [de.axelcypher.atrium.LauncherViewModel]). Läuft in [scope] (dem
 * des ViewModels, also auf dem Main-Thread); Lesen und Schreiben der Datei auf `Dispatchers.IO`, das Format auf
 * `Dispatchers.Default`.
 *
 * Wiederherstellen geht in zwei Schritten: [open] liest die Datei ganz und zeigt die Rückfrage mit Übersicht ([dialog]),
 * erst [confirm] spielt sie ein. Dabei wird zuerst jeder Abschnitt vorbereitet; scheitert das, ändert sich nichts. Dann
 * setzt ein Zug auf dem Main-Thread alle Abschnitte, ohne Pause dazwischen, und jeder Store speichert wie bei einer
 * Änderung in der Oberfläche; wirft ein Abschnitt dabei, gehen die schon gesetzten auf den Stand vorher zurück
 * ([applyAll]). Danach gleicht [afterRestore] ab, was zwischen Abschnitten gilt (Plätze und Ordner, Schritt 18). Fehler
 * zeigt [dialog], Erfolg eine kurze Meldung ([notices]).
 */
class Backups(
    context: Context,
    private val scope: CoroutineScope,
    private val entries: List<BackupEntry<*>>,
    private val afterRestore: () -> Unit = {},
) {
    private val resolver = context.applicationContext.contentResolver
    private val sections = entries.map { it.section }

    private val _dialog = MutableStateFlow<BackupDialog?>(null)
    /** Rückfrage vor dem Einspielen oder Fehler; `null`, wenn kein Dialog offen ist. */
    val dialog: StateFlow<BackupDialog?> = _dialog.asStateFlow()

    private val noticeChannel = Channel<BackupNotice>(Channel.BUFFERED)
    /** Kurze Meldungen nach Erfolg, je eine; die Activity zeigt sie, sobald sie zu sehen ist. */
    val notices: Flow<BackupNotice> = noticeChannel.receiveAsFlow()

    // Die gelesene Datei, solange die Rückfrage offen ist. Nur auf dem Main-Thread.
    private var pending: BackupRead.Restorable? = null

    // Sichern oder Lesen läuft: Ein zweiter Auftrag kommt erst danach dran (doppeltes Tippen). Nur auf dem Main-Thread.
    private var running: Job? = null

    /**
     * Schreibt die jetzige Einrichtung nach [uri] (vom Nutzer in der Dateiauswahl angelegt). Scheitert es, wird die Datei
     * nur entfernt, wenn sie vor dem Schreiben leer war ([Backup.discardable]): Manche Anbieter geben bei einem schon
     * vorhandenen Namen die bestehende Datei zurück, eine ältere Sicherung darin bleibt. Läuft gerade ein anderer Auftrag,
     * gilt dasselbe für die eben angelegte Datei, und ein Hinweis erscheint (Code-Review).
     */
    fun save(uri: Uri) {
        val started = start {
            val discardable = Backup.discardable(BackupFiles.size(resolver, uri))
            val text = try {
                val parts = entries.map { it.part() }
                val info = BackupInfo(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, Instant.now())
                withContext(Dispatchers.Default) { Backup.encode(info, parts) }
                    ?: return@start fail(uri, discardable, BackupProblem.SAVE_TOO_LARGE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RuntimeException) {
                Log.w(TAG, "Sicherung nicht erstellt: ${e.javaClass.name}")
                return@start fail(uri, discardable, BackupProblem.WRITE_FAILED)
            }
            if (BackupFiles.write(resolver, uri, text)) {
                noticeChannel.trySend(BackupNotice.SAVED)
            } else {
                fail(uri, discardable, BackupProblem.WRITE_FAILED)
            }
        }
        if (!started) {
            scope.launch { if (Backup.discardable(BackupFiles.size(resolver, uri))) BackupFiles.discard(resolver, uri) }
        }
    }

    /** Liest die Sicherung [uri] und zeigt die Rückfrage mit Übersicht oder den Grund, warum sie sich nicht einspielen lässt. */
    fun open(uri: Uri) {
        start {
            close()
            val read = when (val file = BackupFiles.read(resolver, uri)) {
                BackupFiles.Read.Failed -> null
                BackupFiles.Read.TooLarge -> BackupRead.Failed(BackupError.TOO_LARGE)
                is BackupFiles.Read.Bytes -> withContext(Dispatchers.Default) { Backup.decode(file.bytes, sections) }
            }
            _dialog.value = when (read) {
                null -> BackupDialog.Failed(BackupProblem.READ_FAILED)
                is BackupRead.Failed -> BackupDialog.Failed(problemOf(read.error))
                is BackupRead.Restorable -> BackupDialog.Confirm(previewOf(entries, read)).also { pending = read }
            }
        }
    }

    /**
     * „Wiederherstellen“ in der Rückfrage: spielt die gelesene Sicherung ein. Erst wird jeder Abschnitt vorbereitet (wartet,
     * bis sein Store gelesen ist; Kalender-IDs auf das Gerät gezogen), dann setzt ein Zug alle; danach gilt alles sofort.
     * Wirft ein Abschnitt beim Setzen, kommt der vorige Stand zurück und der Fehler-Dialog erscheint, ohne Absturz.
     */
    fun confirm() {
        val read = pending ?: return
        pending = null
        _dialog.value = null
        scope.launch {
            val steps = try {
                entries.mapNotNull { it.prepared(read) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: RuntimeException) {
                Log.w(TAG, "Sicherung nicht eingespielt: ${e.javaClass.name}")
                _dialog.value = BackupDialog.Failed(BackupProblem.APPLY_FAILED)
                return@launch
            }
            val failed = applyAll(steps)
            if (failed != null) {
                Log.w(TAG, "Sicherung nicht eingespielt, vorheriger Stand zurück: ${failed.javaClass.name}")
                _dialog.value = BackupDialog.Failed(BackupProblem.APPLY_FAILED)
                return@launch
            }
            // Abschnitte, die voneinander abhängen (Plätze und Ordner), erst jetzt abgleichen (Review 18 R6).
            afterRestore()
            noticeChannel.trySend(BackupNotice.RESTORED)
        }
    }

    /** Schließt Rückfrage oder Fehler; eine gelesene, nicht eingespielte Sicherung wird vergessen. */
    fun close() {
        pending = null
        _dialog.value = null
    }

    /** Startet [block]; läuft schon ein Auftrag, nicht, sondern ein Hinweis erscheint (`false`). */
    private fun start(block: suspend () -> Unit): Boolean {
        if (running?.isActive == true) {
            noticeChannel.trySend(BackupNotice.BUSY)
            return false
        }
        running = scope.launch { block() }
        return true
    }

    private suspend fun fail(uri: Uri, discard: Boolean, problem: BackupProblem) {
        if (discard) BackupFiles.discard(resolver, uri)
        _dialog.value = BackupDialog.Failed(problem)
    }

    private companion object {
        const val TAG = "Atrium"

        fun problemOf(error: BackupError): BackupProblem = when (error) {
            BackupError.TOO_LARGE -> BackupProblem.TOO_LARGE
            BackupError.NOT_A_BACKUP -> BackupProblem.NOT_A_BACKUP
            BackupError.NEWER_VERSION -> BackupProblem.NEWER_VERSION
            BackupError.NOTHING_TO_RESTORE -> BackupProblem.NOTHING_TO_RESTORE
        }
    }
}
