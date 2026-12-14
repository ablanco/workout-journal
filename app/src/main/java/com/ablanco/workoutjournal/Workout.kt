package com.ablanco.workoutjournal

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.serialization.Serializable

@Serializable
data class Exercise(val name: String, val equipment: String, val sets: Int, val target: Int)

@Serializable
data class Routine(val id: String, val name: String, val exercises: List<Exercise>) {
    val totalSets get() = exercises.sumOf { it.sets }

    fun setAt(index: Int): Prescription? {
        var offset = index
        for (exercise in exercises) {
            if (offset < exercise.sets) return Prescription(exercise, offset + 1)
            offset -= exercise.sets
        }
        return null
    }
}

data class Prescription(val exercise: Exercise, val number: Int)

val fullBody = Routine(
    id = "full-body",
    name = "Full body strength",
    exercises = listOf(
        Exercise("Goblet squat", "Dumbbell", 2, 10),
        Exercise("Dumbbell floor press", "Dumbbells & mat", 2, 8),
        Exercise("Glute bridge", "Exercise mat", 2, 12),
    ),
)

val upperBody = Routine(
    id = "upper-body",
    name = "Upper body push & pull",
    exercises = listOf(
        Exercise("Push-up on handles", "Push-up handles", 2, 10),
        Exercise("Chest expander pull-apart", "Chest expander band", 2, 12),
        Exercise("Bent-over dumbbell row", "Dumbbells", 2, 10),
    ),
)

val lowerBodyCore = Routine(
    id = "lower-body-core",
    name = "Lower body & core",
    exercises = listOf(
        Exercise("Dumbbell Romanian deadlift", "Dumbbells", 2, 10),
        Exercise("Ankle-weight donkey kick", "Ankle weights & mat", 2, 12),
        Exercise("Dead bug", "Exercise mat", 2, 12),
    ),
)

val routines = listOf(fullBody, upperBody, lowerBodyCore)

fun LocalDate.monday(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

// Wall time labels the workout. Only elapsed time participates in duration calculations.
data class Moment(val wallMillis: Long, val elapsedMillis: Long)

@Serializable
data class SetTimer(val startedAt: Long, val startedElapsed: Long, val duration: Long? = null) {
    fun elapsed(now: Long) = duration ?: (now - startedElapsed).coerceAtLeast(0)
}

@Serializable
data class LoggedSet(
    val exercise: String,
    val number: Int,
    val startedAt: Long,
    val duration: Long,
    val reps: Int,
) {
    val averageSeconds get() = if (reps > 0) duration / 1000.0 / reps else null
}

@Entity(tableName = "sessions")
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routine: Routine,
    val monday: String,
    val startedAt: Long,
    val startedElapsed: Long,
    val sets: List<LoggedSet> = emptyList(),
    val timer: SetTimer? = null,
    val duration: Long? = null,
) {
    val current get() = routine.setAt(sets.size)
    val performed get() = sets.count { it.reps > 0 }
    val complete get() = duration != null && performed == routine.totalSets
    val totalReps get() = sets.sumOf { it.reps.toLong() }

    fun elapsed(now: Long) = duration ?: (now - startedElapsed).coerceAtLeast(0)

    fun startSet(now: Moment): WorkoutSession {
        check(duration == null && current != null && timer == null)
        return copy(timer = SetTimer(now.wallMillis, now.elapsedMillis))
    }

    fun finishSet(now: Long): WorkoutSession {
        val running = checkNotNull(timer)
        check(running.duration == null)
        return copy(timer = running.copy(duration = running.elapsed(now)))
    }

    fun confirm(reps: Int): WorkoutSession {
        require(reps >= 0)
        val prescription = checkNotNull(current)
        val timed = checkNotNull(timer)
        val logged = LoggedSet(
            prescription.exercise.name,
            prescription.number,
            timed.startedAt,
            checkNotNull(timed.duration),
            reps,
        )
        return copy(sets = sets + logged, timer = null)
    }

    fun finish(now: Long): WorkoutSession {
        check(duration == null && timer == null)
        return copy(duration = elapsed(now))
    }
}

fun List<WorkoutSession>.isComplete(routine: Routine, monday: LocalDate) = any {
    it.routine.id == routine.id && it.monday == monday.toString() && it.complete
}

fun List<WorkoutSession>.completedRoutineCount(plan: List<Routine>, monday: LocalDate): Int =
    plan.count { isComplete(it, monday) }

fun List<WorkoutSession>.pendingRoutines(plan: List<Routine>, monday: LocalDate): List<Routine> =
    plan.filterNot { isComplete(it, monday) }
