# 07 – Benachrichtigungspunkte und Musik

Status: bestanden (Review 9.15, Versuch 1)
Abhängig von: 02 (Symbole), 04 (Layouts), 05 (Startseite)
Komplexität: komplex

## Ziel

Punkte an den Symbolen von Apps mit Benachrichtigungen (wie in Nova) und die Musik-Karte im App-Menü nach den
Entwürfen (heute ein Musik-Widget in Nova). Beides kommt aus dem Benachrichtigungs-Zugriff des Geräts
(`NotificationListenerService`); Atrium hält nur im Speicher, was es anzeigt, und speichert, loggt und verschickt nichts.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md` (Vorgaben), `docs/design.md` (Abschnitte „App-Menü“ und „Startseite“)
- `docs/architecture.md`: Abschnitte „App-Menü“, „Startseite“, „Kalender“ (Vorbild für An- und Abmelden und für
  Datenschutz) und „Berechtigungen“
- `core/src/main/kotlin/de/axelcypher/atrium/core/AppEntry.kt` (`AppKey`), `core/.../Agenda.kt` (Vorbild für Logik in
  `core` mit Tests)
- `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt`, `MainActivity.kt`
- `app/src/main/kotlin/de/axelcypher/atrium/calendar/CalendarSource.kt` (Vorbild: An- und Abmelden mit
  `onStart`/`onStop`)
- `app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt` (`AppRow`, `ListRow`, `AppTile`, `AppIcon`),
  `ui/MenuLayouts.kt` (`RailLayout`, `SelectedArea`), `ui/HomeScreen.kt` (`SlotButton`, `HomeIcon`),
  `ui/LauncherScreen.kt` (`LauncherState`, `LauncherActions`, Startmenü), `ui/Theme.kt`
- `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`

## Zugriff auf Benachrichtigungen

- Ein `NotificationListenerService` in `app` (Paket `de.axelcypher.atrium.notifications`), im Manifest mit
  `android.permission.BIND_NOTIFICATION_LISTENER_SERVICE` geschützt, nicht exportiert außer an das System.
- Den Zugriff schaltet nur der Nutzer in den Einstellungen frei; Atrium fragt nie von selbst. Solange er fehlt, steht
  im Startmenü der Eintrag „Benachrichtigungen freigeben“. Tippen öffnet
  `Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` mit der Komponente des Dienstes (gibt es das nicht, die
  Liste `ACTION_NOTIFICATION_LISTENER_SETTINGS`). Mit Zugriff fehlt der Eintrag.
- Ohne Zugriff: keine Punkte, keine Musik-Karte, kein Hinweis an anderer Stelle.
- Der Zustand des Zugriffs wird bei jedem `onStart` neu bestimmt
  (`NotificationManager.isNotificationListenerAccessGranted`).
- Der Dienst läuft im Prozess von Atrium und gibt seine Daten über ein prozessweites Objekt mit `StateFlow`s an das
  ViewModel. Es enthält nur Paket, Profil und Anzahl, keinen Inhalt der Benachrichtigungen.

## Punkte (Logik in `core`)

- `core` bekommt eine Liste von Benachrichtigungen ohne Android-Typen (Paket, Profilnummer, `canShowBadge` aus dem
  Ranking, Gruppen-Zusammenfassung ja/nein, dauerhaft ja/nein, im Standard-Kanal ja/nein, hat Titel oder Text ja/nein)
  und liefert je Paket und Profil die Anzahl.
- Es zählt eine Benachrichtigung, wenn `canShowBadge` gilt, sie keine Gruppen-Zusammenfassung ist, Titel oder Text hat
  und nicht dauerhaft (`FLAG_ONGOING_EVENT`) im Standard-Kanal steht (so filtert auch der Launcher von AOSP).
- Ein Punkt hängt an allen Einträgen desselben Pakets im selben Profil (`AppKey.packageName`, `AppKey.userSerial`),
  im App-Menü (alle vier Layouts und die Suchtreffer) und auf der Startseite (Schnellzugriffe und Dock). Die Knöpfe
  der Leiste in 4c bekommen keinen Punkt.
- **Aussehen** (vom Auftraggeber bestätigt am 12.12.2026): weißer Punkt ohne Zahl, oben rechts am Symbol, Durchmesser
  22 % der Symbolgröße, mit 1.5 dp Rand in Schwarz 60 %, damit er auf weißen Symbolen und hellem Hintergrund lesbar
  bleibt. Pausierte Apps (Arbeitsprofil) zeigen den Punkt mit derselben Abdunklung wie ihr Symbol.
- Bedienungshilfen: Zustand „neue Benachrichtigungen“ an der App bzw. am Platz (zusätzlich zu „pausiert“).
- Aktualisierung: bei `onListenerConnected` alle aktiven Benachrichtigungen lesen, danach bei
  `onNotificationPosted`, `onNotificationRemoved` und `onNotificationRankingUpdate` neu rechnen. Bei
  `onListenerDisconnected` sind alle Punkte weg.

## Musik-Karte

- **Quelle:** `MediaSessionManager.getActiveSessions` mit der Komponente des Dienstes. `core` wählt aus den Sitzungen
  (ohne Android-Typen: Paket, spielt/pausiert/anderes, Reihenfolge des Systems) die anzuzeigende: die erste, die
  spielt, sonst die erste pausierte. Sonst keine Karte (auch nicht für gestoppte Sitzungen, Code-Review).
- **An- und Abmelden:** `OnActiveSessionsChangedListener` und `MediaController.Callback` (Metadaten, Wiedergabe) nur
  zwischen `onStart` und `onStop` (wie die Kalender-Listen), beim Start einmal lesen.
- **Inhalt (Entwurf):** Karte 56 hoch, Ecken 16, Hintergrund `#262626` 92 %, Rand 1 Weiß 12 %. Links das Cover
  40 × 40 mit Ecken 10 (aus `METADATA_KEY_ART`, `ALBUM_ART` oder `DISPLAY_ICON`, nur im Speicher, auf 40 dp
  verkleinert); ohne Cover eine Fläche `#3B3B3B` mit Notensymbol. Daneben Titel 14 sp mittel und darunter
  „Interpret · App“ 12 sp in `#A8A8A8` (App = Name der App aus dem Paket; fehlt der Interpret, nur die App), je eine
  Zeile mit „…“. Rechts ein Knopf 44 × 44 mit Abspielen- bzw. Pause-Symbol.
- **Bedienung:** Der Knopf schaltet Abspielen/Pause (`transportControls`). Tippen auf die Karte öffnet die App der
  Sitzung (`sessionActivity`, sonst ihr Start-Intent); geht das nicht, die Meldung wie bei Apps. Bedienungshilfen
  lesen „Titel, Interpret, App“ und haben die Aktionen „Abspielen“ bzw. „Pause“ und „Öffnen“.
- **Lage (Entwürfe 1b, 1c, 4c):** In 1b Akkordeon und 1c A–Z steht die Karte fest unter dem Suchfeld (16 links und
  rechts, 10 unter dem Suchfeld), auch beim Suchen, und scrollt nicht mit. In 4c (links und rechts) steht sie oben im
  Inhaltsbereich über dem Namen des Bereichs, nur wenn der erste Bereich der Leiste gewählt ist, nicht bei
  Suchergebnissen.

## Umfang

- Dienst, Manifest, Startmenü-Eintrag, Punkte in App-Menü und Startseite, Musik-Karte in allen vier Layouts.
- Logik in `core` mit Tests: Zählen und Filtern der Benachrichtigungen, Wahl der Sitzung, Text „Interpret · App“.
- Doku: `docs/architecture.md` (neuer Abschnitt „Benachrichtigungen und Musik“, Berechtigungen, Datenschutz),
  `docs/design.md` (Punkt, Karte), `docs/plan.md` (Status, Annahmen), `CHANGELOG.md` (*Unreleased*).
- **Nicht dazu:** Inhalt von Benachrichtigungen anzeigen, Benachrichtigungen schließen oder beantworten, eine Zahl im
  Punkt (entschieden: ohne Zahl), Vor/Zurück-Knöpfe, ein Musik-Feld auf der Startseite, Internet.

## Annahmen (in `docs/plan.md` vermerken)

- Musik-Karte nur, solange eine App eine Mediensitzung hat (spielt oder pausiert); danach verschwindet sie.
- Zugriff nur über den Eintrag im Startmenü, kein Hinweis im App-Menü.
- Zeigt das System „Eingeschränkte Einstellung“ (bei Apps, die nicht aus einem Store kommen), muss der Nutzer sie
  zuerst in der App-Info von Atrium zulassen; das steht in `docs/architecture.md`.

## Datenschutz

- Gelesen wird nur auf dem Gerät. Gespeichert wird nichts (keine Datei, keine Einstellung), geloggt wird nichts
  (keine Titel, keine Pakete in Logs), verschickt wird nichts. Keine Internet-Berechtigung.
- Von Benachrichtigungen bleiben nur Paket, Profil und Anzahl im Speicher; Titel und Text werden nur für den Filter
  „hat Titel oder Text“ geprüft und nicht behalten.

## Akzeptanzkriterien

- Ohne Zugriff: Startmenü zeigt „Benachrichtigungen freigeben“ und öffnet die Einstellung; keine Punkte, keine Karte.
- Mit Zugriff: Punkte erscheinen und verschwinden mit den Benachrichtigungen, an allen Einträgen des Pakets im Profil,
  im App-Menü und auf der Startseite; Knöpfe der Leiste ohne Punkt.
- Musik-Karte wie oben, Knopf schaltet Abspielen/Pause, Tippen öffnet die App; Lage je Layout wie oben.
- Manifest: neue Berechtigungen nur `BIND_NOTIFICATION_LISTENER_SERVICE` am Dienst; kein `INTERNET`.
- Tests in `core` für Filter und Zählung, Wahl der Sitzung und den Text der zweiten Zeile.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün, keine Warnungen.
- Code-Doku in `docs/` aktualisiert; keine echten Namen, Titel oder Pakete von Nutzern in Tests (erfundene Daten,
  `org.example.*`).
