# Review 16-app-langdruck – Versuch 1

- **Gegenstand:** Schritt `16-app-langdruck` (docs/steps/16-app-langdruck.md), Commit `6671732` auf `step-16`
  (Diff gegen `ea752c9`)
- **Reviewer:** unabhängiger Review-Agent, Reasoning high
- **Datum:** 2026-12-12
- **Vorgehen:** Gelesen: `CLAUDE.md`, `docs/reviews/README.md`, Schritt-Datei, vollständiger Diff (28 Dateien) und die
  geänderten Abschnitte in `docs/architecture.md`, `docs/design.md`, `docs/plan.md` und `CHANGELOG.md`; dazu im
  Umfeld `HomeSurface`, `goHome`/`openMenu` im ViewModel, `startSafely` und `attempt` in `AppIcons`. Gebaut und geprüft
  mit `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug`: grün. Für die Gesten im Bytecode von Compose UI
  1.12.1 nachgesehen, wann `pointerInput` neu startet (nur bei geänderten Schlüsseln oder anderer Klasse des Handlers,
  nicht bei einer neuen Lambda-Instanz; das Ziehen überlebt also Recompositions). Android-Verhalten geprüft gegen
  Launcher3 (`PopupPopulator.sortAndFilterShortcuts`, Deinstallieren mit `EXTRA_USER` und
  `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS`) und den PackageInstaller (`REQUEST_DELETE_PACKAGES` ab
  targetSdk 28, `EXTRA_USER` muss ein Profil des Aufrufers sein). Eigene Tests in `review-tests/Step16ReviewTest.kt`,
  zum Lauf kurz nach `core/src/test` kopiert und wieder entfernt:
  - `ShortcutOrder` gleicht einer wörtlichen Übertragung von Launcher3 in 20 000 Zufallsfällen: bestanden.
  - `PopupPlacement`: Liegt die App mit ihrer Oberkante in der sicheren Fläche, liegt das Popup ganz im Bereich und
    überdeckt die App nicht (20 000 Zufallsfälle): bestanden.
  - `HomeApps.placed` gleicht dem neu aufgelösten Stand für jeden der 13 Plätze und zufällige Belegungen: bestanden.
  - `maxHeight nie groesser als der Bereich`: schlägt fehl (Befund R2).
  Kein Gerät; Gesten, TalkBack und System-Dialoge sind nur am Code geprüft.

## Kriterien

| Kriterium | Gewicht | Note | Begründung |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 8.8 | Gesten sauber gebaut (Popup im selben Fenster, damit die Berührung ins Ziehen übergeht; Abbruch über `finally`; Haptik; Reihenfolge Ende vor Folge). Fehlerpfade von `getShortcuts`/`startShortcut`/Symbolen gefangen. Kleinere Lücken: ausgeblendetes App-Menü bleibt bedienbar (R1), Höhe des Popups bei App am Rand (R2). |
| Feature-Vollständigkeit | 20 % | 9.2 | Alle Punkte der Schritt-Datei umgesetzt: Popup in allen Layouts und Treffern, Verknüpfungen nach Launcher3, Aktionen, Deinstallieren mit Profil, Platz wählen und Ziehen, Popup auf der Startseite, Doku. „Dialog“ für TalkBack als Bereich mit `paneTitle` (R5). |
| Datenschutz & Sicherheit | 15 % | 9.5 | Namen und Symbole von Verknüpfungen nur im Speicher und nur, solange das Popup offen ist; Logs nennen nur die Fehlerklasse; keine Tests mit echten Daten. `REQUEST_DELETE_PACKAGES` begründet, gelöscht wird nur nach Bestätigung im System-Dialog. |
| Testqualität & Abdeckung | 15 % | 8.3 | Geforderte `core`-Tests vorhanden und gut (Reihenfolge/Begrenzung, Deinstallierbarkeit, Ablegen auf allen 13 Plätzen, Vorschau, Lage); Abgleich der Flags mit `ApplicationInfo`. `SlotDragState`-Erweiterung, `HomeDragActions.unlessBusy`/`placeApp`, `AppHold`, ViewModel-Wächter und `popupShortcuts` nur am Code geprüft (R4, Muster wie 01 R7). |
| Codequalität & Architektur | 10 % | 8.7 | Reine Regeln in `core` (`ShortcutOrder`, `PopupPlacement`, `AppRemoval`, `AppDrag`, `PendingPlace`), `AppActions` für App-Menü und Startseite gemeinsam. Compose-`Rect` im ViewModel-Zustand (R6), zwei ungenaue KDocs (R3). |
| Dokumentation | 10 % | 9.0 | Architektur (App-Menü, Startseite, Apps, Berechtigungen, Modultabelle), Design (Popup, Plätze, Platz wählen), Plan mit Annahmen und CHANGELOG gepflegt und knapp. Kleine Ungenauigkeiten (R3). |

## Gewichtete Rechnung

0.30 × 8.8 + 0.20 × 9.2 + 0.15 × 9.5 + 0.15 × 8.3 + 0.10 × 8.7 + 0.10 × 9.0
= 2.64 + 1.84 + 1.425 + 1.245 + 0.87 + 0.90 = **8.92 → 8.9**

**Ergebnis: bestanden (8.9).**

## Status früherer Befunde

Entfällt (Versuch 1).

## Befunde

| Kennung | Schweregrad | Datei:Zeile | Befund |
|---|---|---|---|
| R1 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/LauncherScreen.kt:340-346`, `ui/AppMenu.kt:229`, `ui/SlotDrag.kt:157` | Beim Ziehen aus dem App-Menü ist das Menü nur unsichtbar (`graphicsLayer { alpha }`), bedienbar bleibt es: Es bekommt `actions` ungefiltert, nicht über `HomeDragActions`. Ein zweiter Finger startet dabei eine App (Tippen auf eine unsichtbare Zeile), öffnet per langem Drücken ein zweites Popup oder scrollt; das widerspricht dem Grundsatz aus 12 R1 („während des Ziehens nehmen die Aktionen nichts an, auch nicht von einem zweiten Finger“). Nach dem Ablegen blockiert das unsichtbare Menü (`blockTouchesBelow`) die Startseite noch für die Dauer der Ausblend-Animation; wird es in dieser Zeit wieder geöffnet (nur ohne Berührung möglich, etwa „Apps öffnen“ der Bedienungshilfen), bleibt es unsichtbar, weil `menuHidden` erst beim Entsorgen zurückgesetzt wird. Vorschlag: während `slotDrag.active` bzw. `menuHidden` die Aktionen des Menüs sperren (z. B. dieselbe Hülle wie `HomeDragActions`) und `menuHidden` auch bei `menuOpen = true` nach dem Ziehen zurücksetzen. |
| R2 | Niedrig | `core/src/main/kotlin/de/axelcypher/atrium/core/PopupPlacement.kt:24-25` | `maxHeight` ist nicht auf die Höhe von `bounds` begrenzt. Liegt die App mit ihrer Oberkante unterhalb der sicheren Fläche (Zeile schon in der Gestenleiste) bzw. mit ihrer Unterkante oberhalb, ragt ein langes Popup über den Rand der sicheren Fläche hinaus, entgegen KDoc und docs/design.md („nie über den Rand“). Beleg: `review-tests/Step16ReviewTest.kt`, `maxHeight nie groesser als der Bereich` (Anker 2371–2382 bei Bereich 100–2300: Popup endet bei 2355). In der Praxis selten, weil solche Zeilen kaum zu berühren sind. Vorschlag: Platz je Seite mit dem in `bounds` geklemmten Anker rechnen oder `maxHeight` auf `bounds.height` kappen. |
| R3 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:791`, `ui/AppPopup.kt:158`, `docs/design.md:140` | KDoc von `startPlacing` nennt „Tippen daneben“ als Abbruch; ein Tippen auf eine freie Stelle der Startseite bricht aber nicht ab (`HomeSurface` kennt nur Wischen und langes Drücken). architecture.md und design.md beschreiben es richtig („jede Berührung, die sonst etwas öffnete“). „Symbol … (beim Laden leer)“ trifft nicht zu: Symbol und Name kommen gemeinsam aus `readShortcuts`, leer ist die Fläche nur ohne Symbol. |
| R4 | Niedrig | `ui/SlotDrag.kt:137-160`, `ui/SlotDrag.kt:245-326`, `ui/SlotDrag.kt:337`, `LauncherViewModel.kt:269`, `LauncherViewModel.kt:780-815` | Ohne Tests: Ziehen aus dem App-Menü in `SlotDragState` (`startIncoming`/`endIncoming`/`menuHidden`), `HomeDragActions.unlessBusy` und `placeApp`, `AppHold.drop`/`cancel` (Reihenfolge Ende vor Ablage), die Wächter von `openAppPopup`/`startPlacing`/`placeApp`, `popupShortcuts` und `AppShortcuts`. Wie 01 R7 bewusst offen; `HomeDragActions` und `SlotDragState` wären ohne Android testbar, wenn `InstalledApp` in Tests erzeugbar wäre (z. B. `unitTests.isReturnDefaultValues` oder generischer Typ). |
| R5 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/AppPopup.kt:109` | Für TalkBack ist das Popup ein Bereich mit `paneTitle` und `dismiss`, kein Dialog im eigenen Fenster; der Fokus wird nicht ausdrücklich ins Popup gesetzt. Öffnet es über „Menü öffnen“, verschwindet der fokussierte Knoten (`clearAndSetSemantics` auf dem App-Menü); wohin TalkBack dann springt, ist nur am Gerät zu prüfen. Die Entscheidung gegen ein eigenes Fenster ist in architecture.md begründet; Prüfpunkt am Gerät. |
| R6 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/apps/AppShortcuts.kt:17` | `AppPopup` hält die Lage als Compose-`Rect` in Pixeln der Wurzel im ViewModel. Ändert sich die Oberfläche bei offenem Popup (Drehen ohne Neustart wegen `configChanges`, Tastatur schließt), steht das Popup an der alten Stelle; außerdem liegt damit ein UI-Typ im Zustand des ViewModels. Das Popup eines Platzes nimmt die Lage dagegen aktuell aus `SlotDragState`. |

## Positiv

- `ShortcutOrder` entspricht Launcher3 auch in Randfällen (stabile Sortierung, Verdrängung bis 2 dynamische).
- Deinstallieren genau wie Launcher3 (`package:`-URI, `EXTRA_USER`, eigene Aufgabe), Regel als reine Funktion mit
  Abgleich der Flag-Werte in `app`.
- Popup und Ziehen gehen in einer Berührung ineinander über, ohne zweites Fenster; Abbruch durch das System und das
  Verschwinden der Zeile ändern nichts; Ablegen und Verschieben zeigen sofort den neuen Stand (`PendingPlace`).
- Datenschutz durchgängig beachtet (nur Fehlerklassen im Log, Verknüpfungen nur bei offenem Popup im Speicher).

## Was für 8.5 fehlt

Keine Punkte offen. R1–R6 sind Niedrig und können in einer späteren Runde oder als Nachtrag behoben werden; am Gerät zu
prüfen bleiben Gesten, TalkBack-Fokus (R5) und der System-Dialog im Arbeitsprofil.
