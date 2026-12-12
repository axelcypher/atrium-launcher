# Review 08-einstellungen, Versuch 1

## Gegenstand

- Schritt `08-einstellungen` (Einstellungen und Kalender-Optionen), Commit `3762d2f` (Basis `63b4e2c`, Diff
  `63b4e2c..3762d2f`). Der Commit davor (Schritt 12, Startseite) ist nicht Gegenstand dieses Reviews.
- Reviewer: Claude, high.
- Vorgehen: `CLAUDE.md`, `docs/reviews/README.md`, Schritt-Datei und der ganze Diff gelesen (`core`: `Agenda`,
  `AgendaOptions`, `CalendarChoice` mit Tests; `app`: `CalendarReader`, `CalendarSource`, `CalendarSettingsStore` mit
  `CalendarSettingsCodec` und Test, `LauncherViewModel`, `MainActivity`, `LauncherScreen`, `SettingsPage`, Strings,
  `data_extraction_rules.xml`), dazu die geänderten Abschnitte von `docs/architecture.md` („Einstellungen“, „Kalender“,
  „App-Menü“ → „Wahl und Speicherung“, „Berechtigungen“), `docs/design.md`, `docs/plan.md` und `CHANGELOG.md`. Aus dem
  übrigen Code nur, was der Diff allein nicht beurteilbar machte: `rememberPullToClose` (`AppMenu.kt`),
  `blockTouchesBelow` (`LauncherScreen.kt`), Aufbau von `HiddenApps`, `AgendaPlacement` (Verhalten bei vielen Zeilen),
  `HomeAgenda` (leere Liste), Berechtigungsablauf und Lebenszyklus in `MainActivity`, `Theme.kt` (Farben der Doku).
  Gebaut und geprüft mit `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` (Exit 0, Lint „No issues
  found“; neue Tests: `AgendaOptionsTest` 12, `CalendarChoiceTest` 8, `CalendarSettingsCodecTest` 10, alle grün).
  Gebaute APK mit `aapt2 dump permissions` geprüft: keine neue `uses-permission` aus diesem Schritt, **kein
  `INTERNET`**. Eigene Tests unter `review-tests/` geschrieben und vorübergehend in `core/src/test` bzw. `app/src/test`
  ausgeführt (danach wieder entfernt), alle 13 grün. Kein Gerät, kein Emulator: Oberfläche, Bedienungshilfen und
  Abfragen an den Kalender am Code beurteilt.

## Kriterien

| Kriterium | Gewicht | Note | Gewichtet |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | 2.70 |
| Feature-Vollständigkeit | 20 % | 9.5 | 1.90 |
| Datenschutz & Sicherheit | 15 % | 9.5 | 1.425 |
| Testqualität & Abdeckung | 15 % | 8.5 | 1.275 |
| Codequalität & Architektur | 10 % | 9.0 | 0.90 |
| Dokumentation | 10 % | 9.0 | 0.90 |
| **Gesamt** | | | **9.10** |

Rechnung: 0.3 × 9.0 + 0.2 × 9.5 + 0.15 × 9.5 + 0.15 × 8.5 + 0.1 × 9.0 + 0.1 × 9.0 = 9.10 → **bestanden**.

Begründung in Kürze:

- **Korrektheit:** Ohne eigene Auswahl ist das Verhalten wie vorher: `VISIBLE = 1`, Fenster `today − 1` bis
  `today + days + 1` mit `days = 7` (gleich dem alten `Agenda.DAYS + 1L`), 3/5 über `AgendaOptions.DEFAULT`; der
  Standardparameter von `Agenda.of` hält die bisherigen Aufrufe und Tests unverändert. Die Auswahl-Abfrage setzt
  `CALENDAR_ID IN (…)` nur aus `Set<Long>` zusammen (keine Einschleusung möglich), die leere Menge liefert ohne Abfrage
  nichts; die Verkettung `which AND (STATUS …) AND (SELF_ATTENDEE_STATUS …)` ist richtig geklammert. Das Lesefenster
  folgt dem Zeitraum. Änderungen wirken sofort: Höchstzahlen rechnet `agenda` aus den vorhandenen Terminen neu
  (`combine` mit den Einstellungen), Zeitraum und Auswahl lösen über den `CONFLATED`-Kanal ein neues Lesen aus; ein
  gerade laufendes Lesen mit alten Werten wird danach überschrieben, ein kürzerer Zeitraum stimmt schon vor dem neuen
  Lesen (Obermenge, Review-Test). Vor dem Laden der gespeicherten Werte ändert das ViewModel nichts und liest keine
  Termine (`filterNotNull().first()`), so überschreibt kein früher Klick die gespeicherten Werte. Die Kalenderliste wird
  nur bei offener Seite gelesen (beim Öffnen, in `onStart`, bei Meldungen der `CalendarSource`), ein nach dem Schließen
  fertiges Lesen wird verworfen; Schließen und Verwerfen laufen beide auf dem Main-Thread, ohne Wettlauf. Ebene: Zurück
  (`BackHandler` über `anyOpen`), Home (`onNewIntent` → `goHome` → `closeSettings`), Ziehen am Listenanfang
  (`rememberPullToClose`) und `blockTouchesBelow` wie bei „Versteckte Apps“; Startmenü und Menü eines Platzes öffnen sich
  bei offener Seite nicht, die Startseite ist `covered`. Die Layout-Auswahl im Startmenü ist samt `choosingLayout`,
  zweitem `BackHandler` und String vollständig entfernt. Abzüge: R2 (Sprung beim Schließen), R3 (leerer Name).
- **Vollständigkeit:** Alle Punkte 1–6 der Schritt-Datei sind umgesetzt: Einstellungsseite an der Stelle des alten
  Eintrags, Layouts mit Haken als Auswahlknöpfe, Kalenderauswahl mit „Wie in der Kalender-App“ (Zurücksetzen,
  ausgeblendete wählbar, neue nicht automatisch, gelöschte fallen bei der nächsten Änderung heraus), Zeitraum 1–31 und
  Höchstzahlen 0–10 mit 48-dp-Knöpfen und ausgegrauten Grenzen, „Kalender freigeben“ ohne Berechtigung bei weiter
  einstellbaren Zahlen, Speicherung unter den vorgegebenen Schlüsseln, Kommentar in `data_extraction_rules.xml`
  nachgezogen.
- **Datenschutz:** Gespeichert werden nur drei Zahlen und ein Text aus Ziffern und Kommas (Review-Test); Namen und
  Konten liegen nur in `_calendars` im Speicher und werden beim Schließen vergessen. Die Abfrage der Kalender liest genau
  `_ID`, `CALENDAR_DISPLAY_NAME`, `ACCOUNT_NAME`, `VISIBLE`. Geloggt wird nur die Klasse einer Ausnahme. Die Datei
  `settings` bleibt von System-Sicherung und Geräteübertragung ausgenommen. Keine neue Berechtigung, kein Internet.
  Tests nutzen erfundene Namen und `example.org`.
- **Tests:** Grenzen, 0, Zeiträume 1/14/31 (auch über den Jahreswechsel), Standardgleichheit, Auswahl-Logik und
  Speicherform (auch unlesbare Werte) sind gut abgedeckt. Ohne Test bleiben der Aufbau der Auswahl-Abfrage und die neue
  Logik im ViewModel (R1).
- **Codequalität:** Logik sauber in `core` (`AgendaOptions`, `CalendarChoice`) und in einem ohne Android testbaren
  `CalendarSettingsCodec`; Store nach dem Vorbild `MenuLayoutStore`; ViewModel und Oberfläche bleiben Klebstoff.
  `AgendaOptions` ist bewusst keine `data class`, damit auch `copy` auf die Grenzen zieht; nachvollziehbar.
- **Doku:** Neuer Abschnitt „Einstellungen“ beschreibt Ebene, Auswahl, Lebenszyklus der Liste, Wirkung, Speicherform
  und Bedienungshilfen knapp und richtig; „Kalender“, „Wahl und Speicherung“, „Berechtigungen“, `design.md` (Maße
  stimmen mit dem Code, auch `#6F6F6F` = `LetterOff`), `plan.md` (Annahme, Status) und `CHANGELOG.md` sind
  nachgezogen. Es fehlt nur der Hinweis, dass hohe Höchstzahlen am Platz scheitern können (R4).

## Status früherer Befunde

Erster Versuch, keine früheren Befunde.

## Neue Befunde

### R1 – Niedrig: Auswahl-Abfrage und neue ViewModel-Logik ohne Test

`app/src/main/kotlin/de/axelcypher/atrium/calendar/CalendarReader.kt:47-51`,
`app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:413-433` und `:558-565`

Der datenschutz- und sicherheitsrelevante Teil des Lesens (`null` → `VISIBLE = 1`, leere Menge → keine Abfrage, sonst
`CALENDAR_ID IN (…)` nur aus Zahlen) steht privat in `read` und ist ungetestet; ebenso, dass `updateCalendarSettings`
nur bei geändertem Zeitraum oder geänderter Auswahl neu liest und dass `readCalendarList` nach dem Schließen nichts
behält. Am Code ist alles richtig, die Abdeckung hängt aber allein am Lesen. Der ViewModel-Teil fällt unter den bekannten
offenen Punkt 01 R7.

Vorschlag: den Aufbau der Bedingung als reine Funktion herausziehen, z. B. `internal fun calendarSelection(calendars:
Set<Long>?): String?` (`null` für „nichts lesen“; die Spaltennamen sind Konstanten und auf der JVM nutzbar), und in
`app/src/test` testen: sichtbare, leere Menge, eine und mehrere IDs, Reihenfolge egal, nur Ziffern und Kommas in der
Liste. Den ViewModel-Teil bei 01 R7 vermerken.

### R2 – Niedrig: Kalenderliste verschwindet schon während der Ausblend-Animation

`app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:501-504`,
`app/src/main/kotlin/de/axelcypher/atrium/ui/LauncherScreen.kt:242-255`

`closeSettings` setzt `settingsOpen = false` und `calendars = null` gleichzeitig. `AnimatedVisibility` zeichnet die
Seite während `fadeOut() + slideOutVertically` mit dem neuen Zustand weiter, die Zeilen der Kalender verschwinden also
schlagartig, während der Rest der Seite noch ausblendet (bei langer Liste ein sichtbarer Sprung, besonders beim Ziehen
am Listenanfang).

Vorschlag: Das ViewModel vergisst die Liste weiter sofort; die Oberfläche hält für die Dauer der Animation die zuletzt
gezeigte Liste (z. B. im Inhalt von `AnimatedVisibility` den letzten Wert merken, solange `settingsOpen` falsch ist und
die Animation läuft). Die Namen bleiben so nur in der ohnehin noch gezeichneten Composition, nicht im ViewModel.

### R3 – Niedrig: Kalender ohne Anzeigenamen als leere Zeile

`app/src/main/kotlin/de/axelcypher/atrium/calendar/CalendarReader.kt:88`,
`app/src/main/kotlin/de/axelcypher/atrium/ui/SettingsPage.kt:135-139`

`CALENDAR_DISPLAY_NAME` darf fehlen (manche lokalen oder von Apps angelegten Kalender); dann steht eine Zeile ohne Namen
da, Bedienungshilfen lesen nur das Konto (oder bei leerem Konto nur „Kontrollkästchen“). Die Kalender-Listen der
Startseite haben für denselben Fall „(Ohne Titel)“. Dazu: Schlägt das erste Lesen der Liste fehl, bleibt `calendars`
`null` und die Seite sieht aus wie ein Gerät ohne Kalender (kein Hinweis); das ist selten und nur ein Hinweis.

Vorschlag: In der Oberfläche einen Ersatztext wie „(Ohne Namen)“ zeigen und vorlesen, wenn `name` leer ist; Doku in
`design.md` ergänzen.

### R4 – Niedrig: Doku nennt nicht, dass hohe Höchstzahlen am Platz scheitern können

`docs/architecture.md:446` (Abschnitt „Einstellungen“, „Wirkung“)

Mit 10/10 sind bis zu 20 Zeilen möglich. `AgendaPlacement.rows` lässt Zeilen, die nicht über das Dock passen, von unten
her entfallen (Abschnitt „Kalender“, „Lage“); bei vielen ganztägigen Terminen fallen also zuerst die Termine mit Uhrzeit
weg, obwohl der Nutzer dort eine höhere Zahl eingestellt hat. Das ist kein Fehler dieses Schritts (Lage ist Schritt 12,
hier ausdrücklich ausgeschlossen), aber die Einstellung verspricht mehr, als die Startseite zeigt, und die Doku der
Einstellungen sagt es nicht.

Vorschlag: In „Einstellungen“ → „Wirkung“ einen Satz ergänzen („Höchstzahlen sind Obergrenzen; was über dem Dock keinen
Platz hat, entfällt von unten, Abschnitt Kalender, Lage“) und, falls gewünscht, beim Auftraggeber nachfragen, ob bei
Platzmangel lieber beide Listen gleichmäßig gekürzt werden sollen (nicht auf Verdacht umsetzen).

## Review-Tests

- `review-tests/core/src/test/kotlin/de/axelcypher/atrium/core/SettingsEdgeCaseTest.kt` (gehört nach `core/src/test`,
  9 Tests): extreme Werte und Schritt ± 1 an der Grenze, Ende des Zeitraums über die Sommerzeit-Umstellung (31 Tage,
  Europe/Berlin), kürzerer Zeitraum aus länger gelesenen Terminen, einzigen sichtbaren abwählen ergibt leere Auswahl,
  leere Auswahl plus ein Haken, zweimal derselbe Haken führt nicht zurück zu `null`, leere Kalenderliste, Sortierung mit
  leerem Konto und Namen.
- `review-tests/app/src/test/kotlin/de/axelcypher/atrium/settings/CalendarSettingsCodecEdgeCaseTest.kt` (gehört nach
  `app/src/test`, 4 Tests): doppelte IDs, nur Ziffern und Kommas im gespeicherten Text, ein unlesbarer Wert betrifft
  nur sich selbst, immer alle vier Schlüssel.

Alle 13 grün auf `3762d2f`.

## Was für 8.5 fehlt

Keine Punkte offen. R1–R4 sind Verbesserungen ohne Funktionsrisiko; R1 und R4 lohnen sich am meisten (Test der
Auswahl-Abfrage, Satz zur Platzgrenze in der Doku).
