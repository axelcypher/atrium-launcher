package de.axelcypher.atrium.folders

import de.axelcypher.atrium.apps.InstalledApp
import de.axelcypher.atrium.core.AppFolder
import de.axelcypher.atrium.core.HomeSlot

/**
 * Ein offener Ordner (Schritt 18, docs/architecture.md, „Ordner“): [folder] mit den Apps, die er zeigt ([apps], nie
 * leer; `core.Folders.shown`), auf der Startseite mit seinem Platz [slot] (`null` im App-Menü).
 */
data class FolderView(val folder: AppFolder, val apps: List<InstalledApp>, val slot: HomeSlot?)

/** Offener Dialog eines Ordners (Schritt 18). */
sealed interface FolderDialog {
    /**
     * „Neuer Ordner …“ im Popup von [app]: Der Ordner entsteht mit ihr im App-Menü (in ihrem Bereich) oder, mit [slot],
     * auf diesem Platz der Startseite an ihrer Stelle.
     */
    data class New(val app: InstalledApp, val slot: HomeSlot?) : FolderDialog

    /** „Umbenennen …“ des Ordners [id], vorbelegt mit [name]. */
    data class Rename(val id: String, val name: String) : FolderDialog
}
