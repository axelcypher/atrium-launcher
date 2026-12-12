# 20 – Eigener Name und eigenes Symbol je App

Status: bestanden (Review 9.0, Versuch 1)
Abhängig von: 14 (Symbol-Auswahl)
Komplexität: komplex

## Ziel

Wie in Nova soll jede App einen eigenen Namen und ein eigenes Symbol bekommen können (Vorgabe vom 12.12.2026:
Grundfunktionen eines Launchers, docs/plan.md „Vorgaben“). Beides wird im Menü nach langem Drücken auf die App
eingestellt und gilt überall, wo die App erscheint. Das Menü selbst baut Schritt 16 parallel um; dieser Schritt fügt
nur seine zwei Einträge hinzu.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md`, `docs/design.md` (Dialoge, „Symbol-Auswahl“)
- `docs/architecture.md`: Abschnitte „Apps“, „Bereiche“ (Speichern als JSON), „App-Menü“, „Symbole“, „Suche“
- `core/src/main/kotlin/de/axelcypher/atrium/core/AppEntry.kt`, `AreasJson.kt`, `Areas.kt` (`AreaIcon`),
  `IconChoice.kt`, `AppSearch.kt`, `AlphabetIndex.kt`, `MenuContent.kt` und ihre Tests
- `app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt` (`AppActions`), `ui/IconPicker.kt`, `ui/AreaEditing.kt`
  (Dialog zum Umbenennen eines Bereichs als Vorbild)
- `icons/AppIcons.kt`, `icons/IconPacks.kt`, `icons/AreaIconTarget.kt`, `areas/AreaStore.kt`,
  `apps/InstalledApps.kt`, `LauncherViewModel.kt`, `MainActivity.kt`
- `app/src/main/res/values/strings.xml`

## Umfang

1. **Modell in `core`:** `AppOverrides` (je `AppKey` ein eigener Name und/oder ein eigenes Symbol, das Symbol wie bei
   Bereichen eine Zeichnung aus einem Icon-Pack oder das Symbol einer anderen App) mit JSON-Form samt Version, Grenzen
   (Name höchstens 50 Zeichen, getrimmt, leer = zurücksetzen; Zahl der Einträge begrenzt) und Tests. Kaputte oder
   fremde Daten kosten nur den betroffenen Eintrag.
2. **Speichern:** eigener Store in `SharedPreferences` (wie `AreaStore`), gelesen beim Start, geschrieben bei jeder
   Änderung. Einträge für Apps, die nicht mehr installiert sind, fallen erst weg, wenn die App-Liste vollständig geladen
   ist (wie bei Bereichen), damit ein kurz fehlendes Profil nichts löscht.
3. **Menüeinträge** in `AppActions` (App-Menü und, über Schritt 16, auch auf der Startseite): „Umbenennen …“ (Dialog
   mit vorbelegtem Namen, Hinweis auf den Originalnamen, „Zurücksetzen“) und „Symbol ändern …“ (die Symbol-Auswahl aus
   Schritt 14 für eine App statt eines Bereichs, mit „Originalsymbol“ als erster Wahl).
4. **Wirkung überall:** Name in allen Layouts, Suchtreffern, auf der Startseite und für Bedienungshilfen; Sortierung
   und Buchstaben-Index (A–Z, Leiste) nach dem eigenen Namen; die Suche findet eigenen und Originalnamen. Das eigene
   Symbol ersetzt Stufe 1 aus „Symbole“ (fehlt die Zeichnung oder das Pack, gilt die normale Reihenfolge); der
   Zwischenspeicher wird für die App neu geladen, wenn sich ihr Symbol ändert.
5. **Doku:** `docs/architecture.md` (Apps, Symbole, Suche), `docs/design.md` (Dialog „Umbenennen“), `docs/plan.md`
   (Status), CHANGELOG (*Unreleased*).

Nicht dazu: das Popup selbst, Verknüpfungen, Deinstallieren (Schritt 16); Sichern der Werte (Schritt 13).

## Akzeptanzkriterien

- Umbenennen und Symbol ändern wirken sofort in allen Layouts, in der Suche und auf der Startseite und überstehen einen
  Neustart; Zurücksetzen stellt das Original wieder her.
- A–Z und Leiste ordnen nach dem eigenen Namen; die Suche findet beide Namen.
- Tests in `core` für Modell, JSON (auch kaputte Daten) und die Anwendung auf Sortierung und Suche.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün
- Code-Doku in `docs/` aktualisiert

## Nach dem Review (12.12.2026)

Bericht: [docs/reviews/20-app-name-und-symbol-attempt-1.md](../reviews/20-app-name-und-symbol-attempt-1.md). Behoben:

- R1: Verschwindet die App, schließen Symbol-Auswahl und Dialog „App umbenennen“ ganz und erscheinen nicht wieder, wenn
  sie zurückkommt.
- R2: Nach der Frist räumt das ViewModel nur mit der zuletzt geladenen Liste erneut auf, statt alles neu zu laden.
- R3 (teilweise): Die Anwendung auf die gezeigte Liste ist `AppOverrides.applyTo` in `core` mit Tests; der Menü-Test
  prüft diese Funktion. Der Rest der Verdrahtung in `app` bleibt ohne Tests (offener Punkt, wie 01 R7).
- R4: `applyOverrides` steht neben `InstalledApp`, die neuen Eigenschaften vor dem `init`-Block, beide Namensdialoge
  nutzen `NameDialog`.
- R5: Modultabelle in `docs/architecture.md` nachgezogen.
- R6: Ohne eigenes Symbol ist die Zelle der App selbst unter „Apps“ hell hinterlegt wie „Originalsymbol“.

Die Review-Tests stehen in `core/src/test` (`AppOverridesReviewTest`).
