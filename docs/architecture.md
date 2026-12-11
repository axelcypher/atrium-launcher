# Architektur

Atrium ist eine einzige Android-App mit einer Activity. Alles, was sich ohne Gerät prüfen lässt,
liegt im Modul `core` (reines Kotlin, JVM-Tests); `app` verbindet es mit Android und zeichnet die
Oberfläche mit Jetpack Compose.

| Modul | Paket | Inhalt |
| --- | --- | --- |
| `core` | `de.axelcypher.atrium.core` | `AppKey`, `AppEntry` (App ohne Android-Typen), `AppSearch` (Sortierung und Suche), `Monogram` (Kürzel), `IconPackFilter` (Zuordnung aus `appfilter.xml`), `GlyphFit` (Lage weißer Symbole) |
| `app` | `de.axelcypher.atrium` | `MainActivity`, `LauncherViewModel`, `apps.InstalledApps`, `icons.IconPacks`, `icons.AppIcons`, `ui.*` |

## Startbildschirm

- `MainActivity` trägt die Kategorien HOME und DEFAULT (wählbar als Startbildschirm) und LAUNCHER
  (aus einem anderen Launcher startbar). `singleTask`, `stateNotNeeded`, `clearTaskOnLaunch` wie bei
  anderen Launchern. Das Fenster ist durchsichtig und zeigt das Hintergrundbild des Systems
  (`Theme.Atrium`, `windowShowWallpaper`).
- Zurück auf dem leeren Startbildschirm tut nichts (eigener Callback am Dispatcher); offene Menüs
  schließen über `BackHandler` in `LauncherScreen`, die Vorrang haben.
- Die Home-Taste bei schon sichtbarem Atrium kommt als `onNewIntent` mit Kategorie HOME an und
  schließt alle Menüs (`LauncherViewModel.goHome`).
- Zustand (App-Liste, Suchtext, offene Menüs) liegt im `LauncherViewModel`, die Oberfläche bekommt
  ihn als `LauncherState` und meldet alles über `LauncherActions` zurück. Der Suchtext ist
  Compose-Zustand (`mutableStateOf`), nicht Flow: Ein Textfeld mit asynchron nachgeliefertem Wert
  verliert beim schnellen Tippen Zeichen. Die Trefferliste (`shown`) rechnet im Hintergrund und darf
  dem Text kurz nachlaufen; Enter rechnet deshalb den besten Treffer frisch (`bestMatch`).
- Die Suche wird geleert, wenn das App-Menü ganz ausgeblendet ist (`onDispose`), nicht schon beim
  Schließen; sonst spränge die Liste während der Ausblend-Animation.

## Apps

- `InstalledApps` liest über `LauncherApps.getActivityList` die startbaren Activities aller Profile
  (`LauncherApps.profiles`: Hauptprofil, Arbeitsprofil). Atrium selbst fehlt in der Liste. Jedes
  Profil außer dem eigenen gilt vorerst als Arbeitsprofil; Profilarten unterscheidet Schritt 03.
  Ein Profil, das beim Lesen wegfällt, fehlt nur selbst; eine App, deren Name sich nicht als
  Schlüssel schreiben lässt, fehlt nur selbst.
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
neben „Amazon“); bei gleichem Namen erst das Hauptprofil.

## Berechtigungen

Bisher keine. Spätere Schritte brauchen `READ_CALENDAR` (06) und den Benachrichtigungs-Zugriff (07);
Internet ist nicht vorgesehen.
