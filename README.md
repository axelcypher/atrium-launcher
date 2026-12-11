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

## Ausprobieren

APK installieren, dann in den Systemeinstellungen unter „Standard-Apps“ → „Startbildschirm“ Atrium
wählen (oder im Startmenü von Atrium: langes Drücken auf den Startbildschirm).
