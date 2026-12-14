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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDate
import kotlinx.coroutines.delay

internal data class RoutineActionState(
    val label: String,
    val contentDescription: String,
    val enabled: Boolean,
    val resumesActive: Boolean,
)

internal fun weeklyProgressLabel(completed: Int, total: Int): String =
    if (total > 0 && completed == total) {
        "All $total routines complete"
    } else {
        "$completed of $total routines complete"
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
    val monday by produceState(LocalDate.now().monday(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalDate.now().monday()
                delay(1_000)
            }
        }
    }
    val active = model.active
    val completedCount = model.history.completedRoutineCount(routines, monday)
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
        Text(weekLabel(monday), Modifier.padding(top = 5.dp), color = Muted)
        Spacer(Modifier.height(14.dp))
        WeeklyProgressCard(
            completedCount = completedCount,
            completedByRoutine = routines.map { model.history.isComplete(it, monday) },
        )
        if (active != null) {
            Spacer(Modifier.height(16.dp))
            ActiveSessionBanner(
                active = active,
                monday = monday,
                enabled = !model.busy,
                onResume = model::resume,
            )
        }
        routines.forEach { routine ->
            Spacer(Modifier.height(18.dp))
            RoutineCard(
                routine = routine,
                complete = model.history.isComplete(routine, monday),
                active = active,
                monday = monday,
                busy = model.busy,
                onStart = { model.start(routine) },
                onResume = model::resume,
                onOpenGuide = model::openGuide,
            )
        }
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
