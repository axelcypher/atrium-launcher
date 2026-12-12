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
 * Das Popup eines Platzes der Startseite kommt über `LauncherViewModel.slotMenu`, seine Lage über die Plätze. Liegt die
 * App in einem offenen Ordner (Schritt 18, App-Menü oder Startseite), ist [folder] dessen Kennung.
 */
data class AppPopup(val app: InstalledApp, val anchor: Rect, val folder: String? = null)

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
 * Anfrage einer anderen App, eine Verknüpfung auf die Startseite zu legen (Schritt 17, [AppShortcuts.pinRequest]), mit
 * ihrer Verknüpfung [info], einmal gelesen. Die Anfrage kann gefälscht sein (`PinItemRequest` lässt sich von jeder App
 * bauen, ihre Antworten kommen dann von dieser App): [info] dient nur der Anzeige beim Platz-Wählen; was auf dem Platz
 * steht, liest [AppShortcuts.accept] danach beim System. Liegt nur im Speicher und nur innerhalb des Prozesses.
 */
class PinOffer(val request: LauncherApps.PinItemRequest, val info: ShortcutInfo)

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

    /**
     * Name einer Verknüpfung: der kurze, ohne ihn der lange; `null`, wenn beide fehlen (dann fehlt sie im Popup) oder sich
     * nicht lesen lassen (gefälschte Anfrage, Review 17 R1).
     */
    fun labelOf(shortcut: ShortcutInfo): String? = try {
        shortcut.shortLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            ?: shortcut.longLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    } catch (e: RuntimeException) {
        Log.w(TAG, "Name einer Verknüpfung nicht lesbar: ${e.javaClass.name}")
        null
    }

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

    /**
     * Verweis auf [shortcut] für einen Platz der Startseite; `null`, wenn das Profil weg ist oder etwas nicht passt. Wirft
     * nie: Eine gefälschte Anfrage kann eine Verknüpfung ohne Paket, Kennung oder Profil liefern (Review 17 R1).
     */
    fun itemOf(shortcut: ShortcutInfo): HomeItem.Shortcut? = try {
        val serial = userManager.getSerialNumberForUser(shortcut.userHandle)
        if (serial < 0) null else HomeItem.Shortcut(shortcut.`package`, shortcut.id, serial)
    } catch (e: RuntimeException) {
        Log.w(TAG, "Verweis auf eine Verknüpfung nicht lesbar: ${e.javaClass.name}")
        null
    }

    /** Profil mit der Seriennummer [serial]; `null`, wenn es das Profil nicht (mehr) gibt oder das System ablehnt. */
    fun userOf(serial: Long): UserHandle? = try {
        userManager.getUserForSerialNumber(serial)
    } catch (e: RuntimeException) {
        Log.w(TAG, "Profil nicht lesbar: ${e.javaClass.name}")
        null
    }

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
     * Heftet [item] an (Schritt 17, aus dem Popup auf einen Platz gelegt oder aus einer Sicherung eingespielt):
     * `LauncherApps.pinShortcuts` ersetzt alle angehefteten Kennungen des Pakets, deshalb gehen die schon angehefteten mit
     * ([ShortcutPins.pin]). Unbekannte Pakete und Kennungen übergeht das System ohne Fehler, deshalb liest `pin` danach
     * nach (Code-Review). `false`, wenn das System ablehnt (nicht Standard-Startbildschirm, Profil pausiert, gesperrt oder
     * weg) oder [item] danach nicht angeheftet und aktiv ist (App fehlt, Verknüpfung unbekannt oder deaktiviert).
     */
    fun pin(item: HomeItem.Shortcut): Boolean = changePins(item) { ShortcutPins.pin(it, item.id) } && isPinned(item)

    private fun isPinned(item: HomeItem.Shortcut): Boolean {
        val user = userOf(item.userSerial) ?: return false
        return pinned(item.packageName, listOf(item.id), user)?.any { it.id == item.id && it.isEnabled } == true
    }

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
     * schickt Android sie gar nicht). `null` sonst und bei jedem Fehler beim Lesen. Die Verknüpfung wird hier einmal
     * gelesen ([PinOffer.info]): Jede Frage an eine gefälschte Anfrage beantwortet die App, die sie gebaut hat.
     */
    fun pinRequest(intent: Intent): PinOffer? = try {
        val request = launcherApps.getPinItemRequest(intent)
        if (request == null ||
            request.requestType != LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT ||
            !launcherApps.hasShortcutHostPermission() ||
            !request.isValid
        ) {
            null
        } else {
            request.shortcutInfo?.let { PinOffer(request, it) }
        }
    } catch (e: RuntimeException) {
        Log.w(TAG, "Anfrage zum Anheften nicht lesbar: ${e.javaClass.name}")
        null
    }

    /**
     * Nimmt [request] an (Android heftet die Verknüpfung für Atrium an) und liest danach beim System nach, ob [item]
     * wirklich angeheftet und aktiv ist: Eine gefälschte Anfrage meldet `true`, ohne dass etwas angeheftet wurde (Review 17
     * R1). Rückgabe: die Verknüpfung, wie das System sie meldet; `null`, wenn die Anfrage nicht mehr gilt (schon
     * beantwortet, App weg), das System ablehnt oder die Verknüpfung danach nicht angeheftet ist. Im Hintergrund, nacheinander
     * mit [pin] und [unpin] (Review 17 R2).
     */
    fun accept(request: LauncherApps.PinItemRequest, item: HomeItem.Shortcut): ShortcutInfo? {
        val accepted = try {
            request.isValid && request.accept()
        } catch (e: RuntimeException) {
            Log.w(TAG, "Anfrage zum Anheften nicht annehmbar: ${e.javaClass.name}")
            false
        }
        if (!accepted) return null
        val user = userOf(item.userSerial) ?: return null
        return pinned(item.packageName, listOf(item.id), user)?.firstOrNull { it.isEnabled && itemOf(it) == item }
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
