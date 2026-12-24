# Actify 1.0.4

## Visual refresh
- Reworked dashboard surfaces into layered glass cards with softer highlights and deeper backgrounds.
- Enlarged app identity tiles and added rounded-square outlines for app icons.
- Rebuilt the bottom navigation as an iOS-inspired floating glass dock with larger iconography and a distinct active state.
- Standardized screen and control transitions to short fades; disabled bounce, spring, float, and scale effects.

## Accurate insights
- Removed seeded demo apps, sessions, totals, category values, and chart data from the initial dashboard render.
- Empty activity now displays a clear no-data state instead of placeholder usage values.
- App totals and category breakdowns are calculated from native recorded sessions.
- Rolling 24-hour durations are clipped to the actual reporting window and current time.
- Hourly chart bars are calculated from session overlap with each clock hour.
- Native Android launcher icons are used for detected apps and their session rows.

## Build
- Source package only. Build the Android APK with the included Gradle wrapper / GitHub Actions workflow.
