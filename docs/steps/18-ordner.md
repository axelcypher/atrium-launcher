# 18 – Ordner

Status: Review
Abhängig von: 14 (Bereiche), 16 (Popup, Ziehen), 17 (`HomeItem` auf Plätzen), 13 (Abschnitte der Sicherung)
Komplexität: komplex

## Ziel

Wie in Nova sollen Apps in Ordnern liegen können: im App-Menü innerhalb eines Bereichs und auf einem Platz der
Startseite (der Auftraggeber hatte in Nova Ordner im App-Menü, Abgleich vom 12.12.2026).

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md`, `docs/design.md` (Layouts, Startseite, Popup)
- `docs/architecture.md`: Abschnitte „Bereiche“, „App-Menü“, „Startseite“, „Popup einer App“, „Sicherung“
- `core/src/main/kotlin/de/axelcypher/atrium/core/Areas.kt`, `AreasJson.kt`, `MenuContent.kt`, `HomeSlots.kt`
  (`HomeItem`), `AppSearch.kt` und ihre Tests
- `ui/MenuLayouts.kt`, `ui/AppMenu.kt`, `ui/HomeScreen.kt`, `ui/AppPopup.kt`, `ui/SlotDrag.kt`, `LauncherViewModel.kt`,
  `MainActivity.kt`, `areas/AreaStore.kt`, `settings/HomeStore.kt`, die Sicherung aus Schritt 13

## Umfang

1. **Modell in `core`:** Ordner mit ID, Name (Grenzen wie Bereiche) und geordneten Apps. Im App-Menü gehört ein
   Ordner zu einem Bereich und steht dort an der Stelle seiner ersten App (bzw. alphabetisch nach Namen, wie Apps);
   auf der Startseite ist er ein `HomeItem.Folder`. Eine App steht höchstens in einem Ordner je Ort. Leere Ordner
   verschwinden, ein Ordner mit einer App bleibt (wie Nova). Speichern mit neuer Formatversion, alte Daten lesen sich
   unverändert. Tests.
2. **Anlegen:** Im Popup einer App „In Ordner …“ (bestehenden wählen oder „Neuer Ordner …“ mit Name); auf der
   Startseite zusätzlich App auf eine andere App ziehen und dort kurz halten legt einen Ordner mit beiden an.
3. **Anzeigen:** Ordner-Symbol aus bis zu vier kleinen Symbolen seiner Apps (weiß, Raster 2×2) in allen Layouts und
   auf der Startseite; Tippen öffnet ihn als Fläche über dem Inhalt (`AtriumColors.Sheet`, Name oben, Raster der Apps).
   Darin: Tippen startet, langes Drücken öffnet das Popup der App mit „Aus Ordner entfernen“, Ziehen ordnet innerhalb
   des Ordners oder zieht aus ihm heraus. Langes Drücken auf den Ordner: „Umbenennen …“, „Auflösen“.
4. **Suche** findet Apps in Ordnern wie alle anderen (Treffer zeigen die App, nicht den Ordner). Punkte (Schritt 07):
   Der Ordner trägt einen Punkt, wenn eine seiner Apps einen hat.
5. **Sicherung:** Ordner als eigener Abschnitt der Sicherung aus Schritt 13.
6. **Doku:** `docs/architecture.md`, `docs/design.md`, `docs/plan.md` (Status), CHANGELOG (*Unreleased*).

Nicht dazu: Ordner in Ordnern, Ordner-Vorschau als aufgeklappte Kachel.

## Akzeptanzkriterien

- Ordner lassen sich im App-Menü und auf der Startseite anlegen, öffnen, umbenennen, auflösen; Apps lassen sich
  hinein, heraus und innerhalb ordnen; alles übersteht einen Neustart und eine Sicherung.
- Tests in `core` für Modell, Speicherformat (alt und neu, kaputt), Anzeige im Menü und Suche.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün
- Code-Doku in `docs/` aktualisiert
