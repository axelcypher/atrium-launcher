# 15 – Hintergrund des App-Menüs

Status: bestanden (Review 9.0, Versuch 2)
Abhängig von: 04 (Layouts), 08 (Einstellungen)
Komplexität: komplex

## Ziel

Rückmeldung des Auftraggebers vom 12.12.2026: „Die App-Übersicht hat zu wenig Kontrast zum Hintergrund. Gestalte sie
in den Einstellungen anpassbar, ich will Blur und Abdunklung einstellen können. Default soll der Wert des normalen
Android-Menüs sein, also wenn man die obere Leiste runterzieht.“ Heute liegt über dem Hintergrundbild nur Schwarz 55 %.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md`, `docs/design.md` (Tabelle oben: „Abdunklung im App-Menü“, Einstellungen)
- `docs/architecture.md`: Abschnitte „Startbildschirm“, „Einstellungen“, „App-Menü“
- `app/src/main/kotlin/de/axelcypher/atrium/MainActivity.kt`, `ui/LauncherScreen.kt` (Ebenen, Abdunklung, Animation
  des App-Menüs), `ui/AppMenu.kt`, `ui/HiddenApps.kt`, `ui/SettingsPage.kt`, `ui/Theme.kt`
- `app/src/main/kotlin/de/axelcypher/atrium/settings/` (Vorbild für das Speichern: `CalendarSettingsStore.kt`)
- `app/src/main/res/values/themes.xml`, `app/src/main/res/values/strings.xml`

## Umfang

1. **Unschärfe des Hintergrundbilds**, solange das App-Menü offen ist, über die Unschärfe des Fensters
   (`Window.setBackgroundBlurRadius` bzw. `WindowManager.LayoutParams.blurBehindRadius`, ab API 31, unser minSdk ist 33).
   Das Fenster zeigt das Hintergrundbild des Systems (`windowShowWallpaper`); geprüft werden muss, welcher Weg das
   Hintergrundbild hinter dem Startbildschirm tatsächlich verwischt und was das Theme dafür braucht (z. B. durchscheinendes
   Fenster). Der Radius folgt der Animation des App-Menüs (0 bei geschlossen, voller Wert bei offen; nicht in jedem
   Frame neu setzen, wenn es teuer ist: dann in wenigen Stufen). Ist Unschärfe zwischen Fenstern aus
   (`WindowManager.isCrossWindowBlurEnabled` false, z. B. Energiesparmodus oder „Transparenz und Unschärfe reduzieren“),
   gilt nur die Abdunklung; `addCrossWindowBlurEnabledListener` meldet Wechsel.
2. **Abdunklung:** eine Fläche über dem Hintergrund, Deckkraft einstellbar. Standard wie das heruntergezogene
   Benachrichtigungsfeld von One UI (am Gerät des Auftraggebers gemessen): Farbe `#383838`, Deckkraft 55 %, darunter
   starke Unschärfe, Standard 48 dp Radius. Diese Werte sind die Standardwerte, solange nichts gespeichert ist.
3. **Einstellungen, Abschnitt „App-Menü“:** „Unschärfe“ (0–64 dp in Schritten von 4, 0 = aus) und „Abdunklung“
   (0–90 % in Schritten von 5), je mit „−“/„+“ wie die Kalender-Zahlen; dazu „Standard“ zum Zurücksetzen beider Werte.
   Ist Unschärfe am Gerät gerade aus, steht unter „Unschärfe“ ein Hinweis „Am Gerät gerade ausgeschaltet
   (Energiesparmodus oder Bedienungshilfen)“. Änderungen gelten sofort; ist die Einstellungsseite offen, zeigt ihr eigener
   Hintergrund die Wirkung (sie nutzt denselben Hintergrund wie das App-Menü).
4. **Gilt für alle Ebenen**, die heute die Abdunklung des App-Menüs nutzen: App-Menü, „Versteckte Apps“,
   Einstellungsseite, Auswahl-Liste „App wählen …“. Das Startmenü (Blatt) bleibt, wie es ist.
5. **Logik in `core`:** Werte, Grenzen, Schritte und Standard als kleine Klasse mit Tests (wie `AgendaOptions`).
   Speichern in SharedPreferences `settings` (`menu_blur_dp`, `menu_dim_percent`), unlesbare Werte = Standard.

Nicht dazu: andere Farben, Hintergrund der Startseite, Bereiche (Schritt 14), Unschärfe auf Geräten unter API 31.

## Nachtrag nach Review 1 (12.12.2026)

- Atriums eigene Startseite wird unter den Ebenen mit demselben Radius mitverwischt (wie beim Benachrichtigungsfeld,
  das alles darunter verwischt), auch wenn die Unschärfe zwischen Fenstern am Gerät aus ist; dann bleibt nur das
  Hintergrundbild scharf unter der Fläche. Grund: Ziel ist mehr Kontrast, und das Verwischen der eigenen Ebene kostet
  keine Fensterunschärfe.
- Der Hinweis heißt „Für das Hintergrundbild am Gerät gerade nicht verfügbar“, weil er auch für Geräte gilt, die
  Unschärfe zwischen Fenstern gar nicht unterstützen.
- Der Radius ist auf 150 px gekappt (Empfehlung der Android-Doku).

## Akzeptanzkriterien

- Mit Standardwerten ist das Hintergrundbild hinter dem offenen App-Menü stark verwischt und mit `#383838` 55 %
  überdeckt; ohne Unschärfe am Gerät nur die Fläche.
- Unschärfe und Abdunklung sind in den Einstellungen einstellbar, wirken sofort, bleiben über Neustarts; „Standard“ setzt
  zurück.
- Beim Schließen des App-Menüs verschwindet die Unschärfe mit der Animation; die Startseite ist danach scharf.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün, keine neuen Warnungen.
- Doku aktualisiert: `docs/architecture.md`, `docs/design.md` (Tabelle oben), `docs/plan.md` (Annahme mit den gemessenen
  Werten), `CHANGELOG.md` (Unreleased).
