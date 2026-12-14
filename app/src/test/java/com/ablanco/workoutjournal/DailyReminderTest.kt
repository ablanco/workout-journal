package com.ablanco.workoutjournal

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
import org.junit.Assert.assertFalse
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
        val madridSpringNext = nextReminderTrigger(madridBeforeSpring, madrid)
        assertEquals(LocalDate.of(2026, 3, 29), madridSpringNext.atZone(madrid).toLocalDate())
        assertEquals(LocalTime.of(8, 0), madridSpringNext.atZone(madrid).toLocalTime())
        assertEquals(Duration.ofHours(23), Duration.between(madridBeforeSpring, madridSpringNext))

        // Europe/Madrid fall-back: 2026-10-25 03:00 -> 02:00 (25h interval).
        val madridBeforeFall = instant(LocalDate.of(2026, 10, 24), 8, 0, 0, madrid)
        val madridFallNext = nextReminderTrigger(madridBeforeFall, madrid)
        assertEquals(LocalDate.of(2026, 10, 25), madridFallNext.atZone(madrid).toLocalDate())
        assertEquals(LocalTime.of(8, 0), madridFallNext.atZone(madrid).toLocalTime())
        assertEquals(Duration.ofHours(25), Duration.between(madridBeforeFall, madridFallNext))

        // America/New_York spring-forward: 2026-03-08 (23h) and fall-back: 2026-11-01 (25h).
        val nyBeforeSpring = instant(LocalDate.of(2026, 3, 7), 8, 0, 0, newYork)
        val nySpringNext = nextReminderTrigger(nyBeforeSpring, newYork)
        assertEquals(LocalTime.of(8, 0), nySpringNext.atZone(newYork).toLocalTime())
        assertEquals(Duration.ofHours(23), Duration.between(nyBeforeSpring, nySpringNext))

        val nyBeforeFall = instant(LocalDate.of(2026, 10, 31), 8, 0, 0, newYork)
        val nyFallNext = nextReminderTrigger(nyBeforeFall, newYork)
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
            nextReminderTrigger(laNight, madrid, lastNotifiedDate = weekOneTuesday),
        )

        // Westward jump WITHOUT prior notification today: 09:00 UTC (Dec 9) -> 04:00 NY (Dec 9) -> Dec 9 08:00 NY.
        val utcNine = instant(weekOneWednesday, 9, 0, 0, utc)
        assertEquals(
            instant(weekOneWednesday, 8, 0, 0, newYork),
            nextReminderTrigger(utcNine, newYork, lastNotifiedDate = weekOneTuesday),
        )

        // Westward jump AFTER notification today: notified at 08:00 UTC (Dec 9) -> move to NY (03:00 Dec 9)
        // must skip Dec 9 08:00 NY and schedule Dec 10 08:00 NY.
        val utcEight = instant(weekOneWednesday, 8, 0, 0, utc)
        assertEquals(
            instant(weekOneWednesday.plusDays(1), 8, 0, 0, newYork),
            nextReminderTrigger(utcEight, newYork, lastNotifiedDate = weekOneWednesday),
        )

        // Cross-dateline westward jump: notified Tue Dec 8 08:00 Tokyo -> LA Mon Dec 7 15:00
        // must skip Tue Dec 8 08:00 LA and schedule Wed Dec 9 08:00 LA.
        val tokyoTueEight = instant(weekOneTuesday, 8, 0, 0, tokyo)
        assertEquals(
            instant(weekOneWednesday, 8, 0, 0, losAngeles),
            nextReminderTrigger(tokyoTueEight, losAngeles, lastNotifiedDate = weekOneTuesday),
        )
    }

    @Test
    fun nextTriggerRecoversAfterManualClockRollbackFromFutureDate() {
        val now = instant(weekOneWednesday, 7, 0, 0, madrid)
        val futureNotified = LocalDate.of(2027, 5, 1)
        assertEquals(
            instant(weekOneWednesday, 8, 0, 0, madrid),
            nextReminderTrigger(now, madrid, lastNotifiedDate = futureNotified),
        )
    }

    @Test
    fun evaluateReminderEnforcesDailyDeduplicationAndEarlyTriggerGuard() {
        val eightAm = instant(weekOneWednesday, 8, 0, 0, madrid)
        val tooEarly = instant(weekOneWednesday, 7, 58, 59, madrid)
        val withinGrace = instant(weekOneWednesday, 7, 59, 0, madrid)

        // Already notified today -> Skip(AlreadyNotifiedToday), schedule tomorrow 08:00.
        val duplicate = evaluateReminder(
            sessions = emptyList(),
            now = eightAm.plusSeconds(120),
            zone = madrid,
            lastNotifiedDate = weekOneWednesday,
        )
        assertEquals(
            ReminderDecision.Skip(
                reason = SkipReason.AlreadyNotifiedToday,
                nextTrigger = instant(weekOneWednesday.plusDays(1), 8, 0, 0, madrid),
            ),
            duplicate,
        )

        // Too early (>60s before 08:00) -> Skip(BeforeScheduledTime), schedule today 08:00.
        val early = evaluateReminder(
            sessions = emptyList(),
            now = tooEarly,
            zone = madrid,
            lastNotifiedDate = weekOneTuesday,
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
            lastNotifiedDate = weekOneTuesday,
        )
        assertTrue(graceDeliver is ReminderDecision.Deliver)
        graceDeliver as ReminderDecision.Deliver
        assertEquals(weekOneWednesday, graceDeliver.date)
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
            lastNotifiedDate = weekOneTuesday,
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
            lastNotifiedDate = weekOneWednesday,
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
        val threePending = evaluateReminder(emptyList(), wedEight, madrid, null) as ReminderDecision.Deliver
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
        val twoPending = evaluateReminder(monDone, tueEight, madrid, null) as ReminderDecision.Deliver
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
        val onePending = evaluateReminder(twoDone, friEight, madrid, null) as ReminderDecision.Deliver
        assertEquals(listOf(lowerBodyCore), onePending.content.pendingRoutines)
        assertEquals("1 routine pending this week", onePending.content.title)
        assertEquals("Lower body & core", onePending.content.summary)
        assertEquals("Friday (Today) · Lower body & core", onePending.content.expandedText)

        // 3 of 3 completed: suppressed.
        val allDone = twoDone + completedSession(lowerBodyCore, weekOneFriday, id = 3)
        val suppressed = evaluateReminder(allDone, friEight, madrid, null)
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
            lastNotifiedDate = null,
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
            lastNotifiedDate = null,
        )
        assertTrue(sundayDecision is ReminderDecision.Skip)
        assertEquals(SkipReason.PlanComplete, (sundayDecision as ReminderDecision.Skip).reason)

        // Monday 08:00 in Week 2 -> all 3 Week 2 routines are pending.
        val mondayDecision = evaluateReminder(
            sessions = weekOneComplete,
            now = instant(weekTwoMonday, 8, 0, 0, madrid),
            zone = madrid,
            lastNotifiedDate = weekOneSunday,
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
        assertNull(store.lastNotifiedDate())
    }

    @Test
    fun coordinatorRevokedAtNotifyTimeCancelsAlarmWithoutRecordingNotifiedDate() = runBlocking {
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
        assertNull(store.lastNotifiedDate())
    }

    @Test
    fun coordinatorDeliversAtMostOncePerDayAcrossConcurrentAndRetriedTriggers() = runBlocking {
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
        assertEquals(SkipReason.AlreadyNotifiedToday, (second as ReminderDecision.Skip).reason)
        assertEquals(1, notifier.shown.size)
        assertEquals(1, dbReads)
        assertEquals(weekOneMonday, store.lastNotifiedDate())
        assertEquals(instant(weekOneTuesday, 8, 0, 0, madrid), scheduler.scheduledTriggers.last())

        // A later sync or retry on the same local day (even after a westward timezone shift) does not notify again.
        currentNow = instant(weekOneMonday, 8, 5, 0, madrid)
        val syncTrigger = coordinator.sync()
        assertEquals(instant(weekOneTuesday, 8, 0, 0, madrid), syncTrigger)
        val retry = coordinator.handleTrigger() as ReminderDecision.Skip
        assertEquals(SkipReason.AlreadyNotifiedToday, retry.reason)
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
        assertEquals(instant(weekOneFriday.plusDays(1), 8, 0, 0, madrid), scheduler.scheduledTriggers.single())
        assertNull(store.lastNotifiedDate())

        assertTrue(coordinator.dismissIfPlanComplete())
        assertEquals(2, notifier.cancelCalls)
    }

    @Test
    fun dismissIfPlanCompleteLeavesNotificationWhenRoutinesRemainPending() = runBlocking {
        val dao = FakeSessionDao(listOf(completedSession(fullBody, weekOneMonday, id = 1)))
        val notifier = FakeReminderNotifier()
        val coordinator = DailyReminderCoordinator(
            loadSessions = dao::sessions,
            store = FakeReminderStateStore(),
            scheduler = FakeReminderAlarmScheduler(),
            notifier = notifier,
            canNotify = { true },
            now = { instant(weekOneWednesday, 18, 0, 0, madrid) },
            zone = { madrid },
        )

        assertFalse(coordinator.dismissIfPlanComplete())
        assertEquals(0, notifier.cancelCalls)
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
        assertNull(store.lastNotifiedDate())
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
        assertEquals(SkipReason.AlreadyNotifiedToday, duplicate.reason)
        assertEquals(1, notifier.shown.size)
        assertEquals(1, dbReads)

        // Permission revoked before Thursday 08:00 EST -> cancels alarm and never posts.
        permitted = false
        currentNow = instant(weekOneWednesday.plusDays(1), 8, 0, 0, newYork)
        assertNull(coordinator.handleTrigger())
        assertEquals(1, scheduler.cancelCalls)
        assertEquals(1, notifier.shown.size)
        assertEquals(1, dbReads)
    }

    @Test
    fun pendingRoutinesHelperAndViewModelCompletionHookReflectWeeklyStatus() {
        val completedMon = completedSession(fullBody, weekOneMonday, id = 1)
        assertEquals(listOf(upperBody, lowerBodyCore), pendingRoutines(listOf(completedMon), weekOneWednesday))

        var finishedCallbacks = 0
        val dao = FakeSessionDao()
        var currentMoment = Moment(
            wallMillis = instant(weekOneMonday, 18, 0, 0, madrid).toEpochMilli(),
            elapsedMillis = 10_000L,
        )
        val model = JournalViewModel(
            dao = dao,
            savedState = androidx.lifecycle.SavedStateHandle(),
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            now = { currentMoment },
            zone = { madrid },
            onSessionFinished = { finishedCallbacks += 1 },
        )

        // Ending early produces a partial session -> does not trigger completion callback.
        model.start(fullBody)
        model.finish(checkNotNull(model.active))
        assertEquals(0, finishedCallbacks)

        // Completing all sets produces a completed session -> triggers completion callback once.
        model.start(fullBody)
        repeat(fullBody.totalSets) { index ->
            val setStart = 20_000L + index * 30_000L
            currentMoment = Moment(currentMoment.wallMillis + 30_000L, setStart)
            model.startSet(checkNotNull(model.active))
            currentMoment = Moment(currentMoment.wallMillis + 15_000L, setStart + 15_000L)
            model.finishSet(checkNotNull(model.active))
            model.confirm(checkNotNull(model.active), 10)
        }
        model.finish(checkNotNull(model.active))
        assertEquals(1, finishedCallbacks)
    }

    private fun instant(date: LocalDate, hour: Int, minute: Int, second: Int, zone: ZoneId): Instant =
        ZonedDateTime.of(date, LocalTime.of(hour, minute, second), zone).toInstant()

    private fun completedSession(routine: Routine, startDate: LocalDate, id: Long): WorkoutSession =
        partialSession(routine, startDate, List(routine.totalSets) { 10 }, id)

    private fun partialSession(
        routine: Routine,
        startDate: LocalDate,
        reps: List<Int>,
        id: Long,
    ): WorkoutSession {
        var active = WorkoutSession(
            id = id,
            routine = routine,
            monday = startDate.monday().toString(),
            startedAt = 50_000L,
            startedElapsed = 1_000L,
        )
        reps.forEachIndexed { index, count ->
            val start = 2_000L + 10_000L * index
            active = active.startSet(Moment(50_000L + start, start)).finishSet(start + 5_000L).confirm(count)
        }
        return active.finish(90_000L)
    }

    private class FakeReminderStateStore(
        private var lastDate: LocalDate? = null,
    ) : ReminderStateStore {
        override fun lastNotifiedDate(): LocalDate? = lastDate
        override fun recordNotifiedDate(date: LocalDate) {
            lastDate = date
        }
    }

    private class FakeReminderAlarmScheduler : ReminderAlarmScheduler {
        val scheduledTriggers = mutableListOf<Instant>()
        var cancelCalls: Int = 0
            private set

        override fun schedule(triggerAt: Instant) {
            scheduledTriggers += triggerAt
        }

        override fun cancel() {
            cancelCalls += 1
        }
    }

    private class FakeReminderNotifier(
        private val allowShow: Boolean = true,
    ) : ReminderNotifier {
        val shown = mutableListOf<ReminderContent>()
        var cancelCalls: Int = 0
            private set

        override fun show(content: ReminderContent): Boolean {
            if (!allowShow) return false
            shown += content
            return true
        }

        override fun cancel() {
            cancelCalls += 1
        }
    }
}
