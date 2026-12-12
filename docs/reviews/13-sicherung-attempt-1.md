# Review Schritt 13 – Sicherung, Versuch 1 (Zusammenfassung)

Reviewer: unabhängiger Review-Agent, Reasoning high · Datum: 2026-12-12 · Commit `e297e6b`

> **Hinweis beim Ablegen:** Der vollständige Bericht (Kriterientabelle, gewichtete Rechnung) ging vor dem Ablegen
> verloren, weil der Worktree des Reviews zu früh entfernt wurde. Hier steht unverändert die Rückmeldung des Reviewers
> mit Note und allen Befunden. Die Review-Tests sind mit verloren; die Befunde werden mit eigenen Tests belegt.

**Note 8.85, bestanden: ja.** `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün (612 Tests, Lint
ohne Befund). Der Abschnitt „home“ geht nur über `HomeStore.decode`/`encode`, `StoredValues` dient nur als Transport.

## Befunde

- **R1, Mittel:** `LauncherViewModel.kt:535` (Setzen von `app_overrides`) zusammen mit `LauncherViewModel.kt:1193`
  (`sweepMissing`): Eigene Namen und Symbole von Apps, die beim Einspielen fehlen, verschwinden nach dem nächsten
  vollständigen Laden plus 60 s. Das widerspricht Umfang 4 der Schritt-Datei im Fall „neues Handy“; es steht nur als
  Annahme in `docs/architecture.md:817` und `docs/plan.md:99`, nicht in der Rückfrage.
- **R2, Niedrig:** `HomeStore.kt:48` und `:62` schreiben selbst, ohne `encode` (`HomeStore.kt:87`); der Satz in
  `docs/architecture.md:806` („dieselben decode/encode wie das Speichern“) stimmt deshalb nicht. `MenuLayoutStore.kt:32`/
  `:46` gegenüber `:55` hat dieselbe Doppelung.
- **R3, Niedrig:** `backup/Backups.kt:107`: `steps.forEach { it() }` fängt nichts. Wirft ein Abschnitt beim Setzen,
  bleibt ein halber Zustand und die App stürzt ab. Heute ist kein Weg dorthin bekannt.
- **R4, Niedrig:** `core/.../Backup.kt:183`: Eine Formatversion über `Int.MAX` ergibt `NOT_A_BACKUP` statt
  `NEWER_VERSION`; nur die Meldung ist anders.
- **R5, Niedrig:** `backup/BackupFiles.kt:33` und `docs/architecture.md:785` sagen „höchstens 1 MiB und ein Byte“,
  tatsächlich bis zu 1 MiB + 64 KiB (`BackupFiles.kt:39–44`).
- **R6, Niedrig, am Gerät prüfen:** `AndroidManifest.xml:74` (`stateNotNeeded`) mit `MainActivity.kt:80`/`:85`: Endet
  der Prozess während der Dateiauswahl, geht das Ergebnis verloren; beim Sichern bliebe eine leere Datei ohne Meldung.
- **R7, Niedrig:** `backup/Backups.kt:55–112` und `BackupEntry.kt:36`: Der Ablauf (vorbereiten, dann setzen; Sperre
  gegen doppelte Aufträge; Entfernen der halben Datei; Übersicht) hat keine Tests, wie 01 R7.

Ohne Befund: tief verschachteltes JSON (abgelehnt als `NOT_A_BACKUP`), Speicherzugriff, Datenschutz, Bedienungshilfen.

## Was für 8.5 fehlt

Keine Punkte offen. Empfohlen: R1 mit dem Auftraggeber klären oder technisch lösen, R2 vor dem Zusammenführen mit
Schritt 17 bereinigen.
