# 22 – Lucide-Symbole

Status: Review
Abhängig von: 14 (Symbol-Auswahl), 20 (eigene Symbole je App)
Komplexität: komplex

## Ziel

Whicons hat nur Symbole für bestimmte Apps; für Bereiche („Shopping“, „ÖPNV“, „Travel“) fehlen allgemeine Symbole.
Der Auftraggeber will dafür die Lucide-Symbole (Rückmeldung vom 12.12.2026, „so schnell wie möglich“): rund 1.500
Strich-Symbole, Lizenz ISC, passend zum Strich von Whicons. Sie kommen fest in Atrium mit und stehen in der
Symbol-Auswahl für Bereiche und eigene App-Symbole zur Wahl.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md`, `docs/design.md` („Symbol-Auswahl“)
- `docs/architecture.md`: Abschnitte „Bereiche“, „Symbole“, „Apps“ (eigene Symbole), „Sicherung“
- `core/src/main/kotlin/de/axelcypher/atrium/core/Areas.kt` (`AreaIcon`), `AreasJson.kt`, `AppOverridesJson.kt`,
  `IconChoice.kt` und ihre Tests
- `app/src/main/kotlin/de/axelcypher/atrium/ui/IconPicker.kt`, `icons/AreaIconTarget.kt`, `icons/AppIcons.kt`,
  `ui/MenuLayouts.kt` (wo Bereichssymbole gezeichnet werden), `LauncherViewModel.kt` (Symbol-Auswahl)

## Umfang

1. **Daten:** Lucide in fester Version vom npm-Registry holen (`lucide-static` o. ä., Version in der Doku und im
   Skript gepinnt). Ein Skript unter `tools/` (Python oder Kotlin-Skript, im Repo) wandelt alle SVGs in eine kompakte
   Asset-Datei (Name, Suchbegriffe/Tags, Pfaddaten; `circle`, `rect`, `line`, `polyline`, `polygon`, `ellipse` als
   Pfade). Erzeugte Datei und Lizenztext (ISC, mit Copyright-Vermerk von Lucide) liegen im Repo; die APK soll dadurch
   nur moderat wachsen (Größe in der Doku nennen).
2. **Modell:** `AreaIcon` bekommt eine Art `Lucide(name)`; Speicherformate von Bereichen und eigenen App-Symbolen lesen
   und schreiben sie (alte Daten unverändert lesbar, unbekannte Namen gelten als „kein Symbol“). Tests.
3. **Zeichnen:** weißer Strich wie die Lucide-Vorgabe (24er Raster, Strichbreite 2, runde Enden und Ecken), passend
   skaliert in Kopfzeile, Leiste, Einstellungen, Startseite und App-Symbol-Größe; Pfade einmal geparst und
   zwischengespeichert, Laden der Datei im Hintergrund.
4. **Symbol-Auswahl:** neuer Reiter „Lucide“ (bei Bereichen als erster, wenn Whicons fehlt), Raster mit Suche im Namen
   und in den Suchbegriffen (englisch; Hinweis im Suchfeld, z. B. „Suche auf Englisch, z. B. train“), dieselbe
   Bedienung und Bedienungshilfen wie die übrigen Reiter.
5. **Lizenz:** Einstellungen bekommen am Ende „Lizenzen“ mit dem Lizenztext von Lucide (einfache Seite oder Dialog).
6. **Doku:** `docs/architecture.md` (Symbole, Bereiche, Lizenz, Skript), `docs/design.md`, `docs/plan.md` (Status),
   CHANGELOG (*Unreleased*).

Nicht dazu: Symbole für Ordner (Schritt 18 zeigt dort die Apps), Einfärben, andere Symbol-Sammlungen.

## Akzeptanzkriterien

- In der Symbol-Auswahl von Bereichen und Apps gibt es den Reiter „Lucide“ mit Suche; ein gewähltes Symbol steht
  überall, wo der Bereich bzw. die App erscheint, und übersteht Neustart und Sicherung.
- Skript, Version und Lizenz sind im Repo nachvollziehbar.
- Tests in `core` für Modell, Speicherformate und Suche.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün
- Code-Doku in `docs/` aktualisiert
