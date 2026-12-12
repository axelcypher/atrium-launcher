# 21 – Unschärfe ohne System-Blur, Kontrast der Einstellungen

Status: Review
Abhängig von: 15 (Hintergrund des App-Menüs)
Komplexität: komplex

## Ziel

Am Gerät des Auftraggebers (One UI) meldet Atrium 0.2.0 bei „Unschärfe“: „Für das Hintergrundbild am Gerät gerade
nicht verfügbar“; das Hintergrundbild bleibt scharf und die Abdunklung reicht nicht für Kontrast (Rückmeldung vom
12.12.2026 mit Screenshot). Das App-Menü soll dort trotzdem einen verwischten Hintergrund bekommen, und die
Einstellungsseite soll unabhängig davon gut lesbar sein.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md` (Annahme zu Schritt 15), `docs/design.md` („Hintergrund des App-Menüs“)
- `docs/architecture.md`: Abschnitte „Hintergrund des App-Menüs“, „Startbildschirm“, „Berechtigungen“, „Sicherung“
- `app/src/main/kotlin/de/axelcypher/atrium/ui/Backdrop.kt`, `ui/SettingsPage.kt`, `ui/LauncherScreen.kt`,
  `ui/Theme.kt`, `settings/MenuBackdropStore.kt`, `core/.../MenuBackdrop.kt`, `MainActivity.kt` (Startmenü-Eintrag
  „Hintergrund“, `changeWallpaper`), `app/src/main/res/values/themes.xml`, `AndroidManifest.xml`

## Umfang

1. **Ursache und Weg klären (Web-Recherche, im Plan begründen):** Warum `isCrossWindowBlurEnabled` auf One UI falsch
   ist (Gerät unterstützt es nicht, Energiesparmodus, „Transparenz und Unschärfe reduzieren“) und wie eine Nicht-System-
   App unter Android 14–17 an das Hintergrundbild kommt (`WallpaperManager.getDrawable`/`getWallpaperFile` und welche
   Berechtigungen das heute verlangt). Gefährliche oder Sonder-Berechtigungen („Zugriff auf alle Dateien“) nur, wenn es
   keinen anderen Weg gibt; bevorzugt ist ein Weg ohne Berechtigung, z. B.: Der Nutzer wählt das Bild in Atrium
   („Hintergrundbild wählen …“, Photo Picker ohne Berechtigung), Atrium setzt es als Hintergrund des Systems
   (`SET_WALLPAPER`, normal) und behält eine verkleinerte Kopie im eigenen Speicher.
2. **Eigene Unschärfe:** Ohne System-Blur zeichnet Atrium hinter App-Menü und den anderen Ebenen das Hintergrundbild
   selbst, verwischt mit dem eingestellten Radius (einmal im Hintergrund vorberechnet, nicht bei jedem Bild), mit
   derselben Ein-/Ausblende-Animation und Lage wie das echte Bild (zugeschnitten wie das System, ohne sichtbaren
   Sprung beim Öffnen). Mit System-Blur bleibt alles wie in Schritt 15.
3. **Ohne Bild** (noch keins gewählt, Kopie fehlt): mindestens so viel Abdunklung, dass Text lesbar ist (Richtwert
   75 %), und der Hinweis nennt, was zu tun ist („Hintergrundbild in Atrium wählen“) statt nur „nicht verfügbar“.
4. **Einstellungsseite** bekommt immer einen fast deckenden dunklen Hintergrund (`AtriumColors.Sheet` o. ä.),
   unabhängig von Unschärfe und Abdunklung des App-Menüs; die Einstellungen für den Menü-Hintergrund wirken weiter
   auf App-Menü, „Versteckte Apps“ und „App wählen …“.
5. **Sicherung:** Das gewählte Bild gehört nicht in die Sicherung (nur der Hinweis in der Doku).
6. **Doku:** `docs/architecture.md`, `docs/design.md`, `docs/plan.md` (Annahme mit Recherche, Status), CHANGELOG.

## Akzeptanzkriterien

- Ohne System-Blur ist der Hintergrund des App-Menüs nach dem Wählen des Bildes verwischt; mit System-Blur wie bisher.
- Die Einstellungsseite ist auf hellen Bildern gut lesbar.
- Logik (Weg wählen, Mindest-Abdunklung, Zuschnitt) in `core` mit Tests.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün
- Code-Doku in `docs/` aktualisiert
