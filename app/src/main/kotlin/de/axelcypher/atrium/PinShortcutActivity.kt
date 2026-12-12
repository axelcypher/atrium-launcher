package de.axelcypher.atrium

import android.app.Activity
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Bundle
import de.axelcypher.atrium.apps.AppShortcuts

/**
 * Nimmt die Anfrage einer anderen App an, eine Verknüpfung auf die Startseite zu legen (Schritt 17,
 * `LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT`, docs/architecture.md, „Startseite“). Android schickt sie nur an den
 * Standard-Startbildschirm und startet diese Activity in einer neuen, geleerten Aufgabe (`FLAG_ACTIVITY_CLEAR_TASK`);
 * deshalb ist sie nicht [MainActivity] selbst, sondern ein unsichtbares Sprungbrett in eigener Aufgabe (`taskAffinity`
 * leer), das die Startseite nicht neu aufbaut.
 *
 * Nur gültige Anfragen für Verknüpfungen ([AppShortcuts.pinRequest]; Widgets nicht) reicht sie an [MainActivity] weiter
 * und schließt sofort. Dort lässt die Startseite einen Platz wählen: Tippen auf einen Platz nimmt an, Zurück lehnt ab.
 */
class PinShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = AppShortcuts(this).pinRequest(intent)
        if (request != null) {
            val forward = Intent(this, MainActivity::class.java)
                .setAction(ACTION_PLACE_SHORTCUT)
                .putExtra(LauncherApps.EXTRA_PIN_ITEM_REQUEST, request)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(forward)
        }
        finish()
    }

    companion object {
        /** Aktion, mit der die Anfrage bei [MainActivity] ankommt (Extra `LauncherApps.EXTRA_PIN_ITEM_REQUEST`). */
        const val ACTION_PLACE_SHORTCUT = "de.axelcypher.atrium.action.PLACE_SHORTCUT"
    }
}
