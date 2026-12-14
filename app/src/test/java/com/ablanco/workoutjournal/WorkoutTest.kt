package com.ablanco.workoutjournal

import java.time.LocalDate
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

    private fun perform(reps: List<Int>): WorkoutSession {
        var active = session
        reps.forEachIndexed { index, count ->
            val start = 2_000L + 10_000 * index
            active = active.startSet(Moment(50_000 + start, start)).finishSet(start + 5_000).confirm(count)
        }
        return active.finish(90_000)
    }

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
}
