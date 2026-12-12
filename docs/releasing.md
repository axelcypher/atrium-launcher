# Releases und Testbuilds

Die CI ist der Android-Standard der Gruppe (`axelcypher/ci-workflows/.github/workflows/android.yml@v1`),
aufgerufen aus `.github/workflows/ci.yml` mit `module: app` und den Prüfungen
`lint testDebugUnitTest :core:test`.

## Was wann läuft

| Ereignis | Ergebnis |
| --- | --- |
| PR nach `dev` oder `main` | Prüfungen und Debug-Build |
| Push auf `dev` | signierte APK und AAB als Artefakt des Laufs (14 Tage), kein Release |
| Push auf `main` | Prüfungen |
| Tag `vX.Y.Z` auf `main` | signierte APK und AAB als GitHub-Release |

## Versionen

- `VERSION` enthält `X.Y.Z`, die zuletzt veröffentlichte Version (vor dem ersten Release `0.0.0`).
- `versionCode` ist die Laufnummer von `ci.yml` (`CI_VERSION_CODE`, gesetzt vom Gruppen-Workflow),
  lokal 1. Sie steigt mit jedem Lauf, ein Release hat also immer einen höheren Code als die
  Testbuilds davor.
- Atrium zeigt „X.Y.Z (build N)“ mit N = `versionCode` im Startmenü. Testbuilds behalten die
  Version, ein Release hebt sie.
- Ein Build auf einem Tag bricht ab, wenn der Tag nicht `v` + `VERSION` ist (`build.gradle.kts`).

## Signatur

Der Gruppen-Workflow dekodiert `ANDROID_KEYSTORE_BASE64` nach `ANDROID_KEYSTORE_FILE` und reicht
Passwort und Alias als Umgebungsvariablen durch; `build.gradle.kts` baut daraus die
Release-Signatur. Ohne `ANDROID_KEYSTORE_FILE` bleibt der Release-Build unsigniert, mit
unvollständigen Variablen bricht er ab. Herkunft der Secrets: [secrets.md](secrets.md).

## Dateinamen und Auto-Update

`app/build.gradle.kts` setzt `base.archivesName` auf `atrium-<X.Y.Z>-<versionCode>`; die signierte Ausgabe heißt damit
`atrium-<X.Y.Z>-<versionCode>-release.apk` bzw. `.aab` (Debug `-debug.apk`, unsigniert `-release-unsigned.apk`). Das
Auto-Update nimmt nur die APK mit genau diesem Namen aus dem neuesten Release und vergleicht den Versionscode
([architecture.md](architecture.md), „Auto-Update“). Nach einem Release prüfen: APK ohne Anhang im Release, Release ist
keine Vorabversion. Ab dann bieten alle installierten Atrium-Versionen mit Auto-Update (alle nach 0.1.0) es an.

## Ablauf eines Releases

1. Auf `dev` ist alles gemergt, was ins Release soll, und die CI ist grün.
2. PR `release/vX.Y.Z` nach `dev`: `VERSION` auf `X.Y.Z`, in `CHANGELOG.md` den Abschnitt
   `## [Unreleased]` zu `## [X.Y.Z]` machen und einen neuen leeren `## [Unreleased]` darüber anlegen.
3. PR `dev` → `main` (Merge-Commit, kein Squash).
4. Tag `vX.Y.Z` auf den Merge-Commit von `main` setzen und pushen (Cloud-Sitzungen dürfen keine
   Tags pushen; das macht eine Sitzung auf dem PC des Auftraggebers).
5. Der Workflow baut, signiert und legt das Release an.
