package com.ablanco.workoutjournal

import androidx.lifecycle.SavedStateHandle
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DumbbellWeightTest {
    @Test
    fun classifiesAllCatalogAndCustomExercisesByDumbbellLoad() {
        val expectedSingle = setOf(
            "Goblet squat",
            "Dumbbell sumo squat",
        )
        val expectedPair = setOf(
            "Dumbbell floor press",
            "Bent-over dumbbell row",
            "Dumbbell Romanian deadlift",
            "Dumbbell reverse lunge",
            "Dumbbell overhead press",
            "Dumbbell lateral raise",
        )
        val expectedNone = setOf(
            "Glute bridge",
            "Push-up on handles",
            "Chest expander pull-apart",
            "Ankle-weight donkey kick",
            "Dead bug",
            "Bird dog",
            "Diamond push-up on handles",
            "Chest expander bicep curl",
            "Ankle-weight side-lying leg lift",
            "Bicycle crunch",
        )

        val allExercises = catalogRoutines.flatMap { it.exercises }
        assertEquals(18, allExercises.size)
        for (exercise in allExercises) {
            val expected = when (exercise.name) {
                in expectedSingle -> DumbbellLoad.Single
                in expectedPair -> DumbbellLoad.Pair
                in expectedNone -> DumbbellLoad.None
                else -> error("Unexpected exercise ${exercise.name}")
            }
            assertEquals(exercise.name, expected, exercise.dumbbellLoad())
            val expectedFromArt = when (equipmentArt(exercise)) {
                EquipmentArt.Dumbbell -> DumbbellLoad.Single
                EquipmentArt.Pair -> DumbbellLoad.Pair
                EquipmentArt.Mat,
                EquipmentArt.PushUpHandles,
                EquipmentArt.ExpanderBand,
                EquipmentArt.AnkleWeights,
                -> DumbbellLoad.None
            }
            assertEquals("EquipmentArt parity for ${exercise.name}", expectedFromArt, exercise.dumbbellLoad())
        }

        // Legacy and custom equipment labels classify case-insensitively.
        assertEquals(DumbbellLoad.Single, Exercise("Custom squat", "  Dumbbell & mat ", 3, 10).dumbbellLoad())
        assertEquals(DumbbellLoad.Pair, Exercise("Custom press", "2 DUMBBELLS & bench", 3, 8).dumbbellLoad())
        assertEquals(DumbbellLoad.None, Exercise("Plank", "Exercise mat", 3, 1).dumbbellLoad())
        assertEquals(DumbbellLoad.None, Exercise("Leg lift", "Ankle weights", 3, 12).dumbbellLoad())

        // Routine lookup uses routine exercises first and falls back to built-in guides.
        assertEquals(DumbbellLoad.Single, fullBody.dumbbellLoadFor("Goblet squat"))
        assertEquals(DumbbellLoad.Single, fullBody.dumbbellLoadFor("goblet squat"))
        assertEquals(DumbbellLoad.Pair, fullBody.dumbbellLoadFor("Dumbbell floor press"))
        assertEquals(DumbbellLoad.None, fullBody.dumbbellLoadFor("Glute bridge"))
        assertEquals(DumbbellLoad.Pair, fullBody.dumbbellLoadFor("Dumbbell overhead press"))
        assertEquals(DumbbellLoad.None, fullBody.dumbbellLoadFor("Unknown custom exercise"))
    }

    @Test
    fun parsesWeightInputInKgAndFiltersDrafts() {
        assertEquals(WeightInput.Blank, parseWeightKg(""))
        assertEquals(WeightInput.Blank, parseWeightKg("   "))

        assertEquals(WeightInput.Valid(10.0), parseWeightKg("10"))
        assertEquals(WeightInput.Valid(10.0), parseWeightKg(" 10 "))
        assertEquals(WeightInput.Valid(7.5), parseWeightKg("7.5"))
        assertEquals(WeightInput.Valid(7.5), parseWeightKg("7,5"))
        assertEquals(WeightInput.Valid(1.25), parseWeightKg("1.25"))
        assertEquals(WeightInput.Valid(1.25), parseWeightKg("1,25"))
        assertEquals(WeightInput.Valid(0.5), parseWeightKg("0.5"))
        assertEquals(WeightInput.Valid(0.5), parseWeightKg(".5"))
        assertEquals(WeightInput.Valid(0.5), parseWeightKg(",5"))

        val invalidSamples = listOf(
            "0",
            "0.0",
            "0,00",
            "-5",
            "-2.5",
            "+5",
            ".",
            ",",
            "7.",
            "7,",
            "1.2.3",
            "1,2.3",
            "10 kg",
            "abc",
            "1e2",
            "NaN",
            "Infinity",
            "9".repeat(400),
        )
        for (sample in invalidSamples) {
            assertEquals("Expected Invalid for '$sample'", WeightInput.Invalid, parseWeightKg(sample))
        }

        // Draft filter lets users type digits and a single decimal separator cleanly.
        assertTrue(isValidWeightDraft(""))
        assertTrue(isValidWeightDraft("12"))
        assertTrue(isValidWeightDraft("7."))
        assertTrue(isValidWeightDraft("7,"))
        assertTrue(isValidWeightDraft("7.5"))
        assertTrue(isValidWeightDraft("7,25"))
        assertTrue(isValidWeightDraft(".5"))
        assertFalse(isValidWeightDraft("1.2.3"))
        assertFalse(isValidWeightDraft("1,2."))
        assertFalse(isValidWeightDraft("-5"))
        assertFalse(isValidWeightDraft("10 kg"))
        assertFalse(isValidWeightDraft("abc"))
    }

    @Test
    fun recordsAndVariesWeightPerSetWithPreFillAndPersistsThroughViewModelAndConverters() {
        val zone = ZoneId.of("Europe/Madrid")
        val monday = LocalDate.of(2026, 12, 7)
        var wall = ZonedDateTime.of(monday, LocalTime.of(9, 0), zone).toInstant().toEpochMilli()
        var elapsed = 1_000L
        val dao = FakeSessionDao()
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { Moment(wall, elapsed) },
            zone = { zone },
        )

        model.start(fullBody)

        val entries = listOf(
            // Goblet squat (Single dumbbell)
            Triple(10, 8.0 as Double?, null as Double?),
            Triple(10, 10.5 as Double?, 8.0 as Double?),
            Triple(9, null as Double?, 10.5 as Double?),
            // Dumbbell floor press (Two dumbbells — per dumbbell weight)
            Triple(8, 12.0 as Double?, null as Double?),
            Triple(8, 12.0 as Double?, 12.0 as Double?),
            Triple(7, 10.0 as Double?, 12.0 as Double?),
            // Glute bridge (Non-dumbbell — weight ignored/omitted)
            Triple(12, null as Double?, null as Double?),
            Triple(12, 5.0 as Double?, null as Double?),
            Triple(12, null as Double?, null as Double?),
        )

        for ((reps, weightInput, expectedSuggestion) in entries) {
            val active = checkNotNull(model.active)
            assertEquals(expectedSuggestion, active.suggestedWeightKg())
            wall += 5_000L
            elapsed += 5_000L
            model.startSet(active)
            wall += 15_000L
            elapsed += 15_000L
            model.finishSet(checkNotNull(model.active))
            model.confirm(checkNotNull(model.active), reps, weightInput)
        }

        wall += 5_000L
        elapsed += 5_000L
        model.finish(checkNotNull(model.active))

        val saved = model.history.single()
        assertTrue(saved.complete)
        assertTrue(model.history.isComplete(fullBody, monday))

        val expectedWeights = listOf(8.0, 10.5, null, 12.0, 12.0, 10.0, null, null, null)
        assertEquals(expectedWeights, saved.sets.map { it.weightKg })

        val converters = SessionConverters()
        val roundTripped = converters.readSets(converters.setsJson(saved.sets))
        assertEquals(saved.sets, roundTripped)
        assertEquals(expectedWeights, roundTripped.map { it.weightKg })
    }

    @Test
    fun blankWeightsPreserveTimingConfirmationAndWeeklyCredit() {
        val monday = LocalDate.of(2026, 12, 7)
        var current = WorkoutSession(
            routine = fullBody,
            monday = monday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
            plannedDay = "MONDAY",
        )
        var wall = 10_000L
        var elapsed = 1_000L
        repeat(fullBody.totalSets) { index ->
            wall += 5_000L
            elapsed += 5_000L
            current = current.startSet(Moment(wall, elapsed))
            wall += 20_000L
            elapsed += 20_000L
            current = current.finishSet(elapsed)
            current = current.confirm(reps = 10, weightKg = null)
            assertEquals(index + 1, current.sets.size)
            assertNull(current.sets.last().weightKg)
            assertEquals(20_000L, current.sets.last().duration)
            assertEquals(2.0, current.sets.last().averageSeconds!!, 0.0)
        }
        val completed = current.finish(elapsed + 5_000L)

        assertTrue(completed.complete)
        assertEquals(90L, completed.totalReps)
        assertEquals(230_000L, completed.duration)
        assertTrue(listOf(completed).isComplete(fullBody, monday))
    }

    @Test
    fun skippedSetsClearWeightAndInvalidWeightsAreRejected() {
        val monday = LocalDate.of(2026, 12, 7)
        val started = WorkoutSession(
            routine = fullBody,
            monday = monday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
        )
            .startSet(Moment(20_000L, 11_000L))
            .finishSet(31_000L)

        // Skipping a set clears weight even if a positive load was passed.
        val afterSkip = started.confirm(reps = 0, weightKg = 10.0)
        assertEquals(0, afterSkip.sets.single().reps)
        assertNull(afterSkip.sets.single().weightKg)
        assertNull(afterSkip.suggestedWeightKg())
        assertFalse(afterSkip.finish(40_000L).complete)

        // Non-positive or non-finite weights throw IllegalArgumentException.
        assertThrowsIllegalArgument { started.confirm(10, 0.0) }
        assertThrowsIllegalArgument { started.confirm(10, -5.0) }
        assertThrowsIllegalArgument { started.confirm(10, Double.NaN) }
        assertThrowsIllegalArgument { started.confirm(10, Double.POSITIVE_INFINITY) }
        assertThrowsIllegalArgument { started.confirm(10, Double.NEGATIVE_INFINITY) }
    }

    @Test
    fun legacySetsJsonWithoutWeightKgDecodesCleanlyWithNullWeights() {
        val converters = SessionConverters()
        val legacyJson = "[" +
            """{"exercise":"Goblet squat","number":1,"startedAt":10000,"duration":20000,"reps":10},""" +
            """{"exercise":"Dumbbell floor press","number":1,"startedAt":40000,"duration":24000,"reps":8},""" +
            """{"exercise":"Glute bridge","number":1,"startedAt":70000,"duration":18000,"reps":12}""" +
            "]"

        val decoded = converters.readSets(legacyJson)
        assertEquals(3, decoded.size)
        assertTrue(decoded.all { it.weightKg == null })
        assertEquals(listOf("Goblet squat", "Dumbbell floor press", "Glute bridge"), decoded.map { it.exercise })
        assertEquals(listOf(10, 8, 12), decoded.map { it.reps })
        assertEquals(2.0, decoded[0].averageSeconds!!, 0.0)
        assertEquals(3.0, decoded[1].averageSeconds!!, 0.0)
        assertEquals(1.5, decoded[2].averageSeconds!!, 0.0)

        val en = appStrings(AppLanguage.En)
        val es = appStrings(AppLanguage.Es)
        assertEquals(
            SetWeightDisplay.Unavailable("No weight recorded"),
            setWeightDisplay(decoded[0], fullBody.dumbbellLoadFor(decoded[0].exercise), en),
        )
        assertEquals(
            SetWeightDisplay.Unavailable("Sin peso registrado"),
            setWeightDisplay(decoded[1], fullBody.dumbbellLoadFor(decoded[1].exercise), es),
        )
        assertNull(setWeightDisplay(decoded[2], fullBody.dumbbellLoadFor(decoded[2].exercise), en))
        assertNull(setWeightDisplay(decoded[2], fullBody.dumbbellLoadFor(decoded[2].exercise), es))
    }

    @Test
    fun formatsWeightsAndResolvesSetWeightDisplayForEnglishAndSpanish() {
        assertThrowsIllegalArgument { formatWeightInput(0.0, AppLanguage.En) }
        assertThrowsIllegalArgument { formatWeightInput(-2.5, AppLanguage.Es) }
        assertThrowsIllegalArgument { formatWeightKg(Double.NaN, AppLanguage.En) }
        assertThrowsIllegalArgument { formatWeightKg(Double.POSITIVE_INFINITY, AppLanguage.En) }

        assertEquals("10 kg", formatWeightKg(10.0, AppLanguage.En))
        assertEquals("10 kg", formatWeightKg(10.0, AppLanguage.Es))
        assertEquals("7.5 kg", formatWeightKg(7.5, AppLanguage.En))
        assertEquals("7,5 kg", formatWeightKg(7.5, AppLanguage.Es))
        assertEquals("12.25 kg", formatWeightKg(12.25, AppLanguage.En))
        assertEquals("12,25 kg", formatWeightKg(12.25, AppLanguage.Es))
        assertEquals("10.5 kg", formatWeightKg(10.50, AppLanguage.En))
        assertEquals("10,5 kg", formatWeightKg(10.50, AppLanguage.Es))
        // Exact decimal formatting preserves 3+ significant decimals without rounding and round-trips cleanly.
        assertEquals("1.125 kg", formatWeightKg(1.125, AppLanguage.En))
        assertEquals("1,125 kg", formatWeightKg(1.125, AppLanguage.Es))
        assertEquals("0.625 kg", formatWeightKg(0.625, AppLanguage.En))
        assertEquals("0,625 kg", formatWeightKg(0.625, AppLanguage.Es))
        assertEquals("0.004 kg", formatWeightKg(0.004, AppLanguage.En))
        assertEquals("0,004 kg", formatWeightKg(0.004, AppLanguage.Es))
        assertEquals("0.001 kg", formatWeightKg(0.001, AppLanguage.En))
        assertEquals("0,001 kg", formatWeightKg(0.001, AppLanguage.Es))

        assertEquals("10", formatWeightInput(10.0, AppLanguage.En))
        assertEquals("10", formatWeightInput(10.0, AppLanguage.Es))
        assertEquals("7.5", formatWeightInput(7.5, AppLanguage.En))
        assertEquals("7,5", formatWeightInput(7.5, AppLanguage.Es))
        assertEquals("0.25", formatWeightInput(0.25, AppLanguage.En))
        assertEquals("0,25", formatWeightInput(0.25, AppLanguage.Es))
        assertEquals("12.25", formatWeightInput(12.25, AppLanguage.En))
        assertEquals("12,25", formatWeightInput(12.25, AppLanguage.Es))
        assertEquals("1.125", formatWeightInput(1.125, AppLanguage.En))
        assertEquals("1,125", formatWeightInput(1.125, AppLanguage.Es))
        assertEquals("0.625", formatWeightInput(0.625, AppLanguage.En))
        assertEquals("0,625", formatWeightInput(0.625, AppLanguage.Es))
        assertEquals("0.004", formatWeightInput(0.004, AppLanguage.En))
        assertEquals("0,004", formatWeightInput(0.004, AppLanguage.Es))

        for (weight in listOf(10.0, 7.5, 0.25, 1.125, 0.625, 0.004)) {
            for (language in AppLanguage.entries) {
                val formatted = formatWeightInput(weight, language)
                assertEquals(
                    "Round-trip failed for $weight in $language ('$formatted')",
                    WeightInput.Valid(weight),
                    parseWeightKg(formatted),
                )
            }
        }

        val en = appStrings(AppLanguage.En)
        val es = appStrings(AppLanguage.Es)

        // Input copy explicitly states kg and per-dumbbell convention in both languages.
        assertTrue(en.weightSingleLabel.contains("kg"))
        assertTrue(es.weightSingleLabel.contains("kg"))
        assertTrue(en.weightPerDumbbellLabel.contains("kg"))
        assertTrue(es.weightPerDumbbellLabel.contains("kg"))
        assertTrue(en.weightPerDumbbellHelper.isNotBlank())
        assertTrue(es.weightPerDumbbellHelper.isNotBlank())
        assertEquals("kg", en.weightUnitKg)
        assertEquals("kg", es.weightUnitKg)
        assertEquals("Optional", en.weightOptionalPlaceholder)
        assertEquals("Opcional", es.weightOptionalPlaceholder)
        assertTrue(en.weightInvalidError.contains("kg"))
        assertTrue(es.weightInvalidError.contains("kg"))
        assertTrue(en.weightSingleContentDescription.isNotBlank())
        assertTrue(es.weightSingleContentDescription.isNotBlank())
        assertTrue(en.weightPerDumbbellContentDescription.isNotBlank())
        assertTrue(es.weightPerDumbbellContentDescription.isNotBlank())

        // Single dumbbell performed with recorded weight.
        val singleRecorded = LoggedSet("Goblet squat", 1, 10_000L, 20_000L, 10, weightKg = 10.0)
        assertEquals(
            SetWeightDisplay.Recorded("10 kg"),
            setWeightDisplay(singleRecorded, DumbbellLoad.Single, en),
        )
        assertEquals(
            SetWeightDisplay.Recorded("10 kg"),
            setWeightDisplay(singleRecorded, DumbbellLoad.Single, es),
        )

        // Two-dumbbell performed with recorded weight shows per-dumbbell unit.
        val pairRecorded = LoggedSet("Dumbbell floor press", 1, 40_000L, 24_000L, 8, weightKg = 7.5)
        assertEquals(
            SetWeightDisplay.Recorded("7.5 kg each"),
            setWeightDisplay(pairRecorded, DumbbellLoad.Pair, en),
        )
        assertEquals(
            SetWeightDisplay.Recorded("7,5 kg por mancuerna"),
            setWeightDisplay(pairRecorded, DumbbellLoad.Pair, es),
        )

        // Performed dumbbell set without weight (legacy or left blank) shows distinct unavailable label.
        val singleLegacy = LoggedSet("Goblet squat", 1, 10_000L, 20_000L, 10, weightKg = null)
        val pairLegacy = LoggedSet("Dumbbell floor press", 1, 40_000L, 24_000L, 8, weightKg = null)
        assertEquals(
            SetWeightDisplay.Unavailable("No weight recorded"),
            setWeightDisplay(singleLegacy, DumbbellLoad.Single, en),
        )
        assertEquals(
            SetWeightDisplay.Unavailable("No weight recorded"),
            setWeightDisplay(pairLegacy, DumbbellLoad.Pair, en),
        )
        assertEquals(
            SetWeightDisplay.Unavailable("Sin peso registrado"),
            setWeightDisplay(singleLegacy, DumbbellLoad.Single, es),
        )
        assertEquals(
            SetWeightDisplay.Unavailable("Sin peso registrado"),
            setWeightDisplay(pairLegacy, DumbbellLoad.Pair, es),
        )
        assertFalse(en.weightNotRecorded.contains("0"))
        assertFalse(es.weightNotRecorded.contains("0"))

        // Skipped dumbbell sets omit weight cleanly.
        val skippedDumbbell = LoggedSet("Goblet squat", 2, 30_000L, 5_000L, 0, weightKg = null)
        assertNull(setWeightDisplay(skippedDumbbell, DumbbellLoad.Single, en))
        assertNull(setWeightDisplay(skippedDumbbell, DumbbellLoad.Pair, es))

        // Non-dumbbell exercises omit weight cleanly when null, or display kg if unexpectedly present.
        val matSet = LoggedSet("Glute bridge", 1, 70_000L, 18_000L, 12, weightKg = null)
        assertNull(setWeightDisplay(matSet, DumbbellLoad.None, en))
        assertNull(setWeightDisplay(matSet, DumbbellLoad.None, es))

        val unexpectedNonDumbbellWeight = LoggedSet("Glute bridge", 1, 70_000L, 18_000L, 12, weightKg = 6.0)
        assertEquals(
            SetWeightDisplay.Recorded("6 kg"),
            setWeightDisplay(unexpectedNonDumbbellWeight, DumbbellLoad.None, en),
        )
    }

    @Test
    fun evaluatesSetConfirmationFormAcrossBlankValidInvalidAndSkippedStates() {
        val blankDumbbell = evaluateSetConfirmation("10", "", DumbbellLoad.Single)
        assertEquals(10, blankDumbbell.reps)
        assertNull(blankDumbbell.weightKg)
        assertTrue(blankDumbbell.showWeightInput)
        assertTrue(blankDumbbell.canConfirm)
        assertFalse(blankDumbbell.showWeightError)

        val validPair = evaluateSetConfirmation("8", "7,5", DumbbellLoad.Pair)
        assertEquals(8, validPair.reps)
        assertEquals(7.5, validPair.weightKg!!, 0.0)
        assertTrue(validPair.showWeightInput)
        assertTrue(validPair.canConfirm)
        assertFalse(validPair.showWeightError)

        // Incomplete or invalid drafts do not flash red error while typing before a submit attempt.
        for (draftWeight in listOf("0", "0.", "7.", "7,", ".")) {
            val whileTyping = evaluateSetConfirmation("10", draftWeight, DumbbellLoad.Pair, submitAttempted = false)
            assertEquals(10, whileTyping.reps)
            assertNull(whileTyping.weightKg)
            assertTrue(whileTyping.showWeightInput)
            assertFalse("Confirmation should be blocked for '$draftWeight'", whileTyping.canConfirm)
            assertFalse("Error should stay hidden while typing '$draftWeight'", whileTyping.showWeightError)

            val afterSubmitAttempt = evaluateSetConfirmation("10", draftWeight, DumbbellLoad.Pair, submitAttempted = true)
            assertFalse("Confirmation should remain blocked for '$draftWeight'", afterSubmitAttempt.canConfirm)
            assertTrue("Error should appear after submit attempt for '$draftWeight'", afterSubmitAttempt.showWeightError)
        }

        // Draft editing flow: submit attempt reveals error; editing weight clears error immediately.
        var draft = SetConfirmationDraft(repsText = "10", weightText = "7.")
        assertFalse(draft.evaluate(DumbbellLoad.Single).showWeightError)
        assertFalse(draft.evaluate(DumbbellLoad.Single).canConfirm)

        draft = draft.onConfirmAttempt()
        assertTrue(draft.evaluate(DumbbellLoad.Single).showWeightError)
        assertFalse(draft.evaluate(DumbbellLoad.Single).canConfirm)

        // Rejected draft characters do not mutate weightText or dismiss an active error.
        val afterRejectedChar = draft.editWeight("7.x")
        assertEquals("7.", afterRejectedChar.weightText)
        assertTrue(afterRejectedChar.evaluate(DumbbellLoad.Single).showWeightError)

        // Editing to another incomplete draft clears the error while typing continues.
        val afterPartialEdit = draft.editWeight("0.")
        assertEquals("0.", afterPartialEdit.weightText)
        assertFalse(afterPartialEdit.evaluate(DumbbellLoad.Single).showWeightError)
        assertFalse(afterPartialEdit.evaluate(DumbbellLoad.Single).canConfirm)

        // Completing the decimal clears the error and unlocks confirmation with exact weight.
        val afterValidEdit = draft.editWeight("7.5")
        assertEquals("7.5", afterValidEdit.weightText)
        assertFalse(afterValidEdit.evaluate(DumbbellLoad.Single).showWeightError)
        assertTrue(afterValidEdit.evaluate(DumbbellLoad.Single).canConfirm)
        assertEquals(7.5, afterValidEdit.evaluate(DumbbellLoad.Single).weightKg!!, 0.0)

        // Dropping reps to 0 hides weight input, clears error, allows skipping, and preserves the weight draft.
        val afterDropToZero = draft.editReps("0")
        val skippedState = afterDropToZero.evaluate(DumbbellLoad.Single)
        assertEquals(0, skippedState.reps)
        assertNull(skippedState.weightKg)
        assertFalse(skippedState.showWeightInput)
        assertTrue(skippedState.canConfirm)
        assertFalse(skippedState.showWeightError)
        assertEquals("7.", afterDropToZero.weightText)

        // Raising reps back above 0 restores the saved draft without re-triggering the old error.
        val afterRestoreReps = afterDropToZero.editReps("8")
        val restoredState = afterRestoreReps.evaluate(DumbbellLoad.Single)
        assertEquals(8, restoredState.reps)
        assertEquals("7.", afterRestoreReps.weightText)
        assertTrue(restoredState.showWeightInput)
        assertFalse(restoredState.showWeightError)

        // Confirming 0 reps (skipped set) hides weight input and is never blocked by an invalid weight string.
        val skippedWithInvalidWeight = evaluateSetConfirmation("0", "0", DumbbellLoad.Pair, submitAttempted = true)
        assertEquals(0, skippedWithInvalidWeight.reps)
        assertNull(skippedWithInvalidWeight.weightKg)
        assertFalse(skippedWithInvalidWeight.showWeightInput)
        assertTrue(skippedWithInvalidWeight.canConfirm)
        assertFalse(skippedWithInvalidWeight.showWeightError)

        // Non-dumbbell exercises hide weight input and ignore weight completely.
        val nonDumbbell = evaluateSetConfirmation("12", "0", DumbbellLoad.None, submitAttempted = true)
        assertEquals(12, nonDumbbell.reps)
        assertNull(nonDumbbell.weightKg)
        assertFalse(nonDumbbell.showWeightInput)
        assertTrue(nonDumbbell.canConfirm)
        assertFalse(nonDumbbell.showWeightError)

        // Missing reps blocks confirmation even with valid weight.
        val emptyReps = evaluateSetConfirmation("", "10", DumbbellLoad.Single, submitAttempted = true)
        assertNull(emptyReps.reps)
        assertFalse(emptyReps.showWeightInput)
        assertFalse(emptyReps.canConfirm)
        assertFalse(emptyReps.showWeightError)
    }

    private fun assertThrowsIllegalArgument(block: () -> Unit) {
        try {
            block()
            error("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
    }
}
