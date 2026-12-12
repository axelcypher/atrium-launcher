# 11 – Auto-Update

Status: bestanden (Review 9.0, Versuch 1)
Abhängig von: 01 (Grundgerüst, Startmenü), 09 (Release 0.1.0 mit signierter APK)
Komplexität: komplex

## Ziel

Atrium aktualisiert sich aus den Releases des eigenen, öffentlichen Repos selbst, wie alle Latinum-Apps (Vorgabe des
Auftraggebers vom 12.12.2026: Auto-Update gehört zum Standard, jede App muss es haben). Vorbild ist das Modul `update`
in pons-cast: `releases/latest` ohne Token, APK über den Dateinamen wählen, Größe, SHA-256, Paket, Versionscode und
Signatur prüfen, Installation über `PackageInstaller`.

## Begründung der Internet-Berechtigung

Bis Schritt 10 hatte Atrium keine `INTERNET`-Berechtigung ([CLAUDE.md](../../CLAUDE.md), Datenschutz). Dieser Schritt
begründet sie, und nur für das Auto-Update:

- Atrium spricht ausschließlich zwei Adressen an: `https://api.github.com/repos/axelcypher/atrium-launcher/releases/latest`
  und Downloads unter `https://github.com/axelcypher/atrium-launcher/releases/download/` (GitHub leitet sie auf seinen
  Download-Speicher um, einen eigenen Host von GitHub). Kein anderer Dienst, kein eigener Server, kein Token, keine
  Telemetrie.
- Verschickt wird nichts außer der Anfrage selbst (User-Agent `atrium-updater`). Kalender, Benachrichtigungen,
  Mediensitzungen, Apps, Bereiche und Einstellungen verlassen das Gerät nie.
- Jede andere Nutzung des Internets braucht einen eigenen Schritt, der sie ausdrücklich begründet.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md`, `docs/releasing.md`, `docs/architecture.md` (Abschnitte „Berechtigungen“ und
  „Auto-Update“), `docs/design.md` (Abschnitt Startmenü)
- `app/build.gradle.kts` (Versionsname aus `VERSION`, Versionscode aus `CI_VERSION_CODE`, Signatur)
- `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`
- `app/src/main/kotlin/de/axelcypher/atrium/MainActivity.kt` (`onStart`, `onStop`, `startSafely`),
  `ui/LauncherScreen.kt` (`LauncherState`, `LauncherActions`, `HomeMenu`)
- Vorbild (nur lesen): pons-cast `update/` und `docs/update.md`

## Umfang

- **`core` (ohne Android, mit Tests):**
  - `GitHubRelease`/`GitHubAsset` (Ausschnitt der API, `digest` optional), `UpdateAssetName`
    (`atrium-<X.Y.Z>-<versionCode>-release.apk`), `UpdateSelector` (Entwurf und Vorabversion verwerfen, nur höherer
    Versionscode, Größe 1 Byte bis 200 MB, nur Adressen unter `…/atrium-launcher/releases/download/`, höchster Code
    gewinnt, SHA-256 aus `digest`).
  - `UpdateClient` (nur HTTPS, 404 = kein Release, Antwort höchstens 1 MB, Download über `.part` mit Prüfung von Größe
    und SHA-256, bei jedem Fehler bleibt keine Datei).
  - `UpdateSchedule` (Prüfung höchstens alle 6 Stunden nach Erfolg, frühestens 30 Minuten nach einem Fehlschlag, eine
    zurückgestellte Uhr blockiert nicht; Entscheidung warten/Freigabe/installieren) und `UpdateStatus`.
- **`app`:** `update.AtriumUpdates` (Ablauf, Zustand als `StateFlow`), `update.ApkVerifier` (Paket, Versionscode,
  gemeinsames Signaturzertifikat mit der installierten App), `update.ApkInstaller` und `update.InstallResultReceiver`
  (`PackageInstaller`-Sitzung mit `USER_ACTION_NOT_REQUIRED`, Ergebnis über einen nicht exportierten Empfänger).
- **Build:** `base.archivesName = atrium-<X.Y.Z>-<versionCode>`, damit die APK im Release den erwarteten Namen hat; die
  CI (`ci-workflows/android.yml`) lädt `app/build/outputs/apk/release/*.apk` ins Release.
- **Manifest:** `INTERNET`, `REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION`, der Empfänger.
- **Startmenü:** Gibt es etwas zu tippen (bereit, Freigabe fehlt, Bestätigung verlangt, gescheitert), ist der erste
  Eintrag „Update auf X.Y.Z installieren“ bzw. „Update auf X.Y.Z erneut versuchen“. Ohne Freigabe öffnet Tippen die
  Einstellung „Unbekannte Apps installieren“ mit dem Hinweis, danach noch einmal zu tippen.
- **Ablauf:** Prüfen bei `onStart` des Startbildschirms (nicht in Debug-Builds). Von selbst installieren nur, wenn der
  Startbildschirm nicht zu sehen ist (`onStop`), weil das Update den Prozess beendet; auf Tippen sofort. Verlangt
  Android eine Bestätigung (erstes Update nach einer Installation per Browser oder ADB) oder scheitert die Installation,
  kommt der nächste Versuch nur auf Tippen.
- Doku: `docs/architecture.md` (Abschnitt „Auto-Update“, Berechtigungen, Datenschutz-Zeilen von Kalender und
  Benachrichtigungen), `docs/design.md` (Startmenü), `docs/releasing.md` (Dateinamen), `CLAUDE.md` (Datenschutz),
  `README.md`, `CHANGELOG.md` (*Unreleased*), `docs/plan.md`.
- **Nicht dazu:** Updates aus `dev`-Testbuilds oder Vorabversionen, ein Kanal „Beta“, eine Einstellungsseite für das
  Update (kommt mit Schritt 08, falls gewünscht), Benachrichtigungen über Updates, ein Hintergrunddienst
  (`WorkManager`), Herunterstufen, Release-Notizen in der App.

## Annahmen (in `docs/plan.md` vermerken)

- Prüfung nur beim Start des Startbildschirms und höchstens alle 6 Stunden, kein Hintergrunddienst.
- Kein Hinweis während Prüfung, Download und Installation; das Startmenü zeigt einen Eintrag nur, wenn der Nutzer etwas
  tun kann.
- 0.1.0 hat noch kein Auto-Update; das erste Update kommt mit dem ersten Release danach.

## Datenschutz und Sicherheit

- Gespeichert werden nur Zahlen (SharedPreferences `update`): Zeitpunkte der letzten Prüfung ohne neues Update und des
  letzten Versuchs, ein gesperrter Versionscode und der Versionscode, der nur noch auf Tippen installiert wird. Die APK liegt in `cacheDir/updates/`, bis sie installiert ist; die erste Prüfung danach
  leert den Ordner.
- Logs enthalten keine Daten des Nutzers.
- Eine APK wird nur installiert, wenn Größe und SHA-256 zum Release passen und Paketname, Versionscode und
  Signaturzertifikat zur installierten App passen. Ohne `digest` im Release prüft der Updater Größe und Signatur.
- Scheitert eine dieser Prüfungen, lädt Atrium dasselbe Release nicht immer wieder: Der Versionscode bleibt gesperrt, bis
  ein neueres Release kommt.

## Akzeptanzkriterien

- Ohne Release (404) oder ohne neuere APK: kein Eintrag im Startmenü, kein Download, `cacheDir/updates/` leer.
- Mit neuerer APK: Download, Prüfung, Installation nach `onStop` bzw. auf Tippen; nach dem Update startet der
  Startbildschirm neu (Android startet den Standard-Launcher wieder).
- Fehlt die Freigabe „Unbekannte Apps installieren“: Eintrag im Startmenü, Tippen öffnet die Einstellung.
- Debug-Builds prüfen nie.
- Manifest: neue Berechtigungen nur die drei oben; keine anderen Adressen im Code.
- Tests in `core` für Auswahl (Namen, Entwurf, Vorabversion, Größe, Adresse, höchster Code, Digest), Client (Abfrage,
  404, Größe der Antwort, nur HTTPS, Download erfolgreich und gescheitert ohne Rest) und Zeitplan.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün, keine Warnungen; ein signierter Release-Build
  erzeugt `atrium-<X.Y.Z>-<code>-release.apk`.
- Code-Doku in `docs/` aktualisiert; keine Namen, Adressen oder Daten des Nutzers in Tests.
