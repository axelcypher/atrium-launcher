package de.axelcypher.atrium.update

import android.content.Context
import android.content.Intent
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
 * in [Dispatchers.IO]. Debug-Builds prüfen nicht: Sie sind mit einem anderen Schlüssel signiert und lassen sich nicht aus
 * einem Release aktualisieren.
 */
object AtriumUpdates {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val client = UpdateClient()

    private val mutableStatus = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val status: StateFlow<UpdateStatus> = mutableStatus.asStateFlow()

    /** Bestätigung, die die Activity jetzt öffnen soll (nach Tippen); [consumeLaunch] nimmt sie ab. */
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
    private var lastAttemptMs: Long? = null

    /** Startbildschirm sichtbar: Zustand auffrischen (Freigabe kann sich geändert haben) und prüfen, wenn fällig. */
    fun onStart(context: Context) {
        val app = context.applicationContext
        foreground = true
        advance(app, userAsked = false)
        checkIfDue(app)
    }

    /** Startbildschirm verlassen: Eine bereite APK wird jetzt installiert. */
    fun onStop(context: Context) {
        foreground = false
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
        if (apk == null) {
            // Download war gescheitert: neu laden und danach gleich installieren (das Tippen gilt weiter).
            if (job?.isActive != true) job = scope.launch { download(app, update, userAsked = true) }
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
        installing = false
        val version = candidate?.versionName ?: return
        when (result) {
            is InstallResult.NeedsConfirmation -> {
                onlyOnTap = true
                mutableStatus.value = UpdateStatus.NeedsConfirmation(version)
                // Sofort nur, wenn der Nutzer getippt hat und Atrium noch vorn ist; sonst erst auf das nächste Tippen.
                if (installAskedByUser && foreground) mutableLaunch.value = result.confirmation else confirmation = result.confirmation
            }
            InstallResult.Installed -> {
                // Meist beendet Android den Prozess vorher; sonst aufräumen wie nach einer Prüfung ohne Update.
                reset()
                scope.launch { withContext(Dispatchers.IO) { clearDownloads(context.applicationContext) } }
            }
            InstallResult.Aborted -> {
                confirmation = null
                mutableStatus.value = UpdateStatus.Ready(version)
            }
            is InstallResult.Failed -> {
                onlyOnTap = true
                mutableStatus.value = UpdateStatus.Failed(version, result.message)
            }
        }
        installAskedByUser = false
    }

    private fun checkIfDue(app: Context) {
        if (BuildConfig.DEBUG || job?.isActive == true || installing || apk != null) return
        val prefs = app.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastSuccess = prefs.getLong(KEY_LAST_CHECK, 0L).takeIf { it > 0 }
        if (!UpdateSchedule.isDue(now, lastSuccess, lastAttemptMs)) return
        lastAttemptMs = now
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
            if (found == null || found.versionCode == prefs.getLong(KEY_REJECTED_CODE, -1L)) {
                // Nichts zu tun: Zeitpunkt merken und Reste leeren (auch die APK eines eben installierten Updates).
                prefs.edit { putLong(KEY_LAST_CHECK, now) }
                reset()
                withContext(Dispatchers.IO) { clearDownloads(app) }
            } else {
                // Kein Zeitpunkt: Endet der Prozess vor der Installation, prüft der nächste beim Start gleich wieder.
                download(app, found, userAsked = false)
            }
        }
    }

    /**
     * Lädt und prüft [update]. Ein dauerhafter Fehler ([UpdateException.permanent]: Größe, Prüfsumme, Paket, Versionscode,
     * Signatur) sperrt diesen Versionscode, bis ein neueres Release kommt; dann zeigt Atrium nichts, weil ein neuer Versuch
     * nicht hilft. Ein Netzfehler bleibt als „erneut versuchen“ stehen. [userAsked]: der Nutzer hat getippt, danach gleich
     * installieren.
     */
    private suspend fun download(app: Context, update: UpdateCandidate, userAsked: Boolean) {
        candidate = update
        apk = null
        confirmation = null
        onlyOnTap = false
        mutableStatus.value = UpdateStatus.Downloading(update.versionName)
        try {
            apk = withContext(Dispatchers.IO) {
                clearDownloads(app)
                val file = File(downloadDir(app), "atrium-${update.versionName}-${update.versionCode}.apk")
                client.download(update, file)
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
        app.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE).edit {
            putLong(KEY_REJECTED_CODE, update.versionCode)
            putLong(KEY_LAST_CHECK, System.currentTimeMillis())
        }
        reset()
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
                        onlyOnTap = true
                        mutableStatus.value = UpdateStatus.Failed(update.versionName, e.message ?: "Installation konnte nicht starten")
                    }
                }
                null
            }
        }
    }

    private fun reset() {
        candidate = null
        apk = null
        confirmation = null
        onlyOnTap = false
        mutableStatus.value = UpdateStatus.Idle
    }

    private fun downloadDir(app: Context): File = File(app.cacheDir, "updates").apply { mkdirs() }

    /** Leert den Download-Ordner; alte APKs (auch nach einem erfolgreichen Update) bleiben so nicht liegen. */
    private fun clearDownloads(app: Context) {
        downloadDir(app).listFiles()?.forEach { it.delete() }
    }

    /**
     * SharedPreferences `update`: Zeitpunkt der letzten Prüfung ohne neues Update und der gesperrte Versionscode (nur zwei
     * Zahlen, keine Daten des Nutzers).
     */
    private const val PREFS_UPDATE = "update"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_REJECTED_CODE = "rejected_code"
    private const val FAILED = "Update konnte nicht geladen werden"
}
