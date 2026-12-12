# Atrium

A custom Android launcher to replace Nova Launcher, with built-in widgets instead of KWGT: date
and time in Hiragana, appointments and series releases from the device's calendars, a tidy app
menu with sections. Black and white on top of your own wallpaper.

| Module | Contents |
| --- | --- |
| `core` | Pure Kotlin (JVM): search, sorting, shortcuts; later the kana clock, calendar splitting, icon pack mapping |
| `app` | The launcher app: home screen, app menu, settings |

Plan and status: [docs/plan.md](docs/plan.md) · Technical overview:
[docs/architecture.md](docs/architecture.md) · Look and feel: [docs/design.md](docs/design.md) ·
Working rules: [CLAUDE.md](CLAUDE.md).

## Build and check

JDK 21 and an Android SDK (compileSdk 37) are all you need:

```sh
./gradlew lint testDebugUnitTest :core:test   # checks as in CI
./gradlew :app:assembleDebug                  # debug APK under app/build/outputs/apk/debug
```

Signed release builds are produced only in CI (secrets: [docs/secrets.md](docs/secrets.md),
process: [docs/releasing.md](docs/releasing.md)).

## Workflow

- Feature PRs go to `dev`; `main` only receives PRs from `dev`. The release is the merge into
  `main` with a new `VERSION`; CI creates the tag and the GitHub release (update `CHANGELOG.md`
  beforehand).
- CI: `.github/workflows/ci.yml` calls the group workflow `android.yml@v1` from
  axelcypher/ci-workflows; do not rebuild any of it here.
- Setup as for every Android app of the group: repo from `template-android`,
  `bootstrap.sh axelcypher/atrium-launcher --group android --thema thema-android` from
  axelcypher/ci-workflows (topics, branch `dev`, branch protection), signing secrets from Vault
  ([docs/secrets.md](docs/secrets.md)).
- Design scheme: there is no shared design for Android apps; Atrium is not a companion app and
  follows [docs/design.md](docs/design.md) (black and white, the owner's requirement).

Rules: Obsidian vault, `homelab-docs/docs/apps/GitHub-Repos nach Gruppen.md`.

## Try it

Install the APK, then select Atrium in the system settings under „Standard-Apps“ → „Startbildschirm“
(Default apps → Home app) (or from Atrium's start menu: long-press the home screen).

From the first version after 0.1.0 on, Atrium updates itself from the GitHub releases. On the
first update, the start menu shows „Update auf X.Y.Z installieren“ (Install update to X.Y.Z):
allow „Unbekannte Apps installieren“ (Install unknown apps) once (and confirm if Android asks);
after that, updates run without asking whenever the home screen is not visible.
