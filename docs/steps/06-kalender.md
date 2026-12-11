# 06 – Kalender-Listen

Status: bestanden (Review 8.85, Versuch 1)
Abhängig von: 05 (Startseite)
Komplexität: komplex

## Ziel

Die beiden Listen der Startseite nach Entwurf A, gefüllt aus den Kalendern des Geräts: oben ganztägige Termine,
darunter Termine mit Uhrzeit. Atrium liest nur (`READ_CALENDAR`), speichert, loggt und verschickt nichts davon.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md` (Vorgaben, Annahmen), `docs/design.md` (Abschnitt „Startseite“)
- `docs/architecture.md`: Abschnitte „Startseite“ und „Berechtigungen“
- `core/src/main/kotlin/de/axelcypher/atrium/core/HiraganaClock.kt` (Vorbild für Logik mit `java.time` in `core`)
- `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt` (Uhr: `now`, `refreshClock`), `MainActivity.kt`
- `app/src/main/kotlin/de/axelcypher/atrium/ui/HomeScreen.kt`, `ui/LauncherScreen.kt` (`LauncherState`,
  `LauncherActions`)
- `app/src/main/kotlin/de/axelcypher/atrium/clock/ClockSource.kt` (Vorbild für An- und Abmelden mit `onStart`/`onStop`)
- `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`

## Inhalt der Listen (Logik in `core`)

Werte aus Entwurf A, solange der Auftraggeber nichts anderes sagt (gefragt am 11.12.2026):

- **Zeitraum:** heute und die folgenden 6 Tage (7 Tage). Gemeint ist das Datum, nicht 7 × 24 Stunden.
- **Oben, ganztägig:** höchstens 3 Einträge. Ein Termin zählt, wenn er heute noch läuft oder im Zeitraum beginnt
  (ein mehrtägiger Termin, der gestern begann, steht also mit seinem Anfangsdatum da). Sortiert nach Anfang, dann
  Titel.
- **Unten, mit Uhrzeit:** höchstens 5 Einträge. Ein Termin zählt, solange er nicht zu Ende ist und im Zeitraum
  beginnt; ein laufender Termin bleibt bis zu seinem Ende stehen. Sortiert nach Anfang, dann Titel.
- **Kalender:** alle Kalender, die im Kalender des Geräts sichtbar geschaltet sind (`Calendars.VISIBLE`). Die Auswahl
  trifft man dort; eine eigene Auswahl in Atrium gibt es nicht.
- Abgesagte Termine (`STATUS_CANCELED`) und Termine, denen der Nutzer selbst abgesagt hat
  (`SELF_ATTENDEE_STATUS` = abgelehnt) fehlen.
- Ein leerer Titel wird zu „(Ohne Titel)“ (Text in `app`).

`Agenda` in `core` bekommt eine Liste von Einträgen ohne Android-Typen (Titel, ganztägig ja/nein, Anfang und Ende
als `LocalDateTime` bzw. bei ganztägigen als `LocalDate`, Ende exklusiv) und `now`, und liefert die beiden Listen.
`app` wandelt um: ganztägige Termine liegen im Kalender als UTC-Mitternacht und werden in UTC gelesen, alle anderen in
der Zeitzone des Geräts.

## Aussehen nach Entwurf A

| Element | Wert |
| --- | --- |
| Lage | 456 unter der Statusleiste (wie im Entwurf), links und rechts 26; die zwei Listen untereinander, 12 Abstand; bei wenig Platz nach oben, aber nie über Schnellzugriffe und Datum (Review R1) |
| Zeile | 19 hoch, 13.5 sp; drei Spalten mit 8 Abstand: Wochentag kurz (30 breit), dann Datum `TT/MM` (ganztägig) bzw. Uhrzeit `HH:mm` (44 breit, Ziffern gleich breit), dann der Titel halbfett, eine Zeile mit „…“ |
| Farben | Wochentag und Datum/Uhrzeit `#E8E8E8`, Titel Weiß; Textschatten wie bei Datum und Uhrzeit der Startseite |
| Wochentag | Kurzform der Gerätesprache mit Punkt wie im Entwurf („Mo.“, „Di.“ …), aus `java.time` |

- Keine Termine: Die Liste bleibt leer, ohne Hinweis.
- **Ohne Berechtigung** steht an der Stelle der Listen eine Zeile „Kalender freigeben“ im selben Stil. Tippen fragt die
  Berechtigung ab (System-Dialog). Hat das System weitere Nachfragen gesperrt, öffnet Tippen die App-Info von Atrium.
  Nimmt der Nutzer die Berechtigung später weg, erscheint die Zeile wieder. Beim Start fragt Atrium nicht von selbst.
- **Tippen** auf einen Termin öffnet ihn in der Kalender-App (`ACTION_VIEW` auf den Termin mit Anfang und Ende der
  Instanz). Gibt es keine App dafür, kommt eine kurze Meldung wie beim Starten einer App.
- **Bedienungshilfen** lesen eine Zeile als Wochentag ausgeschrieben, Datum bzw. Uhrzeit und Titel vor.
- Langes Drücken auf die Listen öffnet wie überall neben den Plätzen das Startmenü; Wischen nach oben öffnet das
  App-Menü.

## Aktualisierung und Datenschutz

- Gelesen wird über `CalendarContract.Instances` (Serien sind dort schon aufgelöst), im Hintergrund, nur solange die
  Activity gestartet ist: in `onStart`, wenn sich der Kalender ändert (`ContentObserver` auf
  `CalendarContract.CONTENT_URI`, mit Nachfahren, angemeldet von `onStart` bis `onStop`) und wenn das Datum wechselt.
  Viele Meldungen kurz hintereinander ergeben höchstens ein weiteres Lesen (wie beim Laden der Apps).
- Mit jeder Minute der Uhr (Schritt 05) filtert `Agenda` die gelesenen Einträge neu nach `now`, ohne neu zu lesen;
  so verschwindet ein beendeter Termin.
- Die Einträge liegen nur im Speicher des ViewModels. Sie werden nie in Dateien, SharedPreferences, Logs oder
  Absturzmeldungen geschrieben; Fehler beim Lesen werden ohne Titel oder andere Inhalte geloggt.
- Neue Berechtigung nur `READ_CALENDAR`. Kein Schreiben in den Kalender, kein Internet.

## Nicht in diesem Schritt

Eigene Auswahl der Kalender in Atrium, Farben der Kalender, Symbole je Art (Termin oder Folge), mehr als eine Zeile je
Termin, Einstellungen für Zeitraum und Anzahl (Schritt 08, falls gewünscht).

## Akzeptanzkriterien

- Tests in `core` für `Agenda`: Zeitraum (Datumsgrenze, nicht 7 × 24 Stunden), laufende ganztägige und laufende
  Termine mit Uhrzeit, beendete Termine fallen weg, Sortierung, Höchstzahlen 3 und 5, mehrtägige Termine,
  Sommerzeit-Wechsel im Zeitraum.
- Startseite zeigt beide Listen nach den Maßen oben; ohne Berechtigung „Kalender freigeben“, nach Freigabe die Listen.
- Ändert sich ein Termin im Kalender, folgt die Liste ohne Neustart; ein beendeter Termin verschwindet zur Minute.
- Manifest: nur `READ_CALENDAR` neu.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün.
- `docs/architecture.md` (Abschnitt „Startseite“ bzw. neuer Abschnitt „Kalender“, „Berechtigungen“), `docs/design.md`,
  `docs/plan.md` (Status, Annahmen) und `CHANGELOG.md` (*Unreleased*) aktualisiert.

## Annahmen (in `docs/plan.md` unter „Annahmen“ übernehmen)

- Zeitraum 7 Tage, oben höchstens 3, unten höchstens 5 Einträge, alle im Gerätekalender sichtbaren Kalender (Werte aus
  Entwurf A, bis der Auftraggeber anders entscheidet).
- Tippen auf einen Termin öffnet ihn in der Kalender-App.
- Ohne Berechtigung fragt Atrium erst auf Tippen, nicht beim Start.
