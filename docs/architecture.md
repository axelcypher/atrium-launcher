# Architektur

Atrium ist eine einzige Android-App mit einer Activity. Alles, was sich ohne Gerät prüfen lässt,
liegt im Modul `core` (reines Kotlin, JVM-Tests); `app` verbindet es mit Android und zeichnet die
Oberfläche mit Jetpack Compose.

| Modul | Paket | Inhalt |
| --- | --- | --- |
| `core` | `de.axelcypher.atrium.core` | `AppKey`, `AppEntry` (App ohne Android-Typen), `AppSearch` (Sortierung und Suche), `Monogram` (Kürzel) |
| `app` | `de.axelcypher.atrium` | `MainActivity`, `LauncherViewModel`, `apps.InstalledApps`, `ui.*` |

## Startbildschirm

- `MainActivity` trägt die Kategorien HOME und DEFAULT (wählbar als Startbildschirm) und LAUNCHER
  (aus einem anderen Launcher startbar). `singleTask`, `stateNotNeeded`, `clearTaskOnLaunch` wie bei
  anderen Launchern. Das Fenster ist durchsichtig und zeigt das Hintergrundbild des Systems
  (`Theme.Atrium`, `windowShowWallpaper`).
- Zurück auf dem leeren Startbildschirm tut nichts (eigener Callback am Dispatcher); offene Menüs
  schließen über `BackHandler` in `LauncherScreen`, die Vorrang haben.
- Die Home-Taste bei schon sichtbarem Atrium kommt als `onNewIntent` mit Kategorie HOME an und
  schließt alle Menüs (`LauncherViewModel.goHome`).
- Zustand (App-Liste, Suchtext, offene Menüs) liegt im `LauncherViewModel`, die Oberfläche bekommt
  ihn als `LauncherState` und meldet alles über `LauncherActions` zurück.

## Apps

- `InstalledApps` liest über `LauncherApps.getActivityList` die startbaren Activities aller Profile
  (`LauncherApps.profiles`: Hauptprofil, Arbeitsprofil). Atrium selbst fehlt in der Liste.
- Schlüssel einer App ist `AppKey(paket, klasse, profilnummer)`; die Profilnummer ist die
  Seriennummer aus `UserManager.getSerialNumberForUser` und bleibt über Neustarts gleich. Textform
  `paket/klasse#nummer` für spätere Einstellungen (versteckte Apps, Bereiche).
- Gestartet wird über `LauncherApps.startMainActivity` (auch für das Arbeitsprofil), die App-Info
  über `startAppDetailsActivity`. Lehnt das System ab (App weg, Arbeitsprofil pausiert), zeigt Atrium
  eine kurze Meldung.
- Neu geladen wird beim Start, bei jeder Meldung von `LauncherApps.Callback` (installiert, entfernt,
  geändert, verfügbar, nicht verfügbar) und in `onStart`, wenn sich die Gerätesprache seit dem
  letzten Laden geändert hat. Das Laden läuft im Hintergrund; viele Meldungen kurz hintereinander
  ergeben höchstens einen weiteren Ladevorgang (Kanal mit `CONFLATED`).
- Paket-Sichtbarkeit: `<queries>` mit `MAIN`/`LAUNCHER` im Manifest, keine `QUERY_ALL_PACKAGES`.

## Suche

`AppSearch.normalize` macht aus Name und Suchtext eine Vergleichsform: klein, ohne Akzente und
Umlautpunkte (Unicode NFD ohne Kombinationszeichen), `ß` → `ss`, alle Zeichen außer Buchstaben und
Ziffern → ein Leerzeichen. Treffer werden in vier Stufen gereiht, innerhalb einer Stufe
alphabetisch:

1. Der Name beginnt mit der Suche („spo“ → „Spotify“).
2. Ein Wort im Namen beginnt mit der Suche („han“ → „Google Hangouts“).
3. Die Anfangsbuchstaben der Wörter beginnen mit der Suche („ha“ → „Home Assistant“).
4. Die Suche steckt im Namen, Leerzeichen nicht mitgezählt („homeass“).

Sortiert wird mit `java.text.Collator` in der Gerätesprache (Stärke SECONDARY: „Ärzte“ steht
neben „Amazon“); bei gleichem Namen erst das Hauptprofil.

## Berechtigungen

Bisher keine. Spätere Schritte brauchen `READ_CALENDAR` (06) und den Benachrichtigungs-Zugriff (07);
Internet ist nicht vorgesehen.
