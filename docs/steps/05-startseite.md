# 05 – Startseite

Status: bestanden (Review 9.2, Versuch 1)
Abhängig von: 02 (Symbole), 03 (versteckte Apps), 04 (Startmenü)
Komplexität: komplex

## Ziel

Die Startseite nach Entwurf A: rechts oben das Datum, darunter die Uhrzeit senkrecht in Hiragana, links
oben drei Schnellzugriffe, unten zwei Dock-Reihen mit je fünf Apps. Alle 13 Plätze sind einstellbar.
Datum, Uhrzeit und der Tag der Kalendersymbole wechseln auch, während die Startseite sichtbar ist.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md` (Vorgaben, Annahmen), `docs/design.md`
- `docs/architecture.md`: Abschnitte „Startbildschirm“, „Apps“ und „Symbole“
- `core/src/main/kotlin/de/axelcypher/atrium/core/AppEntry.kt` (`AppKey`, Textform, `parse`)
- `core/src/main/kotlin/de/axelcypher/atrium/core/MenuLayout.kt` (Vorbild für kleine Typen in `core`)
- `app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt`, `MainActivity.kt`
- `app/src/main/kotlin/de/axelcypher/atrium/ui/LauncherScreen.kt` (`HomeSurface`, Startmenü)
- `app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt`: nur das Laden der Symbole (`IconSource`,
  `produceState`), das Menü bei langem Drücken und die Zeile der Suchtreffer, als Vorbild
- `app/src/main/kotlin/de/axelcypher/atrium/ui/HiddenApps.kt` (Vorbild für eine Liste über der Startseite)
- `app/src/main/kotlin/de/axelcypher/atrium/settings/MenuLayoutStore.kt` (Vorbild für den Speicher)
- `app/src/main/res/values/strings.xml`, `app/src/main/res/xml/data_extraction_rules.xml`

## Aufbau nach Entwurf A

Alle Maße in dp bzw. sp. Die Positionen gelten in der sicheren Fläche: Abstände nach oben zählen ab der
Unterkante der Statusleiste, Abstände nach unten ab der Oberkante der Navigationsleiste.

| Element | Wert |
| --- | --- |
| Schnellzugriffe | links 22, oben 26; drei Knöpfe 48 × 48 untereinander, 18 Abstand; Symbol 32 |
| Datum | rechts 28, oben 20; drei Zeilen, zueinander mittig: Wochentag 24 sp mittel, Tag als Zahl 88 sp fett (Zeilenhöhe 1.0, 4 darüber, 8 darunter), Monat 21 sp mittel |
| Uhrzeit | 36 unter dem Datum, rechts 34; zwei senkrechte Spalten, 27 sp mittel: rechts die Minuten, links die Stunde (wie heute auf dem Handy) |
| Spalte der Uhrzeit | ein Zeichen je Zeile, mittig in der Spalte; Zeichenabstand 6 % der Schriftgröße, Spaltenbreite 1.3 × Schriftgröße; kleine Kana (っ, ゅ, ょ) werden nicht versetzt |
| Dock | links und rechts 16, unten 12; zwei Reihen, fünf gleich breite Spalten, Knöpfe 52 × 52 mittig, 18 zwischen den Reihen; Symbol 30 |
| Leerer Platz | „+“ 20 groß, dünn, Weiß 35 % |
| Schrift | Datum und Uhrzeit in der japanischen Systemschrift (`Locale.JAPANESE` als Sprache des Textes), Weiß |
| Schatten | Text: Schwarz 85 %, 1 nach unten, Weichzeichnung 3. Symbole und „+“: schwarz gefärbte, weichgezeichnete Kopie darunter (2 weich, 1 nach unten, 80 %) |

- Die Fläche zwischen Uhrzeit und Dock bleibt frei; dort kommen in Schritt 06 die Kalender-Listen hin.
- Symbole kommen wie im App-Menü aus `IconSource` (Whicons, sonst weiß), ohne Kachel. Apps eines
  pausierten Profils sind 40 % deckend. Kann ein Symbol gar nicht gezeichnet werden, steht das `Monogram`.
- Der Griff unten aus Schritt 01 entfällt, Entwurf A hat keinen. Wischen nach oben öffnet das App-Menü
  wie bisher, überall auf der Startseite (auch über Dock und Schnellzugriffen). Für Bedienungshilfen
  bekommt die Startseite die Aktion „Apps öffnen“.

## Hiragana (Logik in `core`)

`HiraganaClock` macht aus einem `LocalDateTime` Wochentag, Tag (Zahl), Monat, Stunde und Minuten:

- Wochentage: げつようび, かようび, すいようび, もくようび, きんようび, どようび, にちようび.
- Monate: いちがつ, にがつ, さんがつ, しがつ, ごがつ, ろくがつ, しちがつ, はちがつ, くがつ, じゅうがつ,
  じゅういちがつ, じゅうにがつ.
- Stunde im 12-Stunden-Takt mit ごぜん (0–11 Uhr) oder ごご (12–23 Uhr) davor, gezählt ab 0:
  れいじ, いちじ, にじ, さんじ, よじ, ごじ, ろくじ, しちじ, はちじ, くじ, じゅうじ, じゅういちじ.
  Beispiele: 18:16 → ごごろくじ, 0:30 → ごぜんれいじ, 12:05 → ごごれいじ.
- Minuten: Zehner じゅう, にじゅう, さんじゅう, よんじゅう, ごじゅう; Einer いっぷん, にふん, さんぷん,
  よんぷん, ごふん, ろっぷん, ななふん, はっぷん, きゅうふん; volle Zehner enden auf じゅっぷん
  (10 じゅっぷん, 20 にじゅっぷん, …). Beispiele: 16 → じゅうろっぷん, 21 → にじゅういっぷん,
  40 → よんじゅっぷん. Volle Stunde: ちょうど.
- Für Bedienungshilfen liest der Block Datum und Uhrzeit in der Gerätesprache vor
  (z. B. „Freitag, 11. Dezember, 18:16“), nicht die Hiragana.

## Aktualisierung

- Die Uhr folgt `ACTION_TIME_TICK`, `ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED` und
  `ACTION_DATE_CHANGED`, angemeldet nur solange die Activity gestartet ist (`onStart` bis `onStop`), und
  liest die Zeit in `onStart` frisch. Zeitzone und Uhrzeit immer neu vom System, nichts zwischenspeichern.
- Wechselt dabei das Datum, bestimmt `refreshCalendarDay` den Tag der Kalendersymbole neu (bisher nur in
  `onStart`).

## Plätze einstellen

- Tippen auf einen belegten Platz startet die App (wie im App-Menü, mit den Grenzen des Knopfs für die
  Animation). Tippen auf einen leeren Platz tut nichts.
- Langes Drücken auf einen Platz öffnet ein kleines Menü am Platz, aussehend wie das Menü bei langem
  Drücken im App-Menü: „App wählen …“, bei belegtem Platz zusätzlich „App-Info“ und „Leeren“.
  Langes Drücken außerhalb der Plätze öffnet wie bisher das Startmenü.
- „App wählen …“ öffnet eine Liste über der Startseite wie „Versteckte Apps“ (Abdunklung, Zeilen 56 hoch):
  oben ein Suchfeld wie im App-Menü (Suche mit `AppSearch`), darunter alle nicht versteckten Apps
  alphabetisch, mit Hinweis „Arbeit“ bzw. „Klon“. Tippen auf eine App belegt den Platz und schließt die
  Liste; Zurück schließt ohne Änderung.
- Dieselbe App darf auf mehreren Plätzen liegen. Versteckt man eine App später, bleibt sie auf ihrem Platz.
- Fehlt die App eines Platzes (deinstalliert, Profil entfernt), sieht der Platz leer aus, bleibt aber
  belegt: Kommt die App zurück (z. B. nach einem Update), steht sie wieder da. Erst „App wählen …“ oder
  „Leeren“ ändert den Platz.

## Speicherung

- `HomeSlots` in `core`: drei Schnellzugriffe und zehn Dock-Plätze (Reihe 1 links nach rechts, dann
  Reihe 2), je ein `AppKey` oder leer; unveränderlich, mit Lesen eines Platzes, Setzen, Leeren und Auflösen
  gegen die App-Liste (fehlende App → leer). Plätze außerhalb des Bereichs werfen nicht, sondern ändern nichts.
- `settings.HomeStore` speichert in den SharedPreferences `home` je Platz die Textform des `AppKey`
  (Schlüssel `shortcut_0` … `shortcut_2`, `dock_0` … `dock_9`). Unlesbare oder fremde Werte gelten als leer,
  nie als Absturz. Lesen im Hintergrund, Schreiben auf dem Main-Thread mit `apply` (wie `MenuLayoutStore`).
- `data_extraction_rules.xml` schließt schon alle SharedPreferences aus; nur der Kommentar nennt `home` mit.

## Nicht in diesem Schritt

Kalender-Listen (06), Benachrichtigungspunkte (07), Einstellungsseite und Sichern (08), Ziehen von Apps aus
dem App-Menü auf einen Platz, Ordner, Beschriftungen unter den Symbolen.

## Akzeptanzkriterien

- Tests in `core` für `HiraganaClock`: alle 7 Wochentage, 12 Monate, 24 Stunden und 60 Minuten als
  Tabelle, dazu die Beispiele oben; für `HomeSlots`: Setzen, Leeren, Auflösen mit fehlender App, Grenzen.
- Startseite zeigt Datum, Uhrzeit, drei Schnellzugriffe und zwei Dock-Reihen nach den Maßen oben; der Griff
  ist weg, Wischen nach oben öffnet das App-Menü auch über dem Dock.
- Plätze lassen sich per langem Drücken belegen, ändern und leeren; die Wahl übersteht einen Neustart.
- Uhr und Kalendersymbole wechseln bei sichtbarer Startseite (Minute, Datum, Zeitzone).
- Keine neue Berechtigung.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün.
- `docs/architecture.md` (neuer Abschnitt „Startseite“, „Symbole“: Kalendertag), `docs/design.md`
  (Tabelle „Startseite“, Annahmen), `docs/plan.md` (Status) und `CHANGELOG.md` (*Unreleased*) aktualisiert.

## Annahmen (in `docs/plan.md` unter „Annahmen“ übernehmen)

- Mitternacht und Mittag heißen ごぜんれいじ und ごごれいじ (12-Stunden-Zählung ab 0); zur vollen Stunde
  steht in der Minuten-Spalte ちょうど.
- Leere Plätze zeigen ein schwaches „+“, damit man sie zum Belegen findet.
- Der Griff aus Schritt 01 entfällt, weil Entwurf A keinen hat.
