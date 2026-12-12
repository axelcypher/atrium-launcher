# Review 05-startseite, Versuch 1

## Gegenstand

- Schritt `05-startseite` ([Schritt-Datei](../steps/05-startseite.md)), Commit `5733e22` (Basis `2640309`, zwei Commits:
  `d36905f` Startseite, `5733e22` Nachbesserung aus dem Code-Review).
- Reviewer: Claude, high.
- Vorgehen: `CLAUDE.md`, `docs/reviews/README.md`, Schritt-Datei, der vollständige Diff und `docs/architecture.md`,
  `docs/design.md`, `docs/plan.md` (Diff-Teile) gelesen; ganz gelesen nur `ui/HomeScreen.kt`, `ui/AppPicker.kt`,
  `AppKey` (Textform, `parse`) und `MenuContent.results`, dazu `HomeSurface` in `LauncherScreen.kt` und
  `configChanges` im Manifest. Hiragana Zeichen für Zeichen gegen die Schritt-Datei geprüft und zusätzlich mit einer
  unabhängigen Herleitung (Stamm + Zählwort) für alle 1440 Uhrzeiten getestet. Gesten, Semantik und Lebenszyklus der
  Broadcasts am Code beurteilt (kein Gerät).
- Gebaut und getestet im Worktree: `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün (mit den
  Review-Tests vorübergehend in `core/src/test`, danach wieder entfernt). `HiraganaClockTest` 9, `HomeSlotsTest` 14,
  Review-Tests 11 Fälle, alle grün.
- Review-Tests: `review-tests/StartseiteEdgeCaseTest.kt` (Paket `de.axelcypher.atrium.core`, zum Übernehmen nach
  `core/src/test/kotlin/de/axelcypher/atrium/core/`): jede Minute des Tages gegen unabhängige Herleitung, alle 1440
  Uhrzeiten verschieden, Sekunden/Nanosekunden ohne Wirkung, Schalttag und Jahreswechsel, alle Tage eines Jahres;
  `HomeSlots` (gleiche App setzen = gleiche Instanz, `of` filtert, doppelte Einträge beim Auflösen, alles belegen und
  leeren); Rundweg der Textform des `AppKey` (innere Klassen, relative Namen, `Long.MAX_VALUE`, Umlaute) und kaputte
  gespeicherte Werte (werfen nie, gelten als leer).

## Kriterien

| Kriterium | Gewicht | Note | Gewichtet |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | 2.70 |
| Feature-Vollständigkeit | 20 % | 9.5 | 1.90 |
| Datenschutz & Sicherheit | 15 % | 10.0 | 1.50 |
| Testqualität & Abdeckung | 15 % | 8.0 | 1.20 |
| Codequalität & Architektur | 10 % | 9.0 | 0.90 |
| Dokumentation | 10 % | 9.5 | 0.95 |
| **Gesamt** | 100 % | | **9.15 ≈ 9.2** |

**Ergebnis: bestanden (9.2).**

Begründung in Kürze:

- **Korrektheit:** Alle Hiragana stimmen mit der Schritt-Datei (Wochentage, Monate mit しがつ/しちがつ/くがつ, Stunden
  mit よじ/しちじ/くじ ab れいじ und ごぜん 0–11 bzw. ごご 12–23, Minuten mit いっぷん/ろっぷん/はっぷん/じゅっぷん,
  ちょうど zur vollen Stunde); alle Zeichen im Hiragana-Block, also ein `Char` je Zeile. Uhr: Anmelden in `onStart`
  vor dem frischen Lesen (kein verlorener Wechsel), Abmelden in `onStop`, `RECEIVER_NOT_EXPORTED`, Zone bei
  `ACTION_TIMEZONE_CHANGED` aus dem Broadcast mit Rückfall bei unbekannter Zone, `LocalDateTime.now` je Meldung
  (Sommerzeit, Mitternacht über `TIME_TICK` um 0:00). Der Kalendertag kommt aus demselben Lesen; gleiche `IconSource`
  löst keine neue Emission aus. Speicher: `ClassCastException` und unlesbare Werte werden leer, geloggt nur der
  Name des Platzes; kein Schreiben vor dem Lesen (`updateSlots` und `openSlotMenu` warten auf `_slots`). Gesten:
  Wischen nach oben über den Plätzen funktioniert, weil `detectVerticalDragGestures` den Down auch verbraucht annimmt
  und Klick-Erkennung die Bewegung nicht verbraucht; langes Drücken auf einen Platz verbraucht den Down, sodass die
  Fläche ihr Startmenü nicht startet, zusätzlich sperren sich `openSlotMenu`/`openHomeMenu` gegenseitig. Tippen durch
  Ebenen ist mit `blockTouchesBelow` (Treffer ohne Verbrauch) sauber gelöst. Abzug für R4 (große Schrift).
- **Vollständigkeit:** Alle Punkte der Schritt-Datei umgesetzt: Maße nach Entwurf A, Schatten, japanische Schrift,
  13 Plätze, Menü am Platz, Auswahl-Liste mit `AppSearch` und Hinweis „Arbeit“/„Klon“, fehlende App bleibt belegt,
  versteckte App bleibt, Griff entfernt, Aktion „Apps öffnen“, Vorlesen in der Gerätesprache nach 24-h-Einstellung.
  „App-Info“ fehlt bei belegtem Platz mit fehlender App; das ist sinnvoll und dokumentiert.
- **Datenschutz:** Keine neue Berechtigung, Manifest unverändert, kein Internet; Receiver nicht exportiert;
  SharedPreferences `home` von der Sicherung ausgenommen (Kommentar nachgezogen); keine Werte im Log.
- **Tests:** `core` vorbildlich als Tabellen (7/12/24/60 plus Beispiele, Grenzen der Plätze). Abzug für R3:
  `HomeStore`, `ClockSource` und die neue Zustandslogik im ViewModel nur am Code geprüft.
- **Codequalität:** Logik in `core`, App nur Klebstoff; `iconLook`, `RowPosition`, `TextInput` wiederverwendet statt
  kopiert. Kleinere Uneinheitlichkeiten zwischen leerem und belegtem Platz (R1, R2).
- **Doku:** Neuer Abschnitt „Startseite“ in architecture.md genau und knapp (Uhr, Speicher, Gesten, Ebenen,
  Bedienungshilfen), „Symbole“/Kalendertag nachgezogen, design.md-Tabelle 1:1 zur Schritt-Datei, Annahmen in plan.md,
  CHANGELOG unter *Unreleased*.

## Status früherer Befunde

Erster Versuch, keine früheren Befunde.

## Neue Befunde

| Kennung | Schweregrad | Datei:Zeile | Befund |
|---|---|---|---|
| R1 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/HomeScreen.kt:289` | Ein belegter Platz nutzt `combinedClickable` ohne `onLongClickLabel`: TalkBack sagt nur das allgemeine „Doppeltippen und halten“, während der leere Platz „App wählen …“ ansagt. Vorschlag: `onLongClickLabel` (z. B. „Platz ändern“ oder „App wählen …“) und `onClickLabel` setzen. |
| R2 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/HomeScreen.kt:297` | Der leere Platz erkennt das lange Drücken mit `detectTapGestures`. Damit gibt es keine haptische Rückmeldung und keine Druckanzeige, anders als beim belegten Platz (`combinedClickable` mit Haptik). Gleiches Verhalten wäre mit `combinedClickable(onClick = {}, …)` und einer Semantik ohne Klick möglich, oder mit `LocalHapticFeedback` im `onLongPress`. |
| R3 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/settings/HomeStore.kt:31`, `clock/ClockSource.kt:23`, `LauncherViewModel.kt:363`/`:403` | Ohne Tests: der `ClassCastException`-Zweig und fremde Werte im Speicher, An- und Abmelden der Uhr samt Zone aus dem Broadcast, die gegenseitige Sperre `openSlotMenu`/`openHomeMenu` und „kein Schreiben vor dem Lesen“. Nur am Code geprüft, wie bei 01 R7, 03 R5 und 04 R4. Die Textform ist über die Review-Tests abgedeckt. |
| R4 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/HomeScreen.kt:80`, `:222` | Die Uhr ist in sp gesetzt (Vorgabe). Bei großer Systemschrift (bis 200 %) reichen die Spalten mit bis zu 10 Zeichen (z. B. さんじゅうきゅうふん) zusammen mit dem 88-sp-Tag weit nach unten und können auf kleinen Bildschirmen ins Dock ragen. Das Dock liegt darüber, sie werden nicht beschnitten. Spätestens mit den Kalender-Listen (06) wird es eng. Vorschlag: als Annahme in design.md festhalten (Verhalten bei großer Schrift) oder die Spalten im verfügbaren Raum begrenzen. |

Geprüft ohne Befund: Hiragana aller Wochentage, Monate, Stunden und Minuten; Uhrwechsel bei sichtbarer Startseite
(Minute, Datum, Zeitzone, 24-h-Umstellung über `ACTION_TIME_CHANGED`) samt Kalendertag; Robustheit des Speichers
gegen kaputte Werte; Wischen über Plätzen; langes Drücken Platz gegen Startmenü; Tippen durch Ebenen; `covered`
blendet die Startseite für Bedienungshilfen aus, solange eine Ebene offen ist; Zurück und Home schließen Menü und
Liste; die Suche der Auswahl-Liste beginnt bei jedem Öffnen leer; keine Modellnamen, keine internen Namen,
Co-Authored-By vorhanden.

## Was für 8.5 fehlt

Keine Punkte offen. R1–R4 sind Kleinigkeiten ohne Funktionsrisiko. Empfohlen: R1 und R2 im selben PR, R4 als
Annahme in design.md, R3 zusammen mit den übrigen offenen App-Tests (01 R7). Die Review-Tests sollten nach
`core/src/test` übernommen werden.
