package com.ablanco.workoutjournal

import androidx.lifecycle.SavedStateHandle
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineStatsTest {
    private val madrid = ZoneId.of("Europe/Madrid")

    private fun epochMillis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        zone: ZoneId = madrid,
    ): Long = ZonedDateTime.of(year, month, day, hour, minute, second, 0, zone)
        .toInstant()
        .toEpochMilli()

    private fun savedSession(
        id: Long,
        routine: Routine = fullBody,
        startedAt: Long,
        durationMillis: Long,
        repsPerSet: List<Int> = List(routine.totalSets) { 10 },
        monday: LocalDate = LocalDate.of(2026, 12, 7),
    ): WorkoutSession {
        val sets = repsPerSet.mapIndexed { index, reps ->
            val prescription = checkNotNull(routine.setAt(index))
            LoggedSet(
                exercise = prescription.exercise.name,
                number = prescription.number,
                startedAt = startedAt + index * 60_000L,
                duration = 30_000L,
                reps = reps,
            )
        }
        return WorkoutSession(
            id = id,
            routine = routine,
            monday = monday.toString(),
            startedAt = startedAt,
            startedElapsed = 1_000L,
            sets = sets,
            duration = durationMillis,
        )
    }

    @Test
    fun routineChartPointsOrdersChronologicallyKeepsRepeatsSeparateAndFiltersPartialSessions() {
        val t1 = epochMillis(2026, 12, 7, 8, 0)
        val t2 = epochMillis(2026, 12, 7, 18, 30) // same-day repeat
        val t3 = epochMillis(2026, 12, 9, 9, 15)

        val firstCompleted = savedSession(
            id = 10,
            routine = fullBody,
            startedAt = t1,
            durationMillis = 1_200_000L, // 20:00
            repsPerSet = List(fullBody.totalSets) { 10 }, // 90 reps
        )
        val sameDayRepeatBelowTarget = savedSession(
            id = 11,
            routine = fullBody,
            startedAt = t2,
            durationMillis = 1_050_000L, // 17:30
            repsPerSet = List(fullBody.totalSets) { 1 }, // 9 reps (< target 90), still complete
        )
        val skippedSetPartial = savedSession(
            id = 12,
            routine = fullBody,
            startedAt = epochMillis(2026, 12, 8, 8, 0),
            durationMillis = 900_000L,
            repsPerSet = List(fullBody.totalSets) { if (it == 4) 0 else 10 },
        )
        val endedEarlyPartial = savedSession(
            id = 13,
            routine = fullBody,
            startedAt = epochMillis(2026, 12, 8, 19, 0),
            durationMillis = 300_000L,
            repsPerSet = listOf(10, 10),
        )
        val otherRoutineCompleted = savedSession(
            id = 14,
            routine = upperBody,
            startedAt = epochMillis(2026, 12, 8, 12, 0),
            durationMillis = 1_100_000L,
            repsPerSet = List(upperBody.totalSets) { 8 },
        )
        val laterCompleted = savedSession(
            id = 15,
            routine = fullBody,
            startedAt = t3,
            durationMillis = 990_000L, // 16:30
            repsPerSet = List(fullBody.totalSets) { 12 }, // 108 reps
        )

        // Room returns newest-first (id DESC)
        val history = listOf(
            laterCompleted,
            otherRoutineCompleted,
            endedEarlyPartial,
            skippedSetPartial,
            sameDayRepeatBelowTarget,
            firstCompleted,
        )

        val points = routineChartPoints(history, fullBody.id)

        assertEquals(
            listOf(
                RoutineChartPoint(
                    sessionId = 10,
                    startedAt = t1,
                    durationMillis = 1_200_000L,
                    totalReps = 90L,
                ),
                RoutineChartPoint(
                    sessionId = 11,
                    startedAt = t2,
                    durationMillis = 1_050_000L,
                    totalReps = 9L,
                ),
                RoutineChartPoint(
                    sessionId = 15,
                    startedAt = t3,
                    durationMillis = 990_000L,
                    totalReps = 108L,
                ),
            ),
            points,
        )

        // Routine with zero completed sessions returns empty list
        assertEquals(emptyList<RoutineChartPoint>(), routineChartPoints(history, lowerBodyCore.id))
    }

    @Test
    fun chartRoutineOptionsIncludesCatalogOrderCountsCompletedAndAppendsLegacyRoutines() {
        val legacyOld = Routine(
            id = "legacy-kettlebell",
            name = "Legacy kettlebell v1",
            exercises = listOf(Exercise("Kettlebell swing", "Kettlebell", 2, 15)),
        )
        val legacyNew = legacyOld.copy(name = "Legacy kettlebell v2")

        val history = listOf(
            savedSession(
                id = 3,
                routine = upperBody,
                startedAt = epochMillis(2026, 12, 10, 9, 0),
                durationMillis = 1_000_000L,
                repsPerSet = listOf(10), // partial -> should not increment completedCount
            ),
            savedSession(
                id = 2,
                routine = legacyNew,
                startedAt = epochMillis(2026, 12, 9, 9, 0),
                durationMillis = 600_000L,
                repsPerSet = listOf(15, 15),
            ),
            savedSession(
                id = 1,
                routine = legacyOld,
                startedAt = epochMillis(2026, 12, 8, 9, 0),
                durationMillis = 660_000L,
                repsPerSet = listOf(12, 12),
            ),
            savedSession(
                id = 4,
                routine = fullBody,
                startedAt = epochMillis(2026, 12, 7, 9, 0),
                durationMillis = 1_200_000L,
                repsPerSet = List(fullBody.totalSets) { 10 },
            ),
        )

        val options = chartRoutineOptions(history)

        assertEquals(
            catalogRoutines.map { it.id } + "legacy-kettlebell",
            options.map { it.id },
        )
        assertEquals(1, options.first { it.id == fullBody.id }.completedCount)
        assertEquals(0, options.first { it.id == upperBody.id }.completedCount)
        val legacyOption = options.last()
        assertEquals("Legacy kettlebell v2", legacyOption.routine.name)
        assertEquals(2, legacyOption.completedCount)
        assertEquals(2, routineChartPoints(history, legacyOption.id).size)
    }

    @Test
    fun defaultChartRoutineIdPicksMostRecentlyCompletedAndPreservesValidSelection() {
        val emptyOptions = chartRoutineOptions(emptyList())
        assertEquals(fullBody.id, defaultChartRoutineId(emptyList(), emptyOptions))

        val partialOnly = listOf(
            savedSession(
                id = 1,
                routine = lowerBodyCore,
                startedAt = epochMillis(2026, 12, 10, 9, 0),
                durationMillis = 400_000L,
                repsPerSet = listOf(10),
            ),
        )
        assertEquals(
            fullBody.id,
            defaultChartRoutineId(partialOnly, chartRoutineOptions(partialOnly)),
        )

        val mixed = listOf(
            savedSession(
                id = 2,
                routine = lowerBodyCore,
                startedAt = epochMillis(2026, 12, 11, 9, 0),
                durationMillis = 400_000L,
                repsPerSet = listOf(10), // partial is newer, but not completed
            ),
            savedSession(
                id = 3,
                routine = upperBody,
                startedAt = epochMillis(2026, 12, 10, 18, 0),
                durationMillis = 1_100_000L,
            ),
            savedSession(
                id = 1,
                routine = fullBody,
                startedAt = epochMillis(2026, 12, 9, 8, 0),
                durationMillis = 1_200_000L,
            ),
        )
        val options = chartRoutineOptions(mixed)
        assertEquals(upperBody.id, defaultChartRoutineId(mixed, options))
        assertEquals(fullBody.id, defaultChartRoutineId(mixed, options, currentSelectedId = fullBody.id))
        assertEquals(upperBody.id, defaultChartRoutineId(mixed, options, currentSelectedId = "deleted-legacy"))
    }

    @Test
    fun deletingSessionsUpdatesChartPointsAndSelectedPointCleanly() {
        val s1 = savedSession(
            id = 1,
            routine = fullBody,
            startedAt = epochMillis(2026, 12, 7, 8, 0),
            durationMillis = 1_200_000L,
        )
        val s2 = savedSession(
            id = 2,
            routine = fullBody,
            startedAt = epochMillis(2026, 12, 9, 8, 0),
            durationMillis = 1_080_000L,
        )
        val partial = savedSession(
            id = 3,
            routine = fullBody,
            startedAt = epochMillis(2026, 12, 10, 8, 0),
            durationMillis = 300_000L,
            repsPerSet = listOf(8),
        )
        val dao = FakeSessionDao(initialSessions = listOf(partial, s2, s1))
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
        )

        val before = routineChartPoints(model.history, fullBody.id)
        assertEquals(listOf(1L, 2L), before.map { it.sessionId })
        assertEquals(1, resolveSelectedPointIndex(before, selectedSessionId = null))
        assertEquals(0, resolveSelectedPointIndex(before, selectedSessionId = 1L))

        // Delete currently selected session (s2) -> chart drops s2 and selection falls back to latest remaining (s1)
        model.deleteHistorySession(s2)
        val afterFirstDelete = routineChartPoints(model.history, fullBody.id)
        assertEquals(listOf(1L), afterFirstDelete.map { it.sessionId })
        assertEquals(0, resolveSelectedPointIndex(afterFirstDelete, selectedSessionId = 2L))

        // Delete last completed session (s1) -> chart becomes empty while partial session stays in history
        model.deleteHistorySession(s1)
        val afterSecondDelete = routineChartPoints(model.history, fullBody.id)
        assertEquals(emptyList<RoutineChartPoint>(), afterSecondDelete)
        assertNull(resolveSelectedPointIndex(afterSecondDelete, selectedSessionId = 1L))
        assertEquals(listOf(partial.id), model.history.map { it.id })
    }

    @Test
    fun computeDurationChartLayoutHandlesEmptySingleEqualZeroAndWideRanges() {
        // Empty series -> null layout
        assertNull(computeDurationChartLayout(emptyList()))

        // Single point -> finite padded Y scale, centered X
        val single = listOf(
            RoutineChartPoint(
                sessionId = 1,
                startedAt = epochMillis(2026, 12, 7, 8, 0),
                durationMillis = 600_000L, // 10:00
                totalReps = 90,
            ),
        )
        val singleLayout = checkNotNull(computeDurationChartLayout(single))
        assertEquals(3, singleLayout.scale.ticks.size)
        assertEquals(singleLayout.scale.minMillis, singleLayout.scale.ticks.first())
        assertEquals(singleLayout.scale.maxMillis, singleLayout.scale.ticks.last())
        assertEquals(
            (singleLayout.scale.minMillis + singleLayout.scale.maxMillis) / 2,
            singleLayout.scale.ticks[1],
        )
        assertTrue(singleLayout.scale.minMillis in 0L until 600_000L)
        assertTrue(singleLayout.scale.maxMillis > 600_000L)
        assertEquals(1, singleLayout.coordinates.size)
        assertEquals(0.5f, singleLayout.coordinates.single().xFraction, 0.0001f)
        assertTrue(singleLayout.coordinates.single().yFraction in 0.1f..0.9f)

        // Multiple points with identical zero duration -> no divide-by-zero, distinct X positions
        val zeros = listOf(
            RoutineChartPoint(1, epochMillis(2026, 12, 7, 8, 0), 0L, 9),
            RoutineChartPoint(2, epochMillis(2026, 12, 7, 9, 0), 0L, 18),
            RoutineChartPoint(3, epochMillis(2026, 12, 8, 8, 0), 0L, 27),
        )
        val zeroLayout = checkNotNull(computeDurationChartLayout(zeros))
        assertEquals(0L, zeroLayout.scale.minMillis)
        assertTrue(zeroLayout.scale.maxMillis > 0L)
        assertEquals(listOf(0f, 0.5f, 1f), zeroLayout.coordinates.map { it.xFraction })
        zeroLayout.coordinates.forEach { coord ->
            assertTrue(coord.yFraction.isFinite())
            assertEquals(1f, coord.yFraction, 0.0001f)
        }

        // Wide range (02:30 to 1:15:00) -> monotonic Y (longer duration is higher -> smaller yFraction)
        val wide = listOf(
            RoutineChartPoint(1, epochMillis(2026, 12, 7, 8, 0), 150_000L, 45), // 02:30
            RoutineChartPoint(2, epochMillis(2026, 12, 9, 8, 0), 1_500_000L, 80), // 25:00
            RoutineChartPoint(3, epochMillis(2026, 12, 11, 8, 0), 4_500_000L, 95), // 1:15:00
        )
        val wideLayout = checkNotNull(computeDurationChartLayout(wide))
        assertTrue(wideLayout.scale.minMillis >= 0L)
        assertTrue(wideLayout.scale.minMillis <= 150_000L)
        assertTrue(wideLayout.scale.maxMillis >= 4_500_000L)
        assertTrue(wideLayout.coordinates[0].yFraction > wideLayout.coordinates[1].yFraction)
        assertTrue(wideLayout.coordinates[1].yFraction > wideLayout.coordinates[2].yFraction)
        wideLayout.coordinates.forEach { coord ->
            assertTrue(coord.yFraction in 0f..1f)
        }
        // Ticks format cleanly with clockText (no blank labels, max shows hours)
        assertTrue(clockText(wideLayout.scale.ticks.last()).startsWith("1:"))
    }

    @Test
    fun projectChartPointsAlignsWithColumnCentersAndBounds() {
        val singleLayout = checkNotNull(
            computeDurationChartLayout(
                listOf(RoutineChartPoint(1, epochMillis(2026, 12, 7, 8, 0), 600_000L, 90)),
            ),
        )
        val singleProjected = projectChartPoints(
            layout = singleLayout,
            widthPx = 300f,
            heightPx = 200f,
            padX = 150f,
            padY = 20f,
        )
        assertEquals(1, singleProjected.size)
        assertEquals(150f, singleProjected[0].x, 0.0001f)
        assertTrue(singleProjected[0].y in 20f..180f)

        val threeLayout = DurationChartLayout(
            scale = DurationAxisScale(0L, 600_000L, listOf(0L, 300_000L, 600_000L)),
            coordinates = listOf(
                ChartCoordinate(0f, 1f),
                ChartCoordinate(0.5f, 0.5f),
                ChartCoordinate(1f, 0f),
            ),
        )
        // 3 equal slots of width 100px -> padX = 50px -> centers at 50, 150, 250
        val threeProjected = projectChartPoints(
            layout = threeLayout,
            widthPx = 300f,
            heightPx = 200f,
            padX = 50f,
            padY = 20f,
        )
        assertEquals(listOf(50f, 150f, 250f), threeProjected.map { it.x })
        assertEquals(listOf(180f, 100f, 20f), threeProjected.map { it.y })
    }

    @Test
    fun nearestChartPointIndexSelectsNearestColumnAndTieBreaksVertically() {
        assertNull(nearestChartPointIndex(10f, 10f, emptyList()))

        val points = listOf(
            ChartPixelPoint(0f, 100f),
            ChartPixelPoint(100f, 20f),
            ChartPixelPoint(200f, 80f),
        )
        // Tapping directly below a tall spike still picks that session's column
        assertEquals(1, nearestChartPointIndex(102f, 180f, points))
        assertEquals(0, nearestChartPointIndex(20f, 10f, points))
        assertEquals(2, nearestChartPointIndex(175f, 80f, points))

        // Equal horizontal distance tie-breaks by vertical proximity
        assertEquals(1, nearestChartPointIndex(50f, 30f, points))
        assertEquals(0, nearestChartPointIndex(50f, 95f, points))
    }

    @Test
    fun formatSetTimestampShowsTimeOnlyOnSameLocalDateAndDatePlusTimeAcrossMidnightAndTimezones() {
        val sessionStart = epochMillis(2026, 12, 11, 23, 55, 0, madrid)
        val sameDaySet = epochMillis(2026, 12, 11, 23, 57, 15, madrid)
        val nextDaySet = epochMillis(2026, 12, 12, 0, 5, 30, madrid)

        // Same local date -> HH:mm:ss only
        assertEquals("23:57:15", formatSetTimestamp(sameDaySet, sessionStart, AppLanguage.En, madrid))
        assertEquals("23:57:15", formatSetTimestamp(sameDaySet, sessionStart, AppLanguage.Es, madrid))

        // Different local date -> date and time in both EN and ES
        val enCrossMidnight = formatSetTimestamp(nextDaySet, sessionStart, AppLanguage.En, madrid)
        assertEquals("Dec 12, 2026  ·  00:05:30", enCrossMidnight)

        val esCrossMidnight = formatSetTimestamp(nextDaySet, sessionStart, AppLanguage.Es, madrid)
        assertTrue("Expected day in ES timestamp: $esCrossMidnight", esCrossMidnight.contains("12"))
        assertTrue("Expected year in ES timestamp: $esCrossMidnight", esCrossMidnight.contains("2026"))
        assertTrue("Expected time in ES timestamp: $esCrossMidnight", esCrossMidnight.endsWith("00:05:30"))
        assertNotEquals("00:05:30", esCrossMidnight)

        // Timezone boundary: same date in UTC (04:50 -> 05:10), crosses midnight in America/New_York (23:50 Dec 11 -> 00:10 Dec 12)
        val utc = ZoneId.of("UTC")
        val newYork = ZoneId.of("America/New_York")
        val utcSessionStart = epochMillis(2026, 12, 12, 4, 50, 0, utc)
        val utcSetStart = epochMillis(2026, 12, 12, 5, 10, 0, utc)

        assertEquals("05:10:00", formatSetTimestamp(utcSetStart, utcSessionStart, AppLanguage.En, utc))
        assertEquals(
            "Dec 12, 2026  ·  00:10:00",
            formatSetTimestamp(utcSetStart, utcSessionStart, AppLanguage.En, newYork),
        )
    }

    @Test
    fun setAverageSecondsFormatsPositiveRepsAndOmitsSkippedSets() {
        val performed = LoggedSet("Goblet squat", 1, epochMillis(2026, 12, 11, 9, 0), 15_000L, 10)
        val skipped = LoggedSet("Goblet squat", 2, epochMillis(2026, 12, 11, 9, 2), 15_000L, 0)

        assertEquals(1.5, checkNotNull(performed.averageSeconds), 0.0001)
        assertEquals("1.50 s/rep", formatSecondsPerRep(checkNotNull(performed.averageSeconds), AppLanguage.En))
        assertEquals("1,50 s/rep", formatSecondsPerRep(checkNotNull(performed.averageSeconds), AppLanguage.Es))
        assertNull(skipped.averageSeconds)
    }

    @Test
    fun chartStringsAndShortDateFormatAreLocalizedInEnglishAndSpanish() {
        val en = appStrings(AppLanguage.En)
        val es = appStrings(AppLanguage.Es)

        val enValues = listOf(
            en.progressSectionTitle,
            en.savedWorkoutsSectionTitle,
            en.chartRoutineSelectorLabel,
            en.chartDurationAxisLabel,
            en.chartNoCompletedTitle,
            en.chartNoCompletedBody,
            en.chartPartialOnlyNote,
            en.chartPreviousSession,
            en.chartNextSession,
            en.chartCompletedSessionsCount(1),
            en.chartCompletedSessionsCount(3),
            en.chartSessionPosition(2, 4),
            en.chartPointSummary("Mon, Dec 7, 2026  ·  08:00", "20:00", 90),
            en.chartAccessibilityDescription("Full body strength", 1),
            en.chartAccessibilityDescription("Full body strength", 3),
        )
        val esValues = listOf(
            es.progressSectionTitle,
            es.savedWorkoutsSectionTitle,
            es.chartRoutineSelectorLabel,
            es.chartDurationAxisLabel,
            es.chartNoCompletedTitle,
            es.chartNoCompletedBody,
            es.chartPartialOnlyNote,
            es.chartPreviousSession,
            es.chartNextSession,
            es.chartCompletedSessionsCount(1),
            es.chartCompletedSessionsCount(3),
            es.chartSessionPosition(2, 4),
            es.chartPointSummary("Lun, 7 dic 2026  ·  08:00", "20:00", 90),
            es.chartAccessibilityDescription("Fuerza de cuerpo completo", 1),
            es.chartAccessibilityDescription("Fuerza de cuerpo completo", 3),
        )

        enValues.forEach { assertTrue("Blank EN string", it.isNotBlank()) }
        esValues.forEach { assertTrue("Blank ES string", it.isNotBlank()) }
        assertNotEquals(en.progressSectionTitle, es.progressSectionTitle)
        assertNotEquals(en.chartNoCompletedTitle, es.chartNoCompletedTitle)
        assertNotEquals(en.chartCompletedSessionsCount(1), en.chartCompletedSessionsCount(2))
        assertNotEquals(es.chartCompletedSessionsCount(1), es.chartCompletedSessionsCount(2))

        val sample = epochMillis(2026, 12, 12, 10, 0, 0, madrid)
        assertEquals("Dec 12", formatTimestamp(sample, TimestampStyle.ChartShortDate, AppLanguage.En, madrid))
        val esShort = formatTimestamp(sample, TimestampStyle.ChartShortDate, AppLanguage.Es, madrid)
        assertTrue("Expected day in ES short date: $esShort", esShort.contains("12"))
        assertNotEquals("Dec 12", esShort)
    }

    @Test
    fun equalTimestampRepeatsTieBreakByIdEqualNonZeroDurationsCenterAndViewModelExposesZone() {
        val sameInstant = epochMillis(2026, 12, 10, 9, 0, 0, madrid)
        val first = savedSession(id = 20, routine = fullBody, startedAt = sameInstant, durationMillis = 900_000L)
        val second = savedSession(id = 21, routine = fullBody, startedAt = sameInstant, durationMillis = 900_000L)
        val points = routineChartPoints(listOf(second, first), fullBody.id)

        assertEquals(listOf(20L, 21L), points.map { it.sessionId })
        val layout = checkNotNull(computeDurationChartLayout(points))
        assertEquals(listOf(0f, 1f), layout.coordinates.map { it.xFraction })
        assertEquals(layout.coordinates[0].yFraction, layout.coordinates[1].yFraction, 0.0001f)
        assertTrue(layout.coordinates[0].yFraction in 0.1f..0.9f)

        val nyc = ZoneId.of("America/New_York")
        val model = JournalViewModel(
            dao = FakeSessionDao(),
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            zone = { nyc },
        )
        assertEquals(nyc, model.currentZone)
    }
}
