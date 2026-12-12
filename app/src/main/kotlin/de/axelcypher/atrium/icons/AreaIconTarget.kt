package de.axelcypher.atrium.icons

import androidx.compose.runtime.Immutable
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AppKey
import de.axelcypher.atrium.core.AreaIcon
import de.axelcypher.atrium.core.Areas

/**
 * Wohin das Symbol eines Bereichs (Schritt 14) oder das eigene Symbol einer App (Schritt 20) zeigt, aufgelöst gegen die
 * App-Liste (docs/architecture.md, „Symbole“). Gezeichnet wird über [IconSource] wie jedes andere Symbol; was sich nicht
 * zeichnen lässt, zeigt beim Bereich das Kürzel, bei der App ihr normales Symbol.
 */
@Immutable
sealed interface AreaIconTarget {
    /** Der Verweis, aus dem das Ziel aufgelöst ist (Teil des Schlüssels im Zwischenspeicher). */
    val reference: AreaIcon

    /** Zeichnung aus dem Icon-Pack; fehlt das Pack oder die Zeichnung, lädt sie als `null`. */
    data class Drawable(val icon: AreaIcon.Pack) : AreaIconTarget {
        override val reference: AreaIcon get() = icon
    }

    /** Lucide-Symbol (Schritt 22); kennt diese Fassung von Lucide den Namen nicht, lädt es als `null`. */
    data class Lucide(val icon: AreaIcon.Lucide) : AreaIconTarget {
        override val reference: AreaIcon get() = icon
    }

    /**
     * Symbol einer installierten App mit ihrem normalen Symbol (Whicons, sonst weiß), ohne ein eigenes Symbol dieser App:
     * So gibt es keine Ketten und keine Kreise.
     */
    data class App(val app: InstalledApp) : AreaIconTarget {
        override val reference: AreaIcon get() = AreaIcon.App(app.entry.key)
    }

    companion object {
        /**
         * Ziel des Verweises [icon]; `null`, wenn er auf eine App zeigt, die es in [apps] (nach Schlüssel) gerade nicht gibt.
         * Kommt die App zurück, ist das Ziel wieder da.
         */
        fun of(icon: AreaIcon, apps: Map<AppKey, InstalledApp>): AreaIconTarget? = when (icon) {
            is AreaIcon.Pack -> Drawable(icon)
            is AreaIcon.App -> apps[icon.app]?.let { App(it.withOwnIcon()) }
            is AreaIcon.Lucide -> Lucide(icon)
        }

        /**
         * Ziele aller Bereiche von [areas] mit Symbol, nach Kennung. Ein App-Symbol, dessen App es in [apps] gerade nicht
         * gibt, fehlt (der Bereich zeigt sein Kürzel); kommt die App zurück, ist es wieder da.
         */
        fun resolve(areas: Areas, apps: List<InstalledApp>): Map<String, AreaIconTarget> {
            if (areas.list.none { it.icon != null }) return emptyMap()
            val byKey = apps.associateBy { it.entry.key }
            return areas.list.mapNotNull { area -> area.icon?.let { of(it, byKey) }?.let { area.id to it } }.toMap()
        }
    }
}
