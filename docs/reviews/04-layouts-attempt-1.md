# Review 04-layouts – Versuch 1

## 1. Gegenstand

- **Schritt:** `04-layouts` (Layouts des App-Menüs), Commit `01e399d` gegen die Basis `origin/dev` = `0ada57d`
- **Reviewer:** Claude, high
- **Vorgehen:**
  - **Gelesen:** die Schritt-Datei `docs/steps/04-layouts.md`, `docs/reviews/README.md` und `CLAUDE.md`, dazu der ganze Diff (22 Dateien). `MenuLayouts.kt` habe ich vollständig gelesen, außerdem die Ausschnitte aus `AppMenu.kt`, `LauncherScreen.kt`, `LauncherViewModel.kt`, `Areas.kt`, `AppSearch.kt` und `data_extraction_rules.xml`, die für die Beurteilung nötig waren.
  - **Gebaut und getestet:** `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` läuft grün (Exit 0, keine Warnungen).
  - **Eigene Tests:** Die Review-Tests (`review-tests/LayoutsReviewTest.kt`, 6 Tests) habe ich vorübergehend nach `core/src/test` kopiert und ausgeführt. Alle sind grün, die Kopie ist wieder entfernt.
  - **Abgeglichen:** Maße und Farben der Layouts gegen die Schritt-Datei, `docs/design.md` und `Theme.kt`.
  - **Weitere Prüfungen:** Kennungen der Listen-Schlüssel, Zurück-Logik, Speicherung und Sicherungsausschluss. Außerdem habe ich den Diff auf Modellnamen und interne Namen durchsucht und nichts gefunden.
  - Die Plan-Änderung (Schritt 10 entfällt) und das Entfernen der Verweise darauf sind gewollt und stimmig umgesetzt.

## 2. Bewertung

| Kriterium | Gewicht | Note | Gewichtet |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | 2.700 |
| Feature-Vollständigkeit | 20 % | 9.5 | 1.900 |
| Datenschutz & Sicherheit | 15 % | 10.0 | 1.500 |
| Testqualität & Abdeckung | 15 % | 8.5 | 1.275 |
| Codequalität & Architektur | 10 % | 9.0 | 0.900 |
| Dokumentation | 10 % | 9.5 | 0.950 |
| **Gesamt** | 100 % | | **9.2** (9.225) |

**Ergebnis: bestanden (9.2 ≥ 8.5).**

### Begründung je Kriterium

- **Korrektheit & Robustheit (9.0):**
  - **Rechenlogik in `core`:**
    - `MenuContent.of` trägt das Layout. Mit Suchtext liefert es in jedem Layout dieselben `Results`, sonst `Alphabet` bzw. `Sections`.
    - `AlphabetIndex` bildet Grundbuchstaben (NFKD, Akzente entfernt, Æ/Ø/Œ/Ł/Đ/ı, `ß` → S) und stellt „#“ an den Anfang.
    - Die flache Zählung (`headerIndex`/`headerIndexAt`) passt genau zu den Indizes der `LazyColumn` mit `stickyHeader`. Das habe ich für jede Zeile jedes Abschnitts nachgeprüft.
    - `barLetterAt` klemmt NaN und ±∞ ab.
  - **Listen-Schlüssel:** Die Schlüssel der Rasterzeilen (`area:<id>:<n>`) können nicht mit Abschnitts-Schlüsseln kollidieren, weil eine Kennung kein `:` enthalten darf (`[A-Za-z0-9_-]`).
  - **ViewModel:**
    - Das Menü rechnet erst, wenn das gespeicherte Layout gelesen ist. Beim Kaltstart springt es also nicht kurz ins Standard-Layout.
    - Eine Wahl vor dem Ende des Lesens bleibt erhalten (`layoutChosen`, alles auf dem Main-Thread, also kein Wettlauf).
    - `choosingLayout` wird beim Öffnen des Startmenüs zurückgesetzt. Zurück führt aus der Auswahl zu den Einträgen: Der zweite `BackHandler` ist später angemeldet und hat damit Vorrang.
    - Ein Sammler setzt die Wahl der Leiste zurück, wenn der gewählte Bereich verschwindet (`refresh`).
  - **Suche und Bedienung in jedem Layout:**
    - Enter rechnet den besten Treffer unabhängig vom Layout (`bestMatch`).
    - Langes Drücken und der Zustand „pausiert“ hängen in allen Layouts am gemeinsamen `LaunchTarget`.
    - Pull-to-close wirkt über `nestedScroll` auf alle Listen jedes Layouts.
    - Versteckte Apps fehlen überall (`group` bzw. `visible`).
  - **Abzug:** kleine Robustheitslücke beim Lesen der Einstellung (R1).
- **Feature-Vollständigkeit (9.5):**
  - Alle vier Layouts sind umgesetzt, mit den Maßen und Farben der Schritt-Datei:
    - Kopfzeile 52 hoch, Kachel 34 × 34 mit Ecken 10, Pfeilfarben `#CFCFCF`/`#8C8C8C`.
    - Raster mit 5 Spalten, Abstände 12/4, unten 14.
    - A–Z mit Zeilen 40 hoch, Bereich rechts in 11 sp und Leiste 24 breit.
    - Leiste 76 breit mit 6 Einzug, Knöpfe 72 breit, gewählt Weiß 16 % mit Ecken 14, sonst `#A6A6A6`.
  - Bei „rechts“ wird das Layout gespiegelt. Das Suchfeld steht oben bzw. unten (12 vom Rand, 24 über dem unteren Rand).
  - „Geschäftlich“ steht zuletzt und zeigt „Arbeitsprofil“ statt der Zahl.
  - Die Auswahl im Startmenü zeigt das aktive Layout mit Haken, die Wahl wird gespeichert und ist von der System-Sicherung ausgenommen.
  - Kleine Abzüge: siehe R3, außerdem setzt der Wert für die Leiste den Rand der Rasterzeilen nur ungefähr um (Annahmen dokumentiert).
- **Datenschutz & Sicherheit (10):**
  - Keine neuen Berechtigungen.
  - Die SharedPreferences `settings` fallen unter den bestehenden Ausschluss (`sharedpref` in Cloud-Sicherung und Geräteübertragung; `allowBackup=false`).
  - Es wird nichts geloggt, und es stehen keine internen Daten im Diff.
- **Testqualität & Abdeckung (8.5):**
  - Die neue Logik in `core` ist gründlich getestet:
    - `MenuLayout`: Kennungen, Rückfall, `isRail`.
    - A–Z: Umlaute, Akzente, Kompatibilitätszeichen, Ziffern und Sonderzeichen, andere Schriften unter „#“, leere Liste, Buchstaben ohne Apps, flache Indizes, Leiste.
    - `OpenAreas`, `RailSelection` und `MenuContent` je Layout.
  - Ungetestet bleiben die neue Zustandslogik im ViewModel und `MenuLayoutStore`, siehe Abschnitt 3 und R4. Das entspricht dem Projektstand (01 R7), erweitert aber die ungetestete Fläche.
- **Codequalität & Architektur (9.0):**
  - Die Trennung ist sauber: Logik in `core`, Compose nur zum Zeichnen.
  - `ListRow` und `LaunchTarget` vereinheitlichen Zeilen und Kacheln.
  - Kleinigkeiten: R2 und R3.
- **Dokumentation (9.5):**
  - `architecture.md` hat einen neuen Abschnitt „App-Menü“ mit Tabelle, Speicherung, Bedienungshilfen und Entscheidungen.
  - `design.md` enthält eine vollständige Maßtabelle.
  - `plan.md` (Annahmen, Status „Review“, Schritt 10 entfällt), `CHANGELOG.md` und der KDoc sind gepflegt.
  - Kleinigkeit: der verirrte KDoc (R2).

## 3. Status früherer Befunde

Eingetragen sind nur die offenen Punkte aus `docs/reviews/README.md`, die dieser Schritt berührt:

- **01 R7 (Tests für `LauncherViewModel`): weiter offen, die betroffene Fläche wächst.** Neu und ungetestet sind:
  - das Lesen des Layouts beim Kaltstart samt `layoutChosen`,
  - `choosingLayout` und sein Zurücksetzen,
  - der Sammler für `RailSelection.refresh`,
  - `toggleArea`/`selectArea`.

  Die eigentliche Logik (`OpenAreas`, `RailSelection`, `MenuContent`) liegt aber in `core` und ist getestet. Der Kleber ist dünn, deshalb kein neuer Befund über R4 hinaus.
- **03 R5 (Speicherpfade nur am Code geprüft): sinngemäß auch für `MenuLayoutStore`.** Ich habe den Code geprüft: Lesen auf IO, Schreiben mit `apply` auf dem Main-Thread. Ein Test fehlt, siehe R4.
- **02 R5:** von diesem Schritt nicht berührt.

## 4. Neue Befunde

| Kennung | Schweregrad | Datei:Zeile | Befund |
|---|---|---|---|
| R1 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/settings/MenuLayoutStore.kt:27` | Siehe unten. |
| R2 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/MenuLayouts.kt:73-77` | Siehe unten. |
| R3 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt:485-495` | Siehe unten. |
| R4 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:169-178`, `:270`; `MenuLayoutStore.kt` | Siehe unten. |
| R5 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/MenuLayouts.kt:373-385` | Siehe unten. |

**R1 – Lesen der Einstellung ist nicht abgesichert.**
- `prefs.getString(KEY_LAYOUT, null)` wirft eine `ClassCastException`, wenn unter `menu_layout` ein Wert anderen Typs steht. Das kann nach einem Wechsel auf eine andere Version passieren oder nach dem Wiederherstellen einer Sicherung, die Schritt 08 in dieselbe Datei schreiben wird.
- Die Ausnahme fliegt in `viewModelScope` und lässt die App bei jedem Start abstürzen. `_layout` bliebe ohnehin `null`, das Menü rechnete nie.
- `MenuLayout.fromId` verspricht für Unbekanntes das Standard-Layout, ein falscher Typ ist davon aber nicht abgedeckt.
- **Vorschlag:** den Fehler fangen und auf `MenuLayout.DEFAULT` zurückfallen.

**R2 – Verirrter KDoc.**
- Der KDoc „Spalten im Raster des Akkordeons“ steht direkt vor einem zweiten KDoc und gehört damit zu keiner Deklaration.
- `GRID_COLUMNS` (Zeile 77) bleibt so ohne Beschreibung, `LETTER_MIN_HEIGHT` hat zwei Kommentarblöcke.

**R3 – `trailing` wird bei `mirrored` stillschweigend ignoriert.**
- `ListRow` zeigt im gespiegelten Zweig nur Hinweis, Name und Symbol; ein übergebener `trailing`-Text fällt ohne Hinweis weg.
- Heute kommt die Kombination nicht vor, die Schnittstelle verspricht aber mehr, als sie hält.
- **Vorschlag:** im KDoc vermerken oder auch gespiegelt (links) zeichnen.

**R4 – Kleber ohne Tests.**
- Ohne Test bleiben:
  - die Reihenfolge Lesen/Wählen beim Kaltstart (eine Wahl vor dem Ende des Lesens bleibt),
  - das Zurücksetzen von `choosingLayout` beim Öffnen des Startmenüs,
  - der Rückfall der Leiste über den Sammler,
  - das Lesen und Schreiben in `MenuLayoutStore`.
- Am Code ist das alles korrekt. Es ist dieselbe Lücke wie 01 R7 und 03 R5.
- Mindestens `MenuLayoutStore` (Hin- und Rückweg, unbekannte Kennung, falscher Typ, siehe R1) ließe sich mit Robolectric oder einem instrumentierten Test absichern, sobald die App Android-Unit-Tests bekommt.

**R5 – Leistenknöpfe ohne Gruppe für Bedienungshilfen.**
- Die Knöpfe sind `selectable` mit `Role.Tab`, die umgebende `LazyColumn` hat aber kein `Modifier.selectableGroup()`.
- TalkBack sagt so nicht an, dass die Knöpfe eine Reiterliste sind und wie viele es gibt. Die Auswahl der Layouts im Startmenü macht es richtig (`selectableGroup`).

Am Rand, ohne Befund:
- **Leiste rollt beim Öffnen zum gewählten Knopf:** Der `LaunchedEffect` in `RailLayout` liest `visibleItemsInfo` vor dem ersten Layout. Beim Öffnen rollt die Leiste deshalb immer zum gewählten Knopf, auch wenn er sichtbar wäre. Ist die Leiste nicht scrollbar, wirkt das nicht; sonst steht der gewählte Knopf oben. Das ist hinnehmbar und passt zum Kommentar.
- **Gespeicherte Daten:** Im Speicher entstehen keine verwaisten oder unbeabsichtigten Daten. `OpenAreas` und `RailSelection` gelten bewusst nur für die Laufzeit des Prozesses.

## 5. Was für 8.5 fehlt

Keine Punkte offen. Die Prüfung ist bestanden. R1–R5 sind empfohlene Nachbesserungen; R1 sollte vor Schritt 08 behoben sein, weil dort eine Wiederherstellung dieselbe Datei beschreibt.

## 6. Dateien unter `review-tests/`

- `review-tests/LayoutsReviewTest.kt` (Paket `de.axelcypher.atrium.core`, 6 Tests, alle grün). Er prüft:
  - dass `headerIndexAt` und `headerIndex` für jede Zeile jedes Abschnitts zusammenpassen und die Summe der Apps stimmt,
  - Randfälle von `letterOf`: kombinierendes Zeichen am Anfang, Thorn, Kleinbuchstaben-Digraph `ǆ`, `İ`, Emoji, Tab, `ẞ`,
  - dass `barLetterAt` jeden Buchstaben in der Mitte seines Felds trifft,
  - dass A–Z dieselbe App-Menge zeigt wie die Bereiche (mit „Geschäftlich“, ohne versteckte Apps),
  - `OpenAreas.toggle` ohne Abschnitte und mit „work“,
  - `RailSelection` mit leeren Abschnitten.
