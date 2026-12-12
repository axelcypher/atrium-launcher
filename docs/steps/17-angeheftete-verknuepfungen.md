# 17 – Verknüpfungen auf der Startseite

Status: bestanden (8.3)
Abhängig von: 16 (Popup mit Verknüpfungen, Platz wählen)
Komplexität: komplex

## Ziel

Wie in Nova sollen Verknüpfungen auf der Startseite liegen können: solche, die eine andere App anheftet („Zum
Startbildschirm hinzufügen“ in Chrome, Kontakte, Maps), und Verknüpfungen aus dem Popup einer App (Schritt 16). Dafür
kann ein Platz der Startseite künftig mehr als eine App tragen; Ordner (Schritt 18) bauen darauf auf.

## Kontext (nur diese Dateien lesen)

- `CLAUDE.md`, `docs/plan.md`, `docs/design.md` (Startseite, Popup einer App, Platz wählen)
- `docs/architecture.md`: Abschnitte „Startseite“, „Apps“, „Popup einer App“, „Symbole“, „Berechtigungen“
- `core/src/main/kotlin/de/axelcypher/atrium/core/HomeSlots.kt`, `HomeDrag.kt`, `AppDrag.kt`, `PendingPlace.kt`,
  `ShortcutOrder.kt` und ihre Tests
- `app/src/main/kotlin/de/axelcypher/atrium/settings/HomeStore.kt`, `apps/AppShortcuts.kt`, `icons/AppIcons.kt`
- `ui/HomeScreen.kt`, `ui/SlotDrag.kt`, `ui/AppPopup.kt`, `ui/LauncherScreen.kt`, `LauncherViewModel.kt`,
  `MainActivity.kt`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`

## Umfang

1. **Modell in `core`:** Ein Platz trägt ein `HomeItem` statt nur eines `AppKey`: `App(AppKey)` oder
   `Shortcut(paket, id, profil)`; versiegelt und so gebaut, dass Schritt 18 `Folder` ergänzt. `set`, `clear`, `move`,
   `resolve` und Ablegen (`placed`) gelten für alle Arten; was gerade fehlt (App deinstalliert, Verknüpfung entfernt
   oder deaktiviert), zeigt der Platz leer wie bisher bei Apps. Tests.
2. **Speichern:** `HomeStore` liest alte Daten (nur Apps) unverändert und schreibt das neue Format mit Version;
   kaputte Einträge kosten nur ihren Platz. Gespeichert werden nur Paket, ID und Profil, nie Name oder Symbol der
   Verknüpfung (oft persönliche Namen wie Kontakte).
3. **Anheften durch andere Apps:** eine Activity für `android.content.pm.action.CONFIRM_PIN_SHORTCUT`
   (`LauncherApps.getPinItemRequest`, nur `REQUEST_TYPE_SHORTCUT`; Widgets gehören nicht dazu). Sie zeigt die
   Startseite im Modus „Platz wählen“ aus Schritt 16 mit Symbol und Name der Verknüpfung; Tippen auf einen Platz nimmt an
   (`accept()`) und legt sie dort ab, Zurück lehnt ab. Ist Atrium nicht Standard-Startbildschirm, kommt die Anfrage
   nicht an (Android-Verhalten, in der Doku vermerken).
4. **Aus dem Popup:** Langes Drücken auf eine Verknüpfungszeile im Popup und Ziehen legt sie auf einen Platz (wie
   Apps in Schritt 16), dazu für Bedienungshilfen die Aktion „Auf die Startseite“ an der Zeile (Platz wählen). Atrium
   heftet sie dabei selbst an (`LauncherApps.pinShortcuts`, bestehende angeheftete IDs des Pakets bleiben erhalten).
5. **Auf der Startseite:** Verknüpfung mit ihrem Symbol (weiß nach „Symbole“, Stufen 2–3) und kurzem Namen; Tippen
   startet sie (`startShortcut` mit Lage), langes Drücken öffnet ein Popup mit „Vom Platz entfernen“ (heftet ab, wenn
   keine andere Stelle sie mehr nutzt) und geht beim Weiterziehen ins Ziehen über wie bei Apps.
6. **Doku:** `docs/architecture.md` (Startseite, Speicherformat, Berechtigungen/Activity), `docs/design.md`,
   `docs/plan.md` (Status), CHANGELOG (*Unreleased*).

Nicht dazu: Ordner (Schritt 18), Widgets anderer Apps, Verknüpfungen im App-Menü.

## Akzeptanzkriterien

- „Zum Startbildschirm hinzufügen“ in einer anderen App führt zu „Platz wählen“; Annehmen legt die Verknüpfung ab,
  Zurück lehnt ab. Verknüpfungen aus dem Popup lassen sich per Ziehen und per Bedienungshilfe ablegen.
- Verknüpfungen starten von der Startseite, lassen sich verschieben und entfernen; alte Startseiten-Daten lesen sich
  unverändert.
- Tests in `core` für Modell, Speicherformat (alt und neu, kaputt) und Ablegen.
- `./gradlew lint testDebugUnitTest :core:test :app:assembleDebug` grün
- Code-Doku in `docs/` aktualisiert

## Nach dem Review (12.12.2026)

Bericht: [docs/reviews/17-angeheftete-verknuepfungen-attempt-1.md](../reviews/17-angeheftete-verknuepfungen-attempt-1.md)
(8.3, bestanden nach der Schwelle 7). Behoben:

- R1: Gefälschte Anfragen lassen Atrium nicht mehr abstürzen und täuschen nichts vor. `PinShortcutActivity` legt die
  Anfrage im Prozess ab (`core.Handoff`) und reicht nur eine zufällige Marke weiter; `MainActivity` übergeht Intents ohne
  passende Marke. Die Verknüpfung der Anfrage wird einmal im `try` gelesen, `itemOf`, `labelOf`, `userOf` und
  `shortcutOf` fangen jede `RuntimeException`. Abgelegt wird nur, was das System nach dem Annehmen als angeheftet meldet,
  mit Name und Symbol vom System. Doku („Startseite“, „Berechtigungen“) und Manifest-Kommentar richtiggestellt; Tests in
  `core` (`HandoffTest`).
- R2: Annehmen und Nachlesen laufen auf `pinWork`, nacheinander mit dem An- und Abheften.
- R3: Der fehlende sichtbare Name steht als Frage an den Auftraggeber unter „Offene Punkte“ in `docs/plan.md`.
- R4 teilweise: Die Mischregel des Lesens ist `ShortcutPins.readGroup`/`merge` in `core` mit Tests (`ShortcutPinsTest`),
  der Übergang alt/neu von `HomeStore` ist in `app/src/test` getestet (`HomeStoreCodecTest`). `place`, `pinLater`,
  `unpinLater`, `acceptLater` und `startPinRequest` brauchen Android und bleiben ohne Tests (wie 01 R7).
- R5: `ShortcutPins` steht in einer eigenen Datei.
