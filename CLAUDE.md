# Arbeitsregeln für dieses Repository

Atrium ist ein eigener Android-Launcher (Ersatz für Nova Launcher und KWGT). Überblick:
[docs/architecture.md](docs/architecture.md), Plan: [docs/plan.md](docs/plan.md).

## Arbeitsweise mit Agenten

- **Token sparen:** nur lesen, was der aktuelle Schritt braucht; kein Durchsuchen des ganzen Repos.
- **Schritte:** Übersicht in [docs/plan.md](docs/plan.md), je Schritt `docs/steps/NN-name.md`
  ([Vorlage](docs/steps/README.md)). Ein frischer Agent setzt einen Schritt nur mit der
  Schritt-Datei und den dort gelisteten Dateien um. Die Schritt-Datei entsteht, bevor der Schritt
  beginnt, aus der Zeile im Plan.
- **Code-Doku** in `docs/` wird im selben PR gepflegt wie der Code und ist Teil der Abnahme.
  Knapp: Zweck, Schnittstellen, Entscheidungen, Annahmen.
- **Vorgaben des Auftraggebers** zum Launcher stehen in [docs/plan.md](docs/plan.md) unter
  „Vorgaben“. Keine Entwürfe oder Funktionen auf Verdacht: Was dort nicht steht, wird erst
  nachgefragt.

## Abnahme

- Jede Codeänderung bekommt vor dem Merge ein Code-Review; Befunde werden behoben, dann steht im
  PR ein Kommentar „Code-Review: Note X“ (Schulnote 1–6) mit kurzer Begründung.
- Schritte prüft zusätzlich ein **unabhängiger Review-Agent** (Reasoning high) nach
  [docs/reviews/README.md](docs/reviews/README.md): Note 1–10, bestanden ab 7 (Entscheidung des
  Auftraggebers vom 12.12.2026, vorher 8.5), höchstens drei Nachbesserungsrunden. Befunde mit Funktions- oder
  Sicherheitsrisiko werden auch bei bestandener Prüfung behoben. Bericht unverändert als `docs/reviews/NN-name-attempt-<n>.md`.
- Der Reviewer ändert keinen Produktcode; eigene Tests legt er unter `review-tests/` ab, wer die
  Befunde behebt, übernimmt sie in die regulären Tests.
- Gemergt wird, sobald Review und CI grün sind (Squash nach `dev`).

## Branches, Versionen, Releases

- Feature-PRs nach `dev`; `main` bekommt nur Release-PRs aus `dev` (Merge-Commit).
- `VERSION` enthält die zuletzt veröffentlichte Version; ein Release hebt sie (PR
  `release/vX.Y.Z` nach `dev` mit `CHANGELOG.md`), Testbuilds behalten sie und zeigen
  „X.Y.Z (build N)“. Details: [docs/releasing.md](docs/releasing.md).

## Vorgaben

- Öffentliches Repo: **keine** internen Adressen, Hostnamen, Gerätenamen, Nutzernamen,
  Kalendernamen, Termine oder Secrets, auch nicht in Tests, Beispielen oder Commit-Nachrichten;
  Beispiele nutzen erfundene Daten und `example.org`.
- Secrets nur als Repo-Secrets aus dem Vault ([docs/secrets.md](docs/secrets.md)); nie loggen.
- Datenschutz: Kalender und Benachrichtigungen werden nur auf dem Gerät gelesen und nie
  gespeichert, geloggt oder verschickt. Die Internet-Berechtigung dient nur dem Auto-Update
  (Schritt 11): Atrium spricht ausschließlich die Releases des eigenen Repos auf GitHub an
  (`api.github.com`, `github.com` und der Download-Speicher, auf den GitHub umleitet), keinen anderen
  Dienst und keine Daten des Nutzers. Jede weitere Nutzung braucht einen eigenen Schritt, der
  sie ausdrücklich begründet.
- Design nach [docs/design.md](docs/design.md).
- **Keine Modellnamen** in Code, Doku oder Commit-Nachrichten. Commits enden mit
  `Co-Authored-By: Claude <noreply@anthropic.com>`.

## Technische Regeln

- Kotlin 2.4 (in AGP eingebaut), AGP 9.4, Gradle 9.8, compileSdk/targetSdk 37, **minSdk 33**,
  Jetpack Compose (BOM).
- Warnungen sind Fehler (Kotlin und Lint).
- Logik gehört in testbare Klassen ohne Android (`core`); Activities, Dienste und Compose sind
  Klebstoff.
- **Prüfungen vor jedem Commit:** `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug`

## CI: lokal prüfen, einmal pushen, nur grün mergen (verbindlich)

Agenten pushen mit dem Konto des Auftraggebers; jeder rote **oder abgebrochene** CI-Lauf geht
als Mail an ihn. Branch-Schutz mit Pflicht-Checks gibt es nicht überall, die Regel hängt an jedem
Agenten.

- **Vor jedem Push lokal prüfen**, mit den Prüfungen oben.
- **Commits sammeln und einmal pushen.** Ein weiterer Push kann den laufenden Lauf abbrechen
  (`cancel-in-progress`), auch das gibt eine Mail.
- **Nie Commit und Merge direkt nacheinander.** Gemergt wird erst, wenn alle Checks des letzten
  Commits grün sind.
- Ein Push auf `dev` baut die signierte APK; ohne die Signier-Secrets ([docs/secrets.md](docs/secrets.md))
  wird dieser Lauf rot. Vor dem ersten Merge nach `dev` müssen sie gesetzt sein.
- Werkzeugversionen in der CI pinnen (Actions, Toolchains, SDKs).

## Windows-PC des Auftraggebers

- Repositories liegen dort **nur unter `F:\Repositories\GitHub\<repo>`**. Direkt unter
  `F:\Repositories` sind Repositories verboten, auch temporäre Klone, Test-Klone und Worktrees.
  Vor jedem `git clone`, `gh repo clone` oder `git worktree add` den Zielpfad ausschreiben, auch
  in Anweisungen an andere Sitzungen; Pfade nie raten.
- Bei Fragen zum Homelab zuerst die Doku im Vault (`homelab-docs/`) lesen.
