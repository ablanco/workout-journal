package com.ablanco.workoutjournal

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

val REMINDER_TIME: LocalTime = LocalTime.of(8, 0)
val EARLY_DELIVERY_GRACE: Duration = Duration.ofSeconds(60)
val INEXACT_OVERDUE_WINDOW: Duration = Duration.ofHours(2)

data class ReminderSlot(val date: LocalDate, val time: ReminderTime) : Comparable<ReminderSlot> {
    constructor(date: LocalDate, hour: Int, minute: Int = 0) : this(date, ReminderTime(hour, minute))

    val hour: Int get() = time.hour
    val minute: Int get() = time.minute

    override fun compareTo(other: ReminderSlot): Int =
        compareValuesBy(this, other, { it.date }, { it.time })
}

internal fun encodeReminderSlots(slots: Set<ReminderSlot>): String =
    slots.sorted().joinToString(",") { "${it.date}T%02d:%02d".format(Locale.ROOT, it.hour, it.minute) }

internal fun decodeReminderSlots(raw: String?): Set<ReminderSlot> {
    if (raw.isNullOrBlank()) return emptySet()
    return raw.split(",").mapNotNull { token ->
        val parts = token.trim().split("T")
        if (parts.size != 2) return@mapNotNull null
        val date = try {
            LocalDate.parse(parts[0])
        } catch (_: DateTimeParseException) {
            return@mapNotNull null
        }
        val time = parseReminderTimeToken(parts[1]) ?: return@mapNotNull null
        ReminderSlot(date, time)
    }.toSet()
}

internal fun decodeLegacyReminderSlots(rawSlots: String?, legacyDate: String?): Set<ReminderSlot> {
    if (rawSlots != null) return decodeReminderSlots(rawSlots)
    if (legacyDate.isNullOrBlank()) return emptySet()
    val parsed = try {
        LocalDate.parse(legacyDate.trim())
    } catch (_: DateTimeParseException) {
        return emptySet()
    }
    return setOf(ReminderSlot(parsed, DEFAULT_REMINDER_TIME))
}

internal fun pruneReminderSlots(slots: Set<ReminderSlot>, anchorDate: LocalDate): Set<ReminderSlot> {
    val earliest = anchorDate.minusDays(2)
    val latest = anchorDate.plusDays(2)
    return slots.filterTo(mutableSetOf()) { !it.date.isBefore(earliest) && !it.date.isAfter(latest) }
}

data class ReminderContent(
    val title: String,
    val summary: String,
    val expandedText: String,
    val pendingRoutines: List<Routine>,
    val language: AppLanguage = AppLanguage.En,
)

enum class SkipReason {
    OptedOut,
    AlreadyNotified,
    BeforeScheduledTime,
    PlanComplete,
}

sealed interface ReminderDecision {
    val nextTrigger: Instant?

    data class Deliver(
        val slot: ReminderSlot,
        val content: ReminderContent,
        override val nextTrigger: Instant,
    ) : ReminderDecision {
        val date: LocalDate get() = slot.date
    }

    data class Skip(
        val reason: SkipReason,
        override val nextTrigger: Instant?,
    ) : ReminderDecision
}

fun localReminderInstant(date: LocalDate, time: ReminderTime, zone: ZoneId): Instant =
    ZonedDateTime.of(date, time.toLocalTime(), zone).toInstant()

fun localReminderInstant(date: LocalDate, zone: ZoneId): Instant =
    localReminderInstant(date, DEFAULT_REMINDER_TIME, zone)

fun nextReminderTrigger(
    now: Instant,
    zone: ZoneId,
    reminderTimes: Set<ReminderTime> = DEFAULT_REMINDER_TIMES,
    notifiedSlots: Set<ReminderSlot> = emptySet(),
): Instant? {
    val sortedTimes = normalizeReminderTimes(reminderTimes)
    if (sortedTimes.isEmpty()) return null
    val baseDate = now.atZone(zone).toLocalDate()
    val maxDays = notifiedSlots.size.toLong() + 2L
    for (dayOffset in 0L..maxDays) {
        val date = baseDate.plusDays(dayOffset)
        for (time in sortedTimes) {
            val slot = ReminderSlot(date, time)
            if (slot in notifiedSlots) continue
            val trigger = localReminderInstant(date, time, zone)
            val notifiedAtSameInstant = notifiedSlots.any {
                it.date == date && localReminderInstant(it.date, it.time, zone) == trigger
            }
            if (notifiedAtSameInstant) continue
            if (trigger.isAfter(now)) return trigger
        }
    }
    return null
}

fun pendingPlannedDays(
    sessions: List<WorkoutSession>,
    today: LocalDate,
    trainingDays: Set<DayOfWeek> = DEFAULT_TRAINING_DAYS,
): List<PlannedDay> {
    val monday = today.monday()
    val schedule = weeklyPlanFor(today, trainingDays).schedule
    return schedule.filter { planned ->
        planned.routine != null && !sessions.isPlannedDayComplete(schedule, planned, monday)
    }
}

fun buildReminderContent(
    pendingDays: List<PlannedDay>,
    today: LocalDate,
    language: AppLanguage = AppLanguage.En,
): ReminderContent {
    require(pendingDays.isNotEmpty()) { "Reminder content requires at least one pending routine." }
    val strings = appStrings(language)
    val pending = pendingDays.map { checkNotNull(it.routine) }
    val title = strings.reminderTitle(pending.size)
    val summary = pending.joinToString(", ") { localizedRoutineName(it, language) }
    val expandedText = pendingDays.joinToString("\n") { planned ->
        val routine = checkNotNull(planned.routine)
        val weekday = dayName(planned.day, language)
        val dayLabel = if (planned.day == today.dayOfWeek) {
            "$weekday (${strings.reminderTodayMarker})"
        } else {
            weekday
        }
        "$dayLabel · ${localizedRoutineName(routine, language)}"
    }
    return ReminderContent(
        title = title,
        summary = summary,
        expandedText = expandedText,
        pendingRoutines = pending,
        language = language,
    )
}

private data class TriggerSlot(val slot: ReminderSlot, val trigger: Instant)

private fun candidateTriggerSlots(
    dates: List<LocalDate>,
    reminderTimes: Set<ReminderTime>,
    zone: ZoneId,
): List<TriggerSlot> {
    val sortedTimes = normalizeReminderTimes(reminderTimes)
    if (sortedTimes.isEmpty()) return emptyList()
    return dates.flatMap { date ->
        sortedTimes.map { time ->
            TriggerSlot(ReminderSlot(date, time), localReminderInstant(date, time, zone))
        }
    }
}

private fun isSlotNotified(
    candidate: TriggerSlot,
    notifiedSlots: Set<ReminderSlot>,
    zone: ZoneId,
): Boolean = candidate.slot in notifiedSlots || notifiedSlots.any {
    it.date == candidate.slot.date &&
        localReminderInstant(it.date, it.time, zone) == candidate.trigger
}

private fun activeSlotAt(
    now: Instant,
    zone: ZoneId,
    reminderTimes: Set<ReminderTime>,
    notifiedSlots: Set<ReminderSlot>,
): TriggerSlot? {
    val today = now.atZone(zone).toLocalDate()
    val graceCutoff = now.plus(EARLY_DELIVERY_GRACE)
    val overdueFloor = now.minus(INEXACT_OVERDUE_WINDOW)
    val inWindow = candidateTriggerSlots(
        dates = listOf(today.minusDays(1), today, today.plusDays(1)),
        reminderTimes = reminderTimes,
        zone = zone,
    ).filter { it.trigger.isAfter(overdueFloor) && !it.trigger.isAfter(graceCutoff) }

    val slotOrder = compareBy<TriggerSlot>({ it.trigger }, { it.slot })
    val unnotified = inWindow.filter { candidate ->
        !isSlotNotified(candidate, notifiedSlots, zone)
    }
    // Prefer an already-due unnotified slot over a future early-grace slot (e.g. 08:00 vs 08:01 at 08:00:00).
    unnotified
        .filter { !it.trigger.isAfter(now) }
        .maxWithOrNull(slotOrder)
        ?.let { return it }

    // If no due unnotified slot exists, accept the earliest unnotified slot within early grace.
    unnotified
        .filter { it.trigger.isAfter(now) }
        .minWithOrNull(slotOrder)
        ?.let { return it }

    // Otherwise fall back to the latest already-notified slot in window so caller reports AlreadyNotified.
    return inWindow.maxWithOrNull(slotOrder)
}

private fun resolveTriggerSlot(
    now: Instant,
    zone: ZoneId,
    reminderTimes: Set<ReminderTime>,
    notifiedSlots: Set<ReminderSlot>,
    scheduledTrigger: Instant?,
): TriggerSlot? {
    if (scheduledTrigger != null) {
        val today = now.atZone(zone).toLocalDate()
        val graceCutoff = now.plus(EARLY_DELIVERY_GRACE)
        val overdueFloor = now.minus(INEXACT_OVERDUE_WINDOW)
        val matchingScheduled = candidateTriggerSlots(
            dates = listOf(today.minusDays(1), today, today.plusDays(1)),
            reminderTimes = reminderTimes,
            zone = zone,
        ).filter { it.trigger == scheduledTrigger }
        if (matchingScheduled.isNotEmpty()) {
            // If this specific scheduled alarm fired too early, do not misfire an older slot.
            if (scheduledTrigger.isAfter(graceCutoff)) return null
            // Deliver any scheduled slot for today even if delayed beyond INEXACT_OVERDUE_WINDOW,
            // early-grace slots for tomorrow, or overnight slots still within INEXACT_OVERDUE_WINDOW.
            val eligible = matchingScheduled.filter { candidate ->
                !candidate.slot.date.isBefore(today) || candidate.trigger.isAfter(overdueFloor)
            }
            if (eligible.isNotEmpty()) {
                val slotOrder = compareBy<TriggerSlot>({ it.trigger }, { it.slot })
                val unnotified = eligible.filter { candidate ->
                    !isSlotNotified(candidate, notifiedSlots, zone)
                }
                return unnotified.minWithOrNull(slotOrder) ?: eligible.maxWithOrNull(slotOrder)
            }
        }
    }
    return activeSlotAt(now, zone, reminderTimes, notifiedSlots)
}

private fun latestDueSlotAtOrBefore(
    now: Instant,
    zone: ZoneId,
    reminderTimes: Set<ReminderTime>,
): TriggerSlot? {
    val today = now.atZone(zone).toLocalDate()
    return candidateTriggerSlots(
        dates = listOf(today.minusDays(1), today),
        reminderTimes = reminderTimes,
        zone = zone,
    )
        .filter { !it.trigger.isAfter(now) }
        .maxWithOrNull(compareBy<TriggerSlot>({ it.trigger }, { it.slot }))
}

private fun checkPreDeliverySkip(
    now: Instant,
    zone: ZoneId,
    reminderTimes: Set<ReminderTime>,
    notifiedSlots: Set<ReminderSlot>,
    scheduledTrigger: Instant? = null,
): Pair<TriggerSlot?, ReminderDecision.Skip?> {
    if (reminderTimes.isEmpty()) {
        return null to ReminderDecision.Skip(SkipReason.OptedOut, nextTrigger = null)
    }
    val active = resolveTriggerSlot(now, zone, reminderTimes, notifiedSlots, scheduledTrigger)
    if (active == null) {
        return null to ReminderDecision.Skip(
            reason = SkipReason.BeforeScheduledTime,
            nextTrigger = nextReminderTrigger(now, zone, reminderTimes, notifiedSlots),
        )
    }
    if (isSlotNotified(active, notifiedSlots, zone)) {
        val after = maxOf(now, active.trigger)
        return active to ReminderDecision.Skip(
            reason = SkipReason.AlreadyNotified,
            nextTrigger = nextReminderTrigger(after, zone, reminderTimes, notifiedSlots),
        )
    }
    return active to null
}

fun evaluateReminder(
    sessions: List<WorkoutSession>,
    now: Instant,
    zone: ZoneId,
    notifiedSlots: Set<ReminderSlot> = emptySet(),
    reminderTimes: Set<ReminderTime> = DEFAULT_REMINDER_TIMES,
    trainingDays: Set<DayOfWeek> = DEFAULT_TRAINING_DAYS,
    language: AppLanguage = AppLanguage.En,
    scheduledTrigger: Instant? = null,
): ReminderDecision {
    val (active, preSkip) = checkPreDeliverySkip(
        now = now,
        zone = zone,
        reminderTimes = reminderTimes,
        notifiedSlots = notifiedSlots,
        scheduledTrigger = scheduledTrigger,
    )
    if (preSkip != null) return preSkip
    val due = checkNotNull(active)
    val after = maxOf(now, due.trigger)
    val nextTrigger = checkNotNull(
        nextReminderTrigger(after, zone, reminderTimes, notifiedSlots + due.slot),
    )
    val today = now.atZone(zone).toLocalDate()
    val evaluationDate = if (due.slot.date.isAfter(today)) due.slot.date else today
    val pending = pendingPlannedDays(sessions, evaluationDate, trainingDays)
    if (pending.isEmpty()) {
        return ReminderDecision.Skip(
            reason = SkipReason.PlanComplete,
            nextTrigger = nextTrigger,
        )
    }
    return ReminderDecision.Deliver(
        slot = due.slot,
        content = buildReminderContent(pending, evaluationDate, language),
        nextTrigger = nextTrigger,
    )
}

interface ReminderStateStore {
    fun notifiedSlots(): Set<ReminderSlot>
    fun recordNotifiedSlot(slot: ReminderSlot)
    fun lastScheduledTriggerMillis(): Long?
    fun recordScheduledTriggerMillis(triggerMillis: Long?)
    fun lastScheduledWasExact(): Boolean = false
    fun recordScheduledWasExact(exact: Boolean) = Unit
}

interface ReminderAlarmScheduler {
    fun schedule(triggerAt: Instant)
    fun cancel()
    fun hasScheduledAlarm(): Boolean = true
    fun canScheduleExactAlarms(): Boolean = false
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
    private val loadSettings: () -> AppSettings = { AppSettings() },
    private val now: () -> Instant = { Instant.now() },
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    private val mutex: Mutex = Mutex(),
) {
    private fun scheduleAndRecord(trigger: Instant) {
        val exact = scheduler.canScheduleExactAlarms()
        scheduler.schedule(trigger)
        store.recordScheduledTriggerMillis(trigger.toEpochMilli())
        store.recordScheduledWasExact(exact)
    }

    private fun cancelAndClear() {
        scheduler.cancel()
        store.recordScheduledTriggerMillis(null)
        store.recordScheduledWasExact(false)
    }

    suspend fun sync(forceReschedule: Boolean = false): Instant? = mutex.withLock {
        val settings = loadSettings()
        if (!canNotify() || settings.reminderTimes.isEmpty()) {
            cancelAndClear()
            return@withLock null
        }
        val currentNow = now()
        val currentZone = zone()
        val notifiedSlots = store.notifiedSlots()
        val latestDue = latestDueSlotAtOrBefore(currentNow, currentZone, settings.reminderTimes)
        val exactCapabilityMatches = !scheduler.canScheduleExactAlarms() || store.lastScheduledWasExact()
        if (
            !forceReschedule &&
            scheduler.hasScheduledAlarm() &&
            exactCapabilityMatches &&
            latestDue != null &&
            latestDue.slot !in notifiedSlots &&
            store.lastScheduledTriggerMillis() == latestDue.trigger.toEpochMilli() &&
            currentNow.isBefore(latestDue.trigger.plus(INEXACT_OVERDUE_WINDOW))
        ) {
            return@withLock latestDue.trigger
        }
        val trigger = nextReminderTrigger(
            now = currentNow,
            zone = currentZone,
            reminderTimes = settings.reminderTimes,
            notifiedSlots = notifiedSlots,
        )
        if (trigger == null) {
            cancelAndClear()
            return@withLock null
        }
        scheduleAndRecord(trigger)
        trigger
    }

    suspend fun handleTrigger(scheduledTrigger: Instant? = null): ReminderDecision? = mutex.withLock {
        val settings = loadSettings()
        if (!canNotify() || settings.reminderTimes.isEmpty()) {
            cancelAndClear()
            return@withLock null
        }
        val currentNow = now()
        val currentZone = zone()
        val notifiedSlots = store.notifiedSlots()

        val (active, preSkip) = checkPreDeliverySkip(
            now = currentNow,
            zone = currentZone,
            reminderTimes = settings.reminderTimes,
            notifiedSlots = notifiedSlots,
            scheduledTrigger = scheduledTrigger,
        )
        if (preSkip != null) {
            preSkip.nextTrigger?.let(::scheduleAndRecord) ?: cancelAndClear()
            return@withLock preSkip
        }

        val due = checkNotNull(active)
        val fallbackNext = nextReminderTrigger(
            now = maxOf(currentNow, due.trigger),
            zone = currentZone,
            reminderTimes = settings.reminderTimes,
            notifiedSlots = notifiedSlots + due.slot,
        )
        var chainHandled = false
        try {
            val sessions = loadSessions()
            val decision = evaluateReminder(
                sessions = sessions,
                now = currentNow,
                zone = currentZone,
                notifiedSlots = notifiedSlots,
                reminderTimes = settings.reminderTimes,
                trainingDays = settings.trainingDays,
                language = settings.language,
                scheduledTrigger = scheduledTrigger,
            )
            when (decision) {
                is ReminderDecision.Deliver -> {
                    if (notifier.show(decision.content)) {
                        store.recordNotifiedSlot(decision.slot)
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
                    decision.nextTrigger?.let(::scheduleAndRecord) ?: cancelAndClear()
                    chainHandled = true
                }
            }
            decision
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (!chainHandled && canNotify() && fallbackNext != null) {
                scheduleAndRecord(fallbackNext)
            }
            throw failure
        }
    }
}
