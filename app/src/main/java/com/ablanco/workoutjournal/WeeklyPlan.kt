package com.ablanco.workoutjournal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDate
import kotlinx.coroutines.delay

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
    val complete = model.history.isComplete(fullBody, monday)
    val active = model.active
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_workout), null,
                Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)), tint = Color.Unspecified,
            )
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Spacer(Modifier.height(18.dp))
        PageTitle("Weekly plan")
        Text(weekLabel(monday), Modifier.padding(top = 5.dp), color = Muted)
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().background(Pine, CardShape).padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    if (complete) {
                        Status("Complete", Lime, Color(0xFF315649))
                    } else {
                        Status("Pending", Color(0xFFFFCF92), Color(0xFF3B5040))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        fullBody.name, fontSize = 27.sp, lineHeight = 31.sp, color = Color.White,
                        fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp,
                    )
                }
                EquipmentIllustration(EquipmentArt.All, Modifier.fillMaxWidth(0.39f).aspectRatio(1f))
            }
            Text(
                "${fullBody.exercises.size} exercises  ·  ${fullBody.totalSets} sets",
                Modifier.padding(top = 8.dp), color = Color(0xFFDBE8DE),
            )
            Spacer(Modifier.height(16.dp))
            if (active != null && active.monday != monday.toString()) {
                Text(
                    "Finish your workout from ${weekLabel(LocalDate.parse(active.monday))} to start this week’s routine.",
                    Modifier.padding(bottom = 14.dp), color = Color.White,
                )
            }
            val action = when {
                active != null -> "Resume workout"
                complete -> "Repeat workout"
                else -> "Start workout"
            }
            Action(action, !model.busy, Icons.Default.PlayArrow, model::start)
        }
        Spacer(Modifier.height(20.dp))
        SectionTitle("Exercises")
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(CardShape).background(Color.White)) {
            fullBody.exercises.forEachIndexed { index, exercise ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                ExerciseRow(exercise, index, enabled = !model.busy) { model.openGuide(exercise) }
            }
        }
    }
}

@Composable
private fun ExerciseRow(
    exercise: Exercise,
    index: Int,
    enabled: Boolean,
    onOpenGuide: () -> Unit,
) {
    val guide = exercise.guide()
    val illustration = when (index) {
        0 -> EquipmentArt.Dumbbell
        1 -> EquipmentArt.Pair
        else -> EquipmentArt.Mat
    }
    val tint = guide?.let { guideIllustrationTint(it.art) } ?: when (index) {
        0 -> SquatTint
        1 -> PressTint
        else -> BridgeTint
    }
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
