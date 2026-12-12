package de.axelcypher.atrium.apps

import de.axelcypher.atrium.core.AppFolder
import de.axelcypher.atrium.core.HomeItem
import de.axelcypher.atrium.core.ProfileKind

/**
 * Was ein Platz der Startseite zeigt (Schritt 17): der aufgelöste [HomeItem] mit allem, was zum Zeichnen und Starten
 * nötig ist. Versiegelt wie [HomeItem], seit Schritt 18 mit Ordnern. Auch was gerade gezogen oder
 * abgelegt wird (aus dem App-Menü, aus dem Popup einer App oder aus einer Anfrage einer anderen App).
 */
sealed interface HomeTile {
    /** Verweis, der auf dem Platz gespeichert wird. */
    val item: HomeItem

    /** Name für Bedienungshilfen und als Rückfall des Symbols (Kürzel). */
    val label: String

    /** Das Profil ist pausiert: gedämpft gezeigt. */
    val paused: Boolean

    /** Eine App. */
    data class App(val app: InstalledApp) : HomeTile {
        override val item: HomeItem get() = HomeItem.App(app.entry.key)
        override val label: String get() = app.entry.label
        override val paused: Boolean get() = app.paused
    }

    /**
     * Eine angeheftete Verknüpfung, [profile] und [paused] wie bei den Apps ihres Profils. Name und Symbol liegen nur im
     * Speicher ([AppShortcut]).
     */
    data class Shortcut(
        val shortcut: AppShortcut,
        val profile: ProfileKind = ProfileKind.MAIN,
        override val paused: Boolean = false,
    ) : HomeTile {
        override val item: HomeItem get() = shortcut.item
        override val label: String get() = shortcut.label
    }

    /**
     * Ein Ordner (Schritt 18) mit den Apps, die es gerade gibt, in seiner Reihenfolge (nie leer). Gedämpft, wenn alle
     * seine Apps pausiert sind.
     */
    data class Folder(val folder: AppFolder, val apps: List<InstalledApp>) : HomeTile {
        override val item: HomeItem get() = HomeItem.Folder(folder.id)
        override val label: String get() = folder.name
        override val paused: Boolean get() = apps.all { it.paused }
    }
}
