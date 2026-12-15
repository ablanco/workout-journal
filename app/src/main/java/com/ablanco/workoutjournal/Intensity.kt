package com.ablanco.workoutjournal

enum class IntensityRating(val levelStep: Int) {
    VeryEasy(1),
    Easy(1),
    Moderate(0),
    Hard(-1),
    Exhausting(-1);

    companion object {
        fun fromStorageName(name: String?): IntensityRating? {
            val trimmed = name?.trim()
            if (trimmed.isNullOrEmpty()) return null
            return entries.firstOrNull { it.name == trimmed }
        }
    }
}

enum class IntensityLevel(
    val number: Int,
    val setsPerExercise: Int,
    val repDelta: Int,
) {
    Level1(number = 1, setsPerExercise = 2, repDelta = -2),
    Level2(number = 2, setsPerExercise = 2, repDelta = 0),
    Level3(number = 3, setsPerExercise = 3, repDelta = -2),
    Level4(number = 4, setsPerExercise = 3, repDelta = 0),
    Level5(number = 5, setsPerExercise = 3, repDelta = 2),
    Level6(number = 6, setsPerExercise = 4, repDelta = 0),
    Level7(number = 7, setsPerExercise = 4, repDelta = 2);

    val isDefault: Boolean get() = this == DEFAULT

    companion object {
        val MIN: IntensityLevel = Level1
        val MAX: IntensityLevel = Level7
        val DEFAULT: IntensityLevel = Level4

        fun fromNumber(number: Int): IntensityLevel? =
            entries.firstOrNull { it.number == number }
    }
}

fun adjustIntensityLevel(
    current: IntensityLevel,
    rating: IntensityRating?,
): IntensityLevel {
    if (rating == null) return current
    val targetIndex = (current.ordinal + rating.levelStep)
        .coerceIn(IntensityLevel.MIN.ordinal, IntensityLevel.MAX.ordinal)
    return IntensityLevel.entries[targetIndex]
}

fun Exercise.withIntensity(level: IntensityLevel): Exercise = copy(
    sets = level.setsPerExercise,
    target = (target + level.repDelta).coerceAtLeast(1),
)

fun Routine.withIntensity(level: IntensityLevel): Routine = copy(
    exercises = exercises.map { it.withIntensity(level) },
)
