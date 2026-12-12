# 08 – Einstellungen und Kalender-Optionen

Status: bestanden (Review 9.1, Versuch 1)
Abhängig von: 04 (Layouts), 06 (Kalender-Listen)
Komplexität: komplex

## Ziel

Eine Einstellungsseite für Atrium mit den Kalender-Optionen, die der Auftraggeber am 12.12.2026 gewählt hat
(Karte „Kalender, Zeitraum, Anzahl“), und der Wahl des Layouts des App-Menüs (Vorgabe: „alle vier Layouts sind in den
Einstellungen wählbar“). Sichern und Wiederherstellen als Datei ist nicht mehr Teil dieses Schritts (eigener Schritt 13).

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md` (Vorgaben, Annahmen), `docs/design.md`
- `docs/architecture.md`: Abschnitte „Startbildschirm“, „Kalender“, „App-Menü“ (Unterpunkt „Wahl und Speicherung“),
  „Berechtigungen“
- `core/src/main/kotlin/de/axelcypher/atrium/core/Agenda.kt` und seine Tests
- `app/src/main/kotlin/de/axelcypher/atrium/calendar/CalendarReader.kt`, `calendar/CalendarSource.kt`
- `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt` (Kalender: `refreshCalendar`, `readCalendar`,
  `agenda`; Layout: `chooseLayout`, `setLayout`, `choosingLayout`)
- `app/src/main/kotlin/de/axelcypher/atrium/settings/MenuLayoutStore.kt` (Vorbild für Speichern)
- `app/src/main/kotlin/de/axelcypher/atrium/ui/LauncherScreen.kt` (Startmenü, Ebenen, `blockTouchesBelow`),
  `ui/HiddenApps.kt` (Vorbild für eine Ebene mit Titel und Liste), `MainActivity.kt` (Kalender-Berechtigung)
- `app/src/main/res/values/strings.xml`, `app/src/main/res/xml/data_extraction_rules.xml`

## Umfang

1. **Einstellungsseite** als Ebene in `LauncherScreen` wie „Versteckte Apps“ (gleiche Abdunklung, Titel
   „Einstellungen“, scrollbare Liste; Zurück, Home-Taste und Ziehen am Listenanfang schließen sie). Das Startmenü
   bekommt den Eintrag „Einstellungen“ an der Stelle von „Layout des App-Menüs“; die Layout-Auswahl im Startmenü
   entfällt.
2. **Abschnitt „App-Menü“:** die vier Layouts wie bisher in der Auswahl (Namen „Akkordeon“, „A–Z“, „Leiste links“,
   „Leiste rechts“, das aktive mit Haken), gilt sofort, gespeichert wie bisher (`MenuLayoutStore`).
3. **Abschnitt „Kalender“:**
   - **Kalender:** alle Kalender des Geräts (`CalendarContract.Calendars`: Anzeigename, Konto), je ein Haken. Ohne
     eigene Wahl gelten wie bisher die in der Kalender-App sichtbaren (`VISIBLE = 1`) und sind angehakt; ein Eintrag
     „Wie in der Kalender-App“ (Haken) zeigt diesen Zustand. Ändert der Nutzer einen Haken, gilt ab dann seine Auswahl
     (auch in der Kalender-App ausgeblendete Kalender sind wählbar); „Wie in der Kalender-App“ antippen setzt zurück.
     Neue Kalender sind bei eigener Auswahl nicht automatisch dabei. Gelöschte Kalender fallen still heraus.
   - **Zeitraum:** „Tage voraus“ 1–31, Standard 7 (heute mitgezählt, wie `Agenda.DAYS`).
   - **Ganztägig höchstens** 0–10, Standard 3; **mit Uhrzeit höchstens** 0–10, Standard 5. 0 blendet die Liste aus.
   - Zahlen mit Knöpfen „−“ und „+“ (je 48 dp Tippfläche), Wert dazwischen; Grenzen ausgegraut.
   - Ohne Kalender-Berechtigung zeigt der Abschnitt statt der Kalenderliste „Kalender freigeben“ (gleiches Verhalten
     wie auf der Startseite); Zeitraum und Anzahl sind trotzdem einstellbar.
   - Jede Änderung gilt sofort: Die Startseite liest bzw. rechnet neu.
4. **Logik in `core`:** `AgendaOptions` (Tage, Höchstzahlen, Grenzen und Standardwerte als Konstanten, Werte außerhalb
   werden auf die Grenzen gezogen) und `Agenda.of(..., options)`; `Agenda.DAYS`/`MAX_*` werden zu den Standardwerten.
   Tests für Grenzen, 0 und Zeitraum ≠ 7. Bestehende Tests bleiben grün.
5. **Lesen:** `CalendarReader.read` nimmt Zeitraum und Auswahl (`null` = sichtbare, sonst Menge von Kalender-IDs:
   `CALENDAR_ID IN (…)`, leere Menge = keine Termine) und liest das Fenster passend zum Zeitraum. Neue Funktion für die
   Kalenderliste (nur `_ID`, `CALENDAR_DISPLAY_NAME`, `ACCOUNT_NAME`, `VISIBLE`), gelesen nur, solange die
   Einstellungsseite offen ist, im Hintergrund, nicht gespeichert. Die `CalendarSource` meldet Änderungen auch dafür.
6. **Speichern:** SharedPreferences `settings`: `calendar_days`, `calendar_max_all_day`, `calendar_max_timed` (Zahlen),
   `calendar_ids` (Menge der IDs als Text; fehlt der Schlüssel, gilt „Wie in der Kalender-App“). Nur IDs, keine Namen
   oder Konten. Unlesbare Werte gelten als Standard. Von der System-Sicherung ausgenommen wie bisher (Kommentar in
   `data_extraction_rules.xml` nachziehen: Sicherung als Datei kommt in Schritt 13).

Nicht dazu: Sichern und Wiederherstellen (Schritt 13), weitere Optionen (Lage oder Schrift der Listen, Symbolgrößen,
Kalender je Liste), Änderungen an Lage und Aussehen der Startseite (Schritt 12 läuft parallel und ändert
`ui/HomeScreen.kt`, `AgendaPlacement` und `HomeSlots`; diese Dateien hier nicht anfassen).

## Akzeptanzkriterien

- Startmenü → „Einstellungen“ öffnet die Seite; Layout-Wahl dort, nicht mehr im Startmenü.
- Kalenderauswahl, Zeitraum und Anzahl wirken sofort auf die Listen der Startseite und bleiben über Neustarts.
- Ohne eigene Auswahl verhält sich Atrium wie bisher (sichtbare Kalender, 7 Tage, 3/5).
- Datenschutz: Termine, Kalendernamen und Konten werden nie gespeichert oder geloggt; gespeichert sind nur IDs und
  Zahlen. Keine neue Berechtigung, kein Internet.
- Bedienungshilfen: Haken als `Role.Checkbox`, Layout-Wahl als `Role.RadioButton`, „−“/„+“ mit Namen („Tage weniger“
  usw.) und Wert vorgelesen; Überschriften der Abschnitte als `heading`.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün, keine neuen Warnungen.
- Doku aktualisiert: `docs/architecture.md` (neuer Abschnitt „Einstellungen“, „Kalender“, „App-Menü“ → „Wahl und
  Speicherung“, „Berechtigungen“ falls betroffen), `docs/design.md` (Einstellungsseite), `docs/plan.md` (Annahme zu
  den Kalender-Listen: jetzt einstellbar), `CHANGELOG.md` (Unreleased). Keine persönlichen Daten in Tests oder
  Beispielen (erfundene Kalendernamen, `example.org`).
