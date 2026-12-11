# Changelog

Format nach [Keep a Changelog](https://keepachangelog.com/de/1.1.0/), Versionen nach [SemVer](https://semver.org/lang/de/).
Das Release zum Tag `vX.Y.Z` übernimmt den Abschnitt `## [X.Y.Z]`.

## [Unreleased]

- Grundgerüst: Atrium lässt sich als Startbildschirm wählen, zeigt das Hintergrundbild und ein
  App-Menü mit Suche über alle Apps von Haupt- und Arbeitsprofil (Schritt 01).
- Symbole: Das App-Menü zeigt die Symbole aus dem Icon-Pack Whicons; Apps ohne Whicons-Symbol erscheinen
  weiß (einfarbige Ebene der App, sonst ihre Silhouette). Symbole laden im Hintergrund und werden
  zwischengespeichert, Kalendersymbole zeigen den heutigen Tag (Schritt 02).
