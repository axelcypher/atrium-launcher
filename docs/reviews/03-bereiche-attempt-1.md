# Review 03-bereiche – Versuch 1

## 1. Gegenstand und Vorgehen

- **Gegenstand:** Schritt `03-bereiche` (Bereiche und versteckte Apps), Commit `5c13575`, Basis `935a78e` (`origin/dev`)
- **Reviewer:** Claude, high
- **Gelesen:** `docs/steps/03-bereiche.md`, `docs/reviews/README.md`, `CLAUDE.md` sowie der ganze Diff `935a78e..5c13575`: `core` mit `Areas`, `AreasJson`, `MenuContent`, `AppEntry`, `AppSearch` und den Tests; `app` mit `AreaStore`, `LauncherViewModel`, `InstalledApps`, `MainActivity`, `AppMenu`, `HiddenApps`, `LauncherScreen`, Ressourcen und `data_extraction_rules.xml`; dazu `docs/architecture.md`, `docs/design.md`, `docs/plan.md`, `README.md` und `CHANGELOG.md`. Ganze Dateien habe ich nur für `AppKey` gelesen, wegen `parse`.
- **Gebaut und getestet:** `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` läuft grün (Exit 0), das Log zeigt keine Warnung. In `core` laufen 84 Tests ohne Fehler, davon 38 neu in `AreasTest`, `AreaGroupingTest`, `AreasJsonTest` und `AppSearchTest`.
- **Eigene Tests:** 10 Randfälle in `review-tests/` (Liste in Abschnitt 6). Ich habe sie vorübergehend nach `core/src/test` kopiert und ausgeführt, die Kopie danach wieder entfernt. 7 bestehen, 3 schlagen fehl; das belegt R1 und R2.
- **Nicht bewertet:** Die `runs-on`-Zeile in `.github/workflows/ci.yml`. Sie stammt laut Auftrag wortgleich aus der Vorlage `template-android`.

## 2. Kriterien und Note

| Kriterium | Gewicht | Note | Gewichtet |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 8.5 | 2.55 |
| Feature-Vollständigkeit | 20 % | 9.5 | 1.90 |
| Datenschutz & Sicherheit | 15 % | 9.5 | 1.425 |
| Testqualität & Abdeckung | 15 % | 8.5 | 1.275 |
| Codequalität & Architektur | 10 % | 9.0 | 0.90 |
| Dokumentation | 10 % | 8.5 | 0.85 |
| **Gesamt** | 100 % | | **8.90** |

**Ergebnis: bestanden (8.9).**

Begründung der Einzelnoten:

- **Korrektheit & Robustheit:** `Areas` hält seine Zusagen. Der Standardbereich ist immer genau einmal da. Zuordnungen zeigen nur auf bekannte Bereiche. Abgewiesene Änderungen lassen den Zustand unverändert. Verwaiste Einträge bleiben erhalten.
  - `AreasJson.decode` wirft auch bei tiefer Verschachtelung, falschen Typen, `null`, Zahlen außerhalb des Bereichs oder einer fremden Fassung nie.
  - Der Schreibablauf im `LauncherViewModel` ist sauber gelöst:
    - Es liest zuerst und schreibt erst danach.
    - Es gibt genau einen Sammler mit `drop(1)` nach einem `UNDISPATCHED`-Start.
    - Ein begonnenes Schreiben läuft unter `NonCancellable` zu Ende.
    - `onCleared` schreibt eine noch nicht abgeholte Fassung nach; der faire Mutex reiht sie hinter das laufende Schreiben.
  - Eine unlesbare Datei wird vor dem Überschreiben gesichert. Scheitert die Sicherung, speichert diese Instanz nichts mehr.
  - Abzüge gibt es für:
    - Unicode-Bereinigung (R1, R2)
    - einen Mutex je `AreaStore`-Instanz statt je Prozess (R3)
    - Sicherungskopien, die sich ohne Grenze ansammeln (R4)
- **Feature-Vollständigkeit:** Alle Punkte aus „Umfang“ und den Akzeptanzkriterien sind umgesetzt:
  - Abschnitte mit Überschrift, „Geschäftlich“ zuletzt
  - „Bereich …“ mit Auswahl, Haken beim aktuellen Bereich und „Neuer Bereich …“; für Arbeits-Apps entfällt es
  - „Verstecken“ und „Versteckte Apps“ im Startmenü (Starten, „Wieder zeigen“)
  - gedämpfte Apps bei pausiertem Profil, mit `stateDescription` für Bedienungshilfen
  - Profilarten ab API 35
  - JSON mit `version`, atomares Schreiben im Hintergrund
- **Datenschutz & Sicherheit:**
  - Keine neue Berechtigung, Manifest unverändert.
  - `areas.json` ist von Cloud-Sicherung und Geräteübertragung ausgenommen (`allowBackup=false`, `exclude domain="file"`).
  - Die Logs enthalten keine App- oder Bereichsnamen.
  - Das private Profil wird übersprungen.
- **Testqualität:** Die Tests in `core` sind gründlich (abgewiesene Eingaben, NFC/NFD, Codepunkte, kaputtes und fremdes JSON, Klon und Arbeit in Sortierung und Gruppierung). Es fehlen aber:
  - Tests für Formatzeichen, die zur Schrift gehören (R1, R2)
  - jeder automatische Test für `AreaStore` (Sicherungskopie, `writable`) und den Schreibablauf (R5)
  - ein Test für die Zuordnung von `userType` zu `ProfileKind` (R6)
- **Codequalität:**
  - Die Logik liegt wie gefordert in `core`.
  - `MenuContent` ersetzt die doppelte Filterlogik.
  - `AppRow` und `rememberPullToClose` werden sauber wiederverwendet.
  - Kleine Abzüge für R3 und R6.
- **Dokumentation:** Die Abschnitte „Bereiche“ und „Apps“ in `architecture.md` und der Abschnitt in `design.md` sind ausführlich und treffen den Code. Abzüge gibt es für einen veralteten Bezeichner und eine fachfremde README-Änderung (R7, R8).

## 3. Status früherer Befunde

| Befund | Herkunft | Status |
|---|---|---|
| R3: Profilarten, jedes weitere Profil gilt als Arbeit | 01-grundgeruest | **Behoben.** Umgesetzt wie in der Schritt-Datei, siehe unten. Am Code geprüft; nur die Sortierung ist automatisch getestet, die Zuordnung selbst nicht (siehe R6). |

So ist R3 umgesetzt:

- `AppEntry.profile: ProfileKind` mit den Werten MAIN, CLONE und WORK.
- Ab API 35 liefert `LauncherApps.getLauncherUserInfo(user).userType` die Art (`InstalledApps.kt:65-74`):
  - nur `USER_TYPE_PROFILE_MANAGED` ist Arbeit,
  - ein Klon-Profil wird wie das Hauptprofil behandelt und trägt den Hinweis „Klon“,
  - das private Profil wird übersprungen.
- Unter API 35 gilt jedes weitere Profil als Arbeit.
- Sortierung bei gleichem Namen: Haupt, Klon, Arbeit (`AppSearchTest`).

Unbekannte Profilarten gelten als MAIN ohne Hinweis. Das ist dokumentiert (wie in Launcher3) und vertretbar.

## 4. Neue Befunde

| ID | Schweregrad | Datei:Zeile | Befund |
|---|---|---|---|
| R1 | Niedrig | `core/src/main/kotlin/de/axelcypher/atrium/core/Areas.kt:190`, `:199-200` | `cleanName` entfernt alle Formatzeichen (`\p{Cf}`) außer ZWJ. Darunter sind auch Zeichen, die zur Schreibung gehören:<br>• die Tag-Zeichen U+E0020–E007F der Flaggen-Emoji von Untergebieten: aus 🏴󠁧󠁢󠁳󠁣󠁴󠁿 (Schottland) wird die schwarze Flagge 🏴<br>• ZWNJ U+200C, der in persischer und indischer Schrift die Schreibung trägt: „می‌خواهم“ verliert ihn<br>Belegt durch `AreasReviewTest` (`Flagge Schottland bleibt erhalten`, `ZWNJ in persischem Wort bleibt erhalten`, beide rot). Vorschlag: nur gezielt entfernen (z. B. U+200B, U+2060, U+FEFF, Bidi-Steuerzeichen) und Tag-Zeichen sowie ZWNJ stehen lassen. |
| R2 | Niedrig | `core/src/main/kotlin/de/axelcypher/atrium/core/Areas.kt:231` | Ein Name nur aus unsichtbaren Zeichen, die `cleanName` stehen lässt, gilt nicht als leer. Beispiele: `"‍"` (ZWJ) oder `"️"` (Variantenselektor). So entsteht ein Bereich mit leerer Überschrift. Belegt durch `AreasReviewTest` (`Name nur aus ZWJ oder Variantenselektor gilt als leer`, rot). Vorschlag: `EMPTY_NAME`, wenn der Name kein sichtbares Zeichen enthält, also keine Buchstaben, Ziffern, Zeichen der Kategorien `\p{S}`/`\p{P}` und kein Emoji-Grundzeichen. |
| R3 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/areas/AreaStore.kt:33-35`, `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:61` | Sperre und `writable` gelten je Instanz. Jedes `LauncherViewModel` legt einen eigenen `AreaStore` an. Wird die Activity ohne Konfigurationswechsel neu erzeugt, entsteht ein neues ViewModel, während `writeDetached` des alten noch läuft. Dann kann `read()` des neuen parallel laufen, und `AtomicFile.openRead` löscht ab API 30 die halb geschriebene `areas.json.new`. Fällige Fälle: Finish und Neustart, Nutzerwechsel, „Aktivitäten nicht behalten“. Dadurch geht die letzte Änderung verloren, und das neue ViewModel arbeitet mit der älteren Fassung weiter. Das Fenster ist klein. Vorschlag: einen `AreaStore` je Prozess (z. B. `object` oder an der `Application`). |
| R4 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/areas/AreaStore.kt:56`, `:96-99` | Bleibt eine unlesbare Datei ohne Änderung stehen, legt jeder Prozessstart eine weitere `areas.json.broken-<Zeit>` an. Typischer Fall: Rückkehr auf eine ältere Version mit einer `version: 2`, und der Nutzer ändert nichts. Launcher-Prozesse starten oft neu, die Kopien wachsen ohne Grenze; aufgeräumt wird nie. Vorschlag: keine neue Kopie, wenn schon eine inhaltsgleiche existiert; oder höchstens N Kopien behalten. |
| R5 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/areas/AreaStore.kt` (ganz), `LauncherViewModel.kt` (Init/`onCleared`) | Zwei Zusagen sind nur am Code geprüft:<br>• „Kaputte `areas.json` → leerer Zustand, gesichert vor dem Überschreiben, kein Speichern ohne Sicherung“<br>• „Schreiben läuft beim Schließen zu Ende“<br>Die Entscheidungslogik (lesbar oder nicht, sichern, `writable`) ließe sich ohne `AtomicFile` mit `java.io.File` nach `core` ziehen und dort testen. Ergänzt den offenen Befund R7 aus 01. |
| R6 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/apps/InstalledApps.kt:65-74` | Die Zuordnung `userType` → `ProfileKind` (MANAGED → WORK, CLONE → CLONE, PRIVATE → weglassen, sonst MAIN) ist reine Logik auf Strings, liegt aber in `app` und ist ungetestet. Als kleine Funktion in `core` (Eingabe: Typ-String oder „vor API 35“) wäre sie testbar, wie es CLAUDE.md verlangt („Logik gehört in testbare Klassen ohne Android“). |
| R7 | Niedrig | `docs/architecture.md:25` | Der Abschnitt „Startbildschirm“ nennt noch „Die Trefferliste (`shown`)“. Der Flow heißt jetzt `menu` (`MenuContent`) und enthält ohne Suche Abschnitte statt einer Trefferliste. |
| R8 | Niedrig | `README.md:28-41` | Der neue Abschnitt „Arbeitsweise“ gehört nicht zu diesem Schritt (Gruppen-Bootstrap, CI-Aufbau). Er verweist im öffentlichen Repo auf ein privates Dokument („Regeln: Obsidian-Vault, `homelab-docs/…`“), das Außenstehende nicht öffnen können. Kein Secret und kein Hostname, aber interne Struktur. Stammt der Abschnitt aus der Vorlage, sollte das im Commit stehen; sonst in einen eigenen PR. |

Am Code geprüft und in Ordnung:

- Gleiche Fassungen werden nicht doppelt geschrieben, weil `StateFlow` auf Gleichheit zusammenfasst und `onCleared` mit `handedOver` vergleicht.
- Kein Schreiben, wenn das ViewModel vor dem Ende von `read()` endet (`handedOver == null`).
- Arbeits-Apps lassen sich auch über `createArea` nicht zuordnen.
- Versteckte Arbeits-Apps fehlen in Menü und Suche, „Geschäftlich“ fällt dann weg; im Review-Test bestätigt.
- Abschnittsschlüssel `area:<id>` bzw. `work` kollidieren nie mit `AppKey`, der immer `/` enthält.
- `AppKey.parse` wirft nie.
- `version` als String, Kommazahl, `null`, negativ oder außerhalb von `Int` ergibt `null`.
- `Areas.of` behält einen doppelt aufgeführten Standardbereich nur beim ersten Vorkommen, und „GESCHÄFTLICH“ als Name des Standardbereichs wird zu „Apps“ (beides im Review-Test bestätigt).

## 5. Was für 8.5 fehlt

Keine Punkte offen. Die Befunde R1–R8 sind Niedrig und tragen kein Funktionsrisiko. Empfohlen vor Schritt 08 bzw. 10, weil dort Namen aus der Nova-Sicherung über `Areas.of`/`cleanName` kommen und Sichern/Wiederherstellen dieselbe Datei nutzt: R1 und R2 (Namen), R3 (ein `AreaStore` je Prozess), R7 (Doku-Bezeichner).

## 6. Dateien unter `review-tests/`

- `review-tests/core/de/axelcypher/atrium/core/AreasReviewTest.kt`: 10 Tests. 3 schlagen gegen `5c13575` erwartungsgemäß fehl und belegen R1 und R2: `Flagge Schottland bleibt erhalten`, `ZWNJ in persischem Wort bleibt erhalten`, `Name nur aus ZWJ oder Variantenselektor gilt als leer`. Die übrigen 7 bestehen und decken Randfälle von `Areas.of`, `version`, Unicode hin und zurück, versteckte Arbeits-App, Klon-Sortierung und Verschieben ab. Wer die Befunde behebt, übernimmt sie in `core/src/test`.
