package com.ablanco.workoutjournal

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ExerciseGuideScreen(guide: ExerciseGuide, backLabel: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var videoUnavailable by rememberSaveable { mutableStateOf(false) }
    val tint = guideIllustrationTint(guide.art)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        BackBar(backLabel, onBack)
        Spacer(Modifier.height(12.dp))
        PageTitle(guide.exerciseName)
        Text(
            guide.equipment,
            Modifier.padding(top = 6.dp),
            color = Muted,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            guide.summary,
            Modifier.padding(top = 10.dp),
            style = MaterialTheme.typography.bodyLarge,
        )

        Spacer(Modifier.height(20.dp))
        GuideStepCard(
            badge = "1",
            title = "Starting position",
            art = guide.art,
            step = GuideStep.Start,
            phase = guide.startingPosition,
            tint = tint,
            numbered = false,
        )

        Spacer(Modifier.height(16.dp))
        GuideStepCard(
            badge = "2",
            title = "Movement",
            art = guide.art,
            step = GuideStep.Movement,
            phase = guide.movement,
            tint = tint,
            numbered = true,
        )

        if (guide.cues.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Color.White, CardShape)
                    .padding(20.dp),
            ) {
                Box(Modifier.semantics(mergeDescendants = true) { heading() }) {
                    SectionTitle("Form cues")
                }
                Spacer(Modifier.height(12.dp))
                guide.cues.forEachIndexed { index, cue ->
                    if (index > 0) Spacer(Modifier.height(8.dp))
                    InstructionItem("•", cue)
                }
            }
        }

        val video = guide.video?.takeIf { isSafeExternalVideoUrl(it.url) }
        if (video != null) {
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Pine, CardShape)
                    .padding(20.dp),
            ) {
                Text(
                    "Technique video",
                    Modifier.semantics { heading() },
                    color = Lime,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    video.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "${video.channel}  ·  Opens externally",
                    Modifier.padding(top = 4.dp, bottom = 16.dp),
                    color = Color(0xFFDBE8DE),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Action("Watch on YouTube", enabled = true, icon = Icons.Default.PlayArrow) {
                    if (!openExternalVideo(context, video.url)) {
                        videoUnavailable = true
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    if (videoUnavailable) {
        AlertDialog(
            onDismissRequest = { videoUnavailable = false },
            title = { Text("Couldn’t open video") },
            text = {
                Text("No YouTube app or browser is available on this device. You can still follow the offline guide above.")
            },
            confirmButton = {
                TextButton(onClick = { videoUnavailable = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun GuideStepCard(
    badge: String,
    title: String,
    art: ExerciseArt,
    step: GuideStep,
    phase: GuidePhase,
    tint: Color,
    numbered: Boolean,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, CardShape)
            .padding(20.dp),
    ) {
        Row(
            Modifier.semantics(mergeDescendants = true) { heading() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .defaultMinSize(minWidth = 28.dp, minHeight = 28.dp)
                    .background(Pine, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    badge,
                    color = Lime,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(10.dp))
            SectionTitle(title)
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(tint)
                .padding(12.dp),
        ) {
            ExerciseIllustration(
                art = art,
                step = step,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 11f)
                    .semantics { contentDescription = phase.illustrationDescription },
            )
        }
        Spacer(Modifier.height(14.dp))
        phase.instructions.forEachIndexed { index, instruction ->
            if (index > 0) Spacer(Modifier.height(8.dp))
            InstructionItem(if (numbered) "${index + 1}." else "•", instruction)
        }
    }
}

@Composable
private fun InstructionItem(marker: String, text: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            marker,
            Modifier.widthIn(min = 20.dp),
            color = Pine,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.width(6.dp))
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

fun guideBackLabel(screen: Screen, hasActiveSession: Boolean): String =
    if (screen == Screen.Workout && hasActiveSession) "Workout" else "Weekly plan"

internal fun openExternalVideo(context: Context, url: String): Boolean {
    val trimmed = url.trim()
    if (!isSafeExternalVideoUrl(trimmed)) return false
    val intent = Intent(Intent.ACTION_VIEW, trimmed.toUri()).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
