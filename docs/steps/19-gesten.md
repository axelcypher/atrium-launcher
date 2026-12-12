# 19 – Gesten

Status: bestanden (Review 8.9, Versuch 1)
Abhängig von: 08 (Einstellungen)
Komplexität: komplex

## Ziel

Wie in Nova sollen auf der Startseite Gesten wirken (Abgleich vom 12.12.2026): Nach unten wischen öffnet die
Benachrichtigungen, Doppeltippen auf eine freie Stelle sperrt den Bildschirm. Beides ist in den Einstellungen
abschaltbar, standardmäßig an.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md`, `docs/design.md` (Einstellungen)
- `docs/architecture.md`: Abschnitte „Startbildschirm“, „Startseite“, „Einstellungen“, „Berechtigungen“
- `app/src/main/kotlin/de/axelcypher/atrium/ui/LauncherScreen.kt` (Wischen nach oben und langes Drücken auf der
  freien Fläche, `pointerInput` mit `detectVerticalDragGestures`/`detectTapGestures`), `ui/SettingsPage.kt`,
  `ui/HomeScreen.kt` (was auf der Startseite selbst Berührungen nimmt)
- `settings/MenuBackdropStore.kt` (Vorbild für einen kleinen Store), `LauncherViewModel.kt`, `MainActivity.kt`
- `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`

## Umfang

1. **Nach unten wischen** auf der Startseite (freie Fläche, nicht wenn eine Liste darunter selbst scrollt) öffnet das
   Benachrichtigungsfeld, einmal je Geste, mit derselben Schwelle wie das Wischen nach oben.
   - Weg: zuerst über den Bedienungshilfe-Dienst (Punkt 3, `GLOBAL_ACTION_NOTIFICATIONS`), wenn er an ist. Sonst
     `StatusBarManager.expandNotificationsPanel` per Reflection mit der Berechtigung `EXPAND_STATUS_BAR` (normal), wie
     andere Launcher es tun; vorher per Web-Recherche prüfen, ob das unter Android 16/17 und auf One UI noch geht. Eine
     nötige Lint-Unterdrückung nur an dieser Stelle und mit Begründung. Scheitert beides, ein kurzer Hinweis
     „Bedienungshilfe für Gesten einschalten“ mit Sprung in die Einstellung.
2. **Doppeltippen** auf eine freie Stelle der Startseite sperrt den Bildschirm über den Dienst
   (`GLOBAL_ACTION_LOCK_SCREEN`). Ist er aus, öffnet Doppeltippen einmalig einen Hinweis mit Sprung in die
   Bedienungshilfe-Einstellungen; nichts passiert heimlich. Tippen auf Plätze, Uhr und Termine bleibt unverändert
   und wird nicht verzögert; langes Drücken öffnet weiter das Startmenü.
3. **Bedienungshilfe-Dienst** `GestureService`: liest keine Inhalte (`canRetrieveWindowContent="false"`, keine
   Ereignistypen außer dem Nötigsten), führt nur die zwei globalen Aktionen aus, wenn Atrium sie anfordert. Die
   Beschreibung im System sagt genau das. Binden darf ihn nur das System (`BIND_ACCESSIBILITY_SERVICE`); die Verbindung zwischen
   Startbildschirm und Dienst bleibt im Prozess (keine Broadcasts oder Schnittstellen für fremde Apps).
4. **Einstellungen**, Abschnitt „Gesten“: „Nach unten wischen: Benachrichtigungen“ und „Doppeltippen: Bildschirm
   sperren“ (je Schalter, Standard an), dazu der Zustand des Dienstes („an“/„aus“) mit Knopf zur Einstellung des
   Systems. Werte in einem eigenen Store, Logik (Standardwerte, Lesen kaputter Werte) in `core` mit Tests.
5. **Doku:** `docs/architecture.md` (Startbildschirm, Einstellungen, Berechtigungen samt Bedienungshilfe und ihrer
   Grenzen), `docs/design.md` (Abschnitt „Gesten“), `docs/plan.md` (Status, Annahme zum Weg in Punkt 1), CHANGELOG
   (*Unreleased*).

Nicht dazu: weitere Gesten (Wischen mit zwei Fingern, Wischen auf dem Dock), Gesten im App-Menü.

## Nachtrag nach Review 1 (12.12.2026)

Bestanden mit 8.9 ([Bericht](../reviews/19-gesten-attempt-1.md)). Behoben: R1 (kein Gerätename in der Doku), R4
(Begründung für `exported="false"` in `docs/architecture.md` und im Manifest), R5 (Kommentar zur Lint-Prüfung
richtiggestellt, fehlende Berechtigung als `InvocationTargetException` gefangen, toter Zweig entfernt), R6 (Datei
`ui/GestureSection.kt`, Funktion `gestureSection`) und R3 teilweise (`GestureBridge` kennt den Dienst nur als
`GlobalActions` und ist in `app/src/test` getestet, `GestureBridgeTest`; `runGesture` und `GestureStore` bleiben ohne
Tests, wie 01 R7). Die Review-Tests stehen in `core/src/test` (`GestureReviewTest`). R2 (Hinweis bei jedem
Doppeltippen ohne Dienst statt „einmalig“) bleibt wie in `docs/plan.md` begründet, als Frage an den Auftraggeber.

## Akzeptanzkriterien

- Nach unten wischen öffnet die Benachrichtigungen, Doppeltippen sperrt (mit Dienst), beides abschaltbar.
- Ohne Dienst gibt es einen klaren Hinweis statt Wirkungslosigkeit; Tippen und langes Drücken anderswo unverändert.
- Der Dienst liest keine Inhalte, nur das System bindet ihn, und er kann nur die zwei Aktionen.
- Tests in `core` für Einstellungen und für die Entscheidung, welcher Weg genommen wird.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün
- Code-Doku in `docs/` aktualisiert
