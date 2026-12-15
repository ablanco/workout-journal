package com.ablanco.workoutjournal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class IntensityPalette(
    val foreground: Color,
    val background: Color,
)

private fun intensityPalette(rating: IntensityRating): IntensityPalette = when (rating) {
    IntensityRating.VeryEasy -> IntensityPalette(Pine, Color(0xFFE6F4CE))
    IntensityRating.Easy -> IntensityPalette(Pine, Color(0xFFDCEFEA))
    IntensityRating.Moderate -> IntensityPalette(Pine, Color(0xFFEDF2D6))
    IntensityRating.Hard -> IntensityPalette(Color(0xFF834310), Color(0xFFFFEDDB))
    IntensityRating.Exhausting -> IntensityPalette(Color(0xFFB3261E), Color(0xFFFCE4E1))
}

@Composable
fun IntensityFaceIcon(
    rating: IntensityRating,
    modifier: Modifier = Modifier,
) {
    val palette = intensityPalette(rating)
    Canvas(modifier) {
        val diameter = size.minDimension
        val radius = diameter / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val strokeWidth = (diameter * 0.085f).coerceAtLeast(1.5f)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

        drawCircle(
            color = palette.background,
            radius = radius,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = palette.foreground,
            radius = radius - strokeWidth * 0.55f,
            center = Offset(cx, cy),
            style = stroke,
        )

        val eyeY = cy - radius * 0.18f
        val eyeDx = radius * 0.31f
        val eyeRadius = (diameter * 0.055f).coerceAtLeast(1.2f)

        when (rating) {
            IntensityRating.VeryEasy -> {
                // Happy arched eyes
                drawArc(
                    color = palette.foreground,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - eyeDx - radius * 0.14f, eyeY - radius * 0.10f),
                    size = Size(radius * 0.28f, radius * 0.22f),
                    style = stroke,
                )
                drawArc(
                    color = palette.foreground,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx + eyeDx - radius * 0.14f, eyeY - radius * 0.10f),
                    size = Size(radius * 0.28f, radius * 0.22f),
                    style = stroke,
                )
                // Wide grin
                drawArc(
                    color = palette.foreground,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - radius * 0.42f, cy - radius * 0.08f),
                    size = Size(radius * 0.84f, radius * 0.56f),
                    style = stroke,
                )
            }
            IntensityRating.Easy -> {
                drawCircle(palette.foreground, eyeRadius, Offset(cx - eyeDx, eyeY))
                drawCircle(palette.foreground, eyeRadius, Offset(cx + eyeDx, eyeY))
                drawArc(
                    color = palette.foreground,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - radius * 0.34f, cy - radius * 0.02f),
                    size = Size(radius * 0.68f, radius * 0.44f),
                    style = stroke,
                )
            }
            IntensityRating.Moderate -> {
                drawCircle(palette.foreground, eyeRadius, Offset(cx - eyeDx, eyeY))
                drawCircle(palette.foreground, eyeRadius, Offset(cx + eyeDx, eyeY))
                drawLine(
                    color = palette.foreground,
                    start = Offset(cx - radius * 0.30f, cy + radius * 0.24f),
                    end = Offset(cx + radius * 0.30f, cy + radius * 0.24f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }
            IntensityRating.Hard -> {
                // Furrowed brows
                drawLine(
                    color = palette.foreground,
                    start = Offset(cx - eyeDx - radius * 0.13f, eyeY - radius * 0.20f),
                    end = Offset(cx - eyeDx + radius * 0.12f, eyeY - radius * 0.10f),
                    strokeWidth = strokeWidth * 0.85f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = palette.foreground,
                    start = Offset(cx + eyeDx + radius * 0.13f, eyeY - radius * 0.20f),
                    end = Offset(cx + eyeDx - radius * 0.12f, eyeY - radius * 0.10f),
                    strokeWidth = strokeWidth * 0.85f,
                    cap = StrokeCap.Round,
                )
                drawCircle(palette.foreground, eyeRadius, Offset(cx - eyeDx, eyeY + radius * 0.04f))
                drawCircle(palette.foreground, eyeRadius, Offset(cx + eyeDx, eyeY + radius * 0.04f))
                // Tense downturned mouth
                drawArc(
                    color = palette.foreground,
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(cx - radius * 0.32f, cy + radius * 0.16f),
                    size = Size(radius * 0.64f, radius * 0.34f),
                    style = stroke,
                )
                // Single sweat drop
                drawSweatDrop(
                    color = palette.foreground,
                    tip = Offset(cx + radius * 0.56f, cy - radius * 0.42f),
                    dropHeight = radius * 0.30f,
                )
            }
            IntensityRating.Exhausting -> {
                // Strained X eyes
                val half = radius * 0.12f
                drawLine(
                    palette.foreground,
                    Offset(cx - eyeDx - half, eyeY - half),
                    Offset(cx - eyeDx + half, eyeY + half),
                    strokeWidth = strokeWidth * 0.9f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    palette.foreground,
                    Offset(cx - eyeDx + half, eyeY - half),
                    Offset(cx - eyeDx - half, eyeY + half),
                    strokeWidth = strokeWidth * 0.9f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    palette.foreground,
                    Offset(cx + eyeDx - half, eyeY - half),
                    Offset(cx + eyeDx + half, eyeY + half),
                    strokeWidth = strokeWidth * 0.9f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    palette.foreground,
                    Offset(cx + eyeDx + half, eyeY - half),
                    Offset(cx + eyeDx - half, eyeY + half),
                    strokeWidth = strokeWidth * 0.9f,
                    cap = StrokeCap.Round,
                )
                // Deep strained frown
                drawArc(
                    color = palette.foreground,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - radius * 0.36f, cy + radius * 0.14f),
                    size = Size(radius * 0.72f, radius * 0.44f),
                    style = stroke,
                )
                // Two sweat drops
                drawSweatDrop(
                    color = palette.foreground,
                    tip = Offset(cx + radius * 0.56f, cy - radius * 0.44f),
                    dropHeight = radius * 0.28f,
                )
                drawSweatDrop(
                    color = palette.foreground,
                    tip = Offset(cx - radius * 0.56f, cy - radius * 0.38f),
                    dropHeight = radius * 0.24f,
                )
            }
        }
    }
}

private fun DrawScope.drawSweatDrop(
    color: Color,
    tip: Offset,
    dropHeight: Float,
) {
    val halfWidth = dropHeight * 0.38f
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        quadraticTo(
            tip.x + halfWidth * 1.25f,
            tip.y + dropHeight * 0.72f,
            tip.x,
            tip.y + dropHeight,
        )
        quadraticTo(
            tip.x - halfWidth * 1.25f,
            tip.y + dropHeight * 0.72f,
            tip.x,
            tip.y,
        )
        close()
    }
    drawPath(path, color = color)
}

@Composable
fun IntensityRatingBadge(
    rating: IntensityRating,
    label: String,
    modifier: Modifier = Modifier,
) {
    val palette = intensityPalette(rating)
    Row(
        modifier
            .background(palette.background, CircleShape)
            .padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        IntensityFaceIcon(rating, Modifier.size(20.dp))
        Text(
            label,
            color = palette.foreground,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun IntensityRatingScreen(
    session: WorkoutSession,
    currentLevel: IntensityLevel,
    busy: Boolean,
    onSave: (IntensityRating) -> Unit,
    onSkip: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = strings.language
    var selectedName by rememberSaveable(session.id) { mutableStateOf<String?>(null) }
    val selectedRating = IntensityRating.fromStorageName(selectedName)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (session.complete) {
                Status(strings.statusComplete, Pine, Color(0xFFE6F4CE))
            } else {
                Status(strings.statusPartial, Color(0xFF834310), Color(0xFFFFEDDB))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            localizedRoutineName(session.routine, language),
            color = Muted,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(6.dp))
        Box(Modifier.semantics(mergeDescendants = true) { heading() }) {
            PageTitle(strings.intensityPromptTitle)
        }
        Text(
            strings.intensityPromptSubtitle,
            Modifier.padding(top = 8.dp, bottom = 18.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )

        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IntensityRating.entries.forEach { rating ->
                val isSelected = rating == selectedRating
                val palette = intensityPalette(rating)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) Pine else Color.White,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) Pine else Line,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .selectable(
                            selected = isSelected,
                            enabled = !busy,
                            role = Role.RadioButton,
                            onClick = { selectedName = rating.name },
                        )
                        .semantics(mergeDescendants = true) {},
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        IntensityFaceIcon(
                            rating = rating,
                            modifier = Modifier.size(40.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                strings.intensityRatingLabel(rating),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else Ink,
                            )
                            Text(
                                strings.intensityRatingEffect(currentLevel, rating),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) Color(0xFFDCEAE1) else palette.foreground,
                            )
                        }
                        if (isSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = Lime,
                            )
                        }
                    }
                }
            }
        }

        if (selectedRating != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                strings.intensityRatingPreview(currentLevel, selectedRating),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE6F4CE), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                color = Pine,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(20.dp))
        Action(
            label = strings.intensitySaveRating,
            enabled = selectedRating != null && !busy,
            icon = Icons.Default.Check,
        ) {
            selectedRating?.let(onSave)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = onSkip,
            enabled = !busy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(
                strings.intensitySkipRating,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
