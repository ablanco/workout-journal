package com.ablanco.workoutjournal

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

private const val CanvasWidth = 160f
private const val CanvasHeight = 110f

private val FigureNear = Pine
private val FigureFar = Color(0xFF477265)
private val GroundLine = Color(0x2A163E34)
private val MotionAccent = Color(0xFF4E8635)
private val MatTop = Color(0xFFFFCF85)
private val MatMid = Color(0xFFFBA151)
private val MatShadow = Color(0xFFA64722)
private val PlateLight = Color(0xFFD5FA83)
private val PlateMid = Color(0xFF93CA54)
private val PlateDark = Color(0xFF508439)
private val PlateOutline = Color(0xFF0D302A)
private val SteelLight = Color(0xFFDCEAE1)
private val SteelDark = Color(0xFF8DAFA3)

fun guideIllustrationTint(art: ExerciseArt): Color = when (art) {
    ExerciseArt.GobletSquat -> Color(0xFFE6F4CE)
    ExerciseArt.DumbbellFloorPress -> Color(0xFFDCEFEA)
    ExerciseArt.GluteBridge -> Color(0xFFFFEDDB)
}

@Composable
fun ExerciseIllustration(art: ExerciseArt, step: GuideStep, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val factor = minOf(size.width / CanvasWidth, size.height / CanvasHeight)
        val dx = (size.width - CanvasWidth * factor) / 2f
        val dy = (size.height - CanvasHeight * factor) / 2f
        translate(dx, dy) {
            scale(factor, factor, Offset.Zero) {
                when (art) {
                    ExerciseArt.GobletSquat -> when (step) {
                        GuideStep.Start -> gobletSquatStart()
                        GuideStep.Movement -> gobletSquatMovement()
                    }
                    ExerciseArt.DumbbellFloorPress -> when (step) {
                        GuideStep.Start -> floorPressStart()
                        GuideStep.Movement -> floorPressMovement()
                    }
                    ExerciseArt.GluteBridge -> when (step) {
                        GuideStep.Start -> gluteBridgeStart()
                        GuideStep.Movement -> gluteBridgeMovement()
                    }
                }
            }
        }
    }
}

private fun DrawScope.floorLine() {
    drawLine(GroundLine, Offset(20f, 98f), Offset(140f, 98f), strokeWidth = 3f, cap = StrokeCap.Round)
}

private fun DrawScope.flatMat() {
    floorLine()
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(MatTop, MatMid, MatShadow), startY = 89f, endY = 97f),
        topLeft = Offset(18f, 89f),
        size = Size(124f, 8f),
        cornerRadius = CornerRadius(4f, 4f),
    )
}

private fun DrawScope.limb(points: List<Offset>, width: Float, color: Color) {
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (index in 1 until points.size) {
            lineTo(points[index].x, points[index].y)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.verticalDumbbell(center: Offset) {
    drawLine(
        brush = Brush.horizontalGradient(listOf(SteelLight, Color.White, SteelDark), center.x - 3f, center.x + 3f),
        start = Offset(center.x, center.y - 10f),
        end = Offset(center.x, center.y + 10f),
        strokeWidth = 4.5f,
        cap = StrokeCap.Round,
    )
    for (dy in listOf(-8.5f, 4.5f)) {
        drawRoundRect(
            color = PlateOutline,
            topLeft = Offset(center.x - 8f, center.y + dy),
            size = Size(16f, 5.5f),
            cornerRadius = CornerRadius(2.2f, 2.2f),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(PlateLight, PlateMid, PlateDark),
                startY = center.y + dy,
                endY = center.y + dy + 5f,
            ),
            topLeft = Offset(center.x - 7f, center.y + dy + 0.6f),
            size = Size(14f, 4.3f),
            cornerRadius = CornerRadius(1.8f, 1.8f),
        )
    }
}

private fun DrawScope.endOnDumbbell(center: Offset, muted: Boolean = false) {
    val radius = 6.5f
    drawCircle(
        color = if (muted) PlateOutline.copy(alpha = 0.65f) else PlateOutline,
        radius = radius,
        center = center,
    )
    drawCircle(
        brush = Brush.verticalGradient(
            if (muted) listOf(PlateMid, PlateDark) else listOf(PlateLight, PlateMid, PlateDark),
            startY = center.y - radius,
            endY = center.y + radius,
        ),
        radius = radius - 1.2f,
        center = center,
    )
    drawCircle(
        color = if (muted) SteelDark else SteelLight,
        radius = 2f,
        center = center,
    )
}

private fun DrawScope.arrow(start: Offset, end: Offset, doubleHeaded: Boolean = false) {
    drawLine(
        color = MotionAccent,
        start = start,
        end = end,
        strokeWidth = 3f,
        cap = StrokeCap.Round,
    )
    arrowHead(tip = end, from = start)
    if (doubleHeaded) {
        arrowHead(tip = start, from = end)
    }
}

private fun DrawScope.arrowHead(tip: Offset, from: Offset) {
    val dx = tip.x - from.x
    val dy = tip.y - from.y
    val length = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / length
    val uy = dy / length
    val px = -uy
    val py = ux
    val size = 6f
    val spread = 4.2f
    val left = Offset(tip.x - ux * size + px * spread, tip.y - uy * size + py * spread)
    val right = Offset(tip.x - ux * size - px * spread, tip.y - uy * size - py * spread)
    limb(listOf(left, tip, right), width = 2.8f, color = MotionAccent)
}

private fun DrawScope.gobletSquatStart() {
    floorLine()
    // Far leg & arm
    limb(listOf(Offset(79f, 56f), Offset(84f, 76f), Offset(85f, 94f), Offset(93f, 94f)), 7.5f, FigureFar)
    limb(listOf(Offset(80f, 32f), Offset(87f, 45f), Offset(92f, 36f)), 5.5f, FigureFar)
    // Torso & head
    limb(listOf(Offset(76f, 30f), Offset(75f, 56f)), 13f, FigureNear)
    drawCircle(FigureNear, radius = 8f, center = Offset(76f, 17f))
    // Near leg
    limb(listOf(Offset(73f, 56f), Offset(74f, 76f), Offset(73f, 94f), Offset(82f, 94f)), 8f, FigureNear)
    // Vertical dumbbell held at chest
    verticalDumbbell(Offset(92f, 41f))
    // Near arm cupping top of dumbbell
    limb(listOf(Offset(74f, 33f), Offset(80f, 47f), Offset(90f, 36f)), 6f, FigureNear)
}

private fun DrawScope.gobletSquatMovement() {
    floorLine()
    // Motion arrow showing controlled squat down and stand up
    arrow(start = Offset(44f, 44f), end = Offset(44f, 76f), doubleHeaded = true)
    // Far leg & arm
    limb(listOf(Offset(70f, 72f), Offset(92f, 74f), Offset(87f, 94f), Offset(95f, 94f)), 7.5f, FigureFar)
    limb(listOf(Offset(80f, 50f), Offset(88f, 64f), Offset(94f, 53f)), 5.5f, FigureFar)
    // Torso & head
    limb(listOf(Offset(78f, 50f), Offset(66f, 73f)), 13f, FigureNear)
    drawCircle(FigureNear, radius = 8f, center = Offset(84f, 37f))
    // Near leg
    limb(listOf(Offset(66f, 73f), Offset(87f, 75f), Offset(81f, 94f), Offset(90f, 94f)), 8f, FigureNear)
    // Dumbbell kept close to chest
    verticalDumbbell(Offset(95f, 58f))
    // Near arm tucked inside knee
    limb(listOf(Offset(76f, 51f), Offset(83f, 66f), Offset(93f, 53f)), 6f, FigureNear)
}

private fun DrawScope.floorPressStart() {
    flatMat()
    // Far arm & dumbbell resting on floor
    limb(listOf(Offset(52f, 81f), Offset(58f, 84f), Offset(60f, 61f)), 5.5f, FigureFar)
    endOnDumbbell(Offset(60f, 58f), muted = true)
    // Far leg
    limb(listOf(Offset(84f, 81f), Offset(106f, 58f), Offset(122f, 85f), Offset(130f, 85f)), 7.5f, FigureFar)
    // Torso & head
    limb(listOf(Offset(48f, 81f), Offset(82f, 82f)), 12f, FigureNear)
    drawCircle(FigureNear, radius = 8f, center = Offset(34f, 79f))
    // Near leg
    limb(listOf(Offset(81f, 82f), Offset(101f, 59f), Offset(116f, 85f), Offset(125f, 85f)), 8f, FigureNear)
    // Near arm: upper arm on floor, forearm vertical
    limb(listOf(Offset(48f, 82f), Offset(53f, 85f), Offset(54f, 64f)), 6f, FigureNear)
    endOnDumbbell(Offset(54f, 61f))
}

private fun DrawScope.floorPressMovement() {
    flatMat()
    // Upward pressing arrow
    arrow(start = Offset(72f, 66f), end = Offset(72f, 34f))
    // Far extended arm & dumbbell
    limb(listOf(Offset(52f, 81f), Offset(57f, 35f)), 5.5f, FigureFar)
    endOnDumbbell(Offset(57f, 32f), muted = true)
    // Far leg
    limb(listOf(Offset(84f, 81f), Offset(106f, 58f), Offset(122f, 85f), Offset(130f, 85f)), 7.5f, FigureFar)
    // Torso & head
    limb(listOf(Offset(48f, 81f), Offset(82f, 82f)), 12f, FigureNear)
    drawCircle(FigureNear, radius = 8f, center = Offset(34f, 79f))
    // Near leg
    limb(listOf(Offset(81f, 82f), Offset(101f, 59f), Offset(116f, 85f), Offset(125f, 85f)), 8f, FigureNear)
    // Near extended arm & dumbbell
    limb(listOf(Offset(48f, 82f), Offset(51f, 38f)), 6f, FigureNear)
    endOnDumbbell(Offset(51f, 35f))
}

private fun DrawScope.gluteBridgeStart() {
    flatMat()
    // Far leg
    limb(listOf(Offset(83f, 81f), Offset(105f, 58f), Offset(121f, 85f), Offset(129f, 85f)), 7.5f, FigureFar)
    // Torso & head flat on mat
    limb(listOf(Offset(47f, 81f), Offset(81f, 82f)), 12f, FigureNear)
    drawCircle(FigureNear, radius = 8f, center = Offset(33f, 79f))
    // Near leg
    limb(listOf(Offset(80f, 82f), Offset(100f, 59f), Offset(115f, 85f), Offset(124f, 85f)), 8f, FigureNear)
    // Arm flat along mat
    limb(listOf(Offset(48f, 85f), Offset(79f, 86f)), 5.5f, FigureFar)
}

private fun DrawScope.gluteBridgeMovement() {
    flatMat()
    // Alignment cue showing straight shoulder-hip-knee line
    drawLine(
        color = MotionAccent.copy(alpha = 0.45f),
        start = Offset(47f, 71f),
        end = Offset(101f, 42f),
        strokeWidth = 2f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)),
    )
    // Upward hip-drive arrow
    arrow(start = Offset(77f, 86f), end = Offset(77f, 72f))
    // Far leg
    limb(listOf(Offset(78f, 66f), Offset(106f, 52f), Offset(118f, 85f), Offset(126f, 85f)), 7.5f, FigureFar)
    // Lifted torso & grounded head
    limb(listOf(Offset(47f, 82f), Offset(75f, 67f)), 12f, FigureNear)
    drawCircle(FigureNear, radius = 8f, center = Offset(32f, 80f))
    // Near leg forming straight line with torso
    limb(listOf(Offset(75f, 67f), Offset(101f, 53f), Offset(112f, 85f), Offset(121f, 85f)), 8f, FigureNear)
    // Arm stays grounded on mat
    limb(listOf(Offset(48f, 85f), Offset(80f, 86f)), 5.5f, FigureFar)
}
