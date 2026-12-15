package com.ablanco.workoutjournal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.delay

internal data class RoutineActionState(
    val label: String,
    val contentDescription: String,
    val enabled: Boolean,
    val resumesActive: Boolean,
)

internal enum class DayOverviewStatus(val label: String) {
    Rest("Rest"),
    Pending("Pending"),
    InProgress("In progress"),
    Complete("Complete"),
}

internal fun DayOverviewStatus.localizedLabel(strings: AppStrings): String = when (this) {
    DayOverviewStatus.Rest -> strings.statusRest
    DayOverviewStatus.Pending -> strings.statusPending
    DayOverviewStatus.InProgress -> strings.statusInProgress
    DayOverviewStatus.Complete -> strings.statusComplete
}

internal fun weeklyProgressLabel(
    completed: Int,
    total: Int,
    language: AppLanguage = AppLanguage.En,
): String = appStrings(language).weeklyProgressLabel(completed, total)

internal fun canPreviewDay(planned: PlannedDay, today: DayOfWeek): Boolean =
    planned.routine != null && planned.day != today

internal fun togglePreviewDay(current: DayOfWeek?, planned: PlannedDay, today: DayOfWeek): DayOfWeek? =
    when {
        !canPreviewDay(planned, today) -> current
        current == planned.day -> null
        else -> planned.day
    }

internal fun dayOverviewStatus(
    planned: PlannedDay,
    history: List<WorkoutSession>,
    active: WorkoutSession?,
    monday: LocalDate,
    schedule: List<PlannedDay> = listOf(planned),
    today: DayOfWeek = planned.day,
): DayOverviewStatus {
    if (planned.routine == null) return DayOverviewStatus.Rest
    val activeDay = activePlannedDay(schedule, active, monday, history, today)
    return when {
        activeDay == planned.day -> DayOverviewStatus.InProgress
        history.isPlannedDayComplete(schedule, planned, monday) -> DayOverviewStatus.Complete
        else -> DayOverviewStatus.Pending
    }
}

internal fun todayCardRoutine(
    scheduled: Routine,
    active: WorkoutSession?,
    monday: LocalDate,
): Routine = if (active?.isFor(scheduled, monday) == true) {
    active.routine
} else {
    scheduled
}

internal fun plannedDayRoutine(
    planned: PlannedDay,
    status: DayOverviewStatus,
    active: WorkoutSession?,
): Routine? = if (status == DayOverviewStatus.InProgress && active != null) {
    active.routine
} else {
    planned.routine
}

internal fun routineActionState(
    routine: Routine,
    complete: Boolean,
    active: WorkoutSession?,
    monday: LocalDate,
    busy: Boolean,
    language: AppLanguage = AppLanguage.En,
): RoutineActionState {
    val strings = appStrings(language)
    val routineName = localizedRoutineName(routine, language)
    val resumesActive = active?.isFor(routine, monday) == true
    val (label, contentDescription) = when {
        resumesActive -> strings.continueWorkout to strings.continueRoutine(routineName)
        complete -> strings.repeatWorkout to strings.repeatRoutine(routineName)
        else -> strings.startWorkout to strings.startRoutine(routineName)
    }
    val enabled = !busy && (active == null || resumesActive)
    return RoutineActionState(
        label = label,
        contentDescription = contentDescription,
        enabled = enabled,
        resumesActive = resumesActive,
    )
}

@Composable
fun WeeklyPlan(model: JournalViewModel) {
    val strings = LocalAppStrings.current
    val language = strings.language
    val trainingDays = model.settings.trainingDays
    val intensityLevel = model.settings.intensityLevel
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val today by produceState(LocalDate.now(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalDate.now()
                delay(1_000)
            }
        }
    }
    val monday = today.monday()
    val plan = weeklyPlanFor(today, trainingDays, intensityLevel = intensityLevel)
    val plannedTrainingDays = plan.schedule.filter { it.routine != null }
    val todayPlanned = plan.schedule.first { it.day == today.dayOfWeek }
    val todayRoutine = todayPlanned.routine
    val active = model.active
    val completedCount = model.history.completedPlannedDayCount(plan.schedule, monday)
    val showSeparateActiveBanner =
        active != null && (todayRoutine == null || !active.isFor(todayRoutine, monday))
    var previewDayName by rememberSaveable(monday, encodeTrainingDays(trainingDays)) {
        mutableStateOf<String?>(null)
    }
    val previewDay = previewDayName
        ?.let { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }
        ?.takeIf { day ->
            day != today.dayOfWeek && plan.schedule.any { it.day == day && it.routine != null }
        }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_workout),
                null,
                Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)),
                tint = Color.Unspecified,
            )
            Spacer(Modifier.width(10.dp))
            Text(strings.appName, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Spacer(Modifier.height(18.dp))
        PageTitle(strings.navWeeklyPlan)
        Text(
            "${weekLabel(monday, language)}  ·  ${strings.weekOfCycle(plan.weekNumber, plan.totalWeeks)}",
            Modifier.padding(top = 5.dp),
            color = Muted,
        )
        Spacer(Modifier.height(14.dp))
        WeeklyProgressCard(
            completedCount = completedCount,
            completedByRoutine = plannedTrainingDays.map {
                model.history.isPlannedDayComplete(plan.schedule, it, monday)
            },
        )
        if (showSeparateActiveBanner) {
            Spacer(Modifier.height(16.dp))
            ActiveSessionBanner(
                active = checkNotNull(active),
                monday = monday,
                enabled = !model.busy,
                onResume = model::resume,
            )
        }
        Spacer(Modifier.height(18.dp))
        Box(Modifier.semantics(mergeDescendants = true) { heading() }) {
            SectionTitle(strings.todaySection(dayName(today.dayOfWeek, language)))
        }
        Spacer(Modifier.height(10.dp))
        if (todayRoutine != null) {
            val cardRoutine = todayCardRoutine(todayRoutine, active, monday)
            RoutineCard(
                routine = cardRoutine,
                complete = model.history.isPlannedDayComplete(plan.schedule, todayPlanned, monday),
                active = active,
                monday = monday,
                busy = model.busy,
                onStart = { model.start(todayRoutine) },
                onResume = model::resume,
                onOpenGuide = model::openGuide,
            )
        } else {
            RestDayCard(today = today, trainingDays = trainingDays, intensityLevel = intensityLevel)
        }
        Spacer(Modifier.height(22.dp))
        Box(Modifier.semantics(mergeDescendants = true) { heading() }) {
            SectionTitle(strings.thisWeekSection)
        }
        Spacer(Modifier.height(10.dp))
        WeeklyOverviewCard(
            schedule = plan.schedule,
            today = today.dayOfWeek,
            previewDay = previewDay,
            history = model.history,
            active = active,
            monday = monday,
            busy = model.busy,
            onTogglePreview = { planned ->
                previewDayName = togglePreviewDay(previewDay, planned, today.dayOfWeek)?.name
            },
            onOpenGuide = model::openGuide,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun WeeklyProgressCard(
    completedCount: Int,
    completedByRoutine: List<Boolean>,
) {
    val strings = LocalAppStrings.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(
            strings.weeklyProgressLabel(completedCount, completedByRoutine.size),
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            completedByRoutine.forEach { done ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(7.dp)
                        .background(if (done) Pine else Line, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun RestDayCard(
    today: LocalDate,
    trainingDays: Set<DayOfWeek>,
    intensityLevel: IntensityLevel,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    val next = nextPlannedDay(today, trainingDays, intensityLevel)
    val nextRoutine = checkNotNull(next.routine)
    Column(Modifier.fillMaxWidth().clip(CardShape).background(Color.White)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Pine)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Status(strings.restDay, Lime, Color(0xFF315649))
            Spacer(Modifier.height(12.dp))
            Text(
                strings.restAndRecovery,
                Modifier.semantics { heading() },
                fontSize = 24.sp,
                lineHeight = 29.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            )
            Text(
                strings.noWorkoutScheduled(dayName(today.dayOfWeek, language)),
                Modifier.padding(top = 6.dp),
                color = Color(0xFFDBE8DE),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .semantics(mergeDescendants = true) {},
        ) {
            Text(
                strings.nextWorkout,
                style = MaterialTheme.typography.labelLarge,
                color = Muted,
            )
            Text(
                "${dayName(next.day, language)} · ${localizedRoutineName(nextRoutine, language)}",
                Modifier.padding(top = 2.dp),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun WeeklyOverviewCard(
    schedule: List<PlannedDay>,
    today: DayOfWeek,
    previewDay: DayOfWeek?,
    history: List<WorkoutSession>,
    active: WorkoutSession?,
    monday: LocalDate,
    busy: Boolean,
    onTogglePreview: (PlannedDay) -> Unit,
    onOpenGuide: (Exercise) -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    Column(Modifier.fillMaxWidth().clip(CardShape).background(Color.White)) {
        schedule.forEachIndexed { index, planned ->
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            val isToday = planned.day == today
            val canPreview = canPreviewDay(planned, today)
            val expanded = canPreview && previewDay == planned.day
            val status = dayOverviewStatus(planned, history, active, monday, schedule, today)
            val rowBackground = when {
                isToday -> Color(0xFFF1F6E8)
                expanded -> Color(0xFFF6F8F2)
                else -> Color.White
            }
            val headerModifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .background(rowBackground)
                .then(
                    if (canPreview) {
                        Modifier
                            .clickable(
                                enabled = !busy,
                                role = Role.Button,
                                onClickLabel = if (expanded) strings.hideRoutineDetails else strings.showRoutineDetails,
                            ) { onTogglePreview(planned) }
                            .semantics(mergeDescendants = true) {
                                stateDescription = if (expanded) strings.expanded else strings.collapsed
                            }
                    } else {
                        Modifier.semantics(mergeDescendants = true) {}
                    },
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
            Column(headerModifier) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            dayName(planned.day, language),
                            fontWeight = if (isToday || expanded) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isToday || expanded) Pine else Ink,
                        )
                        if (isToday) {
                            Text(
                                strings.todayBadge,
                                Modifier
                                    .background(Lime, CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                color = Ink,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    OverviewStatusBadge(status)
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        planned.routine?.let { localizedRoutineName(it, language) } ?: strings.restDay,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (planned.routine != null) Ink else Muted,
                    )
                    if (canPreview) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Muted,
                        )
                    }
                }
            }
            val routine = plannedDayRoutine(planned, status, active)
            if (expanded && routine != null) {
                Column(Modifier.fillMaxWidth().background(Color(0xFFF9FAF6))) {
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    Text(
                        strings.scheduledRoutineStats(
                            exercises = routine.exercises.size,
                            sets = routine.totalSets,
                            day = dayName(planned.day, language),
                        ),
                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted,
                    )
                    routine.exercises.forEachIndexed { exerciseIndex, exercise ->
                        if (exerciseIndex > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        ExerciseRow(exercise, enabled = !busy) { onOpenGuide(exercise) }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewStatusBadge(status: DayOverviewStatus) {
    val label = status.localizedLabel(LocalAppStrings.current)
    when (status) {
        DayOverviewStatus.Complete -> Status(label, Pine, Color(0xFFE6F4CE))
        DayOverviewStatus.InProgress -> Status(label, Pine, Color(0xFFDCEFEA))
        DayOverviewStatus.Pending -> Status(label, Color(0xFF7B4B12), Color(0xFFFFEDDB))
        DayOverviewStatus.Rest -> Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = Muted,
        )
    }
}

@Composable
private fun ActiveSessionBanner(
    active: WorkoutSession,
    monday: LocalDate,
    enabled: Boolean,
    onResume: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    val routineName = localizedRoutineName(active.routine, language)
    Column(
        Modifier
            .fillMaxWidth()
            .background(Pine, CardShape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Status(strings.statusInProgress, Lime, Color(0xFF315649))
        Spacer(Modifier.height(10.dp))
        Text(
            routineName,
            Modifier.semantics { heading() },
            fontSize = 22.sp,
            lineHeight = 27.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        )
        Text(
            strings.setsPerformed(active.performed, active.routine.totalSets),
            Modifier.padding(top = 4.dp),
            color = Color(0xFFDBE8DE),
        )
        if (active.monday != monday.toString()) {
            Text(
                strings.finishPreviousWeekHint(weekLabel(LocalDate.parse(active.monday), language)),
                Modifier.padding(top = 10.dp),
                color = Color.White,
            )
        }
        Spacer(Modifier.height(14.dp))
        Action(
            label = strings.resumeWorkout,
            enabled = enabled,
            icon = Icons.Default.PlayArrow,
            contentDescription = strings.resumeRoutine(routineName),
            onClick = onResume,
        )
    }
}

@Composable
private fun RoutineCard(
    routine: Routine,
    complete: Boolean,
    active: WorkoutSession?,
    monday: LocalDate,
    busy: Boolean,
    onStart: () -> Unit,
    onResume: () -> Unit,
    onOpenGuide: (Exercise) -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    val action = routineActionState(routine, complete, active, monday, busy, language)
    Column(Modifier.fillMaxWidth().clip(CardShape).background(Color.White)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Pine)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (complete) {
                            Status(strings.statusComplete, Lime, Color(0xFF315649))
                        } else {
                            Status(strings.statusPending, Color(0xFFFFCF92), Color(0xFF3B5040))
                        }
                        if (action.resumesActive) {
                            Status(strings.statusInProgress, Color.White, Color(0xFF285548))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        localizedRoutineName(routine, language),
                        Modifier.semantics { heading() },
                        fontSize = 24.sp,
                        lineHeight = 29.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    )
                    Text(
                        strings.routineStats(routine.exercises.size, routine.totalSets),
                        Modifier.padding(top = 6.dp),
                        color = Color(0xFFDBE8DE),
                    )
                }
                Spacer(Modifier.width(12.dp))
                RoutineIllustration(
                    routineArt(routine),
                    Modifier.size(80.dp),
                )
            }
        }
        routine.exercises.forEachIndexed { index, exercise ->
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            ExerciseRow(exercise, enabled = !busy) { onOpenGuide(exercise) }
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Action(
                label = action.label,
                enabled = action.enabled,
                icon = Icons.Default.PlayArrow,
                contentDescription = action.contentDescription,
            ) {
                if (action.resumesActive) onResume() else onStart()
            }
            if (active != null && !action.resumesActive) {
                Text(
                    strings.finishInProgressFirst,
                    Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                )
            }
        }
    }
}

@Composable
private fun ExerciseRow(
    exercise: Exercise,
    enabled: Boolean,
    onOpenGuide: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    val guide = exercise.guide()
    val illustration = equipmentArt(exercise)
    val tint = guide?.art?.tint ?: illustration.tint
    val hasGuide = guide != null
    val rowModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 64.dp)
        .then(
            if (hasGuide) {
                Modifier.clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClickLabel = strings.openExerciseGuide,
                    onClick = onOpenGuide,
                )
            } else {
                Modifier
            },
        )
        .padding(horizontal = 16.dp, vertical = 12.dp)
    Row(
        rowModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EquipmentIllustration(
            illustration,
            Modifier.size(50.dp).background(tint, RoundedCornerShape(15.dp)).padding(4.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(localizedExerciseName(exercise.name, language), fontWeight = FontWeight.SemiBold)
            Text(localizedEquipment(exercise.equipment, language), style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(strings.setsCount(exercise.sets), fontWeight = FontWeight.SemiBold)
            Text(strings.repsCount(exercise.target.toLong()), style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
        if (hasGuide) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted)
        }
    }
}
