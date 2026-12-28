package com.pulsefit.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Skin = Color(0xFF4A4C57)

/** A dumbbell that moves up and down like a rep. */
@Composable
fun Dumbbell(modifier: Modifier = Modifier) {
    val move by rememberInfiniteTransition(label = "rep").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y")
    Canvas(modifier) {
        val h = size.height
        val y = h * (0.7f - 0.4f * move)
        val cx = size.width / 2
        val half = h * 0.55f
        drawCircle(Lime.copy(alpha = 0.08f + 0.1f * move), h * 0.48f, Offset(cx, h / 2))
        drawLine(Color.LightGray, Offset(cx - half, y), Offset(cx + half, y), h * 0.07f, StrokeCap.Round)
        listOf(-half to 0.36f, -half + h * 0.12f to 0.26f, half to 0.36f, half - h * 0.12f to 0.26f).forEach { (dx, tall) ->
            drawRoundRect(Lime, Offset(cx + dx - h * 0.05f, y - h * tall / 2), Size(h * 0.1f, h * tall), CornerRadius(h * 0.04f))
        }
    }
}

/** Front and back body, drawn on a 100 x 210 grid. Worked muscles glow. */
@Composable
fun BodyMap(worked: Set<String>) {
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        0.65f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "a")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf(true, false).forEach { front ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(140.dp, 294.dp).semantics {
                    contentDescription = (if (front) "Front" else "Back") + " muscles worked: " + worked.joinToString()
                }) { body(front, worked, lerp(Skin, Lime, glow)) }
                Text(if (front) "Front" else "Back", fontSize = 12.sp)
            }
        }
    }
}

private fun DrawScope.body(front: Boolean, worked: Set<String>, on: Color) {
    val u = size.width / 100f
    fun part(x: Float, y: Float, w: Float, h: Float, muscle: String? = null) =
        drawRoundRect(if (muscle != null && muscle in worked) on else Skin,
            Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(minOf(w, h) * u / 2))
    fun pair(x: Float, y: Float, w: Float, h: Float, muscle: String? = null) {
        part(x, y, w, h, muscle)
        part(100 - x - w, y, w, h, muscle)
    }
    drawCircle(Skin, 11 * u, Offset(50 * u, 13 * u))
    part(45f, 22f, 10f, 10f)
    pair(19f, 32f, 17f, 17f, "Shoulders")
    if (front) {
        pair(32f, 33f, 17.5f, 21f, "Chest")
        repeat(3) { pair(39f, 56f + it * 11, 10.5f, 10f, "Abs") }
        pair(16f, 50f, 13f, 28f, "Biceps")
    } else {
        pair(33f, 32f, 16.5f, 32f, "Back")
        pair(38f, 65f, 11.5f, 22f, "Back")
        pair(16f, 50f, 13f, 28f, "Triceps")
    }
    pair(11f, 79f, 11f, 30f)
    pair(9f, 109f, 9f, 11f)
    pair(34f, 90f, 15.5f, 22f, if (front) null else "Legs")
    pair(33f, 110f, 15f, 42f, "Legs")
    pair(35f, 154f, 12f, 40f, "Legs")
    pair(33f, 194f, 15f, 9f)
}
