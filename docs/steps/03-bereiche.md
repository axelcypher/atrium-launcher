# 03 – Bereiche und versteckte Apps

Status: bestanden (Review 8.9, Versuch 1)
Abhängig von: 01, 02
Komplexität: komplex

## Ziel

Apps sind im App-Menü nach Bereichen geordnet (heute Tabs und Ordner in Nova), jede App steht in
genau einem Bereich. Apps lassen sich verstecken und wieder zeigen. Das Arbeitsprofil erscheint als
eigener Bereich „Geschäftlich“. Zuordnung und versteckte Apps bleiben über Neustarts erhalten.

## Kontext (nur diese Dateien lesen)

- docs/plan.md (Vorgaben, Zeilen 03 und 10)
- docs/architecture.md
- docs/design.md
- core/src/main/kotlin/de/axelcypher/atrium/core/AppEntry.kt, AppSearch.kt
- app/src/main/kotlin/de/axelcypher/atrium/apps/InstalledApps.kt
- app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt
- app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt, LauncherScreen.kt
- app/src/main/kotlin/de/axelcypher/atrium/MainActivity.kt

## Begriffe

- **Bereich:** benannte Gruppe von Apps mit fester Reihenfolge der Bereiche. Ein Bereich hat eine
  stabile Kennung (unabhängig vom Namen) und einen Namen (1–40 Zeichen, getrimmt, eindeutig ohne
  Rücksicht auf Groß- und Kleinschreibung).
- **„Apps“:** Standardbereich. Jede App ohne Zuordnung steht dort; er lässt sich nicht löschen.
- **„Geschäftlich“:** ergibt sich automatisch aus dem Arbeitsprofil (alle Apps mit `isWork`); er
  wird nicht gespeichert, Apps lassen sich weder hinein- noch herausschieben. Ohne Arbeitsprofil
  fehlt er.

## Umfang

- **`core`** (ohne Android, mit Tests):
  - `Areas`: Liste der Bereiche (Kennung, Name, Reihenfolge), Zuordnung `AppKey` → Bereich,
    Menge versteckter `AppKey`s. Unveränderlich; Änderungen liefern einen neuen Wert:
    Bereich anlegen, umbenennen, löschen (seine Apps fallen nach „Apps“), verschieben; App einem
    Bereich zuordnen; App verstecken und zeigen. Ungültige Eingaben (leerer oder doppelter Name,
    unbekannte Kennung) werden abgewiesen, ohne den Zustand zu ändern.
  - Gruppierung: aus App-Liste (sortiert wie bisher) und `Areas` die Abschnitte für das Menü
    bilden: Bereiche in ihrer Reihenfolge, darin die Apps alphabetisch, versteckte Apps weggelassen,
    leere Bereiche weggelassen, „Geschäftlich“ zuletzt. Zuordnungen zu Apps, die es nicht (mehr)
    gibt, bleiben erhalten (die App kann zurückkommen), stören aber nicht.
  - Suche: versteckte Apps erscheinen nicht in der Suche. Bei aktiver Suche wird nicht nach
    Bereichen gruppiert, sondern wie bisher nach Treffergüte gereiht.
  - Speicherform: JSON mit Versionsfeld (`"version": 1`), robust gegen unbekannte Felder, kaputte
    Einträge fallen einzeln weg (kaputte Datei = leerer Zustand, nie Absturz). Bibliothek:
    `kotlinx-serialization-json` (Plugin `org.jetbrains.kotlin.plugin.serialization`, im
    Versionskatalog), Versionen passend zu Kotlin 2.4.
- **`app`**:
  - `AreaStore`: liest und schreibt die Datei `areas.json` in `filesDir` (atomar: in eine
    Nachbardatei schreiben, dann umbenennen), im Hintergrund; schreibt nach jeder Änderung.
  - `LauncherViewModel`: hält `Areas`, liefert dem Menü die Abschnitte; Aktionen zum Zuordnen,
    Verstecken, Zeigen und Anlegen eines Bereichs.
  - **App-Menü:** Liste mit Überschrift je Bereich (schlicht; die vier Layouts folgen in Schritt
    04). Langes Drücken auf eine App: „App-Info“ (wie bisher), „Bereich …“ (Auswahl aus den
    Bereichen und „Neuer Bereich …“ mit Namensfeld) und „Verstecken“. Für Apps aus „Geschäftlich“
    entfällt „Bereich …“.
  - **Versteckte Apps:** Eintrag „Versteckte Apps“ im Startmenü (langes Drücken auf den
    Startbildschirm), öffnet eine Liste der versteckten Apps; Tippen startet, langes Drücken
    „Wieder zeigen“.
  - **Arbeitsprofil pausiert:** Apps aus „Geschäftlich“ bleiben sichtbar, werden aber gedämpft
    gezeigt (Textfarbe gedämpft, Symbol 40 % deckend); Tippen startet wie bisher (das System fragt
    dann selbst). Den Zustand liefert `UserManager.isQuietModeEnabled(user)`; neu bestimmt beim
    Neuladen (die Profil-Broadcasts lösen das schon aus).
  - **Profilarten** (Befund R3 aus Review 01): ab Android 15 (API 35)
    `LauncherApps.getLauncherUserInfo(user).userType`: nur `UserManager.USER_TYPE_PROFILE_MANAGED`
    gilt als Arbeitsprofil; ein Klon-Profil (`USER_TYPE_PROFILE_CLONE`) wird wie das Hauptprofil
    behandelt, aber mit dem Hinweis „Klon“ statt „Arbeit“; ein privates Profil
    (`USER_TYPE_PROFILE_PRIVATE`) wird übersprungen (Atrium hat dafür keine Berechtigung und zeigt
    es nicht). Unter API 35 bleibt es bei „jedes weitere Profil = Arbeit“. `AppEntry` bekommt dafür
    statt `isWork: Boolean` eine Profilart (Haupt, Arbeit, Klon); Sortierung: Haupt, Klon, Arbeit.
- Nicht dabei: Import aus Nova (Schritt 10, sobald eine Nova-Sicherung als Vorlage vorliegt; die
  Datenstruktur hier muss ihn aber aufnehmen können: Bereiche mit Namen und Reihenfolge,
  Zuordnungen, versteckte Apps); Bereiche umbenennen, löschen und sortieren in den Einstellungen
  (08; die Logik dafür gehört aber schon hierher nach `core`); Layouts 1b/1c/4c (04).

## Akzeptanzkriterien

- Tests in `core`: alle Änderungen an `Areas` inkl. abgewiesener Eingaben, Gruppierung
  (Reihenfolge, leere Bereiche, versteckte Apps, „Geschäftlich“, verwaiste Zuordnungen), Suche
  ohne versteckte Apps, JSON hin und zurück, kaputtes und fremdes JSON, Profilarten in Sortierung.
- Zuordnung und versteckte Apps überstehen einen Neustart der App; eine kaputte `areas.json`
  führt zu leerem Zustand statt Absturz.
- Langes Drücken bietet „Bereich …“ und „Verstecken“; „Versteckte Apps“ im Startmenü zeigt und
  startet versteckte Apps und kann sie wieder zeigen.
- Pausiertes Arbeitsprofil: „Geschäftlich“ bleibt sichtbar, gedämpft.
- Keine neue Berechtigung, keine Internet-Berechtigung, nichts verlässt das Gerät.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün, keine Warnungen.
- Code-Doku in `docs/` aktualisiert (`architecture.md` Abschnitte „Bereiche“ und „Apps“,
  `design.md` für Überschriften und gedämpfte Apps).
