# Actify Discord Rich Presence (Android)

This build includes the Discord Social SDK Android AAR supplied for this project and a JNI bridge that uses the SDK's unauthenticated Android RPC Rich Presence path (Social SDK 1.10+). It does not use the desktop IPC protocol and does not require OAuth for basic presence publishing. The existing OAuth account-linking feature remains separate.

## Discord Developer Portal checklist

1. Use the Discord application whose Application ID is configured for Actify.
2. Enable Discord Social SDK for that application and use the SDK package supplied for it.
3. Ensure Discord for Android is installed and signed in on the test device.
4. Configure the Application ID as the GitHub Actions secret `DISCORD_CLIENT_ID`.
5. Keep the app's user activity sharing/privacy settings enabled as desired.

## Build

The GitHub Actions workflow installs Android platform 35, build-tools 35.0.0, NDK 27.2.12479018 and CMake 3.22.1. Push to `main` or manually run `Build Actify Android APK`.

## Behavior and limitations

- When UDE records an active foreground app, Actify sends the app display name, broad category, and session start timestamp to Discord.
- Actify clears the presence when its own UI is foregrounded, the screen turns off, or the detection service stops.
- The integration does not infer in-app details such as a YouTube video title or Minecraft server.
- A successful native build does not prove Discord RPC works on every device. Test with Discord Android installed, signed in, and activity sharing enabled. Check Discord profile from a second account.
- The native SDK bridge reports status internally; it is not a guarantee that Discord accepted or displayed the update until verified on-device.

Official references:
- https://discord.com/developers/docs/discord-social-sdk/development-guides/setting-rich-presence
- https://discord.com/developers/docs/discord-social-sdk/core-concepts/mobile
