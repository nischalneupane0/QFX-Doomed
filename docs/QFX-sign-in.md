# QFX Android sign-in findings

Reviewed December 12, 2026 against com.exolutus.qfxcinemas 3.5.41 (162).
The inspection used the local ARM64 Flutter library and Android manifest.
No credentials, account records, or live sign-in requests were used.

| Evidence | What it establishes |
| --- | --- |
| `auth/login/login.dart`, `src/repo/auth.dart`, `src/service/auth/auth.dart` | The app includes its own login UI and authentication service code. |
| Password prompts and messages about codes sent by email or mobile, plus `send_otp_provider.dart` and `verify_otp_provider.dart` | The build contains password and OTP features. Strings alone cannot distinguish passwordless login from registration, recovery, and other checks. |
| `brij_session_token_guard.dart`, `brij_user_client.dart`, `user_token_interceptor.dart` | Brij appears involved in session handling. These names do not establish which service verifies credentials or whether a third-party SDK is available. |
| `auth/account/manager.dart` and `auth/account/model.dart` | There is separate account logic. Multiple simultaneous sessions were not verified. |

See the [compiled path inventory](review/analysis/dart-paths.tsv) and [manifest](review/analysis/manifest.txt). These are static observations, not a published interface.

## Website behavior checked on December 12, 2026

On the [official home page](https://www.qfxcinemas.com/), Sign In opens a dialog without changing the page URL. It shows Email and Password fields, a Sign In button, Forgot Password?, Login via OTP and a Sign Up tab. Choosing Login via OTP with both fields blank displays "This field is required" under Email. The check stopped at that point. It did not confirm code delivery, whether a password is required later, or how an authenticated session is issued.

Displaying that page would give the user a website session after successful authentication. The native Account panel would still need a supported way to obtain the user's identity and manage separate accounts.

## What QFX Doomed needs

Ask QFX whether an independent Android client can use its native authentication service or a partner SDK. Confirm the supported email/password and OTP flows, registration requirements for `local.cinema.lite`, profile retrieval, session renewal, multiple concurrent accounts and individual sign-out. A client ID and redirect URI are relevant only if required by the supported flow.

No public integration guide was located. The [Google Play listing](https://play.google.com/store/apps/details?id=com.exolutus.qfxcinemas) lists info@teamquest.com.np for app support. The [request](QFX-integration-request.txt) is a draft.
