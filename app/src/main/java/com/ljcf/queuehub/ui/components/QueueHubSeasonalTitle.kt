package com.ljcf.queuehub.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ljcf.queuehub.ui.theme.Outfit
import java.util.Calendar
import java.util.Date
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Temporadas festivas para el logotipo "QUEUE Hub" basadas en el reloj y calendario local del dispositivo.
 *
 * - Navidad: 15 al 30 de diciembre (incluidos).
 * - Fin e Inicio de Año: 31 de diciembre, 1 y 2 de enero (incluidos).
 * - Reyes Magos: 3 al 7 de enero (incluidos).
 */
enum class SeasonalLogoTheme {
    DEFAULT,
    CHRISTMAS,
    NEW_YEAR,
    THREE_KINGS;

    companion object {
        fun fromDate(date: Date = Date()): SeasonalLogoTheme {
            val cal = Calendar.getInstance().apply { time = date }
            val month = cal.get(Calendar.MONTH)
            val day = cal.get(Calendar.DAY_OF_MONTH)
            return when {
                month == Calendar.DECEMBER && day in 15..30 -> CHRISTMAS
                (month == Calendar.DECEMBER && day == 31) ||
                    (month == Calendar.JANUARY && day in 1..2) -> NEW_YEAR
                month == Calendar.JANUARY && day in 3..7 -> THREE_KINGS
                else -> DEFAULT
            }
        }

        fun current(): SeasonalLogoTheme = fromDate(Date())
    }
}

private class SeasonalTextLayoutHolder {
    var layoutResult: TextLayoutResult? = null
}

private data class SnowFlakeSpec(
    val baseXFraction: Float,
    val baseYFraction: Float,
    val radiusDp: Float,
    val alpha: Float,
    val isCrystal: Boolean,
    val speedCycles: Int,
    val swayAmplitudeDp: Float,
    val swayCycles: Int,
    val phaseOffset: Float
)

private val CHRISTMAS_SNOW_FLAKES = listOf(
    SnowFlakeSpec(0.03f, 0.08f, 1.8f, 0.70f, false, 2, 3.0f, 2, 0.1f),
    SnowFlakeSpec(0.11f, 0.42f, 3.0f, 0.85f, true, 1, 4.5f, 2, 1.2f),
    SnowFlakeSpec(0.19f, 0.14f, 1.4f, 0.55f, false, 3, 2.5f, 3, 2.4f),
    SnowFlakeSpec(0.27f, 0.78f, 2.0f, 0.65f, false, 2, 3.5f, 2, 3.1f),
    SnowFlakeSpec(0.35f, 0.05f, 2.8f, 0.80f, true, 1, 5.0f, 2, 0.7f),
    SnowFlakeSpec(0.44f, 0.55f, 1.5f, 0.55f, false, 3, 2.8f, 3, 4.2f),
    SnowFlakeSpec(0.52f, 0.22f, 2.2f, 0.75f, false, 2, 3.2f, 2, 1.9f),
    SnowFlakeSpec(0.60f, 0.86f, 2.7f, 0.70f, true, 1, 4.0f, 2, 5.1f),
    SnowFlakeSpec(0.68f, 0.12f, 1.6f, 0.60f, false, 3, 2.2f, 3, 2.8f),
    SnowFlakeSpec(0.76f, 0.48f, 2.0f, 0.65f, false, 2, 3.8f, 2, 0.4f),
    SnowFlakeSpec(0.84f, 0.06f, 3.1f, 0.85f, true, 1, 4.2f, 2, 3.9f),
    SnowFlakeSpec(0.92f, 0.68f, 1.7f, 0.60f, false, 2, 3.0f, 2, 5.5f),
    SnowFlakeSpec(1.02f, 0.28f, 2.4f, 0.75f, true, 1, 3.6f, 2, 1.6f),
    SnowFlakeSpec(1.08f, 0.72f, 1.5f, 0.55f, false, 3, 2.4f, 3, 4.7f),
    SnowFlakeSpec(0.07f, 0.84f, 1.4f, 0.45f, false, 2, 2.6f, 2, 2.1f),
    SnowFlakeSpec(0.49f, 0.90f, 1.6f, 0.50f, false, 2, 2.9f, 2, 3.6f)
)

private data class FireworkSpec(
    val xFraction: Float,
    val yFraction: Float,
    val maxRadiusDp: Float,
    val staticProgress: Float,
    val phaseOffset: Float,
    val primaryColor: Color,
    val secondaryColor: Color,
    val rayCount: Int
)

private val NEW_YEAR_FIREWORKS = listOf(
    FireworkSpec(0.12f, 0.10f, 22f, 0.58f, 0.00f, Color(0xFFFF6B9D), Color(0xFFFFD54F), 12),
    FireworkSpec(0.54f, 0.05f, 26f, 0.72f, 0.25f, Color(0xFF40E0D0), Color(0xFFFFFFFF), 14),
    FireworkSpec(0.84f, 0.68f, 18f, 0.42f, 0.52f, Color(0xFFFFD54F), Color(0xFFFF8A65), 10),
    FireworkSpec(1.16f, 0.18f, 20f, 0.65f, 0.76f, Color(0xFFB388FF), Color(0xFFFFF59D), 12)
)

/**
 * Título "QUEUE Hub" con decoración y animación estacional automática según la fecha del dispositivo.
 */
@Composable
fun QueueHubSeasonalTitle(
    modifier: Modifier = Modifier,
    text: String = "QUEUE Hub",
    color: Color = Color(0xFFFFD54F),
    fontSize: TextUnit = 24.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    letterSpacing: TextUnit = 1.sp,
    currentDate: Date = remember { Date() },
    overrideTheme: SeasonalLogoTheme? = null
) {
    val activeTheme = overrideTheme ?: remember(currentDate) {
        SeasonalLogoTheme.fromDate(currentDate)
    }

    if (activeTheme == SeasonalLogoTheme.DEFAULT) {
        Text(
            text = text,
            color = color,
            fontFamily = Outfit,
            fontWeight = fontWeight,
            fontSize = fontSize,
            letterSpacing = letterSpacing,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val animationsEnabled = remember(context, isInspection) {
        !isInspection && runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }

    val animPhase: Float = if (animationsEnabled) {
        val durationMs = when (activeTheme) {
            SeasonalLogoTheme.CHRISTMAS -> 14_000
            SeasonalLogoTheme.NEW_YEAR -> 6_000
            SeasonalLogoTheme.THREE_KINGS -> 12_000
        }
        val transition = rememberInfiniteTransition(label = "seasonalLogoTransition")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "seasonalLogoPhase"
        )
        phase
    } else {
        -1f // Modo estático (preview o animaciones del sistema desactivadas)
    }

    val layoutHolder = remember { SeasonalTextLayoutHolder() }
    val scaleFactor = fontSize.value / 24f

    Box(
        modifier = modifier.drawWithContent {
            val layout = layoutHolder.layoutResult

            // Capa trasera (detrás de las letras)
            when (activeTheme) {
                SeasonalLogoTheme.NEW_YEAR -> {
                    drawNewYearFireworks(
                        width = size.width,
                        height = size.height,
                        phase = animPhase,
                        scaleFactor = scaleFactor
                    )
                    if (layout != null && text.isNotEmpty()) {
                        val lastBounds = layout.getBoundingBox(text.lastIndex)
                        drawChampagneFlute(
                            anchorX = lastBounds.left + lastBounds.width * 0.72f,
                            anchorY = lastBounds.top + lastBounds.height * 0.50f,
                            glassHeight = lastBounds.height * 1.28f,
                            phase = animPhase
                        )
                    }
                }
                SeasonalLogoTheme.THREE_KINGS -> {
                    drawStarOfEastHeadingLeft(
                        width = size.width,
                        height = size.height,
                        phase = animPhase,
                        scaleFactor = scaleFactor
                    )
                }
                else -> Unit
            }

            // Texto principal (con sombras de camellos dentro de las letras en Reyes Magos)
            drawContent()

            // Capa delantera (sobre el texto)
            if (layout != null && text.isNotEmpty()) {
                val lastBounds = layout.getBoundingBox(text.lastIndex)
                when (activeTheme) {
                    SeasonalLogoTheme.CHRISTMAS -> {
                        if (text.length >= 7) {
                            drawLetterSnowCap(layout.getBoundingBox(0), 0.14f, 0.80f)
                            drawLetterSnowCap(layout.getBoundingBox(2), 0.10f, 0.82f)
                            drawLetterSnowCap(layout.getBoundingBox(4), 0.10f, 0.82f)
                            drawLetterSnowCap(layout.getBoundingBox(6), 0.08f, 0.36f)
                            drawLetterSnowCap(layout.getBoundingBox(6), 0.62f, 0.90f)
                        }
                        drawSantaHatRight(
                            anchorX = lastBounds.left + lastBounds.width * 0.24f,
                            anchorY = lastBounds.top + lastBounds.height * 0.24f,
                            hatWidth = lastBounds.width * 1.25f
                        )
                        drawFallingSnow(
                            areaLeft = -8.dp.toPx() * scaleFactor,
                            areaTop = -14.dp.toPx() * scaleFactor,
                            areaWidth = size.width + 20.dp.toPx() * scaleFactor,
                            areaHeight = size.height + 20.dp.toPx() * scaleFactor,
                            phase = animPhase,
                            scaleFactor = scaleFactor
                        )
                    }
                    SeasonalLogoTheme.THREE_KINGS -> {
                        drawRoyalCrown(
                            anchorX = lastBounds.left + lastBounds.width * 0.25f,
                            anchorY = lastBounds.top + lastBounds.height * 0.24f,
                            crownWidth = lastBounds.width * 1.18f
                        )
                    }
                    else -> Unit
                }
            }
        }
    ) {
        if (activeTheme == SeasonalLogoTheme.THREE_KINGS) {
            // Sombra oscura sutil para separar el nombre y los camellos de la estela trasera
            Text(
                text = text,
                color = Color.Transparent,
                fontFamily = Outfit,
                fontWeight = fontWeight,
                fontSize = fontSize,
                letterSpacing = letterSpacing,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color(0xFF140A1E).copy(alpha = 0.85f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 8f
                    )
                )
            )
        }

        Text(
            text = text,
            color = color,
            fontFamily = Outfit,
            fontWeight = fontWeight,
            fontSize = fontSize,
            letterSpacing = letterSpacing,
            onTextLayout = { layoutHolder.layoutResult = it },
            modifier = if (activeTheme == SeasonalLogoTheme.THREE_KINGS) {
                Modifier
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawThreeCamelsCaravanShadow(
                            width = size.width,
                            height = size.height,
                            phase = animPhase
                        )
                    }
            } else {
                Modifier
            }
        )
    }
}

// =========================================================================
// NAVIDAD (15 - 30 de diciembre)
// =========================================================================

private fun DrawScope.drawSnowflakeCrystal(
    center: Offset,
    radius: Float,
    alpha: Float,
    rotationRad: Double
) {
    val color = Color.White.copy(alpha = alpha)
    val stroke = (radius * 0.28f).coerceAtLeast(1.1f)
    val step = PI / 3.0
    for (i in 0 until 3) {
        val angle = rotationRad + i * step
        val dx = (cos(angle) * radius).toFloat()
        val dy = (sin(angle) * radius).toFloat()
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        color = Color.White.copy(alpha = alpha * 0.9f),
        radius = radius * 0.22f,
        center = center
    )
}

private fun DrawScope.drawFallingSnow(
    areaLeft: Float,
    areaTop: Float,
    areaWidth: Float,
    areaHeight: Float,
    phase: Float,
    scaleFactor: Float
) {
    CHRISTMAS_SNOW_FLAKES.forEachIndexed { idx, flake ->
        val yFraction: Float
        val xOffsetPx: Float
        val edgeFade: Float
        val rotation: Double

        if (phase < 0f) {
            yFraction = flake.baseYFraction
            xOffsetPx = 0f
            edgeFade = 1f
            rotation = idx * 0.45
        } else {
            val rawY = (flake.baseYFraction + phase * flake.speedCycles) % 1f
            yFraction = rawY
            xOffsetPx = (sin(phase * 2.0 * PI * flake.swayCycles + flake.phaseOffset) *
                flake.swayAmplitudeDp.dp.toPx() * scaleFactor).toFloat()
            edgeFade = when {
                rawY < 0.14f -> rawY / 0.14f
                rawY > 0.82f -> ((1f - rawY) / 0.18f).coerceIn(0f, 1f)
                else -> 1f
            }
            rotation = idx * 0.45 + phase * 2.0 * PI * (if (idx % 2 == 0) 1.0 else -1.0)
        }

        val effectiveAlpha = (flake.alpha * edgeFade).coerceIn(0f, 1f)
        if (effectiveAlpha <= 0.01f) return@forEachIndexed

        val cx = areaLeft + flake.baseXFraction * areaWidth + xOffsetPx
        val cy = areaTop + yFraction * areaHeight
        val r = flake.radiusDp.dp.toPx() * scaleFactor

        if (flake.isCrystal) {
            drawSnowflakeCrystal(
                center = Offset(cx, cy),
                radius = r,
                alpha = effectiveAlpha,
                rotationRad = rotation
            )
        } else {
            drawCircle(
                color = Color.White.copy(alpha = effectiveAlpha * 0.35f),
                radius = r * 1.65f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White.copy(alpha = effectiveAlpha),
                radius = r,
                center = Offset(cx, cy)
            )
        }
    }
}

private fun DrawScope.drawLetterSnowCap(
    charRect: Rect,
    widthStartFraction: Float,
    widthEndFraction: Float,
    topFraction: Float = 0.22f
) {
    val left = charRect.left + charRect.width * widthStartFraction
    val right = charRect.left + charRect.width * widthEndFraction
    val y = charRect.top + charRect.height * topFraction
    val w = right - left
    val h = (charRect.height * 0.13f).coerceAtLeast(3.dp.toPx())

    val snowPath = Path().apply {
        moveTo(left, y + h * 0.35f)
        cubicTo(
            left + w * 0.12f, y - h * 0.55f,
            left + w * 0.48f, y - h * 0.65f,
            left + w * 0.65f, y - h * 0.22f
        )
        cubicTo(
            left + w * 0.82f, y - h * 0.52f,
            right - w * 0.06f, y - h * 0.20f,
            right, y + h * 0.32f
        )
        cubicTo(
            right - w * 0.18f, y + h * 0.85f,
            left + w * 0.58f, y + h * 0.30f,
            left + w * 0.42f, y + h * 0.72f
        )
        cubicTo(
            left + w * 0.24f, y + h * 0.92f,
            left + w * 0.08f, y + h * 0.60f,
            left, y + h * 0.35f
        )
        close()
    }
    drawPath(
        path = snowPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFE3EEF8)),
            startY = y - h,
            endY = y + h
        )
    )
}

private fun DrawScope.drawSantaHatRight(
    anchorX: Float,
    anchorY: Float,
    hatWidth: Float,
    rotationDegrees: Float = 18f
) {
    val hatHeight = hatWidth * 0.92f
    withTransform({
        translate(left = anchorX, top = anchorY)
        rotate(degrees = rotationDegrees, pivot = Offset.Zero)
    }) {
        drawOval(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(-hatWidth * 0.50f, -hatHeight * 0.04f),
            size = Size(hatWidth, hatHeight * 0.24f)
        )

        val redBody = Path().apply {
            moveTo(-hatWidth * 0.44f, 0f)
            cubicTo(
                -hatWidth * 0.36f, -hatHeight * 0.88f,
                hatWidth * 0.20f, -hatHeight * 1.08f,
                hatWidth * 0.68f, -hatHeight * 0.42f
            )
            cubicTo(
                hatWidth * 0.78f, -hatHeight * 0.28f,
                hatWidth * 0.56f, -hatHeight * 0.16f,
                hatWidth * 0.44f, -hatHeight * 0.28f
            )
            cubicTo(
                hatWidth * 0.30f, -hatHeight * 0.40f,
                hatWidth * 0.36f, -hatHeight * 0.14f,
                hatWidth * 0.44f, 0f
            )
            close()
        }

        drawPath(
            path = redBody,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFF453A), Color(0xFFD92626), Color(0xFF9E1515)),
                start = Offset(-hatWidth * 0.30f, -hatHeight * 0.90f),
                end = Offset(hatWidth * 0.55f, 0f)
            )
        )

        val highlight = Path().apply {
            moveTo(-hatWidth * 0.24f, -hatHeight * 0.30f)
            cubicTo(
                -hatWidth * 0.18f, -hatHeight * 0.68f,
                hatWidth * 0.10f, -hatHeight * 0.78f,
                hatWidth * 0.34f, -hatHeight * 0.58f
            )
        }
        drawPath(
            path = highlight,
            color = Color.White.copy(alpha = 0.28f),
            style = Stroke(width = hatWidth * 0.08f, cap = StrokeCap.Round)
        )

        val pomCenter = Offset(hatWidth * 0.68f, -hatHeight * 0.34f)
        val pomRadius = hatWidth * 0.19f
        drawCircle(
            color = Color(0xFFD0D7E2),
            radius = pomRadius,
            center = Offset(pomCenter.x, pomCenter.y + hatWidth * 0.03f)
        )
        drawCircle(
            color = Color.White,
            radius = pomRadius * 0.90f,
            center = Offset(pomCenter.x - hatWidth * 0.02f, pomCenter.y - hatWidth * 0.02f)
        )

        val brimHeight = hatHeight * 0.28f
        val brimY = -brimHeight * 0.32f
        val puffs = floatArrayOf(-0.36f, -0.18f, 0.0f, 0.18f, 0.36f)
        puffs.forEach { factor ->
            drawCircle(
                color = Color(0xFFD0D7E2),
                radius = brimHeight * 0.64f,
                center = Offset(hatWidth * factor, brimY + brimHeight * 0.10f)
            )
        }
        puffs.forEach { factor ->
            drawCircle(
                color = Color.White,
                radius = brimHeight * 0.56f,
                center = Offset(hatWidth * factor, brimY)
            )
        }
    }
}

// =========================================================================
// FIN E INICIO DE AÑO (31 de diciembre, 1 y 2 de enero)
// =========================================================================

private fun DrawScope.drawNewYearFireworks(
    width: Float,
    height: Float,
    phase: Float,
    scaleFactor: Float
) {
    NEW_YEAR_FIREWORKS.forEach { fw ->
        val progress = if (phase < 0f) {
            fw.staticProgress
        } else {
            // Cada fuego completa 2 estallidos suaves por ciclo con pausa natural entre estallidos
            val cycle = (phase * 2f + fw.phaseOffset) % 1f
            if (cycle > 0.78f) return@forEach
            cycle / 0.78f
        }
        drawFireworkBurst(
            center = Offset(width * fw.xFraction, height * fw.yFraction),
            maxRadius = fw.maxRadiusDp.dp.toPx() * scaleFactor,
            progress = progress,
            primaryColor = fw.primaryColor,
            secondaryColor = fw.secondaryColor,
            rayCount = fw.rayCount
        )
    }
}

private fun DrawScope.drawFireworkBurst(
    center: Offset,
    maxRadius: Float,
    progress: Float,
    primaryColor: Color,
    secondaryColor: Color,
    rayCount: Int
) {
    val alpha = when {
        progress < 0.14f -> progress / 0.14f
        progress > 0.66f -> ((1f - progress) / 0.34f).coerceIn(0f, 1f)
        else -> 1f
    } * 0.85f

    if (alpha <= 0.01f) return

    val eased = 1f - (1f - progress) * (1f - progress)
    val currentRadius = maxRadius * (0.22f + 0.78f * eased)
    val tailStart = currentRadius * (0.32f + 0.38f * eased)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(primaryColor.copy(alpha = alpha * 0.40f), Color.Transparent),
            center = center,
            radius = currentRadius * 1.15f
        ),
        radius = currentRadius * 1.15f,
        center = center
    )

    val step = (2.0 * PI) / rayCount
    for (i in 0 until rayCount) {
        val angle = i * step + 0.22
        val rayScale = if (i % 2 == 0) 1.0f else 0.74f
        val rEnd = currentRadius * rayScale
        val rStart = tailStart * rayScale
        val gravityDrop = (progress * progress) * maxRadius * 0.20f

        val start = Offset(
            center.x + (cos(angle) * rStart).toFloat(),
            center.y + (sin(angle) * rStart).toFloat() + gravityDrop * 0.4f
        )
        val end = Offset(
            center.x + (cos(angle) * rEnd).toFloat(),
            center.y + (sin(angle) * rEnd).toFloat() + gravityDrop
        )

        val rayColor = if (i % 2 == 0) primaryColor else secondaryColor
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(rayColor.copy(alpha = 0f), rayColor.copy(alpha = alpha)),
                start = start,
                end = end
            ),
            start = start,
            end = end,
            strokeWidth = (1.6.dp.toPx() * (1f - progress * 0.35f)).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )

        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.95f),
            radius = (1.5.dp.toPx() * (1f - progress * 0.3f)).coerceAtLeast(0.8f),
            center = end
        )
    }
}

private fun DrawScope.drawChampagneFlute(
    anchorX: Float,
    anchorY: Float,
    glassHeight: Float,
    phase: Float,
    rotationDegrees: Float = 17f
) {
    val bowlWidth = glassHeight * 0.34f
    val bowlTopY = -glassHeight * 0.58f
    val bowlBottomY = glassHeight * 0.06f
    val baseY = glassHeight * 0.44f

    withTransform({
        translate(left = anchorX, top = anchorY)
        rotate(degrees = rotationDegrees, pivot = Offset.Zero)
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFE082).copy(alpha = 0.22f), Color.Transparent),
                center = Offset(0f, -glassHeight * 0.28f),
                radius = glassHeight * 0.55f
            ),
            radius = glassHeight * 0.55f,
            center = Offset(0f, -glassHeight * 0.28f)
        )

        val bowlPath = Path().apply {
            moveTo(-bowlWidth * 0.46f, bowlTopY)
            lineTo(bowlWidth * 0.46f, bowlTopY)
            cubicTo(
                bowlWidth * 0.50f, bowlTopY + (bowlBottomY - bowlTopY) * 0.68f,
                bowlWidth * 0.24f, bowlBottomY,
                0f, bowlBottomY
            )
            cubicTo(
                -bowlWidth * 0.24f, bowlBottomY,
                -bowlWidth * 0.50f, bowlTopY + (bowlBottomY - bowlTopY) * 0.68f,
                -bowlWidth * 0.46f, bowlTopY
            )
            close()
        }

        drawPath(
            path = bowlPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.24f),
                    Color(0xFFE3F2FD).copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.28f)
                ),
                start = Offset(-bowlWidth * 0.5f, bowlTopY),
                end = Offset(bowlWidth * 0.5f, bowlBottomY)
            )
        )

        val liquidTopY = bowlTopY + (bowlBottomY - bowlTopY) * 0.26f
        val liquidPath = Path().apply {
            moveTo(-bowlWidth * 0.44f, liquidTopY)
            quadraticTo(0f, liquidTopY + glassHeight * 0.04f, bowlWidth * 0.44f, liquidTopY)
            cubicTo(
                bowlWidth * 0.44f, bowlTopY + (bowlBottomY - bowlTopY) * 0.72f,
                bowlWidth * 0.22f, bowlBottomY - 1.dp.toPx(),
                0f, bowlBottomY - 1.dp.toPx()
            )
            cubicTo(
                -bowlWidth * 0.22f, bowlBottomY - 1.dp.toPx(),
                -bowlWidth * 0.44f, bowlTopY + (bowlBottomY - bowlTopY) * 0.72f,
                -bowlWidth * 0.44f, liquidTopY
            )
            close()
        }

        drawPath(
            path = liquidPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFF59D).copy(alpha = 0.92f),
                    Color(0xFFFFCA28).copy(alpha = 0.88f),
                    Color(0xFFE6A100).copy(alpha = 0.90f)
                ),
                startY = liquidTopY,
                endY = bowlBottomY
            )
        )

        drawLine(
            color = Color(0xFFFFFDE7).copy(alpha = 0.95f),
            start = Offset(-bowlWidth * 0.40f, liquidTopY),
            end = Offset(bowlWidth * 0.40f, liquidTopY),
            strokeWidth = 2.0.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawPath(
            path = bowlPath,
            color = Color.White.copy(alpha = 0.78f),
            style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
        )

        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(-bowlWidth * 0.25f, bowlTopY + glassHeight * 0.08f),
            end = Offset(-bowlWidth * 0.20f, bowlBottomY - glassHeight * 0.14f),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawLine(
            color = Color.White.copy(alpha = 0.78f),
            start = Offset(0f, bowlBottomY),
            end = Offset(0f, baseY),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawLine(
            color = Color.White.copy(alpha = 0.78f),
            start = Offset(-bowlWidth * 0.36f, baseY),
            end = Offset(bowlWidth * 0.36f, baseY),
            strokeWidth = 1.7.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Burbujas subiendo continuamente desde el champagne hacia arriba
        val bubbleSeeds = arrayOf(
            floatArrayOf(-0.10f, 0.12f, 1.0f, 0.85f),
            floatArrayOf(0.12f, 0.26f, 1.1f, 0.90f),
            floatArrayOf(-0.04f, 0.46f, 1.2f, 0.85f),
            floatArrayOf(0.14f, 0.66f, 1.4f, 0.90f),
            floatArrayOf(-0.14f, 0.78f, 1.1f, 0.75f),
            floatArrayOf(0.04f, 0.90f, 1.5f, 0.85f),
            floatArrayOf(0.22f, 0.84f, 0.95f, 0.65f)
        )
        val travelStartY = liquidTopY + glassHeight * 0.20f
        val travelEndY = bowlTopY - glassHeight * 0.26f
        bubbleSeeds.forEachIndexed { idx, seed ->
            val progress = if (phase < 0f) {
                seed[1]
            } else {
                (seed[1] + phase * 3f) % 1f
            }
            val fade = when {
                progress < 0.12f -> progress / 0.12f
                progress > 0.78f -> ((1f - progress) / 0.22f).coerceIn(0f, 1f)
                else -> 1f
            }
            val y = travelStartY + (travelEndY - travelStartY) * progress
            val wobble = if (phase < 0f) 0f else (sin(progress * 2.0 * PI + idx) * bowlWidth * 0.06f).toFloat()
            drawCircle(
                color = Color(0xFFFFF8E1).copy(alpha = seed[3] * fade),
                radius = seed[2].dp.toPx(),
                center = Offset(bowlWidth * seed[0] + wobble, y)
            )
        }
    }
}

// =========================================================================
// REYES MAGOS (3 - 7 de enero)
// =========================================================================

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    color: Color,
    alpha: Float = 1f,
    hasDiagonalRays: Boolean = false
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha * 0.36f), Color.Transparent),
            center = center,
            radius = outerRadius * 1.55f
        ),
        radius = outerRadius * 1.55f,
        center = center
    )

    if (hasDiagonalRays) {
        val diag = outerRadius * 0.52f
        val diagStroke = (outerRadius * 0.13f).coerceAtLeast(1f)
        drawLine(
            color = color.copy(alpha = alpha * 0.72f),
            start = Offset(center.x - diag, center.y - diag),
            end = Offset(center.x + diag, center.y + diag),
            strokeWidth = diagStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color.copy(alpha = alpha * 0.72f),
            start = Offset(center.x + diag, center.y - diag),
            end = Offset(center.x - diag, center.y + diag),
            strokeWidth = diagStroke,
            cap = StrokeCap.Round
        )
    }

    val inner = outerRadius * 0.22f
    val path = Path().apply {
        moveTo(center.x, center.y - outerRadius)
        quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + outerRadius, center.y)
        quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + outerRadius)
        quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - outerRadius, center.y)
        quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - outerRadius)
        close()
    }
    drawPath(path = path, color = color.copy(alpha = alpha))
    drawCircle(
        color = Color.White.copy(alpha = alpha),
        radius = outerRadius * 0.20f,
        center = center
    )
}

private fun DrawScope.drawStarOfEastHeadingLeft(
    width: Float,
    height: Float,
    phase: Float,
    scaleFactor: Float
) {
    val starCenter = Offset(width * 0.03f, -6.dp.toPx() * scaleFactor)
    val pulse = if (phase < 0f) 1f else (0.92f + 0.12f * sin(phase * 2.0 * PI * 3.0).toFloat())
    val starRadius = 10.dp.toPx() * scaleFactor * pulse
    val trailOpacity = 0.55f

    val trailPath = Path().apply {
        moveTo(width * 1.14f, height * 0.56f)
        cubicTo(
            width * 0.76f, height * 0.62f,
            width * 0.44f, -4.dp.toPx() * scaleFactor,
            starCenter.x, starCenter.y
        )
    }

    drawPath(
        path = trailPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF7C4DFF).copy(alpha = 0.22f * trailOpacity),
                Color(0xFFFFD54F).copy(alpha = 0.55f * trailOpacity),
                Color(0xFFFFF8E1).copy(alpha = 0.85f * trailOpacity)
            ),
            start = Offset(width * 1.14f, height * 0.65f),
            end = starCenter
        ),
        style = Stroke(width = 6.5.dp.toPx() * scaleFactor, cap = StrokeCap.Round)
    )

    drawPath(
        path = trailPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFFFFE082).copy(alpha = 0.40f * trailOpacity),
                Color.White.copy(alpha = 0.90f * trailOpacity)
            ),
            start = Offset(width * 1.14f, height * 0.65f),
            end = starCenter
        ),
        style = Stroke(width = 1.8.dp.toPx() * scaleFactor, cap = StrokeCap.Round)
    )

    val sparkles = arrayOf(
        floatArrayOf(0.98f, 0.44f, 1.8f, 0.50f, 0f),
        floatArrayOf(0.82f, 0.72f, 1.4f, 0.45f, 1f),
        floatArrayOf(0.70f, 0.02f, 2.5f, 0.65f, 2f),
        floatArrayOf(0.54f, 0.68f, 1.5f, 0.45f, 0f),
        floatArrayOf(0.42f, -0.08f, 2.3f, 0.70f, 1f),
        floatArrayOf(0.26f, -0.14f, 2.6f, 0.75f, 0f),
        floatArrayOf(0.14f, 0.74f, 1.5f, 0.50f, 2f),
        floatArrayOf(-0.05f, 0.20f, 2.0f, 0.65f, 2f)
    )
    sparkles.forEachIndexed { idx, s ->
        val twinkle = if (phase < 0f) {
            1f
        } else {
            (0.55f + 0.45f * sin(phase * 2.0 * PI * 4.0 + idx * 1.15).toFloat()).coerceIn(0.2f, 1f)
        }
        val pos = Offset(width * s[0], height * s[1])
        val r = s[2].dp.toPx() * scaleFactor
        val c = when (s[4].toInt()) {
            1 -> Color(0xFFFF8A80)
            2 -> Color(0xFF80DEEA)
            else -> Color(0xFFFFF59D)
        }
        if (s[2] >= 2.2f) {
            drawFourPointStar(center = pos, outerRadius = r * 1.4f, color = c, alpha = s[3] * twinkle)
        } else {
            drawCircle(color = c.copy(alpha = s[3] * twinkle), radius = r, center = pos)
        }
    }

    drawFourPointStar(
        center = starCenter,
        outerRadius = starRadius,
        color = Color(0xFFFFF3C4),
        alpha = 0.96f,
        hasDiagonalRays = true
    )
}

private fun DrawScope.drawThreeCamelsCaravanShadow(
    width: Float,
    height: Float,
    phase: Float
) {
    val baselineY = height * 0.82f
    val camelHeight = height * 0.62f
    val camelWidth = camelHeight * 1.38f
    val camelGap = camelWidth * 1.24f
    val shadowColor = Color(0xFF2A1038).copy(alpha = 0.72f)

    if (phase < 0f) {
        val staticPositions = floatArrayOf(0.10f, 0.39f, 0.68f)
        val staticStrides = floatArrayOf(1f, -0.7f, 0.8f)
        for (i in 0 until 3) {
            drawCamelWithKingShadow(
                left = width * staticPositions[i],
                baselineY = baselineY,
                camelWidth = camelWidth,
                camelHeight = camelHeight,
                shadowColor = shadowColor,
                stridePhase = staticStrides[i]
            )
        }
        return
    }

    // Desplazamiento continuo de derecha a izquierda siguiendo la estrella (con pausa breve al final)
    val activeProgress = (phase / 0.86f).coerceIn(0f, 1f)
    if (phase > 0.86f) return

    val totalCaravanWidth = camelWidth + camelGap * 2f
    val startX = width + 4.dp.toPx()
    val endX = -totalCaravanWidth - 4.dp.toPx()
    val caravanLeadX = startX + (endX - startX) * activeProgress

    for (i in 0 until 3) {
        val left = caravanLeadX + i * camelGap
        if (left + camelWidth < -4f || left > width + 4f) continue
        val strideAngle = phase * 2.0 * PI * 14.0 + i * 2.1
        val stridePhase = sin(strideAngle).toFloat()
        val verticalBob = (kotlin.math.abs(cos(strideAngle)) * 0.7.dp.toPx()).toFloat()

        drawCamelWithKingShadow(
            left = left,
            baselineY = baselineY - verticalBob,
            camelWidth = camelWidth,
            camelHeight = camelHeight,
            shadowColor = shadowColor,
            stridePhase = stridePhase
        )
    }
}

private fun DrawScope.drawCamelWithKingShadow(
    left: Float,
    baselineY: Float,
    camelWidth: Float,
    camelHeight: Float,
    shadowColor: Color,
    stridePhase: Float
) {
    val top = baselineY - camelHeight
    val stepShift = stridePhase * camelWidth * 0.045f

    val path = Path().apply {
        moveTo(left + 0.02f * camelWidth, top + 0.34f * camelHeight)
        lineTo(left + 0.09f * camelWidth, top + 0.27f * camelHeight)
        lineTo(left + 0.14f * camelWidth, top + 0.24f * camelHeight)
        cubicTo(
            left + 0.19f * camelWidth, top + 0.32f * camelHeight,
            left + 0.22f * camelWidth, top + 0.45f * camelHeight,
            left + 0.32f * camelWidth, top + 0.42f * camelHeight
        )
        lineTo(left + 0.42f * camelWidth, top + 0.24f * camelHeight)
        lineTo(left + 0.45f * camelWidth, top + 0.10f * camelHeight)
        lineTo(left + 0.51f * camelWidth, top + 0.13f * camelHeight)
        lineTo(left + 0.55f * camelWidth, top + 0.09f * camelHeight)
        lineTo(left + 0.58f * camelWidth, top + 0.20f * camelHeight)
        cubicTo(
            left + 0.68f * camelWidth, top + 0.26f * camelHeight,
            left + 0.78f * camelWidth, top + 0.34f * camelHeight,
            left + 0.86f * camelWidth, top + 0.48f * camelHeight
        )
        lineTo(left + 0.91f * camelWidth, top + 0.62f * camelHeight)
        lineTo(left + 0.87f * camelWidth, top + 0.64f * camelHeight)
        lineTo(left + 0.82f * camelWidth, top + 0.58f * camelHeight)
        lineTo(left + 0.85f * camelWidth - stepShift, baselineY)
        lineTo(left + 0.78f * camelWidth - stepShift, baselineY)
        lineTo(left + 0.74f * camelWidth, top + 0.66f * camelHeight)
        lineTo(left + 0.68f * camelWidth + stepShift, baselineY)
        lineTo(left + 0.61f * camelWidth + stepShift, baselineY)
        lineTo(left + 0.64f * camelWidth, top + 0.65f * camelHeight)
        quadraticTo(
            left + 0.52f * camelWidth, top + 0.68f * camelHeight,
            left + 0.43f * camelWidth, top + 0.66f * camelHeight
        )
        lineTo(left + 0.45f * camelWidth - stepShift, baselineY)
        lineTo(left + 0.38f * camelWidth - stepShift, baselineY)
        lineTo(left + 0.36f * camelWidth, top + 0.65f * camelHeight)
        lineTo(left + 0.27f * camelWidth + stepShift, baselineY)
        lineTo(left + 0.20f * camelWidth + stepShift, baselineY)
        lineTo(left + 0.28f * camelWidth, top + 0.56f * camelHeight)
        cubicTo(
            left + 0.17f * camelWidth, top + 0.60f * camelHeight,
            left + 0.11f * camelWidth, top + 0.46f * camelHeight,
            left + 0.06f * camelWidth, top + 0.39f * camelHeight
        )
        close()
    }

    drawPath(
        path = path,
        color = shadowColor,
        blendMode = BlendMode.SrcAtop
    )
}

private fun DrawScope.drawRoyalCrown(
    anchorX: Float,
    anchorY: Float,
    crownWidth: Float,
    rotationDegrees: Float = 17f
) {
    val crownHeight = crownWidth * 0.72f
    withTransform({
        translate(left = anchorX, top = anchorY)
        rotate(degrees = rotationDegrees, pivot = Offset.Zero)
    }) {
        drawOval(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(-crownWidth * 0.46f, -crownHeight * 0.06f),
            size = Size(crownWidth * 0.92f, crownHeight * 0.22f)
        )

        val velvetPath = Path().apply {
            moveTo(-crownWidth * 0.36f, -crownHeight * 0.14f)
            quadraticTo(0f, -crownHeight * 0.95f, crownWidth * 0.36f, -crownHeight * 0.14f)
            close()
        }
        drawPath(
            path = velvetPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFC62828), Color(0xFF7B1020)),
                startY = -crownHeight * 0.85f,
                endY = -crownHeight * 0.12f
            )
        )

        val crownPath = Path().apply {
            moveTo(-crownWidth * 0.40f, 0f)
            lineTo(-crownWidth * 0.48f, -crownHeight * 0.72f)
            lineTo(-crownWidth * 0.18f, -crownHeight * 0.38f)
            lineTo(0f, -crownHeight * 0.92f)
            lineTo(crownWidth * 0.18f, -crownHeight * 0.38f)
            lineTo(crownWidth * 0.48f, -crownHeight * 0.72f)
            lineTo(crownWidth * 0.40f, 0f)
            close()
        }
        drawPath(
            path = crownPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF59D), Color(0xFFFFCA28), Color(0xFFE69100)),
                start = Offset(-crownWidth * 0.4f, -crownHeight),
                end = Offset(crownWidth * 0.4f, 0f)
            )
        )
        drawPath(
            path = crownPath,
            color = Color(0xFFFFFDE7).copy(alpha = 0.65f),
            style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)
        )

        val pearlRadius = crownWidth * 0.085f
        val tips = arrayOf(
            Offset(-crownWidth * 0.48f, -crownHeight * 0.76f),
            Offset(0f, -crownHeight * 0.98f),
            Offset(crownWidth * 0.48f, -crownHeight * 0.76f)
        )
        tips.forEach { tip ->
            drawCircle(color = Color(0xFFFFF59D), radius = pearlRadius, center = tip)
        }

        drawLine(
            color = Color(0xFFB26A00),
            start = Offset(-crownWidth * 0.38f, -crownHeight * 0.04f),
            end = Offset(crownWidth * 0.38f, -crownHeight * 0.04f),
            strokeWidth = crownHeight * 0.12f,
            cap = StrokeCap.Round
        )

        val gemY = -crownHeight * 0.20f
        val gemRadius = crownWidth * 0.085f
        drawCircle(color = Color(0xFF29B6F6), radius = gemRadius, center = Offset(-crownWidth * 0.24f, gemY))
        drawCircle(color = Color(0xFFFF1744), radius = gemRadius * 1.15f, center = Offset(0f, gemY - crownHeight * 0.04f))
        drawCircle(color = Color(0xFF00E676), radius = gemRadius, center = Offset(crownWidth * 0.24f, gemY))
        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = gemRadius * 0.35f, center = Offset(-crownWidth * 0.26f, gemY - gemRadius * 0.25f))
        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = gemRadius * 0.40f, center = Offset(-gemRadius * 0.25f, gemY - crownHeight * 0.04f - gemRadius * 0.25f))
        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = gemRadius * 0.35f, center = Offset(crownWidth * 0.22f, gemY - gemRadius * 0.25f))
    }
}

// =========================================================================
// PREVIEWS DE LOS 4 ESTADOS
// =========================================================================

@Composable
private fun SeasonalTitlePreviewFrame(theme: SeasonalLogoTheme) {
    val backgroundBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF2D1640), Color(0xFF1C1B1F), Color(0xFF0D1B2A))
    )
    Box(
        modifier = Modifier
            .width(260.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundBrush)
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 14.dp)
    ) {
        QueueHubSeasonalTitle(overrideTheme = theme)
    }
}

@Preview(name = "Logo Normal")
@Composable
private fun QueueHubTitleDefaultPreview() {
    SeasonalTitlePreviewFrame(SeasonalLogoTheme.DEFAULT)
}

@Preview(name = "Logo Navidad (15-30 dic)")
@Composable
private fun QueueHubTitleChristmasPreview() {
    SeasonalTitlePreviewFrame(SeasonalLogoTheme.CHRISTMAS)
}

@Preview(name = "Logo Fin de Año (31 dic - 2 ene)")
@Composable
private fun QueueHubTitleNewYearPreview() {
    SeasonalTitlePreviewFrame(SeasonalLogoTheme.NEW_YEAR)
}

@Preview(name = "Logo Reyes Magos (3-7 ene)")
@Composable
private fun QueueHubTitleThreeKingsPreview() {
    SeasonalTitlePreviewFrame(SeasonalLogoTheme.THREE_KINGS)
}
