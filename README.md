# Actify 1.0.1 — Android application source

Actify 1.0.1 carries forward the supplied beta 1.2.3 dashboard as its WebView UI and adds a native Kotlin Android application layer for local app-usage detection and session history.

## Project layout

- `android/` — Android Studio / Gradle project.
- `android/app/src/main/assets/www/` — the supplied Actify HTML, CSS, JavaScript and brand asset files. The dashboard styling and page structure are retained.
- `android/app/src/main/java/com/actify/app/` — native host activity and JavaScript bridge.
- `.../data/` — Room database and DataStore preferences.
- `.../ude/` — UDE modules: `AppObserver`, `PackageResolver`, `AppClassifier`, `SessionManager`, `ActivityAnalyzer`, `PresenceBuilder`, and `DetectionCoordinator`, plus the foreground detection service and boot receiver.

## Build

1. Install Android Studio (current stable) with Android SDK Platform 35 and Android Build Tools (the app targets API 34).
2. Open the `android/` directory in Android Studio.
3. Allow Gradle sync to download the declared dependencies.
4. Select the `app` run configuration and build/run on an Android device (API 26+).

The source uses Gradle Kotlin DSL, Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Room 2.6.1 and DataStore 1.1.2. From the `android/` directory you can run `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`); the included bootstrap script downloads Gradle 8.9 on first use. This packaging environment did not have an Android SDK, so an APK could not be generated or device-tested here.

## First launch / enabling detection

1. Open Actify and enter the dashboard.
2. Grant Android's **Usage access** permission to Actify in the system settings page that opens.
3. Return to Actify. The app starts its user-visible detection foreground service.
4. Keep the system notification enabled if you want the service to remain visible while it runs.

Actify reads Android `UsageEvents` only after the user grants Usage Access. It identifies packages, resolves their installed-app label/icon, classifies them heuristically, and records app sessions in the local Room database. The service polls the event stream every 10 seconds, closes a session on a foreground app switch or screen-off event, and prunes records older than 24 hours. The dashboard refreshes its native snapshot every 15 seconds.

`QUERY_ALL_PACKAGES` is declared because app discovery is the core user-facing function. Any Google Play distribution must complete the applicable package-visibility declaration and policy review. Android/OEM background restrictions can still stop or delay detection; no Android app can guarantee uninterrupted tracking on every device.

## What works in this source

- Existing welcome page, dashboard sections, navigation dock, profile editor and visual styling are retained from the supplied prototype.
- Native Usage Access onboarding through Android settings.
- Foreground package observation using UsageStatsManager events (no screen scraping or message-content collection).
- Package-name resolution to installed application label and icon.
- Heuristic categories, including unknown/unlisted apps falling back to `Other`.
- Room-backed session persistence, app-switch session boundaries, 24-hour rolling history, screen-off session close, and boot restart attempt when permission remains granted.
- Native dashboard data feed for app library, current activity, recent history, usage totals and category/hour insights.
- Local profile storage, persistent motion preference, activity-data export to `Downloads/Actify` on Android 10+, and local activity-data deletion.

## Explicitly not included in v1

- Discord Rich Presence publishing and app-specific presence details. Discord OAuth2 account linking with PKCE is included in v1.0.1; follow `DISCORD_SETUP.md` to register the app and set the Application ID. Rich Presence remains a separate next phase.
- App-specific detail providers (Minecraft server, exact YouTube video, Spotify track, chess match). UDE reports only what Android provides; it never invents those details.
- Cloud sync, remote accounts, analytics, or a privacy-policy website.

## Discord OAuth setup

See [`DISCORD_SETUP.md`](DISCORD_SETUP.md) for the required Discord Developer Portal setup, redirect URI, local Application ID configuration, connect/disconnect test steps, and the separate Rich Presence implementation plan.

## Verification status

Static JavaScript syntax (`node --check`) and Android manifest XML parsing passed after the OAuth changes. A Gradle task check was attempted, but this environment could not resolve `services.gradle.org`, so Gradle could not be downloaded. No Android SDK/Gradle installation was available in the packaging environment, so Kotlin compilation, APK generation, runtime permission flow, OEM background behavior, battery use and actual device detection remain **unverified**. Build and test on a physical Android device before treating this as a release build.

## Privacy

Usage data and profile data are stored locally. The user can revoke Usage Access from Android settings and delete recorded activity from Actify Settings. The app does not read notifications, messages, screen contents, passwords or private conversations. Usage Access is sensitive and must remain explicitly user-granted.


Discord Android Rich Presence integration details: see `DISCORD_RPC_SETUP.md`.

## v1.0.5 platform presence
Open **Settings → Default gaming platform** and choose PlayStation, Xbox, Nintendo, PC, Android, iOS, Steam Deck, or Medal. The preference is persisted with Android DataStore. When the foreground app is classified as Games, Discord Rich Presence uses `Playing on <platform>` as its details line; other categories retain their own details. Android package icons are used for detected apps, with category classification based on package identity before display-name heuristics.

Flaticon attribution: the generic handheld gaming icon is credited in Settings to Kalashnyk on Flaticon. Verify the current Flaticon license and attribution terms before redistribution.
