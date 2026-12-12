package de.axelcypher.atrium.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.provider.Settings
import androidx.core.content.IntentCompat
import de.axelcypher.atrium.core.UpdateException
import java.io.File

/** Ergebnis einer Installation, wie es der [InstallResultReceiver] meldet. */
sealed interface InstallResult {
    /** Android verlangt eine Bestätigung; [confirmation] öffnet den Systemdialog (nur aus dem Vordergrund starten). */
    data class NeedsConfirmation(val confirmation: Intent) : InstallResult

    data object Installed : InstallResult

    /** Der Nutzer hat im Systemdialog abgebrochen. */
    data object Aborted : InstallResult

    data class Failed(val message: String) : InstallResult
}

/** Installiert eine geprüfte APK über eine PackageInstaller-Sitzung (docs/architecture.md, „Auto-Update“). */
object ApkInstaller {
    internal const val ACTION_RESULT = "de.axelcypher.atrium.update.INSTALL_RESULT"

    /** Ob Atrium Updates installieren darf (Freigabe „Unbekannte Apps installieren“ je App). */
    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Einstellung, in der man Atrium das Installieren erlaubt. */
    fun permissionSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", context.packageName, null))

    /**
     * Startet die Installation von [apk]; blockiert beim Kopieren, also nicht im Main-Thread aufrufen. Das Ergebnis kommt
     * über den [InstallResultReceiver]. Atrium bittet um eine Installation ohne Bestätigung; Android gewährt sie bei einem
     * Update, das der Installer selbst ist oder dessen Installer of Record er ist, mit der Freigabe „Unbekannte Apps
     * installieren“. Verlangt das System trotzdem eine Bestätigung, meldet es `STATUS_PENDING_USER_ACTION`.
     */
    fun install(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        // Eigene Sitzungen von früher (auf Bestätigung wartend, auch aus einem früheren Prozess) verwerfen: Jede hält eine
        // Kopie der APK, bis das System sie aufräumt.
        installer.mySessions.forEach { runCatching { installer.abandonSession(it.sessionId) } }
        var sessionId = -1
        try {
            sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                apk.inputStream().use { input ->
                    session.openWrite("base.apk", 0, apk.length()).use { output ->
                        input.copyTo(output)
                        session.fsync(output)
                    }
                }
                val intent = Intent(context, InstallResultReceiver::class.java).setAction(ACTION_RESULT)
                // Mutable, weil das System Status-Extras einträgt; das Intent ist explizit an unseren Receiver gerichtet.
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                session.commit(PendingIntent.getBroadcast(context, sessionId, intent, flags).intentSender)
            }
        } catch (e: Exception) {
            // Halb geschriebene Sitzung verwerfen, sonst belegt sie Speicher bis zum nächsten Neustart.
            if (sessionId >= 0) runCatching { installer.abandonSession(sessionId) }
            throw if (e is SecurityException) {
                UpdateException("Installieren ist für Atrium nicht erlaubt", e)
            } else {
                UpdateException("Installation konnte nicht starten", e)
            }
        }
    }
}

/** Empfängt das Ergebnis der PackageInstaller-Sitzung (nicht exportiert) und reicht es an [AtriumUpdates] weiter. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ApkInstaller.ACTION_RESULT) return
        val result = when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            // IntentCompat: Das typisierte getParcelableExtra ist unter Android 13 fehlerhaft.
            PackageInstaller.STATUS_PENDING_USER_ACTION -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                ?.let { InstallResult.NeedsConfirmation(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                ?: InstallResult.Failed("Bestätigung der Installation fehlt")
            PackageInstaller.STATUS_SUCCESS -> InstallResult.Installed
            PackageInstaller.STATUS_FAILURE_ABORTED -> InstallResult.Aborted
            else -> InstallResult.Failed(intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "Installation fehlgeschlagen ($status)")
        }
        AtriumUpdates.onInstallResult(context, result)
    }
}
