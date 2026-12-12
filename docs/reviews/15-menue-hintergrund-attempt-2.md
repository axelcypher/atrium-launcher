# Review 15-menue-hintergrund, Versuch 2

## Gegenstand und Vorgehen

- **Gegenstand:** Nachbesserung von Schritt `15-menue-hintergrund` („Hintergrund des App-Menüs“), Commit `31136c8` auf
  Branch `step-15` (Worktree `/tmp/atrium-15`), auf dem ursprünglichen Schritt-Commit `870a50b`.
- **Reviewer:** Claude, high.
- **Gelesen:** `docs/steps/15-menue-hintergrund.md` (Maßstab), das Protokoll von Versuch 1
  (`docs/reviews/15-menue-hintergrund-attempt-1.md`, Note 8.4, R1–R4), `docs/reviews/README.md`, `CLAUDE.md`, der Diff
  `31136c8~1..31136c8` (16 Dateien) mit den geänderten Doku-Stellen (`docs/architecture.md` „Hintergrund des App-Menüs“,
  `docs/design.md` Tabelle oben, `docs/plan.md` Annahmen und Schrittzeile, `CHANGELOG.md`). Ganz gelesen, weil der Diff
  allein nicht reichte: `ui/Backdrop.kt`; in Teilen: `ui/LauncherScreen.kt` (Ebenen, Z. 185–335), `BackdropRows` in
  `ui/SettingsPage.kt`, `covered` und Menü eines Platzes in `ui/HomeScreen.kt` (Suche nach Dauer-Animationen und Popups
  unter der neuen Ebene), Takt der Uhr im `LauncherViewModel`, Test-Abhängigkeiten in `app/build.gradle.kts`.
- **Gebaut und getestet:** `./gradlew --no-daemon -q lint testDebugUnitTest :core:test :app:assembleDebug` → `rc=0`,
  keine Warnungen (Log nur mit den JVM-Hinweisen). Gelaufen sind u. a. `MenuBackdropTest`, `MenuBackdropReviewTest`
  (core), `MenuBlurEffectTest`, `BackdropScrimReviewTest`, `MenuBackdropCodecTest` (app).
- **Review-Test** (unter `review-tests/`, vorübergehend nach `app/src/test/kotlin/de/axelcypher/atrium/ui/` kopiert,
  ausgeführt, 6/6 grün, wieder entfernt): `review-tests/app/MenuBlurAnimationReviewTest.kt`. Er lässt die echte Feder
  aus `rememberMenuBlur` (`spring(StiffnessMediumLow)`) mit einer Frame-Uhr bei 60 Hz ohne Gerät laufen und prüft, was
  Hintergrundbild und Startseite in jedem Frame bekommen: Schließen monoton fallend und am Ende genau 0 bzw. kein Effekt
  (alle Schritte, drei Dichten), Öffnen monoton bis zum gekappten Wert, Unschärfe 0 in keinem Frame mit Effekt, Abbruch
  mitten im Öffnen und Schließen endet ohne Effekt, neuer Effekt nur bei neuem ganzen Pixel, Grenze 150 px bei 3.5 ab
  44 dp (wie dokumentiert). Gemessen: Schließen mit Standard bei 2.8125 dauert 21 Frames (≈ 350 ms), die Startseite
  bekommt dabei 19 neue Effekte.
- Kein Gerät, kein Emulator: Wirkung, Leistung und Aussehen der Unschärfe sind nur am Code, an der Android-Doku und mit
  dem Review-Test geprüft. Der AOSP-Quelltext ließ sich aus dieser Umgebung nicht abrufen (Host gesperrt); Aussagen zu
  HWUI unten sind entsprechend als Kenntnisstand gekennzeichnet.

## Ergebnis der Prüfpunkte aus dem Auftrag

- **`RenderEffect` auf der Startseite, Korrektheit:** `Modifier.menuBlur` ist ein `graphicsLayer`, der den Radius nur im
  Block liest; die Funktion aus `rememberMenuBlur` liest Feder (`Animatable.value`) und Einstellung
  (`rememberUpdatedState`) erst beim Aufruf. Neue Werte lösen damit nur ein neues Setzen der Ebenen-Eigenschaften aus,
  keinen Neuaufbau und kein Layout. Hintergrundbild (`WindowBlur`, `snapshotFlow`) und Startseite lesen dieselbe Funktion,
  laufen also im selben Frame. Die Ebene liegt außen an `HomeSurface` (vor `fillMaxSize`/`pointerInput`); sie
  transformiert nichts, Berührungen und Bedienungshilfen sind unverändert. Das Menü eines Platzes ist ein
  `DropdownMenu` (eigenes Fenster) und unter ihm ist der Radius ohnehin 0; das Startmenü liegt außerhalb der Ebene.
  Korrekt.
- **Leistung:** `BlurEffect` ist gleich bei gleichem Radius (Test), `graphicsLayer` zählt gleiche Effekte nicht als
  Änderung; neu gefiltert wird also nur bei neuem ganzen Pixel, d. h. während der Animation in fast jedem Frame (19 von
  21 beim Schließen), danach nicht mehr. Auf der Startseite gibt es keine Dauer-Animation; die Uhr tickt je Minute. Ob
  die Darstellung das gefilterte Bild einer ruhenden Ebene zwischenspeichert, hängt nach meinem Kenntnisstand in HWUI an
  einem Geräte-Schalter (Cache für Render-Effekte); die Doku führt das richtigerweise als Annahme mit Prüfpunkt 7 und
  Rückweg (Ausblenden statt Verwischen). Großer Radius: Skia verkleinert für große Sigma intern, 150 px sind für die
  App-Seite unkritisch; die Last am Fenster begrenzt die neue Kappung.
- **Radius 0 → wirklich kein Effekt:** `menuBlurEffect` liefert bei ≤ 0 `null`, `setBackgroundBlurRadius(0)` entfernt die
  Unschärfe des Fensters. Die Feder endet genau auf dem Ziel (Review-Test: letzter Radius 0 für alle Werte und Dichten,
  auch nach Abbruch). Mit Unschärfe 0 entsteht in keinem Frame ein Effekt. Ohne Effekt bleibt nur ein eigener
  `RenderNode` ohne Offscreen-Puffer; die Formulierung „kostet nichts extra“ (architecture.md:518) ist dafür vertretbar.
- **Kappung:** `blurRadiusPx` kappt den vollen Wert und rechnet den Anteil vom gekappten; die Animation läuft damit über
  die ganze Dauer (Tests in `MenuBackdropTest`, `MenuBackdropReviewTest`, Review-Test). Dass „+“ oberhalb von 44 dp bei
  Dichte 3.5 nichts mehr ändert, ist in architecture.md benannt.
- **Animation:** dieselbe Feder wie `fadeIn`/`fadeOut`, monoton in beide Richtungen, Umkehr mitten in der Animation sauber
  (Review-Test). Stoppen der Activity pausiert die Feder wie in Versuch 1 beschrieben; das gilt jetzt auch für die
  Startseite und ist durch Prüfpunkt 2 abgedeckt.
- **Bedienungshilfen:** Namen, Werte und Aktionen der Zeilen unverändert; der Hinweis ist weiter reiner Text. Siehe aber
  R5 („Transparenz und Unschärfe reduzieren“) und R6 (Hinweistext).
- **Doku:** R1–R3 sind in architecture.md, design.md, plan.md und CHANGELOG nachgezogen, mit Prüfpunkten 0–7 und
  Rückwegen. „Gleich stark“ ist eine Näherung: Das Fenster verwischt im Compositor, `RenderEffect` mit Skia (Gauß, Sigma
  aus dem Radius); Prüfpunkt 1 („kein Text hinter den App-Namen lesbar“) prüft das am Gerät.

## Kriterien und Noten

| Kriterium | Gewicht | Note | Begründung |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | R1 und R2 sauber behoben; Radius 0 ohne Effekt, Feder endet genau bei 0, auch nach Abbruch (Review-Test); keine Neuaufbauten. Abzug: Startseite wird auch bei vom Nutzer abgeschalteter Unschärfe verwischt (R5), Leistung der Startseiten-Unschärfe nur als Annahme |
| Feature-Vollständigkeit | 20 % | 9.0 | Alle fünf Punkte und jetzt auch das Ziel (Kontrast wie das Benachrichtigungsfeld) erfüllt; Abweichungen von der Schritt-Datei (nur Abdunklung ohne Unschärfe, Hinweistext) sind dokumentiert, aber dort nicht nachgezogen (R5, R6) |
| Datenschutz & Sicherheit | 15 % | 9.5 | Unverändert: keine neue Berechtigung, nichts geloggt, Werte von der Sicherung ausgenommen |
| Testqualität & Abdeckung | 15 % | 8.5 | Review-Tests übernommen, Kappung und `menuBlurEffect` gründlich getestet; Verdrahtung in Compose (`rememberMenuBlur`, gleiche Funktion für Fenster und Startseite) und `setMenuBackdrop` weiter ohne Test (bekannt wie 01 R7) |
| Codequalität & Architektur | 10 % | 9.0 | Ein Radius für beide Wege, späte Zustandslesung im Layer-Block, kleine dokumentierte Funktionen, Logik in `core` |
| Dokumentation | 10 % | 9.0 | Entscheidung (Verwischen statt Ausblenden), Kappung, Fall „nicht unterstützt“, Prüfpunkte 0–7 mit Rückwegen; Schritt-Datei nennt weiter die alte Regel und den alten Text (R5, R6) |

**Rechnung:** 0.30 × 9.0 + 0.20 × 9.0 + 0.15 × 9.5 + 0.15 × 8.5 + 0.10 × 9.0 + 0.10 × 9.0
= 2.70 + 1.80 + 1.425 + 1.275 + 0.90 + 0.90 = **9.0**

**Ergebnis: bestanden** (ab 8.5).

## Status früherer Befunde

| Befund | Schweregrad | Status | Beleg |
|---|---|---|---|
| R1 Startseite unter den Ebenen scharf | Mittel | **behoben** (am Code; Wirkung nur am Gerät prüfbar, Prüfpunkte 1–3) | `ui/Backdrop.kt:55–62` (`rememberMenuBlur`, gemeinsamer Radius), `:87` (`menuBlur`), `:94–95` (`menuBlurEffect`), `ui/LauncherScreen.kt:201–217`; Entscheidung in `docs/plan.md` (Annahmen), `docs/design.md`, `docs/architecture.md:511–522` |
| R2 Radius ohne Obergrenze | Niedrig | **behoben** | `core/.../MenuBackdrop.kt` (`MAX_BLUR_PX = 150`, Anteil vom gekappten Wert), Tests in `MenuBackdropTest` und `MenuBackdropReviewTest`, Doku und Prüfpunkt 7 mit 64 dp |
| R3 Geräte ohne Unschärfe zwischen Fenstern | Niedrig | **behoben** (Doku und Prüfpunkt 0); der neue Hinweistext ist R6 | `docs/architecture.md:542–554`, `:568 ff.` |
| R4 Teile ohne Tests | Niedrig | **weitgehend behoben**: `BackdropScrimReviewTest` und `MenuBackdropReviewTest` übernommen, `MenuBlurEffectTest` neu; offen bleiben `setMenuBackdrop` und die Compose-Verdrahtung (wie 01 R7) | `app/src/test/.../ui/`, `core/src/test/.../core/` |

## Neue Befunde

### R5 – Niedrig: Startseite wird auch bei abgeschalteter Unschärfe verwischt; Schritt-Datei sagt „nur die Abdunklung“

- **Ort:** `app/src/main/kotlin/de/axelcypher/atrium/ui/Backdrop.kt:87`, `ui/LauncherScreen.kt:206`;
  `docs/architecture.md:520–521`; `docs/steps/15-menue-hintergrund.md:29–31` und `:50`.
- **Begründung:** Die Schritt-Datei verlangt: „Ist Unschärfe zwischen Fenstern aus (… Energiesparmodus oder ‚Transparenz
  und Unschärfe reduzieren‘), gilt nur die Abdunklung“; das Akzeptanzkriterium sagt „ohne Unschärfe am Gerät nur die
  Fläche“. Jetzt wird die Startseite in diesem Fall weiter verwischt. Das ist als Annahme in `docs/plan.md` festgehalten
  und folgt dem Vorschlag aus Versuch 1, die Doku begründet es aber nur technisch („Zeichnen in Atrium, nicht im
  Fenster-Manager“). Wer Unschärfe über die Bedienungshilfen abschaltet, bekommt sie in Atrium trotzdem; im
  Energiesparmodus kostet sie während der Animation GPU-Zeit. Die Schritt-Datei ist nicht nachgezogen, Maßstab und
  Umsetzung widersprechen sich also.
- **Vorschlag:** Beim Auftraggeber kurz nachfragen oder die Annahme in `docs/architecture.md` auch für den Fall
  Bedienungshilfe begründen und die Schritt-Datei (Umfang 1, Akzeptanzkriterium) angleichen. Alternative, falls die
  Einstellung des Nutzers Vorrang haben soll: bei `!isCrossWindowBlurEnabled` die Startseite unter den Ebenen
  ausblenden statt verwischen (kein Blur, Kontrast bleibt).

### R6 – Niedrig: Hinweistext ohne Rückfrage geändert und ohne Ursache

- **Ort:** `app/src/main/res/values/strings.xml:54`, `ui/SettingsPage.kt:268`; `docs/design.md:25` (Zeile „Hinweis unter
  ‚Unschärfe‘“), `docs/architecture.md:551–554`; `docs/steps/15-menue-hintergrund.md:37`.
- **Begründung:** Versuch 1 hatte vorgeschlagen, einen allgemeineren Text beim Auftraggeber anzufragen. Stattdessen steht
  jetzt „Für das Hintergrundbild am Gerät gerade nicht verfügbar“: Der Fall „nicht unterstützt“ stimmt damit, aber der
  Nutzer erfährt nicht mehr, *warum* (Energiesparmodus, Bedienungshilfen) und was er tun kann. „gerade“ passt für ein
  Gerät ohne Unterstützung nur bedingt. architecture.md sagt, der Text „sagt, dass die Startseite weiter verwischt wird“;
  das steht dort höchstens mittelbar („Für das Hintergrundbild“). Die Schritt-Datei nennt weiter den alten Text.
- **Vorschlag:** Text mit Ursache, z. B. „Für das Hintergrundbild gerade aus (Energiesparmodus, Bedienungshilfen) oder vom
  Gerät nicht unterstützt“, beim Auftraggeber bestätigen lassen; Schritt-Datei und die Aussage in architecture.md
  angleichen.

### Hinweise (ohne Schweregrad)

- Ob HWUI das gefilterte Bild der ruhenden Startseite zwischenspeichert, ist geräteabhängig; bleibt es bei Prüfpunkt 7
  als Annahme mit Rückweg, ist das ausreichend. Prüfpunkt 7 sollte das Scrollen im offenen App-Menü (schon genannt) auf
  dem Gerät des Auftraggebers einschließen, denn ohne Cache wird die Startseite dann in jedem Frame neu gefiltert.
- „Gleich stark“ (design.md, architecture.md) ist eine Näherung: Fenster und `RenderEffect` rechnen den Radius
  unterschiedlich in Unschärfe um. Prüfpunkt 1 deckt das ab.
- Den Review-Test `review-tests/app/MenuBlurAnimationReviewTest.kt` nach `app/src/test/kotlin/de/axelcypher/atrium/ui/`
  übernehmen; er braucht keine neuen Abhängigkeiten (Feder aus `animation-core`, Frame-Uhr im Test).

## Was für 8.5 fehlt

Keine Punkte offen (bestanden mit 9.0). Empfohlen vor dem Merge bzw. im nächsten Zug: R5 und R6 mit dem Auftraggeber
klären und die Schritt-Datei angleichen, den Review-Test übernehmen.
