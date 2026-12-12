# 12 – Startseite nachbessern

Status: bestanden (Review 9.0, Versuch 1)
Abhängig von: 05 (Startseite), 06 (Kalender-Listen)
Komplexität: komplex

## Ziel

Rückmeldung des Auftraggebers vom 12.12.2026 nach dem ersten Einsatz auf dem Handy: Die Kalender-Listen liegen zu hoch,
die Symbole im Dock sind zu klein und lassen sich nicht verschieben, Tippen auf die Uhr tut nichts. Dieser Schritt
behebt das. Die Kalender-Optionen (welche Kalender, Zeitraum, Anzahl) macht Schritt 08, nicht dieser.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md` (Vorgaben, Annahmen), `docs/design.md` (Abschnitt „Startseite“)
- `docs/architecture.md`: Abschnitte „Startseite“ und „Kalender“ (Unterpunkt „Lage“)
- `app/src/main/kotlin/de/axelcypher/atrium/ui/HomeScreen.kt` (`homeLayout`, Plätze, `HomeSurface`, Uhr)
- `app/src/main/kotlin/de/axelcypher/atrium/ui/HomeAgenda.kt`, `ui/LauncherScreen.kt` (`LauncherState`, `LauncherActions`)
- `core/src/main/kotlin/de/axelcypher/atrium/core/AgendaPlacement.kt`, `core/.../HomeSlots.kt` und ihre Tests
- `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt` (nur die Plätze: `updateSlots`, `clearSlot`, `pick`),
  `settings/HomeStore.kt`, `MainActivity.kt` (Öffnen eines Termins als Vorbild für das Öffnen der Uhr)
- `app/src/main/kotlin/de/axelcypher/atrium/icons/AppIcons.kt` (Größe des Zwischenspeichers), `ui/AppMenu.kt` (`AppIcon`)
- `app/src/main/res/values/strings.xml`

## Umfang

1. **Kalender-Listen unten.** Die Listen hängen nicht mehr ab 456 dp oben, sondern sitzen unten: Die letzte Zeile endet
   16 dp über dem Dock (`AGENDA_DOCK_GAP`). Reicht der Platz nicht, gilt wie bisher: höchstens bis 16 dp unter
   Schnellzugriffe und Datum nach oben, was dann nicht passt, entfällt; Zeilen neben den Spalten der Uhrzeit enden 8 dp
   davor. `AgendaPlacement` anpassen (der Parameter `preferredTop` entfällt oder wird durch die untere Verankerung
   ersetzt) und die Tests in `core` nachziehen, auch die übernommenen Review-Tests (`AgendaPlacementTest` und Co.).
   Eine leere Liste nimmt weiter keinen Platz ein; „Kalender freigeben“ sitzt an derselben Stelle (unten).
2. **Größere Dock-Symbole.** Im Dock Symbol 44 dp statt 30, Knopf 60 × 60 statt 52 × 52 (Abstände der Reihen und
   Ränder wie bisher). Die Schnellzugriffe oben links bleiben (48/32). Symbole dürfen nicht unscharf werden: Der
   Zwischenspeicher zeichnet heute in 40 dp; die Startseite braucht Bitmaps von mindestens 44 dp (z. B. Speichergröße
   auf 48 dp heben und Grenze des Speichers in `AppIcons` nachrechnen, oder eigene Größe je Verwendung). Der
   Benachrichtigungspunkt bleibt 22 % der Symbolgröße.
3. **Symbole verschieben.** Langes Drücken auf einen belegten Platz (Schnellzugriff oder Dock) hebt das Symbol an
   (haptische Rückmeldung wie beim Startmenü); zieht man ohne Loslassen weiter, folgt das Symbol dem Finger, der Platz
   unter dem Finger ist hervorgehoben (Fläche Weiß 16 %, Ecken 14, wie der gewählte Knopf der Leiste). Loslassen
   über einem anderen Platz verschiebt die App dorthin; ist der Zielplatz belegt, tauschen beide. Loslassen über dem
   eigenen Platz oder außerhalb aller Plätze ändert nichts. Alle 13 Plätze sind Ziele (Schnellzugriffe und Dock
   untereinander). Langes Drücken ohne Ziehen (unter der Touch-Schwelle) öffnet beim Loslassen wie bisher das Menü des
   Platzes; sobald gezogen wird, öffnet sich kein Menü. Während des Ziehens öffnet Wischen nach oben nicht das
   App-Menü und langes Drücken nicht das Startmenü. Ein leerer Platz lässt sich nicht ziehen.
   - Logik in `core`: `HomeSlots.move(from, to)` (Verschieben bzw. Tauschen, unveränderlich, außerhalb des Bereichs
     unverändert wie die anderen Funktionen), mit Tests. Gespeichert werden beide geänderten Plätze (`HomeStore`).
   - Bedienungshilfen: am belegten Platz zwei Aktionen „Nach vorn verschieben“ und „Nach hinten verschieben“ (ein
     Platz weiter in der Reihenfolge Schnellzugriffe 1–3, dann Dock 1–10; tauscht mit dem Nachbarn; am ersten bzw.
     letzten Platz fehlt die jeweilige Aktion).
4. **Tippen auf die Uhr** öffnet die Uhr-App des Systems (`AlarmClock.ACTION_SHOW_ALARMS`, eigene Aufgabe wie beim
   Termin). Gibt es keine App dafür, kommt der Hinweis „Die Uhr lässt sich gerade nicht öffnen“ (wie beim Termin).
   Ist im Manifest dafür eine `<queries>`-Angabe nötig, nur genau diese. *Nachtrag nach dem Review (R2):* Nötig ist
   keine `<queries>`-Angabe, sondern `SET_ALARM` (die Uhr-App von Android verlangt sie für `ACTION_SHOW_ALARMS`, normale
   Berechtigung ohne Nachfrage). Aufgenommen nach der Vorgabe des Auftraggebers vom 12.12.2026, Grundfunktionen ohne
   Einzelfragen umzusetzen; als Annahme in `docs/plan.md` geführt, bis er anders entscheidet.
   Langes Drücken auf die Uhr öffnet wie bisher das Startmenü, Wischen nach oben das App-Menü. Bedienungshilfen: Die
   Uhr selbst bleibt stumm; das Datum (das Datum und Uhrzeit vorliest) bekommt die Aktion „Uhr öffnen“. Das Datum selbst
   bekommt kein Tippen (nicht gewünscht).

Nicht dazu: Kalender-Optionen und Einstellungsseite (Schritt 08), Ziehen aus dem App-Menü auf die Startseite, andere
Größen der Schnellzugriffe, Ändern von Datum und Uhrzeit.

## Akzeptanzkriterien

- Auf einem Gerät mit 411 × 891 dp enden die Listen 16 dp über dem Dock; Tests in `core` decken untere Verankerung,
  zu wenig Platz (Zeilen entfallen) und Zeilen neben der Uhrzeit ab.
- Dock-Symbole 44 dp, Knöpfe 60 dp, scharf (keine hochskalierten Bitmaps).
- Ziehen verschiebt bzw. tauscht, auch zwischen Dock und Schnellzugriffen; Menü nur ohne Ziehen; kein App-Menü und kein
  Startmenü während des Ziehens; Aktionen für Bedienungshilfen vorhanden. `HomeSlots.move` getestet.
- Tippen auf die Uhr öffnet die Uhr-App, ohne App ein Hinweis.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün, keine neuen Warnungen.
- Doku aktualisiert: `docs/architecture.md` („Startseite“, „Kalender“ → „Lage“), `docs/design.md` (Tabelle
  „Startseite“: Dock, Kalender-Listen, Hervorhebung beim Ziehen), `docs/plan.md` (Annahmen, falls betroffen),
  `CHANGELOG.md` (Unreleased). Keine persönlichen Daten in Tests oder Beispielen (erfundene Daten, `org.example.*`).
