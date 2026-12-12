# Review 19-gesten, Versuch 1

## Gegenstand und Vorgehen

- **Gegenstand:** Schritt `19-gesten` („Gesten“), Commit `3748585` auf Branch `step-19` (Worktree `/tmp/atrium-19`),
  Diff `ea752c9..3748585` (21 Dateien, +1001/−28).
- **Reviewer:** unabhängiger Review-Agent, Reasoning high. **Datum:** 2026-12-12.
- **Gelesen:** `CLAUDE.md`, `docs/reviews/README.md`, `docs/steps/19-gesten.md` (Maßstab), der ganze Diff und die
  geänderten Doku-Abschnitte (`docs/architecture.md` Modultabelle, „Startbildschirm“, „Startseite“, „Gesten“,
  „Einstellungen“, „Berechtigungen“; `docs/design.md` Tabelle und „Gesten“; `docs/plan.md` Annahmen und Schrittzeile;
  `CHANGELOG.md`). Zusätzlich in Teilen, weil der Diff allein nicht reichte: `ui/LauncherScreen.kt` (Ebenen,
  `blockTouchesBelow`, `HomeSurface`), `ui/HomeScreen.kt` (Uhr, Plätze, leere Plätze), `ui/HomeAgenda.kt`
  (Terminzeilen, „Kalender freigeben“), `ui/SlotDrag.kt` (`slotDrag`), `ui/SettingsPage.kt` (`CheckRow`),
  `MainActivity.startSafely`, `LauncherViewModel.openHomeMenu`, Manifest (`NotificationService`), `app/build.gradle.kts`.
- **Gebaut und getestet:** `./gradlew --no-daemon -q lint testDebugUnitTest :core:test :app:assembleDebug` → Exit 0,
  Lint „No issues found“. Neue Tests: `GestureRouteTest` (13), `GestureSettingsTest` (8), `HomeSwipeTest` (7), alle grün.
- **Review-Test** (unter `review-tests/core/src/test/kotlin/de/axelcypher/atrium/core/GestureReviewTest.kt`,
  vorübergehend nach `core/src/test` kopiert, ausgeführt, 8/8 grün, wieder entfernt): vollständige Wegtabelle über alle
  Kombinationen aus Geste × Schalter × Dienst (nie leer, keine Doppelungen, Hinweis nur ohne, Meldung und Dienst nur
  mit Dienst, Reflection nur fürs Benachrichtigungsfeld, Dienst vor Reflection), `perform` bis zum letzten Weg und der
  Vertrag „`null`, wenn nichts wirkt“, `HomeSwipe` genau an der Schwelle, netto über Richtungswechsel, ohne `start()`,
  ausgeschaltet nie nach unten; `GestureSettings.decode` mit geboxten und gemischten Werten.
- **Nachgeprüft am Code der Bibliotheken bzw. des Systems:**
  - Compose Foundation 1.12.1 (BOM 2026.09.00, `foundation.aar` per `javap`): `ClickableNode.handleDownEvent`
    verbraucht den Druck im Main-Pass; `detectTapGestures` wartet auf das zweite Tippen mit `awaitFirstDown()`
    (`requireUnconsumed = true`). Damit sieht die Fläche weder das erste noch das zweite Tippen auf Plätze, Uhr, Termine
    oder leere Plätze (`detectTapGestures` verbraucht ebenso).
  - Hidden-API-Liste aus Lint 32.4.1 (`private-apis.txt`): `StatusBarManager;->expandNotificationsPanel()V,UNSUPPORTED`,
    `collapsePanels()V,MAX_TARGET_R`, `expandSettingsPanel(Ljava/lang/String;)V,MAX_TARGET_R`.
  - `PrivateApiDetector` aus Lint 32.4.1 (`javap`): prüft nur `forName`, `loadClass`, `getDeclaredMethod`,
    `getDeclaredField`, nicht `getMethod`.
  - AOSP (Spiegel auf GitHub; `android.googlesource.com` ist aus dieser Umgebung gesperrt):
    `ActivityManager.checkComponentPermission` gibt Root und `system_server` (`canAccessUnexportedComponents`) Zugriff
    auch auf nicht exportierte Komponenten; `AccessibilityManagerService` liest die Dienste mit
    `queryIntentServicesAsUser` und prüft nur `canRegisterService` (Berechtigung `BIND_ACCESSIBILITY_SERVICE`), nicht
    `exported`; `StatusBarManagerService.expandNotificationsPanel` prüft `EXPAND_STATUS_BAR` und kehrt bei
    `DISABLE2_NOTIFICATION_SHADE` still zurück.
  - `android.jar` (API 37): öffentlich ist nur `Settings.ACTION_ACCESSIBILITY_SETTINGS`, nicht
    `ACTION_ACCESSIBILITY_DETAILS_SETTINGS`.
- **Web-Recherche:** Anleitung „Create an accessibility service“ (Beispiel mit `exported="true"`); Manifest von
  Lawnchair (verbreiteter Launcher): `LawnchairAccessibilityService` mit `exported="false"` und
  `BIND_ACCESSIBILITY_SERVICE`, `OpenNotificationsHandler` mit `getMethod("expandNotificationsPanel")` per Reflection
  und Rückfall auf `GLOBAL_ACTION_NOTIFICATIONS`; Berichte zu Android 17 Beta 2 (Erweiterter Schutz sperrt
  Bedienungshilfen ohne `isAccessibilityTool`). Für One UI keine Meldung, dass einer der beiden Wege dort gesperrt wäre.
- Kein Gerät, kein Emulator: Wirkung am [Gerät des Auftraggebers]/One UI ist nur über Code, Systemquellen und Recherche geprüft; die
  Prüfpunkte am Gerät stehen in `docs/architecture.md` („Gesten“).

## Ergebnis der Prüfpunkte aus dem Auftrag

- **Wischen nach unten vs. nach oben:** `core.HomeSwipe` zählt die Strecke wie bisher und meldet höchstens eine
  Richtung je Geste (Schwelle 64 dp in beide Richtungen, `>=`). Ausgeschaltet zählt nach unten nicht; dann bleibt das
  alte Verhalten (erst runter, dann netto 64 hoch öffnet das Menü). Der Schlüssel `pointerInput(threshold,
  gestures.swipeDown)` startet den Detektor nur bei einer echten Änderung neu (gleicher Standard vor und nach dem Lesen).
  Korrekt.
- **Scrollende Listen:** Auf der Startseite scrollt nichts (Terminzeilen und Plätze sind `combinedClickable`/`clickable`,
  keine `scrollable`); alle Ebenen darüber nehmen die Berührung selbst (`blockTouchesBelow` bzw. eigenes Fenster), die
  Geste setzt sich dort nicht fort. Erfüllt.
- **Doppeltippen ohne Verzögerung anderer Tipps:** Die Fläche hat kein `onTap`; das Warten auf ein zweites Tippen
  verzögert also nichts. Weil `clickable`, `combinedClickable` und `detectTapGestures` der Plätze den Druck verbrauchen,
  sieht die Fläche Tipps auf Plätze, Uhr, Termine und leere Plätze gar nicht, auch nicht als zweites Tippen; sie wirken
  sofort. Ausgeschaltet entfällt `onDoubleTap` ganz. Ein Wischen bricht das Tippen ab (Verbrauch im Final-Pass), wie
  schon beim langen Drücken. Korrekt.
- **Langes Drücken:** unverändert über `detectTapGestures(onLongPress)`, auch als zweites Tippen; während ein Symbol
  angehoben ist, wirkt keine Geste (`slotDrag.active`). Korrekt.
- **Bedienungshilfe-Dienst:** keine Ereignistypen (Standard 0), `canRetrieveWindowContent="false"`, keine Flags, keine
  Gesten/Tasten, `packageNames` nur Atrium, `isAccessibilityTool="false"` (ehrlich), `onAccessibilityEvent`/
  `onInterrupt` leer, nur zwei `performGlobalAction` über `GestureBridge` im eigenen Prozess; keine Broadcasts, kein
  Binder für andere. Beschreibung und Kurztext sagen genau das. Erfüllt.
- **`exported="false"`:** Das System bindet und listet den Dienst trotzdem: `system_server` darf nicht exportierte
  Komponenten binden (`canAccessUnexportedComponents`), `AccessibilityManagerService` filtert nicht nach `exported`, und
  Lawnchair liefert genau diese Deklaration aus. `exported="false"` ist sogar enger als das offizielle Beispiel und
  hält fremde Apps vollständig fern (bei `exported="true"` schützt nur die Berechtigung). Richtig gewählt; die Begründung
  fehlt aber in der Doku (R4), die Liste in den Bedienungshilfen ist Prüfpunkt am Gerät.
- **Reflection `expandNotificationsPanel`:** `UNSUPPORTED` in der aktuellen Hidden-API-Liste, also auch mit
  targetSdk 37 erreichbar; Berechtigung `EXPAND_STATUS_BAR` (normal) im Manifest; Fehler (fehlende Methode,
  Sperre, fehlende Berechtigung als `InvocationTargetException`) enden in `false` und damit im Hinweis bzw. in der
  Meldung. Still ignorierte Aufrufe (`DISABLE2_NOTIFICATION_SHADE`, Hersteller) sind nicht erkennbar und als Grenze
  dokumentiert. Dass Lint nichts meldet, liegt daran, dass der Detektor `getMethod` nicht prüft (R5).
- **`GLOBAL_ACTION_LOCK_SCREEN`:** seit API 28, minSdk 33; Sperren wie mit der Ein/Aus-Taste, biometrisches Entsperren
  bleibt. Erweiterter Schutz in Android 17 und „Eingeschränkte Einstellung“ sind als Grenzen beschrieben. Korrekt.
- **Einstellungen:** Abschnitt „Gesten“ nach „Bereiche“ mit zwei Schaltern (`Role.Switch`, Standard an), Zeile
  „Bedienungshilfe“ mit „an“/„aus“ (Zustand für TalkBack als `stateDescription`) und Sprung in die Bedienungshilfen;
  eigener `GestureStore`, Logik (Schlüssel, Standard, kaputte Werte) in `core.GestureSettings` mit Tests; geschrieben
  erst nach dem Lesen; von der Sicherung ausgenommen. Erfüllt.
- **Tests in `core`:** Einstellungen, Wegwahl (`GestureRoute.ways`/`perform`) und Wischen sind gut abgedeckt. Die
  Klebe-Schicht (`GestureBridge`, `runGesture`, `NotificationPanel`, `GestureStore`) ist ohne Tests (R3, wie 01 R7).
- **Doku:** gründlich und stimmig (Erkennung, Wege, Dienst, Speicher, Bedienungshilfen, Grenzen, Prüfpunkte,
  Berechtigungen, Annahmen, Design, CHANGELOG). Kleinigkeiten in R1, R4–R6.

## Kriterien und Rechnung

| Kriterium | Gewicht | Note | Begründung |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | Gestenlogik in Compose nachgewiesen richtig (Verbrauch des Drucks, kein `onTap`, Wischen bricht Tippen ab); Wegwahl lückenlos; Fehler der Reflection gefangen. Offen nur das Unerkennbare (stilles Ignorieren) und der fehlende Gerätetest. |
| Feature-Vollständigkeit | 20 % | 9.0 | Alle fünf Punkte und alle Akzeptanzkriterien erfüllt. Abweichung vom Wortlaut „einmalig“ begründet, aber nicht bestätigt (R2). |
| Datenschutz & Sicherheit | 15 % | 9.0 | Dienst liest nichts, nur das System bindet ihn, nur zwei Aktionen, keine Schnittstelle nach außen, ehrlich kein Hilfsmittel. Gerätemodell des Auftraggebers im öffentlichen Repo (R1). |
| Testqualität & Abdeckung | 15 % | 8.5 | 28 klare Tests in `core` für Einstellungen, Wege und Wischen; Review-Tests bestätigen die Invarianten. `GestureBridge` (Trennen eines älteren Dienstes), `runGesture` und Store ohne Tests (R3). |
| Codequalität & Architektur | 10 % | 9.0 | Saubere Trennung (`core` entscheidet, `MainActivity` versucht), kleine Klassen, gute Kommentare. Kleinigkeiten: Dateiname `ui/GestureSettings.kt` neben `core.GestureSettings` (R6), Begründung im Kommentar von `NotificationPanel` ungenau (R5). |
| Dokumentation | 10 % | 9.0 | Vollständig und präzise; es fehlt die Begründung für `exported="false"` gegenüber dem offiziellen Beispiel (R4), Lint-Begründung ungenau (R5). |

Gewichtete Rechnung: 0.30 × 9.0 + 0.20 × 9.0 + 0.15 × 9.0 + 0.15 × 8.5 + 0.10 × 9.0 + 0.10 × 9.0
= 2.70 + 1.80 + 1.35 + 1.275 + 0.90 + 0.90 = **8.925 ≈ 8.9**

**Note: 8.9 – bestanden.**

## Status früherer Befunde

Erster Versuch dieses Schritts; keine früheren Befunde. Der bekannte Punkt 01 R7 (Klebe-Schicht ohne Tests) betrifft auch
diesen Schritt (R3).

## Befunde

- **R1 (Niedrig) – Gerätemodell des Auftraggebers im öffentlichen Repo.** `docs/architecture.md:175` („Prüfpunkte am
  Gerät ([Gerät des Auftraggebers], One UI)“) und `docs/plan.md:91` („geprüft wird am [Gerät des Auftraggebers]“). `CLAUDE.md` verbietet im öffentlichen Repo
  Gerätenamen; ein Modellname ist kein Hostname, verrät aber, welches Handy der Auftraggeber nutzt. Bisher stand dort
  nur „One UI“ bzw. „am Gerät des Auftraggebers“. Vorschlag: „am Gerät des Auftraggebers (One UI)“.
- **R2 (Niedrig) – Hinweis bei jedem Doppeltippen statt „einmalig“.** `app/src/main/kotlin/de/axelcypher/atrium/MainActivity.kt:213`,
  begründet in `docs/plan.md:92–93` und `docs/design.md` („Gesten“). Die Schritt-Datei sagt „öffnet Doppeltippen
  einmalig einen Hinweis“; der Umsetzer zeigt ihn bei jedem Doppeltippen ohne Dienst, weil sonst das Akzeptanzkriterium
  „Hinweis statt Wirkungslosigkeit“ verletzt wäre. Die Auslegung ist schlüssig und offen dokumentiert, aber nach
  `CLAUDE.md` („Was dort nicht steht, wird erst nachgefragt“) vom Auftraggeber zu bestätigen, zumal beide Gesten
  standardmäßig an sind und ohne Dienst jedes versehentliche Doppeltippen einen Dialog öffnet.
- **R3 (Niedrig) – Klebe-Schicht ohne Tests (wie 01 R7).** `app/src/main/kotlin/de/axelcypher/atrium/gestures/GestureService.kt:57–76`
  (`attach`/`detach` mit der Regel „ein neuerer, schon verbundener bleibt“, `perform`),
  `MainActivity.kt:207–223` (`runGesture`: Abbildung der Wege, `true.also` für Hinweis und Meldung),
  `settings/GestureStore.kt:23–30`. `GestureBridge` ließe sich mit einem kleinen Interface statt `GestureService`
  (z. B. `(Int) -> Boolean` für `performGlobalAction`) ohne Android in `app/src/test` testen, wie `NotificationHub`.
- **R4 (Niedrig) – Begründung für `exported="false"` fehlt.** `app/src/main/AndroidManifest.xml:104`,
  `docs/architecture.md:154`. Die offizielle Anleitung zeigt `exported="true"`; dass das System nicht exportierte
  Dienste trotzdem listet und bindet (`system_server` darf das, `AccessibilityManagerService` prüft nur die
  Berechtigung; Lawnchair macht es ebenso), steht nirgends. Ein Satz in „Gesten“ verhindert, dass ein späterer Agent
  es „korrigiert“ oder beim ersten Gerätetest an der falschen Stelle sucht. Der Prüfpunkt „dort steht Atrium-Gesten“
  deckt es am Gerät bereits ab.
- **R5 (Niedrig) – Ungenaue Begründung zur Lint-Prüfung und toter Fang.** `app/src/main/kotlin/de/axelcypher/atrium/gestures/NotificationPanel.kt:23–34`,
  `docs/plan.md:86`. Lint meldet nichts, weil `PrivateApiDetector` `getMethod` gar nicht prüft (nur `forName`,
  `loadClass`, `getDeclaredMethod`, `getDeclaredField`), nicht wegen des Status `unsupported`; der Kommentar legt einen
  Zusammenhang nahe. Eine fehlende Berechtigung kommt als `InvocationTargetException` (also im ersten `catch`, Log
  „nicht erreichbar“), der Zweig `SecurityException` greift praktisch nicht. Verhalten korrekt (beides `false`), nur
  Kommentar und Log-Text ungenau.
- **R6 (Niedrig) – Gleicher Name in zwei Schichten.** `app/src/main/kotlin/de/axelcypher/atrium/ui/GestureSettings.kt`
  enthält `Gestures`, `gestureSettings` und `GestureHintDialog`, während `core.GestureSettings` eine Klasse ist; die
  Modultabelle in `docs/architecture.md:10` führt `ui.GestureSettings` wie eine Klasse. Beim Lesen von `LauncherScreen`
  (Import `core.GestureSettings`) verwirrend; ein Dateiname wie `ui/GestureSection.kt` und der Eintrag `ui.Gestures`
  wären eindeutig.

## Was für 8.5 fehlt

Keine Punkte offen. Für eine höhere Note: R1 (Modellname aus der Doku nehmen), R4 und R5 (je ein Satz bzw.
Kommentar), R3 (`GestureBridge` testbar machen und testen), R2 vom Auftraggeber bestätigen lassen; die Prüfpunkte am
Gerät abarbeiten.

Anmerkung beim Ablegen: Gerätename entfernt (öffentliches Repo).
