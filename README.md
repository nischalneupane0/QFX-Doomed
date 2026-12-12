# QFX Doomed 4.10

An unofficial, themed Android window for the QFX Cinemas website. Requires Android 9 or newer and an updated Android System WebView. The package is local.cinema.lite.

## Using the app

Open a numbered account to go directly to the official QFX homepage in that session. Posters, movie pages, showtimes and account details are served by QFX. Tap the site’s profile icon to access your account. The QFX Doomed logo returns to the homepage, Reload refreshes the current page, and Switch returns to the account chooser.

Sign in and Add another account open separate website sessions. Choose a city if QFX asks. If the session expires, use the website’s sign-in option. Up to three sessions use separate Android WebView storage directories. Numbers refer to sessions and do not guarantee an active login. Anyone with access to the unlocked app can open these sessions. Sign out through the QFX menu before reusing a slot for someone else.

The cinema, date, language and time controls use the Doomed theme. The seat map opens fitted to the screen. Pinch with two fingers or tap + or − to zoom up to 4×. Drag with one finger to pan and tap Fit to see the full layout again. The QFX page controls seat selection, pricing and availability.

The app hides the rotating homepage banner and stops its autoplay. It applies a local dark and amber stylesheet to the official website. Website changes can affect the appearance. Top-level navigation is restricted to HTTPS on www.qfxcinemas.com. External providers and payment redirects may be unavailable. The app does not copy account credentials or run a separate movie catalog.

## Building

Run python build.py with Android Studio's bundled JDK and Kotlin compiler, Android SDK platform 36 and build tools 36.0.0. The active sources are AccountLauncher.kt and Account.kt. Older native listing and booking sources remain outside the build. Keep local-test.p12 private and reuse it for updates. Install with adb install -r QFXDoomed.apk.

## Background

- [Sign-in research](docs/QFX-sign-in.md)
- [Original Android package review](docs/review/README.md)
