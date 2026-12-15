# Workout Journal agent instructions

## Project context

- Read [DESIGN.md](DESIGN.md) before changing product behavior (routines, weekly planning, session tracking, dumbbell weights, intensity adaptation, history, reminders, settings, statistics, or exercise guides).
- Read [ARCHITECTURE.md](ARCHITECTURE.md) before changing state management, navigation, Room schema/migrations, settings storage, background reminders, or layer boundaries, and update it when architectural invariants or file responsibilities change.
- CodeGraph MCP is available. Prefer CodeGraph MCP tools (starting with `codegraph_explore`, or `codegraph explore` via CLI if MCP isn't exposed) before searching or reading source files; fall back to `rg` only when CodeGraph is unavailable. Keep the `.codegraph/` index updated: run `codegraph init` if `.codegraph/` is missing (for example, in a fresh worktree) and `codegraph sync` after modifying files.

## Android development

- Keep domain logic (timing, weekly completion, dumbbell weights, intensity adaptation, statistics, reminders, settings codecs) independent of UI rendering so it stays JVM-testable. Preserve the active session and open overlays through rotation, backgrounding, and process death.
- Use a monotonic clock for elapsed workout and set durations; use wall-clock timestamps for history and the device's local time zone for weekly scheduling.
- Preserve workout history across app launches, routine catalog updates, and Room migrations. Keep finished sessions and weekly completion derived from one atomic write so retries cannot duplicate records or skew the plan.
- Check the current weekly plan before posting a reminder, and keep workouts usable when notification permission is denied.
- Make controls accessible with clear labels, ≥48dp touch targets, and support for larger system text.

## Verification

- Run `./gradlew assembleDebug testDebugUnitTest lintDebug` after code changes.
- For changes to session timing or reminders, verify the affected flow on an emulator or device when available. Exercise lifecycle transitions for timing changes and test permission denial, week rollover, or routine completion as relevant for reminders.
- Report the checks you ran and any checks blocked by missing tooling or device access.

## Agent skills

### Issue tracker

Issues and specs live in GitHub Issues for `ablanco/workout-journal`. See `docs/agents/issue-tracker.md`.

### Triage labels

The tracker uses the five default Matt Pocock triage labels. See `docs/agents/triage-labels.md`.

### Domain docs

This is a single-context repository with a root `GLOSSARY.md` and ADRs in `docs/adr/` as they are written. See `docs/agents/domain.md`.
