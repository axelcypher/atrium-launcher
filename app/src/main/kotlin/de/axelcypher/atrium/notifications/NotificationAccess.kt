package de.axelcypher.atrium.notifications

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Benachrichtigungs-Zugriff von Atrium (docs/architecture.md, „Benachrichtigungen und Musik“): ob ihn der Nutzer
 * freigeschaltet hat und wo er das tut. Atrium fragt nie von selbst; der Weg dorthin ist der Eintrag
 * „Benachrichtigungen freigeben“ im Startmenü.
 */
object NotificationAccess {
    /** Komponente des [NotificationService]; auch der Schlüssel für die Mediensitzungen. */
    fun component(context: Context): ComponentName = ComponentName(context, NotificationService::class.java)

    /** Der Nutzer hat den Zugriff freigeschaltet (in jedem `onStart` neu bestimmt). */
    fun granted(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(component(context))

    /** Einstellung des Zugriffs für genau diesen Dienst. */
    fun detailSettings(context: Context): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component(context).flattenToString())

    /** Liste aller Dienste mit Benachrichtigungs-Zugriff; Rückfall, wenn es [detailSettings] auf dem Gerät nicht gibt. */
    fun listSettings(): Intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
}
