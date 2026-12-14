package com.ablanco.workoutjournal

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

enum class EquipmentArt { Dumbbell, Pair, Mat, All }

internal val MatTop = Color(0xFFFFCF85)
internal val MatMid = Color(0xFFFBA151)
internal val MatShadow = Color(0xFFA64722)
internal val PlateLight = Color(0xFFD5FA83)
internal val PlateMid = Color(0xFF93CA54)
internal val PlateDark = Color(0xFF508439)
internal val PlateOutline = Color(0xFF0D302A)
internal val SteelLight = Color(0xFFDCEAE1)
internal val SteelDark = Color(0xFF8DAFA3)

@Composable
fun EquipmentIllustration(kind: EquipmentArt, modifier: Modifier) {
    Canvas(modifier) {
        translate(size.width / 2, size.height / 2) {
            scale(size.minDimension / 120, pivot = Offset.Zero) {
                when (kind) {
                    EquipmentArt.All -> {
                        rotate(32f, Offset.Zero) {
                            translate(0f, -23f) { mat() }
                        }
                        rotate(-32f, Offset.Zero) {
                            translate(-12f, 4f) { dumbbell() }
                            translate(5f, 43f) { dumbbell() }
                        }
                    }
                    EquipmentArt.Dumbbell -> rotate(-35f, Offset.Zero) { dumbbell() }
                    EquipmentArt.Pair -> rotate(-30f, Offset.Zero) {
                        translate(0f, -22f) { dumbbell() }
                        translate(0f, 22f) { dumbbell() }
                    }
                    EquipmentArt.Mat -> rotate(-30f, Offset.Zero) { mat() }
                }
            }
        }
    }
}

private fun DrawScope.mat() {
    drawRoundRect(
        Brush.verticalGradient(listOf(MatTop, MatMid, MatShadow), -20f, 20f),
        Offset(-49f, -20f), Size(90f, 40f), CornerRadius(10f),
    )
    for (x in listOf(-30f, -24f, 15f, 21f)) {
        drawLine(MatShadow.copy(alpha = 0.45f), Offset(x, -20f), Offset(x, 20f), 2f)
    }
    drawOval(MatShadow, Offset(28f, -20f), Size(24f, 40f))
    for (r in listOf(11f, 6f)) {
        drawOval(MatMid, Offset(40f - r, -1.65f * r), Size(2 * r, 3.3f * r), style = Stroke(2.5f))
    }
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
