# Workout Journal

Workout Journal is a native Android app for following a weekly exercise plan at home, recording workout sessions, and tracking how completion times change over time.

## First milestone

- Build an APK for personal installation with Android 17 (API 37) as the minimum and target version. Include one predefined routine using dumbbells and an exercise mat. The user can open it from the weekly plan, time its sets, save the session, and reopen it in history.
- Add weight tracking, the full routine catalog, reminders, charts, and exercise guides in later milestones.
- Store workout data on the device for a single user. Planning, tracking, and history work offline. YouTube links open externally.

## Routines and weekly plan

- The app ships with predefined routines designed around the equipment available at home. Available equipment includes dumbbells, push-up handles, chest expander bands, ankle weights, and an exercise mat. The catalog defines 6 distinct routines (18 exercises total, 3 sets per exercise) split into two alternating weekly plans (Week 1 of 2 and Week 2 of 2).
- The built-in plan alternates between Week 1 and Week 2 every Monday in the device's local time zone, scheduling one distinct routine on Monday, Wednesday, and Friday with rest days in between. The weekly plan shows which week is active along with today's scheduled routine as the only startable workout (or a rest day pointing to the next scheduled workout, crossing week boundaries smoothly), alongside a compact Monday-to-Sunday overview of that week's routines and statuses where other scheduled days can be opened to inspect their exercises and guides.
- Completing all prescribed sets records the session in history and completes the planned routine the session started from. A session that starts Sunday and finishes Monday still belongs to the previous week's plan.
- The user can repeat a routine after completing it. Each repeat is a separate history entry, and the planned routine is counted once for the week.

## Workout tracking and history

- During a session, the app shows the current exercise, set, and target repetitions. The user taps Start and Finish to time each set and confirms the actual number of repetitions completed.
- The app keeps one active session. Within the same device boot, the user can return after backgrounding or an app restart with the saved sets and elapsed time intact.
- A set with zero confirmed repetitions is skipped. Any positive repetition count counts as a performed set. The user can save a session with skipped sets or end the workout early. Both cases produce a partial session in history and leave the planned routine's existing status intact.
- Each session records the routine, the date and time it took place, and the total elapsed time from start to finish. Each set records the exercise, set number, start time, completed repetitions, and elapsed time.
- The history lets the user revisit past sessions and see their timings and repetition counts by exercise and set.

## Reminders

- At 08:00 local time, send one daily Android notification if the current week's plan has pending routines. List the routines that are still pending at delivery time.

## Statistics

- Show when workouts and exercises were performed so the user can review their training activity by date and time.
- Show set durations and average time per repetition for sets with recorded repetitions. Calculate the average by dividing the set duration by the number of repetitions completed.
- Plot total elapsed time across completed sessions of the same routine. Show the actual repetitions alongside each session so the user can see how the work performed relates to its duration.

## Exercise instructions

- Include an illustrated guide for every exercise that shows the starting position and how to perform the movement. Make it accessible from the routine and during the session.
- Where a suitable video is available, include a YouTube link demonstrating correct technique.
