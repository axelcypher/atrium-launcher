package de.axelcypher.atrium.apps

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import androidx.compose.ui.geometry.Rect
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.HomeItem
import de.axelcypher.atrium.core.ShortcutOrder
import de.axelcypher.atrium.core.ShortcutPins

/**
 * Popup einer App im App-Menü (Schritt 16): welche App und wo sie liegt ([anchor], Pixel in der Wurzel der Oberfläche).
 * Das Popup eines Platzes der Startseite kommt über `LauncherViewModel.slotMenu`, seine Lage über die Plätze.
 */
data class AppPopup(val app: InstalledApp, val anchor: Rect)

/**
 * Eine Verknüpfung einer App, im Popup oder auf einem Platz der Startseite (Schritt 17): [info] zum Starten, [item] als
 * Verweis für den Platz, [label] (kurzer Name, sonst der lange) und das weiße [icon] in [BITMAP_SIZE_DP] (`null`: im
 * Popup eine leere Fläche, auf der Startseite das Kürzel). Liegt nur im Speicher: Namen und Symbole sind oft persönlich
 * (Kontakte, Chats) und werden nie gespeichert oder geloggt.
 */
class AppShortcut(val info: ShortcutInfo, val item: HomeItem.Shortcut, val label: String, val icon: Bitmap?) {
    companion object {
        /** Kantenlänge des Symbols einer Verknüpfung im Popup (docs/design.md, „Popup einer App“). */
        const val ICON_SIZE_DP = 24

        /**
         * Geladen wird in 48 dp wie die App-Symbole (`ICON_BITMAP_SIZE`): Dasselbe Bild zeigt das Popup verkleinert, der
         * Platz der Startseite (bis 44 dp) und das gezogene Symbol.
         */
        const val BITMAP_SIZE_DP = 48
    }
}

/**
 * Verknüpfungen der App [app] (`null`: kein Popup offen), wie sie das Popup zeigt. Die Oberfläche zeigt sie nur, wenn
 * [app] die App des offenen Popups ist, sonst die eines vorigen Popups nie.
 */
data class PopupShortcuts(val app: AppKey?, val shortcuts: List<AppShortcut>) {
    companion object {
        val NONE = PopupShortcuts(null, emptyList())
    }
}

/**
 * Verknüpfungen von Apps über [LauncherApps] (docs/architecture.md, „App-Menü“). Lesen und Starten geht nur, solange
 * Atrium Standard-Startbildschirm ist (`hasShortcutHostPermission`); sonst gibt es keine. Alle Aufrufe außer [start]
 * dürfen im Hintergrund laufen, [load] und [icon] sollen es (Aufrufe beim System).
 */
class AppShortcuts(context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    /**
     * Verknüpfungen aus Manifest und dynamische der Activity von [app] in ihrem Profil, nur aktive, in der Reihenfolge von
     * Launcher3 und höchstens vier ([ShortcutOrder]). Leer, wenn Atrium nicht Standard-Startbildschirm ist, das Profil
     * pausiert oder gesperrt ist und bei jedem anderen Fehler (geloggt wird nur die Art des Fehlers, nie ein Name).
     */
    fun load(app: InstalledApp): List<ShortcutInfo> = try {
        if (!launcherApps.hasShortcutHostPermission()) {
            emptyList()
        } else {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(app.component.packageName)
                .setActivity(app.component)
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC)
            val all = launcherApps.getShortcuts(query, app.user).orEmpty().filter { it.isEnabled && labelOf(it) != null }
            ShortcutOrder.pick(all, { it.isDeclaredInManifest }, { it.rank })
        }
    } catch (e: RuntimeException) {
        // IllegalStateException: Profil gesperrt oder pausiert; SecurityException: nicht mehr Standard-Startbildschirm.
        Log.w(TAG, "Verknüpfungen nicht lesbar: ${e.javaClass.name}")
        emptyList()
    }

    /** Name einer Verknüpfung: der kurze, ohne ihn der lange; `null`, wenn beide fehlen (dann fehlt sie im Popup). */
    fun labelOf(shortcut: ShortcutInfo): String? =
        shortcut.shortLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            ?: shortcut.longLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }

    /** Symbol einer Verknüpfung in der Dichte [density]; `null`, wenn sie keins hat oder es sich nicht lesen lässt. */
    fun icon(shortcut: ShortcutInfo, density: Int): Drawable? = try {
        launcherApps.getShortcutIconDrawable(shortcut, density)
    } catch (e: RuntimeException) {
        Log.w(TAG, "Symbol einer Verknüpfung nicht lesbar: ${e.javaClass.name}")
        null
    }

    /**
     * Startet [shortcut]; [bounds] ist die Fläche der angetippten Zeile für die Startanimation. `false`, wenn das System
     * ablehnt: Verknüpfung inzwischen weg oder deaktiviert (`ActivityNotFoundException`), Profil pausiert oder gesperrt
     * (`IllegalStateException`), Atrium nicht mehr Standard-Startbildschirm (`SecurityException`).
     */
    fun start(shortcut: ShortcutInfo, bounds: android.graphics.Rect?): Boolean = try {
        launcherApps.startShortcut(shortcut, bounds, null)
        true
    } catch (e: RuntimeException) {
        Log.w(TAG, "Verknüpfung nicht startbar: ${e.javaClass.name}")
        false
    }

    /** Verweis auf [shortcut] für einen Platz der Startseite; `null`, wenn das Profil weg ist oder etwas nicht passt. */
    fun itemOf(shortcut: ShortcutInfo): HomeItem.Shortcut? = try {
        val serial = userManager.getSerialNumberForUser(shortcut.userHandle)
        if (serial < 0) null else HomeItem.Shortcut(shortcut.`package`, shortcut.id, serial)
    } catch (_: IllegalArgumentException) {
        null
    }

    /** Profil mit der Seriennummer [serial]; `null`, wenn es das Profil nicht (mehr) gibt. */
    fun userOf(serial: Long): UserHandle? = userManager.getUserForSerialNumber(serial)

    /**
     * Von Atrium angeheftete Verknüpfungen der App [packageName] im Profil [user] mit den Kennungen [ids]
     * (`FLAG_MATCH_PINNED`), auch deaktivierte. `null`, wenn sie sich gerade nicht lesen lassen: Atrium nicht
     * Standard-Startbildschirm, Profil pausiert oder gesperrt, jeder andere Fehler (geloggt nur die Art).
     */
    fun pinned(packageName: String, ids: List<String>, user: UserHandle): List<ShortcutInfo>? = try {
        if (!launcherApps.hasShortcutHostPermission()) {
            null
        } else {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(packageName)
                .setShortcutIds(ids)
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            launcherApps.getShortcuts(query, user).orEmpty()
        }
    } catch (e: RuntimeException) {
        Log.w(TAG, "Angeheftete Verknüpfungen nicht lesbar: ${e.javaClass.name}")
        null
    }

    /**
     * Heftet [item] an (Schritt 17, aus dem Popup auf einen Platz gelegt): `LauncherApps.pinShortcuts` ersetzt alle
     * angehefteten Kennungen des Pakets, deshalb gehen die schon angehefteten mit ([ShortcutPins.pin]). `false`, wenn das
     * System ablehnt (nicht Standard-Startbildschirm, Profil pausiert oder gesperrt).
     */
    fun pin(item: HomeItem.Shortcut): Boolean = changePins(item) { ShortcutPins.pin(it, item.id) }

    /**
     * Heftet [item] ab (liegt auf keinem Platz mehr); die übrigen angehefteten Kennungen des Pakets bleiben
     * ([ShortcutPins.unpin]). `false`, wenn das System ablehnt; dann bleibt sie angeheftet, sichtbar ist das nirgends.
     */
    fun unpin(item: HomeItem.Shortcut): Boolean = changePins(item) { ShortcutPins.unpin(it, item.id) }

    private fun changePins(item: HomeItem.Shortcut, change: (List<String>) -> List<String>?): Boolean = try {
        val user = userOf(item.userSerial) ?: return false
        val query = LauncherApps.ShortcutQuery()
            .setPackage(item.packageName)
            .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        val pinned = launcherApps.getShortcuts(query, user).orEmpty().map { it.id }
        change(pinned)?.let { launcherApps.pinShortcuts(item.packageName, it, user) }
        true
    } catch (e: RuntimeException) {
        // IllegalStateException: Profil gesperrt oder pausiert; SecurityException: nicht Standard-Startbildschirm.
        Log.w(TAG, "Verknüpfung nicht an- oder abheftbar: ${e.javaClass.name}")
        false
    }

    /**
     * Anfrage einer anderen App, eine Verknüpfung anzuheften (`ACTION_CONFIRM_PIN_SHORTCUT`, Schritt 17): nur Verknüpfungen
     * (`REQUEST_TYPE_SHORTCUT`, keine Widgets), nur gültige und nur, solange Atrium Standard-Startbildschirm ist (sonst
     * schickt Android sie gar nicht). `null` sonst.
     */
    fun pinRequest(intent: Intent): LauncherApps.PinItemRequest? = try {
        launcherApps.getPinItemRequest(intent)?.takeIf {
            it.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT &&
                it.isValid &&
                it.shortcutInfo != null &&
                launcherApps.hasShortcutHostPermission()
        }
    } catch (e: RuntimeException) {
        Log.w(TAG, "Anfrage zum Anheften nicht lesbar: ${e.javaClass.name}")
        null
    }

    /**
     * Nimmt [request] an: Android heftet die Verknüpfung für Atrium an. `false`, wenn sie nicht mehr gilt (schon
     * beantwortet, App weg) oder das System ablehnt.
     */
    fun accept(request: LauncherApps.PinItemRequest): Boolean = try {
        request.isValid && request.accept()
    } catch (e: RuntimeException) {
        Log.w(TAG, "Anfrage zum Anheften nicht annehmbar: ${e.javaClass.name}")
        false
    }

    /**
     * Ruft [onChange] auf dem Hauptthread, sobald sich Verknüpfungen einer App ändern (`onShortcutsChanged`: neu,
     * geändert, entfernt, deaktiviert). Rückgabe: Abmelden. Apps und Profile meldet [InstalledApps.watch].
     */
    fun watch(onChange: () -> Unit): () -> Unit {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String, user: UserHandle) = Unit
            override fun onPackageRemoved(packageName: String, user: UserHandle) = Unit
            override fun onPackageChanged(packageName: String, user: UserHandle) = Unit
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = Unit
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = Unit
            override fun onShortcutsChanged(packageName: String, shortcuts: MutableList<ShortcutInfo>, user: UserHandle) =
                onChange()
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        return { launcherApps.unregisterCallback(callback) }
    }

    private companion object {
        const val TAG = "Atrium"
    }
}
