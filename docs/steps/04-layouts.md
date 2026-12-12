# 04 – Layouts des App-Menüs

Status: bestanden (Review 9.2, Versuch 1)
Abhängig von: 02, 03
Komplexität: komplex

## Ziel

Das App-Menü hat vier wählbare Layouts nach den Entwürfen (Vorgabe des Auftraggebers): **1b
Akkordeon**, **1c A–Z**, **4c Leiste links** und **4c Leiste rechts**. Die Wahl bleibt über Neustarts
erhalten. Suche, Starten, langes Drücken, Bereiche und versteckte Apps funktionieren in jedem Layout
wie bisher.

## Kontext (nur diese Dateien lesen)

- docs/plan.md (Vorgaben, Annahmen, Zeile 04)
- docs/architecture.md (Abschnitte „Startbildschirm“, „Bereiche“, „Suche“)
- docs/design.md
- core/src/main/kotlin/de/axelcypher/atrium/core/MenuContent.kt, Areas.kt, AppSearch.kt, Monogram.kt
- app/src/main/kotlin/de/axelcypher/atrium/LauncherViewModel.kt
- app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt, LauncherScreen.kt
- app/src/main/res/values/strings.xml

## Die Layouts (aus den Entwürfen, Maße in dp/sp)

Gemeinsam: Abdunklung, Symbole, Zeilen-Hinweise („Arbeit“, „Klon“), gedämpfte Apps eines pausierten
Profils, Pull-to-close und das Menü bei langem Drücken bleiben wie heute. **Mit Suchtext** zeigen alle
Layouts dieselbe Trefferliste wie heute (ohne Überschriften); die Layouts unterscheiden sich nur ohne
Suche. „Geschäftlich“ steht überall zuletzt. Die Musik-Karte aus den Entwürfen kommt erst in
Schritt 07; hier kein Platzhalter.

- **1b Akkordeon** (Suchfeld oben wie heute):
  - je Bereich eine Kopfzeile, 52 hoch: links eine Kachel 34 × 34 (Ecken 10, Weiß 8 %) mit dem
    Kürzel des Bereichs, daneben der Name (15.5 sp, mittel), rechts die Zahl der Apps (12 sp,
    gedämpft) und ein Pfeil (offen: nach oben, `#CFCFCF`; zu: nach unten, `#8C8C8C`). Zwischen den
    Bereichen eine Linie (1, Weiß 8 %). Für Bedienungshilfen: aufgeklappt bzw. zugeklappt.
  - Tippen klappt auf und zu. Aufgeklappt: Raster mit 5 Spalten, Symbol über dem Namen (10.5 sp,
    `#DCDCDC`, eine Zeile), Abstände 12 (Zeilen) und 4 (Spalten), unten 14.
  - „Geschäftlich“ als letzte Kopfzeile, rechts „Arbeitsprofil“ statt der Zahl; klappt genauso auf.
  - Beim ersten Öffnen ist der erste Bereich offen. Welche offen sind, merkt sich das ViewModel,
    solange der Prozess läuft (nicht gespeichert).
- **1c A–Z** (Suchfeld oben wie heute):
  - alle sichtbaren Apps in einer Liste, Reihenfolge wie die Suche sortiert. Zeilen 40 hoch:
    kleines Symbol, Name 15 sp, rechts der Bereich der App (11 sp, gedämpft; Arbeits-Apps
    „Geschäftlich“).
  - Abschnitte je Anfangsbuchstabe mit fester Überschrift beim Scrollen (13 sp, fett, weiß).
    Umlaute zählen zum Grundbuchstaben (Ä → A), alles ohne lateinischen Grundbuchstaben unter „#“
    (vorn).
  - Rechts am Rand eine Buchstabenleiste, 24 breit: `#`, A–Z gleichmäßig verteilt, 10.5 sp;
    Buchstaben ohne Apps gedämpft (`#6F6F6F`) und ohne Funktion. Tippen oder Ziehen springt zum
    Abschnitt. Die Liste lässt rechts Platz für die Leiste.
- **4c Leiste links / rechts** (Suchfeld unten, 12 vom Rand, 24 über dem unteren Rand):
  - Leiste am Rand (6 Einzug), 76 breit, scrollbar: je Bereich ein Knopf 72 breit, Kürzel des
    Bereichs (20) über dem Namen (10.5 sp, eine Zeile). Gewählt: Fläche Weiß 16 %, Ecken 14, Text
    weiß und fett; sonst `#A6A6A6`. „Geschäftlich“ zuletzt. Neben der Leiste eine Linie (1, Weiß 10 %).
  - Daneben der gewählte Bereich: Überschrift mit Namen (22 sp, halbfett) und „N Apps“ (13 sp,
    gedämpft; bei „Geschäftlich“ „Arbeitsprofil“), darunter seine Apps als Zeilen 44 hoch (kleines
    Symbol, Name 15 sp).
  - „rechts“ stellt nur die Leiste nach rechts; Überschrift und Zeilen bleiben wie links (Symbol links,
    linksbündig). Geändert am 12.12.2026 auf Wunsch des Auftraggebers; bis 0.1.0 war das ganze Layout gespiegelt.
  - Gewählt ist zuerst der erste Bereich; die Wahl merkt sich das ViewModel, solange der Prozess
    läuft. Verschwindet der gewählte Bereich, ist wieder der erste gewählt.

## Umfang

- **`core`** (ohne Android, mit Tests):
  - `MenuLayout` mit den vier Layouts und einer festen Kennung je Layout zum Speichern; unbekannte
    Kennung ergibt das Standard-Layout.
  - A–Z: Abschnitte und Buchstabenleiste aus einer sortierten App-Liste (Grundbuchstabe, „#“,
    welche Buchstaben Apps haben), passend zu `AppSearch`.
  - was die Layouts sonst an Logik brauchen (z. B. gewählter Bereich mit Rückfall, Zahl je
    Bereich), statt sie in Compose zu rechnen.
- **`app`**:
  - die vier Layouts in Compose nach der Beschreibung oben; die bisherige Liste ohne Suche entfällt.
  - **Auswahl:** Eintrag „Layout des App-Menüs“ im Startmenü (langes Drücken auf den
    Startbildschirm) mit den vier Layouts zur Wahl, das aktive mit Haken. Die eigentliche
    Einstellungsseite kommt in Schritt 08 und übernimmt diese Auswahl.
  - Speichern der Wahl auf dem Gerät (z. B. SharedPreferences, im Hintergrund gelesen), von der
    System-Sicherung ausgenommen wie heute.
  - Bedienungshilfen: Kopfzeilen, Leistenknöpfe und Buchstaben haben sinnvolle Beschreibungen.
- Nicht dazu: Musik-Karte (07), Symbole für Bereiche, Schalter zum Pausieren des Arbeitsprofils,
  Einstellungsseite (08).

## Annahmen (im Plan unter „Annahmen“ vermerken)

- Standard-Layout ohne gespeicherte Wahl: **1b Akkordeon** (erstes der Vorgabe).
- Bereiche haben keine eigenen Symbole; Kachel und Leiste zeigen das Kürzel des Namens
  (`Monogram`).

## Akzeptanzkriterien

- Alle vier Layouts sind wählbar, die Wahl gilt sofort und nach einem Neustart.
- Suche, Enter startet den besten Treffer, langes Drücken („App-Info“, „Bereich …“, „Verstecken“),
  versteckte Apps, „Geschäftlich“ (auch pausiert, gedämpft) funktionieren in jedem Layout.
- Tests in `core` für `MenuLayout` und A–Z (Umlaute, Ziffern und Sonderzeichen unter „#“, leere
  Liste, Buchstaben ohne Apps) und für die übrige neue Logik.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün.
- Code-Doku: `docs/architecture.md` (Abschnitt „App-Menü“ mit den Layouts), `docs/design.md`
  (Maße der Layouts), `docs/plan.md` (Status, Annahmen), `CHANGELOG.md`.
