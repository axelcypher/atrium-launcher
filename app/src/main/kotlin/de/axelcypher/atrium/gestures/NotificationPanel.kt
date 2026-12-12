package de.axelcypher.atrium.gestures

import android.app.StatusBarManager
import android.content.Context
import android.util.Log

/**
 * Öffnet das Benachrichtigungsfeld ohne Bedienungshilfe (Schritt 19, Weg `STATUS_BAR` in `core.GestureRoute`): über
 * `StatusBarManager.expandNotificationsPanel()` per Reflection, wie es andere Launcher tun. Die Methode ist nicht
 * öffentlich, steht aber in der Liste der Hidden APIs als `unsupported` (nicht `max-target`, also auch mit targetSdk 37
 * erlaubt) und braucht die normale Berechtigung `EXPAND_STATUS_BAR` (Manifest). Begründung und Stand: docs/plan.md,
 * „Annahmen“.
 */
object NotificationPanel {
    private const val TAG = "AtriumGestures"

    /**
     * Öffnet das Benachrichtigungsfeld; `false`, wenn es das System nicht zulässt (Methode fehlt oder ist gesperrt,
     * Berechtigung fehlt). Ob ein Gerät den Aufruf still ignoriert, lässt sich nicht erkennen.
     */
    fun expand(context: Context): Boolean {
        val manager = context.getSystemService(StatusBarManager::class.java) ?: return false
        // Keine Lint-Unterdrückung nötig: Lint meldet den Aufruf über getMethod nicht (geprüft mit Lint 32.4.1, dessen
        // Liste der Hidden APIs die Methode als „unsupported“ führt).
        return try {
            StatusBarManager::class.java.getMethod("expandNotificationsPanel").invoke(manager)
            true
        } catch (e: ReflectiveOperationException) {
            // Nur die Klasse: Mehr braucht die Fehlersuche nicht.
            Log.w(TAG, "Benachrichtigungsfeld per StatusBarManager nicht erreichbar: ${e.javaClass.name}")
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "Benachrichtigungsfeld per StatusBarManager nicht erlaubt: ${e.javaClass.name}")
            false
        }
    }
}
