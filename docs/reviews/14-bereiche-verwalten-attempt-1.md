# Review Schritt 14 – Bereiche verwalten, Versuch 1

## Gegenstand

- Schritt `14-bereiche-verwalten`, Branch `step-14`, Commit `919ffde` („Bereiche verwalten (Schritt 14)“), Diff gegen
  `919ffde~1` (31 Dateien, +2164/−234).
- Reviewer: Claude, high (unabhängiger Review-Agent, ändert keinen Produktcode).

## Vorgehen

- Gelesen: Schritt-Datei `docs/steps/14-bereiche-verwalten.md`, `CLAUDE.md`, `docs/reviews/README.md`, der vollständige
  Diff (core: `Areas`, `AreasJson`, `IconChoice`, `IconPackFilter`, `RowDrag` und Tests; app: `LauncherViewModel`,
  `MainActivity`, `icons/AppIcons`, `icons/AreaIconTarget`, `icons/IconPacks`, `ui/AppMenu`, `ui/AreaEditing`,
  `ui/AreaSettings`, `ui/IconPicker`, `ui/LauncherScreen`, `ui/MenuLayouts`, `ui/SettingsPage`, `strings.xml`), die
  geänderten Stellen in `docs/architecture.md`, `docs/design.md`, `docs/plan.md` und `CHANGELOG.md`. Ganz gelesen nur
  `AreaEditing.kt`, `AreaSettings.kt`, `IconPicker.kt` (neu) sowie zum Abgleich `AreasJson.kt` alt/neu, der Ladepfad im
  `LauncherViewModel` (`handedOver`, `AreaStore.read`) und `AppIcons.loadShared`/`start`.
- Gebaut und geprüft: `./gradlew --no-daemon -q lint testDebugUnitTest :core:test :app:assembleDebug` → `rc=0`, keine
  Warnungen im Log (nur die Hinweise der JVM-Optionen).
- Eigene Tests unter `review-tests/` (siehe unten), vorübergehend nach `core/src/test` kopiert, ausgeführt (11 Tests,
  alle grün) und wieder entfernt. Für den Test „ältere Version liest neue Datei“ liegen die Quellen von `Areas.kt` und
  `AreasJson.kt` aus `919ffde~1` unverändert, nur ins Paket `de.axelcypher.atrium.core.legacy` verschoben, unter
  `review-tests/core/legacy/`.
- Kein Gerät, kein Emulator: Oberfläche (Ziehen, Menüs, Symbol-Auswahl, Bedienungshilfen) nur am Code geprüft.

## Kriterien und Noten

| Kriterium | Gewicht | Note | Begründung (kurz) |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | Modell, Lesen alter Dateien, `moveAmong` und Ziehen stimmen (auch in 3000 Zufallsfällen); kleine Lücken bei Fehlerarten (R1), Meldung vor dem Laden (R2), Rückweg auf ältere Version (R3) |
| Feature-Vollständigkeit | 20 % | 9.3 | Alle sieben Punkte des Umfangs umgesetzt; kleine Bedienlücken (R4, R5) |
| Datenschutz & Sicherheit | 15 % | 9.0 | Namen geprüft, nur aus dem geladenen Pack, Anzahl begrenzt, Zeichnen fängt alles ab, nur Verweise gespeichert, keine neue Berechtigung; Lesen der Liste ohne frühes Ende und ohne Schutz vor `Error` (R1) |
| Testqualität & Abdeckung | 15 % | 8.5 | Gute `core`-Tests (`AreasManageTest`, `RowDragTest`, `IconChoiceTest`, angepasste Alt-Tests); kein Test für „ältere Version liest neue Datei“, App-Teil ohne Tests (R7) |
| Codequalität & Architektur | 10 % | 9.0 | Logik in `core` (`moveAmong`, `RowDrag`, `IconChoice`), saubere Zusammenlegung `loadShared`, gemeinsame Dialoge; Suche normalisiert bei jeder Eingabe neu (R6) |
| Dokumentation | 10 % | 8.8 | Ausführlich und stimmig in allen geforderten Abschnitten; Modultabelle und zwei Aussagen ungenau (R3, R8) |

Gewichtete Rechnung:
0.30 × 9.0 + 0.20 × 9.3 + 0.15 × 9.0 + 0.15 × 8.5 + 0.10 × 9.0 + 0.10 × 8.8
= 2.70 + 1.86 + 1.35 + 1.275 + 0.90 + 0.88 = **8.97**

**Ergebnis: 8.97 – bestanden** (ab 8.5).

## Status früherer Befunde

Erster Versuch für diesen Schritt; keine früheren Befunde.

## Geprüft und in Ordnung (Auszug)

- **Alte `areas.json`:** ohne `icon` und ohne „Geschäftlich“ lesen sie sich unverändert, „Geschäftlich“ kommt hinten
  dazu (`Areas.of`, Test `alte Datei ohne Symbol …`). Ein alter Standardbereich namens „Geschäftlich“ heißt wie bisher
  „Apps“. Zuordnungen zu `work` fallen weg.
- **Ältere App liest neue Datei** (Review-Test mit den alten Quellen): `icon` wird übergangen (`ignoreUnknownKeys`,
  Einträge einzeln), „Geschäftlich“ verworfen (Name vergeben), Zuordnungen bleiben; umbenannt erscheint es als leerer
  Bereich und kommt nach dem Rückweg wieder als „Geschäftlich“ an. Die Entscheidung, die Fassung 1 zu behalten, ist
  begründet und dokumentiert.
- **Verschieben:** `moveAmong` setzt den Bereich direkt vor bzw. hinter das Ziel unter den gezeigten; Review-Test mit
  3000 Zufallsfällen (gezeigte Teilmenge, mehrere Fingerbewegungen): gezeigte Reihenfolge = gezogene, alle anderen
  behalten ihre Reihenfolge, Speichern und Lesen ändert nichts. „Geschäftlich“ lässt sich schrittweise ganz nach vorn
  bringen, am Rand abgewiesen.
- **Löschen/Umbenennen:** „Apps“ und „Geschäftlich“ nicht löschbar (`canDelete`, `WORK_AREA`), „Geschäftlich“ nicht
  zuordenbar (`assignable`, `assign`), Apps des gelöschten Bereichs stehen in „Apps“, Symbole der anderen bleiben.
  Ein neuer Bereich kommt vor „Geschäftlich“, solange das zuletzt steht.
- **Ohne Arbeitsprofil:** „Geschäftlich“ fehlt im Menü (leer) und in den Einstellungen (`workProfile`), bleibt in der
  Datei und behält seine Lage.
- **Icon-Pack:** Namen `[A-Za-z0-9_]{1,255}` (Konstruktor von `AreaIcon.Pack`, `IconChoice.Builder`), höchstens 20 000,
  gezeichnet nur aus dem gerade geladenen Pack (`packageName == icon.pack`), jeder Fehler beim Zeichnen (auch `Error`)
  ergibt `null` → Kürzel. Eigener Zwischenspeicher (1/16 Heap), `reload` leert beide, Teilen und Abbrechen über
  `loadShared` wie bei den Apps.
- **Vor dem ersten Laden:** `editAreas` weist alle Verwaltungsaktionen ab, solange `handedOver == null`; `AreaStore.read`
  liefert immer einen Wert, `handedOver` wird also immer gesetzt.
- **Bedienungshilfen:** Zeilen der Einstellungen sind Knöpfe „Bereich bearbeiten“ mit „Nach oben/unten verschieben“,
  Griff stumm; Kopfzeilen und Leistenknöpfe mit Aktion „Bereich bearbeiten“ (langes Drücken); Raster mit lesbarem
  Namen als Beschreibung und Zustand „gewählt“; Reiter mit `Role.Tab` in `selectableGroup`.
- Öffentliches Repo: nur erfundene Namen (`org.example.*`), keine Modellnamen.

## Befunde

### R1 – Niedrig – Lesen der Zeichnungsliste: kein frühes Ende, `Error` nicht abgefangen

`app/src/main/kotlin/de/axelcypher/atrium/icons/IconPacks.kt:41-53`, `icons/AppIcons.kt:137-146`,
`LauncherViewModel.kt:782-786`

`drawableNames()` liest `drawable.xml` immer bis zum Ende, auch wenn `IconChoice.Builder` nach 20 000 Namen nichts mehr
aufnimmt; das Lesen läuft blockierend auf `Dispatchers.IO` und lässt sich durch `closeIconPicker` nicht abbrechen.
Gefangen wird nur `Exception` (in `AppIcons.drawables` nur `RuntimeException`); ein `OutOfMemoryError` aus einer
fremden Datei (z. B. riesiger Attributwert in `assets/drawable.xml`) läuft ungefangen aus `viewModelScope.launch` und
beendet die App. Das Zeichnen fängt dagegen bewusst `Throwable` ab. Die Gefahr ist klein (Pack fest Whicons), die
Vorgabe „kein Absturz bei kaputtem Pack“ gilt aber auch hier.
**Vorschlag:** Schleife abbrechen, sobald `item` wegen der Höchstzahl ablehnt (z. B. `Builder.isFull`) und bei
`!isActive`; in `drawables()` `Throwable` (außer `CancellationException`) fangen wie in `start`.

### R2 – Niedrig – Abweisen vor dem ersten Laden: falsche bzw. keine Rückmeldung

`LauncherViewModel.kt:809`, `ui/AppMenu.kt:498`, `LauncherViewModel.kt:798-802`

Vor dem Lesen der Datei gibt `editAreas` `UNKNOWN_AREA` zurück. Im Dialog „Neuer Bereich“ der Einstellungen erscheint
dann „Den Bereich gibt es nicht mehr“, was nicht passt. `chooseAreaIcon` schließt die Auswahl und verwirft die Wahl
stumm. Das Fenster ist kurz (Kaltstart), das Verhalten (abweisen statt überschreiben) ist richtig.
**Vorschlag:** eigener Grund (z. B. `AreaError.NOT_READY` mit „Bereiche werden noch geladen“) oder die Einträge bis
zum Laden ausblenden; im Picker die Auswahl offen lassen.

### R3 – Niedrig – Rückweg auf eine ältere Version: Bereich „Geschäftlich“ geht verloren, Doku sagt es nicht

`core/src/main/kotlin/de/axelcypher/atrium/core/AreasJson.kt:23-26`, `docs/architecture.md:376-378`

Seit Schritt 14 darf ein eigener Bereich „Geschäftlich“ heißen, wenn der Arbeitsbereich umbenannt ist. Eine ältere
Version verwirft ihn beim Lesen (Name dort vergeben) samt Zuordnungen und schreibt beim nächsten Speichern ohne ihn;
nach dem Update bleibt er weg (Review-Test `aeltere Version verwirft einen Bereich namens Geschaeftlich …`). Ebenso
fallen beim Rückweg alle Symbole weg. Beides ist für einen seltenen Rückweg hinnehmbar, die Doku verspricht aber
pauschal, dass die ältere Version die neue Datei „weiter liest“.
**Vorschlag:** in KDoc und `docs/architecture.md` ergänzen (Bereich namens „Geschäftlich“ und Symbole gehen beim
Rückweg verloren); den Review-Test als Beleg übernehmen.

### R4 – Niedrig – Umbenennen: Cursor steht vor dem Namen

`app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt:438` (über `TextInput` → `BasicTextField(value: String)`)

`BasicTextField` mit `String` beginnt mit der Auswahl `TextRange.Zero`; der vorbelegte Name steht im fokussierten Feld
mit dem Cursor am Anfang. Zum Ändern oder Ersetzen muss man erst ans Ende bzw. alles markieren (Nova markiert den Namen).
**Vorschlag:** im Umbenennen-Dialog `TextFieldValue` mit Auswahl am Ende oder über den ganzen Namen.

### R5 – Niedrig – Ziehen ohne Mitscrollen

`app/src/main/kotlin/de/axelcypher/atrium/ui/AreaSettings.kt:126-139`

Die Liste scrollt beim Ziehen nicht mit; ein Bereich lässt sich nur innerhalb des sichtbaren Ausschnitts verschieben.
Bei vielen Bereichen oder großer Schrift muss man in mehreren Zügen ziehen oder die Aktionen im Menü des App-Menüs
nutzen. Für die üblichen 5–10 Bereiche reicht es.
**Vorschlag:** am oberen/unteren Rand die `LazyListState` mitscrollen lassen oder in `docs/design.md` als bewusste
Grenze vermerken.

### R6 – Niedrig – Suche normalisiert alle Namen bei jeder Eingabe neu

`core/src/main/kotlin/de/axelcypher/atrium/core/IconChoice.kt:27-40`, `LauncherViewModel.kt:342-356`

`IconChoice.filter` ruft `AppSearch.normalize` (NFD + zwei Regex) für jeden der bis zu 20 000 Namen bei jedem Zeichen
neu auf; im Review-Test 62 ms auf der JVM, auf dem Gerät ein Mehrfaches. Läuft im Hintergrund, das Raster hinkt beim
Tippen aber hinterher.
**Vorschlag:** die Vergleichsformen beim Lesen der Liste einmal bilden (z. B. `IconChoice.Index`) und nur noch
vergleichen.

### R7 – Niedrig – Tests: App-Teil und Rückweg ohne Tests

`LauncherViewModel.kt:749-817`, `icons/AreaIconTarget.kt:25-36`

`editAreas` (Abweisen vor dem Laden), der Ablauf der Symbol-Auswahl (Lesen abbrechen beim Schließen, Ergebnis nach dem
Schließen verwerfen) und `AreaIconTarget.resolve` sind ohne Tests; das passt zu den offenen Punkten 01 R7 ff. Der Fall
„ältere Version liest neue Datei“ war ungetestet.
**Vorschlag:** `review-tests/core/AreasManageReviewTest.kt` samt `legacy/` übernehmen; `resolve` lässt sich mit
erfundenen `InstalledApp` in `app/src/test` prüfen, falls die Typen ohne Gerät baubar sind.

### R8 – Niedrig – Doku: Modultabelle unvollständig, eine Aussage zum Speicher ungenau

`docs/architecture.md:9-10`, `docs/architecture.md:605`

Die Modultabelle nennt die neuen Teile nicht (`AreaIcon`, `IconChoice`, `RowDrag` in `core`; `icons.AreaIconTarget`,
`ui.IconPicker`, `ui.AreaSettings`, `ui.AreaEditing` in `app`). „Sie liegen nur im Speicher, solange die Auswahl offen
ist“ stimmt für `drawable.xml`, aber `IconPackFilter.drawables` (Rückfall aus `appfilter.xml`) bleibt mit dem
geladenen Pack dauerhaft im Speicher.
**Vorschlag:** Tabelle ergänzen; den Satz auf die Liste aus `drawable.xml` beschränken.

### R9 – Niedrig (Hinweis) – Ohne Arbeitsprofil ist der Name „Geschäftlich“ unsichtbar vergeben

`core/src/main/kotlin/de/axelcypher/atrium/core/Areas.kt:146`, `ui/AreaSettings.kt:92`

Ohne Arbeitsprofil steht „Geschäftlich“ nirgends, belegt aber seinen Namen: „Neuer Bereich“ mit diesem Namen meldet
„Diesen Namen gibt es schon“, ohne dass ein solcher Bereich zu sehen ist, und umbenennen lässt er sich dann nicht. Das
war vor Schritt 14 genauso (Name reserviert) und ist konsequent.
**Vorschlag:** in `docs/design.md` erwähnen oder in diesem Fall den Grund nennen („vergeben für das Arbeitsprofil“).

## Review-Tests

Unter `review-tests/core/` (11 Tests, alle grün):

- `AreasManageReviewTest.kt` – ältere Version liest neue Datei (3 Fälle, davon einer Beleg für R3), Ziehen +
  `moveAmong` mit 3000 Zufallsfällen, Schritte der Bedienungshilfen bis an die Enden, Name „Geschäftlich“ ohne
  Arbeitsprofil (R9), Löschen eines Bereichs mit Symbol, gemischte `icon`-Felder in der Datei.
- `IconChoiceReviewTest.kt` – Suche mit Sonderzeichen, Laufzeit bei 20 000 Namen (R6), Höchstzahl mit Doppeln und
  ungültigen Einträgen.
- `legacy/LegacyAreas.kt`, `legacy/LegacyAreasJson.kt` – Quellen aus `919ffde~1`, nur Paket
  `de.axelcypher.atrium.core.legacy` und Importe angepasst.

Gehören nach `core/src/test/kotlin/de/axelcypher/atrium/core/` (die Legacy-Quellen nach `.../core/legacy/`).

## Was für 8.5 fehlt

Keine Punkte offen. Empfohlen für den Merge bzw. den nächsten Schritt: R1 (Absturzschutz und frühes Ende beim Lesen),
R3 und R8 (Doku), R7 (Review-Tests übernehmen); R2, R4–R6 und R9 sind Komfort.
