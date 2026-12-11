package de.axelcypher.atrium.apps

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.core.content.ContextCompat
import de.axelcypher.atrium.core.AppEntry
import de.axelcypher.atrium.core.AppKey

/** Eine startbare Activity mit allem, was zum Starten nötig ist. */
data class InstalledApp(
    val entry: AppEntry,
    val component: ComponentName,
    val user: UserHandle,
)

/**
 * Zugriff auf die startbaren Apps aller Profile über [LauncherApps] (docs/architecture.md, „Apps“).
 *
 * Liefert Hauptprofil und Arbeitsprofil, ohne Atrium selbst. Alle Aufrufe außer [watch] dürfen auf einem
 * Hintergrund-Thread laufen; Namen zu laden dauert bei vielen Apps spürbar.
 */
class InstalledApps(context: Context) {
    private val context: Context = context.applicationContext
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    /**
     * Alle startbaren Apps, unsortiert. Ein Profil, das beim Lesen verschwindet oder gesperrt ist
     * (Arbeitsprofil wird gerade entfernt), fehlt in der Liste, statt den Ladevorgang abzubrechen.
     */
    fun load(): List<InstalledApp> {
        val own = Process.myUserHandle()
        return launcherApps.profiles.flatMap { user ->
            runCatching { loadProfile(user, isWork = user != own) }.getOrElse { emptyList() }
        }
    }

    private fun loadProfile(user: UserHandle, isWork: Boolean): List<InstalledApp> {
        val serial = userManager.getSerialNumberForUser(user)
        if (serial < 0) return emptyList()
        return launcherApps.getActivityList(null, user)
            .filter { it.componentName.packageName != context.packageName }
            .mapNotNull { info ->
                val component = info.componentName
                // Ein Name, der sich nicht als Schlüssel schreiben lässt, kostet nur diese eine App, nicht das Profil.
                val key = try {
                    AppKey(component.packageName, component.className, serial)
                } catch (_: IllegalArgumentException) {
                    return@mapNotNull null
                }
                InstalledApp(
                    entry = AppEntry(
                        key = key,
                        label = info.label?.toString()?.trim().orEmpty().ifEmpty { component.packageName },
                        isWork = isWork,
                    ),
                    component = component,
                    user = user,
                )
            }
    }

    /**
     * Startet [app]; `false`, wenn das System ablehnt (App gerade deinstalliert, Arbeitsprofil pausiert …).
     * [bounds] ist die Fläche des angetippten Eintrags für die Startanimation.
     */
    fun launch(app: InstalledApp, bounds: Rect?): Boolean = runCatching {
        launcherApps.startMainActivity(app.component, app.user, bounds, null)
    }.isSuccess

    /** Öffnet die App-Info der Systemeinstellungen; `false`, wenn das System ablehnt. */
    fun showDetails(app: InstalledApp): Boolean = runCatching {
        launcherApps.startAppDetailsActivity(app.component, app.user, null, null)
    }.isSuccess

    /**
     * Ruft [onChange] auf dem Hauptthread, sobald Apps dazukommen, verschwinden oder sich ändern und
     * sobald ein Arbeitsprofil angelegt, entfernt, pausiert oder fortgesetzt wird. Rückgabe: Abmelden.
     */
    fun watch(onChange: () -> Unit): () -> Unit {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String, user: UserHandle) = onChange()
            override fun onPackageRemoved(packageName: String, user: UserHandle) = onChange()
            override fun onPackageChanged(packageName: String, user: UserHandle) = onChange()
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = onChange()
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = onChange()
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        // Profil-Ereignisse kommen nicht über LauncherApps.Callback, sondern als System-Broadcasts.
        val profiles = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = onChange()
        }
        val filter = IntentFilter().apply { PROFILE_ACTIONS.forEach(::addAction) }
        ContextCompat.registerReceiver(context, profiles, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        return {
            launcherApps.unregisterCallback(callback)
            context.unregisterReceiver(profiles)
        }
    }

    private companion object {
        val PROFILE_ACTIONS = listOf(
            Intent.ACTION_MANAGED_PROFILE_ADDED,
            Intent.ACTION_MANAGED_PROFILE_REMOVED,
            Intent.ACTION_MANAGED_PROFILE_AVAILABLE,
            Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE,
            Intent.ACTION_MANAGED_PROFILE_UNLOCKED,
        )
    }
}
