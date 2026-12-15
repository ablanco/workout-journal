package com.ablanco.workoutjournal

data class RoutineOption(
    val id: String,
    val routine: Routine,
    val completedCount: Int,
)

data class RoutineChartPoint(
    val sessionId: Long,
    val startedAt: Long,
    val durationMillis: Long,
    val totalReps: Long,
    val targetReps: Long,
)

fun chartRoutineOptions(
    history: List<WorkoutSession>,
    catalog: List<Routine> = catalogRoutines,
): List<RoutineOption> {
    val completedCounts = history
        .filter { it.complete }
        .groupingBy { it.routine.id }
        .eachCount()

    val catalogIds = catalog.mapTo(mutableSetOf()) { it.id }
    val catalogOptions = catalog.map { routine ->
        RoutineOption(
            id = routine.id,
            routine = routine,
            completedCount = completedCounts[routine.id] ?: 0,
        )
    }

    val legacyLatestById = linkedMapOf<String, WorkoutSession>()
    history
        .filter { it.routine.id !in catalogIds }
        .sortedWith(compareBy<WorkoutSession>({ it.startedAt }, { it.id }).reversed())
        .forEach { session ->
            legacyLatestById.putIfAbsent(session.routine.id, session)
        }

    val legacyOptions = legacyLatestById.values.map { session ->
        RoutineOption(
            id = session.routine.id,
            routine = session.routine,
            completedCount = completedCounts[session.routine.id] ?: 0,
        )
    }

    return catalogOptions + legacyOptions
}

fun defaultChartRoutineId(
    history: List<WorkoutSession>,
    options: List<RoutineOption>,
    currentSelectedId: String? = null,
): String {
    require(options.isNotEmpty()) { "At least one routine option is required." }
    if (currentSelectedId != null && options.any { it.id == currentSelectedId }) {
        return currentSelectedId
    }
    val mostRecentCompletedId = history
        .filter { it.complete }
        .maxWithOrNull(compareBy<WorkoutSession>({ it.startedAt }, { it.id }))
        ?.routine
        ?.id
    if (mostRecentCompletedId != null && options.any { it.id == mostRecentCompletedId }) {
        return mostRecentCompletedId
    }
    return options.first().id
}

fun routineChartPoints(
    history: List<WorkoutSession>,
    routineId: String,
): List<RoutineChartPoint> = history
    .filter { it.routine.id == routineId && it.complete }
    .sortedWith(compareBy<WorkoutSession>({ it.startedAt }, { it.id }))
    .map { session ->
        RoutineChartPoint(
            sessionId = session.id,
            startedAt = session.startedAt,
            durationMillis = checkNotNull(session.duration),
            totalReps = session.totalReps,
            targetReps = session.routine.targetReps,
        )
    }

fun resolveSelectedPointIndex(
    points: List<RoutineChartPoint>,
    selectedSessionId: Long?,
): Int? {
    if (points.isEmpty()) return null
    if (selectedSessionId != null) {
        val index = points.indexOfFirst { it.sessionId == selectedSessionId }
        if (index >= 0) return index
    }
    return points.lastIndex
}

data class DurationAxisScale(
    val minMillis: Long,
    val maxMillis: Long,
    val ticks: List<Long>,
)

data class ChartCoordinate(
    val xFraction: Float,
    val yFraction: Float,
)

data class DurationChartLayout(
    val scale: DurationAxisScale,
    val coordinates: List<ChartCoordinate>,
)

data class ChartPixelPoint(
    val x: Float,
    val y: Float,
)

private val durationAxisSteps = listOf(
    15_000L,
    30_000L,
    60_000L,
    120_000L,
    300_000L,
    600_000L,
    900_000L,
    1_800_000L,
    3_600_000L,
)

fun computeDurationChartLayout(points: List<RoutineChartPoint>): DurationChartLayout? {
    if (points.isEmpty()) return null

    val rawMin = points.minOf { it.durationMillis }.coerceAtLeast(0L)
    val rawMax = points.maxOf { it.durationMillis }.coerceAtLeast(0L)

    val targetLo: Long
    val targetHi: Long
    if (rawMin == rawMax) {
        val pad = maxOf((rawMax * 0.15).toLong(), 30_000L)
        targetLo = (rawMin - pad).coerceAtLeast(0L)
        targetHi = maxOf(rawMax + pad, targetLo + 60_000L)
    } else {
        val span = rawMax - rawMin
        val pad = maxOf((span * 0.12).toLong(), 15_000L)
        targetLo = (rawMin - pad).coerceAtLeast(0L)
        targetHi = rawMax + pad
    }

    val approxHalfSpan = ((targetHi - targetLo) / 2L).coerceAtLeast(15_000L)
    val stepTarget = (approxHalfSpan / 3L).coerceAtLeast(15_000L)
    val step = durationAxisSteps.firstOrNull { it >= stepTarget }
        ?: (((stepTarget + 3_599_999L) / 3_600_000L) * 3_600_000L)

    val minMillis = (targetLo / step) * step
    var maxMillis = ((targetHi + step - 1L) / step) * step
    if (maxMillis <= minMillis) {
        maxMillis = minMillis + 2L * step
    }
    if (((maxMillis - minMillis) / step) % 2L != 0L) {
        maxMillis += step
    }

    val midMillis = minMillis + (maxMillis - minMillis) / 2L
    val scale = DurationAxisScale(
        minMillis = minMillis,
        maxMillis = maxMillis,
        ticks = listOf(minMillis, midMillis, maxMillis),
    )

    val range = (maxMillis - minMillis).toFloat()
    val coordinates = points.mapIndexed { index, point ->
        val xFraction = if (points.size == 1) 0.5f else index.toFloat() / (points.size - 1).toFloat()
        val clamped = point.durationMillis.coerceIn(minMillis, maxMillis)
        val yFraction = ((maxMillis - clamped).toFloat() / range).coerceIn(0f, 1f)
        ChartCoordinate(xFraction = xFraction, yFraction = yFraction)
    }

    return DurationChartLayout(scale = scale, coordinates = coordinates)
}

fun nearestChartPointIndex(
    tapX: Float,
    tapY: Float,
    points: List<ChartPixelPoint>,
    maxHorizontalDistancePx: Float? = null,
): Int? {
    if (points.isEmpty()) return null
    var bestIndex: Int? = null
    var bestDx = Float.POSITIVE_INFINITY
    var bestDy = Float.POSITIVE_INFINITY
    points.forEachIndexed { index, point ->
        val dx = kotlin.math.abs(tapX - point.x)
        val dy = kotlin.math.abs(tapY - point.y)
        if (maxHorizontalDistancePx != null && dx > maxHorizontalDistancePx) return@forEachIndexed
        if (dx < bestDx || (dx == bestDx && dy < bestDy)) {
            bestIndex = index
            bestDx = dx
            bestDy = dy
        }
    }
    return bestIndex
}
