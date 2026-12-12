# Review 22-lucide-symbole, Versuch 1

- **Gegenstand:** Schritt `22-lucide-symbole`, Commit `60fb0e4` (Branch `step-22`, Basis `67b97ee`)
- **Reviewer:** unabhängiger Review-Agent, Reasoning high
- **Datum:** 2026-12-12
- **Vorgehen:** `CLAUDE.md`, `docs/reviews/README.md`, Schritt-Datei, Diff (ohne `icons.txt`, davon Kopf und
  Stichproben) und die geänderten Doku-Abschnitte gelesen; `AppIcons.loadShared`/`start`, `AreaIconTarget.resolve`,
  `AreaTile`/`AreaGlyph` und `IconCell` im Zusammenhang gelesen.
  - **Skript nachgebaut:** `lucide-static-1.91.0.tgz` aus der npm-Registry geladen; `dist.integrity` der Registry stimmt
    mit `INTEGRITY` im Skript überein. Das Skript (Kopie außerhalb des Repos) erzeugt `icons.txt` und `LICENSE.txt`
    **byte-gleich** zu den eingecheckten Dateien (2184 Symbole, 648 899 Bytes).
  - **Umwandlung geprüft** (eigenes Prüfskript, `review-tests/tools/lucide/`): Alle 7613 `path`-Elemente ergeben nach
    absoluter Umrechnung exakt dieselben Befehle und Koordinaten; die 1310 übrigen Elemente (680 `circle`, 482 `rect`,
    davon 478 mit `rx` und 39 mit `ry`, 125 `line`, 20 `ellipse`, 3 `polyline`) weichen dicht abgetastet höchstens 0,019
    Rastereinheiten ab (Abtastgenauigkeit). `polygon` kommt in 1.91.0 nicht vor. Gefüllt sind nur 44 Kreise mit r ≤ 1.
    Andere Attribute (`transform`, `opacity`, `stroke-width`) gibt es im Paket nicht.
  - **Gebaut und getestet:** `:core:test` (585 Tests, 0 Fehler, mit eigenem `LucideReviewTest`), `:app:testDebugUnitTest`
    (71 Tests, 0 Fehler, darin `LucidePathTest`), `lint` und `:app:assembleDebug` grün. In der Debug-APK liegt
    `assets/lucide/icons.txt` mit 192 667 Bytes gepackt (Doku: 193 KB, stimmt).
  - Eigene Tests: `review-tests/core/LucideReviewTest.kt` (Vorrang `app` vor `lucide`, kaputtes `lucide` fällt nicht auf
    `pack` zurück, Suche mit der echten Datei, Speicher und Dauer), `review-tests/tools/lucide/check_conversion.py` mit
    `geomcheck_lib.py` (Geometrie-Abgleich, ca. 7 min). Nicht committet.

## Kriterien

| Kriterium | Gewicht | Note | Begründung |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | Umwandlung nachweislich exakt, Datei reproduzierbar; Lesen wirft nie, unbekannte Namen geben das Kürzel bzw. das normale App-Symbol, Fehler beim Zeichnen fängt `start`. Abzug: Katalog samt Suchformen (~4 MB) wird auch nur zum Zeichnen gebaut und bleibt (R1). |
| Feature-Vollständigkeit | 20 % | 9.5 | Alle sechs Punkte des Umfangs geliefert: Skript, Modell in allen Speicherformen, Zeichnen, Reiter mit englischer Suche und Hinweis, „Lizenzen“, Doku. Aliasnamen fehlen (R5), das verlangt die Schritt-Datei nicht. |
| Datenschutz & Sicherheit | 15 % | 10 | Keine neue Berechtigung, kein Netz zur Laufzeit; Skript mit gepinnter Fassung und SHA-512, liest nur vier JSON/Text-Dateien im Speicher, führt nichts aus und entpackt nichts. Lizenz (ISC und MIT-Teil für Feather) unverändert mitgeliefert und in der App angezeigt. |
| Testqualität & Abdeckung | 15 % | 8.5 | Gute `core`-Tests für Verweis, beide Speicherformen, Sicherung, alte Daten, Datei und alle fünf Suchstufen, dazu Prüfung der echten Datei und des Parsers in `app`. Die Geometrie der Umwandlung ist im Repo nicht getestet (R4); Reiterwahl, `LucideIcons.render` und der Lucide-Weg in `AppIcons` ohne Tests (wie 01 R7). |
| Codequalität & Architektur | 10 % | 8.5 | Saubere Trennung (`LucideCatalog` in `core`, Zeichnen in `app`), Wiederverwendung von `loadShared` und Zwischenspeicher, Reiter als Enum. Abzug: veraltete KDocs (R2), Zeichnen hängt am Suchkatalog (R1), Kleinigkeiten im Skript (R6). |
| Dokumentation | 10 % | 8.5 | Ausführlich und mit stimmenden Zahlen (Fassung, Anzahl, Größe), Abweichungen von der Schritt-Datei in `docs/plan.md` begründet. Es fehlen die neuen Klassen in der Modultabelle (R3) und der Speicherbedarf (R1). |

**Rechnung:** 0,30 × 9,0 + 0,20 × 9,5 + 0,15 × 10 + 0,15 × 8,5 + 0,10 × 8,5 + 0,10 × 8,5
= 2,70 + 1,90 + 1,50 + 1,275 + 0,85 + 0,85 = **9,075 ≈ 9.1**

**Note: 9.1, bestanden** (Schwelle 7).

## Status früherer Befunde

Erster Versuch, keine früheren Befunde.

## Neue Befunde

| Nr. | Schweregrad | Datei:Zeile | Befund |
|---|---|---|---|
| R1 | Niedrig | `core/src/main/kotlin/de/axelcypher/atrium/core/LucideCatalog.kt:18-29`, `app/src/main/kotlin/de/axelcypher/atrium/icons/LucideIcons.kt:51-71`, `docs/architecture.md:1154` | **Speicherbedarf.** Der Katalog bildet im Konstruktor sofort alle Vergleichsformen (`names`, `compactNames`, `tagWords`, `compactTags`); im Review grob ~4 MB Heap auf der JVM gemessen (kompakte Strings, ähnlich ART), davon brauchen das Zeichnen nur die Pfade (~0,5 MB). `LucideIcons.render` lädt dafür denselben Katalog, und `LucideIcons` hält ihn je Prozess. Ein einziges Lucide-Symbol eines Bereichs hält also im Launcher dauerhaft den ganzen Suchindex. Der erste Aufruf blockiert dabei einen der zwei `RENDER`-Threads, solange Datei und Suchformen gebaut werden. Die Doku nennt die Größe nicht. Vorschlag: Suchformen `by lazy` (oder getrennt vom Zeichnen), Größe in der Doku nennen. |
| R2 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:1292`, `app/src/main/kotlin/de/axelcypher/atrium/icons/AppIcons.kt:66` | Veraltete KDocs: „Ohne Pack bietet sie nur App-Symbole“ bzw. „dann bietet die Auswahl nur App-Symbole“. Seit Schritt 22 gibt es ohne Pack auch „Lucide“, und dieser Reiter steht dann vorn. |
| R3 | Niedrig | `docs/architecture.md:9-10` | Die Modultabelle nennt die neuen Klassen nicht: `LucideCatalog`, `LucideSymbol` (`core`), `icons.LucideIcons` und `ui.LicenseSection`/`LicenseDialog` (`app`). Derselbe Punkt wurde schon in 14 R8 und 20 R5 bemängelt. |
| R4 | Niedrig | `tools/lucide/build_lucide.py:171-215`, `app/src/test/kotlin/de/axelcypher/atrium/icons/LucidePathTest.kt:17-24` | Die Geometrie der Umwandlung (`circle`/`ellipse` als zwei Bögen, `rect` mit `rx`/`ry`, `line`, `polyline`/`polygon`) ist im Repo nicht getestet. `LucidePathTest` prüft nur, dass der Parser jeden Abschnitt liest, nicht, dass er das Richtige zeichnet. `polygon` kommt in 1.91.0 gar nicht vor und ist damit ungeprüft. Im Review extern bestätigt (siehe Vorgehen). Vorschlag: einen kleinen Selbsttest des Skripts mit festen Elementen einführen oder `review-tests/tools/lucide/check_conversion.py` übernehmen. |
| R5 | Niedrig | `tools/lucide/build_lucide.py:12`, `docs/architecture.md:1166` | Aliasnamen werden nicht übernommen (in 1.91.0 sind es 325, als eigene SVG-Dateien im Paket). Lucide benennt Symbole regelmäßig um und behält den alten Namen als Alias. Nach dem Anheben von `VERSION` verlieren gespeicherte Verweise deshalb still ihr Symbol, obwohl das Paket den alten Namen noch kennt. Das ist als bewusst dokumentiert, ließe sich aber mit einer Tabelle Alias → Name in `icons.txt` vermeiden. |
| R6 | Niedrig | `tools/lucide/build_lucide.py:230`, `:270`, `:272` | `write_text` ohne `newline="\n"` schreibt unter Windows (Rechner des Auftraggebers) CRLF. Die Ausgabe ist dann nicht byte-gleich, und ohne `.gitattributes` entsteht je nach `autocrlf` ein Diff über die ganze Datei; der Parser verträgt CRLF dank `trim`. Außerdem ist der Parameter `name` von `tags_of` unbenutzt. |
| R7 | Niedrig (Hinweis) | `app/src/main/kotlin/de/axelcypher/atrium/ui/AreaEditing.kt:50-54` | Lucide-Symbole werden wie alle Symbole als 48-dp-Bitmap gezeichnet und mit dem Standardfilter auf 20 bzw. 24 dp verkleinert. Bei einem Vektor ginge das Zeichnen direkt in der Zielgröße. Das ist derselbe offene Prüfpunkt am Gerät wie 12 R4. |

Geprüft und ohne Befund:
- Lizenz: Text unverändert aus dem Paket, ISC mit Copyright-Vermerk von Lucide und der MIT-Teil für die aus Feather
  übernommenen Symbole, angezeigt unter Einstellungen → „Lizenzen“.
- Modell: Verweis mit derselben Namensregel wie das Skript, `of` für ungeprüfte Werte. Bereiche, eigene App-Symbole und
  Sicherung lesen und schreiben `{"lucide":…}`. Alte Daten lesen sich unverändert. Ein kaputter Name kostet nur das
  Symbol, ein unbekannter Name bleibt als Verweis.
- Zeichnen: `stroke-width` 2 im 24er Raster über `canvas.scale`, runde Enden und Ecken, Kantenglättung, je Aufruf ein
  eigener Pinsel. Die `Path`-Objekte liegen in einem `LruCache`, die Bitmaps im Zwischenspeicher der Zeichnungen, mit
  Schlüssel Name und Größe.
- Suche: Es gibt fünf Stufen, die nie über zwei Begriffe hinweg treffen. Mit der echten Datei findet „train“ `train-front`
  zuerst und „shopping“ `shopping-bag`. 14 Suchen dauern auf der JVM zusammen ~15 ms.
- Symbol-Auswahl:
  - Die drei Reiter stehen in der Reihenfolge Whicons, Lucide, Apps. Ohne Pack steht Lucide vorn, und die Auswahl
    beginnt beim Reiter des aktuellen Symbols.
  - Der Hinweis im Suchfeld gilt je Reiter, und „Originalsymbol“ steht auch unter Lucide.
  - Die Zellen geben für Bedienungshilfen den Namen mit Leerzeichen an, mit Rolle Knopf und Zustand „gewählt“; die Reiter
    haben die Rolle `Tab`.

## Was für 8.5 fehlt

Keine Punkte offen. Empfohlen, ohne Pflicht: R1 (Suchformen erst bei Bedarf bilden, Größe dokumentieren), R2 und R3
(Doku nachziehen) und R4 (Test für die Umwandlung im Skript).
