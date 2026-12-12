package de.axelcypher.atrium.core

/** Was die Oberfläche zum Auto-Update zeigt (Schritt 11). [versionName] ist die Version des Updates. */
public sealed interface UpdateStatus {
    /** Nichts Neues, noch nicht geprüft oder die Prüfung ist gescheitert (dann später still erneut). */
    public data object Idle : UpdateStatus

    public data class Downloading(val versionName: String) : UpdateStatus

    /** Geprüfte APK liegt bereit; installiert wird, sobald der Startbildschirm nicht zu sehen ist, oder auf Tippen. */
    public data class Ready(val versionName: String) : UpdateStatus

    public data class Installing(val versionName: String) : UpdateStatus

    /** Android braucht für Atrium die Freigabe „Unbekannte Apps installieren“. */
    public data class NeedsPermission(val versionName: String) : UpdateStatus

    /** Android verlangt eine Bestätigung im Systemdialog; die App startet ihn erst auf Tippen. */
    public data class NeedsConfirmation(val versionName: String) : UpdateStatus

    /** Laden, Prüfen oder Installieren ist gescheitert; auf Tippen beginnt es von vorn. */
    public data class Failed(val versionName: String, val message: String) : UpdateStatus
}

/** Version, die das Startmenü als Eintrag „Update auf … installieren“ zeigt; `null`, wenn es nichts zu tippen gibt. */
public fun UpdateStatus.actionableVersion(): String? = when (this) {
    is UpdateStatus.Ready -> versionName
    is UpdateStatus.NeedsPermission -> versionName
    is UpdateStatus.NeedsConfirmation -> versionName
    is UpdateStatus.Failed -> versionName
    UpdateStatus.Idle, is UpdateStatus.Downloading, is UpdateStatus.Installing -> null
}

/** Nächster Schritt mit einer geladenen, geprüften APK. */
public enum class UpdateStep {
    /** Noch nichts tun (Startbildschirm sichtbar, Freigabe fehlt ohne Tippen, oder weiter nur auf Tippen). */
    WAIT,

    /** Einstellung „Unbekannte Apps installieren“ öffnen (nur auf Tippen). */
    ASK_PERMISSION,

    /** Installation starten. */
    INSTALL,
}

/** Wann Atrium nach Updates fragt und wann es installiert; reine Logik ohne Android (docs/architecture.md, „Auto-Update“). */
public object UpdateSchedule {
    /** Abstand zwischen zwei erfolgreichen Prüfungen. GitHub erlaubt ohne Token 60 Anfragen je Stunde und Adresse. */
    public const val CHECK_INTERVAL_MS: Long = 6 * 60 * 60_000L

    /** Abstand nach einer gescheiterten Prüfung (kein Netz): der Startbildschirm startet oft, er soll GitHub nicht fluten. */
    public const val RETRY_INTERVAL_MS: Long = 30 * 60_000L

    /**
     * Ob jetzt geprüft wird: noch nie, oder [CHECK_INTERVAL_MS] seit der letzten erfolgreichen Prüfung [lastSuccessMs]
     * und [RETRY_INTERVAL_MS] seit dem letzten Versuch [lastAttemptMs]. Liegt ein Zeitpunkt in der Zukunft (Uhr
     * zurückgestellt), gilt er als vergangen, damit eine verstellte Uhr die Prüfung nicht für immer blockiert.
     */
    public fun isDue(nowMs: Long, lastSuccessMs: Long?, lastAttemptMs: Long?): Boolean =
        elapsed(nowMs, lastSuccessMs, CHECK_INTERVAL_MS) && elapsed(nowMs, lastAttemptMs, RETRY_INTERVAL_MS)

    private fun elapsed(nowMs: Long, thenMs: Long?, intervalMs: Long): Boolean =
        thenMs == null || nowMs < thenMs || nowMs - thenMs >= intervalMs

    /**
     * Nächster Schritt, wenn eine geprüfte APK bereitliegt. Von selbst installiert Atrium nur, wenn der Startbildschirm
     * nicht zu sehen ist ([foreground] falsch): Das Update beendet den Prozess, sichtbar wäre das ein Flackern. Auf Tippen
     * ([userAsked]) sofort. Ohne Freigabe ([canInstall]) geht es nur auf Tippen weiter, dann zur Einstellung. Hat Android
     * für dieses Update schon eine Bestätigung verlangt oder ist die Installation gescheitert ([onlyOnTap]), versucht Atrium
     * es nicht still erneut, sonst entstünde bei jedem Verlassen des Startbildschirms eine neue Sitzung.
     */
    public fun nextStep(foreground: Boolean, canInstall: Boolean, userAsked: Boolean, onlyOnTap: Boolean): UpdateStep =
        when {
            !canInstall -> if (userAsked) UpdateStep.ASK_PERMISSION else UpdateStep.WAIT
            userAsked -> UpdateStep.INSTALL
            foreground || onlyOnTap -> UpdateStep.WAIT
            else -> UpdateStep.INSTALL
        }
}
