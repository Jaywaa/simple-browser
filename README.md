# Simple Browser

A minimal, ephemeral Android browser. Get in, browse, get out -- nothing is saved.

## What It Does

- Single-session browsing with a clean WebView
- Cookies and DOM storage work during the active session (logins function normally)
- All data destroyed on app background, minimize, or close: cookies, cache, history, storage
- HTTPS-only traffic, mixed content blocked
- Built-in ad blocking via domain blocklist and subdomain heuristics
- Fullscreen video support
- Default browser capable (handles http/https intents)

## What It Doesn't Do

- No tabs, no bookmarks, no history
- No downloads, no file uploads
- No camera, microphone, or location access
- No password saving or autofill
- No screenshots or task-switcher previews (FLAG_SECURE)
- No external intent handling (tel:, mailto:, intent://)

## Building

```
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Requirements

- Android Studio or Gradle 9.2.1+
- JDK 11+
- Android SDK 36

## Stack

| Component | Version |
|-----------|---------|
| Kotlin | 2.0.21 |
| Compose BOM | 2024.09.00 |
| Material 3 | via BOM |
| AGP | 9.0.1 |
| Min SDK | 24 (Android 7.0) |
| Target SDK | 36 |

## Project Structure

```
app/src/main/
├── java/com/jaywaa/simplebrowser/
│   ├── MainActivity.kt          # Lifecycle, security, intent handling
│   └── ui/
│       ├── BrowserScreen.kt     # URL bar, nav, WebView, fullscreen
│       ├── AdBlocker.kt         # Domain blocklist + heuristics
│       └── theme/               # Dark-only Material 3 theme
├── res/
│   ├── xml/
│   │   ├── network_security_config.xml
│   │   ├── backup_rules.xml
│   │   └── data_extraction_rules.xml
│   └── values/
│       └── strings.xml
└── AndroidManifest.xml
```

## License

TBD
