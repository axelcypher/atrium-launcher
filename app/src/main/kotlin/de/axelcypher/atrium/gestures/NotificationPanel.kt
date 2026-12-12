package de.axelcypher.atrium.gestures

import android.app.StatusBarManager
import android.content.Context
import android.util.Log
import java.lang.reflect.InvocationTargetException

/**
 * Öffnet das Benachrichtigungsfeld ohne Bedienungshilfe (Schritt 19, Weg `STATUS_BAR` in `core.GestureRoute`): über
 * `StatusBarManager.expandNotificationsPanel()` per Reflection, wie es andere Launcher tun. Die Methode ist nicht
 * öffentlich, steht aber in der Liste der Hidden APIs als `unsupported` (nicht `max-target`, also auch mit targetSdk 37
 * erreichbar) und braucht die normale Berechtigung `EXPAND_STATUS_BAR` (Manifest). Begründung und Stand: docs/plan.md,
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
        // Lint meldet hier nichts, weil sein PrivateApiDetector (Lint 32.4.1) nur forName, loadClass, getDeclaredMethod
        // und getDeclaredField prüft, nicht getMethod; eine Unterdrückung gibt es deshalb nicht. Erlaubt ist der Aufruf,
        // weil die Liste der Hidden APIs die Methode als „unsupported“ führt (docs/plan.md, „Annahmen“).
        // Fehler kommen nur als ReflectiveOperationException: Methode fehlt oder ist gesperrt (NoSuchMethodException),
        // oder das System lehnt den Aufruf ab (InvocationTargetException, etwa mit einer SecurityException bei fehlender
        // Berechtigung als Ursache). Nur die Klassen loggen: Mehr braucht die Fehlersuche nicht.
        return try {
            StatusBarManager::class.java.getMethod("expandNotificationsPanel").invoke(manager)
            true
        } catch (e: InvocationTargetException) {
            Log.w(TAG, "Benachrichtigungsfeld per StatusBarManager abgelehnt: ${e.cause?.javaClass?.name}")
            false
        } catch (e: ReflectiveOperationException) {
            Log.w(TAG, "Benachrichtigungsfeld per StatusBarManager nicht erreichbar: ${e.javaClass.name}")
            false
        }
    }
}
