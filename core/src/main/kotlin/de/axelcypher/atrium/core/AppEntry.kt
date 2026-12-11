package de.axelcypher.atrium.core

/**
 * Eindeutiger, dauerhaft speicherbarer Schlüssel einer startbaren App-Activity.
 *
 * [userSerial] ist die Seriennummer des Android-Profils (UserManager.getSerialNumberForUser); sie bleibt
 * über Neustarts gleich, anders als UserHandle. Hauptprofil und Arbeitsprofil haben verschiedene Nummern,
 * dieselbe App kann also zweimal vorkommen.
 */
public data class AppKey(
    val packageName: String,
    val className: String,
    val userSerial: Long,
) {
    init {
        require(packageName.isNotBlank() && SEPARATORS.none { it in packageName }) { "Ungültiger Paketname: '$packageName'" }
        require(className.isNotBlank() && SEPARATORS.none { it in className }) { "Ungültiger Klassenname: '$className'" }
        require(userSerial >= 0) { "Ungültige Profilnummer: $userSerial" }
    }

    /** Textform `paket/klasse#profil`, z. B. für Einstellungen; Gegenstück zu [parse]. */
    override fun toString(): String = "$packageName/$className#$userSerial"

    public companion object {
        private val SEPARATORS = charArrayOf('/', '#')

        /** Liest die Textform aus [toString]; `null`, wenn [text] nicht passt. */
        public fun parse(text: String): AppKey? {
            val slash = text.indexOf('/')
            val hash = text.lastIndexOf('#')
            if (slash <= 0 || hash <= slash + 1 || hash == text.length - 1) return null
            val serial = text.substring(hash + 1).toLongOrNull() ?: return null
            return runCatching { AppKey(text.substring(0, slash), text.substring(slash + 1, hash), serial) }.getOrNull()
        }
    }
}

/**
 * Eine App, wie Launcher-Menü und Suche sie sehen.
 *
 * @property label angezeigter Name (aus dem System, in der Sprache des Geräts)
 * @property isWork `true`, wenn die App im Arbeitsprofil liegt
 */
public data class AppEntry(
    val key: AppKey,
    val label: String,
    val isWork: Boolean,
)
