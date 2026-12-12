# Review 02-symbole, Versuch 1

## 1. Gegenstand und Vorgehen

- **Gegenstand:** Schritt `02-symbole`, Commit `78da52f` (Basis `03a0426`).
- **Reviewer:** Claude, high.
- **Gelesen:** `docs/steps/02-symbole.md`, `docs/reviews/README.md` (dazu
  `01-grundgeruest-attempt-1.md` als Vorbild für den Aufbau), `docs/plan.md`, `docs/architecture.md`,
  `docs/design.md` sowie der vollständige Diff `03a0426..78da52f` (Manifest, `LauncherViewModel`,
  `MainActivity`, `icons/AppIcons.kt`, `icons/IconPacks.kt`, `ui/AppMenu.kt`, `ui/LauncherScreen.kt`,
  `core/GlyphFit.kt`, `core/IconPackFilter.kt` samt Tests, Doku, `CHANGELOG.md`). Für die Auslöser des
  Neuladens zusätzlich die Zeilen zu `LauncherApps.Callback` in `apps/InstalledApps.kt` und
  `AppKey` in `core/AppEntry.kt`. Commit-Nachricht geprüft.
- **Gebaut und getestet** im Worktree `/tmp/review-02`:
  `./gradlew --no-daemon lint testDebugUnitTest :core:test :app:assembleDebug` → BUILD SUCCESSFUL,
  Lint „No issues found.“, keine Kotlin-Warnungen. `core`: 36 Tests grün (AppSearchTest 9,
  AppSearchEdgeCaseTest 8, GlyphFitTest 8, IconPackFilterTest 8, MonogramTest 3); `app`:
  `testDebugUnitTest` ohne Quellen.
- **Eigene Tests:** `review-tests/ReviewIconPackFilterTest.kt` (7 Tests: Paket-Rückfall überspringt einen
  kaputten ersten Eintrag; `calendar` vor `item` für dieselbe Komponente; Tab/NBSP am Rand, Leerraum um
  den Schrägstrich, `COMPONENTINFO{`, verschachtelte relative Klasse, Unicode- und `$`-Klassen; weitere
  kaputte Formate (doppelte Klammern, `..Main`, Klasse mit Punkt am Ende, `@drawable/x`, `../x`, `ä_name`);
  20 000 Einträge; `GlyphFit.place` mit 5 000 Zufallsrechtecken: Inhalt bleibt im Feld, mittig, höchstens
  dreifach; `contentBounds` am letzten Pixel). Vorübergehend nach `core/src/test` kopiert, mit
  `:core:test --rerun-tasks` ausgeführt: 7/7 grün (alle übrigen ebenfalls), danach wieder entfernt.
- Kein Gerät und kein Emulator: Zeichnen, Nebenläufigkeit und Compose-Verhalten am Code beurteilt.

## 2. Kriterien und Note

| Kriterium | Gewicht | Note | Begründung (kurz) |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | Stufen Pack → einfarbige Ebene → Vordergrund → ganze Silhouette → Kürzel korrekt; Lock, LruCache, geteilte Deferreds mit Wartezähler, Abbruch vor dem Start und Ladestand sauber; kaputte Packs und Ressourcen fallen auf die nächste Stufe. Kleine Lücken R1–R3 |
| Feature-Vollständigkeit | 20 % | 9.5 | Alle Punkte des Umfangs umgesetzt: `IconPackFilter` in `core`, beide Pack-Aktionen in `<queries>`, `res/xml` und `assets`, Whicons als Konstante, Kalendertag in `onStart`, 40 dp ohne Kachel, leere Fläche beim Laden, Kürzel nur als letzte Stufe |
| Datenschutz & Sicherheit | 15 % | 9.5 | Keine neue Berechtigung, nur Paket-Sichtbarkeit; Drawable-Namen und Präfixe auf `[A-Za-z0-9_]` begrenzt, damit `getIdentifier` nie auf fremde Typen oder Pakete zeigt; Assets-Parser ohne DOCDECL; keine internen Namen, keine Modellnamen |
| Testqualität & Abdeckung | 15 % | 8.0 | Alle geforderten Fälle für `IconPackFilter` plus `GlyphFit` gut getestet; Lader (`AppIcons`) und das Lesen der XML ungetestet (R5) |
| Codequalität & Architektur | 10 % | 9.0 | Reine Logik in `core`, Lader und Pack-Lesen klar getrennt, gezielte Lint-Unterdrückung mit Begründung, gut kommentiert; Buchhaltung der Ladevorgänge steckt im Android-Teil (R5) |
| Dokumentation | 10 % | 9.0 | `architecture.md` (Abschnitt „Symbole“ mit Stufen, Zuordnung, Zwischenspeicher, Laden, Annahmen), `design.md`, `plan.md` und `CHANGELOG.md` knapp und zutreffend; ein falscher Kommentar zur Cache-Größe (R4) |

Gewichtete Rechnung:
0.30 × 9.0 + 0.20 × 9.5 + 0.15 × 9.5 + 0.15 × 8.0 + 0.10 × 9.0 + 0.10 × 9.0
= 2.70 + 1.90 + 1.425 + 1.20 + 0.90 + 0.90 = **9.025 ≈ 9.0**

**Ergebnis: bestanden (9.0 ≥ 8.5).**

## 3. Status früherer Befunde

Erster Versuch, keine früheren Befunde.

## 4. Neue Befunde

Geprüft und in Ordnung (keine Befunde): `ComponentInfo{…}`-Lesen (Groß-/Kleinschreibung, Leerraum,
relative Klassen, `$`-Klassen, jeder andere Aufbau verworfen); erster Eintrag gewinnt je Komponente und je
Paket; kaputte Einträge blockieren weder Komponente noch Paket-Rückfall; `res/xml` vor `assets`, Fehler
mitten in der Datei behalten die gelesenen Einträge; `installed()` und `getResourcesForApplication` ohne
Absturz bei entferntem Pack; Ladevorgang läuft über `scope.async(RENDER)` nie inline unter dem Lock;
Abbruch nur bei null Wartenden, `finally` entfernt und speichert atomar unter dem Lock, Ergebnisse alter
Ladestände landen nicht im Speicher; `IconKey` enthält den Tag nur bei Kalendersymbolen; Ebenen mit
Viertel-Überstand (108/72 dp) und Beschnitt auf `iconMask` wie im System, Ausmessen nach dem Beschnitt,
Neuzeichnen konsistent skaliert, `SRC_IN` weiß; `mutate()` bei Pack- und App-Drawable; Compose:
`produceState` mit Schlüsseln `AppKey`, Größe, `IconSource`, Startwert aus dem Speicher (kein Flackern
beim Zurückscrollen), `IconLook.Ready` vergleicht das Bitmap, gleicher Tag erzeugt dank
`MutableStateFlow`-Gleichheit keinen neuen Wert; Neuladen des Packs auch bei Update des Packs über
`LauncherApps.Callback`; keine neuen Abhängigkeiten. Bewusst verschoben und kein Befund: Datumswechsel bei
dauerhaft sichtbarem Startbildschirm (Schritt 05, in `plan.md` vermerkt), Auswahl eines anderen Packs
(Schritt 08).

**R1 – Niedrig – `app/src/main/kotlin/de/axelcypher/atrium/icons/AppIcons.kt:146-152`, `:115-128`;
`ui/AppMenu.kt:284`.**
Im Ladevorgang wird nur `OutOfMemoryError` abgefangen, `attempt` fängt nur `Exception`. Ein anderer
`Error` aus fremden Ressourcen (z. B. `StackOverflowError` beim Inflaten eines verschachtelten Drawables)
landet im `Deferred`; `load` behandelt nur `CancellationException`, also wirft `await` ihn im
`produceState` der Zeile weiter und beendet den Launcher. Die Vorgabe „nie Absturz“ hängt damit an der
Annahme, dass fremde Packs nur `Exception`s werfen. Vorschlag: im Ladevorgang alle `Throwable` außer
`CancellationException` (bzw. außer `VirtualMachineError` ohne OOM) auf `null` abbilden, oder in `load`
nicht-Abbruch-Fehler fangen und `null` liefern.

**R2 – Niedrig – `app/src/main/kotlin/de/axelcypher/atrium/icons/AppIcons.kt:120-125`, `:93-97`.**
Zwei kleine Lücken in der Buchhaltung: (a) Geht der letzte Wartende, während der Ladevorgang schon
zeichnet (nicht abbrechbar), wird der Eintrag aus `running` entfernt; kommt die Zeile vor dem Ende
zurück (Hin- und Herscrollen), startet ein zweiter Ladevorgang für denselben Schlüssel parallel. Das
widerspricht im Randfall dem Kriterium „nicht mehrfach gleichzeitig“ (das Ergebnis des ersten landet
trotzdem im Speicher, es ist nur doppelte Arbeit). (b) `reload` leert `running`, bricht die alten
Ladevorgänge aber nicht ab; sie belegen die zwei Render-Threads noch mit Arbeit für den alten Ladestand,
deren Ergebnis verworfen wird. Vorschlag: den Eintrag stehen lassen, solange der Ladevorgang schon läuft
(z. B. Merker „begonnen“ im `Running`), und in `reload` die alten Ladevorgänge abbrechen.

**R3 – Niedrig – `app/src/main/kotlin/de/axelcypher/atrium/icons/AppIcons.kt:61`.**
`density` wird einmal beim Bau des `AppIcons` (im ViewModel, überlebt Konfigurationswechsel) gelesen.
Ändert der Nutzer die Anzeigegröße, wird mit der alten Dichte geladen (`getIcon`,
`getDrawableForDensity`), während `sizePx` schon zur neuen passt: Bitmap-Symbole werden unnötig skaliert.
Die Dichte bei jedem Ladevorgang aus den aktuellen Ressourcen lesen oder aus `sizePx` ableiten.

**R4 – Niedrig – `app/src/main/kotlin/de/axelcypher/atrium/icons/AppIcons.kt:256`.**
Kommentar „bei 40 dp sind das Tausende“ stimmt nicht: Bei xxxhdpi sind 40 dp 160 px, also rund 100 KB je
Symbol; ein Achtel von üblichen 256 MB Heap (32 MB) fasst etwa 320 Symbole, bei 420 dpi etwa 750. Für
große App-Listen reicht das noch, der Kommentar sollte aber die tatsächliche Größenordnung nennen (oder
die Grenze an der App-Zahl ausrichten).

**R5 – Niedrig – `app/src/main/kotlin/de/axelcypher/atrium/icons/AppIcons.kt:106-163`,
`icons/IconPacks.kt:82-111`.**
Die heikelsten Teile sind ohne Test: das Teilen, Zählen und Abbrechen der Ladevorgänge samt Ladestand
(Akzeptanzkriterium „nicht mehrfach gleichzeitig“) und das Lesen der `appfilter.xml` (kaputte XML,
`res/xml` vs. `assets`, Akzeptanzkriterium „kein Absturz“). Beides ist nur am Code geprüft. Die
Buchhaltung ließe sich ohne Android-Typen nach `core` ziehen (generischer geteilter Lader mit
Schlüssel, Wartezähler und Ladestand, testbar mit `kotlinx-coroutines-test`), `readEntries` mit einem
JVM-Pull-Parser testen. Die Schritt-Datei verlangt nur `IconPackFilter`-Tests, daher nur Niedrig.

## 5. Was für 8.5 fehlt

Keine Punkte offen. Empfohlen für einen späteren Schritt (nicht nötig für die Abnahme): R1 und R2
beheben, R5 mit dem Umbau des Laders angehen (Schritt 05 nutzt denselben Lader), R3 und R4 nebenbei.
