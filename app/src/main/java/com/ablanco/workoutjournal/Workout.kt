package com.ablanco.workoutjournal

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlinx.serialization.Serializable

enum class DumbbellLoad {
    None,
    Single,
    Pair,
}

internal fun dumbbellLoadFromEquipment(equipment: String): DumbbellLoad {
    val normalized = equipment.trim().lowercase(Locale.ROOT)
    return when {
        "dumbbells" in normalized -> DumbbellLoad.Pair
        "dumbbell" in normalized -> DumbbellLoad.Single
        else -> DumbbellLoad.None
    }
}

sealed interface WeightInput {
    data object Blank : WeightInput
    data class Valid(val kg: Double) : WeightInput
    data object Invalid : WeightInput
}

private val WEIGHT_DECIMAL_PATTERN = Regex("""^([0-9]+(\.[0-9]+)?|\.[0-9]+)$""")

internal fun isValidWeightKg(weightKg: Double): Boolean = weightKg.isFinite() && weightKg > 0.0

fun parseWeightKg(raw: String): WeightInput {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return WeightInput.Blank
    val normalized = trimmed.replace(',', '.')
    if (!WEIGHT_DECIMAL_PATTERN.matches(normalized)) return WeightInput.Invalid
    val value = normalized.toDoubleOrNull() ?: return WeightInput.Invalid
    return if (isValidWeightKg(value)) WeightInput.Valid(value) else WeightInput.Invalid
}

fun isValidWeightDraft(raw: String): Boolean {
    var separators = 0
    for (ch in raw) {
        when (ch) {
            in '0'..'9' -> Unit
            '.', ',' -> {
                separators++
                if (separators > 1) return false
            }
            else -> return false
        }
    }
    return true
}

@Serializable
data class Exercise(val name: String, val equipment: String, val sets: Int, val target: Int) {
    fun dumbbellLoad(): DumbbellLoad = dumbbellLoadFromEquipment(equipment)
}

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

    fun exerciseNamed(name: String): Exercise? =
        exercises.firstOrNull { it.name.equals(name, ignoreCase = true) }

    fun dumbbellLoadFor(exerciseName: String): DumbbellLoad {
        val matched = exerciseNamed(exerciseName)
        if (matched != null) return matched.dumbbellLoad()
        return exerciseGuide(exerciseName)?.equipment?.let(::dumbbellLoadFromEquipment) ?: DumbbellLoad.None
    }
}

data class Prescription(val exercise: Exercise, val number: Int)

val fullBody = Routine(
    id = "full-body",
    name = "Full body strength",
    exercises = listOf(
        Exercise("Goblet squat", "Dumbbell", 3, 10),
        Exercise("Dumbbell floor press", "Dumbbells & mat", 3, 8),
        Exercise("Glute bridge", "Exercise mat", 3, 12),
    ),
)

val upperBody = Routine(
    id = "upper-body",
    name = "Upper body push & pull",
    exercises = listOf(
        Exercise("Push-up on handles", "Push-up handles", 3, 10),
        Exercise("Chest expander pull-apart", "Chest expander band", 3, 12),
        Exercise("Bent-over dumbbell row", "Dumbbells", 3, 10),
    ),
)

val lowerBodyCore = Routine(
    id = "lower-body-core",
    name = "Lower body & core",
    exercises = listOf(
        Exercise("Dumbbell Romanian deadlift", "Dumbbells", 3, 10),
        Exercise("Ankle-weight donkey kick", "Ankle weights & mat", 3, 12),
        Exercise("Dead bug", "Exercise mat", 3, 12),
    ),
)

val fullBodyStability = Routine(
    id = "full-body-b",
    name = "Full body stability",
    exercises = listOf(
        Exercise("Dumbbell reverse lunge", "Dumbbells", 3, 10),
        Exercise("Dumbbell overhead press", "Dumbbells", 3, 8),
        Exercise("Bird dog", "Exercise mat", 3, 12),
    ),
)

val upperBodyShoulders = Routine(
    id = "upper-body-b",
    name = "Upper body shoulders & arms",
    exercises = listOf(
        Exercise("Diamond push-up on handles", "Push-up handles", 3, 8),
        Exercise("Chest expander bicep curl", "Chest expander band", 3, 12),
        Exercise("Dumbbell lateral raise", "Dumbbells", 3, 12),
    ),
)

val lowerBodyGlutesCore = Routine(
    id = "lower-body-core-b",
    name = "Glutes, legs & core",
    exercises = listOf(
        Exercise("Dumbbell sumo squat", "Dumbbell", 3, 10),
        Exercise("Ankle-weight side-lying leg lift", "Ankle weights & mat", 3, 12),
        Exercise("Bicycle crunch", "Exercise mat", 3, 12),
    ),
)

val catalogRoutines: List<Routine> = listOf(
    fullBody,
    upperBody,
    lowerBodyCore,
    fullBodyStability,
    upperBodyShoulders,
    lowerBodyGlutesCore,
)

data class PlannedDay(val day: DayOfWeek, val routine: Routine?)

data class WeeklyPlanTemplate(
    val label: String,
    val schedule: List<PlannedDay>,
    val weekNumber: Int = 1,
    val totalWeeks: Int = 1,
) {
    val routines get() = schedule.mapNotNull { it.routine }
}

private fun gcd(a: Int, b: Int): Int {
    var x = kotlin.math.abs(a)
    var y = kotlin.math.abs(b)
    while (y != 0) {
        val next = x % y
        x = y
        y = next
    }
    return x
}

fun generateWeeklyPlans(
    trainingDays: Set<DayOfWeek>,
    intensityLevel: IntensityLevel = IntensityLevel.DEFAULT,
): List<WeeklyPlanTemplate> {
    require(trainingDays.isNotEmpty()) { "At least one training day must be selected." }
    val sortedDays = trainingDays.sorted()
    val daysPerWeek = sortedDays.size
    val adaptedCatalog = catalogRoutines.map { it.withIntensity(intensityLevel) }
    val weekCount = adaptedCatalog.size / gcd(adaptedCatalog.size, daysPerWeek)
    return List(weekCount) { weekIndex ->
        val routineByDay = sortedDays.withIndex().associate { (slotOffset, day) ->
            day to adaptedCatalog[(weekIndex * daysPerWeek + slotOffset) % adaptedCatalog.size]
        }
        val schedule = DayOfWeek.entries.map { day -> PlannedDay(day, routineByDay[day]) }
        WeeklyPlanTemplate(
            label = "Week ${weekIndex + 1} of $weekCount",
            schedule = schedule,
            weekNumber = weekIndex + 1,
            totalWeeks = weekCount,
        )
    }
}

val weeklyPlans: List<WeeklyPlanTemplate> = generateWeeklyPlans(DEFAULT_TRAINING_DAYS)

val weekOnePlan: WeeklyPlanTemplate = weeklyPlans[0]

val weekTwoPlan: WeeklyPlanTemplate = weeklyPlans[1]

val routines: List<Routine> = catalogRoutines

fun weeklyPlanFor(
    date: LocalDate,
    trainingDays: Set<DayOfWeek> = DEFAULT_TRAINING_DAYS,
    epochMonday: LocalDate = DEFAULT_PLAN_EPOCH_MONDAY,
    intensityLevel: IntensityLevel = IntensityLevel.DEFAULT,
): WeeklyPlanTemplate {
    val plans = generateWeeklyPlans(trainingDays, intensityLevel)
    val weeksBetween = ChronoUnit.WEEKS.between(epochMonday, date.monday())
    val index = Math.floorMod(weeksBetween, plans.size)
    return plans[index]
}

fun weeklySchedule(
    date: LocalDate,
    trainingDays: Set<DayOfWeek> = DEFAULT_TRAINING_DAYS,
    intensityLevel: IntensityLevel = IntensityLevel.DEFAULT,
): List<PlannedDay> = weeklyPlanFor(date, trainingDays, intensityLevel = intensityLevel).schedule

fun routineFor(
    date: LocalDate,
    trainingDays: Set<DayOfWeek> = DEFAULT_TRAINING_DAYS,
    intensityLevel: IntensityLevel = IntensityLevel.DEFAULT,
): Routine? = weeklySchedule(date, trainingDays, intensityLevel)
    .firstOrNull { it.day == date.dayOfWeek }?.routine

fun nextPlannedDay(
    after: LocalDate,
    trainingDays: Set<DayOfWeek> = DEFAULT_TRAINING_DAYS,
    intensityLevel: IntensityLevel = IntensityLevel.DEFAULT,
): PlannedDay {
    for (offset in 1L..7L) {
        val candidate = after.plusDays(offset)
        val scheduled = weeklySchedule(candidate, trainingDays, intensityLevel)
            .first { it.day == candidate.dayOfWeek }
        if (scheduled.routine != null) return scheduled
    }
    error("Weekly schedule must include at least one routine")
}

fun LocalDate.monday(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

internal fun dayName(day: DayOfWeek, language: AppLanguage = AppLanguage.En): String =
    day.getDisplayName(TextStyle.FULL, language.locale)
        .replaceFirstChar { ch -> ch.titlecase(language.locale) }

internal fun shortDayName(day: DayOfWeek, language: AppLanguage = AppLanguage.En): String =
    day.getDisplayName(TextStyle.SHORT, language.locale)
        .trimEnd('.')
        .replaceFirstChar { ch -> ch.titlecase(language.locale) }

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
    val weightKg: Double? = null,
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
    val plannedDay: String? = null,
    val intensityRating: IntensityRating? = null,
) {
    val current get() = routine.setAt(sets.size)
    val performed get() = sets.count { it.reps > 0 }
    val complete get() = duration != null && performed == routine.totalSets
    val totalReps get() = sets.sumOf { it.reps.toLong() }

    fun suggestedWeightKg(): Double? {
        val activeExercise = current?.exercise ?: return null
        if (activeExercise.dumbbellLoad() == DumbbellLoad.None) return null
        return sets.lastOrNull { it.exercise == activeExercise.name }?.weightKg
    }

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

    fun confirm(reps: Int, weightKg: Double? = null): WorkoutSession {
        require(reps >= 0)
        if (weightKg != null) require(isValidWeightKg(weightKg))
        val prescription = checkNotNull(current)
        val timed = checkNotNull(timer)
        val recordedWeight = if (reps > 0 && prescription.exercise.dumbbellLoad() != DumbbellLoad.None) {
            weightKg
        } else {
            null
        }
        val logged = LoggedSet(
            prescription.exercise.name,
            prescription.number,
            timed.startedAt,
            checkNotNull(timed.duration),
            reps,
            recordedWeight,
        )
        return copy(sets = sets + logged, timer = null)
    }

    fun isFor(routine: Routine, monday: LocalDate): Boolean =
        this.routine.id == routine.id && this.monday == monday.toString()

    fun finish(now: Long): WorkoutSession {
        check(duration == null && timer == null)
        return copy(duration = elapsed(now))
    }
}

fun List<WorkoutSession>.isComplete(routine: Routine, monday: LocalDate) = any {
    it.isFor(routine, monday) && it.complete
}

fun List<WorkoutSession>.completedRoutineCount(plan: List<Routine>, monday: LocalDate): Int =
    plan.count { isComplete(it, monday) }

fun List<WorkoutSession>.isPlannedDayComplete(
    schedule: List<PlannedDay>,
    planned: PlannedDay,
    monday: LocalDate,
): Boolean {
    val routine = planned.routine ?: return false
    val occurrences = schedule.filter { it.routine?.id == routine.id }
    if (occurrences.size <= 1) {
        return any { it.isFor(routine, monday) && it.complete }
    }
    val matching = filter { it.isFor(routine, monday) && it.complete }
    if (matching.any { it.plannedDay == planned.day.name }) return true
    val occurrenceNames = occurrences.map { it.day.name }.toSet()
    val unmatchedOccurrences = occurrences.filter { occ ->
        matching.none { it.plannedDay == occ.day.name }
    }
    val fallbackCredits = matching
        .filter { it.plannedDay !in occurrenceNames }
        .map { it.plannedDay }
        .distinct()
        .size
    val unmatchedIndex = unmatchedOccurrences.indexOfFirst { it.day == planned.day }
    return unmatchedIndex in 0 until fallbackCredits
}

fun List<WorkoutSession>.completedPlannedDayCount(
    schedule: List<PlannedDay>,
    monday: LocalDate,
): Int = schedule.count { isPlannedDayComplete(schedule, it, monday) }

fun activePlannedDay(
    schedule: List<PlannedDay>,
    active: WorkoutSession?,
    monday: LocalDate,
    history: List<WorkoutSession>,
    today: DayOfWeek,
): DayOfWeek? {
    if (active == null || active.monday != monday.toString()) return null
    val matching = schedule.filter { it.routine?.id == active.routine.id }
    if (matching.isEmpty()) return null
    if (matching.size == 1) return matching.single().day
    if (active.plannedDay != null) {
        matching.firstOrNull { it.day.name == active.plannedDay }?.let { return it.day }
    }
    matching.firstOrNull { it.day == today }?.let { return it.day }
    return matching.firstOrNull { !history.isPlannedDayComplete(schedule, it, monday) }?.day
        ?: matching.last().day
}
