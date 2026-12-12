package de.axelcypher.atrium.update

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.edit
import de.axelcypher.atrium.BuildConfig
import de.axelcypher.atrium.core.UpdateCandidate
import de.axelcypher.atrium.core.UpdateClient
import de.axelcypher.atrium.core.UpdateException
import de.axelcypher.atrium.core.UpdateSchedule
import de.axelcypher.atrium.core.UpdateSelector
import de.axelcypher.atrium.core.UpdateStatus
import de.axelcypher.atrium.core.UpdateStep
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Auto-Update aus den GitHub-Releases (Schritt 11, docs/architecture.md „Auto-Update“). Prüft beim Start des
 * Startbildschirms, wenn fällig ([UpdateSchedule]), lädt ein neueres Release, prüft es ([ApkVerifier]) und installiert es,
 * sobald der Startbildschirm nicht zu sehen ist, oder auf Tippen auf „Update auf … installieren“ im Startmenü.
 *
 * Lebt so lange wie der Prozess. Alle Felder werden nur im Main-Thread gelesen und geschrieben; Netz und Dateien laufen
 * in [Dispatchers.IO]. Was einen neuen Prozess überdauern muss, steht in den SharedPreferences `update` (nur Zahlen):
 * Zeitpunkt der letzten Prüfung ohne Update, des letzten Versuchs, ein gesperrter Versionscode und der Versionscode, der
 * nur noch auf Tippen installiert wird. Debug-Builds prüfen nicht: Sie sind mit einem anderen Schlüssel signiert und
 * lassen sich nicht aus einem Release aktualisieren.
 */
object AtriumUpdates {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val client = UpdateClient()

    private val mutableStatus = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val status: StateFlow<UpdateStatus> = mutableStatus.asStateFlow()

    /** Was die Activity jetzt öffnen soll (nach Tippen, nur solange Atrium vorn ist); [consumeLaunch] nimmt es ab. */
    private val mutableLaunch = MutableStateFlow<Intent?>(null)
    val launchRequest: StateFlow<Intent?> = mutableLaunch.asStateFlow()

    private var foreground = false
    private var job: Job? = null
    private var candidate: UpdateCandidate? = null
    private var apk: File? = null
    private var installing = false
    private var installAskedByUser = false

    /** Bestätigung aus einer stillen Installation im Hintergrund; öffnet sich erst auf Tippen. */
    private var confirmation: Intent? = null

    /** Android hat für das bereite Update schon eine Bestätigung verlangt oder die Installation ist gescheitert: nicht still erneut. */
    private var onlyOnTap = false

    /** Letzte Prüfung in diesem Prozess, die ein Update gefunden hat (nicht gespeichert, siehe [checkIfDue]). */
    private var lastFoundMs: Long? = null

    /** Startbildschirm sichtbar: Zustand auffrischen (Freigabe kann sich geändert haben) und prüfen, wenn fällig. */
    fun onStart(context: Context) {
        val app = context.applicationContext
        foreground = true
        advance(app, userAsked = false)
        checkIfDue(app)
    }

    /**
     * Startbildschirm verlassen: Eine bereite APK wird jetzt installiert. Was noch zum Öffnen bereitlag, springt nicht
     * später unvermittelt auf: Eine Bestätigung wartet auf das nächste Tippen, die Einstellung entfällt (der Eintrag im
     * Startmenü bleibt).
     */
    fun onStop(context: Context) {
        foreground = false
        mutableLaunch.value?.let { pending ->
            mutableLaunch.value = null
            if (pending.action != Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES) confirmation = pending
        }
        advance(context.applicationContext, userAsked = false)
    }

    /**
     * Tippen auf „Update auf … installieren“. Liefert ein Intent, das die Activity öffnen soll (Einstellung „Unbekannte
     * Apps installieren“ oder den Bestätigungsdialog von Android), sonst `null`.
     */
    fun onUserInstall(context: Context): Intent? {
        val app = context.applicationContext
        confirmation?.let {
            confirmation = null
            return it
        }
        val update = candidate ?: return null
        if (job?.isActive == true) return null
        if (apk == null) {
            // Download war gescheitert: neu laden und danach gleich installieren (das Tippen gilt weiter).
            job = scope.launch { download(app, update, userAsked = true, needsTap = onlyOnTap) }
            return null
        }
        return advance(app, userAsked = true)
    }

    /** Die Activity hat [intent] aus [launchRequest] geöffnet. */
    fun consumeLaunch(intent: Intent) {
        if (mutableLaunch.value === intent) mutableLaunch.value = null
    }

    /** Ergebnis der PackageInstaller-Sitzung, vom [InstallResultReceiver] im Main-Thread. */
    internal fun onInstallResult(context: Context, result: InstallResult) {
        val app = context.applicationContext
        val askedByUser = installAskedByUser
        installing = false
        installAskedByUser = false
        // Ergebnis einer Sitzung aus einem früheren Prozess: verwerfen; die nächste Installation räumt sie weg.
        val update = candidate ?: return
        val version = update.versionName
        when (result) {
            is InstallResult.NeedsConfirmation -> {
                markNeedsTap(app, update)
                mutableStatus.value = UpdateStatus.NeedsConfirmation(version)
                // Sofort nur, wenn der Nutzer getippt hat und Atrium noch vorn ist; sonst erst auf das nächste Tippen.
                if (askedByUser && foreground) mutableLaunch.value = result.confirmation else confirmation = result.confirmation
            }
            InstallResult.Installed -> {
                // Meist beendet Android den Prozess vorher; dann räumt die erste Prüfung des neuen Prozesses auf.
                reset(app)
                scope.launch { withContext(Dispatchers.IO) { clearDownloads(app) } }
            }
            InstallResult.Aborted -> {
                confirmation = null
                markNeedsTap(app, update)
                mutableStatus.value = UpdateStatus.Ready(version)
            }
            is InstallResult.Failed -> {
                markNeedsTap(app, update)
                mutableStatus.value = UpdateStatus.Failed(version, result.message)
            }
        }
    }

    /**
     * Prüft, wenn fällig. Den Zeitpunkt in `last_check` schreibt Atrium nur, wenn es nichts zu tun gibt: Endet der Prozess,
     * bevor ein gefundenes Update installiert ist, prüft der nächste beim Start gleich wieder (eine fertige APK nimmt er
     * ohne neuen Download), und nach einem Update räumt die erste Prüfung des neuen Prozesses die APK weg. Innerhalb eines
     * Prozesses gilt der Abstand ab [lastFoundMs], damit ein wartendes Update nicht alle 30 Minuten neu geprüft wird.
     */
    private fun checkIfDue(app: Context) {
        if (BuildConfig.DEBUG || job?.isActive == true || installing) return
        val prefs = prefs(app)
        val now = System.currentTimeMillis()
        val lastSuccess = listOfNotNull(prefs.getLong(KEY_LAST_CHECK, 0L).takeIf { it > 0 }, lastFoundMs).maxOrNull()
        val lastAttempt = prefs.getLong(KEY_LAST_ATTEMPT, 0L).takeIf { it > 0 }
        if (!UpdateSchedule.isDue(now, lastSuccess, lastAttempt)) return
        prefs.edit { putLong(KEY_LAST_ATTEMPT, now) }
        job = scope.launch {
            val found = try {
                withContext(Dispatchers.IO) {
                    client.latestRelease()?.let { UpdateSelector.select(it, app.installedVersionCode()) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Kein Netz oder GitHub nicht erreichbar: still, nach UpdateSchedule.RETRY_INTERVAL_MS erneut.
                return@launch
            }
            // Läuft inzwischen eine Installation, bleibt alles, wie es ist.
            if (installing) return@launch
            if (found == null || found.versionCode == prefs.getLong(KEY_REJECTED_CODE, -1L)) {
                // Nichts zu tun: Zeitpunkt merken und Reste leeren (auch die APK eines eben installierten Updates).
                prefs.edit { putLong(KEY_LAST_CHECK, now) }
                reset(app)
                withContext(Dispatchers.IO) { clearDownloads(app) }
                return@launch
            }
            lastFoundMs = now
            // Dasselbe Update liegt schon bereit: nichts neu laden.
            if (apk != null && candidate?.versionCode == found.versionCode) return@launch
            val needsTap = found.versionCode == prefs.getLong(KEY_TAP_CODE, -1L)
            download(app, found, userAsked = false, needsTap = needsTap)
        }
    }

    /**
     * Lädt und prüft [update]; eine passende APK aus einem früheren Prozess wird ohne neuen Download genommen. Ein dauerhafter
     * Fehler ([UpdateException.permanent]: Größe, Prüfsumme, Paket, Versionscode, Signatur) sperrt diesen Versionscode, bis
     * ein neueres Release kommt; dann zeigt Atrium nichts, weil ein neuer Versuch nicht hilft. Ein Netzfehler bleibt als
     * „erneut versuchen“ stehen. [userAsked]: der Nutzer hat getippt, danach gleich installieren. [needsTap]: Android hat für
     * diese Version schon eine Bestätigung verlangt oder die Installation ist gescheitert, also nicht still installieren.
     */
    private suspend fun download(app: Context, update: UpdateCandidate, userAsked: Boolean, needsTap: Boolean) {
        candidate = update
        apk = null
        confirmation = null
        onlyOnTap = needsTap
        mutableStatus.value = UpdateStatus.Downloading(update.versionName)
        try {
            apk = withContext(Dispatchers.IO) {
                val file = File(downloadDir(app), "atrium-${update.versionName}-${update.versionCode}.apk")
                downloadDir(app).listFiles()?.filter { it != file }?.forEach { it.delete() }
                if (!client.isComplete(update, file)) client.download(update, file)
                try {
                    ApkVerifier(app).verify(file, update)
                } catch (e: UpdateException) {
                    file.delete()
                    throw e
                }
                file
            }
            mutableStatus.value = UpdateStatus.Ready(update.versionName)
            val settings = advance(app, userAsked)
            if (settings != null && foreground) mutableLaunch.value = settings
        } catch (e: CancellationException) {
            throw e
        } catch (e: UpdateException) {
            if (e.permanent) reject(app, update) else mutableStatus.value = UpdateStatus.Failed(update.versionName, e.message ?: FAILED)
        } catch (e: Exception) {
            mutableStatus.value = UpdateStatus.Failed(update.versionName, e.message ?: FAILED)
        }
    }

    /** Dieses Release passt nie: Versionscode sperren, als geprüft vermerken, nichts anzeigen. */
    private suspend fun reject(app: Context, update: UpdateCandidate) {
        prefs(app).edit {
            putLong(KEY_REJECTED_CODE, update.versionCode)
            putLong(KEY_LAST_CHECK, System.currentTimeMillis())
        }
        reset(app)
        withContext(Dispatchers.IO) { clearDownloads(app) }
    }

    /** Nächster Schritt mit bereiter APK nach [UpdateSchedule.nextStep]; liefert die Einstellung, wenn sie zu öffnen ist. */
    private fun advance(app: Context, userAsked: Boolean): Intent? {
        val file = apk ?: return null
        val update = candidate ?: return null
        if (installing) return null
        val canInstall = ApkInstaller.canInstall(app)
        return when (UpdateSchedule.nextStep(foreground, canInstall, userAsked, onlyOnTap)) {
            UpdateStep.WAIT -> {
                mutableStatus.value = when {
                    !canInstall -> UpdateStatus.NeedsPermission(update.versionName)
                    mutableStatus.value is UpdateStatus.NeedsConfirmation -> mutableStatus.value
                    mutableStatus.value is UpdateStatus.Failed -> mutableStatus.value
                    else -> UpdateStatus.Ready(update.versionName)
                }
                null
            }
            UpdateStep.ASK_PERMISSION -> {
                mutableStatus.value = UpdateStatus.NeedsPermission(update.versionName)
                ApkInstaller.permissionSettingsIntent(app)
            }
            UpdateStep.INSTALL -> {
                installing = true
                installAskedByUser = userAsked
                confirmation = null
                mutableStatus.value = UpdateStatus.Installing(update.versionName)
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) { ApkInstaller.install(app, file) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        installing = false
                        installAskedByUser = false
                        markNeedsTap(app, update)
                        mutableStatus.value = UpdateStatus.Failed(update.versionName, e.message ?: "Installation konnte nicht starten")
                    }
                }
                null
            }
        }
    }

    /** Für [update] nicht mehr still installieren, auch nicht in einem neuen Prozess. */
    private fun markNeedsTap(app: Context, update: UpdateCandidate) {
        onlyOnTap = true
        prefs(app).edit { putLong(KEY_TAP_CODE, update.versionCode) }
    }

    private fun reset(app: Context) {
        candidate = null
        apk = null
        confirmation = null
        onlyOnTap = false
        lastFoundMs = null
        mutableStatus.value = UpdateStatus.Idle
        prefs(app).edit { remove(KEY_TAP_CODE) }
    }

    private fun prefs(app: Context) = app.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)

    private fun downloadDir(app: Context): File = File(app.cacheDir, "updates").apply { mkdirs() }

    /** Leert den Download-Ordner; alte APKs (auch nach einem erfolgreichen Update) bleiben so nicht liegen. */
    private fun clearDownloads(app: Context) {
        downloadDir(app).listFiles()?.forEach { it.delete() }
    }

    /**
     * SharedPreferences `update` (nur Zahlen, keine Daten des Nutzers): Zeitpunkt der letzten Prüfung ohne neues Update und
     * des letzten Versuchs, der nach einem dauerhaften Fehler gesperrte Versionscode und der Versionscode, der nur noch auf
     * Tippen installiert wird.
     */
    private const val PREFS_UPDATE = "update"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_LAST_ATTEMPT = "last_attempt"
    private const val KEY_REJECTED_CODE = "rejected_code"
    private const val KEY_TAP_CODE = "tap_code"
    private const val FAILED = "Update konnte nicht geladen werden"
}
