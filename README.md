# Workout Journal

A native, offline-first Android app for following a weekly home workout plan, timing sets, recording repetitions and dumbbell loads, adapting routine intensity over time, and reviewing session history.

Built for personal installation on Android 17 (API 37) with Kotlin, Jetpack Compose, Material 3, and Room.

## Features

- **Weekly plan & home routine catalog**: Ships with 6 routines (18 exercises) built around home equipment — dumbbells, push-up handles, chest expander band, ankle weights, and an exercise mat. Defaults to Monday / Wednesday / Friday on a 2-week alternating cycle and adapts deterministically to any 1–7 training days per week.
- **Set timing & dumbbell weight tracking**: Times each set and total session duration using a monotonic clock so active workouts survive backgrounding, rotation, and app restarts. Confirms repetitions per set (with `0` reps recorded as a skipped set) and supports optional per-set dumbbell loads in `kg` (recorded per dumbbell for two-dumbbell exercises, with same-exercise pre-fill).
- **Adaptive intensity**: Offers an optional 5-face post-workout intensity rating (*Very easy* to *Exhausting*) after completed and partial sessions. Ratings gradually adjust a single app-wide Intensity Level (`1`–`7`, default `4`) that scales prescribed sets (`2`–`4`) and target repetitions (`-2`, base, `+2`) across all routines while keeping active and past sessions frozen to the targets they started with. The level can also be adjusted or reset manually in Settings.
- **History & progress charts**: Stores completed and partial sessions locally on device with per-set timings, average time per repetition, recorded dumbbell loads, performed targets, and intensity ratings, plus per-routine duration and repetition charts and confirmed session deletion.
- **Offline illustrated exercise guides**: Every exercise includes step-by-step setup and execution illustrations accessible from routine overviews and active workouts, alongside external YouTube technique links.
- **Customizable daily reminders**: Sends local Android notifications (default `08:00`) listing pending routines for the current week, suppresses delivery once the week's plan is complete, and supports adding or removing any number of reminder times in Settings.
- **English & Spanish localization**: Switchable in Settings at any time with immediate updates across all screens, exercise guides, dates, and reminders.

## Routine Catalog

Base prescription is 3 sets per exercise at default Intensity Level 4 (Standard):

| Routine | Exercises | Equipment |
| --- | --- | --- |
| **Full body strength** | Goblet squat, Dumbbell floor press, Glute bridge | Dumbbells, exercise mat |
| **Upper body push & pull** | Push-up on handles, Chest expander pull-apart, Bent-over dumbbell row | Push-up handles, chest expander band, dumbbells |
| **Lower body & core** | Dumbbell Romanian deadlift, Ankle-weight donkey kick, Dead bug | Dumbbells, ankle weights, exercise mat |
| **Full body stability** | Dumbbell reverse lunge, Dumbbell overhead press, Bird dog | Dumbbells, exercise mat |
| **Upper body shoulders & arms** | Diamond push-up on handles, Chest expander bicep curl, Dumbbell lateral raise | Push-up handles, chest expander band, dumbbells |
| **Glutes, legs & core** | Dumbbell sumo squat, Ankle-weight side-lying leg lift, Bicycle crunch | Dumbbell, ankle weights, exercise mat |

## Tech Stack & Requirements

- **Platform**: Android 17 (`compileSdk = 37`, `minSdk = 37`, `targetSdk = 37`, `buildToolsVersion = "37.0.0"`)
- **Language & Build**: Kotlin, Gradle wrapper, JDK 17
- **UI**: Jetpack Compose + Material 3
- **Persistence**: Room (`room-runtime` + KSP with exported schemas and explicit migrations), `kotlinx.serialization` JSON converters, and `SharedPreferences` for app settings
- **Testing**: JUnit 4 JVM unit tests covering domain timing, weekly planning, dumbbell weight tracking, intensity adaptation, settings, reminders, exercise guides, and routine statistics

## Building & Testing

Ensure `ANDROID_HOME` (or `local.properties` `sdk.dir`) points to an Android SDK with API 37 installed, then run:

```bash
# Build the debug APK
./gradlew assembleDebug

# Run the JVM unit test suite
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk` and can be installed on a connected device via:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Project Structure & Documentation

- `app/src/main/java/com/ablanco/workoutjournal/` — Single-package Android app organized by domain, state/persistence, Compose UI, and Android platform layers (see [ARCHITECTURE.md](ARCHITECTURE.md) for the full file map).
- `app/src/test/java/com/ablanco/workoutjournal/` — JVM unit tests independent of Android UI rendering.
- `app/schemas/` — Exported Room database schemas.
- [ARCHITECTURE.md](ARCHITECTURE.md) — Technical architecture, state management, persistence, subsystems, and testing strategy.
- [DESIGN.md](DESIGN.md) — Product behavior and feature specification.
- [GLOSSARY.md](GLOSSARY.md) — Domain terminology used across the app and codebase.
- [docs/adr/0001-credit-workouts-to-the-plan-where-they-start.md](docs/adr/0001-credit-workouts-to-the-plan-where-they-start.md) — Architecture Decision Record for weekly completion attribution.
- [AGENTS.md](AGENTS.md) — Development and verification conventions for contributors and coding agents.

## License

Released under the [MIT License](LICENSE).
