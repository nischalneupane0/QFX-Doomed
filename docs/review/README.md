# QFX Cinemas Android build 162

The installed app is `com.exolutus.qfxcinemas` version 3.5.41. It targets Android API 36 and requires API 24 or later. The [package inventory](analysis/files.csv) covers the base APK and the ARM64, English and xxhdpi splits copied via ADB. Android SDK apksigner verified all four with the same signer certificate SHA-256 digest, `4aa32fd3bb82bbd3ead9ee80f79f43dbe0fa61e53ac91e836dabc21130f94e2c`. This confirms consistency across the set. No external reference certificate was checked.

## How the client is organized

[MainActivity](analysis/MainActivity.txt) extends FlutterFragmentActivity. The ARM64 split contains the Flutter engine and a 13,304,752-byte compiled Dart library, libapp.so. The base APK has three DEX files and Flutter assets. The [306 QFX paths](analysis/qfx-files.txt) are strings retained by the compiler. They reveal the project structure but do not contain Dart method bodies.

The [package index](analysis/packages.tsv) includes Flutter Riverpod, Dio, brij_apis, WebView packages and sqflite. The names suggest state management, HTTP requests, a separate Brij integration, embedded web content and local storage. The index cannot distinguish direct from transitive dependencies.

## Likely booking flow

The order below is inferred from file names. The app was not run through a transaction. Paths are relative to the qfx_cinemas Dart package.

| Stage | UI evidence | Related logic or data |
| --- | --- | --- |
| Choose location or cinema | src/app/branches/location_screen.dart | src/app/cinema/controller.dart |
| Browse and filter shows | src/app/home/filter.dart | src/repo/home.dart and src/app/home/providers/quick_booking_provider.dart |
| Choose a screening | src/app/movie_details/widget/movie_timings.dart | src/app/movie_details/controller.dart |
| Select seats and reserve | src/app/seat_layout/seat_layout.dart | src/di/reservation/booking.dart and src/repo/reservation.dart |
| Order refreshments | src/app/fnb/food_and_beverages_booking.dart | src/app/fnb/reservation_controller.dart and src/repo/fnb.dart |
| Choose payment and see outcome | src/app/checkout/payment_options.dart, success_payment.dart and fail_payment.dart | src/repo/payment.dart and src/app/checkout/connect_ips_webview.dart |
| View a ticket | booking_flow/ticket/ticket.dart | auth/history/manager.dart and src/data/ticket.dart |

There is also a separate src/app/fnb_booking directory with its own confirmation and payment screens. The paths alone cannot establish when each food ordering flow is available.

## Android integration

The Android activity registers a Flutter method channel named `method_channel/twa`. Its `openTWA` handler builds an intent for the Android Browser Helper launcher with the URL `https://skillclash.com`. The [manifest](analysis/manifest.txt) also names that host. None of those three strings appeared as plain ASCII in libapp.so. Whether the Flutter UI calls this handler remains unknown. No URL was opened.

## Reproduce the inventory

Run `python inspect_qfx.py` from this folder with the four original APKs in apk/. The script uses Python 3 and Android SDK Build Tools 36.0.0 on Windows. It reads local files only. [Dart references](analysis/dart-paths.tsv) list the first byte offset of each matched package URI in the uncompressed library. [File hashes](analysis/SHA256SUMS.txt) identify the input APKs. Signature verification was a separate manual check.

This review did not access private phone storage, account records, network traffic or backend services. The extracted files cannot recreate a buildable Flutter project.
