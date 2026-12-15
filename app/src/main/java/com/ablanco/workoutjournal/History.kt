package com.ablanco.workoutjournal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.ZoneId

private val Danger = Color(0xFFB3261E)

@Composable
fun History(
    history: List<WorkoutSession>,
    busy: Boolean,
    open: (WorkoutSession) -> Unit,
    delete: (WorkoutSession) -> Unit,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val pendingDelete = pendingDeleteId?.let { id -> history.firstOrNull { it.id == id } }

    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { PageTitle(strings.navHistory) }
        item(key = "progress-chart") {
            RoutineProgressChartCard(
                history = history,
                zone = zone,
            )
        }
        if (history.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(ImageVector.vectorResource(R.drawable.ic_history), null, Modifier.size(44.dp), tint = Pine)
                    Spacer(Modifier.height(16.dp))
                    SectionTitle(strings.noSavedWorkoutsTitle)
                    Text(
                        strings.noSavedWorkoutsBody,
                        Modifier.padding(12.dp), color = Muted, textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            item(key = "saved-workouts-heading") {
                Box(Modifier.padding(top = 6.dp).semantics(mergeDescendants = true) { heading() }) {
                    SectionTitle(strings.savedWorkoutsSectionTitle)
                }
            }
        }
        items(history, key = { it.id }) { session ->
            val routineName = localizedRoutineName(session.routine, language)
            Surface(
                onClick = { open(session) }, shape = CardShape, color = Color.White,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(start = 20.dp, top = 12.dp, end = 10.dp, bottom = 20.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            formatTimestamp(session.startedAt, TimestampStyle.HistoryCard, language, zone),
                            Modifier.weight(1f),
                            color = Muted,
                        )
                        IconButton(
                            onClick = { pendingDeleteId = session.id },
                            enabled = !busy,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = strings.deleteWorkoutAction(routineName),
                                tint = Muted,
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(end = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f)) { SectionTitle(routineName) }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                    Box(Modifier.padding(end = 10.dp)) { Result(session) }
                    session.intensityRating?.let { rating ->
                        Spacer(Modifier.height(10.dp))
                        IntensityRatingBadge(
                            rating = rating,
                            label = strings.intensityRatingLabel(rating),
                        )
                    }
                }
            }
        }
    }

    if (pendingDelete != null) {
        DeleteSessionDialog(
            session = pendingDelete,
            onDismiss = { pendingDeleteId = null },
            onConfirm = {
                pendingDeleteId = null
                delete(pendingDelete)
            },
        )
    }
}

@Composable
internal fun SessionStatusBadge(
    complete: Boolean,
    strings: AppStrings = LocalAppStrings.current,
) {
    if (complete) {
        Status(strings.statusComplete, Pine, Color(0xFFE6F4CE))
    } else {
        Status(strings.statusPartial, Color(0xFF834310), Color(0xFFFFEDDB))
    }
}

@Composable
private fun Result(session: WorkoutSession) {
    val strings = LocalAppStrings.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        SessionStatusBadge(session.complete, strings)
        Spacer(Modifier.width(12.dp))
        Text(
            "${clockText(checkNotNull(session.duration))}  ·  ${strings.repsCount(session.totalReps)}",
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun SessionDetails(
    session: WorkoutSession,
    busy: Boolean,
    back: () -> Unit,
    delete: () -> Unit,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    val routineName = localizedRoutineName(session.routine, language)
    var confirmDelete by rememberSaveable(session.id) { mutableStateOf(false) }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BackBar(strings.navHistory, back)
            IconButton(
                onClick = { confirmDelete = true },
                enabled = !busy,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = strings.deleteWorkoutAction(routineName),
                    tint = Muted,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        PageTitle(routineName)
        Text(
            formatTimestamp(session.startedAt, TimestampStyle.SessionDetails, language, zone),
            Modifier.padding(vertical = 8.dp),
            color = Muted,
        )
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().background(Color.White, CardShape).padding(20.dp)) {
            Result(session)
            Spacer(Modifier.height(14.dp))
            Text(strings.setsPerformed(session.performed, session.routine.totalSets))
            Text(strings.planWeek(weekLabel(LocalDate.parse(session.monday), language)), color = Muted)
            session.intensityRating?.let { rating ->
                Spacer(Modifier.height(12.dp))
                IntensityRatingBadge(
                    rating = rating,
                    label = strings.intensityRecordedLabel(rating),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        SectionTitle(strings.loggedSets)
        if (session.sets.isEmpty()) {
            Text(strings.noSetsRecorded, Modifier.padding(vertical = 16.dp), color = Muted)
        } else {
            SetList(session, zone, showPrescription = true)
        }
    }

    if (confirmDelete) {
        DeleteSessionDialog(
            session = session,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                delete()
            },
        )
    }
}

@Composable
private fun DeleteSessionDialog(
    session: WorkoutSession,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val routineName = localizedRoutineName(session.routine, strings.language)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.deleteWorkoutTitle) },
        text = { Text(strings.deleteWorkoutBody(routineName)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = Danger),
            ) {
                Text(strings.delete, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}

@Composable
fun SetList(
    session: WorkoutSession,
    zone: ZoneId = ZoneId.systemDefault(),
    showPrescription: Boolean = false,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    session.sets.groupBy { it.exercise }.forEach { (name, exerciseSets) ->
        val dumbbellLoad = session.routine.dumbbellLoadFor(name)
        val prescribedExercise = if (showPrescription) {
            session.routine.exerciseNamed(name)
        } else {
            null
        }
        Column(Modifier.fillMaxWidth().padding(top = 12.dp).background(Color.White, CardShape).padding(18.dp)) {
            Text(localizedExerciseName(name, language), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            if (prescribedExercise != null) {
                Text(
                    strings.exercisePrescription(prescribedExercise.sets, prescribedExercise.target),
                    Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                )
            }
            exerciseSets.forEach { set ->
                val weightDisplay = setWeightDisplay(set, dumbbellLoad, strings)
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (set.reps == 0) strings.setSkipped(set.number) else strings.setReps(set.number, set.reps))
                        if (weightDisplay != null) {
                            Text(
                                weightDisplay.text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = when (weightDisplay) {
                                    is SetWeightDisplay.Recorded -> FontWeight.Medium
                                    is SetWeightDisplay.Unavailable -> FontWeight.Normal
                                },
                                color = when (weightDisplay) {
                                    is SetWeightDisplay.Recorded -> Pine
                                    is SetWeightDisplay.Unavailable -> Muted
                                },
                            )
                        }
                        Text(
                            formatSetTimestamp(set.startedAt, session.startedAt, language, zone),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(clockText(set.duration), fontWeight = FontWeight.Bold)
                        set.averageSeconds?.let {
                            Text(
                                formatSecondsPerRep(it, language),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Muted,
                            )
                        }
                    }
                }
            }
        }
    }
}

sealed interface SetWeightDisplay {
    val text: String

    data class Recorded(override val text: String) : SetWeightDisplay
    data class Unavailable(override val text: String) : SetWeightDisplay
}

fun setWeightDisplay(
    set: LoggedSet,
    dumbbellLoad: DumbbellLoad,
    strings: AppStrings,
): SetWeightDisplay? {
    if (set.reps == 0) return null
    val recorded = set.weightKg
    if (recorded != null) {
        val formatted = formatWeightKg(recorded, strings.language)
        val text = if (dumbbellLoad == DumbbellLoad.Pair) {
            strings.weightPerDumbbell(formatted)
        } else {
            formatted
        }
        return SetWeightDisplay.Recorded(text)
    }
    return if (dumbbellLoad != DumbbellLoad.None) {
        SetWeightDisplay.Unavailable(strings.weightNotRecorded)
    } else {
        null
    }
}
