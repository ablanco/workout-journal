package com.ablanco.workoutjournal

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

@Composable
fun Workout(session: WorkoutSession, model: JournalViewModel) {
    val strings = LocalAppStrings.current
    val language = strings.language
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
        BackBar(strings.navWeeklyPlan) { model.navigate(Screen.Plan) }
        Spacer(Modifier.height(16.dp))
        Text(localizedRoutineName(session.routine, language), color = Muted)
        Spacer(Modifier.height(4.dp))
        PageTitle(current?.exercise?.let { localizedExerciseName(it.name, language) } ?: strings.workoutSummary)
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
                Text(strings.exerciseGuide, fontWeight = FontWeight.SemiBold)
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
                strings.summaryStats(session.performed, session.routine.totalSets, session.totalReps)
            } else {
                strings.setPrescription(current.number, current.exercise.sets, current.exercise.target)
            }
            Text(label, color = Color.White, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            Timers(session)
            when {
                current == null -> {
                    val complete = session.performed == session.routine.totalSets
                    Action(
                        if (complete) strings.saveWorkout else strings.savePartialWorkout,
                        !model.busy,
                        Icons.Default.Check,
                    ) {
                        model.finish(session)
                    }
                }
                timer == null -> Action(strings.startSet, !model.busy, Icons.Default.PlayArrow) {
                    model.startSet(session)
                }
                timer.duration == null -> Action(strings.finishSet, !model.busy, Icons.Default.Check) {
                    model.finishSet(session)
                }
                else -> key(session.sets.size) {
                    RepetitionInput(
                        target = current.exercise.target,
                        dumbbellLoad = current.exercise.dumbbellLoad(),
                        initialWeightKg = session.suggestedWeightKg(),
                        enabled = !model.busy,
                    ) { reps, weightKg -> model.confirm(session, reps, weightKg) }
                }
            }
        }
        if (current != null && timer == null) {
            TextButton(
                onClick = { endingEarly = true },
                enabled = !model.busy,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
            ) {
                Text(strings.endWorkoutEarly)
            }
        }
        if (session.sets.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            SectionTitle(strings.loggedSets)
            SetList(session.sets, session.routine, session.startedAt, model.currentZone)
        }
    }
    if (endingEarly) {
        AlertDialog(
            onDismissRequest = { endingEarly = false },
            title = { Text(strings.savePartialDialogTitle) },
            text = { Text(strings.savePartialDialogBody(session.performed, session.routine.totalSets)) },
            confirmButton = {
                TextButton(onClick = {
                    endingEarly = false
                    model.finish(session)
                }) { Text(strings.savePartialWorkout) }
            },
            dismissButton = {
                TextButton(onClick = { endingEarly = false }) { Text(strings.keepGoing) }
            },
        )
    }
}

@Composable
private fun Timers(session: WorkoutSession) {
    val strings = LocalAppStrings.current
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
        if (summary) strings.totalTime else strings.workoutElapsed(clockText(session.elapsed(now))),
        Modifier.padding(bottom = 22.dp), color = Color(0xFFDCEAE1),
    )
}

data class SetConfirmationState(
    val reps: Int?,
    val weightKg: Double?,
    val canConfirm: Boolean,
    val showWeightError: Boolean,
)

fun evaluateSetConfirmation(
    repsText: String,
    weightText: String,
    dumbbellLoad: DumbbellLoad,
): SetConfirmationState {
    val reps = repsText.toIntOrNull()
    if (dumbbellLoad == DumbbellLoad.None || reps == 0) {
        return SetConfirmationState(
            reps = reps,
            weightKg = null,
            canConfirm = reps != null,
            showWeightError = false,
        )
    }
    val parsedWeight = parseWeightKg(weightText)
    val invalidWeight = parsedWeight is WeightInput.Invalid
    val weightKg = (parsedWeight as? WeightInput.Valid)?.kg
    return SetConfirmationState(
        reps = reps,
        weightKg = weightKg,
        canConfirm = reps != null && !invalidWeight,
        showWeightError = invalidWeight,
    )
}

@Composable
private fun RepetitionInput(
    target: Int,
    dumbbellLoad: DumbbellLoad,
    initialWeightKg: Double?,
    enabled: Boolean,
    confirm: (Int, Double?) -> Unit,
) {
    val strings = LocalAppStrings.current
    var input by rememberSaveable { mutableStateOf(target.toString()) }
    var weightInput by rememberSaveable {
        mutableStateOf(initialWeightKg?.let { formatWeightInput(it, strings.language) }.orEmpty())
    }
    val state = evaluateSetConfirmation(input, weightInput, dumbbellLoad)
    val count = state.reps
    Text(strings.actualRepetitions, color = Color.White)
    Row(
        Modifier.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilledTonalIconButton(
            onClick = { input = (checkNotNull(count) - 1).toString() },
            enabled = enabled && count != null && count > 0,
            modifier = Modifier.size(48.dp).semantics { contentDescription = strings.decreaseRepetitions },
        ) { Text("−", fontSize = 24.sp) }
        OutlinedTextField(
            value = input,
            onValueChange = { value ->
                if (value.isEmpty() || (value.all { it.isDigit() } && value.toIntOrNull() != null)) {
                    input = value
                }
            },
            enabled = enabled,
            modifier = Modifier.weight(1f).semantics { contentDescription = strings.repetitions },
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
            modifier = Modifier.size(48.dp).semantics { contentDescription = strings.increaseRepetitions },
        ) { Icon(Icons.Default.Add, null) }
    }
    if (dumbbellLoad != DumbbellLoad.None) {
        val label = when (dumbbellLoad) {
            DumbbellLoad.Single -> strings.weightSingleLabel
            DumbbellLoad.Pair -> strings.weightPerDumbbellLabel
            DumbbellLoad.None -> ""
        }
        val description = when (dumbbellLoad) {
            DumbbellLoad.Single -> strings.weightSingleContentDescription
            DumbbellLoad.Pair -> strings.weightPerDumbbellContentDescription
            DumbbellLoad.None -> ""
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White, textAlign = TextAlign.Center)
        if (dumbbellLoad == DumbbellLoad.Pair) {
            Text(
                strings.weightPerDumbbellHelper,
                color = Color(0xFFDCEAE1),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        OutlinedTextField(
            value = weightInput,
            onValueChange = { value ->
                if (isValidWeightDraft(value)) {
                    weightInput = value
                }
            },
            enabled = enabled,
            isError = state.showWeightError,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .semantics { contentDescription = description },
            textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
            placeholder = {
                Text(
                    strings.weightOptionalPlaceholder,
                    color = Muted,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            },
            suffix = { Text(strings.weightUnitKg, color = Muted) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                errorContainerColor = Color.White,
                focusedBorderColor = Lime,
                errorBorderColor = Color(0xFFFFB4AB),
            ),
        )
        if (state.showWeightError) {
            Text(
                strings.weightInvalidError,
                color = Color(0xFFFFDAD6),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
    }
    Action(
        if (count == 0) strings.confirmSkippedSet else strings.confirmReps,
        enabled && state.canConfirm,
    ) {
        confirm(checkNotNull(count), state.weightKg)
    }
    if (count != 0) {
        TextButton(onClick = { confirm(0, null) }, enabled = enabled) {
            Text(strings.skipSetZeroReps, color = Color.White)
        }
    }
}
