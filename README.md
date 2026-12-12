# QFX Doomed

A local, unofficial Kotlin app for browsing QFX films and cinema schedules. The Android package is `local.cinema.lite`. It requests Internet access only.

Search the Showing, Coming soon and Saved tabs by title, language, genre or cast. Tap a current film to choose a screening. Open **About this movie** for the plot, credits and trailer. Upcoming films show their release information. Your watchlist is stored locally.

The app uses the public catalog, cinema directory and weekly schedule from [QFX Cinemas](https://www.qfxcinemas.com/). Posters load from QFX image hosts. The optional trailer button opens the YouTube Android app. Schedules are cached in memory for two minutes. Refresh reloads the catalog and clears the schedule cache. Changes to QFX's public data format can affect this app.

## Showtimes and seats

The map measures the displayed seat centers, row labels and price sections from QFX in one coordinate system. Fit and zoom scale the entire plan uniformly, preserving aisle widths and the alignment of partial rows. The app keeps its native colors and selection controls.

Open a current movie. Choose a city, date, cinema, language and time. The whole seat map fits on screen initially. Pinch or use **+** and **−** to zoom up to 4×. Drag to move around the map and tap **Fit** to see all rows again. Tap a teal chair to preview a selection in amber. Zooming keeps your selections. Changing screenings clears them. The displayed price and seat status reflect the public page when it loaded. Availability can change.

The booking controls and chair grid are native Kotlin views. A separate Android process uses the system WebView to render the public QFX booking page behind the native interface. It reads the visible filters, showtime labels, price bands, row cells and color legend. No seats are clicked on the QFX site. Unsupported icons are treated as unknown. The page structure may change, and some venues or screenings may have no chart available. If loading fails, try **Weekly schedule**.

The booking reader remembers the last confirmed city. A movie's initial showtimes can appear from a two-minute local cache while QFX confirms the date, cinema, language and time. A selection made during this check is applied only if the options still match. Returning from a screening can redisplay showtimes for 90 seconds while the reader rechecks them. Reopening the same screening can show a gray, nonselectable layout for up to 90 seconds from the previous check. The app requests fresh availability before enabling seat selection. The weekly schedule uses a separate cache.

## QFX accounts

The native Account panel shows sign-in status and opens locally saved films. This version has no QFX sign-in integration. It cannot read the official app’s account, use a previous website session, reserve seats, process payments or issue tickets. The public booking reader is separate from Account.

## Build

The original logo is in `branding/QFX_Doomed_Refined_Dark.svg`. The generated Android vectors are included in `res`. Run `node branding/convert.mjs` from the repository root to regenerate them from this SVG.

Run `python build.py` from the repository root on Windows. The build script uses Android SDK platform 36, Build Tools 36.0.0 and the JDK and Kotlin compiler bundled with Android Studio. Keep the local test signing file private and retain it for updates. Use `adb install -r QFXDoomed.apk` to update the separate app.

## Downloads and documentation

[Download the Android build](https://github.com/nischalneupane0/QFX-Doomed/releases/latest) from the private releases page. Check the SHA-256 digest before installing. This is a locally signed, unofficial build.

- [Android package analysis and inventory](docs/review/README.md)
- [Offline inventory script](docs/review/inspect_qfx.py)
- [Draft request for QFX account integration](docs/QFX-integration-request.txt)

The reference APKs, signing key, temporary test builds and private device captures are excluded.
