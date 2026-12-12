package de.axelcypher.atrium.icons

import androidx.compose.runtime.Immutable
import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AreaIcon
import de.axelcypher.atrium.core.Areas

/**
 * Wohin das Symbol eines Bereichs zeigt, aufgelöst gegen die App-Liste (Schritt 14, docs/architecture.md, „Symbole“).
 * Gezeichnet wird über [IconSource] wie jedes andere Symbol; was sich nicht zeichnen lässt, zeigt das Kürzel.
 */
@Immutable
sealed interface AreaIconTarget {
    /** Zeichnung aus dem Icon-Pack; fehlt das Pack oder die Zeichnung, lädt sie als `null`. */
    data class Drawable(val icon: AreaIcon.Pack) : AreaIconTarget

    /** Symbol einer installierten App, wie im App-Menü. */
    data class App(val app: InstalledApp) : AreaIconTarget

    companion object {
        /**
         * Ziele aller Bereiche von [areas] mit Symbol, nach Kennung. Ein App-Symbol, dessen App es in [apps] gerade nicht
         * gibt, fehlt (der Bereich zeigt sein Kürzel); kommt die App zurück, ist es wieder da.
         */
        fun resolve(areas: Areas, apps: List<InstalledApp>): Map<String, AreaIconTarget> {
            if (areas.list.none { it.icon != null }) return emptyMap()
            val byKey = apps.associateBy { it.entry.key }
            return areas.list.mapNotNull { area ->
                val target = when (val icon = area.icon) {
                    null -> null
                    is AreaIcon.Pack -> Drawable(icon)
                    is AreaIcon.App -> byKey[icon.app]?.let(::App)
                }
                target?.let { area.id to it }
            }.toMap()
        }
    }
}
