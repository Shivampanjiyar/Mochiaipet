package com.mochi.pet

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class Mood { HAPPY, ANGRY, SLEEPY, EXCITED }

object CatState {
    var mood by mutableStateOf(Mood.HAPPY)
    var line by mutableStateOf("")
}

@Composable
fun CatView() {
    val mood = CatState.mood
    val t by rememberInfiniteTransition(label = "cat").animateFloat(
        0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "bounce"
    )
    val jump = when (mood) { Mood.EXCITED -> 10f; Mood.SLEEPY -> 1f; else -> 3f }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(60.dp), contentAlignment = Alignment.BottomCenter) {
            if (CatState.line.isNotEmpty()) Text(
                CatState.line, fontSize = 12.sp, color = Color.Black,
                modifier = Modifier.background(Color.White, RoundedCornerShape(12.dp)).padding(8.dp)
            )
        }
        Canvas(Modifier.size(150.dp).offset(y = (-t * jump).dp)) {
            val u = size.width / 100f
            fun p(x: Float, y: Float) = Offset(x * u, y * u)
            val dark = Color(0xFF5A3420)
            val orange = Color(0xFFF29B45)
            fun fur(x: Float, y: Float, r: Float) =
                Brush.radialGradient(listOf(Color(0xFFFFD59A), orange, Color(0xFFC96F28)), p(x, y), r * u)
            fun line(a: Offset, b: Offset) = drawLine(dark, a, b, 2.5f * u, StrokeCap.Round)
            fun arc(x: Float, y: Float, w: Float, h: Float, start: Float) = drawArc(
                dark, start, 180f, false, p(x, y), Size(w * u, h * u),
                style = Stroke(2.5f * u, cap = StrokeCap.Round)
            )

            drawOval(Color(0x33000000), p(22f, 92f), Size(56 * u, 7 * u))
            val tail = Path().apply {
                moveTo(70 * u, 82 * u)
                quadraticTo(98 * u, 82 * u, (88 + t * 8) * u, 52 * u)
            }
            drawPath(tail, orange, style = Stroke(9 * u, cap = StrokeCap.Round))
            drawOval(fur(42f, 66f, 40f), p(28f, 58f), Size(44 * u, 37 * u))
            listOf(-1f, 1f).forEach { s ->
                fun ear(dx: Float, y: Float, color: Color, k: Float) = drawPath(Path().apply {
                    val cx = 50 + s * dx
                    moveTo((cx - 11 * k) * u, 30 * u)
                    lineTo((cx + s * 6 * k) * u, y * u)
                    lineTo((cx + 11 * k) * u, 30 * u)
                    close()
                }, color)
                ear(23f, 3f, orange, 1f)
                ear(23f, 11f, Color(0xFFFFA9B8), 0.55f)
            }
            drawCircle(fur(40f, 30f, 46f), 32 * u, p(50f, 44f))
            listOf(37f, 63f).forEach { x ->
                when (mood) {
                    Mood.SLEEPY -> arc(x - 6, 37f, 12f, 8f, 0f)
                    Mood.HAPPY -> arc(x - 6, 39f, 12f, 10f, 180f)
                    else -> {
                        val r = if (mood == Mood.EXCITED) 7.5f else 5f
                        drawCircle(dark, r * u, p(x, 43f))
                        drawCircle(Color.White, r * 0.38f * u, p(x - 2, 41f))
                    }
                }
                drawCircle(Color(0x66FF6F91), 5 * u, p(if (x < 50) x - 6 else x + 6, 55f))
            }
            if (mood == Mood.ANGRY) {
                line(p(29f, 32f), p(44f, 38f))
                line(p(71f, 32f), p(56f, 38f))
            }
            drawCircle(Color(0xFFE5647C), 2.8f * u, p(50f, 52f))
            when (mood) {
                Mood.ANGRY -> arc(43f, 59f, 14f, 9f, 180f)
                Mood.EXCITED -> drawArc(Color(0xFFB83B57), 0f, 180f, true, p(42f, 52f), Size(16 * u, 16 * u))
                else -> { arc(42f, 52f, 8f, 8f, 0f); arc(50f, 52f, 8f, 8f, 0f) }
            }
            listOf(-1f, 1f).forEach { s ->
                line(p(50 + s * 22, 53f), p(50 + s * 38, 50f))
                line(p(50 + s * 22, 58f), p(50 + s * 36, 61f))
            }
            drawOval(Color(0xFFFFE3BD), p(33f, 85f), Size(13 * u, 10 * u))
            drawOval(Color(0xFFFFE3BD), p(54f, 85f), Size(13 * u, 10 * u))
        }
    }
}
