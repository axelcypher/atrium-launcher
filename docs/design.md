# Aussehen

Vorgabe aus den Entwürfen (Design-Canvas „Launcher – Entwürfe“, Dezember 2026): schwarz-weiß über
dem eigenen Hintergrundbild, ruhig und kompakt. Atrium folgt bewusst **nicht** dem Latinum-Look
der Windows-Apps (kein Akzent `#7c5cff`), sondern dem Stil des bisherigen Startbildschirms.

| Element | Wert |
| --- | --- |
| Text | `#F2F2F2`, gedämpft `#A6A6A6` |
| Abdunklung im App-Menü | Fläche `#383838`, Deckkraft einstellbar 0–90 % (Standard 55 %); darunter Hintergrundbild und Startseite verwischt, 0–64 dp (Standard 48 dp, 0 = aus; höchstens 150 px), beide gleich stark und mit derselben Animation. Standard wie das Benachrichtigungsfeld von One UI (gemessen; Schritt 15, vorher Schwarz 55 % ohne Unschärfe), das ebenso alles darunter verwischt. Ebenso unter „Versteckte Apps“, Einstellungen und „App wählen …“ |
| Symbol im App-Menü | 40 dp, ohne Kachel-Hintergrund; weiße Symbole füllen mittig 80 % der Fläche |
| Kachel (Kürzel, nur Rückfall) | Weiß 10 %, Rand Weiß 16 %, Ecken 12 dp, 40 dp groß |
| Suchfeld | Weiß 8 %, Rand Weiß 14 %, Ecken 14 dp, 48 dp hoch |
| Blatt (Startmenü) | `#0C0C0C`, 95 % deckend, obere Ecken 24 dp |
| Zeile (Suchtreffer, versteckte Apps) | 56 dp hoch, Name 16 sp; Hinweis „Arbeit“ oder „Klon“ rechts, 12 sp, gedämpft |
| Suchfeld oben (1b, 1c) | 16 dp seitlich, 12 dp oben und unten |
| Suchfeld unten (4c) | 12 dp seitlich, 12 dp darüber, 24 dp über dem unteren Rand |
| App eines pausierten Profils | Name gedämpft, Symbol 40 % deckend |
| Dialog „Neuer Bereich“ | Fläche wie das Blatt (`#0C0C0C`, 95 %), Ecken 24 dp; Feld wie das Suchfeld; Fehler 13 sp darunter |
| Dialog „App umbenennen“ | wie „Neuer Bereich“; unter dem Feld „Originalname: …“ 13 sp gedämpft (8 oben, 4 eingerückt, höchstens zwei Zeilen), darunter der Fehler; Knöpfe „Zurücksetzen“ (nur mit eigenem Namen), „Abbrechen“, „Umbenennen“ |
| Versteckte Apps | wie das App-Menü (Abdunklung, Zeilen), Titel 20 sp statt Suchfeld |
| Einstellungen | wie „Versteckte Apps“ (Abdunklung, Titel 20 sp); Überschrift eines Abschnitts 13 sp mittel, gedämpft, 20 Einzug, 16 oben, 4 unten; Zeilen mindestens 56 hoch, 20 Einzug, Text 16 sp; Haken „✓“ 16 sp rechts in einer 24 breiten Spalte, 12 Abstand zum Text |
| Kalender in den Einstellungen | Name 16 sp, darunter Konto 13 sp gedämpft, je eine Zeile mit „…“; 8 oben und unten; ohne Anzeigenamen „(Ohne Namen)“ |
| Hinweis in den Einstellungen | „Kalender lassen sich gerade nicht lesen“ an der Stelle der Kalender, wenn das Lesen scheitert: Zeile wie die anderen, Text 16 sp gedämpft, ohne Bedienung |
| Zahl in den Einstellungen | Name 16 sp links; rechts „−“ und „+“ (20 sp) in runden Knöpfen 48 × 48, dazwischen der Wert (16 sp, Ziffern gleich breit, 32 breit, mittig), 8 zum Rand; Knopf an der Grenze `#6F6F6F` |
| Bereich in den Einstellungen | Zeile fest 56 hoch, 20 Einzug; Kachel wie in der Kopfzeile von 1b (34 × 34, Symbol 20 oder Kürzel), 12 Abstand, Name 16 sp (bei „Geschäftlich“ darunter „Arbeitsprofil“ 13 sp gedämpft); rechts der Griff: drei Linien 18 × 12 (1.6 dick, gedämpft) in einer Fläche 48 × 48, 8 zum Rand |
| Gezogener Bereich | liegt über den anderen, folgt dem Finger; Fläche Weiß 16 %, Ecken 14, 8 seitlich (wie der gewählte Knopf der Leiste) |
| Symbol-Auswahl | wie die Einstellungen (Abdunklung, Titel 20 sp „Symbol für „Name““, für Bereich oder App); Reiter „Whicons“, „Lucide“ und „Apps“ je ein Drittel der Breite (ohne Pack „Lucide“ und „Apps“ je halbe), 40 hoch, 16 seitlich, 8 Abstand, Ecken 14, gewählt Weiß 16 % mit Text weiß und fett (14 sp), sonst gedämpft; Suchfeld wie im App-Menü (16 seitlich, 12 oben und unten); Raster mit Zellen ab 72 breit, 12 seitlich, 4 zwischen den Zeilen: Symbol 40 über dem Namen (6 Abstand, 10.5 sp, `#DCDCDC`, eine Zeile), 8 innen oben und unten; das aktuelle Symbol Weiß 16 %, Ecken 14 |
| Hinweis unter „Unschärfe“ | „Für das Hintergrundbild am Gerät gerade nicht verfügbar“ direkt unter der Zeile: 13 sp gedämpft, 20 seitlich, 8 unten; nur solange das Gerät keine Unschärfe zwischen Fenstern zeigt (ausgeschaltet oder nicht unterstützt; die Startseite wird dann weiter verwischt) |
| „Standard“ (Unschärfe und Abdunklung) | Zeile wie „Kalender freigeben“ (16 sp, mindestens 56 hoch); beim Standard ohne Wirkung und `#6F6F6F` |
| Gesten in den Einstellungen | Schalter wie „Wie in der Kalender-App“ (16 sp, Haken „✓“, mindestens 56 hoch), lange Namen bis zwei Zeilen; „Bedienungshilfe“ 16 sp, darunter „Zum Sperren nötig, liest keine Inhalte“ 13 sp gedämpft, rechts „an“ bzw. „aus“ 16 sp (12 Abstand), 8 oben und unten |
| Hinweis „Bedienungshilfe für Gesten einschalten“ | Dialog wie „„Spiele“ löschen?“ (Fläche wie das Blatt, Ecken 24); Text je Geste, Knöpfe „Abbrechen“ und „Zur Einstellung“ |
| Sicherung in den Einstellungen | Abschnitt „Sicherung“ am Ende der Seite; „Sichern …“ und „Wiederherstellen …“ als Zeilen wie „Kalender freigeben“ (16 sp, mindestens 56 hoch) |
| Lizenzen in den Einstellungen | Abschnitt „Lizenzen“ ganz am Ende, nach „Sicherung“; „Lucide-Symbole“ als Zeile wie „Sichern …“; Dialog wie „Einrichtung wiederherstellen?“ (Fläche wie das Blatt, Ecken 24) mit dem Lizenztext 13 sp, der scrollt, Knopf „OK“ |
| Lucide-Symbol | weißer Strich wie die Lucide-Vorgabe (24er Raster, Strichbreite 2 im Raster, runde Enden und Ecken), auf die Größe des Platzes skaliert wie jedes Symbol (Bereich: Kachel 20, Leiste 24; App: 28 bis 44 im Dock; Raster der Auswahl 40); ohne Kachel-Hintergrund, nicht eingefärbt |
| Dialog „Einrichtung wiederherstellen?“ | wie „„Spiele“ löschen?“ (Fläche wie das Blatt, Ecken 24); Text in Absätzen mit 8 Abstand, scrollt bei großer Schrift; Knöpfe „Abbrechen“ und „Wiederherstellen“. Fehler im selben Dialog: Titel „Sichern nicht möglich“ bzw. „Wiederherstellen nicht möglich“, Grund, Knopf „OK“ |
| Status- und Navigationsleiste | durchsichtig, helle Symbole |

**Layouts des App-Menüs** (Schritt 04, ohne Suche; Maße in dp bzw. sp):

| Element | Wert |
| --- | --- |
| 1b Kopfzeile | 52 hoch, 16 Einzug; Kachel 34 × 34 (Ecken 10, Weiß 8 %) mit dem Symbol des Bereichs (20, weiß) oder seinem Kürzel (13 sp, halbfett), 12 Abstand; Name 15.5 sp, mittel; rechts Zahl der Apps 12 sp gedämpft („Arbeitsprofil“ bei „Geschäftlich“), Pfeil 12 × 12 (offen nach oben `#CFCFCF`, zu nach unten `#8C8C8C`) |
| 1b Linie zwischen Bereichen | 1 hoch, Weiß 8 %, 16 Einzug |
| 1b Raster | 5 Spalten, 16 Einzug, Abstände 12 (Zeilen) und 4 (Spalten), unten 14; Symbol 40 über dem Namen (6 Abstand, 10.5 sp, `#DCDCDC`, eine Zeile, mittig) |
| 1c Zeile | 40 hoch, 16 Einzug; Symbol 28, Name 15 sp; rechts Hinweis (12 sp) und Bereich (11 sp), gedämpft, je höchstens 120 breit |
| 1c Überschrift | 13 sp, fett, weiß, 16 Einzug, 6 oben und unten; fest beim Scrollen, solange sie oben festsitzt mit Fläche wie das Blatt (`#0C0C0C`, 95 %), damit keine Zeile durchscheint |
| 1c Buchstabenleiste | 24 breit, ganze Höhe der Liste; `#` und A–Z gleichmäßig verteilt, 10.5 sp; ohne Apps `#6F6F6F` |
| 4c Leiste | 76 breit, 6 vom Rand, 8 oben und unten, Knöpfe 72 breit mit 4 Abstand: Symbol 24 (weiß, auch ungewählt) oder Kürzel 20 sp über dem Namen 10.5 sp (eine Zeile), 10 innen oben und unten; gewählt Weiß 16 %, Ecken 14, Text weiß und fett, sonst `#A6A6A6` |
| 4c Linie neben der Leiste | 1 breit, Weiß 10 % |
| 4c gewählter Bereich | Name 22 sp, halbfett; darunter „N Apps“ 13 sp gedämpft („Arbeitsprofil“ bei „Geschäftlich“); 16 Einzug, 8 oben und unten |
| 4c Zeile | 44 hoch, 16 Einzug; Symbol 28, Name 15 sp, Hinweis 12 sp (höchstens 120 breit); bei „Leiste rechts“ gleich wie links (Symbol links, linksbündig), nur die Leiste steht rechts (Auftraggeber 12.12.2026) |
| Auswahl des Layouts | auf der Einstellungsseite unter „App-Menü“: die vier Layouts als Zeilen (16 sp), das aktive mit Haken (bis Schritt 08 im Startmenü) |

**Startseite** (Schritt 05, Entwurf A; Maße in dp bzw. sp, in der sicheren Fläche: oben ab der Unterkante der
Statusleiste, unten ab der Oberkante der Navigationsleiste):

| Element | Wert |
| --- | --- |
| Schnellzugriffe | links 22, oben 26; drei Knöpfe 48 × 48 untereinander, 18 Abstand; Symbol 32 |
| Datum | rechts 28, oben 20; drei Zeilen, zueinander mittig: Wochentag 24 sp mittel, Tag als Zahl 88 sp fett (Zeilenhöhe 1.0, 4 darüber, 8 darunter), Monat 21 sp mittel |
| Uhrzeit | 36 unter dem Datum, rechts 34; zwei senkrechte Spalten, 27 sp mittel: rechts die Minuten, links die Stunde |
| Spalte der Uhrzeit | ein Zeichen je Zeile, mittig in der Spalte; Zeichenabstand 6 % der Schriftgröße, Spaltenbreite 1.3 × Schriftgröße; kleine Kana (っ, ゅ, ょ) nicht versetzt |
| Dock | links und rechts 16, unten 12; zwei Reihen, fünf gleich breite Spalten, Knöpfe 60 × 60 mittig, 18 zwischen den Reihen; Symbol 44 (Schritt 12, vorher 52 und 30) |
| Leerer Platz | „+“ 20 sp, dünn (`Light`), Weiß 35 % |
| Schrift | Datum und Uhrzeit in der japanischen Systemschrift (Sprache des Texts Japanisch), Weiß |
| Schatten | Text: Schwarz 85 %, 1 nach unten, Weichzeichnung 3. Symbole und „+“: schwarz gefärbte, weichgezeichnete Kopie darunter (2 weich, 1 nach unten, 80 %) |
| Auswahl-Liste „App wählen …“ | wie „Versteckte Apps“ (Abdunklung, Zeilen 56), Suchfeld oben wie in 1b statt Titel |
| Kalender-Listen | unten: die letzte Zeile endet 16 über dem Dock (Schritt 12, vorher oben ab 456); links und rechts 26; oben ganztägige Termine (Standard höchstens 3), darunter mit Uhrzeit (Standard höchstens 5; beides einstellbar, Schritt 08), 12 Abstand; mindestens 16 unter Schnellzugriffen und Datum und 8 neben den Spalten der Uhrzeit |
| Zeile eines Termins | 19 hoch, 13.5 sp; drei Spalten mit 8 Abstand: Wochentag kurz (30 breit), Datum `TT/MM` (ganztägig) bzw. Uhrzeit `HH:mm` (44 breit, Ziffern gleich breit; beide Breiten wachsen mit der Schrift), Titel halbfett in einer Zeile mit „…“ |
| Farben der Listen | Wochentag und Datum bzw. Uhrzeit `#E8E8E8`, Titel Weiß; Textschatten wie bei Datum und Uhrzeit |
| „Kalender freigeben“ | an der Stelle der Listen (unten, 16 über dem Dock) eine Zeile im Stil eines Titels (13.5 sp, halbfett, Weiß, Schatten) |
| Ziehen eines Symbols | angehobenes Symbol so groß wie auf seinem Platz, mit Schatten und Punkt, folgt dem Finger; der eigene Platz bleibt so lange leer |
| Hervorhebung beim Ziehen | Platz unter dem Finger (auch der eigene): Fläche Weiß 16 %, Ecken 14, so groß wie der Knopf (wie der gewählte Knopf der Leiste) |
| Verknüpfung auf einem Platz | Schritt 17: ihr Symbol weiß (Stufen 2–3 aus „Symbole“) in der Größe eines App-Symbols (32 bzw. 44) mit demselben Schatten, ohne Symbol das Kürzel ihres Namens; kein Name, kein Punkt; pausiertes Profil 40 % deckend |
| „Platz wählen“ mit Verknüpfung | Schritt 17: im Hinweis oben Symbol 24 und Name 15 sp in einer Zeile (10 Abstand, „…“, höchstens 280 breit), darunter 4 Abstand und „Platz wählen“ 13 sp gedämpft |

**Punkte und Musik-Karte** (Schritt 07; Maße in dp bzw. sp):

| Element | Wert |
| --- | --- |
| Benachrichtigungspunkt | weiß, ohne Zahl, oben rechts am Symbol; Durchmesser 22 % der Symbolgröße (40 → 8.8, 28 → 6.2, Dock 44 → 9.7, Schnellzugriffe 32 → 7.0), außen 1.5 Rand in Schwarz 60 %; der Rand liegt in der Ecke des Symbols |
| Punkt einer pausierten App | in derselben Abdunklung wie ihr Symbol (40 % deckend) |
| Musik-Karte | 56 hoch (Mindesthöhe, wächst mit großer Schrift), Ecken 16, Fläche `#262626` 92 %, Rand 1 Weiß 12 %; innen 8 links, 6 rechts, oben und unten |
| Cover | 40 × 40, Ecken 10, mittig zugeschnitten; ohne Cover Fläche `#3B3B3B` mit „♪“ (18 sp, `#F2F2F2`) |
| Texte der Karte | 12 rechts vom Cover; Titel 14 sp mittel `#F2F2F2`, darunter „Interpret · App“ 12 sp `#A8A8A8`, je eine Zeile mit „…“ |
| Knopf der Karte | 44 × 44, rund, 4 Abstand zum Text; Abspielen (Dreieck) bzw. Pause (zwei Balken), 18 groß, `#F2F2F2` |
| Lage in 1b, 1c | fest unter dem Suchfeld: 16 links und rechts, 10 unter dem Suchfeld, 12 bis zur Liste |
| Lage in 4c | oben im Inhaltsbereich: 16 links und rechts, 8 oben; darunter der Name des Bereichs wie bisher (8 Abstand) |

- **Punkte** (Aussehen vom Auftraggeber bestätigt am 12.12.2026: weißer Punkt ohne Zahl): an allen Einträgen desselben
  Pakets im selben Profil, im App-Menü (alle vier Layouts und die Suchtreffer) und auf der Startseite (Schnellzugriffe und
  Dock); die Knöpfe der Leiste in 4c, „Versteckte Apps“ und die Auswahl-Liste „App wählen …“ haben keine. Der Punkt
  liegt auch auf dem Kürzel und auf der noch leeren Fläche eines ladenden Symbols. Für Bedienungshilfen heißt der Zustand
  „neue Benachrichtigungen“ (zusätzlich zu „pausiert“).
- **Musik-Karte:** wie im Entwurf (heute ein Musik-Widget in Nova). Was der Entwurf offenlässt: Innenabstände, 12 bis zur
  Liste in 1b und 1c, Abstand zwischen Karte und Name in 4c, Größe der Zeichen im Knopf und das Notensymbol als „♪“. Fehlt
  der Titel, steht „(Ohne Titel)“ da (wie bei den Kalender-Listen); fehlt der Interpret, nur die App. Die Karte erscheint
  und verschwindet ohne Animation; die Liste darunter rückt entsprechend.
- **Startmenü:** Ohne Benachrichtigungs-Zugriff steht nach „Einstellungen“ der Eintrag „Benachrichtigungen
  freigeben“; mit Zugriff fehlt er. Gibt es beim Auto-Update etwas zu tippen (Schritt 11), steht „Update auf X.Y.Z
  installieren“ (nach einem Fehler „Update auf X.Y.Z erneut versuchen“) als erster Eintrag, gestaltet wie die anderen.
- **Einstellungen** (Schritt 08): Der Eintrag „Einstellungen“ im Startmenü steht an der Stelle des früheren „Layout des
  App-Menüs“. Die Seite hat die Abschnitte „App-Menü“ (die vier Layouts) und „Kalender“: erst „Tage voraus“,
  „Ganztägig höchstens“ und „Mit Uhrzeit höchstens“, dann „Wie in der Kalender-App“ und die Kalender des Geräts nach
  Konto und Name; ohne Berechtigung statt dieser Auswahl „Kalender freigeben“ (Zeile wie die anderen, 16 sp). Was die
  Vorgabe offenlässt: Die Zahlen stehen vor der Liste der Kalender, weil die Liste lang werden kann; gewählt und
  angehakt ist wie bisher an einem „✓“ zu erkennen, ohne Kästchen. Bedienungshilfen lesen Name und Wert einer Zahl
  zusammen („Tage voraus: 7“), auch nach jeder Änderung; die Knöpfe heißen „Tage weniger“, „Tage mehr“, „Ganztägige
  weniger“ usw. Die Höchstzahlen der Kalender-Listen der Startseite (3 und 5) sind seitdem die Standardwerte. Ein
  Kalender ohne Anzeigenamen heißt „(Ohne Namen)“ (wie „(Ohne Titel)“ bei Terminen), auch für Bedienungshilfen; lässt
  sich die Liste der Kalender nicht lesen, steht dort „Kalender lassen sich gerade nicht lesen“ statt einer leeren
  Liste. Beim Schließen blendet die Seite mit ihren Kalenderzeilen aus; diese verschwinden nicht vorher.
- **Hintergrund des App-Menüs** (Schritt 15, Rückmeldung des Auftraggebers vom 12.12.2026: zu wenig Kontrast): Unter
  App-Menü, „Versteckte Apps“, Einstellungen und „App wählen …“ liegt das Hintergrundbild verwischt, darüber die Fläche
  `#383838` (unter den Einstellungen seit Schritt 21 eine fast deckende, siehe unten); Standard wie das heruntergezogene
  Benachrichtigungsfeld von One UI (gemessen: 48 dp, 55 %). Startmenü und
  Menü eines Platzes bleiben wie bisher. Die Unschärfe blendet mit der Ebene ein und aus. Auf der Einstellungsseite
  stehen unter den Layouts „Unschärfe“ (Schritte von 4 dp), bei Bedarf Hinweis und „Hintergrundbild wählen …“,
  „Abdunklung“ (Schritte von 5 %) und „Standard“. Was die Vorgabe offenlässt: Die Werte stehen wie die Kalender-Zahlen
  als bloße Zahl (die Spalte ist 32 breit), die Einheit lesen nur Bedienungshilfen vor; Unschärfe 0 heißt aus.
  „Standard“ setzt beide Werte zurück und ist beim Standard gedämpft. Ändern wirkt sofort.
- **Unschärfe ohne System-Blur und Einstellungsseite** (Schritt 21, Rückmeldung vom 12.12.2026: auf One UI blieb das
  Bild scharf, die Einstellungen waren auf einem hellen Bild kaum lesbar): Die Einstellungsseite liegt immer auf der
  fast deckenden Fläche `AtriumColors.Sheet` (95 % `#0C0C0C`, wie Startmenü und Popup), unabhängig von Unschärfe und
  Abdunklung; die beiden Werte wirken auf die anderen drei Ebenen. Verwischt das Gerät das Hintergrundbild gerade
  nicht, steht unter „Unschärfe“ gedämpft (13 sp, 20 links und rechts, 8 unten) einer dieser Hinweise und darunter die
  Zeile „Hintergrundbild wählen …“ (öffnet den Photo Picker des Systems):
  - ohne gewähltes Bild: „Das Gerät verwischt das Hintergrundbild gerade nicht. Hintergrundbild in Atrium wählen, dann
    verwischt Atrium es selbst; bis dahin dunkelt es mindestens 75 % ab.“;
  - mit gewähltem Bild: „Das Gerät verwischt das Hintergrundbild gerade nicht; Atrium verwischt das hier gewählte
    selbst.“;
  - mit Unschärfe 0 (Atrium verwischt dann nichts und dunkelt nicht stärker ab; Review 21 R2) ohne gewähltes Bild: „Das
    Gerät verwischt das Hintergrundbild gerade nicht. Steht Unschärfe über 0, verwischt Atrium ein hier gewähltes
    Hintergrundbild selbst.“, mit gewähltem Bild: „Das Gerät verwischt das Hintergrundbild gerade nicht; steht Unschärfe
    über 0, verwischt Atrium das hier gewählte selbst.“

  Das gewählte Bild wird der Hintergrund des Startbildschirms (der Sperrbildschirm bleibt), mittig auf den Bildschirm
  zugeschnitten. Atriums eigene Unschärfe blendet mit derselben Feder wie die Ebene ein und aus, als Überblenden vom
  scharfen zum verwischten Bild (statt eines wachsenden Radius); Lage und Ausschnitt sind die des Bilds beim System.
  Ohne Bild ist die Fläche mindestens 75 % deckend, die Zahl unter „Abdunklung“ bleibt der eingestellte Wert. Lässt
  sich das Bild nicht setzen, kommt die kurze Meldung „Das Hintergrundbild ließ sich nicht setzen“, sonst keine (das
  neue Bild ist zu sehen).
- **Sicherung** (Schritt 13, wie in Nova): Am Ende der Einstellungsseite der Abschnitt „Sicherung“ mit „Sichern …“ und
  „Wiederherstellen …“; beide öffnen die Dateiauswahl des Systems (Vorschlag `atrium-JJJJ-MM-TT.json`). Vor dem
  Einspielen fragt der Dialog „Einrichtung wiederherstellen?“ mit kurzer Übersicht in Absätzen: „Sicherung vom
  12.12.2026, 14:05 (Atrium 0.2.0)“ (Datum und Uhrzeit in der Sprache des Geräts), „Enthält 9 Bereiche, 2 versteckte
  Apps, 11 Plätze, 4 eigene Namen, Layout des App-Menüs, Hintergrund des App-Menüs, Kalender-Optionen und Gesten.“, bei
  Bedarf „Nicht lesbar, bleibt wie jetzt: …“, „Nicht in der Sicherung, bleibt wie jetzt: …“ und „Teile aus einer
  neueren Version von Atrium werden übersprungen.“, zuletzt „Die jetzige Einrichtung wird dabei ersetzt.“ Was die
  Vorgabe offenlässt: Versteckte Apps und eigene Symbole stehen nur da, wenn es welche gibt; „Geschäftlich“ zählt nur
  mit Arbeitsprofil (wie in den Einstellungen); die übrigen Einstellungen nennt die Übersicht nur beim Namen, ohne
  Werte. Fehler stehen im selben Dialog statt einer kurzen Meldung, damit sie sich lesen lassen („Die Datei ist keine
  Sicherung von Atrium.“, „Die Datei ist zu groß für eine Sicherung von Atrium.“, „Die Sicherung stammt aus einer
  neueren Version von Atrium. Nach einem Update lässt sie sich einspielen.“, „Die Sicherung enthält nichts, was sich
  übernehmen lässt.“, „Die Datei lässt sich nicht lesen.“), beim Wiederherstellen mit „Die Einrichtung bleibt, wie sie
  ist.“. Erfolg meldet eine kurze Meldung („Sicherung gespeichert“, „Einrichtung wiederhergestellt“); die
  Einstellungsseite bleibt offen und zeigt sofort die eingespielten Werte.
- Schrift: Systemschrift. Für die Hiragana-Uhr (Schritt 05) die japanische Systemschrift.
- Symbole: aus dem Icon-Pack Whicons, unverändert; ohne Whicons-Symbol weiß (einfarbige Ebene der App,
  sonst ihre Silhouette). Während ein Symbol lädt, bleibt die Fläche leer. Das Kürzel aus zwei Zeichen
  (`Monogram`) in der Kachel erscheint nur noch, wenn sich gar kein Symbol zeichnen lässt. Favoriten
  später als helle, gefüllte Kachel.
- **Bereiche** im App-Menü: je nach Layout (Schritt 04) als Kopfzeile im Akkordeon, als Knopf der Leiste oder in
  A–Z als Name rechts in jeder Zeile; in ihrer Reihenfolge, „Geschäftlich“ ohne Eingriff zuletzt (seit Schritt 14
  verschiebbar). Bei aktiver Suche keine Überschriften. Ist das
  Arbeitsprofil pausiert, bleibt „Geschäftlich“ sichtbar, seine Apps sind gedämpft; für Bedienungshilfen
  heißt der Zustand „pausiert“.
- **Layouts** (Schritt 04): Kachel (1b) und Leiste (4c) zeigen das Kürzel des Namens (`Monogram`), seit Schritt 14 das
  Symbol des Bereichs, wenn er eins hat. Kleine Symbole in A–Z und Leiste sind 28 dp groß (die Entwürfe sagen nur „klein“). Im Raster
  des Akkordeons ist kein Platz für den Hinweis „Arbeit“ oder „Klon“; er steht dort nur für Bedienungshilfen. Die
  Auswahl auf der Einstellungsseite nennt die Layouts „Akkordeon“, „A–Z“, „Leiste links“ und „Leiste rechts“.
- **Langes Drücken** auf eine App (Schritt 16, wie in Nova bzw. Pixel Launcher) öffnet das Popup der App, mit
  Haptik wie beim Ziehen: oben bis zu vier Verknüpfungen der App, eine Linie, dann „App-Info“, „Umbenennen …“, „Symbol ändern …“
  (Schritt 20), „Bereich …“ (an derselben Stelle die Bereiche, der aktuelle mit Haken, und „Neuer Bereich …“), „Verstecken“, „Auf die Startseite“
  und „Deinstallieren“; für Apps aus „Geschäftlich“ ohne „Bereich …“, für System-Apps ohne Update ohne
  „Deinstallieren“. Ohne Verknüpfungen (oder wenn Atrium nicht Standard-Startbildschirm ist) fehlen Block und Linie.
  Zieht der Finger danach weiter, schließt das Popup, das App-Menü blendet aus und die App hängt in Dock-Größe am
  Finger über der Startseite; der Platz darunter ist hervorgehoben wie beim Ziehen auf der Startseite. In „Versteckte
  Apps“ bleibt das kleine Menü mit nur „Wieder zeigen“. Langes Drücken auf eine Verknüpfung im Popup (Schritt 17, wie
  in Launcher3) gibt Haptik; zieht der Finger weiter, verschwinden Popup und App-Menü, und die Verknüpfung hängt wie
  eine App am Finger. Für Bedienungshilfen trägt jede Verknüpfung die Aktion „Auf die Startseite“ (Platz wählen).
- **Popup einer App** (Schritt 16): Fläche `AtriumColors.Sheet` mit Ecken 20, 240 breit (schmaler nur, wenn der
  Bildschirm es verlangt), 8 innen oben und unten. Es steht 8 über der App, passt es dort nicht, 8 darunter, und hält
  8 Abstand zum Rand der sicheren Fläche; ist es auch so zu hoch, scrollt es. Waagerecht beginnt es links an der App,
  liegt die App rechts der Mitte, endet es rechts an ihr. Verknüpfungen: Zeilen mindestens 48 hoch, 12 innen links und
  rechts, Symbol 24 weiß (ohne Symbol eine leere Fläche; Symbol und Name kommen zusammen), 12 Abstand, Name einzeilig
  mit „…“ in der Schrift der Einträge darunter (`labelLarge`). Die Linie ist 1 hoch in Weiß 8 % mit 4 Abstand oben und
  unten. Die Einträge darunter sind die Menüzeilen von Material 3 (48 hoch). Es blendet ein und aus (ohne Abdunklung
  dahinter); Tippen daneben schließt es, ebenso Drehen oder eine Änderung der Tastatur, solange es offen ist.
- **Eigener Name und eigenes Symbol** (Schritt 20, wie in Nova): gelten überall, wo die App erscheint (alle Layouts,
  Suchtreffer, Startseite, „Versteckte Apps“, „App wählen …“, Bedienungshilfen); A–Z und Buchstabenleiste ordnen nach dem
  eigenen Namen, die Suche findet auch den Namen aus dem System. Der Dialog „App umbenennen“ ist mit dem angezeigten
  Namen vorbelegt, der Cursor am Ende; darunter steht der Name aus dem System als „Originalname: …“, damit klar bleibt,
  welche App es ist. „Umbenennen“ mit leerem Feld oder dem Originalnamen setzt zurück, „Zurücksetzen“ ebenso ohne Tippen.
  Ein zu langer Name (über 50 Zeichen) lässt den Dialog offen mit „Höchstens 50 Zeichen“ darunter, wie bei den
  Bereichen. „Symbol ändern …“ öffnet die Symbol-Auswahl der Bereiche mit „Originalsymbol“ als erster Zelle. Was die
  Vorgabe offenlässt: „Zurücksetzen“ steht nur da, wenn es etwas zurückzusetzen gibt; „Originalsymbol“ steht in beiden
  Reitern, beim Suchen nicht (es hat keinen Namen, nach dem man sucht); ohne eigenes Symbol ist auch die Zelle der App
  selbst unter „Apps“ hell hinterlegt, weil sie dasselbe bedeutet; die Symbole im Reiter „Apps“ zeigen das normale
  Symbol jeder App, weil die Wahl darauf zeigt (ein eigenes Symbol einer anderen App wird nicht weitergereicht). Die
  Musik-Karte nennt die App weiter mit dem Namen aus dem System: Sie kennt nur das Paket, nicht die Activity, und ein
  Paket kann mehrere Apps mit verschiedenen eigenen Namen haben.
- **Dialog „Neuer Bereich“:** Titel, Namensfeld, „Abbrechen“ und „Anlegen“. Ein ungültiger Name lässt den
  Dialog offen und nennt den Grund unter dem Feld („Der Name fehlt“, „Höchstens 40 Zeichen“, „Diesen Namen
  gibt es schon“, für einen eigenen Bereich namens „Geschäftlich“ „Der Name ist dem Arbeitsprofil vorbehalten“); Tippen
  im Feld nimmt den Hinweis weg. Fehler bleiben schwarz-weiß (kein Rot). „Bereich umbenennen“ ist derselbe Dialog mit
  vorbelegtem Namen, dem Cursor am Ende und „Umbenennen“; ist der Bereich inzwischen weg, „Den Bereich gibt es nicht
  mehr“.
- **Bereiche verwalten** (Schritt 14, wie die Tabs in Nova): Menü eines Bereichs (Tippen in den Einstellungen, langes
  Drücken auf Kopfzeile oder Knopf der Leiste) in dieser Reihenfolge: „Umbenennen …“, „Symbol …“, „Symbol entfernen“
  (nur mit Symbol), im App-Menü „Nach vorn“ und „Nach hinten“ (am Anfang bzw. Ende ohne), „Löschen“ (nicht bei „Apps“
  und „Geschäftlich“). Löschen fragt „„Spiele“ löschen?“ mit „Seine Apps stehen danach in „Apps““ (Name des
  Standardbereichs), Knöpfe „Abbrechen“ und „Löschen“. Was die Vorgabe offenlässt: Das Symbol steht weiß in der
  vorhandenen Fläche (Kachel 34: Symbol 20, also so groß wie das Kürzel dort wirkt; Leiste: 24 statt der 20-sp-Zeile),
  in der Leiste auch ungewählt weiß, gewählt zeigt die Fläche; während es lädt, bleibt die Fläche leer, ohne Symbol das
  Kürzel. In den Einstellungen ordnet nur der Griff (langes Drücken, Ziehen, ohne Animation der anderen Zeilen; am
  oberen und unteren Rand der Seite scrollt sie mit, solange dort Bereiche verborgen sind), Tippen irgendwo sonst öffnet
  das Menü. Ein neuer Bereich kommt hinten an, aber vor „Geschäftlich“, solange das zuletzt
  steht. „Geschäftlich“ steht nur mit Arbeitsprofil in den Einstellungen; umbenannt trägt die Zeile darunter
  „Arbeitsprofil“, damit klar bleibt, was er ist.
- **Symbol-Auswahl** (Schritt 14, seit Schritt 20 auch für Apps): Reiter statt einer gemeinsamen Liste, weil das Pack
  einige tausend Zeichnungen hat; ohne Pack fehlt „Whicons“. Seit Schritt 22 (Wunsch vom 12.12.2026) gibt es dazwischen
  den Reiter „Lucide“ mit rund 2.200 allgemeinen Strich-Symbolen für Bereiche wie „Shopping“, „ÖPNV“ oder „Travel“,
  die Whicons nicht hat. Die Auswahl beginnt beim Reiter des aktuellen Symbols, sonst beim ersten (Whicons, ohne Pack
  Lucide), für Bereiche und Apps gleich. Die Namen der Zeichnungen stehen lesbar unter dem Symbol („google maps“,
  „train front“), damit die Suche nachvollziehbar ist. Eine Zeichnung, die sich nicht zeichnen lässt, bleibt im Raster
  leer (ohne Kürzel). Ein Suchfeld für alle Reiter; Lucide sucht in Namen und Suchbegriffen, die nur englisch sind, der
  Hinweis im Feld lautet dort „Suche auf Englisch, z. B. train“; kein Treffer: „Kein Symbol gefunden“.
- **Ordner** (Schritt 18, wie in Nova): Das Symbol eines Ordners ist überall gleich (Layouts, Startseite): Kachel in der
  Größe eines App-Symbols, Weiß 16 % (`AtriumColors.FolderTile`), Ecken 30 % der Kante, darauf die Symbole der ersten
  vier Apps im Raster 2×2 (je 34 % der Kante, 8 % Abstand, oben links beginnend; pausierte 40 % deckend, freie Felder
  bleiben leer). Name und Punkt wie bei einer App; der Punkt steht, sobald eine App darin Benachrichtigungen hat. Auf
  der Startseite ohne Namen wie die Apps; für Bedienungshilfen „Name, Ordner mit 3 Apps“. Im Popup einer App steht
  nach „Symbol ändern …“ „In Ordner …“ (an derselben Stelle die Ordner, der aktuelle mit Haken, und „Neuer
  Ordner …“; nur wenn es etwas anzubieten gibt) und in einem offenen Ordner „Aus Ordner entfernen“; in einem Ordner der
  Startseite fehlen „Bereich …“, „Verstecken“ und „Auf die Startseite“. Langes Drücken auf einen Ordner: „Umbenennen …“
  und „Auflösen“ (ohne Rückfrage, die Apps bleiben). Der offene Ordner ist eine Fläche `AtriumColors.Sheet` mit
  Ecken 24 in der Mitte über `AtriumColors.DialogScrim`, 24 Abstand links und rechts, höchstens 440 breit, 18 innen
  oben und 12 unten; oben der Name (18 sp, halbfett, 20 innen links und rechts, 12 darunter), darunter das Raster mit
  4 Spalten (Zellen wie im Akkordeon: Symbol über dem Namen, 12 innen links und rechts, 4 zwischen den Spalten, 8
  zwischen den Zeilen), über 420 hoch scrollt es. Er öffnet mit Einblenden und leichtem Vergrößern; Tippen daneben
  oder Zurück schließt ihn. Beim Ziehen darin ist die Zelle unter dem Finger hervorgehoben wie die gewählte
  Leiste (`AtriumColors.RailSelected`, Ecken 14); außerhalb der Fläche loslassen nimmt die App heraus (im App-Menü
  zurück in ihren Bereich, auf der Startseite hängt sie am Finger über den Plätzen). Auf der Startseite wird ein Platz,
  über dem eine gezogene App 0,5 s ruht, kräftiger hervorgehoben (Weiß 34 %, `AtriumColors.SlotArmed`): Loslassen
  legt dann beide Apps in einen neuen Ordner „Ordner“. Über einem Ordner hinein ohne Warten. Die Dialoge „Neuer
  Ordner“ und „Ordner umbenennen“ sind die der Bereiche (Fehler „Der Name fehlt“, „Höchstens 40 Zeichen“; gleiche
  Namen sind erlaubt).
- **Startseite** (Schritt 05): Zwischen Uhrzeit und Dock stehen links die Kalender-Listen (Schritt 06). Kein
  Griff unten (Entwurf A hat keinen); Wischen nach oben öffnet überall das App-Menü, auch über Dock und
  Schnellzugriffen. Symbole wie im App-Menü, ohne Kachel, pausiert 40 % deckend, als letzter Rückfall das Kürzel.
  Datum und Uhrzeit sind in sp angegeben und wachsen mit der Schriftgröße des Systems; bei sehr großer Schrift kann
  die Uhrzeit bis ans Dock reichen. Begrenzt wird das bewusst nicht, die Entwürfe gehen von der normalen Größe aus.
  Tippen auf die Uhrzeit öffnet die Uhr-App (Wecker), ohne sichtbare Rückmeldung (ein Kräuseln über den hohen Spalten
  sähe wie ein Kasten aus); gibt es keine, kommt „Die Uhr lässt sich gerade nicht öffnen“. Das Datum reagiert nicht auf
  Tippen; für Bedienungshilfen trägt es die Aktion „Uhr öffnen“, weil die Uhrzeit selbst stumm ist (Schritt 12).
- **Plätze:** Leere Plätze zeigen ein schwaches „+“, damit man sie zum Belegen findet; fehlt die App eines Platzes,
  sieht er ebenso leer aus, ebenso eine Verknüpfung, die entfernt oder deaktiviert ist (oder solange Atrium nicht
  Standard-Startbildschirm ist). Eine Verknüpfung (Schritt 17) sieht aus wie eine App: weißes Symbol ohne Namen
  (Entwurf A zeigt auch bei Apps keine Namen); Tippen startet sie, langes Drücken öffnet ihr Popup mit ihrem Namen als
  Titel und nur „Vom Platz entfernen“, Ziehen verschiebt sie wie eine App. Für Bedienungshilfen heißt sie wie ihr
  Name (mit „Arbeit“ oder „Klon“). Langes Drücken öffnet am Platz das Popup wie im App-Menü (Schritt 16): auf einem belegten
  Platz die Verknüpfungen, „App-Info“, „Vom Platz entfernen“ und „Deinstallieren“, auf einem leeren (oder dessen App
  fehlt) „App wählen …“ und, wenn er belegt ist, „Vom Platz entfernen“ (bis Schritt 16 „Leeren“). Auf einem belegten
  Platz hebt langes Drücken zugleich das Symbol an (Haptik); zieht der Finger weiter, schließt das Popup. Ziehen
  (Schritt 12) verschiebt die App auf einen anderen
  Platz oder tauscht mit dessen App, auch zwischen Dock und Schnellzugriffen; Loslassen über dem eigenen Platz oder
  daneben ändert nichts, es gibt keine Animation. Leere Plätze und solche, deren App fehlt, lassen sich nicht ziehen.
  Für Bedienungshilfen heißt ein leerer Platz „Leerer Platz“, ein belegter wie seine App (mit „Arbeit“ oder „Klon“),
  das lange Drücken heißt dort „Platz ändern“ bzw. auf einem leeren Platz „App wählen …“; statt des Ziehens hat ein
  belegter Platz „Nach vorn verschieben“ und „Nach hinten verschieben“. Datum und Uhrzeit werden in der Gerätesprache
  vorgelesen. Die Aktion „Apps öffnen“ steht an Datum und Uhrzeit und an jedem Platz.
- **Platz wählen** (Schritt 16, „Auf die Startseite“): Alle Plätze sind hervorgehoben wie der Platz unter dem Finger
  beim Ziehen, in der Mitte steht „Platz wählen“ (15 sp auf `AtriumColors.Sheet`, Ecken wie die Hervorhebung, 20 innen
  links und rechts, 12 oben und unten). Tippen auf einen Platz legt die App ab, für Bedienungshilfen „Hier ablegen“;
  Zurück, Home, Wischen nach oben, Tippen auf Uhr oder Termine und langes Drücken neben die Plätze brechen ab. Für eine
  Verknüpfung (Schritt 17: aus dem Popup oder wenn eine andere App eine auf die Startseite legen will) steht im Hinweis
  oben, was abgelegt wird (Symbol und Name, Maße in der Tabelle); bei der Anfrage einer anderen App nimmt Tippen sie an,
  Abbrechen lehnt sie ab. Lässt sie sich nicht ablegen, kommt „Die Verknüpfung lässt sich gerade nicht auf die
  Startseite legen“.
- **Gesten** (Schritt 19, wie in Nova): Wischen nach unten öffnet das Benachrichtigungsfeld (dieselbe Strecke wie nach
  oben, ebenso überall auf der Startseite), Doppeltippen auf eine freie Stelle sperrt den Bildschirm; frei ist, was
  selbst nicht auf Tippen reagiert, auch das Datum. Tippen auf Plätze, Uhr und Termine wirkt wie bisher sofort, langes
  Drücken öffnet weiter das Startmenü. Beides ist in den Einstellungen im Abschnitt „Gesten“ (nach „Bereiche“)
  abschaltbar, standardmäßig an; darunter steht „Bedienungshilfe“ mit „an“ oder „aus“, Tippen öffnet die
  Bedienungshilfen des Systems. Sperren geht nur über die Bedienungshilfe „Atrium-Gesten“, das Benachrichtigungsfeld auch
  ohne sie. Fehlt sie, kommt statt Wirkungslosigkeit der Hinweis „Bedienungshilfe für Gesten einschalten“ mit kurzer
  Erklärung (sie liest keine Inhalte, die Geste lässt sich ausschalten), bei jedem Doppeltippen ohne sie, nicht nur
  beim ersten; „Zur Einstellung“ öffnet die Bedienungshilfen. Ist sie an und wirkt trotzdem nichts, kommt eine kurze
  Meldung („Der Bildschirm lässt sich gerade nicht sperren“). Was die Vorgabe offenlässt: Die Schalter sehen aus wie die
  Haken der Kalender („✓“), Bedienungshilfen lesen sie als Schalter; der Zustand der Bedienungshilfe steht als Wort
  rechts wie ein Wert.
- **Kalender-Listen** (Schritt 06): Der Wochentag kommt in der Kurzform der Gerätesprache aus `java.time` („Mo.“, „Di.“
  …), Datum und Uhrzeit fest als `TT/MM` und `HH:mm` wie im Entwurf. Ganztägige Termine, die vor heute begannen, stehen
  mit ihrem Anfangsdatum da; ein leerer Titel heißt „(Ohne Titel)“. Eine leere Liste nimmt keinen Platz ein und zeigt
  keinen Hinweis; ist die obere leer, steht die untere allein unten. Bei großer Schrift wächst eine Zeile mit (19 ist
  die Mindesthöhe). Tippen auf einen Termin öffnet ihn in der Kalender-App (sonst kurze Meldung „Der Termin lässt sich
  gerade nicht öffnen“), langes Drücken öffnet wie neben den Plätzen das Startmenü, Wischen nach oben das App-Menü.
  Bedienungshilfen lesen eine Zeile als Wochentag ausgeschrieben, Datum bzw. Uhrzeit und Titel vor, Tippen heißt dort
  „Termin öffnen“. Ohne Berechtigung steht dort „Kalender freigeben“; Tippen fragt (System-Dialog) bzw. öffnet die
  App-Info, wenn das System nicht mehr fragt. Die Listen sitzen unten über dem Dock (Rückmeldung des Auftraggebers vom
  12.12.2026: oben ab 456 lagen sie zu hoch). Wenig Platz (kleines Gerät, große Schrift): Sie beginnen nie näher als 16
  unter Schnellzugriffen und Datum; was dann nicht passt, entfällt. Neben einer langen Uhrzeit enden die Zeilen vor ihr.
  Bedienungshilfen nennen das lange Drücken auf einer Zeile „Startmenü öffnen“.
- Texte in der Tonalität der Entwürfe: kurz, deutsch, ohne Ausrufezeichen.
