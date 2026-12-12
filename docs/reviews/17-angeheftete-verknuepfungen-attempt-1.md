# Review Schritt 17 – Verknüpfungen auf der Startseite, Versuch 1 (Zusammenfassung)

Reviewer: unabhängiger Review-Agent, Reasoning high · Datum: 2026-12-12 · Commit `cecf2a5`

> **Hinweis beim Ablegen:** Der vollständige Bericht (Kriterientabelle, gewichtete Rechnung) ging vor dem Ablegen
> verloren, weil der Worktree des Reviews zu früh entfernt wurde. Hier steht unverändert die Rückmeldung des Reviewers
> mit Note und allen Befunden. Die Review-Tests (`HomeSlotsJsonReviewTest`, 5 Tests, grün) sind mit verloren.

**Note 8.3, bestanden: nein** (nach der damaligen Schwelle 8.5; nach der Schwelle 7 vom 12.12.2026 bestanden). Build
grün (`:core:test testDebugUnitTest lint :app:assembleDebug`, Lint ohne Befund).

## Befunde

- **R1, Mittel:** Jede installierte App kann den Launcher ohne Berechtigung mit einer gefälschten Anfrage abstürzen
  lassen; die Doku verspricht mehr Schutz, als es gibt. Weg: Die exportierten Activities nehmen gefälschte Anfragen an
  (`PinItemRequest.CREATOR` ist öffentlich, der Binder gehört der fremden App). Absturz: Der zweite Aufruf von
  `shortcutInfo` steht ohne `try`, und `itemOf` fängt nur `IllegalArgumentException`. Täuschung: Das gefälschte
  `accept()` meldet `true`, Name und Symbol der Fälschung stehen auf dem Platz bis zum nächsten Lesen. Fundstellen:
  `MainActivity.kt:298`, `:394`, `:401`–`402`; `LauncherViewModel.kt:1037`, `:1043`, `:1071`; `AppShortcuts.kt:113`–`118`;
  `AndroidManifest.xml:93`; `docs/architecture.md:1070`–`1072`.
- **R2, Niedrig:** `accept()` läuft auf dem Main-Thread außerhalb von `pinWork`; ein gleichzeitiges `pinShortcuts`
  derselben App kann die eben angenommene Verknüpfung wieder abheften. Die Doku sagt „überholt nichts“. Fundstellen:
  `LauncherViewModel.kt:1071`, `AppShortcuts.kt:156`–`162`, `docs/architecture.md:100`.
- **R3, Niedrig:** Der kurze Name ist auf der Startseite nicht sichtbar, die Schritt-Datei verlangt ihn. Die Abweichung
  steht nur unter „Annahmen“, nicht unter „Offene Punkte“. Fundstellen: `docs/steps/17-angeheftete-verknuepfungen.md:40`,
  `docs/plan.md:105`.
- **R4, Niedrig:** Ohne Tests: die Mischregel in `readPinned`, `place`/`pinLater`/`unpinLater`, `startPinRequest`
  (`LauncherViewModel.kt:684`, `:1064`–`1106`; reine Logik, gehörte nach `core`) und `HomeStore` (Übergang alt/neu,
  `slots_unreadable`, `HomeStore.kt:33`–`55`).
- **R5, Niedrig:** `ShortcutPins` liegt in `HomeSlotsJson.kt:132` statt in einer eigenen Datei.

## Was für 8.5 fehlt

R1 beheben: Übergabe an `MainActivity` nur prozessintern per Token, `shortcutInfo` einmal im `try` lesen,
`itemOf`/`shortcutOf` gegen jede `RuntimeException` absichern, Doku und Manifest-Kommentar richtigstellen.
