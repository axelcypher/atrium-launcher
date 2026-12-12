# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). The section of a version is the text of its GitHub release.

## [Unreleased]

## [0.4.0] - 2026-12-12

### Changed

- **Design “Latinum Glas” (step 24):** Atrium now uses the same compact sizes as all Latinum apps, white is the only
  accent, and red is used only for deleting, uninstalling and errors. The home screen is smaller (dock icons 40, quick
  launch slots 26, time and calendar more compact). The menus show a line icon in front of every entry, and all dialogs
  have been redesigned (main button white, “Abbrechen” (Cancel) as text). The settings and the other pages sit under a
  dense dark veil over the blurred wallpaper and so stay easy to read on bright wallpapers as well. New app icon.

## [0.3.1] - 2026-12-12

### Fixed

- **Music card in the rail (4c):** now appears in every area above its name, not only in the first one.

## [0.3.0] - 2026-12-12

### Added

- **Events with a URL (step 23):** If an event in the calendar lists has a URL (the `URL` field from the ICS file, for
  example in calendars synced by ICSx5 or DAVx⁵), tapping it opens the URL in the browser or the matching app;
  otherwise it opens the event as before. Only `http` and `https` addresses count; links from the description or the
  location play no role. TalkBack then says “Link öffnen” (Open link). Atrium never fetches the URL itself and does not
  store it.
- **Folders (step 18, as in Nova):** Apps can be collected in folders in the app drawer and on the home screen. In an
  app's popup, “In Ordner …” (Into folder …) puts it into an existing or a new folder; on the home screen a folder is
  also created by holding an app over another one for a moment and then releasing it, and an app released on a folder
  goes into it. A folder shows its first four apps small in a 2×2 grid; tapping opens it as a panel with its name.
  Inside, tapping starts the app, a long press opens its popup with “Aus Ordner entfernen” (Remove from folder), and
  dragging reorders or takes the app out. A long press on a folder offers “Umbenennen …” (Rename …) and “Auflösen”
  (Ungroup). In the app drawer a folder sits alphabetically among the apps of its area; search finds the apps inside it
  like all others, and the folder shows dots when one of its apps has some. Folders are part of the backup; existing
  setups stay unchanged.
- **Blur without system blur (step 21):** Where the device does not blur the wallpaper itself (for example One UI, or
  in power saving mode), the settings now show under “Unschärfe” (Blur) what to do, plus “Hintergrundbild wählen …”
  (Choose wallpaper …). Atrium sets the image chosen there (Photo Picker, no permission) as the home screen wallpaper
  (new normal permission `SET_WALLPAPER`) and blurs a small copy of it itself: behind the app drawer, “Versteckte
  Apps” (Hidden apps), settings and “App wählen …” (Choose app …) it then appears blurred as with system blur. Until
  an image is chosen, Atrium dims by at least 75 %. If the wallpaper is later set another way (also by another app
  while Atrium is visible), the copy no longer applies. The chosen image is part of neither Atrium's backup nor the
  system backup.
- **Lucide icons (step 22):** The icon picker for areas and custom app icons has the new tab “Lucide” with about 2,200
  general line icons (for example for “Shopping”, “ÖPNV” (public transport) or “Travel”) that ship with Atrium, even
  without Whicons. Search finds them by name and by English keywords (“train”, “cart”). A chosen icon appears in white
  wherever the area or app appears and is included in the backup. The settings have “Lizenzen” (Licenses) at the end
  with the license text of Lucide (ISC). This makes the app about 0.2 MB larger.
- **Shortcuts on the home screen (step 17, as in Nova):** “Add to home screen” in another app (for example Chrome,
  Contacts, Maps) lets you choose a slot; the hint shows the shortcut's icon and name. Tapping a slot places it, Back
  declines. Shortcuts from an app's popup can also be dragged onto a slot after a long press (for TalkBack: “Auf die
  Startseite” (To home screen)). On the home screen a shortcut shows its white icon; tapping starts it, a long press
  opens a popup with “Vom Platz entfernen” (Remove from slot), and dragging moves it like an app. This only works while
  Atrium is the default home screen; a removed or disabled shortcut leaves its slot looking empty. Slots are now stored
  in a new format; the existing layout is taken over unchanged.
- **Backup (step 13, as in Nova):** The settings have the section “Sicherung” (Backup) at the end. “Sichern …” (Back
  up …) saves the whole setup as a file wherever the user wants (suggested name `atrium-JJJJ-MM-TT.json`): areas and
  hidden apps, home screen slots, custom names and icons, layout and background of the app drawer, calendar options and
  gestures. “Wiederherstellen …” (Restore …) first shows a short overview (date, contents) and then replaces the current
  setup, immediately and without a restart. Foreign, too large or newer files are rejected with a clear message,
  unreadable parts are skipped; calendars only apply if they exist on the device. Custom names and icons of apps that
  are not installed yet are kept until the app is there. The file contains only references and names, no events or
  notifications; Atrium sends nothing to the network, and the system backup stays off.
- **Gestures (step 19, as in Nova):** Swiping down on the home screen opens the notifications, double-tapping an empty
  spot locks the screen. Both can be turned off in the settings in the new section “Gesten” (Gestures) (default on);
  it also shows whether the accessibility service “Atrium-Gesten” is on, with a jump to the system's accessibility
  settings. Locking only works through this accessibility service; it reads no content and can only do these two
  things. The notifications also open without it (new permission `EXPAND_STATUS_BAR`). If it is missing, a hint with a
  jump to the setting appears instead of nothing happening. Tapping slots, the clock and events still works immediately.

### Changed

- **Blur without system blur (step 21):** The settings page now always has an almost opaque dark background and is
  easy to read on bright wallpapers as well.
- **Long press on apps (step 16):** In the app drawer (all layouts and search results) and on the home screen, a long
  press opens a popup right at the app instead of the small menu. At the top are up to four shortcuts of the app (for
  example “New message”, selected as in Launcher3, only when Atrium is the default home screen), below them “App-Info”
  (App info), “Bereich …” (Area …), “Verstecken” (Hide), the new “Auf die Startseite” (To home screen) and
  “Deinstallieren” (Uninstall) (system dialog, also in the work profile; not for system apps without an update; this
  needs the permission `REQUEST_DELETE_PACKAGES`). “Auf die Startseite” lets you choose a slot (all slots highlighted,
  hint “Platz wählen” (Choose slot), Back cancels); likewise the app can be dragged straight onto a slot after the long
  press, and an occupied slot is replaced. On the home screen, a slot's popup shows the shortcuts, “App-Info”, “Vom
  Platz entfernen” (Remove from slot; previously “Leeren” (Clear)) and “Deinstallieren”; dragging works as before, only
  the popup appears first. For TalkBack the popup is a separate pane with the app's name. While dragging, the hidden
  app drawer accepts no further touch; rotating or the keyboard closes an open popup.

## [0.2.0] - 2026-12-12

### Added

- **Auto-update:** At startup, at most every 6 hours, Atrium checks the releases on GitHub, downloads a newer one,
  checks size, checksum, package, version and signature, and installs it as soon as the home screen is not visible. If
  this needs the “Install unknown apps” permission or a confirmation, the home menu shows “Update auf X.Y.Z
  installieren” (Install update to X.Y.Z). For this Atrium now has the internet permission, used only for the releases
  on GitHub (step 11). The APK in the release is named `atrium-X.Y.Z-N-release.apk`.
- **Manage areas (step 14):** The settings have, under “App-Menü” (App drawer), the section “Bereiche” (Areas) with all
  areas in their order, including “Geschäftlich” (Work). A long press on a row's handle and dragging reorders (the page
  scrolls along at the edge); the order applies immediately in all layouts. Tapping an area opens a menu with
  “Umbenennen …” (Rename …), “Symbol …” (Icon …), “Symbol entfernen” (Remove icon) and “Löschen” (Delete) (with a
  confirmation; the apps go to “Apps”); “Apps” and “Geschäftlich” can be renamed and moved, but not deleted. Below is
  “Neuer Bereich …” (New area …). The same menu opens in the app drawer on a long press on an area's header
  (accordion) or its button (rail), there with “Nach vorn” (Move forward) and “Nach hinten” (Move back). An area can
  carry an icon: a drawing from Whicons (grid with search by name) or an app's icon; it replaces the abbreviation in
  the header and the rail. If it is missing (pack or app gone), the abbreviation is shown again. “Geschäftlich” is now
  saved as well (default still last); old area files are read unchanged. No custom area carries the name
  “Geschäftlich”, even if the work profile's area has been renamed. Accessibility: “Nach oben verschieben” (Move up)
  and “Nach unten verschieben” (Move down) instead of dragging.
- **Custom name and custom icon per app (step 20, as in Nova):** The menu after a long press on an app has
  “Umbenennen …” (Rename …) (dialog with the original name as a hint and “Zurücksetzen” (Reset); at most 50
  characters, empty resets) and “Symbol ändern …” (Change icon …) (the areas' icon picker with “Originalsymbol”
  (Original icon) as the first choice, plus drawings from Whicons or another app's icon). Both apply immediately in all
  layouts, in search and on the home screen and survive restarts; A–Z and the letter bar sort by the custom name, and
  search also finds the original name. If the chosen icon is missing (pack or app gone), the app shows its normal icon.
  Entries of uninstalled apps disappear by themselves, but not when a profile is briefly missing or during an update.
- **Settings:** “Einstellungen” (Settings) in the home menu opens a page of its own in place of “Layout des App-Menüs”
  (App drawer layout). It holds the four app drawer layouts and the calendar options: which calendars the lists show
  (default as in the calendar app), how many days ahead (1–31, default 7) and how many events per list (0–10, default 3
  and 5; 0 hides a list). Every change applies immediately and survives restarts; only calendar IDs and numbers are
  stored (step 08). Calendars without a name are called “(Ohne Namen)” (Unnamed); if the list of calendars cannot be
  read, a hint appears instead of an empty list.

### Changed

- **App drawer “Leiste rechts” (Rail on the right):** Only the rail is on the right; the heading and the app rows are
  left-aligned with the icon on the left, as in “Leiste links” (Rail on the left) (previously the whole layout was
  mirrored).
- **Home screen refinements (step 12):** The calendar lists sit at the bottom and end 16 dp above the dock. The dock
  icons are larger (44 dp in 60 dp buttons) and stay sharp because all icons are now loaded at 48 dp. A long press on
  an app on the home screen lifts it; dragged onto another slot it moves there or swaps with the app there, also
  between the dock and the quick launch slots (accessibility: “Nach vorn verschieben” (Move forward) and “Nach hinten
  verschieben” (Move back)). Without dragging, the slot's menu opens as before, now on release. Tapping the clock opens
  the alarms of the clock app; for this Atrium needs the permission `SET_ALARM`. While an app is being dragged, nothing
  else opens a menu or starts an app, not even a second finger; after release it is at its new slot immediately,
  without briefly jumping back.
- **App drawer background (step 15):** Behind the app drawer, “Versteckte Apps” (Hidden apps), settings and “App
  wählen …” (Choose app …), the wallpaper and the home screen (clock, date, calendar, quick launch slots, dock) are now
  blurred and covered with a dark grey layer, by default like the pulled-down notification shade of One UI (blur
  48 dp, layer `#383838` at 55 %; previously black at 55 % without blur, and the home screen showed through sharply).
  Blur (0–64 dp, at most 150 px) and dimming (0–90 %) can be changed in the settings under “App-Menü” (App drawer),
  and “Standard” (Default) resets both; changes take effect immediately and survive restarts. The blur fades in and out
  with the menu. If the device currently shows no blur between windows (power saving mode, accessibility settings or
  not supported), the wallpaper stays sharp, the home screen is still blurred, and the settings say so.

### Fixed

- **Settings:** On closing, the calendars no longer disappear before the end of the animation.

## [0.1.0] - 2026-12-12

First release (steps 01–07).

### Added

- **Foundation:** Atrium can be chosen as the home screen, shows the wallpaper and an app drawer with search across all
  apps of the main and work profile (step 01).
- **Icons:** The app drawer shows the icons from the icon pack Whicons; apps without a Whicons icon appear in white
  (the app's monochrome layer, otherwise its silhouette). Icons load in the background and are cached, and calendar
  icons show today's date (step 02).
- **Areas and hidden apps:** The app drawer groups the apps into areas with headings; “Apps” is the default, and the
  work profile appears as “Geschäftlich” (Work) (dimmed when paused). A long press assigns an app to an area, creates a
  new one or hides it; “Versteckte Apps” (Hidden apps) in the home menu shows them again. From Android 15 on, clone
  profiles are shown with the label “Klon” (Clone) and private profiles are left out. Everything stays stored in
  `areas.json` on the device (step 03).
- **App drawer layouts:** “Layout des App-Menüs” (App drawer layout) in the home menu chooses between accordion (areas
  that expand and collapse, with a grid), A–Z (sections per initial letter with a letter bar) and the rail of areas on
  the left or right (search field at the bottom). The choice applies immediately and survives restarts; the default is
  the accordion. With search text, all layouts show the same result list (step 04).
- **Home screen:** Top right shows weekday, day and month, below them the time vertically in Hiragana; top left three
  quick launch slots, at the bottom a dock with two rows of five apps. A long press on a slot chooses an app (list with
  search), shows the app info or clears the slot; the choice survives restarts. Clock, date and the day in calendar
  icons also change while the home screen is visible. The handle at the bottom is gone; swiping up opens the app drawer
  everywhere (step 05).
- **Calendar lists:** Below the time are the events from the device's visible calendars for today and the next 6 days,
  at the top up to 3 all-day events, below them up to 5 with a time; cancelled and declined events are left out, ended
  ones disappear on the minute, and changes in the calendar appear without a restart. Tapping opens the event in the
  calendar app. Atrium only reads the calendar (`READ_CALENDAR`, requested only after tapping “Kalender freigeben”
  (Allow calendar)) and stores none of it (step 06).
- **Notification dots and music card:** Apps with notifications carry a white dot on their icon, in the app drawer (all
  layouts and search results) and on the home screen. The app drawer shows a music card with cover, title, artist and
  app; the button toggles play and pause, tapping opens the app. Both need notification access, which the user grants
  in the settings via “Benachrichtigungen freigeben” (Allow notifications) in the home menu; Atrium keeps only what it
  shows in memory and stores, logs and sends nothing (step 07).
