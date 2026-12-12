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
 * Art des Android-Profils, in dem eine App liegt (docs/architecture.md, „Apps“).
 *
 * Die Reihenfolge der Werte ist die Sortierung bei gleichem Namen: Haupt, Klon, Arbeit.
 */
public enum class ProfileKind {
    /** Das eigene Profil (und Profile unbekannter Art). */
    MAIN,

    /** Klon-Profil (ab Android 15 erkennbar): wie das Hauptprofil, mit dem Hinweis „Klon“. */
    CLONE,

    /** Arbeitsprofil: Bereich „Geschäftlich“, Hinweis „Arbeit“. */
    WORK,
}

/**
 * Profilarten nach `LauncherUserInfo.userType` (ab Android 15); die Werte sind die von `UserManager.USER_TYPE_PROFILE_*`.
 */
public object ProfileTypes {
    public const val MANAGED: String = "android.os.usertype.profile.MANAGED"
    public const val CLONE: String = "android.os.usertype.profile.CLONE"
    public const val PRIVATE: String = "android.os.usertype.profile.PRIVATE"

    /**
     * Art eines weiteren Profils (nicht des eigenen) mit [userType]; `null`, wenn es fehlen soll. Nur ein verwaltetes
     * Profil ist Arbeit, ein Klon-Profil gilt als Klon, ein privates wird übersprungen (Atrium hat dafür keine
     * Berechtigung), unbekannte Arten gelten wie das Hauptprofil.
     */
    public fun kindOf(userType: String): ProfileKind? = when (userType) {
        MANAGED -> ProfileKind.WORK
        CLONE -> ProfileKind.CLONE
        PRIVATE -> null
        else -> ProfileKind.MAIN
    }
}

/**
 * Eine App, wie Launcher-Menü und Suche sie sehen.
 *
 * @property label angezeigter Name: der eigene Name, wenn die App einen hat ([AppOverrides.apply], Schritt 20), sonst
 *   [systemLabel]
 * @property profile Art des Profils, in dem die App liegt
 * @property systemLabel Name aus dem System, in der Sprache des Geräts; die Suche findet auch ihn ([AppSearch])
 */
public data class AppEntry(
    val key: AppKey,
    val label: String,
    val profile: ProfileKind,
    val systemLabel: String = label,
)
