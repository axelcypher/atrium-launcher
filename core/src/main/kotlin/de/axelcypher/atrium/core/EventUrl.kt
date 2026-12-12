package de.axelcypher.atrium.core

import java.net.URI
import java.net.URISyntaxException

/**
 * Prüfung der URL eines Termins (Schritt 23, docs/architecture.md, „Kalender“): Sync-Apps wie ICSx5 legen das Feld
 * `URL` eines Termins als Extended Property ab; Tippen auf den Termin öffnet sie, wenn sie hier als Adresse gilt. Ohne
 * Android-Typen, damit sie ohne Gerät testbar ist.
 */
public object EventUrl {
    /** Längster Wert in Zeichen (nach dem Entfernen von Leerraum am Rand), der noch als URL gilt. */
    public const val MAX_LENGTH: Int = 2048

    /**
     * [raw] als Adresse zum Öffnen oder `null`, wenn er keine ist. Es gelten nur absolute Adressen mit Schema `http`
     * oder `https` (ohne Unterschied von Groß- und Kleinschreibung) und einem Host, höchstens [MAX_LENGTH] Zeichen lang,
     * die `java.net.URI` ohne Fehler liest (also ohne Leerzeichen oder Steuerzeichen darin). Alles andere (fehlender
     * Wert, andere Schemata wie `mailto`, `file`, `intent` oder `javascript`, relative oder kaputte Werte) gilt als
     * „keine URL“. Ein Host mit Umlauten zählt nur in der ASCII-Form (Punycode), weil `java.net.URI` sonst keinen Host
     * erkennt.
     *
     * Leerraum am Rand fällt weg, und das Schema wird klein geschrieben: Android vergleicht es beim Öffnen genau, `HTTPS`
     * fände sonst keinen Browser. Der Rest bleibt, wie er ist.
     */
    public fun of(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty() || value.length > MAX_LENGTH) return null
        val uri = try {
            URI(value)
        } catch (_: URISyntaxException) {
            return null
        }
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrEmpty()) return null
        return scheme + value.substring(scheme.length)
    }
}
