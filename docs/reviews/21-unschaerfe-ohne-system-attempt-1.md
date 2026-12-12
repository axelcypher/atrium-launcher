# Review 21-unschaerfe-ohne-system – Versuch 1

- **Gegenstand:** Schritt 21 „Unschärfe ohne System-Blur, Kontrast der Einstellungen“, Commit `8d31172` (Diff gegen
  `67b97ee`), Branch `step-21`
- **Reviewer:** unabhängiger Review-Agent, Reasoning high
- **Datum:** 2026-12-12
- **Vorgehen:** `CLAUDE.md`, `docs/reviews/README.md`, Schritt-Datei, vollständiger Diff (18 Dateien) und die geänderten
  Abschnitte in `docs/architecture.md` („Hintergrund des App-Menüs“, „Sicherung“, „Berechtigungen“, Modultabelle),
  `docs/design.md`, `docs/plan.md` (Annahme mit Recherche), `CHANGELOG.md` gelesen; im Umfeld `LauncherScreen`
  (Aufbau der Ebenen, `menuShown`), `rememberCrossWindowBlur`, `ActionRow`, `AtriumColors`, Manifest und
  `data_extraction_rules.xml`. Recherche gegengeprüft (siehe unten). `./gradlew lint testDebugUnitTest :core:test
  :app:assembleDebug` grün (Lint: „No issues found“, Debug-APK aktuell). Eigene Tests:
  `review-tests/OwnWallpaperReviewTest.kt` (8 Tests, Paket `de.axelcypher.atrium.core`), zum Ausführen vorübergehend
  nach `core/src/test` kopiert und danach wieder entfernt: alle grün. Kein Gerät; alles Sichtbare nur am Code geprüft.

## Kriterien

| Kriterium | Gewicht | Note | Begründung |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 8.5 | Weg sauber gewählt (`BackdropWay`: System vor eigener Kopie vor scharf, Unschärfe 0 immer aus). Bild wird schon beim Dekodieren auf den Bildschirm in natürlicher Lage verkleinert und mittig zugeschnitten (`ImageDecoder` mit `setTargetSize` und `crop`, EXIF beachtet, Software-Bitmap), damit das System nichts mehr zuschneidet und die Kopie deckungsgleich liegt; Kopie im Hochformat vollständig gezeigt (Review-Test über mehrere Bildschirme und Bildgrößen, höchstens 1 Pixel Rundung). Gültigkeit über `getWallpaperId(FLAG_SYSTEM)`, Kopie atomar geschrieben (`.tmp`, Umbenennen, Rest löschen), alles hinter einem `Mutex` auf `Dispatchers.IO`; Verwischen auf `Dispatchers.Default` mit `produceState`, die vorige Kopie bleibt bis zum neuen Ergebnis; Fortschritt nur beim Zeichnen gelesen. Fehlerfälle (Dekodieren, `setBitmap` liefert 0, `SecurityException`) enden mit Meldung, ohne Zustand zu ändern. Mängel: R1 (Wechsel bei sichtbarem Atrium), Annahmen zu One UI (Nummer, Zuschnitt) nur am Gerät prüfbar, sauber als Prüfpunkte 8–12 festgehalten. |
| Feature-Vollständigkeit | 20 % | 9.0 | Alle sechs Punkte umgesetzt: Recherche im Plan, eigene Unschärfe mit derselben Feder (als Überblenden, begründet), Mindest-Abdunklung 75 % ohne Kopie mit Hinweis „Hintergrundbild in Atrium wählen“, Einstellungsseite immer auf `AtriumColors.Sheet`, Bild nicht in der Sicherung, Doku und CHANGELOG. Kleiner Mangel R2 (Hinweis bei Unschärfe 0). |
| Datenschutz & Sicherheit | 15 % | 9.0 | Kein Lesen des System-Hintergrunds, keine gefährliche oder Sonder-Berechtigung; Photo Picker ohne Berechtigung, `SET_WALLPAPER` normal und nur auf Tippen; Kopie in `noBackupFilesDir`, Cloud-Sicherung und Übertragung ohnehin ausgeschlossen, Atriums Sicherungsdatei ohne Bild; Logs nennen nur die Fehlerklasse. Kleiner Punkt R4 (`allowBackup = true` beim Setzen). |
| Testqualität & Abdeckung | 15 % | 8.5 | 17 neue Tests in `core`: Weg, Mindest-Abdunklung, Hinweis, Dateiname und Gültigkeit der Kopie, natürliche Lage, Zuschnitt (groß, klein, ungerade, ungültig), Größe der Kopie, Sigma-Umrechnung, Boxbreiten, Unschärfe (Fläche, Punkt, Kante, Alpha). Ohne Test bleiben die Auswahl der gültigen Kopie in `OwnWallpaper.readValid` (R3) und die Compose-Verdrahtung, wie 01 R7. |
| Codequalität & Architektur | 10 % | 9.0 | Logik in `core` (`BackdropWay`, `WallpaperHint`, `WallpaperCopyFile`, `WallpaperCrop`, `GaussBlur`), Android-Teil schmal (`OwnWallpaper`), `MenuBlur` statt Funktionswert macht Fortschritt und vollen Radius lesbar ohne Neuaufbau; KDocs durchgehend. `readValid` könnte als reine Funktion nach `core` (R3). |
| Dokumentation | 10 % | 9.0 | `docs/architecture.md` sehr gründlich (Weg, eigene Unschärfe, Zuschnitt, Wählen, Gültigkeit, Hinweis, Berechtigung, Sicherung, Prüfpunkte 8–12), `docs/design.md` mit Texten und Maßen, `docs/plan.md` mit belegter Recherche, CHANGELOG. Kein Gerätemodell im Repo. Kleine Unstimmigkeit R4. |

**Gewichtete Rechnung:** 0.30 × 8.5 + 0.20 × 9.0 + 0.15 × 9.0 + 0.15 × 8.5 + 0.10 × 9.0 + 0.10 × 9.0
= 2.55 + 1.80 + 1.35 + 1.275 + 0.90 + 0.90 = 8.775 ≈ **8.8**

**Ergebnis: 8.8 – bestanden** (Schwelle 7).

## Status früherer Befunde

Erster Versuch, keine früheren Befunde.

## Recherche gegengeprüft

- **Unschärfe zwischen Fenstern:** Der Hersteller schaltet sie mit `ro.surface_flinger.supports_background_blur` frei;
  vor Android 17 QPR2 nur auf ausgewählten Geräten, danach entfällt die Eigenschaft
  (https://source.android.com/docs/core/display/window-blurs). Die Frage „Why does OneUI not support CrossWindowBlur?“ im
  Samsung-Entwicklerforum hat keine Antwort von Samsung, nur den Verweis auf die Kosten
  (https://forum.developer.samsung.com/t/why-does-oneui-not-support-crosswindowblur/34386). Deckt sich mit `docs/plan.md`.
- **Hintergrundbild lesen ab Android 14:** AOSP-Änderung „Update read wallpaper methods (U and above)“
  (https://android.googlesource.com/platform/frameworks/base/+/b55648924c6d): `getDrawable`, `peekDrawable`,
  `getFastDrawable`, `peekFastDrawable` und `getWallpaperFile` liefern ohne `READ_WALLPAPER_INTERNAL` das Standardbild;
  ausgenommen ist nur, wer `MANAGE_EXTERNAL_STORAGE` hat. Deckt sich mit der Begründung im Plan; der gewählte Weg ohne
  Leseberechtigung ist der einzige ohne Sonder-Berechtigung und entspricht dem Vorschlag der Schritt-Datei.

## Geprüft ohne Befund

- **Weg und Abdunklung:** `SHARP` hebt nur auf mindestens 75 %, ein höherer Wert bleibt; `OFF`, `SYSTEM`, `OWN` nutzen
  den eingestellten Wert; die Zahl in den Einstellungen bleibt der eingestellte Wert. Mit Unschärfe zwischen Fenstern
  ändert sich gegenüber Schritt 15 nur der (gewollte) Hintergrund der Einstellungsseite. 75 % von `#383838` über Weiß
  ergibt etwa `#6A6A6A`, weißer Text darauf rund 5:1.
- **Zuschnitt:** `plan` vergrößert nie, liegt immer im verkleinerten Bild und hat das Seitenverhältnis des Bildschirms,
  auch bei extremen Formaten (10000 × 1, 1 × 10000; Review-Test). Im Querformat zeigt die Kopie dieselbe Mitte wie ein
  mittig zuschneidendes System (Review-Test); dass das System die Mitte zeigt, bleibt Prüfpunkt 11. Keine
  `setWallpaperOffsets`, also Mitte ohne Parallaxe.
- **Unschärfe:** `GaussBlur` erhält den Mittelwert (Review-Test), die Streuung einer hellen Linie entspricht Sigma auf
  unter 20 % (Review-Test), Radius größer als das Bild bricht nicht. Sigma wie Skia (`0.57735 · r + 0.5`), um das
  Verhältnis Kopie zu Fläche verkleinert. Laufzeit im Review-Test (360 × 780, Bildschirm 1440 breit, voller Radius)
  rund 0,15 s auf der JVM; das läuft im Hintergrund und nur bei neuer Kopie, neuem Radius oder neuer Größe.
- **Kopie:** Fehlende Ordner, halbe Dateien, fremde Namen, Nummer 0 oder negativ werden verworfen; schlägt nur das
  Schreiben fehl, gilt die Kopie bis zum Prozessende im Speicher (dokumentiert). `setBitmap` komprimiert synchron, das
  Recyceln danach ist sicher; `scale` mit gleicher Größe wird nicht recycelt.
- **Threads:** Dekodieren, Setzen, Schreiben, Lesen, `getWallpaperId` auf IO; Verwischen auf Default; auf dem
  Main-Thread nur Zustandswechsel und das Zeichnen einer kleinen Bitmap.
- **Einstellungsseite und Bedienungshilfen:** `AtriumColors.Sheet` (95 % `#0C0C0C`) statt `LocalMenuScrim`; App-Menü,
  „Versteckte Apps“, „App wählen …“ nutzen weiter die Fläche. Hinweis als Text, „Hintergrundbild wählen …“ als Knopf
  (`Role.Button`, 56 dp), Fehler als Toast.
- **Sicherung:** `noBackupFilesDir`, nicht in Atriums Sicherungsdatei, App-Sicherung des Systems ohnehin aus.
- **Repo:** kein Gerätemodell, kein Modellname; „One UI“ nennt nur die Oberfläche des Herstellers.

## Neue Befunde

| ID | Schweregrad | Datei:Zeile | Befund |
|---|---|---|---|
| R1 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/wallpaper/OwnWallpaper.kt:72`; `app/src/main/kotlin/de/axelcypher/atrium/MainActivity.kt:484` | Die Kopie wird nur beim Start und in `onStart` geprüft. Setzt eine andere App das Hintergrundbild, während Atrium sichtbar bleibt (App mit wechselnden Hintergrundbildern, Dienst des Herstellers), legt das App-Menü bis zum nächsten `onStart` die verwischte alte Kopie über das neue Bild. Vorschlag: `WallpaperManager.addOnColorsChangedListener` (ohne Berechtigung, meldet `FLAG_SYSTEM`) ruft `refresh()`, solange Atrium gestartet ist. |
| R2 | Niedrig | `core/src/main/kotlin/de/axelcypher/atrium/core/BackdropWay.kt:70–75`; `app/src/main/kotlin/de/axelcypher/atrium/ui/SettingsPage.kt:293` | Bei Unschärfe 0 (Weg `OFF`) verspricht der Hinweis Verwischen: ohne Kopie „… dann verwischt Atrium es selbst“, mit Kopie „Atrium verwischt das hier gewählte selbst“, obwohl nichts verwischt wird (Review-Test belegt `OFF` mit Hinweis `OWN`). Vorschlag: bei Unschärfe 0 einen Hinweis ohne dieses Versprechen oder den Zusatz „sobald Unschärfe über 0 steht“. |
| R3 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/wallpaper/OwnWallpaper.kt:113–131` | Die Auswahl der gültigen Kopie (höchste Nummer, Löschen der übrigen, Behalten der Kopie im Speicher bei fehlender Datei, Neu-Dekodieren bei anderer Nummer) ist Logik ohne Test; als reine Funktion in `core` (z. B. `WallpaperCopyFile.select(names, current, shownId)`) wäre sie testbar. Nebenbei, nur theoretisch: Scheitert das Schreiben der neuen Kopie und ist danach die Nummer nicht lesbar, wird die ältere Datei statt der Kopie im Speicher dekodiert. Wie 01 R7. |
| R4 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/wallpaper/OwnWallpaper.kt:155`; `docs/architecture.md:868` | `setBitmap(…, allowBackup = true, …)` erlaubt der Sicherung des Systems, das gewählte Foto als Hintergrundbild mitzunehmen und auf einem neuen Gerät wiederherzustellen. Das entspricht der Auswahl des Systems, steht aber im Gegensatz zu Atriums sonstigem Ausschluss jeder System-Sicherung und zur Doku („auf einem anderen Gerät wählt man es neu“). Entweder `false` übergeben oder die Entscheidung in `docs/architecture.md` („Sicherung“) nennen. |

Hinweise ohne Abwertung: Der Ausschnitt ist nicht wählbar (immer die Mitte); das ist die Folge des Wegs, bei dem Kopie
und System deckungsgleich bleiben, und in `docs/design.md` genannt. Die eigene Unschärfe blendet vom scharfen zum
verwischten Bild über statt den Radius wachsen zu lassen; begründet und dokumentiert. Ob One UI eine Nummer des
Hintergrundbilds meldet und das Bild ohne Zoom oder Versatz zeigt, entscheiden die Prüfpunkte 9 und 10 am Gerät.

## Was für 8.5 fehlt

Keine Punkte offen. R1–R4 sind kleine Mängel ohne Funktionsrisiko und können im nächsten passenden Schritt behoben
werden; die Review-Tests aus `review-tests/OwnWallpaperReviewTest.kt` sollten dabei in `core/src/test` übernommen
werden (der Test zu R2 ist nach der Behebung anzupassen).
