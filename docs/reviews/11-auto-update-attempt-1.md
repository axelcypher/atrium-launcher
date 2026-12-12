# Review 11-auto-update, Versuch 1

## Gegenstand

- Schritt `11-auto-update` (Auto-Update aus den GitHub-Releases), Commit `5b6d7e2` auf
  `claude/project-thread-u66mbb` (Basis `origin/dev` = `36c1c65`, Diff `origin/dev..5b6d7e2`, ein Commit).
- Reviewer: Claude, high.
- Vorgehen: `CLAUDE.md`, `docs/reviews/README.md`, Schritt-Datei und der ganze Diff gelesen (`core`: `UpdateRelease`,
  `UpdateClient`, `UpdateSchedule` mit Tests; `app`: `AtriumUpdates`, `ApkVerifier`, `ApkInstaller`,
  `InstallResultReceiver`, `MainActivity`, `LauncherScreen`, Manifest, Strings, `app/build.gradle.kts`; Doku:
  `CLAUDE.md`, `README.md`, `CHANGELOG.md`, `docs/architecture.md`, `docs/design.md`, `docs/plan.md`,
  `docs/releasing.md`). Aus dem übrigen Code nur `startSafely`, die `configChanges` der Activity, `build.gradle.kts`
  (Versionscode aus `CI_VERSION_CODE`) und `.github/workflows/ci.yml`.
  Gebaut und geprüft mit `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` (Exit 0, Lint „No issues
  found“). Zusätzlich ein signierter Release-Build mit einem Wegwerf-Schlüssel (`CI_VERSION_CODE=58`,
  `:app:assembleRelease :app:bundleRelease`, danach wieder gelöscht): Ausgabe `atrium-0.1.0-58-release.apk` und
  `atrium-0.1.0-58-release.aab`, also genau das Muster von `UpdateAssetName`; der Glob der CI
  (`app/build/outputs/apk/release/*.apk`) trifft nur die APK (daneben liegen nur `output-metadata.json` und der Ordner
  `baselineProfiles`). `aapt2 dump permissions`: neu sind genau `INTERNET`, `REQUEST_INSTALL_PACKAGES` und
  `UPDATE_PACKAGES_WITHOUT_USER_ACTION`; `InstallResultReceiver` mit `exported=false`, ohne Intent-Filter. Im Code
  kommen als Adressen nur `api.github.com/repos/axelcypher/atrium-launcher/releases/latest` und das Präfix
  `github.com/axelcypher/atrium-launcher/releases/download/` vor; keine `Log`-Aufrufe im Update-Code.
  Eigene Tests unter `review-tests/` geschrieben und vorübergehend in `core/src/test` ausgeführt (danach entfernt):
  11 grün, einer rot (R4, beabsichtigt). Kein Gerät: `PackageInstaller`, Bestätigungsdialog, Freigabe und Neustart am
  Code und an der Android-Dokumentation beurteilt.

## Kriterien

| Kriterium | Gewicht | Note | Gewichtet |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 8.8 | 2.64 |
| Feature-Vollständigkeit | 20 % | 9.5 | 1.90 |
| Datenschutz & Sicherheit | 15 % | 9.3 | 1.395 |
| Testqualität & Abdeckung | 15 % | 8.5 | 1.275 |
| Codequalität & Architektur | 10 % | 9.0 | 0.90 |
| Dokumentation | 10 % | 9.0 | 0.90 |
| **Gesamt** | | | **9.01** |

Rechnung: 0.3 × 8.8 + 0.2 × 9.5 + 0.15 × 9.3 + 0.15 × 8.5 + 0.1 × 9.0 + 0.1 × 9.0 = 9.01 → **bestanden** (9.0).

Begründung in Kürze:

- **Korrektheit:** Der Client ist sauber: nur HTTPS, 404 = kein Release, Antwort auf 1 MB begrenzt, alle Fehler
  (HTTP, JSON, IO) werden zu `UpdateException`. Der Download schreibt nach `.part`, bricht ab, sobald mehr Bytes als
  angekündigt kommen, vergleicht Länge und SHA-256 und entfernt die `.part` in `finally`; die Zieldatei wird erst durch
  `renameTo` ersetzt (eine gescheiterte Prüfung lässt eine ältere Datei unberührt, auch bei abgerissener Verbindung,
  Review-Test). Weiterleitungen: `HttpURLConnection` folgt nur innerhalb desselben Protokolls, GitHubs Umleitung auf
  seinen Speicher (`release-assets.githubusercontent.com` bzw. `objects.githubusercontent.com`) bleibt HTTPS, Länge
  und Prüfsumme gelten für die endgültige Antwort. `ApkVerifier` prüft Paket, Versionscode gleich dem Namen des Assets
  und größer als der installierte, gemeinsames Zertifikat (Rotation über `signingCertificateHistory`); Android setzt
  die genaue Signaturregel ohnehin durch. Der Ablauf in `AtriumUpdates` läuft vollständig im Main-Thread
  (`Dispatchers.Main.immediate`, Empfänger im Main-Thread), Netz und Dateien in `Dispatchers.IO`. Keine Endlosschleife
  von Sitzungen: Nach verlangter Bestätigung, gescheiterter Installation oder Abbruch im Dialog setzt `onlyOnTap` den
  stillen Versuch aus, `installing` verhindert doppelte Sitzungen, eine halb geschriebene Sitzung wird verworfen.
  `configChanges` der Activity deckt Drehen und Größenwechsel ab, ein `onStop` durch Neuaufbau löst also praktisch
  keine Installation vor den Augen des Nutzers aus. `PendingIntent` mutable, aber explizit an den nicht exportierten
  Empfänger (so verlangt es `PackageInstaller`). Abzüge: Zustand nur im Speicher (R1), wiederholter Download bei
  dauerhaft scheiternder Prüfung (R2), aufgeschobener Bestätigungsdialog (R3), zweites Tippen nach „erneut versuchen“
  (R5).
- **Vollständigkeit:** Alle Punkte der Schritt-Datei sind da: Modelle, `UpdateAssetName`, `UpdateSelector` mit allen
  genannten Regeln, `UpdateClient`, `UpdateSchedule`/`UpdateStatus`/`UpdateStep`, die vier App-Klassen,
  `base.archivesName` (am signierten Build nachgeprüft), die drei Berechtigungen und der Empfänger, der Eintrag im
  Startmenü als erster mit „installieren“/„erneut versuchen“, der Hinweis-Toast vor der Einstellung „Unbekannte Apps
  installieren“, Prüfen nur bei `onStart` und nie in Debug-Builds, still nur nach `onStop`, Bestätigung nur auf Tippen.
  Ohne neueres Release wird `cacheDir/updates/` geleert.
- **Datenschutz & Sicherheit:** Internet nur für zwei feste Adressen des eigenen Repos, kein Token, User-Agent ohne
  Version, keine Nutzerdaten in Anfrage, Speicher (nur ein Zeitstempel in `update`) oder Logs; die Fehlermeldung in
  `UpdateStatus.Failed` wird nicht angezeigt und nicht geloggt. Die Begründung steht gleichlautend in Schritt-Datei,
  `CLAUDE.md`, Manifest-Kommentar und `docs/architecture.md` (Berechtigungen, Kalender, Benachrichtigungen, Auto-Update).
  Die APK liegt im privaten `cacheDir`, zwischen Prüfung und Installation kann keine andere App sie tauschen. Kleiner
  Abzug für die Prüfung der Download-Adresse nur über ein Präfix (R4).
- **Tests:** Die von der Schritt-Datei verlangten Fälle sind vollständig abgedeckt (Namen, Entwurf, Vorabversion,
  Größe, Adresse, höchster Code, Digest; Abfrage, 404, Größe der Antwort, nur HTTPS, Download ok/gescheitert ohne Rest;
  Zeitplan und `nextStep`), mit erfundenen Daten. Der eigentliche Zustandsautomat in `AtriumUpdates` und die Abbildung
  der Installer-Ergebnisse sind ungetestet (R6).
- **Code:** klare Schichtung (Regeln in `core`, Android in `app`), gründliche KDoc, kleine Klassen. Der Ablauf in
  `AtriumUpdates` hält sieben veränderliche Felder in einem `object`; die Zusammenhänge (`onlyOnTap`, `confirmation`,
  `installAskedByUser`) sind kommentiert, aber nur schwer zu prüfen (siehe R6).
- **Doku:** Abschnitt „Auto-Update“ (Quelle, Auswahl, Wann, Laden und Prüfen, Installieren, Anzeige, Grenzen),
  Berechtigungen, Datenschutz-Zeilen, `design.md`, `releasing.md` (Dateinamen, Prüfung nach dem Release), `plan.md`
  (Annahmen, Zeile 11), `README.md` und `CHANGELOG.md` passen zum Code. Abzug für die Aussage zur Bestätigung beim
  ersten Update (R7) und „APK nur bis zur Installation“ (R1).

## Status früherer Befunde

Keine, erster Versuch.

## Neue Befunde

### R1 – Niedrig: Zustand nur im Speicher; APK bleibt nach dem Update bis zu 6 Stunden liegen

`app/src/main/kotlin/de/axelcypher/atrium/update/AtriumUpdates.kt:124–129`, `:144–145`, `:230–235`

Was `AtriumUpdates` weiß (`candidate`, `apk`), lebt nur im Prozess. Zwei Folgen:

1. Nach einer erfolgreichen Installation beendet Android den Prozess, bevor `InstallResult.Installed` aufräumt
   (der Kommentar in `onInstallResult` sagt das selbst). Im neuen Prozess ist die letzte Prüfung jünger als 6 Stunden,
   `checkIfDue` kehrt zurück, und die installierte APK bleibt in `cacheDir/updates/`, bis die nächste fällige Prüfung
   den Ordner leert. Die Schritt-Datei sagt „Die APK liegt nur bis zur Installation in `cacheDir/updates/`“.
2. Endet der Prozess, während ein Update bereitliegt (wenig Speicher, Absturz, Bestätigung verlangt), kennt der neue
   Prozess es nicht: kein Eintrag, keine Installation nach `onStop`, bis 6 Stunden nach der letzten Prüfung erneut
   geprüft und die APK noch einmal geladen wird.

Vorschlag: In `onStart` den Ordner leeren, solange `apk == null` und kein Download läuft (behebt 1), und/oder den
Zeitstempel der letzten Prüfung erst nach erfolgreichem Laden und Prüfen der APK schreiben bzw. bei bekanntem, aber
nicht installiertem Kandidaten die Prüfung nicht aussetzen (behebt 2). Alternativ die Grenze in `docs/architecture.md`
nennen.

### R2 – Niedrig: Dauerhaft scheiternde Prüfung lädt die APK immer wieder

`app/src/main/kotlin/de/axelcypher/atrium/update/AtriumUpdates.kt:152–176`, `:85–88`

Scheitert `ApkVerifier` dauerhaft (Release mit anderem Schlüssel, Versionscode im Namen passt nicht zur Datei,
installierter Testbuild mit anderem Schlüssel), lädt Atrium die ganze APK (bis 200 MB zulässig) bei jedem Tippen auf
„erneut versuchen“ und alle 6 Stunden von selbst neu, auch im Mobilfunk, und zeigt jedes Mal wieder „erneut
versuchen“. Vorschlag: den Versionscode eines an Paket, Code oder Signatur gescheiterten Kandidaten merken (Speicher
oder SharedPreferences) und erst ein Release mit anderem Code wieder laden; Netzfehler weiter wiederholen.

### R3 – Niedrig: Bestätigungsdialog wird aufgeschoben statt verworfen

`app/src/main/kotlin/de/axelcypher/atrium/MainActivity.kt:185–193`, `update/AtriumUpdates.kt:102–105`

Der Kommentar sagt „nur öffnen, solange Atrium vorn ist“. `launchRequest` ist aber ein `StateFlow`, der die
Bestätigung behält; verlässt der Nutzer den Startbildschirm, bevor das Ergebnis der Sitzung kommt, öffnet sich der
Systemdialog beim nächsten Zurückkehren unvermittelt. Entweder so gewollt (dann Kommentar und Doku anpassen) oder in
`onInstallResult` bei `!foreground` die Bestätigung wie im stillen Fall in `confirmation` legen, sodass sie erst auf
Tippen kommt.

### R4 – Niedrig: Download-Adresse nur über ein Präfix geprüft

`core/src/main/kotlin/de/axelcypher/atrium/core/UpdateRelease.kt:94`

`isGitHubDownload` vergleicht nur den Anfang der Zeichenkette. Eine Adresse wie
`https://github.com/axelcypher/atrium-launcher/releases/download/../../../../../example/other/releases/download/v1/…`
besteht die Prüfung; die HTTP-Schicht von Android löst Punktsegmente auf, die Anfrage ginge an ein anderes Repo. Die
Adresse kommt aus einer TLS-gesicherten Antwort von `api.github.com`, und `ApkVerifier` sowie Android würden eine
fremd signierte APK ablehnen; als zugesagte Regel („nur Adressen unter `…/atrium-launcher/releases/download/`“) sollte
sie aber dicht sein. Vorschlag: mit `URI` zerlegen, `scheme == "https"`, `host == "github.com"`, kein `userInfo`, kein
Port, `normalize().path` mit dem Präfix vergleichen und keine `..`-Segmente zulassen. Review-Test
`Adresse mit Punktsegmenten verlässt das eigene Repo nicht` (derzeit rot).

### R5 – Niedrig: „Update … erneut versuchen“ nach gescheitertem Download braucht ein zweites Tippen

`app/src/main/kotlin/de/axelcypher/atrium/update/AtriumUpdates.kt:85–88`, `:172`

War der Download gescheitert (`apk == null`), startet Tippen nur einen neuen Download; danach ruft `download`
`advance(userAsked = false)` auf, und vorn wartet Atrium. Der Nutzer sieht den Eintrag verschwinden und als
„installieren“ wiederkommen und muss ein zweites Mal tippen. Die Schritt-Datei sagt „auf Tippen sofort“. Vorschlag:
das Tippen an `download` durchreichen (`userAsked = true`), dann installiert es nach erfolgreichem Laden sofort (oder
öffnet die Freigabe nur, wenn Atrium noch vorn ist).

### R6 – Niedrig: Ablauf der App-Seite ohne Tests

`app/src/main/kotlin/de/axelcypher/atrium/update/AtriumUpdates.kt:47–120`, `:180–228`, `ApkInstaller.kt:76–88`,
`ApkVerifier.kt:18–49`

Getestet ist nur `UpdateSchedule.nextStep`. Das Zusammenspiel der Felder (`onlyOnTap` nach Bestätigung, Fehler und
Abbruch, `installAskedByUser`, gespeicherte `confirmation`, `reset` nach „kein Update“, kein neuer Check bei bereiter
APK) entscheidet, ob es Sitzungsschleifen oder hängende Zustände gibt, und ist nur am Code geprüft; ebenso die
Abbildung der `PackageInstaller`-Status und der Zertifikatsvergleich. Vorschlag: die Zustandsübergänge als reine
Klasse in `core` (Ereignisse `onStart`, `onStop`, `downloaded`, `installResult`, `tap` → Zustand und Aktion) mit
Tests, `AtriumUpdates` nur noch als Klebstoff. Wie 01 R7, 05 R3 und 07 R2.

### R7 – Niedrig: Aussage zur Bestätigung beim ersten Update vermutlich zu streng

`docs/architecture.md:497–499`, `app/src/main/AndroidManifest.xml:10`, `ApkInstaller.kt:39–40`, `README.md:48–50`

Doku und Kommentare sagen, Android installiere ohne Bestätigung erst, wenn Atrium „Installer of Record“ ist, also ab
dem zweiten Selbst-Update. Nach der Android-Dokumentation zu `SessionParams.setRequireUserAction` genügt aber auch,
dass sich der Installer selbst aktualisiert (zusammen mit `UPDATE_PACKAGES_WITHOUT_USER_ACTION` und der Freigabe
„Unbekannte Apps installieren“); dann käme schon das erste Update ohne Dialog. Der Code behandelt beide Fälle richtig,
nur die Beschreibung (und die Anleitung im README) könnte falsch sein. Am Gerät mit dem ersten Update nach 0.1.0 prüfen
und die Doku danach angleichen oder vorsichtig formulieren („kann eine Bestätigung verlangen“).

## Was für 8.5 fehlt

Keine Punkte offen (Note 9.0). Empfohlen, aber nicht Bedingung: R4 (Adresse über `URI` prüfen, Review-Test
übernehmen), R1 (Ordner beim Start leeren), R2 und R5 im Ablauf, R3 entscheiden, R7 am Gerät klären; R6 bleibt wie die
übrigen App-Tests offen, bis der Ablauf in `core` liegt. Die grünen Review-Tests aus
`review-tests/core/src/test/kotlin/de/axelcypher/atrium/core/UpdateEdgeCaseTest.kt` in die regulären Tests übernehmen.
