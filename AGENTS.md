# Agent Guide

## What This Is

Ephemeral Android browser. Single WebView, single activity, Jetpack Compose UI, dark theme only. All browsing data is destroyed on app background/close. HTTPS-only, no permissions granted, no downloads, no file uploads.

## Architecture

```
MainActivity (lifecycle owner, FLAG_SECURE, session cleanup)
  └── BrowserScreen composable (URL bar, nav buttons, WebView via AndroidView)
        ├── WebViewClient (HTTPS enforcement, ad blocking, SSL rejection)
        ├── WebChromeClient (popup blocking, permission denial, fullscreen video)
        └── AdBlocker (domain blocklist + subdomain prefix heuristics)
```

Single-activity, no ViewModel, no navigation library, no data layer. The WebView is the state -- it dies with the session.

## Key Files

| File | Purpose |
|------|---------|
| `app/src/main/java/com/jaywaa/simplebrowser/MainActivity.kt` | Activity lifecycle, FLAG_SECURE, intent handling, session wipe in onStop/onDestroy |
| `app/src/main/java/com/jaywaa/simplebrowser/ui/BrowserScreen.kt` | All UI and WebView configuration in one composable |
| `app/src/main/java/com/jaywaa/simplebrowser/ui/AdBlocker.kt` | Ad domain set + subdomain prefix heuristics |
| `app/src/main/java/com/jaywaa/simplebrowser/ui/theme/` | Dark-only Material 3 color scheme and theme |
| `app/src/main/AndroidManifest.xml` | INTERNET permission, HTTPS enforcement, backup disabled, browser intent filters |
| `app/src/main/res/xml/network_security_config.xml` | Cleartext traffic denied |
| `features.json` | Feature backlog with status tracking |

## Conventions

- **Kotlin only**, no Java files
- **Compose for UI**, `AndroidView` for the WebView -- no XML layouts
- **No comments** explaining what code does -- only non-obvious intent or constraints
- **Dark theme only** -- no light scheme, no dynamic color
- **Security by default** -- deny permissions, block non-HTTPS, reject bad certs
- **Ephemeral** -- never persist user data across sessions. No SharedPreferences, no Room, no files

## Feature Tracking

Open features are tracked in `features.json` at the project root. Each entry has `id`, `title`, `status`, `priority`, `scope`, and `description`. Update `status` to `"in_progress"` when starting work and `"completed"` when done.

## Build

```
./gradlew assembleDebug
```

Min SDK 24, target SDK 36, Gradle 9.2.1, AGP 9.0.1, Kotlin 2.0.21, Compose BOM 2024.09.00.
