package com.ablanco.workoutjournal

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyReminderTest {
    private val madrid = ZoneId.of("Europe/Madrid")
    private val newYork = ZoneId.of("America/New_York")
    private val tokyo = ZoneId.of("Asia/Tokyo")
    private val losAngeles = ZoneId.of("America/Los_Angeles")
    private val utc = ZoneId.of("UTC")

    // Week 1 of 2 starts Monday 2026-12-07; Week 2 of 2 starts Monday 2026-12-14.
    private val weekOneMonday = LocalDate.of(2026, 12, 7)
    private val weekOneTuesday = LocalDate.of(2026, 12, 8)
    private val weekOneWednesday = LocalDate.of(2026, 12, 9)
    private val weekOneFriday = LocalDate.of(2026, 12, 11)
    private val weekOneSunday = LocalDate.of(2026, 12, 13)
    private val weekTwoMonday = LocalDate.of(2026, 12, 14)

    @Test
    fun nextTriggerSchedulesTodayBeforeEightAndTomorrowAtOrAfterEight() {
        val beforeEight = instant(weekOneMonday, 7, 59, 59, madrid)
        val atEight = instant(weekOneMonday, 8, 0, 0, madrid)
        val afterEight = instant(weekOneMonday, 8, 0, 1, madrid)
        val lateEvening = instant(weekOneMonday, 22, 30, 0, madrid)

        assertEquals(instant(weekOneMonday, 8, 0, 0, madrid), nextReminderTrigger(beforeEight, madrid))
        assertEquals(instant(weekOneTuesday, 8, 0, 0, madrid), nextReminderTrigger(atEight, madrid))
        assertEquals(instant(weekOneTuesday, 8, 0, 0, madrid), nextReminderTrigger(afterEight, madrid))
        assertEquals(instant(weekOneTuesday, 8, 0, 0, madrid), nextReminderTrigger(lateEvening, madrid))
    }

    @Test
    fun nextTriggerFollowsEightLocalAcrossDstSpringForwardAndFallBack() {
        // Europe/Madrid spring-forward: 2026-03-29 02:00 -> 03:00 (23h interval).
        val madridBeforeSpring = instant(LocalDate.of(2026, 3, 28), 8, 0, 0, madrid)
        val madridSpringNext = checkNotNull(nextReminderTrigger(madridBeforeSpring, madrid))
        assertEquals(LocalDate.of(2026, 3, 29), madridSpringNext.atZone(madrid).toLocalDate())
        assertEquals(LocalTime.of(8, 0), madridSpringNext.atZone(madrid).toLocalTime())
        assertEquals(Duration.ofHours(23), Duration.between(madridBeforeSpring, madridSpringNext))

        // Europe/Madrid fall-back: 2026-10-25 03:00 -> 02:00 (25h interval).
        val madridBeforeFall = instant(LocalDate.of(2026, 10, 24), 8, 0, 0, madrid)
        val madridFallNext = checkNotNull(nextReminderTrigger(madridBeforeFall, madrid))
        assertEquals(LocalDate.of(2026, 10, 25), madridFallNext.atZone(madrid).toLocalDate())
        assertEquals(LocalTime.of(8, 0), madridFallNext.atZone(madrid).toLocalTime())
        assertEquals(Duration.ofHours(25), Duration.between(madridBeforeFall, madridFallNext))

        // America/New_York spring-forward: 2026-03-08 (23h) and fall-back: 2026-11-01 (25h).
        val nyBeforeSpring = instant(LocalDate.of(2026, 3, 7), 8, 0, 0, newYork)
        val nySpringNext = checkNotNull(nextReminderTrigger(nyBeforeSpring, newYork))
        assertEquals(LocalTime.of(8, 0), nySpringNext.atZone(newYork).toLocalTime())
        assertEquals(Duration.ofHours(23), Duration.between(nyBeforeSpring, nySpringNext))

        val nyBeforeFall = instant(LocalDate.of(2026, 10, 31), 8, 0, 0, newYork)
        val nyFallNext = checkNotNull(nextReminderTrigger(nyBeforeFall, newYork))
        assertEquals(LocalTime.of(8, 0), nyFallNext.atZone(newYork).toLocalTime())
        assertEquals(Duration.ofHours(25), Duration.between(nyBeforeFall, nyFallNext))
    }

    @Test
    fun nextTriggerAdaptsToEastwardAndWestwardTimeZoneChangesWithoutDoubleNotifying() {
        // Eastward jump: 06:00 NY (Dec 9) -> 12:00 Madrid (Dec 9), past 08:00 Madrid -> Dec 10 08:00 Madrid.
        val nyMorning = instant(weekOneWednesday, 6, 0, 0, newYork)
        assertEquals(
            instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid),
            nextReminderTrigger(nyMorning, madrid),
        )

        // Eastward jump into early next day: 22:00 LA (Dec 8) -> 07:00 Madrid (Dec 9), notified Dec 8 -> Dec 9 08:00 Madrid.
        val laNight = instant(weekOneTuesday, 22, 0, 0, losAngeles)
        assertEquals(
            instant(weekOneWednesday, 8, 0, 0, madrid),
            nextReminderTrigger(laNight, madrid, notifiedSlots = setOf(ReminderSlot(weekOneTuesday, 8))),
        )

        // Westward jump WITHOUT prior notification today: 09:00 UTC (Dec 9) -> 04:00 NY (Dec 9) -> Dec 9 08:00 NY.
        val utcNine = instant(weekOneWednesday, 9, 0, 0, utc)
        assertEquals(
            instant(weekOneWednesday, 8, 0, 0, newYork),
            nextReminderTrigger(utcNine, newYork, notifiedSlots = setOf(ReminderSlot(weekOneTuesday, 8))),
        )

        // Westward jump AFTER notification today: notified at 08:00 UTC (Dec 9) -> move to NY (03:00 Dec 9)
        // must skip Dec 9 08:00 NY and schedule Dec 10 08:00 NY.
        val utcEight = instant(weekOneWednesday, 8, 0, 0, utc)
        assertEquals(
            instant(weekOneWednesday.plusDays(1), 8, 0, 0, newYork),
            nextReminderTrigger(utcEight, newYork, notifiedSlots = setOf(ReminderSlot(weekOneWednesday, 8))),
        )

        // Cross-dateline westward jump: notified Tue Dec 8 08:00 Tokyo -> LA Mon Dec 7 15:00
        // must skip Tue Dec 8 08:00 LA and schedule Wed Dec 9 08:00 LA.
        val tokyoTueEight = instant(weekOneTuesday, 8, 0, 0, tokyo)
        assertEquals(
            instant(weekOneWednesday, 8, 0, 0, losAngeles),
            nextReminderTrigger(tokyoTueEight, losAngeles, notifiedSlots = setOf(ReminderSlot(weekOneTuesday, 8))),
        )
    }

    @Test
    fun nextTriggerRecoversAfterManualClockRollbackFromFutureDate() {
        val now = instant(weekOneWednesday, 7, 0, 0, madrid)
        val futureNotified = setOf(ReminderSlot(LocalDate.of(2027, 5, 1), 8))
        assertEquals(
            instant(weekOneWednesday, 8, 0, 0, madrid),
            nextReminderTrigger(now, madrid, notifiedSlots = futureNotified),
        )
    }

    @Test
    fun evaluateReminderEnforcesDailyDeduplicationAndEarlyTriggerGuard() {
        val eightAm = instant(weekOneWednesday, 8, 0, 0, madrid)
        val tooEarly = instant(weekOneWednesday, 7, 58, 59, madrid)
        val withinGrace = instant(weekOneWednesday, 7, 59, 0, madrid)

        // Already notified today -> Skip(AlreadyNotified), schedule tomorrow 08:00.
        val duplicate = evaluateReminder(
            sessions = emptyList(),
            now = eightAm.plusSeconds(120),
            zone = madrid,
            notifiedSlots = setOf(ReminderSlot(weekOneWednesday, 8)),
        )
        assertEquals(
            ReminderDecision.Skip(
                reason = SkipReason.AlreadyNotified,
                nextTrigger = instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid),
            ),
            duplicate,
        )

        // Too early (>60s before 08:00) -> Skip(BeforeScheduledTime), schedule today 08:00.
        val early = evaluateReminder(
            sessions = emptyList(),
            now = tooEarly,
            zone = madrid,
            notifiedSlots = setOf(ReminderSlot(weekOneTuesday, 8)),
        )
        assertEquals(
            ReminderDecision.Skip(
                reason = SkipReason.BeforeScheduledTime,
                nextTrigger = eightAm,
            ),
            early,
        )

        // Within 60s early grace -> Deliver for today and advance next trigger to tomorrow 08:00.
        val graceDeliver = evaluateReminder(
            sessions = emptyList(),
            now = withinGrace,
            zone = madrid,
            notifiedSlots = setOf(ReminderSlot(weekOneTuesday, 8)),
        )
        assertTrue(graceDeliver is ReminderDecision.Deliver)
        graceDeliver as ReminderDecision.Deliver
        assertEquals(weekOneWednesday, graceDeliver.date)
        assertEquals(ReminderSlot(weekOneWednesday, 8), graceDeliver.slot)
        assertEquals(instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid), graceDeliver.nextTrigger)

        // Within 60s early grace when plan is complete -> Skip(PlanComplete) advancing to tomorrow 08:00.
        val allDone = listOf(
            completedSession(fullBody, weekOneMonday, id = 1),
            completedSession(upperBody, weekOneWednesday, id = 2),
            completedSession(lowerBodyCore, weekOneFriday, id = 3),
        )
        val graceComplete = evaluateReminder(
            sessions = allDone,
            now = withinGrace,
            zone = madrid,
            notifiedSlots = setOf(ReminderSlot(weekOneTuesday, 8)),
        )
        assertEquals(
            ReminderDecision.Skip(
                reason = SkipReason.PlanComplete,
                nextTrigger = instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid),
            ),
            graceComplete,
        )

        // Next local calendar day allows delivery again.
        val nextDay = evaluateReminder(
            sessions = emptyList(),
            now = instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid),
            zone = madrid,
            notifiedSlots = setOf(ReminderSlot(weekOneWednesday, 8)),
        )
        assertTrue(nextDay is ReminderDecision.Deliver)
        assertEquals(weekOneWednesday.plusDays(1), (nextDay as ReminderDecision.Deliver).date)
    }

    @Test
    fun evaluateReminderListsPendingRoutinesAndSuppressesWhenWeeklyPlanIsComplete() {
        val wedEight = instant(weekOneWednesday, 8, 0, 0, madrid)
        val tueEight = instant(weekOneTuesday, 8, 0, 0, madrid)
        val friEight = instant(weekOneFriday, 8, 0, 0, madrid)

        // 0 of 3 completed on Wednesday (training day): all 3 listed, Wednesday marked (Today).
        val threePending = evaluateReminder(emptyList(), wedEight, madrid) as ReminderDecision.Deliver
        assertEquals(listOf(fullBody, upperBody, lowerBodyCore), threePending.content.pendingRoutines)
        assertEquals("3 routines pending this week", threePending.content.title)
        assertEquals(
            "Full body strength, Upper body push & pull, Lower body & core",
            threePending.content.summary,
        )
        assertEquals(
            "Monday · Full body strength\n" +
                "Wednesday (Today) · Upper body push & pull\n" +
                "Friday · Lower body & core",
            threePending.content.expandedText,
        )

        // 1 of 3 completed on Tuesday (rest day): 2 listed, no (Today) marker.
        val monDone = listOf(completedSession(fullBody, weekOneMonday, id = 1))
        val twoPending = evaluateReminder(monDone, tueEight, madrid) as ReminderDecision.Deliver
        assertEquals(listOf(upperBody, lowerBodyCore), twoPending.content.pendingRoutines)
        assertEquals("2 routines pending this week", twoPending.content.title)
        assertEquals("Upper body push & pull, Lower body & core", twoPending.content.summary)
        assertEquals(
            "Wednesday · Upper body push & pull\n" +
                "Friday · Lower body & core",
            twoPending.content.expandedText,
        )

        // 2 of 3 completed on Friday (training day): 1 listed with singular title and (Today).
        val twoDone = monDone + completedSession(upperBody, weekOneWednesday, id = 2)
        val onePending = evaluateReminder(twoDone, friEight, madrid) as ReminderDecision.Deliver
        assertEquals(listOf(lowerBodyCore), onePending.content.pendingRoutines)
        assertEquals("1 routine pending this week", onePending.content.title)
        assertEquals("Lower body & core", onePending.content.summary)
        assertEquals("Friday (Today) · Lower body & core", onePending.content.expandedText)

        // 3 of 3 completed: suppressed.
        val allDone = twoDone + completedSession(lowerBodyCore, weekOneFriday, id = 3)
        val suppressed = evaluateReminder(allDone, friEight, madrid)
        assertEquals(
            ReminderDecision.Skip(
                reason = SkipReason.PlanComplete,
                nextTrigger = instant(weekOneFriday.plusDays(1), 8, 0, 0, madrid),
            ),
            suppressed,
        )
    }

    @Test
    fun partialActiveAndRepeatSessionsDoNotCompleteOtherPendingRoutines() {
        val monRepeat1 = completedSession(fullBody, weekOneMonday, id = 1)
        val monRepeat2 = completedSession(fullBody, weekOneMonday, id = 2)
        val upperSkipped = partialSession(
            routine = upperBody,
            startDate = weekOneWednesday,
            reps = List(upperBody.totalSets) { if (it == 0) 0 else 10 },
            id = 3,
        )
        val upperEndedEarly = partialSession(
            routine = upperBody,
            startDate = weekOneWednesday,
            reps = listOf(10, 10),
            id = 4,
        )
        val lowerActive = WorkoutSession(
            id = 5,
            routine = lowerBodyCore,
            monday = weekOneMonday.toString(),
            startedAt = 10_000L,
            startedElapsed = 1_000L,
            sets = List(lowerBodyCore.totalSets) {
                LoggedSet("Dead bug", 1, 10_000L, 15_000L, 12)
            },
            duration = null,
        )

        val sessions = listOf(monRepeat1, monRepeat2, upperSkipped, upperEndedEarly, lowerActive)
        val decision = evaluateReminder(
            sessions = sessions,
            now = instant(weekOneFriday, 8, 0, 0, madrid),
            zone = madrid,
        ) as ReminderDecision.Deliver

        assertEquals(listOf(upperBody, lowerBodyCore), decision.content.pendingRoutines)
    }

    @Test
    fun mondayRolloverSwitchesToWeekTwoAndSundaySessionCreditsPreviousWeek() {
        // Complete all Week 1 routines, including one started Sunday (credits Week 1).
        val weekOneComplete = listOf(
            completedSession(fullBody, weekOneMonday, id = 1),
            completedSession(upperBody, weekOneWednesday, id = 2),
            completedSession(lowerBodyCore, weekOneSunday, id = 3),
        )

        // Sunday 08:00 in Week 1 -> suppressed (plan complete).
        val sundayDecision = evaluateReminder(
            sessions = weekOneComplete,
            now = instant(weekOneSunday, 8, 0, 0, madrid),
            zone = madrid,
        )
        assertTrue(sundayDecision is ReminderDecision.Skip)
        assertEquals(SkipReason.PlanComplete, (sundayDecision as ReminderDecision.Skip).reason)

        // Monday 08:00 in Week 2 -> all 3 Week 2 routines are pending.
        val mondayDecision = evaluateReminder(
            sessions = weekOneComplete,
            now = instant(weekTwoMonday, 8, 0, 0, madrid),
            zone = madrid,
            notifiedSlots = setOf(ReminderSlot(weekOneSunday, 8)),
        ) as ReminderDecision.Deliver
        assertEquals(
            listOf(fullBodyStability, upperBodyShoulders, lowerBodyGlutesCore),
            mondayDecision.content.pendingRoutines,
        )
        assertEquals("3 routines pending this week", mondayDecision.content.title)
        assertEquals(
            "Full body stability, Upper body shoulders & arms, Glutes, legs & core",
            mondayDecision.content.summary,
        )
        assertEquals(
            "Monday (Today) · Full body stability\n" +
                "Wednesday · Upper body shoulders & arms\n" +
                "Friday · Glutes, legs & core",
            mondayDecision.content.expandedText,
        )
    }

    @Test
    fun optingOutWithEmptyReminderTimesCancelsAlarmsAndSkipsDbReads() = runBlocking {
        var dbReads = 0
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        val optedOutSettings = AppSettings(reminderTimes = emptySet())

        assertNull(nextReminderTrigger(instant(weekOneMonday, 7, 0, 0, madrid), madrid, reminderTimes = emptySet()))
        assertEquals(
            ReminderDecision.Skip(SkipReason.OptedOut, nextTrigger = null),
            evaluateReminder(
                sessions = emptyList(),
                now = instant(weekOneMonday, 8, 0, 0, madrid),
                zone = madrid,
                reminderTimes = emptySet(),
            ),
        )

        val coordinator = DailyReminderCoordinator(
            loadSessions = {
                dbReads += 1
                emptyList()
            },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            loadSettings = { optedOutSettings },
            now = { instant(weekOneMonday, 8, 0, 0, madrid) },
            zone = { madrid },
        )

        assertNull(coordinator.sync(forceReschedule = true))
        assertNull(coordinator.handleTrigger())
        assertEquals(2, scheduler.cancelCalls)
        assertTrue(scheduler.scheduledTriggers.isEmpty())
        assertTrue(notifier.shown.isEmpty())
        assertEquals(0, dbReads)
        assertTrue(store.notifiedSlots().isEmpty())
    }

    @Test
    fun multipleReminderTimesWithMinutesChainWithinDayAcrossMidnightAndDeduplicatePerSlot() = runBlocking {
        val times = setOf(ReminderTime(7, 15), ReminderTime(13, 30), ReminderTime(20, 45))
        val settings = AppSettings(reminderTimes = times)
        var currentNow = instant(weekOneMonday, 6, 30, 0, madrid)
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        val coordinator = DailyReminderCoordinator(
            loadSessions = { emptyList() },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            loadSettings = { settings },
            now = { currentNow },
            zone = { madrid },
        )

        // Initial sync at 06:30 schedules 07:15.
        assertEquals(instant(weekOneMonday, 7, 15, 0, madrid), coordinator.sync())

        // 07:15 fires -> delivers and chains to 13:30.
        currentNow = instant(weekOneMonday, 7, 15, 0, madrid)
        val morning = coordinator.handleTrigger() as ReminderDecision.Deliver
        assertEquals(ReminderSlot(weekOneMonday, 7, 15), morning.slot)
        assertEquals(instant(weekOneMonday, 13, 30, 0, madrid), morning.nextTrigger)

        // Retry at 07:20 is deduplicated and keeps 13:30 armed.
        currentNow = instant(weekOneMonday, 7, 20, 0, madrid)
        val morningRetry = coordinator.handleTrigger() as ReminderDecision.Skip
        assertEquals(SkipReason.AlreadyNotified, morningRetry.reason)
        assertEquals(instant(weekOneMonday, 13, 30, 0, madrid), morningRetry.nextTrigger)

        // 13:30 fires -> delivers and chains to 20:45.
        currentNow = instant(weekOneMonday, 13, 30, 0, madrid)
        val midday = coordinator.handleTrigger() as ReminderDecision.Deliver
        assertEquals(ReminderSlot(weekOneMonday, 13, 30), midday.slot)
        assertEquals(instant(weekOneMonday, 20, 45, 0, madrid), midday.nextTrigger)

        // 20:45 fires -> delivers and chains across midnight to Tuesday 07:15.
        currentNow = instant(weekOneMonday, 20, 45, 0, madrid)
        val evening = coordinator.handleTrigger() as ReminderDecision.Deliver
        assertEquals(ReminderSlot(weekOneMonday, 20, 45), evening.slot)
        assertEquals(instant(weekOneTuesday, 7, 15, 0, madrid), evening.nextTrigger)
        assertEquals(3, notifier.shown.size)
        assertEquals(
            setOf(
                ReminderSlot(weekOneMonday, 7, 15),
                ReminderSlot(weekOneMonday, 13, 30),
                ReminderSlot(weekOneMonday, 20, 45),
            ),
            store.notifiedSlots(),
        )
    }

    @Test
    fun closelySpacedReminderMinutesDoNotSkipFirstSlotAndHonorEarlyGraceForSecond() = runBlocking {
        val times = setOf(ReminderTime(8, 0), ReminderTime(8, 1))
        val settings = AppSettings(reminderTimes = times)
        var currentNow = instant(weekOneMonday, 8, 0, 0, madrid)
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        val coordinator = DailyReminderCoordinator(
            loadSessions = { emptyList() },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            loadSettings = { settings },
            now = { currentNow },
            zone = { madrid },
        )

        // At 08:00:00, 08:00 is already due -> must deliver 08:00 (not jump ahead to 08:01 within 60s grace).
        val first = coordinator.handleTrigger() as ReminderDecision.Deliver
        assertEquals(ReminderSlot(weekOneMonday, 8, 0), first.slot)
        assertEquals(instant(weekOneMonday, 8, 1, 0, madrid), first.nextTrigger)

        // When 08:01 alarm arrives 30s early at 08:00:30 after 08:00 was notified -> deliver 08:01 cleanly.
        currentNow = instant(weekOneMonday, 8, 0, 30, madrid)
        val second = coordinator.handleTrigger() as ReminderDecision.Deliver
        assertEquals(ReminderSlot(weekOneMonday, 8, 1), second.slot)
        assertEquals(instant(weekOneTuesday, 8, 0, 0, madrid), second.nextTrigger)
        assertEquals(2, notifier.shown.size)
    }

    @Test
    fun dstSpringForwardCollisionAndFallBackMinutesDeliverOnceWithoutLooping() = runBlocking {
        // Europe/Madrid spring-forward: 2026-03-29 02:00 jumps to 03:00.
        // Both 02:15 and 03:15 map to 03:15+02:00.
        val springDay = LocalDate.of(2026, 3, 29)
        val springTimes = setOf(ReminderTime(2, 15), ReminderTime(3, 15))
        val earlyGraceNow = ZonedDateTime.of(springDay, LocalTime.of(3, 14, 30), madrid).toInstant()
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        var currentNow = earlyGraceNow
        val coordinator = DailyReminderCoordinator(
            loadSessions = { emptyList() },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            loadSettings = { AppSettings(reminderTimes = springTimes) },
            now = { currentNow },
            zone = { madrid },
        )

        // Firing within early grace delivers once and advances directly to next day 02:15.
        val springDeliver = coordinator.handleTrigger() as ReminderDecision.Deliver
        val expectedNextDay = instant(springDay.plusDays(1), 2, 15, 0, madrid)
        assertEquals(expectedNextDay, springDeliver.nextTrigger)
        assertEquals(1, notifier.shown.size)

        // Syncing 10 seconds later (still before 03:15+02:00) must NOT re-arm the collapsed 02:15/03:15 instant.
        currentNow = earlyGraceNow.plusSeconds(10)
        assertEquals(expectedNextDay, coordinator.sync())

        // Duplicate trigger at 03:15:05+02:00 is deduplicated.
        currentNow = ZonedDateTime.of(springDay, LocalTime.of(3, 15, 5), madrid).toInstant()
        val springDup = coordinator.handleTrigger() as ReminderDecision.Skip
        assertEquals(SkipReason.AlreadyNotified, springDup.reason)
        assertEquals(expectedNextDay, springDup.nextTrigger)
        assertEquals(1, notifier.shown.size)

        // Europe/Madrid fall-back: 2026-10-25 has two 02:30 local times (+02:00 and +01:00).
        val fallDay = LocalDate.of(2026, 10, 25)
        val firstTwoThirty = ZonedDateTime.of(fallDay, LocalTime.of(2, 30), madrid).toInstant()
        val secondTwoThirty = firstTwoThirty.plus(Duration.ofHours(1))
        val fallFirst = evaluateReminder(
            sessions = emptyList(),
            now = firstTwoThirty,
            zone = madrid,
            reminderTimes = setOf(ReminderTime(2, 30)),
        ) as ReminderDecision.Deliver
        assertEquals(ReminderSlot(fallDay, 2, 30), fallFirst.slot)
        assertEquals(instant(fallDay.plusDays(1), 2, 30, 0, madrid), fallFirst.nextTrigger)

        val fallSecond = evaluateReminder(
            sessions = emptyList(),
            now = secondTwoThirty,
            zone = madrid,
            notifiedSlots = setOf(fallFirst.slot),
            reminderTimes = setOf(ReminderTime(2, 30)),
        ) as ReminderDecision.Skip
        assertEquals(SkipReason.AlreadyNotified, fallSecond.reason)
        assertEquals(instant(fallDay.plusDays(1), 2, 30, 0, madrid), fallSecond.nextTrigger)
    }

    @Test
    fun midnightEarlyGraceEvaluatesNextDaysWeekWhileOverdueOvernightAlarmEvaluatesCurrentWeek() {
        // Complete all of Week 1.
        val weekOneComplete = listOf(
            completedSession(fullBody, weekOneMonday, id = 1),
            completedSession(upperBody, weekOneWednesday, id = 2),
            completedSession(lowerBodyCore, weekOneFriday, id = 3),
        )

        // Midnight early grace: Sunday 23:59:30 for Monday 00:00 must evaluate Monday's Week 2 plan!
        val sundayAlmostMidnight = instant(weekOneSunday, 23, 59, 30, madrid)
        val graceDecision = evaluateReminder(
            sessions = weekOneComplete,
            now = sundayAlmostMidnight,
            zone = madrid,
            reminderTimes = setOf(ReminderTime(0, 0)),
        ) as ReminderDecision.Deliver
        assertEquals(ReminderSlot(weekTwoMonday, 0, 0), graceDecision.slot)
        assertEquals(
            listOf(fullBodyStability, upperBodyShoulders, lowerBodyGlutesCore),
            graceDecision.content.pendingRoutines,
        )
        assertTrue(graceDecision.content.expandedText.contains("Monday (Today) · Full body stability"))
        assertEquals(instant(weekTwoMonday.plusDays(1), 0, 0, 0, madrid), graceDecision.nextTrigger)

        // Overdue overnight inexact alarm: Sunday 23:00 firing 90 min late at Monday 00:30
        // must evaluate the current (Monday Week 2) plan, not Sunday's completed Week 1 plan.
        val mondayHalfPastMidnight = instant(weekTwoMonday, 0, 30, 0, madrid)
        val overdueDecision = evaluateReminder(
            sessions = weekOneComplete,
            now = mondayHalfPastMidnight,
            zone = madrid,
            reminderTimes = setOf(ReminderTime(23, 0)),
        ) as ReminderDecision.Deliver
        assertEquals(ReminderSlot(weekOneSunday, 23, 0), overdueDecision.slot)
        assertEquals(
            listOf(fullBodyStability, upperBodyShoulders, lowerBodyGlutesCore),
            overdueDecision.content.pendingRoutines,
        )
        assertTrue(overdueDecision.content.expandedText.contains("Monday (Today) · Full body stability"))
        assertEquals(instant(weekTwoMonday, 23, 0, 0, madrid), overdueDecision.nextTrigger)
    }

    @Test
    fun syncDropsOverdueAlarmWhenNewerConfiguredTimePasses() = runBlocking {
        val times = setOf(ReminderTime(8, 0), ReminderTime(9, 0))
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        var currentNow = instant(weekOneWednesday, 7, 30, 0, madrid)
        val coordinator = DailyReminderCoordinator(
            loadSessions = { emptyList() },
            store = store,
            scheduler = scheduler,
            notifier = FakeReminderNotifier(),
            canNotify = { true },
            loadSettings = { AppSettings(reminderTimes = times) },
            now = { currentNow },
            zone = { madrid },
        )

        val todayEight = instant(weekOneWednesday, 8, 0, 0, madrid)
        val tomorrowEight = instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid)
        assertEquals(todayEight, coordinator.sync())

        // At 08:20, 08:00 is still the latest due slot -> preserve overdue alarm.
        currentNow = instant(weekOneWednesday, 8, 20, 0, madrid)
        assertEquals(todayEight, coordinator.sync())
        assertEquals(1, scheduler.scheduledTriggers.size)

        // At 09:05, 09:00 has passed -> do NOT cling to stale 08:00; reschedule to tomorrow 08:00.
        currentNow = instant(weekOneWednesday, 9, 5, 0, madrid)
        assertEquals(tomorrowEight, coordinator.sync())
        assertEquals(2, scheduler.scheduledTriggers.size)
        assertEquals(tomorrowEight, scheduler.scheduledTriggers.last())
    }

    @Test
    fun sevenDayScheduleAndSpanishLanguageWorkInClosedAppReminders() = runBlocking {
        val allDays = DayOfWeek.entries.toSet()
        // Week 1 of 6 (k=7) schedules fullBody on Monday AND Sunday.
        // Completing Monday leaves Sunday's fullBody (and Tue..Sat) pending.
        val monDone = listOf(completedSession(fullBody, weekOneMonday, id = 1))
        val settings = AppSettings(
            language = AppLanguage.Es,
            trainingDays = allDays,
            reminderTimes = setOf(ReminderTime(18, 30)),
        )
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        val coordinator = DailyReminderCoordinator(
            loadSessions = { monDone },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            loadSettings = { settings },
            now = { instant(weekOneSunday, 18, 30, 0, madrid) },
            zone = { madrid },
        )

        val decision = coordinator.handleTrigger() as ReminderDecision.Deliver
        assertEquals(6, decision.content.pendingRoutines.size)
        assertEquals("6 rutinas pendientes esta semana", decision.content.title)
        assertTrue(decision.content.expandedText.contains("Domingo (Hoy) · Fuerza de cuerpo completo"))
        assertEquals(AppLanguage.Es, decision.content.language)
        assertEquals(1, notifier.shown.size)
    }

    @Test
    fun sevenDayScheduleRemindersDistinguishMissedMondayAndRepeatedMondayOnSunday() {
        val allDays = DayOfWeek.entries.toSet()
        val sundayEighteen = instant(weekOneSunday, 18, 0, 0, madrid)

        // Missing Monday and completing Sunday -> Sunday reminder lists Monday as pending, NOT Sunday.
        val sundayOnly = listOf(completedSession(fullBody, weekOneSunday, id = 1))
        val afterSundayOnly = evaluateReminder(
            sessions = sundayOnly,
            now = sundayEighteen,
            zone = madrid,
            reminderTimes = setOf(ReminderTime(18, 0)),
            trainingDays = allDays,
        ) as ReminderDecision.Deliver
        assertEquals(6, afterSundayOnly.content.pendingRoutines.size)
        assertTrue(afterSundayOnly.content.expandedText.contains("Monday · Full body strength"))
        assertTrue(!afterSundayOnly.content.expandedText.contains("Sunday"))

        // Completing Monday twice -> Sunday reminder STILL lists Sunday as pending (and NOT Monday).
        val mondayTwice = listOf(
            completedSession(fullBody, weekOneMonday, id = 1),
            completedSession(fullBody, weekOneMonday, id = 2),
        )
        val afterMondayTwice = evaluateReminder(
            sessions = mondayTwice,
            now = sundayEighteen,
            zone = madrid,
            reminderTimes = setOf(ReminderTime(18, 0)),
            trainingDays = allDays,
        ) as ReminderDecision.Deliver
        assertEquals(6, afterMondayTwice.content.pendingRoutines.size)
        assertTrue(afterMondayTwice.content.expandedText.contains("Sunday (Today) · Full body strength"))
        assertTrue(!afterMondayTwice.content.expandedText.contains("Monday"))
    }

    @Test
    fun staleEarlierUnnotifiedTimeDoesNotMisfireWhenLaterTimeWakesEarlyWhileDelayedAlarmStillFires() {
        val times = setOf(ReminderTime(8, 0), ReminderTime(20, 0))
        // At 19:58 (2 minutes before 20:00), 08:00 is 11h58m old and outside the 2-hour overdue window.
        // Even if 08:00 was never notified, evaluateReminder must skip as BeforeScheduledTime and re-arm 20:00.
        val earlyWake = evaluateReminder(
            sessions = emptyList(),
            now = instant(weekOneWednesday, 19, 58, 0, madrid),
            zone = madrid,
            notifiedSlots = emptySet(),
            reminderTimes = times,
        )
        assertEquals(
            ReminderDecision.Skip(
                reason = SkipReason.BeforeScheduledTime,
                nextTrigger = instant(weekOneWednesday, 20, 0, 0, madrid),
            ),
            earlyWake,
        )

        // Meanwhile, an inexact 08:00 alarm delayed within the 2-hour overdue window (09:30) still fires normally.
        val delayedEight = evaluateReminder(
            sessions = emptyList(),
            now = instant(weekOneWednesday, 9, 30, 0, madrid),
            zone = madrid,
            notifiedSlots = emptySet(),
            reminderTimes = times,
        ) as ReminderDecision.Deliver
        assertEquals(ReminderSlot(weekOneWednesday, 8, 0), delayedEight.slot)
        assertEquals(instant(weekOneWednesday, 20, 0, 0, madrid), delayedEight.nextTrigger)
    }

    @Test
    fun reminderSlotCodecMigratesLegacyDateAndHourFormatsAndPrunesOldEntries() {
        // Legacy migration: absent notified_slots + existing last_notified_date -> 08:00 slot.
        assertEquals(
            setOf(ReminderSlot(weekOneWednesday, 8, 0)),
            decodeLegacyReminderSlots(rawSlots = null, legacyDate = "2026-12-09"),
        )
        assertEquals(emptySet<ReminderSlot>(), decodeLegacyReminderSlots(rawSlots = null, legacyDate = "bad-date"))
        // Once notified_slots key exists (even empty), legacy date is ignored.
        assertEquals(emptySet<ReminderSlot>(), decodeLegacyReminderSlots(rawSlots = "", legacyDate = "2026-12-09"))
        // Legacy whole-hour slot format (yyyy-MM-ddTHH) decodes cleanly alongside HH:mm.
        assertEquals(
            setOf(ReminderSlot(weekOneWednesday, 8, 0), ReminderSlot(weekOneWednesday, 20, 30)),
            decodeReminderSlots("2026-12-09T08,2026-12-09T20:30"),
        )

        val slots = setOf(
            ReminderSlot(weekOneMonday.minusDays(5), 8, 0),
            ReminderSlot(weekOneMonday, 7, 15),
            ReminderSlot(weekOneMonday, 20, 45),
            ReminderSlot(weekOneWednesday, 8, 0),
        )
        val encoded = encodeReminderSlots(slots)
        assertEquals(slots, decodeReminderSlots(encoded))

        val pruned = pruneReminderSlots(slots, anchorDate = weekOneWednesday)
        assertEquals(
            setOf(
                ReminderSlot(weekOneMonday, 7, 15),
                ReminderSlot(weekOneMonday, 20, 45),
                ReminderSlot(weekOneWednesday, 8, 0),
            ),
            pruned,
        )
    }

    @Test
    fun coordinatorCancelsAlarmsAndSkipsDbWhenPermissionIsDenied() = runBlocking {
        var dbReads = 0
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        val coordinator = DailyReminderCoordinator(
            loadSessions = {
                dbReads += 1
                emptyList()
            },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { false },
            now = { instant(weekOneMonday, 8, 0, 0, madrid) },
            zone = { madrid },
        )

        assertNull(coordinator.sync())
        assertNull(coordinator.handleTrigger())
        assertEquals(2, scheduler.cancelCalls)
        assertTrue(scheduler.scheduledTriggers.isEmpty())
        assertTrue(notifier.shown.isEmpty())
        assertEquals(0, dbReads)
        assertTrue(store.notifiedSlots().isEmpty())
    }

    @Test
    fun coordinatorRevokedAtNotifyTimeCancelsAlarmWithoutRecordingNotifiedSlot() = runBlocking {
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier(allowShow = false)
        val coordinator = DailyReminderCoordinator(
            loadSessions = { emptyList() },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            now = { instant(weekOneMonday, 8, 0, 0, madrid) },
            zone = { madrid },
        )

        assertNull(coordinator.handleTrigger())
        assertEquals(1, scheduler.cancelCalls)
        assertTrue(scheduler.scheduledTriggers.isEmpty())
        assertTrue(store.notifiedSlots().isEmpty())
    }

    @Test
    fun coordinatorDeliversAtMostOncePerSlotAcrossConcurrentAndRetriedTriggers() = runBlocking {
        val dao = FakeSessionDao()
        var dbReads = 0
        val gate = CompletableDeferred<Unit>()
        val firstReadStarted = CompletableDeferred<Unit>()
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        var currentNow = instant(weekOneMonday, 8, 0, 0, madrid)

        val coordinator = DailyReminderCoordinator(
            loadSessions = {
                dbReads += 1
                if (dbReads == 1) {
                    firstReadStarted.complete(Unit)
                    gate.await()
                }
                dao.sessions()
            },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            now = { currentNow },
            zone = { madrid },
        )

        // Two concurrent triggers on the same day must be serialized and deliver only once.
        val (first, second) = coroutineScope {
            val d1 = async { coordinator.handleTrigger() }
            firstReadStarted.await()
            val d2 = async { coordinator.handleTrigger() }
            gate.complete(Unit)
            d1.await() to d2.await()
        }

        assertTrue(first is ReminderDecision.Deliver)
        assertEquals(SkipReason.AlreadyNotified, (second as ReminderDecision.Skip).reason)
        assertEquals(1, notifier.shown.size)
        assertEquals(1, dbReads)
        assertEquals(setOf(ReminderSlot(weekOneMonday, 8)), store.notifiedSlots())
        assertEquals(instant(weekOneTuesday, 8, 0, 0, madrid), scheduler.scheduledTriggers.last())

        // A later sync or retry on the same local day (even after a westward timezone shift) does not notify again.
        currentNow = instant(weekOneMonday, 8, 5, 0, madrid)
        val syncTrigger = coordinator.sync()
        assertEquals(instant(weekOneTuesday, 8, 0, 0, madrid), syncTrigger)
        val retry = coordinator.handleTrigger() as ReminderDecision.Skip
        assertEquals(SkipReason.AlreadyNotified, retry.reason)
        assertEquals(1, notifier.shown.size)
        assertEquals(1, dbReads)
    }

    @Test
    fun coordinatorSuppressesAndClearsNotificationWhenPlanIsComplete() = runBlocking {
        val dao = FakeSessionDao(
            listOf(
                completedSession(fullBody, weekOneMonday, id = 1),
                completedSession(upperBody, weekOneWednesday, id = 2),
                completedSession(lowerBodyCore, weekOneFriday, id = 3),
            ),
        )
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        val coordinator = DailyReminderCoordinator(
            loadSessions = dao::sessions,
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            now = { instant(weekOneFriday, 8, 0, 0, madrid) },
            zone = { madrid },
        )

        val decision = coordinator.handleTrigger() as ReminderDecision.Skip
        assertEquals(SkipReason.PlanComplete, decision.reason)
        assertTrue(notifier.shown.isEmpty())
        assertEquals(1, notifier.cancelCalls)
        val expectedNext = instant(weekOneFriday.plusDays(1), 8, 0, 0, madrid)
        assertEquals(expectedNext, scheduler.scheduledTriggers.single())
        assertEquals(expectedNext.toEpochMilli(), store.lastScheduledTriggerMillis())
        assertTrue(store.notifiedSlots().isEmpty())
    }

    @Test
    fun coordinatorPreservesAlarmChainWhenLoadSessionsThrows() = runBlocking {
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        val coordinator = DailyReminderCoordinator(
            loadSessions = { throw IllegalStateException("database busy") },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            now = { instant(weekOneWednesday, 8, 0, 0, madrid) },
            zone = { madrid },
        )

        var thrown: IllegalStateException? = null
        try {
            coordinator.handleTrigger()
        } catch (failure: IllegalStateException) {
            thrown = failure
        }

        assertEquals("database busy", thrown?.message)
        assertTrue(notifier.shown.isEmpty())
        assertTrue(store.notifiedSlots().isEmpty())
        val expectedTomorrow = instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid)
        assertEquals(expectedTomorrow, scheduler.scheduledTriggers.single())
        assertEquals(expectedTomorrow.toEpochMilli(), store.lastScheduledTriggerMillis())
    }

    @Test
    fun coordinatorPreservesAlarmChainWhenNotifierThrows() = runBlocking {
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier(throwOnShow = IllegalStateException("notification binder failed"))
        val coordinator = DailyReminderCoordinator(
            loadSessions = { emptyList() },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            now = { instant(weekOneWednesday, 8, 0, 0, madrid) },
            zone = { madrid },
        )

        var thrown: IllegalStateException? = null
        try {
            coordinator.handleTrigger()
        } catch (failure: IllegalStateException) {
            thrown = failure
        }

        assertEquals("notification binder failed", thrown?.message)
        assertTrue(notifier.shown.isEmpty())
        assertTrue(store.notifiedSlots().isEmpty())
        val expectedTomorrow = instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid)
        assertEquals(expectedTomorrow, scheduler.scheduledTriggers.single())
        assertEquals(expectedTomorrow.toEpochMilli(), store.lastScheduledTriggerMillis())
    }

    @Test
    fun syncPreservesOverdueInexactAlarmWithinWindowAndReschedulesOutsideWindowOrOnForceOrZoneChange() = runBlocking {
        val todayAtEight = instant(weekOneWednesday, 8, 0, 0, madrid)
        val tomorrowAtEight = instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid)
        var currentNow = instant(weekOneWednesday, 7, 30, 0, madrid)
        var currentZone = madrid
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val coordinator = DailyReminderCoordinator(
            loadSessions = { emptyList() },
            store = store,
            scheduler = scheduler,
            notifier = FakeReminderNotifier(),
            canNotify = { true },
            now = { currentNow },
            zone = { currentZone },
        )

        // Arm today's 08:00 alarm at 07:30.
        assertEquals(todayAtEight, coordinator.sync())
        assertEquals(1, scheduler.scheduledTriggers.size)
        assertEquals(todayAtEight.toEpochMilli(), store.lastScheduledTriggerMillis())

        // At 08:05 while today's inexact alarm is still pending delivery, sync keeps it intact.
        currentNow = instant(weekOneWednesday, 8, 5, 0, madrid)
        assertEquals(todayAtEight, coordinator.sync())
        assertEquals(1, scheduler.scheduledTriggers.size)
        assertEquals(todayAtEight.toEpochMilli(), store.lastScheduledTriggerMillis())

        // At 10:00 (2-hour window elapsed), sync advances to tomorrow 08:00.
        currentNow = instant(weekOneWednesday, 10, 0, 0, madrid)
        assertEquals(tomorrowAtEight, coordinator.sync())
        assertEquals(2, scheduler.scheduledTriggers.size)
        assertEquals(tomorrowAtEight, scheduler.scheduledTriggers.last())
        assertEquals(tomorrowAtEight.toEpochMilli(), store.lastScheduledTriggerMillis())

        // Re-arm today's 08:00 to test forceReschedule (e.g. BOOT_COMPLETED / MY_PACKAGE_REPLACED) at 08:05.
        store.recordScheduledTriggerMillis(todayAtEight.toEpochMilli())
        currentNow = instant(weekOneWednesday, 8, 5, 0, madrid)
        assertEquals(tomorrowAtEight, coordinator.sync(forceReschedule = true))
        assertEquals(3, scheduler.scheduledTriggers.size)
        assertEquals(tomorrowAtEight, scheduler.scheduledTriggers.last())

        // Re-arm today's 08:00 Madrid to test westward TIMEZONE_CHANGED at 08:05 Madrid -> 07:05 UTC.
        store.recordScheduledTriggerMillis(todayAtEight.toEpochMilli())
        currentNow = instant(weekOneWednesday, 8, 5, 0, madrid)
        currentZone = utc
        val utcTodayAtEight = instant(weekOneWednesday, 8, 0, 0, utc)
        assertEquals(utcTodayAtEight, coordinator.sync())
        assertEquals(4, scheduler.scheduledTriggers.size)
        assertEquals(utcTodayAtEight, scheduler.scheduledTriggers.last())
        assertEquals(utcTodayAtEight.toEpochMilli(), store.lastScheduledTriggerMillis())

        // With 08:00 UTC armed, an eastward TIMEZONE_CHANGED at 08:05 UTC -> 09:05 Madrid (inside Madrid's
        // 2-hour window, but with a different 08:00 instant) must reschedule to tomorrow 08:00 Madrid.
        currentNow = instant(weekOneWednesday, 8, 5, 0, utc)
        currentZone = madrid
        assertEquals(tomorrowAtEight, coordinator.sync())
        assertEquals(5, scheduler.scheduledTriggers.size)
        assertEquals(tomorrowAtEight, scheduler.scheduledTriggers.last())
        assertEquals(tomorrowAtEight.toEpochMilli(), store.lastScheduledTriggerMillis())
    }

    @Test
    fun firstEverSyncAfterEightSchedulesTomorrow() = runBlocking {
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val coordinator = DailyReminderCoordinator(
            loadSessions = { emptyList() },
            store = store,
            scheduler = scheduler,
            notifier = FakeReminderNotifier(),
            canNotify = { true },
            now = { instant(weekOneWednesday, 8, 5, 0, madrid) },
            zone = { madrid },
        )

        val expectedTomorrow = instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid)
        assertEquals(expectedTomorrow, coordinator.sync())
        assertEquals(expectedTomorrow, scheduler.scheduledTriggers.single())
        assertEquals(expectedTomorrow.toEpochMilli(), store.lastScheduledTriggerMillis())
    }

    @Test
    fun coordinatorEarlyTriggerSkipsDbAndReschedulesForTodaysEightAm() = runBlocking {
        var dbReads = 0
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        val coordinator = DailyReminderCoordinator(
            loadSessions = {
                dbReads += 1
                emptyList()
            },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            now = { instant(weekOneWednesday, 6, 30, 0, madrid) },
            zone = { madrid },
        )

        val decision = coordinator.handleTrigger() as ReminderDecision.Skip
        assertEquals(SkipReason.BeforeScheduledTime, decision.reason)
        assertEquals(0, dbReads)
        assertTrue(notifier.shown.isEmpty())
        assertTrue(store.notifiedSlots().isEmpty())
        assertEquals(instant(weekOneWednesday, 8, 0, 0, madrid), scheduler.scheduledTriggers.single())
    }

    @Test
    fun coordinatorHandlesTimeZoneChangeAndPermissionRevocationEndToEnd() = runBlocking {
        var currentNow = instant(weekOneWednesday, 7, 0, 0, utc)
        var currentZone = utc
        var permitted = true
        var dbReads = 0
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler()
        val notifier = FakeReminderNotifier()
        val coordinator = DailyReminderCoordinator(
            loadSessions = {
                dbReads += 1
                emptyList()
            },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { permitted },
            now = { currentNow },
            zone = { currentZone },
        )

        // 07:00 UTC -> sync schedules 08:00 UTC.
        assertEquals(instant(weekOneWednesday, 8, 0, 0, utc), coordinator.sync())

        // 08:00 UTC -> delivers once and schedules Thursday 08:00 UTC.
        currentNow = instant(weekOneWednesday, 8, 0, 0, utc)
        assertTrue(coordinator.handleTrigger() is ReminderDecision.Deliver)
        assertEquals(1, notifier.shown.size)
        assertEquals(1, dbReads)

        // Device moves west to New York (still Wednesday 03:00 EST): sync reschedules to Thursday 08:00 EST.
        currentZone = newYork
        assertEquals(instant(weekOneWednesday.plusDays(1), 8, 0, 0, newYork), coordinator.sync())
        // Stale alarm firing at 08:00 EST on the same calendar day is deduplicated without hitting DB.
        currentNow = instant(weekOneWednesday, 8, 0, 0, newYork)
        val duplicate = coordinator.handleTrigger() as ReminderDecision.Skip
        assertEquals(SkipReason.AlreadyNotified, duplicate.reason)
        assertEquals(1, notifier.shown.size)
        assertEquals(1, dbReads)

        // Permission revoked before Thursday 08:00 EST -> cancels alarm, clears tracked trigger, and never posts.
        permitted = false
        currentNow = instant(weekOneWednesday.plusDays(1), 8, 0, 0, newYork)
        assertNull(coordinator.handleTrigger())
        assertEquals(1, scheduler.cancelCalls)
        assertNull(store.lastScheduledTriggerMillis())
        assertEquals(1, notifier.shown.size)
        assertEquals(1, dbReads)
    }

    @Test
    fun pendingPlannedDaysReflectsWeeklyStatusInScheduleOrder() {
        val completedMon = completedSession(fullBody, weekOneMonday, id = 1)
        val remaining = pendingPlannedDays(listOf(completedMon), weekOneWednesday)
        assertEquals(listOf(upperBody, lowerBodyCore), remaining.map { it.routine })
    }

    @Test
    fun delayedSameDayAlarmBeyondTwoHoursStillDeliversWhenScheduledTriggerIsKnown() = runBlocking {
        val times = setOf(ReminderTime(8, 0), ReminderTime(20, 0))
        val eightAm = instant(weekOneWednesday, 8, 0, 0, madrid)
        val eightPm = instant(weekOneWednesday, 20, 0, 0, madrid)
        var currentNow = instant(weekOneWednesday, 11, 30, 0, madrid)
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler(exactAllowed = true)
        val notifier = FakeReminderNotifier()
        val coordinator = DailyReminderCoordinator(
            loadSessions = { emptyList() },
            store = store,
            scheduler = scheduler,
            notifier = notifier,
            canNotify = { true },
            loadSettings = { AppSettings(reminderTimes = times) },
            now = { currentNow },
            zone = { madrid },
        )

        // 08:00 alarm delayed 3.5 hours until 11:30 must still deliver when its scheduledTrigger is passed.
        val delivered = coordinator.handleTrigger(scheduledTrigger = eightAm) as ReminderDecision.Deliver
        assertEquals(ReminderSlot(weekOneWednesday, 8, 0), delivered.slot)
        assertEquals(eightPm, delivered.nextTrigger)
        assertEquals(1, notifier.shown.size)
        assertEquals(setOf(ReminderSlot(weekOneWednesday, 8, 0)), store.notifiedSlots())
        assertTrue(store.lastScheduledWasExact())

        // A duplicate retry of the same delayed 08:00 trigger is deduplicated cleanly.
        currentNow = instant(weekOneWednesday, 11, 31, 0, madrid)
        val retry = coordinator.handleTrigger(scheduledTrigger = eightAm) as ReminderDecision.Skip
        assertEquals(SkipReason.AlreadyNotified, retry.reason)
        assertEquals(eightPm, retry.nextTrigger)
        assertEquals(1, notifier.shown.size)
    }

    @Test
    fun earlyScheduledLaterAlarmAndStalePreviousDayAlarmRespectGuards() {
        val times = setOf(ReminderTime(8, 0), ReminderTime(20, 0))
        val todayEight = instant(weekOneWednesday, 8, 0, 0, madrid)
        val todayTwenty = instant(weekOneWednesday, 20, 0, 0, madrid)
        val yesterdayEight = instant(weekOneTuesday, 8, 0, 0, madrid)

        // 20:00 alarm waking 2 minutes early at 19:58 must NOT misfire unnotified 08:00.
        val earlyEvening = evaluateReminder(
            sessions = emptyList(),
            now = instant(weekOneWednesday, 19, 58, 0, madrid),
            zone = madrid,
            reminderTimes = times,
            scheduledTrigger = todayTwenty,
        )
        assertEquals(
            ReminderDecision.Skip(SkipReason.BeforeScheduledTime, nextTrigger = todayTwenty),
            earlyEvening,
        )

        // Stale alarm from yesterday 08:00 arriving next morning at 07:30 must NOT fire early; re-arm today 08:00.
        val staleYesterday = evaluateReminder(
            sessions = emptyList(),
            now = instant(weekOneWednesday, 7, 30, 0, madrid),
            zone = madrid,
            reminderTimes = times,
            scheduledTrigger = yesterdayEight,
        )
        assertEquals(
            ReminderDecision.Skip(SkipReason.BeforeScheduledTime, nextTrigger = todayEight),
            staleYesterday,
        )

        // Overnight alarm from Sunday 23:00 arriving Monday 00:30 (within 2h window) still delivers for Week 2.
        val sundayLate = instant(weekOneSunday, 23, 0, 0, madrid)
        val overnight = evaluateReminder(
            sessions = emptyList(),
            now = instant(weekTwoMonday, 0, 30, 0, madrid),
            zone = madrid,
            reminderTimes = setOf(ReminderTime(23, 0)),
            scheduledTrigger = sundayLate,
        ) as ReminderDecision.Deliver
        assertEquals(ReminderSlot(weekOneSunday, 23, 0), overnight.slot)
        assertEquals(instant(weekTwoMonday, 23, 0, 0, madrid), overnight.nextTrigger)
    }

    @Test
    fun syncReschedulesWhenOsClearedAlarmOrExactAlarmsBecomeAvailable() = runBlocking {
        val todayEight = instant(weekOneWednesday, 8, 0, 0, madrid)
        val tomorrowEight = instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid)
        var currentNow = instant(weekOneWednesday, 7, 30, 0, madrid)
        val store = FakeReminderStateStore()
        val scheduler = FakeReminderAlarmScheduler(exactAllowed = false)
        val coordinator = DailyReminderCoordinator(
            loadSessions = { emptyList() },
            store = store,
            scheduler = scheduler,
            notifier = FakeReminderNotifier(),
            canNotify = { true },
            now = { currentNow },
            zone = { madrid },
        )

        // Initial inexact schedule for today 08:00.
        assertEquals(todayEight, coordinator.sync())
        assertEquals(1, scheduler.scheduledTriggers.size)
        assertEquals(false, store.lastScheduledWasExact())

        // If the OS wiped the PendingIntent/alarm (e.g. force-stop/reboot), sync at 08:15 must reschedule.
        currentNow = instant(weekOneWednesday, 8, 15, 0, madrid)
        scheduler.alarmPresent = false
        assertEquals(tomorrowEight, coordinator.sync())
        assertEquals(2, scheduler.scheduledTriggers.size)
        assertEquals(tomorrowEight, scheduler.scheduledTriggers.last())

        // Re-arm today 08:00 as inexact, then grant exact alarms -> sync at 08:15 upgrades instead of clinging.
        store.recordScheduledTriggerMillis(todayEight.toEpochMilli())
        store.recordScheduledWasExact(false)
        scheduler.alarmPresent = true
        scheduler.exactAllowed = true
        assertEquals(tomorrowEight, coordinator.sync())
        assertEquals(3, scheduler.scheduledTriggers.size)
        assertEquals(true, store.lastScheduledWasExact())
    }

    private fun instant(date: LocalDate, hour: Int, minute: Int, second: Int, zone: ZoneId): Instant =
        ZonedDateTime.of(date, LocalTime.of(hour, minute, second), zone).toInstant()

    private fun completedSession(
        routine: Routine,
        startDate: LocalDate,
        id: Long,
        plannedDay: String? = startDate.dayOfWeek.name,
    ): WorkoutSession =
        partialSession(routine, startDate, List(routine.totalSets) { 10 }, id, plannedDay)

    private fun partialSession(
        routine: Routine,
        startDate: LocalDate,
        reps: List<Int>,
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
        reps.forEachIndexed { index, count ->
            val start = 2_000L + 10_000L * index
            active = active.startSet(Moment(50_000L + start, start)).finishSet(start + 5_000L).confirm(count)
        }
        return active.finish(90_000L)
    }

    private class FakeReminderStateStore(
        initialSlots: Set<ReminderSlot> = emptySet(),
        private var lastScheduledMillis: Long? = null,
        private var lastExact: Boolean = false,
    ) : ReminderStateStore {
        private var slots: Set<ReminderSlot> = initialSlots

        override fun notifiedSlots(): Set<ReminderSlot> = slots
        override fun recordNotifiedSlot(slot: ReminderSlot) {
            slots = pruneReminderSlots(slots + slot, slot.date)
        }

        override fun lastScheduledTriggerMillis(): Long? = lastScheduledMillis
        override fun recordScheduledTriggerMillis(triggerMillis: Long?) {
            lastScheduledMillis = triggerMillis
        }

        override fun lastScheduledWasExact(): Boolean = lastExact
        override fun recordScheduledWasExact(exact: Boolean) {
            lastExact = exact
        }
    }

    private class FakeReminderAlarmScheduler(
        var alarmPresent: Boolean = true,
        var exactAllowed: Boolean = false,
    ) : ReminderAlarmScheduler {
        val scheduledTriggers = mutableListOf<Instant>()
        var cancelCalls: Int = 0
            private set

        override fun schedule(triggerAt: Instant) {
            scheduledTriggers += triggerAt
            alarmPresent = true
        }

        override fun cancel() {
            cancelCalls += 1
            alarmPresent = false
        }

        override fun hasScheduledAlarm(): Boolean = alarmPresent

        override fun canScheduleExactAlarms(): Boolean = exactAllowed
    }

    private class FakeReminderNotifier(
        private val allowShow: Boolean = true,
        private val throwOnShow: Exception? = null,
    ) : ReminderNotifier {
        val shown = mutableListOf<ReminderContent>()
        var cancelCalls: Int = 0
            private set

        override fun show(content: ReminderContent): Boolean {
            throwOnShow?.let { throw it }
            if (!allowShow) return false
            shown += content
            return true
        }

        override fun cancel() {
            cancelCalls += 1
        }
    }
}
