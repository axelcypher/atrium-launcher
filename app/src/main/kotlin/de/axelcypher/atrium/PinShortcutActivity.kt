package de.axelcypher.atrium

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import de.axelcypher.atrium.apps.AppShortcuts
import de.axelcypher.atrium.apps.PinOffer
import de.axelcypher.atrium.core.Handoff

/**
 * Nimmt die Anfrage einer anderen App an, eine Verknüpfung auf die Startseite zu legen (Schritt 17,
 * `LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT`, docs/architecture.md, „Startseite“). Android schickt sie nur an den
 * Standard-Startbildschirm und startet diese Activity in einer neuen, geleerten Aufgabe (`FLAG_ACTIVITY_CLEAR_TASK`);
 * deshalb ist sie nicht [MainActivity] selbst, sondern ein unsichtbares Sprungbrett in eigener Aufgabe (`taskAffinity`
 * leer), das die Startseite nicht neu aufbaut.
 *
 * Nur gültige Anfragen für Verknüpfungen ([AppShortcuts.pinRequest]; Widgets nicht) legt sie im Prozess ab ([offers])
 * und reicht an [MainActivity] nur die Marke weiter; dann schließt sie sofort. [MainActivity] ist für HOME exportiert:
 * Ein Intent mit [ACTION_PLACE_SHORTCUT] ohne passende Marke bewirkt dort nichts ([take], Review 17 R1). Die Startseite
 * lässt dann einen Platz wählen: Tippen auf einen Platz nimmt an, Zurück lehnt ab.
 */
class PinShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val offer = AppShortcuts(this).pinRequest(intent)
        if (offer != null) {
            val forward = Intent(this, MainActivity::class.java)
                .setAction(ACTION_PLACE_SHORTCUT)
                .putExtra(EXTRA_TOKEN, offers.put(offer))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(forward)
        }
        finish()
    }

    companion object {
        /** Aktion, mit der die Marke einer Anfrage bei [MainActivity] ankommt (Extra [EXTRA_TOKEN]). */
        const val ACTION_PLACE_SHORTCUT = "de.axelcypher.atrium.action.PLACE_SHORTCUT"

        private const val EXTRA_TOKEN = "de.axelcypher.atrium.extra.PIN_TOKEN"
        private const val TAG = "Atrium"

        // Höchstens eine Anfrage liegt bereit; nur im Speicher dieses Prozesses (endet er, verfällt sie).
        private val offers = Handoff<PinOffer>()

        /**
         * Die Anfrage zu [intent] von [MainActivity] (Aktion [ACTION_PLACE_SHORTCUT]), genau einmal; `null` ohne passende
         * Marke (fremder oder wiederholter Intent) und bei jedem Fehler beim Lesen der Extras.
         */
        fun take(intent: Intent): PinOffer? {
            if (intent.action != ACTION_PLACE_SHORTCUT) return null
            val token = try {
                intent.getStringExtra(EXTRA_TOKEN)
            } catch (e: RuntimeException) {
                // Extras einer fremden App, die sich nicht lesen lassen (BadParcelableException).
                Log.w(TAG, "Weitergereichte Anfrage nicht lesbar: ${e.javaClass.name}")
                null
            }
            return offers.take(token)
        }
    }
}
