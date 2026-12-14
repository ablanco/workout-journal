package com.ablanco.workoutjournal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.SystemClock
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

@Composable
fun Workout(session: WorkoutSession, model: JournalViewModel) {
    var endingEarly by rememberSaveable { mutableStateOf(false) }
    val current = session.current
    val timer = session.timer
    val scroll = rememberScrollState()
    var lastSetCount by rememberSaveable { mutableIntStateOf(session.sets.size) }
    LaunchedEffect(session.sets.size) {
        if (session.sets.size != lastSetCount) {
            lastSetCount = session.sets.size
            scroll.scrollTo(0)
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 12.dp)) {
        BackBar("Weekly plan") { model.navigate(Screen.Plan) }
        Spacer(Modifier.height(16.dp))
        Text(session.routine.name, color = Muted)
        Spacer(Modifier.height(4.dp))
        PageTitle(current?.exercise?.name ?: "Workout summary")
        if (current != null && current.exercise.guide() != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { model.openGuide(current.exercise) },
                enabled = !model.busy,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Line),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = Pine,
                ),
            ) {
                Icon(Icons.Default.Info, null)
                Spacer(Modifier.width(8.dp))
                Text("Exercise guide", fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(session.routine.totalSets) { index ->
                val color = when {
                    index == session.sets.size -> Color(0xFF96C543)
                    index >= session.sets.size -> Line
                    session.sets[index].reps == 0 -> Color(0xFFFBA151)
                    else -> Pine
                }
                Box(Modifier.weight(1f).height(7.dp).background(color, CircleShape))
            }
        }
        Spacer(Modifier.height(22.dp))
        Column(
            Modifier.fillMaxWidth().background(Pine, CardShape).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val label = if (current == null) {
                "${session.performed} of ${session.routine.totalSets} sets performed  ·  ${session.totalReps} reps"
            } else {
                "Set ${current.number} of ${current.exercise.sets}  ·  Target ${current.exercise.target} reps"
            }
            Text(label, color = Color.White, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            Timers(session)
            when {
                current == null -> {
                    val complete = session.performed == session.routine.totalSets
                    Action(if (complete) "Save workout" else "Save partial workout", !model.busy, Icons.Default.Check) {
                        model.finish(session)
                    }
                }
                timer == null -> Action("Start set", !model.busy, Icons.Default.PlayArrow) {
                    model.startSet(session)
                }
                timer.duration == null -> Action("Finish set", !model.busy, Icons.Default.Check) {
                    model.finishSet(session)
                }
                else -> key(session.sets.size) {
                    RepetitionInput(current.exercise.target, !model.busy) { model.confirm(session, it) }
                }
            }
        }
        if (current != null && timer == null) {
            TextButton(
                onClick = { endingEarly = true },
                enabled = !model.busy,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
            ) {
                Text("End workout early")
            }
        }
        if (session.sets.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            SectionTitle("Logged sets")
            SetList(session.sets)
        }
    }
    if (endingEarly) {
        AlertDialog(
            onDismissRequest = { endingEarly = false },
            title = { Text("Save a partial workout?") },
            text = { Text("You performed ${session.performed} of ${session.routine.totalSets} sets. This workout won’t count toward the weekly plan.") },
            confirmButton = {
                TextButton(onClick = {
                    endingEarly = false
                    model.finish(session)
                }) { Text("Save partial workout") }
            },
            dismissButton = {
                TextButton(onClick = { endingEarly = false }) { Text("Keep going") }
            },
        )
    }
}

@Composable
private fun Timers(session: WorkoutSession) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(SystemClock.elapsedRealtime(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = SystemClock.elapsedRealtime()
                delay(100)
            }
        }
    }
    val summary = session.current == null
    val duration = if (summary) session.elapsed(now) else session.timer?.elapsed(now) ?: 0L
    Text(
        clockText(duration), Modifier.padding(top = 14.dp), fontWeight = FontWeight.Bold,
        fontSize = if (duration < 3_600_000) 56.sp else 36.sp,
        lineHeight = 62.sp, color = Color.White, textAlign = TextAlign.Center,
    )
    Text(
        if (summary) "Total time" else "Workout  ·  ${clockText(session.elapsed(now))}",
        Modifier.padding(bottom = 22.dp), color = Color(0xFFDCEAE1),
    )
}

@Composable
private fun RepetitionInput(target: Int, enabled: Boolean, confirm: (Int) -> Unit) {
    var input by rememberSaveable { mutableStateOf(target.toString()) }
    val count = input.toIntOrNull()
    Text("Actual repetitions", color = Color.White)
    Row(
        Modifier.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilledTonalIconButton(
            onClick = { input = (checkNotNull(count) - 1).toString() },
            enabled = enabled && count != null && count > 0,
            modifier = Modifier.size(48.dp).semantics { contentDescription = "Decrease repetitions" },
        ) { Text("−", fontSize = 24.sp) }
        OutlinedTextField(
            value = input,
            onValueChange = { value ->
                if (value.isEmpty() || (value.all { it.isDigit() } && value.toIntOrNull() != null)) {
                    input = value
                }
            },
            enabled = enabled,
            modifier = Modifier.weight(1f).semantics { contentDescription = "Repetitions" },
            textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                focusedBorderColor = Lime,
            ),
        )
        FilledTonalIconButton(
            onClick = { input = ((count ?: 0) + 1).toString() },
            enabled = enabled && count != Int.MAX_VALUE,
            modifier = Modifier.size(48.dp).semantics { contentDescription = "Increase repetitions" },
        ) { Icon(Icons.Default.Add, null) }
    }
    Action(if (count == 0) "Confirm skipped set" else "Confirm reps", enabled && count != null) {
        confirm(checkNotNull(count))
    }
    if (count != 0) {
        TextButton(onClick = { confirm(0) }, enabled = enabled) {
            Text("Skip set (0 reps)", color = Color.White)
        }
    }
}
