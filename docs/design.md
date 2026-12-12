# Aussehen

Atrium nutzt das Designsystem **„Latinum Glas“** aller Latinum-Apps (Schritt 24, vom Auftraggeber am 12.12.2026 in
den Mockups freigegeben): dunkles Glas über dem eigenen Hintergrundbild, ruhig und kompakt. Aufbau und Verhalten der
früheren Entwürfe (Startseite Entwurf A, App-Menü-Layouts 1b, 1c, 4c) bleiben; Größen, Farben und Bausteine sind die
des Designsystems. Quelle der Werte sind die Mockups (Canvas-Seite `atrium`), im Code `AtriumColors`, `AtriumSize`
und `AtriumType` in `ui/Theme.kt` und die Bausteine in `ui/Components.kt`. Eigene Größen gibt es nur als benannte
Konstanten der Startseite (`ui/HomeScreen.kt`, `ui/HomeAgenda.kt`) und des App-Menüs (`ui/MenuLayouts.kt`,
`ui/AppMenu.kt`). Maße in dp bzw. sp.

## Grundsätze

- **Monochrom.** Weiß ist der einzige Akzent: kein Violett (weder `#7c5cff` noch Material-Standard). Der Hauptknopf
  ist weiß mit dunkler Schrift, gewählte Zeilen, Reiter und Knöpfe sind Weiß 16 % hinterlegt.
- **Rot nur für Löschen, Deinstallieren und Feldfehler** (Entscheidung des Auftraggebers vom 12.12.2026); sonst
  nirgends, auch nicht für Hinweise.
- **Akzentfarbe fest.** Eine einstellbare Akzentfarbe kommt erst mit einem späteren Feature-Release.
- **Kein Material-Standard-Look:** keine Material-AlertDialogs, keine Standard-Schalter; jede Fläche nutzt die
  Bausteine.
- Schrift: Systemschrift (Roboto) in den Material-Stilen auf die Größen des Designsystems gesetzt (Fließtext 15,
  Titel 20/600); Datum und Uhrzeit der Startseite in der japanischen Systemschrift.
- Status- und Navigationsleiste durchsichtig, helle Symbole.
- Texte kurz, deutsch, ohne Ausrufezeichen.

## Farben (`AtriumColors`)

| Rolle | Wert |
| --- | --- |
| Text | `#F2F2F2`; gedämpft `#A6A6A6`; dritte Stufe (aus, nicht verfügbar, Grenze erreicht) `#6F6F6F` |
| Schrift auf Weiß (Hauptknopf, Schalter an) | `#161616` |
| Rot (`Danger`) | `#E07A7A`; als Fläche 12 %, als Rand 30 % |
| Linie, Rand von Menüs | Weiß 10 %; Trennlinie in Menüs und Listen Weiß 8 % |
| Gewählt, Hervorhebung beim Ziehen | Weiß 16 %; Platz, der einen Ordner anlegt, Weiß 34 % |
| Feld, zweiter Knopf | Weiß 8 %, Rand Weiß 14 % |
| Kachel (Kürzel als letzter Rückfall) | Weiß 10 %, Rand Weiß 16 %; Kachel eines Bereichs Weiß 8 %; Ordner Weiß 16 % |
| Blatt (`Sheet`: Startmenü, Menüs, Hinweise, feste Überschrift in A–Z) | `#0C0C0C` 95 % |
| Dialog | `#0C0C0C` 97 %, Rand Weiß 8 %; Abdunklung hinter Startmenü und offenem Ordner Schwarz 40 % |
| App-Menü | Name im Raster `#DCDCDC`; Pfeil offen `#CFCFCF`, zu `#8C8C8C`; Linie neben der Leiste Weiß 10 % |
| Startseite | Text Weiß, Wochentag und Datum bzw. Uhrzeit der Kalender-Listen `#E8E8E8`; Textschatten Schwarz 85 %; Schatten der Symbole Schwarz 80 %; „+“ Weiß 35 % |
| Benachrichtigungspunkt | Weiß, Rand Schwarz 60 % |
| Musik-Karte | `#262626` 92 %, Rand Weiß 12 %; ohne Cover `#3B3B3B`; zweite Zeile `#A8A8A8` |

## Schleier

| Ebene | Wert |
| --- | --- |
| Leicht: Startseite und App-Menü (`LocalMenuScrim`) | Fläche `#383838`, Abdunklung einstellbar 0–90 % (Standard 55 %, Schritte 5 %); darunter Hintergrundbild und Startseite verwischt, 0–64 (Standard 48, Schritte 4, 0 = aus, höchstens 150 px), beide mit derselben Animation; Standard wie das Benachrichtigungsfeld von One UI (gemessen, Schritt 15) |
| Dicht: Seiten (`pageVeil()`) | `#161616` 72 % über dem verwischten Hintergrundbild, wenn das System oder Atrium verwischt; wie die Windows-Apps |
| Deckend | wird nicht verwischt (Bild scharf oder Unschärfe 0): Seiten auf dem Blatt (`#0C0C0C` 95 %), damit Text auf hellen Bildern lesbar bleibt |

- **Einstellbar** sind nur Unschärfe und Abdunklung des leichten Schleiers (Einstellungen, Abschnitt „App-Menü“):
  „Unschärfe“, „Abdunklung“ und „Standard“ (setzt beide zurück, beim Standard ohne Wirkung und `#6F6F6F`). Die Werte
  stehen als bloße Zahl wie die Kalender-Zahlen, die Einheit lesen nur Bedienungshilfen vor; Ändern wirkt sofort.
- **Ohne System-Blur** (Schritt 21, auf One UI blieb das Bild sonst scharf): Verwischt das Gerät gerade nicht, steht
  unter „Unschärfe“ gedämpft einer dieser Hinweise und darunter „Hintergrundbild wählen …“ (Photo Picker des Systems):
  - ohne gewähltes Bild: „Das Gerät verwischt das Hintergrundbild gerade nicht. Hintergrundbild in Atrium wählen, dann
    verwischt Atrium es selbst; bis dahin dunkelt es mindestens 75 % ab.“;
  - mit gewähltem Bild: „Das Gerät verwischt das Hintergrundbild gerade nicht; Atrium verwischt das hier gewählte
    selbst.“;
  - mit Unschärfe 0 (Atrium verwischt nichts und dunkelt nicht stärker ab) ohne Bild: „Das Gerät verwischt das
    Hintergrundbild gerade nicht. Steht Unschärfe über 0, verwischt Atrium ein hier gewähltes Hintergrundbild
    selbst.“, mit Bild: „Das Gerät verwischt das Hintergrundbild gerade nicht; steht Unschärfe über 0, verwischt
    Atrium das hier gewählte selbst.“

  Das gewählte Bild wird Hintergrund des Startbildschirms (der Sperrbildschirm bleibt), mittig zugeschnitten. Atriums
  eigene Unschärfe blendet mit derselben Feder wie die Ebene ein und aus, als Überblenden vom scharfen zum verwischten
  Bild; Lage und Ausschnitt sind die des Bilds beim System. Ohne Bild ist der leichte Schleier mindestens 75 % deckend,
  die Zahl unter „Abdunklung“ bleibt der eingestellte Wert. Lässt sich das Bild nicht setzen, kommt „Das
  Hintergrundbild ließ sich nicht setzen“.

## Größen (Android)

Verbindlich seit 12.12.2026 und **in allen Latinum-Apps gleich** (Atrium und Pons unterscheiden sich in den
Elementgrößen nicht). Im Code `AtriumSize` und `AtriumType`; Abweichungen nur mit Begründung im Designsystem.

| Element | Wert |
| --- | --- |
| Schrift | Roboto 15; Nebentext 13; klein 12; Knopf 14/500; Kartentitel 15/600; Seitentitel 20/600; Abschnittskopf 12/600 `#A6A6A6` |
| Knopf | 40 hoch (Tippfläche 48), Innenabstand 16, Ecken 12, Symbol 18 |
| Symbolknopf | 40 × 40 (Tippfläche 48), Symbol 22 |
| Eingabefeld | mit Beschriftung innen mindestens 48 (wächst mit der Schrift), einzeilig 40; Ecken 12. Einzeilige Suchfelder im Launcher 48 (Ausnahme: so in den freigegebenen Mockups) |
| Listenzeile | 48 einzeilig, 60 zweizeilig, Innenabstand 16, Symbol 22; Bereichszeilen in den Einstellungen 60 (zweizeilig) |
| Menü-/Popup-Eintrag | 44 (eigener Eintrag `AtriumMenuItem`, ohne Material), Schrift 15, Symbol 20; Menü 8 innen oben und unten (Material-`DropdownMenu`) |
| Chip / Reiter | 30 / 32, Schrift 13 |
| Schalter | 44 × 26; Kontrollkästchen 18 |
| App-Leiste | Titel 20/600, Symbolknöpfe 40 |
| Untere Bereichsleiste | 48 hoch, Beschriftung 11 |
| Ecken | Steuerelement 12, Karte/Gruppe 16, Dialog/Blatt 20 |
| Abstände | 4er-Raster; Seitenrand 16; zwischen Gruppen 12 |
| Launcher (Atrium) | App-Raster-Symbol 44, Beschriftung 11; Dock-Symbol 40; Startseite kompakt (~75 %, siehe unten); Symbol einer App in Listen 28 |
| Symbole | 22 (Leisten, Listen), 20 (Menüs), 18 (in Knöpfen), Strich 1.6 |

## Bausteine (`ui/Components.kt`)

| Baustein | Aussehen |
| --- | --- |
| `AtriumButton` | 40 hoch, Innenabstand 16, Ecken 12, Rand 1, Schrift 14/500, eine Zeile. Arten: `Primary` weiß (`#F2F2F2`) mit `#161616` halbfett (Hauptaktion), `Secondary` wie ein Feld, `Ghost` nur Text (Abbrechen), `Danger` rot auf Rot 12 % mit Rand Rot 30 % (Löschen, Deinstallieren); gesperrt 45 % deckend |
| `AtriumDialog`, `AtriumDialogSurface` | Fläche `#0C0C0C` 97 %, Ecken 20, Rand Weiß 8 %, innen 24, 14 zwischen den Teilen; Titel 20/600; Knöpfe rechtsbündig, 8 Abstand; die Fläche allein für Dialoge mit eigenem Aufbau |
| `DialogText` | Fließtext 15, Zeilenhöhe 21, gedämpft |
| `AtriumMenu` | Menü (Material-`DropdownMenu`) auf dem Blatt, Ecken 16, Rand Weiß 10 %, Schatten 12, 8 innen oben und unten |
| `AtriumMenuItem` | 44 hoch, Schrift 15 (eine Zeile mit „…“), 16 innen; links Liniensymbol 20 gedämpft oder eigenes Symbol (`leading`), rechts optional `trailing`; `danger` färbt Text und Symbol rot; gesperrt `#6F6F6F` |
| `MenuChevron`, `MenuCheck` | „›“ für Untermenüs (16, gedämpft); Haken der gewählten Option (18, weiß) |
| `MenuDivider` | Linie 1 hoch, Weiß 8 %, 4 oben und unten |
| `LineIcon` | Liniensymbol in Größe und Farbe |
| `PageTitle` | 20/600, 16 seitlich, 16 oben, 8 unten |
| `SectionHeader` | 12/600 gedämpft, 16 seitlich, 14 oben, 6 unten |
| `AtriumSwitch` | 44 × 26, rund; an: weiße Fläche mit dunklem Knopf 18; aus: Rand 2 in Weiß 40 % mit gedämpftem Knopf 12; Rolle „Schalter“ |
| `AtriumTabs` | Reiter einzeln, gleich breit, 8 Abstand, 32 hoch, Schrift 13, Ecken 12, ohne Rand; gewählt Weiß 16 % mit Schrift halbfett weiß, sonst gedämpft; Rolle „Reiter“ |
| `Modifier.listRow()` | Listenzeile mindestens 48 hoch, 16 seitlich |
| `pageVeil()` | Hintergrund der Seiten (siehe „Schleier“) |

## Liniensymbole

Symbole der Oberfläche (Menüs, Knöpfe, Griff, Pfeile, Musik-Karte) sind Lucide-Zeichnungen (Lizenz ISC) als
`res/drawable/lu_*.xml`, erzeugt von `tools/lucide/build_ui_icons.py`; fehlt eins, kommt sein Name dort in `NAMES`
und das Skript läuft neu. Sie werden mit `LineIcon` gezeichnet und getönt (Menü gedämpft, Löschen rot, sonst weiß).
Davon getrennt ist der Reiter „Lucide“ der Symbol-Auswahl (Schritt 22, siehe „Seiten“).

## Startseite

Entwurf A, kompakt (~75 % der früheren Werte, Schritt 24); in der sicheren Fläche: oben ab der Unterkante der
Statusleiste, unten ab der Oberkante der Navigationsleiste.

| Element | Wert |
| --- | --- |
| Schnellzugriffe | links 20, oben 22; drei Knöpfe 40 × 40 untereinander, 12 Abstand; Symbol 26 |
| Datum | rechts 24, oben 16; drei Zeilen, zueinander mittig: Wochentag 18 sp mittel, Tag als Zahl 64 sp fett (Zeilenhöhe 1.0, 2 darüber, 6 darunter), Monat 16 sp mittel |
| Uhrzeit | 27 unter dem Datum, rechts 26; zwei senkrechte Spalten, 20 sp mittel: rechts die Minuten, links die Stunde |
| Spalte der Uhrzeit | ein Zeichen je Zeile, mittig; Spaltenbreite 1.3 × Schriftgröße (26), Zeichenabstand 12 % der Schriftgröße (Zeilenhöhe 1.12 im Mockup); kleine Kana (っ, ゅ, ょ) nicht versetzt |
| Dock | links und rechts 20, unten 12 über der Navigationsleiste (im Mockup 28 samt Navigationsleiste); zwei Reihen, fünf gleich breite Spalten, Plätze 52 × 52 mittig, 12 zwischen den Reihen; Symbol 40 |
| Leerer Platz | „+“ 18 sp, dünn (`Light`), Weiß 35 % |
| Schatten | Text: Schwarz 85 %, 1 nach unten, Weichzeichnung 3. Symbole und „+“: schwarz gefärbte, weichgezeichnete Kopie darunter (2 weich, 1 nach unten, 80 %) |
| Kalender-Listen | unten: die letzte Zeile endet 14 über dem Dock; links und rechts 22; oben ganztägige Termine (Standard höchstens 3), darunter mit Uhrzeit (Standard höchstens 5), 10 Abstand; mindestens 16 unter Schnellzugriffen und Datum und 8 neben den Spalten der Uhrzeit |
| Zeile eines Termins | 17 hoch, 12 sp; drei Spalten mit 6 Abstand: Wochentag kurz (26 breit), Datum `TT/MM` bzw. Uhrzeit `HH:mm` (40 breit, Ziffern gleich breit; beide Breiten wachsen mit der Schrift), Titel halbfett in einer Zeile mit „…“; Titel Weiß, sonst `#E8E8E8`, Textschatten wie bei Datum und Uhrzeit |
| „Kalender freigeben“ | an der Stelle der Listen eine Zeile im Stil eines Titels (12 sp, halbfett, Weiß, Schatten) |
| Ziehen eines Symbols | angehobenes Symbol so groß wie auf seinem Platz, mit Schatten und Punkt, folgt dem Finger; der eigene Platz bleibt leer |
| Hervorhebung eines Platzes | beim Ziehen (auch der eigene) und bei „Platz wählen“: Weiß 16 %, Ecken 12, so groß wie der Platz |
| Verknüpfung auf einem Platz | Symbol weiß in der Größe eines App-Symbols (26 bzw. 40) mit demselben Schatten, ohne Symbol das Kürzel; kein Name, kein Punkt; pausiertes Profil 40 % deckend |
| Hinweis „Platz wählen“ | Blatt, Ecken 16, 20 innen links und rechts, 12 oben und unten; „Platz wählen“ 15 sp. Mit Verknüpfung oben Symbol 24 und Name 15 sp in einer Zeile (10 Abstand, „…“, höchstens 280 breit), darunter 4 Abstand und „Platz wählen“ 13 sp gedämpft |
| Ordner auf einem Platz | Kachel in Dock-Symbolgröße (40 bzw. 26), siehe „Ordner“ |

- **Aufbau:** Zwischen Uhrzeit und Dock stehen links die Kalender-Listen. Kein Griff unten; Wischen nach oben öffnet
  überall das App-Menü, auch über Dock und Schnellzugriffen. Symbole wie im App-Menü, ohne Kachel, pausiert 40 %
  deckend, als letzter Rückfall das Kürzel. Datum und Uhrzeit wachsen in sp mit der Schriftgröße; bei sehr großer
  Schrift kann die Uhrzeit bis ans Dock reichen, das wird bewusst nicht begrenzt. Tippen auf die Uhrzeit öffnet die
  Uhr-App ohne sichtbare Rückmeldung (sonst „Die Uhr lässt sich gerade nicht öffnen“); das Datum reagiert nicht auf
  Tippen, trägt für Bedienungshilfen aber die Aktion „Uhr öffnen“.
- **Plätze:** Leere Plätze zeigen ein schwaches „+“; fehlt die App eines Platzes oder ist eine Verknüpfung entfernt,
  deaktiviert oder Atrium nicht Standard-Startbildschirm, sieht er ebenso leer aus. Eine Verknüpfung sieht aus wie
  eine App (weißes Symbol ohne Namen); langes Drücken öffnet ihr Popup mit ihrem Namen als Titel und nur „Vom Platz
  entfernen“. Langes Drücken auf einen belegten Platz öffnet das Popup wie im App-Menü (Verknüpfungen, „App-Info“,
  „Vom Platz entfernen“, „Deinstallieren“) und hebt zugleich das Symbol an (Haptik); auf einem leeren „App wählen …“.
  Ziehen verschiebt die App auf einen anderen Platz oder tauscht, auch zwischen Dock und Schnellzugriffen; Loslassen
  über dem eigenen Platz oder daneben ändert nichts, ohne Animation. Für Bedienungshilfen heißt ein leerer Platz
  „Leerer Platz“, ein belegter wie seine App (mit „Arbeit“ oder „Klon“); statt des Ziehens gibt es „Nach vorn
  verschieben“ und „Nach hinten verschieben“, an Datum, Uhrzeit und jedem Platz „Apps öffnen“.
- **Platz wählen** („Auf die Startseite“): alle Plätze hervorgehoben, in der Mitte der Hinweis; Tippen legt ab („Hier
  ablegen“), Zurück, Home, Wischen nach oben, Tippen auf Uhr oder Termine und langes Drücken neben die Plätze brechen
  ab. Für eine Verknüpfung (aus dem Popup oder auf Anfrage einer anderen App) zeigt der Hinweis, was abgelegt wird;
  Tippen nimmt eine Anfrage an, Abbrechen lehnt sie ab; sonst „Die Verknüpfung lässt sich gerade nicht auf die
  Startseite legen“.
- **Gesten** (Schritt 19): Wischen nach unten öffnet das Benachrichtigungsfeld, Doppeltippen auf eine freie Stelle
  (auch das Datum) sperrt den Bildschirm; langes Drücken öffnet das Startmenü. Sperren geht nur über die
  Bedienungshilfe „Atrium-Gesten“; fehlt sie, kommt bei jedem Doppeltippen der Dialog „Bedienungshilfe für Gesten
  einschalten“, wirkt sie trotzdem nicht, „Der Bildschirm lässt sich gerade nicht sperren“.
- **Kalender-Listen:** Wochentag in der Kurzform der Gerätesprache („Mo.“), Datum und Uhrzeit fest als `TT/MM` und
  `HH:mm`. Ganztägige Termine, die vor heute begannen, stehen mit ihrem Anfangsdatum da; ein leerer Titel heißt „(Ohne
  Titel)“. Eine leere Liste nimmt keinen Platz ein; bei großer Schrift wächst eine Zeile (17 ist die Mindesthöhe). Bei
  wenig Platz beginnen die Listen nie näher als 16 unter Schnellzugriffen und Datum, was nicht passt, entfällt; neben
  einer langen Uhrzeit enden die Zeilen vor ihr. Tippen öffnet den Termin in der Kalender-App (sonst „Der Termin lässt
  sich gerade nicht öffnen“), langes Drücken das Startmenü, für Bedienungshilfen „Termin öffnen“ und „Startmenü
  öffnen“; vorgelesen wird der Wochentag ausgeschrieben. Ohne Berechtigung steht dort „Kalender freigeben“ (fragt bzw.
  öffnet die App-Info).

## App-Menü

Leichter Schleier über der Startseite (siehe „Schleier“); Suchfeld und Musik-Karte fest oben (1b, 1c) bzw. unten
(4c), darunter das gewählte Layout.

| Element | Wert |
| --- | --- |
| Suchfeld | 48 hoch, Ecken 12, Schrift 15, Feldfarben; oben (1b, 1c) 16 seitlich, 12 oben und unten; unten (4c) 12 seitlich, 12 darüber, 24 über dem unteren Rand |
| Zeile (Suchtreffer, 4c) | 48 hoch, 16 Einzug; Symbol 28, 14 Abstand, Name 15; rechts Hinweis „Arbeit“ oder „Klon“ (12, gedämpft, höchstens 120 breit) |
| 1b Kopfzeile | 48 hoch, 16 Einzug; Kachel 32 × 32 (Ecken 10, Weiß 8 %) mit dem Symbol des Bereichs (weiß) oder seinem Kürzel, 12 Abstand; Name 15 mittel; rechts Zahl der Apps 12 gedämpft („Arbeitsprofil“ bei „Geschäftlich“), Pfeil 12 |
| 1b Linie zwischen Bereichen | 1 hoch, Weiß 8 %, 16 Einzug |
| 1b Raster | 5 Spalten, 16 Einzug; Symbol 44 über dem Namen (11 sp, `#DCDCDC`, eine Zeile, mittig) |
| 1c Zeile | 32 hoch, Symbol 28, Schrift 13; rechts Hinweis und Bereich gedämpft, je höchstens 120 breit |
| 1c Überschrift | Buchstabe fett, weiß, 16 Einzug; fest beim Scrollen, solange sie oben sitzt auf dem Blatt, damit keine Zeile durchscheint |
| 1c Buchstabenleiste | rechts, ganze Höhe der Liste; `#` und A–Z gleichmäßig verteilt, 11 sp; ohne Apps `#6F6F6F`; unter 14 je Buchstabe fällt sie weg |
| 4c Leiste | Knöpfe 48 hoch: Symbol 22 (weiß, auch ungewählt) oder Kürzel 16 sp über dem Namen 11 sp (eine Zeile); gewählt Weiß 16 %, Text weiß und fett, sonst gedämpft; daneben Linie 1 in Weiß 10 % |
| 4c gewählter Bereich | Name als Kartentitel, darunter „N Apps“ 13 gedämpft („Arbeitsprofil“ bei „Geschäftlich“) |
| App eines pausierten Profils | Name gedämpft, Symbol 40 % deckend |
| Benachrichtigungspunkt | weiß, ohne Zahl, oben rechts am Symbol; Durchmesser 22 % der Symbolgröße (Raster 44 → 9.7, Zeile 28 → 6.2, Dock 40 → 8.8, Schnellzugriffe 26 → 5.7), außen 1.5 Rand in Schwarz 60 % |
| Musik-Karte | 56 hoch (wächst mit großer Schrift), Ecken 16, innen 8 links, 6 rechts, oben und unten; Cover 40 × 40 (Ecken 10, ohne Cover „♪“); Titel 14 mittel, darunter „Interpret · App“ 12, je eine Zeile mit „…“; Knopf 40, rund, Abspielen bzw. Pause als Liniensymbol |
| Lage der Musik-Karte | 1b, 1c: unter dem Suchfeld, 16 seitlich, 10 darunter, 12 bis zur Liste; 4c: oben im Inhaltsbereich, 16 seitlich, 8 oben, darunter der Name des Bereichs |

- **Layouts** (Schritt 04): „Akkordeon“ (1b), „A–Z“ (1c), „Leiste links“ und „Leiste rechts“ (4c; rechts steht nur
  die Leiste rechts, die Zeilen bleiben linksbündig, Auftraggeber 12.12.2026). Auswahl in den Einstellungen.
- **Bereiche** erscheinen als Kopfzeile im Akkordeon, als Knopf der Leiste oder in A–Z als Name rechts in jeder Zeile,
  in ihrer Reihenfolge; bei aktiver Suche keine Überschriften. Kachel und Leiste zeigen das Symbol des Bereichs, sonst
  das Kürzel (`Monogram`); während ein Symbol lädt, bleibt die Fläche leer. Ist das Arbeitsprofil pausiert, bleibt
  „Geschäftlich“ sichtbar, seine Apps sind gedämpft (Bedienungshilfen: „pausiert“).
- **Symbole:** aus dem Icon-Pack Whicons, unverändert; sonst weiß (einfarbige Ebene der App, sonst ihre Silhouette),
  ohne Kachel. Das Kürzel in der Kachel nur, wenn sich gar kein Symbol zeichnen lässt. Geladen wird einmal in 48
  (`ICON_BITMAP_SIZE`), gezeichnet wird nur verkleinert. Im Raster ist kein Platz für „Arbeit“ oder „Klon“; dort nur
  für Bedienungshilfen.
- **Punkte** (Schritt 07, vom Auftraggeber bestätigt): an allen Einträgen desselben Pakets im selben Profil, in allen
  Layouts, Suchtreffern und auf der Startseite; nicht an Knöpfen der Leiste, in „Versteckte Apps“ und „App wählen …“.
  Bei pausierten Apps in derselben Abdunklung. Bedienungshilfen: „neue Benachrichtigungen“.
- **Musik-Karte:** Fehlt der Titel, „(Ohne Titel)“; fehlt der Interpret, nur die App (Name aus dem System, weil die
  Karte nur das Paket kennt). Sie erscheint und verschwindet ohne Animation.
- **Eigener Name und eigenes Symbol** (Schritt 20) gelten überall, wo die App erscheint; A–Z und Buchstabenleiste
  ordnen nach dem eigenen Namen, die Suche findet auch den Namen aus dem System.

## Menüs und Popups

Alle Menüs sind `AtriumMenu` mit `AtriumMenuItem`: Popup einer App, eines Platzes, eines Bereichs, eines Ordners, die
Untermenüs „Bereich …“ und „In Ordner …“. Einträge 44/15 mit Liniensymbol 20 gedämpft links (Info, Stift, Bild,
Ordner, Raster, Auge, Haus, Mülleimer …), Verknüpfungen mit ihrem eigenen Symbol 20, Untermenü mit „›“, gewählte
Option mit Haken, Löschen und Deinstallieren rot. Das Startmenü ist ein Blatt mit Ecken 20, Einträge 48/15.

- **Popup einer App** (Schritt 16, langes Drücken mit Haptik): oben bis zu vier Verknüpfungen der App, eine Linie,
  dann „App-Info“, „Umbenennen …“, „Symbol ändern …“, „In Ordner …“ (nur wenn es etwas anzubieten gibt) bzw. im
  offenen Ordner „Aus Ordner entfernen“, „Bereich …“ (Bereiche mit Haken am aktuellen, „Neuer Bereich …“),
  „Verstecken“, „Auf die Startseite“ und „Deinstallieren“. Ohne „Bereich …“ für Apps aus „Geschäftlich“, ohne
  „Deinstallieren“ für System-Apps ohne Update; in einem Ordner der Startseite ohne „Bereich …“, „Verstecken“ und „Auf
  die Startseite“. Ohne Verknüpfungen (oder wenn Atrium nicht Standard ist) fehlen Block und Linie. Zieht der Finger
  weiter, schließt das Popup, das App-Menü blendet aus und die App hängt in Dock-Größe am Finger über der Startseite;
  ebenso eine Verknüpfung nach langem Drücken (Bedienungshilfen: „Auf die Startseite“). In „Versteckte Apps“ nur
  „Wieder zeigen“. Tippen daneben, Drehen oder eine Änderung der Tastatur schließt es.
- **Menü eines Bereichs** (Schritt 14; Tippen in den Einstellungen, langes Drücken auf Kopfzeile oder Knopf der
  Leiste): „Umbenennen …“, „Symbol …“, „Symbol entfernen“ (nur mit Symbol), im App-Menü „Nach vorn“ und „Nach hinten“
  (am Anfang bzw. Ende ohne), „Löschen“ (nicht bei „Apps“ und „Geschäftlich“).
- **Menü eines Ordners:** „Umbenennen …“ und „Auflösen“ (ohne Rückfrage, die Apps bleiben).
- **Startmenü** (langes Drücken neben die Plätze): „Einstellungen“, ohne Benachrichtigungs-Zugriff danach
  „Benachrichtigungen freigeben“; gibt es ein Update (Schritt 11), zuerst „Update auf X.Y.Z installieren“ (nach einem
  Fehler „… erneut versuchen“).

## Dialoge

Alle Dialoge nutzen `AtriumDialog`: Titel 20/600, Text 15 gedämpft, Knöpfe 40 rechts; „Abbrechen“ als Text-Knopf
(`Ghost`), die Hauptaktion weiß (`Primary`), Löschen und Deinstallieren rot (`Danger`). Eingabefelder mindestens 48 (wachsen mit
der Schrift), Ecken 12, Feldfehler rot darunter (Nebentext 13).

- **„Neuer Bereich“ / „Bereich umbenennen“:** Namensfeld, „Abbrechen“ und „Anlegen“ bzw. „Umbenennen“ (vorbelegt,
  Cursor am Ende). Ein ungültiger Name lässt den Dialog offen mit dem Grund unter dem Feld („Der Name fehlt“,
  „Höchstens 40 Zeichen“, „Diesen Namen gibt es schon“, „Der Name ist dem Arbeitsprofil vorbehalten“); Tippen nimmt
  den Fehler weg. Ist der Bereich weg: „Den Bereich gibt es nicht mehr“. „Neuer Ordner“ und „Ordner umbenennen“ sind
  derselbe Dialog (gleiche Namen erlaubt).
- **„App umbenennen“:** wie oben, vorbelegt mit dem angezeigten Namen; darunter gedämpft „Originalname: …“ (höchstens
  zwei Zeilen), dann der Fehler („Höchstens 50 Zeichen“). Knöpfe „Zurücksetzen“ (nur mit eigenem Namen), „Abbrechen“,
  „Umbenennen“; leer oder mit dem Originalnamen setzt „Umbenennen“ zurück.
- **„„Spiele“ löschen?“:** „Seine Apps stehen danach in „Apps““, Knöpfe „Abbrechen“ und „Löschen“ (rot).
- **„Bedienungshilfe für Gesten einschalten“:** Text je Geste (sie liest keine Inhalte, die Geste lässt sich
  ausschalten), „Abbrechen“ und „Zur Einstellung“.
- **„Einrichtung wiederherstellen?“** (Schritt 13): Übersicht in Absätzen, scrollt bei großer Schrift: „Sicherung vom
  12.12.2026, 14:05 (Atrium 0.2.0)“, „Enthält 9 Bereiche, 2 versteckte Apps, 11 Plätze, 4 eigene Namen, Layout des
  App-Menüs, Hintergrund des App-Menüs, Kalender-Optionen und Gesten.“, bei Bedarf „Nicht lesbar, bleibt wie jetzt:
  …“, „Nicht in der Sicherung, bleibt wie jetzt: …“, „Teile aus einer neueren Version von Atrium werden
  übersprungen.“, zuletzt „Die jetzige Einrichtung wird dabei ersetzt.“; Knöpfe „Abbrechen“ und „Wiederherstellen“.
  Versteckte Apps und eigene Symbole nur, wenn es welche gibt; „Geschäftlich“ zählt nur mit Arbeitsprofil. Fehler im
  selben Dialog („Sichern nicht möglich“ bzw. „Wiederherstellen nicht möglich“, Grund, „OK“): „Die Datei ist keine
  Sicherung von Atrium.“, „Die Datei ist zu groß für eine Sicherung von Atrium.“, „Die Sicherung stammt aus einer
  neueren Version von Atrium. Nach einem Update lässt sie sich einspielen.“, „Die Sicherung enthält nichts, was sich
  übernehmen lässt.“, „Die Datei lässt sich nicht lesen.“, beim Wiederherstellen dazu „Die Einrichtung bleibt, wie sie
  ist.“ Erfolg meldet eine kurze Meldung („Sicherung gespeichert“, „Einrichtung wiederhergestellt“).
- **Lizenzen:** Titel „Lucide-Symbole“, Lizenztext 13, scrollt, Knopf „OK“.

## Seiten

Einstellungen, „Versteckte Apps“, „App wählen …“ und die Symbol-Auswahl: Hintergrund `pageVeil()`, Titel `PageTitle`
(„App wählen …“ hat statt des Titels das Suchfeld wie in 1b), Abschnitte `SectionHeader`, Zeilen 48 (zweizeilig 60),
Seitenrand 16, Text 15, Nebentext 13 gedämpft.

| Element | Wert |
| --- | --- |
| Auswahl (Layout, Kalender, „Wie in der Kalender-App“) | Zeile, gewählt bzw. angehakt mit Haken rechts, ohne Kästchen |
| Schalter (Gesten) | `AtriumSwitch` rechts; lange Namen bis zwei Zeilen |
| Zahl (Tage voraus, Höchstzahlen, Unschärfe, Abdunklung) | Name links; rechts „−“ und „+“ in runden Knöpfen 40, dazwischen der Wert (Ziffern gleich breit, 32 breit, mittig); Knopf an der Grenze `#6F6F6F` |
| Kalender | Name, darunter Konto gedämpft, je eine Zeile mit „…“; ohne Anzeigenamen „(Ohne Namen)“ |
| Bereich | Zeile 60 (zweizeilig), Kachel wie in der Kopfzeile von 1b, Name (bei „Geschäftlich“ darunter „Arbeitsprofil“); rechts der Griff (Liniensymbol) |
| Gezogener Bereich | liegt über den anderen, folgt dem Finger; Weiß 16 % |
| „Bedienungshilfe“ | darunter „Zum Sperren nötig, liest keine Inhalte“ gedämpft, rechts „an“ bzw. „aus“ wie ein Wert |
| Symbol-Auswahl | Reiter „Whicons“, „Lucide“, „Apps“ als `AtriumTabs` (ohne Pack ohne „Whicons“); Suchfeld wie im App-Menü; Raster mit Symbol 44 über dem Namen 11 (eine Zeile); das aktuelle Symbol Weiß 16 % |
| Lucide-Symbol (Reiter „Lucide“) | weißer Strich wie die Lucide-Vorgabe (24er Raster, Strichbreite 2, runde Enden), auf den Platz skaliert wie jedes Symbol, ohne Kachel, nicht eingefärbt |

- **Einstellungen** (Schritt 08): Abschnitte „App-Menü“ (die vier Layouts, darunter Unschärfe und Abdunklung, siehe
  „Schleier“), „Kalender“ (erst „Tage voraus“, „Ganztägig höchstens“ und „Mit Uhrzeit höchstens“, dann „Wie in der
  Kalender-App“ und die Kalender nach Konto und Name; ohne Berechtigung „Kalender freigeben“; lassen sie sich nicht
  lesen, „Kalender lassen sich gerade nicht lesen“), „Bereiche“, „Gesten“, „Sicherung“ („Sichern …“ und
  „Wiederherstellen …“, Dateiauswahl des Systems, Vorschlag `atrium-JJJJ-MM-TT.json`) und zuletzt „Lizenzen“.
  Bedienungshilfen lesen Name und Wert einer Zahl zusammen („Tage voraus: 7“), die Knöpfe heißen „Tage weniger“, „Tage
  mehr“ usw.; Schalter haben die Rolle „Schalter“. Beim Schließen blendet die Seite als Ganzes aus.
- **Bereiche ordnen** (Schritt 14): nur über den Griff (langes Drücken, Ziehen, ohne Animation der anderen Zeilen;
  am Rand scrollt die Seite mit); Tippen sonst öffnet das Menü des Bereichs. Ein neuer Bereich kommt hinten an, vor
  „Geschäftlich“, solange das zuletzt steht; „Geschäftlich“ erscheint nur mit Arbeitsprofil.
- **Symbol-Auswahl** (Schritte 14, 20, 22): für Bereiche und Apps; beginnt beim Reiter des aktuellen Symbols, sonst
  beim ersten. Für Apps ist „Originalsymbol“ die erste Zelle (nicht beim Suchen); ohne eigenes Symbol ist auch die
  Zelle der App unter „Apps“ hell hinterlegt. Die Namen der Zeichnungen stehen lesbar unter dem Symbol; eine, die sich
  nicht zeichnen lässt, bleibt leer. Lucide sucht in englischen Namen und Suchbegriffen („Suche auf Englisch, z. B.
  train“); kein Treffer: „Kein Symbol gefunden“.

## Ordner

| Element | Wert |
| --- | --- |
| Symbol eines Ordners | überall gleich: Kachel in der Größe eines App-Symbols (Raster 44, Dock 40, Schnellzugriffe 26), Weiß 16 %, Ecken 30 % der Kante; darauf die ersten vier Apps im Raster 2 × 2 (je 34 % der Kante, 8 % Abstand, oben links beginnend; pausierte 40 % deckend, freie Felder leer) |
| Offener Ordner | Blatt mit Ecken 20, mittig über der Abdunklung Schwarz 40 %, 24 seitlich, höchstens 440 breit; Name 20/600; Raster mit 4 Spalten wie im Akkordeon (Symbol 44, Name 11); über 420 hoch scrollt es |
| Hervorhebung beim Ziehen | Zelle unter dem Finger Weiß 16 %; auf der Startseite ein Platz, über dem eine App 0,5 s ruht, Weiß 34 % |

- Name und Punkt wie bei einer App (Punkt, sobald eine App darin Benachrichtigungen hat); auf der Startseite ohne
  Namen. Bedienungshilfen: „Name, Ordner mit 3 Apps“.
- Er öffnet mit Einblenden und leichtem Vergrößern; Tippen daneben oder Zurück schließt ihn. Außerhalb loslassen nimmt
  die App heraus (im App-Menü zurück in ihren Bereich, auf der Startseite hängt sie am Finger über den Plätzen).
  Loslassen über dem stärker hervorgehobenen Platz legt beide Apps in einen neuen Ordner „Ordner“; über einem Ordner
  geht es ohne Warten hinein.

## App-Symbol A1

Giebel mit Raster: weiße Linien auf `#0C0C0C`. Adaptive Icon (`mipmap-anydpi/ic_launcher.xml`): Hintergrund
`@color/ic_launcher_background` (`#0C0C0C`), Vordergrund `drawable/ic_launcher_foreground.xml` in Weiß, derselbe
Vordergrund als einfarbige Ebene (`monochrome`) für eingefärbte Symbole des Systems.
