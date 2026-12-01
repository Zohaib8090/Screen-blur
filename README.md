# Screen Blur (Android)

Software "privacy screen" for phones without one. Blurs chosen messages (or the whole screen) in chosen apps so
people beside you can't read them; **tap a blurred area to peek** for a few seconds, then it re-blurs.

## How it works
- `PrivacyService` (Accessibility Service) finds on-screen text blocks and draws overlay patches over them
  (real background blur on Android 12+, dark frosted fallback elsewhere).
- Modes: blur all text blocks, only ones matching your keywords/contact names, or the whole screen.
- Quick Settings tile toggles it instantly. Nothing is stored or sent; all processing is on-device.

## Build
Open in Android Studio (or `gradle assembleDebug`), install, open the app, enable the accessibility service, flip the switch.
Note: apps that set `FLAG_SECURE`/hide their view tree (some banking apps) expose no text, so only Full-screen mode works there.
