# Review 18-ordner – Versuch 1

- **Gegenstand:** Schritt 18 „Ordner“, Commit `deb0f8f` (Diff gegen `67b97ee`), Branch `step-18`
- **Reviewer:** unabhängiger Review-Agent, Reasoning high
- **Datum:** 2026-12-12
- **Vorgehen:** `CLAUDE.md`, `docs/reviews/README.md`, Schritt-Datei, vollständiger Diff (37 Dateien) und die geänderten
  Abschnitte in `docs/architecture.md` („Startseite“, „Ordner“, „App-Menü“, „Sicherung“), `docs/design.md`, `docs/plan.md`,
  `CHANGELOG.md` gelesen; dazu im Umfeld `Backups.confirm`/`BackupEntry.prepared`, `updateSlots`, `pick`, `clearSlot`,
  `goHome`/`openMenu`, `HomeDragActions`, `hiddenUnder`/`blockTouchesBelow`, `data_extraction_rules.xml`.
  `:core:test` selbst ausgeführt, mit den eigenen Tests über ein Gradle-Init-Skript als zusätzliches Testverzeichnis (am
  Worktree nichts geändert): alle vorhandenen Tests grün. Lint, `testDebugUnitTest` und `:app:assembleDebug` nicht erneut
  gebaut; die Ausgaben des Umsetzers von unmittelbar vor dem Commit liegen vor (Lint „No issues found“, 71 App-Tests ohne
  Fehler, Debug-APK gebaut). Eigene Tests: `review-tests/core/de/axelcypher/atrium/core/FoldersReviewTest.kt` (6 Tests;
  3 schlagen wie erwartet fehl und belegen R1 und R2, 3 Gegenproben grün). Ohne Gerät: Gesten, Haptik, TalkBack und
  Animationen nur am Code geprüft.

## Kriterien

| Kriterium | Gewicht | Note | Begründung |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 6.5 | Modell in `core` unveränderlich mit klaren Invarianten (eindeutige Kennungen, nie leer, eine App höchstens in einem Ordner je Ort), nachsichtiges Lesen ohne Ausnahme, Bereich gelöscht → Standardbereich, fehlende und versteckte Apps sauber behandelt, offener Ordner schließt, wenn er nichts mehr zeigt. Aber: Legt ein neuer Ordner der Startseite einen anderen leer, verschwindet der neue sofort wieder, und sein Platz verweist ins Leere (R1, Datenverlust auf der Startseite, über einen natürlichen Weg erreichbar). „Kurz halten“ wird sporadisch nicht scharf (R2). |
| Feature-Vollständigkeit | 20 % | 9.0 | Alle Punkte des Umfangs umgesetzt: Modell und Speicher, „In Ordner …“/„Neuer Ordner …“ im Popup (App-Menü, Platz, offener Ordner), Halten auf der Startseite, Ordner-Symbol 2×2 in allen Layouts und auf der Startseite, Fläche mit Name und Raster, Tippen/Popup mit „Aus Ordner entfernen“/Umordnen/Herausziehen, „Umbenennen …“/„Auflösen“, Suche, Punkte, eigener Abschnitt der Sicherung, Doku. Kleine Lücken: kein Umordnen per Bedienungshilfe, kein Mitscrollen beim Ziehen im Ordner (R5). |
| Datenschutz & Sicherheit | 15 % | 9.5 | Keine neue Berechtigung; Ordnernamen nur in SharedPreferences `folders`, von Cloud-Sicherung und Geräteübertragung ausgenommen; `Folders.toString` ohne Namen, Logs nennen nur die Art des Fehlers; unlesbarer Wert wird aufgehoben statt überschrieben; Datenschutz-Absatz der Sicherung nennt die Ordnernamen. |
| Testqualität & Abdeckung | 15 % | 7.5 | Gute Tests in `core`: Modell (Grenzen, Codepunkte, Umordnen, Invariante je Ort, Leerwerden, `keepHome`), JSON (Rundweg, alt/neu, kaputt, andere Fassung, kaputte Ordner/Apps einzeln, Platz mit kaputter Kennung), Menü in allen Layouts, A–Z, Suche, `HomeDrag.release`, `DropHover`, `spread`, `PendingClear`; Sicherungsabschnitt in `app`. Ohne Tests bleiben die Übergänge zwischen Plätzen und Ordnern im ViewModel – genau dort liegt R1 – sowie die Warte-Schleife des Haltens (R2) und `FolderChoice`. |
| Codequalität & Architektur | 10 % | 7.5 | `Folders`/`MenuItem`/`FoldersJson` sauber in `core`, UI als Klebstoff, Anbindung an die Sicherung an einer Stelle. Aber die Übergänge Plätze↔Ordner laufen über sich gegenseitig aufrufende `setFolders`/`updateSlots` mit Zwischenständen (Ursache von R1), und die Warte-Schleife für „kurz halten“ steht dreimal kopiert (R2). |
| Dokumentation | 10 % | 9.0 | Abschnitt „Ordner“ in `docs/architecture.md` sehr vollständig (Modell, Menü, Startseite, Anlegen, Bedienen, Speicher mit Beispiel, Bedienungshilfen, Prüfpunkte am Gerät), `docs/design.md` mit Maßen, Entscheidungen in `docs/plan.md`, Sicherung und Modultabelle nachgezogen, CHANGELOG. Kleine Unstimmigkeiten (R4, R6). |

**Gewichtete Rechnung:** 0.30 × 6.5 + 0.20 × 9.0 + 0.15 × 9.5 + 0.15 × 7.5 + 0.10 × 7.5 + 0.10 × 9.0
= 1.95 + 1.80 + 1.425 + 1.125 + 0.75 + 0.90 = **7.95**

**Ergebnis: 7.95 – bestanden (Schwelle 7).** R1 und R2 sind Befunde mit Funktionsrisiko und werden nach
`docs/reviews/README.md` trotzdem behoben.

## Status früherer Befunde

Erster Versuch, keine früheren Befunde.

## Bewusste Abweichungen

- **Eigener `FolderStore`** statt eines Felds in `areas.json`: begründet und schlüssig. Die Schritt-Datei verlangt einen
  eigenen Abschnitt der Sicherung; ein eigener Store mit eigener Fassung (`FoldersJson.VERSION = 1`) liefert ihn ohne
  Sonderfall, `areas.json` behält seine Fassung, und ein älterer Stand sieht die neue Datei gar nicht.
- **Fassung der Plätze bleibt 1** (`{"folder": …}` zusätzlich): begründet (KDoc `HomeSlotsJson`, `docs/architecture.md`,
  `docs/plan.md`) und richtig abgewogen: Der alte Leser (geprüft am Stand `67b97ee`) liest einen Platz mit `folder` als
  kaputt und leer, alle anderen unverändert; eine neue Nummer ließe ihn alle Plätze verwerfen. Die „neue Formatversion“
  der Schritt-Datei ist damit durch die eigene Fassung der Ordner erfüllt; alte Daten lesen sich unverändert (getestet).
- **Ordner alphabetisch** statt an der Stelle der ersten App: von der Schritt-Datei („bzw.“) gedeckt und begründet.

## Geprüft ohne Befund

- **Modell:** `create`/`add` nehmen die App aus anderen Ordnern desselben Orts, Ordner im App-Menü und auf der Startseite
  bleiben getrennt; `add` mit Stelle ordnet korrekt nach vorn und hinten um (`moveInFolder` rechnet mit der Stelle im
  ganzen Ordner, auch wenn versteckte oder fehlende Apps dazwischen stehen); `remove` der letzten App lässt den Ordner
  verschwinden, auf der Startseite mit seinem Platz; `rename`/`dissolve` mit unbekannter Kennung abgewiesen.
- **Speicher:** `FoldersJson.decode` wirft nicht (falscher Typ, `"area": null`, Fassung als Text, kaputte Apps einzeln),
  `HomeItem.Folder` wird nur mit geprüfter Kennung gebaut (das `require` greift nie bei gelesenen Daten).
- **App-Menü:** `arrange` zeigt je Bereich nur sichtbare Apps des Ordners, eine App in einem fremden Bereich steht dort
  einzeln, `assignArea`/`createArea` nehmen sie aus dem alten Ordner; A–Z ohne doppelte Listen-Schlüssel; Leiste und
  Akkordeon über `items`, Zahl „N Apps“ weiter über `apps`.
- **Suche und Punkte:** Treffer zeigen die App; Punkt am Ordner, wenn eine gezeigte App einen hat, im Menü wie auf der
  Startseite.
- **Zustände:** `goHome`/`openMenu` schließen Ordner und Dialog, eigener `BackHandler` (Popup vor Ordner vor App-Menü),
  Startmenü und Platz-Popup gesperrt, solange ein Ordner offen ist; Popup aus einem Ordner der Startseite ohne die
  Einträge des App-Menüs.
- **Bedienungshilfen:** „Name, Ordner mit N Apps“, Klick- und Langdruck-Beschriftungen, Überschrift in der Fläche,
  darunter liegende Ebenen verborgen.
- **Sicherung:** Abschnitt `folders` mit fester Kennung, Übersicht „N Ordner“, Reihenfolge des Einspielens (Plätze vor
  Ordnern) räumt Plätze mit fehlenden Ordnern über `setFolders` auf.

## Neue Befunde

| Nr. | Schweregrad | Ort | Befund |
|---|---|---|---|
| R1 | Hoch | `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:1468-1476` (`placeAsFolder`), `:1455-1462` (`mergeIntoFolder`), `:1383-1390` (`createFolder`), Ursache `:1522-1527` mit `:1291` | **Neuer Ordner der Startseite verschwindet, sein Platz verweist ins Leere.** Alle drei Wege legen erst den Ordner an (`editFolders { create(…) }`) und setzen erst danach den Platz. `create` nimmt die Apps aus anderen Ordnern der Startseite; wird dabei einer leer (ein Ordner mit einer App bleibt ja bestehen), räumt `setFolders` dessen Platz über `updateSlots` ab, und `updateSlots` ruft `keepHome(next.folders)` – der neue Ordner liegt noch auf keinem Platz und wird sofort wieder gelöscht. Danach setzt der Aufrufer den Platz auf `HomeItem.Folder(neue Kennung)`, die es nicht mehr gibt: Der Platz sieht leer aus, die App, die dort lag, und die gezogene App sind von der Startseite verschwunden, und Ablegen auf diesen Platz scheitert still (`place` → `addToHomeFolder` → `UNKNOWN_FOLDER`), bis die nächste Ordner-Änderung ihn leert. Erreichbar u. a. so: Ordner mit einer App öffnen, die App herausziehen und über einer anderen App kurz halten (`takeOutOfFolder(asFolder = true)`); ebenso „Neuer Ordner …“ im Popup eines Platzes, dessen App die einzige eines anderen Ordners ist, oder Halten einer solchen App über einer anderen. Belegt mit `FoldersReviewTest` (Nachbau der Aufrufe mit `core`-Klassen; zwei Tests rot, die Gegenprobe ohne geleerten Ordner grün). Behebung z. B.: Plätze und Ordner in einem Zug ändern (erst Platz setzen, dann Ordner, oder `keepHome` die gerade angelegte Kennung lassen), am besten als reine Funktion in `core` mit Tests. |
| R2 | Mittel | `app/src/main/kotlin/de/axelcypher/atrium/ui/SlotDrag.kt:300-311`, `:572-580`; `app/src/main/kotlin/de/axelcypher/atrium/ui/Folders.kt:636-644` | **„Kurz halten“ wird sporadisch nicht scharf.** Scharf wird ein Platz nur, wenn `withTimeoutOrNull(wait)` abläuft. Die Restzeit rechnet mit dem Zeitstempel des letzten Ereignisses, der Zeitgeber läuft aber ab dessen Verarbeitung. Kommt ein Ereignis (leichtes Zittern des Fingers, alle 4–16 ms) mit Zeitstempel ≥ Ablauf an, bevor der Zeitgeber abläuft – möglich, sobald die Verarbeitung des vorigen Ereignisses länger dauerte als die des nächsten –, ist `remaining` 0, `takeIf { it > 0 }` liefert `null`, und es wird nie mehr gewartet: Der Platz bleibt ungeschärft, solange der Finger darüber steht, Loslassen tauscht statt einen Ordner anzulegen. Belegt mit `FoldersReviewTest` („Haltezeit – ein Ereignis knapp nach Ablauf …“, Nachbau der Schleife mit `DropHover`). Behebung: nach jedem Ereignis `hover.armed(last)` prüfen und dann scharf machen (bzw. bei Restzeit 0 sofort); die dreifach kopierte Schleife in eine gemeinsame, getestete Hilfe ziehen. |
| R3 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:1362-1529` | **Übergänge Plätze↔Ordner ohne Tests.** `moveToFolder`, `createFolder`, `dissolveFolder`, `moveIntoFolder`, `mergeIntoFolder`, `placeAsFolder`, `takeOutOfFolder`, `setFolders`/`updateSlots` sind reine Logik über `HomeSlots` und `Folders`, liegen aber im ViewModel und sind ungetestet (wie 01 R7); R1 wäre mit einem Test aufgefallen. Vorschlag: als Funktionen eines Werts aus Plätzen und Ordnern in `core`, dort testen; ebenso `FolderChoice.of`. |
| R4 | Niedrig | `docs/architecture.md:660`; `app/src/main/kotlin/de/axelcypher/atrium/ui/LauncherScreen.kt:585-586` | Die Doku nennt „ersetzt, vom Platz entfernt“ als Wege, wie ein Ordner der Startseite verschwindet. Das Popup eines Ordner-Platzes bietet aber nur „Umbenennen …“ und „Auflösen“ (nach Schritt-Datei), Ablegen auf einem Ordner legt die App hinein, eine Verknüpfung wird dort abgewiesen: Einen Ordner samt Apps von der Startseite zu nehmen geht nur über „Auflösen“ (verteilt die Apps auf freie Plätze) oder Leeren. Doku angleichen oder „Vom Platz entfernen“ nachfragen. |
| R5 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/Folders.kt:540-557`, `:500` | Umordnen im Ordner geht nur durch Ziehen: Zellen haben keine Bedienungshilfen-Aktionen wie die Plätze („Nach vorn/hinten verschieben“), und beim Ziehen scrollt das Raster (höchstens 420 dp) nicht mit, Ziele außerhalb der sichtbaren Zeilen sind nicht erreichbar. |
| R6 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:601-604`, `:1223-1232` | Randfälle der Plätze: (a) Eine Sicherung ohne lesbaren Abschnitt `folders` (vor Schritt 18 erstellt oder kaputt) setzt die Plätze ohne `updateSlots`; Ordner der Startseite, die danach auf keinem Platz liegen, bleiben unsichtbar im Speicher und zählen in der nächsten Sicherung mit („N Ordner“), bis eine Änderung der Plätze sie entfernt; die Doku („verschwindet … nicht in einer eingespielten Sicherung“) deckt nur den Fall mit Abschnitt. (b) Ein Ordner-Platz, dessen Apps alle fehlen, sieht leer aus; eine dorthin gezogene oder abgelegte App landet trotzdem im unsichtbaren Ordner, der Platz zeigt dann einen Ordner mit einer App. |

## Was für 8.5 fehlt

- R1 beheben (Plätze und Ordner in einem Zug ändern, der neue Ordner überlebt das Leeren eines anderen) mit Test, am besten
  in `core` (R3).
- R2 beheben (Scharfwerden auch, wenn ein Ereignis die Haltezeit überschreitet) und die Schleife einmal, getestet,
  bereitstellen.
- Die Review-Tests aus `review-tests/` in die regulären Tests übernehmen (nach der Behebung grün).
- R4–R6 sind für 8.5 nicht nötig.
