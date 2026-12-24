# Actify Discord OAuth2 setup (v1.0.1)

This release adds **Discord account linking only**. It does not publish Rich Presence yet.

## What was added

- Discord OAuth2 Authorization Code flow with PKCE (`S256`).
- Requests only the `identify` scope, so Actify can read the basic Discord profile.
- Uses the Android callback URI `actify://discord-callback`.
- Validates OAuth `state` and the Discord issuer when supplied.
- Exchanges the authorization code from native Kotlin code, not JavaScript/WebView.
- Stores the OAuth token bundle encrypted with an Android Keystore AES-GCM key.
- Adds Connect / Disconnect controls to the existing Profile and Settings pages.
- Disconnect attempts token revocation and always clears Actify's local token vault.
- No Discord client secret is embedded in the APK.

## Manual setup you must do once

1. Open the [Discord Developer Portal](https://discord.com/developers/applications).
2. Create a Discord application for Actify, or select your existing Actify application.
3. On **General Information**, copy the **Application ID**. This is the OAuth2 Client ID; it is not a bot token and not a client secret.
4. Open **OAuth2** and add this exact redirect URI:

   `actify://discord-callback`

5. Enable the application's **Public Client** option so the native PKCE client can exchange and refresh authorization codes without a client secret. Do not put a client secret in the Android project.
6. In the Android project, open `android/local.properties`. Keep any existing `sdk.dir=...` line and add:

   `DISCORD_CLIENT_ID=YOUR_REAL_APPLICATION_ID`

   Replace the value with the Application ID you copied. Do not add quotes. `local.properties` is local build configuration and should not be committed or shared.
7. Sync Gradle, build and install the app. Open Actify → Settings → Connected services → **Connect**.
8. Discord opens in the browser. Sign in if needed, review the requested `identify` access, and authorize Actify. Discord should return to Actify and show the connected Discord username.
9. Test **Disconnect** and then connect again. Also test cancellation and a denied authorization; these should leave Actify unlinked.

Only the Application ID is needed for this build. Do not send anyone your Discord password, bot token, client secret, access token, or refresh token.

## Build

From the `android/` directory:

- Windows: `gradlew.bat assembleDebug`
- macOS/Linux: `./gradlew assembleDebug`

The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk` after a successful build. Android Studio can also open the `android/` folder and run the `app` configuration.

## What OAuth does — and does not — do

OAuth account linking proves which Discord account authorized Actify and grants the `identify` scope. It does **not** itself set a user's Discord status, publish custom activities, or grant bot permissions. OAuth is intentionally kept separate from Rich Presence.

## Next phase: Discord Rich Presence (not included in this ZIP)

The current Discord developer documentation describes Rich Presence through Discord's Social SDK. Its Rich Presence RPC path is supported on desktop and on Android with Social SDK 1.10+; on Android, the Discord app must be installed and signed in, and Actify's Discord application must have a valid Application ID. This is a separate native integration, not a call to the desktop-only named-pipe RPC implementation and not an OAuth token trick.

When we implement that phase, the planned work is:

1. Add the currently supported Discord Social SDK Android package/version and its required native libraries to the Gradle project.
2. Initialize the SDK using the same Discord Application ID.
3. Implement an Android RPC connection lifecycle (connect, reconnect, disconnect, and clear activity).
4. Convert real UDE sessions into supported Rich Presence activity fields. Only send facts UDE actually knows; unknown server/video/game details must remain absent.
5. Check SDK connection errors and Discord client availability. Show `Unavailable` instead of pretending presence was published.
6. Test on a real Android device with Discord installed and signed in, then verify the activity on a second Discord account/device.

Some Discord OAuth scopes for local RPC, such as `rpc` and `rpc.activities.write`, are restricted to approved partners. The Android Social SDK's documented unauthenticated Rich Presence route is the path to evaluate for Actify; do not request restricted scopes unless Discord has approved the application.

## Verification status

JavaScript syntax and Android manifest XML were checked after the OAuth changes. This packaging environment does not have an Android SDK/Gradle installation available, so Kotlin compilation, APK generation, live Discord authorization, callback handling on a device, token revocation, and end-to-end OAuth testing are **not verified here**. Build and test on a physical Android device before treating this as release-ready.
