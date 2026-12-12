# Atrium

Eigener Android-Launcher als Ersatz für Nova Launcher, mit fest eingebauten Widgets statt KWGT:
Datum und Uhrzeit in Hiragana, Termine und Serien-Releases aus den Kalendern des Geräts, ein
aufgeräumtes App-Menü mit Bereichen. Schwarz-weiß über dem eigenen Hintergrundbild.

| Modul | Inhalt |
| --- | --- |
| `core` | Reines Kotlin (JVM): Suche, Sortierung, Kürzel; später Kana-Uhr, Kalender-Aufteilung, Icon-Pack-Zuordnung |
| `app` | Die Launcher-App: Startbildschirm, App-Menü, Einstellungen |

Plan und Stand: [docs/plan.md](docs/plan.md) · Technischer Überblick:
[docs/architecture.md](docs/architecture.md) · Aussehen: [docs/design.md](docs/design.md) ·
Arbeitsregeln: [CLAUDE.md](CLAUDE.md).

## Bauen und prüfen

JDK 21 und ein Android-SDK (compileSdk 37) genügen:

```sh
./gradlew lint testDebugUnitTest :core:test   # Prüfungen wie in der CI
./gradlew :app:assembleDebug                  # Debug-APK unter app/build/outputs/apk/debug
```

Signierte Release-Builds entstehen nur in der CI (Secrets: [docs/secrets.md](docs/secrets.md),
Ablauf: [docs/releasing.md](docs/releasing.md)).

## Arbeitsweise

- Feature-PRs nach `dev`, `main` bekommt nur PRs aus `dev`. Das Release ist der Merge nach `main`
  mit neuer `VERSION`, Tag und GitHub-Release legt die CI an (`CHANGELOG.md` vorher ergänzen).
- CI: `.github/workflows/ci.yml` ruft den Gruppen-Workflow `android.yml@v1` aus
  axelcypher/ci-workflows auf; nichts davon hier nachbauen.
- Einrichtung wie für jede Android-App der Gruppe: Repo nach `template-android`,
  `bootstrap.sh axelcypher/atrium-launcher --group android --thema thema-android` aus
  axelcypher/ci-workflows (Topics, Branch `dev`, Branch-Schutz), Signier-Secrets aus dem Vault
  ([docs/secrets.md](docs/secrets.md)).
- Designschema: Für Android-Apps gibt es kein gemeinsames Design; Atrium ist keine Companion-App
  und folgt [docs/design.md](docs/design.md) (schwarz-weiß, Vorgabe des Auftraggebers).

Regeln: Obsidian-Vault, `homelab-docs/docs/apps/GitHub-Repos nach Gruppen.md`.

## Ausprobieren

APK installieren, dann in den Systemeinstellungen unter „Standard-Apps“ → „Startbildschirm“ Atrium
wählen (oder im Startmenü von Atrium: langes Drücken auf den Startbildschirm).

Ab der ersten Version nach 0.1.0 aktualisiert Atrium sich selbst aus den GitHub-Releases. Beim
ersten Update erscheint im Startmenü „Update auf X.Y.Z installieren“: einmal „Unbekannte Apps
installieren“ erlauben (und falls Android fragt, bestätigen), danach laufen Updates ohne Nachfrage,
sobald der Startbildschirm nicht zu sehen ist.
