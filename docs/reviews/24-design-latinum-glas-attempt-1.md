# Review 24-design-latinum-glas, Versuch 1

- **Gegenstand:** Schritt `24-design-latinum-glas` (Design „Latinum Glas“: kompakte Größen, Startseite ~75 %,
  App-Symbol A1), Commit `b7c7c2f` (Diff gegen `10108b9`, 53 Dateien)
- **Reviewer:** unabhängiger Review-Agent, Reasoning high
- **Datum:** 2026-12-12
- **Ergebnis:** **7.98 – bestanden** (Schwelle 7; für 8.5 fehlen die Punkte unten, R1 sollte als sichtbarer Fehler
  trotzdem behoben werden)

## Vorgehen

- Gelesen: `CLAUDE.md`, `docs/reviews/README.md`, `docs/steps/24-design-latinum-glas.md`, der ganze Diff dateiweise
  (alle 19 Kotlin-Dateien in `ui/`, Ressourcen, Skript, Test, `docs/design.md`, `docs/plan.md`), dazu im Zusammenhang
  `LauncherScreen` (Ebenen, `rememberMenuBlur`, `underPicker`, `HomeMenu`), `AppPopup` (Messung des Popups),
  `SettingsPage` (Reihenfolge, `CheckRow` für „Wie in der Kalender-App“), `core.BackdropWay`, die betroffenen Stellen
  in `docs/architecture.md` und `CHANGELOG.md`.
- Soll: Mockups `Atrium-01` bis `Atrium-11` (alle elf angesehen), `designsystem/groessen.md` (Abschnitt Android), für
  Einzelwerte gezielt `atrium/gen/atrium.py` (Popup-Menü), App-Symbol gegen `app-icons/svg/atrium-symbol.svg`.
- Gebaut und getestet: `./gradlew --no-daemon -q testDebugUnitTest` (mit `flock`): grün, 98 Tests in `app`, 0 Fehler.
  Lint, `:core:test` und `assembleDebug` nicht selbst ausgeführt (Vorgabe: nur `testDebugUnitTest`).
- Nicht am Gerät geprüft (kein Gerät): Aussehen, Unschärfe-Wege, TalkBack, große Schrift. Die Befunde zu Maßen und
  Kürzungen sind aus dem Code und den Mess-Regeln von Compose (`Row`-Gewichte, `IntrinsicSize.Max` des
  `DropdownMenu`) abgeleitet; eigene Review-Tests gibt es nicht (das Modul `app` hat weder Robolectric noch
  Compose-UI-Tests).

## Kriterien und gewichtete Rechnung

| Kriterium | Gewicht | Note | Begründung |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 8.0 | Verhalten unverändert: alle Klicks, Langdruck, Untermenüs („In Ordner …“, „Bereich …“ mit Haken), Ziehen, Ordner, Bestätigungen (Löschen eines Bereichs, Wiederherstellen), Feldfehler und Fokus im Namensdialog sind 1:1 übernommen; Rollen (Button, RadioButton, Checkbox, Switch, Tab), `contentDescription` („aktuell“, „Leeren“, Schrittknöpfe), `stateDescription`, Live-Regionen und Überschriften bleiben. `pageVeil` richtig: dicht bei `SYSTEM`/`OWN`, sonst Blatt; alle Seiten zählen als `covered`, die Unschärfe läuft also. `underPicker` blendet App-Menü, Einstellungsseite und offenen Ordner unter der Symbolauswahl aus. Abzug: Text in Menüeinträgen mit Pfeil oder Haken wird im Popup (feste Breite 240) auf die halbe Restbreite gekürzt (R1); feste Zeilenhöhen mit zwei Zeilen schneiden bei großer Schrift ab (R5); Tippflächen 40 statt 48 (R6). |
| Feature-Vollständigkeit | 20 % | 9.0 | Alle Punkte der Schritt-Datei umgesetzt und mit den Mockups deckungsgleich: Startseite (18/64/16, Uhr 20/26/27, Schnellzugriffe 40/26/12/20/22, Dock 52/40/12/20, Kalender 12/17/26/40/22/14, „+“ 18, Ecken 12, „Platz wählen“), App-Menü (44/11, Kopf 48/15/32, A–Z 32/13, Leiste 48/22/11, Zeilen 48/28/15, Suche 48/12/15 mit Lupe, Karte 40), Menüs mit Liniensymbolen und Rot nur bei „Deinstallieren“/„Löschen“, Dialoge, Seiten, Ordner (20, 20/600), Schalter, runde Zahlknöpfe, App-Symbol A1 (Pfade identisch mit `atrium-symbol.svg`, `#0C0C0C`, `monochrome`). Keine Material-Dialoge, -Schalter oder `DropdownMenuItem` mehr, kein Violett, keine Farbe außerhalb von `AtriumColors`. Die Reiter der Symbolauswahl folgen dem Mockup (`AtriumTabs`) statt der Schritt-Datei (`AtriumSegment`), richtig, aber nicht nachgetragen (R4). Einige Maße stehen als Zahl im Code statt als Token (R8). |
| Datenschutz & Sicherheit | 15 % | 8.0 | Keine neuen Berechtigungen, keine Daten, keine Modellnamen, keine Adressen. Aber ein Vorname des Auftraggebers steht im Code des öffentlichen Repos (R2), bisher kam er dort nirgends vor. |
| Testqualität & Abdeckung | 15 % | 7.5 | Bestehende Tests grün, `IconSizesTest` auf 40/52 nachgezogen (Symbole weiter nur verkleinert). Die neuen Bausteine und Entscheidungen (Abbildung Weg → Schleier in `pageVeil`, Messung von `AtriumMenuItem`) sind ungetestet; `pageVeil` ließe sich als reine Funktion über `BackdropWay` testen, R1 wäre mit einem Mess-Test aufgefallen (R7). |
| Codequalität & Architektur | 10 % | 8.0 | Saubere, gut dokumentierte Bausteine in `Components.kt`, Tokens in `Theme.kt`, Startseiten-Maße als benannte Konstanten, Liniensymbole aus einem Skript. Abzug: ungenutzter Code (`AtriumSegment`, `Gap`), doppelte Tokens (`Small13` = `Secondary`, `RailSelected` = `Selected`, `AreaDivider` = `Divider`, `LetterOff` = `TextFaint`), Zahlen statt Tokens (R8), Skript schreibt unter Windows CRLF (R9). |
| Dokumentation | 10 % | 6.5 | `docs/design.md` gründlich neu und weitgehend richtig. Aber: Widersprüche zum Code (Segment statt Reiter, Schalter bei „Wie in der Kalender-App“, `AtriumTabs` fehlt in der Bausteintabelle; R4), `docs/architecture.md` nicht nachgezogen (neue Dateien fehlen, alte Maße und „fast deckend“ stehen noch; R3), `CHANGELOG.md` ohne Eintrag (R10). |

Gewichtete Rechnung: 0.30 × 8.0 + 0.20 × 9.0 + 0.15 × 8.0 + 0.15 × 7.5 + 0.10 × 8.0 + 0.10 × 6.5
= 2.40 + 1.80 + 1.20 + 1.125 + 0.80 + 0.65 = **7.975 ≈ 7.98**

## Status früherer Befunde

Erster Versuch dieses Schritts, keine früheren Befunde.

## Neue Befunde

| Kennung | Schweregrad | Ort | Befund |
|---|---|---|---|
| R1 | Mittel | `app/src/main/kotlin/de/axelcypher/atrium/ui/Components.kt:193`, `:200` | In `AtriumMenuItem` tragen der Text (`weight(1f, fill = false)`) und der `Spacer(weight(1f))` dasselbe Gewicht: Compose teilt die Restbreite hälftig, der Text darf also höchstens die halbe Restbreite nutzen, auch wenn daneben Platz frei ist. Im Popup einer App ist die Breite fest 240 (`AppPopup.kt:64`, gemessen mit `Constraints(width, width, …)` in `:181`): 240 − 32 Rand − 20 Symbol − 3 × 12 Abstand − 16 Pfeil = 136, der Text bekommt 68 dp. „In Ordner …“ (`AppMenu.kt:510`) braucht bei 15 sp etwa 75 dp und wird damit zu „In Ordne…“ gekürzt, „Bereich …“ (`:529`) bei etwas größerer Systemschrift ebenso; in den Untermenüs wird der Name des aktuellen Bereichs bzw. Ordners (mit Haken) schon ab rund 8 Zeichen gekürzt. Im Mockup 05 und 07 stehen alle Einträge voll. In den übrigen Menüs (`DropdownMenu` mit `IntrinsicSize.Max`) wird das Menü stattdessen um die Textbreite breiter. Behebung: Text `Modifier.weight(1f)` (mit `fill`), `Spacer` weglassen. Bedienungshilfen lesen den vollen Text, Funktion bleibt; sichtbar ist es ein Fehler in der wichtigsten Ansicht. |
| R2 | Mittel | `app/src/main/kotlin/de/axelcypher/atrium/ui/Theme.kt:25` | Der KDoc nennt den Vornamen des Auftraggebers („(… 12.12.2026)“). `CLAUDE.md` verbietet im öffentlichen Repo Nutzernamen; im Repo stand bisher überall „Auftraggeber“ (vor dem Schritt kein Treffer für den Namen). Ersetzen durch „Entscheidung des Auftraggebers vom 12.12.2026“. |
| R3 | Mittel | `docs/architecture.md:10`, `:228`, `:377`, `:924-925`, `:1121`, `:1395` | Die Schritt-Datei verlangt, `docs/architecture.md` dort nachzuziehen, wo Bausteine und Dateien neu sind; der Diff ändert die Datei nicht. Es fehlen `ui.Components` (Bausteine), `ui.Theme` mit `AtriumSize`/`AtriumType` in der Modultabelle und `tools/lucide/build_ui_icons.py` mit `res/drawable/lu_*` (Abschnitt „Lucide“). Veraltet sind: Dock 44 dp und Schnellzugriffe 32 dp (`:228`, jetzt 40/26), Listen 16 dp über dem Dock (`:377`, jetzt 14), Zeilen der Bereiche 56 dp (`:924-925`, jetzt 48), „Einstellungsseite … immer auf einer fast deckenden Fläche“ (`:1121`, jetzt `pageVeil`, dicht 72 % bei Unschärfe), Symbol-Auswahl „40 dp über dem Namen“ (`:1395`, jetzt 44). |
| R4 | Niedrig | `docs/design.md:108`, `:278`, `:284`; `docs/steps/24-design-latinum-glas.md:18`, `:42` | Doku widerspricht dem Code: Die Symbolauswahl nutzt `AtriumTabs` (einzelne Reiter ohne Rand, wie Mockup 09), die Doku nennt `AtriumSegment`; `AtriumTabs` fehlt in der Bausteintabelle. „Wie in der Kalender-App“ ist eine Haken-Zeile (`CheckRow`, `SettingsPage.kt`, wie Mockup 08), die Doku nennt `AtriumSwitch`. Die Abweichung von der Schritt-Datei (Segment → Reiter) ist richtig, aber nicht als Nachtrag vermerkt. |
| R5 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt:411`, `:419`; `ui/AreaSettings.kt:58`, `:230` | Feste Höhen mit zwei Textzeilen: Das Namensfeld der Dialoge ist fest 48 hoch und trägt jetzt Beschriftung 12 und Text 15 übereinander (bei Schriftgröße 1.0 etwa 37 dp, ab etwa 1.3 abgeschnitten); die Zeile „Geschäftlich / Arbeitsprofil“ in den Einstellungen ist fest 48 (vorher 56; 21 + 18 Zeilenhöhe, ab etwa 1.3 abgeschnitten). Ebenso die A–Z-Zeilen fest 32 bei 13 sp (vom Designsystem gewollt, bei sehr großer Schrift aber knapp). Mit `heightIn(min = …)` statt `height` blieben die Maße bei normaler Schrift gleich; beim Ziehen der Bereiche hängt die Rechnung an der festen Höhe, dort mindestens die Grenze dokumentieren. |
| R6 | Niedrig | `ui/Components.kt:71`, `ui/SettingsPage.kt:387`, `ui/NowPlayingCard.kt:126`, `ui/AppMenu.kt:434` | Knöpfe, Zahlknöpfe „−/+“, Abspielen/Pause und „✕“ im Suchfeld haben jetzt eine Tippfläche von 40 × 40 (vorher 48, 48, 44 und Materials 48). Das Designsystem sagt „40 hoch (Touchfläche 48 über Abstand)“; in Compose vergrößert ein Abstand die Tippfläche aber nicht. Entweder die Tippfläche ohne Änderung des Aussehens auf 48 erweitern (eigener Modifier, der die Eingabe über die Kante annimmt) oder die bewusste Abweichung von den 48 dp der Android-Richtlinie in `docs/design.md` festhalten. |
| R7 | Niedrig | `ui/Components.kt` (`pageVeil`, `AtriumMenuItem`) | Keine Tests für die neuen Bausteine. Die Wahl des Schleiers je `BackdropWay` ließe sich als reine Funktion (z. B. `pageVeilColor(way)`) neben `pageVeil` in `app/src/test` prüfen; R1 hätte ein Mess-Test gezeigt (bräuchte Compose-UI-Tests, sonst wie 01 R7 als offen führen). |
| R8 | Niedrig | `ui/Components.kt:208`, `:212`, `:245-260`; `ui/MenuLayouts.kt` (`AREA_TILE`, `CHEVRON_SIZE`, `RAIL_MONOGRAM`, Leiste 72); `ui/NowPlayingCard.kt:150` | Das Akzeptanzkriterium „keine eigenen Größen außerhalb von `AtriumSize`/`AtriumType` bzw. der Startseiten-Konstanten“ ist fast, aber nicht ganz erfüllt: Pfeil 16, Haken 18 (= `IconInButton`/`Checkbox`), Knopf und Versatz des Schalters (18, 12, 22, 7), „♪“ 18 sp und die Maße des App-Menüs stehen als Zahlen bzw. eigene Konstanten. `docs/design.md` erlaubt eigene Konstanten des App-Menüs; für die Bausteine selbst fehlen Tokens. Dazu doppelte Tokens (`Small13`/`Secondary`, `RailSelected`/`Selected`, `AreaDivider`/`Divider`, `LetterOff`/`TextFaint`) und ungenutzter Code (`AtriumSegment` `:283`, `Gap` `:336`). KDoc von `AtriumMenu` (`:134`) nennt „4 innen oben und unten“, Material setzt 8. |
| R9 | Niedrig | `tools/lucide/build_ui_icons.py:31` | `write_text` ohne `newline="\n"`: Unter Windows (Rechner des Auftraggebers) schreibt das Skript CRLF, die eingecheckten Dateien haben LF, jeder Lauf ändert dann alle 26 Dateien (wie 22 R6 bei `build_lucide.py`). |
| R10 | Niedrig | `CHANGELOG.md:6` | `## [Unreleased]` ist leer; das neue Aussehen, die kompakte Startseite und das neue App-Symbol sind für Nutzer sichtbar und gehören in den nächsten Release-Text. |

Befunde mit Funktions- oder Sicherheitsrisiko: keine im engeren Sinn. R1 ist ein sichtbarer Fehler in der
meistgenutzten Ansicht und sollte trotz bestandener Prüfung behoben werden, R2 ist eine Regel des Repos.

## Was für 8.5 fehlt

- R1 beheben (Text im Menüeintrag mit vollem Gewicht, ohne zweiten gewichteten `Spacer`).
- R2 (Name aus `Theme.kt`) und R3 (`docs/architecture.md`: neue Dateien eintragen, veraltete Maße und „fast deckend“
  richtigstellen), R4 (Doku an Reiter und Haken-Zeile angleichen, `AtriumTabs` in die Tabelle, Nachtrag in der
  Schritt-Datei).
- Dazu einzeln wenig, zusammen spürbar: R5 (`heightIn` statt fester Höhe im Namensfeld und bei „Geschäftlich“), R6
  (Tippflächen 48 oder dokumentierte Abweichung), R7 (`pageVeil` als reine Funktion mit Test), R8 bis R10.
