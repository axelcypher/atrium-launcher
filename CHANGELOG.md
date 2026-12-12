# Changelog

Format nach [Keep a Changelog](https://keepachangelog.com/de/1.1.0/), Versionen nach [SemVer](https://semver.org/lang/de/).
Das Release zum Tag `vX.Y.Z` übernimmt den Abschnitt `## [X.Y.Z]`.

## [Unreleased]

## [0.4.0]

- Design „Latinum Glas“ (Schritt 24): Atrium hat jetzt dieselben kompakten Größen wie alle Latinum-Apps, Weiß ist der
  einzige Akzent, Rot steht nur noch für Löschen, Deinstallieren und Fehler. Die Startseite ist kleiner (Dock-Symbole
  40, Schnellzugriffe 26, Uhrzeit und Kalender kompakter). Die Menüs zeigen vor jedem Eintrag ein Liniensymbol, alle
  Dialoge sind neu gestaltet (Hauptknopf weiß, „Abbrechen“ als Text). Die Einstellungen und die anderen Seiten liegen
  unter einem dichten dunklen Schleier über dem verwischten Hintergrundbild und bleiben so auch auf hellen Bildern gut
  lesbar. Neues App-Symbol.

## [0.3.1]

- Musik-Karte in der Leiste (4c): steht jetzt in jedem Bereich über seinem Namen, nicht nur im ersten.

## [0.3.0]

- Termine mit URL (Schritt 23): Hat ein Termin in den Kalender-Listen eine URL (Feld `URL` aus der ICS-Datei, etwa bei
  Kalendern, die ICSx5 oder DAVx⁵ abgleichen), öffnet Tippen diese im Browser bzw. der passenden App, sonst wie bisher
  den Termin. Es gelten nur `http`- und `https`-Adressen; Links aus Beschreibung oder Ort spielen keine Rolle. TalkBack
  sagt dann „Link öffnen“. Atrium ruft die URL nie selbst ab und speichert sie nicht.
- Ordner (Schritt 18, wie in Nova): Apps lassen sich im App-Menü und auf der Startseite in Ordnern sammeln. Im Popup
  einer App legt „In Ordner …“ sie in einen vorhandenen oder einen neuen Ordner; auf der Startseite entsteht ein Ordner
  auch, wenn man eine App einen Moment über einer anderen hält und dann loslässt, und eine App auf einem Ordner
  losgelassen kommt hinein. Ein Ordner zeigt die ersten vier Apps klein im Raster 2×2; Tippen öffnet ihn als Fläche mit
  seinem Namen. Darin startet Tippen die App, langes Drücken öffnet ihr Popup mit „Aus Ordner entfernen“, Ziehen ordnet
  um oder nimmt die App heraus. Langes Drücken auf einen Ordner bietet „Umbenennen …“ und „Auflösen“. Im App-Menü steht
  ein Ordner in seinem Bereich alphabetisch zwischen den Apps; die Suche findet die Apps darin wie alle anderen, Punkte
  zeigt der Ordner, wenn eine seiner Apps welche hat. Ordner sind Teil der Sicherung; bisherige Einrichtungen bleiben
  unverändert.
- Unschärfe ohne System-Blur (Schritt 21): Wo das Gerät das Hintergrundbild nicht selbst verwischt (etwa One UI, oder
  im Energiesparmodus), zeigen die Einstellungen unter „Unschärfe“ jetzt, was zu tun ist, und „Hintergrundbild wählen …“.
  Das dort gewählte Bild (Photo Picker, ohne Berechtigung) setzt Atrium als Hintergrund des Startbildschirms (neue
  normale Berechtigung `SET_WALLPAPER`) und verwischt eine kleine Kopie davon selbst: Hinter App-Menü, „Versteckte
  Apps“, Einstellungen und „App wählen …“ liegt es dann verwischt wie mit System-Blur. Bis ein Bild gewählt ist, dunkelt
  Atrium mindestens 75 % ab. Wird das Hintergrundbild später anders gesetzt (auch von einer anderen App, während
  Atrium zu sehen ist), gilt die Kopie nicht mehr. Die Einstellungsseite hat jetzt immer einen fast deckenden dunklen
  Hintergrund und ist auch auf hellen Bildern gut lesbar. Das gewählte Bild gehört weder zu Atriums Sicherung noch zur
  Sicherung des Systems.
- Lucide-Symbole (Schritt 22): Die Symbol-Auswahl für Bereiche und eigene App-Symbole hat den neuen Reiter „Lucide“
  mit rund 2.200 allgemeinen Strich-Symbolen (etwa für „Shopping“, „ÖPNV“ oder „Travel“), die fest in Atrium mitkommen,
  auch ohne Whicons. Die Suche findet sie nach Namen und Suchbegriffen auf Englisch („train“, „cart“). Ein gewähltes
  Symbol steht weiß überall, wo der Bereich bzw. die App erscheint, und kommt mit in die Sicherung. Die Einstellungen
  haben am Ende „Lizenzen“ mit dem Lizenztext von Lucide (ISC). Die App wird dadurch rund 0,2 MB größer.
- Verknüpfungen auf der Startseite (Schritt 17, wie in Nova): „Zum Startbildschirm hinzufügen“ in einer anderen App
  (etwa Chrome, Kontakte, Maps) lässt einen Platz wählen, der Hinweis zeigt Symbol und Name der Verknüpfung; Tippen auf
  einen Platz legt sie ab, Zurück lehnt ab. Auch Verknüpfungen aus dem Popup einer App lassen sich nach langem Drücken
  auf einen Platz ziehen (für TalkBack: „Auf die Startseite“). Auf der Startseite zeigt eine Verknüpfung ihr weißes
  Symbol; Tippen startet sie, langes Drücken öffnet ein Popup mit „Vom Platz entfernen“, Ziehen verschiebt sie wie eine
  App. Das geht nur, solange Atrium Standard-Startbildschirm ist; eine entfernte oder deaktivierte Verknüpfung lässt
  ihren Platz leer aussehen. Die Plätze werden jetzt in einem neuen Format gespeichert; die bisherige Belegung wird
  unverändert übernommen.
- Sicherung (Schritt 13, wie in Nova): Die Einstellungen haben am Ende den Abschnitt „Sicherung“. „Sichern …“ legt die
  ganze Einrichtung als Datei ab, wo der Nutzer will (Vorschlag `atrium-JJJJ-MM-TT.json`): Bereiche und versteckte
  Apps, Plätze der Startseite, eigene Namen und Symbole, Layout und Hintergrund des App-Menüs, Kalender-Optionen und
  Gesten. „Wiederherstellen …“ zeigt vorher eine kurze Übersicht (Datum, Inhalt) und ersetzt dann die jetzige
  Einrichtung, sofort und ohne Neustart. Fremde, zu große oder neuere Dateien werden mit klarer Meldung abgelehnt,
  nicht lesbare Teile übersprungen; Kalender gelten nur, wenn es sie auf dem Gerät gibt. Eigene Namen und Symbole von
  Apps, die noch nicht installiert sind, bleiben erhalten, bis die App da ist. Die Datei enthält nur Verweise
  und Namen, keine Termine oder Benachrichtigungen; Atrium schickt nichts ins Netz, die System-Sicherung bleibt aus.
- Gesten (Schritt 19, wie in Nova): Nach unten wischen auf der Startseite öffnet die Benachrichtigungen, Doppeltippen
  auf eine freie Stelle sperrt den Bildschirm. Beides lässt sich in den Einstellungen im neuen Abschnitt „Gesten“
  ausschalten (Standard an); dort steht auch, ob die Bedienungshilfe „Atrium-Gesten“ an ist, mit Sprung in die
  Bedienungshilfen des Systems. Sperren geht nur über diese Bedienungshilfe; sie liest keine Inhalte und kann nur diese
  zwei Dinge. Die Benachrichtigungen öffnen sich auch ohne sie (neue Berechtigung `EXPAND_STATUS_BAR`). Fehlt sie, kommt
  ein Hinweis mit Sprung in die Einstellung statt Wirkungslosigkeit. Tippen auf Plätze, Uhr und Termine wirkt
  unverändert sofort.
- Langes Drücken auf Apps (Schritt 16): Im App-Menü (alle Layouts und Suchtreffer) und auf der Startseite öffnet langes
  Drücken ein Popup direkt an der App statt des kleinen Menüs. Oben stehen bis zu vier Verknüpfungen der App (etwa
  „Neue Nachricht“, wie in Launcher3 ausgewählt, nur wenn Atrium Standard-Startbildschirm ist), darunter „App-Info“,
  „Bereich …“, „Verstecken“, neu „Auf die Startseite“ und „Deinstallieren“ (Dialog des Systems, auch im Arbeitsprofil;
  nicht bei System-Apps ohne Update, dafür die Berechtigung `REQUEST_DELETE_PACKAGES`). „Auf die Startseite“ lässt einen
  Platz wählen (alle Plätze hervorgehoben, Hinweis „Platz wählen“, Zurück bricht ab); ebenso lässt sich die App nach
  dem langen Drücken direkt auf einen Platz ziehen, ein belegter wird ersetzt. Auf der Startseite zeigt das Popup eines
  Platzes die Verknüpfungen, „App-Info“, „Vom Platz entfernen“ (vorher „Leeren“) und „Deinstallieren“; Ziehen geht wie
  bisher, nur erscheint vorher das Popup. Für TalkBack ist das Popup ein eigener Bereich mit dem Namen der App. Beim
  Ziehen nimmt das ausgeblendete App-Menü keine weitere Berührung an; Drehen oder die Tastatur schließen ein offenes
  Popup.

## [0.2.0]

- Auto-Update: Atrium prüft beim Start höchstens alle 6 Stunden die Releases auf GitHub, lädt ein neueres, prüft
  Größe, Prüfsumme, Paket, Version und Signatur und installiert es, sobald der Startbildschirm nicht zu sehen ist.
  Braucht es die Freigabe „Unbekannte Apps installieren“ oder eine Bestätigung, steht im Startmenü „Update auf X.Y.Z
  installieren“. Dafür hat Atrium jetzt die Internet-Berechtigung, genutzt nur für die Releases auf GitHub
  (Schritt 11). Die APK im Release heißt `atrium-X.Y.Z-N-release.apk`.
- Bereiche verwalten (Schritt 14): Die Einstellungen haben unter „App-Menü“ den Abschnitt „Bereiche“ mit allen
  Bereichen in ihrer Reihenfolge, auch „Geschäftlich“. Langes Drücken auf den Griff einer Zeile und Ziehen ordnet um
  (am Rand scrollt die Seite mit); die Reihenfolge gilt sofort in allen Layouts. Tippen auf einen Bereich öffnet ein Menü mit „Umbenennen …“, „Symbol …“,
  „Symbol entfernen“ und „Löschen“ (mit Rückfrage, die Apps gehen nach „Apps“); „Apps“ und „Geschäftlich“ lassen sich
  umbenennen und verschieben, aber nicht löschen. Darunter „Neuer Bereich …“. Dasselbe Menü öffnet im App-Menü langes
  Drücken auf die Kopfzeile eines Bereichs (Akkordeon) bzw. seinen Knopf (Leiste), dort mit „Nach vorn“ und „Nach
  hinten“. Ein Bereich kann ein Symbol tragen: eine Zeichnung aus Whicons (Raster mit Suche im Namen) oder das Symbol
  einer App; es steht statt des Kürzels in Kopfzeile und Leiste. Fehlt es (Pack oder App weg), steht wieder das
  Kürzel. „Geschäftlich“ wird jetzt mit gespeichert (Standard weiter zuletzt); alte Bereichsdateien lesen sich
  unverändert. Den Namen „Geschäftlich“ trägt kein eigener Bereich, auch wenn der des Arbeitsprofils umbenannt ist. Bedienungshilfen: „Nach oben verschieben“ und „Nach unten verschieben“ statt des Ziehens.
- Eigener Name und eigenes Symbol je App (Schritt 20, wie in Nova): Das Menü nach langem Drücken auf eine App hat
  „Umbenennen …“ (Dialog mit dem Originalnamen als Hinweis und „Zurücksetzen“; höchstens 50 Zeichen, leer setzt zurück)
  und „Symbol ändern …“ (die Symbol-Auswahl der Bereiche mit „Originalsymbol“ als erster Wahl, dazu Zeichnungen aus
  Whicons oder das Symbol einer anderen App). Beides gilt sofort in allen Layouts, in der Suche und auf der Startseite
  und bleibt über Neustarts erhalten; A–Z und Buchstabenleiste ordnen nach dem eigenen Namen, die Suche findet auch den
  Originalnamen. Fehlt das gewählte Symbol (Pack oder App weg), zeigt die App ihr normales Symbol. Einträge
  deinstallierter Apps fallen von selbst weg, nicht aber bei einem kurz fehlenden Profil oder während eines Updates.
- Einstellungen: „Einstellungen“ im Startmenü öffnet eine eigene Seite an der Stelle von „Layout des App-Menüs“. Dort
  stehen die vier Layouts des App-Menüs und die Kalender-Optionen: welche Kalender die Listen zeigen (Standard wie in
  der Kalender-App), wie viele Tage voraus (1–31, Standard 7) und wie viele Termine je Liste (0–10, Standard 3 und 5;
  0 blendet eine Liste aus). Jede Änderung gilt sofort und bleibt über Neustarts erhalten; gespeichert werden nur
  Kalender-IDs und Zahlen (Schritt 08). Kalender ohne Namen heißen „(Ohne Namen)“; lässt sich die Liste der Kalender
  nicht lesen, steht dort ein Hinweis statt einer leeren Liste. Beim Schließen verschwinden die Kalender nicht mehr vor
  dem Ende der Animation.
- App-Menü „Leiste rechts“: Nur die Leiste steht rechts; Überschrift und App-Zeilen sind wie bei „Leiste links“
  linksbündig mit dem Symbol links (bisher war das ganze Layout gespiegelt).
- Startseite nachgebessert (Schritt 12): Die Kalender-Listen sitzen unten und enden 16 dp über dem Dock. Die Symbole im
  Dock sind größer (44 dp in Knöpfen von 60 dp) und bleiben scharf, weil alle Symbole jetzt in 48 dp geladen werden.
  Langes Drücken auf eine App der Startseite hebt sie an; gezogen auf einen anderen Platz verschiebt sie sich dorthin
  oder tauscht mit der App dort, auch zwischen Dock und Schnellzugriffen (Bedienungshilfen: „Nach vorn verschieben“ und
  „Nach hinten verschieben“). Ohne Ziehen öffnet sich wie bisher das Menü des Platzes, jetzt beim Loslassen. Tippen auf
  die Uhr öffnet die Wecker der Uhr-App; dafür braucht Atrium die Berechtigung `SET_ALARM`. Solange eine App gezogen
  wird, öffnet nichts anderes ein Menü oder startet eine App, auch kein zweiter Finger; nach dem Loslassen steht sie
  sofort am neuen Platz, ohne kurz zurückzuspringen.
- Hintergrund des App-Menüs (Schritt 15): Hinter App-Menü, „Versteckte Apps“, Einstellungen und „App wählen …“ sind das
  Hintergrundbild und die Startseite (Uhr, Datum, Kalender, Schnellzugriffe, Dock) jetzt verwischt und mit einer
  dunkelgrauen Fläche überdeckt, standardmäßig wie das heruntergezogene Benachrichtigungsfeld von One UI (Unschärfe
  48 dp, Fläche `#383838` zu 55 %; vorher Schwarz 55 % ohne Unschärfe, die Startseite schien scharf durch).
  Unschärfe (0–64 dp, höchstens 150 px) und Abdunklung (0–90 %) lassen sich in den Einstellungen unter „App-Menü“
  ändern, „Standard“ setzt beide zurück; Änderungen wirken sofort und bleiben über Neustarts erhalten. Die Unschärfe
  blendet mit dem Menü ein und aus. Zeigt das Gerät gerade keine Unschärfe zwischen Fenstern (Energiesparmodus,
  Bedienungshilfen oder nicht unterstützt), bleibt das Hintergrundbild scharf, die Startseite wird weiter verwischt, und
  die Einstellungen sagen das.

## [0.1.0]

Erstes Release (Schritte 01–07).

- Grundgerüst: Atrium lässt sich als Startbildschirm wählen, zeigt das Hintergrundbild und ein
  App-Menü mit Suche über alle Apps von Haupt- und Arbeitsprofil (Schritt 01).
- Symbole: Das App-Menü zeigt die Symbole aus dem Icon-Pack Whicons; Apps ohne Whicons-Symbol erscheinen
  weiß (einfarbige Ebene der App, sonst ihre Silhouette). Symbole laden im Hintergrund und werden
  zwischengespeichert, Kalendersymbole zeigen den heutigen Tag (Schritt 02).
- Bereiche und versteckte Apps: Das App-Menü ordnet die Apps nach Bereichen mit Überschrift; „Apps“ ist der
  Standard, das Arbeitsprofil erscheint als „Geschäftlich“ (pausiert gedämpft). Langes Drücken ordnet eine App
  einem Bereich zu, legt einen neuen an oder versteckt sie; „Versteckte Apps“ im Startmenü zeigt sie wieder.
  Ab Android 15 werden Klon-Profile mit dem Hinweis „Klon“ gezeigt und private Profile ausgelassen. Alles
  bleibt in `areas.json` auf dem Gerät gespeichert (Schritt 03).
- Layouts des App-Menüs: „Layout des App-Menüs“ im Startmenü wählt zwischen Akkordeon (Bereiche zum Auf- und
  Zuklappen mit Raster), A–Z (Abschnitte je Anfangsbuchstabe mit Buchstabenleiste) und der Leiste der Bereiche links
  oder rechts (Suchfeld unten). Die Wahl gilt sofort und bleibt über Neustarts erhalten; Standard ist das Akkordeon.
  Mit Suchtext zeigen alle Layouts dieselbe Trefferliste (Schritt 04).
- Startseite: Rechts oben stehen Wochentag, Tag und Monat, darunter die Uhrzeit senkrecht in Hiragana; links oben drei
  Schnellzugriffe, unten ein Dock mit zwei Reihen zu fünf Apps. Langes Drücken auf einen Platz wählt eine App (Liste mit
  Suche), zeigt die App-Info oder leert den Platz; die Wahl bleibt über Neustarts erhalten. Uhr, Datum und der Tag der
  Kalendersymbole wechseln auch bei sichtbarer Startseite. Der Griff unten entfällt, Wischen nach oben öffnet das
  App-Menü überall (Schritt 05).
- Kalender-Listen: Unter der Uhrzeit stehen die Termine aus den sichtbaren Kalendern des Geräts für heute und die
  nächsten 6 Tage, oben bis zu 3 ganztägige, darunter bis zu 5 mit Uhrzeit; abgesagte und abgelehnte Termine fehlen,
  beendete verschwinden zur Minute, Änderungen im Kalender erscheinen ohne Neustart. Tippen öffnet den Termin in der
  Kalender-App. Atrium liest den Kalender nur (`READ_CALENDAR`, erst auf Tippen auf „Kalender freigeben“ erfragt) und
  speichert nichts davon (Schritt 06).
- Benachrichtigungspunkte und Musik-Karte: Apps mit Benachrichtigungen tragen einen weißen Punkt am Symbol, im App-Menü
  (alle Layouts und Suchtreffer) und auf der Startseite. Im App-Menü steht eine Musik-Karte mit Cover, Titel, Interpret
  und App; der Knopf schaltet Abspielen und Pause, Tippen öffnet die App. Beides braucht den Benachrichtigungs-Zugriff,
  den der Nutzer über „Benachrichtigungen freigeben“ im Startmenü in den Einstellungen erteilt; Atrium hält davon nur im
  Speicher, was es anzeigt, und speichert, loggt und verschickt nichts (Schritt 07).
