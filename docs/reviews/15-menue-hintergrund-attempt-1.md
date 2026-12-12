# Review 15-menue-hintergrund, Versuch 1

## Gegenstand und Vorgehen

- **Gegenstand:** Schritt `15-menue-hintergrund` („Hintergrund des App-Menüs“), Commit `870a50b` auf Branch `step-15`
  (Worktree `/tmp/atrium-15`).
- **Reviewer:** Claude, high.
- **Gelesen:** `docs/steps/15-menue-hintergrund.md` (Maßstab), `CLAUDE.md`, `docs/reviews/README.md`, der Diff
  `870a50b~1..870a50b` (21 Dateien) und die dort geänderten Doku-Stellen (`docs/architecture.md`, `docs/design.md`,
  `docs/plan.md`, `CHANGELOG.md`). Ganz bzw. in Teilen gelesen, weil der Diff allein nicht reichte: der Aufbau der Ebenen in
  `ui/LauncherScreen.kt` (Z. 194–300, `HomeSurface`), `NumberRow`/`StepButton` in `ui/SettingsPage.kt`, `goHome`/`launch`
  im `LauncherViewModel`, Lebenszyklus in `MainActivity` und der Activity-Eintrag im Manifest (`configChanges`).
- **Abgleich mit der Android-Doku und AOSP:** source.android.com „Window blurs“ (Unschärfe des Fensterhintergrunds vs.
  „blur behind“, durchscheinendes Fenster nötig, Richtwert höchstens etwa 150 px), Javadoc von
  `WindowManager.isCrossWindowBlurEnabled` (auch false ohne GPU-Unterstützung, bei Multimedia-Tunneling oder „minimal post
  processing“), AOSP-Commit zu `Window#setBackgroundBlurRadius` (`DecorView` setzt den Radius nur bei
  `mWindow.isTranslucent()`), AOSP-Änderung an `ActivityRecord` (`mOccludesParent` ist auch bei `windowShowWallpaper` wahr;
  vorher über `hasWallpaper` in `Task`). Der Hinweis auf Kvaesitso stimmt (`window.setBackgroundBlurRadius` und
  `windowIsTranslucent` im Theme, per Code-Suche geprüft).
- **Gebaut und getestet:** `./gradlew --no-daemon -q lint testDebugUnitTest :core:test :app:assembleDebug` → `rc=0`, keine
  Warnungen (Log nur mit den JVM-Hinweisen).
- **Review-Tests** (unter `review-tests/`, vorübergehend in die Test-Quellordner kopiert, ausgeführt, grün, wieder entfernt):
  - `review-tests/core/MenuBackdropReviewTest.kt` → gehört nach `core/src/test/kotlin/de/axelcypher/atrium/core/`
    (5 Tests: „+“/„−“ trifft jeden Schritt und hält an den Grenzen, geschlossen immer 0 für alle Werte und Dichten,
    Radius steigt beim Einblenden monoton, Pixelwerte bei üblichen Dichten, belegt R2).
  - `review-tests/app/BackdropScrimReviewTest.kt` → gehört nach `app/src/test/kotlin/de/axelcypher/atrium/ui/`
    (2 Tests: `scrimColor()` ist `#8C383838` beim Standard, Farbe und gerundeter Alpha-Wert für alle Schritte).
- Kein Gerät, kein Emulator: Sichtbarkeit, Animationen und Unschärfe selbst sind nur am Code und an der Doku geprüft.

## Ergebnis der Prüfpunkte aus dem Auftrag

- **Weg (`setBackgroundBlurRadius` + `windowIsTranslucent`):** geeignet. Die Unschärfe des Fensterhintergrunds verwischt,
  was unter dem Fenster liegt, in dessen Grenzen; bei Atrium (Vollbild, `windowShowWallpaper`) ist das das Fenster des
  Hintergrundbilds. `DecorView` setzt den Radius nur, wenn `windowIsTranslucent` gesetzt ist; das Attribut ist also nötig.
  „Blur behind“ ginge über `setAttributes` an den Fenster-Manager; die Begründung in `docs/architecture.md` stimmt.
  **Aber:** Atriums eigener Inhalt wird dadurch nicht verwischt, auch nicht die Startseite unter den Ebenen (R1).
- **Nebenwirkungen von `windowIsTranslucent`:** In AOSP zählt eine Activity mit `windowShowWallpaper` für Sichtbarkeit und
  Verdecken als deckend (`ActivityRecord.mOccludesParent`, älter `hasWallpaper` in `Task`). Die App dahinter bleibt also
  unsichtbar und wird gestoppt; Atrium selbst wird wie bisher gestoppt. Ausrichtung: keine feste gesetzt, `configChanges`
  enthält `orientation|screenSize|density`, beim Drehen kein Neuaufbau. Kein Startfenster bei durchscheinenden Activities:
  als Annahme mit Prüfpunkt 6 benannt. Animationen beim Wechsel App ↔ Startbildschirm und Verhalten auf One UI (eigene
  Änderungen am Fenster-Manager) lassen sich ohne Gerät nicht belegen; Prüfpunkte 4–6 decken das ab, mit Rückweg.
- **Animation und 0 nach dem Schließen:** `Animatable` mit derselben Feder wie `fadeIn`/`fadeOut` (Standard
  `spring(StiffnessMediumLow)`), `snapshotFlow` setzt nur geänderte ganze Pixel; am Ende landet die Feder genau auf 0 →
  `setBackgroundBlurRadius(0)` (`DecorView` entfernt dann die Blur-Fläche). Home-Taste (`onNewIntent` → `goHome`), Zurück und
  Start einer App (`launch` → `goHome`) schließen die Ebenen und damit die Unschärfe. Wird Atrium mitten in der Animation
  gestoppt, pausiert die Feder (Frame-Clock der Composition) und läuft beim nächsten `onStart` zu Ende; das Fenster ist
  in der Zeit unsichtbar. Drehen: kein Neuaufbau (s. o.); Neuaufbau (z. B. Sprache): neues Fenster beginnt bei 0 und
  bekommt sofort den Wert zum Zustand. Korrekt.
- **Grenzen, Schritte, Standard, Speichern:** korrekt und gut getestet (`MenuBackdrop`, `MenuBackdropCodec`); Schreiben erst
  nach dem Lesen, unlesbare Werte je Wert Standard, Datei von der Sicherung ausgenommen.
- **Einstellungszeilen und Bedienungshilfen:** wie gefordert („−“/„+“ mit Schritt, an den Grenzen aus, Name und Wert mit
  Einheit vorgelesen, „Standard“ als Knopf mit Aktionsnamen, beim Standard deaktiviert, Hinweis bei ausgeschalteter
  Unschärfe über `addCrossWindowBlurEnabledListener`). Die Kalender-Zahlen ändern sich weiter um 1 (`IntRange.step`).
- **Alle Ebenen nutzen dieselbe Fläche:** ja, App-Menü, „Versteckte Apps“, Einstellungen und „App wählen …“ zeichnen
  `LocalMenuScrim`; `AtriumColors.MenuScrim` ist entfernt, ein übersehener Aufruf würde nicht kompilieren. Startmenü und
  Menü eines Platzes bleiben unverändert.

## Kriterien und Noten

| Kriterium | Gewicht | Note | Begründung |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 7.5 | Weg, Theme, Animation, Lebenszyklus und Speichern stimmen; aber die Startseite bleibt unter den Ebenen scharf und scheint mit der helleren Fläche stärker durch als vorher (R1), Radius ohne Obergrenze (R2) |
| Feature-Vollständigkeit | 20 % | 9.0 | Alle fünf Punkte des Umfangs umgesetzt; das Ziel (Kontrast wie das Benachrichtigungsfeld) wegen R1 nur teilweise erreicht |
| Datenschutz & Sicherheit | 15 % | 9.5 | Keine neue Berechtigung, nichts geloggt, Werte von der System-Sicherung ausgenommen |
| Testqualität & Abdeckung | 15 % | 8.0 | `MenuBackdrop` und Codec gründlich; `scrimColor`, Schrittlogik der Zeilen, `setMenuBackdrop` und die Compose-Verdrahtung ohne Tests (R4, wie 01 R7) |
| Codequalität & Architektur | 10 % | 9.0 | Logik in `core`, kleine klar dokumentierte Composables, `NumberRow` sauber verallgemeinert |
| Dokumentation | 10 % | 8.5 | Ausführlich, belegt, mit Prüfpunkten und Rückweg; es fehlen die Startseite unter den Ebenen (R1), der 150-px-Richtwert (R2) und Geräte ohne Unterstützung (R3) |

**Rechnung:** 0.30 × 7.5 + 0.20 × 9.0 + 0.15 × 9.5 + 0.15 × 8.0 + 0.10 × 9.0 + 0.10 × 8.5
= 2.25 + 1.80 + 1.425 + 1.20 + 0.90 + 0.85 = **8.425 → 8.4**

**Ergebnis: nicht bestanden** (unter 8.5).

## Status früherer Befunde

Erster Versuch, entfällt.

## Befunde

### R1 – Mittel: Die Startseite bleibt unter App-Menü, Einstellungen, „Versteckte Apps“ und „App wählen …“ scharf

- **Ort:** `app/src/main/kotlin/de/axelcypher/atrium/ui/LauncherScreen.kt:200` (`WindowBlur`) und `:211`
  (`HomeSurface`/`HomeScreen` werden unter den Ebenen weiter gezeichnet); `ui/Backdrop.kt:50–60`;
  `docs/architecture.md:485 ff.`, `docs/design.md:10`.
- **Begründung:** `Window.setBackgroundBlurRadius` verwischt nur, was *unter* dem Fenster liegt, also das Hintergrundbild.
  Uhr, Datum (Tag 88 sp fett), Kalender-Listen, Plätze und Dock zeichnet Atrium im eigenen Fenster; sie liegen unverwischt
  unter der Fläche und scheinen mit 45 % durch, gestochen scharf auf jetzt glattem, verwischtem Grund. Mit der helleren
  Fläche wird das stärker als vorher: weißer Text (`#F2F2F2`) unter der Fläche ergibt jetzt etwa `#8C8C8C` statt `#6D6D6D`
  bei Schwarz 55 %. Er liegt damit direkt hinter den App-Namen und Symbolen. Der Auftrag ist „zu wenig Kontrast zum
  Hintergrund“, und das Vorbild für den Standard ist das Benachrichtigungsfeld von One UI, das *alles* darunter verwischt,
  auch den Launcher. Das Akzeptanzkriterium „Hintergrundbild stark verwischt“ ist wörtlich erfüllt, das Ziel aber nur zum
  Teil. Die Doku erwähnt das nicht, und kein Prüfpunkt deckt es ab.
- **Vorschlag:** Die Startseite unter den vier Ebenen mit demselben Fortschritt mitverwischen: `Modifier.blur(...)` auf dem
  Inhalt von `HomeSurface`, ab API 31 über `RenderEffect`, also ab minSdk 33 immer verfügbar. Der Radius kommt aus
  `MenuBackdrop` und dem Fortschritt aus `WindowBlur`, die Feder sollte man dafür nach oben heben. Das passt zum Vorbild
  und wirkt auch, wenn Unschärfe zwischen Fenstern am Gerät aus ist. Alternative: die Startseite beim Öffnen ausblenden
  (`graphicsLayer { alpha = 1 - progress }`), wie Launcher üblicherweise unter der App-Übersicht. Die Wahl gehört in
  `docs/design.md`/`docs/plan.md`, dazu ein Prüfpunkt (1) „Startseite unter dem Menü nicht scharf“ in
  `docs/architecture.md`.

### R2 – Niedrig: Radius in Pixeln ohne Obergrenze, über dem Richtwert der Android-Doku

- **Ort:** `core/src/main/kotlin/de/axelcypher/atrium/core/MenuBackdrop.kt:34–36`; `docs/architecture.md:499`.
- **Begründung:** source.android.com („Window blurs“) rät von Radien über 150 px ab, weil die GPU-Last deutlich steigt.
  Schon der Standard 48 dp ergibt bei Dichte 3.5 (WQHD+) 168 px. Der Höchstwert 64 dp liegt bei 2.8125 (FHD+ 450 dpi) bei
  180 px und bei 3.5 bei 224 px (Review-Test `Pixelwerte bei ueblichen Dichten …`). Die Doku begründet, warum das Setzen je
  Frame billig ist. Die Kosten der Unschärfe selbst bei großen Radien nennt sie nicht.
- **Vorschlag:** In `blurRadiusPx` auf eine Konstante (z. B. 150 px) kappen und das testen. Wenn bewusst nicht gekappt
  wird, das in `docs/architecture.md` begründen. Prüfpunkt (7) ausdrücklich mit dem Höchstwert 64 dp durchführen.

### R3 – Niedrig: Geräte ohne Unschärfe zwischen Fenstern sind nicht beschrieben, der Hinweis passt dort nicht

- **Ort:** `app/src/main/res/values/strings.xml:54`, `ui/SettingsPage.kt` (`BackdropRows`), `docs/architecture.md:522`.
- **Begründung:** `isCrossWindowBlurEnabled` ist laut Javadoc auch false, wenn das Gerät die Unschärfe gar nicht
  unterstützt (GPU) oder Multimedia-Tunneling bzw. „minimal post processing“ läuft. Dann steht dauerhaft „Am Gerät gerade
  ausgeschaltet (Energiesparmodus oder Bedienungshilfen)“, was dort nicht stimmt. Den Text gibt die Schritt-Datei vor, die
  Doku nennt den Fall aber nicht. Er ist für den Auftraggeber wichtig: Unterstützt sein One-UI-Gerät die AOSP-Unschärfe
  nicht, bleibt nur die Fläche, und die ist mit `#383838` 55 % *heller* als das bisherige Schwarz 55 %. Der Kontrast wäre
  dann schlechter als vor dem Schritt.
- **Vorschlag:** In `docs/architecture.md` den Fall „vom Gerät nicht unterstützt“ nennen und einen Prüfpunkt (0) ergänzen:
  `isCrossWindowBlurEnabled` ist am Gerät des Auftraggebers ohne Energiesparmodus true. Einen allgemeineren Hinweistext
  beim Auftraggeber anfragen (etwa „… oder vom Gerät nicht unterstützt“). Mit R1 als Mitverwischen der Startseite in der App
  wäre die Lage auf solchen Geräten ohnehin besser.

### R4 – Niedrig: Teile ohne Tests (wie 01 R7)

- **Ort:** `ui/Backdrop.kt:31` (`scrimColor`), `ui/SettingsPage.kt:324/333` (Schritt `value ± range.step`),
  `LauncherViewModel.kt:568` (`setMenuBackdrop`: nichts vor dem Lesen, kein doppeltes Schreiben), `WindowBlur` und
  `rememberCrossWindowBlur`.
- **Begründung:** Die Farbe der Fläche ist Teil des Akzeptanzkriteriums (`#383838` 55 %) und wird nirgends geprüft. Die
  Schrittlogik der Zeilen steckt in Compose. Der Rest ist Android-Klebstoff wie in früheren Schritten.
- **Vorschlag:** `review-tests/app/BackdropScrimReviewTest.kt` übernehmen. Die Schrittlogik als reine Funktion
  herausziehen (z. B. `MenuBackdrop.stepBlur(+1/−1)`) oder `review-tests/core/MenuBackdropReviewTest.kt` übernehmen, der sie
  über `copy` nachbildet. `setMenuBackdrop` bleibt offen wie 01 R7.

## Was für 8.5 fehlt

- **R1 beheben:** die Startseite unter den vier Ebenen mitverwischen (oder ausblenden), mit derselben Animation; Entscheidung
  und Prüfpunkt in der Doku.
- R2 und R3 in `docs/architecture.md` aufnehmen (Obergrenze oder Begründung, Fall „nicht unterstützt“ mit Prüfpunkt).
- Die Review-Tests in die regulären Test-Suites übernehmen (R4).
