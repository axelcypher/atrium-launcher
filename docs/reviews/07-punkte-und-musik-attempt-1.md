# Review 07-punkte-und-musik, Versuch 1

## Gegenstand

- Schritt `07-punkte-und-musik` (Benachrichtigungspunkte und Musik-Karte), Commit `41796b7` (Basis `95f0b52`, Diff
  `95f0b52..41796b7`, zwei Commits: Umsetzung und Nachbesserung aus dem Code-Review).
- Reviewer: Claude, high.
- Vorgehen: `CLAUDE.md`, `docs/reviews/README.md`, Schritt-Datei und der ganze Diff gelesen (Dienst, Hub, Zugriff,
  `MediaSource`, `NowPlaying`/`CoverCache`, ViewModel, `MainActivity`, `AppMenu`, `MenuLayouts`, `HomeScreen`,
  `LauncherScreen`, `NowPlayingCard`, `Theme`, Manifest, Strings, `core` mit Tests), dazu die geänderten Abschnitte von
  `docs/architecture.md`, `docs/design.md`, `docs/plan.md` und `CHANGELOG.md`. Aus dem übrigen Code nur `AppMenu`
  (Aufbau mit Suchfeld und Inhalt), `RailLayout`, `HomeMenu` und `HomeIcon`/`AppIcon`, soweit der Diff allein nicht
  reichte. Gebaut und geprüft mit `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` (Exit 0, Lint „No
  issues found“). Gebaute APK mit `aapt2 dump permissions` und `aapt2 dump xmltree` geprüft: neu ist keine
  `uses-permission`; der Dienst trägt `android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"`,
  `exported=false`; sonst nur `READ_CALENDAR` (Schritt 06) und die übliche `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`;
  **kein `INTERNET`**. Eigene Tests unter `review-tests/` geschrieben und vorübergehend in `core/src/test` bzw.
  `app/src/test` ausgeführt (danach wieder entfernt), alle grün. Kein Gerät: Dienst, Mediensitzungen, Oberfläche und
  Bedienungshilfen am Code beurteilt.

## Kriterien

| Kriterium | Gewicht | Note | Gewichtet |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | 2.70 |
| Feature-Vollständigkeit | 20 % | 9.5 | 1.90 |
| Datenschutz & Sicherheit | 15 % | 9.5 | 1.425 |
| Testqualität & Abdeckung | 15 % | 8.5 | 1.275 |
| Codequalität & Architektur | 10 % | 9.0 | 0.90 |
| Dokumentation | 10 % | 9.5 | 0.95 |
| **Gesamt** | | | **9.15** |

Rechnung: 0.3 × 9.0 + 0.2 × 9.5 + 0.15 × 9.5 + 0.15 × 8.5 + 0.1 × 9.0 + 0.1 × 9.5 = 9.15 → **bestanden**.

Begründung in Kürze:

- **Korrektheit:** Der Filter in `NotificationDots.counts` entspricht dem des AOSP-Launchers (`canShowBadge`, keine
  Gruppen-Zusammenfassung, Titel oder Text, nicht dauerhaft im Standard-Kanal); `canShowBadge` aus dem Ranking enthält
  bereits die globale Einstellung „Punkte“ und die Kanal-/App-Einstellung. Ohne Ranking kein Punkt. Profilnummer über
  `getSerialNumberForUser` wie `AppKey.userSerial`; Benachrichtigungen an `USER_ALL` (Nummer < 0) fallen heraus.
  Lebenszyklus des Dienstes sauber: Rückrufe auf dem Main-Thread, Lesen seriell auf `Dispatchers.Default` über einen
  `CONFLATED`-Kanal je Verbindung; der `NotificationHub` nummeriert Verbindungen, sodass ein beim Trennen noch laufendes
  Zählen keine Punkte mehr setzt (`publish`/`disconnect` unter derselben Sperre); doppeltes Trennen (`onDestroy` und
  `onListenerDisconnected`) ist unschädlich; `scope.cancel()` in `onDestroy`. Einzelne unlesbare Extras werfen nur diese
  Benachrichtigung aus der Zählung. `MediaSource`: An- und Abmelden nur zwischen `onStart`/`onStop` und nur mit Zugriff,
  `started` schützt vor Doppelanmeldung und vor späten Listener-Meldungen; bekannte Sitzungen behalten Rückruf und
  Metadaten (Abgleich über `sessionToken`), weggefallene werden abgemeldet, `onSessionDestroyed` räumt sofort auf;
  `stop` vergisst alles und meldet `null`. Wahl der Sitzung in `core` (erste spielende, sonst erste pausierte, sonst
  keine). Knopf und Tippen tragen das Token der gezeigten Sitzung und wirken nur, wenn sie noch gezeigt wird.
  `sessionActivity` wird mit der passenden BAL-Freigabe je Android-Version gesendet, Rückfall Start-Intent, sonst
  Meldung. Cover werden im Hintergrund verkleinert (`mapLatest` wartet auf den Vorgänger, `CoverCache` daher
  nacheinander benutzt), OOM und Fehler fallen auf das Notensymbol zurück. Abzug für R1 (Last durch volles Neulesen) und
  R3 (Arbeitsprofil-Sitzungen fehlen).
- **Vollständigkeit:** Alle Punkte der Schritt-Datei sind umgesetzt: Dienst im Prozess, Startmenü-Eintrag nur ohne
  Zugriff mit Detail-Einstellung und Rückfall auf die Liste, Zugriff in jedem `onStart` neu, ohne Zugriff weder Punkte
  noch Karte (doppelt abgesichert über `combine` mit dem Zugriff). Punkte in 1b (Kacheln), 1c (Zeilen), 4c links/rechts
  (Zeilen), Suchtreffern, Schnellzugriffen und Dock; Knöpfe der Leiste ohne Punkt; Aussehen wie gefragt (weiß, 22 %,
  Rand 1.5 dp Schwarz 60 %, gedämpft mit dem pausierten Symbol). Bedienungshilfen „neue Benachrichtigungen“ zusätzlich
  zu „pausiert“. Karte mit Maßen und Farben des Entwurfs, „(Ohne Titel)“, „Interpret · App“, Knopf 44 × 44, Tippen
  öffnet, Bedienungshilfen „Titel, Interpret, App“ mit „Öffnen“ und „Abspielen“/„Pause“. Lage: in 1b/1c fest unter dem
  Suchfeld (16/16, 10), auch beim Suchen, scrollt nicht mit; in 4c über dem Namen nur beim ersten Bereich, nicht bei
  Treffern.
- **Datenschutz:** Von Benachrichtigungen bleiben nur Paket, Profil und Anzahl (`DotKey` → `Int`); Titel/Text nur als
  „vorhanden“. Titel, Interpret und Cover nur in `MediaSource` und ViewModel, nur zwischen `onStart` und `onStop`; kein
  `rememberSaveable`, kein `SavedStateHandle`, keine Datei, keine Einstellung. Einziges Log: Klassenname der Ausnahme.
  Dienst nicht exportiert und nur vom System bindbar, APK ohne `INTERNET` (geprüft). Benachrichtigungen werden weder
  angezeigt noch geschlossen.
- **Tests:** `NotificationDotsTest` (9) und `MusicCardTest` (9) decken Filter, Zählung je Paket/Profil, Punkt an allen
  Einträgen, Wahl der Sitzung (auch gestoppte) und beide Texte ab, mit erfundenen Daten. Die App-Seite hat keine Tests
  (R2), obwohl `NotificationHub` ohne Android testbar wäre.
- **Code:** klare Trennung (`core`: Regeln; `app`: Dienst, Quelle, Oberfläche), gründlich kommentiert, Threads je
  Klasse benannt. Kleiner Abzug für die doppelte Bedeutung von `counts` (R4).
- **Doku:** neuer Abschnitt „Benachrichtigungen und Musik“ (Zugriff, eingeschränkte Einstellung, Punkte, Dienst,
  Weitergabe, Quelle, Wahl, Inhalt, Bedienung, Lage, Datenschutz), „Berechtigungen“, Modultabelle, `design.md`
  (Tabelle und offene Entwurfspunkte), `plan.md` (Annahmen, Zeile 07) und `CHANGELOG.md` stimmen mit dem Code überein.
  Kleine Lücken in R3 und R5.

## Status früherer Befunde

Erster Versuch, keine früheren Befunde.

## Neue Befunde

### R1 – Niedrig: Jede Meldung liest alle aktiven Benachrichtigungen neu

`app/src/main/kotlin/de/axelcypher/atrium/notifications/NotificationService.kt:51–61` (mit `:76–108`)

`onNotificationPosted`, `onNotificationRemoved` und `onNotificationRankingUpdate` stoßen jeweils ein volles Lesen an:
`activeNotifications` (volle Fassung mit Extras, Bildern und großen Symbolen über `ParceledListSlice`) und danach das
Auspacken der Extras jeder Benachrichtigung für „hat Titel oder Text“. Der `CONFLATED`-Kanal begrenzt nur auf ein
weiteres Lesen während eines laufenden; bei Apps, die laufend aktualisieren (Fortschritt eines Downloads,
Navigation, Fitness-Aufzeichnung, bis zu 5 Meldungen je Sekunde und App erlaubt das System), liest der Dienst praktisch
ununterbrochen alles neu, auch wenn Atrium nicht sichtbar ist. Funktional richtig, aber unnötige Last für einen Dienst,
der immer läuft. Vorschlag: je Schlüssel (`sbn.key`) nur die Merkmale ohne Inhalt halten (Paket, Profil, Flags, „hat
Inhalt“), bei `onNotificationPosted`/`onNotificationRemoved` das eine `sbn` aus dem Rückruf auswerten bzw. entfernen,
bei `onNotificationRankingUpdate` nur `canShowBadge` und Kanal aus der neuen `RankingMap` neu anwenden; volles Lesen nur
bei `onListenerConnected`. Das hält weiterhin nichts vom Inhalt. Alternativ bewusst hinnehmen und die Last in
`docs/architecture.md` („Dienst“) nennen.

### R2 – Niedrig: App-Seite ohne Tests

`app/src/main/kotlin/de/axelcypher/atrium/notifications/NotificationHub.kt:15–41`,
`notifications/NotificationService.kt:113–127`, `media/MediaSource.kt:86–131`, `media/NowPlaying.kt:273–308`

Die Nummerierung der Verbindungen im `NotificationHub` (spätes Ergebnis nach dem Trennen, Ergebnis einer alten
Verbindung nach dem neuen Verbinden) ist reines Kotlin und in `app/src/test` ohne Android prüfbar; der Review-Test
`NotificationHubTest` zeigt das (grün). Ebenfalls nur am Code geprüft: die Abbildung von `StatusBarNotification` und
`Ranking` auf `NotificationInfo` (Flags, Standard-Kanal, ohne Ranking kein Punkt), das Nachführen der Sitzungen und die
Token-Bindung von Knopf und Tippen in `MediaSource` sowie `CoverCache`. Wie 01 R7, 05 R3 und 06 R4 offen, bis die App
Unit-Tests mit Android-Klassen bekommt; den Hub-Test aber übernehmen.

### R3 – Niedrig: Mediensitzungen des Arbeitsprofils erscheinen nicht, das steht nirgends

`app/src/main/kotlin/de/axelcypher/atrium/media/MediaSource.kt:64`, `docs/architecture.md:182`

`MediaSessionManager.getActiveSessions(component)` liefert nur die Sitzungen des eigenen Nutzers; eine Musik-App im
Arbeitsprofil (oder in einem Klon-Profil) bekommt keine Karte, ihre Benachrichtigungen dagegen schon einen Punkt. Die
Schritt-Datei verlangt die Profile für die Karte nicht, darum niedrig; die Grenze gehört aber in den Abschnitt
„Musik-Karte, Quelle“ (oder, falls gewünscht, als eigener Punkt in den Plan).

### R4 – Niedrig: `counts` steht für zwei verschiedene Dinge

`core/src/main/kotlin/de/axelcypher/atrium/core/NotificationDots.kt:32`, `:48`

`NotificationDots.counts` ist die Map je Paket und Profil, `NotificationDots.counts(info)` im Begleitobjekt der Filter
„zählt diese Benachrichtigung“. Im Aufruf (`NotificationDots.counts(info)` neben `dots.counts`) und in der KDoc
(`[NotificationDots.counts]` in `NotificationService.kt:110`) ist nicht erkennbar, was gemeint ist. Vorschlag: den
Filter `isCounted(info)` oder `qualifies(info)` nennen.

### R5 – Hinweis: Punktgröße der Schnellzugriffe fehlt in der Tabelle

`docs/design.md:62`

Die Tabelle nennt die Größen für 40, 28 und das Dock (30), nicht für die Schnellzugriffe (Symbol 32 → 7.0). Rein
redaktionell.

## Was für 8.5 fehlt

Keine Punkte offen (Note 9.15). Empfohlen, aber nicht Bedingung: R1 (Last) beheben oder begründet dokumentieren,
`NotificationHubTest` in die regulären Tests übernehmen (R2), R3 und R5 in der Doku ergänzen, R4 umbenennen.

## Review-Tests

Abgelegt unter `review-tests/` (Spiegelstruktur), vorübergehend in die Test-Quellen kopiert, mit
`./gradlew :core:test --tests '*EdgeCaseTest' :app:testDebugUnitTest --tests '*NotificationHubTest'` ausgeführt und
danach wieder entfernt:

| Datei | Tests | Ergebnis |
|---|---|---|
| `review-tests/core/src/test/kotlin/de/axelcypher/atrium/core/NotificationDotsEdgeCaseTest.kt` | 8 (jede Sperre allein, nur Zusammenfassung, dauerhaft im eigenen Kanal, Klon-/Arbeitsprofil getrennt, gleiche Anzahl an allen Einträgen, genauer Paketname, Verschwinden, `Iterable`/Gleichheit) | 8/8 grün |
| `review-tests/core/src/test/kotlin/de/axelcypher/atrium/core/MusicCardEdgeCaseTest.kt` | 6 (nur gestoppte, spielende hinter pausierten, Reihenfolge bei gleichen Werten, Tab/Zeilenumbruch/geschütztes Leerzeichen, Vorlesetext ohne Interpret und App bzw. leer, Trenner) | 6/6 grün |
| `review-tests/app/src/test/kotlin/de/axelcypher/atrium/notifications/NotificationHubTest.kt` | 4 (aktive Verbindung, spätes Ergebnis nach dem Trennen, alte Verbindung nach neuem Verbinden, doppeltes Trennen) | 4/4 grün |
