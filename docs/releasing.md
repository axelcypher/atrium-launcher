# Releases und Testbuilds

Die CI ist der Android-Standard der Gruppe (`axelcypher/ci-workflows/.github/workflows/android.yml@v1`),
aufgerufen aus `.github/workflows/ci.yml` mit `module: app` und den Prüfungen
`lint testDebugUnitTest :core:test`.

## Was wann läuft

| Ereignis | Ergebnis |
| --- | --- |
| PR nach `dev` oder `main` | Prüfungen und Debug-Build |
| Push auf `dev` | signierte APK und AAB als Artefakt des Laufs (14 Tage), kein Release |
| Push auf `main` | Prüfungen; ist `VERSION` neu (noch kein Tag `vX.Y.Z`), dazu signierte APK und AAB als GitHub-Release mit Tag `vX.Y.Z` auf diesem Commit (`release-on-main`) |
| Tag `vX.Y.Z` (nicht vorgesehen, nur falls doch jemand einen setzt) | Prüfungen und Release auf dem Tag wie früher |

## Versionen

- `VERSION` enthält `X.Y.Z`, die zuletzt veröffentlichte Version (vor dem ersten Release `0.0.0`).
- `versionCode` ist die Laufnummer von `ci.yml` (`CI_VERSION_CODE`, gesetzt vom Gruppen-Workflow),
  lokal 1. Sie steigt mit jedem Lauf, ein Release hat also immer einen höheren Code als die
  Testbuilds davor.
- Atrium zeigt „X.Y.Z (build N)“ mit N = `versionCode` im Startmenü. Testbuilds behalten die
  Version, ein Release hebt sie.
- Den Tag legt der Gruppen-Workflow mit dem Release an (`release-on-main: true` in `ci.yml`). Tags
  von Hand gibt es nicht: Cloud-Sitzungen können keine pushen, und ein Tag, den ein Workflow mit dem
  `GITHUB_TOKEN` anlegt, startet keinen weiteren Lauf. Läufe auf `main` werden nie abgebrochen
  (eigene Concurrency-Gruppe je Commit, `cancel-in-progress` nur außerhalb von `main`), sonst
  landete das Release auf dem nächsten Commit.
- Ein Build auf einem Tag bricht ab, wenn der Tag nicht `v` + `VERSION` ist (`build.gradle.kts`);
  das greift nur noch, falls doch jemand einen Tag setzt.

## Signatur

Der Gruppen-Workflow dekodiert `ANDROID_KEYSTORE_BASE64` nach `ANDROID_KEYSTORE_FILE` und reicht
Passwort und Alias als Umgebungsvariablen durch; `build.gradle.kts` baut daraus die
Release-Signatur. Ohne `ANDROID_KEYSTORE_FILE` bleibt der Release-Build unsigniert, mit
unvollständigen Variablen bricht er ab. Herkunft der Secrets: [secrets.md](secrets.md).

## Dateinamen und Auto-Update

`app/build.gradle.kts` setzt `base.archivesName` auf `atrium-<X.Y.Z>-<versionCode>`; die signierte Ausgabe heißt damit
`atrium-<X.Y.Z>-<versionCode>-release.apk` bzw. `.aab` (Debug `-debug.apk`, unsigniert `-release-unsigned.apk`). Das
Auto-Update nimmt nur die APK mit genau diesem Namen aus dem neuesten Release und vergleicht den Versionscode
([architecture.md](architecture.md), „Auto-Update“). Nach einem Release prüfen: Die APK hängt am Release, und das
Release ist keine Vorabversion. Ab dann bieten alle installierten Atrium-Versionen mit Auto-Update (alle nach 0.1.0) es
an.

## Ablauf eines Releases

1. Auf `dev` ist alles gemergt, was ins Release soll, und die CI ist grün.
2. PR `release/vX.Y.Z` nach `dev`: `VERSION` auf `X.Y.Z`, in `CHANGELOG.md` den Abschnitt
   `## [Unreleased]` zu `## [X.Y.Z] - JJJJ-MM-TT` machen und einen neuen leeren `## [Unreleased]` darüber anlegen.
   `CHANGELOG.md` ist auf Englisch nach [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/), unter einer
   Version nur `### Added`, `### Changed`, `### Deprecated`, `### Removed`, `### Fixed`, `### Security` (in dieser
   Reihenfolge, leere weglassen).
3. PR `dev` → `main` (Merge-Commit, kein Squash). Dazwischen nichts anderes nach `dev` mergen.
4. Der Lauf auf `main` baut, signiert und legt Tag `vX.Y.Z` und Release auf dem Merge-Commit an
   (Text aus dem Abschnitt `## [X.Y.Z]` in `CHANGELOG.md`, über den gemeinsamen Baustein `github-release` aus
   axelcypher/ci-workflows; fehlt der Abschnitt oder ist er leer, bricht der Lauf vor dem Veröffentlichen ab).
   Gibt es den Tag schon, entsteht kein neues Release (Hinweis im Log des Laufs).
