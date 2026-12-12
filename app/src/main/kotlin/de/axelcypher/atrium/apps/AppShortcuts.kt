package de.axelcypher.atrium.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.util.Log
import androidx.compose.ui.geometry.Rect
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.ShortcutOrder

/**
 * Popup einer App im App-Menü (Schritt 16): welche App und wo sie liegt ([anchor], Pixel in der Wurzel der Oberfläche).
 * Das Popup eines Platzes der Startseite kommt über `LauncherViewModel.slotMenu`, seine Lage über die Plätze.
 */
data class AppPopup(val app: InstalledApp, val anchor: Rect)

/**
 * Eine Verknüpfung einer App im Popup: [info] zum Starten, [label] (kurzer Name, sonst der lange) und das weiße [icon]
 * (`null`: leere Fläche). Liegt nur im Speicher, solange das Popup offen ist: Namen sind oft persönlich (Kontakte,
 * Chats) und werden nie gespeichert oder geloggt.
 */
class AppShortcut(val info: ShortcutInfo, val label: String, val icon: Bitmap?) {
    companion object {
        /** Kantenlänge des Symbols einer Verknüpfung im Popup (docs/design.md, „Popup einer App“). */
        const val ICON_SIZE_DP = 24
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

    private companion object {
        const val TAG = "Atrium"
    }
}
