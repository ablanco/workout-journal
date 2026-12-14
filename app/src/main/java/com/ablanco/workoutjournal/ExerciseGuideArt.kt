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

internal val SquatTint = Color(0xFFE6F4CE)
internal val PressTint = Color(0xFFDCEFEA)
internal val BridgeTint = Color(0xFFFFEDDB)
internal val HandleTint = Color(0xFFE2F1E8)
internal val ExpanderTint = Color(0xFFFFF0D9)
internal val RowTint = Color(0xFFE5F2DF)
internal val DeadliftTint = Color(0xFFEDF2D6)
internal val AnkleTint = Color(0xFFE1EEF4)
internal val CoreTint = Color(0xFFFCEBDF)

fun guideIllustrationTint(art: ExerciseArt): Color = when (art) {
    ExerciseArt.GobletSquat -> SquatTint
    ExerciseArt.DumbbellFloorPress -> PressTint
    ExerciseArt.GluteBridge -> BridgeTint
    ExerciseArt.HandlePushUp -> HandleTint
    ExerciseArt.ChestExpanderPullApart -> ExpanderTint
    ExerciseArt.BentOverDumbbellRow -> RowTint
    ExerciseArt.DumbbellRomanianDeadlift -> DeadliftTint
    ExerciseArt.AnkleWeightDonkeyKick -> AnkleTint
    ExerciseArt.DeadBug -> CoreTint
}

fun equipmentTint(equipment: EquipmentArt): Color = when (equipment) {
    EquipmentArt.Dumbbell -> SquatTint
    EquipmentArt.Pair -> PressTint
    EquipmentArt.Mat -> BridgeTint
    EquipmentArt.PushUpHandles -> HandleTint
    EquipmentArt.ExpanderBand -> ExpanderTint
    EquipmentArt.AnkleWeights -> AnkleTint
    EquipmentArt.All, EquipmentArt.UpperBody, EquipmentArt.LowerBody -> SquatTint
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
    drawCircle(FigureNear, radius = 7.5f, center = Offset(34f, 79f))
    // Near upright arm & near tabletop leg
    limb(listOf(Offset(47f, 82f), Offset(47f, 47f)), 6f, FigureNear)
    limb(listOf(Offset(80f, 82f), Offset(80f, 57f), Offset(106f, 57f)), 8f, FigureNear)
}

private fun DrawScope.deadBugMovement() {
    flatMat()
    // Stationary arm vertical & stationary leg in 90-degree tabletop
    limb(listOf(Offset(52f, 81f), Offset(54f, 48f)), 5.5f, FigureFar)
    limb(listOf(Offset(84f, 81f), Offset(85f, 56f), Offset(109f, 56f)), 7.5f, FigureFar)
    // Supine torso & head
    limb(listOf(Offset(48f, 82f), Offset(82f, 82f)), 11.5f, FigureNear)
    drawCircle(FigureNear, radius = 7.5f, center = Offset(34f, 79f))
    // Opposite extending arm overhead & opposite extending leg low above mat
    limb(listOf(Offset(47f, 82f), Offset(20f, 62f)), 6f, FigureNear)
    limb(listOf(Offset(80f, 82f), Offset(133f, 78f)), 8f, FigureNear)
    // Opposing outward motion arrows in clear open space
    arrow(start = Offset(40f, 50f), end = Offset(18f, 50f))
    arrow(start = Offset(114f, 68f), end = Offset(136f, 68f))
}
