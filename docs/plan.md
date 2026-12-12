# Plan

Ziel: Atrium 0.1.0 ersetzt auf dem Handy des Auftraggebers Nova Launcher und KWGT vollständig.
Schritte nach [docs/steps/README.md](steps/README.md); die Schritt-Datei entsteht jeweils vor
Beginn des Schritts aus der Zeile hier.

## Vorgaben des Auftraggebers (11.12.2026)

- Eigener Launcher statt Nova (Nova wird seit 2025 kaum noch gepflegt). **KWGT fällt weg:** Die
  Widgets sind fest im Launcher eingebaut, nicht eingebunden.
- Von Nova werden nur **versteckte Apps** und **Benachrichtigungspunkte** übernommen (als Daten bzw. Verhalten), sonst
  nichts. **Klarstellung vom 12.12.2026:** Das betrifft nur, was aus Nova übernommen wird, nicht den Funktionsumfang.
  Atrium soll die Grundfunktionen eines Launchers wie Nova haben; der Abgleich steht unter „Schritte“ (ab 14), Lücken
  werden ohne Einzelfragen geschlossen. Nur auf ausdrücklichen Wunsch: Widgets anderer Apps, mehrere Startseiten,
  Sortierung nach Nutzung.
- **Symbole:** aus dem Icon-Pack Whicons; hat Whicons für eine App kein Symbol, wird sie weiß
  dargestellt.
- **Startseite:** Entwurf A („wie heute, sauber“): rechts oben Wochentag, Tag und Monat in
  Hiragana, darunter die Uhrzeit senkrecht in Hiragana; links unten zwei Listen, oben ganztägige
  Termine, darunter Termine mit Uhrzeit; links oben drei Schnellzugriffe; unten zwei Dock-Reihen
  mit je fünf Apps.
- **Daten der Listen:** kommen aus den Kalendern des Geräts (CalDAV-Konten, Serien und Filme aus
  einem Release-Kalender). Atrium liest nur den Kalender des Geräts, ohne eigene Server-Anbindung.
- **App-Menü:** alle vier Layouts sind in den Einstellungen wählbar: 1b Akkordeon, 1c A–Z,
  4c Leiste mit Liste links, 4c Leiste mit Liste rechts. Apps sind nach Bereichen geordnet
  (heute Tabs und Ordner in Nova), jede App steht in genau einem Bereich.

Entwürfe: Design-Canvas „Launcher – Entwürfe“ (Seiten „Auswahl: 1b, 1c, 4c“ und „Startseite: Widgets“).

## Annahmen (bis der Auftraggeber anders entscheidet)

- Aussehen schwarz-weiß wie in den Entwürfen, nicht der Latinum-Look ([design.md](design.md)).
- Das Musik-Feld im App-Menü (heute Spotify-Widget in Nova) bleibt als eingebaute Karte.
- Der Bereich „Geschäftlich“ ist das Arbeitsprofil von Android.
- Standard-Layout des App-Menüs ohne gespeicherte Wahl: 1b Akkordeon (erstes der Vorgabe).
- Bereiche haben ein Symbol nach Wahl (Schritt 14, Rückmeldung vom 12.12.2026): eine Zeichnung aus Whicons oder das
  Symbol einer App, gespeichert nur als Verweis; ohne Symbol oder wenn es fehlt, zeigen Akkordeon und Leiste das Kürzel
  des Namens. „Geschäftlich“ wird wie die anderen Bereiche gespeichert und lässt sich verschieben (Standard zuletzt);
  was die Vorgabe offenlässt, steht in [design.md](design.md) („Bereiche verwalten“, „Symbol-Auswahl“).
- Was die Entwürfe für die Layouts offenlassen, steht in [design.md](design.md) („Layouts des App-Menüs“): kleine
  Symbole 28 dp, Fläche der festen Überschrift in A–Z, Hinweis „Arbeit“/„Klon“ im Raster nur für Bedienungshilfen,
  Namen der Layouts in der Auswahl ohne Nummern der Entwürfe.
- Mitternacht und Mittag heißen ごぜんれいじ und ごごれいじ (12-Stunden-Zählung ab 0); zur vollen Stunde steht in der
  Minuten-Spalte ちょうど.
- Leere Plätze der Startseite zeigen ein schwaches „+“, damit man sie zum Belegen findet.
- Der Griff aus Schritt 01 entfällt, weil Entwurf A keinen hat.
- Kalender-Listen: ohne eigene Einstellung Zeitraum 7 Tage, oben höchstens 3, unten höchstens 5 Einträge, alle im
  Gerätekalender sichtbaren Kalender (Werte aus Entwurf A). Seit Schritt 08 auf der Einstellungsseite einstellbar
  (Kalender, Zeitraum 1–31 Tage, je Liste 0–10; Wahl des Auftraggebers vom 12.12.2026).
- Tippen auf einen Termin öffnet ihn in der Kalender-App; hat er eine URL (Feld `URL` aus ICSx5 und ähnlichen
  Sync-Apps, Schritt 23), öffnet Tippen stattdessen diese, nie Links aus Beschreibung oder Ort. Es gelten nur `http`
  und `https` mit Host; öffnet keine App die URL, kommt eine Meldung statt des Termins. Hosts mit Umlauten (nicht als
  Punycode) oder Unterstrich gelten nicht als URL, dann öffnet Tippen den Termin (Review 23 R1, als Grenze dokumentiert);
  offen ist nur R2 (Zuordnung der URL-Zeilen ohne Test, wie 01 R7).
- Ohne Berechtigung fragt Atrium erst auf Tippen, nicht beim Start.
- Musik-Karte nur, solange eine App eine Mediensitzung hat (spielt oder pausiert); danach verschwindet sie.
- Benachrichtigungs-Zugriff nur über den Eintrag „Benachrichtigungen freigeben“ im Startmenü, kein Hinweis im App-Menü.
- Zeigt das System „Eingeschränkte Einstellung“ (bei Apps, die nicht aus einem Store kommen), lässt der Nutzer sie zuerst
  in der App-Info von Atrium zu ([architecture.md](architecture.md), „Benachrichtigungen und Musik“).
- Benachrichtigungspunkt (vom Auftraggeber bestätigt am 12.12.2026): weiß ohne Zahl, oben rechts am Symbol, 22 % der
  Symbolgröße, Rand 1.5 dp in Schwarz 60 %; pausierte Apps zeigen ihn gedämpft wie ihr Symbol.
- Startseite nach der Rückmeldung vom 12.12.2026 (Schritt 12): Was sie offenlässt, steht in [design.md](design.md)
  („Startseite“): Das angehobene Symbol behält seine Größe, der eigene Platz bleibt beim Ziehen leer und ist unter dem
  Finger ebenfalls hervorgehoben; Loslassen zwischen zwei Knöpfen ändert nichts.
- `SET_ALARM` für „Tippen auf die Uhr öffnet die Uhr-App“ (Schritt 12): Die Uhr-App von Android nimmt
  `ACTION_SHOW_ALARMS` nur von Apps mit dieser Berechtigung an; sie ist normal (ohne Nachfrage erteilt), Atrium stellt
  damit keine Wecker ([architecture.md](architecture.md), „Berechtigungen“). Ohne Einzelfrage aufgenommen, weil der
  Auftraggeber am 12.12.2026 vorgegeben hat, Grundfunktionen eines Launchers ohne Einzelfragen umzusetzen. Gilt, bis er
  anders entscheidet; lehnt er sie ab, öffnet Tippen auf die Uhr die Uhr-App ohne Berechtigung über ihren Start-Intent
  (dann auf ihrer zuletzt genutzten Seite statt sicher bei den Weckern).
- Hintergrund des App-Menüs (Schritt 15, Rückmeldung vom 12.12.2026): Standard wie das heruntergezogene
  Benachrichtigungsfeld von One UI (gemessen): Fläche `#383838` mit 55 % Deckkraft, darunter Unschärfe 48 dp. Einstellbar
  sind Unschärfe 0–64 dp in Schritten von 4 und Abdunklung 0–90 % in Schritten von 5, der Radius höchstens 150 px
  (Richtwert der Android-Doku). Wie das Benachrichtigungsfeld alles darunter verwischt, wird auch Atriums Startseite
  unter dem Menü mitverwischt (gleicher Radius, gleiche Animation; Review von Schritt 15, Befund R1), nicht
  ausgeblendet. Ohne Unschärfe zwischen Fenstern am Gerät (Energiesparmodus, Bedienungshilfen, nicht unterstützt)
  bleibt das Hintergrundbild scharf; Startseite verwischt und Fläche so deckend wie eingestellt (seit Schritt 21 siehe
  die nächste Annahme). Was die Vorgabe sonst
  offenlässt, steht in [design.md](design.md) („Hintergrund des App-Menüs“); dafür ist das Fenster durchscheinend
  ([architecture.md](architecture.md), „Hintergrund des App-Menüs“, mit Prüfpunkten am Gerät).
- Unschärfe ohne System-Blur (Schritt 21, Rückmeldung und Recherche vom 12.12.2026): Unschärfe zwischen Fenstern
  (`setBackgroundBlurRadius`, „Blur behind“) muss der Hersteller für sein Gerät freischalten
  (`ro.surface_flinger.supports_background_blur`, Android-Doku „Window blurs“,
  https://source.android.com/docs/core/display/window-blurs;
  erst ab Android 17 QPR2 entfällt die Eigenschaft, weil SurfaceFlinger dann überall verwischt). Nach der Recherche
  schaltet One UI sie für Apps nicht frei, auch auf Spitzengeräten nicht (Frage „Why does OneUI not support
  CrossWindowBlur?“ im Samsung-Entwicklerforum, ohne Antwort von Samsung; dort nur: Sie sei teuer und ausgewählten
  Geräten vorbehalten); One UIs eigene Unschärfe (Benachrichtigungsfeld) ist ein eigener Weg, den Apps nicht nutzen
  können. Dazu passt die Rückmeldung (Hinweis am Gerät); ob `isCrossWindowBlurEnabled` dort dauerhaft false ist und
  nicht nur im Energiesparmodus oder mit „Transparenz und Unschärfe reduzieren“, zeigt Prüfpunkt 0 in
  [architecture.md](architecture.md). Das Hintergrundbild des Systems lesen kann Atrium nicht:
  `WallpaperManager.getDrawable`, `peekDrawable`, `getFastDrawable` und `getWallpaperFile` geben seit Android 14 (AOSP
  „Update read wallpaper methods (U and above)“) Apps ohne `READ_WALLPAPER_INTERNAL` nur das Standardbild; die
  Berechtigung ist `signature|privileged`, also nur für System-Apps (Google: „Won't Fix (Intended Behavior)“). Einziger
  bekannter Ausweg ist „Zugriff auf alle Dateien“ (`MANAGE_EXTERNAL_STORAGE`, Sonder-Berechtigung; Export-Apps für
  Hintergrundbilder brauchen ab Android 14 zusätzlich `READ_MEDIA_IMAGES`): Sie gibt den ganzen Speicher frei, ist für
  diesen Zweck nicht vorgesehen, und die Schritt-Datei lässt sie nur zu, wenn es keinen anderen Weg gibt. Gewählt ist
  deshalb der Weg ohne Berechtigung zum Lesen: Der Nutzer wählt das Bild in Atrium („Hintergrundbild wählen …“ in den
  Einstellungen, Photo Picker ohne Berechtigung), Atrium schneidet es auf den Bildschirm zu, setzt es mit
  `SET_WALLPAPER` (normal, ohne Nachfrage) als Hintergrund des Startbildschirms und behält eine verkleinerte Kopie in
  `noBackupFilesDir`, die es selbst verwischt ([architecture.md](architecture.md), „Hintergrund des App-Menüs“). Nur der
  Startbildschirm (`FLAG_SYSTEM`): Den Sperrbildschirm ersetzt Atrium nicht („Nicht geplant“), er behält sein Bild.
  „Hintergrund ändern“ im Startmenü bleibt die Auswahl des Systems (auch für Live-Hintergründe); ein dort oder in den
  Einstellungen des Systems gesetztes Bild kann Atrium nicht verwischen, die Kopie gilt dann nicht mehr, und die
  Einstellungen sagen wieder, was zu tun ist. Mit Unschärfe zwischen Fenstern bleibt alles wie in Schritt 15; ist sie
  nur gerade aus (Energiesparmodus) und eine Kopie da, verwischt Atrium die Kopie. Ohne Kopie dunkelt Atrium mindestens
  75 % ab (Richtwert der Schritt-Datei), mit Unschärfe 0 nicht (dann will der Nutzer das Bild scharf). Die
  Einstellungsseite hat immer die Fläche `AtriumColors.Sheet` (95 %), unabhängig von Unschärfe und Abdunklung; diese
  wirken weiter auf App-Menü, „Versteckte Apps“ und „App wählen …“. Das gewählte Bild gehört nicht in die Sicherung,
  auch nicht in die des Systems (Review 21 R4). Review 21 (8.8): R1–R4 behoben; offen sind die Prüfpunkte 8–14 am Gerät
  ([architecture.md](architecture.md), „Hintergrund des App-Menüs“).
- Was der Entwurf für Punkt und Musik-Karte offenlässt, steht in [design.md](design.md) („Punkte und Musik-Karte“):
  Rand des Punkts außen um die weiße Fläche, Innenabstände der Karte, „(Ohne Titel)“ bei fehlendem Titel; die App der
  Karte heißt wie in den Einstellungen des Systems (Name aus dem Paket).
- Gesten (Schritt 19, Recherche vom 12.12.2026): Nach unten wischen nimmt zuerst die Bedienungshilfe „Atrium-Gesten“
  (`GLOBAL_ACTION_NOTIFICATIONS`), wenn sie an ist, sonst `StatusBarManager.expandNotificationsPanel` per Reflection
  mit der normalen Berechtigung `EXPAND_STATUS_BAR`. Die Methode führt die Hidden-API-Liste der aktuellen Lint-Version
  (32.4.1) als `unsupported`, nicht als `max-target` oder gesperrt: Sie ist also auch mit targetSdk 37 erlaubt, und
  Launcher wie kleine Werkzeuge nutzen sie weiter; gesperrt bzw. nur mit Systemrecht sind seit Android 12 nur
  `expandSettingsPanel(String)` und `collapsePanels`. So braucht das Wischen keine Bedienungshilfe, die viele wegen des
  Vollzugriffs nicht einschalten. Die Bedienungshilfe geht vor, weil sie ein öffentlicher Weg ist und auch wirkt, falls
  eine künftige Version die Methode sperrt; scheitert beides, kommt der Hinweis. Lint meldet die Reflection nicht,
  weil sein `PrivateApiDetector` `getMethod` gar nicht prüft (nur `forName`, `loadClass`, `getDeclaredMethod`,
  `getDeclaredField`); eine Unterdrückung gibt es deshalb nicht. Sperren geht ohne Geräteadministrator nur über
  `GLOBAL_ACTION_LOCK_SCREEN` (seit Android 9); `DevicePolicyManager.lockNow` verlangt danach die PIN statt
  Fingerabdruck. Seit Android 17 entzieht der „Erweiterte Schutz“ Bedienungshilfen, die keine Hilfsmittel sind; Atrium
  erklärt sich ehrlich als keines (`isAccessibilityTool="false"`), dann sperrt Doppeltippen nicht, und Wischen nimmt die
  Reflection. Für One UI fand die Recherche keine Einschränkung beider Wege; geprüft wird am Gerät des Auftraggebers
  (Prüfpunkte in [architecture.md](architecture.md), „Gesten“). Doppeltippen ohne Bedienungshilfe zeigt den Hinweis
  bei jedem Mal, nicht nur beim ersten, weil es sonst wirkungslos wäre; wer sie nicht will, schaltet die Geste aus. Die
  Schritt-Datei sagt „einmalig“; ob es so bleibt, ist beim Auftraggeber offen (Review 19 R2, „Offene Punkte“).
- Auto-Update (Schritt 11): Prüfung nur beim Start des Startbildschirms, höchstens alle 6 Stunden, kein
  Hintergrunddienst; kein Hinweis während Prüfung, Download und Installation, ein Eintrag im Startmenü nur, wenn der Nutzer
  etwas tun kann. 0.1.0 hat noch kein Auto-Update, das erste Update kommt mit dem ersten Release danach.
- Sicherung (Schritt 13): Was die Vorgabe offenlässt, steht in [design.md](design.md) („Sicherung“) und
  [architecture.md](architecture.md) („Sicherung“). Kalender-IDs: Eine eigene Auswahl wird auf die Kalender des Geräts
  gezogen, ohne Treffer oder ohne Kalender-Berechtigung gilt „Wie in der Kalender-App“; die leere Auswahl („keine
  Kalender“) bleibt leer, weil sie keinen Kalender nennt. Eigene Namen und Symbole von Apps, die auf dem Gerät fehlen,
  bleiben wie die übrigen Verweise stehen, bis die App einmal erscheint; erst wenn sie danach verschwindet, fallen sie
  nach einer Minute weg (Review 13 R1). Das gilt ebenso für Apps, die deinstalliert wurden, während Atrium nicht lief.
  Fehler stehen als Dialog da (lesbar), Erfolg als kurze Meldung.
- Langes Drücken auf Apps (Schritt 16): Was die Vorgabe offenlässt, steht in [design.md](design.md) („Popup einer App“,
  „Plätze“, „Platz wählen“). Das Popup eines belegten Platzes zeigt wie im Schritt beschrieben kein „App wählen …“
  mehr (eine andere App kommt über „Auf die Startseite“ oder „Vom Platz entfernen“ und „App wählen …“); „Leeren“ heißt
  jetzt „Vom Platz entfernen“. Nach „Deinstallieren“ bleibt das App-Menü offen, nach dem Ziehen aus dem App-Menü ist
  es zu, auch wenn die App auf keinem Platz landet. Seit Review 1 (8.9, R6) schließen Drehen und eine Änderung der
  Tastatur ein offenes Popup, statt es neu an die App zu legen.
- Verknüpfungen auf der Startseite (Schritt 17): Eine Verknüpfung auf einem Platz zeigt wie die Apps nach Entwurf A
  nur ihr weißes Symbol, ihren kurzen Namen nicht sichtbar (Bedienungshilfen, Titel ihres Popups und Hinweis „Platz
  wählen“ nennen ihn; ohne Symbol steht das Kürzel des Namens). Ein sichtbarer Name bräuchte neue Maße für Dock und
  Schnellzugriffe; ob er kommt, entscheidet der Auftraggeber („Offene Punkte“, Review 17 R3). Langes Drücken auf eine Verknüpfung im Popup ohne Ziehen
  bewirkt nichts (Haptik). Eine Anfrage einer anderen App wird beim Tippen auf einen Platz angenommen (`accept`), nicht
  schon beim Erscheinen; der Platz zeigt sie erst, wenn das System sie danach als angeheftet meldet (Review 17 R1). Verknüpfungen aus einer Sicherung (Schritt 13) heftet Atrium beim Einspielen an;
  was sich nicht anheften lässt, wird leer, mit Hinweis (Code-Review, docs/architecture.md, „Sicherung“).
- Ordner (Schritt 18): Was die Vorgabe offenlässt, steht in [design.md](design.md) („Ordner“) und
  [architecture.md](architecture.md) („Ordner“). Im App-Menü steht ein Ordner alphabetisch nach seinem Namen (die
  Schritt-Datei lässt das oder die Stelle seiner ersten App offen; alphabetisch passt zu A–Z und Buchstabenleiste).
  Ordner liegen in einem eigenen Speicher mit eigenem Abschnitt der Sicherung; das Format der Plätze bleibt Fassung 1
  und kennt `{"folder": …}` zusätzlich, weil eine ältere Atrium-Version eine neue Fassung ganz verwerfen und alle Plätze
  leer zeigen würde. Namen von Ordnern dürfen sich wiederholen. Auf der Startseite entsteht ein Ordner aus zwei Apps,
  wenn die gezogene App 0,5 s über der anderen ruht; Verknüpfungen kommen nicht in Ordner. „Aus Ordner entfernen“ in
  einem Ordner der Startseite nimmt die App nur heraus (wie in Nova); „Auflösen“ legt die Apps auf den Platz des
  Ordners und freie Plätze, was nicht passt, bleibt im App-Menü. Review 18 (7.95): R1, R2, R4 und R6 behoben (Übergänge
  zwischen Plätzen und Ordnern in einem Zug in `core.HomeLayout`, Haltezeit in `core.HoldTimer`); offen R3 teilweise
  (`FolderChoice.of` und die Verdrahtung im ViewModel ohne Tests) und R5 (Umordnen im Ordner nur durch Ziehen, ohne
  Aktionen der Bedienungshilfen und ohne Mitscrollen), siehe [reviews/README.md](reviews/README.md).
- Lucide-Symbole (Schritt 22): Lucide 1.91.0 hat 2184 Symbole (die Schritt-Datei schätzt rund 1.500); alle kommen mit.
  Die Reiter stehen in der Reihenfolge „Whicons“, „Lucide“, „Apps“; die Auswahl beginnt beim Reiter des aktuellen
  Symbols, sonst beim ersten, ohne Pack also bei „Lucide“, für Apps wie für Bereiche (die Schritt-Datei nennt nur
  Bereiche). „Lizenzen“ in den Einstellungen ist ein Dialog mit dem Lizenztext. Das Skript liest `icon-nodes.json` des
  Pakets (dieselben Elemente wie die SVG-Dateien, ohne Aliasnamen) statt der einzelnen SVG-Dateien. Review 22 (9.1):
  R1–R4 und R6 behoben; offen R5 (ohne Aliasnamen verliert ein in Lucide umbenanntes Symbol nach einem Update still
  seinen Verweis) und R7 (Schärfe der verkleinerten Bitmaps, Prüfpunkt am Gerät wie 12 R4).

## Schritte

| Nr. | Schritt | Inhalt | Abhängig von | Status |
| --- | --- | --- | --- | --- |
| 01 | [Grundgerüst](steps/01-grundgeruest.md) | Startbildschirm-Activity, Hintergrundbild, App-Liste aller Profile mit Suche, App starten und App-Info, Startmenü, CI | – | abgenommen (8.8) |
| 02 | [Symbole](steps/02-symbole.md) | Whicons als Icon-Pack (`appfilter.xml`), sonst einfarbige Ebene der App in Weiß, sonst weiße Silhouette; Zwischenspeicher | 01 | bestanden (9.0) |
| 03 | [Bereiche und versteckte Apps](steps/03-bereiche.md) | Bereiche mit Reihenfolge, Zuordnung App → Bereich, „Apps“ als Standard, Arbeitsprofil als „Geschäftlich“ (auch pausiert, gedämpft), Apps verstecken und wieder zeigen, Profilarten (ab Android 15 `LauncherUserInfo.userType`), Speicherung | 01, 02 | bestanden (8.9) |
| 04 | [Layouts des App-Menüs](steps/04-layouts.md) | 1b, 1c, 4c links und 4c rechts, Auswahl im Startmenü (später Einstellungen) | 02, 03 | bestanden (9.2) |
| 05 | [Startseite](steps/05-startseite.md) | Datum und Uhrzeit in Hiragana (Logik in `core`), Schnellzugriffe, Dock 2 × 5, einstellbare Apps; Datumswechsel auch bei sichtbarem Startbildschirm (dann auch Tag der Kalendersymbole, bisher nur in `onStart`) | 02 | bestanden (9.2) |
| 06 | [Kalender-Listen](steps/06-kalender.md) | Kalender lesen (`READ_CALENDAR`), ganztägig oben, mit Uhrzeit unten, Auswahl der Kalender über „sichtbar“ im Kalender des Geräts, Aktualisierung bei Änderungen | 05 | bestanden (8.85) |
| 07 | [Benachrichtigungspunkte und Musik](steps/07-punkte-und-musik.md) | Benachrichtigungs-Zugriff, Punkte an den Symbolen, Musik-Karte im App-Menü | 02, 04, 05 | bestanden (9.15) |
| 08 | [Einstellungen und Kalender-Optionen](steps/08-einstellungen.md) | Einstellungsseite (Startmenü → „Einstellungen“) mit Layout des App-Menüs und Kalender-Optionen: Kalenderauswahl, Zeitraum, Anzahl je Liste (Wahl des Auftraggebers vom 12.12.2026) | 04, 06 | bestanden (9.1) |
| 09 | Erstes Release und Installation | Release 0.1.0 (auf Wunsch des Auftraggebers am 12.12.2026 vorgezogen, Stand 01–07), Installation auf dem Handy, Updates | 01–08 | offen |
| 10 | ~~Import aus Nova~~ | entfällt: Bereiche richtet der Auftraggeber von Hand ein (Entscheidung vom 11.12.2026) | – | entfällt |
| 11 | [Auto-Update](steps/11-auto-update.md) | Update aus den Releases des eigenen Repos (Standard aller Latinum-Apps, Vorgabe vom 12.12.2026): `releases/latest`, Prüfung von Größe, SHA-256, Paket, Versionscode und Signatur, Installation über `PackageInstaller`, Eintrag im Startmenü; einzige Nutzung des Internets | 01, 09 | bestanden (9.0) |
| 12 | [Startseite nachbessern](steps/12-startseite-nachbessern.md) | Rückmeldung vom 12.12.2026: Kalender-Listen unten über dem Dock, Dock-Symbole 44 dp, Symbole per Ziehen verschieben, Tippen auf die Uhr öffnet die Uhr-App | 05, 06 | bestanden (9.0) |
| 13 | [Sicherung](steps/13-sicherung.md) | Sichern und Wiederherstellen der ganzen Einrichtung als Datei (aus 08 ausgelagert), erweiterbar je Store | 08 | bestanden (8.85) |
| 14 | [Bereiche verwalten](steps/14-bereiche-verwalten.md) | Reihenfolge (auch „Geschäftlich“), umbenennen, löschen, Symbol je Bereich aus Whicons oder einer App; in den Einstellungen und per langem Drücken im App-Menü | 03, 04, 08 | bestanden (9.0) |
| 15 | [Hintergrund des App-Menüs](steps/15-menue-hintergrund.md) | Unschärfe und Abdunklung einstellbar, Standard wie das Benachrichtigungsfeld von One UI | 04, 08 | bestanden (9.0) |
| 16 | [Langes Drücken auf Apps](steps/16-app-langdruck.md) | Menü wie in Nova: Verknüpfungen der App (`LauncherApps.getShortcuts`), Deinstallieren, auf die Startseite legen (Menü und Ziehen), dasselbe Menü auf der Startseite | 12, 14 | bestanden (8.9) |
| 17 | [Verknüpfungen auf der Startseite](steps/17-angeheftete-verknuepfungen.md) | Verknüpfungen, die andere Apps anheften (`CONFIRM_PIN_SHORTCUT`), und aus dem Popup auf Plätze der Startseite; Plätze tragen `HomeItem` | 16 | bestanden (8.3) |
| 18 | [Ordner](steps/18-ordner.md) | Ordner im App-Menü (in Bereichen) und auf Plätzen der Startseite | 13, 14, 16, 17 | bestanden (7.95) |
| 19 | [Gesten](steps/19-gesten.md) | Nach unten wischen öffnet die Benachrichtigungen, Doppeltippen sperrt den Bildschirm (Bedienungshilfe-Dienst), einstellbar | 08 | bestanden (8.9) |
| 20 | [Eigener Name und eigenes Symbol je App](steps/20-app-name-und-symbol.md) | Umbenennen und Symbol aus Icon-Pack oder anderer App, wirkt überall; aus Schritt 16 ausgelagert, damit beides parallel läuft | 14 | bestanden (9.0) |
| 21 | [Unschärfe ohne System-Blur, Kontrast der Einstellungen](steps/21-unschaerfe-ohne-system.md) | Rückmeldung vom 12.12.2026: Atrium verwischt das Hintergrundbild selbst, wo das System es nicht erlaubt; Einstellungsseite fast deckend | 15 | bestanden (8.8) |
| 22 | [Lucide-Symbole](steps/22-lucide-symbole.md) | Wunsch vom 12.12.2026: rund 1.500 allgemeine Strich-Symbole (ISC) fest in Atrium, als Reiter der Symbol-Auswahl für Bereiche und Apps | 14, 20 | bestanden (9.1) |
| 23 | [Termin mit URL öffnet die URL](steps/23-termin-url.md) | Wunsch vom 12.12.2026: Tippen auf einen Termin öffnet sein URL-Feld (ICSx5), sonst den Termin; nie Links aus der Beschreibung | 06, 08 | bestanden (9.05) |
| 24 | [Design „Latinum Glas“](steps/24-design-latinum-glas.md) | Freigabe vom 12.12.2026: einheitliches Designsystem aller Latinum-Apps, kompakte Größen, Startseite ~75 %, App-Symbol A1 | 13, 16–23 | bestanden (7.98) |

04 und 05 konnten parallel laufen; jeder ändert nur seine eigenen Dateien. Ebenso liefen 08 und 12 parallel (12:
`ui/HomeScreen.kt`, `AgendaPlacement`, `HomeSlots`; 08: `Agenda`, `CalendarReader`, Einstellungsseite, Startmenü) und
laufen 14 und 15 parallel (14: Bereiche, Symbol-Auswahl, Kopfzeilen im App-Menü; 15: Unschärfe des Fensters,
Abdunklung der Ebenen; beide ergänzen je einen eigenen Abschnitt der Einstellungsseite). Der Import aus Nova
entfällt (Entscheidung des Auftraggebers vom 11.12.2026): Er gibt keine Sicherung heraus und ordnet
die Apps in Atrium von Hand den Bereichen zu.

## Nicht geplant

- Sperrbildschirm (ein Launcher kann ihn nicht ersetzen).
- Widgets anderer Apps, mehrere Startseiten, Sortierung nach Nutzung (nur auf Wunsch des Auftraggebers, Stand 12.12.2026).
- Eigene Server-Anbindung (Kalender und Musik kommen vom Gerät).

## Offene Punkte

- Schritt 19 (Gesten), Frage an den Auftraggeber: Ohne Bedienungshilfe zeigt Doppeltippen den Hinweis bei jedem Mal,
  nicht nur einmalig wie in der Schritt-Datei, weil die Geste sonst still wirkungslos wäre (Review R2, Annahme oben). Soll
  es so bleiben, oder soll Doppeltippen nach dem ersten Hinweis ohne Dienst nichts mehr tun?
- Schritt 17 (Verknüpfungen auf der Startseite), Frage an den Auftraggeber: Die Schritt-Datei verlangt auf der
  Startseite Symbol und kurzen Namen einer Verknüpfung; sichtbar ist wie bei den Apps nach Entwurf A nur das Symbol
  (Bedienungshilfen, Titel des Popups und Hinweis „Platz wählen“ nennen den Namen; Review R3, Annahme oben). Ein
  sichtbarer Name bräuchte neue Maße für Dock und Schnellzugriffe. Soll er kommen, und wenn ja, unter dem Symbol oder
  nur bei Verknüpfungen?
