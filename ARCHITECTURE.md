# Workout Journal Architecture

This document describes the technical structure of Workout Journal: how code is organized, how state and persistence work, and where boundaries sit between pure domain logic, Compose UI, and Android platform services.

For product behavior see [DESIGN.md](DESIGN.md); for domain terminology see [GLOSSARY.md](GLOSSARY.md).

## Architectural Overview

Workout Journal is a single-module, single-package (`com.ablanco.workoutjournal`), offline-first Android app built with Kotlin, Jetpack Compose (Material 3), and Room. It intentionally avoids heavyweight DI frameworks and navigation libraries in favor of direct constructor injection, a single `ViewModel` state holder, and pure-Kotlin domain functions.

```mermaid
flowchart TD
    subgraph UI["Compose UI & Custom Art"]
        Main["MainActivity & Navigation Shell"]
        Screens["WeeklyPlan · WorkoutScreen · History · SettingsScreen"]
        Overlays["ExerciseGuideScreen · IntensityRatingScreen"]
        Art["EquipmentArt · ExerciseGuideArt · IntensityUi · RoutineProgressChart"]
    end

    subgraph State["Application State"]
        VM["JournalViewModel + SavedStateHandle"]
        App["JournalApp (lazy singletons)"]
    end

    subgraph Domain["Pure-Kotlin Domain Logic (JVM-tested)"]
        Workout["Workout (Catalog · Weekly Plan · Session Timing · Weights)"]
        Intensity["Intensity (Levels 1–7 · Rating Adjustment · Previews)"]
        Stats["RoutineStats (Chart Series · Axis Scale · Hit Testing)"]
        Guides["ExerciseGuide / ExerciseGuideEs"]
        ReminderLogic["DailyReminder (Slot Planning · Deduplication)"]
        SettingsModel["AppSettings (Codecs · Defaults · SettingsStore)"]
    end

    subgraph Platform["Persistence & Android Platform"]
        Room["JournalDatabase (Room v3 · SessionDao · JSON Converters)"]
        Prefs["SharedPrefsSettingsStore (app_settings)"]
        ReminderAndroid["AndroidDailyReminder · DailyReminderReceiver (AlarmManager · NotificationManager)"]
    end

    Main --> Screens
    Main --> Overlays
    Screens --> Art
    Overlays --> Art
    Main --> VM
    Screens --> VM
    Overlays --> VM
    App --> VM
    VM --> Workout
    VM --> Intensity
    VM --> SettingsModel
    Screens --> Stats
    Screens --> Guides
    VM --> Room
    VM --> Prefs
    VM -. "onSettingsChanged" .-> ReminderAndroid
    ReminderAndroid --> ReminderLogic
    ReminderAndroid --> Room
    ReminderAndroid --> Prefs
```

### Core Design Principles

1. **UI-independent domain logic**: Timing, weekly schedule generation, weekly credit, dumbbell weight parsing, intensity adaptation, chart geometry, settings serialization, and reminder scheduling are pure Kotlin with injected clocks/time zones and zero Android UI dependencies.
2. **Single source of truth for sessions**: Active and finished sessions live in one Room table (`sessions`). Weekly completion credit is derived from saved sessions rather than stored separately, eliminating state drift.
3. **Immutable snapshots per session**: Starting a workout snapshots the adapted `Routine` (exercises, sets, and target reps) into the `WorkoutSession` row so future catalog updates or `IntensityLevel` changes never rewrite active or historical workouts.
4. **Offline-first & lifecycle-safe**: All data stays on device. Elapsed durations use a monotonic clock, active sessions persist on every transition, and overlay state survives configuration changes and process death via `SavedStateHandle`.

## File & Layer Map

All application code lives under `app/src/main/java/com/ablanco/workoutjournal/`:

| Layer | Files | Responsibility |
| --- | --- | --- |
| **Domain** | `Workout.kt` | Routine catalog (6 routines / 18 exercises), deterministic multi-week plan generation, weekly completion credit, `WorkoutSession` / `LoggedSet` / `SetTimer` state transitions, dumbbell load classification & weight parsing |
| | `Intensity.kt` | `IntensityRating` (5 levels), `IntensityLevel` (`1..7`), ±1 clamped adjustment, routine adaptation, catalog-derived prescription previews |
| | `RoutineStats.kt` | Completed-session series extraction, nice duration axis scaling, normalized/pixel projection, nearest-point tap resolution |
| | `DailyReminder.kt` | Pure reminder scheduling, pending-routine selection, and per-slot/per-day deduplication |
| | `AppSettings.kt` | `AppLanguage`, `ReminderTime`, `AppSettings`, `SettingsStore` interface, `SharedPrefsSettingsStore` & `InMemorySettingsStore`, string codecs |
| | `ExerciseGuide.kt`, `ExerciseGuideEs.kt` | Offline EN/ES step-by-step instructions, form cues, and external YouTube technique links for all 18 exercises |
| **State & Storage** | `JournalDatabase.kt` | Room v3 `JournalDatabase`, `SessionDao`, `SessionConverters` (`kotlinx.serialization` JSON), `MIGRATION_1_2`, `MIGRATION_2_3` |
| | `JournalViewModel.kt` | `JournalApp` composition root, `Screen` enum, `JournalViewModel` state mutations, serialized storage operations, `SavedStateHandle` overlay persistence |
| **UI & Localization** | `MainActivity.kt` | Edge-to-edge activity host, Material 3 theme tokens, `LocalAppStrings`, bottom bar, `BackHandler` precedence, `rememberSaveableStateHolder`, notification permission flow |
| | `WeeklyPlan.kt` | Today's scheduled workout / rest-day card, active-session banner, Monday–Sunday expandable overview |
| | `WorkoutScreen.kt` | Live set/session timers, rep & optional dumbbell weight confirmation (`SetConfirmationDraft`), logged sets list, early-end flow |
| | `IntensityUi.kt` | Post-workout 5-face rating screen (`IntensityRatingScreen`), custom `Canvas` faces (`IntensityFaceIcon`), history rating pill (`IntensityRatingBadge`) |
| | `History.kt` | History tab, session cards, `SessionDetails`, `SetList` (reps, duration, average time/rep, dumbbell load, performed targets), confirmed deletion |
| | `RoutineProgressChart.kt` | Routine filter chips and custom Compose `Canvas` duration + total-reps chart |
| | `SettingsScreen.kt` | Language, training days (1–7), Intensity Level selector/reset, reminder time picker list, notification permission prompt |
| | `ExerciseGuideScreen.kt`, `EquipmentArt.kt`, `ExerciseGuideArt.kt` | Guide screen and custom Compose `Canvas` illustrations for equipment and exercise movements |
| | `AppStrings.kt` | `AppStrings` interface, `EnglishStrings`, `SpanishStrings`, locale-aware date/duration/weight formatting |
| **Android Platform** | `AndroidDailyReminder.kt` | `DailyReminders` facade, `DailyReminderReceiver` (`BroadcastReceiver`), `AlarmManager` scheduling, `NotificationManager` channel & posting, `SharedPrefsReminderStore` |

## State Management & Navigation

### Composition Root (`JournalApp`)
`JournalApp` lazily creates the process-wide Room `JournalDatabase` (`journal.db` with `MIGRATION_1_2` and `MIGRATION_2_3`), `SharedPrefsSettingsStore`, and a `SupervisorJob() + Dispatchers.IO` `applicationScope` used by background reminder syncs. On startup it ensures the notification channel matches the persisted language.

### `JournalViewModel`
`JournalViewModel` exposes Compose `mutableStateOf` properties (`active`, `history`, `screen`, `selected`, `guide`, `pendingRatingSession`, `settings`, `loaded`, `busy`, `error`) and accepts injectable `SessionDao`, `SavedStateHandle`, `CoroutineScope`, `now`, `zone`, `SettingsStore`, and `onSettingsChanged` parameters so unit tests instantiate it directly without Robolectric or Android runtime dependencies.

- **Serialized storage mutations**: `runOperation` gates concurrent DB writes with `busy` so rapid taps cannot race. Errors set `error = true` and surface a retry/dismiss dialog without corrupting in-memory state.
- **Settings side effects**: `JournalViewModel.Factory` wires `onSettingsChanged` to update the notification channel when `language` changes and force-reschedule alarms when `reminderTimes` changes.
- **Process-death restoration**: Open overlay state (`GUIDE_STATE_KEY` for `ExerciseGuideScreen` and `PENDING_RATING_SESSION_KEY` for `IntensityRatingScreen`) is stored in `SavedStateHandle`. On reload, if an active session exists the app returns to `Screen.Workout`; otherwise if a pending unrated session exists it restores `selected` and `Screen.Details` beneath the rating overlay.

### Navigation Shell (`MainActivity`)
Navigation is state-driven over `enum class Screen { Plan, Workout, History, Details, Settings }` inside `MainActivity`:

- Top-level tabs (`Plan`, `History`, `Settings`) show the Material 3 `NavigationBar` and preserve scroll/UI state via `rememberSaveableStateHolder`.
- `Workout` and `Details` hide the bottom bar.
- `ExerciseGuideScreen` and `IntensityRatingScreen` render as full-screen overlays on top of the current `Screen` (with `guide` taking precedence over `pendingRating`).
- `BackHandler` unwinds in strict priority order: close guide → skip pending rating → return from `Details` to `History` → return to `Plan`.
- Language changes re-provide `LocalAppStrings` at the root `CompositionLocalProvider`, updating every screen immediately without recreating the activity.

## Data Model, Clocks & Persistence

### Dual Clock Model (`Moment`)
Session and set timing use two distinct clocks captured together in `Moment(wallMillis, elapsedMillis)`:
- **Monotonic clock (`SystemClock.elapsedRealtime()`)**: Used for set elapsed duration and total session duration so wall-clock adjustments or time-zone changes cannot produce negative or skewed durations.
- **Wall clock (`System.currentTimeMillis()`) + local `ZoneId`**: Used for human-readable history timestamps and Monday-anchored weekly scheduling.

### Room Database (`JournalDatabase`, v3)
A single `sessions` entity (`WorkoutSession`) stores both the active workout (`duration == null`) and completed/partial history (`duration != null`):

- **JSON columns via `SessionConverters`**:
  - `routine`: Full `Routine` snapshot (adapted sets & target reps frozen at session start).
  - `sets`: `List<LoggedSet>` including optional `weightKg: Double? = null` (defaulting to `null` so legacy JSON rows decode without a schema migration).
  - `timer`: Current `SetTimer` state (`Idle`, `Running`, `Confirming`) so an active set survives backgrounding and app restarts within the same device boot.
- **Explicit migrations & exported schemas**:
  - `v1 → v2` (`MIGRATION_1_2`): Added nullable `plannedDay TEXT` to disambiguate multiple occurrences of the same routine in one week (e.g., 7-day schedules).
  - `v2 → v3` (`MIGRATION_2_3`): Added nullable `intensityRating TEXT` for post-workout ratings.
  - Room KSP exports schema snapshots to `app/schemas/com.ablanco.workoutjournal.JournalDatabase/{1,2,3}.json`.
- **Concurrency & idempotency invariants**:
  - `SessionDao.save(previous, next)` runs inside `@Transaction` and checks `active() == previous` before inserting or updating, preventing duplicate active sessions or stale updates.
  - `SessionDao.recordIntensityRating(id, rating)` executes `UPDATE sessions SET intensityRating = :rating WHERE id = :id AND duration IS NOT NULL AND intensityRating IS NULL`. `JournalViewModel.rateSession` only steps `IntensityLevel` when `updated > 0`, making double-stepping impossible.
  - `SessionDao.deleteHistorySession(id)` guards `duration IS NOT NULL` so an active session cannot be deleted from history.

### Settings Storage (`SharedPrefsSettingsStore`)
User preferences (`language`, `trainingDays`, `reminderTimes`, `intensityLevel`) are persisted in private `SharedPreferences` (`app_settings`), decoupled from Room database migrations and routine catalog updates. Legacy `reminder_hours` entries migrate transparently to `reminder_times` on read/save.

## Key Subsystems

### Weekly Planning & Completion Credit
- `generateWeeklyPlans(trainingDays)` generates a repeating cycle of `lcm(6, daysPerWeek) / daysPerWeek` weeks anchored to `DEFAULT_PLAN_EPOCH_MONDAY` (`2026-12-07`), rotating the 6 catalog routines across selected weekdays.
- Weekly completion credit is derived from finished sessions matching each planned occurrence's Monday week (`monday`) and routine (`plannedDay` or legacy fallback). Per [ADR 0001](docs/adr/0001-credit-workouts-to-the-plan-where-they-start.md), sessions are credited to the week in which they started.

### Adaptive Intensity
- `IntensityLevel` (`1..7`, default `4`) maps each level to `(setsPerExercise, repDelta)`: Levels 1–2 use 2 sets (`-2`, `0`), Levels 3–5 use 3 sets (`-2`, `0`, `+2`), and Levels 6–7 use 4 sets (`0`, `+2`), flooring adapted exercise targets at `1`.
- `JournalViewModel.start()` resolves today's scheduled routine from the canonical catalog with `settings.intensityLevel` exactly once and snapshots it into the new `WorkoutSession`.
- When a session finishes (completed or partial), `save()` persists it immediately (awarding weekly credit when complete), navigates to `Screen.Details`, and sets `pendingRatingSessionId` so `IntensityRatingScreen` overlays the details view. Saving a rating adjusts the shared `IntensityLevel` by `±1` (`VeryEasy`/`Easy` → `+1`, `Moderate` → `0`, `Hard`/`Exhausting` → `-1`), clamped to `1..7`. Skipping or dismissing leaves the level unchanged.
- Today's in-progress `RoutineCard` and active weekly overview item render `active.routine` via `todayCardRoutine` / `plannedDayRoutine` so manual changes in Settings update upcoming routines immediately without altering the in-progress workout's displayed targets.

### Background Daily Reminders
- Pure planning logic in `DailyReminder.kt` computes the next alarm instant across all configured `ReminderTime` slots, checks whether any routine remains pending for the current week, deduplicates notifications per `(localDate, reminderTime)` slot, and resolves delayed same-day deliveries using the alarm's `scheduledTrigger` without risking early-wake misfires.
- `AndroidDailyReminder.kt` bridges this to Android:
  - Declares `USE_EXACT_ALARM` and schedules the single next upcoming trigger with `AlarmManager.setExactAndAllowWhileIdle(RTC_WAKEUP, ...)` when `canScheduleExactAlarms()` is true (falling back to `setAndAllowWhileIdle(...)` otherwise), attaching `EXTRA_SCHEDULED_TRIGGER_MILLIS` to the broadcast `PendingIntent` and rescheduling after firing.
  - `DailyReminderCoordinator.sync` verifies both `hasScheduledAlarm()` (`PendingIntent.FLAG_NO_CREATE != null`) and exact-alarm capability before preserving an overdue alarm, recovering cleanly if the OS cleared alarms.
  - `DailyReminderReceiver` handles `ACTION_DAILY_REMINDER` plus `BOOT_COMPLETED`, `TIMEZONE_CHANGED`, `TIME_SET`, `MY_PACKAGE_REPLACED`, and `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` using `goAsync()` on `JournalApp.applicationScope`, serialized through a coroutine `Mutex`.
  - `SharedPrefsReminderStore` writes slot and scheduling state with `commit = true` on `Dispatchers.IO` before `pendingResult.finish()` so broadcasts don't lose deduplication state if the process is reclaimed.
  - Missing `POST_NOTIFICATIONS` permission or a disabled notification channel degrades gracefully: workouts remain fully usable and Settings exposes a direct permission/settings prompt.

### Localization & Custom Vector Art
- All UI strings are typed Kotlin properties/functions on `AppStrings` (`EnglishStrings` / `SpanishStrings`) delivered via `LocalAppStrings`, avoiding Android resource-configuration reloads on in-app language switches.
- Equipment icons (`EquipmentArt.kt`), exercise guide illustrations (`ExerciseGuideArt.kt`), intensity rating faces (`IntensityUi.kt`), and routine progress charts (`RoutineProgressChart.kt`) are rendered directly with Jetpack Compose `Canvas` and vector drawables, keeping the APK self-contained and theme-consistent (`Paper`, `Ink`, `Muted`, `Pine`, `Lime`, `Line`).

## Testing Strategy

Because domain logic and state orchestration are decoupled from Android UI, the primary verification suite runs fast on the JVM (`./gradlew testDebugUnitTest`):

- **`WorkoutTest.kt`**: Set/session monotonic timing, skipped/partial vs completed sessions, Sunday→Monday week attribution, `JournalViewModel` flows, session deletion, and catalog scheduling.
- **`DumbbellWeightTest.kt`**: Equipment classification across all 18 exercises, decimal parsing (`.` and `,`), same-exercise pre-fill, submit-gated confirmation draft state, JSON backward compatibility, and EN/ES formatting.
- **`IntensityTest.kt`**: 7-level prescription ladder, rating adjustments and clamping, completed/partial/skipped rating flows, idempotent DAO updates, manual override + subsequent feedback, active-session isolation, `MIGRATION_2_3`, `SavedStateHandle` recovery, and catalog-derived previews.
- **`DailyReminderTest.kt`**: Multi-time scheduling, pending-routine filtering, week-complete suppression, per-slot deduplication, DST/timezone transitions, and opt-out cancellation.
- **`RoutineStatsTest.kt`**: Completed-only series filtering, legacy routine preservation, nice duration axis scaling, coordinate projection, and tap hit-testing.
- **`SettingsTest.kt`** & **`ExerciseGuideTest.kt`**: Settings codecs/defaults and EN/ES guide coverage for every catalog exercise.

`FakeSessionDao` mirrors the SQL predicates of `SessionDao` (CAS active check, `duration IS NOT NULL`, `intensityRating IS NULL`) and allows injecting storage failures to test retry and error recovery. Changes to lifecycle timing, `AlarmManager` delivery, or notification permissions should additionally be exercised on a connected Android 17 device or emulator when available.
