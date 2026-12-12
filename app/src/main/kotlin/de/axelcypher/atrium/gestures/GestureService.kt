package de.axelcypher.atrium.gestures

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import de.axelcypher.atrium.core.HomeGesture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * Bedienungshilfe „Atrium-Gesten“ (Schritt 19, docs/architecture.md, „Gesten“): führt nur zwei globale Aktionen aus,
 * wenn der Startbildschirm sie anfordert ([GestureBridge.perform]): Benachrichtigungsfeld öffnen und Bildschirm sperren.
 * Sie liest nichts: keine Fensterinhalte (`canRetrieveWindowContent="false"`), keine Ereignistypen, keine Tasten oder
 * Gesten (`res/xml/gesture_service.xml`). Binden darf sie nur das System (`BIND_ACCESSIBILITY_SERVICE`, nicht
 * exportiert); einschalten nur der Nutzer in den Bedienungshilfen. Läuft im Prozess von Atrium und spricht nur über
 * [GestureBridge] mit dem Startbildschirm, ohne Broadcasts oder Schnittstellen für andere Apps.
 */
class GestureService : AccessibilityService(), GlobalActions {
    override fun onServiceConnected() {
        super.onServiceConnected()
        GestureBridge.attach(this)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        GestureBridge.detach(this)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        GestureBridge.detach(this)
        super.onDestroy()
    }

    // Ohne Ereignistypen kommt hier nichts an; der Dienst wertet ohnehin nichts aus.
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit
}

/**
 * Was [GestureBridge] vom verbundenen Dienst braucht: eine globale Aktion ausführen. [GestureService] erfüllt es mit
 * `AccessibilityService.performGlobalAction`; die Tests (`app/src/test`, `GestureBridgeTest`) mit einem Ersatz ohne
 * Android.
 */
fun interface GlobalActions {
    /** Führt die globale Aktion [action] aus (`AccessibilityService.GLOBAL_ACTION_*`); `false`, wenn das System ablehnt. */
    fun performGlobalAction(action: Int): Boolean
}

/**
 * Verbindung zwischen Startbildschirm und [GestureService] im Prozess von Atrium. Alles auf dem Main-Thread: Das System
 * ruft die Methoden des Dienstes dort auf, die Oberfläche ihre Aktionen ebenso. Der Dienst wird nur schwach gehalten
 * (solange er verbunden ist, hält ihn das System) und beim Trennen vergessen.
 */
object GestureBridge {
    private val _connected = MutableStateFlow(false)

    /** Der Dienst ist verbunden, also in den Bedienungshilfen eingeschaltet (Zustand „an“ in den Einstellungen). */
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private var service: WeakReference<GlobalActions>? = null

    /** Der Dienst [service] ist verbunden. */
    internal fun attach(service: GlobalActions) {
        this.service = WeakReference(service)
        _connected.value = true
    }

    /** Der Dienst [service] ist getrennt oder beendet; ein neuerer, schon verbundener bleibt. */
    internal fun detach(service: GlobalActions) {
        if (this.service?.get() !== service) return
        this.service = null
        _connected.value = false
    }

    /**
     * Führt [gesture] über den Dienst aus: Benachrichtigungsfeld (`GLOBAL_ACTION_NOTIFICATIONS`) bzw. Bildschirm sperren
     * (`GLOBAL_ACTION_LOCK_SCREEN`). `false`, wenn der Dienst nicht verbunden ist oder das System die Aktion ablehnt.
     */
    fun perform(gesture: HomeGesture): Boolean {
        val global = when (gesture) {
            HomeGesture.SWIPE_DOWN -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
            HomeGesture.DOUBLE_TAP -> AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
        }
        return service?.get()?.performGlobalAction(global) == true
    }

    /**
     * Die Bedienungshilfen des Systems, wo der Nutzer „Atrium-Gesten“ einschaltet. Eine Seite nur für diesen Dienst gibt
     * es öffentlich nicht (`ACTION_ACCESSIBILITY_DETAILS_SETTINGS` ist eine System-API).
     */
    fun settingsIntent(): Intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
}
