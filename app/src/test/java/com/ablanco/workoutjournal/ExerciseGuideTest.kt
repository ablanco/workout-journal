package com.ablanco.workoutjournal

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ExerciseGuideTest {
    @Test
    fun everyBuiltInExerciseHasACompleteOfflineGuide() {
        val guides = fullBody.exercises.map { exercise ->
            val guide = exercise.guide()
            assertNotNull("Missing guide for ${exercise.name}", guide)
            guide!!
        }

        assertEquals(fullBody.exercises.size, guides.map { it.art }.toSet().size)

        fullBody.exercises.zip(guides).forEach { (exercise, guide) ->
            assertEquals(exercise.name, guide.exerciseName)
            assertEquals(exercise.equipment, guide.equipment)
            assertTrue(guide.summary.isNotBlank())
            assertTrue("Expected starting position steps for ${exercise.name}", guide.startingPosition.isNotEmpty())
            assertTrue(guide.startingPosition.all { it.isNotBlank() })
            assertTrue("Expected movement steps for ${exercise.name}", guide.movement.isNotEmpty())
            assertTrue(guide.movement.all { it.isNotBlank() })
            assertTrue("Expected form cues for ${exercise.name}", guide.cues.isNotEmpty())
            assertTrue(guide.cues.all { it.isNotBlank() })
            assertTrue(guide.startIllustrationDescription.isNotBlank())
            assertTrue(guide.movementIllustrationDescription.isNotBlank())
            assertNotEquals(guide.startIllustrationDescription, guide.movementIllustrationDescription)
        }
    }

    @Test
    fun builtInGuidesProvideVerifiedExternalYoutubeVideoLinks() {
        fullBody.exercises.forEach { exercise ->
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
        }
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
        assertTrue(offlineOnly.startingPosition.isNotEmpty())
        assertTrue(offlineOnly.movement.isNotEmpty())
        assertTrue(offlineOnly.startIllustrationDescription.isNotBlank())
        assertTrue(offlineOnly.movementIllustrationDescription.isNotBlank())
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
        assertEquals(fullBody, restored)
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

        val confirmed = confirming.confirm(10)
        assertEquals(2, confirmed.sets.size)
        assertEquals("Dumbbell floor press", confirmed.current?.exercise?.name)
        assertEquals("Dumbbell floor press", confirmed.current?.exercise?.guide()?.exerciseName)
    }
}
