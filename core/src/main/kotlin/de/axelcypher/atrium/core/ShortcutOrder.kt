package de.axelcypher.atrium.core

/**
 * Welche Verknüpfungen einer App das Popup nach langem Drücken zeigt und in welcher Reihenfolge (Schritt 16,
 * docs/architecture.md, „App-Menü“), wie in Launcher3 (`PopupPopulator.sortAndFilterShortcuts`): Verknüpfungen aus dem
 * Manifest vor dynamischen, innerhalb davon nach `rank` aufsteigend (bei gleichem Rang bleibt die Reihenfolge des
 * Systems). Höchstens [MAX]; gibt es mehr, verdrängen bis zu [MAX_DYNAMIC] dynamische die letzten aus dem Manifest, damit
 * beide Arten vorkommen. Ohne Android: Die Art und den Rang liefern die Selektoren.
 */
public object ShortcutOrder {
    /** Höchstzahl der Verknüpfungen im Popup (Launcher3: `MAX_SHORTCUTS`). */
    public const val MAX: Int = 4

    /** So viele dynamische Verknüpfungen dürfen Manifest-Verknüpfungen verdrängen (Launcher3: `NUM_DYNAMIC`). */
    public const val MAX_DYNAMIC: Int = 2

    /**
     * Die Verknüpfungen aus [shortcuts], sortiert und auf [MAX] begrenzt. [manifest] sagt, ob eine aus dem Manifest
     * stammt (sonst gilt sie als dynamisch), [rank] ist ihr Rang.
     */
    public fun <T> pick(shortcuts: List<T>, manifest: (T) -> Boolean, rank: (T) -> Int): List<T> {
        val sorted = shortcuts.sortedWith(compareBy<T> { if (manifest(it)) 0 else 1 }.thenBy(rank))
        if (sorted.size <= MAX) return sorted
        // Die ersten MAX immer; danach ersetzt jede weitere dynamische (bis MAX_DYNAMIC dynamische drin sind) die letzte
        // Manifest-Verknüpfung, die noch drin ist. Die Reihenfolge bleibt: Manifest vorn, dynamische hinten.
        val picked = ArrayList<T>(MAX)
        var dynamic = 0
        for (shortcut in sorted) {
            if (picked.size < MAX) {
                picked += shortcut
                if (!manifest(shortcut)) dynamic++
            } else if (!manifest(shortcut) && dynamic < MAX_DYNAMIC) {
                dynamic++
                picked.removeAt(picked.size - dynamic)
                picked += shortcut
            }
        }
        return picked
    }
}
