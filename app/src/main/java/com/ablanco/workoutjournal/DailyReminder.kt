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

data class ReminderSlot(val date: LocalDate, val hour: Int) : Comparable<ReminderSlot> {
    init {
        require(hour in 0..23) { "Reminder hour must be in 0..23: $hour" }
    }

    override fun compareTo(other: ReminderSlot): Int =
        compareValuesBy(this, other, { it.date }, { it.hour })
}

internal fun encodeReminderSlots(slots: Set<ReminderSlot>): String =
    slots.sorted().joinToString(",") { "${it.date}T%02d".format(Locale.ROOT, it.hour) }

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
        val hour = parts[1].toIntOrNull()?.takeIf { it in 0..23 } ?: return@mapNotNull null
        ReminderSlot(date, hour)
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
    return setOf(ReminderSlot(parsed, REMINDER_TIME.hour))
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

fun localReminderInstant(date: LocalDate, hour: Int, zone: ZoneId): Instant {
    require(hour in 0..23) { "Reminder hour must be in 0..23: $hour" }
    return ZonedDateTime.of(date, LocalTime.of(hour, 0), zone).toInstant()
}

fun localReminderInstant(date: LocalDate, zone: ZoneId): Instant =
    localReminderInstant(date, REMINDER_TIME.hour, zone)

fun nextReminderTrigger(
    now: Instant,
    zone: ZoneId,
    reminderHours: Set<Int> = DEFAULT_REMINDER_HOURS,
    notifiedSlots: Set<ReminderSlot> = emptySet(),
): Instant? {
    if (reminderHours.isEmpty()) return null
    val sortedHours = reminderHours.filter { it in 0..23 }.sorted()
    if (sortedHours.isEmpty()) return null
    val baseDate = now.atZone(zone).toLocalDate()
    val maxDays = notifiedSlots.size.toLong() + 2L
    for (dayOffset in 0L..maxDays) {
        val date = baseDate.plusDays(dayOffset)
        for (hour in sortedHours) {
            val slot = ReminderSlot(date, hour)
            if (slot in notifiedSlots) continue
            val trigger = localReminderInstant(date, hour, zone)
            val notifiedAtSameInstant = notifiedSlots.any {
                it.date == date && localReminderInstant(it.date, it.hour, zone) == trigger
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
    )
}

private data class TriggerSlot(val slot: ReminderSlot, val trigger: Instant)

private fun activeSlotAt(
    now: Instant,
    zone: ZoneId,
    reminderHours: Set<Int>,
): TriggerSlot? {
    val sortedHours = reminderHours.filter { it in 0..23 }.sorted()
    if (sortedHours.isEmpty()) return null
    val today = now.atZone(zone).toLocalDate()
    val graceCutoff = now.plus(EARLY_DELIVERY_GRACE)
    val overdueFloor = now.minus(INEXACT_OVERDUE_WINDOW)
    val candidates = buildList {
        val yesterday = today.minusDays(1)
        for (hour in sortedHours) {
            val trigger = localReminderInstant(yesterday, hour, zone)
            if (trigger.isAfter(overdueFloor) && !trigger.isAfter(graceCutoff)) {
                add(TriggerSlot(ReminderSlot(yesterday, hour), trigger))
            }
        }
        for (hour in sortedHours) {
            val trigger = localReminderInstant(today, hour, zone)
            if (!trigger.isAfter(graceCutoff)) {
                add(TriggerSlot(ReminderSlot(today, hour), trigger))
            }
        }
        val tomorrow = today.plusDays(1)
        for (hour in sortedHours) {
            val trigger = localReminderInstant(tomorrow, hour, zone)
            if (!trigger.isAfter(graceCutoff)) {
                add(TriggerSlot(ReminderSlot(tomorrow, hour), trigger))
            }
        }
    }
    return candidates.maxWithOrNull(compareBy<TriggerSlot>({ it.trigger }, { it.slot }))
}

private fun latestDueSlotAtOrBefore(
    now: Instant,
    zone: ZoneId,
    reminderHours: Set<Int>,
): TriggerSlot? {
    val sortedHours = reminderHours.filter { it in 0..23 }.sorted()
    if (sortedHours.isEmpty()) return null
    val today = now.atZone(zone).toLocalDate()
    val candidates = buildList {
        for (date in listOf(today.minusDays(1), today)) {
            for (hour in sortedHours) {
                val trigger = localReminderInstant(date, hour, zone)
                if (!trigger.isAfter(now)) {
                    add(TriggerSlot(ReminderSlot(date, hour), trigger))
                }
            }
        }
    }
    return candidates.maxWithOrNull(compareBy<TriggerSlot>({ it.trigger }, { it.slot }))
}

private fun checkPreDeliverySkip(
    now: Instant,
    zone: ZoneId,
    reminderHours: Set<Int>,
    notifiedSlots: Set<ReminderSlot>,
): Pair<TriggerSlot?, ReminderDecision.Skip?> {
    if (reminderHours.isEmpty()) {
        return null to ReminderDecision.Skip(SkipReason.OptedOut, nextTrigger = null)
    }
    val active = activeSlotAt(now, zone, reminderHours)
    if (active == null) {
        return null to ReminderDecision.Skip(
            reason = SkipReason.BeforeScheduledTime,
            nextTrigger = nextReminderTrigger(now, zone, reminderHours, notifiedSlots),
        )
    }
    if (active.slot in notifiedSlots) {
        val after = maxOf(now, active.trigger)
        return active to ReminderDecision.Skip(
            reason = SkipReason.AlreadyNotified,
            nextTrigger = nextReminderTrigger(after, zone, reminderHours, notifiedSlots),
        )
    }
    return active to null
}

fun evaluateReminder(
    sessions: List<WorkoutSession>,
    now: Instant,
    zone: ZoneId,
    notifiedSlots: Set<ReminderSlot> = emptySet(),
    reminderHours: Set<Int> = DEFAULT_REMINDER_HOURS,
    trainingDays: Set<DayOfWeek> = DEFAULT_TRAINING_DAYS,
    language: AppLanguage = AppLanguage.En,
): ReminderDecision {
    val (active, preSkip) = checkPreDeliverySkip(now, zone, reminderHours, notifiedSlots)
    if (preSkip != null) return preSkip
    val due = checkNotNull(active)
    val after = maxOf(now, due.trigger)
    val nextTrigger = checkNotNull(
        nextReminderTrigger(after, zone, reminderHours, notifiedSlots + due.slot),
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
    private val loadSettings: () -> AppSettings = { AppSettings() },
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
        val settings = loadSettings()
        if (!canNotify() || settings.reminderHours.isEmpty()) {
            cancelAndClear()
            return@withLock null
        }
        val currentNow = now()
        val currentZone = zone()
        val notifiedSlots = store.notifiedSlots()
        val latestDue = latestDueSlotAtOrBefore(currentNow, currentZone, settings.reminderHours)
        if (
            !forceReschedule &&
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
            reminderHours = settings.reminderHours,
            notifiedSlots = notifiedSlots,
        )
        if (trigger == null) {
            cancelAndClear()
            return@withLock null
        }
        scheduleAndRecord(trigger)
        trigger
    }

    suspend fun handleTrigger(): ReminderDecision? = mutex.withLock {
        val settings = loadSettings()
        if (!canNotify() || settings.reminderHours.isEmpty()) {
            cancelAndClear()
            return@withLock null
        }
        val currentNow = now()
        val currentZone = zone()
        val notifiedSlots = store.notifiedSlots()

        val (active, preSkip) = checkPreDeliverySkip(
            now = currentNow,
            zone = currentZone,
            reminderHours = settings.reminderHours,
            notifiedSlots = notifiedSlots,
        )
        if (preSkip != null) {
            preSkip.nextTrigger?.let(::scheduleAndRecord) ?: cancelAndClear()
            return@withLock preSkip
        }

        val due = checkNotNull(active)
        val fallbackNext = nextReminderTrigger(
            now = maxOf(currentNow, due.trigger),
            zone = currentZone,
            reminderHours = settings.reminderHours,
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
                reminderHours = settings.reminderHours,
                trainingDays = settings.trainingDays,
                language = settings.language,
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
