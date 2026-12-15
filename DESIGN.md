# Workout Journal

Workout Journal is a native Android app for following a weekly exercise plan at home, recording workout sessions, and tracking how completion times change over time.

## First milestone

- Build an APK for personal installation with Android 17 (API 37) as the minimum and target version. Include one predefined routine using dumbbells and an exercise mat. The user can open it from the weekly plan, time its sets, save the session, and reopen it in history.
- Add weight tracking, the full routine catalog, reminders, charts, and exercise guides in later milestones.
- Store workout data on the device for a single user. Planning, tracking, and history work offline. YouTube links open externally.

## Routines and weekly plan

- The app ships with predefined routines designed around the equipment available at home. Available equipment includes dumbbells, push-up handles, chest expander bands, ankle weights, and an exercise mat. The catalog defines 6 distinct routines (18 exercises total, base prescription of 3 sets per exercise) covering full body, upper body, and lower body & core across two catalog variants.
- A single app-wide Intensity Level (1 to 7, default 4) adapts the prescribed sets per exercise and target repetitions of every routine from its base prescription: Level 1 (2 sets, base − 2 reps), Level 2 (2 sets, base reps), Level 3 (3 sets, base − 2 reps), Level 4 (default: 3 sets, base reps), Level 5 (3 sets, base + 2 reps), Level 6 (4 sets, base reps), and Level 7 (4 sets, base + 2 reps). Targets are floored at 1 repetition. The weekly plan, routine overviews, and new workout sessions display the adapted targets, while each session snapshots its routine at start so past sessions and active workouts keep the targets they started with.
- By default, the plan schedules Monday, Wednesday, and Friday across a 2-week alternating cycle (Week 1 of 2 and Week 2 of 2). In Settings, the user can choose 1 to 7 training days per week; the app deterministically generates a repeating multi-week cycle (`lcm(6, daysPerWeek) / daysPerWeek` weeks) so consecutive training days rotate body parts evenly and weeks vary until the cycle loops. The weekly plan advances every Monday in the device's local time zone and shows which week of the cycle is active, today's scheduled routine as the only startable workout (or a rest day pointing to the next scheduled workout, crossing week boundaries smoothly), and a compact Monday-to-Sunday overview where other scheduled days can be opened to inspect their exercises and guides.
- Completing all prescribed sets records the session in history and completes the planned routine the session started from. A session that starts Sunday and finishes Monday still belongs to the previous week's plan.
- The user can repeat a routine after completing it. Each repeat is a separate history entry, and each scheduled occurrence of a routine is counted once for the week (including when a 7-day schedule places the same routine on both Monday and Sunday).

## Workout tracking and history

- During a session, the app shows the current exercise, set, and target repetitions. The user taps Start and Finish to time each set and confirms the actual number of repetitions completed. For exercises that use dumbbells, set confirmation also offers an optional weight input in kilograms (`kg`); two-dumbbell exercises explicitly ask for the weight of one dumbbell rather than the combined pair, and subsequent sets of the same exercise pre-fill the previous set's weight while letting the user edit or clear it. Leaving weight blank keeps timing, repetition confirmation, and weekly plan credit working identically.
- The app keeps one active session. Within the same device boot, the user can return after backgrounding or an app restart with the saved sets and elapsed time intact.
- A set with zero confirmed repetitions is skipped. Any positive repetition count counts as a performed set. The user can save a session with skipped sets or end the workout early. Both cases produce a partial session in history and leave the planned routine's existing status intact.
- After any Workout Session ends (completed or partial), the session and weekly credit are saved immediately and the app offers an optional post-workout Intensity Rating prompt with five faces ordered from least to most tired (`Very easy`, `Easy`, `Moderate`, `Hard`, `Exhausting` / `Muy fácil`, `Fácil`, `Moderado`, `Difícil`, `Agotador`), each paired with an accessible text label. Skipping the rating leaves the Intensity Level unchanged; saving a rating records it once on the session (`intensityRating` column added via Room migration `2 -> 3`) and immediately adjusts the shared Intensity Level by at most one step (`Very easy` / `Easy` → `+1`, `Moderate` → `0`, `Hard` / `Exhausting` → `-1`), clamped to `1..7`.
- Each session records the routine snapshot, the date and time it took place, the total elapsed time from start to finish, and the optional Intensity Rating. Each set records the exercise, set number, start time, completed repetitions, elapsed time, and—for performed dumbbell sets when entered—the load in kilograms (`weightKg: Double? = null` in the serialized set JSON, omitted for skipped sets and non-dumbbell exercises). Because `weightKg` defaults to `null`, existing history rows saved before weight tracking decode cleanly without a database migration.
- The history lets the user revisit past sessions, inspect their timings, performed targets, repetition counts, recorded Intensity Rating (omitted cleanly for unrated or legacy sessions, distinct from any recorded rating), and recorded dumbbell weights (`X kg` for single-dumbbell sets, `X kg each` / `X kg por mancuerna` for two-dumbbell sets) by exercise and set, and delete saved sessions (with confirmation). Performed dumbbell sets with unavailable weights (legacy history or left blank) render an explicit unavailable label (`No weight recorded` / `Sin peso registrado`) distinct from recorded loads rather than zero.

## Reminders

- By default, send one daily Android notification at 08:00 local time if the current week's plan has pending routines. In Settings, the user can add any number of reminder times (hour and minute in local time) using the native Android time picker and remove individual entries; removing all entries opts out and cancels scheduled alarms.
- Each configured reminder time checks the current week's plan at delivery time, lists every routine that is still pending in the selected language, suppresses delivery when the week's plan is complete, and delivers at most once per configured reminder time per local day.

## Settings and localization

- A top-level Settings screen lets the user configure app language (English or Spanish), weekly training days (1 to 7 days), the app-wide Intensity Level (numeric scale 1–7 with descriptive label, prescription preview, manual selection, and reset to default Level 4), and reminder times (hour and minute entries added via the native time picker, with individual removal down to 0) without interrupting an active workout session.
- Language changes apply immediately across all screens, routine/exercise names, offline exercise guides, date/weekday formats, and background reminder notifications while preserving existing saved workout history and weekly completion credit.
- Manual Intensity Level changes and resets apply to all routines immediately without altering an active workout session; subsequent post-workout ratings keep adjusting from the active level.
- Settings persist locally across app restarts, routine catalog updates, database migrations, and device reboots with defaults of English, Monday/Wednesday/Friday, Intensity Level 4 (Standard), and `08:00`.

## Statistics

- Show when workouts and exercises were performed so the user can review their training activity by date and time.
- Show set durations and average time per repetition for sets with recorded repetitions. Calculate the average by dividing the set duration by the number of repetitions completed.
- Plot total elapsed time across completed sessions of the same routine. Show the actual repetitions alongside each session so the user can see how the work performed relates to its duration.

## Exercise instructions

- Include an illustrated guide for every exercise that shows the starting position and how to perform the movement. Make it accessible from the routine and during the session.
- Where a suitable video is available, include a YouTube link demonstrating correct technique.
