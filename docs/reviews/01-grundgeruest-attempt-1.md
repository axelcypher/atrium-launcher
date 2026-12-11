# Review 01-grundgeruest, Versuch 1

## 1. Gegenstand und Vorgehen

- **Gegenstand:** Schritt `01-grundgeruest`, Commit `3ae9a58` (Basis `ad98bff`), Branch
  `claude/project-thread-lounde`.
- **Reviewer:** Claude, high.
- **Gelesen:** `docs/steps/01-grundgeruest.md`, `docs/reviews/README.md`, `docs/plan.md`,
  `docs/architecture.md`, `docs/design.md`, dazu der Diff `ad98bff..3ae9a58` ohne die
  Gradle-Wrapper-Dateien (Code, Manifest, Ressourcen, Build-Skripte, CI, `CLAUDE.md`,
  `docs/releasing.md`, `docs/secrets.md`, `README.md`, `CHANGELOG.md`). Commit-Nachricht geprüft.
- **Gebaut und getestet** im eigenen Worktree `/tmp/review-01`:
  `./gradlew --no-daemon lint testDebugUnitTest :core:test :app:assembleDebug` → BUILD SUCCESSFUL,
  Lint „No issues found“, `core`: 12 Tests grün (AppSearchTest 9, MonogramTest 3), `app`:
  `testDebugUnitTest` NO-SOURCE. Keine Kotlin- oder Lint-Warnungen (beide als Fehler gesetzt). Die
  einzige Gradle-Deprecation (`Configuration.setVisible`) stammt aus einem Plugin, nicht aus dem
  Projekt.
- **Eigene Tests:** `review-tests/ReviewAppSearchTest.kt` (8 Tests: `ß` ↔ `ss` in beide Richtungen,
  Bindestrich- und Mehrwortsuche, Initialen mit Leerzeichen, Stufenreihung, Hauptprofil vor Arbeit
  innerhalb einer Stufe, `ẞ` und `İ`, NFC/NFD-Gleichheit, Satzzeichen-only-Suche). Vorübergehend
  nach `core/src/test` kopiert, mit `:core:test --tests '*ReviewAppSearchTest*'` ausgeführt: 8/8
  grün, danach wieder entfernt.
- Kein Gerät und kein Emulator: Android-Verhalten (HOME, Zurück, Gesten, Profile) am Code
  beurteilt.

## 2. Kriterien und Note

| Kriterium | Gewicht | Note | Begründung (kurz) |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 8.5 | HOME/Zurück/Home-Taste, Laden im Hintergrund, Neuladen bei Paket-, Profil- und Sprachwechsel, Startfehler ohne Absturz sauber gelöst; kleinere Risiken R1–R4 |
| Feature-Vollständigkeit | 20 % | 9.5 | Alle Punkte des Umfangs umgesetzt (HOME, Wallpaper, LauncherApps aller Profile, Suche, Enter, App-Info, Wischen/Griff, Zuziehen, Startmenü mit Version, CI) |
| Datenschutz & Sicherheit | 15 % | 9.5 | Keine Berechtigungen, `<queries>` statt `QUERY_ALL_PACKAGES`, Backup und Gerätetransfer aus, Receiver nicht exportiert, Signatur nur aus Umgebungsvariablen, keine Secrets/Adressen im Repo |
| Testqualität & Abdeckung | 15 % | 8.0 | Suche, Sortierung, `AppKey`, `Monogram` gut getestet (auch Sonderfälle); Logik im ViewModel ungetestet (R7) |
| Codequalität & Architektur | 10 % | 9.0 | Klare Trennung `core`/`app`, State/Actions-Schnitt, gut kommentiert; kleine Doppelarbeit (R6) |
| Dokumentation | 10 % | 8.5 | architecture/design/releasing/secrets knapp und treffend; zwei Ungenauigkeiten (R8) |

Gewichtete Rechnung:
0.30 × 8.5 + 0.20 × 9.5 + 0.15 × 9.5 + 0.15 × 8.0 + 0.10 × 9.0 + 0.10 × 8.5
= 2.55 + 1.90 + 1.425 + 1.20 + 0.90 + 0.85 = **8.825 ≈ 8.8**

**Ergebnis: bestanden (8.8 ≥ 8.5).**

## 3. Status früherer Befunde

Erster Versuch, keine früheren Befunde.

## 4. Neue Befunde

Geprüft und in Ordnung (keine Befunde): HOME+DEFAULT-Filter, `singleTask`/`stateNotNeeded`/
`clearTaskOnLaunch`; Zurück-Callback am Dispatcher mit Vorrang der `BackHandler` (auch nach
Stop/Start, da die Reihenfolge der Lifecycle-Neuregistrierung erhalten bleibt); `onNewIntent` mit
HOME schließt Menüs; Sprachwechsel erzeugt eine neue Activity (kein `locale` in `configChanges`),
`onStart` → `refreshIfLocaleChanged`; Wischen öffnet höchstens einmal je Geste, ein Ziehen bricht
das lange Drücken ab; Zuziehen am Listenanfang nur über `UserInput`, Fling setzt zurück;
`openHomeMenu` ist bei offenem App-Menü gesperrt (Berührungen in den Rändern des App-Menüs fallen
sonst auf die Startfläche); doppelte Apps je Profil über die Seriennummer im Schlüssel, eindeutige
`LazyColumn`-Keys; Design-Werte entsprechen `docs/design.md`; Texte ohne Ausrufezeichen; keine
Modellnamen in Code, Doku oder Commit. `android.yml@v1` als wandernder Gruppen-Tag ist laut Auftrag
kein Befund.

| Kennung | Schweregrad | Datei:Zeile | Befund |
|---|---|---|---|
| R1 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt:159`, `MainActivity.kt:62`, `LauncherViewModel.kt:53` | Das Suchfeld (`BasicTextField` mit `String`) bekommt seinen Wert über `StateFlow` → `collectAsStateWithLifecycle`, also asynchron (eine Dispatch-Runde später). Die Compose-Doku rät davon für Textfelder ab, weil schnelles Tippen und IME-Komposition (Autokorrektur) dann Zeichen verlieren oder der Cursor springen kann. Ohne Gerät nicht nachgewiesen; empfohlen ist ein synchron gelesener Zustand (`mutableStateOf` im ViewModel oder `TextFieldState`). |
| R2 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/apps/InstalledApps.kt:44`, `core/.../AppEntry.kt:16-17` | `AppKey` wirft bei `#` oder `/` im Klassennamen (`#` ist in JVM-Namen erlaubt). Die Ausnahme fängt das `runCatching` um das **ganze Profil**: Eine einzige ungewöhnliche Activity lässt alle Apps dieses Profils verschwinden. Besser je App abfangen (`mapNotNull` mit `runCatching`) und die App überspringen. |
| R3 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/apps/InstalledApps.kt:44` | `isWork = user != own` markiert jedes weitere Profil als „Arbeit“, auch Klon-Profile (App-Klone ab Android 14, Herstellerlösungen wie Dual-Apps). `UserManager.isManagedProfile(user)` bzw. die Profil-Eigenschaften wären genauer; spätestens Schritt 03 („Geschäftlich“) sollte das klären. |
| R4 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt:118` | Enter startet `apps.firstOrNull()` aus der letzten Komposition. Da `shown` nach `query` (über `mapLatest` auf `Default`) nachläuft, kann direkt nach dem letzten Tastendruck noch der Treffer des vorigen Suchtexts gestartet werden. Abhilfe: Treffer zum Suchtext mitführen (z. B. `shown` als Paar mit der Query) und nur bei Gleichheit starten. |
| R5 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:118-121` | Nach dem Start einer App leert `goHome` sofort die Suche; während der Ausblend-Animation des App-Menüs springt die Liste deshalb sichtbar auf alle Apps. Kosmetisch; die Suche könnte erst nach dem Ausblenden (oder beim nächsten Öffnen) geleert werden. |
| R6 | Niedrig | `core/src/main/kotlin/de/axelcypher/atrium/core/AppSearch.kt:34`, `LauncherViewModel.kt:90-95` | `filter` sortiert bei jedem Tastendruck erneut mit dem Collator, obwohl das ViewModel eine bereits sortierte Liste übergibt; dazu legt das ViewModel je Tastendruck Map und `AppSearch` (Collator) neu an. Bei üblichen App-Zahlen unkritisch, aber vermeidbar (vorsortierte Eingabe zusichern oder `AppSearch` je Sprache halten). |
| R7 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:69-103` | `app` hat keine Unit-Tests (`testDebugUnitTest` NO-SOURCE). Die Logik im ViewModel (Zuordnung `AppEntry` → `InstalledApp`, Neuladen bei Sprachwechsel auch während des Ladens, Behalten der alten Liste bei Fehlern) ist ungetestet. Teile davon ließen sich nach `core` ziehen und dort testen. Die Review-Tests aus `review-tests/` sollten in die reguläre Suite übernommen werden. |
| R8 | Niedrig | `docs/architecture.md:33-34`, `docs/architecture.md:35-38` | (a) Neugeladen wird auch bei den Broadcasts `ACTION_MANAGED_PROFILE_*` (`InstalledApps.watch`); die Doku nennt nur `LauncherApps.Callback`. (b) Beim pausierten Arbeitsprofil lehnt das System den Start nach Kenntnis des Reviewers meist nicht ab, sondern zeigt selbst den Dialog „Arbeitsprofil-Apps fortsetzen?“; Atriums eigene Meldung erscheint nur bei einer Ausnahme. Die Aussage sollte das so beschreiben (kein Absturz in beiden Fällen). |

## 5. Was für 8.5 fehlt

Keine Punkte offen. Empfohlen für die nächste Runde bzw. Schritt 03: R1 und R2 (Robustheit), R8
(Doku) und die Übernahme der Review-Tests.
