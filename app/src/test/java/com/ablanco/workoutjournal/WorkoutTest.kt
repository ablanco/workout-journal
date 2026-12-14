package com.ablanco.workoutjournal

import androidx.lifecycle.SavedStateHandle
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.*
import org.junit.Test

class WorkoutTest {
    private val sunday = LocalDate.of(2026, 12, 13)
    private val monday = LocalDate.of(2026, 12, 7)
    private val session = WorkoutSession(
        routine = fullBody,
        monday = sunday.monday().toString(),
        startedAt = 50_000,
        startedElapsed = 1_000,
    )

    private fun perform(reps: List<Int>): WorkoutSession = perform(fullBody, sunday, reps)

    @Test
    fun sundayWorkoutKeepsItsOriginalPlanAndAllPositiveCountsQualify() {
        val completed = perform(List(fullBody.totalSets) { 1 })
        val nextMonday = sunday.plusDays(1)
        assertEquals(monday, sunday.monday())
        assertEquals(nextMonday, nextMonday.monday())
        assertTrue(listOf(completed).isComplete(fullBody, monday))
        assertFalse(listOf(completed).isComplete(fullBody, nextMonday))
        assertEquals(fullBody.totalSets.toLong(), completed.totalReps)
        assertEquals(89_000L, completed.duration)
        assertNull(completed.current)
    }

    @Test
    fun partialAndRepeatSessionsPreserveEarlierCredit() {
        val completed = perform(List(fullBody.totalSets) { 8 })
        val skipped = perform(List(fullBody.totalSets) { if (it == 0) 0 else 8 })
        val early = perform(listOf(10))
        assertFalse(listOf(skipped, early).isComplete(fullBody, monday))
        assertNull(skipped.sets.first().averageSeconds)
        assertTrue(listOf(early, completed, skipped, completed.copy(id = 2)).isComplete(fullBody, monday))
    }

    @Test
    fun restoredTimerUsesElapsedTimeAndFreezesWhileConfirmingReps() {
        val converters = SessionConverters()
        val running = session.startSet(Moment(10_000, 3_000))
        val restored = running.copy(timer = converters.readTimer(converters.timerJson(running.timer!!)))
        assertEquals(4_000L, restored.timer!!.elapsed(7_000))
        val stopped = restored.finishSet(8_000)
        assertEquals(5_000L, stopped.timer!!.elapsed(50_000))
        val logged = stopped.confirm(4)
        val set = converters.readSets(converters.setsJson(logged.sets)).single()
        assertEquals(10_000L, set.startedAt)
        assertEquals(1.25, set.averageSeconds!!, 0.0)
        assertEquals(2, logged.current!!.number)
        assertNull(logged.timer)
    }

    @Test
    fun savedPrescriptionKeepsSetNumbersAndExerciseNames() {
        val converters = SessionConverters()
        val snapshot = converters.readRoutine(converters.routineJson(fullBody))
        val completed = perform(List(snapshot.totalSets) { 5 })
        val expected = snapshot.exercises.flatMap { exercise ->
            (1..exercise.sets).map { exercise.name to it }
        }
        assertEquals(expected, completed.sets.map { it.exercise to it.number })
    }

    @Test
    fun catalogShipsThreeHomeRoutinesCoveringAllEquipmentAndPreservingFullBody() {
        assertEquals(listOf(fullBody, upperBody, lowerBodyCore), routines)
        assertEquals(listOf("full-body", "upper-body", "lower-body-core"), routines.map { it.id })
        assertEquals(3, routines.map { it.id }.toSet().size)
        assertEquals("Full body strength", fullBody.name)
        assertEquals(
            listOf("Goblet squat", "Dumbbell floor press", "Glute bridge"),
            fullBody.exercises.map { it.name },
        )

        val allExercises = routines.flatMap { it.exercises }
        assertEquals(9, allExercises.size)
        assertEquals(9, allExercises.map { it.name }.toSet().size)
        assertTrue(allExercises.all { it.sets > 0 && it.target > 0 && it.equipment.isNotBlank() })

        val equipmentText = allExercises.joinToString(" ") { it.equipment.lowercase() }
        assertTrue(equipmentText.contains("dumbbell"))
        assertTrue(equipmentText.contains("push-up handle"))
        assertTrue(equipmentText.contains("chest expander"))
        assertTrue(equipmentText.contains("ankle weight"))
        assertTrue(equipmentText.contains("mat"))
    }

    @Test
    fun completingOneRoutineCreditsOnlyThatRoutineAndRepeatsDoNotDoubleCount() {
        val upperCompleted = perform(upperBody, monday, List(upperBody.totalSets) { 10 })
        val upperRepeat = perform(upperBody, monday, List(upperBody.totalSets) { 11 }).copy(id = 2)
        val lowerPartial = perform(lowerBodyCore, monday, listOf(10, 10)).copy(id = 3)
        val fullSkipped = perform(
            fullBody,
            monday,
            List(fullBody.totalSets) { if (it == 1) 0 else 8 },
        ).copy(id = 4)

        val history = listOf(upperCompleted, upperRepeat, lowerPartial, fullSkipped)

        assertTrue(upperCompleted.isFor(upperBody, monday))
        assertFalse(upperCompleted.isFor(fullBody, monday))
        assertFalse(upperCompleted.isFor(upperBody, monday.plusWeeks(1)))
        assertTrue(history.isComplete(upperBody, monday))
        assertFalse(history.isComplete(fullBody, monday))
        assertFalse(history.isComplete(lowerBodyCore, monday))
        assertEquals(1, history.completedRoutineCount(routines, monday))

        val fullCompleted = perform(fullBody, monday, List(fullBody.totalSets) { 8 }).copy(id = 5)
        val lowerCompleted = perform(lowerBodyCore, monday, List(lowerBodyCore.totalSets) { 10 }).copy(id = 6)
        val allDone = history + listOf(fullCompleted, lowerCompleted)

        assertTrue(allDone.isComplete(fullBody, monday))
        assertTrue(allDone.isComplete(upperBody, monday))
        assertTrue(allDone.isComplete(lowerBodyCore, monday))
        assertEquals(3, allDone.completedRoutineCount(routines, monday))
    }

    @Test
    fun mondayRolloverResetsAllRoutinesWhileSundaySessionCreditsPreviousWeek() {
        val nextMonday = sunday.plusDays(1)
        val sundayUpper = perform(upperBody, sunday, List(upperBody.totalSets) { 10 })
        val sundayLower = perform(lowerBodyCore, sunday, List(lowerBodyCore.totalSets) { 12 }).copy(id = 2)

        val history = listOf(sundayUpper, sundayLower)

        assertFalse(history.isComplete(fullBody, monday))
        assertTrue(history.isComplete(upperBody, monday))
        assertTrue(history.isComplete(lowerBodyCore, monday))
        assertEquals(2, history.completedRoutineCount(routines, monday))
        assertFalse(history.isComplete(fullBody, nextMonday))
        assertFalse(history.isComplete(upperBody, nextMonday))
        assertFalse(history.isComplete(lowerBodyCore, nextMonday))
        assertEquals(0, history.completedRoutineCount(routines, nextMonday))
    }

    @Test
    fun legacySavedSessionRetainsOriginalPrescriptionsAndResultsAfterCatalogExpansion() {
        val converters = SessionConverters()
        val legacyRoutineJson =
            """{"id":"full-body","name":"Full body strength","exercises":[""" +
                """{"name":"Goblet squat","equipment":"Dumbbell","sets":3,"target":12},""" +
                """{"name":"Glute bridge","equipment":"Exercise mat","sets":2,"target":15}]}"""
        val legacyRoutine = converters.readRoutine(legacyRoutineJson)
        val legacySetsJson = converters.setsJson(
            listOf(
                LoggedSet("Goblet squat", 1, 10_000L, 20_000L, 12),
                LoggedSet("Goblet squat", 2, 40_000L, 21_000L, 12),
                LoggedSet("Goblet squat", 3, 70_000L, 22_000L, 11),
                LoggedSet("Glute bridge", 1, 100_000L, 18_000L, 15),
                LoggedSet("Glute bridge", 2, 130_000L, 19_000L, 15),
            ),
        )
        val restored = WorkoutSession(
            id = 42L,
            routine = legacyRoutine,
            monday = monday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
            sets = converters.readSets(legacySetsJson),
            duration = 150_000L,
        )

        assertEquals(5, restored.routine.totalSets)
        assertEquals(listOf(3, 2), restored.routine.exercises.map { it.sets })
        assertEquals(listOf(12, 15), restored.routine.exercises.map { it.target })
        assertTrue(restored.complete)
        assertEquals(65L, restored.totalReps)
        assertTrue(listOf(restored).isComplete(fullBody, monday))
        assertFalse(listOf(restored).isComplete(upperBody, monday))
    }

    @Test
    fun startingSelectedRoutineOpensItInTrackerAndEnforcesSingleActiveSession() {
        val zone = ZoneId.of("Europe/Madrid")
        val tuesdayMillis = ZonedDateTime.of(
            LocalDate.of(2026, 12, 8),
            LocalTime.of(18, 0),
            zone,
        ).toInstant().toEpochMilli()
        val dao = FakeSessionDao()
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { Moment(tuesdayMillis, 5_000L) },
            zone = { zone },
        )

        // resume() with no active session is a safe no-op.
        model.resume()
        assertEquals(Screen.Plan, model.screen)
        assertNull(model.active)
        assertEquals(0, dao.saveCalls)

        // Starting a chosen routine creates an active session for that routine and opens Workout.
        model.start(upperBody)
        assertEquals(Screen.Workout, model.screen)
        assertEquals(upperBody, model.active?.routine)
        assertEquals(monday.toString(), model.active?.monday)
        assertEquals(1, dao.saveCalls)

        // Returning to Plan leaves the active session open; starting another routine is blocked.
        model.navigate(Screen.Plan)
        assertEquals(Screen.Plan, model.screen)
        model.start(lowerBodyCore)
        assertEquals(Screen.Plan, model.screen)
        assertEquals(upperBody, model.active?.routine)
        assertEquals(1, dao.saveCalls)

        // Starting the same routine in the same week navigates back to Workout without creating a second session.
        model.start(upperBody)
        assertEquals(Screen.Workout, model.screen)
        assertEquals(1, dao.saveCalls)

        // Returning to Plan and calling resume() reopens Workout without creating a second session.
        model.navigate(Screen.Plan)
        model.resume()
        assertEquals(Screen.Workout, model.screen)
        assertEquals(1, dao.saveCalls)
    }

    @Test
    fun sundaySessionFinishedOnMondayCreditsOnlyItsRoutineInPreviousWeek() {
        val zone = ZoneId.of("Europe/Madrid")
        var currentMoment = Moment(
            wallMillis = ZonedDateTime.of(sunday, LocalTime.of(23, 55), zone).toInstant().toEpochMilli(),
            elapsedMillis = 10_000L,
        )
        val dao = FakeSessionDao()
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { zone },
        )

        model.start(upperBody)
        assertEquals(monday.toString(), model.active?.monday)

        // Cross midnight into next Monday.
        val nextMonday = sunday.plusDays(1)
        val mondayWall = ZonedDateTime.of(nextMonday, LocalTime.of(0, 5), zone).toInstant().toEpochMilli()
        currentMoment = Moment(mondayWall, 610_000L)

        // If user navigates to Plan on Monday, start(upperBody) does not start a second session or conflate weeks;
        // resume() still returns to the previous week's active session.
        model.navigate(Screen.Plan)
        model.start(upperBody)
        assertEquals(Screen.Plan, model.screen)
        assertEquals(1, dao.saveCalls)

        model.resume()
        assertEquals(Screen.Workout, model.screen)

        // Complete all sets and finish the workout on Monday.
        repeat(upperBody.totalSets) { index ->
            val setStartElapsed = 620_000L + index * 30_000L
            currentMoment = Moment(mondayWall + index * 30_000L, setStartElapsed)
            model.startSet(checkNotNull(model.active))
            currentMoment = Moment(mondayWall + index * 30_000L + 15_000L, setStartElapsed + 15_000L)
            model.finishSet(checkNotNull(model.active))
            model.confirm(checkNotNull(model.active), 10)
        }
        currentMoment = Moment(mondayWall + 300_000L, 910_000L)
        model.finish(checkNotNull(model.active))

        assertNull(model.active)
        assertEquals(Screen.Details, model.screen)
        assertEquals(1, model.history.size)
        assertEquals(upperBody, model.history.single().routine)
        assertTrue(model.history.isComplete(upperBody, monday))
        assertFalse(model.history.isComplete(fullBody, monday))
        assertFalse(model.history.isComplete(lowerBodyCore, monday))
        assertEquals(0, model.history.completedRoutineCount(routines, nextMonday))
    }

    @Test
    fun startAndResumeAreIgnoredWhileBusy() {
        val zone = ZoneId.of("UTC")
        val now = Moment(
            wallMillis = ZonedDateTime.of(monday, LocalTime.of(9, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 1_000L,
        )
        val dao = FakeSessionDao()
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { now },
            zone = { zone },
        )

        val gate = CompletableDeferred<Unit>()
        dao.saveGate = gate

        model.start(upperBody)
        assertTrue(model.busy)
        assertEquals(1, dao.saveCalls)

        // Subsequent taps while busy are ignored.
        model.start(lowerBodyCore)
        model.resume()
        assertEquals(1, dao.saveCalls)

        gate.complete(Unit)
        assertFalse(model.busy)
        assertEquals(upperBody, model.active?.routine)
        assertEquals(Screen.Workout, model.screen)
    }

    @Test
    fun weeklyPlanActionStatesRespectSingleActiveSessionAndPreviousWeekRules() {
        assertEquals("0 of 3 routines complete", weeklyProgressLabel(completed = 0, total = 3))
        assertEquals("2 of 3 routines complete", weeklyProgressLabel(completed = 2, total = 3))
        assertEquals("All 3 routines complete", weeklyProgressLabel(completed = 3, total = 3))

        // No active session: pending -> Start, complete -> Repeat.
        assertEquals(
            RoutineActionState(
                label = "Start workout",
                contentDescription = "Start Upper body push & pull",
                enabled = true,
                resumesActive = false,
            ),
            routineActionState(upperBody, complete = false, active = null, monday = monday, busy = false),
        )
        assertEquals(
            RoutineActionState(
                label = "Repeat workout",
                contentDescription = "Repeat Upper body push & pull",
                enabled = true,
                resumesActive = false,
            ),
            routineActionState(upperBody, complete = true, active = null, monday = monday, busy = false),
        )

        // Active session in current week: active routine offers Continue; other routines are disabled.
        val activeUpper = WorkoutSession(
            id = 1L,
            routine = upperBody,
            monday = monday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
        )
        assertEquals(
            RoutineActionState(
                label = "Continue workout",
                contentDescription = "Continue Upper body push & pull",
                enabled = true,
                resumesActive = true,
            ),
            routineActionState(upperBody, complete = false, active = activeUpper, monday = monday, busy = false),
        )
        assertEquals(
            RoutineActionState(
                label = "Continue workout",
                contentDescription = "Continue Upper body push & pull",
                enabled = true,
                resumesActive = true,
            ),
            routineActionState(upperBody, complete = true, active = activeUpper, monday = monday, busy = false),
        )
        assertEquals(
            RoutineActionState(
                label = "Start workout",
                contentDescription = "Start Lower body & core",
                enabled = false,
                resumesActive = false,
            ),
            routineActionState(lowerBodyCore, complete = false, active = activeUpper, monday = monday, busy = false),
        )
        assertEquals(
            RoutineActionState(
                label = "Repeat workout",
                contentDescription = "Repeat Full body strength",
                enabled = false,
                resumesActive = false,
            ),
            routineActionState(fullBody, complete = true, active = activeUpper, monday = monday, busy = false),
        )

        // Active session from previous week disables all current-week routine cards (including same routine).
        val nextMonday = monday.plusWeeks(1)
        assertEquals(
            RoutineActionState(
                label = "Start workout",
                contentDescription = "Start Upper body push & pull",
                enabled = false,
                resumesActive = false,
            ),
            routineActionState(upperBody, complete = false, active = activeUpper, monday = nextMonday, busy = false),
        )

        // Busy disables actions even when otherwise active.
        assertEquals(
            RoutineActionState(
                label = "Continue workout",
                contentDescription = "Continue Upper body push & pull",
                enabled = false,
                resumesActive = true,
            ),
            routineActionState(upperBody, complete = false, active = activeUpper, monday = monday, busy = true),
        )
    }

    private fun perform(routine: Routine, startDate: LocalDate, reps: List<Int>): WorkoutSession {
        var active = WorkoutSession(
            routine = routine,
            monday = startDate.monday().toString(),
            startedAt = 50_000,
            startedElapsed = 1_000,
        )
        reps.forEachIndexed { index, count ->
            val start = 2_000L + 10_000 * index
            active = active.startSet(Moment(50_000 + start, start)).finishSet(start + 5_000).confirm(count)
        }
        return active.finish(90_000)
    }
}
