package com.ablanco.workoutjournal

import androidx.lifecycle.SavedStateHandle
import java.time.DayOfWeek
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
    fun catalogShipsSixHomeRoutinesAcrossTwoAlternatingWeeksWithThreeSetsPerExercise() {
        assertEquals(listOf(weekOnePlan, weekTwoPlan), weeklyPlans)
        assertEquals("Week 1 of 2", weekOnePlan.label)
        assertEquals("Week 2 of 2", weekTwoPlan.label)
        assertEquals(listOf(fullBody, upperBody, lowerBodyCore), weekOnePlan.routines)
        assertEquals(listOf(fullBodyStability, upperBodyShoulders, lowerBodyGlutesCore), weekTwoPlan.routines)
        assertEquals(
            listOf(
                fullBody,
                upperBody,
                lowerBodyCore,
                fullBodyStability,
                upperBodyShoulders,
                lowerBodyGlutesCore,
            ),
            routines,
        )
        assertEquals(
            listOf(
                "full-body",
                "upper-body",
                "lower-body-core",
                "full-body-b",
                "upper-body-b",
                "lower-body-core-b",
            ),
            routines.map { it.id },
        )
        assertEquals(6, routines.map { it.id }.toSet().size)
        assertEquals("Full body strength", fullBody.name)
        assertEquals(
            listOf("Goblet squat", "Dumbbell floor press", "Glute bridge"),
            fullBody.exercises.map { it.name },
        )
        assertEquals("Full body stability", fullBodyStability.name)
        assertEquals(
            listOf("Dumbbell reverse lunge", "Dumbbell overhead press", "Bird dog"),
            fullBodyStability.exercises.map { it.name },
        )

        val allExercises = routines.flatMap { it.exercises }
        assertEquals(18, allExercises.size)
        assertEquals(18, allExercises.map { it.name }.toSet().size)
        assertTrue(allExercises.all { it.sets == 3 && it.target > 0 && it.equipment.isNotBlank() })
        assertTrue(routines.all { it.totalSets == 9 })

        // Both Week 1 and Week 2 cover all 5 home equipment types.
        for (plan in weeklyPlans) {
            assertEquals(DayOfWeek.entries, plan.schedule.map { it.day })
            val equipmentText = plan.routines.flatMap { it.exercises }.joinToString(" ") { it.equipment.lowercase() }
            assertTrue(equipmentText.contains("dumbbell"))
            assertTrue(equipmentText.contains("push-up handle"))
            assertTrue(equipmentText.contains("chest expander"))
            assertTrue(equipmentText.contains("ankle weight"))
            assertTrue(equipmentText.contains("mat"))
        }

        // Week 1 (epoch Monday 2026-12-07) daily schedule.
        assertEquals(weekOnePlan, weeklyPlanFor(monday))
        assertEquals(weekOnePlan, weeklyPlanFor(sunday))
        assertEquals(fullBody, routineFor(LocalDate.of(2026, 12, 7)))
        assertNull(routineFor(LocalDate.of(2026, 12, 8)))
        assertEquals(upperBody, routineFor(LocalDate.of(2026, 12, 9)))
        assertNull(routineFor(LocalDate.of(2026, 12, 10)))
        assertEquals(lowerBodyCore, routineFor(LocalDate.of(2026, 12, 11)))
        assertNull(routineFor(LocalDate.of(2026, 12, 12)))
        assertNull(routineFor(LocalDate.of(2026, 12, 13)))

        // Week 2 (2026-12-14) daily schedule.
        val weekTwoMonday = monday.plusWeeks(1)
        assertEquals(weekTwoPlan, weeklyPlanFor(weekTwoMonday))
        assertEquals(weekTwoPlan, weeklyPlanFor(weekTwoMonday.plusDays(6)))
        assertEquals(fullBodyStability, routineFor(LocalDate.of(2026, 12, 14)))
        assertNull(routineFor(LocalDate.of(2026, 12, 15)))
        assertEquals(upperBodyShoulders, routineFor(LocalDate.of(2026, 12, 16)))
        assertNull(routineFor(LocalDate.of(2026, 12, 17)))
        assertEquals(lowerBodyGlutesCore, routineFor(LocalDate.of(2026, 12, 18)))
        assertNull(routineFor(LocalDate.of(2026, 12, 19)))
        assertNull(routineFor(LocalDate.of(2026, 12, 20)))

        // Deterministic alternation across past and future weeks.
        assertEquals(weekOnePlan, weeklyPlanFor(monday.minusWeeks(2)))
        assertEquals(weekTwoPlan, weeklyPlanFor(monday.minusWeeks(1)))
        assertEquals(weekTwoPlan, weeklyPlanFor(monday.minusDays(1))) // Sunday before epoch -> Week 2
        assertEquals(weekOnePlan, weeklyPlanFor(monday.plusWeeks(2)))
        assertEquals(weekTwoPlan, weeklyPlanFor(monday.plusWeeks(3)))

        // Next scheduled training day across Week 1, Week 2, and both weekend week boundaries.
        assertEquals(PlannedDay(DayOfWeek.WEDNESDAY, upperBody), nextPlannedDay(LocalDate.of(2026, 12, 8)))
        assertEquals(PlannedDay(DayOfWeek.FRIDAY, lowerBodyCore), nextPlannedDay(LocalDate.of(2026, 12, 10)))
        assertEquals(PlannedDay(DayOfWeek.MONDAY, fullBodyStability), nextPlannedDay(LocalDate.of(2026, 12, 12)))
        assertEquals(PlannedDay(DayOfWeek.MONDAY, fullBodyStability), nextPlannedDay(LocalDate.of(2026, 12, 13)))

        assertEquals(PlannedDay(DayOfWeek.WEDNESDAY, upperBodyShoulders), nextPlannedDay(LocalDate.of(2026, 12, 15)))
        assertEquals(PlannedDay(DayOfWeek.FRIDAY, lowerBodyGlutesCore), nextPlannedDay(LocalDate.of(2026, 12, 17)))
        assertEquals(PlannedDay(DayOfWeek.MONDAY, fullBody), nextPlannedDay(LocalDate.of(2026, 12, 19)))
        assertEquals(PlannedDay(DayOfWeek.MONDAY, fullBody), nextPlannedDay(LocalDate.of(2026, 12, 20)))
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
        assertEquals(1, history.completedRoutineCount(weekOnePlan.routines, monday))
        assertEquals(0, history.completedRoutineCount(weekTwoPlan.routines, monday.plusWeeks(1)))

        val fullCompleted = perform(fullBody, monday, List(fullBody.totalSets) { 8 }).copy(id = 5)
        val lowerCompleted = perform(lowerBodyCore, monday, List(lowerBodyCore.totalSets) { 10 }).copy(id = 6)
        val allDone = history + listOf(fullCompleted, lowerCompleted)

        assertTrue(allDone.isComplete(fullBody, monday))
        assertTrue(allDone.isComplete(upperBody, monday))
        assertTrue(allDone.isComplete(lowerBodyCore, monday))
        assertEquals(3, allDone.completedRoutineCount(weekOnePlan.routines, monday))
        assertEquals(0, allDone.completedRoutineCount(weekTwoPlan.routines, monday.plusWeeks(1)))

        // Completing Week 2 routines is isolated to Week 2 and does not affect Week 1.
        val weekTwoMonday = monday.plusWeeks(1)
        val weekTwoFull = perform(fullBodyStability, weekTwoMonday, List(fullBodyStability.totalSets) { 10 }).copy(id = 7)
        val combined = allDone + weekTwoFull
        assertEquals(3, combined.completedRoutineCount(weekOnePlan.routines, monday))
        assertEquals(1, combined.completedRoutineCount(weekTwoPlan.routines, weekTwoMonday))
        assertTrue(combined.isComplete(fullBodyStability, weekTwoMonday))
        assertFalse(combined.isComplete(fullBodyStability, monday))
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
        assertEquals(2, history.completedRoutineCount(weekOnePlan.routines, monday))
        assertFalse(history.isComplete(fullBody, nextMonday))
        assertFalse(history.isComplete(upperBody, nextMonday))
        assertFalse(history.isComplete(lowerBodyCore, nextMonday))
        assertFalse(history.isComplete(fullBodyStability, nextMonday))
        assertEquals(0, history.completedRoutineCount(weekTwoPlan.routines, nextMonday))
    }

    @Test
    fun legacySavedSessionRetainsOriginalPrescriptionsAndResultsAfterCatalogExpansion() {
        val converters = SessionConverters()
        val legacyRoutineJson =
            """{"id":"full-body","name":"Full body strength","exercises":[""" +
                """{"name":"Goblet squat","equipment":"Dumbbell","sets":2,"target":10},""" +
                """{"name":"Dumbbell floor press","equipment":"Dumbbells & mat","sets":2,"target":8},""" +
                """{"name":"Glute bridge","equipment":"Exercise mat","sets":2,"target":12}]}"""
        val legacyRoutine = converters.readRoutine(legacyRoutineJson)
        val legacySetsJson = converters.setsJson(
            listOf(
                LoggedSet("Goblet squat", 1, 10_000L, 20_000L, 10),
                LoggedSet("Goblet squat", 2, 40_000L, 21_000L, 10),
                LoggedSet("Dumbbell floor press", 1, 70_000L, 22_000L, 8),
                LoggedSet("Dumbbell floor press", 2, 100_000L, 22_000L, 8),
                LoggedSet("Glute bridge", 1, 130_000L, 18_000L, 12),
                LoggedSet("Glute bridge", 2, 160_000L, 19_000L, 12),
            ),
        )
        val restored = WorkoutSession(
            id = 42L,
            routine = legacyRoutine,
            monday = monday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
            sets = converters.readSets(legacySetsJson),
            duration = 180_000L,
        )

        assertEquals(6, restored.routine.totalSets)
        assertEquals(listOf(2, 2, 2), restored.routine.exercises.map { it.sets })
        assertEquals(listOf(10, 8, 12), restored.routine.exercises.map { it.target })
        assertTrue(restored.complete)
        assertEquals(60L, restored.totalReps)
        assertTrue(listOf(restored).isComplete(fullBody, monday))
        assertFalse(listOf(restored).isComplete(upperBody, monday))
    }

    @Test
    fun startingOnlyTodaysRoutineIsAllowedAndEnforcesSingleActiveSession() {
        val zone = ZoneId.of("Europe/Madrid")
        val wednesday = LocalDate.of(2026, 12, 9)
        val thursday = LocalDate.of(2026, 12, 10)
        var currentMoment = Moment(
            wallMillis = ZonedDateTime.of(thursday, LocalTime.of(18, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 5_000L,
        )
        val dao = FakeSessionDao()
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { zone },
        )

        // Rest day (Thursday): no routine can start, and resume() with no active session is a no-op.
        model.start(fullBody)
        model.start(upperBody)
        model.start(lowerBodyCore)
        model.start(upperBodyShoulders)
        model.resume()
        assertEquals(Screen.Plan, model.screen)
        assertNull(model.active)
        assertEquals(0, dao.saveCalls)

        // Training day (Week 1 Wednesday -> Upper body push & pull): starting another day's or Week 2's routine is ignored.
        currentMoment = Moment(
            wallMillis = ZonedDateTime.of(wednesday, LocalTime.of(18, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 5_000L,
        )
        model.start(fullBody)
        model.start(lowerBodyCore)
        model.start(upperBodyShoulders)
        assertEquals(Screen.Plan, model.screen)
        assertNull(model.active)
        assertEquals(0, dao.saveCalls)

        // Starting today's scheduled routine creates an active session and opens Workout.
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

        // Returning to Plan on a rest day still allows resuming the active session.
        currentMoment = Moment(
            wallMillis = ZonedDateTime.of(thursday, LocalTime.of(9, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 60_000L,
        )
        model.navigate(Screen.Plan)
        model.resume()
        assertEquals(Screen.Workout, model.screen)
        assertEquals(1, dao.saveCalls)
    }

    @Test
    fun weekTwoDaysAllowWeekTwoRoutinesAndRejectWeekOneRoutines() {
        val zone = ZoneId.of("Europe/Madrid")
        val weekTwoMonday = LocalDate.of(2026, 12, 14)
        val weekTwoWednesday = LocalDate.of(2026, 12, 16)
        var currentMoment = Moment(
            wallMillis = ZonedDateTime.of(weekTwoWednesday, LocalTime.of(18, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 5_000L,
        )
        val dao = FakeSessionDao()
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { zone },
        )

        // Week 2 Wednesday schedules upperBodyShoulders; Week 1 Wednesday (upperBody) and other routines are rejected.
        model.start(upperBody)
        model.start(fullBody)
        model.start(fullBodyStability)
        model.start(lowerBodyGlutesCore)
        assertEquals(Screen.Plan, model.screen)
        assertNull(model.active)
        assertEquals(0, dao.saveCalls)

        // Starting Week 2 Wednesday's routine succeeds and pins to Week 2's Monday.
        model.start(upperBodyShoulders)
        assertEquals(Screen.Workout, model.screen)
        assertEquals(upperBodyShoulders, model.active?.routine)
        assertEquals(weekTwoMonday.toString(), model.active?.monday)
        assertEquals(1, dao.saveCalls)
    }

    @Test
    fun fridaySessionFinishedOnMondayCreditsOnlyItsRoutineInPreviousWeek() {
        val zone = ZoneId.of("Europe/Madrid")
        val friday = LocalDate.of(2026, 12, 11)
        var currentMoment = Moment(
            wallMillis = ZonedDateTime.of(friday, LocalTime.of(23, 55), zone).toInstant().toEpochMilli(),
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

        model.start(lowerBodyCore)
        assertEquals(monday.toString(), model.active?.monday)

        // Cross into next Monday (Week 2, when fullBodyStability is scheduled).
        val nextMonday = sunday.plusDays(1)
        val mondayWall = ZonedDateTime.of(nextMonday, LocalTime.of(0, 5), zone).toInstant().toEpochMilli()
        currentMoment = Moment(mondayWall, 610_000L)

        // Navigating to Plan on Monday cannot start next week's routine while previous week's session is active;
        // resume() still returns to the previous week's active session.
        model.navigate(Screen.Plan)
        model.start(fullBodyStability)
        model.start(fullBody)
        model.start(lowerBodyCore)
        assertEquals(Screen.Plan, model.screen)
        assertEquals(1, dao.saveCalls)

        model.resume()
        assertEquals(Screen.Workout, model.screen)

        // Complete all 9 sets and finish the workout on Monday.
        repeat(lowerBodyCore.totalSets) { index ->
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
        assertEquals(lowerBodyCore, model.history.single().routine)
        assertTrue(model.history.isComplete(lowerBodyCore, monday))
        assertFalse(model.history.isComplete(fullBody, monday))
        assertFalse(model.history.isComplete(upperBody, monday))
        assertEquals(1, model.history.completedRoutineCount(weekOnePlan.routines, monday))
        assertEquals(0, model.history.completedRoutineCount(weekTwoPlan.routines, nextMonday))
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

        model.start(fullBody)
        assertTrue(model.busy)
        assertEquals(1, dao.saveCalls)

        // Subsequent taps while busy are ignored.
        model.start(fullBody)
        model.resume()
        assertEquals(1, dao.saveCalls)

        gate.complete(Unit)
        assertFalse(model.busy)
        assertEquals(fullBody, model.active?.routine)
        assertEquals(Screen.Workout, model.screen)
    }

    @Test
    fun weeklyPlanActionStatesAndOverviewStatusesReflectDailySchedule() {
        assertEquals("0 of 3 routines complete", weeklyProgressLabel(completed = 0, total = 3))
        assertEquals("2 of 3 routines complete", weeklyProgressLabel(completed = 2, total = 3))
        assertEquals("All 3 routines complete", weeklyProgressLabel(completed = 3, total = 3))

        val completedFull = perform(fullBody, monday, List(fullBody.totalSets) { 10 })
        val activeUpper = WorkoutSession(
            id = 2L,
            routine = upperBody,
            monday = monday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
        )

        assertEquals(
            listOf(
                DayOverviewStatus.Complete,
                DayOverviewStatus.Rest,
                DayOverviewStatus.InProgress,
                DayOverviewStatus.Rest,
                DayOverviewStatus.Pending,
                DayOverviewStatus.Rest,
                DayOverviewStatus.Rest,
            ),
            weeklySchedule(monday).map { dayOverviewStatus(it, listOf(completedFull), activeUpper, monday) },
        )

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
                label = "Start workout",
                contentDescription = "Start Lower body & core",
                enabled = false,
                resumesActive = false,
            ),
            routineActionState(lowerBodyCore, complete = false, active = activeUpper, monday = monday, busy = false),
        )

        // Active session from previous week disables all current-week routine cards (including same routine).
        val nextMonday = monday.plusWeeks(1)
        assertEquals(
            RoutineActionState(
                label = "Start workout",
                contentDescription = "Start Full body stability",
                enabled = false,
                resumesActive = false,
            ),
            routineActionState(fullBodyStability, complete = false, active = activeUpper, monday = nextMonday, busy = false),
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

    @Test
    fun previewingNonTodayScheduledDaysTogglesDetailsAndSkipsTodayAndRestDays() {
        val schedule = weeklySchedule(monday)
        val mon = schedule.first { it.day == DayOfWeek.MONDAY }
        val tue = schedule.first { it.day == DayOfWeek.TUESDAY }
        val wed = schedule.first { it.day == DayOfWeek.WEDNESDAY }
        val fri = schedule.first { it.day == DayOfWeek.FRIDAY }

        // On Monday: Wednesday and Friday can be previewed; Monday (today) and Tuesday (rest) cannot.
        assertFalse(canPreviewDay(mon, today = DayOfWeek.MONDAY))
        assertFalse(canPreviewDay(tue, today = DayOfWeek.MONDAY))
        assertTrue(canPreviewDay(wed, today = DayOfWeek.MONDAY))
        assertTrue(canPreviewDay(fri, today = DayOfWeek.MONDAY))

        assertEquals(DayOfWeek.WEDNESDAY, togglePreviewDay(null, wed, today = DayOfWeek.MONDAY))
        assertEquals(DayOfWeek.FRIDAY, togglePreviewDay(DayOfWeek.WEDNESDAY, fri, today = DayOfWeek.MONDAY))
        assertNull(togglePreviewDay(DayOfWeek.FRIDAY, fri, today = DayOfWeek.MONDAY))
        // Tapping today or a rest day leaves current preview untouched.
        assertEquals(DayOfWeek.WEDNESDAY, togglePreviewDay(DayOfWeek.WEDNESDAY, mon, today = DayOfWeek.MONDAY))
        assertEquals(DayOfWeek.WEDNESDAY, togglePreviewDay(DayOfWeek.WEDNESDAY, tue, today = DayOfWeek.MONDAY))

        // On a rest day (Tuesday): all three scheduled days can be previewed.
        assertTrue(canPreviewDay(mon, today = DayOfWeek.TUESDAY))
        assertTrue(canPreviewDay(wed, today = DayOfWeek.TUESDAY))
        assertTrue(canPreviewDay(fri, today = DayOfWeek.TUESDAY))
        assertFalse(canPreviewDay(tue, today = DayOfWeek.TUESDAY))
    }

    @Test
    fun routineActionStateLocalizesAndSevenDayActivePlannedDayTargetsUncompletedOccurrence() {
        val esStart = routineActionState(
            upperBody,
            complete = false,
            active = null,
            monday = monday,
            busy = false,
            language = AppLanguage.Es,
        )
        assertEquals("Iniciar entrenamiento", esStart.label)
        assertEquals("Iniciar Tren superior empuje y tracción", esStart.contentDescription)

        val allDaysSchedule = weeklySchedule(monday, DayOfWeek.entries.toSet())
        val activeFull = WorkoutSession(
            id = 9L,
            routine = fullBody,
            monday = monday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
        )
        // On Tuesday (neither Monday nor Sunday): Monday is uncompleted -> active targets Monday.
        assertEquals(
            DayOfWeek.MONDAY,
            activePlannedDay(allDaysSchedule, activeFull, monday, emptyList(), today = DayOfWeek.TUESDAY),
        )
        // Once Monday is completed, an active fullBody session on Tuesday targets Sunday's 2nd occurrence.
        val monDone = perform(fullBody, monday, List(fullBody.totalSets) { 10 })
        assertEquals(
            DayOfWeek.SUNDAY,
            activePlannedDay(allDaysSchedule, activeFull, monday, listOf(monDone), today = DayOfWeek.TUESDAY),
        )
    }

    @Test
    fun sevenDayScheduleCreditsExactPlannedDayAndKeepsActiveSessionBoundAcrossMidnight() {
        val zone = ZoneId.of("Europe/Madrid")
        val allDays = DayOfWeek.entries.toSet()
        val week1Schedule = weeklySchedule(monday, allDays)
        val monSlot = week1Schedule.first { it.day == DayOfWeek.MONDAY }
        val sunSlot = week1Schedule.first { it.day == DayOfWeek.SUNDAY }
        assertEquals(fullBody, monSlot.routine)
        assertEquals(fullBody, sunSlot.routine)

        // 1) Missing Monday and completing Sunday marks ONLY Sunday complete; Monday remains pending.
        var currentMoment = Moment(
            wallMillis = ZonedDateTime.of(sunday, LocalTime.of(10, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 5_000L,
        )
        val sundayOnlyModel = JournalViewModel(
            dao = FakeSessionDao(),
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { zone },
            settingsStore = InMemorySettingsStore(AppSettings(trainingDays = allDays)),
        )
        completeViaModel(sundayOnlyModel, fullBody, currentMoment) { currentMoment = it }
        assertEquals(DayOfWeek.SUNDAY.name, sundayOnlyModel.history.single().plannedDay)
        assertFalse(sundayOnlyModel.history.isPlannedDayComplete(week1Schedule, monSlot, monday))
        assertTrue(sundayOnlyModel.history.isPlannedDayComplete(week1Schedule, sunSlot, monday))
        assertEquals(1, sundayOnlyModel.history.completedPlannedDayCount(week1Schedule, monday))

        // 2) Completing Monday twice marks ONLY Monday complete; Sunday remains pending.
        currentMoment = Moment(
            wallMillis = ZonedDateTime.of(monday, LocalTime.of(9, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 5_000L,
        )
        val mondayRepeatModel = JournalViewModel(
            dao = FakeSessionDao(),
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { zone },
            settingsStore = InMemorySettingsStore(AppSettings(trainingDays = allDays)),
        )
        completeViaModel(mondayRepeatModel, fullBody, currentMoment) { currentMoment = it }
        currentMoment = Moment(currentMoment.wallMillis + 3_600_000L, currentMoment.elapsedMillis + 3_600_000L)
        completeViaModel(mondayRepeatModel, fullBody, currentMoment) { currentMoment = it }
        assertTrue(mondayRepeatModel.history.all { it.plannedDay == DayOfWeek.MONDAY.name })
        assertTrue(mondayRepeatModel.history.isPlannedDayComplete(week1Schedule, monSlot, monday))
        assertFalse(mondayRepeatModel.history.isPlannedDayComplete(week1Schedule, sunSlot, monday))
        assertEquals(1, mondayRepeatModel.history.completedPlannedDayCount(week1Schedule, monday))

        // 3) Active Monday session stays bound to Monday across midnight/day rollover (even on Sunday).
        currentMoment = Moment(
            wallMillis = ZonedDateTime.of(monday, LocalTime.of(23, 50), zone).toInstant().toEpochMilli(),
            elapsedMillis = 5_000L,
        )
        val rolloverModel = JournalViewModel(
            dao = FakeSessionDao(),
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { zone },
            settingsStore = InMemorySettingsStore(AppSettings(trainingDays = allDays)),
        )
        rolloverModel.start(fullBody)
        val activeMon = checkNotNull(rolloverModel.active)
        assertEquals(DayOfWeek.MONDAY.name, activeMon.plannedDay)
        assertEquals(
            DayOfWeek.MONDAY,
            activePlannedDay(week1Schedule, activeMon, monday, emptyList(), today = DayOfWeek.TUESDAY),
        )
        assertEquals(
            DayOfWeek.MONDAY,
            activePlannedDay(week1Schedule, activeMon, monday, emptyList(), today = DayOfWeek.SUNDAY),
        )

        // 4) Mid-week schedule change: completing fullBody on Tuesday (even twice) then switching to k=7
        // preserves 1 credit (Monday) without marking Sunday complete.
        val tuesday = LocalDate.of(2026, 12, 8)
        currentMoment = Moment(
            wallMillis = ZonedDateTime.of(tuesday, LocalTime.of(10, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 5_000L,
        )
        val midWeekModel = JournalViewModel(
            dao = FakeSessionDao(),
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { zone },
            settingsStore = InMemorySettingsStore(AppSettings(trainingDays = setOf(DayOfWeek.TUESDAY))),
        )
        completeViaModel(midWeekModel, fullBody, currentMoment) { currentMoment = it }
        currentMoment = Moment(currentMoment.wallMillis + 3_600_000L, currentMoment.elapsedMillis + 3_600_000L)
        completeViaModel(midWeekModel, fullBody, currentMoment) { currentMoment = it }
        midWeekModel.setTrainingDays(allDays)
        assertTrue(midWeekModel.history.isPlannedDayComplete(week1Schedule, monSlot, monday))
        assertFalse(midWeekModel.history.isPlannedDayComplete(week1Schedule, sunSlot, monday))
        assertEquals(1, midWeekModel.history.completedPlannedDayCount(week1Schedule, monday))

        // 5) Legacy Room v1 row (plannedDay = null) credits Monday on k=7 without marking Sunday complete,
        // and still credits normally on k=1..6.
        val legacyFull = perform(fullBody, monday, List(fullBody.totalSets) { 10 }, plannedDay = null)
        val legacyHistory = listOf(legacyFull)
        assertTrue(legacyHistory.isPlannedDayComplete(week1Schedule, monSlot, monday))
        assertFalse(legacyHistory.isPlannedDayComplete(week1Schedule, sunSlot, monday))
        assertEquals(1, legacyHistory.completedPlannedDayCount(week1Schedule, monday))

        val threeDaySchedule = weeklySchedule(monday, DEFAULT_TRAINING_DAYS)
        val threeDayMon = threeDaySchedule.first { it.day == DayOfWeek.MONDAY }
        assertTrue(legacyHistory.isPlannedDayComplete(threeDaySchedule, threeDayMon, monday))
        assertEquals(1, legacyHistory.completedPlannedDayCount(threeDaySchedule, monday))

        // Combining a legacy v1 row with a Sunday completion credits both Monday and Sunday on k=7.
        val combined = legacyHistory + sundayOnlyModel.history
        assertTrue(combined.isPlannedDayComplete(week1Schedule, monSlot, monday))
        assertTrue(combined.isPlannedDayComplete(week1Schedule, sunSlot, monday))
        assertEquals(2, combined.completedPlannedDayCount(week1Schedule, monday))
    }

    @Test
    fun deletingHistoryEntriesUpdatesHistoryWeeklyCreditDetailsAndPreservesActiveSession() {
        val first = perform(fullBody, monday, List(fullBody.totalSets) { 10 }).copy(id = 1L)
        val repeat = perform(fullBody, monday, List(fullBody.totalSets) { 12 }).copy(id = 2L)
        val activeSession = WorkoutSession(
            id = 3L,
            routine = upperBody,
            monday = monday.toString(),
            startedAt = 120_000L,
            startedElapsed = 5_000L,
            plannedDay = DayOfWeek.WEDNESDAY.name,
        )
        val dao = FakeSessionDao(listOf(activeSession, repeat, first))
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
        )

        assertEquals(activeSession, model.active)
        assertEquals(listOf(repeat, first), model.history)
        assertTrue(model.history.isComplete(fullBody, monday))

        // Attempting to delete an active session is ignored.
        model.deleteHistorySession(activeSession)
        assertEquals(0, dao.deleteCalls)
        assertEquals(activeSession, model.active)
        assertEquals(listOf(repeat, first), model.history)

        // Open details for the repeat session and delete it: navigates back to History,
        // keeps weekly credit via the remaining completed session, and preserves active session.
        model.showDetails(repeat)
        assertEquals(Screen.Details, model.screen)
        assertEquals(repeat, model.selected)

        model.deleteHistorySession(repeat)
        assertEquals(1, dao.deleteCalls)
        assertEquals(listOf(first), model.history)
        assertNull(model.selected)
        assertEquals(Screen.History, model.screen)
        assertEquals(activeSession, model.active)
        assertTrue(model.history.isComplete(fullBody, monday))

        // Storage failure leaves history intact and raises the error state.
        dao.failDelete = true
        model.deleteHistorySession(first)
        assertTrue(model.error)
        assertEquals(listOf(first), model.history)
        model.dismissError()
        dao.failDelete = false

        // Deleting the last completed session removes it from history and reverts weekly credit.
        model.deleteHistorySession(first)
        assertFalse(model.error)
        assertTrue(model.history.isEmpty())
        assertFalse(model.history.isComplete(fullBody, monday))
        assertEquals(activeSession, model.active)
    }

    private fun completeViaModel(
        model: JournalViewModel,
        routine: Routine,
        startMoment: Moment,
        setMoment: (Moment) -> Unit,
    ) {
        var moment = startMoment
        setMoment(moment)
        model.start(routine)
        repeat(routine.totalSets) {
            moment = Moment(moment.wallMillis + 10_000L, moment.elapsedMillis + 10_000L)
            setMoment(moment)
            model.startSet(checkNotNull(model.active))
            moment = Moment(moment.wallMillis + 15_000L, moment.elapsedMillis + 15_000L)
            setMoment(moment)
            model.finishSet(checkNotNull(model.active))
            model.confirm(checkNotNull(model.active), 10)
        }
        moment = Moment(moment.wallMillis + 10_000L, moment.elapsedMillis + 10_000L)
        setMoment(moment)
        model.finish(checkNotNull(model.active))
    }

    private fun perform(
        routine: Routine,
        startDate: LocalDate,
        reps: List<Int>,
        plannedDay: String? = startDate.dayOfWeek.name,
    ): WorkoutSession {
        var active = WorkoutSession(
            routine = routine,
            monday = startDate.monday().toString(),
            startedAt = 50_000,
            startedElapsed = 1_000,
            plannedDay = plannedDay,
        )
        reps.forEachIndexed { index, count ->
            val start = 2_000L + 10_000 * index
            active = active.startSet(Moment(50_000 + start, start)).finishSet(start + 5_000).confirm(count)
        }
        return active.finish(90_000)
    }
}
