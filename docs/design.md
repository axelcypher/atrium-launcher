# Aussehen

Vorgabe aus den Entwürfen (Design-Canvas „Launcher – Entwürfe“, Dezember 2026): schwarz-weiß über
dem eigenen Hintergrundbild, ruhig und kompakt. Atrium folgt bewusst **nicht** dem Latinum-Look
der Windows-Apps (kein Akzent `#7c5cff`), sondern dem Stil des bisherigen Startbildschirms.

| Element | Wert |
| --- | --- |
| Text | `#F2F2F2`, gedämpft `#A6A6A6` |
| Abdunklung im App-Menü | Schwarz, 55 % |
| Symbol im App-Menü | 40 dp, ohne Kachel-Hintergrund; weiße Symbole füllen mittig 80 % der Fläche |
| Kachel (Kürzel, nur Rückfall) | Weiß 10 %, Rand Weiß 16 %, Ecken 12 dp, 40 dp groß |
| Suchfeld | Weiß 8 %, Rand Weiß 14 %, Ecken 14 dp, 48 dp hoch |
| Blatt (Startmenü) | `#0C0C0C`, 95 % deckend, obere Ecken 24 dp |
| Zeile im App-Menü | 56 dp hoch, Name 16 sp; Hinweis „Arbeit“ oder „Klon“ rechts, 12 sp, gedämpft |
| Überschrift eines Bereichs | Name 13 sp, mittelfett, gedämpft, eine Zeile; 20 dp Einzug wie die Zeilen, oben 12 dp, unten 4 dp |
| App eines pausierten Profils | Name gedämpft, Symbol 40 % deckend |
| Dialog „Neuer Bereich“ | Fläche wie das Blatt (`#0C0C0C`, 95 %), Ecken 24 dp; Feld wie das Suchfeld; Fehler 13 sp darunter |
| Versteckte Apps | wie das App-Menü (Abdunklung, Zeilen), Titel 20 sp statt Suchfeld |
| Status- und Navigationsleiste | durchsichtig, helle Symbole |

- Schrift: Systemschrift. Für die Hiragana-Uhr (Schritt 05) die japanische Systemschrift.
- Symbole: aus dem Icon-Pack Whicons, unverändert; ohne Whicons-Symbol weiß (einfarbige Ebene der App,
  sonst ihre Silhouette). Während ein Symbol lädt, bleibt die Fläche leer. Das Kürzel aus zwei Zeichen
  (`Monogram`) in der Kachel erscheint nur noch, wenn sich gar kein Symbol zeichnen lässt. Favoriten
  später als helle, gefüllte Kachel.
- **Bereiche** im App-Menü (Schritt 03, schlicht bis zu den Layouts in Schritt 04): je Bereich eine
  Überschrift über seinen Apps, „Geschäftlich“ zuletzt. Bei aktiver Suche keine Überschriften. Ist das
  Arbeitsprofil pausiert, bleibt „Geschäftlich“ sichtbar, seine Apps sind gedämpft; für Bedienungshilfen
  heißt der Zustand „pausiert“.
- **Langes Drücken** auf eine App öffnet ein kleines Menü: „App-Info“, „Bereich …“ (an derselben Stelle die
  Bereiche, der aktuelle mit Haken, und „Neuer Bereich …“) und „Verstecken“; für Apps aus „Geschäftlich“
  ohne „Bereich …“. In „Versteckte Apps“ bietet es nur „Wieder zeigen“.
- **Dialog „Neuer Bereich“:** Titel, Namensfeld, „Abbrechen“ und „Anlegen“. Ein ungültiger Name lässt den
  Dialog offen und nennt den Grund unter dem Feld („Der Name fehlt“, „Höchstens 40 Zeichen“, „Diesen Namen
  gibt es schon“); Tippen im Feld nimmt den Hinweis weg. Fehler bleiben schwarz-weiß (kein Rot).
- Texte in der Tonalität der Entwürfe: kurz, deutsch, ohne Ausrufezeichen.
