# Review-Protokoll

Jeder Schritt wird von einem unabhängigen Review-Agenten (Reasoning high) auf einer Skala von 1–10
geprüft. Bestanden ist eine Prüfung ab **7** (Entscheidung des Auftraggebers vom
12.12.2026, damit es schneller geht; vorher 8.5); Befunde mit Funktions- oder Sicherheitsrisiko werden trotzdem
behoben. Darunter werden die Befunde behoben und erneut
geprüft, höchstens in drei Nachbesserungsrunden. Reicht es danach nicht, gilt der Schritt als
*abgenommen mit Mängeln*, die offenen Punkte stehen unten. Unabhängig davon bekommt jeder PR ein
Code-Review mit Schulnote 1–6 als PR-Kommentar ([CLAUDE.md](../../CLAUDE.md)).

Orientierung: **10** nichts zu verbessern; **8.5–9.5** kleine Mängel ohne Funktionsrisiko;
**7–8.4** Mängel, die vor Abschluss behoben werden müssen; **unter 7** Akzeptanzkriterien verfehlt.

## Kriterien

| Kriterium | Gewicht |
|---|---|
| Korrektheit & Robustheit | 30 % |
| Feature-Vollständigkeit (gemessen an der Schritt-Datei) | 20 % |
| Datenschutz & Sicherheit (Berechtigungen, Kalender, Benachrichtigungen, Secrets) | 15 % |
| Testqualität & Abdeckung | 15 % |
| Codequalität & Architektur | 10 % |
| Dokumentation | 10 % |

Schweregrade: **Hoch** (falsches Verhalten, Datenverlust, Sicherheitslücke), **Mittel** (spürbare
Mängel, fehlende zugesagte Funktion), **Niedrig** (Kleinigkeiten).

## Inhalt eines Berichts

1. Gegenstand (Schritt `NN-name`, Commit), Reviewer mit Stufe (z. B. „Claude, high“, kein
   Modellname), Vorgehen (gelesen, gebaut, getestet).
2. Kriterientabelle mit Einzelnoten und gewichteter Rechnung.
3. Status der Befunde früherer Versuche.
4. Neue Befunde mit Kennung, Schweregrad, Datei:Zeile und Begründung.
5. **Was für 8.5 fehlt** (Richtwert für gute Qualität), auch bei bestandener Prüfung (dann „keine Punkte offen“).

## Berichte

| Thema | Versuch | Note | Ergebnis | Bericht |
|-------|---------|------|----------|---------|
| 01-grundgeruest | 1 | 8.8 | bestanden | [01-grundgeruest-attempt-1.md](01-grundgeruest-attempt-1.md) |
| 02-symbole | 1 | 9.0 | bestanden | [02-symbole-attempt-1.md](02-symbole-attempt-1.md) |
| 03-bereiche | 1 | 8.9 | bestanden | [03-bereiche-attempt-1.md](03-bereiche-attempt-1.md) |
| 04-layouts | 1 | 9.2 | bestanden | [04-layouts-attempt-1.md](04-layouts-attempt-1.md) |
| 05-startseite | 1 | 9.2 | bestanden | [05-startseite-attempt-1.md](05-startseite-attempt-1.md) |
| 06-kalender | 1 | 8.85 | bestanden | [06-kalender-attempt-1.md](06-kalender-attempt-1.md) |
| 07-punkte-und-musik | 1 | 9.15 | bestanden | [07-punkte-und-musik-attempt-1.md](07-punkte-und-musik-attempt-1.md) |
| 11-auto-update | 1 | 9.0 | bestanden | [11-auto-update-attempt-1.md](11-auto-update-attempt-1.md) |
| 12-startseite-nachbessern | 1 | 9.0 | bestanden | [12-startseite-nachbessern-attempt-1.md](12-startseite-nachbessern-attempt-1.md) |
| 08-einstellungen | 1 | 9.1 | bestanden | [08-einstellungen-attempt-1.md](08-einstellungen-attempt-1.md) |
| 14-bereiche-verwalten | 1 | 9.0 | bestanden | [14-bereiche-verwalten-attempt-1.md](14-bereiche-verwalten-attempt-1.md) |
| 15-menue-hintergrund | 1 | 8.4 | durchgefallen | [15-menue-hintergrund-attempt-1.md](15-menue-hintergrund-attempt-1.md) |
| 15-menue-hintergrund | 2 | 9.0 | bestanden | [15-menue-hintergrund-attempt-2.md](15-menue-hintergrund-attempt-2.md) |
| 16-app-langdruck | 1 | 8.9 | bestanden | [16-app-langdruck-attempt-1.md](16-app-langdruck-attempt-1.md) |
| 19-gesten | 1 | 8.9 | bestanden | [19-gesten-attempt-1.md](19-gesten-attempt-1.md) |
| 20-app-name-und-symbol | 1 | 9.0 | bestanden | [20-app-name-und-symbol-attempt-1.md](20-app-name-und-symbol-attempt-1.md) |
| 13-sicherung | 1 | 8.85 | bestanden | [13-sicherung-attempt-1.md](13-sicherung-attempt-1.md) |
| 17-angeheftete-verknuepfungen | 1 | 8.3 | bestanden (Schwelle 7) | [17-angeheftete-verknuepfungen-attempt-1.md](17-angeheftete-verknuepfungen-attempt-1.md) |
| 18-ordner | 1 | 7.95 | bestanden (Schwelle 7) | [18-ordner-attempt-1.md](18-ordner-attempt-1.md) |
| 21-unschaerfe-ohne-system | 1 | 8.8 | bestanden | [21-unschaerfe-ohne-system-attempt-1.md](21-unschaerfe-ohne-system-attempt-1.md) |
| 22-lucide-symbole | 1 | 9.1 | bestanden | [22-lucide-symbole-attempt-1.md](22-lucide-symbole-attempt-1.md) |
| 23-termin-url | 1 | 9.05 | bestanden | [23-termin-url-attempt-1.md](23-termin-url-attempt-1.md) |
| 24-design-latinum-glas | 1 | 7.98 | bestanden (Schwelle 7) | [24-design-latinum-glas-attempt-1.md](24-design-latinum-glas-attempt-1.md) |

## Offene Punkte

- 01-grundgeruest: R3 (Profilarten) ist in Schritt 03 behoben; R7 (Tests für `LauncherViewModel`)
  offen, bis die App Unit-Tests mit Android-Klassen bekommt. R1, R2, R4, R5, R6 und R8 sind behoben, die Review-Tests stehen in
  `core/src/test` (`AppSearchEdgeCaseTest`).
- 02-symbole: R5 offen (Teilen und Abbrechen der Ladevorgänge in `AppIcons` und das Lesen der
  `appfilter.xml` sind nur am Code geprüft, ohne Test). R1–R4 sind behoben, die Review-Tests stehen
  in `core/src/test` (`IconPackEdgeCaseTest`).
- 03-bereiche: R5 offen (Sicherungskopie, Schreibsperre und Schreiben beim Schließen in `AreaStore`
  bzw. `LauncherViewModel` nur am Code geprüft, wie 01 R7). R8 bleibt bewusst: Der README-Abschnitt
  „Arbeitsweise“ folgt der Gruppen-Vorlage (Einrichtung, CI, Designschema). R1–R4, R6 und R7 sind
  behoben, die Review-Tests stehen in `core/src/test` (`AreasEdgeCaseTest`), dazu `ProfileTypesTest`
  und in `app` ein Abgleich der Profilarten mit `UserManager`.
- 04-layouts: R4 offen (Zustand im `LauncherViewModel` und `MenuLayoutStore` ohne Tests, wie 01 R7 und
  03 R5). R1 (falscher Typ beim Lesen), R2, R3 und R5 sind behoben, die Review-Tests stehen in
  `core/src/test` (`LayoutsEdgeCaseTest`).
- 05-startseite: R3 offen (`HomeStore`, `ClockSource` und der neue Zustand im `LauncherViewModel` ohne Tests, wie
  01 R7). R4 bleibt bewusst und steht in `docs/design.md` (Uhrzeit wächst mit der Systemschrift). R1 und R2 sind
  behoben, die Review-Tests stehen in `core/src/test` (`HomeEdgeCaseTest`).
- 06-kalender: R4 teilweise offen (die Rechnung der Lage steht jetzt in `core` als `AgendaPlacement` mit Tests;
  `CalendarReader`, der neue Zustand im `LauncherViewModel` und der Ablauf der Berechtigung bleiben ohne Tests, wie
  01 R7). R5 bleibt bewusst und steht in `docs/architecture.md` (nach einem weggewischten ersten Dialog öffnet das
  nächste Tippen die App-Info). R1 (Listen nie über Schnellzugriffe und Datum), R2 (Termine als `ZonedDateTime`, eindeutig
  auch in der doppelten Stunde bei der Umstellung auf Winterzeit) und R3 („Startmenü öffnen“ an Zeilen und „Kalender
  freigeben“) sind behoben, die Review-Tests stehen in `core/src/test` (`AgendaEdgeCaseTest`, `AgendaDstFallBackTest`).
- 07-punkte-und-musik: R2 teilweise offen (`MediaSource`, `NotificationService` und `CoverCache` ohne Tests, wie
  01 R7; der `NotificationHub` ist jetzt getestet). R1 (der Dienst führt nach, statt bei jeder Meldung alles neu zu
  lesen), R3 (Grenze Arbeitsprofil für die Musik-Karte in `docs/architecture.md`), R4 (`NotificationDots.isCounted`)
  und R5 (Punktgröße der Schnellzugriffe in `docs/design.md`) sind behoben. Die Review-Tests stehen in
  `core/src/test` (`NotificationDotsEdgeCaseTest`, `MusicCardEdgeCaseTest`) und `app/src/test` (`NotificationHubTest`).
- 11-auto-update: R6 offen (Ablauf in `AtriumUpdates`, Abbildung der Installer-Ergebnisse und Zertifikatsvergleich ohne
  Tests, wie 01 R7). R7 teilweise offen: Doku und Kommentare sagen nur noch, dass Android eine Bestätigung verlangen
  kann; ob das erste Update nach einer Installation per Browser ohne Dialog läuft, wird mit dem ersten Release nach
  0.1.0 am Gerät geprüft. R1 (Zeitpunkt nur ohne neues Update, die erste Prüfung nach dem Update leert den Ordner), R2
  (gesperrter Versionscode nach dauerhaftem Fehler), R3 (Bestätigung nur, solange Atrium vorn ist), R4 (Adresse mit `URI`
  zerlegt) und R5 (Tippen nach gescheitertem Download installiert gleich) sind behoben; die Review-Tests stehen in
  `core/src/test` (`UpdateEdgeCaseTest`).
- 12-startseite-nachbessern: R4 offen als Prüfpunkt am Gerät (App-Menü 40 dp und Dock 44 dp zeichnen jetzt aus
  48-dp-Bitmaps verkleinert; auf dem Handy des Auftraggebers prüfen, ob Kanten weicher wirken, sonst je Größe laden oder
  `FilterQuality.High`). R1 (während des Ziehens nehmen die Aktionen der Startseite nichts an, zentral über
  `HomeDragActions` in `LauncherScreen`, auch für einen zweiten Finger auf Uhrzeit, Terminzeilen, „Kalender freigeben“
  und Plätze), R3 (kein Zurückspringen nach dem Loslassen: `PendingMove` und `HomeApps.moved` in `core`, getestet in
  `PendingMoveTest`) und R5 (Testname in `AgendaPlacementTest`) sind behoben. R2 (`SET_ALARM`) steht als begründete
  Annahme in `docs/plan.md` (Vorgabe des Auftraggebers vom 12.12.2026, Grundfunktionen ohne Einzelfragen), bis er anders
  entscheidet. `moveSlot` im `LauncherViewModel`, `HomeStore.write(Map)` und die Compose-Verdrahtung des Ziehens bleiben
  ohne Tests, wie 01 R7 und 05 R3. Die Review-Tests stehen in `core/src/test` (`HomeMoveEdgeCaseTest`,
  `AgendaBottomEdgeCaseTest`).
- 08-einstellungen: R1 teilweise offen (die Bedingung der Abfrage steht jetzt als reine Funktion
  `calendar.eventSelection` mit Tests in `app/src/test`, `EventSelectionTest`; `updateCalendarSettings` und
  `readCalendarList` im `LauncherViewModel` bleiben ohne Tests, wie 01 R7). R2 (Kalenderzeilen bleiben bis zum Ende der
  Ausblend-Animation, nur im Inhalt der Ebene gemerkt), R3 („(Ohne Namen)“ und Hinweis „Kalender lassen sich gerade
  nicht lesen“) und R4 (Satz zur Platzgrenze in `docs/architecture.md`, „Einstellungen“) sind behoben; ob bei Platzmangel
  beide Listen gleichmäßig gekürzt werden sollen, ist nicht auf Verdacht umgesetzt. Die Review-Tests stehen in
  `core/src/test` (`SettingsEdgeCaseTest`) und `app/src/test` (`CalendarSettingsCodecEdgeCaseTest`).
- 14-bereiche-verwalten: R7 teilweise offen (`editAreas`, Öffnen und Schließen der Symbol-Auswahl samt Abbruch des Lesens
  im `LauncherViewModel` und `AreaIconTarget.resolve` bleiben ohne Tests, wie 01 R7; der Rückweg auf eine ältere Version
  ist jetzt mit deren Quellen getestet). R9 bleibt als Hinweis: Ohne Arbeitsprofil belegt „Geschäftlich“ seinen Namen
  unsichtbar („Diesen Namen gibt es schon“); ist es umbenannt, nennt der Dialog seit R3 den Grund („Der Name ist dem
  Arbeitsprofil vorbehalten“). R1 (Lesen von `drawable.xml` endet bei 20 000 Namen und beim Schließen der Auswahl, auch
  `Error`s aus dem Pack gefangen), R2 (Verwaltung erst nach dem Lesen der Bereiche angeboten, `areasReady`), R3 (eigene
  Bereiche heißen nie „Geschäftlich“, `AreaError.RESERVED_NAME`; was beim Rückweg verloren geht, steht in
  `docs/architecture.md`), R4 (Cursor beim Umbenennen am Ende), R5 (Mitscrollen am Rand, `RowDrag.autoScroll`), R6
  (Vergleichsformen einmal in `IconChoice.Index`) und R8 (Modultabelle, Speicher der Zeichnungsnamen) sind behoben. Die
  Review-Tests stehen in `core/src/test` (`AreasManageReviewTest` mit den alten Quellen unter `legacy/`,
  `IconChoiceReviewTest`). Ziehen, Mitscrollen, Menüs und Symbol-Auswahl sind nur am Code geprüft, ohne Gerät.
- 15-menue-hintergrund: Versuch 1 (8.4) fiel durch, weil die eigene Startseite unter den Ebenen scharf blieb (R1); in
  Versuch 2 (9.0) behoben, ebenso R2 (Radius auf 150 px gekappt) und R3 (nicht unterstützte Geräte, Prüfpunkt 0).
  Offen: R4 teilweise (`setMenuBackdrop` und die Verdrahtung in Compose ohne Tests, wie 01 R7); R5 und R6 sind als
  Nachtrag in der Schritt-Datei festgehalten (Startseite wird auch ohne Fensterunschärfe verwischt, neuer Hinweistext).
  Am Gerät zu prüfen: Prüfpunkte 0–7 in `docs/architecture.md` („Hintergrund des App-Menüs“). Review-Tests in
  `core/src/test` (`MenuBackdropReviewTest`) und `app/src/test` (`BackdropScrimReviewTest`, `MenuBlurAnimationReviewTest`).
- 16-app-langdruck: R4 teilweise offen (`SlotDragState` ist jetzt generisch und in `app/src/test` getestet,
  `SlotDragStateTest`, ebenso die Sperren von `HomeDragActions`, `HomeDragActionsTest`; `AppHold` mit der Reihenfolge
  Ende vor Ablage, `HomeDragActions.placeApp`/`openAppPopup`, die Wächter von `openAppPopup`/`startPlacing`/`placeApp` im
  `LauncherViewModel`, `popupShortcuts` und `AppShortcuts` bleiben ohne Tests, weil sie `InstalledApp` bzw. Android
  brauchen, wie 01 R7). R5 offen als Prüfpunkt am Gerät (wohin der TalkBack-Fokus nach „Menü öffnen“ springt, in
  `docs/architecture.md` vermerkt). R6 teilweise: Ändert sich die Fläche bei offenem Popup (Drehen, Tastatur), schließt
  es; die Lage bleibt als Compose-`Rect` im Zustand des ViewModels. R1 (ausgeblendetes App-Menü nimmt beim Ziehen außer
  dem ziehenden Finger nichts an, verdeckt nach dem Ablegen die Startseite nicht und ist nach erneutem Öffnen zu sehen),
  R2 (`PopupPlacement` mit in den Bereich geklemmter App, nie höher als der Bereich) und R3 (KDocs und docs/design.md)
  sind behoben. Die Review-Tests stehen in `core/src/test` (`AppLongPressReviewTest`). Gesten, TalkBack und der
  System-Dialog im Arbeitsprofil sind nur am Code geprüft, ohne Gerät.
- 19-gesten: R3 teilweise offen (`GestureBridge` kennt den Dienst nur noch als `GlobalActions` und ist in `app/src/test`
  getestet, `GestureBridgeTest`; `MainActivity.runGesture`, `GestureStore` und `NotificationPanel` bleiben ohne Tests,
  wie 01 R7). R2 offen als Frage an den Auftraggeber: Ohne Bedienungshilfe zeigt Doppeltippen den Hinweis bei jedem Mal
  statt „einmalig“ wie in der Schritt-Datei, begründet in `docs/plan.md` („Annahmen“, „Offene Punkte“). R1 (kein
  Gerätename in der Doku), R4 (Begründung für `exported="false"`), R5 (Lint prüft `getMethod` nicht; fehlende
  Berechtigung als `InvocationTargetException`) und R6 (`ui/GestureSection.kt`) sind behoben. Am Gerät zu prüfen:
  Prüfpunkte in `docs/architecture.md` („Gesten“). Review-Tests in `core/src/test` (`GestureReviewTest`).
- 20-app-name-und-symbol: R3 teilweise offen (die Anwendung auf die gezeigte Liste steht jetzt als `AppOverrides.applyTo`
  in `core` mit Tests, der Menü-Test prüft diese Funktion; die Auflösung der App-Symbole in `apps.applyOverrides`,
  `AppIcons.keyOf`/`render` für eigene Symbole, `sweepOverrides` mit Frist, `chooseIcon` für verschwundene Apps und das
  Aufheben unlesbarer Werte in `AppOverrideStore` bleiben ohne Tests, wie 01 R7). R1 (verschwindet die App, schließen
  Symbol-Auswahl und Dialog „App umbenennen“ ganz), R2 (nach der Frist nur erneut aufräumen, ohne neu zu laden), R4
  (`applyOverrides` neben `InstalledApp`, neue Eigenschaften vor `init`, beide Namensdialoge über `NameDialog`), R5
  (Modultabelle) und R6 (eigene Zelle der App unter „Apps“ wie „Originalsymbol“ hell hinterlegt) sind behoben. Die
  Review-Tests stehen in `core/src/test` (`AppOverridesReviewTest`). Dialog, Symbol-Auswahl und Wirkung in den Layouts
  sind nur am Code geprüft, ohne Gerät.
- 13-sicherung: R6 offen als Prüfpunkt am Gerät (Prozessende während der Dateiauswahl, `stateNotNeeded`; (5) in
  `docs/architecture.md`, „Sicherung“). R7 teilweise offen (Vorbereiten, Setzen mit Zurücksetzen, Übersicht und Lesen mit
  Grenze sind in `app/src/test` getestet, `BackupFlowTest`; die Sperre gegen doppelte Aufträge und das Entfernen der
  halben Datei in `Backups` brauchen Android, wie 01 R7). R1 (eigene Namen und Symbole fehlender Apps bleiben, bis die App
  einmal erscheint, `AppOverrides.sweep` mit `seen`), R2 (`HomeStore` und `MenuLayoutStore` lesen und schreiben über
  dieselben `decode`/`encode` wie ihr Abschnitt), R3 (Setzen mit Zurücksetzen, `applyAll`), R4 (Formatversion jenseits
  von `Int` ergibt `NEWER_VERSION`) und R5 (höchstens 1 MiB und ein Byte gelesen, `BackupFiles.readAtMost`) sind behoben.
  Die Review-Tests gingen mit dem Worktree verloren; die Befunde sind mit eigenen Tests belegt (`AppOverridesTest`,
  `BackupTest`, `HomeStoreCodecTest`, `MenuLayoutCodecTest`, `BackupFlowTest`).
- 17-angeheftete-verknuepfungen: 8.3 nach der damaligen Schwelle 8.5 durchgefallen, nach der Schwelle 7 bestanden; R1 und
  R2 trotzdem behoben. R3 offen als Frage an den Auftraggeber (kurzer Name auf der Startseite nicht sichtbar,
  `docs/plan.md`, „Offene Punkte“). R4 teilweise offen (Mischregel als `ShortcutPins.readGroup`/`merge` in `core`
  getestet, `ShortcutPinsTest`; Übergang alt/neu von `HomeStore` in `app/src/test`, `HomeStoreCodecTest`; `place`,
  `pinLater`, `unpinLater`, `acceptLater` und `startPinRequest` im `LauncherViewModel` bleiben ohne Tests, wie 01 R7). R1
  (gefälschte Anfragen: Übergabe an `MainActivity` nur prozessintern per Marke, `core.Handoff` mit `HandoffTest`; jedes
  Lesen der Anfrage abgefangen; abgelegt nur, was das System nach dem Annehmen als angeheftet meldet; Doku und
  Manifest-Kommentar richtiggestellt), R2 (Annehmen auf `pinWork`, nacheinander mit dem An- und Abheften) und R5
  (`ShortcutPins` in eigener Datei) sind behoben. Die Review-Tests (`HomeSlotsJsonReviewTest`) gingen mit dem Worktree
  verloren. Anheften, Annehmen und die Anfrage einer anderen App sind nur am Code geprüft, ohne Gerät.
- 18-ordner: 7.95, nach der Schwelle 7 bestanden; R1 und R2 (Funktionsrisiko) trotzdem behoben. R1 (ein neuer Ordner der
  Startseite, der die einzige App eines anderen Ordners nimmt, verschwand sofort wieder und sein Platz zeigte ins Leere:
  jetzt ändern alle Übergänge Plätze und Ordner in einem Zug, `core.HomeLayout`, die Regel stellt `settled` her), R2
  („kurz halten“ wird auch scharf, wenn erst ein Ereignis den Ablauf der Haltezeit zeigt: `core.HoldTimer`, eine
  Warte-Schleife `awaitHolding` statt drei Kopien), R4 (Doku: ein Ordner verschwindet von der Startseite nur durch
  „Auflösen“ oder Leeren) und R6 (a: nach dem Einspielen einer Sicherung gleicht `settleHome` Plätze und Ordner ab, auch
  ohne lesbaren Abschnitt `folders`; b: Ordner-Platz mit lauter fehlenden Apps nimmt Apps weiter an, bewusst und
  dokumentiert) sind behoben. R3 teilweise offen (die Übergänge sind reine Funktionen in `core` mit Tests,
  `HomeLayoutTest`; `FolderChoice.of` und die Verdrahtung im `LauncherViewModel`, `editHome`/`commitHome`, bleiben ohne
  Tests, wie 01 R7). R5 offen (Umordnen im Ordner nur durch Ziehen, ohne Aktionen der Bedienungshilfen; das Raster scrollt
  beim Ziehen nicht mit). Die Review-Tests stehen in `core/src/test` (`FoldersReviewTest`, auf `HomeLayout` und
  `HoldTimer` umgestellt, dieselben Aussagen, alle grün). Gesten, Haptik und TalkBack sind nur am Code geprüft, ohne
  Gerät; Prüfpunkte in `docs/architecture.md` („Ordner“).
- 21-unschaerfe-ohne-system: R1 (die Kopie wird auch geprüft, wenn eine andere App das Hintergrundbild tauscht, während
  Atrium zu sehen ist: `OnColorsChangedListener` von `onStart` bis `onStop`), R2 (Hinweis bei Unschärfe 0 ohne
  Versprechen, `WallpaperHint.OFF_OWN`/`OFF_CHOOSE`), R3 (Auswahl der Kopie als `WallpaperCopyFile.select` in `core` mit
  Tests in `OwnWallpaperBlurTest`; ohne Nummer vom System geht die Kopie im Speicher vor) und R4 (`setBitmap` mit
  `allowBackup = false`, wie die Doku sagt) sind behoben. Offen bleiben die Prüfpunkte 8–14 am Gerät in
  `docs/architecture.md` („Hintergrund des App-Menüs“), darunter ob One UI eine Nummer des Hintergrundbilds und neue
  Farben meldet. Die Review-Tests stehen in `core/src/test` (`OwnWallpaperReviewTest`, der Test zu R2 prüft jetzt den
  Hinweis ohne Versprechen).
- 22-lucide-symbole: R1 (Vergleichsformen der Suche erst bei der ersten Suche, Speicherbedarf in der Doku), R2 (veraltete
  KDocs), R3 (Modultabelle), R4 (Prüfskript `tools/lucide/check_conversion.py` mit `geomcheck_lib.py` übernommen,
  Aufruf in `docs/architecture.md`, „Lucide“; läuft nicht in Gradle, `polygon` kommt in 1.91.0 nicht vor und bleibt nur
  am Code geprüft) und R6 (`newline="\n"`, unbenutzter Parameter) sind behoben. Offen: R5 (Aliasnamen kommen nicht mit;
  nach einem Update von Lucide verliert ein umbenanntes Symbol still seinen Verweis, dokumentiert) und R7 (Prüfpunkt am
  Gerät wie 12 R4: Lucide-Symbole aus 48-dp-Bitmaps verkleinert). `LucideIcons.render`, die Reiterwahl und der
  Lucide-Weg in `AppIcons` bleiben ohne Tests, wie 01 R7. Die Review-Tests stehen in `core/src/test` (`LucideReviewTest`).
- 23-termin-url: R1 (Grenze dokumentiert: Hosts mit Umlauten (IDN) oder Unterstrich gelten nicht als URL, Tippen öffnet
  dann den Termin), R3 (Modultabelle), R4 (Prüfpunkte am Gerät in `docs/architecture.md`, „Kalender“, mit dem Hinweis zu
  Ausnahmen einer Serie) und R5 (`ORDER BY _ID` für „die erste gültige“, Grenze der Abfrage dokumentiert) sind behoben.
  R2 offen (die Zuordnung der Zeilen in `CalendarReader.urls` ist nur am Code geprüft, wie 01 R7). Die Review-Tests
  stehen in `core/src/test` (`EventUrlReviewTest`). Ob die URL eines echten Abos ankommt, ist nur am Gerät zu prüfen.
- 24-design-latinum-glas: 7.98, nach der Schwelle 7 bestanden. R1 (Menüeintrag kürzte den Text auf die halbe
  Restbreite), R2 (Name im KDoc), R3 (`docs/architecture.md`), R4 (Reiter `AtriumTabs` und Haken-Zeile in der Doku,
  Nachtrag in der Schritt-Datei), R5, R6 (Tippfläche 48 der 40er-Knöpfe), R8, R9 und R10 (`CHANGELOG.md`) sind behoben.
  Offen: R7 (keine Tests für die neuen Bausteine in `ui/Components.kt`, etwa `pageVeil` und die Messung von
  `AtriumMenuItem`; bräuchte Compose-UI-Tests, wie 01 R7).
