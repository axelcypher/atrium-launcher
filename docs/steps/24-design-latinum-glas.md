# 24 – Design „Latinum Glas“

Status: bestanden (7.98)
Abhängig von: 13, 16–23 (Stand 0.3.0)
Komplexität: komplex

## Ziel
Atrium bekommt das einheitliche Designsystem „Latinum Glas“ aller Latinum-Apps, so wie es der Auftraggeber am
12.12.2026 in den Mockups freigegeben hat („atrium kann so raus“): 100 % der Ansichten, kompakte Größen wie in allen
Latinum-Apps, Weiß als einziger Akzent, Rot nur für Löschen, Deinstallieren und Feldfehler, neues App-Symbol A1.

## Kontext (nur diese Dateien lesen)
- Mockups (verbindlich, Quelle der Werte): Generator `/mnt/project-files/designsystem/atrium/gen/atrium.py`, Bilder
  `/mnt/project-files/designsystem/atrium/vorschau/Atrium-01…11-*.png` (Canvas-Seite `atrium`).
- Größen: `/mnt/project-files/designsystem/groessen.md` (Abschnitt Android). Sie stehen als `AtriumSize`/`AtriumType`
  in `ui/Theme.kt`; Farben in `AtriumColors`.
- Bausteine: `ui/Components.kt` (`AtriumDialog`, `AtriumButton`, `AtriumMenu`, `AtriumMenuItem`, `MenuDivider`,
  `MenuChevron`, `MenuCheck`, `LineIcon`, `PageTitle`, `SectionHeader`, `AtriumSwitch`, `AtriumTabs`, `pageVeil`).
- Liniensymbole: `res/drawable/lu_*.xml` (Lucide, erzeugt von `tools/lucide/build_ui_icons.py`; fehlt eins, dort in
  `NAMES` ergänzen und das Skript laufen lassen).
- App-Symbol A1: `/mnt/project-files/app-icons/` (README.md, `svg/atrium-symbol.svg`, `gen/vd.py`, `gen/shapes.py`).
- `docs/design.md`, `docs/architecture.md` (nur die betroffenen Abschnitte).

## Umfang
- Theme und Bausteine (erledigt vor dem Umbau): Größen, Farben, Material-Schriften, Bausteine, Liniensymbole.
- Startseite kompakt (~75 %): Datum 18/64/16 (Abstände 2/6), Uhr 20 (Spalte 26, Abstand 27 unter dem Datum,
  rechts 26), Schnellzugriffe 40 mit Symbol 26, Abstand 12, links 20 oben 22 unter der Statusleiste; Dock-Platz
  52 mit Symbol 40, Zeilenabstand 12, Rand 20, unten 28 (inkl. Navigationsleiste wie bisher); Kalender 12, Zeile 17,
  Spalten 26/40, Rand 22, 14 über dem Dock; „+“ 18; Hervorhebung Ecken 12. Ordner auf der Startseite: Kachel in
  Dock-Symbolgröße.
- App-Menü (alle vier Layouts): Raster-Symbol 44, Name 11; Bereichskopf 48 mit Schrift 15, Kachel 32; A–Z
  Buchstabenzeile 32/13, Leiste rechts 11; Leiste 4c Knöpfe 48 hoch, Symbol 22, Beschriftung 11; Listenzeilen 48 mit
  App-Symbol 28, Schrift 15; Suche 48, Ecken 12, Schrift 15; Musik-Karte Knopf 40; Seitentitel 20/600.
- Menüs (Popup einer App, eines Platzes, eines Bereichs, eines Ordners, Untermenüs „Bereich …“/„In Ordner …“,
  Startmenü-Einträge): `AtriumMenu`/`AtriumMenuItem`, Eintrag 44/15, Liniensymbol 20 gedimmt links wie in den
  Mockups (Info, Stift, Bild, Ordner, Raster, Auge, Haus, Mülleimer …), Verknüpfungen mit ihrem Symbol 20,
  Untermenü mit „›“, gewählte Option mit Haken, Löschen/Deinstallieren rot. Startmenü als Blatt Ecken 20, Einträge 48/15.
- Dialoge: alle über `AtriumDialog` (Titel 20/600, Text 15 gedimmt, Knöpfe 40 rechts, Hauptknopf weiß, Abbrechen als
  Text-Knopf, Löschen/Deinstallieren rot). Eingabefelder mit Beschriftung mindestens 48 (wachsen mit der Schrift), Ecken 12,
  Feldfehler rot.
- Seiten (Einstellungen, Versteckte Apps, App wählen, Symbolauswahl): Hintergrund `pageVeil()`, Titel `PageTitle`,
  Abschnitte `SectionHeader`, Zeilen 48 (zweizeilig 60, Bereichszeilen 60), Rand 16, Schalter `AtriumSwitch` (Gesten;
  „Wie in der Kalender-App“ ist eine Haken-Zeile), Zahlen mit runden Knöpfen 40 (Tippfläche 48), Reiter der
  Symbolauswahl als `AtriumTabs`, Raster der Symbolauswahl 44 mit Namen 11.
- Ordner: Blatt Ecken 20, Name 20/600, Raster wie App-Menü.
- App-Symbol A1 (Giebel mit Raster) als Adaptive Icon mit einfarbiger Ebene, Hintergrund #0C0C0C.
- `docs/design.md` vollständig auf die neuen Werte; `docs/architecture.md` nur, wo Bausteine/Dateien neu sind.
- Nicht dazu: Akzentfarbe einstellbar (nächstes Feature-Release), neue Funktionen, Logik in `core`.

## Akzeptanzkriterien
- Jede Ansicht entspricht dem Mockup (Größen, Farben, Symbole, Reihenfolge); keine eigenen Größen außerhalb von
  `AtriumSize`/`AtriumType` bzw. der Startseiten-Konstanten.
- Kein Material-Standard-Look mehr sichtbar (kein Violett/Lila, keine Material-AlertDialogs, keine Standard-Switches).
- Rot nur für Löschen, Deinstallieren und Feldfehler.
- Verhalten unverändert (alle bestehenden Tests grün), Bedienungshilfen (Rollen, Beschreibungen) bleiben.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün.
- `docs/design.md` aktualisiert.

## Nachtrag (Review 24, Versuch 1)
- Reiter der Symbolauswahl: `AtriumTabs` (einzelne Reiter ohne Rand, 8 Abstand, 32/13, wie Mockup 09) statt
  `AtriumSegment`; `AtriumSegment` entfällt.
- „Wie in der Kalender-App“ ist eine Haken-Zeile wie in Mockup 08, kein Schalter.
- Menü-Einträge 44 als eigener Eintrag ohne Material; das Menü (Material-`DropdownMenu`) hat 8 innen oben und unten.
- Eingabefelder mit Beschriftung mindestens 48 (wachsen mit der Schrift); einzeilige Suchfelder im Launcher 48 wie in
  den freigegebenen Mockups. Knöpfe und Symbolknöpfe 40 haben eine Tippfläche von 48.
