package com.ablanco.workoutjournal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun timestamp(millis: Long, pattern: String): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))

@Composable
fun History(history: List<WorkoutSession>, open: (WorkoutSession) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { PageTitle("History") }
        if (history.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 80.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(ImageVector.vectorResource(R.drawable.ic_history), null, Modifier.size(44.dp), tint = Pine)
                    Spacer(Modifier.height(16.dp))
                    SectionTitle("No saved workouts yet")
                    Text(
                        "Save a workout to review your sets and times here.",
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
                    Text(timestamp(session.startedAt, "EEE, MMM d, yyyy  ·  HH:mm"), color = Muted)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f)) { SectionTitle(session.routine.name) }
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
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (session.complete) {
            Status("Complete", Pine, Color(0xFFE6F4CE))
        } else {
            Status("Partial", Color(0xFF834310), Color(0xFFFFEDDB))
        }
        Spacer(Modifier.width(12.dp))
        Text("${clockText(checkNotNull(session.duration))}  ·  ${session.totalReps} reps", fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SessionDetails(session: WorkoutSession, back: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        BackBar("History", back)
        Spacer(Modifier.height(16.dp))
        PageTitle(session.routine.name)
        Text(timestamp(session.startedAt, "EEEE, MMM d, yyyy  ·  HH:mm"), Modifier.padding(vertical = 8.dp), color = Muted)
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().background(Color.White, CardShape).padding(20.dp)) {
            Result(session)
            Spacer(Modifier.height(14.dp))
            Text("${session.performed} of ${session.routine.totalSets} sets performed")
            Text("Plan  ·  ${weekLabel(LocalDate.parse(session.monday))}", color = Muted)
        }
        Spacer(Modifier.height(24.dp))
        SectionTitle("Logged sets")
        if (session.sets.isEmpty()) {
            Text("No sets recorded", Modifier.padding(vertical = 16.dp), color = Muted)
        } else {
            SetList(session.sets)
        }
    }
}

@Composable
fun SetList(sets: List<LoggedSet>) {
    sets.groupBy { it.exercise }.forEach { (name, exerciseSets) ->
        Column(Modifier.fillMaxWidth().padding(top = 12.dp).background(Color.White, CardShape).padding(18.dp)) {
            Text(name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            exerciseSets.forEach { set ->
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Set ${set.number}  ·  " + if (set.reps == 0) "Skipped" else "${set.reps} reps")
                        Text(timestamp(set.startedAt, "HH:mm:ss"), style = MaterialTheme.typography.bodyMedium, color = Muted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(clockText(set.duration), fontWeight = FontWeight.Bold)
                        set.averageSeconds?.let {
                            Text("%.2f s/rep".format(it), style = MaterialTheme.typography.bodyMedium, color = Muted)
                        }
                    }
                }
            }
        }
    }
}
