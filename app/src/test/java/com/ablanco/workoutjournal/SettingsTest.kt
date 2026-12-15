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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTest {
    private val epochMonday = LocalDate.of(2026, 12, 7)

    @Test
    fun appSettingsDefaultsAndValidationEnforceInvariants() {
        val defaults = AppSettings()
        assertEquals(AppLanguage.En, defaults.language)
        assertEquals(
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            defaults.trainingDays,
        )
        assertEquals(setOf(ReminderTime(8, 0)), defaults.reminderTimes)

        assertEquals(AppLanguage.En, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.En, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.En, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.En, AppLanguage.fromCode("EN"))
        assertEquals(AppLanguage.Es, AppLanguage.fromCode("es"))
        assertEquals(AppLanguage.Es, AppLanguage.fromCode(" ES "))

        assertThrowsIllegalArgument { AppSettings(trainingDays = emptySet()) }
        assertThrowsIllegalArgument { ReminderTime(-1, 0) }
        assertThrowsIllegalArgument { ReminderTime(24, 0) }
        assertThrowsIllegalArgument { ReminderTime(8, -1) }
        assertThrowsIllegalArgument { ReminderTime(8, 60) }

        val optedOut = AppSettings(
            language = AppLanguage.Es,
            trainingDays = setOf(DayOfWeek.TUESDAY),
            reminderTimes = emptySet(),
        )
        assertEquals(emptySet<ReminderTime>(), optedOut.reminderTimes)
    }

    @Test
    fun settingsSerializationDistinguishesAbsentDefaultFromExplicitEmptyOptOut() {
        // Absent keys fall back to defaults.
        assertEquals(DEFAULT_TRAINING_DAYS, decodeTrainingDays(null))
        assertEquals(DEFAULT_TRAINING_DAYS, decodeTrainingDays(""))
        assertEquals(DEFAULT_TRAINING_DAYS, decodeTrainingDays("INVALID,BOGUS"))
        assertEquals(DEFAULT_REMINDER_TIMES, decodeReminderTimes(null))
        assertEquals(DEFAULT_REMINDER_TIMES, decodeReminderTimes("bogus,99,08:60"))

        // Explicit empty string for reminder times means opt-out (0 entries).
        assertEquals(emptySet<ReminderTime>(), decodeReminderTimes(""))
        assertEquals(emptySet<ReminderTime>(), decodeReminderTimes("   "))

        // Legacy whole-hour encoding migrates cleanly to :00 ReminderTimes.
        assertEquals(
            setOf(ReminderTime(8, 0), ReminderTime(20, 0)),
            decodeReminderTimes("8,20"),
        )

        // Round-trip canonical encoding.
        val days = setOf(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)
        val encodedDays = encodeTrainingDays(days)
        assertEquals("TUESDAY,THURSDAY,SUNDAY", encodedDays)
        assertEquals(days, decodeTrainingDays(encodedDays))

        val times = setOf(
            ReminderTime(20, 15),
            ReminderTime(7, 30),
            ReminderTime(13, 0),
            ReminderTime(0, 5),
            ReminderTime(23, 59),
        )
        val encodedTimes = encodeReminderTimes(times)
        assertEquals("00:05,07:30,13:00,20:15,23:59", encodedTimes)
        assertEquals(times, decodeReminderTimes(encodedTimes))
        assertEquals("", encodeReminderTimes(emptySet()))
        assertEquals(emptySet<ReminderTime>(), decodeReminderTimes(encodeReminderTimes(emptySet())))
    }

    @Test
    fun generateWeeklyPlansProducesBalancedCyclesForOneThroughSevenTrainingDays() {
        val expectedWeekCounts = mapOf(
            1 to 6,
            2 to 3,
            3 to 2,
            4 to 3,
            5 to 6,
            6 to 1,
            7 to 6,
        )

        val daySubsets = listOf(
            setOf(DayOfWeek.WEDNESDAY),
            setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY),
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
            setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY),
            setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
            ),
            DayOfWeek.entries.toSet(),
        )

        daySubsets.forEach { trainingDays ->
            val k = trainingDays.size
            val plans = generateWeeklyPlans(trainingDays)
            val expectedWeeks = checkNotNull(expectedWeekCounts[k])
            assertEquals("Cycle length for k=$k", expectedWeeks, plans.size)

            plans.forEachIndexed { index, plan ->
                assertEquals(index + 1, plan.weekNumber)
                assertEquals(expectedWeeks, plan.totalWeeks)
                assertEquals("Week ${index + 1} of $expectedWeeks", plan.label)
                assertEquals(DayOfWeek.entries, plan.schedule.map { it.day })
                plan.schedule.forEach { planned ->
                    if (planned.day in trainingDays) {
                        assertNotNull("Expected routine on ${planned.day} for k=$k", planned.routine)
                    } else {
                        assertNull("Expected rest day on ${planned.day} for k=$k", planned.routine)
                    }
                }
            }

            // Flattened across the whole cycle (and wrapping back to week 1), consecutive training slots
            // rotate strictly through the 6-routine catalog (Full -> Upper -> Lower -> Full B -> Upper B -> Lower B).
            val allSlots = plans.flatMap { it.routines }
            assertEquals(expectedWeeks * k, allSlots.size)
            allSlots.forEachIndexed { slotIndex, routine ->
                assertEquals(
                    "Slot $slotIndex for k=$k",
                    catalogRoutines[slotIndex % catalogRoutines.size],
                    routine,
                )
                val nextSlot = allSlots[(slotIndex + 1) % allSlots.size]
                assertNotEquals(
                    "Consecutive body-part category must differ for k=$k at slot $slotIndex",
                    routineArt(routine),
                    routineArt(nextSlot),
                )
            }

            // Every week in the cycle has a distinct routine sequence.
            assertEquals(
                "Weeks must vary until cycle loops for k=$k",
                plans.size,
                plans.map { it.routines.map { r -> r.id } }.toSet().size,
            )

            // Every built-in routine appears equally often across the full cycle.
            val countsById = allSlots.groupingBy { it.id }.eachCount()
            assertEquals(catalogRoutines.map { it.id }.toSet(), countsById.keys)
            assertEquals(1, countsById.values.toSet().size)
        }

        // Default 3-day schedule matches the legacy 2-week plan identically.
        assertEquals(listOf(weekOnePlan, weekTwoPlan), generateWeeklyPlans(DEFAULT_TRAINING_DAYS))
    }

    @Test
    fun nextPlannedDayCrossesWeekBoundariesForSingleDayAndSevenDaySchedules() {
        // 1 training day/week (Wednesday): from Wednesday, next planned day is next week's Wednesday (Week 2).
        val oneDay = setOf(DayOfWeek.WEDNESDAY)
        val wedWeek1 = LocalDate.of(2026, 12, 9)
        assertEquals(fullBody, routineFor(wedWeek1, oneDay))
        assertEquals(PlannedDay(DayOfWeek.WEDNESDAY, upperBody), nextPlannedDay(wedWeek1, oneDay))
        assertEquals(PlannedDay(DayOfWeek.WEDNESDAY, fullBody), nextPlannedDay(LocalDate.of(2026, 12, 7), oneDay))

        // 7 training days/week: Monday of Week 1 is fullBody, Sunday of Week 1 is also fullBody,
        // and Monday of Week 2 is upperBody.
        val allDays = DayOfWeek.entries.toSet()
        assertEquals(fullBody, routineFor(LocalDate.of(2026, 12, 7), allDays))
        assertEquals(fullBody, routineFor(LocalDate.of(2026, 12, 13), allDays))
        assertEquals(PlannedDay(DayOfWeek.MONDAY, upperBody), nextPlannedDay(LocalDate.of(2026, 12, 13), allDays))
    }

    @Test
    fun sevenDayScheduleTracksDuplicateRoutineOccurrencesSeparately() {
        val allDays = DayOfWeek.entries.toSet()
        val week1 = weeklyPlanFor(epochMonday, allDays)
        val mon = week1.schedule.first { it.day == DayOfWeek.MONDAY }
        val tue = week1.schedule.first { it.day == DayOfWeek.TUESDAY }
        val sun = week1.schedule.first { it.day == DayOfWeek.SUNDAY }
        assertEquals(fullBody, mon.routine)
        assertEquals(fullBody, sun.routine)

        // Completing Monday credits ONLY Monday, not Sunday.
        val monDone = completedSession(fullBody, epochMonday, id = 1)
        val afterMon = listOf(monDone)
        assertTrue(afterMon.isPlannedDayComplete(week1.schedule, mon, epochMonday))
        assertFalse(afterMon.isPlannedDayComplete(week1.schedule, sun, epochMonday))
        assertEquals(1, afterMon.completedPlannedDayCount(week1.schedule, epochMonday))
        assertEquals(
            DayOverviewStatus.Complete,
            dayOverviewStatus(mon, afterMon, active = null, monday = epochMonday, schedule = week1.schedule, today = DayOfWeek.MONDAY),
        )
        assertEquals(
            DayOverviewStatus.Pending,
            dayOverviewStatus(sun, afterMon, active = null, monday = epochMonday, schedule = week1.schedule, today = DayOfWeek.MONDAY),
        )

        // Starting an active session on Sunday marks ONLY Sunday InProgress; Monday stays Complete.
        val activeSun = WorkoutSession(
            id = 2,
            routine = fullBody,
            monday = epochMonday.toString(),
            startedAt = 100_000L,
            startedElapsed = 1_000L,
            plannedDay = DayOfWeek.SUNDAY.name,
        )
        assertEquals(
            DayOverviewStatus.Complete,
            dayOverviewStatus(mon, afterMon, active = activeSun, monday = epochMonday, schedule = week1.schedule, today = DayOfWeek.SUNDAY),
        )
        assertEquals(
            DayOverviewStatus.InProgress,
            dayOverviewStatus(sun, afterMon, active = activeSun, monday = epochMonday, schedule = week1.schedule, today = DayOfWeek.SUNDAY),
        )

        // Completing Sunday credits BOTH Monday and Sunday.
        val sunDone = completedSession(fullBody, epochMonday.plusDays(6), id = 2)
        val afterBoth = listOf(monDone, sunDone)
        assertTrue(afterBoth.isPlannedDayComplete(week1.schedule, mon, epochMonday))
        assertTrue(afterBoth.isPlannedDayComplete(week1.schedule, sun, epochMonday))
        assertEquals(2, afterBoth.completedPlannedDayCount(week1.schedule, epochMonday))

        // Meanwhile, on a 3-day schedule, repeating a routine twice still counts only once!
        val threeDaySchedule = weeklySchedule(epochMonday, DEFAULT_TRAINING_DAYS)
        assertEquals(1, afterBoth.completedPlannedDayCount(threeDaySchedule, epochMonday))
    }

    @Test
    fun viewModelPersistsSettingsEnforcesMinOneDayAndPreservesActiveSession() {
        val zone = ZoneId.of("Europe/Madrid")
        val tuesday = LocalDate.of(2026, 12, 8)
        val wednesday = LocalDate.of(2026, 12, 9)
        var currentMoment = Moment(
            wallMillis = ZonedDateTime.of(wednesday, LocalTime.of(10, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 5_000L,
        )
        val store = InMemorySettingsStore()
        val changes = mutableListOf<Pair<AppSettings, AppSettings>>()
        val dao = FakeSessionDao()
        val model = JournalViewModel(
            dao = dao,
            savedState = SavedStateHandle(),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { zone },
            settingsStore = store,
            onSettingsChanged = { prev, next -> changes += prev to next },
        )

        // Start Wednesday's default routine (upperBody) and log one set.
        model.start(upperBody)
        assertEquals(Screen.Workout, model.screen)
        model.startSet(checkNotNull(model.active))
        currentMoment = Moment(currentMoment.wallMillis + 15_000L, 20_000L)
        model.finishSet(checkNotNull(model.active))
        model.confirm(checkNotNull(model.active), 10)
        val activeBeforeSettings = checkNotNull(model.active)
        assertEquals(1, activeBeforeSettings.sets.size)

        // Navigate to Settings and change language, training days, and delete the default 08:00 reminder.
        model.navigate(Screen.Settings)
        assertEquals(Screen.Settings, model.screen)
        model.setLanguage(AppLanguage.Es)
        model.setTrainingDays(setOf(DayOfWeek.TUESDAY))
        model.removeReminderTime(DEFAULT_REMINDER_TIME)

        // Active session timers & logged sets remain untouched!
        assertEquals(activeBeforeSettings, model.active)
        assertEquals(AppLanguage.Es, model.settings.language)
        assertEquals(setOf(DayOfWeek.TUESDAY), model.settings.trainingDays)
        assertEquals(emptySet<ReminderTime>(), model.settings.reminderTimes)
        assertEquals(model.settings, store.load())
        assertEquals(3, changes.size)

        // Toggling off the only remaining training day is ignored.
        model.toggleTrainingDay(DayOfWeek.TUESDAY)
        assertEquals(setOf(DayOfWeek.TUESDAY), model.settings.trainingDays)
        assertEquals(3, changes.size)

        // Adding (with duplicate no-op) and removing reminder times works cleanly down to empty.
        val morning = ReminderTime(7, 30)
        val evening = ReminderTime(19, 45)
        model.addReminderTime(morning)
        model.addReminderTime(evening)
        model.addReminderTime(morning)
        assertEquals(setOf(morning, evening), model.settings.reminderTimes)
        assertEquals(5, changes.size)
        model.removeReminderTime(morning)
        assertEquals(setOf(evening), model.settings.reminderTimes)
        model.removeReminderTime(evening)
        assertEquals(emptySet<ReminderTime>(), model.settings.reminderTimes)

        // Resuming the active session still works even though Wednesday is no longer a training day.
        model.resume()
        assertEquals(Screen.Workout, model.screen)
        assertEquals(activeBeforeSettings, model.active)

        // Finish active session -> history keeps it; then starting respects the new Tuesday schedule.
        model.finish(checkNotNull(model.active))
        assertNull(model.active)
        model.navigate(Screen.Plan)

        // Wednesday is now a rest day under {TUESDAY}, so starting upperBody is blocked.
        model.start(upperBody)
        assertNull(model.active)

        // Switch clock to Tuesday -> fullBody is now scheduled and startable!
        currentMoment = Moment(
            wallMillis = ZonedDateTime.of(tuesday, LocalTime.of(9, 0), zone).toInstant().toEpochMilli(),
            elapsedMillis = 50_000L,
        )
        model.start(fullBody)
        assertEquals(fullBody, model.active?.routine)
        assertEquals(Screen.Workout, model.screen)
    }

    @Test
    fun allBuiltInRoutinesExercisesAndEquipmentTranslateToSpanishWithoutBreakingLegacySessions() {
        // All 6 built-in routines have distinct, translated Spanish names.
        val spanishRoutines = catalogRoutines.map { localizedRoutineName(it, AppLanguage.Es) }
        assertEquals(6, spanishRoutines.toSet().size)
        catalogRoutines.zip(spanishRoutines).forEach { (routine, spanishName) ->
            assertTrue(spanishName.isNotBlank())
            assertNotEquals(routine.name, spanishName)
            assertEquals(routine.name, localizedRoutineName(routine, AppLanguage.En))
        }

        // All 18 exercises and their equipment strings translate cleanly.
        val allExercises = catalogRoutines.flatMap { it.exercises }
        assertEquals(18, allExercises.size)
        allExercises.forEach { exercise ->
            val esName = localizedExerciseName(exercise.name, AppLanguage.Es)
            val esEquip = localizedEquipment(exercise.equipment, AppLanguage.Es)
            assertTrue(esName.isNotBlank())
            assertTrue(esEquip.isNotBlank())
            assertNotEquals(exercise.name, esName)
            assertNotEquals(exercise.equipment, esEquip)
        }

        // Legacy Room v1 JSON session saved in English stays readable, keeps completion credit,
        // resolves guides, and displays localized names after switching language.
        val converters = SessionConverters()
        val legacyRoutineJson =
            """{"id":"full-body","name":"Full body strength","exercises":[""" +
                """{"name":"Goblet squat","equipment":"Dumbbell","sets":2,"target":10},""" +
                """{"name":"Dumbbell floor press","equipment":"Dumbbells & mat","sets":2,"target":8},""" +
                """{"name":"Glute bridge","equipment":"Exercise mat","sets":2,"target":12}]}"""
        val restoredRoutine = converters.readRoutine(legacyRoutineJson)
        val restoredSets = listOf(
            LoggedSet("Goblet squat", 1, 10_000L, 20_000L, 10),
            LoggedSet("Goblet squat", 2, 40_000L, 21_000L, 10),
            LoggedSet("Dumbbell floor press", 1, 70_000L, 22_000L, 8),
            LoggedSet("Dumbbell floor press", 2, 100_000L, 22_000L, 8),
            LoggedSet("Glute bridge", 1, 130_000L, 18_000L, 12),
            LoggedSet("Glute bridge", 2, 160_000L, 19_000L, 12),
        )
        val legacySession = WorkoutSession(
            id = 42L,
            routine = restoredRoutine,
            monday = epochMonday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
            sets = restoredSets,
            duration = 180_000L,
        )

        assertTrue(listOf(legacySession).isComplete(fullBody, epochMonday))
        assertEquals("Fuerza de cuerpo completo", localizedRoutineName(legacySession.routine, AppLanguage.Es))
        assertEquals("Sentadilla copa", localizedExerciseName(legacySession.sets.first().exercise, AppLanguage.Es))
        assertTrue(legacySession.routine.exercises.all { it.guide() != null })
        assertEquals(
            "Sentadilla copa",
            localizedExerciseGuide(checkNotNull(legacySession.routine.exercises.first().guide()), AppLanguage.Es).exerciseName,
        )
    }

    @Test
    fun localizedFormattingCoversWeekLabelsWeekdaysProgressGrammarAndChannelMetadata() {
        // Week labels: same month, cross month, cross year.
        assertEquals("Dec 7 – 13, 2026", weekLabel(LocalDate.of(2026, 12, 7), AppLanguage.En))
        assertEquals("Nov 30 – Dec 6, 2026", weekLabel(LocalDate.of(2026, 11, 30), AppLanguage.En))
        assertEquals("Dec 28, 2026 – Jan 3, 2027", weekLabel(LocalDate.of(2026, 12, 28), AppLanguage.En))

        val esSameMonth = weekLabel(LocalDate.of(2026, 12, 7), AppLanguage.Es)
        assertTrue("Expected Spanish week label to start with '7 – 13', got: $esSameMonth", esSameMonth.startsWith("7 – 13 "))
        assertTrue(esSameMonth.endsWith("2026"))
        val esCrossYear = weekLabel(LocalDate.of(2026, 12, 28), AppLanguage.Es)
        assertTrue(esCrossYear.contains("2026") && esCrossYear.contains("2027"))

        // Weekdays are capitalized and non-blank in both languages.
        DayOfWeek.entries.forEach { day ->
            for (lang in AppLanguage.entries) {
                val full = dayName(day, lang)
                val short = shortDayName(day, lang)
                assertTrue(full.isNotBlank() && full.first().isUpperCase())
                assertTrue(short.isNotBlank() && short.first().isUpperCase())
                assertFalse(short.endsWith("."))
            }
        }
        assertEquals("Lunes", dayName(DayOfWeek.MONDAY, AppLanguage.Es))
        assertEquals("Domingo", dayName(DayOfWeek.SUNDAY, AppLanguage.Es))

        // Timestamps, hours, and explicit-locale s/rep formatting.
        val sampleMillis = ZonedDateTime.of(epochMonday, LocalTime.of(9, 15, 30), ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertEquals("09:15:30", formatTimestamp(sampleMillis, TimestampStyle.SetTime, AppLanguage.Es, ZoneId.of("UTC")))
        assertTrue(formatTimestamp(sampleMillis, TimestampStyle.HistoryCard, AppLanguage.En, ZoneId.of("UTC")).startsWith("Mon, Dec 7, 2026"))
        assertTrue(formatTimestamp(sampleMillis, TimestampStyle.SessionDetails, AppLanguage.Es, ZoneId.of("UTC")).startsWith("Lunes, 7 "))
        assertEquals("00:00", formatReminderTime(ReminderTime(0, 0)))
        assertEquals("08:00", formatReminderTime(ReminderTime(8, 0)))
        assertEquals("23:45", formatReminderTime(ReminderTime(23, 45)))
        assertEquals("1.50 s/rep", formatSecondsPerRep(1.5, AppLanguage.En))
        assertEquals("1,50 s/rep", formatSecondsPerRep(1.5, AppLanguage.Es))

        // Singular grammar for k=1 and plural for k>1 in both languages.
        assertEquals("0 of 1 routine complete", weeklyProgressLabel(0, 1, AppLanguage.En))
        assertEquals("1 routine complete", weeklyProgressLabel(1, 1, AppLanguage.En))
        assertEquals("0 de 1 rutina completada", weeklyProgressLabel(0, 1, AppLanguage.Es))
        assertEquals("1 rutina completada", weeklyProgressLabel(1, 1, AppLanguage.Es))
        assertEquals("2 de 3 rutinas completadas", weeklyProgressLabel(2, 3, AppLanguage.Es))
        assertEquals("Las 3 rutinas completadas", weeklyProgressLabel(3, 3, AppLanguage.Es))

        // Notification channel strings are localized and do not hardcode 08:00.
        for (lang in AppLanguage.entries) {
            val strings = appStrings(lang)
            assertTrue(strings.reminderChannelName.isNotBlank())
            assertTrue(strings.reminderChannelDescription.isNotBlank())
            assertFalse(strings.reminderChannelDescription.contains("08:00"))
        }
        assertNotEquals(
            appStrings(AppLanguage.En).reminderChannelName,
            appStrings(AppLanguage.Es).reminderChannelName,
        )
    }

    @Test
    fun changingTrainingDaysPreservesCurrentWeekCompletions() {
        val monDone = completedSession(fullBody, epochMonday, id = 1)
        val history = listOf(monDone)

        // Under default Mon/Wed/Fri (k=3): Monday fullBody is complete (1 of 3).
        val defaultSchedule = weeklySchedule(epochMonday, DEFAULT_TRAINING_DAYS)
        assertEquals(1, history.completedPlannedDayCount(defaultSchedule, epochMonday))

        // Switch to 4 days including Monday (Mon/Tue/Thu/Sat): Week 1 Monday is still fullBody -> credit preserved!
        val fourDays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)
        val fourDaySchedule = weeklySchedule(epochMonday, fourDays)
        assertEquals(fullBody, fourDaySchedule.first { it.day == DayOfWeek.MONDAY }.routine)
        assertEquals(1, history.completedPlannedDayCount(fourDaySchedule, epochMonday))

        // Switch to 7 days: Monday is complete, Sunday's second fullBody remains pending.
        val sevenDaySchedule = weeklySchedule(epochMonday, DayOfWeek.entries.toSet())
        assertEquals(1, history.completedPlannedDayCount(sevenDaySchedule, epochMonday))
    }

    private fun completedSession(
        routine: Routine,
        startDate: LocalDate,
        id: Long,
        plannedDay: String? = startDate.dayOfWeek.name,
    ): WorkoutSession {
        var active = WorkoutSession(
            id = id,
            routine = routine,
            monday = startDate.monday().toString(),
            startedAt = 50_000L,
            startedElapsed = 1_000L,
            plannedDay = plannedDay,
        )
        repeat(routine.totalSets) { index ->
            val start = 2_000L + 10_000L * index
            active = active.startSet(Moment(50_000L + start, start)).finishSet(start + 5_000L).confirm(10)
        }
        return active.finish(90_000L)
    }

    private fun assertThrowsIllegalArgument(block: () -> Unit) {
        var threw = false
        try {
            block()
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected IllegalArgumentException", threw)
    }
}
