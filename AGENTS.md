# Workout Journal agent instructions

## Project context

- Read [DESIGN.md](DESIGN.md) before changing workout routines, weekly planning, session tracking, history, reminders, statistics, or exercise instructions. It defines the expected product behavior.
- CodeGraph MCP is available. Prefer CodeGraph MCP tools (starting with `codegraph_explore`, or `codegraph explore` via CLI if MCP isn't exposed) before searching or reading source files; fall back to `rg` only when CodeGraph is unavailable. Keep the `.codegraph/` index updated: run `codegraph init` if `.codegraph/` is missing (for example, in a fresh worktree) and `codegraph sync` after modifying files.

## Android development

- Build a native Android app. For initial scaffolding, prefer Kotlin, Jetpack Compose, and the Gradle wrapper. Once the project is set up, follow its module layout, SDK settings, and dependency conventions.
- Keep workout timing, weekly completion rules, and statistics independent of UI rendering so they can be verified without a device. Preserve the active session through rotation and backgrounding.
- Use a monotonic clock for elapsed workout and set durations. Use wall-clock timestamps for history and the device's local time zone for weekly scheduling.
- Preserve workout history across app launches, routine catalog updates, and database migrations. Save a finished session and its weekly completion together so retries can't create duplicate records or leave the plan inconsistent.
- Check the current weekly plan before posting a reminder. Keep workouts usable when notification permission is denied.
- Make workout controls accessible with clear labels, adequate touch targets, and support for larger system text.

## Verification

- Once the Gradle wrapper and Android module exist, run the relevant build, unit test, and lint tasks. Typical debug tasks are `./gradlew assembleDebug testDebugUnitTest lintDebug`.
- For changes to session timing or reminders, verify the affected flow on an emulator or device when available. Exercise lifecycle transitions for timing changes and test permission denial, week rollover, or routine completion as relevant for reminders.
- Report the checks you ran and any checks blocked by missing tooling or device access.

## Agent skills

### Issue tracker

Issues and specs live in GitHub Issues for `ablanco/workout-journal`. See `docs/agents/issue-tracker.md`.

### Triage labels

The tracker uses the five default Matt Pocock triage labels. See `docs/agents/triage-labels.md`.

### Domain docs

This is a single-context repository with a root `GLOSSARY.md` and ADRs in `docs/adr/` as they are written. See `docs/agents/domain.md`.
