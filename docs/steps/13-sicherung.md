# 13 – Sicherung

Status: bestanden (8.85)
Abhängig von: 08 (Einstellungen); läuft parallel zu 17 und vor 18
Komplexität: komplex

## Ziel

Wie in Nova soll sich die ganze Einrichtung von Atrium als Datei sichern und wiederherstellen lassen (neues Handy,
Neuinstallation). Die Datei legt der Nutzer selbst ab, wo er will; Atrium schickt nichts ins Netz.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md`, `docs/design.md` (Einstellungen, Dialoge)
- `docs/architecture.md`: Abschnitte „Einstellungen“, „Bereiche“ (Speichern), „Startseite“ (Speichern), „Gesten“,
  „Apps“ (eigene Namen und Symbole), „Berechtigungen“
- alle Stores: `app/src/main/kotlin/de/axelcypher/atrium/areas/AreaStore.kt`, `settings/*.kt`,
  `apps/AppOverrideStore.kt`; dazu `core/.../AreasJson.kt`, `AppOverridesJson.kt` als Vorbild für JSON mit Version
- `ui/SettingsPage.kt`, `LauncherViewModel.kt`, `MainActivity.kt`, `app/src/main/res/xml/data_extraction_rules.xml`,
  `app/src/main/res/values/strings.xml`

## Umfang

1. **Format in `core`:** eine JSON-Datei mit Formatversion, App-Version und je Bereich ein eigener Abschnitt: Bereiche
   und versteckte Apps, Plätze der Startseite, Layout des App-Menüs, Hintergrund des App-Menüs, Kalender-Optionen
   (Kalender-IDs sind gerätebezogen: beim Einspielen nur übernehmen, was es auf dem Gerät gibt, sonst „alle“), Gesten,
   eigene Namen und Symbole der Apps. Jeder Abschnitt nutzt das Format seines Stores, damit neue Felder nur an einer
   Stelle entstehen. Unbekannte Abschnitte (aus neueren Versionen) werden übersprungen, kaputte kosten nur ihren
   Abschnitt. Größe begrenzt (z. B. 1 MiB). Tests.
2. **Erweiterbar:** Ein neuer Store (z. B. Ordner in Schritt 18) meldet sich mit einem Abschnitt an einer Stelle an
   (Liste der Abschnitte); in `docs/architecture.md` beschreiben, wie.
3. **Einstellungen, Abschnitt „Sicherung“** (am Ende der Seite): „Sichern …“ öffnet `ACTION_CREATE_DOCUMENT`
   (Vorschlag `atrium-JJJJ-MM-TT.json`), „Wiederherstellen …“ `ACTION_OPEN_DOCUMENT`. Vor dem Einspielen eine Rückfrage
   mit kurzer Übersicht (z. B. „9 Bereiche, 11 Plätze, 4 eigene Namen“, Datum der Sicherung) und dem Hinweis, dass die
   jetzige Einrichtung ersetzt wird. Danach gilt alles sofort ohne Neustart. Fehler (falsches Format, zu groß, neuere
   Formatversion) als klare Meldung, nichts wird halb übernommen.
4. **Datenschutz:** Die Datei enthält nur Verweise (Pakete, Activities, Profile-Serien, IDs, Zahlen, Namen der
   Bereiche und eigene Namen), keine Kalendereinträge, Benachrichtigungen oder Namen von Verknüpfungen. Apps, die auf
   dem neuen Gerät fehlen, bleiben als Verweis stehen (wie heute). Android Auto Backup bleibt aus
   (`data_extraction_rules.xml` unverändert, außer der Hinweis auf Schritt 13).
5. **Doku:** `docs/architecture.md` (Abschnitt „Sicherung“), `docs/design.md`, `docs/plan.md` (Status), CHANGELOG
   (*Unreleased*).

Nicht dazu: automatische Sicherung, Cloud, Import aus Nova (Entscheidung vom 11.12.2026).

## Akzeptanzkriterien

- Sichern und Wiederherstellen auf demselben Gerät ergibt dieselbe Einrichtung (alle genannten Bereiche).
- Kaputte, fremde, zu große oder neuere Dateien werden abgelehnt oder teilweise übernommen, wie oben beschrieben,
  ohne Absturz und ohne halben Zustand.
- Tests in `core` für Format, Versionen, kaputte Daten und Kalender-IDs.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün
- Code-Doku in `docs/` aktualisiert

## Nach dem Review (12.12.2026)

Bericht: [docs/reviews/13-sicherung-attempt-1.md](../reviews/13-sicherung-attempt-1.md) (8.85, bestanden). Behoben:

- R1: Eigene Namen und Symbole von Apps, die beim Einspielen fehlen, bleiben, bis die App einmal erscheint;
  `AppOverrides.sweep` räumt nur Apps auf, die in dieser Sitzung schon geladen waren (Tests in `core`,
  `AppOverridesTest`). Annahme in `docs/plan.md` und Abschnitt „Sicherung“ in `docs/architecture.md` angepasst.
- R2: `HomeStore` und `MenuLayoutStore` lesen und schreiben über dieselben `decode`/`encode` wie ihr Abschnitt der
  Sicherung (Tests in `app/src/test`, `HomeStoreCodecTest`, `MenuLayoutCodecTest`).
- R3: Wirft ein Abschnitt beim Setzen, gehen er und die schon gesetzten auf den Stand vor dem Einspielen zurück, und
  „Wiederherstellen nicht möglich“ erscheint (`applyAll`).
- R4: Eine Formatversion jenseits von `Int` ergibt `NEWER_VERSION`.
- R5: Gelesen wird wirklich höchstens 1 MiB und ein Byte (`BackupFiles.readAtMost`).
- R6 bleibt Prüfpunkt am Gerät ((5) in `docs/architecture.md`, „Sicherung“).
- R7 teilweise: Vorbereiten, Setzen mit Zurücksetzen, Übersicht und Lesen mit Grenze sind ohne Android getestet
  (`BackupFlowTest`); Sperre gegen doppelte Aufträge und Entfernen der halben Datei brauchen Android (offen wie 01 R7).
