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
                    ExerciseArt.HandlePushUp -> when (step) {
                        GuideStep.Start -> handlePushUpStart()
                        GuideStep.Movement -> handlePushUpMovement()
                    }
                    ExerciseArt.ChestExpanderPullApart -> when (step) {
                        GuideStep.Start -> chestExpanderStart()
                        GuideStep.Movement -> chestExpanderMovement()
                    }
                    ExerciseArt.BentOverDumbbellRow -> when (step) {
                        GuideStep.Start -> bentOverRowStart()
                        GuideStep.Movement -> bentOverRowMovement()
                    }
                    ExerciseArt.DumbbellRomanianDeadlift -> when (step) {
                        GuideStep.Start -> romanianDeadliftStart()
                        GuideStep.Movement -> romanianDeadliftMovement()
                    }
                    ExerciseArt.AnkleWeightDonkeyKick -> when (step) {
                        GuideStep.Start -> donkeyKickStart()
                        GuideStep.Movement -> donkeyKickMovement()
                    }
                    ExerciseArt.DeadBug -> when (step) {
                        GuideStep.Start -> deadBugStart()
                        GuideStep.Movement -> deadBugMovement()
                    }
                    ExerciseArt.DumbbellReverseLunge -> when (step) {
                        GuideStep.Start -> reverseLungeStart()
                        GuideStep.Movement -> reverseLungeMovement()
                    }
                    ExerciseArt.DumbbellOverheadPress -> when (step) {
                        GuideStep.Start -> overheadPressStart()
                        GuideStep.Movement -> overheadPressMovement()
                    }
                    ExerciseArt.BirdDog -> when (step) {
                        GuideStep.Start -> birdDogStart()
                        GuideStep.Movement -> birdDogMovement()
                    }
                    ExerciseArt.DiamondHandlePushUp -> when (step) {
                        GuideStep.Start -> diamondHandlePushUpStart()
                        GuideStep.Movement -> diamondHandlePushUpMovement()
                    }
                    ExerciseArt.ChestExpanderBicepCurl -> when (step) {
                        GuideStep.Start -> chestExpanderBicepCurlStart()
                        GuideStep.Movement -> chestExpanderBicepCurlMovement()
                    }
                    ExerciseArt.DumbbellLateralRaise -> when (step) {
                        GuideStep.Start -> lateralRaiseStart()
                        GuideStep.Movement -> lateralRaiseMovement()
                    }
                    ExerciseArt.DumbbellSumoSquat -> when (step) {
                        GuideStep.Start -> sumoSquatStart()
                        GuideStep.Movement -> sumoSquatMovement()
                    }
                    ExerciseArt.AnkleWeightSideLyingLegLift -> when (step) {
                        GuideStep.Start -> sideLyingLegLiftStart()
                        GuideStep.Movement -> sideLyingLegLiftMovement()
                    }
                    ExerciseArt.BicycleCrunch -> when (step) {
                        GuideStep.Start -> bicycleCrunchStart()
                        GuideStep.Movement -> bicycleCrunchMovement()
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

private fun DrawScope.supineBody(offsetX: Float = 0f) {
    // Far leg
    limb(
        listOf(
            Offset(84f + offsetX, 81f),
            Offset(106f + offsetX, 58f),
            Offset(122f + offsetX, 85f),
            Offset(130f + offsetX, 85f),
        ),
        7.5f,
        FigureFar,
    )
    // Torso & head
    limb(listOf(Offset(48f + offsetX, 81f), Offset(82f + offsetX, 82f)), 12f, FigureNear)
    drawCircle(FigureNear, radius = 8f, center = Offset(34f + offsetX, 79f))
    // Near leg
    limb(
        listOf(
            Offset(81f + offsetX, 82f),
            Offset(101f + offsetX, 59f),
            Offset(116f + offsetX, 85f),
            Offset(125f + offsetX, 85f),
        ),
        8f,
        FigureNear,
    )
}

private fun DrawScope.floorPressStart() {
    flatMat()
    // Far arm & dumbbell resting on floor
    limb(listOf(Offset(52f, 81f), Offset(58f, 84f), Offset(60f, 61f)), 5.5f, FigureFar)
    endOnDumbbell(Offset(60f, 58f), muted = true)
    supineBody()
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
    supineBody()
    // Near extended arm & dumbbell
    limb(listOf(Offset(48f, 82f), Offset(51f, 38f)), 6f, FigureNear)
    endOnDumbbell(Offset(51f, 35f))
}

private fun DrawScope.gluteBridgeStart() {
    flatMat()
    supineBody(offsetX = -1f)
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
    // Far leg
    limb(listOf(Offset(78f, 66f), Offset(106f, 52f), Offset(118f, 85f), Offset(126f, 85f)), 7.5f, FigureFar)
    // Lifted torso & grounded head
    limb(listOf(Offset(47f, 82f), Offset(75f, 67f)), 12f, FigureNear)
    drawCircle(FigureNear, radius = 8f, center = Offset(32f, 80f))
    // Near leg forming straight line with torso
    limb(listOf(Offset(75f, 67f), Offset(101f, 53f), Offset(112f, 85f), Offset(121f, 85f)), 8f, FigureNear)
    // Arm stays grounded on mat
    limb(listOf(Offset(48f, 85f), Offset(80f, 86f)), 5.5f, FigureFar)
    // Upward hip-drive arrow drawn after the figure in open space above the raised hips
    arrow(start = Offset(75f, 48f), end = Offset(75f, 20f))
}

private fun DrawScope.floorPushUpHandle(centerX: Float, muted: Boolean = false) {
    val frameColor = if (muted) SteelDark else SteelLight
    val gripColor = if (muted) PlateMid else PlateLight
    val outline = if (muted) PlateOutline.copy(alpha = 0.65f) else PlateOutline
    // Base feet resting on floor (y = 97)
    drawLine(outline, Offset(centerX - 8f, 96.5f), Offset(centerX + 8f, 96.5f), strokeWidth = 3f, cap = StrokeCap.Round)
    // Uprights & top bar
    val frame = Path().apply {
        moveTo(centerX - 6f, 96f)
        lineTo(centerX - 4.5f, 88f)
        lineTo(centerX + 4.5f, 88f)
        lineTo(centerX + 6f, 96f)
    }
    drawPath(frame, outline, style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(frame, frameColor, style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Cushioned grip sleeve
    drawLine(outline, Offset(centerX - 4.5f, 88f), Offset(centerX + 4.5f, 88f), strokeWidth = 5.2f, cap = StrokeCap.Round)
    drawLine(gripColor, Offset(centerX - 3.8f, 88f), Offset(centerX + 3.8f, 88f), strokeWidth = 3f, cap = StrokeCap.Round)
}

private fun DrawScope.handlePushUpStart() {
    floorLine()
    floorPushUpHandle(centerX = 109f, muted = true)
    // Far leg & arm
    limb(listOf(Offset(38f, 94f), Offset(72f, 70f)), 7f, FigureFar)
    limb(listOf(Offset(107f, 48f), Offset(109f, 87f)), 5.5f, FigureFar)
    // Straight high-plank torso, head, and near leg
    limb(listOf(Offset(32f, 94f), Offset(67f, 71f)), 8f, FigureNear)
    limb(listOf(Offset(67f, 71f), Offset(101f, 48f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(115f, 39f))
    // Near handle & arm gripping vertically over handle
    floorPushUpHandle(centerX = 101f)
    limb(listOf(Offset(100f, 50f), Offset(101f, 87f)), 6f, FigureNear)
}

private fun DrawScope.handlePushUpMovement() {
    floorLine()
    floorPushUpHandle(centerX = 109f, muted = true)
    // Far leg & bent arm
    limb(listOf(Offset(38f, 94f), Offset(73f, 82f)), 7f, FigureFar)
    limb(listOf(Offset(107f, 72f), Offset(93f, 64f), Offset(109f, 87f)), 5.5f, FigureFar)
    // Lowered straight-line body & head
    limb(listOf(Offset(32f, 94f), Offset(68f, 82f)), 8f, FigureNear)
    limb(listOf(Offset(68f, 82f), Offset(102f, 73f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(117f, 69f))
    // Near handle & bent arm
    floorPushUpHandle(centerX = 101f)
    limb(listOf(Offset(100f, 74f), Offset(85f, 66f), Offset(101f, 87f)), 6f, FigureNear)
    // Vertical lowering/pressing arrow in open space above chest/torso
    arrow(start = Offset(82f, 22f), end = Offset(82f, 52f), doubleHeaded = true)
}

private fun DrawScope.frontStandingFigure() {
    // Legs & feet
    limb(listOf(Offset(74f, 58f), Offset(72f, 94f), Offset(66f, 94f)), 7.5f, FigureNear)
    limb(listOf(Offset(86f, 58f), Offset(88f, 94f), Offset(94f, 94f)), 7.5f, FigureNear)
    // Torso & shoulders
    drawRoundRect(
        color = FigureNear,
        topLeft = Offset(70f, 33f),
        size = Size(20f, 27f),
        cornerRadius = CornerRadius(8f, 8f),
    )
    // Head
    drawCircle(FigureNear, radius = 7.5f, center = Offset(80f, 20f))
}

private fun DrawScope.expanderGrip(center: Offset) {
    drawRoundRect(
        color = PlateOutline,
        topLeft = Offset(center.x - 3.5f, center.y - 6.5f),
        size = Size(7f, 13f),
        cornerRadius = CornerRadius(3f, 3f),
    )
    drawRoundRect(
        color = HandleGripLight,
        topLeft = Offset(center.x - 2.3f, center.y - 5.2f),
        size = Size(4.6f, 10.4f),
        cornerRadius = CornerRadius(2f, 2f),
    )
}

private fun DrawScope.chestExpanderStart() {
    floorLine()
    frontStandingFigure()
    // Arms reaching forward/inward holding chest expander at chest height
    limb(listOf(Offset(71f, 38f), Offset(62f, 45f), Offset(66f, 46f)), 5.8f, FigureFar)
    limb(listOf(Offset(89f, 38f), Offset(98f, 45f), Offset(94f, 46f)), 5.8f, FigureFar)
    // Elastic expander cords with light starting tension
    for (dy in listOf(-2.5f, 0f, 2.5f)) {
        drawLine(BandMid, Offset(66f, 46f + dy), Offset(94f, 46f + dy), strokeWidth = 2.2f, cap = StrokeCap.Round)
    }
    expanderGrip(Offset(66f, 46f))
    expanderGrip(Offset(94f, 46f))
}

private fun DrawScope.chestExpanderMovement() {
    floorLine()
    frontStandingFigure()
    // Arms pulled wide horizontally to both sides
    limb(listOf(Offset(71f, 38f), Offset(35f, 43f)), 6f, FigureNear)
    limb(listOf(Offset(89f, 38f), Offset(125f, 43f)), 6f, FigureNear)
    // Taut elastic expander cords stretched wide across chest
    for (dy in listOf(-2.5f, 0f, 2.5f)) {
        drawLine(BandDark, Offset(35f, 43f + dy), Offset(125f, 43f + dy), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(BandLight, Offset(35f, 43f + dy), Offset(125f, 43f + dy), strokeWidth = 1.6f, cap = StrokeCap.Round)
    }
    expanderGrip(Offset(34f, 43f))
    expanderGrip(Offset(126f, 43f))
    // Outward pull arrows in open space above both extended arms
    arrow(start = Offset(58f, 27f), end = Offset(34f, 27f))
    arrow(start = Offset(102f, 27f), end = Offset(126f, 27f))
}

private fun DrawScope.hingedTorsoAndLegs() {
    // Far leg
    limb(listOf(Offset(60f, 57f), Offset(72f, 75f), Offset(67f, 94f), Offset(75f, 94f)), 7.5f, FigureFar)
    // Hinged flat torso & neutral head
    limb(listOf(Offset(56f, 58f), Offset(90f, 37f)), 12.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(103f, 29f))
    // Near leg
    limb(listOf(Offset(56f, 58f), Offset(66f, 76f), Offset(61f, 94f), Offset(70f, 94f)), 8f, FigureNear)
}

private fun DrawScope.bentOverRowStart() {
    floorLine()
    // Far hanging arm & dumbbell
    limb(listOf(Offset(93f, 38f), Offset(95f, 71f)), 5.5f, FigureFar)
    endOnDumbbell(Offset(95f, 74f), muted = true)
    hingedTorsoAndLegs()
    // Near hanging arm & dumbbell
    limb(listOf(Offset(88f, 39f), Offset(88f, 73f)), 6f, FigureNear)
    endOnDumbbell(Offset(88f, 76f))
}

private fun DrawScope.bentOverRowMovement() {
    floorLine()
    // Far arm rowed back
    limb(listOf(Offset(93f, 38f), Offset(76f, 32f), Offset(83f, 49f)), 5.5f, FigureFar)
    endOnDumbbell(Offset(84f, 52f), muted = true)
    hingedTorsoAndLegs()
    // Near arm rowed back toward ribs/hip
    limb(listOf(Offset(88f, 39f), Offset(68f, 34f), Offset(76f, 52f)), 6f, FigureNear)
    endOnDumbbell(Offset(77f, 55f))
    // Upward-back rowing arrow in clear space below/ahead of torso
    arrow(start = Offset(107f, 76f), end = Offset(98f, 52f))
}

private fun DrawScope.romanianDeadliftStart() {
    floorLine()
    // Far leg & arm
    limb(listOf(Offset(78f, 56f), Offset(82f, 75f), Offset(80f, 94f), Offset(88f, 94f)), 7.5f, FigureFar)
    limb(listOf(Offset(79f, 31f), Offset(84f, 60f)), 5.5f, FigureFar)
    endOnDumbbell(Offset(84f, 63f), muted = true)
    // Standing torso & head
    limb(listOf(Offset(74f, 56f), Offset(75f, 30f)), 12.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(76f, 17f))
    // Near leg
    limb(listOf(Offset(73f, 56f), Offset(76f, 75f), Offset(74f, 94f), Offset(82f, 94f)), 8f, FigureNear)
    // Near arm holding dumbbell in front of thigh
    limb(listOf(Offset(75f, 32f), Offset(79f, 62f)), 6f, FigureNear)
    endOnDumbbell(Offset(79f, 65f))
}

private fun DrawScope.romanianDeadliftMovement() {
    floorLine()
    // Far leg (nearly vertical shin) & hanging dumbbell close to shin
    limb(listOf(Offset(57f, 57f), Offset(80f, 74f), Offset(79f, 94f), Offset(87f, 94f)), 7.5f, FigureFar)
    limb(listOf(Offset(95f, 44f), Offset(95f, 74f)), 5.5f, FigureFar)
    endOnDumbbell(Offset(95f, 77f), muted = true)
    // Flat-back hip hinge torso & neutral head
    limb(listOf(Offset(53f, 58f), Offset(92f, 43f)), 12.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(106f, 38f))
    // Near leg
    limb(listOf(Offset(53f, 58f), Offset(74f, 74f), Offset(73f, 94f), Offset(82f, 94f)), 8f, FigureNear)
    // Near arm gliding dumbbell close to shin
    limb(listOf(Offset(90f, 45f), Offset(89f, 76f)), 6f, FigureNear)
    endOnDumbbell(Offset(89f, 79f))
    // Unobstructed hip-hinge arrow above hips & vertical path arrow ahead of dumbbells
    arrow(start = Offset(66f, 40f), end = Offset(42f, 40f))
    arrow(start = Offset(115f, 52f), end = Offset(115f, 82f), doubleHeaded = true)
}

private fun DrawScope.ankleCuff(center: Offset, muted: Boolean = false) {
    val outline = if (muted) PlateOutline.copy(alpha = 0.65f) else PlateOutline
    val fill = if (muted) CuffDark else CuffMid
    val highlight = if (muted) CuffMid else CuffLight
    drawRoundRect(
        color = outline,
        topLeft = Offset(center.x - 5.5f, center.y - 4.5f),
        size = Size(11f, 9f),
        cornerRadius = CornerRadius(3.5f, 3.5f),
    )
    drawRoundRect(
        color = fill,
        topLeft = Offset(center.x - 4.3f, center.y - 3.3f),
        size = Size(8.6f, 6.6f),
        cornerRadius = CornerRadius(2.5f, 2.5f),
    )
    drawLine(highlight, Offset(center.x - 2.5f, center.y - 1.2f), Offset(center.x + 2.5f, center.y - 1.2f), 1.6f, cap = StrokeCap.Round)
}

private fun DrawScope.quadrupedBase() {
    // Far grounded arm
    limb(listOf(Offset(105f, 56f), Offset(108f, 85f)), 5.5f, FigureFar)
    // Far grounded knee & shin on mat with muted ankle cuff
    limb(listOf(Offset(68f, 58f), Offset(71f, 85f), Offset(47f, 85f)), 7.5f, FigureFar)
    ankleCuff(Offset(51f, 85f), muted = true)
    // Flat tabletop torso & neutral head
    limb(listOf(Offset(63f, 58f), Offset(101f, 56f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(116f, 52f))
    // Near grounded arm
    limb(listOf(Offset(100f, 57f), Offset(102f, 85f)), 6f, FigureNear)
}

private fun DrawScope.donkeyKickStart() {
    flatMat()
    quadrupedBase()
    // Near knee & shin grounded on mat with ankle cuff
    limb(listOf(Offset(63f, 58f), Offset(65f, 85f), Offset(41f, 85f)), 8f, FigureNear)
    ankleCuff(Offset(45f, 85f))
}

private fun DrawScope.donkeyKickMovement() {
    flatMat()
    quadrupedBase()
    // Near leg driven up and back with 90-degree knee bend and flexed foot
    limb(listOf(Offset(63f, 58f), Offset(39f, 54f), Offset(37f, 30f), Offset(30f, 29f)), 8f, FigureNear)
    ankleCuff(Offset(37.5f, 36f))
    // Upward hip-extension arrow in clear space above lifted leg
    arrow(start = Offset(55f, 44f), end = Offset(55f, 18f))
}

private fun DrawScope.deadBugStart() {
    flatMat()
    // Far upright arm & far tabletop leg
    limb(listOf(Offset(52f, 81f), Offset(54f, 47f)), 5.5f, FigureFar)
    limb(listOf(Offset(85f, 81f), Offset(86f, 56f), Offset(112f, 56f)), 7.5f, FigureFar)
    // Supine torso & head
    limb(listOf(Offset(48f, 82f), Offset(82f, 82f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(34f, 80.5f))
    // Near upright arm & near tabletop leg
    limb(listOf(Offset(47f, 82f), Offset(47f, 46f)), 6f, FigureNear)
    limb(listOf(Offset(80f, 82f), Offset(80f, 57f), Offset(106f, 57f)), 8f, FigureNear)
}

private fun DrawScope.deadBugMovement() {
    flatMat()
    // Far arm extending overhead (clean separation from head) & far stationary leg in 90-degree tabletop
    limb(listOf(Offset(51f, 77f), Offset(19f, 50f)), 5.5f, FigureFar)
    limb(listOf(Offset(84f, 81f), Offset(85f, 56f), Offset(110f, 56f)), 7.5f, FigureFar)
    // Supine torso & head
    limb(listOf(Offset(48f, 82f), Offset(82f, 82f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(34f, 80.5f))
    // Near stationary arm vertical & opposite near leg extending straight low above mat
    limb(listOf(Offset(47f, 82f), Offset(47f, 46f)), 6f, FigureNear)
    limb(listOf(Offset(80f, 82f), Offset(131f, 78f)), 8f, FigureNear)
    // Opposing outward motion arrows above the opposite extending arm and leg
    arrow(start = Offset(39f, 35f), end = Offset(18f, 35f))
    arrow(start = Offset(116f, 65f), end = Offset(137f, 65f))
}

private fun DrawScope.horizontalDumbbell(center: Offset) {
    drawLine(
        brush = Brush.verticalGradient(listOf(SteelLight, Color.White, SteelDark), center.y - 3f, center.y + 3f),
        start = Offset(center.x - 10f, center.y),
        end = Offset(center.x + 10f, center.y),
        strokeWidth = 4f,
        cap = StrokeCap.Round,
    )
    for (dx in listOf(-9.5f, 4.5f)) {
        drawRoundRect(
            color = PlateOutline,
            topLeft = Offset(center.x + dx, center.y - 6.5f),
            size = Size(5f, 13f),
            cornerRadius = CornerRadius(2f, 2f),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(PlateLight, PlateMid, PlateDark),
                startY = center.y - 6f,
                endY = center.y + 6f,
            ),
            topLeft = Offset(center.x + dx + 0.6f, center.y - 5.5f),
            size = Size(3.8f, 11f),
            cornerRadius = CornerRadius(1.5f, 1.5f),
        )
    }
}

private fun DrawScope.overheadStandingFigure() {
    // Legs & feet (slightly compact vertically to give headroom for overhead press)
    limb(listOf(Offset(74f, 66f), Offset(72f, 94f), Offset(66f, 94f)), 7.2f, FigureNear)
    limb(listOf(Offset(86f, 66f), Offset(88f, 94f), Offset(94f, 94f)), 7.2f, FigureNear)
    // Torso
    drawRoundRect(
        color = FigureNear,
        topLeft = Offset(70f, 44f),
        size = Size(20f, 24f),
        cornerRadius = CornerRadius(8f, 8f),
    )
    // Head
    drawCircle(FigureNear, radius = 6.8f, center = Offset(80f, 33f))
}

private fun DrawScope.narrowPushUpHandle(centerX: Float, baseY: Float, muted: Boolean = false) {
    val frameColor = if (muted) SteelDark else SteelLight
    val gripColor = if (muted) PlateMid else PlateLight
    val outline = if (muted) PlateOutline.copy(alpha = 0.65f) else PlateOutline
    val topY = baseY - 8.5f
    drawLine(outline, Offset(centerX - 6f, baseY), Offset(centerX + 6f, baseY), strokeWidth = 2.8f, cap = StrokeCap.Round)
    val frame = Path().apply {
        moveTo(centerX - 4.5f, baseY - 0.5f)
        lineTo(centerX - 3.5f, topY)
        lineTo(centerX + 3.5f, topY)
        lineTo(centerX + 4.5f, baseY - 0.5f)
    }
    drawPath(frame, outline, style = Stroke(width = 3.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(frame, frameColor, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(outline, Offset(centerX - 3.6f, topY), Offset(centerX + 3.6f, topY), strokeWidth = 4.8f, cap = StrokeCap.Round)
    drawLine(gripColor, Offset(centerX - 3f, topY), Offset(centerX + 3f, topY), strokeWidth = 2.6f, cap = StrokeCap.Round)
}

private fun DrawScope.horizontalExpanderGrip(center: Offset) {
    drawRoundRect(
        color = PlateOutline,
        topLeft = Offset(center.x - 6f, center.y - 3.2f),
        size = Size(12f, 6.4f),
        cornerRadius = CornerRadius(3f, 3f),
    )
    drawRoundRect(
        color = HandleGripLight,
        topLeft = Offset(center.x - 4.8f, center.y - 2f),
        size = Size(9.6f, 4f),
        cornerRadius = CornerRadius(2f, 2f),
    )
}

private fun DrawScope.reverseLungeStart() {
    floorLine()
    // Far leg & arm
    limb(listOf(Offset(82f, 56f), Offset(85f, 75f), Offset(84f, 94f), Offset(92f, 94f)), 7.5f, FigureFar)
    limb(listOf(Offset(83f, 32f), Offset(86f, 61f)), 5.5f, FigureFar)
    endOnDumbbell(Offset(86f, 64f), muted = true)
    // Standing torso & head
    limb(listOf(Offset(78f, 30f), Offset(78f, 56f)), 12.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(79f, 17f))
    // Near leg & arm
    limb(listOf(Offset(77f, 56f), Offset(78f, 75f), Offset(77f, 94f), Offset(85f, 94f)), 8f, FigureNear)
    limb(listOf(Offset(76f, 33f), Offset(77f, 62f)), 6f, FigureNear)
    endOnDumbbell(Offset(77f, 65f))
}

private fun DrawScope.reverseLungeMovement() {
    floorLine()
    // Far leg stepped back with knee hovering above floor and ball of foot planted
    limb(listOf(Offset(76f, 64f), Offset(60f, 86f), Offset(39f, 89f), Offset(40f, 94f)), 7.5f, FigureFar)
    // Far arm holding dumbbell at side
    limb(listOf(Offset(81f, 39f), Offset(83f, 68f)), 5.5f, FigureFar)
    endOnDumbbell(Offset(83f, 71f), muted = true)
    // Upright torso & head
    limb(listOf(Offset(77f, 38f), Offset(76f, 64f)), 12.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(79f, 25f))
    // Front near leg bent at 90 degrees
    limb(listOf(Offset(76f, 64f), Offset(100f, 66f), Offset(101f, 94f), Offset(110f, 94f)), 8f, FigureNear)
    // Near arm holding dumbbell straight down
    limb(listOf(Offset(76f, 40f), Offset(74f, 69f)), 6f, FigureNear)
    endOnDumbbell(Offset(74f, 72f))
    // Unobstructed backward-step and vertical lunge arrows
    arrow(start = Offset(60f, 52f), end = Offset(38f, 52f))
    arrow(start = Offset(118f, 34f), end = Offset(118f, 66f), doubleHeaded = true)
}

private fun DrawScope.overheadPressStart() {
    floorLine()
    overheadStandingFigure()
    // Bent arms holding dumbbells at shoulder height
    limb(listOf(Offset(71f, 46f), Offset(56f, 52f), Offset(55f, 36f)), 5.6f, FigureNear)
    limb(listOf(Offset(89f, 46f), Offset(104f, 52f), Offset(105f, 36f)), 5.6f, FigureNear)
    horizontalDumbbell(Offset(55f, 34f))
    horizontalDumbbell(Offset(105f, 34f))
}

private fun DrawScope.overheadPressMovement() {
    floorLine()
    overheadStandingFigure()
    // Arms pressed straight overhead with clear separation from head
    limb(listOf(Offset(71f, 46f), Offset(65f, 30f), Offset(63f, 15f)), 5.6f, FigureNear)
    limb(listOf(Offset(89f, 46f), Offset(95f, 30f), Offset(97f, 15f)), 5.6f, FigureNear)
    horizontalDumbbell(Offset(61f, 14f))
    horizontalDumbbell(Offset(99f, 14f))
    // Upward pressing arrows in open space outside both arms
    arrow(start = Offset(44f, 42f), end = Offset(44f, 17f))
    arrow(start = Offset(116f, 42f), end = Offset(116f, 17f))
}

private fun DrawScope.birdDogStart() {
    flatMat()
    // Far grounded arm & leg
    limb(listOf(Offset(99f, 59f), Offset(101f, 86f)), 5.5f, FigureFar)
    limb(listOf(Offset(67f, 60f), Offset(69f, 86f), Offset(48f, 86f)), 7.5f, FigureFar)
    // Flat tabletop torso & head
    limb(listOf(Offset(63f, 60f), Offset(96f, 59f)), 11f, FigureNear)
    drawCircle(FigureNear, radius = 6.8f, center = Offset(107f, 48f))
    // Near grounded arm & leg
    limb(listOf(Offset(94f, 60f), Offset(95f, 86f)), 6f, FigureNear)
    limb(listOf(Offset(63f, 60f), Offset(64f, 86f), Offset(43f, 86f)), 8f, FigureNear)
}

private fun DrawScope.birdDogMovement() {
    flatMat()
    // Extended FAR arm straight forward (clear of head) & grounded FAR leg
    limb(listOf(Offset(99f, 59f), Offset(138f, 58f)), 5.5f, FigureFar)
    limb(listOf(Offset(67f, 60f), Offset(69f, 86f), Offset(48f, 86f)), 7.5f, FigureFar)
    // Flat tabletop torso & head
    limb(listOf(Offset(63f, 60f), Offset(96f, 59f)), 11f, FigureNear)
    drawCircle(FigureNear, radius = 6.8f, center = Offset(107f, 48f))
    // Grounded NEAR arm & opposite extended NEAR leg straight back
    limb(listOf(Offset(94f, 60f), Offset(95f, 86f)), 6f, FigureNear)
    limb(listOf(Offset(63f, 60f), Offset(22f, 59f), Offset(20f, 65f)), 8f, FigureNear)
    // Opposing outward motion arrows in open space above the extended opposite limbs
    arrow(start = Offset(48f, 41f), end = Offset(22f, 41f))
    arrow(start = Offset(118f, 41f), end = Offset(142f, 41f))
}

private fun DrawScope.diamondHandlePushUpStart() {
    floorLine()
    narrowPushUpHandle(centerX = 102f, baseY = 94f, muted = true)
    // Far leg & arm angling inward to close-set handle under chest
    limb(listOf(Offset(38f, 92f), Offset(72f, 68f)), 7f, FigureFar)
    limb(listOf(Offset(105f, 47f), Offset(102f, 86f)), 5.5f, FigureFar)
    // Rigid high-plank body & head
    limb(listOf(Offset(30f, 94f), Offset(66f, 70f)), 8f, FigureNear)
    limb(listOf(Offset(66f, 70f), Offset(99f, 48f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(114f, 40f))
    // Near close-set handle directly under sternum & arm gripping tightly
    narrowPushUpHandle(centerX = 94f, baseY = 96.5f)
    limb(listOf(Offset(98f, 49f), Offset(94f, 88f)), 6f, FigureNear)
}

private fun DrawScope.diamondHandlePushUpMovement() {
    floorLine()
    narrowPushUpHandle(centerX = 102f, baseY = 94f, muted = true)
    // Far leg & arm with elbow tucked tightly back beside ribs
    limb(listOf(Offset(38f, 92f), Offset(72f, 80f)), 7f, FigureFar)
    limb(listOf(Offset(105f, 70f), Offset(86f, 67f), Offset(102f, 86f)), 5.5f, FigureFar)
    // Lowered straight-line body & head
    limb(listOf(Offset(30f, 94f), Offset(66f, 81f)), 8f, FigureNear)
    limb(listOf(Offset(66f, 81f), Offset(99f, 72f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(115f, 68f))
    // Near close-set handle & tightly tucked near arm
    narrowPushUpHandle(centerX = 94f, baseY = 96.5f)
    limb(listOf(Offset(98f, 73f), Offset(78f, 71f), Offset(94f, 88f)), 6f, FigureNear)
    // Vertical lowering/pressing arrow in open space above torso
    arrow(start = Offset(82f, 22f), end = Offset(82f, 52f), doubleHeaded = true)
}

private fun DrawScope.chestExpanderBicepCurlStart() {
    floorLine()
    frontStandingFigure()
    // Elastic cords anchored under feet running up to low handles at thighs
    drawLine(BandMid, Offset(66f, 94.5f), Offset(94f, 94.5f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    for (dx in listOf(-1.4f, 1.4f)) {
        drawLine(BandMid, Offset(68f + dx, 93f), Offset(60f + dx, 68f), strokeWidth = 2f, cap = StrokeCap.Round)
        drawLine(BandMid, Offset(92f + dx, 93f), Offset(100f + dx, 68f), strokeWidth = 2f, cap = StrokeCap.Round)
    }
    // Arms extended down at sides gripping handles
    limb(listOf(Offset(71f, 38f), Offset(63f, 53f), Offset(60f, 67f)), 5.8f, FigureNear)
    limb(listOf(Offset(89f, 38f), Offset(97f, 53f), Offset(100f, 67f)), 5.8f, FigureNear)
    horizontalExpanderGrip(Offset(60f, 68f))
    horizontalExpanderGrip(Offset(100f, 68f))
}

private fun DrawScope.chestExpanderBicepCurlMovement() {
    floorLine()
    frontStandingFigure()
    // Stretched taut elastic cords running from under feet up to curled handles
    drawLine(BandDark, Offset(66f, 94.5f), Offset(94f, 94.5f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawLine(BandLight, Offset(66f, 94.5f), Offset(94f, 94.5f), strokeWidth = 1.5f, cap = StrokeCap.Round)
    for (dx in listOf(-1.4f, 1.4f)) {
        drawLine(BandDark, Offset(68f + dx, 93f), Offset(59f + dx, 41f), strokeWidth = 2.8f, cap = StrokeCap.Round)
        drawLine(BandLight, Offset(68f + dx, 93f), Offset(59f + dx, 41f), strokeWidth = 1.3f, cap = StrokeCap.Round)
        drawLine(BandDark, Offset(92f + dx, 93f), Offset(101f + dx, 41f), strokeWidth = 2.8f, cap = StrokeCap.Round)
        drawLine(BandLight, Offset(92f + dx, 93f), Offset(101f + dx, 41f), strokeWidth = 1.3f, cap = StrokeCap.Round)
    }
    // Elbows pinned at ribs with forearms curled up toward shoulders
    limb(listOf(Offset(71f, 38f), Offset(63f, 55f), Offset(59f, 41f)), 6f, FigureNear)
    limb(listOf(Offset(89f, 38f), Offset(97f, 55f), Offset(101f, 41f)), 6f, FigureNear)
    horizontalExpanderGrip(Offset(59f, 40f))
    horizontalExpanderGrip(Offset(101f, 40f))
    // Upward curl arrows in open space outside both arms
    arrow(start = Offset(42f, 68f), end = Offset(42f, 40f))
    arrow(start = Offset(118f, 68f), end = Offset(118f, 40f))
}

private fun DrawScope.lateralRaiseStart() {
    floorLine()
    frontStandingFigure()
    // Arms hanging naturally at sides with slight elbow softness
    limb(listOf(Offset(71f, 38f), Offset(64f, 53f), Offset(63f, 67f)), 5.8f, FigureNear)
    limb(listOf(Offset(89f, 38f), Offset(96f, 53f), Offset(97f, 67f)), 5.8f, FigureNear)
    endOnDumbbell(Offset(62f, 70f))
    endOnDumbbell(Offset(98f, 70f))
}

private fun DrawScope.lateralRaiseMovement() {
    floorLine()
    frontStandingFigure()
    // Arms lifted laterally to shoulder height with soft elbow bend
    limb(listOf(Offset(71f, 38f), Offset(52f, 40f), Offset(34f, 39f)), 6f, FigureNear)
    limb(listOf(Offset(89f, 38f), Offset(108f, 40f), Offset(126f, 39f)), 6f, FigureNear)
    endOnDumbbell(Offset(31f, 39f))
    endOnDumbbell(Offset(129f, 39f))
    // Upward-outward lift arrows in clear space beneath both raised arms
    arrow(start = Offset(45f, 72f), end = Offset(36f, 52f))
    arrow(start = Offset(115f, 72f), end = Offset(124f, 52f))
}

private fun DrawScope.sumoSquatStart() {
    floorLine()
    // Wide stance legs with toes turned outward
    limb(listOf(Offset(73f, 57f), Offset(63f, 75f), Offset(56f, 94f), Offset(47f, 94f)), 8f, FigureNear)
    limb(listOf(Offset(87f, 57f), Offset(97f, 75f), Offset(104f, 94f), Offset(113f, 94f)), 8f, FigureNear)
    // Upright torso & head
    drawRoundRect(FigureNear, Offset(70f, 32f), Size(20f, 27f), CornerRadius(8f, 8f))
    drawCircle(FigureNear, radius = 7.5f, center = Offset(80f, 19f))
    // Arms hanging straight down holding single vertical dumbbell between thighs
    limb(listOf(Offset(72f, 37f), Offset(74f, 54f), Offset(78f, 65f)), 5.8f, FigureFar)
    limb(listOf(Offset(88f, 37f), Offset(86f, 54f), Offset(82f, 65f)), 5.8f, FigureFar)
    verticalDumbbell(Offset(80f, 72f))
}

private fun DrawScope.sumoSquatMovement() {
    floorLine()
    // Deep wide sumo squat with knees pressed outward over ankles
    limb(listOf(Offset(73f, 71f), Offset(54f, 71f), Offset(55f, 94f), Offset(46f, 94f)), 8f, FigureNear)
    limb(listOf(Offset(87f, 71f), Offset(106f, 71f), Offset(105f, 94f), Offset(114f, 94f)), 8f, FigureNear)
    // Upright lowered torso & head
    drawRoundRect(FigureNear, Offset(70f, 46f), Size(20f, 27f), CornerRadius(8f, 8f))
    drawCircle(FigureNear, radius = 7.5f, center = Offset(80f, 33f))
    // Straight arms lowering vertical dumbbell between knees
    limb(listOf(Offset(72f, 51f), Offset(75f, 66f), Offset(78f, 77f)), 5.8f, FigureFar)
    limb(listOf(Offset(88f, 51f), Offset(85f, 66f), Offset(82f, 77f)), 5.8f, FigureFar)
    verticalDumbbell(Offset(80f, 84f))
    // Double-headed vertical squat arrow in open space on the left
    arrow(start = Offset(30f, 40f), end = Offset(30f, 72f), doubleHeaded = true)
}

private fun DrawScope.sideLyingBase() {
    // Bottom arm supporting head on mat
    limb(listOf(Offset(46f, 84f), Offset(26f, 84f)), 5.5f, FigureFar)
    // Bottom leg resting flat on mat with muted ankle cuff
    limb(listOf(Offset(80f, 83f), Offset(128f, 84f), Offset(130f, 79f)), 7.5f, FigureFar)
    ankleCuff(Offset(122f, 84f), muted = true)
    // Side-lying torso & head
    limb(listOf(Offset(47f, 80f), Offset(79f, 80f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.2f, center = Offset(33f, 78f))
    // Top hand steadying on mat in front of chest
    limb(listOf(Offset(50f, 78f), Offset(62f, 83f), Offset(68f, 86f)), 5.5f, FigureFar)
}

private fun DrawScope.sideLyingLegLiftStart() {
    flatMat()
    sideLyingBase()
    // Top leg stacked straight above bottom leg with ankle cuff
    limb(listOf(Offset(79f, 78f), Offset(127f, 78f), Offset(129f, 72f)), 8f, FigureNear)
    ankleCuff(Offset(121f, 78f))
}

private fun DrawScope.sideLyingLegLiftMovement() {
    flatMat()
    sideLyingBase()
    // Top weighted leg lifted straight upward while hips stay stacked
    limb(listOf(Offset(79f, 78f), Offset(119f, 48f), Offset(116f, 43f)), 8f, FigureNear)
    ankleCuff(Offset(114f, 52f))
    // Upward lifting arrow in open space beside lifted ankle
    arrow(start = Offset(136f, 74f), end = Offset(136f, 46f))
}

private fun DrawScope.bicycleCrunchStart() {
    flatMat()
    // Far arm resting open behind head & far leg in 90-degree tabletop
    limb(listOf(Offset(53f, 77f), Offset(39f, 84f), Offset(32f, 75f)), 5.2f, FigureFar)
    limb(listOf(Offset(85f, 81f), Offset(87f, 56f), Offset(112f, 56f)), 7.5f, FigureFar)
    // Supine torso with shoulders lightly lifted & head
    limb(listOf(Offset(51f, 79f), Offset(82f, 82f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7f, center = Offset(38f, 70f))
    // Near leg in 90-degree tabletop & near bent arm with elbow open (clear of head)
    limb(listOf(Offset(80f, 82f), Offset(81f, 57f), Offset(106f, 57f)), 8f, FigureNear)
    limb(listOf(Offset(49f, 79f), Offset(57f, 64f), Offset(47f, 64f)), 5.8f, FigureNear)
}

private fun DrawScope.bicycleCrunchMovement() {
    flatMat()
    // Far arm staying open behind head & opposite FAR leg tucked in toward chest
    limb(listOf(Offset(56f, 66f), Offset(40f, 74f), Offset(34f, 63f)), 5.2f, FigureFar)
    limb(listOf(Offset(84f, 81f), Offset(78f, 56f), Offset(95f, 67f)), 7.5f, FigureFar)
    // Curled, rotated upper torso & lifted head
    limb(listOf(Offset(54f, 67f), Offset(82f, 82f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7f, center = Offset(42f, 57f))
    // NEAR leg extending straight low above mat & NEAR elbow driving across toward tucked FAR knee
    limb(listOf(Offset(80f, 82f), Offset(132f, 76f)), 8f, FigureNear)
    limb(listOf(Offset(52f, 68f), Offset(69f, 57f), Offset(52f, 54f)), 5.8f, FigureNear)
    // Converging opposite elbow-to-knee arrow and outward straight-leg extension arrow in open space
    arrow(start = Offset(58f, 40f), end = Offset(78f, 40f), doubleHeaded = true)
    arrow(start = Offset(112f, 62f), end = Offset(136f, 62f))
}
