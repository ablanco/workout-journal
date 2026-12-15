package com.ablanco.workoutjournal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun History(history: List<WorkoutSession>, open: (WorkoutSession) -> Unit) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { PageTitle(strings.navHistory) }
        if (history.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 80.dp),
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
        }
        items(history, key = { it.id }) { session ->
            Surface(
                onClick = { open(session) }, shape = CardShape, color = Color.White,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(formatTimestamp(session.startedAt, TimestampStyle.HistoryCard, language), color = Muted)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f)) { SectionTitle(localizedRoutineName(session.routine, language)) }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                    Result(session)
                }
            }
        }
    }
}

@Composable
private fun Result(session: WorkoutSession) {
    val strings = LocalAppStrings.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (session.complete) {
            Status(strings.statusComplete, Pine, Color(0xFFE6F4CE))
        } else {
            Status(strings.statusPartial, Color(0xFF834310), Color(0xFFFFEDDB))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            "${clockText(checkNotNull(session.duration))}  ·  ${strings.repsCount(session.totalReps)}",
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun SessionDetails(session: WorkoutSession, back: () -> Unit) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        BackBar(strings.navHistory, back)
        Spacer(Modifier.height(16.dp))
        PageTitle(localizedRoutineName(session.routine, language))
        Text(
            formatTimestamp(session.startedAt, TimestampStyle.SessionDetails, language),
            Modifier.padding(vertical = 8.dp),
            color = Muted,
        )
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().background(Color.White, CardShape).padding(20.dp)) {
            Result(session)
            Spacer(Modifier.height(14.dp))
            Text(strings.setsPerformed(session.performed, session.routine.totalSets))
            Text(strings.planWeek(weekLabel(LocalDate.parse(session.monday), language)), color = Muted)
        }
        Spacer(Modifier.height(24.dp))
        SectionTitle(strings.loggedSets)
        if (session.sets.isEmpty()) {
            Text(strings.noSetsRecorded, Modifier.padding(vertical = 16.dp), color = Muted)
        } else {
            SetList(session.sets)
        }
    }
}

@Composable
fun SetList(sets: List<LoggedSet>) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    sets.groupBy { it.exercise }.forEach { (name, exerciseSets) ->
        Column(Modifier.fillMaxWidth().padding(top = 12.dp).background(Color.White, CardShape).padding(18.dp)) {
            Text(localizedExerciseName(name, language), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            exerciseSets.forEach { set ->
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (set.reps == 0) strings.setSkipped(set.number) else strings.setReps(set.number, set.reps))
                        Text(
                            formatTimestamp(set.startedAt, TimestampStyle.SetTime, language),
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
