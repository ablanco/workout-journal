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
import androidx.compose.ui.res.stringResource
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
import java.time.format.TextStyle
import java.util.Locale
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

internal fun weeklyProgressLabel(completed: Int, total: Int): String =
    if (total > 0 && completed == total) {
        "All $total routines complete"
    } else {
        "$completed of $total routines complete"
    }

internal fun dayName(day: DayOfWeek): String = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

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
): DayOverviewStatus {
    val routine = planned.routine ?: return DayOverviewStatus.Rest
    return when {
        active?.isFor(routine, monday) == true -> DayOverviewStatus.InProgress
        history.isComplete(routine, monday) -> DayOverviewStatus.Complete
        else -> DayOverviewStatus.Pending
    }
}

internal fun routineActionState(
    routine: Routine,
    complete: Boolean,
    active: WorkoutSession?,
    monday: LocalDate,
    busy: Boolean,
): RoutineActionState {
    val resumesActive = active?.isFor(routine, monday) == true
    val (label, contentDescription) = when {
        resumesActive -> "Continue workout" to "Continue ${routine.name}"
        complete -> "Repeat workout" to "Repeat ${routine.name}"
        else -> "Start workout" to "Start ${routine.name}"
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
    val plan = weeklyPlanFor(today)
    val weekRoutines = plan.routines
    val todayRoutine = routineFor(today)
    val active = model.active
    val completedCount = model.history.completedRoutineCount(weekRoutines, monday)
    val showSeparateActiveBanner =
        active != null && (todayRoutine == null || !active.isFor(todayRoutine, monday))
    var previewDayName by rememberSaveable(monday) { mutableStateOf<String?>(null) }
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
            Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Spacer(Modifier.height(18.dp))
        PageTitle("Weekly plan")
        Text("${weekLabel(monday)}  ·  ${plan.label}", Modifier.padding(top = 5.dp), color = Muted)
        Spacer(Modifier.height(14.dp))
        WeeklyProgressCard(
            completedCount = completedCount,
            completedByRoutine = weekRoutines.map { model.history.isComplete(it, monday) },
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
            SectionTitle("Today · ${dayName(today.dayOfWeek)}")
        }
        Spacer(Modifier.height(10.dp))
        if (todayRoutine != null) {
            RoutineCard(
                routine = todayRoutine,
                complete = model.history.isComplete(todayRoutine, monday),
                active = active,
                monday = monday,
                busy = model.busy,
                onStart = { model.start(todayRoutine) },
                onResume = model::resume,
                onOpenGuide = model::openGuide,
            )
        } else {
            RestDayCard(today = today)
        }
        Spacer(Modifier.height(22.dp))
        Box(Modifier.semantics(mergeDescendants = true) { heading() }) {
            SectionTitle("This week")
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
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(
            weeklyProgressLabel(completedCount, completedByRoutine.size),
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
private fun RestDayCard(today: LocalDate) {
    val next = nextPlannedDay(today)
    val nextRoutine = checkNotNull(next.routine)
    Column(Modifier.fillMaxWidth().clip(CardShape).background(Color.White)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Pine)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Status("Rest day", Lime, Color(0xFF315649))
            Spacer(Modifier.height(12.dp))
            Text(
                "Rest & recovery",
                Modifier.semantics { heading() },
                fontSize = 24.sp,
                lineHeight = 29.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            )
            Text(
                "No workout scheduled for ${dayName(today.dayOfWeek)}.",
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
                "Next workout",
                style = MaterialTheme.typography.labelLarge,
                color = Muted,
            )
            Text(
                "${dayName(next.day)} · ${nextRoutine.name}",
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
    Column(Modifier.fillMaxWidth().clip(CardShape).background(Color.White)) {
        schedule.forEachIndexed { index, planned ->
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            val isToday = planned.day == today
            val canPreview = canPreviewDay(planned, today)
            val expanded = canPreview && previewDay == planned.day
            val status = dayOverviewStatus(planned, history, active, monday)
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
                                onClickLabel = if (expanded) "Hide routine details" else "Show routine details",
                            ) { onTogglePreview(planned) }
                            .semantics(mergeDescendants = true) {
                                stateDescription = if (expanded) "Expanded" else "Collapsed"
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
                            dayName(planned.day),
                            fontWeight = if (isToday || expanded) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isToday || expanded) Pine else Ink,
                        )
                        if (isToday) {
                            Text(
                                "Today",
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
                        planned.routine?.name ?: "Rest day",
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
            val routine = planned.routine
            if (expanded && routine != null) {
                Column(Modifier.fillMaxWidth().background(Color(0xFFF9FAF6))) {
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    Text(
                        "${routine.exercises.size} exercises  ·  ${routine.totalSets} sets  ·  Scheduled for ${dayName(planned.day)}",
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
    when (status) {
        DayOverviewStatus.Complete -> Status(status.label, Pine, Color(0xFFE6F4CE))
        DayOverviewStatus.InProgress -> Status(status.label, Pine, Color(0xFFDCEFEA))
        DayOverviewStatus.Pending -> Status(status.label, Color(0xFF7B4B12), Color(0xFFFFEDDB))
        DayOverviewStatus.Rest -> Text(
            status.label,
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
    Column(
        Modifier
            .fillMaxWidth()
            .background(Pine, CardShape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Status("In progress", Lime, Color(0xFF315649))
        Spacer(Modifier.height(10.dp))
        Text(
            active.routine.name,
            Modifier.semantics { heading() },
            fontSize = 22.sp,
            lineHeight = 27.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        )
        Text(
            "${active.performed} of ${active.routine.totalSets} sets performed",
            Modifier.padding(top = 4.dp),
            color = Color(0xFFDBE8DE),
        )
        if (active.monday != monday.toString()) {
            Text(
                "Finish your workout from ${weekLabel(LocalDate.parse(active.monday))} to start this week’s routines.",
                Modifier.padding(top = 10.dp),
                color = Color.White,
            )
        }
        Spacer(Modifier.height(14.dp))
        Action(
            label = "Resume workout",
            enabled = enabled,
            icon = Icons.Default.PlayArrow,
            contentDescription = "Resume ${active.routine.name}",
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
    val action = routineActionState(routine, complete, active, monday, busy)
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
                            Status("Complete", Lime, Color(0xFF315649))
                        } else {
                            Status("Pending", Color(0xFFFFCF92), Color(0xFF3B5040))
                        }
                        if (action.resumesActive) {
                            Status("In progress", Color.White, Color(0xFF285548))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        routine.name,
                        Modifier.semantics { heading() },
                        fontSize = 24.sp,
                        lineHeight = 29.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    )
                    Text(
                        "${routine.exercises.size} exercises  ·  ${routine.totalSets} sets",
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
                    "Finish your in-progress workout first.",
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
                    onClickLabel = "Open exercise guide",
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
            Text(exercise.name, fontWeight = FontWeight.SemiBold)
            Text(exercise.equipment, style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("${exercise.sets} sets", fontWeight = FontWeight.SemiBold)
            Text("${exercise.target} reps", style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
        if (hasGuide) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted)
        }
    }
}
