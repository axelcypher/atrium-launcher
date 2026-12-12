# Review 20-app-name-und-symbol – Versuch 1

- **Gegenstand:** Schritt 20 „Eigener Name und eigenes Symbol je App“, Commit `d21da17` (Diff gegen `ea752c9`), Branch
  `step-20`
- **Reviewer:** unabhängiger Review-Agent, Reasoning high
- **Datum:** 2026-12-12
- **Vorgehen:** `CLAUDE.md`, `docs/reviews/README.md`, Schritt-Datei, vollständiger Diff (26 Dateien) und die
  geänderten Abschnitte in `docs/architecture.md` („Apps“, „Bereiche“, „Symbole“, „Suche“), `docs/design.md`,
  `docs/plan.md`, `CHANGELOG.md` gelesen; dazu im Umfeld `AppIcons` (Zwischenspeicher, Laden), `AreasJson.decodeIcon`,
  `Areas.cleanName`, `AreaNameDialog`, `keptWhileClosing`, `LauncherViewModel` (init, `reload`, Schließen der Ebenen).
  `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün (Lint: „No issues found“, Debug-APK gebaut).
  Eigene Tests: `review-tests/AppOverridesReviewTest.kt` (9 Tests, Paket `de.axelcypher.atrium.core`), zum Ausführen
  vorübergehend nach `core/src/test` kopiert und danach wieder entfernt: alle grün.

## Kriterien

| Kriterium | Gewicht | Note | Begründung |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | Modell unveränderlich mit klaren Invarianten (Name bereinigt, 1–50 Codepunkte, kein Symbol auf sich selbst, ≤ 1000 Einträge); JSON-Lesen wirft nie und verliert nur den kaputten Teil; Zurücksetzen nimmt den Systemnamen aus `systemLabel`, auch bei schon umbenanntem Eintrag. Eigene Namen werden in der App-Liste selbst angewendet (`loaded`), damit wirken sie in allen Layouts, A–Z, Leiste, Suche (beide Namen, bessere Stufe), Startseite, Bedienungshilfen und Meldungen. Symbol-Stufe 1 korrekt ersetzt, Rückfall auf die normale Reihenfolge; Zwischenspeicher-Schlüssel mit Verweis des eigenen Symbols und Kalendertag auch der Ziel-App. Aufräumen mit 60-s-Frist (monotone Uhr) und Profil-Bedingung korrekt. Kleine Mängel: R1, R2. |
| Feature-Vollständigkeit | 20 % | 9.5 | Alle fünf Punkte des Umfangs umgesetzt: Modell und JSON mit Version, Store in SharedPreferences, beide Menüeinträge mit Dialog (vorbelegt, Originalname, „Zurücksetzen“) und Symbol-Auswahl mit „Originalsymbol“, Wirkung überall, Doku. Die Einträge auf der Startseite kommen wie vorgesehen mit Schritt 16. |
| Datenschutz & Sicherheit | 15 % | 9.5 | Keine neue Berechtigung; Namen nur in SharedPreferences `apps`, von Cloud-Sicherung und Geräteübertragung ausgenommen; Logs nennen nur die Art des Fehlers, nie Namen; Zeichnungsnamen über `AreaIcon.Pack.of` geprüft (Pfade wie `../b` fallen weg, Review-Test); Zeichnungen nur aus dem geladenen Pack. |
| Testqualität & Abdeckung | 15 % | 8.5 | 26 neue Tests in `core`: Modell (Grenzen, Codepunkte, Zurücksetzen, Höchstzahl, Frist, Profil-Bedingung, Rückkehr), JSON (Rundweg, feste Textform, dokumentiertes Beispiel, kaputte Datei, kaputte Einträge einzeln, Doppelschlüssel) und Anwendung auf Sortierung, A–Z, Leiste und Suche. Ohne Tests bleibt die Verdrahtung in `app` (R3). |
| Codequalität & Architektur | 10 % | 8.5 | Fachlogik sauber in `core`; `IconPickerTarget` verallgemeinert die Auswahl ohne Sonderfälle im Raster, Bereichssymbole laufen unverändert (`AreaIconTarget.of`, `withOwnIcon`). Kleinere Punkte: R4. |
| Dokumentation | 10 % | 8.5 | `docs/architecture.md` (Apps mit Wirkung, Speicher, Beispiel-JSON, Aufräumen; Symbole; Suche), `docs/design.md` (Dialog, offen gelassene Entscheidungen), `docs/plan.md`, `CHANGELOG.md` sorgfältig. Modultabelle nicht nachgezogen (R5). |

**Gewichtete Rechnung:** 0.30 × 9.0 + 0.20 × 9.5 + 0.15 × 9.5 + 0.15 × 8.5 + 0.10 × 8.5 + 0.10 × 8.5
= 2.70 + 1.90 + 1.425 + 1.275 + 0.85 + 0.85 = **9.0**

**Ergebnis: 9.0 – bestanden.**

## Status früherer Befunde

Erster Versuch, keine früheren Befunde.

## Geprüft ohne Befund

- **Modell und JSON:** `rename` setzt bei leerem, nur unsichtbarem oder dem Systemnamen gleichem Text zurück (auch in
  anderer Unicode-Normalform und bei einem Systemnamen über 50 Zeichen ohne Fehler, Review-Tests); `setIcon` mit dem
  eigenen Symbol gilt als „Originalsymbol“; `TOO_MANY` nur für neue Apps, vorhandene bleiben änderbar. `decode`: andere
  Fassung, `"1"`, `1.5`, kein Objekt ergeben `null`; Name `null`, Zahl, leer, zu lang, Symbol auf sich selbst (auch
  `#00`), kaputtes Symbol kosten nur sich (Review-Tests). 50 Emoji überstehen Speichern und Lesen.
- **Anwendung:** `applyOverrides` löst App-Symbole gegen die Liste mit Systemnamen auf (keine Ketten, keine Kreise),
  sortiert danach nach dem angezeigten Namen; alle Verbraucher (`menu`, `hiddenApps`, `home`, `pickerApps`,
  `areaIcons`, `bestMatch`, Rail-Auswahl, Toasts, `contentDescription`) lesen `loaded`. Vor dem Lesen der eigenen
  Namen zeigt das Menü keine App, die Startseite bleibt bei `null`.
- **Symbole:** `AppIcons.render` zuerst eigenes Symbol, sonst `renderOwn` (Stufen 1–3); `IconKey.custom` und die
  Schlüssel von `iconLook` laden nur die geänderte App neu; Zurück auf „Originalsymbol“ darf den Eintrag ohne Verweis
  wiederverwenden (gleicher Ladestand).
- **Aufräumen:** `sweep` nur für Profile mit mindestens einer App in der Liste, Frist ab erstem Fehlen, Neustart der
  Frist bei Rückkehr, veraltete Fristen fallen weg (Review-Test); Schreiben nur bei Änderung, alles auf dem Main-Thread.
- **Bereichssymbole:** Auswahl aus den Einstellungen öffnet wie bisher (`areasReady`), ohne „Originalsymbol“; Wahl über
  `editAreas`; Bereichssymbol einer App zeigt deren normales Symbol (dokumentiert). Bestehende Tests der Bereiche und
  der Textform der Bereichssymbole grün.
- **Dialog „App umbenennen“:** vorbelegt, Cursor am Ende, Originalname, Fehler bleibt im Dialog (Live-Region),
  „Zurücksetzen“ nur mit eigenem Namen; Home und Öffnen des Menüs schließen ihn.

## Neue Befunde

| ID | Schweregrad | Datei:Zeile | Befund |
|---|---|---|---|
| R1 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:368`, `:905` | Verschwindet die App, während Symbol-Auswahl oder Dialog „App umbenennen“ offen sind, liefern `iconPicker` bzw. `appRename` `null` und die Oberfläche blendet aus, aber `_iconPicker`/`_appRename` bleiben gesetzt (und `packDrawables` mit der Namensliste des Packs im Speicher). Kommt die App zurück (kurzes Fehlen beim Update, Neuinstallation bei offenem Menü), taucht Auswahl bzw. Dialog ungefragt wieder auf; die Eingabe im Dialog ist dann weg (`remember` hat die Composition verlassen). Vorschlag: bei `null` den internen Zustand mit zurücksetzen (bzw. `closeIconPicker()`), oder den Dialog über das kurze Fehlen hinweg stehen lassen. |
| R2 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:967` | Nach der Frist stößt `sweepOverrides` ein vollständiges `reload()` an: Das liest das Icon-Pack neu und leert beide Zwischenspeicher, alle sichtbaren Symbole werden neu gezeichnet, nur um `sweep` noch einmal auf eine meist unveränderte Liste anzuwenden (jede echte Änderung lädt ohnehin neu). Ein erneutes `sweep` auf `installedApps.value.apps` genügte. Einmal je verschwundener App mit Eintrag, daher nur Niedrig. |
| R3 | Niedrig | `core/src/test/kotlin/de/axelcypher/atrium/core/AppOverridesMenuTest.kt:24`; `app/src/main/kotlin/de/axelcypher/atrium/apps/AppOverrideStore.kt:73` | Ohne Tests bleiben `applyOverrides` (Anwendung, Auflösung der App-Symbole, Sortierung), `AppIcons.keyOf`/`render` für eigene Symbole, `sweepOverrides` mit Nachladen, `chooseIcon` für verschwundene Apps und das Aufheben unlesbarer Werte in `AppOverrideStore`. Der Menü-Test bildet das ViewModel nach („Wie das ViewModel“) statt die echte Funktion zu prüfen. Ein generisches `apply(apps, entry, search)` in `core` wäre testbar. Wie 01 R7. |
| R4 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/AppEditing.kt:44`; `app/src/main/kotlin/de/axelcypher/atrium/apps/AppOverrideStore.kt:73`; `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt:903–911` | Codequalität: `AppNameDialog` kopiert Feld, Fokus, Fehlerzeile und Knöpfe aus `AreaNameDialog` (`ui/AppMenu.kt:495`) statt sie um Hinweis und dritten Knopf zu erweitern; `applyOverrides` (Anzeige-Logik) steht in der Datei des Speichers; `_appRename`, `appRename`, `overridesMissing` und `overridesRecheck` stehen nach dem `init`-Block, aus dem `reload` → `sweepOverrides` gestartet wird. Das ist heute sicher, weil `reload` erst nach dem Lesen der Bereiche (Wechsel auf IO) läuft, hängt aber an dieser Unterbrechung; bisher standen alle Eigenschaften vor `init`. |
| R5 | Niedrig | `docs/architecture.md:9–10` | Modultabelle nicht nachgezogen: `AppOverrides`, `AppOverridesJson` (core) sowie `apps.AppOverrideStore` und `ui.AppEditing` (app) fehlen; `icons.AreaIconTarget` heißt dort weiter „Symbol eines Bereichs, aufgelöst“, dient jetzt auch eigenen Symbolen von Apps. |
| R6 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/ui/IconPicker.kt:162` | In der Auswahl einer App steht die App selbst auch im Reiter „Apps“; ihre Zelle wirkt wie „Originalsymbol“ (`setIcon` mit dem eigenen Symbol), ist aber nie hell hinterlegt, auch wenn kein eigenes Symbol gilt. Zwei gleichwertige Wahlen, nur eine markiert; Hinweis, keine Funktionsstörung. |

Hinweis ohne Abwertung: Einträge aus einem Profil ohne App in der Liste (Arbeitsprofil dauerhaft entfernt, Klon-Profil
ohne Apps) bleiben stehen und zählen zur Höchstzahl. Das folgt aus der gewollten Profil-Bedingung und ist in
`docs/architecture.md` („Verschwundene Apps“) beschrieben.

## Was für 8.5 fehlt

Keine Punkte offen. R1–R6 sind kleine Mängel ohne Funktionsrisiko und können im nächsten passenden Schritt behoben
werden; die Review-Tests aus `review-tests/AppOverridesReviewTest.kt` sollten dabei in `core/src/test` übernommen
werden.
