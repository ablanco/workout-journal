package com.ablanco.workoutjournal

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val SquatTint = Color(0xFFE6F4CE)
internal val PressTint = Color(0xFFDCEFEA)
internal val BridgeTint = Color(0xFFFFEDDB)
internal val HandleTint = Color(0xFFE2F1E8)
internal val ExpanderTint = Color(0xFFFFF0D9)
internal val RowTint = Color(0xFFE5F2DF)
internal val DeadliftTint = Color(0xFFEDF2D6)
internal val AnkleTint = Color(0xFFE1EEF4)
internal val CoreTint = Color(0xFFFCEBDF)

enum class EquipmentArt(val tint: Color) {
    Dumbbell(SquatTint),
    Pair(PressTint),
    Mat(BridgeTint),
    PushUpHandles(HandleTint),
    ExpanderBand(ExpanderTint),
    AnkleWeights(AnkleTint),
}

enum class RoutineArt {
    FullBody,
    UpperBody,
    LowerBody,
}

internal val MatTop = Color(0xFFFFCF85)
internal val MatMid = Color(0xFFFBA151)
internal val MatShadow = Color(0xFFA64722)
private val MatCream = Color(0xFFFFE9C2)
private val MatHighlight = Color(0xFFFFF4DC)
internal val PlateLight = Color(0xFFD5FA83)
internal val PlateMid = Color(0xFF93CA54)
internal val PlateDark = Color(0xFF508439)
internal val PlateOutline = Color(0xFF0D302A)
internal val SteelLight = Color(0xFFDCEAE1)
internal val SteelDark = Color(0xFF8DAFA3)
internal val HandleGripLight = Color(0xFF477265)
internal val HandleGripDark = Color(0xFF163E34)
internal val BandLight = Color(0xFFFFC178)
internal val BandMid = Color(0xFFEC7A34)
internal val BandDark = Color(0xFFB34818)
internal val CuffLight = Color(0xFF8CC7D4)
internal val CuffMid = Color(0xFF4F93A6)
internal val CuffDark = Color(0xFF285E6E)

fun equipmentArt(exercise: Exercise): EquipmentArt =
    exercise.guide()?.art?.equipment ?: equipmentArtFromLabel(exercise.equipment)

private fun equipmentArtFromLabel(equipment: String): EquipmentArt {
    val normalized = equipment.trim().lowercase(Locale.ROOT)
    return when {
        "push-up" in normalized || "handle" in normalized -> EquipmentArt.PushUpHandles
        "expander" in normalized || "band" in normalized -> EquipmentArt.ExpanderBand
        "ankle" in normalized -> EquipmentArt.AnkleWeights
        "dumbbells" in normalized -> EquipmentArt.Pair
        "dumbbell" in normalized -> EquipmentArt.Dumbbell
        else -> EquipmentArt.Mat
    }
}

fun routineArt(routine: Routine): RoutineArt = when (routine.id) {
    fullBody.id, fullBodyStability.id -> RoutineArt.FullBody
    upperBody.id, upperBodyShoulders.id -> RoutineArt.UpperBody
    lowerBodyCore.id, lowerBodyGlutesCore.id -> RoutineArt.LowerBody
    else -> RoutineArt.FullBody
}

@Composable
private fun EquipmentCanvas(modifier: Modifier, content: DrawScope.() -> Unit) {
    Canvas(modifier) {
        translate(size.width / 2, size.height / 2) {
            scale(size.minDimension / 120, pivot = Offset.Zero) {
                content()
            }
        }
    }
}

@Composable
fun EquipmentIllustration(kind: EquipmentArt, modifier: Modifier) {
    EquipmentCanvas(modifier) {
        when (kind) {
            EquipmentArt.Dumbbell -> rotate(-35f, Offset.Zero) { dumbbell() }
            EquipmentArt.Pair -> rotate(-30f, Offset.Zero) {
                translate(0f, -22f) { dumbbell() }
                translate(0f, 22f) { dumbbell() }
            }
            EquipmentArt.Mat -> rotate(-30f, Offset.Zero) { mat() }
            EquipmentArt.PushUpHandles -> {
                rotate(-16f, Offset.Zero) {
                    translate(-14f, -18f) {
                        scale(0.86f, 0.86f, Offset.Zero) { pushUpHandle() }
                    }
                    translate(12f, 20f) {
                        scale(0.86f, 0.86f, Offset.Zero) { pushUpHandle() }
                    }
                }
            }
            EquipmentArt.ExpanderBand -> rotate(-24f, Offset.Zero) { expanderBand() }
            EquipmentArt.AnkleWeights -> {
                rotate(-14f, Offset.Zero) {
                    translate(-12f, -18f) {
                        scale(0.88f, 0.88f, Offset.Zero) { ankleWeight() }
                    }
                    translate(14f, 18f) {
                        scale(0.88f, 0.88f, Offset.Zero) { ankleWeight() }
                    }
                }
            }
        }
    }
}

@Composable
fun RoutineIllustration(kind: RoutineArt, modifier: Modifier) {
    EquipmentCanvas(modifier) {
        when (kind) {
            RoutineArt.FullBody -> {
                rotate(32f, Offset.Zero) {
                    translate(0f, -23f) { mat() }
                }
                rotate(-32f, Offset.Zero) {
                    translate(-12f, 4f) { dumbbell() }
                    translate(5f, 43f) { dumbbell() }
                }
            }
            RoutineArt.UpperBody -> {
                rotate(-26f, Offset.Zero) {
                    translate(4f, -25f) {
                        scale(0.88f, 0.88f, Offset.Zero) { expanderBand() }
                    }
                }
                rotate(12f, Offset.Zero) {
                    translate(-16f, 20f) {
                        scale(0.82f, 0.82f, Offset.Zero) { pushUpHandle() }
                    }
                }
                rotate(-14f, Offset.Zero) {
                    translate(22f, 28f) {
                        scale(0.82f, 0.82f, Offset.Zero) { pushUpHandle() }
                    }
                }
            }
            RoutineArt.LowerBody -> {
                rotate(28f, Offset.Zero) {
                    translate(0f, -28f) {
                        scale(0.86f, 0.86f, Offset.Zero) { mat() }
                    }
                }
                rotate(-26f, Offset.Zero) {
                    translate(-16f, 20f) {
                        scale(0.86f, 0.86f, Offset.Zero) { dumbbell() }
                    }
                }
                rotate(16f, Offset.Zero) {
                    translate(22f, 24f) {
                        scale(0.85f, 0.85f, Offset.Zero) { ankleWeight() }
                    }
                }
            }
        }
    }
}

private fun DrawScope.mat() {
    val leftX = -34f
    val rightX = 32f
    val radiusY = 17.5f
    val capRadiusX = 11.5f

    fun cylinderPath(pad: Float): Path {
        val ry = radiusY + pad
        val rx = capRadiusX + pad
        return Path().apply {
            moveTo(leftX, -ry)
            lineTo(rightX, -ry)
            arcTo(Rect(rightX - rx, -ry, rightX + rx, ry), -90f, 180f, false)
            lineTo(leftX, ry)
            arcTo(Rect(leftX - rx, -ry, leftX + rx, ry), 90f, 180f, false)
            close()
        }
    }

    // Crisp outer silhouette and main rolled body
    drawPath(cylinderPath(2.8f), PlateOutline)
    drawPath(
        cylinderPath(0f),
        Brush.verticalGradient(listOf(MatTop, MatMid, MatShadow), -radiusY, radiusY),
    )

    // Top ridge specular highlight
    drawLine(
        MatHighlight,
        Offset(-34f, -10.5f),
        Offset(20f, -10.5f),
        strokeWidth = 2.8f,
        cap = StrokeCap.Round,
    )

    // Two curved dark-pine carrying strap bands
    for (strapX in listOf(-20f, 7f)) {
        val halfWidth = 3.5f
        val bulge = 4.4f
        val band = Path().apply {
            moveTo(strapX - halfWidth, -radiusY - 1f)
            quadraticTo(strapX - halfWidth + bulge, 0f, strapX - halfWidth, radiusY + 1f)
            lineTo(strapX + halfWidth, radiusY + 1f)
            quadraticTo(strapX + halfWidth + bulge, 0f, strapX + halfWidth, -radiusY - 1f)
            close()
        }
        drawPath(band, PlateOutline)

        val sheen = Path().apply {
            moveTo(strapX - 0.8f, -radiusY + 2f)
            quadraticTo(strapX - 0.8f + bulge, 0f, strapX - 0.8f, radiusY - 2f)
        }
        drawPath(sheen, HandleGripLight, style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    }

    // Connecting carry strap between the two bands
    drawLine(PlateOutline, Offset(-18f, -3f), Offset(9f, -3f), strokeWidth = 6.2f, cap = StrokeCap.Round)
    drawLine(HandleGripLight, Offset(-17f, -3f), Offset(8f, -3f), strokeWidth = 2.4f, cap = StrokeCap.Round)

    // Rolled foam spiral end face
    val endTopLeft = Offset(rightX - capRadiusX, -radiusY)
    val endSize = Size(capRadiusX * 2f, radiusY * 2f)
    drawOval(
        Brush.verticalGradient(listOf(MatCream, MatTop), -radiusY, radiusY),
        topLeft = endTopLeft,
        size = endSize,
    )
    drawOval(
        PlateOutline,
        topLeft = endTopLeft,
        size = endSize,
        style = Stroke(width = 2.8f),
    )

    val spiral = Path().apply {
        val steps = 56
        val startAngle = PI * 0.52
        val endAngle = startAngle - 1.45 * 2.0 * PI
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val angle = startAngle + (endAngle - startAngle) * t
            val r = 0.96f * (1f - 0.84f * t)
            val x = rightX + cos(angle).toFloat() * capRadiusX * r
            val y = sin(angle).toFloat() * radiusY * r
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
    drawPath(
        spiral,
        PlateOutline,
        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawOval(
        PlateOutline,
        topLeft = Offset(rightX - 2f, -2.8f),
        size = Size(4f, 5.6f),
    )
}

private fun DrawScope.dumbbell() {
    val steel = Brush.verticalGradient(
        listOf(SteelLight, Color.White, SteelDark), -5f, 5f,
    )
    drawRoundRect(steel, Offset(-48f, -5f), Size(96f, 10f), CornerRadius(2f))
    for (side in listOf(-1f, 1f)) {
        scale(side, 1f, Offset.Zero) {
            for ((x, height) in listOf(17f to 39f, 31f to 30f)) {
                val half = height / 2
                drawRoundRect(PlateOutline, Offset(x, -half), Size(15f, height), CornerRadius(4f))
                drawRoundRect(
                    Brush.verticalGradient(
                        listOf(PlateLight, PlateMid, PlateDark),
                        -half, half,
                    ),
                    Offset(x, -half), Size(12f, height), CornerRadius(3.5f),
                )
                drawLine(Color(0xFFF3FFD1), Offset(x + 2f, -half + 6), Offset(x + 10f, -half + 6), 2f)
            }
        }
    }
}

private fun DrawScope.pushUpHandle() {
    // Non-slip base pads
    drawRoundRect(PlateOutline, Offset(-40f, 12f), Size(22f, 10f), CornerRadius(5f))
    drawRoundRect(PlateOutline, Offset(18f, 12f), Size(22f, 10f), CornerRadius(5f))
    // Curved steel tubular frame
    val frame = Path().apply {
        moveTo(-29f, 14f)
        lineTo(-24f, -12f)
        lineTo(24f, -12f)
        lineTo(29f, 14f)
    }
    drawPath(frame, PlateOutline, style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(
        frame,
        Brush.verticalGradient(listOf(SteelLight, Color.White, SteelDark), -16f, 14f),
        style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    // Cushioned lime/green ergonomic foam grip
    drawRoundRect(PlateOutline, Offset(-22f, -20f), Size(44f, 16f), CornerRadius(8f))
    drawRoundRect(
        Brush.verticalGradient(listOf(PlateLight, PlateMid, PlateDark), -18f, -6f),
        Offset(-20f, -18f), Size(40f, 12f), CornerRadius(6f),
    )
    drawLine(Color(0xFFF3FFD1), Offset(-14f, -14f), Offset(14f, -14f), 2f, cap = StrokeCap.Round)
}

private fun DrawScope.expanderBand() {
    // Three parallel elastic resistance cords
    for (dy in listOf(-10f, 0f, 10f)) {
        val cord = Path().apply {
            moveTo(-34f, dy)
            quadraticTo(0f, dy - 7f, 34f, dy)
        }
        drawPath(cord, BandDark, style = Stroke(width = 6.5f, cap = StrokeCap.Round))
        drawPath(
            cord,
            Brush.verticalGradient(listOf(BandLight, BandMid, BandDark), dy - 6f, dy + 4f),
            style = Stroke(width = 4.2f, cap = StrokeCap.Round),
        )
    }
    // Left and right ergonomic handles
    for (side in listOf(-1f, 1f)) {
        scale(side, 1f, Offset.Zero) {
            drawRoundRect(PlateOutline, Offset(28f, -22f), Size(20f, 44f), CornerRadius(9f))
            drawRoundRect(
                Brush.verticalGradient(listOf(HandleGripLight, HandleGripDark), -20f, 20f),
                Offset(30f, -20f), Size(16f, 40f), CornerRadius(7f),
            )
            drawRoundRect(SteelLight, Offset(35f, -12f), Size(6f, 24f), CornerRadius(3f))
        }
    }
}

private fun DrawScope.ankleWeight() {
    // Contoured padded cuff body
    drawRoundRect(PlateOutline, Offset(-42f, -18f), Size(84f, 36f), CornerRadius(12f))
    drawRoundRect(
        Brush.verticalGradient(listOf(CuffLight, CuffMid, CuffDark), -16f, 16f),
        Offset(-40f, -16f), Size(80f, 32f), CornerRadius(10f),
    )
    // Stitched weight compartments
    for (x in listOf(-18f, 0f, 18f)) {
        drawLine(CuffDark.copy(alpha = 0.6f), Offset(x, -15f), Offset(x, 15f), 2.2f)
    }
    // Velcro fastening strap & metallic D-ring
    drawRoundRect(PlateOutline, Offset(-24f, -6f), Size(48f, 12f), CornerRadius(5f))
    drawRoundRect(
        Brush.verticalGradient(listOf(PlateLight, PlateMid), -4f, 4f),
        Offset(-22f, -4f), Size(38f, 8f), CornerRadius(4f),
    )
    drawRoundRect(
        SteelLight,
        Offset(16f, -5f), Size(8f, 10f), CornerRadius(2.5f),
        style = Stroke(width = 2.4f),
    )
}
