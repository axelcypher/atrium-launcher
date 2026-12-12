# Review 12-startseite-nachbessern, Versuch 1

## Gegenstand

- Schritt: `12-startseite-nachbessern` ([Schritt-Datei](../steps/12-startseite-nachbessern.md))
- Commit: `63b4e2c` („Startseite nachbessern (Schritt 12)“), Diff gegen `63b4e2c~1`, 22 Dateien, +777/−119
- Reviewer: Claude, high
- Vorgehen:
  - Gelesen: Schritt-Datei, `CLAUDE.md`, `docs/reviews/README.md`, der vollständige Diff, dazu die geänderten Stellen
    in `docs/architecture.md` („Startseite“, „Kalender“ → „Lage“, „Symbole“ → „Zwischenspeicher“, „Berechtigungen“),
    `docs/design.md` („Startseite“), `docs/plan.md` und `CHANGELOG.md`. Außerhalb des Diffs nur gezielt:
    `HomeSurface` (`LauncherScreen.kt`), `startSafely` (`MainActivity.kt`), die Ableitung von `home` und
    `openHomeMenu` (`LauncherViewModel.kt`), die langen Drücke in `HomeAgenda.kt`, `HomeIcon`, `RowPosition`,
    `AtriumColors.RailSelected`.
  - Gebaut und geprüft: `./gradlew --no-daemon -q lint testDebugUnitTest :core:test :app:assembleDebug` → `rc=0`,
    Lint „No issues found“, keine Warnungen.
  - Eigene Tests: 13 Fälle in `review-tests/core/` (siehe unten), vorübergehend nach `core/src/test` kopiert, alle grün,
    danach wieder entfernt.
  - Kein Gerät, kein Emulator: Gesten, Schärfe und das Öffnen der Uhr sind am Code und gegen das Verhalten von
    Compose (Reihenfolge der Durchgänge, Verbrauchen) geprüft.

## Bewertung

| Kriterium | Gewicht | Note | Gewichtet |
|---|---:|---:|---:|
| Korrektheit & Robustheit | 30 % | 9.0 | 2.700 |
| Feature-Vollständigkeit | 20 % | 9.5 | 1.900 |
| Datenschutz & Sicherheit | 15 % | 8.5 | 1.275 |
| Testqualität & Abdeckung | 15 % | 8.5 | 1.275 |
| Codequalität & Architektur | 10 % | 9.0 | 0.900 |
| Dokumentation | 10 % | 9.5 | 0.950 |
| **Gesamt** | 100 % | | **9.0** |

Rechnung: 0.30 × 9.0 + 0.20 × 9.5 + 0.15 × 8.5 + 0.15 × 8.5 + 0.10 × 9.0 + 0.10 × 9.5 = 2.700 + 1.900 + 1.275 + 1.275 +
0.900 + 0.950 = **9.0** → **bestanden**.

### Begründung je Kriterium

- **Korrektheit & Robustheit (9.0):** Das Gesten-Zusammenspiel ist durchdacht und stimmt mit der Dispatch-Reihenfolge
  von Compose überein: `slotDrag` steht hinter `clickable` und sieht im Main-Durchgang jede Berührung zuerst; bis zum
  langen Drücken verbraucht es nichts (Tippen bleibt beim `clickable`, Wischen nach oben bei `HomeSurface`, deren
  Verbrauchen `waitForUpOrCancellation` im Final-Durchgang derselben Meldung erkennt). Danach verbraucht es Bewegung und
  Loslassen, wodurch `clickable` abbricht und `detectVerticalDragGestures` der Fläche in der Slop-Phase aussteigt; die
  Wächter `!slotDrag.active` in `LauncherScreen` sichern zusätzlich ab. Ein vom System abgebrochenes Ziehen
  (synthetisches, schon verbrauchtes Loslassen) ändert nichts, `finally { state.end(slot) }` räumt auch bei Abbruch
  der Koroutine auf (App verschwindet, Platz wird leer). Ein zweites langes Drücken während des Ziehens wird sauber
  geschluckt (`consumeUntilUp`). `HomeSlots.move` ist korrekt (Verschieben, Tauschen, auch mit fehlender App, sonst
  unverändert), das ViewModel schreibt beide Plätze in einem `apply`. `AgendaPlacement` verankert unten und behält
  Boden, Wegfallen und Uhrzeit-Spalten bei. Uhr öffnen fängt `ActivityNotFoundException` und `SecurityException`.
  Abzüge: R1 (zweiter Finger auf Uhrzeit oder Termin öffnet während des Ziehens das Startmenü) und R3 (mögliches
  Zurückspringen für ein bis zwei Frames nach dem Loslassen).
- **Feature-Vollständigkeit (9.5):** Alle vier Punkte des Umfangs sind umgesetzt: Listen unten (16 dp über dem Dock,
  „Kalender freigeben“ ebenso), Dock 44/60 mit 48-dp-Bitmaps, Punkt bleibt 22 %, Ziehen mit Hervorhebung (Weiß 16 %,
  Ecken 14) auf alle 13 Plätze, Menü nur ohne Ziehen und erst beim Loslassen, leere Plätze nicht ziehbar, Aktionen
  „Nach vorn/hinten verschieben“, Tippen auf die Uhr mit Hinweis ohne App, „Uhr öffnen“ am Datum, Uhrzeit stumm, Datum
  ohne Tippen. Kleiner Abzug für die nicht vorgesehene Berechtigung (R2).
- **Datenschutz & Sicherheit (8.5):** Keine neuen Daten, nichts geloggt, Testdaten erfunden (`org.example.*`). Neu ist
  `SET_ALARM` (R2): technisch für `ACTION_SHOW_ALARMS` nötig (die AOSP-Uhr schützt ihre `HandleApiCalls` mit genau
  dieser Berechtigung), normal, ohne Nachfrage, in Manifest, Architektur, Plan und Changelog begründet. Die
  Schritt-Datei erlaubt im Manifest aber nur eine `<queries>`-Angabe, und `CLAUDE.md` verlangt Rückfrage für alles,
  was nicht dort steht; die Bestätigung des Auftraggebers fehlt.
- **Testqualität & Abdeckung (8.5):** `HomeSlotsTest` (Verschieben, Tauschen, Gruppenwechsel, fehlende App, alle
  Randfälle mit `assertSame`, Nachbarn), `HomeDragTest` (Schwelle, Rückkehr, Ziele) und die nachgezogenen
  `AgendaPlacementTest` decken die neue Logik in `core` gut ab, inklusive des 411 × 891-Falls; `IconSizesTest` sichert
  „nie hochskaliert“. Abzüge: ein Testname verspricht einen Fall, den er nicht prüft (R5); der 411 × 891-Test rechnet
  die Maße der Startseite von Hand nach, nicht aus `homeLayout`; die Compose-Verdrahtung (Verbrauchen, Wächter,
  `HomeStore.write(Map)`) bleibt ohne Test, wie die offenen Punkte 01 R7 und 05 R3.
- **Codequalität & Architektur (9.0):** Entscheidung in `core` (`HomeDrag`/`HomeDrop`), Oberfläche nur Klebstoff,
  KDoc präzise und mit Begründungen. Die Lage des schwebenden Symbols wird erst beim Setzen gelesen. Kleinere Punkte:
  Der Wächter gegen Startmenü und App-Menü sitzt nur an `HomeSurface`, nicht an der Aktion selbst (R1); alle 13 Plätze
  lesen `slotDrag.target` und setzen bei jedem Zielwechsel neu zusammen (vernachlässigbar, ein `derivedStateOf` je
  Platz wäre sparsamer).
- **Dokumentation (9.5):** `architecture.md` (Startseite mit eigenen Punkten „Ziehen“ und „Uhr öffnen“, Lage,
  Zwischenspeicher mit nachgerechneter Grenze, Berechtigungen), `design.md` (Dock, Listen, Ziehen, Hervorhebung, Punkt
  44 → 9.7), `plan.md` (Annahmen) und `CHANGELOG.md` sind vollständig und stimmen mit dem Code überein. Die Zahlen der
  Speichergrenze (126 px/62 KB → rund 520, 192 px/144 KB → rund 220 bei 32 MB) stimmen.

## Status früherer Befunde

Erster Versuch für diesen Schritt. Die offenen Punkte 01 R7 und 05 R3 (Zustand im `LauncherViewModel` und `HomeStore`
ohne Tests) betreffen auch `moveSlot` und `HomeStore.write(Map)`; sie bleiben unverändert offen.

## Neue Befunde

### R1 – Niedrig: Zweiter Finger öffnet während des Ziehens das Startmenü über Uhrzeit oder Termin

`app/src/main/kotlin/de/axelcypher/atrium/ui/HomeScreen.kt:311`, `ui/HomeAgenda.kt:139` und `:193`,
`ui/LauncherScreen.kt:193-194`

Der Wächter `if (!slotDrag.active)` umhüllt nur die Rückrufe von `HomeSurface`. Uhrzeit (`combinedClickable`, neu in
diesem Schritt), Termin-Zeilen und „Kalender freigeben“ rufen `actions::openHomeMenu` direkt; `openHomeMenu` im
ViewModel prüft kein Ziehen. Hält ein Finger ein angehobenes Symbol und drückt ein zweiter lange auf die Uhrzeit oder
eine Zeile, öffnet sich das Startmenü; die Schritt-Datei verlangt „während des Ziehens … langes Drücken nicht das
Startmenü“. Ebenso startet ein kurzes Tippen des zweiten Fingers auf einen anderen Platz, die Uhr oder einen Termin eine
App (das verlangt die Schritt-Datei nicht ausdrücklich, ist aber dieselbe Lücke). Folgen sind harmlos (das Ziehen
läuft unter dem Menü weiter oder wird beim Pausieren abgebrochen), deshalb Niedrig.

Vorschlag: den Wächter an einer Stelle anbringen, z. B. in `LauncherScreen` die an `HomeScreen` gereichten
`LauncherActions` so umhüllen, dass `openHomeMenu`, `openMenu`, `openClock`, `openEvent` und `launch` bei
`slotDrag.active` nichts tun; die KDoc von `SlotDragState` und `architecture.md` („Ziehen“) entsprechend fassen.

### R2 – Niedrig: Neue Berechtigung `SET_ALARM` ohne Freigabe durch Schritt oder Auftraggeber

`app/src/main/AndroidManifest.xml:7-12`, `docs/plan.md:51-55`, `docs/architecture.md` („Berechtigungen“)

Die Schritt-Datei erlaubt für das Öffnen der Uhr im Manifest „nur genau“ eine `<queries>`-Angabe; `CLAUDE.md` verlangt,
was nicht in den Vorgaben steht, erst nachzufragen. Die Berechtigung ist für `ACTION_SHOW_ALARMS` bei der Uhr von
Android tatsächlich nötig, normal (ohne Nachfrage) und gut begründet, wird aber in `plan.md` nur als Annahme geführt.
In der App-Info erscheint sie als „Wecker stellen“, also als Recht, das Atrium nicht nutzt.

Vorschlag: Bestätigung des Auftraggebers einholen und in `plan.md` als Entscheidung mit Datum vermerken. Lehnt er ab,
gibt es einen Weg ohne Berechtigung: das Paket zu `ACTION_SHOW_ALARMS` auflösen (als Launcher sieht Atrium es bereits)
und dessen Start-Intent (`getLaunchIntentForPackage`) öffnen; dann öffnet sich die Uhr-App auf ihrer zuletzt genutzten
Seite statt sicher auf den Weckern.

### R3 – Niedrig: Mögliches Zurückspringen des Symbols nach dem Loslassen

`app/src/main/kotlin/de/axelcypher/atrium/ui/SlotDrag.kt:142` und `:149`, `LauncherViewModel.kt:195-199`

Nach `actions.moveSlot` setzt `finally { state.end(slot) }` das Ziehen sofort zurück: Der eigene Platz zeigt wieder
sein Symbol, das schwebende verschwindet. `home` wird aber über `combine(…).flowOn(Dispatchers.Default)` neu
aufgelöst und kommt erst einen Wechsel der Threads später an. Bis dahin zeigen beide Plätze den alten Stand, das
Symbol springt also kurz an seinen Platz zurück und dann ans Ziel. Nicht am Gerät geprüft; bei einem schnellen
Gerät eher ein bis zwei Frames.

Vorschlag: `lifted` bis zur Ankunft des neuen `home` halten (z. B. Ende des Ziehens erst, wenn `home[to]` die
verschobene App zeigt, mit Zeitgrenze) oder die Plätze synchron auflösen, wenn sich nur `_slots` ändert.

### R4 – Niedrig: App-Menü zeichnet jetzt verkleinert statt 1:1

`app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt:102`, `ui/HomeScreen.kt:583`

Mit `ICON_BITMAP_SIZE = 48.dp` zeichnet auch das App-Menü (40 dp, bisher pixelgenau) und das Dock (44 dp) aus 48-dp-
Bitmaps verkleinert, mit dem Standard-Filter von `Image` (`FilterQuality.Low`, bilinear). Das Akzeptanzkriterium
(„keine hochskalierten Bitmaps“) ist erfüllt und die Schritt-Datei nennt diesen Weg ausdrücklich; Verkleinern um
Faktor 0.83 bzw. 0.92 kann feine Kanten aber leicht weicher machen als vorher. Nicht am Gerät geprüft.

Vorschlag: auf dem Handy des Auftraggebers prüfen; wirkt es weich, je Verwendung in der gezeichneten Größe laden (zwei
Schlüssel im Speicher, Grenze neu rechnen) oder beim Verkleinern `FilterQuality.High` setzen.

### R5 – Niedrig: Testname verspricht einen Fall, den der Test nicht prüft

`core/src/test/kotlin/de/axelcypher/atrium/core/AgendaPlacementTest.kt:40`

`zu wenig Platz - Listen beginnen am Boden, …` legt 10 × 30 bei `limit = 600` und `floor = 222`: Die Zeilen beginnen
bei 300, also gerade nicht am Boden; das ist ein weiterer Fall „genug Platz“ (Überbleibsel der alten Rechnung, in der
`preferredTop = 456` hier nach oben rückte). Der Boden ist an anderer Stelle getestet, die Abdeckung leidet nicht,
der Name führt aber in die Irre.

Vorschlag: umbenennen oder `floor` so setzen, dass er greift; die Grenzfälle aus
`review-tests/core/AgendaBottomEdgeCaseTest.kt` (genau passend am Boden, ein Pixel zu wenig, Zeile genau am Ende der
Uhrzeit) übernehmen.

## Review-Tests

Abgelegt unter `review-tests/core/`, alle 13 Fälle grün (vorübergehend in `core/src/test` ausgeführt). Sie gehören nach
`core/src/test/kotlin/de/axelcypher/atrium/core/`:

- `HomeMoveEdgeCaseTest.kt` (7): gleiche App auf beiden Plätzen ergibt keine Änderung (das ViewModel schreibt dann
  nicht), Hin- und Rückweg, Grenze Schnellzugriff 3 → Dock 1 über `next`, zwölfmal „Nach hinten verschieben“ vom ersten
  bis zum letzten Platz, Menü ohne Ziehen unabhängig vom Ziel, Schwelle in negativer Richtung, Ziele außerhalb des
  Bereichs.
- `AgendaBottomEdgeCaseTest.kt` (6): genau bis zum Boden passend, ein Pixel zu wenig (nur die letzte Zeile entfällt),
  Zeile genau am Ende der Uhrzeit (nicht daneben), „Kalender freigeben“ unten am Limit, Ende bleibt bei 1–8 Zeilen am
  Limit, Boden unter dem Limit.

## Was für 8.5 fehlt

Keine Punkte offen. Empfohlen vor dem Merge: R1 (Wächter zentral) und R2 (Bestätigung des Auftraggebers zu
`SET_ALARM`); R3 und R4 beim ersten Test auf dem Handy prüfen, R5 mit der Übernahme der Review-Tests erledigen.
