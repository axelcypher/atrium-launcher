# Review 23-termin-url, Versuch 1

- **Gegenstand:** Schritt `23-termin-url` („Termin mit URL öffnet die URL“), Commit `d38384b` (Diff gegen `07a69a7`),
  Branch `step-23`
- **Reviewer:** unabhängiger Review-Agent, Reasoning high
- **Datum:** 2026-12-12
- **Ergebnis:** **9.05 – bestanden** (Schwelle 7)

## Vorgehen

- Gelesen: `CLAUDE.md`, `docs/reviews/README.md`, `docs/steps/23-termin-url.md`, der ganze Diff (13 Dateien), dazu im
  Zusammenhang `CalendarReader.kt`, `MainActivity.startSafely`, `LauncherViewModel.readCalendar`, `HomeAgenda.EventRow`,
  `SlotDrag.openEvent`, die Abschnitte „Kalender“, „Berechtigungen“ und die Modultabelle in `docs/architecture.md`,
  „Annahmen“ in `docs/plan.md`.
- **Name der Extended Property gegen den Quelltext von bitfire geprüft** (Rohdateien von GitHub, dazu die verlinkte
  Seite per WebFetch):
  - ical4android `01bce4a`, `AndroidEvent.kt` Z. 112–116: `EXTNAME_URL = ContentResolver.CURSOR_ITEM_BASE_TYPE +
    "/vnd.ical4android.url"`, Kommentar „VEVENT URL is stored as an extended property with this NAME. The URL is directly
    put into VALUE.“ Geschrieben wird `url.toString()` eines `java.net.URI` (Z. 617–620).
  - synctools `cb4f75f`, `storage/calendar/EventsContract.kt` Z. 78–82: dieselbe Konstante, gleicher Kommentar.
  - synctools `main` (heute): unverändert in `EventsContract.kt` Z. 82; `mapping/calendar/builder/UrlBuilder.kt` schreibt
    jetzt `from.url?.value` (der Rohwert aus ical4j, auch für Ausnahmen einer Serie), `handler/UrlHandler.kt` liest
    die erste Zeile mit diesem Namen.
  - `CURSOR_ITEM_BASE_TYPE` ist `"vnd.android.cursor.item"`, der Name in Atrium
    (`vnd.android.cursor.item/vnd.ical4android.url`) stimmt also. Die Links in `docs/architecture.md` zeigen auf die
    richtigen Zeilen fester Commits.
  - ical4j (`Uris.decode` gibt den Wert unverändert zurück, `Uris.create` kodiert bei „relaxed parsing“ ungültige Werte
    nach): Die Werte in `VALUE` sind in der Regel gültige URIs; Atriums Prüfung ist trotzdem nötig, weil synctools heute
    den Rohwert ablegt.
- Gebaut und getestet (ohne Daemon, `-Xmx2g`): `:core:test --tests 'de.axelcypher.atrium.core.EventUrl*'` mit den
  eigenen Review-Tests (`EventUrlTest` 9/9, `EventUrlReviewTest` 9/9 grün), `:app:testDebugUnitTest --tests
  '*EventSelectionTest'` (9/9 grün), `:app:lintDebug` ohne Befund. Die Review-Tests lagen nur für den Lauf in
  `core/src/test` und sind wieder entfernt; sie stehen in `review-tests/EventUrlReviewTest.kt` (nicht committet).
- Nicht am Gerät geprüft (kein Gerät, kein ICSx5): ob die URL eines echten Abos ankommt und das Tippen den Browser
  öffnet.

## Kriterien und gewichtete Rechnung

| Kriterium | Gewicht | Note | Begründung |
|---|---|---|---|
| Korrektheit & Robustheit | 30 % | 9.0 | Eine Abfrage auf `ExtendedProperties`, Name als Platzhalter, IDs als Zahlen aus `Long` (keine Injektion möglich), IDs als Menge entdoppelt, erste gültige Zeile je Termin. Fehler der URL-Abfrage lassen die Termine ohne URL, `SecurityException` geht wie beim Lesen der Termine ans ViewModel. Schema klein geschrieben, damit `HTTPS://` einen Browser findet. Nur Hosts in ASCII-Form gelten (R1). |
| Feature-Vollständigkeit | 20 % | 9.5 | Alle Punkte der Schritt-Datei: Herkunft belegt, Lesen in einem Durchgang, Prüfung in `core`, `ACTION_VIEW` mit Meldung, „Link öffnen“ für Bedienungshilfen, Doku. Die Abfrage umfasst alle gelesenen statt nur die gezeigten Termine (R5, unkritisch). |
| Datenschutz & Sicherheit | 15 % | 9.5 | Nur `http`/`https` mit Host, kein `intent:`, `javascript:`, `file:`, `content:` (auch in Groß-/Kleinschreibung und mit Leerraum geprüft); `CATEGORY_BROWSABLE` beschränkt die Ziele auf Web-Links; Länge begrenzt; URL nur im Speicher, nie geloggt (Log nur Klassenname), nie selbst abgerufen; keine Links aus Beschreibung oder Ort (gelesen werden nur `EVENT_ID` und `VALUE`). |
| Testqualität & Abdeckung | 15 % | 8.5 | `EventUrlTest` deckt Schemata, fehlenden Host, kaputte Werte, Punycode, Länge und Leerraum gut ab; `urlSelection` und der Name sind getestet. Die Zuordnung in `CalendarReader.urls` (erste gültige, ungültige übersprungen, Fehler ohne URL) ist ungetestet (R2, wie 01 R7). |
| Codequalität & Architektur | 10 % | 9.0 | Prüfung als reine Funktion in `core`, Bedingung als reine Funktion neben `eventSelection`, kleine Änderung in `MainActivity` über das vorhandene `startSafely`; KDocs genau. |
| Dokumentation | 10 % | 8.5 | Abschnitt „Kalender“ ausführlich mit belegten Quellen, Datenschutz, Öffnen und Fehlerfall; Annahme in `docs/plan.md`, CHANGELOG. Es fehlen `EventUrl` in der Modultabelle (R3) und ein Prüfpunkt am Gerät (R4). |

Gewichtete Rechnung: 0.30 × 9.0 + 0.20 × 9.5 + 0.15 × 9.5 + 0.15 × 8.5 + 0.10 × 9.0 + 0.10 × 8.5
= 2.70 + 1.90 + 1.425 + 1.275 + 0.90 + 0.85 = **9.05**

## Status früherer Befunde

Erster Versuch dieses Schritts, keine früheren Befunde.

## Neue Befunde

| Kennung | Schweregrad | Ort | Befund |
|---|---|---|---|
| R1 | Niedrig | `core/src/main/kotlin/de/axelcypher/atrium/core/EventUrl.kt:36` | `java.net.URI` erkennt Hosts mit Nicht-ASCII-Zeichen (IDN, etwa `bäckerei.example.org`) und mit Unterstrich (`mein_host.example.org`) nicht als Host (`host == null`, Autorität nur „registry-based“). Solche URLs gelten als „keine URL“, das Tippen öffnet still den Termin. Da synctools heute den Rohwert ablegt und ical4j solche Werte annimmt, kann das bei echten Abos vorkommen (selten). Für Umlaute ist es in `docs/architecture.md:311` genannt, für den Unterstrich nicht. Möglich: Host per `IDN.toASCII` umwandeln oder bei `http`/`https` eine nicht leere Autorität ohne Leer- und Steuerzeichen genügen lassen; sonst beides als Grenze dokumentieren. |
| R2 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/calendar/CalendarReader.kt:87-112` | Die Zuordnung der Zeilen zu URLs (erste gültige je Termin, ungültige übersprungen, Abfragefehler ohne URL, `SecurityException` weitergereicht) ist nur am Code geprüft. Die Schleife ließe sich als reine Funktion über Paare `(eventId, value)` herausziehen und wie `urlSelection` in `app/src/test` testen. Sonst als offenen Punkt wie 01 R7 führen. |
| R3 | Niedrig | `docs/architecture.md:9` | Die Modultabelle nennt `EventUrl` in der Zeile `core` nicht (vgl. 14 R8, 20 R5). |
| R4 | Niedrig | `docs/architecture.md:298-313` | Kein Prüfpunkt am Gerät, obwohl das Zusammenspiel mit ICSx5 nur dort zu sehen ist (Abo mit `URL`, Tippen öffnet den Browser, „Link öffnen“ in TalkBack, Termin ohne URL öffnet die Kalender-App). Hinweis für den Prüfpunkt: Ältere Versionen von ical4android legen bei geänderten Einzelterminen einer Serie (Ausnahmen) keine URL ab (`AndroidEvent.kt` Z. 626–686 schreibt dort nur Erinnerungen und Teilnehmer); erst synctools schreibt sie je Ausnahme. Mit einer älteren App öffnen solche Termine also den Termin. |
| R5 | Niedrig | `app/src/main/kotlin/de/axelcypher/atrium/calendar/CalendarReader.kt:77` | Die Abfrage umfasst alle gelesenen Instanzen (Zeitraum bis 31 Tage plus je ein Tag Rand), nicht nur die gezeigten (höchstens 20), wie es die Schritt-Datei formuliert. Das ist praktisch unkritisch: Selbst Tausende IDs liegen weit unter den Grenzen von SQLite und Binder, und es bleibt eine Abfrage. „Die erste gültige“ Zeile hängt ohne `ORDER BY` von der Reihenfolge der Datenbank ab; bitfire schreibt nur eine Zeile je Termin. Für Klarheit die Grenze und die Reihenfolge (`ExtendedProperties._ID`) in Doku bzw. Abfrage festhalten. |

Keine Befunde mit Funktions- oder Sicherheitsrisiko.

## Was für 8.5 fehlt

Keine Punkte offen (Note 9.05). Für eine höhere Note: R1 (IDN- und Unterstrich-Hosts umwandeln oder als Grenze
dokumentieren), R2 (Zuordnung als reine Funktion mit Tests), R3 und R4 (Modultabelle, Prüfpunkt am Gerät), R5
(Reihenfolge festlegen, Grenze nennen).
