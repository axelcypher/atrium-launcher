# Review 06-kalender, Versuch 1

## Gegenstand

- Schritt `06-kalender` (Kalender-Listen), Commit `185a97c` (Basis `ec6533e`, Diff `ec6533e..185a97c`).
- Reviewer: Claude, high.
- Vorgehen: `CLAUDE.md`, `docs/reviews/README.md`, Schritt-Datei, Diff, `docs/architecture.md`, `docs/design.md` und
  `docs/plan.md` gelesen; aus `ui/HomeScreen.kt` zusätzlich Aufbau der Startseite (Schnellzugriffe, Einsätze) und aus
  dem Manifest die Activity-Einstellungen. Gebaut und geprüft mit
  `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` (Exit 0). Berechtigungen der gebauten APK mit
  `aapt2 dump permissions` geprüft: nur `READ_CALENDAR` (dazu die übliche
  `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`), kein Internet. Eigene Tests unter `review-tests/` geschrieben und
  vorübergehend in `core/src/test` ausgeführt (danach wieder entfernt): `AgendaEdgeCaseTest` 6/6 grün,
  `AgendaDstFallBackTest` 0/2 grün (belegt R2). Kein Gerät: Oberfläche, Berechtigung und Lebenszyklus am Code beurteilt.

## Kriterien

| Kriterium | Gewicht | Note | Gewichtet |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 8.0 | 2.40 |
| Feature-Vollständigkeit | 20 % | 9.5 | 1.90 |
| Datenschutz & Sicherheit | 15 % | 9.5 | 1.425 |
| Testqualität & Abdeckung | 15 % | 8.5 | 1.275 |
| Codequalität & Architektur | 10 % | 9.0 | 0.90 |
| Dokumentation | 10 % | 9.5 | 0.95 |
| **Gesamt** | | | **8.85** |

Rechnung: 0.3 × 8.0 + 0.2 × 9.5 + 0.15 × 9.5 + 0.15 × 8.5 + 0.1 × 9.0 + 0.1 × 9.5 = 8.85 → **bestanden**.

Begründung in Kürze:

- **Korrektheit:** `Agenda` setzt die Regeln der Schritt-Datei genau um (Zeitraum nach Datum, `endDay`/`endTime`
  exklusiv; ganztägig „läuft heute oder beginnt im Zeitraum“; mit Uhrzeit „Ende nach `now` und Anfang vor dem Ende des
  Zeitraums“; stabile Sortierung Anfang → Titel ohne Groß/klein → genau; `take(3)`/`take(5)`). Umrechnung ganztägig in
  UTC, sonst in der Gerätezone, ohne `LocalDate.ofInstant` (API 34). Das Abfragefenster in `CalendarReader` (gestern bis
  Tag nach dem Zeitraum) deckt die UTC-Lage ganztägiger Termine in allen Zonen von UTC−12 bis UTC+14 ab; Instances
  liefert auch vorher begonnene, noch laufende Instanzen. Auswahl `VISIBLE = 1`, `STATUS` ≠ abgesagt,
  `SELF_ATTENDEE_STATUS` ≠ abgelehnt, jeweils `NULL` erlaubt: richtig. Lebenszyklus sauber: `CalendarSource` nur von
  `onStart` bis `onStop` und nur mit Berechtigung (Doppelanmeldung durch `registered` verhindert, auch beim Weg über den
  Berechtigungs-Callback), `CONFLATED`-Kanal mit seriellem `collect`, Minute filtert nur neu (`combine(events, _now)`),
  Datum oder Zone lösen ein neues Lesen aus (`moved` in `refreshClock`), `SecurityException` leert die Listen. Abzug für
  R1 (Listen überdecken bei wenig Höhe die Schnellzugriffe) und R2 (doppelte Stunde beim Wechsel auf Winterzeit).
- **Vollständigkeit:** Alle Punkte der Schritt-Datei sind da: Maße, Farben, Schatten, „tnum“, „(Ohne Titel)“, leere
  Listen ohne Hinweis, „Kalender freigeben“ mit Fragen erst auf Tippen und App-Info bei gesperrter Nachfrage,
  `ACTION_VIEW` mit Anfang/Ende der Instanz in eigener Aufgabe, Meldung ohne Kalender-App, langes Drücken → Startmenü,
  Wischen → App-Menü, Vorlesetext. Kleiner Abzug für das fehlende Label des langen Drückens (R3).
- **Datenschutz:** Termine nur im `StateFlow` des ViewModels; kein `rememberSaveable`, kein `SavedStateHandle`, keine
  Datei; geloggt wird nur der Klassenname der Ausnahme; `SharedPreferences` hält nur `calendar_asked`
  (`allowBackup="false"`). Manifest und gebaute APK: nur `READ_CALENDAR` neu, kein `INTERNET`. Kein Schreiben in den
  Kalender (nur `query`). Der Vorlesetext enthält den Titel, das ist gewollt.
- **Tests:** 21 Tests für `Agenda`/`AgendaEntry` decken alle Akzeptanzkriterien ab (Datumsgrenze, laufend, beendet,
  Sortierung inkl. Groß/klein, 3/5, mehrtägig, Sommerzeit vorwärts, Winterzeit-Ende, UTC-Lesart, Gerätezone). Es fehlen
  die doppelte Stunde (R2) und jegliche Tests für die App-Seite, insbesondere die Lage-Rechnung von `homeLayout` (R4).
- **Code:** klar getrennt (`core`: Regeln; `app`: Lesen, Beobachten, Oberfläche), gut kommentiert, generisches
  `Agenda.of` wie `MenuContent`. Die Lage-Rechnung der Startseite ist reine Arithmetik in der Oberfläche (R4).
- **Doku:** `architecture.md` (neuer Abschnitt „Kalender“, „Berechtigungen“, Modultabelle), `design.md`, `plan.md`
  (Annahmen, Zeile 06) und `CHANGELOG.md` sind vollständig und stimmen mit dem Code überein. Die Grenze aus R1 ist dort
  nicht genannt.

## Status früherer Befunde

Erster Versuch, keine früheren Befunde.

## Neue Befunde

### R1 – Mittel: Listen rücken über die Schnellzugriffe und nehmen ihnen das Tippen

`app/src/main/kotlin/de/axelcypher/atrium/ui/HomeScreen.kt:206` (mit `:146–153` und `:215`)

`homeLayout` schiebt die Listen nach oben, bis sie 16 dp über dem Dock enden, und begrenzt nur nach unten auf 0
(`coerceAtLeast(0)`). Die Schnellzugriffe (links oben, `top = 26`, 3 × 48 + 2 × 18 → bis 206 dp unter dem Rand der
sicheren Fläche) kennt die Rechnung nicht. Da das `Layout` nach der Spalte der Schnellzugriffe im `Box` steht, liegen die
Zeilen (volle Breite ab `x = 26`) darüber und fangen Tippen und langes Drücken ab. Beispiele:

- Kleines Gerät 360 × 640 dp (Höhe der sicheren Fläche ≈ 568, `dockTop` ≈ 434) mit Schriftgröße ≈ 1,5: acht Zeilen à
  ≈ 27 dp + 12 → `total` ≈ 228, `y` ≈ 190 → die dritte Taste wird überdeckt.
- Querformat (das Manifest sperrt die Drehung nicht, `configChanges` enthält `orientation`): `dockTop` ≈ 200, schon
  allein „Kalender freigeben“ liegt bei ≈ 165 dp über der dritten Taste; mit Terminen beginnt die Liste bei ≈ 20 dp und
  verdeckt alle drei.

Die Schritt-Datei und `architecture.md` sagen „Ausweichen vor Uhr und Dock“, den Schnellzugriffen weicht die Liste
nicht aus. Ebenso liegen Zeilen, die so weit hochrücken, neben dem Datumsblock, der breiter ist als die beiden Spalten
der Uhrzeit (`besideClock` rechnet nur mit den Spalten). Vorschlag: Untergrenze für `y` = Unterkante der Schnellzugriffe
plus Abstand (Schnellzugriffe als weiteren Inhalt in `homeLayout` messen); was dann nicht über das Dock passt, entfällt
wie schon jetzt. Grenze in `design.md`/`architecture.md` nennen.

### R2 – Niedrig: Doppelte Stunde beim Wechsel auf Winterzeit

`core/src/main/kotlin/de/axelcypher/atrium/core/Agenda.kt:91` (Sortierung `:97–101`)

`now` und die Termine mit Uhrzeit sind `LocalDateTime` ohne Offset. In der Stunde, die beim Wechsel auf Winterzeit doppelt
vorkommt, ist das mehrdeutig: Ein Termin 2:00–2:30 MESZ, der beendet ist, steht um 2:10 MEZ wieder in der Liste
(`e.end > now` ist für Ortszeiten wahr), und ein Termin um 2:20 MEZ wird vor einen um 2:40 MESZ sortiert, obwohl er
später liegt. Betrifft eine Nachtstunde im Jahr, darum niedrig. Belegt durch
`review-tests/core/src/test/kotlin/de/axelcypher/atrium/core/AgendaDstFallBackTest.kt` (2 Tests, schlagen mit dem
Stand `185a97c` fehl). Behebung z. B. durch Vergleich und Sortierung über `Instant` bzw. `OffsetDateTime` (Anzeige
weiter als Ortszeit), oder bewusst hinnehmen und in `architecture.md` nennen; dann den Review-Test nicht übernehmen.

### R3 – Niedrig: Langes Drücken auf Terminen und „Kalender freigeben“ ohne Label für Bedienungshilfen

`app/src/main/kotlin/de/axelcypher/atrium/ui/HomeAgenda.kt:133–137`, `:187`

`combinedClickable` setzt nur `onClickLabel` („Termin öffnen“). Das lange Drücken öffnet das Startmenü, TalkBack sagt
aber nur „Doppeltippen und halten für langes Drücken“ ohne Ziel; bei den Plätzen der Startseite gibt es dafür
`onLongClickLabel` („Platz ändern“). `onLongClickLabel` setzen (z. B. ein Text für das Startmenü).

### R4 – Niedrig: Lage-Rechnung und App-Seite ohne Tests

`app/src/main/kotlin/de/axelcypher/atrium/ui/HomeScreen.kt:185–217`, `calendar/CalendarReader.kt`,
`LauncherViewModel.kt:295–328`

Die Lage der Listen (Hochrücken, Wegfallen über dem Dock, Schmalerwerden neben der Uhrzeit) ist reine Arithmetik, liegt
aber in einer `MultiContentMeasurePolicy` ohne Test; R1 wäre mit einem Test der Rechnung aufgefallen. Nach
`CLAUDE.md` („Logik gehört in testbare Klassen ohne Android“) gehört sie als Funktion von Höhen und Breiten nach `core`.
Auswahl-Text des Readers, `refreshCalendar`/`readCalendar` und der Berechtigungsablauf sind wie in 01 R7, 03 R5, 04 R4
und 05 R3 nur am Code geprüft.

### R5 – Niedrig (Hinweis, kann bleiben): weggewischter erster Dialog führt zur App-Info

`app/src/main/kotlin/de/axelcypher/atrium/MainActivity.kt:108`

Wird der erste System-Dialog weggewischt statt beantwortet, liefert `shouldShowRequestPermissionRationale` `false`; das
nächste Tippen öffnet die App-Info, obwohl das System noch fragen würde. Ist im Kommentar und in `architecture.md`
genannt und führt den Nutzer trotzdem ans Ziel; ohne zusätzlichen Zustand lässt es sich nicht sicher unterscheiden.

## Review-Tests

- `review-tests/core/src/test/kotlin/de/axelcypher/atrium/core/AgendaEdgeCaseTest.kt` (6 Tests, grün; übernehmbar):
  Jahreswechsel, letzte Minute des Tages, laufende ganztägige zählen zur Höchstzahl und stehen vorn, Termin über den
  ganzen Zeitraum, gleiche Termine aus zwei Kalendern, ganztägig bei UTC+14 nach Kalenderdatum.
- `review-tests/core/src/test/kotlin/de/axelcypher/atrium/core/AgendaDstFallBackTest.kt` (2 Tests, rot; belegt R2):
  erst nach einer Behebung übernehmen.

## Was für 8.5 fehlt

Keine Punkte offen (8.85, bestanden). Empfohlen vor dem Merge: R1 beheben (Untergrenze für die Listen unter den
Schnellzugriffen) und die Grenze in der Doku nennen; R3 ist eine Zeile. R2, R4 und R5 können als offene Punkte stehen
bleiben.
