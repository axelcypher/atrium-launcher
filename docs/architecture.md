# Architektur

Atrium ist eine einzige Android-App mit einer Activity. Alles, was sich ohne Gerät prüfen lässt,
liegt im Modul `core` (reines Kotlin, JVM-Tests); `app` verbindet es mit Android und zeichnet die
Oberfläche mit Jetpack Compose.

| Modul | Paket | Inhalt |
| --- | --- | --- |
| `core` | `de.axelcypher.atrium.core` | `AppKey`, `AppEntry` (App ohne Android-Typen) mit `ProfileKind`, `AppSearch` (Sortierung und Suche), `Areas` (Bereiche, Zuordnungen, versteckte Apps, Abschnitte des Menüs), `AreasJson` (Speicherform), `MenuContent` (Inhalt des App-Menüs), `Monogram` (Kürzel), `IconPackFilter` (Zuordnung aus `appfilter.xml`), `GlyphFit` (Lage weißer Symbole) |
| `app` | `de.axelcypher.atrium` | `MainActivity`, `LauncherViewModel`, `apps.InstalledApps`, `areas.AreaStore`, `icons.IconPacks`, `icons.AppIcons`, `ui.*` |

## Startbildschirm

- `MainActivity` trägt die Kategorien HOME und DEFAULT (wählbar als Startbildschirm) und LAUNCHER
  (aus einem anderen Launcher startbar). `singleTask`, `stateNotNeeded`, `clearTaskOnLaunch` wie bei
  anderen Launchern. Das Fenster ist durchsichtig und zeigt das Hintergrundbild des Systems
  (`Theme.Atrium`, `windowShowWallpaper`).
- Zurück auf dem leeren Startbildschirm tut nichts (eigener Callback am Dispatcher); offene Menüs
  schließen über `BackHandler` in `LauncherScreen`, die Vorrang haben.
- Die Home-Taste bei schon sichtbarem Atrium kommt als `onNewIntent` mit Kategorie HOME an und
  schließt alle Menüs (`LauncherViewModel.goHome`).
- Zustand (App-Liste, Bereiche, Suchtext, offene Menüs) liegt im `LauncherViewModel`, die Oberfläche bekommt
  ihn als `LauncherState` und meldet alles über `LauncherActions` zurück. Der Suchtext ist
  Compose-Zustand (`mutableStateOf`), nicht Flow: Ein Textfeld mit asynchron nachgeliefertem Wert
  verliert beim schnellen Tippen Zeichen. Der Inhalt des Menüs (`menu`, `MenuContent`: ohne Suche
  Abschnitte, mit Suche Treffer) rechnet im Hintergrund und darf dem Text kurz nachlaufen; Enter
  rechnet deshalb den besten Treffer frisch (`bestMatch`).
- Die Suche wird geleert, wenn das App-Menü ganz ausgeblendet ist (`onDispose`), nicht schon beim
  Schließen; sonst spränge die Liste während der Ausblend-Animation.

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

## Bereiche

Apps stehen im App-Menü in Bereichen (heute Tabs und Ordner in Nova), jede App in genau einem. Logik in
`core` (`Areas`, `AreasJson`, `MenuContent`), Speicherung in `app` (`areas.AreaStore`).

- **Modell** (`Areas`, unveränderlich, jede Änderung liefert einen neuen Wert): Liste der Bereiche
  (`Area`: Kennung und Name) in fester Reihenfolge, Zuordnung `AppKey` → Kennung, Menge versteckter
  `AppKey`s. Die Kennung ist stabil und unabhängig vom Namen (neu angelegt: zufällige UUID; gelesen:
  1–64 Zeichen aus Buchstaben, Ziffern, `-`, `_`).
- **„Apps“** (Kennung `apps`) ist der Standardbereich: Jede App ohne Zuordnung steht dort, eine Zuordnung
  zu „Apps“ wird als „keine Zuordnung“ gespeichert. Er lässt sich umbenennen und verschieben, aber nicht
  löschen; fehlt er in der Datei, steht er vorn.
- **„Geschäftlich“** ergibt sich aus dem Arbeitsprofil (alle Apps mit `ProfileKind.WORK`), wird nicht
  gespeichert und steht immer zuletzt; ohne Arbeitsprofil fehlt er. Apps lassen sich weder hinein- noch
  herausschieben (im Menü fehlt „Bereich …“, `LauncherViewModel.assignArea` ignoriert sie). Der Name ist
  als Bereichsname vergeben.
- **Namen:** bereinigt (Unicode NFC, unsichtbare Formatzeichen außer ZWJ entfernt, Leerraum und
  Steuerzeichen als ein Leerzeichen, ohne Rand), 1–40 Zeichen (Codepunkte), eindeutig ohne Rücksicht
  auf Groß- und Kleinschreibung.
- **Änderungen:** anlegen (hinten), umbenennen, löschen (die Apps fallen nach „Apps“), verschieben, App
  zuordnen, verstecken, zeigen. Ungültiges (leerer, zu langer oder doppelter Name, unbekannte Kennung,
  „Apps“ löschen, Position außerhalb) weisen sie mit `AreaError` ab, der Zustand bleibt gleich
  (`AreaEdit`). Im App-Menü gibt es bisher nur zuordnen, anlegen (mit Zuordnung), verstecken und zeigen;
  umbenennen, löschen und sortieren kommen in die Einstellungen (Schritt 08).
- **Versteckte Apps** behalten ihren Bereich (beim Wiederzeigen stehen sie wieder dort), fehlen im Menü
  und in der Suche und stehen in „Versteckte Apps“ (Eintrag im Startmenü). Auch Apps aus „Geschäftlich“
  lassen sich verstecken.
- **Verwaiste Einträge:** Zuordnungen und versteckte Apps zu Apps, die es gerade nicht gibt, bleiben
  erhalten (die App kann zurückkommen) und stören nicht.
- **Menü** (`MenuContent.of`): ohne Suche Abschnitte (`Areas.group`): die Bereiche in ihrer Reihenfolge,
  darin die Apps alphabetisch (die App-Liste ist schon sortiert), versteckte Apps und leere Bereiche
  weggelassen, „Geschäftlich“ zuletzt. Mit Suche keine Abschnitte, sondern die Treffer nach Güte
  (`MenuContent.results`, auch für Enter), ohne versteckte Apps.
- **Speicherform** (`AreasJson`): JSON mit Versionsfeld, Zuordnungen und versteckte Apps sortiert, Apps in
  der Textform von `AppKey`. Beispiel (erfundene Pakete):

  ```json
  {
    "version": 1,
    "areas": [
      { "id": "apps", "name": "Apps" },
      { "id": "6f1c2a9e-0d1b-4c55-9a43-2f8f5b7d1e20", "name": "Medien" }
    ],
    "assignments": {
      "org.example.mail/org.example.mail.MainActivity#0": "6f1c2a9e-0d1b-4c55-9a43-2f8f5b7d1e20"
    },
    "hidden": ["org.example.game/org.example.game.Start#0"]
  }
  ```

  Lesen wirft nie: Unbekannte Felder zählen nicht, kaputte Einträge (falscher Typ, fehlendes Feld,
  ungültige Kennung oder ungültiger Name, doppelte Kennung oder doppelter Name, Zuordnung zu unbekanntem
  Bereich, kaputter `AppKey`) fallen einzeln weg (`Areas.of`). Eine kaputte Datei, eine fehlende oder
  andere `version` ergibt `null` (`AreasJson.decode`); `AreaStore` geht dann leer weiter (nur „Apps“),
  legt aber vorher eine Kopie `areas.json.broken-<Zeit>` daneben, damit die nächste Änderung die Datei
  nicht unbesehen ersetzt (z. B. nach dem Zurückgehen auf eine ältere Version). Gleiche Kopien entstehen
  nicht doppelt, es bleiben höchstens drei. Scheitert die Kopie, speichert er in diesem Prozess nichts. Eine neue Fassung bekommt eine neue Nummer.
  Der Import aus Nova (Schritt 10) baut über `Areas.of` oder die Änderungen denselben Zustand.
- **Datei:** `areas.json` in `filesDir`, geschrieben von `AreaStore` über `android.util.AtomicFile`: erst in
  die Nachbardatei `areas.json.new`, dann umbenennen; bricht das Schreiben ab, bleibt die vorige Fassung.
  Lesen und Schreiben laufen auf `Dispatchers.IO`, nie gleichzeitig (ein Mutex für den ganzen Prozess,
  auch wenn ein neues ViewModel liest, während das alte noch schreibt). Die Datei ist von der
  System-Sicherung ausgenommen (`data_extraction_rules.xml`), nichts verlässt das Gerät.
- **Ablauf im `LauncherViewModel`:** Beim Start liest es zuerst die Datei, dann lädt es die App-Liste;
  vorher zeigt das Menü keine App, es gibt also keine Änderung, die das Lesen überschriebe. Danach
  schreibt genau ein Sammler des `StateFlow` jede neue Fassung (bei schnellen Änderungen nur die
  neueste), eine nach der anderen; so überschreibt nie eine ältere Fassung eine neuere. Ein begonnenes
  Schreiben läuft beim Schließen zu Ende (`NonCancellable`); eine Änderung, die der Sammler nicht mehr
  abgeholt hat, schreibt `onCleared` über `AreaStore.writeDetached` nach. Die Abschnitte
  rechnen im Hintergrund (`Dispatchers.Default`), wie die Suche.

## Symbole

Jede App zeigt ihr Symbol aus dem Icon-Pack Whicons; hat Whicons keins (oder ist es nicht installiert),
wird die App weiß dargestellt (Vorgabe, docs/plan.md). `icons.AppIcons` zeichnet ein Symbol als Bitmap in
der verlangten Pixelgröße, in Stufen; jeder Fehler (Pack entfernt, Ressource kaputt) und jedes leere
Ergebnis führt zur nächsten Stufe, nie zum Absturz:

1. **Pack:** `IconPackFilter.find(paket, klasse)` nennt ein Drawable, das im Pack existiert. Es wird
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
Profil-Abzeichen.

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
- **Kalendersymbole:** Drawable-Name = Präfix + Tag im Monat. Den Tag bestimmt
  `LauncherViewModel.refreshCalendarDay` in `MainActivity.onStart` neu (der Startbildschirm kommt bei
  jedem Zurückkehren und nach dem Einschalten des Bildschirms nach vorn). Bleibt er über Mitternacht
  sichtbar, folgt der Wechsel erst mit Schritt 05 (Uhr und Datum der Startseite).
- **Zwischenspeicher:** `LruCache` im Speicher (höchstens ein Achtel des Heaps), Schlüssel aus `AppKey`,
  Pixelgröße und, nur bei Kalendersymbolen, dem Tag. Bei jedem Laden der App-Liste
  (`LauncherViewModel.reload`: Start, Apps oder Profile geändert, auch ein Update des Packs selbst,
  Sprachwechsel) wird das Pack parallel zur Liste neu gelesen und der Speicher geleert. Ein Ladestand
  (`generation`) sorgt dafür, dass vorher begonnene Ladevorgänge nicht im neuen Speicher landen.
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
- **Oberfläche:** `LauncherState.icons` ist eine `IconSource` (Lader, Tag, Ladestand). Jede Zeile lädt ihr
  Symbol per `produceState` mit den Schlüsseln `AppKey`, Größe und `IconSource`. Was schon im Speicher
  liegt, steht sofort da; sonst bleibt die Fläche leer, bis das Symbol fertig ist. Eine neue `IconSource`
  (neuer Ladestand oder Tag) lädt neu, das alte Symbol bleibt bis dahin stehen.
- **Paket-Sichtbarkeit:** `<queries>` im Manifest enthält zusätzlich die beiden Pack-Aktionen; keine neue
  Berechtigung.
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

Sortiert wird mit `java.text.Collator` in der Gerätesprache (Stärke SECONDARY: „Ärzte“ steht
neben „Amazon“); bei gleichem Namen nach Profil: Haupt, Klon, Arbeit. Versteckte Apps erscheinen nicht
in der Suche; bei aktiver Suche gibt es keine Bereiche, nur die Reihung nach Güte (Abschnitt „Bereiche“).

## Berechtigungen

Bisher keine. Spätere Schritte brauchen `READ_CALENDAR` (06) und den Benachrichtigungs-Zugriff (07);
Internet ist nicht vorgesehen.
