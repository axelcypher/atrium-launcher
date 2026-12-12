# 16 – Langes Drücken auf Apps

Status: bestanden (Review 8.9, Versuch 1)
Abhängig von: 12 (Startseite, Ziehen), 14 (Bereiche verwalten)
Komplexität: komplex

## Ziel

Atrium soll die Grundfunktionen eines Launchers wie Nova haben (Vorgabe vom 12.12.2026, docs/plan.md „Vorgaben“).
Langes Drücken auf eine App öffnet dafür ein Menü wie in Nova bzw. Pixel Launcher: oben die Verknüpfungen der App
(z. B. „Neue Nachricht“), darunter die Aktionen. Von dort und per Ziehen kommt eine App auf die Startseite.
Umbenennen und eigenes Symbol je App macht Schritt 20 (läuft parallel, ergänzt dasselbe Menü um zwei Einträge).

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md`, `docs/design.md` (Startseite, Layouts, Dialoge)
- `docs/architecture.md`: Abschnitte „Startseite“, „Apps“, „App-Menü“, „Symbole“, „Berechtigungen“
- `app/src/main/kotlin/de/axelcypher/atrium/ui/AppMenu.kt` (`AppActions`, `LaunchTarget`, `AppMenuItems`)
- `ui/HomeScreen.kt` (Platz der Startseite, `slotDrag`), `ui/SlotDrag.kt`, `ui/LauncherScreen.kt` (`LauncherActions`,
  Ebenen), `LauncherViewModel.kt` (`launch`, `assignArea`, `hide`, Plätze), `MainActivity.kt`
- `apps/InstalledApps.kt`, `icons/AppIcons.kt`
- `core/src/main/kotlin/de/axelcypher/atrium/core/HomeSlots.kt`, `HomeDrag.kt`, `AppEntry.kt` und ihre Tests
- `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`

## Umfang

1. **Menü statt Dropdown:** Langes Drücken auf eine App im App-Menü (alle vier Layouts und Suchtreffer) öffnet ein
   Popup direkt an der App (über oder unter ihr, je nach Platz), Hintergrund `AtriumColors.Sheet`, Haptik wie beim
   Ziehen. Inhalt von oben nach unten:
   - **Verknüpfungen der App:** `LauncherApps.getShortcuts` mit `FLAG_MATCH_MANIFEST | FLAG_MATCH_DYNAMIC` für Paket,
     Activity und Profil der App; höchstens 4, Reihenfolge wie Launcher3 (Manifest vor dynamisch, dann `rank`). Je
     Zeile Symbol (`getShortcutIconDrawable`, weiß nach den Stufen 2–3 aus „Symbole“) und kurzer Name (lang, wenn der
     kurze fehlt). Tippen startet sie mit `LauncherApps.startShortcut` (mit Lage der Zeile). Nur möglich, solange Atrium
     Standard-Startbildschirm ist (`hasShortcutHostPermission`); sonst entfällt der Block ohne Hinweis. Fehler
     (Verknüpfung inzwischen weg, Profil pausiert) zeigen eine kurze Meldung, nie einen Absturz.
   - **Aktionen:** „App-Info“, „Bereich …“, „Verstecken“ (wie bisher), neu „Auf die Startseite“ und „Deinstallieren“.
2. **Deinstallieren:** `Intent.ACTION_DELETE` mit `package:`-URI und dem Profil der App (`Intent.EXTRA_USER`), dafür
   `REQUEST_DELETE_PACKAGES` (normal, im Manifest mit Kommentar). Nur für Apps, die sich entfernen lassen (keine
   System-App ohne Update; die Regel als reine Funktion in `core`, getestet). Bestätigt der Nutzer, verschwindet die App
   über das bestehende Neuladen der Liste.
3. **Auf die Startseite:**
   - Menüeintrag „Auf die Startseite“: Das App-Menü schließt, die Startseite zeigt einen Hinweis „Platz wählen“ und hebt
     alle Plätze hervor; Tippen auf einen Platz legt die App dort ab (ein belegter Platz wird ersetzt), Zurück bricht ab.
   - **Ziehen:** Bewegt sich der Finger nach dem langen Drücken über die Berührungsschwelle hinaus, schließt das Popup,
     das App-Menü blendet aus und das Symbol hängt am Finger über der Startseite (wie beim Ziehen aus Schritt 12);
     Loslassen auf einem Platz legt die App ab, anderswo ändert nichts. Die Logik (welcher Platz, ersetzen) gehört in
     `core` zu `HomeSlots`/`HomeDrag` und ist getestet.
4. **Startseite:** Langes Drücken auf eine belegte App öffnet dasselbe Popup (Verknüpfungen, „App-Info“,
   „Deinstallieren“, neu „Vom Platz entfernen“); bewegt sich der Finger danach weiter, schließt das Popup und das Ziehen
   aus Schritt 12 beginnt wie heute. Die Aktionen für Bedienungshilfen bleiben, ergänzt um die neuen.
5. **Bedienungshilfen:** Das Popup ist für TalkBack ein Dialog mit Titel (Name der App), alle Zeilen erreichbar; die
   Liste darunter ist dann verborgen. „Auf die Startseite“ ist auch ohne Ziehen erreichbar (Punkt 3).
6. **Doku:** `docs/architecture.md` (App-Menü, Startseite, Berechtigungen), `docs/design.md` (Popup: Lage, Breite,
   Abstände), `docs/plan.md` (Status), CHANGELOG (*Unreleased*).

Nicht dazu: Umbenennen und eigenes Symbol (Schritt 20), Verknüpfungen als eigene Plätze auf der Startseite und
angeheftete Verknüpfungen anderer Apps (Schritt 17), Ordner (Schritt 18). Verknüpfungen enthalten oft persönliche
Namen (Kontakte, Chats): nie speichern, loggen oder in Tests mit echten Daten verwenden.

## Nachtrag nach Review 1 (12.12.2026)

Bestanden mit 8.9 ([Bericht](../reviews/16-app-langdruck-attempt-1.md)); die Befunde sind danach behoben:

- R1: Beim Ziehen aus dem App-Menü nimmt das ausgeblendete Menü außer dem ziehenden Finger keine Berührung an
  (`blockWhileHidden`, `SlotDragState.blocksMenuTouch`), ist für Bedienungshilfen verborgen und öffnet kein zweites
  Popup. Nach dem Ablegen verschwindet es ohne Animation statt die Startseite unsichtbar zu verdecken; wird es vorher
  wieder geöffnet, ist es zu sehen (`menuOpened`).
- R2: `PopupPlacement` rechnet mit der in den Bereich geklemmten App; das Popup ist nie höher als der Bereich.
- R3: KDoc von `startPlacing` und der Verknüpfungszeile sowie docs/design.md richtiggestellt.
- R4: `SlotDragState` ist generisch und ohne Android getestet (`SlotDragStateTest`), ebenso die Sperren von
  `HomeDragActions` (`HomeDragActionsTest`). Ohne Tests bleiben `AppHold`, die Wächter im `LauncherViewModel`,
  `popupShortcuts` und `AppShortcuts` (brauchen `InstalledApp` bzw. Android, wie 01 R7).
- R5: Prüfpunkt am Gerät (TalkBack-Fokus beim Öffnen), in docs/architecture.md vermerkt.
- R6: Ändert sich die Fläche bei offenem Popup (Drehen, Tastatur), schließt es. Die Lage bleibt als Compose-`Rect` im
  Zustand des ViewModels.

## Akzeptanzkriterien

- Langes Drücken auf eine App im App-Menü und auf der Startseite zeigt Verknüpfungen (als Standard-Startbildschirm) und
  die Aktionen; Verknüpfungen starten.
- „Deinstallieren“ öffnet den Dialog des Systems, auch für Apps im Arbeitsprofil; bei System-Apps fehlt der Eintrag.
- Eine App kommt per Menü und per Ziehen aus dem App-Menü auf jeden der 13 Plätze; Abbrechen ändert nichts.
- Ziehen auf der Startseite funktioniert wie in Schritt 12, nur dass vorher das Popup erscheint.
- Tests in `core` für Reihenfolge und Begrenzung der Verknüpfungen, Deinstallierbarkeit und Ablegen auf Plätzen.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün
- Code-Doku in `docs/` aktualisiert
