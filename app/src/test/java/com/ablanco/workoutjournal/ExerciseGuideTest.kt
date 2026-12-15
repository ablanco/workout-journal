package com.ablanco.workoutjournal

import androidx.lifecycle.SavedStateHandle
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.*
import org.junit.Test

class ExerciseGuideTest {
    @Test
    fun everyBuiltInExerciseHasACompleteOfflineGuide() {
        val allExercises = routines.flatMap { it.exercises }
        assertEquals(6, routines.size)
        assertEquals(18, allExercises.size)

        val guides = allExercises.map { exercise ->
            val guide = exercise.guide()
            assertNotNull("Missing guide for ${exercise.name}", guide)
            guide!!
        }

        assertEquals(allExercises.size, guides.map { it.art }.toSet().size)
        assertEquals(ExerciseArt.entries.size, guides.size)

        allExercises.zip(guides).forEach { (exercise, guide) ->
            assertEquals(exercise.name, guide.exerciseName)
            assertEquals(exercise.equipment, guide.equipment)
            assertTrue(guide.summary.isNotBlank())
            assertTrue(
                "Expected starting position instructions for ${exercise.name}",
                guide.startingPosition.instructions.isNotEmpty(),
            )
            assertTrue(guide.startingPosition.instructions.all { it.isNotBlank() })
            assertTrue(
                "Expected movement instructions for ${exercise.name}",
                guide.movement.instructions.isNotEmpty(),
            )
            assertTrue(guide.movement.instructions.all { it.isNotBlank() })
            assertTrue("Expected form cues for ${exercise.name}", guide.cues.isNotEmpty())
            assertTrue(guide.cues.all { it.isNotBlank() })
            assertTrue(guide.startingPosition.illustrationDescription.isNotBlank())
            assertTrue(guide.movement.illustrationDescription.isNotBlank())
            assertNotEquals(
                guide.startingPosition.illustrationDescription,
                guide.movement.illustrationDescription,
            )
        }
    }

    @Test
    fun builtInGuidesProvideVerifiedExternalYoutubeVideoLinks() {
        val allExercises = routines.flatMap { it.exercises }
        assertEquals(18, allExercises.size)
        val urls = allExercises.map { exercise ->
            val video = checkNotNull(exercise.guide()?.video) {
                "Expected verified technique video for ${exercise.name}"
            }
            assertTrue(video.title.isNotBlank())
            assertTrue(video.channel.isNotBlank())
            assertTrue(
                "Expected safe HTTPS YouTube URL for ${exercise.name}: ${video.url}",
                isSafeExternalVideoUrl(video.url),
            )
            assertTrue(video.url.startsWith("https://www.youtube.com/watch?v="))
            video.url
        }
        assertEquals(allExercises.size, urls.toSet().size)
    }

    @Test
    fun equipmentArtMapsEveryBuiltInExerciseRoutineAndLegacyFallback() {
        assertEquals(RoutineArt.FullBody, routineArt(fullBody))
        assertEquals(RoutineArt.UpperBody, routineArt(upperBody))
        assertEquals(RoutineArt.LowerBody, routineArt(lowerBodyCore))
        assertEquals(RoutineArt.FullBody, routineArt(fullBodyStability))
        assertEquals(RoutineArt.UpperBody, routineArt(upperBodyShoulders))
        assertEquals(RoutineArt.LowerBody, routineArt(lowerBodyGlutesCore))
        assertEquals(RoutineArt.FullBody, routineArt(Routine("custom", "Custom", emptyList())))

        assertEquals(EquipmentArt.Dumbbell, equipmentArt(Exercise("Goblet squat", "Dumbbell", 3, 10)))
        assertEquals(EquipmentArt.Pair, equipmentArt(Exercise("Dumbbell floor press", "Dumbbells & mat", 3, 8)))
        assertEquals(EquipmentArt.Mat, equipmentArt(Exercise("Glute bridge", "Exercise mat", 3, 12)))
        assertEquals(EquipmentArt.PushUpHandles, equipmentArt(Exercise("Push-up on handles", "Push-up handles", 3, 10)))
        assertEquals(EquipmentArt.ExpanderBand, equipmentArt(Exercise("Chest expander pull-apart", "Chest expander band", 3, 12)))
        assertEquals(EquipmentArt.Pair, equipmentArt(Exercise("Bent-over dumbbell row", "Dumbbells", 3, 10)))
        assertEquals(EquipmentArt.Pair, equipmentArt(Exercise("Dumbbell Romanian deadlift", "Dumbbells", 3, 10)))
        assertEquals(EquipmentArt.AnkleWeights, equipmentArt(Exercise("Ankle-weight donkey kick", "Ankle weights & mat", 3, 12)))
        assertEquals(EquipmentArt.Mat, equipmentArt(Exercise("Dead bug", "Exercise mat", 3, 12)))
        assertEquals(EquipmentArt.Pair, equipmentArt(Exercise("Dumbbell reverse lunge", "Dumbbells", 3, 10)))
        assertEquals(EquipmentArt.Pair, equipmentArt(Exercise("Dumbbell overhead press", "Dumbbells", 3, 8)))
        assertEquals(EquipmentArt.Mat, equipmentArt(Exercise("Bird dog", "Exercise mat", 3, 12)))
        assertEquals(EquipmentArt.PushUpHandles, equipmentArt(Exercise("Diamond push-up on handles", "Push-up handles", 3, 8)))
        assertEquals(EquipmentArt.ExpanderBand, equipmentArt(Exercise("Chest expander bicep curl", "Chest expander band", 3, 12)))
        assertEquals(EquipmentArt.Pair, equipmentArt(Exercise("Dumbbell lateral raise", "Dumbbells", 3, 12)))
        assertEquals(EquipmentArt.Dumbbell, equipmentArt(Exercise("Dumbbell sumo squat", "Dumbbell", 3, 10)))
        assertEquals(EquipmentArt.AnkleWeights, equipmentArt(Exercise("Ankle-weight side-lying leg lift", "Ankle weights & mat", 3, 12)))
        assertEquals(EquipmentArt.Mat, equipmentArt(Exercise("Bicycle crunch", "Exercise mat", 3, 12)))

        // Unknown/legacy exercises fall back cleanly from their equipment string.
        assertEquals(EquipmentArt.PushUpHandles, equipmentArt(Exercise("Legacy push-up", "Push-up handles", 2, 10)))
        assertEquals(EquipmentArt.ExpanderBand, equipmentArt(Exercise("Legacy pull", "Chest expander band", 2, 10)))
        assertEquals(EquipmentArt.AnkleWeights, equipmentArt(Exercise("Legacy raise", "Ankle weights", 2, 10)))
        assertEquals(EquipmentArt.Pair, equipmentArt(Exercise("Legacy curl", "Dumbbells", 2, 10)))
        assertEquals(EquipmentArt.Dumbbell, equipmentArt(Exercise("Legacy press", "Dumbbell", 2, 10)))
        assertEquals(EquipmentArt.Mat, equipmentArt(Exercise("Legacy plank", "Exercise mat", 2, 10)))
    }

    @Test
    fun guideLookupHandlesCaseAndWhitespaceAndReturnsNullForUnknownExercise() {
        val squat = exerciseGuide("  goblet squat  ")
        assertNotNull(squat)
        assertEquals("Goblet squat", squat!!.exerciseName)
        assertNull(exerciseGuide("Unknown exercise"))
        assertNull(exerciseGuide("   "))
    }

    @Test
    fun guideWithoutVideoRemainsUsableOffline() {
        val base = checkNotNull(exerciseGuide("Glute bridge"))
        val offlineOnly = base.copy(video = null)
        assertNull(offlineOnly.video)
        assertTrue(offlineOnly.startingPosition.instructions.isNotEmpty())
        assertTrue(offlineOnly.movement.instructions.isNotEmpty())
        assertTrue(offlineOnly.startingPosition.illustrationDescription.isNotBlank())
        assertTrue(offlineOnly.movement.illustrationDescription.isNotBlank())
    }

    @Test
    fun externalVideoUrlValidationRejectsUnsafeOrMalformedUrls() {
        assertTrue(isSafeExternalVideoUrl("https://www.youtube.com/watch?v=CkFzgR55gho"))
        assertTrue(isSafeExternalVideoUrl("https://youtu.be/CkFzgR55gho"))
        assertFalse(isSafeExternalVideoUrl(""))
        assertFalse(isSafeExternalVideoUrl("   "))
        assertFalse(isSafeExternalVideoUrl("http://www.youtube.com/watch?v=CkFzgR55gho"))
        assertFalse(isSafeExternalVideoUrl("javascript:alert(1)"))
        assertFalse(isSafeExternalVideoUrl("https://"))
    }

    @Test
    fun v1SavedRoutineJsonDeserializesAndResolvesAllGuides() {
        val legacyRoutineJson =
            """{"id":"full-body","name":"Full body strength","exercises":[""" +
                """{"name":"Goblet squat","equipment":"Dumbbell","sets":2,"target":10},""" +
                """{"name":"Dumbbell floor press","equipment":"Dumbbells & mat","sets":2,"target":8},""" +
                """{"name":"Glute bridge","equipment":"Exercise mat","sets":2,"target":12}]}"""

        val restored = SessionConverters().readRoutine(legacyRoutineJson)
        assertEquals("full-body", restored.id)
        assertEquals("Full body strength", restored.name)
        assertEquals(6, restored.totalSets)
        assertEquals(listOf(2, 2, 2), restored.exercises.map { it.sets })
        assertTrue(restored.exercises.all { it.guide() != null })
    }

    @Test
    fun guideBackLabelMatchesOriginatingScreen() {
        assertEquals("Workout", guideBackLabel(Screen.Workout, hasActiveSession = true))
        assertEquals("Weekly plan", guideBackLabel(Screen.Workout, hasActiveSession = false))
        assertEquals("Weekly plan", guideBackLabel(Screen.Plan, hasActiveSession = true))
        assertEquals("Weekly plan", guideBackLabel(Screen.Plan, hasActiveSession = false))
    }

    @Test
    fun inspectingGuideDuringActiveSetPreservesTimersAndLoggedSets() {
        val monday = LocalDate.of(2026, 12, 7).toString()
        val started = WorkoutSession(
            routine = fullBody,
            monday = monday,
            startedAt = 100_000L,
            startedElapsed = 1_000L,
        )
        val afterFirstSet = started
            .startSet(Moment(102_000L, 3_000L))
            .finishSet(15_000L)
            .confirm(10)

        // Start second set and open the guide while timer is running.
        val runningSecondSet = afterFirstSet.startSet(Moment(120_000L, 21_000L))
        val guideWhileRunning = checkNotNull(runningSecondSet.current?.exercise?.guide())
        assertEquals("Goblet squat", guideWhileRunning.exerciseName)

        // Elapsed times continue monotonically while reading the guide.
        assertEquals(30_000L, runningSecondSet.elapsed(31_000L))
        assertEquals(10_000L, runningSecondSet.timer!!.elapsed(31_000L))
        assertEquals(1, runningSecondSet.sets.size)

        // Finish set and open guide again while confirming reps; frozen set duration remains intact.
        val confirming = runningSecondSet.finishSet(35_000L)
        assertNotNull(confirming.current?.exercise?.guide())
        assertEquals(14_000L, confirming.timer!!.elapsed(60_000L))
        assertEquals(59_000L, confirming.elapsed(60_000L))

        val afterSecondSet = confirming.confirm(10)
        assertEquals(2, afterSecondSet.sets.size)
        assertEquals("Goblet squat", afterSecondSet.current?.exercise?.name)
        assertEquals(3, afterSecondSet.current?.number)

        val afterThirdSet = afterSecondSet
            .startSet(Moment(170_000L, 71_000L))
            .finishSet(85_000L)
            .confirm(10)
        assertEquals(3, afterThirdSet.sets.size)
        assertEquals("Dumbbell floor press", afterThirdSet.current?.exercise?.name)
        assertEquals("Dumbbell floor press", afterThirdSet.current?.exercise?.guide()?.exerciseName)
    }

    @Test
    fun openGuideIsIgnoredWhileBusyAndDoesNotLeaveStaleGuideBehindSessionTransition() {
        val monday = LocalDate.of(2026, 12, 7).toString()
        val confirming = WorkoutSession(
            id = 1L,
            routine = fullBody,
            monday = monday,
            startedAt = 100_000L,
            startedElapsed = 1_000L,
        ).startSet(Moment(102_000L, 3_000L)).finishSet(15_000L)

        val dao = FakeSessionDao(listOf(confirming))
        val savedState = SavedStateHandle()
        val model = JournalViewModel(
            dao = dao,
            savedState = savedState,
            scope = CoroutineScope(Dispatchers.Unconfined),
        )
        assertFalse(model.busy)
        assertEquals(Screen.Workout, model.screen)

        val saveGate = CompletableDeferred<Unit>()
        dao.saveGate = saveGate

        model.confirm(confirming, 10)
        assertTrue(model.busy)

        model.openGuide(fullBody.exercises.first())
        assertNull(model.guide)
        assertNull(savedState.get<String>(JournalViewModel.GUIDE_STATE_KEY))

        saveGate.complete(Unit)
        assertFalse(model.busy)
        assertNull(model.guide)
        assertEquals(1, model.active?.sets?.size)
        assertEquals(Screen.Workout, model.screen)
    }

    @Test
    fun openGuideSurvivesProcessDeathViaSavedStateHandleWithoutAffectingActiveSession() {
        val monday = LocalDate.of(2026, 12, 7).toString()
        val runningSession = WorkoutSession(
            id = 7L,
            routine = fullBody,
            monday = monday,
            startedAt = 100_000L,
            startedElapsed = 1_000L,
        )
            .startSet(Moment(102_000L, 3_000L))
            .finishSet(15_000L)
            .confirm(10)
            .startSet(Moment(120_000L, 21_000L))

        val initialState = SavedStateHandle()
        val initialModel = JournalViewModel(
            dao = FakeSessionDao(listOf(runningSession)),
            savedState = initialState,
            scope = CoroutineScope(Dispatchers.Unconfined),
        )
        initialModel.openGuide(fullBody.exercises.first())
        assertEquals("Goblet squat", initialModel.guide?.exerciseName)
        val persistedKey = initialState.get<String>(JournalViewModel.GUIDE_STATE_KEY)
        assertEquals("Goblet squat", persistedKey)

        // Recreate ViewModel from persisted SavedStateHandle key (simulating process death).
        val restoredState = SavedStateHandle(mapOf(JournalViewModel.GUIDE_STATE_KEY to persistedKey))
        val restoredModel = JournalViewModel(
            dao = FakeSessionDao(listOf(runningSession)),
            savedState = restoredState,
            scope = CoroutineScope(Dispatchers.Unconfined),
        )
        assertTrue(restoredModel.loaded)
        assertEquals("Goblet squat", restoredModel.guide?.exerciseName)
        assertEquals(runningSession, restoredModel.active)
        assertEquals(Screen.Workout, restoredModel.screen)
        assertEquals("Workout", guideBackLabel(restoredModel.screen, restoredModel.active != null))

        restoredModel.closeGuide()
        assertNull(restoredModel.guide)
        assertFalse(restoredState.contains(JournalViewModel.GUIDE_STATE_KEY))
    }

    @Test
    fun unknownPersistedGuideKeyIsClearedGracefullyOnRestore() {
        val staleState = SavedStateHandle(mapOf(JournalViewModel.GUIDE_STATE_KEY to "Removed exercise"))
        val model = JournalViewModel(
            dao = FakeSessionDao(),
            savedState = staleState,
            scope = CoroutineScope(Dispatchers.Unconfined),
        )
        assertNull(model.guide)
        assertFalse(staleState.contains(JournalViewModel.GUIDE_STATE_KEY))
    }

    @Test
    fun everyBuiltInExerciseHasCompleteSpanishGuideConsistentWithLocalizedNamesAndEquipment() {
        val allExercises = routines.flatMap { it.exercises }
        assertEquals(18, allExercises.size)

        allExercises.forEach { exercise ->
            val english = checkNotNull(exercise.guide())
            val spanish = localizedExerciseGuide(english, AppLanguage.Es)

            assertEquals(english.art, spanish.art)
            assertEquals(english.video, spanish.video)
            assertEquals(localizedExerciseName(exercise.name, AppLanguage.Es), spanish.exerciseName)
            assertEquals(localizedEquipment(exercise.equipment, AppLanguage.Es), spanish.equipment)
            assertNotEquals("Spanish name must differ for ${exercise.name}", english.exerciseName, spanish.exerciseName)
            assertNotEquals("Spanish summary must differ for ${exercise.name}", english.summary, spanish.summary)
            assertTrue(spanish.summary.isNotBlank())
            assertTrue(spanish.startingPosition.instructions.isNotEmpty())
            assertTrue(spanish.startingPosition.instructions.all { it.isNotBlank() })
            assertNotEquals(english.startingPosition.instructions, spanish.startingPosition.instructions)
            assertTrue(spanish.startingPosition.illustrationDescription.isNotBlank())
            assertTrue(spanish.movement.instructions.isNotEmpty())
            assertTrue(spanish.movement.instructions.all { it.isNotBlank() })
            assertNotEquals(english.movement.instructions, spanish.movement.instructions)
            assertTrue(spanish.movement.illustrationDescription.isNotBlank())
            assertNotEquals(
                spanish.startingPosition.illustrationDescription,
                spanish.movement.illustrationDescription,
            )
            assertTrue(spanish.cues.isNotEmpty())
            assertTrue(spanish.cues.all { it.isNotBlank() })
            assertNotEquals(english.cues, spanish.cues)
        }
    }

    @Test
    fun guideBackLabelLocalizesAndSavedStateKeyRemainsCanonicalAcrossLanguageSwitch() {
        assertEquals("Entrenamiento", guideBackLabel(Screen.Workout, hasActiveSession = true, language = AppLanguage.Es))
        assertEquals("Plan semanal", guideBackLabel(Screen.Workout, hasActiveSession = false, language = AppLanguage.Es))
        assertEquals("Plan semanal", guideBackLabel(Screen.Plan, hasActiveSession = true, language = AppLanguage.Es))

        val savedState = SavedStateHandle()
        val store = InMemorySettingsStore(AppSettings(language = AppLanguage.Es))
        val model = JournalViewModel(
            dao = FakeSessionDao(),
            savedState = savedState,
            scope = CoroutineScope(Dispatchers.Unconfined),
            settingsStore = store,
        )
        model.openGuide(fullBody.exercises.first())
        // SavedStateHandle stores canonical English key even when UI language is Spanish.
        assertEquals("Goblet squat", savedState.get<String>(JournalViewModel.GUIDE_STATE_KEY))
        assertEquals("Sentadilla copa", localizedExerciseGuide(checkNotNull(model.guide), model.settings.language).exerciseName)

        // Switching back to English keeps the same guide open cleanly.
        model.setLanguage(AppLanguage.En)
        assertEquals("Goblet squat", localizedExerciseGuide(checkNotNull(model.guide), model.settings.language).exerciseName)
    }
}
