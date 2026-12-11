# 01 – Grundgerüst

Status: abgenommen (Review 8.8, Versuch 1)
Abhängig von: keine
Komplexität: einfach

## Ziel

Atrium lässt sich als Startbildschirm wählen, zeigt das Hintergrundbild des Systems und öffnet ein
App-Menü mit Suche über alle startbaren Apps von Haupt- und Arbeitsprofil. Repo, Build, CI und
Arbeitsregeln stehen.

## Kontext (nur diese Dateien lesen)

- docs/plan.md (Vorgaben)
- docs/architecture.md
- docs/design.md

## Umfang

- Gradle-Projekt mit `core` (Kotlin/JVM) und `app` (Android), Version aus `VERSION`, Signatur aus
  Umgebungsvariablen, CI über den Gruppen-Workflow `android.yml@v1` (`.github/workflows/ci.yml`).
- `MainActivity` mit Kategorie HOME, durchsichtigem Fenster und Hintergrundbild; Zurück beendet
  den Startbildschirm nie; die Home-Taste schließt offene Menüs.
- App-Liste über `LauncherApps` für alle Profile, ohne Atrium selbst; neu laden bei Installation,
  Deinstallation, Änderung und Sprachwechsel.
- App-Menü als Liste (Kürzel-Kachel, Name, Hinweis „Arbeit“), Suche nach den Regeln in
  [architecture.md](../architecture.md#suche); Enter startet den ersten Treffer. Tippen startet,
  langes Drücken bietet „App-Info“.
- Öffnen: nach oben wischen oder der Griff unten. Schließen: Zurück, Home oder am Listenanfang
  nach unten ziehen.
- Startmenü (langes Drücken auf den Startbildschirm): Hintergrund ändern, Standard-Startbildschirm,
  Version „X.Y.Z (build N)“.
- Nicht dabei: Symbole (02), Bereiche und Verstecken (03), Layouts 1b/1c/4c (04), Widgets (05, 06).

## Akzeptanzkriterien

- Atrium erscheint in den Systemeinstellungen als Startbildschirm und funktioniert dort.
- Suche: Groß- und Kleinschreibung, Akzente, Umlaute und `ß` egal; Reihung Anfang → Wortanfang →
  Anfangsbuchstaben → Teilwort; Tests in `core`.
- Apps des Arbeitsprofils erscheinen mit Hinweis; gleiche App in beiden Profilen zweimal.
- Startfehler (App weg, Profil pausiert) führen zu einer Meldung statt zum Absturz.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün, keine Warnungen.
- Code-Doku in `docs/` aktualisiert.
