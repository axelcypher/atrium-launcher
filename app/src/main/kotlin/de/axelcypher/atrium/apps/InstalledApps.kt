package de.axelcypher.atrium.apps

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.core.content.ContextCompat
import de.axelcypher.atrium.core.AppEntry
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.AppOverrides
import de.axelcypher.atrium.core.AppRemoval
import de.axelcypher.atrium.core.AppSearch
import de.axelcypher.atrium.core.ProfileKind
import de.axelcypher.atrium.core.ProfileTypes
import de.axelcypher.atrium.icons.AreaIconTarget

/**
 * Eine startbare Activity mit allem, was zum Starten nötig ist.
 *
 * @property paused das Profil der App ist pausiert (Arbeitsprofil ausgeschaltet); die App wird gedämpft gezeigt
 * @property removable die App lässt sich deinstallieren ([AppRemoval]: keine System-App ohne Update); bestimmt bei jedem
 *   Laden
 * @property customIcon eigenes Symbol (Schritt 20), aufgelöst gegen die App-Liste; `null`: das normale Symbol. Der eigene
 *   Name steht in [entry] ([AppEntry.label]).
 */
data class InstalledApp(
    val entry: AppEntry,
    val component: ComponentName,
    val user: UserHandle,
    val paused: Boolean = false,
    val removable: Boolean = false,
    val customIcon: AreaIconTarget? = null,
) {
    /** Dieselbe App mit ihrem normalen Symbol statt eines eigenen (Ziel eines App-Symbols, „Originalsymbol“). */
    fun withOwnIcon(): InstalledApp = if (customIcon == null) this else copy(customIcon = null)
}

/**
 * Die gezeigte App-Liste (Schritt 20, [AppOverrides.applyTo]): [apps] (alphabetisch nach dem Namen aus dem System) mit
 * eigenen Namen und Symbolen aus [overrides], danach alphabetisch nach dem angezeigten Namen. Ein App-Symbol zeigt auf die
 * andere App mit ihrem normalen Symbol ([AreaIconTarget.of]); fehlt sie, gilt das normale Symbol der App. Ohne Einträge
 * [apps] selbst.
 */
fun applyOverrides(apps: List<InstalledApp>, overrides: AppOverrides, search: AppSearch): List<InstalledApp> {
    val byKey by lazy(LazyThreadSafetyMode.NONE) { apps.associateBy { it.entry.key } }
    return overrides.applyTo(apps, search, InstalledApp::entry) { app, entry, icon ->
        app.copy(entry = entry, customIcon = icon?.let { AreaIconTarget.of(it, byKey) })
    }
}

/**
 * Zugriff auf die startbaren Apps aller Profile über [LauncherApps] (docs/architecture.md, „Apps“).
 *
 * Liefert Hauptprofil, Arbeitsprofil und Klon-Profil, ohne Atrium selbst und ohne privates Profil. Alle Aufrufe
 * außer [watch] dürfen auf einem Hintergrund-Thread laufen; Namen zu laden dauert bei vielen Apps spürbar.
 */
class InstalledApps(context: Context) {
    private val context: Context = context.applicationContext
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    /**
     * Alle startbaren Apps, unsortiert. Ein Profil, das beim Lesen verschwindet oder gesperrt ist
     * (Arbeitsprofil wird gerade entfernt), fehlt in der Liste, statt den Ladevorgang abzubrechen.
     * Ob ein Profil pausiert ist, wird bei jedem Laden neu bestimmt.
     */
    fun load(): List<InstalledApp> {
        val own = Process.myUserHandle()
        return launcherApps.profiles.flatMap { user ->
            runCatching {
                val kind = profileKind(user, own) ?: return@runCatching emptyList()
                loadProfile(user, kind, paused = user != own && userManager.isQuietModeEnabled(user))
            }.getOrElse { emptyList() }
        }
    }

    /**
     * Art des Profils [user]; `null`, wenn es fehlen soll. Ab Android 15 nach `LauncherUserInfo.userType`
     * ([ProfileTypes.kindOf]); ohne Auskunft (Profil schon weg) fehlt das Profil. Vor Android 15 ist jedes weitere
     * Profil Arbeit.
     */
    private fun profileKind(user: UserHandle, own: UserHandle): ProfileKind? {
        if (user == own) return ProfileKind.MAIN
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return ProfileKind.WORK
        return ProfileTypes.kindOf(launcherApps.getLauncherUserInfo(user)?.userType ?: return null)
    }

    private fun loadProfile(user: UserHandle, kind: ProfileKind, paused: Boolean): List<InstalledApp> {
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
                        profile = kind,
                    ),
                    component = component,
                    user = user,
                    paused = paused,
                    removable = AppRemoval.canUninstall(info.applicationInfo.flags),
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
