package com.ablanco.workoutjournal

import androidx.lifecycle.SavedStateHandle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IntensityTest {
    private val monday = LocalDate.of(2026, 12, 7)

    @Test
    fun intensityLevelsMapToConfirmedSetsAndRepDeltasWithLevelFourAsDefault() {
        assertEquals(7, IntensityLevel.entries.size)
        assertEquals(IntensityLevel.Level4, IntensityLevel.DEFAULT)
        assertEquals(IntensityLevel.Level1, IntensityLevel.MIN)
        assertEquals(IntensityLevel.Level7, IntensityLevel.MAX)
        assertTrue(IntensityLevel.Level4.isDefault)
        assertFalse(IntensityLevel.Level3.isDefault)

        val expected = listOf(
            Triple(IntensityLevel.Level1, 1, 2 to -2),
            Triple(IntensityLevel.Level2, 2, 2 to 0),
            Triple(IntensityLevel.Level3, 3, 3 to -2),
            Triple(IntensityLevel.Level4, 4, 3 to 0),
            Triple(IntensityLevel.Level5, 5, 3 to 2),
            Triple(IntensityLevel.Level6, 6, 4 to 0),
            Triple(IntensityLevel.Level7, 7, 4 to 2),
        )
        assertEquals(expected.map { it.first }, IntensityLevel.entries)

        for ((level, number, prescription) in expected) {
            val (expectedSets, expectedRepDelta) = prescription
            assertEquals("Level number for $level", number, level.number)
            assertEquals("Sets per exercise for $level", expectedSets, level.setsPerExercise)
            assertEquals("Rep delta for $level", expectedRepDelta, level.repDelta)
            assertEquals(level, IntensityLevel.fromNumber(number))
        }

        assertNull(IntensityLevel.fromNumber(0))
        assertNull(IntensityLevel.fromNumber(8))
        assertNull(IntensityLevel.fromNumber(-1))
    }

    @Test
    fun applyingIntensityLevelAdaptsAllCatalogRoutinesAndEnforcesPositiveTargetFloor() {
        // Level 4 (default) preserves every base catalog routine identically.
        for (routine in catalogRoutines) {
            assertEquals(routine, routine.withIntensity(IntensityLevel.DEFAULT))
        }

        // Full body base targets: Goblet squat (10), Dumbbell floor press (8), Glute bridge (12).
        val level1FullBody = fullBody.withIntensity(IntensityLevel.Level1)
        assertEquals(fullBody.id, level1FullBody.id)
        assertEquals(fullBody.name, level1FullBody.name)
        assertEquals(6, level1FullBody.totalSets)
        assertEquals(listOf(2, 2, 2), level1FullBody.exercises.map { it.sets })
        assertEquals(listOf(8, 6, 10), level1FullBody.exercises.map { it.target })

        val level2FullBody = fullBody.withIntensity(IntensityLevel.Level2)
        assertEquals(6, level2FullBody.totalSets)
        assertEquals(listOf(2, 2, 2), level2FullBody.exercises.map { it.sets })
        assertEquals(listOf(10, 8, 12), level2FullBody.exercises.map { it.target })

        val level3FullBody = fullBody.withIntensity(IntensityLevel.Level3)
        assertEquals(9, level3FullBody.totalSets)
        assertEquals(listOf(3, 3, 3), level3FullBody.exercises.map { it.sets })
        assertEquals(listOf(8, 6, 10), level3FullBody.exercises.map { it.target })

        val level5FullBody = fullBody.withIntensity(IntensityLevel.Level5)
        assertEquals(9, level5FullBody.totalSets)
        assertEquals(listOf(3, 3, 3), level5FullBody.exercises.map { it.sets })
        assertEquals(listOf(12, 10, 14), level5FullBody.exercises.map { it.target })

        val level6FullBody = fullBody.withIntensity(IntensityLevel.Level6)
        assertEquals(12, level6FullBody.totalSets)
        assertEquals(listOf(4, 4, 4), level6FullBody.exercises.map { it.sets })
        assertEquals(listOf(10, 8, 12), level6FullBody.exercises.map { it.target })

        val level7FullBody = fullBody.withIntensity(IntensityLevel.Level7)
        assertEquals(12, level7FullBody.totalSets)
        assertEquals(listOf(4, 4, 4), level7FullBody.exercises.map { it.sets })
        assertEquals(listOf(12, 10, 14), level7FullBody.exercises.map { it.target })

        // Every catalog routine adapts uniformly across all 7 levels with positive targets.
        for (level in IntensityLevel.entries) {
            for (routine in catalogRoutines) {
                val adapted = routine.withIntensity(level)
                assertEquals(routine.id, adapted.id)
                assertEquals(routine.name, adapted.name)
                assertEquals(routine.exercises.size * level.setsPerExercise, adapted.totalSets)
                assertEquals(
                    routine.exercises.map { it.target + level.repDelta },
                    adapted.exercises.map { it.target },
                )
                assertTrue(adapted.exercises.all { it.sets == level.setsPerExercise && it.target >= 1 })
            }
        }

        // Custom low-target exercise never drops below 1 rep even at -2 rep delta.
        val lowRepExercise = Exercise("Heavy hold", "Exercise mat", sets = 3, target = 1)
        val adaptedLowRep = lowRepExercise.withIntensity(IntensityLevel.Level1)
        assertEquals(2, adaptedLowRep.sets)
        assertEquals(1, adaptedLowRep.target)
    }

    @Test
    fun adjustIntensityLevelStepsByOnePerRatingClampsAtBoundsAndLeavesNullUnchanged() {
        assertEquals(
            listOf(
                IntensityRating.VeryEasy,
                IntensityRating.Easy,
                IntensityRating.Moderate,
                IntensityRating.Hard,
                IntensityRating.Exhausting,
            ),
            IntensityRating.entries,
        )

        // From middle level (Level 4): each rating adjusts by +1, 0, or -1.
        assertEquals(IntensityLevel.Level5, adjustIntensityLevel(IntensityLevel.Level4, IntensityRating.VeryEasy))
        assertEquals(IntensityLevel.Level5, adjustIntensityLevel(IntensityLevel.Level4, IntensityRating.Easy))
        assertEquals(IntensityLevel.Level4, adjustIntensityLevel(IntensityLevel.Level4, IntensityRating.Moderate))
        assertEquals(IntensityLevel.Level3, adjustIntensityLevel(IntensityLevel.Level4, IntensityRating.Hard))
        assertEquals(IntensityLevel.Level3, adjustIntensityLevel(IntensityLevel.Level4, IntensityRating.Exhausting))
        assertEquals(IntensityLevel.Level4, adjustIntensityLevel(IntensityLevel.Level4, null))

        // Lower bound clamping at Level 1.
        assertEquals(IntensityLevel.Level1, adjustIntensityLevel(IntensityLevel.Level1, IntensityRating.Hard))
        assertEquals(IntensityLevel.Level1, adjustIntensityLevel(IntensityLevel.Level1, IntensityRating.Exhausting))
        assertEquals(IntensityLevel.Level1, adjustIntensityLevel(IntensityLevel.Level1, IntensityRating.Moderate))
        assertEquals(IntensityLevel.Level1, adjustIntensityLevel(IntensityLevel.Level1, null))
        assertEquals(IntensityLevel.Level2, adjustIntensityLevel(IntensityLevel.Level1, IntensityRating.Easy))
        assertEquals(IntensityLevel.Level2, adjustIntensityLevel(IntensityLevel.Level1, IntensityRating.VeryEasy))

        // Upper bound clamping at Level 7.
        assertEquals(IntensityLevel.Level7, adjustIntensityLevel(IntensityLevel.Level7, IntensityRating.VeryEasy))
        assertEquals(IntensityLevel.Level7, adjustIntensityLevel(IntensityLevel.Level7, IntensityRating.Easy))
        assertEquals(IntensityLevel.Level7, adjustIntensityLevel(IntensityLevel.Level7, IntensityRating.Moderate))
        assertEquals(IntensityLevel.Level7, adjustIntensityLevel(IntensityLevel.Level7, null))
        assertEquals(IntensityLevel.Level6, adjustIntensityLevel(IntensityLevel.Level7, IntensityRating.Hard))
        assertEquals(IntensityLevel.Level6, adjustIntensityLevel(IntensityLevel.Level7, IntensityRating.Exhausting))

        // Manual override followed by ratings steps from the manually selected level.
        val manualLevel = IntensityLevel.Level2
        val afterEasy = adjustIntensityLevel(manualLevel, IntensityRating.Easy)
        val afterModerate = adjustIntensityLevel(afterEasy, IntensityRating.Moderate)
        val afterExhausting = adjustIntensityLevel(afterModerate, IntensityRating.Exhausting)
        assertEquals(IntensityLevel.Level3, afterEasy)
        assertEquals(IntensityLevel.Level3, afterModerate)
        assertEquals(IntensityLevel.Level2, afterExhausting)
    }

    @Test
    fun weeklyScheduleHelpersPropagateIntensityLevelAcrossAllRoutines() {
        val level6 = IntensityLevel.Level6
        val plans = generateWeeklyPlans(DEFAULT_TRAINING_DAYS, level6)
        assertEquals(2, plans.size)
        assertTrue(plans.flatMap { it.routines }.all { it.totalSets == 12 })

        val week1 = weeklyPlanFor(monday, DEFAULT_TRAINING_DAYS, intensityLevel = level6)
        assertEquals(fullBody.withIntensity(level6), week1.schedule.first { it.day == DayOfWeek.MONDAY }.routine)
        assertEquals(upperBody.withIntensity(level6), week1.schedule.first { it.day == DayOfWeek.WEDNESDAY }.routine)
        assertEquals(lowerBodyCore.withIntensity(level6), week1.schedule.first { it.day == DayOfWeek.FRIDAY }.routine)

        val wednesday = LocalDate.of(2026, 12, 9)
        assertEquals(upperBody.withIntensity(level6), routineFor(wednesday, DEFAULT_TRAINING_DAYS, level6))
        assertEquals(
            upperBody.withIntensity(level6),
            weeklySchedule(wednesday, DEFAULT_TRAINING_DAYS, level6).first { it.day == DayOfWeek.WEDNESDAY }.routine,
        )

        val tuesday = LocalDate.of(2026, 12, 8)
        val next = nextPlannedDay(tuesday, DEFAULT_TRAINING_DAYS, level6)
        assertEquals(DayOfWeek.WEDNESDAY, next.day)
        assertNotNull(next.routine)
        assertEquals(upperBody.withIntensity(level6), next.routine)
    }

    @Test
    fun appSettingsDefaultsAndSerializationRoundTripIntensityLevelSafely() {
        val defaults = AppSettings()
        assertEquals(IntensityLevel.DEFAULT, defaults.intensityLevel)

        for (level in IntensityLevel.entries) {
            val encoded = encodeIntensityLevel(level)
            assertEquals(level.number.toString(), encoded)
            assertEquals(level, decodeIntensityLevel(encoded))
        }

        // Whitespace around a valid level number decodes cleanly.
        assertEquals(IntensityLevel.Level6, decodeIntensityLevel(" 6 "))

        // Missing, blank, non-numeric, or out-of-range values fall back to default Level 4.
        for (invalid in listOf(null, "", "   ", "0", "8", "-1", "abc", "4.5")) {
            assertEquals(
                "Expected default Level 4 for '$invalid'",
                IntensityLevel.DEFAULT,
                decodeIntensityLevel(invalid),
            )
        }
    }

    @Test
    fun sessionConvertersAndMigrationPreserveUnratedLegacySessionsAndPerformedTargets() {
        val converters = SessionConverters()
        for (rating in IntensityRating.entries) {
            val stored = converters.intensityRatingText(rating)
            assertEquals(rating, converters.readIntensityRating(stored))
        }
        assertNull(converters.readIntensityRating(""))
        assertNull(converters.readIntensityRating("UNKNOWN_RATING"))

        assertEquals(2, MIGRATION_2_3.startVersion)
        assertEquals(3, MIGRATION_2_3.endVersion)

        // A past session performed at Level 1 (2 sets per exercise, -2 reps) keeps its targets and
        // completion status intact regardless of the current app-wide Intensity Level.
        val level1Routine = fullBody.withIntensity(IntensityLevel.Level1)
        var performed = WorkoutSession(
            id = 10L,
            routine = level1Routine,
            monday = monday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
            plannedDay = DayOfWeek.MONDAY.name,
        )
        repeat(level1Routine.totalSets) { idx ->
            val t = 2_000L + idx * 10_000L
            performed = performed.startSet(Moment(10_000L + t, t)).finishSet(t + 5_000L).confirm(8)
        }
        val legacyFinished = performed.finish(90_000L)

        assertNull(legacyFinished.intensityRating)
        assertEquals(6, legacyFinished.routine.totalSets)
        assertEquals(listOf(8, 6, 10), legacyFinished.routine.exercises.map { it.target })
        assertTrue(legacyFinished.complete)
        // Weekly credit still matches the same routine at a different Intensity Level (e.g. Level 7).
        assertTrue(listOf(legacyFinished).isComplete(fullBody.withIntensity(IntensityLevel.Level7), monday))
    }

    @Test
    fun startingSessionAppliesIntensityOnceAndManualSettingsChangesIsolateActiveSession() {
        val zone = ZoneId.of("Europe/Madrid")
        val wednesday = LocalDate.of(2026, 12, 9)
        var currentMoment = Moment(
            wallMillis = ZonedDateTime.of(monday, LocalTime.of(9, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 1_000L,
        )
        val initialSettings = AppSettings(
            language = AppLanguage.Es,
            trainingDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            reminderTimes = setOf(ReminderTime(7, 30)),
            intensityLevel = IntensityLevel.Level5,
        )
        val store = InMemorySettingsStore(initialSettings)
        val dao = FakeSessionDao()
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { zone },
            settingsStore = store,
        )

        // Passing an already-adapted routine (as WeeklyPlan UI does) must NOT double-apply Level 5 (+2 reps).
        val adaptedFullBody = fullBody.withIntensity(IntensityLevel.Level5)
        model.start(adaptedFullBody)
        val activeAtLevel5 = checkNotNull(model.active)
        assertEquals(adaptedFullBody, activeAtLevel5.routine)
        assertEquals(listOf(12, 10, 14), activeAtLevel5.routine.exercises.map { it.target })

        // Log one set, then change and reset Intensity Level in Settings while session is active.
        model.startSet(activeAtLevel5)
        currentMoment = Moment(currentMoment.wallMillis + 15_000L, 16_000L)
        model.finishSet(checkNotNull(model.active))
        model.confirm(checkNotNull(model.active), 12)
        val snapshotBeforeSettings = checkNotNull(model.active)

        model.setIntensityLevel(IntensityLevel.Level1)
        assertEquals(IntensityLevel.Level1, model.settings.intensityLevel)
        assertEquals(IntensityLevel.Level1, store.load().intensityLevel)
        // Other settings remain untouched.
        assertEquals(AppLanguage.Es, model.settings.language)
        assertEquals(initialSettings.trainingDays, model.settings.trainingDays)
        assertEquals(initialSettings.reminderTimes, model.settings.reminderTimes)
        // Active session keeps its original Level 5 prescription & logged sets untouched.
        assertEquals(snapshotBeforeSettings, model.active)

        model.resetIntensityLevel()
        assertEquals(IntensityLevel.DEFAULT, model.settings.intensityLevel)
        assertEquals(IntensityLevel.DEFAULT, store.load().intensityLevel)
        assertEquals(snapshotBeforeSettings, model.active)

        // Finish active session, set Level 6 manually, and start Wednesday passing base catalog routine:
        // start() applies Level 6 once cleanly.
        model.finish(checkNotNull(model.active))
        model.skipRating()
        model.setIntensityLevel(IntensityLevel.Level6)
        currentMoment = Moment(
            wallMillis = ZonedDateTime.of(wednesday, LocalTime.of(10, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 50_000L,
        )
        model.start(upperBody)
        val activeAtLevel6 = checkNotNull(model.active)
        assertEquals(upperBody.withIntensity(IntensityLevel.Level6), activeAtLevel6.routine)
        assertEquals(12, activeAtLevel6.routine.totalSets)
    }

    @Test
    fun ratingCompletedAndPartialSessionsAdjustsLevelIdempotentlyAndSkippingLeavesLevelUnchanged() {
        val zone = ZoneId.of("Europe/Madrid")
        val wednesday = LocalDate.of(2026, 12, 9)
        val friday = LocalDate.of(2026, 12, 11)
        var currentMoment = Moment(
            wallMillis = ZonedDateTime.of(monday, LocalTime.of(9, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 1_000L,
        )
        val store = InMemorySettingsStore()
        val dao = FakeSessionDao()
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { zone },
            settingsStore = store,
        )

        // 1) Complete Monday's workout at default Level 4 -> saved immediately with weekly credit + pending rating.
        model.start(fullBody)
        repeat(checkNotNull(model.active).routine.totalSets) {
            currentMoment = Moment(currentMoment.wallMillis + 10_000L, currentMoment.elapsedMillis + 10_000L)
            model.startSet(checkNotNull(model.active))
            currentMoment = Moment(currentMoment.wallMillis + 10_000L, currentMoment.elapsedMillis + 10_000L)
            model.finishSet(checkNotNull(model.active))
            model.confirm(checkNotNull(model.active), 10)
        }
        currentMoment = Moment(currentMoment.wallMillis + 5_000L, currentMoment.elapsedMillis + 5_000L)
        model.finish(checkNotNull(model.active))

        val completed = model.history.first()
        assertTrue(completed.complete)
        assertTrue(model.history.isComplete(fullBody, monday))
        assertNull(completed.intensityRating)
        assertEquals(Screen.Details, model.screen)
        assertEquals(completed, model.selected)
        assertEquals(completed, model.pendingRatingSession)

        // Rate as Easy -> raises Level 4 -> Level 5, saves on session, clears pending prompt.
        model.rateSession(completed.id, IntensityRating.Easy)
        assertEquals(IntensityLevel.Level5, model.settings.intensityLevel)
        assertEquals(IntensityLevel.Level5, store.load().intensityLevel)
        assertEquals(IntensityRating.Easy, model.history.first().intensityRating)
        assertEquals(IntensityRating.Easy, model.selected?.intensityRating)
        assertNull(model.pendingRatingSession)

        // Duplicate rating attempt on the same session is ignored and never double-steps Intensity Level.
        val rateCallsAfterFirst = dao.rateCalls
        model.rateSession(completed.id, IntensityRating.VeryEasy)
        assertEquals(IntensityLevel.Level5, model.settings.intensityLevel)
        assertEquals(IntensityRating.Easy, model.history.first().intensityRating)
        assertEquals(rateCallsAfterFirst, dao.rateCalls)

        // 2) Manual override to Level 2, then end Wednesday's workout early (partial) -> rate as Exhausting -> Level 1.
        model.setIntensityLevel(IntensityLevel.Level2)
        currentMoment = Moment(
            wallMillis = ZonedDateTime.of(wednesday, LocalTime.of(10, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 500_000L,
        )
        model.start(upperBody)
        assertEquals(6, checkNotNull(model.active).routine.totalSets)
        model.startSet(checkNotNull(model.active))
        currentMoment = Moment(currentMoment.wallMillis + 10_000L, currentMoment.elapsedMillis + 10_000L)
        model.finishSet(checkNotNull(model.active))
        model.confirm(checkNotNull(model.active), 8)
        currentMoment = Moment(currentMoment.wallMillis + 5_000L, currentMoment.elapsedMillis + 5_000L)
        model.finish(checkNotNull(model.active))

        val partial = model.history.first()
        assertFalse(partial.complete)
        assertFalse(model.history.isComplete(upperBody, monday))
        assertEquals(partial, model.pendingRatingSession)

        model.rateSession(partial.id, IntensityRating.Exhausting)
        assertEquals(IntensityLevel.Level1, model.settings.intensityLevel)
        assertEquals(IntensityRating.Exhausting, model.history.first().intensityRating)
        assertNull(model.pendingRatingSession)
        assertFalse(model.history.isComplete(upperBody, monday))

        // 3) Complete Friday's workout at Level 1 (6 sets) and skip rating -> saved + weekly credit, Level stays 1.
        currentMoment = Moment(
            wallMillis = ZonedDateTime.of(friday, LocalTime.of(10, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 900_000L,
        )
        model.start(lowerBodyCore)
        assertEquals(6, checkNotNull(model.active).routine.totalSets)
        repeat(checkNotNull(model.active).routine.totalSets) {
            currentMoment = Moment(currentMoment.wallMillis + 10_000L, currentMoment.elapsedMillis + 10_000L)
            model.startSet(checkNotNull(model.active))
            currentMoment = Moment(currentMoment.wallMillis + 10_000L, currentMoment.elapsedMillis + 10_000L)
            model.finishSet(checkNotNull(model.active))
            model.confirm(checkNotNull(model.active), 10)
        }
        currentMoment = Moment(currentMoment.wallMillis + 5_000L, currentMoment.elapsedMillis + 5_000L)
        model.finish(checkNotNull(model.active))

        val skippedRatingSession = model.history.first()
        assertTrue(skippedRatingSession.complete)
        assertEquals(skippedRatingSession, model.pendingRatingSession)

        model.skipRating()
        assertNull(model.pendingRatingSession)
        assertNull(model.history.first().intensityRating)
        assertEquals(IntensityLevel.Level1, model.settings.intensityLevel)
        assertTrue(model.history.isComplete(lowerBodyCore, monday))
        assertEquals(Screen.Details, model.screen)
        assertEquals(skippedRatingSession, model.selected)
    }

    @Test
    fun pendingRatingSurvivesProcessDeathAndHandlesStorageFailureCleanly() {
        val zone = ZoneId.of("Europe/Madrid")
        val startWall = ZonedDateTime.of(monday, LocalTime.of(9, 0), zone).toInstant().toEpochMilli()
        val unratedSaved = WorkoutSession(
            id = 7L,
            routine = fullBody,
            monday = monday.toString(),
            startedAt = startWall,
            startedElapsed = 1_000L,
            duration = 60_000L,
            plannedDay = DayOfWeek.MONDAY.name,
            intensityRating = null,
        )
        val dao = FakeSessionDao(listOf(unratedSaved))
        val savedState = SavedStateHandle(mapOf(JournalViewModel.PENDING_RATING_SESSION_KEY to unratedSaved.id))
        val store = InMemorySettingsStore(AppSettings(intensityLevel = IntensityLevel.Level4))

        val restored = JournalViewModel(
            dao = dao,
            savedState = savedState,
            scope = CoroutineScope(Dispatchers.Unconfined),
            zone = { zone },
            settingsStore = store,
        )

        assertEquals(unratedSaved, restored.pendingRatingSession)
        assertEquals(unratedSaved, restored.selected)
        assertEquals(Screen.Details, restored.screen)

        // Storage error on rating preserves Intensity Level and keeps pendingRatingSession for retry or skip.
        dao.failRate = true
        restored.rateSession(unratedSaved.id, IntensityRating.Hard)
        assertTrue(restored.error)
        assertEquals(IntensityLevel.Level4, restored.settings.intensityLevel)
        assertNull(restored.history.single().intensityRating)
        assertEquals(unratedSaved, restored.pendingRatingSession)

        // Retry succeeds after dismissing error.
        restored.dismissError()
        dao.failRate = false
        restored.rateSession(unratedSaved.id, IntensityRating.Hard)
        assertFalse(restored.error)
        assertEquals(IntensityLevel.Level3, restored.settings.intensityLevel)
        assertEquals(IntensityRating.Hard, restored.history.single().intensityRating)
        assertNull(restored.pendingRatingSession)
        assertNull(savedState.get<Long>(JournalViewModel.PENDING_RATING_SESSION_KEY))

        // Restoring with a stale/already-rated pending ID clears it and lands on Plan.
        val staleState = SavedStateHandle(mapOf(JournalViewModel.PENDING_RATING_SESSION_KEY to unratedSaved.id))
        val restoredStale = JournalViewModel(
            dao = dao,
            savedState = staleState,
            scope = CoroutineScope(Dispatchers.Unconfined),
            zone = { zone },
            settingsStore = store,
        )
        assertNull(restoredStale.pendingRatingSession)
        assertNull(staleState.get<Long>(JournalViewModel.PENDING_RATING_SESSION_KEY))
        assertEquals(Screen.Plan, restoredStale.screen)
    }

    @Test
    fun localizedIntensityCopyCoversAllRatingsLevelsPreviewsAndSettingsInEnglishAndSpanish() {
        val en = appStrings(AppLanguage.En)
        val es = appStrings(AppLanguage.Es)

        // Exact confirmed Settings readout examples.
        assertEquals("Level 4 of 7 — Standard", en.intensityLevelReadout(IntensityLevel.Level4))
        assertEquals("Nivel 4 de 7 — Estándar", es.intensityLevelReadout(IntensityLevel.Level4))

        // All 7 levels have distinct, non-blank EN & ES labels, readouts, and prescription previews.
        val enLevelNames = IntensityLevel.entries.map { en.intensityLevelName(it) }
        val esLevelNames = IntensityLevel.entries.map { es.intensityLevelName(it) }
        assertEquals(7, enLevelNames.toSet().size)
        assertEquals(7, esLevelNames.toSet().size)

        for (level in IntensityLevel.entries) {
            assertTrue(en.intensityLevelName(level).isNotBlank())
            assertTrue(es.intensityLevelName(level).isNotBlank())
            assertTrue(en.intensityLevelReadout(level).contains("${level.number} of 7"))
            assertTrue(es.intensityLevelReadout(level).contains("${level.number} de 7"))
            assertTrue(en.intensityPrescriptionSummary(level).contains("${level.setsPerExercise}"))
            assertTrue(es.intensityPrescriptionSummary(level).contains("${level.setsPerExercise}"))
            assertTrue(en.intensityExampleTargets(level).contains("${level.setsPerExercise * 3}"))
            assertTrue(es.intensityExampleTargets(level).contains("${level.setsPerExercise * 3}"))
        }
        assertTrue(en.intensityExampleTargets(IntensityLevel.Level1).contains("6 / 8 / 10"))
        assertTrue(en.intensityExampleTargets(IntensityLevel.Level4).contains("8 / 10 / 12"))
        assertTrue(en.intensityExampleTargets(IntensityLevel.Level7).contains("10 / 12 / 14"))

        // All 5 ratings have distinct, non-blank accessible text labels in EN & ES.
        val enRatingLabels = IntensityRating.entries.map { en.intensityRatingLabel(it) }
        val esRatingLabels = IntensityRating.entries.map { es.intensityRatingLabel(it) }
        assertEquals(5, enRatingLabels.toSet().size)
        assertEquals(5, esRatingLabels.toSet().size)
        for (rating in IntensityRating.entries) {
            assertTrue(en.intensityRatingLabel(rating).isNotBlank())
            assertTrue(es.intensityRatingLabel(rating).isNotBlank())
            assertTrue(en.intensityRecordedLabel(rating).contains(en.intensityRatingLabel(rating)))
            assertTrue(es.intensityRecordedLabel(rating).contains(es.intensityRatingLabel(rating)))
            for (level in listOf(IntensityLevel.Level1, IntensityLevel.Level4, IntensityLevel.Level7)) {
                assertTrue(en.intensityRatingEffect(level, rating).isNotBlank())
                assertTrue(es.intensityRatingEffect(level, rating).isNotBlank())
                assertTrue(en.intensityRatingPreview(level, rating).isNotBlank())
                assertTrue(es.intensityRatingPreview(level, rating).isNotBlank())
            }
        }

        // Prompt, history exercise prescription, and settings strings are non-blank and translated.
        assertTrue(en.intensityPromptTitle.isNotBlank() && es.intensityPromptTitle.isNotBlank())
        assertTrue(en.intensityPromptSubtitle.isNotBlank() && es.intensityPromptSubtitle.isNotBlank())
        assertTrue(en.intensitySaveRating.isNotBlank() && es.intensitySaveRating.isNotBlank())
        assertTrue(en.intensitySkipRating.isNotBlank() && es.intensitySkipRating.isNotBlank())
        assertTrue(en.settingsIntensityTitle.isNotBlank() && es.settingsIntensityTitle.isNotBlank())
        assertTrue(en.settingsIntensitySubtitle.isNotBlank() && es.settingsIntensitySubtitle.isNotBlank())
        assertTrue(en.settingsIntensityReset.contains("4") && es.settingsIntensityReset.contains("4"))
        assertTrue(
            en.settingsIntensityActiveSessionNote.isNotBlank() &&
                es.settingsIntensityActiveSessionNote.isNotBlank(),
        )
        assertEquals("2 sets  ·  Target 8 reps", en.exercisePrescription(2, 8))
        assertEquals("2 series  ·  Objetivo 8 reps", es.exercisePrescription(2, 8))
    }

    @Test
    fun changingIntensityLevelKeepsTodaysActiveCardFrozenWhileUpcomingRoutinesUpdateImmediately() {
        val level4FullBody = fullBody.withIntensity(IntensityLevel.Level4)
        val activeToday = WorkoutSession(
            id = 1L,
            routine = level4FullBody,
            monday = monday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
            plannedDay = DayOfWeek.MONDAY.name,
        )

        // User raises Intensity Level from 4 to 7 while Monday's workout is still in progress.
        val updatedPlan = weeklyPlanFor(monday, DEFAULT_TRAINING_DAYS, intensityLevel = IntensityLevel.Level7)
        val mondayPlanned = updatedPlan.schedule.first { it.day == DayOfWeek.MONDAY }
        val wednesdayPlanned = updatedPlan.schedule.first { it.day == DayOfWeek.WEDNESDAY }
        val fridayPlanned = updatedPlan.schedule.first { it.day == DayOfWeek.FRIDAY }
        val scheduledToday = checkNotNull(mondayPlanned.routine)

        // Today's RoutineCard displays the active session's frozen Level 4 targets (9 sets: 10/8/12),
        // while upcoming Wednesday and Friday routines immediately show Level 7 (12 sets: base + 2).
        val displayedToday = todayCardRoutine(scheduledToday, activeToday, monday)
        assertEquals(level4FullBody, displayedToday)
        assertEquals(9, displayedToday.totalSets)
        assertEquals(listOf(10, 8, 12), displayedToday.exercises.map { it.target })

        val wednesdayStatus = dayOverviewStatus(
            wednesdayPlanned,
            history = emptyList(),
            active = activeToday,
            monday = monday,
            schedule = updatedPlan.schedule,
            today = DayOfWeek.MONDAY,
        )
        val fridayStatus = dayOverviewStatus(
            fridayPlanned,
            history = emptyList(),
            active = activeToday,
            monday = monday,
            schedule = updatedPlan.schedule,
            today = DayOfWeek.MONDAY,
        )
        assertEquals(DayOverviewStatus.Pending, wednesdayStatus)
        assertEquals(DayOverviewStatus.Pending, fridayStatus)
        assertEquals(
            upperBody.withIntensity(IntensityLevel.Level7),
            plannedDayRoutine(wednesdayPlanned, wednesdayStatus, activeToday),
        )
        assertEquals(
            lowerBodyCore.withIntensity(IntensityLevel.Level7),
            plannedDayRoutine(fridayPlanned, fridayStatus, activeToday),
        )

        // When viewing Wednesday while Monday's session is still active, Wednesday's Today card uses
        // the updated Level 7 routine, while expanding Monday in This Week keeps Monday's frozen Level 4 targets.
        val wednesdayScheduled = checkNotNull(wednesdayPlanned.routine)
        assertEquals(
            upperBody.withIntensity(IntensityLevel.Level7),
            todayCardRoutine(wednesdayScheduled, activeToday, monday),
        )
        val mondayStatusOnWednesday = dayOverviewStatus(
            mondayPlanned,
            history = emptyList(),
            active = activeToday,
            monday = monday,
            schedule = updatedPlan.schedule,
            today = DayOfWeek.WEDNESDAY,
        )
        assertEquals(DayOverviewStatus.InProgress, mondayStatusOnWednesday)
        assertEquals(
            level4FullBody,
            plannedDayRoutine(mondayPlanned, mondayStatusOnWednesday, activeToday),
        )

        // An active session from a previous week does not freeze this week's Today card.
        val previousWeekActive = activeToday.copy(monday = monday.minusWeeks(1).toString())
        assertEquals(scheduledToday, todayCardRoutine(scheduledToday, previousWeekActive, monday))

        // With no active session (e.g. after finishing and rating Easy -> Level 5), Today's card reflects
        // the current scheduled level so tapping Repeat starts what the card displays.
        val level5Today = checkNotNull(routineFor(monday, DEFAULT_TRAINING_DAYS, IntensityLevel.Level5))
        assertEquals(level5Today, todayCardRoutine(level5Today, active = null, monday = monday))
    }

    @Test
    fun intensityPrescriptionPreviewDerivesFromCatalogAndHandlesVaryingRoutineSizes() {
        // Default catalog: all 6 routines have 3 exercises with base targets 8, 10, 12.
        val defaultLevel1 = intensityPrescriptionPreview(IntensityLevel.Level1)
        assertEquals(
            IntensityPrescriptionPreview(
                setsPerExercise = 2,
                minTotalSets = 6,
                maxTotalSets = 6,
                targets = listOf(6, 8, 10),
            ),
            defaultLevel1,
        )
        val defaultLevel4 = intensityPrescriptionPreview(IntensityLevel.Level4)
        assertEquals(
            IntensityPrescriptionPreview(
                setsPerExercise = 3,
                minTotalSets = 9,
                maxTotalSets = 9,
                targets = listOf(8, 10, 12),
            ),
            defaultLevel4,
        )
        val defaultLevel7 = intensityPrescriptionPreview(IntensityLevel.Level7)
        assertEquals(
            IntensityPrescriptionPreview(
                setsPerExercise = 4,
                minTotalSets = 12,
                maxTotalSets = 12,
                targets = listOf(10, 12, 14),
            ),
            defaultLevel7,
        )

        // Custom updated catalog with varying exercise counts (3 vs 4) and a low-rep base target (2 reps).
        val customCatalog = listOf(
            Routine(
                id = "custom-a",
                name = "Custom A",
                exercises = listOf(
                    Exercise("Heavy hold", "Exercise mat", sets = 3, target = 2),
                    Exercise("Press", "Dumbbells", sets = 3, target = 10),
                    Exercise("Row", "Dumbbells", sets = 3, target = 15),
                ),
            ),
            Routine(
                id = "custom-b",
                name = "Custom B",
                exercises = listOf(
                    Exercise("Squat", "Dumbbell", sets = 3, target = 6),
                    Exercise("Bridge", "Exercise mat", sets = 3, target = 10),
                    Exercise("Curl", "Chest expander band", sets = 3, target = 12),
                    Exercise("Core", "Exercise mat", sets = 3, target = 15),
                ),
            ),
        )
        val customLevel1 = intensityPrescriptionPreview(IntensityLevel.Level1, customCatalog)
        assertEquals(
            IntensityPrescriptionPreview(
                setsPerExercise = 2,
                minTotalSets = 6,
                maxTotalSets = 8,
                targets = listOf(1, 4, 8, 10, 13),
            ),
            customLevel1,
        )
        val customLevel4 = intensityPrescriptionPreview(IntensityLevel.Level4, customCatalog)
        assertEquals(
            IntensityPrescriptionPreview(
                setsPerExercise = 3,
                minTotalSets = 9,
                maxTotalSets = 12,
                targets = listOf(2, 6, 10, 12, 15),
            ),
            customLevel4,
        )

        val en = appStrings(AppLanguage.En)
        val es = appStrings(AppLanguage.Es)
        assertEquals(
            "9–12 sets per routine  ·  Example targets: 2 / 6 / 10 / 12 / 15 reps",
            en.intensityExampleTargets(IntensityLevel.Level4, customCatalog),
        )
        assertEquals(
            "9–12 series por rutina  ·  Objetivos de ejemplo: 2 / 6 / 10 / 12 / 15 reps",
            es.intensityExampleTargets(IntensityLevel.Level4, customCatalog),
        )
    }

    @Test
    fun intensityAdjustmentOutcomeClassifiesAllOutcomesAndRoutineExerciseNamedMatchesCaseInsensitively() {
        // Middle level (Level 4)
        assertEquals(
            IntensityAdjustmentOutcome.Raised,
            intensityAdjustmentOutcome(IntensityLevel.Level4, IntensityRating.VeryEasy),
        )
        assertEquals(
            IntensityAdjustmentOutcome.Raised,
            intensityAdjustmentOutcome(IntensityLevel.Level4, IntensityRating.Easy),
        )
        assertEquals(
            IntensityAdjustmentOutcome.Unchanged,
            intensityAdjustmentOutcome(IntensityLevel.Level4, IntensityRating.Moderate),
        )
        assertEquals(
            IntensityAdjustmentOutcome.Lowered,
            intensityAdjustmentOutcome(IntensityLevel.Level4, IntensityRating.Hard),
        )
        assertEquals(
            IntensityAdjustmentOutcome.Lowered,
            intensityAdjustmentOutcome(IntensityLevel.Level4, IntensityRating.Exhausting),
        )

        // Minimum bound (Level 1)
        assertEquals(
            IntensityAdjustmentOutcome.AtMin,
            intensityAdjustmentOutcome(IntensityLevel.Level1, IntensityRating.Hard),
        )
        assertEquals(
            IntensityAdjustmentOutcome.AtMin,
            intensityAdjustmentOutcome(IntensityLevel.Level1, IntensityRating.Exhausting),
        )
        assertEquals(
            IntensityAdjustmentOutcome.Unchanged,
            intensityAdjustmentOutcome(IntensityLevel.Level1, IntensityRating.Moderate),
        )
        assertEquals(
            IntensityAdjustmentOutcome.Raised,
            intensityAdjustmentOutcome(IntensityLevel.Level1, IntensityRating.Easy),
        )

        // Maximum bound (Level 7)
        assertEquals(
            IntensityAdjustmentOutcome.AtMax,
            intensityAdjustmentOutcome(IntensityLevel.Level7, IntensityRating.VeryEasy),
        )
        assertEquals(
            IntensityAdjustmentOutcome.AtMax,
            intensityAdjustmentOutcome(IntensityLevel.Level7, IntensityRating.Easy),
        )
        assertEquals(
            IntensityAdjustmentOutcome.Unchanged,
            intensityAdjustmentOutcome(IntensityLevel.Level7, IntensityRating.Moderate),
        )
        assertEquals(
            IntensityAdjustmentOutcome.Lowered,
            intensityAdjustmentOutcome(IntensityLevel.Level7, IntensityRating.Hard),
        )

        // Routine.exerciseNamed matches case-insensitively and returns null for unknown names.
        assertEquals(fullBody.exercises[0], fullBody.exerciseNamed("goblet squat"))
        assertEquals(fullBody.exercises[1], fullBody.exerciseNamed("DUMBBELL FLOOR PRESS"))
        assertNull(fullBody.exerciseNamed("Nonexistent exercise"))
    }
}
