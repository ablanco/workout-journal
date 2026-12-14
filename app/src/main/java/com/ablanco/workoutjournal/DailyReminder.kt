package com.ablanco.workoutjournal

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

val REMINDER_TIME: LocalTime = LocalTime.of(8, 0)
val EARLY_DELIVERY_GRACE: Duration = Duration.ofSeconds(60)
val INEXACT_OVERDUE_WINDOW: Duration = Duration.ofHours(2)

data class ReminderContent(
    val title: String,
    val summary: String,
    val expandedText: String,
    val pendingRoutines: List<Routine>,
)

enum class SkipReason {
    AlreadyNotifiedToday,
    BeforeScheduledTime,
    PlanComplete,
}

sealed interface ReminderDecision {
    val nextTrigger: Instant

    data class Deliver(
        val date: LocalDate,
        val content: ReminderContent,
        override val nextTrigger: Instant,
    ) : ReminderDecision

    data class Skip(
        val reason: SkipReason,
        override val nextTrigger: Instant,
    ) : ReminderDecision
}

fun localReminderInstant(date: LocalDate, zone: ZoneId): Instant =
    ZonedDateTime.of(date, REMINDER_TIME, zone).toInstant()

fun nextReminderTrigger(
    now: Instant,
    zone: ZoneId,
    lastNotifiedDate: LocalDate? = null,
): Instant {
    val today = now.atZone(zone).toLocalDate()
    val todayAtEight = localReminderInstant(today, zone)
    var candidateDate = if (lastNotifiedDate == today || !todayAtEight.isAfter(now)) {
        today.plusDays(1)
    } else {
        today
    }
    if (candidateDate == lastNotifiedDate) {
        candidateDate = candidateDate.plusDays(1)
    }
    return localReminderInstant(candidateDate, zone)
}

fun pendingPlannedDays(sessions: List<WorkoutSession>, today: LocalDate): List<PlannedDay> {
    val monday = today.monday()
    return weeklyPlanFor(today).schedule.filter { planned ->
        val routine = planned.routine
        routine != null && !sessions.isComplete(routine, monday)
    }
}

fun buildReminderContent(pendingDays: List<PlannedDay>, today: LocalDate): ReminderContent {
    require(pendingDays.isNotEmpty()) { "Reminder content requires at least one pending routine." }
    val pending = pendingDays.map { checkNotNull(it.routine) }
    val title = if (pending.size == 1) {
        "1 routine pending this week"
    } else {
        "${pending.size} routines pending this week"
    }
    val summary = pending.joinToString(", ") { it.name }
    val expandedText = pendingDays.joinToString("\n") { planned ->
        val routine = checkNotNull(planned.routine)
        val weekday = dayName(planned.day)
        val dayLabel = if (planned.day == today.dayOfWeek) "$weekday (Today)" else weekday
        "$dayLabel · ${routine.name}"
    }
    return ReminderContent(
        title = title,
        summary = summary,
        expandedText = expandedText,
        pendingRoutines = pending,
    )
}

private fun checkPreDeliverySkip(
    now: Instant,
    zone: ZoneId,
    lastNotifiedDate: LocalDate?,
): ReminderDecision.Skip? {
    val today = now.atZone(zone).toLocalDate()
    val todayAtEight = localReminderInstant(today, zone)
    if (lastNotifiedDate == today) {
        return ReminderDecision.Skip(
            reason = SkipReason.AlreadyNotifiedToday,
            nextTrigger = nextReminderTrigger(now, zone, lastNotifiedDate),
        )
    }
    if (now.isBefore(todayAtEight.minus(EARLY_DELIVERY_GRACE))) {
        return ReminderDecision.Skip(
            reason = SkipReason.BeforeScheduledTime,
            nextTrigger = nextReminderTrigger(now, zone, lastNotifiedDate),
        )
    }
    return null
}

fun evaluateReminder(
    sessions: List<WorkoutSession>,
    now: Instant,
    zone: ZoneId,
    lastNotifiedDate: LocalDate?,
): ReminderDecision {
    checkPreDeliverySkip(now, zone, lastNotifiedDate)?.let { return it }
    val today = now.atZone(zone).toLocalDate()
    val nextDayTrigger = localReminderInstant(today.plusDays(1), zone)
    val pending = pendingPlannedDays(sessions, today)
    if (pending.isEmpty()) {
        return ReminderDecision.Skip(
            reason = SkipReason.PlanComplete,
            nextTrigger = nextDayTrigger,
        )
    }
    return ReminderDecision.Deliver(
        date = today,
        content = buildReminderContent(pending, today),
        nextTrigger = nextDayTrigger,
    )
}

interface ReminderStateStore {
    fun lastNotifiedDate(): LocalDate?
    fun recordNotifiedDate(date: LocalDate)
    fun lastScheduledTriggerMillis(): Long?
    fun recordScheduledTriggerMillis(triggerMillis: Long?)
}

interface ReminderAlarmScheduler {
    fun schedule(triggerAt: Instant)
    fun cancel()
}

interface ReminderNotifier {
    fun show(content: ReminderContent): Boolean
    fun cancel()
}

class DailyReminderCoordinator(
    private val loadSessions: suspend () -> List<WorkoutSession>,
    private val store: ReminderStateStore,
    private val scheduler: ReminderAlarmScheduler,
    private val notifier: ReminderNotifier,
    private val canNotify: () -> Boolean,
    private val now: () -> Instant = { Instant.now() },
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    private val mutex: Mutex = Mutex(),
) {
    private fun scheduleAndRecord(trigger: Instant) {
        scheduler.schedule(trigger)
        store.recordScheduledTriggerMillis(trigger.toEpochMilli())
    }

    private fun cancelAndClear() {
        scheduler.cancel()
        store.recordScheduledTriggerMillis(null)
    }

    suspend fun sync(forceReschedule: Boolean = false): Instant? = mutex.withLock {
        if (!canNotify()) {
            cancelAndClear()
            return@withLock null
        }
        val currentNow = now()
        val currentZone = zone()
        val today = currentNow.atZone(currentZone).toLocalDate()
        val todayAtEight = localReminderInstant(today, currentZone)
        val lastNotified = store.lastNotifiedDate()
        if (
            !forceReschedule &&
            lastNotified != today &&
            store.lastScheduledTriggerMillis() == todayAtEight.toEpochMilli() &&
            !currentNow.isBefore(todayAtEight) &&
            currentNow.isBefore(todayAtEight.plus(INEXACT_OVERDUE_WINDOW))
        ) {
            return@withLock todayAtEight
        }
        val trigger = nextReminderTrigger(
            now = currentNow,
            zone = currentZone,
            lastNotifiedDate = lastNotified,
        )
        scheduleAndRecord(trigger)
        trigger
    }

    suspend fun handleTrigger(): ReminderDecision? = mutex.withLock {
        if (!canNotify()) {
            cancelAndClear()
            return@withLock null
        }
        val currentNow = now()
        val currentZone = zone()
        val lastNotified = store.lastNotifiedDate()

        checkPreDeliverySkip(currentNow, currentZone, lastNotified)?.let { skip ->
            scheduleAndRecord(skip.nextTrigger)
            return@withLock skip
        }

        val nextDayTrigger = localReminderInstant(
            currentNow.atZone(currentZone).toLocalDate().plusDays(1),
            currentZone,
        )
        var chainHandled = false
        try {
            val sessions = loadSessions()
            val decision = evaluateReminder(
                sessions = sessions,
                now = currentNow,
                zone = currentZone,
                lastNotifiedDate = lastNotified,
            )
            when (decision) {
                is ReminderDecision.Deliver -> {
                    if (notifier.show(decision.content)) {
                        store.recordNotifiedDate(decision.date)
                        scheduleAndRecord(decision.nextTrigger)
                        chainHandled = true
                    } else {
                        cancelAndClear()
                        chainHandled = true
                        return@withLock null
                    }
                }
                is ReminderDecision.Skip -> {
                    if (decision.reason == SkipReason.PlanComplete) {
                        notifier.cancel()
                    }
                    scheduleAndRecord(decision.nextTrigger)
                    chainHandled = true
                }
            }
            decision
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (!chainHandled && canNotify()) {
                scheduleAndRecord(nextDayTrigger)
            }
            throw failure
        }
    }
}
