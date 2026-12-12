# 23 – Termin mit URL öffnet die URL

Status: Review
Abhängig von: 06 (Kalender), 08 (Kalender-Optionen)
Komplexität: einfach

## Ziel

Der Auftraggeber abonniert Kalender per ICS (Sync über ICSx5). Solche Termine tragen oft eine URL (Feld `URL` aus der
ICS-Datei). Tippen auf einen Termin in Atriums Kalenderlisten soll diese URL öffnen, wenn sie gesetzt ist, sonst wie
bisher den Termin in der Kalender-App (Wunsch vom 12.12.2026). Ausdrücklich **nicht** gewünscht: Links aus der
Beschreibung oder dem Ort des Termins.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md` (Datenschutz), `docs/plan.md`, `docs/architecture.md`: Abschnitt „Kalender“
- `app/src/main/kotlin/de/axelcypher/atrium/calendar/CalendarReader.kt`, `CalendarSource.kt`, `EventSelection.kt`
- `core/src/main/kotlin/de/axelcypher/atrium/core/Agenda.kt` (`AgendaEntry`) und Tests
- wo Tippen auf einen Termin behandelt wird (`ui/HomeAgenda.kt`, `MainActivity.kt`, `LauncherViewModel.kt`)

## Umfang

1. **Herkunft klären (Web-Recherche):** Wo ICSx5 (bzw. ical4android/synctools von bitfire) das `URL`-Feld eines
   Termins ablegt: Android hat dafür keine Spalte; vermutlich `CalendarContract.ExtendedProperties` mit einem eigenen
   Namen (z. B. `vnd.ical4android.url`). Namen aus dem Quelltext belegen und in der Doku nennen. Andere Sync-Apps
   (DAVx⁵ nutzt dieselbe Bibliothek) gelten mit.
2. **Lesen:** Beim Lesen der Termine für die Listen die URL je Termin mitlesen (ein Abfrage-Durchgang über
   `ExtendedProperties` für die gezeigten Termine, nicht je Termin eine Abfrage). Nur `http`/`https` mit Host gelten;
   alles andere (andere Schemata, kaputte Werte, zu lang) gilt als „keine URL“. Die Prüfung ist eine reine Funktion in
   `core` mit Tests.
3. **Tippen:** Mit URL öffnet `ACTION_VIEW` die URL (Browser bzw. passende App), ohne URL wie bisher der Termin. Für
   Bedienungshilfen sagt die Aktion, was passiert („Link öffnen“ statt „Termin öffnen“). Lässt sich nichts öffnen, eine
   kurze Meldung.
4. **Datenschutz:** Die URL bleibt nur im Speicher wie der Rest des Termins, wird nie gespeichert oder geloggt, und
   Atrium ruft sie nie selbst ab (nur der Browser beim Tippen).
5. **Doku:** `docs/architecture.md` („Kalender“), `docs/plan.md` (Status, Annahme), CHANGELOG (*Unreleased*).

## Akzeptanzkriterien

- Termine mit URL öffnen beim Tippen die URL, Termine ohne URL den Termin; Links aus Beschreibung oder Ort spielen keine
  Rolle.
- Tests in `core` für die Prüfung der URL.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün
- Code-Doku in `docs/` aktualisiert
