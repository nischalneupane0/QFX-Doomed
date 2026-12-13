# QFX Doomed 4.25

Reopen the same account before the countdown ends to find an unpaid hold. If Android closed the checkout window, tapping Checkout asks QFX to reopen the booking. Automatic continuation requires a matching show, price and active timer. Closing the app does not extend the hold. The app never saves or resubmits an eSewa payment form.

An unofficial, themed Android window for the QFX Cinemas website. Requires Android 9 or newer and an updated Android System WebView. The package is local.cinema.lite.

## Using the app

Open an account to see Now Showing. My Reservations follows Coming Soon and lists unpaid seat holds recorded on this phone for that account. Posters, movie pages, showtimes and account details are served by QFX. Tap the site’s profile icon to access your account. The QFX Doomed logo returns to Now Showing, Reload refreshes the current page, and Switch returns to the account chooser.

Sign in and Add another account open separate website sessions. Choose a city if QFX asks. If the session expires, use the website’s sign-in option. Up to ten sessions use separate Android WebView storage directories. The chooser stores each display name locally once QFX shows it. If you see a numbered label, open your QFX profile and tap Switch. Numbers refer to sessions and do not guarantee an active login. Anyone with access to the unlocked app can open these sessions. Sign out through the QFX menu before reusing a slot for someone else.

The cinema, date, language and time controls use the Doomed theme. The seat map opens fitted to the screen. Pinch with two fingers or tap + or − to zoom up to 4×. Drag with one finger to pan and tap Fit to see the full layout again. The QFX page controls seat selection, pricing and availability.

The standard booking popup hides the QR reminder and preselects the [QFX terms and conditions](https://www.qfxcinemas.com/tnc) for all accounts. Tap Confirm yourself to proceed. Check for a QR code with ticket details to verify the booking.

After you confirm seat types, the app skips an empty food order, confirms valid prefilled QFX contact details and opens eSewa once for that checkout. This shortcut expires after 90 seconds. If details are missing, verification is required or eSewa is unavailable, use the controls shown by QFX. Review the amount and approve payment yourself on epay.esewa.com.np. If interrupted, check your QFX bookings and eSewa history before trying again.

The app hides the rotating homepage banner and stops its autoplay. It applies a local dark and amber stylesheet to the official website. Website changes can affect the appearance. Top-level navigation allows HTTPS on www.qfxcinemas.com, website-api.qfxcinemas.com and epay.esewa.com.np. On eSewa, Show links restores registration and password recovery links. The app does not copy account credentials or run a separate movie catalog.

## My Profile

My Profile displays saved account details as read-only text. Empty fields stay hidden. My Tickets opens booking history, and Back to Home returns to Now Showing.

Back from checkout opens My Reservations directly. Each account shows its saved seats, movie, poster, showtime, cinema and amount when available. The timer uses the last QFX countdown. Checkout returns to the open eSewa portal or continues from the active QFX payment step. Release reservation asks for confirmation before using an available QFX release control. If no control is available, the app closes checkout and shows the hold until expiry. Only QFX can confirm when the seats become available. Check My Tickets before retrying a payment.

My Tickets groups the current account's QFX tickets by Upcoming, Past and Refunded. Each card shows the movie, cinema, show day and time, booking ID and amount paid. Posters and seat labels load from the matching QFX ticket as you scroll. Tap View ticket for the original ticket and QR code. If the ticket is unavailable, the app keeps the history information visible.

## Removing an account

Tap the trash icon to the right of an account and choose Remove account. Cancel keeps it unchanged. Removal clears that slot’s local sign-in, name, browser storage and locally saved eSewa details. It leaves your QFX account and tickets intact. Adding an account later reuses the first free slot with fresh storage.

## eSewa number

On the official eSewa checkout page, tap Save eSewa ID and save your mobile number once for the selected account. The number is encrypted locally with Android Keystore. Anyone with access to the unlocked account can see the number at checkout. Use Change eSewa ID to update it or choose Forget to stop future autofill for that slot. The app fills only an empty, recognized eSewa ID field. The app leaves mPIN, password and verification fields for you to complete and never submits the eSewa form.

The old vault is no longer available in the app. Existing encrypted vault records remain on the device until you remove the corresponding account or clear the app data. No credentials are migrated.

## Building

Run python build.py with Android Studio's bundled JDK and Kotlin compiler, Android SDK platform 36 and build tools 36.0.0. The active sources are AccountLauncher.kt, Account.kt, and PaymentNumber.kt. Older native listing and booking sources remain outside the build. Keep local-test.p12 private and reuse it for updates. Install with adb install -r QFXDoomed.apk.

## Background

- [Sign-in research](docs/QFX-sign-in.md)
- [Original Android package review](docs/review/README.md)
