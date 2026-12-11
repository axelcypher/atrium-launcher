# 02 – Symbole

Status: bestanden (Review 9.0, Versuch 1)
Abhängig von: 01
Komplexität: komplex

## Ziel

Jede App im App-Menü zeigt ihr Symbol aus dem Icon-Pack Whicons. Hat Whicons für eine App kein
Symbol (oder ist Whicons nicht installiert), wird die App weiß dargestellt. Symbole werden im
Hintergrund geladen und zwischengespeichert, das Menü ruckelt dadurch nicht.

## Kontext (nur diese Dateien lesen)

- docs/plan.md (Vorgaben, Zeile 02)
- docs/architecture.md
- docs/design.md
- app/src/main/kotlin/de/axelcypher/atrium/apps/InstalledApps.kt
- app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt
- app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt (`MonogramTile`, `AppRow`)
- app/src/main/AndroidManifest.xml

## Hintergrund: Icon-Packs

Icon-Packs im Format von ADW/Nova (Whicons gehört dazu, Paket `com.whicons.iconpack`) sind
normale Apps. Sie melden sich mit Activities für die Intent-Aktionen `org.adw.launcher.THEMES`
und `com.novalauncher.THEME`. Die Zuordnung steht in `appfilter.xml`, als Ressource
`res/xml/appfilter.xml` oder, bei manchen Packs, als `assets/appfilter.xml`:

```xml
<resources>
  <item component="ComponentInfo{com.example.mail/com.example.mail.MainActivity}" drawable="example_mail" />
  <item component="ComponentInfo{com.example.notes/.Start}" drawable="example_notes" />
  <calendar component="ComponentInfo{com.example.calendar/com.example.calendar.Main}" prefix="example_calendar_" />
  <iconback img1="..." /> <iconmask img1="..." /> <iconupon img1="..." /> <scale factor="..." />
</resources>
```

- `item`: Symbol für genau diese Activity; `drawable` ist ein Drawable-Name im Pack.
- Ein Klassenname mit führendem Punkt ist relativ zum Paket (`.Start` → `com.example.notes.Start`).
- `calendar`: dynamisches Kalendersymbol, Drawable-Name = `prefix` + Tag im Monat (1–31).
- `iconback`, `iconmask`, `iconupon`, `scale` gestalten fremde Symbole um. Atrium nutzt sie
  **nicht**, weil Apps ohne Pack-Symbol weiß dargestellt werden (Vorgabe).
- Kaputte Einträge (fehlendes Attribut, falsches Format, unbekanntes Drawable) gibt es in echten
  Packs; sie werden übersprungen, nie ein Absturz.
- Lesen: `packageManager.getResourcesForApplication(paket)`, dann
  `getIdentifier("appfilter", "xml", paket)` (XmlResourceParser) bzw. `assets.open("appfilter.xml")`
  mit `Xml.newPullParser()`; Drawables über `getIdentifier(name, "drawable", paket)` und
  `ResourcesCompat.getDrawableForDensity`.

## Umfang

- **`core`** (ohne Android, mit Tests): `IconPackFilter` als reine Zuordnung, gebaut aus
  Einträgen `(component, drawable)` und `(component, prefix)`:
  - Komponenten-Text `ComponentInfo{paket/klasse}` lesen, relative Klassen auflösen, Leerzeichen
    am Rand tolerieren; ungültige Einträge verwerfen.
  - Suche für `(paket, klasse)`: zuerst genau diese Activity; sonst der erste Eintrag desselben
    Pakets (in Reihenfolge der Datei), damit Apps mit anderer Start-Activity trotzdem ihr Symbol
    bekommen; sonst nichts.
  - Ergebnis unterscheidet festes Symbol und Kalendersymbol (Name für einen gegebenen Tag).
  - Bei doppelten Einträgen für dieselbe Komponente gilt der erste.
- **`app`**:
  - `IconPacks`: installierte Icon-Packs über die beiden Intent-Aktionen finden (`<queries>` im
    Manifest um diese Aktionen ergänzen); `appfilter.xml` des gewählten Packs lesen und als
    `IconPackFilter` halten.
  - Gewähltes Pack: vorerst fest Whicons (`com.whicons.iconpack`), falls installiert. Die Auswahl
    in den Einstellungen folgt in Schritt 08; die Stelle dafür ist eine Konstante bzw. ein
    Parameter, kein verstreuter Text.
  - `AppIcons` (Lader): Symbol einer App als Bitmap in gegebener Pixelgröße.
    1. Pack-Symbol, falls der Filter eins nennt und das Drawable existiert.
    2. Sonst weiß: die einfarbige Ebene (`AdaptiveIconDrawable.getMonochrome()`, ab API 33
       vorhanden) in Weiß.
    3. Sonst das normale App-Symbol als weiße Silhouette (Alpha des Symbols, Farbe Weiß).
    App-Symbol über `LauncherApps.resolveActivity` bzw. `LauncherActivityInfo.getIcon(dichte)`,
    auch für das Arbeitsprofil. Fehler (Pack entfernt, Ressource kaputt) führen zur nächsten Stufe,
    nie zum Absturz.
  - Zwischenspeicher: `LruCache` im Speicher, Schlüssel aus `AppKey`, Größe und bei
    Kalendersymbolen dem Tag. Nach jedem Neuladen der App-Liste (Installation, Update, auch des
    Packs selbst) wird er geleert und der Filter neu gelesen. Laden im Hintergrund, nie im
    Hauptthread.
  - Der Tag für Kalendersymbole wird in `onStart` neu bestimmt (der Startbildschirm kommt bei
    jedem Zurückkehren und nach dem Einschalten des Bildschirms nach vorn).
  - App-Menü: statt `MonogramTile` das Symbol, 40 dp, ohne Kachel-Hintergrund. Solange es lädt,
    bleibt die Fläche leer (kein Flackern über das Kürzel). `Monogram` bleibt nur als letzte
    Rückfallstufe, falls auch die Silhouette scheitert.
- Nicht dabei: Auswahl eines anderen Packs (08), Punkte für Benachrichtigungen (07), Symbole auf
  der Startseite (05, nutzt aber denselben Lader), Bereiche (03).

## Akzeptanzkriterien

- Tests in `core` für `IconPackFilter`: genaue Komponente, relative Klasse, Rückfall auf das
  Paket, Kalendersymbol mit Tag, doppelte und kaputte Einträge, keine Zuordnung.
- Ist Whicons installiert, zeigt das Menü für zugeordnete Apps dessen Symbol; ohne Zuordnung bzw.
  ohne Whicons ist jede App weiß (einfarbige Ebene oder Silhouette).
- Ein Icon-Pack mit kaputter `appfilter.xml` oder fehlenden Drawables führt nicht zum Absturz.
- Symbole werden nicht im Hauptthread geladen; schnelles Scrollen lädt dieselbe App nicht mehrfach
  gleichzeitig.
- Keine neuen Berechtigungen außer der Paket-Sichtbarkeit (`<queries>`).
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün, keine Warnungen.
- Code-Doku in `docs/` aktualisiert (`architecture.md` Abschnitt „Symbole“, `design.md`).
