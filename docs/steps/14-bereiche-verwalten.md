# 14 – Bereiche verwalten

Status: bestanden (Review 9.0, Versuch 1)
Abhängig von: 03 (Bereiche), 04 (Layouts), 08 (Einstellungen)
Komplexität: komplex

## Ziel

Der Auftraggeber will die Bereiche des App-Menüs selbst ordnen und gestalten wie die Tabs in Nova (Rückmeldung vom
12.12.2026: „Ich muss die Reihenfolge der Bereiche in Atrium anpassen können“, „Wie setz ich für App-Bereiche Icons?“).
Dieser Schritt macht Reihenfolge, Name, Löschen und ein Symbol je Bereich einstellbar.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md`, `docs/design.md` (Einstellungen, Layouts, Dialog „Neuer Bereich“)
- `docs/architecture.md`: Abschnitte „Bereiche“, „Einstellungen“, „App-Menü“, „Symbole“
- `core/src/main/kotlin/de/axelcypher/atrium/core/Areas.kt` (`create`, `rename`, `delete`, `move` gibt es schon),
  `AreasJson.kt`, `Monogram.kt`, `IconPackFilter.kt` und ihre Tests
- `app/src/main/kotlin/de/axelcypher/atrium/ui/SettingsPage.kt`, `ui/LauncherScreen.kt`, `ui/MenuLayouts.kt`
  (Kopfzeilen im Akkordeon, `RailButton`), `ui/AppMenu.kt` (Dialog „Neuer Bereich“, langes Drücken)
- `app/src/main/kotlin/de/axelcypher/atrium/icons/` (wie Whicons geladen wird), `LauncherViewModel.kt` (Bereiche)
- `app/src/main/res/values/strings.xml`

## Umfang

1. **Einstellungen, Abschnitt „Bereiche“** (unter „App-Menü“): alle Bereiche in ihrer Reihenfolge, „Geschäftlich“
   (Arbeitsprofil) eingeschlossen, je Zeile Symbol (oder Kürzel), Name und ein Griff zum Ziehen. Langes Drücken auf den
   Griff und Ziehen ordnet um; die Reihenfolge gilt sofort in allen vier Layouts. Darunter „Neuer Bereich …“ (derselbe
   Dialog wie bisher).
2. **Tippen auf einen Bereich** öffnet ein kleines Menü bzw. eine Detailansicht: „Umbenennen …“ (Dialog wie „Neuer
   Bereich“ mit vorbelegtem Namen, gleiche Prüfungen), „Symbol …“ (Auswahl, Punkt 3), „Symbol entfernen“ (wenn gesetzt),
   „Löschen“ (mit Rückfrage; seine Apps gehen in den Standardbereich „Apps“). „Apps“ und „Geschäftlich“ lassen sich
   umbenennen, mit Symbol versehen und verschieben, aber nicht löschen.
3. **Symbol-Auswahl:** alle Symbole des Icon-Packs Whicons (die Liste der Zeichnungen, die das Pack selbst anbietet,
   z. B. `res/xml/drawable.xml`; sonst die Ziele aus `appfilter.xml`), als Raster mit Suchfeld (Suche im Namen der
   Zeichnung), dazu die Symbole der installierten Apps als zweite Quelle („Apps“). Ist Whicons nicht installiert, nur
   die Symbole der Apps. Gespeichert wird nur ein Verweis (Paket des Icon-Packs + Name der Zeichnung, bzw. `AppKey`),
   nie eine Bitmap.
4. **Anzeige:** Wo heute das Kürzel des Bereichs steht (Kopfzeile im Akkordeon, Knopf der Leiste in 4c), steht das
   Symbol, wenn eines gesetzt ist; in der gleichen Größe wie das Kürzel bzw. passend in die vorhandene Fläche, weiß wie
   alle Symbole. Fehlt das Symbol (Pack deinstalliert, App weg), steht wieder das Kürzel.
5. **Auch im App-Menü:** langes Drücken auf die Kopfzeile eines Bereichs (Akkordeon) bzw. seinen Knopf in der Leiste
   (4c) öffnet dasselbe Menü wie in Punkt 2, dazu „Nach vorn“/„Nach hinten“ zum Verschieben ohne Einstellungen.
6. **Modell und Speicherung:** `Area` bekommt ein optionales Symbol (Verweis wie oben), `Areas` eine Funktion zum Setzen
   und Entfernen; `AreasJson` speichert es abwärtskompatibel (alte Dateien ohne Symbol lesen sich wie bisher, Version
   hochzählen, falls das Format es verlangt). Die Reihenfolge von „Geschäftlich“ ist bisher fest „zuletzt“: Sie wird
   wie die anderen Bereiche gespeichert und verschiebbar (Standard weiter zuletzt).
7. **Bedienungshilfen:** Zeilen mit Aktionen „Nach oben verschieben“/„Nach unten verschieben“ statt Ziehen; Symbol-Raster
   mit Namen der Zeichnung als Beschreibung.

Nicht dazu: Ordner (Schritt 18), Hintergrund des App-Menüs (Schritt 15), Symbole einzelner Apps ändern (Schritt 16).

## Akzeptanzkriterien

- Reihenfolge, Name, Löschen und Symbol eines Bereichs lassen sich in den Einstellungen und per langem Drücken im
  App-Menü ändern, gelten sofort in allen Layouts und bleiben über Neustarts.
- Alte `areas.json` ohne Symbol und mit „Geschäftlich“ zuletzt lesen sich unverändert; Tests in `core` dafür und für
  Verschieben (auch „Geschäftlich“), Symbol setzen/entfernen, Löschen mit Umzug der Apps.
- Symbol-Auswahl zeigt Whicons-Zeichnungen und App-Symbole, mit Suche; fehlendes Symbol fällt aufs Kürzel zurück.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün, keine neuen Warnungen.
- Doku aktualisiert: `docs/architecture.md` („Bereiche“, „Einstellungen“, „Symbole“, „App-Menü“), `docs/design.md`,
  `docs/plan.md` (Annahme „Bereiche haben keine eigenen Symbole“ ersetzen), `CHANGELOG.md` (Unreleased). Nur erfundene
  Namen in Tests (`org.example.*`).
