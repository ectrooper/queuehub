package com.ljcf.queuehub.wear.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Loader tipo montaña rusa (RollerCoasterLoader) calcado al de la app principal.
 */
@Composable
fun RollerCoasterLoader(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFFFD54F)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "RollerCoasterTransition")
    val animProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RollerCoasterProgress"
    )

    val delays = listOf(0f, 75f / 2000f, 150f / 2000f)

    Canvas(
        modifier = modifier.aspectRatio(2f)
    ) {
        val width = size.width
        val height = size.height

        val strokeWidth = 2.5.dp.toPx()
        val particleRadius = 3.5.dp.toPx()

        val baselineY = height - strokeWidth / 2f
        val baselineTopY = height - strokeWidth

        val loopRadius = (height - strokeWidth) / 2f
        val loopCenterX = width / 2f

        val particleYOnBaseline = baselineTopY - particleRadius
        val particleLoopRadius = loopRadius - particleRadius

        // 1. Vía
        drawLine(
            color = color,
            start = Offset(0f, baselineY),
            end = Offset(width, baselineY),
            strokeWidth = strokeWidth
        )

        drawCircle(
            color = color,
            radius = loopRadius,
            center = Offset(loopCenterX, loopRadius),
            style = Stroke(width = strokeWidth)
        )

        // 2. Partículas
        for (delay in delays) {
            val rawP = animProgress - delay
            val p = if (rawP < 0f) rawP + 1f else rawP

            val particleOffset: Offset = when {
                p < 0.1f -> {
                    val p1 = p / 0.1f
                    val startX = -particleRadius
                    val currentX = startX + (loopCenterX - startX) * p1
                    Offset(currentX, particleYOnBaseline)
                }
                p < 0.6f -> {
                    val p2 = (p - 0.1f) / 0.5f
                    val angle = (Math.PI / 2.0) - (2.0 * Math.PI * p2)
                    val currentX = loopCenterX + particleLoopRadius * cos(angle).toFloat()
                    val currentY = loopRadius + particleLoopRadius * sin(angle).toFloat()
                    Offset(currentX, currentY)
                }
                else -> {
                    val p3 = ((p - 0.6f) / 0.1f).coerceIn(0f, 1f)
                    val endX = width + particleRadius
                    val currentX = loopCenterX + (endX - loopCenterX) * p3
                    Offset(currentX, particleYOnBaseline)
                }
            }

            val alpha = when {
                p < 0.65f -> 1f
                p < 0.70f -> 1f - ((p - 0.65f) / 0.05f)
                else -> 0f
            }

            if (alpha > 0f) {
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = particleRadius,
                    center = particleOffset
                )
            }
        }
    }
}
