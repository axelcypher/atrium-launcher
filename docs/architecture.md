# Architektur

Atrium ist eine einzige Android-App mit einer Activity. Alles, was sich ohne Gerät prüfen lässt,
liegt im Modul `core` (reines Kotlin, JVM-Tests); `app` verbindet es mit Android und zeichnet die
Oberfläche mit Jetpack Compose.

| Modul | Paket | Inhalt |
| --- | --- | --- |
| `core` | `de.axelcypher.atrium.core` | `AppKey`, `AppEntry` (App ohne Android-Typen) mit `ProfileKind`, `AppSearch` (Sortierung und Suche), `Areas` (Bereiche, Zuordnungen, versteckte Apps, Abschnitte des Menüs), `AreaIcon` (Symbol eines Bereichs oder eigenes Symbol einer App, nur ein Verweis), `AreasJson` (Speicherform), `AppOverrides` (eigene Namen und Symbole der Apps, gezeigte App-Liste), `AppOverridesJson` (Speicherform), `RowDrag` (Ziehen einer Zeile in den Einstellungen, Mitscrollen am Rand), `MenuContent` (Inhalt des App-Menüs), `MenuLayout`, `OpenAreas`, `RailSelection` (Layouts und ihr Zustand), `MenuBackdrop` (Unschärfe und Abdunklung), `BackdropWay`, `WallpaperHint`, `WallpaperCopyFile` mit `CopyChoice`, `WallpaperCrop` mit `PixelRect` und `PixelSize`, `GaussBlur` (Unschärfe ohne System-Blur), `GestureSettings`, `GestureRoute` mit `HomeGesture` und `GestureWay`, `HomeSwipe` (Gesten der Startseite), `AlphabetIndex` (Abschnitte und Leiste von A–Z), `Monogram` (Kürzel), `IconPackFilter` (Zuordnung aus `appfilter.xml`), `IconChoice` (Symbol-Auswahl: Liste der Zeichnungen und Suche), `LucideCatalog`, `LucideSymbol` (Lucide-Symbole und ihre Suche), `GlyphFit` (Lage weißer Symbole), `HiraganaClock` (Datum und Uhrzeit in Hiragana, `HiraganaTime`), `HomeSlot`, `HomeItem`, `HomeSlots`, `HomeApps` (Plätze der Startseite), `HomeSlotsJson` (Speicherform), `ShortcutPins` (angeheftete Verknüpfungen, Lesen mit dem Speicher zusammenführen), `Handoff` (Übergabe einer Anfrage im Prozess), `HomeDrag`, `AppDrag`, `DropHover`, `HoldTimer` mit `HoldStep` (Haltezeit für „kurz halten“), `PendingMove`, `PendingPlace`, `PendingClear` (Ziehen und Ablegen), `Folders`, `AppFolder`, `MenuItem` (Ordner), `FoldersJson` (Speicherform), `HomeLayout` mit `HomeLayoutEdit` (Übergänge zwischen Plätzen und Ordnern), `ShortcutOrder` (Verknüpfungen im Popup), `PopupPlacement` (Lage des Popups), `AppRemoval` (deinstallierbar), `Agenda`, `AgendaEntry`, `AgendaLists` (Kalender-Listen), `AgendaOptions` (Zeitraum und Höchstzahlen), `DeviceCalendar`, `CalendarChoice` (Auswahl der Kalender), `EventUrl` (geprüfte URL eines Termins), `AgendaPlacement` (Lage der Listen), `NotificationInfo`, `NotificationDots` (Benachrichtigungspunkte), `PlayerSession`, `MusicCard` (Musik-Karte), `GitHubRelease`, `UpdateAssetName`, `UpdateSelector`, `UpdateClient`, `UpdateSchedule`, `UpdateStatus` (Auto-Update), `Backup`, `BackupSection`, `BackupPart`, `BackupRead`, `BackupInfo`, `BackupError` (Sicherung als Datei), `StoredValues` (Werte eines Stores als Abschnitt der Sicherung) |
| `app` | `de.axelcypher.atrium` | `MainActivity`, `LauncherViewModel`, `apps.InstalledApps` (mit `apps.applyOverrides`), `apps.AppOverrideStore`, `apps.AppShortcuts` (Verknüpfungen), `apps.HomeTile` (Inhalt eines Platzes), `PinShortcutActivity` (Anfragen anderer Apps), `areas.AreaStore`, `settings.MenuLayoutStore`, `settings.MenuBackdropStore`, `wallpaper.OwnWallpaper` (in Atrium gewähltes Hintergrundbild und seine Kopie), `settings.GestureStore`, `settings.HomeStore`, `folders.FolderStore`, `folders.FolderView` (offener Ordner und seine Dialoge), `gestures.GestureService`, `gestures.GestureBridge` mit `gestures.GlobalActions`, `gestures.NotificationPanel`, `settings.CalendarSettingsStore`, `clock.ClockSource`, `calendar.CalendarReader`, `calendar.CalendarSource`, `notifications.NotificationService`, `notifications.NotificationHub`, `notifications.NotificationAccess`, `media.MediaSource`, `media.NowPlaying`, `icons.IconPacks`, `icons.AppIcons`, `icons.LucideIcons` (Lucide-Symbole zeichnen), `update.AtriumUpdates`, `update.ApkVerifier`, `update.ApkInstaller`, `update.InstallResultReceiver`, `icons.AreaIconTarget` (Symbol eines Bereichs oder eigenes Symbol einer App, aufgelöst), `backup.Backups`, `backup.BackupEntry`, `backup.BackupFiles` (Sicherung), `ui.*` (darin `ui.Theme` (Farben `AtriumColors`, Maße `AtriumSize` und Schriftgrößen `AtriumType`, Schritt 24), `ui.Components` (in `ui/Components.kt`, Schritt 24: gemeinsame Bausteine `AtriumDialog`, `AtriumDialogSurface`, `DialogText`, `AtriumButton`, `AtriumMenu`, `AtriumMenuItem`, `MenuDivider`, `MenuChevron`, `MenuCheck`, `LineIcon`, `PageTitle`, `SectionHeader`, `AtriumSwitch`, `AtriumTabs` und `pageVeil`; alle Dialoge laufen über `AtriumDialog`), `ui.HomeScreen`, `ui.HomeAgenda`, `ui.AppPicker`, `ui.NowPlayingCard`, `ui.SettingsPage`, `ui.AreaSettings` (Abschnitt „Bereiche“), `ui.AreaEditing` (Menü und Dialoge eines Bereichs), `ui.AppEditing` (Dialog „App umbenennen“), `ui.IconPicker` (Symbol-Auswahl), `ui.Gestures`, `ui.GestureHintDialog` (in `ui/GestureSection.kt`: Abschnitt „Gesten“ und Hinweis), `ui.AppPopup` (Popup einer App), `ui.LicenseDialog` (in `ui/LicenseSection.kt`: „Lizenzen“), `ui.Folders` (Ordner-Symbol, offener Ordner, Menü und Dialoge eines Ordners), `ui.SlotDrag` (Ziehen) und `ui.Backdrop` und `ui.BackupPrompt` (in `ui/BackupSection.kt`: Abschnitt „Sicherung“ und Dialog)) |

## Startbildschirm

- `MainActivity` trägt die Kategorien HOME und DEFAULT (wählbar als Startbildschirm) und LAUNCHER
  (aus einem anderen Launcher startbar). `singleTask`, `stateNotNeeded`, `clearTaskOnLaunch` wie bei
  anderen Launchern. Das Fenster ist durchsichtig und zeigt das Hintergrundbild des Systems
  (`Theme.Atrium`, `windowShowWallpaper`); seit Schritt 15 gilt es als durchscheinend (`windowIsTranslucent`, für die
  Unschärfe, Abschnitt „Hintergrund des App-Menüs“).
- Zurück auf dem leeren Startbildschirm tut nichts (eigener Callback am Dispatcher); offene Menüs
  schließen über `BackHandler` in `LauncherScreen`, die Vorrang haben.
- Die Home-Taste bei schon sichtbarem Atrium kommt als `onNewIntent` mit Kategorie HOME an und
  schließt alle Menüs (`LauncherViewModel.goHome`).
- Zustand (App-Liste, Bereiche, Layout des App-Menüs, Suchtext, Plätze, Uhrzeit und Termine der Startseite,
  Einstellungen der Kalender-Listen, Benachrichtigungspunkte, Musik-Karte, offene Menüs) liegt im `LauncherViewModel`, die
  Oberfläche bekommt ihn als `LauncherState` und meldet alles über `LauncherActions` zurück. Der Suchtext ist
  Compose-Zustand (`mutableStateOf`), nicht Flow: Ein Textfeld mit asynchron nachgeliefertem Wert
  verliert beim schnellen Tippen Zeichen. Der Inhalt des Menüs (`menu`, `MenuContent`: ohne Suche
  Abschnitte je Layout, mit Suche Treffer) rechnet im Hintergrund und darf dem Text kurz nachlaufen; Enter
  rechnet deshalb den besten Treffer frisch (`bestMatch`).
- Die Suche wird geleert, wenn das App-Menü ganz ausgeblendet ist (`onDispose`), nicht schon beim
  Schließen; sonst spränge die Liste während der Ausblend-Animation.
- Gesten der Startseite (Schritt 19) stehen im Abschnitt „Gesten“; `goHome` schließt auch ihren Hinweis.

## Startseite

Entwurf A (Maße in docs/design.md, „Startseite“): `ui.HomeScreen` zeigt rechts oben Datum und Uhrzeit in Hiragana,
links oben drei Schnellzugriffe und unten das Dock mit zwei Reihen zu fünf Plätzen. Zwischen Uhrzeit und Dock stehen
links die Kalender-Listen (`ui.HomeAgenda`, Abschnitt „Kalender“).

- **Hiragana** (`HiraganaClock` in `core`): macht aus einem `LocalDateTime` ein `HiraganaTime` mit Wochentag, Tag als
  Zahl, Monat, Stunde und Minuten. Die Stunde zählt im 12-Stunden-Takt ab 0 mit ごぜん (0–11 Uhr) oder ごご davor
  (0:30 ごぜんれいじ, 12:05 ごごれいじ), die Minuten aus Zehnern und Einern (16 じゅうろっぷん, 40 よんじゅっぷん), zur
  vollen Stunde ちょうど. Die Uhrzeit steht in zwei senkrechten Spalten (links Stunde, rechts Minuten), ein Zeichen je
  Zeile; alle Zeichen liegen im Basisbereich von Unicode (Test in `core`), ein `Char` ist also ein Zeichen.
  Bedienungshilfen lesen Datum und Uhrzeit in der Gerätesprache vor (ICU-Skelette `EEEEdMMMM` und `Hm` bzw. `hm` nach
  der 24-Stunden-Einstellung, die `refreshClock` mit der Uhr liest, damit ein Umstellen sofort gilt), nicht die Hiragana.
- **Uhr** (`clock.ClockSource`): meldet sich in `MainActivity.onStart` für `ACTION_TIME_TICK`, `ACTION_TIME_CHANGED`,
  `ACTION_TIMEZONE_CHANGED` und `ACTION_DATE_CHANGED` an (nur für das System sichtbar) und in `onStop` wieder ab; ist
  Atrium nicht zu sehen, weckt die Uhr nichts. `onStart` (nach dem Anmelden) und jede Meldung rufen
  `LauncherViewModel.refreshClock`: Es liest Uhrzeit und Zeitzone frisch vom System (`LocalDateTime.now`, auf die
  Minute, nichts zwischengespeichert) und setzt den Tag der Kalendersymbole (Abschnitt „Symbole“). Bei
  `ACTION_TIMEZONE_CHANGED` gilt die Zone aus dem Broadcast (`EXTRA_TIMEZONE`): Die Standard-Zone des Prozesses setzt
  das System unabhängig davon zurück, sie kann beim Eintreffen noch die alte sein.
- **Plätze** (`HomeSlot`, `HomeSlots` in `core`): drei Schnellzugriffe und zehn Dock-Plätze (Reihe 1 von links nach
  rechts, dann Reihe 2), je ein `HomeItem` oder leer, unveränderlich. `HomeItem` (Schritt 17) ist versiegelt:
  `App(AppKey)` oder `Shortcut(packageName, id, userSerial)` (angeheftete Verknüpfung, Profil als Seriennummer wie im
  `AppKey`; `toString` ohne die Kennung, sie kann persönlich sein) oder seit Schritt 18 `Folder(id)` (Verweis auf einen
  Ordner der Startseite, Abschnitt „Ordner“); `set`, `clear`, `move` und `resolve` gelten für jede Art. Plätze außerhalb des Bereichs werfen nicht und
  ändern nichts. `resolve` löst auf (`HomeApps`, im ViewModel gegen App-Liste und angeheftete Verknüpfungen): Fehlt der
  Inhalt eines Platzes (App deinstalliert, Profil entfernt, Verknüpfung entfernt oder deaktiviert), sieht er leer aus,
  bleibt aber belegt; kommt er zurück, steht er wieder da. Dasselbe darf auf mehreren Plätzen liegen; eine später
  versteckte App bleibt auf ihrem Platz. `move(from, to)` (Schritt 12) verschiebt den Inhalt von `from` nach `to`, ist
  `to` belegt, tauschen beide (auch mit etwas, das gerade fehlt); ein leerer
  `from`, `from == to` und Plätze außerhalb des Bereichs ändern nichts. `HomeSlot.previous`/`next` sind die Nachbarn in
  der Reihenfolge von `ALL` (Schnellzugriffe 1–3, dann Dock 1–10). Abgelegt wird mit `set` (ein belegter Platz wird
  ersetzt); `HomeApps.placed` zeigt eine Ablage vorab (Schritt 16, Punkt „Ziehen“).
- **Speicher** (`settings.HomeStore`, Form in `core.HomeSlotsJson`, dort getestet): SharedPreferences `home`, seit
  Schritt 17 ein JSON-Text mit Fassung unter `slots`:

  ```json
  {"version":1,"slots":{"shortcut_0":{"app":"paket/klasse#0"},"dock_2":{"package":"paket","shortcut":"kennung","user":0},"dock_5":{"folder":"kennung"}}}
  ```

  Je belegtem Platz (`shortcut_0` … `shortcut_2`, `dock_0` … `dock_9`; ein leerer fehlt) eine App als Textform ihres
  `AppKey` unter `app`, eine Verknüpfung mit `package`, `shortcut` (Kennung) und `user` (Seriennummer des Profils) oder
  seit Schritt 18 ein Ordner mit seiner Kennung unter `folder` (Inhalt im Store der Ordner). Gespeichert wird nur dieser
  Verweis, nie Name oder Symbol einer Verknüpfung. Die Fassung bleibt mit den Ordnern 1 (Entscheidung wie bei den
  Symbolen der Bereiche in Schritt 14): Die Erweiterung ist rein additiv, alte Daten lesen sich unverändert, und eine
  ältere Version liest einen Platz mit Ordner als kaputt (leer) und alle anderen wie bisher; eine neue Nummer ließe sie
  alle Plätze leer zeigen. Lesen wirft nie: Unbekannte Felder und Plätze zählen nicht, ein kaputter Platz (kein Objekt,
  kaputter Schlüssel oder kaputte Kennung, mehr als eine Art oder keine, `user` kein Wert ab 0) bleibt allein leer. Ist `slots` als Ganzes unlesbar (kein JSON-Objekt, andere Fassung, anderer Typ), sind alle
  Plätze leer und der Text bleibt unter `slots_unreadable` liegen. Fehlt `slots`, liest `HomeStore` die alte Form bis
  Schritt 16 unverändert (`HomeSlotsJson.decodeLegacy`: je Platz die Textform eines `AppKey` unter seinem Namen,
  unlesbare Werte leer); das erste Schreiben ersetzt sie (`write` schreibt `slots` und entfernt die alten Einträge in
  einem `apply`). Für die Sicherung (Schritt 13): `HomeSlotsJson.encode(slots)` liefert den gespeicherten Text,
  `HomeSlotsJson.decode(text)` nimmt ihn an (`null`, wenn er unlesbar ist), `HomeStore.read`/`write` lesen und
  schreiben `HomeSlots`; Verknüpfungen aus einer Sicherung heftet das ViewModel beim Einspielen an (Abschnitt
  „Sicherung“, Punkt „Abschnitte“). Gelesen wird beim Start im Hintergrund, geschrieben auf dem Main-Thread mit `apply` (wie `MenuLayoutStore`), bei
  jeder Änderung alle Plätze. Bis gelesen ist, ändert das ViewModel keinen Platz; bis Plätze, App-Liste und
  angeheftete Verknüpfungen zum ersten Mal geladen sind (`home` ist `null`), zeigt die Startseite keine Plätze, damit
  nach einem Kaltstart nicht kurz das „+“ leerer Plätze erscheint. Von der System-Sicherung ausgenommen
  (`data_extraction_rules.xml`); Sichern als Datei über `HomeStore.BACKUP` (Abschnitt „Sicherung“), Lesen der Werte
  (alte und neue Form) in `HomeStore.decode`.
- **Verknüpfungen** (Schritt 17; `apps.AppShortcuts`, `LauncherViewModel`): Eine Verknüpfung liegt auf einem Platz, solange
  Atrium sie angeheftet hält (`LauncherApps.pinShortcuts`). Sie kommt aus dem Popup einer App (Punkt „Ziehen“ und
  Abschnitt „App-Menü“) oder aus der Anfrage einer anderen App (Punkt „Anfragen anderer Apps“). Aus dem Popup heftet
  das ViewModel sie im Hintergrund selbst an; `pinShortcuts` ersetzt alle angehefteten Kennungen des Pakets, deshalb
  liest `AppShortcuts.pin` die schon angehefteten (`FLAG_MATCH_PINNED`) und gibt sie mit (`core.ShortcutPins`).
  Unbekannte Pakete und Kennungen übergeht das System ohne Fehler, deshalb liest `pin` danach nach, ob sie angeheftet
  und aktiv ist (Code-Review). Lehnt das System ab oder ist sie danach nicht angeheftet, wird jeder Platz mit ihr wieder leer und ein Toast meldet „Die Verknüpfung lässt sich gerade nicht auf
  die Startseite legen“ (`notices`, von `MainActivity` gezeigt, solange sie zu sehen ist). Liegt eine Verknüpfung nach
  einer Änderung auf keinem Platz mehr (`HomeSlots.droppedShortcuts`: „Vom Platz entfernen“, ersetzt; Verschieben und
  Tauschen verlieren keine), heftet `AppShortcuts.unpin` sie ab, die übrigen Kennungen des Pakets bleiben; liegt sie
  bis dahin wieder auf einem Platz, bleibt sie. An- und Abheften, das Annehmen von Anfragen anderer Apps und das Lesen
  laufen nacheinander auf einem eigenen Hintergrund-Dispatcher (`pinWork`, `limitedParallelism(1)`), so überholt nichts
  das andere, und kein `pinShortcuts` verliert eine eben angenommene Verknüpfung (Review 17 R2). Gelesen werden die Verknüpfungen
  der Plätze je Paket und Profil mit `FLAG_MATCH_PINNED` und ihren Kennungen, nur aktive (eine deaktivierte oder
  entfernte zeigt ihr Platz leer), mit Namen (kurzer, sonst langer, sonst „(Ohne Namen)“) und weißem Symbol in 48 dp
  (`AppIcons.whiteIcon`, Stufen 2–3 aus „Symbole“); Name und Symbol liegen nur im Speicher. Neu gelesen wird, wenn sich
  die Verknüpfungen der Plätze ändern, nach jedem Laden der App-Liste, bei `LauncherApps.Callback.onShortcutsChanged`
  (`AppShortcuts.watch`) und in jedem `onStart` (`refreshShortcuts`); ein Symbol wird nur neu geladen, wenn sich die
  Verknüpfung geändert hat (`lastChangedTimestamp`). Lässt sich ein Paket gerade nicht lesen (Profil pausiert oder
  gesperrt, Atrium nicht Standard-Startbildschirm), bleibt, was zuletzt gelesen war; eine eben gelegte, noch nicht
  angeheftete Verknüpfung bleibt bis zum nächsten Lesen (beide Regeln als `ShortcutPins.readGroup` und
  `ShortcutPins.merge` in `core`, dort getestet). Ist Atrium nicht Standard-Startbildschirm, gibt es keine
  angehefteten Verknüpfungen zu lesen und ihre Plätze sehen leer aus; Anfragen anderer Apps kommen dann gar nicht an.
  Profil und Pause einer Verknüpfung (Hinweis „Arbeit“/„Klon“, gedämpft) gelten wie bei den Apps ihres Profils.
  Tippen startet sie (`AppShortcuts.start`, `startShortcut` mit den Grenzen des Knopfs); geht das nicht, kommt „Die
  Verknüpfung lässt sich gerade nicht öffnen“. Langes Drücken öffnet ihr Popup mit dem Namen als Titel und nur „Vom
  Platz entfernen“ und hebt sie an wie eine App (Punkt „Ziehen“). Was ein Platz zeigt, ist ein `apps.HomeTile`
  (versiegelt: `App` oder `Shortcut` mit Profil und Pause), auch für das, was gezogen oder abgelegt wird.
- **Anfragen anderer Apps** (Schritt 17, `PinShortcutActivity`): Android schickt `ACTION_CONFIRM_PIN_SHORTCUT` nur an den
  Standard-Startbildschirm und startet die Activity in neuer, geleerter Aufgabe (`FLAG_ACTIVITY_CLEAR_TASK`). Deshalb ist
  es ein unsichtbares Sprungbrett (`Theme.NoDisplay`, eigene Aufgabe mit leerer `taskAffinity`, nicht in den letzten
  Apps): Es liest die Anfrage (`AppShortcuts.pinRequest` über `LauncherApps.getPinItemRequest`; nur
  `REQUEST_TYPE_SHORTCUT`, gültig, mit `ShortcutInfo`, Widgets nicht; die Verknüpfung wird einmal gelesen, jeder Fehler
  ergibt keine Anfrage), legt sie im Prozess ab (`core.Handoff`) und reicht an `MainActivity` nur eine zufällige Marke
  mit eigener Aktion weiter (`onCreate` bzw. `onNewIntent`), dann schließt es. `MainActivity` holt die Anfrage mit der
  Marke genau einmal ab (`PinShortcutActivity.take`); ein Intent ohne passende Marke bewirkt nichts (Review 17 R1). Endet
  der Prozess dazwischen, verfällt die Anfrage. `LauncherViewModel.startPinRequest` liest Name und Symbol der Anfrage im
  Hintergrund (wie oben), schließt alles und lässt einen Platz wählen (Punkt „Platz wählen“). Tippen auf einen Platz
  nimmt an (`AppShortcuts.accept` auf `pinWork`, nacheinander mit dem An- und Abheften; Android heftet sie für Atrium
  an) und liest danach beim System nach, ob sie wirklich angeheftet ist (`FLAG_MATCH_PINNED`). Erst dann liegt sie auf
  dem Platz, mit Name und Symbol vom System (ohne Vorschau, wenige Millisekunden später); lehnt das System ab oder ist
  sie danach nicht angeheftet, bleibt der Platz unverändert und der Toast erscheint. Zurück und alles andere, was das
  Platz-Wählen beendet, lehnt ab: Die Anfrage verfällt.
- **Bedienung:** Tippen auf einen belegten Platz startet die App (mit den Grenzen des Knopfs für die Animation), auf
  einen Ordner öffnet es ihn (Abschnitt „Ordner“), auf einen leeren tut es nichts. Langes Drücken öffnet das Popup des Platzes (`slotMenu`, Schritt 16; dasselbe Popup wie
  im App-Menü, dort beschrieben, an der Lage des Knopfs aus `SlotDragState`), auf einem belegten Platz zugleich mit dem
  Anheben (Punkt „Ziehen“). Mit App zeigt es ihre Verknüpfungen, „App-Info“, „Vom Platz entfernen“ und
  „Deinstallieren“ (`AppActions` mit dem Platz); ein leerer Platz oder einer, dessen App fehlt, zeigt „App wählen …“ und,
  wenn er belegt ist, „Vom Platz entfernen“ (früher „Leeren“). Ein belegter Platz bekommt eine andere App über „Vom
  Platz entfernen“ und „App wählen …“ oder über „Auf die Startseite“ im App-Menü. „App wählen …“ öffnet die
  Auswahl-Liste `ui.AppPicker` (`pickerSlot`): Suchfeld mit eigenem Suchtext (`pickerQuery`, Compose-Zustand wie die
  Suche des App-Menüs), darunter `MenuContent.results` (ohne versteckte Apps, ohne Suche alphabetisch), im
  Hintergrund gerechnet. Tippen auf eine App belegt den Platz und schließt die Liste, Enter nimmt den besten Treffer
  (frisch gerechnet wie `bestMatch`). Zurück, Home-Taste (`goHome`) und Ziehen am Listenanfang schließen Menü und
  Liste ohne Änderung. Jedes Öffnen der Liste beginnt ohne Suchtext, auch während die vorige noch ausblendet.
- **Platz wählen** (Schritt 16, „Auf die Startseite“ im App-Menü; seit Schritt 17 auch für eine Verknüpfung aus dem
  Popup, Aktion der Bedienungshilfen, und für Anfragen anderer Apps): `LauncherViewModel.startPlacing` schließt Popups
  und App-Menü und setzt `placing` (ein `HomeTile`). Die Startseite hebt dann alle 13 Plätze hervor, zeigt in der Mitte
  „Platz wählen“, bei einer Verknüpfung darüber ihr Symbol und ihren Namen (Bedienungshilfen lesen es beim Erscheinen
  vor), und nimmt an jedem Platz nur das Tippen an („Hier ablegen“): `place` legt ab, ein belegter Platz wird ersetzt. Zurück, die Home-Taste und Wischen nach oben brechen ab
  (`goHome` bzw. `openMenu` leeren `placing`), ebenso jede Berührung, die sonst etwas öffnete (`HomeDragActions` ruft
  statt Startmenü, Uhr, Termin oder „Kalender freigeben“ `goHome`). Solange gewählt wird, öffnet kein Platz sein Popup.
- **Gesten:** `HomeSurface` erkennt Wischen nach oben überall, auch über Dock und Schnellzugriffen (die Plätze
  verbrauchen das Ziehen nicht, solange kein Symbol angehoben ist), und langes Drücken außerhalb der Plätze (Startmenü);
  seit Schritt 19 ebenso Wischen nach unten und Doppeltippen (Abschnitt „Gesten“).
  Ein Platz nimmt sein langes Drücken selbst; zusätzlich öffnet `openHomeMenu` nichts, solange das Menü eines Platzes
  offen ist. Der Griff aus Schritt 01 entfällt (Entwurf A hat keinen). Die Aktion „Apps öffnen“ für Bedienungshilfen
  gibt `HomeSurface` an Datum und Uhrzeit und an jeden Platz weiter: Die Fläche selbst hat keinen Text, Bedienungshilfen
  erreichten sie nicht. Ein leerer Platz bietet Bedienungshilfen nur das lange Drücken an („App wählen …“), kein
  wirkungsloses Tippen.
- **Ziehen** (Schritt 12; Entscheidung in `core.HomeDrag`, dort getestet; Oberfläche `ui/SlotDrag.kt`): Ein belegter
  Platz, dessen App es gibt, hat `clickable` für das Tippen und dahinter `slotDrag` (bekommt die Berührung also vor dem
  `clickable`). `slotDrag` wartet die Zeit für langes Drücken ab, ohne etwas zu verbrauchen: Loslassen bleibt ein
  Tippen, Wischen nach oben bleibt bei `HomeSurface` (die dann verbraucht, das lange Drücken entfällt). Danach hebt es
  das Symbol an (Haptik `LongPress`) und verbraucht jede Bewegung und das Loslassen: Das `clickable` startet die App
  nicht, `HomeSurface` öffnet weder App-Menü noch Startmenü. Seit Schritt 16 öffnet das lange Drücken zugleich das
  Popup des Platzes (vor dem Anheben, solange `HomeDragActions` es noch annimmt). Bleibt der Finger unter der
  Touch-Schwelle (`ViewConfiguration.touchSlop`, gemessen ab der Stelle des langen Drückens), bleibt es nach dem
  Loslassen offen; darüber schließt es (`closeSlotMenu`) und es wird gezogen, bis zum Loslassen, auch wenn der Finger
  zurückkehrt. Loslassen über einem anderen Platz ruft
  `LauncherViewModel.moveSlot` (`HomeSlots.move`), über dem eigenen Platz oder außerhalb aller Knöpfe nichts; ein vom
  System abgebrochenes Ziehen (Loslassen kommt verbraucht an) ändert nichts. Ziele sind die Knöpfe aller 13 Plätze
  (`SlotDragState`: Lage je Platz in der Wurzel, aus `onGloballyPositioned`). Das angehobene Symbol zeichnet
  `HomeScreen` über allem (`LiftedIcon`, gleich groß, folgt dem Finger um dessen Versatz; die Lage liest erst das
  Setzen), der eigene Platz bleibt so lange leer, der Platz unter dem Finger ist hervorgehoben (auch der eigene).
  `SlotDragState` lebt in `LauncherScreen`. Fläche und Startseite bekommen die Aktionen dort nur über
  `HomeDragActions` (`ui/SlotDrag.kt`): Solange gezogen wird, nehmen sie nichts an, was eine Berührung auslöst
  (`openMenu`, `openHomeMenu`, `openSlotMenu`, `launch`, `openEvent`, `openClock`, `allowCalendar`, `moveSlot`). So
  öffnet auch ein zweiter Finger weder App-Menü noch Startmenü, über Uhrzeit, Terminzeilen und „Kalender freigeben“
  ebenso wenig wie über die Fläche, und startet weder App noch Termin noch Uhr; ein zweites langes Drücken auf einen
  Platz bewirkt nichts (auch kein Tippen). Das Ziehen beendet sich deshalb vor seiner Folge (Verschieben). Nach dem Verschieben zeigen die Plätze die neue Belegung sofort: `home` kommt über
  `combine(…).flowOn(Dispatchers.Default)` erst einen Wechsel der Threads später an, bis dahin spränge das Symbol kurz
  zurück. `HomeDragActions.moveSlot` merkt die Verschiebung deshalb in `SlotDragState` (`core.PendingMove`, dort
  getestet), und `LauncherScreen` zeigt den Stand, auf dem verschoben wurde, schon verschoben (`HomeApps.moved`, gleich
  dem neu aufgelösten Stand); jeder neue Stand aus dem ViewModel ersetzt die Vorschau (verglichen wird die Instanz, so
  bekommt ein späterer, gleicher Stand die Verschiebung nicht ein zweites Mal). Das gilt auch für die Aktionen der
  Bedienungshilfen. Bedienungshilfen bekommen an einem belegten Platz „Nach vorn verschieben“ und „Nach hinten verschieben“
  (Tausch mit `HomeSlot.previous` bzw. `next`, am ersten bzw. letzten Platz fehlt die Aktion); das lange Drücken
  („Platz ändern“) öffnet das Popup.
  Ebenso zieht `SlotDragState` eine App aus dem App-Menü (Schritt 16, `incomingTile`/`incoming`, Abschnitt „App-Menü“)
  und seit Schritt 17 eine Verknüpfung aus einem Popup (App-Menü oder Platz; `tileHold` an ihrer Zeile): Ziele sind
  dieselben 13 Knöpfe, der Platz unter dem Finger ist hervorgehoben, das Gezogene zeichnet `IncomingIcon` (in
  `LauncherScreen` über allen Ebenen, so groß wie im Dock, mittig unter dem Finger). Eine Verknüpfung zieht aus dem
  offenen Popup: Es bleibt offen, weil ihre Zeile die Berührung weiter misst, ist aber unsichtbar und für
  Bedienungshilfen ausgeblendet, bis es zu ist, und eine Berührung daneben schließt es so lange nicht; das App-Menü
  blendet nur aus, wenn es offen ist. Abgelegt wird über `HomeDragActions.place`, das wie beim Verschieben die Ablage
  sofort zeigt (`core.PendingPlace`, `HomeApps.placed`, dort getestet), sobald das ViewModel sie angenommen hat; auch
  das Tippen beim Platz-Wählen geht diesen Weg. Tippen auf eine Verknüpfung (`startShortcut`) nimmt `HomeDragActions`
  wie `launch` nur ohne Ziehen und Platz-Wählen an.
  Ordner (Schritt 18, `HomeDrag.release` mit der Belegung, dort getestet): Eine App, die über einem Ordner losgelassen
  wird, wandert in ihn (`HomeDrop.IntoFolder`, `moveIntoFolder`; ihr Platz zeigt sofort leer, `core.PendingClear`, nur
  wenn das ViewModel annimmt: `moveIntoFolder` und `mergeIntoFolder` melden es wie `place`, sonst bliebe die Vorschau
  stehen, weil kein neuer Stand kommt). Steht
  der Finger mit einer App über einer anderen App `HomeDrag.FOLDER_HOLD_MILLIS` (500 ms) still (`core.HoldTimer` mit
  `DropHover`, dort getestet; eine Warte-Schleife `awaitHolding` in `ui/SlotDrag.kt` für alle drei Gesten wartet mit
  `withTimeoutOrNull` auf das nächste Ereignis und macht scharf, sobald die Haltezeit um ist, auch wenn das erst ein
  Ereignis zeigt, das vor dem Zeitgeber ankam, Review 18 R2), wird deren Platz „scharf“
  (`SlotDragState.armed`, Haptik, stärker hervorgehoben); Loslassen dort legt mit beiden einen Ordner „Ordner“ an
  (`HomeDrop.NewFolder`, `mergeIntoFolder`; die gehaltene App zuerst), ein anderer Platz nimmt die Schärfe zurück.
  Dasselbe gilt für eine App, die aus dem App-Menü oder aus einem offenen Ordner der Startseite kommt (`AppHold.canMerge`,
  `placeAsFolder`); auf einem Ordner abgelegt, wandert sie in ihn (`place`). Verknüpfungen und Ordner kommen nie in
  Ordner: Sie tauschen wie bisher, eine Verknüpfung wird über einem Ordner nicht abgelegt.
- **Uhr öffnen** (Schritt 12): Tippen auf die Uhrzeit ruft `LauncherActions.openClock`; `MainActivity` startet
  `AlarmClock.ACTION_SHOW_ALARMS` in eigener Aufgabe (`FLAG_ACTIVITY_NEW_TASK`, wie beim Termin), ohne App dafür (oder
  bei Ablehnung) kommt „Die Uhr lässt sich gerade nicht öffnen“. Dafür hat Atrium `SET_ALARM` (Abschnitt
  „Berechtigungen“); ein `<queries>`-Eintrag ist nicht nötig, `startActivity` braucht keine Paket-Sichtbarkeit. Die
  Uhrzeit nimmt mit `combinedClickable` (ohne Kräuseln) auch ihr langes Drücken selbst und öffnet das Startmenü, Wischen
  nach oben geht an `HomeSurface`. Für Bedienungshilfen bleibt sie stumm; das Datum trägt die Aktion „Uhr öffnen“.
- **Ebenen darüber:** App-Menü, versteckte Apps, Einstellungsseite und Auswahl-Liste nehmen auf ihrer ganzen Fläche jede
  Berührung an (`blockTouchesBelow` in `LauncherScreen`, ohne etwas zu verbrauchen); sonst reichten Teile ohne eigene
  Bedienung (Titel, Ränder, „Keine App gefunden“) ein Tippen an die Plätze darunter weiter. Das Startmenü hat dafür seine
  Abdunklung, das Popup einer App eine unsichtbare Fläche dahinter, die bei Berührung schließt. Solange eine Ebene oder
  ein Popup offen ist, ist die Startseite für Bedienungshilfen ausgeblendet (`covered`).
- **Symbole** wie im App-Menü (`iconLook`: derselbe Zwischenspeicher in 48 dp, kleiner gezeichnet), ohne Kachel, mit
  Schatten; im Dock 40 dp auf einem Platz von 52 dp, in den Schnellzugriffen 26 dp auf einem Knopf von 40 dp (Schritt 24;
  vorher Dock 44 dp auf 60 dp, Schnellzugriffe 32 dp); Apps eines pausierten Profils 40 % deckend, ohne
  zeichenbares Symbol das `Monogram`. Eine Verknüpfung (Schritt 17) zeigt ihr weißes Symbol (48 dp geladen) mit
  demselben Schatten, ohne Symbol das Kürzel ihres Namens, keinen Benachrichtigungspunkt; ihr Name steht wie bei den
  Apps nicht auf der Startseite, Bedienungshilfen lesen ihn vor.

## Gesten

Schritt 19 (wie in Nova): Auf der Startseite öffnet Wischen nach unten das Benachrichtigungsfeld, Doppeltippen auf eine
freie Stelle sperrt den Bildschirm. Beides ist in den Einstellungen abschaltbar, standardmäßig an.

- **Erkennung** (`HomeSurface` in `ui/LauncherScreen.kt`): Die Strecke zählt `core.HomeSwipe` (dort getestet): nach unten
  dieselbe Schwelle wie nach oben (64 dp), ebenso überall auf der Startseite, höchstens eine Richtung je Geste;
  ausgeschaltet zählt nach unten nicht. Doppeltippen erkennt `detectTapGestures` der Fläche (`onDoubleTap`, nur
  eingeschaltet). Es wirkt nur, wo nichts das Tippen selbst nimmt: Plätze, Uhrzeit, Terminzeilen und „Kalender
  freigeben“ verbrauchen den Druck, die Fläche wartet auf unverbrauchte. Das Datum hat keine Bedienung und zählt als
  freie Stelle. Die Fläche selbst hat kein Tippen, deshalb verzögert das Warten auf ein zweites Tippen nichts; langes
  Drücken öffnet weiter das Startmenü (auch als zweites Tippen). Die Ebenen darüber (App-Menü, Listen, Einstellungen,
  Startmenü, Hinweis) nehmen jede Berührung selbst: Dort gibt es keine Geste, auch nicht in Listen, die scrollen.
  Solange ein Symbol angehoben ist (Schritt 12, `SlotDragState.active`), wirkt keine Geste.
- **Wege** (`core.GestureRoute`, dort getestet; versucht in `MainActivity.runGesture`): Nach unten wischen versucht
  zuerst die Bedienungshilfe (nur wenn verbunden, `GLOBAL_ACTION_NOTIFICATIONS`), dann
  `StatusBarManager.expandNotificationsPanel` per Reflection (`gestures.NotificationPanel`); Doppeltippen nur die
  Bedienungshilfe (`GLOBAL_ACTION_LOCK_SCREEN`). Wirkt keiner, kommt ohne Dienst der Hinweis „Bedienungshilfe für
  Gesten einschalten“ (`ui.GestureHintDialog`, Zustand `gestureHint` im ViewModel; „Zur Einstellung“ öffnet
  `Settings.ACTION_ACCESSIBILITY_SETTINGS`, eine Seite nur für den Dienst ist System-API), mit Dienst die kurze Meldung
  „Die Benachrichtigungen lassen sich gerade nicht öffnen“ bzw. „Der Bildschirm lässt sich gerade nicht sperren“. Eine
  eingeschaltete Geste bleibt also nie still wirkungslos. Eine ausgeschaltete versucht nichts, und bis die Schalter
  gelesen sind (`storedGestureSettings`), wirkt keine. Warum diese Reihenfolge: docs/plan.md, „Annahmen“.
- **Bedienungshilfe** (`gestures.GestureService`, `res/xml/gesture_service.xml`), im System „Atrium-Gesten“: keine
  Ereignistypen, `canRetrieveWindowContent="false"`, keine Flags (keine Tasten, Gesten, Fingerabdruck-Gesten),
  Ereignisse ohnehin nur aus Atrium (`packageNames`), `isAccessibilityTool="false"` (Atrium ist kein Hilfsmittel).
  `onAccessibilityEvent` und `onInterrupt` tun nichts. Kurztext und Beschreibung im System sagen genau, was sie tut und
  dass sie nichts liest. Nicht exportiert, mit `BIND_ACCESSIBILITY_SERVICE`: Binden darf sie nur das System (wie den
  `NotificationService`), einschalten nur der Nutzer. `exported="false"` ist Absicht, auch wenn die Anleitung von
  Android im Beispiel `exported="true"` zeigt: `system_server` darf nicht exportierte Komponenten binden, und die
  Bedienungshilfen des Systems (`AccessibilityManagerService`) listen und binden Dienste ohne Blick auf `exported`;
  geprüft wird nur die Berechtigung `BIND_ACCESSIBILITY_SERVICE` (Lawnchair deklariert seinen Dienst ebenso). So
  bleiben fremde Apps ganz draußen, bei `exported="true"` schützte sie nur die Berechtigung. Fehlt „Atrium-Gesten“ am
  Gerät in der Liste der Bedienungshilfen, liegt es also nicht an `exported` (Prüfpunkt unten). Sie läuft im Prozess
  von Atrium; `GestureBridge` hält den verbundenen Dienst schwach (`onServiceConnected` bis `onUnbind`/`onDestroy`,
  alles auf dem Main-Thread), meldet `connected` (Zustand in den Einstellungen, Wahl des Wegs) und führt mit `perform`
  nur die zwei Aktionen aus. Sie kennt den Dienst nur als `GlobalActions` (eine Methode `performGlobalAction`), damit
  Zuordnung der Aktionen und Trennen ohne Android getestet sind (`app/src/test`, `GestureBridgeTest`). Keine
  Broadcasts, kein Binder für andere Apps.
- **Speicher** (`settings.GestureStore`): SharedPreferences `settings` wie `MenuBackdropStore`, `gesture_swipe_down` und
  `gesture_double_tap` als Boolean. Schlüssel, Standard (an) und das Lesen kaputter Werte (anderer Typ: an) stehen in
  `core.GestureSettings` (dort getestet). Gelesen beim Start auf `Dispatchers.IO`, geschrieben auf dem Main-Thread mit
  `apply`, erst nach dem Lesen. Von der System-Sicherung ausgenommen (`data_extraction_rules.xml`).
- **Bedienungshilfen:** Die Gesten haben keine eigene Aktion für TalkBack (das hat eigene Gesten für die
  Benachrichtigungen); die Schalter in den Einstellungen sind Schalter (`Role.Switch`), „Bedienungshilfe“ ist ein Knopf
  mit dem Zustand „an“ bzw. „aus“.
- **Grenzen:** Die Reflection nutzt eine nicht öffentliche Methode (Hidden-API-Liste: `unsupported`); sperrt eine
  künftige Android-Version sie, bleibt der Weg über die Bedienungshilfe, sonst der Hinweis. Ignoriert ein Gerät den
  Aufruf still, erkennt Atrium das nicht. Im „Erweiterten Schutz“ von Android 17 entzieht das System Bedienungshilfen,
  die keine Hilfsmittel sind: Dann sperrt Doppeltippen nicht (Hinweis), Wischen nimmt die Reflection. Bei Installation
  außerhalb eines Stores zeigt Android für die Bedienungshilfe „Eingeschränkte Einstellung“, bis der Nutzer sie in der
  App-Info von Atrium zulässt (wie beim Benachrichtigungs-Zugriff). Android kann daran erinnern, dass eine App mit
  Bedienungshilfe aktiv ist, und manche Apps (etwa Banking-Apps) warnen, solange eine an ist, die kein Hilfsmittel ist.
  Gesperrt wird wie mit der Ein/Aus-Taste: Fingerabdruck und Gesicht entsperren weiter (anders als
  `DevicePolicyManager.lockNow`, das eine Geräteadministrator-App bräuchte und danach die PIN verlangt).
- **Prüfpunkte am Gerät** des Auftraggebers (One UI): Wischen nach unten öffnet ohne Bedienungshilfe das Benachrichtigungsfeld
  (Reflection) und mit ihr ebenso (bei getrennten Feldern von One UI das der Benachrichtigungen, nicht die
  Schnelleinstellungen); Doppeltippen sperrt mit Bedienungshilfe, Fingerabdruck entsperrt danach; ohne sie kommt der
  Hinweis, „Zur Einstellung“ öffnet die Bedienungshilfen, dort steht „Atrium-Gesten“ (One UI: unter „Installierte
  Apps“) mit Beschreibung; nach dem Einschalten zeigt die Einstellungsseite „an“; Tippen auf Plätze, Uhr und Termine
  startet ohne Verzögerung; langes Drücken öffnet weiter das Startmenü.

## Kalender

Schritt 06: zwei Listen auf der Startseite, oben ganztägige Termine, darunter Termine mit Uhrzeit, aus den Kalendern des
Geräts. Atrium liest nur (`READ_CALENDAR`) und speichert, loggt und verschickt nichts davon.

- **Inhalt** (`Agenda` in `core`): bekommt Elemente mit je einem `AgendaEntry` (Titel; `AllDay` mit Anfang und Ende als
  `LocalDate` oder `Timed` mit `LocalDateTime`, Ende jeweils exklusiv) und `now`, liefert `AgendaLists` mit den
  Elementen selbst (wie `MenuContent`). Zeitraum und Höchstzahlen kommen aus `AgendaOptions` (Abschnitt „Einstellungen“,
  ohne Angabe der Standard). Zeitraum ist heute und die folgenden `days` − 1 Tage nach dem Datum, nicht `days` × 24
  Stunden (Standard 7, `Agenda.DAYS`). Ganztägig zählt, was heute noch läuft oder im Zeitraum beginnt; ein mehrtägiger Termin, der vor heute
  begann, steht mit seinem Anfangsdatum da. Mit Uhrzeit zählt, was nicht zu Ende ist (Ende nach `now`) und vor dem Ende
  des Zeitraums beginnt; ein laufender Termin bleibt bis zu seinem Ende stehen, auch wenn er vor heute begann. Sortiert
  nach Anfang, dann Titel (ohne Unterschied von Groß- und Kleinschreibung, bei Gleichheit genau); höchstens `maxAllDay`
  ganztägige und `maxTimed` mit Uhrzeit (Standard 3 und 5, `Agenda.MAX_ALL_DAY` und `MAX_TIMED`), 0 blendet eine Liste
  aus. Ein leerer Titel bleibt leer, die Oberfläche zeigt „(Ohne Titel)“.
- **Umrechnung** (`AgendaEntry.of`, in `core` getestet): Ganztägige Termine liegen im Kalender als UTC-Mitternacht und
  werden in UTC gelesen, alle anderen in der Zeitzone des Geräts. Deshalb bleibt ein Sommerzeit-Wechsel im Zeitraum ohne
  Folgen für die Datumsgrenze.
- **Lesen** (`calendar.CalendarReader.read`): `CalendarContract.Instances` (Serien sind dort aufgelöst) für das Fenster
  von gestern bis zum Tag nach dem eingestellten Zeitraum in der Zone des Geräts (ein Tag Rand je Seite für die UTC-Lage
  ganztägiger Termine; Instances liefert auch Termine, die vorher begannen und noch laufen). Ohne eigene Auswahl nur
  Kalender mit `VISIBLE = 1` (wie in der Kalender-App), mit eigener Auswahl genau `CALENDAR_ID IN (…)` (die IDs stehen
  als Zahlen in der Abfrage, ohne Grenze für Platzhalter; eine leere Auswahl liest nichts). Immer ohne `STATUS_CANCELED`
  und ohne `SELF_ATTENDEE_STATUS` abgelehnt; fehlt ein Status (`NULL`), zählt der Termin. Die Bedingung baut die reine
  Funktion `calendar.eventSelection` (ohne Gerät getestet: sichtbare, leere Auswahl, eine und mehrere IDs, nur Ziffern
  und Kommas, Klammern der Status). Gelesen werden nur `EVENT_ID`, Anfang und Ende der Instanz, Titel und „ganztägig“
  (`CalendarEvent`), dazu die URL des Termins (nächster Punkt).
- **URL des Termins** (Schritt 23): Android hat dafür keine Spalte. ICSx5 und DAVx⁵ (Bibliothek ical4android, heute
  synctools von bitfire) legen das Feld `URL` aus der ICS-Datei als `CalendarContract.ExtendedProperties` ab, mit
  `NAME` = `vnd.android.cursor.item/vnd.ical4android.url` (dort `EXTNAME_URL` =
  `ContentResolver.CURSOR_ITEM_BASE_TYPE + "/vnd.ical4android.url"`) und der URL unverändert in `VALUE`. Beleg im
  Quelltext: [synctools, `EventsContract.kt`](https://github.com/bitfireAT/synctools/blob/cb4f75fd5d71c1960c9a59e1b873aea5433bcbeb/lib/src/main/kotlin/at/bitfire/synctools/storage/calendar/EventsContract.kt#L78-L82)
  und [ical4android, `AndroidEvent.kt`](https://github.com/bitfireAT/ical4android/blob/01bce4a8ee8395402a53c06263839ce3afe97e2b/lib/src/main/kotlin/at/bitfire/ical4android/AndroidEvent.kt#L112-L116).
  Andere Sync-Apps mit derselben Bibliothek gelten mit. `CalendarReader.read` liest nach den Instanzen in **einer**
  Abfrage auf `ExtendedProperties` (nur `EVENT_ID` und `VALUE`) die URLs aller gelesenen Termine: `NAME = ?` mit
  diesem Namen und `EVENT_ID IN (…)` mit den IDs als Zahlen (reine Funktion `calendar.urlSelection`, getestet wie
  `eventSelection`). Jeder Wert läuft durch `EventUrl.of` (`core`, getestet): Es gelten nur absolute `http`- und
  `https`-Adressen mit Host, höchstens 2048 Zeichen (`EventUrl.MAX_LENGTH`), die `java.net.URI` ohne Fehler liest;
  Leerraum am Rand fällt weg, das Schema wird klein geschrieben (Android vergleicht es beim Öffnen genau). Alles andere
  (andere Schemata wie `mailto`, `file`, `intent`, `javascript`, relative oder kaputte Werte, zu lang) gilt als „keine
  URL“. Grenze (Review 23 R1): `java.net.URI` erkennt Hosts mit Nicht-ASCII-Zeichen (IDN, etwa ein Host mit Umlauten)
  und mit Unterstrich nicht als Host; solche Adressen gelten als „keine URL“, Tippen öffnet dann still den Termin. Ein
  Host mit Umlauten gilt nur als Punycode (`xn--…`). Hat ein Termin mehrere Zeilen, gilt die erste gültige nach `_ID`
  (`ORDER BY _ID`, die zuerst abgelegte; bitfire legt nur eine je Termin ab). Abgefragt werden die URLs aller gelesenen
  Termine des Zeitraums, nicht nur der gezeigten (höchstens 20): auch Tausende IDs bleiben eine Abfrage weit unter den
  Grenzen von SQLite und Binder (Review 23 R5). Links aus
  Beschreibung oder Ort spielen nie eine Rolle (Vorgabe des Auftraggebers). Schlägt nur diese Abfrage fehl, bleiben die
  Termine ohne URL (geloggt wird nur die Klasse der Ausnahme); fehlt die Berechtigung, gilt der Punkt „Berechtigung“.
- **Wann gelesen wird** (`LauncherViewModel.refreshCalendar`): in `onStart`, nach der Antwort auf die Frage nach der
  Berechtigung, bei jeder Meldung der `calendar.CalendarSource` (`ContentObserver` auf `CalendarContract.CONTENT_URI`
  mit Nachfahren, angemeldet von `onStart` bis `onStop` und nur mit Berechtigung, wie `clock.ClockSource`) und wenn
  `refreshClock` ein neues Datum oder eine neue Zeitzone sieht, außerdem wenn sich Zeitraum oder Auswahl der Kalender
  ändern (Abschnitt „Einstellungen“). Gelesen wird erst nach den gespeicherten Einstellungen, auf `Dispatchers.IO`;
  ein Kanal mit `CONFLATED` macht aus vielen Meldungen kurz hintereinander höchstens ein weiteres Lesen (wie bei der
  App-Liste).
- **Jede Minute:** `agenda` rechnet aus den gelesenen Terminen, `now` und den Einstellungen neu (`Agenda.of` im
  Hintergrund), ohne neu zu lesen; so verschwindet ein beendeter Termin zur Minute, und neue Höchstzahlen gelten sofort.
- **Datenschutz:** Die Termine liegen nur im Speicher des ViewModels, nie in Dateien, SharedPreferences, Logs oder
  Absturzmeldungen; ebenso Namen und Konten der Kalender (Abschnitt „Einstellungen“, gespeichert sind nur IDs und
  Zahlen). Ein Fehler beim Lesen wird nur mit der Klasse der Ausnahme geloggt (Meldung und Stack könnten Inhalte
  tragen); die vorigen Termine bleiben stehen. Kein Schreiben in den Kalender; Termine verlassen das Gerät nie (das
  Internet nutzt nur das Auto-Update, Abschnitt „Auto-Update“). Die URL eines Termins gilt wie der Rest des Termins:
  nur im Speicher (`CalendarEvent.url`), nie gespeichert, geloggt oder gesichert, und Atrium ruft sie nie selbst ab;
  nur die App, die sie beim Tippen öffnet (meist der Browser), tut das.
- **Berechtigung:** `calendarAllowed` prüft das ViewModel bei jedem Lesen, also auch bei jedem `onStart`; fehlt sie,
  leert es die Termine und die Startseite zeigt „Kalender freigeben“ (auch wenn der Nutzer sie später wegnimmt). Beim
  Start fragt Atrium nicht. Tippen auf die Zeile fragt über `registerForActivityResult(RequestPermission)` in
  `MainActivity` und merkt sich das (SharedPreferences `settings`, `calendar_asked`, nur ja/nein). Hat Atrium schon
  einmal gefragt und erwartet das System keine Begründung (`shouldShowRequestPermissionRationale`), sind weitere
  Nachfragen gesperrt oder der erste Dialog wurde weggewischt: Dann öffnet das Tippen die App-Info von Atrium, dort lässt
  sich die Berechtigung erteilen. Nach einer Antwort im Dialog öffnet sich nie von selbst etwas.
- **Öffnen:** Tippen auf einen Termin mit URL startet `ACTION_VIEW` auf die URL mit `CATEGORY_BROWSABLE` (Browser
  oder eine App, die solche Links annimmt); gibt es keine, kommt „Der Link lässt sich gerade nicht öffnen“ (kein
  Ausweichen auf den Termin, weil die Zeile „Link öffnen“ angesagt hat). Ohne URL startet Tippen wie bisher
  `ACTION_VIEW` auf `Events.CONTENT_URI/<id>` mit `EXTRA_EVENT_BEGIN_TIME` und `EXTRA_EVENT_END_TIME` der Instanz;
  gibt es keine App dafür, kommt „Der Termin lässt sich gerade nicht öffnen“. Beides in eigener Aufgabe
  (`FLAG_ACTIVITY_NEW_TASK`, nicht in der des Startbildschirms). Bedienungshilfen sagen als Aktion der Zeile „Link
  öffnen“ bzw. „Termin öffnen“.
- **Oberfläche** (`ui.HomeAgenda`): je Termin eine Zeile mit Wochentag kurz (`java.time`, `TextStyle.SHORT` der
  Gerätesprache, im Deutschen „Mo.“), Datum `dd/MM` bzw. Uhrzeit `HH:mm` und Titel; ganztägige mit ihrem Anfangsdatum.
- **Lage** (`homeLayout` in `ui/HomeScreen.kt`, Rechnung in `core.AgendaPlacement`, dort getestet): Schnellzugriffe,
  Datum, Uhrzeit, die Zeilen der Listen und das Dock liegen in einem gemeinsamen `Layout`. Jede Zeile ist ein eigener
  Knoten. Die Listen sitzen unten: Die letzte Zeile endet 14 dp über dem Dock (Schritt 24, vorher 16 dp;
  Schritt 12: bis dahin begannen sie 456 dp unter der Statusleiste wie im Entwurf, das lag auf dem Handy zu hoch). Reicht der Platz nicht (kleines Gerät, große
  Schrift), beginnen sie 16 dp unter Schnellzugriffen und Datum, nie höher. Was dann nicht passt, entfällt (wird weder
  gemessen noch gesetzt), von unten her. „Kalender freigeben“ sitzt ebenso unten. Zeilen neben der Uhrzeit (lange
  Uhrzeiten wie よんじゅうきゅうふん reichen weit nach unten) enden 8 dp vor deren Spalten, statt darunter zu laufen.
  Datum und Uhrzeit sind zwei Knoten: Das Datum liest Datum und Uhrzeit vor, die Uhrzeit schweigt. Die Spalten
  Wochentag und Datum/Uhrzeit sind als Vielfaches der Schriftgröße breit und wachsen mit der Schrift des Systems.
  Eine leere Liste nimmt keinen Platz ein, ohne Hinweis. Bedienungshilfen lesen je Zeile Wochentag ausgeschrieben und
  Datum (`EEEEdMMMM`) bzw. Uhrzeit (`Hm`/`hm` nach der 24-Stunden-Einstellung) und Titel; Tippen heißt dort „Termin
  öffnen“, langes Drücken „Startmenü öffnen“, dazu „Apps öffnen“ wie an den Plätzen. Langes Drücken öffnet das
  Startmenü (die Zeile nimmt es selbst, weil sie das Tippen verbraucht), Wischen nach oben geht an `HomeSurface` weiter.
- **Nur am Gerät prüfbar** (Schritt 23, Review 23 R4): (1) Ein Abo in ICSx5 mit einem Termin mit `URL`: Tippen auf die
  Zeile öffnet den Browser mit dieser Adresse; TalkBack sagt als Aktion „Link öffnen“. (2) Ein Termin ohne URL öffnet
  weiter die Kalender-App. (3) Ein geänderter Einzeltermin einer Serie (Ausnahme): Ältere Versionen von ical4android legen
  dort keine URL ab (`AndroidEvent.kt` schreibt bei Ausnahmen nur Erinnerungen und Teilnehmer), erst synctools je
  Ausnahme; mit einer älteren Sync-App öffnet eine solche Ausnahme also den Termin. (4) Ohne Browser bzw. mit
  abgeschalteter Browser-App kommt „Der Link lässt sich gerade nicht öffnen“.

## Benachrichtigungen und Musik

Schritt 07: Punkte an den Symbolen von Apps mit Benachrichtigungen (wie in Nova) und die Musik-Karte im App-Menü. Beides
kommt aus dem Benachrichtigungs-Zugriff des Geräts. Atrium hält nur im Speicher, was es anzeigt, und speichert, loggt und
verschickt nichts davon.

- **Zugriff** (`notifications.NotificationAccess`): `notifications.NotificationService` ist ein
  `NotificationListenerService` im Prozess von Atrium, im Manifest nicht exportiert und durch
  `BIND_NOTIFICATION_LISTENER_SERVICE` geschützt (nur das System bindet ihn). Den Zugriff schaltet nur der Nutzer in den
  Einstellungen frei, Atrium fragt nie von selbst. `LauncherViewModel.refreshNotificationAccess` bestimmt ihn in jedem
  `onStart` neu (`NotificationManager.isNotificationListenerAccessGranted` mit der Komponente des Dienstes). Fehlt er,
  steht im Startmenü „Benachrichtigungen freigeben“: Tippen öffnet `ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` mit
  der Komponente (`EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME`), gibt es das nicht, die Liste
  `ACTION_NOTIFICATION_LISTENER_SETTINGS`. Mit Zugriff fehlt der Eintrag. Ohne Zugriff gibt es keine Punkte, keine Karte
  und an keiner anderen Stelle einen Hinweis (`dots` und `nowPlaying` im ViewModel sind dann leer).
- **Eingeschränkte Einstellung:** Ab Android 13 sperrt das System den Benachrichtigungs-Zugriff für Apps, die nicht aus
  einem Store kommen (auch Atrium als APK aus den Releases); der Schalter ist dann ausgegraut („Eingeschränkte
  Einstellung“). Der Nutzer öffnet zuerst die App-Info von Atrium, wählt oben rechts im Menü „Eingeschränkte
  Einstellungen zulassen“ und schaltet danach den Zugriff ein.
- **Punkte** (`NotificationDots` in `core`): bekommt je Benachrichtigung ein `NotificationInfo` ohne Android-Typen
  (Paket, Profilnummer, `canShowBadge` aus dem Ranking, Gruppen-Zusammenfassung, dauerhaft, im Standard-Kanal, hat Titel
  oder Text) und zählt je Paket und Profil (`DotKey`). Es zählt, was `canShowBadge` hat, keine Gruppen-Zusammenfassung ist
  (`FLAG_GROUP_SUMMARY`), Titel oder Text hat und nicht dauerhaft (`FLAG_ONGOING_EVENT`) im Standard-Kanal
  (`NotificationChannel.DEFAULT_CHANNEL_ID`) steht, wie im Launcher von AOSP. Fehlt das Ranking einer Benachrichtigung,
  zählt sie nicht. Ein Punkt hängt an allen Einträgen desselben Pakets im selben Profil (`hasDot(AppKey)` über
  `packageName` und `userSerial`). Die Zahl kennt `core`, gezeigt wird sie nicht.
- **Dienst:** Bei `onListenerConnected` liest er einmal alle aktiven Benachrichtigungen (`activeNotifications`,
  `currentRanking`), danach führt er nur nach: `onNotificationPosted` ersetzt den Eintrag ihres Schlüssels,
  `onNotificationRemoved` nimmt ihn weg, die mitgelieferte bzw. neue Einstufung (`RankingMap`,
  `onNotificationRankingUpdate`) gilt für alle. So liest er nicht bei jeder Meldung alle Benachrichtigungen samt Bildern
  neu (Fortschrittsanzeigen melden sich oft). Je Schlüssel bleibt nur Paket, Profil, Gruppen-Zusammenfassung, dauerhaft
  und „hat Titel oder Text“, nie Titel oder Text selbst. Die Meldungen gehen der Reihe nach über einen Kanal an eine
  Coroutine im Hintergrund (`Dispatchers.Default`); scheitert das erste Lesen, liest die nächste Meldung alles. Die
  Profilnummer ist wie bei den Apps `UserManager.getSerialNumberForUser` (Benachrichtigungen des Arbeitsprofils kommen
  beim Dienst des Hauptprofils mit an). Eine Benachrichtigung mit unlesbaren Extras zählt nicht; scheitert eine
  Meldung ganz, bleiben die vorigen Punkte und nur die Klasse der Ausnahme wird geloggt. Bei `onListenerDisconnected`
  (und `onDestroy`) sind alle Punkte weg.
- **Weitergabe** (`notifications.NotificationHub`): prozessweites Objekt mit einem `StateFlow<NotificationDots>`, das
  nur Paket, Profil und Anzahl enthält. Jede Verbindung des Dienstes bekommt eine Nummer; ein Ergebnis, das beim Trennen
  noch gerechnet wurde, gehört zur alten Nummer und fällt weg. Das ViewModel verbindet es mit dem Zugriff (`dots`).
- **Oberfläche der Punkte:** am Symbol in allen vier Layouts des App-Menüs, in den Suchtreffern und auf den Plätzen der
  Startseite (Schnellzugriffe und Dock), nicht an den Knöpfen der Leiste, nicht in „Versteckte Apps“ und in der
  Auswahl-Liste der Plätze. Gezeichnet von `ui.NotificationDot` (Maße in docs/design.md), bei pausierten Apps in derselben
  Abdunklung wie das Symbol. Bedienungshilfen nennen den Zustand „neue Benachrichtigungen“ an der App bzw. am Platz,
  zusätzlich zu „pausiert“.
- **Musik-Karte, Quelle** (`media.MediaSource`): `MediaSessionManager.getActiveSessions` mit der Komponente des Dienstes.
  Das liefert nur die Sitzungen des Hauptprofils: Eine Musik-App im Arbeits- oder Klon-Profil bekommt keine Karte (ihre
  Benachrichtigungen aber Punkte).
  `OnActiveSessionsChangedListener` und je Sitzung ein `MediaController.Callback` (Metadaten, Wiedergabe, Ende der
  Sitzung) sind nur zwischen `onStart` und `onStop` angemeldet (wie `calendar.CalendarSource`) und nur mit Zugriff; beim
  Start liest die Quelle einmal. Metadaten und Wiedergabe merkt sie sich aus den Rückrufen, statt sie bei jeder Meldung neu
  zu holen. `onStop` vergisst alles, die Karte ist dann leer. Meldungen kommen auf dem Main-Thread an
  `LauncherViewModel.setNowPlaying`.
- **Wahl** (`MusicCard.choose` in `core`): aus den Sitzungen (`PlayerSession`: Paket, `PlayerState`) in der Reihenfolge
  des Systems die erste, die spielt, sonst die erste pausierte; sonst keine Karte, auch wenn eine App eine gestoppte
  Sitzung (ohne Zustand, `STATE_STOPPED`, Fehler) offen hält. „Spielt“ heißt `PlaybackState.isActive` (spielt, puffert,
  spult), „pausiert“ `STATE_PAUSED`.
- **Inhalt** (`media.NowPlaying`): Titel (`METADATA_KEY_TITLE`, sonst `DISPLAY_TITLE`; leer zeigt die Karte
  „(Ohne Titel)“), Interpret (`ARTIST`, sonst `ALBUM_ARTIST`), Name der App aus dem Paket
  (`PackageManager.getApplicationLabel`, sonst das Paket), spielt ja/nein und das Cover (`METADATA_KEY_ART`, `ALBUM_ART`
  oder `DISPLAY_ICON`). Die zweite Zeile „Interpret · App“ und den Text für Bedienungshilfen („Titel, Interpret, App“)
  baut `MusicCard.subtitle` bzw. `MusicCard.spoken`; leere Teile fallen weg. Das ViewModel verkleinert das Cover im
  Hintergrund auf 40 dp (kürzere Seite, die Karte schneidet mittig zu); `media.CoverCache` merkt sich das letzte, so
  wird bei Abspielen und Pause nicht neu verkleinert. Scheitert das Verkleinern, zeigt die Karte das Notensymbol.
- **Bedienung:** Knopf und Tippen tragen das `MediaSession.Token` der angezeigten Sitzung (`NowPlaying.session`) und
  wirken nur, wenn die Quelle noch dieselbe zeigt (sonst nichts, die Karte zieht gleich nach). Der Knopf ruft
  `transportControls.pause()`, wenn die gezeigte Sitzung spielt, sonst `play()`. Tippen auf
  die Karte sendet die `sessionActivity` der Sitzung (mit `ActivityOptions`, die der App den Start erlauben, solange
  Atrium sichtbar ist: ab Android 16 `MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE`, in Android 14 und 15 `…_ALLOWED`,
  in Android 13 ohne Angabe), sonst den
  Start-Intent der App (`getLaunchIntentForPackage`, eigene Aufgabe). Gelingt es, schließt das App-Menü wie beim Start
  einer App, sonst kommt „<App> lässt sich gerade nicht öffnen“. Name und Start-Intent gibt es nur für Apps, die Atrium
  sieht (`<queries>` mit `MAIN`/`LAUNCHER`); sonst steht das Paket da bzw. kommt die Meldung.
- **Lage** (`ui.NowPlayingCard`, Maße in docs/design.md): In 1b Akkordeon und 1c A–Z steht die Karte fest unter dem
  Suchfeld, auch beim Suchen, und scrollt nicht mit. In 4c (links und rechts) steht sie oben im Inhaltsbereich über dem
  Namen des Bereichs, nur wenn der erste Bereich der Leiste gewählt ist, nicht bei Suchergebnissen. Bedienungshilfen
  lesen die Karte als ein Element („Titel, Interpret, App“), Tippen heißt „Öffnen“, dazu die Aktion „Abspielen“ bzw.
  „Pause“.
- **Datenschutz:** Gelesen wird nur auf dem Gerät. Von Benachrichtigungen bleiben nur Paket, Profil und Anzahl im
  Speicher; Titel und Text werden nur für den Filter „hat Titel oder Text“ geprüft und nicht behalten. Titel, Interpret
  und Cover der Musik-Karte liegen nur im Speicher von Quelle und ViewModel, solange Atrium sichtbar ist. Nichts davon
  steht in Dateien, SharedPreferences, Logs oder Absturzmeldungen (Fehler nur mit der Klasse der Ausnahme, ohne Pakete
  oder Titel), nichts wird verschickt; Benachrichtigungen werden weder angezeigt noch geschlossen oder beantwortet. Das
  Internet nutzt nur das Auto-Update (Abschnitt „Auto-Update“), nie für diese Daten.

## Apps

- `InstalledApps` liest über `LauncherApps.getActivityList` die startbaren Activities aller Profile
  (`LauncherApps.profiles`). Atrium selbst fehlt in der Liste. Ein Profil, das beim Lesen wegfällt,
  fehlt nur selbst; eine App, deren Name sich nicht als Schlüssel schreiben lässt, fehlt nur selbst.
- **Profilarten** (`ProfileKind` in `AppEntry`): das eigene Profil ist `MAIN`. Ab Android 15 (API 35)
  bestimmt `LauncherApps.getLauncherUserInfo(user).userType` die Art der übrigen Profile
  (`ProfileTypes.kindOf` in `core`; ein Test in `app` gleicht die Werte mit `UserManager` ab):
  `USER_TYPE_PROFILE_MANAGED` ist Arbeit (`WORK`, Bereich „Geschäftlich“, Hinweis „Arbeit“),
  `USER_TYPE_PROFILE_CLONE` ist Klon (`CLONE`, wie das Hauptprofil in den Bereichen, Hinweis „Klon“),
  `USER_TYPE_PROFILE_PRIVATE` wird übersprungen (Atrium hat dafür keine Berechtigung und zeigt es nicht);
  unbekannte Arten gelten wie das Hauptprofil (wie in Launcher3), ohne Auskunft (Profil gerade weg) fehlt
  das Profil. Unter Android 15 ist jedes weitere Profil Arbeit. Bei gleichem Namen sortiert Atrium Haupt,
  Klon, Arbeit.
- **Pausiert:** `UserManager.isQuietModeEnabled(user)` bestimmt bei jedem Laden je Profil, ob es
  pausiert ist (`InstalledApp.paused`); die Profil-Broadcasts unten laden neu. Apps eines pausierten
  Profils bleiben sichtbar, aber gedämpft (docs/design.md).
- **Deinstallierbar** (Schritt 16): `InstalledApp.removable` aus `ApplicationInfo.flags` beim Laden
  (`AppRemoval.canUninstall` in `core`, dort getestet; ein Test in `app` gleicht die Flags mit `ApplicationInfo` ab):
  jede App außer einer System-App ohne Update (`FLAG_SYSTEM` ohne `FLAG_UPDATED_SYSTEM_APP`). Eine aktualisierte
  System-App bietet „Deinstallieren“ an; der Dialog des Systems entfernt dann nur das Update.
- Schlüssel einer App ist `AppKey(paket, klasse, profilnummer)`; die Profilnummer ist die
  Seriennummer aus `UserManager.getSerialNumberForUser` und bleibt über Neustarts gleich. Textform
  `paket/klasse#nummer` für spätere Einstellungen (versteckte Apps, Bereiche).
- Gestartet wird über `LauncherApps.startMainActivity` (auch für das Arbeitsprofil), die App-Info
  über `startAppDetailsActivity`. Lehnt das System ab (App gerade entfernt), zeigt Atrium eine kurze
  Meldung. Bei pausiertem Arbeitsprofil fragt meist das System selbst, ob es eingeschaltet werden
  soll; die Meldung von Atrium ist dann nur der Rückfall.
- Neu geladen wird beim Start, bei jeder Meldung von `LauncherApps.Callback` (installiert, entfernt,
  geändert, verfügbar, nicht verfügbar), bei den Profil-Broadcasts `ACTION_MANAGED_PROFILE_ADDED`,
  `_REMOVED`, `_AVAILABLE`, `_UNAVAILABLE` und `_UNLOCKED` (nur für das System sichtbar
  registriert) und in `onStart`, wenn sich die Gerätesprache seit dem
  letzten Laden geändert hat. Das Laden läuft im Hintergrund; viele Meldungen kurz hintereinander
  ergeben höchstens einen weiteren Ladevorgang (Kanal mit `CONFLATED`).
- Paket-Sichtbarkeit: `<queries>` mit `MAIN`/`LAUNCHER` im Manifest, keine `QUERY_ALL_PACKAGES`.
- **Eigener Name und eigenes Symbol** (Schritt 20, wie in Nova): Im Menü einer App „Umbenennen …“ (Dialog
  `ui.AppNameDialog`) und „Symbol ändern …“ (Symbol-Auswahl, Abschnitt „Symbole“). Modell `AppOverrides` in `core`: je
  `AppKey` ein `AppOverride` mit Name und/oder Symbol (`AreaIcon` wie bei Bereichen, nur ein Verweis). Namen bereinigt wie
  die der Bereiche (`Areas.cleanName`), 1–50 Zeichen (Codepunkte, `NAME_TOO_LONG`); leer (auch nur unsichtbare Zeichen)
  oder gleich dem Namen aus dem System setzt zurück, ebenso „Zurücksetzen“ im Dialog. Das Symbol der App selbst gilt als
  „Originalsymbol“ (kein Eintrag). Höchstens 1000 Einträge (`TOO_MANY`, Meldung „Zu viele eigene Namen und Symbole“);
  ein Eintrag ohne Name und Symbol fällt weg.
  - **Wirkung:** `LauncherViewModel` hält die geladene Liste mit den Namen aus dem System (`installedApps`) und rechnet
    daraus im Hintergrund die gezeigte (`loaded`, `apps.applyOverrides` über `AppOverrides.applyTo` in `core`, dort
    getestet): `AppEntry.label` ist der eigene Name,
    `AppEntry.systemLabel` bleibt der aus dem System; `InstalledApp.customIcon` ist das aufgelöste Symbol
    (`icons.AreaIconTarget.of`). Danach wird nach dem angezeigten Namen sortiert. Alles, was Apps zeigt, liest diese
    Liste: alle Layouts samt A–Z und Buchstabenleiste (`AlphabetIndex` nach `label`), Suchtreffer, Startseite, versteckte
    Apps, „App wählen …“, Bedienungshilfen (Name im Inhalt) und Meldungen. Eine Änderung gilt also sofort überall. Bis
    die eigenen Namen gelesen sind, zeigt das Menü keine App (kein kurzes Aufblitzen der Namen aus dem System).
  - **Speicher:** `apps.AppOverrideStore`, SharedPreferences `apps`, Wert `overrides` als JSON (`AppOverridesJson`, ohne
    Einträge fehlt der Wert); gelesen beim Start auf `Dispatchers.IO`, geschrieben bei jeder Änderung auf dem Main-Thread
    mit `apply`. Beispiel (erfundene Pakete):

    ```json
    {
      "version": 1,
      "apps": {
        "org.example.mail/org.example.mail.MainActivity#0": { "name": "Post" },
        "org.example.music/org.example.music.Player#0": {
          "icon": { "pack": "org.example.icons", "drawable": "music_note" } },
        "org.example.notes/org.example.notes.Main#10": {
          "name": "Notizen", "icon": { "app": "org.example.notes/org.example.notes.Main#0" } }
      }
    }
    ```

    Lesen wirft nie: Ein kaputter Eintrag (kein Objekt, kaputter Schlüssel) kostet nur sich, ein kaputter Name (kein Text,
    leer, zu lang) oder ein kaputtes Symbol nur sich selbst; über 1000 Einträge zählen die ersten. Kein JSON-Objekt oder
    eine andere `version` ergibt `null`; der Speicher hebt den Wert dann unter `overrides_unreadable` auf (nur den
    letzten) und geht leer weiter, damit die nächste Änderung ihn nicht unbesehen ersetzt. Von der System-Sicherung
    ausgenommen wie die übrigen Einstellungen; Sichern als Datei über `AppOverrideStore.BACKUP` (Abschnitt „Sicherung“).
  - **Verschwundene Apps:** Einträge zu Apps, die es nicht mehr gibt, fallen erst nach einem vollständigen Laden weg
    (`AppOverrides.sweep` in `LauncherViewModel.reload`), und nur, wenn die App in dieser Sitzung schon einmal in einer
    geladenen Liste stand (`overridesSeen`, nur im Speicher; Review 13 R1): Einträge aus einer Sicherung für Apps, die
    noch nicht installiert sind, bleiben so, bis die App erscheint. Nach dem Einspielen zählen nur die Apps, die gerade da
    sind; ebenso bleibt ein Eintrag stehen, dessen App deinstalliert wurde, während Atrium nicht lief (er kostet nichts
    und gilt wieder, wenn die App zurückkommt). Als gelesen gilt ein Profil nur, wenn aus ihm mindestens eine
    App in der Liste steht, damit ein kurz fehlendes, gesperrtes oder leeres Profil (Arbeitsprofil pausiert, gerade
    entfernt) nichts löscht. Eine App aus einem gelesenen Profil muss außerdem mindestens eine Minute fehlen (Zeit seit dem
    Einschalten, nur im Speicher): Während eines Updates ist sie kurz nicht in der Liste. Fehlt noch eine, räumt das
    ViewModel nach dieser Minute mit der zuletzt geladenen Liste noch einmal auf (ohne neu zu laden), damit ihr Eintrag
    nicht bis zur nächsten Änderung liegen bleibt; kommt sie vorher zurück, lädt die Meldung des Systems ohnehin neu.
    Verschwindet eine App, während ihr Dialog „App umbenennen“ oder ihre Symbol-Auswahl offen ist, schließen beide ganz
    (sie erscheinen nicht wieder, wenn die App zurückkommt).

## Bereiche

Apps stehen im App-Menü in Bereichen (heute Tabs und Ordner in Nova), jede App in genau einem. Logik in
`core` (`Areas`, `AreasJson`, `MenuContent`), Speicherung in `app` (`areas.AreaStore`).

- **Modell** (`Areas`, unveränderlich, jede Änderung liefert einen neuen Wert): Liste der Bereiche
  (`Area`: Kennung, Name und optional ein Symbol, `AreaIcon`) in fester Reihenfolge, mit „Apps“ und „Geschäftlich“,
  Zuordnung `AppKey` → Kennung, Menge versteckter `AppKey`s. Die Kennung ist stabil und unabhängig vom Namen (neu
  angelegt: zufällige UUID; gelesen: 1–64 Zeichen aus Buchstaben, Ziffern, `-`, `_`).
- **„Apps“** (Kennung `apps`) ist der Standardbereich: Jede App ohne Zuordnung steht dort, eine Zuordnung
  zu „Apps“ wird als „keine Zuordnung“ gespeichert. Er lässt sich umbenennen und verschieben, aber nicht
  löschen; fehlt er in der Datei, steht er vorn.
- **„Geschäftlich“** (Kennung `work`, `Areas.WORK_ID`) enthält genau die Apps des Arbeitsprofils (`ProfileKind.WORK`).
  Seit Schritt 14 steht er wie die anderen in der Liste und in der Datei: Er lässt sich umbenennen, verschieben und mit
  einem Symbol versehen, aber nicht löschen (`AreaError.WORK_AREA`). Ohne Eingriff steht er zuletzt (fehlt er in einer
  alten Datei, hängt `Areas.of` ihn hinten an). Apps lassen sich weder hinein- noch herausschieben (Arbeits-Apps haben im Menü kein
  „Bereich …“, anderen Apps bietet „Bereich …“ ihn nicht an (`Areas.assignable`), `assign` weist ihn ab,
  `LauncherViewModel.assignArea` ignoriert Arbeits-Apps). Ohne Arbeitsprofil fehlt er im Menü (leer) und in den Einstellungen.
- **Namen:** bereinigt (Unicode NFC, unsichtbare Formatzeichen außer ZWJ entfernt, Leerraum und
  Steuerzeichen als ein Leerzeichen, ohne Rand), 1–40 Zeichen (Codepunkte), eindeutig ohne Rücksicht
  auf Groß- und Kleinschreibung. Eigene Bereiche (nicht „Apps“, nicht „Geschäftlich“) heißen nie „Geschäftlich“, auch
  wenn „Geschäftlich“ umbenannt ist (`AreaError.RESERVED_NAME`, „Der Name ist dem Arbeitsprofil vorbehalten“): Eine
  Version vor Schritt 14 verwürfe einen solchen Bereich samt Zuordnungen (siehe „Speicherform“).
- **Änderungen:** anlegen (hinten, aber vor „Geschäftlich“, solange das zuletzt steht; so bleibt es ohne Eingriff
  zuletzt), umbenennen (auch „Apps“ und „Geschäftlich“; Kennung und Symbol bleiben), löschen (die Apps fallen nach
  „Apps“), verschieben (`move` auf eine Stelle der Liste; `moveAmong` um Schritte unter den gezeigten Bereichen, siehe
  unten), Symbol setzen oder entfernen (`setIcon`), App zuordnen, verstecken, zeigen. Ungültiges (leerer, zu langer
  oder doppelter Name, „Geschäftlich“ für einen eigenen Bereich, unbekannte Kennung, „Apps“ oder „Geschäftlich“ löschen, „Geschäftlich“ zuordnen, Position
  außerhalb) weisen sie mit `AreaError` ab, der Zustand bleibt gleich (`AreaEdit`). Verwaltet werden die Bereiche
  (Schritt 14) in den Einstellungen (Abschnitt „Einstellungen“, „Bereiche“) und per langem Drücken im App-Menü
  (Abschnitt „App-Menü“); dort gibt es außerdem zuordnen, anlegen (mit Zuordnung), verstecken und zeigen.
- **Verschieben unter gezeigten Bereichen** (`Areas.moveAmong(id, shown, steps)`): `shown` sind die Kennungen, die die
  Oberfläche gerade zeigt (Abschnitte des Menüs ohne leere Bereiche, Zeilen der Einstellungen ohne „Geschäftlich“ ohne
  Arbeitsprofil). Der Bereich landet direkt vor bzw. hinter dem, der dort an der Zielstelle steht; nicht gezeigte
  behalten ihre Lage zu den übrigen. So bewirkt jedes „Nach vorn“ eine sichtbare Änderung, auch wenn leere Bereiche
  dazwischen liegen. Ziehen über mehrere Zeilen ist ein Aufruf mit mehreren Schritten.
- **Symbol** (`AreaIcon`, Schritt 14): nur ein Verweis, nie eine Bitmap: `AreaIcon.Pack(pack, drawable)` (Paket des
  Icon-Packs und Name der Zeichnung; nur Buchstaben, Ziffern und `_`, höchstens 255 Zeichen, sonst wirft der
  Konstruktor) oder `AreaIcon.App(appKey)` (das normale Symbol der App, ohne ein eigenes aus Schritt 20; auch eigene
  Symbole von Apps nutzen diesen Typ) oder seit Schritt 22 `AreaIcon.Lucide(name)` (mitgeliefertes Lucide-Symbol, Name
  wie in Lucide: Kleinbuchstaben und Ziffern, Wörter durch `-` getrennt, höchstens 255 Zeichen). Gezeichnet wird es wie
  die anderen Symbole (Abschnitt „Symbole“); fehlt das Ziel (auch ein Lucide-Name, den die mitgelieferte Fassung nicht
  kennt), zeigt der Bereich wieder sein Kürzel, und der Verweis bleibt (kommt die App oder das Pack zurück, ist das
  Symbol wieder da).
- **Versteckte Apps** behalten ihren Bereich (beim Wiederzeigen stehen sie wieder dort), fehlen im Menü
  und in der Suche und stehen in „Versteckte Apps“ (Eintrag im Startmenü). Auch Apps aus „Geschäftlich“
  lassen sich verstecken.
- **Verwaiste Einträge:** Zuordnungen und versteckte Apps zu Apps, die es gerade nicht gibt, bleiben
  erhalten (die App kann zurückkommen) und stören nicht.
- **Menü** (`MenuContent.of`, Layouts im Abschnitt „App-Menü“): ohne Suche Abschnitte (`Areas.group`): die Bereiche in ihrer Reihenfolge,
  darin die Apps alphabetisch (die App-Liste ist schon sortiert), versteckte Apps und leere Bereiche
  weggelassen, „Geschäftlich“ an seiner Stelle (`AreaSection.area` ist nie `null`, `isWork` erkennt ihn, sein
  Schlüssel bleibt `work`). Mit Suche keine Abschnitte, sondern die Treffer nach Güte
  (`MenuContent.results`, auch für Enter), ohne versteckte Apps.
- **Speicherform** (`AreasJson`): JSON mit Versionsfeld, Zuordnungen und versteckte Apps sortiert, Apps in
  der Textform von `AppKey`. Beispiel (erfundene Pakete):

  ```json
  {
    "version": 1,
    "areas": [
      { "id": "apps", "name": "Apps" },
      { "id": "6f1c2a9e-0d1b-4c55-9a43-2f8f5b7d1e20", "name": "Medien",
        "icon": { "pack": "org.example.icons", "drawable": "music_note" } },
      { "id": "work", "name": "Geschäftlich", "icon": { "app": "org.example.mail/org.example.mail.MainActivity#10" } }
    ],
    "assignments": {
      "org.example.mail/org.example.mail.MainActivity#0": "6f1c2a9e-0d1b-4c55-9a43-2f8f5b7d1e20"
    },
    "hidden": ["org.example.game/org.example.game.Start#0"]
  }
  ```

  `icon` fehlt ohne Symbol; ein Lucide-Symbol (Schritt 22) steht als `"icon": { "lucide": "train-front" }` da (ebenso bei
  den eigenen Symbolen der Apps). Die Fassung bleibt 1 (Schritt 14): Die Erweiterung ist rein additiv; eine Version vor
  Schritt 22 liest ein Lucide-Symbol als kaputtes Symbol (Bereich mit Kürzel, App mit ihrem normalen Symbol).
  Alte Dateien (ohne
  `icon`, ohne „Geschäftlich“) lesen sich unverändert, „Geschäftlich“ kommt dann hinten dazu und belegt seinen Namen
  zuerst (ein Standardbereich namens „Geschäftlich“ heißt wie bisher „Apps“). Eine Version vor Schritt 14 liest eine
  neue Datei weiter, eigene Bereiche und ihre Zuordnungen bleiben (Test `AreasManageReviewTest` mit den alten Quellen
  unter `core/src/test/…/legacy/`); eine neue Nummer hätte dort alle Bereiche verworfen. Verloren gehen beim Rückweg,
  sobald die ältere Version speichert: alle Symbole (sie übergeht `icon`), die Lage eines nicht umbenannten
  „Geschäftlich“ (sie verwirft es, der Name ist dort vergeben; nach dem Update steht es wieder zuletzt) und der Name eines
  Standardbereichs „Geschäftlich“ (dort „Apps“). Ein umbenanntes „Geschäftlich“ zeigt sie als leeren eigenen Bereich;
  nach dem Update ist es mit Name und Lage wieder der Bereich des Arbeitsprofils, Zuordnungen, die es dort bekam, fallen
  weg. Einen eigenen Bereich namens „Geschäftlich“, den sie samt Zuordnungen verwürfe, gibt es nicht (siehe „Namen“).

  Lesen wirft nie: Unbekannte Felder zählen nicht, kaputte Einträge (falscher Typ, fehlendes Feld,
  ungültige Kennung oder ungültiger Name, auch ein eigener namens „Geschäftlich“, doppelte Kennung oder doppelter Name,
  Zuordnung zu unbekanntem
  Bereich, zu „Apps“ oder zu „Geschäftlich“, kaputter `AppKey`) fallen einzeln weg (`Areas.of`); ein kaputtes Symbol
  (falscher Typ, ungültiges Paket oder ungültiger Name, kaputter `AppKey`) nur mit sich selbst, der Bereich bleibt.
  „Apps“ und „Geschäftlich“ belegen ihre Namen vor allen anderen; heißen beide gleich, behält „Geschäftlich“ den Namen
  und der Standardbereich weicht auf „Apps“ (bzw. „Geschäftlich“) aus. Eine kaputte Datei, eine fehlende oder
  andere `version` ergibt `null` (`AreasJson.decode`); `AreaStore` geht dann leer weiter (nur „Apps“ und „Geschäftlich“),
  legt aber vorher eine Kopie `areas.json.broken-<Zeit>` daneben, damit die nächste Änderung die Datei
  nicht unbesehen ersetzt (z. B. nach dem Zurückgehen auf eine ältere Version). Gleiche Kopien entstehen
  nicht doppelt, es bleiben höchstens drei. Scheitert die Kopie, speichert er in diesem Prozess nichts. Eine neue Fassung bekommt eine neue Nummer.
- **Datei:** `areas.json` in `filesDir`, geschrieben von `AreaStore` über `android.util.AtomicFile`: erst in
  die Nachbardatei `areas.json.new`, dann umbenennen; bricht das Schreiben ab, bleibt die vorige Fassung.
  Lesen und Schreiben laufen auf `Dispatchers.IO`, nie gleichzeitig (ein Mutex für den ganzen Prozess,
  auch wenn ein neues ViewModel liest, während das alte noch schreibt). Die Datei ist von der
  System-Sicherung ausgenommen (`data_extraction_rules.xml`), nichts verlässt das Gerät außer in einer Sicherung, die der
  Nutzer selbst ablegt (`AreaStore.BACKUP`, Abschnitt „Sicherung“).
- **Ablauf im `LauncherViewModel`:** Beim Start liest es zuerst die Datei, dann lädt es die App-Liste;
  vorher zeigt das Menü keine App, es gibt also keine Änderung, die das Lesen überschriebe. Danach
  schreibt genau ein Sammler des `StateFlow` jede neue Fassung (bei schnellen Änderungen nur die
  neueste), eine nach der anderen; so überschreibt nie eine ältere Fassung eine neuere. Ein begonnenes
  Schreiben läuft beim Schließen zu Ende (`NonCancellable`); eine Änderung, die der Sammler nicht mehr
  abgeholt hat, schreibt `onCleared` über `AreaStore.writeDetached` nach. Die Abschnitte
  rechnen im Hintergrund (`Dispatchers.Default`), wie die Suche. Die Verwaltung (`addArea`, `renameArea`, `deleteArea`,
  `moveArea`, `clearAreaIcon`, `chooseIcon`) ändert erst, nachdem die Datei gelesen ist (`editAreas`); vorher
  weist sie ab, sonst überschriebe das Lesen die Änderung. Damit das nie mit einer falschen Meldung oder einer still
  verworfenen Wahl endet, bietet die Oberfläche die Verwaltung erst an, wenn `areasReady` gilt: Die Einstellungen zeigen
  bis dahin nur die Überschrift „Bereiche“, `openIconPicker` öffnet nicht, und das App-Menü hat vorher keine Apps und damit
  keine Kopfzeilen.

## Ordner

Schritt 18 (wie in Nova): Apps lassen sich im App-Menü und auf der Startseite in Ordnern zusammenfassen. Ordner in
Ordnern und eine aufgeklappte Kachel gehören nicht dazu. Maße und Aussehen in docs/design.md, „Ordner“.

- **Modell** (`Folders`, `AppFolder` in `core`, dort getestet): Ein Ordner hat eine Kennung (wie Bereiche: 1–64 Zeichen aus
  Buchstaben, Ziffern, `-`, `_`; neu angelegt zufällig), einen Namen (bereinigt wie bei Bereichen, 1–40 Zeichen; anders
  als Bereiche nicht eindeutig, wie in Nova) und seine Apps in fester Reihenfolge (`AppKey`, jede einmal, nie leer). Im
  App-Menü gehört er zu einem Bereich (`area`), auf der Startseite liegt er auf einem Platz (`area` fehlt, der Platz trägt
  `HomeItem.Folder(id)`). Eine App steht höchstens in einem Ordner je Ort (einmal im App-Menü, einmal auf der Startseite):
  `create` und `add` nehmen sie aus anderen Ordnern desselben Orts. Wird ein Ordner leer, verschwindet er; einer mit
  einer App bleibt. Änderungen liefern `FolderEdit` (neuer Zustand, `FolderError` bei leerem oder zu langem Namen,
  unbekannter Kennung, keiner App; dann bleibt alles). `add` mit Stelle ordnet auch innerhalb um, `remove`, `rename`,
  `dissolve` und `keepHome` (nur Ordner der Startseite, die auf einem Platz liegen) wie der Name sagt. Apps, die es
  gerade nicht gibt, bleiben in ihrem Ordner stehen, wie in Bereichen und auf Plätzen; kommen sie zurück, stehen sie
  wieder da. Eine versteckte App bleibt in ihrem Ordner, das App-Menü zeigt sie dort nicht (die Startseite schon, wie auf
  einem Platz). `toString` nennt keine Namen.
- **Im App-Menü** (`Folders.arrange`, `MenuContent`): Je Abschnitt stehen die Apps, die in einem Ordner seines Bereichs
  stehen, im Ordner, die übrigen einzeln (`AreaSection.items`: `MenuItem.App` oder `MenuItem.Folder` mit den Apps, die er
  zeigt). Ein Ordner steht wie eine App alphabetisch nach seinem Namen (`AppSearch.compareLabels`, bei gleichem Namen die
  App zuerst), nicht an der Stelle seiner ersten App (Entscheidung im Schritt: so findet man ihn wie eine App, und er
  springt nicht, wenn sich seine Apps ändern). Er zeigt nur sichtbare Apps seines Bereichs (`Folders.shown`; Apps des
  Arbeitsprofils in „Geschäftlich“) und fehlt ohne solche. Gibt es seinen Bereich nicht mehr, steht er im Standardbereich
  „Apps“, wohin auch seine Apps gefallen sind (`Folders.areaOf`). Wird eine App einem anderen Bereich zugeordnet,
  verlässt sie einen Ordner ihres alten Bereichs (`LauncherViewModel.assignArea`, `createArea`). `AreaSection.apps` bleibt
  die Liste aller sichtbaren Apps des Bereichs (Zahl „N Apps“, Leiste). Akkordeon (Kachel im Raster) und Leiste (Zeile)
  zeigen `items`; A–Z (`MenuContent.Alphabet` über `MenuItem`) stellt Ordner unter den Anfangsbuchstaben ihres Namens,
  rechts ihr Bereich. Die Suche (`Results`) findet Apps in Ordnern wie alle anderen und zeigt die App, nicht den Ordner;
  der Name eines Ordners ist kein Treffer.
- **Auf der Startseite:** `LauncherViewModel.home` löst `HomeItem.Folder` gegen die Ordner auf (`HomeTile.Folder` mit den
  Apps, die es gibt, auch versteckten; ohne eine leer). Ein Ordner der Startseite besteht, solange ein Platz ihn trägt,
  und kein Platz verweist auf einen Ordner, den es nicht gibt (`core.HomeLayout.settled`). Alle Übergänge zwischen
  Plätzen und Ordnern sind reine Funktionen von `HomeLayout` in `core` (dort getestet: `moveToFolder`, `createFolder`,
  `dissolveFolder`, `moveIntoFolder`, `mergeIntoFolder`, `placeAsFolder`, `takeOutOfFolder`, dazu `withSlots` und
  `withFolders` für einfache Änderungen) und ändern beide in einem Zug; das ViewModel schreibt nur das Ergebnis
  (`editHome`, `updateSlots`, `editFolders`, alle über `commitHome`). So bleibt ein neuer Ordner auch, wenn er die einzige
  App eines anderen Ordners nimmt und dieser samt Platz verschwindet (Review 18 R1; vorher lief das über Zwischenstände,
  in denen der neue Ordner noch auf keinem Platz lag). Von der Startseite verschwindet ein Ordner durch „Auflösen“ (seine
  Apps auf Plätze) oder wenn er leer wird; „Vom Platz entfernen“ bietet sein Popup nicht (nur „Umbenennen …“ und
  „Auflösen“, wie in der Schritt-Datei), Ablegen auf ihm legt eine App hinein, eine Verknüpfung wird dort abgewiesen
  (Review 18 R4). Beim Einspielen einer Sicherung setzen die Abschnitte `home` und `folders` ihren Stand unverändert;
  erst danach stellt `settleHome` die Regel her (`Backups.afterRestore`), auch wenn die Datei keinen lesbaren Abschnitt
  `folders` hat (vor Schritt 18 erstellt oder kaputt): Ordner der Startseite ohne Platz verschwinden, Plätze ohne Ordner
  werden leer (Review 18 R6). Ebenso beim Start, sobald Plätze und Ordner gelesen sind: Sind die Ordner unlesbar
  (`FolderStore.read` liefert leer, der alte Wert liegt unter `folders_unreadable`), wird ein Platz, der noch auf einen
  zeigt, leer, statt nichts anzunehmen. Ein Ordner-Platz, dessen Apps gerade alle fehlen, sieht leer aus; eine dorthin gezogene App
  landet trotzdem in ihm, der Platz zeigt dann einen Ordner mit einer App (bewusst: die fehlenden Apps können
  zurückkommen).
- **Anlegen:** Im Popup einer App „In Ordner …“: an derselben Stelle die Ordner desselben Orts (im App-Menü die des
  Bereichs der App, auf der Startseite alle der Startseite; der aktuelle mit Haken) und „Neuer Ordner …“ (Dialog wie
  „Neuer Bereich“, `FolderDialog.New`; im App-Menü im Bereich der App, auf einem Platz an der Stelle der App).
  Wählen legt die App hinein (`moveToFolder`); aus dem Popup eines Platzes wird der Platz dabei leer. Auf der Startseite
  legt Ziehen einer App auf eine andere App mit kurzem Halten einen Ordner „Ordner“ mit beiden an (Abschnitt „Startseite“,
  Punkt „Ziehen“); Ziehen einer App auf einen Ordner legt sie hinein.
- **Öffnen und Bedienen:** Tippen auf einen Ordner öffnet ihn (`openFolder`, `LauncherViewModel.openFolder` als
  `folders.FolderView`; im App-Menü nur bei offenem App-Menü, auf der Startseite nur ohne andere Ebene) als Fläche über
  dem Inhalt (`ui.FolderSheet`): Name oben, Raster der Apps. Tippen daneben, Zurück (eigener `BackHandler`, das App-Menü
  bleibt) und Home schließen; zeigt der Ordner nichts mehr (aufgelöst, leer, Apps verschwunden), schließt er ganz. In
  einer Zelle startet Tippen die App, langes Drücken öffnet ihr Popup (`AppPopup.folder` ist die Kennung des Ordners) mit
  „Aus Ordner entfernen“ (`removeFromFolder`; im App-Menü steht die App danach einzeln, auf der Startseite ist sie nur
  noch, wo sie sonst liegt, wie in Nova); aus einem Ordner der Startseite fehlen dort die Einträge des App-Menüs
  („Bereich …“, „Verstecken“, „Auf die Startseite“). Ziehen nach dem langen Drücken (`folderHold`, wie `tileHold`)
  schließt das Popup: Loslassen über einer anderen App ordnet um (`moveInFolder`: an deren Stelle). Aus der Fläche
  gezogen verlässt die App im App-Menü den Ordner; auf der Startseite hängt sie, sobald der Finger die Fläche verlässt,
  über den Plätzen (`AppHold.startOutOfFolder`, die Fläche blendet aus, bleibt aber offen, weil ihre Zelle die Berührung
  misst) und landet auf dem Platz unter dem Finger (`takeOutOfFolder`: wie `place`, auf einem anderen Ordner in ihm, über
  einer App kurz gehalten in einem neuen Ordner; auf dem eigenen Ordner oder außerhalb ändert sich nichts).
- **Umbenennen und Auflösen:** Langes Drücken auf einen Ordner (im App-Menü sein Menü am Eintrag, auf der Startseite das
  Popup des Platzes, `ui.FolderMenuItems`): „Umbenennen …“ (Dialog vorbelegt, `FolderDialog.Rename`) und „Auflösen“. Im
  App-Menü stehen die Apps danach einzeln; auf der Startseite liegt die erste App, die es gibt, auf dem Platz des
  Ordners, die übrigen auf freien Plätzen in der Reihenfolge Schnellzugriffe, dann Dock (`HomeSlots.spread`); was keinen
  Platz findet, bleibt nur im App-Menü. Die Dialoge hängen am ViewModel (`folderDialog`) und überleben das Popup.
- **Punkte:** Ein Ordner trägt den Benachrichtigungspunkt, wenn eine der Apps, die er zeigt, einen hat; gedämpft für
  Bedienungshilfen „pausiert“, wenn alle seine Apps pausiert sind.
- **Speicher** (`folders.FolderStore`, Form in `core.FoldersJson`, dort getestet): SharedPreferences `folders` unter
  `folders`, ohne Ordner fehlt der Wert:

  ```json
  {"version":1,"folders":[{"id":"kennung","name":"Spiele","area":"apps","apps":["paket/klasse#0"]},{"id":"kennung2","name":"Ordner","apps":["paket/klasse#0"]}]}
  ```

  Neue Datei statt eines Felds in `areas.json`: Die Ordner sind ein eigener Abschnitt der Sicherung, und `areas.json`
  behält seine Fassung. Lesen wirft nie: Unbekannte Felder zählen nicht, kaputte Ordner (falscher Typ, fehlendes Feld,
  ungültige Kennung, ungültiger Name oder Bereich, doppelte Kennung, keine lesbare App) fallen einzeln weg, kaputte oder
  doppelte Apps ebenso (`Folders.of`). Ein kaputter Text oder eine andere Fassung bleibt unter `folders_unreadable`
  liegen, die Ordner sind dann leer (wie bei den eigenen Namen). Gelesen beim Start im Hintergrund, geschrieben auf dem
  Main-Thread mit `apply`; bis gelesen ist, rechnen App-Menü und Startseite nicht (sonst stünden Apps nach einem
  Kaltstart kurz außerhalb ihrer Ordner), und keine Änderung an Ordnern geht durch. Von der System-Sicherung
  ausgenommen (`data_extraction_rules.xml`); Sichern als Datei über `FolderStore.BACKUP` (Abschnitt „Sicherung“).
- **Bedienungshilfen:** Ein Ordner heißt „Name, Ordner mit N Apps“, Tippen „Ordner öffnen“, langes Drücken „Ordner
  bearbeiten“ (App-Menü) bzw. wie jeder Platz (Startseite). Die Fläche des offenen Ordners trägt den Namen als
  Überschrift, das Tippen daneben heißt „Ordner schließen“; Zellen wie Apps im App-Menü. Darunter liegende Ebenen sind
  so lange verborgen.
- **Nur am Gerät prüfbar:** (1) Anlegen über „In Ordner …“ im App-Menü und auf einem Platz, Öffnen, Umbenennen und
  Auflösen in allen vier Layouts und auf der Startseite. (2) App auf andere App ziehen und kurz halten (Platz hebt sich
  stärker hervor, Haptik), dann loslassen: Ordner mit beiden; App auf einen Ordner ziehen: in ihm. (3) Im offenen Ordner
  umordnen, im App-Menü herausziehen, auf der Startseite auf einen Platz herausziehen. (4) Nach Neustart und nach
  „Wiederherstellen …“ sind alle Ordner wieder da.

## App-Menü

Vier wählbare Layouts (Vorgabe, docs/plan.md); sie unterscheiden sich nur ohne Suche. Logik in `core`
(`MenuLayout`, `MenuContent`, `AlphabetIndex`, `OpenAreas`, `RailSelection`), Zeichnen in `ui.AppMenu` (Rahmen,
Suchfeld, Trefferliste, Zeilen) und `ui.MenuLayouts` (die drei Ansichten ohne Suche). Maße in docs/design.md.

| Layout (`MenuLayout`, Kennung) | Suchfeld | ohne Suche (`MenuContent`) |
| --- | --- | --- |
| 1b Akkordeon (`ACCORDION`, `accordion`) | oben | `Sections`: je Bereich eine Kopfzeile, aufgeklappt ein Raster mit 5 Spalten |
| 1c A–Z (`ALPHABET`, `alphabet`) | oben | `Alphabet`: alle sichtbaren Apps nach Anfangsbuchstaben, Buchstabenleiste rechts |
| 4c Leiste links (`RAIL_LEFT`, `rail-left`) | unten | `Sections`: Leiste der Bereiche links, daneben die Apps des gewählten |
| 4c Leiste rechts (`RAIL_RIGHT`, `rail-right`) | unten | wie links, nur die Leiste steht rechts; Überschrift und Zeilen bleiben linksbündig |

- **Gemeinsam:** Mit Suchtext zeigt jedes Layout dieselbe Trefferliste (`Results`, ohne Überschriften, Enter startet
  den besten Treffer). Starten, langes Drücken (Popup, Punkt „Popup einer App“; „Umbenennen …“ und „Symbol ändern …“
  aus Schritt 20), Pull-to-close, versteckte Apps,
  Hinweise „Arbeit“ und „Klon“, gedämpfte Apps eines pausierten Profils und Benachrichtigungspunkte gelten in jedem
  Layout; die Bereiche (auch „Geschäftlich“, ohne Eingriff zuletzt) stehen überall in ihrer Reihenfolge, eine Änderung
  gilt sofort in allen Layouts. Die Musik-Karte steht je nach Layout unter dem Suchfeld oder (Leiste) über
  dem Namen jedes gewählten Bereichs (Abschnitt „Benachrichtigungen und Musik“).
- **Bereiche bearbeiten** (Schritt 14): Langes Drücken auf die Kopfzeile eines Bereichs (Akkordeon) bzw. seinen Knopf
  (Leiste) öffnet dort ein Menü (`ui.AreaMenuItems`, dasselbe wie in den Einstellungen): „Umbenennen …“ (Dialog wie
  „Neuer Bereich“, Name vorbelegt mit dem Cursor am Ende, `ui.AreaNameDialog`), „Symbol …“ (Symbol-Auswahl, Abschnitt „Symbole“), „Symbol
  entfernen“ (nur mit Symbol), „Nach vorn“ und „Nach hinten“ (`Areas.moveAmong` unter den gezeigten Abschnitten; am
  Anfang bzw. Ende fehlt der Eintrag) und „Löschen“ (nicht bei „Apps“ und „Geschäftlich“; Rückfrage „„Name“ löschen?“,
  die Apps gehen nach „Apps“). Die Dialoge hängen am App-Menü (`ui.AreaEditor`), nicht an der Kopfzeile. In A–Z gibt
  es keine Kopfzeilen und damit kein Menü eines Bereichs. Wo sonst das Kürzel steht (Kachel der Kopfzeile, Knopf der
  Leiste), steht das Symbol des Bereichs (`ui.AreaGlyph`); fehlt es oder lässt es sich nicht zeichnen, das Kürzel.
- **Popup einer App** (Schritt 16, `ui/AppPopup.kt`, Lage und Maße in docs/design.md): Langes Drücken auf eine App
  (alle vier Layouts und die Treffer; `LaunchTarget` mit `clickable` und dahinter `appHold`, `ui/SlotDrag.kt`) wartet
  wie `slotDrag` die Zeit für langes Drücken ab, ohne etwas zu verbrauchen, dann Haptik `LongPress` und
  `openAppPopup(app, Lage der App in der Wurzel)` (`LauncherViewModel.appPopup`, nur bei offenem App-Menü ohne
  Symbol-Auswahl). `LauncherScreen` zeichnet das Popup über allen Ebenen im selben Fenster (kein eigenes Fenster: So
  läuft die Berührung weiter und kann in ein Ziehen übergehen): `AppPopupLayer` legt es über oder unter die App
  (`core.PopupPlacement`, dort getestet: darüber, wenn es dort passt, sonst darunter, sonst auf die Seite mit mehr Platz
  und scrollend; nie über den Rand der sicheren Fläche). Dahinter liegt eine unsichtbare Fläche: Eine Berührung daneben
  schließt das Popup und erreicht nichts darunter. Zurück schließt nur das Popup (eigener `BackHandler`), Home alles.
  Ändert sich die Fläche bei offenem Popup (Drehen ohne Neustart, Tastatur, Fenstergröße), schließt es ebenfalls, denn
  die gemerkte Lage der App stimmte nicht mehr (`AppPopupLayer` vergleicht Größe und Ränder der sicheren Fläche mit
  denen beim Öffnen). Die Lage liegt als Compose-`Rect` im Zustand des ViewModels (`AppPopup.anchor`). Inhalt von oben: die Verknüpfungen, eine Linie, dann `ui.AppActions` („App-Info“, „Umbenennen …“, „Symbol ändern …“,
  „In Ordner …“ (Schritt 18, Abschnitt „Ordner“), „Bereich …“ (nicht für Arbeits-Apps), „Verstecken“, „Auf die
  Startseite“, „Deinstallieren“). Auf der Startseite zeigt dasselbe `AppActions` mit dem Platz
  „App-Info“, „Vom Platz entfernen“ und „Deinstallieren“; so zeigen App-Menü und Startseite dieselbe Liste, und
  Einträge späterer Schritte kommen an beiden Stellen an. Liegt auf dem Platz eine Verknüpfung (Schritt 17), zeigt das
  Popup ihren Namen als Titel und nur „Vom Platz entfernen“ (`ShortcutSlotActions`). Der Dialog „Neuer Bereich“ hängt an `LauncherScreen` (überlebt
  das Popup). Die übrigen Listen (versteckte Apps) behalten ihr kleines Menü am Eintrag.
- **Verknüpfungen** (`apps.AppShortcuts`): `LauncherApps.getShortcuts` mit `FLAG_MATCH_MANIFEST | FLAG_MATCH_DYNAMIC`
  für Paket, Activity und Profil der App, nur aktive mit Namen (kurz, sonst lang), Auswahl und Reihenfolge wie
  Launcher3 (`core.ShortcutOrder`, getestet: Manifest vor dynamisch, dann `rank`, höchstens 4; sind es mehr, ersetzen
  bis zu 2 dynamische die letzten aus dem Manifest). Das Symbol (`getShortcutIconDrawable` in Bildschirmdichte) wird
  weiß wie die Stufen 2–3 aus „Symbole“ (`AppIcons.whiteIcon`, seit Schritt 17 in 48 dp geladen und in 24 dp gezeigt,
  dasselbe Bild trägt ein Platz der Startseite), ohne Symbol bleibt die Fläche leer. Jede Verknüpfung trägt ihren
  Verweis für einen Platz (`AppShortcut.item`, Profil über `UserManager.getSerialNumberForUser`). Gelesen wird
  in `LauncherViewModel.popupShortcuts` im Hintergrund (`mapLatest` auf die App des offenen Popups, App-Menü oder
  belegter Platz), nur solange es offen ist und nur im Speicher; die Oberfläche zeigt sie nur, wenn sie zur App des
  Popups gehören (`PopupShortcuts.app`). Ohne `hasShortcutHostPermission` (Atrium nicht Standard-Startbildschirm)
  fehlt der Block ohne Hinweis, ebenso bei gesperrtem oder pausiertem Profil. Tippen ruft `LauncherApps.startShortcut`
  mit der Lage der Zeile; gelingt es, schließt alles (`goHome`), sonst (Verknüpfung weg, Profil pausiert, nicht mehr
  Standard) „Die Verknüpfung lässt sich gerade nicht öffnen“. Namen von Verknüpfungen (oft Kontakte oder Chats) werden
  nie gespeichert oder geloggt; Fehler loggen nur ihre Art. **Auf die Startseite** (Schritt 17): Langes Drücken auf
  eine Zeile (Haptik `LongPress`) und Ziehen über die Touch-Schwelle legt die Verknüpfung wie eine App auf einen Platz
  (`tileHold` hinter dem `clickable` der Zeile, `AppHold`; Abschnitt „Startseite“, Punkte „Ziehen“ und
  „Verknüpfungen“); ohne Ziehen geschieht nach dem Loslassen nichts. Bedienungshilfen bekommen an der Zeile die Aktion
  „Auf die Startseite“, die einen Platz wählen lässt (`startPlacing`). Atrium heftet sie dabei selbst an.
- **Deinstallieren:** nur bei `InstalledApp.removable` (Abschnitt „Apps“). `MainActivity.uninstall` startet
  `Intent.ACTION_DELETE` mit `package:<paket>` und `Intent.EXTRA_USER` (Profil der App, auch Arbeitsprofil) in eigener
  Aufgabe wie Launcher3 (`FLAG_ACTIVITY_NEW_TASK`, `FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS`); ohne Dialog des Systems eine
  kurze Meldung. Dafür `REQUEST_DELETE_PACKAGES` (Abschnitt „Berechtigungen“). Das App-Menü bleibt offen; bestätigt der
  Nutzer, verschwindet die App über das Neuladen bei `LauncherApps.Callback`.
- **Auf die Startseite:** Der Eintrag schließt das App-Menü und lässt auf der Startseite einen Platz wählen (Abschnitt
  „Startseite“, Punkt „Platz wählen“); so ist es auch ohne Ziehen erreichbar. **Ziehen:** Bewegt sich der Finger nach
  dem langen Drücken über die Touch-Schwelle (`core.AppDrag`, getestet), schließt das Popup, das App-Menü blendet aus
  (`SlotDragState.menuHidden`, Deckkraft 0 in 150 ms, die Unschärfe und die Tastatur der Suche gehen mit; bis es ganz
  geschlossen ist) und die App hängt am Finger über der Startseite (`IncomingIcon`). Solange es ausgeblendet ist, nimmt
  das App-Menü außer dem ziehenden Finger keine Berührung an (`blockWhileHidden` verbraucht sie vor dem Inhalt, nach
  `SlotDragState.blocksMenuTouch`; kein Tippen, kein zweites Popup, kein Scrollen, auch nicht mit einem zweiten Finger),
  ist für Bedienungshilfen verborgen, und `HomeDragActions` lässt kein zweites Popup öffnen. Loslassen über einem der 13
  Plätze legt sie ab (ein belegter wird ersetzt, `AppDrag.release`), anderswo und bei einem vom System abgebrochenen
  Ziehen ändert sich nichts; danach ist das App-Menü zu und verschwindet ohne Ausblend-Animation (es ist schon
  unsichtbar und verdeckte sonst die Startseite). Wird es geöffnet, bevor es ganz geschlossen ist, ist es wieder zu
  sehen (`SlotDragState.menuOpened`). Verschwindet die Zeile mitten im Ziehen (Home-Taste), bricht es ohne Änderung ab.
  Getestet ohne Oberfläche: `SlotDragState` (`app/src/test`, `SlotDragStateTest`) und die Sperren von
  `HomeDragActions` (`HomeDragActionsTest`).
- **Bedienungshilfen im Popup:** Die Karte ist ein eigener Bereich (`paneTitle`) mit dem Namen der App als Titel (mit
  „Arbeit“ bzw. „Klon“; auf einem Platz ohne App „Leerer Platz“), TalkBack kündigt ihn beim Öffnen an; alle Zeilen
  sind erreichbar, „Schließen“ (`dismiss`) schließt. Die Liste darunter (App-Menü bzw. Startseite) ist so lange
  verborgen. Das lange Drücken einer App heißt für Bedienungshilfen „Menü öffnen“. Prüfpunkt am Gerät (Review 16, R5):
  Der Fokus wird nicht ausdrücklich ins Popup gesetzt; wohin TalkBack nach „Menü öffnen“ springt (der fokussierte
  Knoten verschwindet unter dem Popup), ist nur dort zu sehen.
- **Layout im Inhalt:** `MenuContent` trägt das Layout, für das er gerechnet ist (`layout`); die Oberfläche zeichnet
  danach, nicht nach der neuesten Wahl. So passen Suchfeld und Inhalt auch zusammen, solange der neue Inhalt im
  Hintergrund noch rechnet.
- **Wahl und Speicherung:** auf der Einstellungsseite (Abschnitt „Einstellungen“) unter „App-Menü“ die vier Layouts,
  das aktive mit Haken; die Seite bleibt nach der Wahl offen. Bis Schritt 08 stand die Auswahl im Startmenü.
  `LauncherViewModel.setLayout` gilt sofort.
  `settings.MenuLayoutStore` legt die Kennung in den SharedPreferences `settings` unter `menu_layout` ab. Gelesen
  wird beim Start des ViewModels auf `Dispatchers.IO` (eine Wahl vor dem Ende des Lesens bleibt); bis dahin rechnet
  das Menü nicht, damit es nach einem Kaltstart nicht kurz im Standard-Layout erscheint. Geschrieben bei
  jeder Wahl auf dem Main-Thread mit `apply`: sofort im Speicher und in der Reihenfolge der Aufrufe, auf die Platte im
  Hintergrund. Ohne oder mit unbekannter Kennung gilt `MenuLayout.DEFAULT` (1b Akkordeon). Von der System-Sicherung
  ausgenommen wie `areas.json`.
- **Akkordeon:** Welche Bereiche offen sind, hält das ViewModel als `OpenAreas` (Schlüssel der Abschnitte), solange
  es lebt; nicht gespeichert. Ohne Eingriff ist der erste Bereich offen; das erste Auf- oder Zuklappen schreibt den
  ganzen Zustand fest, mit den Abschnitten, die die Oberfläche gerade zeigt. „Geschäftlich“ klappt wie jeder Bereich, rechts „Arbeitsprofil“ statt der Zahl.
- **A–Z** (`AlphabetIndex`): Anfangsbuchstabe ist das erste sichtbare Zeichen des Namens (Leer- und Formatzeichen am
  Anfang zählen nicht), in Kompatibilitätsform (NFKD: Ligaturen, Vollbreite), groß und ohne Akzente wie in
  `AppSearch.normalize` (Ä → A, ß → S); lateinische Buchstaben
  ohne Zerlegung zählen zu ihrem Grundbuchstaben (Æ, Ø, Œ, Ł, Đ, Ð, ı). Alles andere (Ziffern, Satzzeichen, Symbole,
  andere Schriften, leerer Name) steht unter „#“, vorn. Die Abschnitte folgen der Leiste (`#`, A–Z), innerhalb bleibt
  die Sortierung der Suche. `headerIndex`/`headerIndexAt` rechnen in der flachen Liste (Überschrift plus Apps je
  Abschnitt) für Sprünge und für die festsitzende Überschrift. Die Leiste (`AlphabetIndex.BAR`) verteilt 27 Zeichen
  gleichmäßig, `barLetterAt` wandelt die Lage beim Tippen oder Ziehen in einen Buchstaben; ohne Apps keine Funktion.
  Ist zu wenig Höhe für alle Zeichen (unter 14 dp je Zeichen, z. B. bei offener Tastatur), fällt die Leiste weg.
  Jede Zeile nennt rechts den Bereich (`Areas.titleOf`, Arbeits-Apps „Geschäftlich“).
- **Leiste:** Der gewählte Bereich ist `RailSelection` im ViewModel (nicht gespeichert), zuerst der erste.
  Verschwindet der gewählte Abschnitt (leer, versteckt, gelöscht), setzt ein Sammler von App-Liste und Bereichen die
  Wahl zurück (`refresh`), gleich welches Layout und welche Suche gerade gilt: wieder der erste, auch wenn der alte
  zurückkommt. Jeder Bereich hat einen eigenen Listenzustand und beginnt oben; die Leiste rollt zum gewählten Knopf,
  wenn er nicht sichtbar ist.
- **Bedienungshilfen:** Kopfzeilen des Akkordeons sind Überschriften mit dem Zustand „aufgeklappt“ oder
  „zugeklappt“ und der Aktion „Aufklappen“ bzw. „Zuklappen“, die Zahl heißt „N Apps“; Leistenknöpfe sind Reiter mit
  dem Namen des Bereichs (Kürzel und Symbol werden nicht vorgelesen); beide tragen die Aktion „Bereich bearbeiten“
  (langes Drücken); Buchstaben der Leiste sind Knöpfe („Springen“), ohne Apps
  „keine Apps“ und deaktiviert; „#“ heißt „Ziffern und andere Zeichen“. Im Raster des Akkordeons steht der Hinweis
  „Arbeit“ oder „Klon“ nur für Bedienungshilfen im Namen.

## Einstellungen

Schritt 08: Seite `ui.SettingsPage` über dem Startbildschirm, geöffnet über „Einstellungen“ im Startmenü (an der Stelle
des früheren „Layout des App-Menüs“). Maße in docs/design.md („Einstellungen“).

- **Ebene:** wie „Versteckte Apps“ (Abdunklung, Titel, scrollbare Liste, `blockTouchesBelow`); ob sie offen ist, hält das
  ViewModel (`settingsOpen`). Zurück, Home-Taste (`goHome`) und Ziehen am Listenanfang schließen sie; `openMenu` schließt
  sie ebenso. Solange sie offen ist, öffnen sich weder Startmenü noch das Menü eines Platzes, und die Startseite ist für
  Bedienungshilfen ausgeblendet (`covered`).
- **App-Menü:** die vier Layouts (Abschnitt „App-Menü“, „Wahl und Speicherung“), darunter „Unschärfe“, „Abdunklung“ und
  „Standard“ (Abschnitt „Hintergrund des App-Menüs“).
- **Bereiche** (Schritt 14, `ui.areaSettings` in `ui/AreaSettings.kt`, direkt nach „App-Menü“): alle Bereiche in ihrer
  Reihenfolge, „Geschäftlich“ nur mit Arbeitsprofil (`LauncherViewModel.workProfile`: es gibt Apps mit
  `ProfileKind.WORK`), je Zeile Kachel mit Symbol oder Kürzel (`ui.AreaTile`), Name (bei „Geschäftlich“ darunter
  „Arbeitsprofil“) und rechts ein Griff. Langes Drücken auf den Griff hebt die Zeile an (Haptik), Ziehen ordnet um: Die
  Zeile folgt dem Finger und tauscht den Platz, sobald sie eine halbe Zeile über die Nachbarin hinaus ist (Zeilen fest
  60 dp hoch, zweizeilig wie alle Bereichszeilen, Schritt 24; Rechnung in `RowDrag` in `core`, dort mit
  `Areas.moveAmong` zusammen getestet). Ragt die gezogene Zeile in
  den Rand oben oder unten der Seite (56 dp) und liegen dort noch Zeilen verborgen, scrollt die Seite mit (je Bild bis
  10 dp, je tiefer im Rand desto schneller, `RowDrag.autoScroll`), und die Zeile rückt um das Gescrollte nach. Beim
  Loslassen wird einmal verschoben (`moveArea` mit den Schritten unter den gezeigten Zeilen); die
  eigene Reihenfolge der Liste gilt, bis die geänderten Bereiche ankommen, damit nichts zurückspringt. Tippen auf eine
  Zeile öffnet das Menü des Bereichs (wie im App-Menü, ohne „Nach vorn“/„Nach hinten“). Darunter „Neuer Bereich …“
  (derselbe Dialog wie im App-Menü, ohne App). Dialoge außerhalb der Liste (`ui.AreaDialogs`), damit sie beim Scrollen
  bleiben. Jede Änderung gilt sofort in allen Layouts und wird wie jede andere Änderung der Bereiche gespeichert. Bis die
  Bereiche gelesen sind (`areasReady`, Kaltstart), steht nur die Überschrift da.
- **Gesten** (Schritt 19, `ui.gestureSection` in `ui/GestureSection.kt`, nach „Bereiche“): „Nach unten wischen:
  Benachrichtigungen“ und „Doppeltippen: Bildschirm sperren“ (Schalter, Standard an, `setGestureSettings`), darunter
  „Bedienungshilfe“ mit dem Zustand „an“ oder „aus“ (`GestureBridge.connected`, wechselt sofort beim Ein- und
  Ausschalten); Tippen öffnet die Bedienungshilfen des Systems. Speicher und Wege: Abschnitt „Gesten“.
- **Sicherung** (Schritt 13, `ui.backupSection` in `ui/BackupSection.kt`, am Ende der Seite nach den Kalendern): „Sichern
  …“ und „Wiederherstellen …“ (Zeilen wie „Kalender freigeben“, für Bedienungshilfen Knöpfe). Ablauf, Rückfrage und
  Fehler im Abschnitt „Sicherung“.
- **Lizenzen** (Schritt 22, `ui.licenseSection` in `ui/LicenseSection.kt`, ganz am Ende nach „Sicherung“): „Lucide-Symbole“
  (Zeile wie „Sichern …“) öffnet einen Dialog mit dem Lizenztext von Lucide (`assets/lucide/LICENSE.txt`, im Hintergrund
  gelesen, scrollt; Knopf „OK“, Zurück schließt ebenso). Ob er offen ist, hält die Seite selbst (wie die Dialoge der
  Bereiche); ist der Text nicht lesbar, steht dort „Der Lizenztext lässt sich gerade nicht lesen.“.
- **Kalender:** zuerst die Zahlen „Tage voraus“ (1–31, Standard 7), „Ganztägig höchstens“ und „Mit Uhrzeit höchstens“
  (0–10, Standard 3 und 5) mit „−“ und „+“, dann die Auswahl der Kalender. Grenzen, Standardwerte und das Ziehen auf die
  Grenzen stehen in `AgendaOptions` (`core`, dort getestet); die Oberfläche schaltet „−“ bzw. „+“ an der Grenze aus. Ohne
  Berechtigung steht statt der Auswahl „Kalender freigeben“ (wie auf der Startseite, `allowCalendar`); die Zahlen bleiben
  einstellbar.
- **Auswahl der Kalender** (`CalendarChoice` in `core`, dort getestet): `null` heißt „Wie in der Kalender-App“ (die dort
  sichtbaren, auch neu hinzukommende), sonst eine Menge von Kalender-IDs (auch in der Kalender-App ausgeblendete; leer:
  keine Termine). Angehakt ist ohne eigene Auswahl, was sichtbar ist, sonst was gewählt ist. Der erste Haken, den der
  Nutzer ändert, beginnt die eigene Auswahl bei den sichtbaren; ab dann sind neue Kalender nicht von selbst dabei. Bei
  jeder Änderung fallen IDs heraus, die es nicht mehr gibt; bis dahin liefern gelöschte Kalender einfach nichts.
  „Wie in der Kalender-App“ antippen setzt auf `null` zurück; abwählen lässt es sich nicht (dafür einen Kalender
  antippen). Reihenfolge der Liste: Konto, dann Name, ohne Unterschied der Schreibweise.
- **Kalender des Geräts** (`CalendarReader.calendars`): `CalendarContract.Calendars` mit nur `_ID`,
  `CALENDAR_DISPLAY_NAME`, `ACCOUNT_NAME` und `VISIBLE` (`DeviceCalendar`). Gelesen nur, solange die Seite offen ist:
  beim Öffnen und bei jeder Meldung der `CalendarSource` (sie beobachtet `CalendarContract.CONTENT_URI` mit Nachfahren,
  also auch die Kalender), auf `Dispatchers.IO` über einen eigenen Kanal mit `CONFLATED`. Beim Schließen vergisst das
  ViewModel die Liste (`calendars` ist dann `null`); ein Lesen, das erst danach fertig wird, wird verworfen. Damit die
  Kalenderzeilen nicht mitten in der Ausblend-Animation verschwinden, zeigt die Seite beim Ausblenden die zuletzt
  gezeigte Liste weiter (`keptWhileClosing` in `LauncherScreen`); gemerkt wird sie nur im Inhalt der Ebene und mit ihm
  vergessen, sobald das Ausblenden endet. Ein Fehler wird nur mit der Klasse der Ausnahme geloggt; die vorige Liste
  bleibt, gibt es noch keine, meldet `calendarsUnreadable` das der Seite („Kalender lassen sich gerade nicht lesen“
  statt einer leeren Liste, zurückgesetzt beim nächsten gelungenen Lesen und beim Schließen). Ein Kalender ohne
  Anzeigenamen heißt „(Ohne Namen)“.
- **Wirkung:** Jede Änderung gilt sofort. Höchstzahlen rechnet `agenda` ohne neues Lesen neu; Zeitraum und Auswahl
  lesen die Termine neu (das Fenster hängt am Zeitraum). Höchstzahlen sind Obergrenzen: Was über dem Dock keinen Platz
  hat, entfällt von unten her (Abschnitt „Kalender“, „Lage“), bei hohen Zahlen also zuerst Termine mit Uhrzeit.
- **Speicher** (`settings.CalendarSettingsStore`, Speicherform in `CalendarSettingsCodec`, ohne Gerät getestet):
  SharedPreferences `settings` wie `MenuLayoutStore`; `calendar_days`, `calendar_max_all_day` und `calendar_max_timed`
  als Zahl, `calendar_ids` als Text mit den IDs aufsteigend, durch Kommas getrennt (leerer Text: keine Kalender); fehlt
  der Schlüssel, gilt „Wie in der Kalender-App“. Nur IDs und Zahlen, nie Namen oder Konten. Unlesbare Werte (anderer
  Typ, kaputter Text) gelten als Standard, Zahlen außerhalb der Grenzen werden gezogen. Gelesen beim Start auf
  `Dispatchers.IO` (über `getAll`); bis dahin ändert das ViewModel keine Einstellung und liest keine Termine. Geschrieben
  wird bei jeder Änderung auf dem Main-Thread mit `apply`, alle vier Schlüssel (`calendar_ids` wird bei „Wie in der
  Kalender-App“ entfernt). Von der System-Sicherung ausgenommen
  (`data_extraction_rules.xml`); Sichern und Wiederherstellen als Datei im Abschnitt „Sicherung“ (Kalender-IDs dort
  auf das Gerät gezogen).
- **Bedienungshilfen:** Titel und Abschnitte sind Überschriften, Layouts Auswahlknöpfe (`Role.RadioButton` in einer
  `selectableGroup`), „Wie in der Kalender-App“ und die Kalender Kontrollkästchen (`Role.Checkbox`, Konto mit
  vorgelesen). Bei den Zahlen liest der Name den Wert mit („Tage voraus: 7“, `liveRegion`, also auch nach jeder
  Änderung); „−“ und „+“ heißen „Tage weniger“, „Tage mehr“, „Ganztägige weniger“, „Ganztägige mehr“, „Mit Uhrzeit
  weniger“ und „Mit Uhrzeit mehr“ und sind an der Grenze deaktiviert. Der Haken „✓“ selbst wird nicht vorgelesen. Zeilen
  der Bereiche sind Knöpfe („Bereich bearbeiten“) mit den Aktionen „Nach oben verschieben“ und „Nach unten verschieben“
  statt des Ziehens (am Anfang bzw. Ende ohne); Griff, Kachel und Symbol sind stumm.

## Sicherung

Schritt 13 (wie in Nova): Die ganze Einrichtung lässt sich als Datei sichern und wiederherstellen (neues Handy,
Neuinstallation). Die Datei legt der Nutzer selbst ab, über die Dateiauswahl des Systems; Atrium schickt nichts ins Netz,
Android Auto Backup bleibt aus (`data_extraction_rules.xml`). Automatische Sicherung, Cloud und Import aus Nova gehören
nicht dazu (Entscheidung vom 11.12.2026). Oberfläche: Einstellungen, Abschnitt „Sicherung“; Maße in docs/design.md.

- **Format** (`Backup` in `core`, dort getestet): eine JSON-Datei in UTF-8, höchstens 1 MiB (`Backup.MAX_BYTES`).
  Beispiel (erfundene Pakete, gekürzt):

  ```json
  {
    "format": "atrium-backup",
    "version": 1,
    "appVersion": "0.2.0",
    "appBuild": 42,
    "created": "2026-12-12T13:05:00Z",
    "sections": {
      "areas": { "version": 1, "areas": [ { "id": "apps", "name": "Apps" } ], "assignments": {}, "hidden": [] },
      "home": { "dock_0": "org.example.mail/org.example.mail.MainActivity#0" },
      "folders": { "version": 1, "folders": [ { "id": "kennung", "name": "Spiele", "area": "apps", "apps": [ "org.example.game/org.example.game.Start#0" ] } ] },
      "app_overrides": { "version": 1, "apps": { "org.example.mail/org.example.mail.MainActivity#0": { "name": "Post" } } },
      "menu_layout": { "menu_layout": "accordion" },
      "menu_backdrop": { "menu_blur_dp": 48, "menu_dim_percent": 55 },
      "calendar": { "calendar_days": 7, "calendar_ids": "3,7", "calendar_max_all_day": 3, "calendar_max_timed": 5 },
      "gestures": { "gesture_double_tap": true, "gesture_swipe_down": true }
    }
  }
  ```

  `format` und `version` (Formatversion, `Backup.VERSION`) bleiben in jeder Fassung; eine neue Fassung bekommt eine neue
  Nummer. `appVersion`, `appBuild` und `created` (UTC, auf die Sekunde) dienen nur der Übersicht; sind sie unlesbar,
  fehlen sie dort. Je Store ein Abschnitt in **dessen** Speicherform (`BackupSection`: Name und ein Paar aus Schreiben und
  Lesen, das der Store vorgibt): `areas` wie `areas.json` (`AreasJson`), `app_overrides` wie der Wert `overrides`
  (`AppOverridesJson`), `folders` wie der Wert `folders` (`FoldersJson`, Schritt 18), die Stores in SharedPreferences (`home`, `menu_layout`, `menu_backdrop`, `calendar`, `gestures`)
  ihre Schlüssel und Werte als JSON-Objekt (`StoredValues`: Text, Wahrheitswert, ganze Zahl; zurück wie aus
  `SharedPreferences.getAll`, gelesen mit dem Codec des Stores). Neue Felder eines Stores kommen so von selbst in die
  Sicherung; die Sicherung selbst kennt kein Format eines Stores. Die Datei ist eingerückt, damit sie lesbar bleibt.
- **Lesen** (`Backup.decode`, wirft nie): größer als 1 MiB: `TOO_LARGE` (die Datei wird nur bis 1 MiB und ein Byte
  gelesen, jeder Lesevorgang ist auf den Rest begrenzt, `BackupFiles.readAtMost`); kein UTF-8, kein JSON-Objekt, ohne
  `"format": "atrium-backup"` oder ohne ganze Zahl ab 1 als `version`: `NOT_A_BACKUP`; eine größere `version` (jeder
  Größe, auch jenseits von `Int`): `NEWER_VERSION`. Dann wird nichts übernommen. Sonst liest jeder bekannte
  Abschnitt sich selbst, nachsichtig wie sein Store (kaputte Einträge fallen einzeln weg, kaputte Werte gelten als
  Standard); ist er als Ganzes nicht lesbar (falscher Typ, andere Fassung seiner Speicherform, Ausnahme des Stores),
  kostet das nur ihn (`broken`). Unbekannte Abschnitte aus neueren Versionen werden übersprungen (`unknown`), fehlende
  (ältere Version) lassen den jetzigen Zustand stehen (`missing`). Bleibt kein lesbarer bekannter Abschnitt:
  `NOTHING_TO_RESTORE`. Ein Byte-Order-Mark vorn ist erlaubt.
- **Abschnitte** (`LauncherViewModel.backupEntries`, in der Reihenfolge der Übersicht): Bereiche und versteckte Apps
  (`areas`), Plätze der Startseite (`home`), Ordner im App-Menü und auf der Startseite (`folders`, Schritt 18; die Plätze
  verweisen aus `home` auf ihre Ordner, beide werden unverändert gesetzt und erst nach allen Abschnitten abgeglichen,
  `Backups.afterRestore`, Abschnitt „Ordner“), eigene Namen und Symbole (`app_overrides`), Layout des App-Menüs
  (`menu_layout`), Hintergrund des App-Menüs (`menu_backdrop`), Kalender-Optionen (`calendar`), Gesten (`gestures`).
  Die Plätze setzt `LauncherViewModel.restoreSlots` über `commitHome` wie jede Änderung (Code-Review): Verknüpfungen, die
  danach auf keinem Platz mehr liegen, heftet Atrium ab; die, die vorher auf keinem Platz lagen, heftet es an (`pinLater`,
  Abschnitt „Startseite“, Punkt „Verknüpfungen“), sonst fände das Lesen sie nie. Was sich nicht anheften lässt (App
  fehlt, Verknüpfung unbekannt oder deaktiviert, Profil weg oder pausiert, Atrium nicht Standard-Startbildschirm), wird
  wie beim Ablegen aus dem Popup leer, mit einem Hinweis für alle zusammen. Entscheidung: lieber ein sichtbar leerer
  Platz als ein Verweis, der nie angeheftet wird und dauerhaft leer aussieht; kommt die App später, legt man die
  Verknüpfung neu ab.
  Nicht dabei, weil gerätebezogen oder nur im Speicher: ob nach der Kalender-Berechtigung gefragt wurde, offene Bereiche
  im Akkordeon, Zustand des Auto-Updates, das in Atrium gewählte Hintergrundbild und seine Kopie (Schritt 21: ein Bild,
  kein Wert; es liegt beim System und in `noBackupFilesDir`, auf einem anderen Gerät wählt man es neu).
- **Erweitern** (so seit Schritt 18 die Ordner, `FolderStore.BACKUP`): Der neue Store bekommt in seinem Companion ein `BACKUP: BackupSection<T>`
  mit festem Namen (Kleinbuchstaben, Ziffern, `_`; einmal vergeben, bleibt er) und seiner Speicherform (Text seines
  JSON-Codecs wie `AreasJson` oder seine Werte über `StoredValues`) und meldet sich an **einer** Stelle an: ein
  `BackupEntry` in `LauncherViewModel.backupEntries` mit Namen für die Übersicht (String-Ressource), Übersicht
  (`BackupText`: Anzahl als Plural oder Name), jetzigem Zustand (wartet, bis der Store gelesen ist), bei Bedarf
  `prepare` (an das Gerät anpassen, nur lesen) und Setzen wie eine Änderung in der Oberfläche (gilt sofort, wird
  gespeichert). Format, Datei, Dialog und ihre Tests bleiben unverändert; ältere Sicherungen ohne den Abschnitt lassen
  ihn, wie er ist. Ändert ein Store seine Speicherform, muss sein `BACKUP` alte Abschnitte lesen wie seine alten Daten
  (etwa `HomeStore` nach Schritt 17: alte Plätze nur mit Apps); dafür nutzen `HomeStore.BACKUP` und
  `MenuLayoutStore.BACKUP` dieselben `decode`/`encode` ihres Companions wie `read` und `write` des Stores (Review 13 R2;
  in `app/src/test` getestet, `HomeStoreCodecTest`, `MenuLayoutCodecTest`).
- **Kalender-IDs** sind gerätebezogen: Beim Einspielen zieht `CalendarChoice.restore` (`core`, dort getestet) eine eigene
  Auswahl auf die Kalender des Geräts (`CalendarReader.calendars`, im `prepare` des Abschnitts); bleibt keine übrig oder
  lassen sie sich nicht lesen (ohne Berechtigung), gilt „Wie in der Kalender-App“. „Wie in der Kalender-App“ und die
  leere Auswahl (keine Termine) nennen keinen Kalender und bleiben, wie sie sind. Auf demselben Gerät mit Berechtigung
  bleibt die Auswahl also gleich.
- **Datenschutz:** Die Datei enthält nur Verweise, Namen der Bereiche und Ordner, eigene Namen und Zahlen: Pakete, Activities und
  Profilnummern (`AppKey`), Kennungen der Bereiche, Verweise auf Symbole, Kalender-IDs, Einstellungen, App-Version und
  Zeitpunkt. Keine Termine, keine Namen oder Konten von Kalendern, keine Benachrichtigungen, keine Namen von
  Verknüpfungen. Apps, die auf dem Gerät fehlen, bleiben wie sonst als Verweis stehen (Bereiche, versteckte Apps,
  Plätze, Ordner, eigene Namen und Symbole; kommen sie, stehen sie da). Eigene Namen und Symbole räumt Atrium erst auf, wenn
  ihre App nach dem Einspielen einmal erschienen und dann verschwunden ist (Review 13 R1; Abschnitt „Apps“,
  „Verschwundene Apps“); auf einem neuen Gerät lassen sich die Apps also auch nach dem Wiederherstellen installieren.
  Weitere Profile (Arbeitsprofil, Klon) haben auf einem anderen Gerät meist
  eine andere Profilnummer; deren Verweise passen dort nicht. Geloggt wird nur die Art eines Fehlers, nie Inhalt oder
  Ort der Datei.
- **Ablauf** (`backup.Backups`, im ViewModel `backups`; Datei in `backup.BackupFiles` auf `Dispatchers.IO`, Format auf
  `Dispatchers.Default`): „Sichern …“ öffnet `ACTION_CREATE_DOCUMENT` (`application/json`, Vorschlag
  `atrium-JJJJ-MM-TT.json`); Atrium sammelt den Zustand aller Abschnitte, schreibt ihn (Modus `wt`, sonst `w`) und meldet
  „Sicherung gespeichert“. Scheitert es oder würde die Datei größer als 1 MiB, zeigt es „Sichern nicht möglich“ mit
  Grund und entfernt die Datei (soweit der Anbieter löscht), aber nur, wenn sie vor dem Schreiben leer war
  (`BackupFiles.size`: `COLUMN_SIZE`, sonst ob sich ein Byte lesen lässt; Regel `Backup.discardable` in `core`, dort
  getestet; Code-Review): Manche Anbieter geben bei einem schon vorhandenen Namen die bestehende Datei zurück, eine
  ältere Sicherung darin bleibt so; lässt sich die Größe nicht feststellen, bleibt die Datei ebenfalls. „Wiederherstellen …“ öffnet
  `ACTION_OPEN_DOCUMENT` (JSON, dazu Text und `application/octet-stream`, weil manche Anbieter `.json` nicht erkennen),
  liest die Datei ganz und zeigt die Rückfrage „Einrichtung wiederherstellen?“ mit Übersicht: Zeitpunkt (Zeitzone und
  Sprache des Geräts) und App-Version, Inhalt („9 Bereiche, 2 versteckte Apps, 11 Plätze, 4 eigene Namen, …“), was nicht
  lesbar ist oder fehlt und deshalb bleibt, ob Teile aus einer neueren Version übersprungen werden, und dass die jetzige
  Einrichtung ersetzt wird. Lässt sich die Datei nicht einspielen, steht stattdessen „Wiederherstellen nicht möglich“ mit
  Grund und „Die Einrichtung bleibt, wie sie ist.“. „Wiederherstellen“ bereitet erst jeden Abschnitt vor (wartet, bis
  sein Store gelesen ist; Kalender-IDs) und merkt sich seinen jetzigen Stand; scheitert das, ändert sich nichts. Dann
  setzt ein Zug auf dem Main-Thread alle Abschnitte wie Änderungen in der Oberfläche (dazwischen zeichnet nichts): Sie
  gelten sofort ohne Neustart, und jeder Store speichert wie sonst. Wirft ein Abschnitt dabei, setzt `applyAll` ihn und
  die schon gesetzten auf den gemerkten Stand zurück und „Wiederherstellen nicht möglich“ erscheint, ohne Absturz
  (Review 13 R3). Vorbereiten, Setzen mit Zurücksetzen, Übersicht (`previewOf`) und Lesen mit Grenze sind in
  `app/src/test` getestet (`BackupFlowTest`); Sperre gegen doppelte Aufträge, Messen und Entfernen der Datei brauchen
  Android und sind nur am Code geprüft (wie 01 R7). „Einrichtung wiederhergestellt“ meldet das Ende (Meldungen über einen Kanal, gezeigt erst,
  wenn Atrium nach der Dateiauswahl wieder zu sehen ist). „Abbrechen“, Zurück und die Home-Taste (`goHome`) schließen
  die Rückfrage ohne Änderung. Ein zweiter Auftrag, während einer läuft, kommt nicht dran: Ein Toast meldet „Sichern
  oder Wiederherstellen läuft noch, bitte gleich noch einmal“ (`BackupNotice.BUSY`), und beim Sichern wird die eben
  angelegte Datei entfernt, wenn sie leer ist (dieselbe Regel wie oben), damit sie nicht später als fremde Datei
  auftaucht (Code-Review).
- **Grenzen:** Jeder Store speichert wie sonst (SharedPreferences mit `apply`, `areas.json` über den Sammler), nicht in
  einem gemeinsamen Schritt: Endet der Prozess genau in diesen Millisekunden, kann ein Teil fehlen; die Sicherung lässt
  sich dann erneut einspielen.
- **Nur am Gerät prüfbar** (kein Gerät im Schritt): (1) „Sichern …“ schlägt `atrium-JJJJ-MM-TT.json` vor, die Datei
  liegt danach am gewählten Ort (auch Google Drive) und ist lesbares JSON. (2) Nach Änderungen an Bereichen, Plätzen,
  Namen, Layout, Hintergrund, Kalendern und Gesten bringt „Wiederherstellen …“ mit dieser Datei alles zurück, sofort und
  ohne Neustart, die Übersicht nennt die richtigen Zahlen. (3) Eine fremde Datei (etwa ein Foto oder eine andere JSON)
  zeigt „Die Datei ist keine Sicherung von Atrium.“, ohne dass sich etwas ändert. (4) Zurück und Home in der Rückfrage
  ändern nichts. (5) Review 13 R6: `MainActivity` hat `stateNotNeeded`; endet der Prozess während der Dateiauswahl (etwa
  mit „Prozesse nicht beibehalten“ in den Entwickleroptionen), geht das Ergebnis verloren. Prüfen, ob beim Sichern dann
  eine leere Datei ohne Meldung liegen bleibt; wenn ja, ist das ein offener Punkt für einen eigenen Schritt.

## Hintergrund des App-Menüs

Schritt 15: Unter den Ebenen über der Startseite (App-Menü, „Versteckte Apps“, Einstellungsseite, Auswahl-Liste „App
wählen …“) liegen das Hintergrundbild und die Startseite verwischt und darüber eine Fläche, wie beim heruntergezogenen
Benachrichtigungsfeld, das alles darunter verwischt. Das Startmenü (Blatt) und das Menü eines Platzes bleiben, wie sie
sind (Abdunklung `AtriumColors.DialogScrim`, keine Unschärfe). Maße und Farben in docs/design.md. Schritt 21: Wo das Gerät
keine Unschärfe zwischen Fenstern zeigt (One UI), verwischt Atrium ein in Atrium gewähltes Hintergrundbild selbst; die
Einstellungsseite liegt seit Schritt 24 unter `ui.pageVeil` (unten „Abdunklung“ und ab „Weg der Unschärfe“).

- **Werte** (`MenuBackdrop` in `core`, dort getestet): Unschärfe 0–64 dp in Schritten von 4 (0 = aus), Deckkraft der
  Fläche 0–90 % in Schritten von 5, Farbe `#383838` (`DIM_RGB`). Standard wie das heruntergezogene Benachrichtigungsfeld
  von One UI (gemessen): 48 dp und 55 %. Werte außerhalb der Grenzen werden gezogen, Werte zwischen zwei Schritten auf
  den nächsten gerundet (genau in der Mitte nach oben). `blurRadiusPx(dichte, anteil)` rechnet den Radius beim Ein- und
  Ausblenden: geschlossen 0, offen der volle Wert, dazwischen anteilig; über 1 oder unter 0 (Federn) wird gezogen.
  **Obergrenze 150 px** (`MAX_BLUR_PX`): Die Android-Doku („Window blurs“) rät von größeren Radien ab, weil die Last der
  Grafik danach deutlich steigt. Bei hoher Dichte erreichen große Werte sie vor dem Höchstwert (bei 3.5 Pixeln je dp ab
  44 dp; der Standard 48 dp wäre dort 168 px, 64 dp 224 px), darüber verwischt „+“ nicht stärker. Gekappt wird der volle
  Wert, der Anteil beim Ein- und Ausblenden gilt vom gekappten: Die Unschärfe läuft so über die ganze Animation.
- **Abdunklung:** `ui.Backdrop` stellt die Farbe als `LocalMenuScrim` bereit (gesetzt in `AtriumTheme` aus dem Wert des
  ViewModels und dem Weg der Unschärfe, Schritt 21); das App-Menü zeichnet sie als
  seinen Hintergrund und blendet sie mit sich ein und aus. Die Seiten (Einstellungen, „Versteckte Apps“, „App wählen …“,
  Symbol-Auswahl) zeichnen seit Schritt 24 `ui.pageVeil`: bei `BackdropWay.SYSTEM` oder `OWN` den dichten Schleier
  `AtriumColors.DenseVeil` (`#161616` 72 %) über dem verwischten Bild, sonst (scharf oder Unschärfe 0) das deckende Blatt
  `AtriumColors.Sheet`, damit Text auf hellen Bildern lesbar bleibt (Schritt 21: Einstellungsseite immer `Sheet`).
  Unter den Seiten verwischt es wie unter den anderen Ebenen.
- **Radius** (`ui.Backdrop.rememberMenuBlur`, aufgerufen in `LauncherScreen`): solange eine der vier Ebenen offen ist,
  läuft er mit einer eigenen Feder von 0 zum vollen Wert und zurück; sie ist dieselbe wie bei `fadeIn`/`fadeOut` ohne
  Angabe (Standard von Compose), so folgt die Unschärfe der Fläche. Geliefert wird ein `MenuBlur` (seit Schritt 21; vorher
  eine Funktion), dessen Werte Animation und Einstellung erst beim Zugriff lesen: `progress` (0 bis 1), `radiusPx` (Radius
  jetzt) und `fullRadiusPx` (Radius offen). Hintergrundbild und Startseite lesen sie beide, verwischen also gleich stark
  und gleichzeitig. Eine Änderung in den Einstellungen gilt ohne Animation sofort, auch für den Hintergrund der offenen
  Einstellungsseite.
- **Hintergrundbild** (`ui.Backdrop.WindowBlur`): `Window.setBackgroundBlurRadius` am Fenster von Atrium. Gesetzt wird bei
  jeder Änderung in ganzen Pixeln (`snapshotFlow`), also in jedem Frame der Animation: Das ist billig, der Radius geht
  ohne Aufruf beim Fenster-Manager mit dem nächsten Frame an die Darstellung (anders als `blurBehindRadius`, siehe
  unten). Geschlossen ist er 0: keine Unschärfe.
- **Startseite** (`ui.Backdrop.menuBlur` an `HomeSurface`, Befund R1 aus dem Review): Uhr, Datum, Kalender-Listen,
  Schnellzugriffe und Dock zeichnet Atrium im eigenen Fenster; die Unschärfe des Fensters erreicht sie nicht, scharf
  schienen sie durch die Fläche direkt hinter App-Namen und Symbolen durch. Deshalb bekommt die Startseite eine eigene
  Ebene (`graphicsLayer`) mit `RenderEffect` (Unschärfe ab API 31, `BlurEffect`, Rand fortgesetzt wie bei
  `Modifier.blur`), mit demselben Radius in Pixeln und derselben Feder. Der Radius wird nur im Block der Ebene gelesen:
  Ändert er sich, bekommt nur die Ebene einen neuen Effekt, ohne Neuaufbau und ohne neues Layout der Startseite; gleiche
  ganze Pixel ergeben einen gleichen Effekt, die Ebene ändert sich dann nicht. Bei Radius 0 (geschlossen oder Unschärfe
  0) hat die Ebene keinen Effekt (`menuBlurEffect` liefert `null`), die Startseite ist ganz scharf und kostet nichts
  extra. Ausblenden statt Verwischen (Vorschlag im Review) ist verworfen: Das Benachrichtigungsfeld lässt den Inhalt
  darunter verwischt erkennen. Die Startseite wird auch dann verwischt, wenn Unschärfe zwischen Fenstern am Gerät aus
  ist: Das ist Zeichnen in Atrium, nicht im Fenster-Manager. Annahme: Ruht die Startseite, rechnet die Darstellung die
  Unschärfe nicht in jedem Frame neu (Prüfpunkt 7).
- **Warum dieser Weg** (Android-Doku „Window blurs“, https://source.android.com/docs/core/display/window-blurs): Es gibt
  zwei Arten. Die Unschärfe des Fensterhintergrunds (`setBackgroundBlurRadius`) verwischt, was unter dem Fenster liegt,
  in den Grenzen des Fensters; bei einem Vollbild-Fenster ist das der ganze Bildschirm, hier das Hintergrundbild, das das
  System als eigenes Fenster unter Atrium zeichnet (`windowShowWallpaper`). Laut Doku braucht sie ein durchscheinendes
  Fenster (`windowIsTranslucent`); das System prüft genau dieses Attribut und setzt sonst 0. „Blur behind“
  (`FLAG_BLUR_BEHIND`, `blurBehindRadius`) verwischt ebenfalls alles hinter dem Fenster, der Radius ist aber ein
  Layout-Parameter: Jede Änderung geht über `setAttributes` an den Fenster-Manager (neues Layout des Fensters), für eine
  Animation also nur in wenigen Stufen. Gewählt ist deshalb die Unschärfe des Fensterhintergrunds; sie folgt der
  Animation ohne Stufen. So verwischt auch das Benachrichtigungsfeld des Systems und der quelloffene Launcher Kvaesitso
  das Hintergrundbild (Unschärfe unter der eigenen Fensterfläche).
- **Theme** (`windowIsTranslucent` in `Theme.Atrium`): Ein durchscheinendes Fenster lässt Apps dahinter sichtbar, wenn
  das System es nicht als deckend zählt. Eine Activity, die das Hintergrundbild zeigt, zählt das System aber bei der
  Sichtbarkeit wie eine deckende (in AOSP `ActivityRecord.occludesParent`, früher `hasWallpaper`), weil das
  Hintergrundbild alles dahinter verdeckt; die zuletzt benutzte App bleibt also unsichtbar und wird wie bisher gestoppt
  (Prüfpunkt 4 unten). Ein durchscheinendes Fenster bekommt beim Start kein Startfenster (Starting Window); für den
  Startbildschirm zeigt das System ohnehin keinen Splash-Screen, und Atrium zeichnet nur durchsichtig über dem
  Hintergrundbild (Annahme, Prüfpunkt 6). Weitere Theme-Attribute braucht es nicht:
  Hintergrund durchsichtig und Hintergrundbild sichtbar waren schon gesetzt. Atrium setzt keine Ausrichtung, das bekannte
  Problem durchscheinender Activities mit fester Ausrichtung (Android 8.0) betrifft es nicht.
- **Unschärfe zwischen Fenstern nicht verfügbar** (`WindowManager.isCrossWindowBlurEnabled` false). Zwei Fälle:
  *ausgeschaltet* (Energiesparmodus, „Transparenz und Unschärfe reduzieren“, eine Entwickleroption, Multimedia-Tunneling
  oder „minimal post processing“), dann meldet der Listener das Wiedereinschalten; oder *nicht unterstützt* (der
  Hersteller hat sie nicht freigeschaltet, `ro.surface_flinger.supports_background_blur`; so auf One UI, Recherche in
  docs/plan.md, „Annahmen“), dann bleibt der Wert dauerhaft false. In beiden Fällen setzt das System den Radius des
  Fensters selbst auf 0: Das Hintergrundbild des Systems bleibt scharf, die Startseite wird weiter verwischt (siehe oben).
  Seit Schritt 21 übernimmt dann Atrium (nächste Punkte); bis 0.2.0 blieb das Bild scharf und die Fläche so deckend wie
  eingestellt, was auf hellen Bildern nicht reichte. `rememberCrossWindowBlur` (`addCrossWindowBlurEnabledListener`)
  fragt den Zustand ab, seit Schritt 21 in `AtriumTheme` für die ganze Oberfläche (vorher nur in den Einstellungen).
- **Weg der Unschärfe** (Schritt 21, `BackdropWay` in `core`, dort getestet; gewählt in `AtriumTheme`, bereitgestellt
  als `LocalMenuWallpaper` mit der Kopie): Unschärfe 0 heißt `OFF` (Bild scharf, Fläche wie eingestellt). Sonst
  `SYSTEM`, solange das Gerät Unschärfe zwischen Fenstern zeigt: alles wie in Schritt 15, auch wenn es eine Kopie gibt.
  Sonst `OWN`, wenn es eine gültige Kopie des Hintergrundbilds gibt: Atrium verwischt sie selbst. Sonst `SHARP`: Das
  Bild bleibt scharf, die Fläche deckt mindestens 75 % (`MIN_DIM_PERCENT_SHARP`, Richtwert der Schritt-Datei; ist mehr
  eingestellt, gilt das). Die Zahl in den Einstellungen bleibt der eingestellte Wert. Bis die Kopie nach dem
  Prozessstart gelesen ist, gilt `SHARP`.
- **Eigene Unschärfe** (`ui.Backdrop.OwnWallpaperBlur`, als Erstes im `Box` von `LauncherScreen`, unter der Startseite):
  Nur auf dem Weg `OWN` zeichnet sie die verwischte Kopie über das echte Hintergrundbild, mit `MenuBlur.progress` als
  Deckkraft: Sie blendet mit derselben Feder wie Ebene und Startseite ein und aus (Überblenden vom scharfen zum
  verwischten Bild statt wachsendem Radius); geschlossen zeichnet sie nichts. Verwischt wird einmal auf
  `Dispatchers.Default` (`produceState`), neu nur bei anderer Kopie, anderem vollen Radius (Einstellung) oder anderer
  Größe; bis dahin bleibt die vorige. Gelesen werden `progress` und das Ergebnis nur beim Zeichnen: Die Animation
  zeichnet nur neu, ohne Neuaufbau und Layout. Die Unschärfe rechnet `GaussBlur` (`core`, ohne Grafik-Hardware, dort
  getestet): drei Box-Unschärfen je Richtung nähern einen Gauß an, Sigma aus dem Radius wie Android (0.57735 · r + 0.5,
  wie `RenderEffect` der Startseite), am Rand gilt das Randpixel weiter (wie `TileMode.Clamp`); die Laufzeit hängt nicht
  vom Radius ab. Weil die Kopie nur ein Viertel so breit ist wie der Bildschirm, wirkt ein Viertel des Sigmas auf ihr wie
  der volle Radius auf dem Bildschirm (`WallpaperCrop.sigmaOnCopy`); gezeichnet wird sie auf die ganze Fläche gezogen
  (bilinear), verwischt sieht man das nicht. Bei 1080 × 2340 Pixeln ist die Kopie 270 × 585 groß (unter 1 MB im
  Speicher), die Rechnung dauert Millisekunden.
- **Zuschnitt** (`WallpaperCrop` in `core`, dort getestet): Damit die Kopie genau dort liegt, wo das System das Bild
  zeigt, setzt Atrium nur Bilder im Seitenverhältnis des Bildschirms: `plan` verkleinert das gewählte Bild so, dass es den
  Bildschirm in seiner natürlichen Lage (`naturalSize`, aus `maximumWindowMetrics` und der Drehung) gerade füllt, und
  schneidet die Mitte heraus; kleinere Bilder werden nur zugeschnitten (das Vergrößern übernimmt das System). Dann hat
  das System nichts mehr zuzuschneiden, und jede Art, das Bild auf den Bildschirm zu ziehen, ergibt dasselbe. Atrium
  zeichnet die Kopie mit `centerCrop` auf seine Fläche (das Fenster deckt den ganzen Bildschirm, Rand bis Rand); im
  Hochformat ist das die ganze Kopie. Für das Querformat ist angenommen, dass das System die Mitte zeigt (Prüfpunkt 11).
  Atrium setzt keine Verschiebung des Hintergrundbilds (`setWallpaperOffsets`), es gibt also keine Parallaxe.
- **Hintergrundbild wählen** (`wallpaper.OwnWallpaper.choose`, Zeile „Hintergrundbild wählen …“ in den Einstellungen,
  nur ohne Unschärfe zwischen Fenstern): Photo Picker des Systems (`PickVisualMedia`, nur Bilder), keine Berechtigung;
  Atrium bekommt nur das eine Bild. Auf `Dispatchers.IO`: `ImageDecoder` dekodiert es gleich auf die Größe aus `plan`
  und schneidet zu (dreht nach EXIF, Bitmap in Software), `WallpaperManager.setBitmap(…, allowBackup = false,
  FLAG_SYSTEM)` setzt es als Hintergrund des Startbildschirms (`SET_WALLPAPER`; der Sperrbildschirm behält sein Bild) und
  liefert die Nummer des neuen Hintergrundbilds. `allowBackup` ist aus (Review 21 R4): Das gewählte Foto geht nicht in
  die Sicherung des Systems, wie Atrium sonst nichts dorthin gibt; auf einem anderen Gerät wählt man es neu. Dann wird es auf die Größe der Kopie verkleinert (`copySize`) und als WebP (Qualität 90) in
  `noBackupFilesDir/wallpaper/copy-<Nummer>.webp` geschrieben: erst als `.tmp`, dann umbenannt, dann alles andere im
  Ordner gelöscht. Scheitert Lesen oder Setzen, bleibt alles, wie es war, mit kurzer Meldung; scheitert nur das
  Schreiben der Kopie, gilt sie bis zum nächsten Prozessstart im Speicher. Alles läuft nacheinander (ein `Mutex`).
- **Gültigkeit der Kopie** (`WallpaperCopyFile` in `core`, dort getestet): Atrium kann das Bild des Systems nicht lesen,
  also nicht vergleichen; es vergleicht die Nummer. Beim Start, in jedem `onStart` (`OwnWallpaper.start`) und bis
  `onStop` bei jeder Meldung neuer Farben des Hintergrundbilds (`WallpaperManager.OnColorsChangedListener` mit
  `FLAG_SYSTEM`, ohne Berechtigung; so auch, wenn eine andere App das Bild tauscht, während Atrium zu sehen ist, Review
  21 R1) liest es `WallpaperManager.getWallpaperId(FLAG_SYSTEM)` (ohne Berechtigung); meldet das System eine andere positive Nummer, hat
  der Nutzer das Bild inzwischen anders gesetzt („Hintergrund ändern“ im Startmenü, Einstellungen des Systems, eine
  andere App), und die Kopie wird gelöscht: Weg `SHARP` und wieder der Hinweis in den Einstellungen. Lässt sich die
  Nummer nicht lesen oder meldet das System keine (0 oder negativ), bleibt die Kopie (ohne Nummer ist ein Wechsel nicht
  zu erkennen; Annahme, Prüfpunkt 10). Dekodiert wird die Kopie nur einmal je Prozess. Welche Datei gilt, wählt
  `WallpaperCopyFile.select` (Review 21 R3): die höchste Nummer, wenn sie passt; die Kopie im Speicher bleibt, wenn sie
  passt und keine andere gültige Datei da ist, und ohne Nummer vom System immer (sie ist die zuletzt gewählte, auch wenn
  ihre Datei nicht geschrieben werden konnte); alle übrigen Dateien werden gelöscht. Ein Bild mit gleichen Farben meldet
  das System womöglich nicht; dann gilt die Prüfung beim nächsten `onStart`.
- **Hinweis in den Einstellungen** (`WallpaperHint` in `core`, dort getestet): Zeigt das Gerät Unschärfe zwischen
  Fenstern, kein Hinweis und keine Zeile „Hintergrundbild wählen …“ (wie in Schritt 15). Sonst steht unter „Unschärfe“,
  was gilt: mit Kopie, dass Atrium das gewählte Bild selbst verwischt; ohne, dass ein Bild in Atrium zu wählen ist und
  Atrium bis dahin mindestens 75 % abdunkelt. Mit Unschärfe 0 verwischt Atrium nichts; der Hinweis sagt dann, dass es
  das Bild erst verwischt, wenn Unschärfe über 0 steht (`OFF_OWN`, `OFF_CHOOSE`, Review 21 R2). Texte in docs/design.md. Er stimmt
  für beide Fälle („gerade nicht“), ersetzt den Hinweis aus Schritt 15 („Für das Hintergrundbild am Gerät gerade nicht
  verfügbar“), der nicht sagte, was zu tun ist.
- **Einstellungen:** im Abschnitt „App-Menü“ unter den Layouts „Unschärfe“ und „Abdunklung“ mit „−“ und „+“ (wie die
  Kalender-Zahlen, ein Knopf ändert um einen Schritt), dann „Standard“, das beide Werte zurücksetzt (schon beim Standard
  ohne Wirkung und gedämpft). `LauncherViewModel.setMenuBackdrop` gilt sofort. Ohne Unschärfe zwischen Fenstern stehen
  unter „Unschärfe“ der Hinweis und die Zeile „Hintergrundbild wählen …“ (`LauncherActions.chooseWallpaper`, Photo
  Picker aus `MainActivity`; Meldung bei Fehler über `OwnWallpaper.notices`).
- **Speicher** (`settings.MenuBackdropStore`, Speicherform in `MenuBackdropCodec`, ohne Gerät getestet): SharedPreferences
  `settings` wie die anderen Einstellungen; `menu_blur_dp` und `menu_dim_percent` als Zahl. Fehlt ein Wert oder ist er
  unlesbar (anderer Typ), gilt für ihn der Standard; Zahlen außerhalb der Grenzen oder zwischen den Schritten zieht
  `MenuBackdrop`. Gelesen beim Start auf `Dispatchers.IO`; bis dahin gilt der Standard und das ViewModel ändert nichts
  (wie bei den Kalender-Einstellungen). Geschrieben bei jeder Änderung auf dem Main-Thread mit `apply`, beide Schlüssel.
  Von der System-Sicherung ausgenommen (`data_extraction_rules.xml`).
- **Bedienungshilfen:** Die Zahlen lesen Name, Wert und Einheit vor („Unschärfe: 48 dp“, „Abdunklung: 55 %“), die
  Knöpfe heißen „Unschärfe weniger“, „Unschärfe mehr“, „Abdunklung weniger“ und „Abdunklung mehr“. „Standard“ ist ein
  Knopf mit der Aktion „Unschärfe und Abdunklung zurücksetzen“, beim Standard deaktiviert. Der Hinweis ist Text ohne
  Bedienung, „Hintergrundbild wählen …“ ein Knopf.
- **Nur am Gerät prüfbar** (kein Gerät im Schritt): (0) Ohne Energiesparmodus und ohne „Transparenz und Unschärfe
  reduzieren“ steht in den Einstellungen kein Hinweis unter „Unschärfe“, das Gerät unterstützt also Unschärfe zwischen
  Fenstern (`isCrossWindowBlurEnabled` true); steht er dort trotzdem, ist sie nicht unterstützt, und nur Startseite und
  Fläche wirken. (1) Mit Standardwerten ist das Hintergrundbild hinter dem offenen App-Menü stark verwischt und mit
  `#383838` 55 % überdeckt; ebenso hinter „Versteckte Apps“, Einstellungen und „App wählen …“, nicht hinter dem
  Startmenü. Die Startseite darunter ist nicht scharf: Uhr, Datum, Kalender-Listen, Schnellzugriffe und Dock sind so
  verwischt wie das Hintergrundbild, kein Text ist hinter den App-Namen lesbar. (2) Beim Schließen verschwindet die
  Unschärfe von Hintergrundbild und Startseite gemeinsam mit der Animation, die Startseite ist danach ganz scharf (auch
  nach dem Start einer App aus dem Menü und der Rückkehr, nach Zurück und nach der Home-Taste); mit Unschärfe 0 bleibt
  sie auch bei offenem Menü scharf. (3) Im Energiesparmodus bleibt das Hintergrundbild scharf, die Startseite ist
  verwischt, darüber die Fläche, mit Hinweis in den Einstellungen; nach dem Ausschalten wieder Unschärfe des
  Hintergrundbilds, auch bei offenem Menü. (4) Nach Home aus einer App scheint keine App durch die Startseite, die App
  dahinter wird gestoppt. (5) Animationen beim Start einer App und beim Zurückkehren zum Startbildschirm (Taste und
  Geste) wie vor Schritt 15. (6) Kaltstart: Atrium beenden (`adb shell am force-stop`), dann Home; kein Aufblitzen einer
  Fläche, keine spürbare Verzögerung. (7) Flüssige Animation beim Öffnen und Schließen und flüssiges Scrollen im offenen
  App-Menü, ausdrücklich auch mit dem Höchstwert 64 dp (bei hoher Dichte gekappt auf 150 px), z. B. mit
  „Profil-GPU-Rendering“ in den Entwickleroptionen. Schlägt (4), (5) oder (6) fehl, ist der Rückweg „Blur behind“ ohne
  `windowIsTranslucent` mit wenigen Stufen; ruckelt (7) wegen der Startseite, wird sie stattdessen ausgeblendet.
  Schritt 21, am Gerät ohne Unschärfe zwischen Fenstern (One UI): (8) Vor dem Wählen steht unter „Unschärfe“ der
  Hinweis mit „mindestens 75 %“ und „Hintergrundbild wählen …“; hinter dem App-Menü ist das Bild scharf, aber deutlich
  dunkler als in 0.2.0. Die Einstellungsseite ist auf einem hellen Bild gut lesbar. (9) „Hintergrundbild wählen …“
  öffnet den Photo Picker ohne Frage nach einer Berechtigung; nach der Wahl ist das Bild sofort der Hintergrund des
  Startbildschirms (mittig zugeschnitten, ohne Ränder), der Sperrbildschirm unverändert, und der Hinweis sagt, dass
  Atrium es selbst verwischt. Hinter App-Menü, „Versteckte Apps“ und „App wählen …“ ist es verwischt; beim Öffnen und
  Schließen springt es nicht (kein Versatz, keine andere Größe zwischen scharfem und verwischtem Bild, auch nicht am
  Rand oder unter Status- und Navigationsleiste); Animation flüssig wie (7). „+“ bei „Unschärfe“ verwischt sichtbar
  stärker. (10) Nach Neustart des Handys ist die Unschärfe noch da; nach „Hintergrund ändern“ im Startmenü (oder in den
  Einstellungen des Systems) auf ein anderes Bild ist sie weg und der Hinweis wieder da (getrennt prüfen: nur den
  Sperrbildschirm ändern lässt sie). Bleibt sie trotz anderem Bild, meldet One UI keine Nummer des Hintergrundbilds;
  dann reicht ein Neuwählen in Atrium. (11) Im Querformat (falls der Startbildschirm dreht) liegt das verwischte Bild
  wie das scharfe. (12) Fällt das Wählen aus (etwa ein defektes Bild), kommt „Das Hintergrundbild ließ sich nicht
  setzen“, und alles bleibt, wie es war. (13) Review 21 R1: Setzt eine andere App (etwa eine mit wechselnden
  Hintergrundbildern) ein neues Bild, während Atrium zu sehen ist, liegt hinter dem App-Menü danach nicht mehr die alte
  verwischte Kopie (meldet One UI dabei keine neuen Farben, gilt das erst nach dem nächsten Zurückkehren). (14) Mit
  Unschärfe 0 sagt der Hinweis, dass Atrium erst mit Unschärfe über 0 verwischt.

## Symbole

Jede App zeigt ihr Symbol aus dem Icon-Pack Whicons; hat Whicons keins (oder ist es nicht installiert),
wird die App weiß dargestellt (Vorgabe, docs/plan.md). `icons.AppIcons` zeichnet ein Symbol als Bitmap in
der verlangten Pixelgröße, in Stufen; jeder Fehler (Pack entfernt, Ressource kaputt) und jedes leere
Ergebnis führt zur nächsten Stufe, nie zum Absturz:

1. **Eigenes Symbol oder Pack:** Hat die App ein eigenes Symbol (Schritt 20, `InstalledApp.customIcon`), gilt es: eine
   Zeichnung aus dem geladenen Pack (unverändert wie unten), ein Lucide-Symbol (Schritt 22, unten „Lucide“) oder das
   normale Symbol einer anderen App (deren Stufen 1–3 ohne ihr eigenes Symbol, so gibt es keine Ketten). Fehlt die
   Zeichnung, das Pack, das Lucide-Symbol oder die App, gilt die normale Reihenfolge. Sonst nennt
   `IconPackFilter.find(paket, klasse)` ein Drawable, das im Pack existiert. Es wird
   unverändert gezeichnet (mittig, unverzerrt); Whicons-Symbole sind schon weiß.
2. **Einfarbige Ebene:** `AdaptiveIconDrawable.monochrome` der App, weiß.
3. **Silhouette:** bei adaptiven Symbolen der Vordergrund, sonst das ganze Symbol, weiß (Alpha bleibt). Die
   Silhouette eines ganzen adaptiven Symbols wäre wegen des deckenden Hintergrunds bei jeder App dieselbe
   Fläche; sie bleibt nur Rückfall, wenn auch der Vordergrund nichts zeigt.
4. **Kürzel:** Erst wenn alles scheitert, zeigt die Oberfläche `Monogram` in der Kachel.

Weiße Stufen zeichnen eine Ebene wie das System (Ebene 108 dp, sichtbar 72 dp, auf die Maske des
Symbols beschnitten), messen dann den sichtbaren Inhalt aus und zeichnen ihn mittig neu, sodass seine
längere Seite 80 % des Felds füllt (`GlyphFit`, höchstens dreifach vergrößert); zuletzt wird alles weiß
(`SRC_IN`). So wirkt kein Symbol winzig oder abgeschnitten, egal wie viel Rand die App mitbringt. Das
App-Symbol kommt aus `LauncherApps.resolveActivity(…).getIcon(dichte)`, auch für das Arbeitsprofil, ohne
Profil-Abzeichen. Symbole von Verknüpfungen (Schritt 16, Abschnitt „App-Menü“) gehen mit `AppIcons.whiteIcon`
dieselben Stufen 2–3 (ohne Pack, ohne Zwischenspeicher); scheitern beide, bleibt ihre Fläche leer.

- **Icon-Packs** (`icons.IconPacks`): installierte Packs findet `queryIntentActivities` für die Aktionen
  `org.adw.launcher.THEMES` und `com.novalauncher.THEME`. Gewählt ist vorerst fest
  `IconPacks.WHICONS` (`com.whicons.iconpack`, Auswahl in Schritt 08); ist es nicht installiert, gibt es
  keinen Filter und alles wird weiß. Gelesen wird `res/xml/appfilter.xml`, sonst `assets/appfilter.xml`;
  nur `item` und `calendar` zählen, `iconback`, `iconmask`, `iconupon` und `scale` nicht. Eine kaputte
  Datei kostet nur die Einträge ab der kaputten Stelle.
- **Zuordnung** (`IconPackFilter` in `core`): Komponente `ComponentInfo{paket/klasse}`, Leerzeichen am
  Rand egal, Klasse mit führendem Punkt relativ zum Paket. Suche: genau diese Activity, sonst der erste
  Eintrag desselben Pakets in Reihenfolge der Datei (andere Start-Activity), sonst nichts; bei doppelten
  Einträgen gilt der erste. Kaputte Einträge fallen weg. Drawable-Namen und Präfixe nur aus Buchstaben,
  Ziffern und `_`, damit ein Name beim Nachschlagen (`getIdentifier`) nie auf einen anderen Typ oder ein
  anderes Paket zeigt.
- **Kalendersymbole:** Drawable-Name = Präfix + Tag im Monat. Den Tag setzt `LauncherViewModel.refreshCalendarDay`
  bei jedem `refreshClock` neu: in `MainActivity.onStart` (der Startbildschirm kommt bei jedem Zurückkehren und nach
  dem Einschalten des Bildschirms nach vorn) und bei jeder Meldung der Uhr (Minute, Uhrzeit, Zeitzone, Datum;
  Abschnitt „Startseite“). So wechselt er auch, wenn die Startseite über Mitternacht sichtbar bleibt. Tag und Uhrzeit
  kommen aus demselben Lesen; die Oberfläche lädt nur, wenn sich der Tag geändert hat.
- **Zwischenspeicher:** `LruCache` im Speicher (höchstens ein Achtel des Heaps), Schlüssel aus `AppKey`, Pixelgröße,
  dem Verweis des eigenen Symbols (Schritt 20: ändert er sich, lädt die App neu, die anderen nicht) und, nur bei
  Kalendersymbolen (der App oder der App ihres eigenen Symbols), dem Tag. Geladen wird immer in 48 dp (`ICON_BITMAP_SIZE`, Schritt 12; vorher 40 dp): so groß
  wie das größte Symbol (Symbol-Auswahl 44 dp, Dock 40 dp) und darüber, alle Symbole werden nur verkleinert gezeichnet. Bei 256 MB Heap fasst
  der Speicher rund 520 Symbole bei 420 dpi und 220 bei 640 dpi. Bei jedem Laden der App-Liste
  (`LauncherViewModel.reload`: Start, Apps oder Profile geändert, auch ein Update des Packs selbst, Sprachwechsel) wird
  das Pack parallel zur Liste neu gelesen und der Speicher geleert. Ein Ladestand (`generation`) sorgt dafür, dass
  vorher begonnene Ladevorgänge nicht im neuen Speicher landen.
- **Laden:** nur im Hintergrund, auf höchstens zwei Threads (`Dispatchers.Default.limitedParallelism(2)`).
  Gleichzeitige Anfragen desselben Schlüssels teilen sich einen laufenden Ladevorgang (Map der laufenden
  `Deferred` mit Zahl der Wartenden); er gehört dem `viewModelScope`. Wartet keine Zeile mehr
  (weggescrollt) und zeichnet er noch nicht, wird er abgebrochen, so kommen nach schnellem Scrollen die
  sichtbaren Zeilen sofort dran; zeichnet er schon, läuft er zu Ende und landet im Speicher, und eine
  zurückkehrende Zeile wartet auf ihn. `reload` bricht ebenso alle noch nicht zeichnenden Vorgänge ab.
  Jeder Fehler beim Zeichnen, auch ein `Error` wie `OutOfMemoryError` (riesiges Drawable), kostet nur das
  Symbol dieser App. Die Bildschirmdichte wird bei jedem Zeichnen neu gelesen (Anzeigegröße geändert).
- **Kaputtes Pack:** Wirft das Lesen des Packs (z. B. mitten im Update), geht es vorerst ohne Pack
  weiter (alles weiß); die App-Liste lädt trotzdem. Das Update meldet sich als App-Änderung und lädt neu.
- **Oberfläche:** `LauncherState.icons` ist eine `IconSource` (Lader, Tag, Ladestand). Jede Zeile und jeder Platz der
  Startseite lädt sein Symbol über `iconLook` (`produceState` mit den Schlüsseln `AppKey`, Verweis des eigenen Symbols,
  Größe und `IconSource`). Was schon im Speicher
  liegt, steht sofort da; sonst bleibt die Fläche leer, bis das Symbol fertig ist. Eine neue `IconSource`
  (neuer Ladestand oder Tag) lädt neu, das alte Symbol bleibt bis dahin stehen.
- **Symbole der Bereiche** (Schritt 14): `LauncherViewModel.areaIcons` löst die Verweise der Bereiche gegen die App-Liste
  auf (`icons.AreaIconTarget`: Zeichnung des Packs oder installierte App mit ihrem normalen Symbol; eine fehlende App
  fehlt in der Tabelle).
  App-Symbole laden wie jedes andere über `iconLook` (dieselbe Stufenfolge, also Whicons oder weiß). Zeichnungen lädt
  `AppIcons.loadDrawable` aus dem geladenen Pack, unverändert wie Stufe 1 (Whicons-Zeichnungen sind weiß); gehört der
  Verweis zu einem anderen Paket als dem geladenen Pack, ist das Pack weg oder fehlt die Zeichnung, ergibt das `null`
  und die Oberfläche zeigt das Kürzel. Sie haben einen eigenen Zwischenspeicher (ein Sechzehntel des Heaps, Schlüssel
  Pack, Name, Größe), damit das Durchblättern der Auswahl die App-Symbole nicht verdrängt; Laden, Teilen und Abbrechen
  laufen über denselben Weg wie bei den Apps (`loadShared`), `reload` leert beide. Lucide-Symbole (Schritt 22) laden
  ebenso (`IconSource.loadLucide`, `ui.lucideLook`) in denselben Zwischenspeicher (Schlüssel Name und Größe); ein Name,
  den die mitgelieferte Fassung nicht kennt, ergibt `null`, also das Kürzel.
- **Symbol-Auswahl** (`ui.IconPicker`, Ebene über App-Menü und Einstellungen, `LauncherViewModel.openIconPicker` für einen
  Bereich, `openAppIconPicker` für eine App, Schritt 20; Ziel, Titel und gewähltes Symbol in `IconPickerTarget`): drei
  Quellen als Reiter, „Whicons“, „Lucide“ (Schritt 22) und „Apps“; ohne Pack (oder mit leerer Liste) fehlt „Whicons“. Die
  Lucide-Symbole liest beim ersten Öffnen `LucideIcons.catalog` im Hintergrund (danach bleiben sie im Speicher, siehe
  „Lucide“); bis dahin bleibt ihr Raster leer. Die Zeichnungen
  liest `IconPack.drawableNames` beim Öffnen im Hintergrund: die Liste, die das Pack selbst anbietet
  (`res/xml/drawable.xml`, sonst `assets/drawable.xml`, je `<item drawable="…"/>`, über `IconChoice.Builder`: nur gültige
  Namen, ohne Doppel, höchstens 20 000), sonst die festen Ziele aus `appfilter.xml` (`IconPackFilter.drawables`, durch
  dieselbe Prüfung). Das Lesen hört nach 20 000 Namen auf (`Builder.isFull`) und ebenso, wenn die Auswahl schließt
  (Abbruch der Coroutine, geprüft bei jedem Element). Jeder Fehler aus der fremden Datei, auch ein `Error` wie
  `OutOfMemoryError`, ergibt eine leere Liste statt eines Absturzes (`AppIcons.drawables`, wie beim Zeichnen). Die Liste
  aus `drawable.xml` liegt nur im Speicher, solange die Auswahl offen ist; die Ziele aus `appfilter.xml` gehören zum
  geladenen Pack und bleiben mit ihm im Speicher. Die Apps sind die nicht versteckten wie in „App wählen …“, mit ihrem
  normalen Symbol (darauf zeigt die Wahl).
  Suche: ein Feld für alle Reiter; Zeichnungen nach ihrem Namen (`IconChoice.Index.filter`: Anfang, Wortanfang,
  enthalten, in der Vergleichsform der App-Suche, `_` als Leerzeichen; die Vergleichsformen bildet `IconChoice.Index`
  einmal nach dem Lesen, im Hintergrund, die Suche vergleicht dann nur noch), Lucide-Symbole nach Name und Suchbegriffen
  (`LucideCatalog.filter`, englisch, deshalb im Reiter „Lucide“ der Hinweis „Suche auf Englisch, z. B. train“; fünf Stufen:
  Name beginnt, Wortanfang im Namen, im Namen enthalten, Wortanfang in einem Suchbegriff, in einem Suchbegriff enthalten;
  nie über zwei Begriffe hinweg), Apps wie die App-Suche. Raster mit Zellen ab 72 dp: Symbol
  44 dp (Schritt 24, vorher 40 dp) über dem Namen (Zeichnungen mit `_` als Leerzeichen, `IconChoice.label`; Lucide mit `-` als Leerzeichen,
  `LucideCatalog.label`); das aktuelle Symbol ist hell
  hinterlegt. Für eine App steht ohne Suche in jedem Reiter zuerst „Originalsymbol“ (ihr normales Symbol, gewählt,
  solange sie kein eigenes hat); ihre eigene Zelle unter „Apps“ bedeutet dasselbe und ist dann ebenso hell hinterlegt
  (`IconPickerTarget.isCurrent`). Tippen speichert den Verweis (`Areas.setIcon` bzw. `AppOverrides.setIcon`, beides
  `LauncherViewModel.chooseIcon`) und schließt die Auswahl; Zurück, Home-Taste und Ziehen am
  Rasteranfang schließen ohne Änderung. Die Auswahl beginnt beim Reiter des aktuellen Symbols (App: „Apps“, Lucide:
  „Lucide“), sonst beim ersten: „Whicons“, ohne Pack „Lucide“ (für Bereiche wie für Apps; die Schritt-Datei nennt nur
  Bereiche, Apps folgen derselben Regel, damit die Auswahl überall gleich beginnt).
- **Lucide** (Schritt 22, Wunsch des Auftraggebers vom 12.12.2026): allgemeine Strich-Symbole für Bereiche („Shopping“,
  „ÖPNV“, „Travel“) und eigene Symbole von Apps, fest in Atrium. Quelle ist das npm-Paket `lucide-static` in der
  gepinnten Fassung **1.91.0** (2184 Symbole, Lizenz ISC; die aus Feather übernommenen Symbole MIT).
  - **Skript** `tools/lucide/build_lucide.py` (Python ab 3.10, ohne fremde Module; Aufruf `python3 -I
    tools/lucide/build_lucide.py`, mit `--tarball` für ein schon geladenes Archiv): lädt das Archiv der gepinnten
    Fassung aus der npm-Registry, prüft dessen SHA-512 (`dist.integrity`), liest im Speicher nur `icon-nodes.json` (die
    Elemente aller SVGs als JSON, ohne Aliasnamen), `tags.json`, `package.json` und `LICENSE` (nichts wird entpackt oder
    ausgeführt) und schreibt `app/src/main/assets/lucide/icons.txt` und `LICENSE.txt`, immer mit `\n` als Zeilenende
    (auch unter Windows byte-gleich, Review 22 R6). Neue Fassung: `VERSION` und `INTEGRITY` im Skript ändern, Skript
    laufen lassen, die Umwandlung prüfen (nächster Punkt), Datei und Doku (Zahl, Größe) mit einchecken.
  - **Prüfung der Umwandlung** (aus Review 22 R4, läuft nicht in Gradle): `tools/lucide/check_conversion.py` mit
    `geomcheck_lib.py` vergleicht je Element die Pfaddaten des Skripts mit dem Original aus `icon-nodes.json`: `path`
    exakt (absolut umgerechnet), die übrigen Elemente geometrisch (dicht abgetastet, größte Abweichung in
    Rastereinheiten). Braucht numpy, dauert etwa 7 Minuten. Aufruf aus dem Repo mit dem geladenen Archiv:
    `python3 -I tools/lucide/check_conversion.py lucide-static-<VERSION>.tgz tools/lucide/build_lucide.py`. Erwartet:
    „Pfade abweichend: 0“ und eine größte Abweichung um 0,02 (Abtastgenauigkeit); für 1.91.0 so geprüft. `polygon` kommt
    in 1.91.0 nicht vor und ist damit nur am Code geprüft.
  - **Datei** `icons.txt`: Zeilen mit `#` vorn sind Kommentare (Fassung, Herkunft), sonst je Symbol
    `name<TAB>suchbegriffe<TAB>pfaddaten`, Suchbegriffe durch Kommas, Pfaddaten im 24er Raster. Das Skript macht aus
    allen Elementen einen Pfad (`circle` und `ellipse` als zwei Bögen, `rect` mit runden Ecken als Linien und Bögen,
    `line`, `polyline`, `polygon` als Linien), setzt vor jeden Abschnitt seinen Befehlsbuchstaben und schreibt das erste
    Moveto jedes Elements absolut, damit die Elemente aneinandergehängt bleiben, was sie sind. Gefüllt sind in Lucide nur
    kleine Punkte (Kreise bis r = 1), die ein Strich der Breite 2 ganz deckt; alles andere Gefüllte lehnt das Skript ab.
    Größe: 649 KB, im APK gepackt 193 KB (die Lizenz 1,5 KB); um so viel wächst die APK, der Code dazu ist klein.
  - **Lesen** (`LucideCatalog.parse` in `core`, dort getestet, auch mit der mitgelieferten Datei): wirft nie; eine Zeile,
    die nicht passt (andere Zahl an Feldern, ungültiger Name, keine Pfaddaten), fällt allein weg, bei doppelten Namen
    gilt die erste. `icons.LucideIcons.catalog` liest die Datei einmal je Prozess, wenn sie zuerst gebraucht wird
    (Auswahl geöffnet oder ein Symbol gezeichnet), immer im Hintergrund, und hält den Katalog danach im Speicher (grob
    auf der JVM gemessen rund 2,8 MB: Namen, Suchbegriffe, Pfaddaten). Die Vergleichsformen der Suche (rund 1 MB mehr)
    bildet er erst bei der ersten Suche (`by lazy`, Review 22 R1); wer nur zeichnet, hält sie nicht. Ist die Datei nicht
    lesbar (darf nicht vorkommen), gibt es keine Lucide-Symbole.
  - **Zeichnen** (`LucideIcons.render`): wie die Lucide-Vorgabe weißer Strich, 24er Raster auf die Größe skaliert,
    Strichbreite 2 im Raster, runde Enden und Ecken, Kantenglättung; als Bitmap in 48 dp wie alle Symbole, also passend
    skaliert in Kopfzeile (20 dp), Leiste (24 dp), Einstellungen, Raster der Auswahl, App-Menü und Startseite. Die
    Pfade parst `androidx.compose.ui.graphics.vector.PathParser` einmal und hält sie in einem `LruCache` (256 Pfade);
    ein Test in `app` liest alle Pfade der Datei mit diesem Parser. Die Bitmaps liegen im Zwischenspeicher der
    Zeichnungen (oben). Gezeichnet wird das ganze Raster ohne eigenen Rand: Der Inhalt liegt in Lucide meist zwischen 2 und
    22, füllt also wie die weißen Symbole der Apps gut 80 % des Felds.
  - **Verweis:** `AreaIcon.Lucide(name)` (Abschnitt „Bereiche“), in den Speicherformen `{"lucide":"name"}`. Kennt die
    mitgelieferte Fassung einen Namen nicht (etwa nach einem Update von Lucide umbenannt), gilt er als kein Symbol: der
    Bereich zeigt sein Kürzel, die App ihr normales Symbol; der Verweis bleibt.
  - **Lizenz:** Text in `app/src/main/assets/lucide/LICENSE.txt` (unverändert aus dem Paket, mit Copyright-Vermerk von
    Lucide und Feather), in der App unter Einstellungen → „Lizenzen“ → „Lucide-Symbole“ (Abschnitt „Einstellungen“).
  - **Symbole der Oberfläche** (Schritt 24): Menüs, Knöpfe und Listen zeichnen Liniensymbole aus Lucide als
    VectorDrawables `app/src/main/res/drawable/lu_<name>.xml` (weißer Strich, Breite 2 im 24er Raster, runde Enden,
    getönt in Compose über `ui.LineIcon`). Sie erzeugt `tools/lucide/build_ui_icons.py` (Aufruf
    `python3 -I tools/lucide/build_ui_icons.py`) aus `assets/lucide/icons.txt`; die Liste der Namen steht im Skript. Die
    Dateien nicht von Hand ändern; ein neues Symbol kommt in die Liste, dann das Skript erneut laufen lassen.
- **Paket-Sichtbarkeit:** `<queries>` im Manifest enthält zusätzlich die beiden Pack-Aktionen; keine neue
  Berechtigung. Darüber liest Atrium auch `drawable.xml` des Packs (`getResourcesForApplication`).
- **Annahmen:** Das Pack liegt im Hauptprofil; Symbole im Pack sind Ressourcen vom Typ `drawable`.

## Suche

`AppSearch.normalize` macht aus Name und Suchtext eine Vergleichsform: klein, ohne Akzente und
Umlautpunkte (Unicode NFD ohne Kombinationszeichen), `ß` → `ss`, alle Zeichen außer Buchstaben und
Ziffern → ein Leerzeichen. Treffer werden in vier Stufen gereiht, innerhalb einer Stufe
alphabetisch:

1. Der Name beginnt mit der Suche („spo“ → „Spotify“).
2. Ein Wort im Namen beginnt mit der Suche („han“ → „Google Hangouts“).
3. Die Anfangsbuchstaben der Wörter beginnen mit der Suche („ha“ → „Home Assistant“).
4. Die Suche steckt im Namen, Leerzeichen nicht mitgezählt („homeass“).

Hat eine App einen eigenen Namen (Schritt 20), zählen er und der Name aus dem System (`AppEntry.systemLabel`); es gilt
die bessere Stufe. Angezeigt und alphabetisch eingeordnet wird die App unter ihrem eigenen Namen.

Sortiert wird mit `java.text.Collator` in der Gerätesprache (Stärke SECONDARY: „Ärzte“ steht
neben „Amazon“); bei gleichem Namen nach Profil: Haupt, Klon, Arbeit. Versteckte Apps erscheinen nicht
in der Suche; bei aktiver Suche gibt es keine Bereiche, nur die Reihung nach Güte (Abschnitt „Bereiche“).
Apps in Ordnern (Schritt 18) findet die Suche wie alle anderen und zeigt die App selbst, nicht den
Ordner; der Name eines Ordners ist kein Treffer (Abschnitt „Ordner“).

## Berechtigungen

- `READ_CALENDAR` (Schritt 06): nur lesen, für die Kalender-Listen (Abschnitt „Kalender“) und die Auswahl der Kalender
  in den Einstellungen (Schritt 08, Abschnitt „Einstellungen“). Abgefragt erst auf Tippen auf „Kalender freigeben“
  (Startseite oder Einstellungen), nie beim Start.
- Benachrichtigungs-Zugriff (Schritt 07): keine `uses-permission`, sondern ein Dienst, den nur das System binden darf
  (`BIND_NOTIFICATION_LISTENER_SERVICE` am `NotificationService`, nicht exportiert). Den Zugriff erteilt der Nutzer in den
  Einstellungen über „Benachrichtigungen freigeben“ im Startmenü, nie beim Start; derselbe Zugriff gibt die
  Mediensitzungen der Musik-Karte frei (Abschnitt „Benachrichtigungen und Musik“).
- `INTERNET`, `REQUEST_INSTALL_PACKAGES` und `UPDATE_PACKAGES_WITHOUT_USER_ACTION` (Schritt 11): nur für das Auto-Update
  (Abschnitt „Auto-Update“). Atrium spricht ausschließlich `api.github.com/repos/axelcypher/atrium-launcher` und die
  Downloads der Releases dieses Repos auf `github.com` an; GitHub leitet die Downloads per HTTPS auf seinen
  Download-Speicher (eigener Host von GitHub) um, dem `HttpURLConnection` folgt. Kalender, Benachrichtigungen, Apps oder
  Einstellungen werden nie verschickt.
  Die Freigabe „Unbekannte Apps installieren“ erteilt der Nutzer in den Einstellungen, nie beim Start.
- `EXPAND_STATUS_BAR` (Schritt 19): nur, damit Wischen nach unten ohne Bedienungshilfe das Benachrichtigungsfeld öffnen
  kann (`StatusBarManager.expandNotificationsPanel`, Abschnitt „Gesten“). Normale Berechtigung ohne Nachfrage; Atrium
  öffnet damit nur, es schließt oder verändert nichts.
- Bedienungshilfe „Atrium-Gesten“ (Schritt 19): keine `uses-permission`, sondern ein Dienst, den nur das System binden
  darf (`BIND_ACCESSIBILITY_SERVICE` am `GestureService`, nicht exportiert). Einschalten kann ihn nur der Nutzer in den
  Bedienungshilfen des Systems (Einstellungsseite oder Hinweis, nie beim Start). Er liest nichts und kann nur das
  Benachrichtigungsfeld öffnen und den Bildschirm sperren, beides nur auf Anforderung der Startseite; Grenzen im
  Abschnitt „Gesten“.
- `SET_ALARM` (Schritt 12): nur, damit Tippen auf die Uhr die Wecker der Uhr-App zeigen darf
  (`ACTION_SHOW_ALARMS`); die Uhr-App von Android nimmt diese Aktion nur von Apps mit dieser Berechtigung an. Normale
  Berechtigung, ohne Nachfrage erteilt; Atrium stellt keine Wecker. Als Annahme geführt (docs/plan.md,
  „Annahmen“), bis der Auftraggeber anders entscheidet.
- `REQUEST_DELETE_PACKAGES` (Schritt 16): nur für „Deinstallieren“ im Popup einer App; ohne sie zeigt Android Apps ab
  targetSdk 28 den Dialog zu `ACTION_DELETE` nicht. Normale Berechtigung ohne Nachfrage; entfernt wird nur, was der
  Nutzer im Dialog des Systems bestätigt.
- `SET_WALLPAPER` (Schritt 21): nur für „Hintergrundbild wählen …“ (Abschnitt „Hintergrund des App-Menüs“): Atrium
  setzt das im Photo Picker gewählte Bild als Hintergrund des Startbildschirms, nur auf Tippen des Nutzers. Normale
  Berechtigung ohne Nachfrage. Das Bild selbst kommt aus dem Photo Picker des Systems ohne Berechtigung (Atrium bekommt
  nur das eine Bild); das Hintergrundbild des Systems liest Atrium nicht (dafür bräuchte es seit Android 14
  `READ_WALLPAPER_INTERNAL`, nur für System-Apps, oder „Zugriff auf alle Dateien“; Begründung in docs/plan.md,
  „Annahmen“).
- Sicherung (Schritt 13): keine `uses-permission`. Die Datei wählt der Nutzer in der Dateiauswahl des Systems
  (`ACTION_CREATE_DOCUMENT`, `ACTION_OPEN_DOCUMENT`); Atrium bekommt nur Zugriff auf diese eine Datei, solange es sie
  liest oder schreibt (Abschnitt „Sicherung“).
- Verknüpfungen anderer Apps (Schritt 16): keine `uses-permission`. `LauncherApps` gibt sie nur dem
  Standard-Startbildschirm (`hasShortcutHostPermission`); ist Atrium es nicht, fehlen sie im Popup.
- Verknüpfungen auf der Startseite (Schritt 17): ebenso keine `uses-permission`; Anheften, Abheften und Lesen der
  angehefteten Verknüpfungen erlaubt `LauncherApps` nur dem Standard-Startbildschirm. `PinShortcutActivity` ist
  exportiert (sonst könnte das System sie nicht starten, wie `AddItemActivity` in Launcher3) und nimmt nur
  `ACTION_CONFIRM_PIN_SHORTCUT` an. Damit kann jede installierte App sie ohne Berechtigung mit einer selbst gebauten
  Anfrage starten (`PinItemRequest` lässt sich aus einem Parcel bauen; jede Frage an sie beantwortet dann diese App).
  Schutz (Review 17 R1): Jeder Aufruf an die Anfrage und jedes Lesen ihrer Verknüpfung ist abgefangen
  (`AppShortcuts.pinRequest`, `accept`, `itemOf`, `labelOf`, `LauncherViewModel.shortcutOf`), Atrium stürzt also nicht
  ab. Die Anfrage bleibt im Prozess; `MainActivity` (exportiert für HOME) bekommt nur eine Marke und übergeht einen
  Intent ohne passende. Abgelegt wird nur, was das System nach dem Annehmen als angeheftet meldet, mit Name und Symbol
  vom System; eine Fälschung, die das Annehmen nur behauptet, legt nichts ab. Was bleibt: Eine Fälschung kann „Platz
  wählen“ mit erfundenem Namen und Symbol zeigen (wie jede App, die ihre eigene Verknüpfung anheften lässt), bis der
  Nutzer einen Platz tippt oder zurückgeht.

## Auto-Update

Atrium aktualisiert sich selbst aus den Releases des öffentlichen Repos (Schritt 11, Muster: `update` in pons-cast).

- **Quelle** (`core.UpdateClient`): `GET https://api.github.com/repos/axelcypher/atrium-launcher/releases/latest` ohne
  Token, User-Agent `atrium-updater`. 404 heißt „noch kein Release“. `releases/latest` liefert nie Entwürfe oder
  Vorabversionen; der Selektor verwirft sie zusätzlich. Testbuilds aus `dev` sind keine Releases und werden nie angeboten.
- **Auswahl** (`core.UpdateSelector`): nur Assets namens `atrium-<X.Y.Z>-<versionCode>-release.apk`
  (`core.UpdateAssetName`, so benennt `app/build.gradle.kts` die Ausgabe über `base.archivesName`), Versionscode größer
  als der installierte, Größe 1 Byte bis 200 MB. Die Adresse muss genau
  `https://github.com/axelcypher/atrium-launcher/releases/download/<tag>/<Name des Assets>` sein (zerlegt mit `URI`: kein
  anderer Host, kein Port, keine Anmeldedaten, keine Abfrage, keine Kodierungen oder Punktsegmente). Von mehreren gewinnt
  der höchste Code; den SHA-256 nimmt der Selektor aus dem Feld `digest` des Assets.
- **Wann** (`core.UpdateSchedule`): beim `onStart` des Startbildschirms, höchstens alle 6 Stunden nach einer Prüfung
  und frühestens 30 Minuten nach dem letzten Versuch; der Startbildschirm startet oft, GitHub erlaubt ohne Token 60
  Anfragen je Stunde. Eine zurückgestellte Uhr blockiert nicht. Gespeichert (SharedPreferences `update`, nur Zahlen)
  werden der letzte Versuch und die letzte Prüfung ohne neues Update. Findet eine Prüfung ein Update, gilt der Abstand nur
  im laufenden Prozess: Endet er, bevor das Update installiert ist, prüft der nächste Start sofort wieder (eine fertige APK
  im Ordner nimmt er ohne neuen Download), und nach einem Update räumt die erste Prüfung des neuen Prozesses die alte APK
  weg. Auch während ein Update auf Tippen wartet, wird geprüft; ein neueres Release ersetzt es. Debug-Builds prüfen nie
  (anderer Schlüssel).
- **Laden und Prüfen** (`update.AtriumUpdates`, `core.UpdateClient.download`, `update.ApkVerifier`): nach
  `cacheDir/updates/` (andere Dateien dort werden gelöscht, ebenso alles, wenn kein Update da ist), erst als `.part`;
  Größe und SHA-256 müssen stimmen, sonst bleibt keine Datei. Danach: Paketname gleich, Versionscode gleich dem
  angekündigten und größer als der installierte, Signatur wie bei Android (mehrere Signierer: dieselbe Menge, ein
  Signierer: ein gemeinsames Zertifikat in der Historie). Scheitert eine dieser Prüfungen, ist das dauerhaft
  (`UpdateException.permanent`): Atrium sperrt den Versionscode, zeigt nichts und lädt erst ein Release mit höherem Code.
  Netzfehler und abgerissene Downloads bleiben als „erneut versuchen“ stehen.
- **Installieren** (`update.ApkInstaller`, Ergebnis über `update.InstallResultReceiver`, nicht exportiert): eine
  `PackageInstaller`-Sitzung mit `USER_ACTION_NOT_REQUIRED`; eigene ältere Sitzungen (etwa eine, die auf Bestätigung
  wartet, auch aus einem früheren Prozess) verwirft Atrium vorher, weil jede eine Kopie der APK hält. Von selbst erst,
  wenn der Startbildschirm nicht zu sehen ist (`onStop`, nicht beim Neuaufbau der Activity), weil das Update den Prozess
  beendet; auf Tippen sofort, auch wenn der Download erst neu laufen muss. Mit der Freigabe „Unbekannte Apps
  installieren“ lässt Android eine App sich ohne Bestätigung selbst aktualisieren; verlangt es trotzdem eine
  (`STATUS_PENDING_USER_ACTION`), öffnet Atrium den Dialog nur auf Tippen und nur, solange es vorn ist; beim Verlassen
  wartet er auf das nächste Tippen. Nach verlangter Bestätigung, Abbruch oder einem Fehler installiert Atrium diese
  Version nicht mehr still, auch nicht in einem neuen Prozess (Versionscode in `update`), sonst gäbe es bei jedem
  Verlassen eine neue Sitzung. Ob das erste Update nach einer Installation per Browser oder ADB ohne Bestätigung läuft,
  wird mit dem ersten Release nach 0.1.0 am Gerät geprüft.
- **Anzeige** (`core.UpdateStatus`, `actionableVersion`): Ist ein Update bereit, braucht es die Freigabe oder eine
  Bestätigung oder ist es gescheitert, steht im Startmenü als erster Eintrag „Update auf X.Y.Z installieren“ bzw.
  „… erneut versuchen“. Tippen öffnet ohne Freigabe die Einstellung „Unbekannte Apps installieren“ für Atrium (mit dem
  Hinweis, danach noch einmal zu tippen), sonst den Bestätigungsdialog oder startet die Installation. Während Prüfung,
  Download und Installation zeigt Atrium nichts; eine gescheiterte Prüfung und ein gesperrtes Release bleiben still.
- **Grenzen:** Nur signierte Release-APKs lassen sich aktualisieren; ein Debug-Build muss vorher deinstalliert werden. Mit
  einem anderen Signierschlüssel scheitert jedes Update. Der Ablauf in `AtriumUpdates` ist nur am Code geprüft, ohne
  Tests (wie die übrige App-Schicht). 0.1.0 hat noch kein Auto-Update: Das erste Update kommt mit dem ersten Release
  danach, die Version 0.1.0 installiert man von Hand.
