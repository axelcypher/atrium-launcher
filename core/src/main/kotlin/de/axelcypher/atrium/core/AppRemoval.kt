package de.axelcypher.atrium.core

/**
 * Ob sich eine App deinstallieren lässt (Schritt 16, docs/architecture.md, „App-Menü“): jede App außer einer System-App
 * ohne Update. Bei einer System-App mit Update bietet der Dialog des Systems an, das Update zu entfernen. Die Werte der
 * Flags sind die von `ApplicationInfo` (ein Test in `app` gleicht sie ab).
 */
public object AppRemoval {
    /** `ApplicationInfo.FLAG_SYSTEM`: Die App gehört zum System-Image. */
    public const val FLAG_SYSTEM: Int = 1

    /** `ApplicationInfo.FLAG_UPDATED_SYSTEM_APP`: Eine System-App, die durch ein Update ersetzt wurde. */
    public const val FLAG_UPDATED_SYSTEM_APP: Int = 1 shl 7

    /** `true`, wenn sich die App mit den `ApplicationInfo.flags` [flags] deinstallieren lässt. */
    public fun canUninstall(flags: Int): Boolean = (flags and FLAG_SYSTEM) == 0 || (flags and FLAG_UPDATED_SYSTEM_APP) != 0
}
