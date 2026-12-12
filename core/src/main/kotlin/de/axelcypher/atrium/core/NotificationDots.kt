package de.axelcypher.atrium.core

/**
 * Eine Benachrichtigung, wie die Punkte sie sehen (docs/architecture.md, „Benachrichtigungen und Musik“): ohne
 * Android-Typen und ohne Inhalt. Titel und Text gehen nur als [hasContent] ein.
 *
 * @property packageName Paket der App, die sie gepostet hat
 * @property userSerial Seriennummer des Profils (wie [AppKey.userSerial])
 * @property canShowBadge das System erlaubt einen Punkt (`Ranking.canShowBadge`, Einstellung des Kanals oder der App)
 * @property groupSummary Zusammenfassung einer Gruppe (`FLAG_GROUP_SUMMARY`), die Einzelnen zählen selbst
 * @property ongoing dauerhaft (`FLAG_ONGOING_EVENT`)
 * @property defaultChannel steht im Standard-Kanal („Sonstiges“) alter Apps ohne eigene Kanäle
 * @property hasContent hat einen Titel oder einen Text
 */
public data class NotificationInfo(
    val packageName: String,
    val userSerial: Long,
    val canShowBadge: Boolean,
    val groupSummary: Boolean,
    val ongoing: Boolean,
    val defaultChannel: Boolean,
    val hasContent: Boolean,
)

/** Paket und Profil: Ein Punkt gilt für alle Einträge desselben Pakets im selben Profil. */
public data class DotKey(val packageName: String, val userSerial: Long)

/**
 * Anzahl der zählenden Benachrichtigungen je Paket und Profil (docs/architecture.md, „Benachrichtigungen und Musik“).
 * Enthält nur Pakete mit mindestens einer; mehr als Paket, Profil und Anzahl hält es nicht.
 */
public data class NotificationDots(val counts: Map<DotKey, Int>) {
    /** Anzahl für das Paket und Profil von [app]; 0 ohne Benachrichtigung. */
    public fun count(app: AppKey): Int = counts[DotKey(app.packageName, app.userSerial)] ?: 0

    /** [app] bekommt einen Punkt: Sein Paket hat im selben Profil mindestens eine zählende Benachrichtigung. */
    public fun hasDot(app: AppKey): Boolean = count(app) > 0

    public companion object {
        /** Keine Punkte (ohne Zugriff, vor dem ersten Lesen, nach dem Trennen). */
        public val EMPTY: NotificationDots = NotificationDots(emptyMap())

        /**
         * Ob [info] einen Punkt bringt, gefiltert wie im Launcher von AOSP: Das System erlaubt den Punkt, sie ist keine
         * Gruppen-Zusammenfassung, hat Titel oder Text und ist nicht dauerhaft im Standard-Kanal (dort landen bei alten
         * Apps auch laufende Dienste, die nie einen Punkt bekommen sollen).
         */
        public fun isCounted(info: NotificationInfo): Boolean =
            info.canShowBadge && !info.groupSummary && info.hasContent && !(info.ongoing && info.defaultChannel)

        /** Zählt [notifications] je Paket und Profil; was nicht zählt ([isCounted]), fehlt. */
        public fun of(notifications: Iterable<NotificationInfo>): NotificationDots {
            val counts = HashMap<DotKey, Int>()
            for (info in notifications) {
                if (!isCounted(info)) continue
                val key = DotKey(info.packageName, info.userSerial)
                counts[key] = (counts[key] ?: 0) + 1
            }
            return if (counts.isEmpty()) EMPTY else NotificationDots(counts)
        }
    }
}
