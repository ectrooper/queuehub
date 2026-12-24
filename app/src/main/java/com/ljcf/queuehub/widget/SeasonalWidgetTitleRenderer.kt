package com.ljcf.queuehub.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import com.ljcf.queuehub.R
import com.ljcf.queuehub.ui.components.SeasonalLogoTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Genera el Bitmap del título "QUEUE Hub" para el widget de parques (Glance/RemoteViews),
 * aplicando la decoración estacional estática correspondiente a la fecha local del dispositivo.
 */
internal fun createSeasonalWidgetTitleBitmap(
    context: Context,
    text: String,
    color: Int,
    sizeSp: Float,
    theme: SeasonalLogoTheme = SeasonalLogoTheme.current()
): Bitmap {
    val density = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = sizeSp * density
        this.typeface = ResourcesCompat.getFont(context, R.font.outfit_extrabold) ?: Typeface.DEFAULT_BOLD
        this.letterSpacing = 0.05f
    }

    val ascent = -textPaint.ascent()
    val descent = textPaint.descent()
    val textWidth = textPaint.measureText(text)
    val textHeight = ascent + descent

    if (theme == SeasonalLogoTheme.DEFAULT) {
        val width = textWidth.toInt() + 4
        val height = textHeight.toInt().coerceAtLeast(1)
        val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(text, 2f, ascent, textPaint)
        return bitmap
    }

    val padLeft = 6f * density
    val padRight = 14f * density
    val padTop = 8f * density
    val padBottom = 3f * density

    val bmpWidth = (textWidth + padLeft + padRight).toInt().coerceAtLeast(1)
    val bmpHeight = (textHeight + padTop + padBottom).toInt().coerceAtLeast(1)
    val bitmap = createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val baselineY = padTop + ascent

    val lastIdx = (text.length - 1).coerceAtLeast(0)
    val lastCharLeft = padLeft + textPaint.measureText(text, 0, lastIdx)
    val lastCharWidth = textPaint.measureText(text, lastIdx, text.length)
    val capTopY = baselineY - ascent * 0.74f

    // 1. Capa trasera (detrás de las letras)
    when (theme) {
        SeasonalLogoTheme.NEW_YEAR -> {
            drawWidgetNewYearFireworks(canvas, padLeft, padTop, textWidth, textHeight, density)
            drawWidgetChampagneFlute(
                canvas = canvas,
                anchorX = lastCharLeft + lastCharWidth * 0.72f,
                anchorY = padTop + textHeight * 0.50f,
                glassHeight = textHeight * 1.25f,
                density = density
            )
        }
        SeasonalLogoTheme.THREE_KINGS -> {
            drawWidgetStarOfEast(canvas, padLeft, padTop, textWidth, textHeight, density)
            // Sombra sutil bajo el texto para legibilidad sobre la estela
            val shadowPaint = Paint(textPaint).apply {
                this.color = Color.argb(190, 20, 10, 30)
            }
            canvas.drawText(text, padLeft, baselineY + 1.0f * density, shadowPaint)
        }
        else -> Unit
    }

    // 2. Texto "QUEUE Hub"
    canvas.drawText(text, padLeft, baselineY, textPaint)

    // 3. Capa delantera (sobre el texto)
    when (theme) {
        SeasonalLogoTheme.CHRISTMAS -> {
            if (text.length >= 7) {
                drawWidgetSnowCapForChar(canvas, textPaint, text, 0, padLeft, capTopY, 0.14f, 0.80f, textHeight, density)
                drawWidgetSnowCapForChar(canvas, textPaint, text, 2, padLeft, capTopY, 0.10f, 0.82f, textHeight, density)
                drawWidgetSnowCapForChar(canvas, textPaint, text, 4, padLeft, capTopY, 0.10f, 0.82f, textHeight, density)
                drawWidgetSnowCapForChar(canvas, textPaint, text, 6, padLeft, capTopY, 0.08f, 0.36f, textHeight, density)
                drawWidgetSnowCapForChar(canvas, textPaint, text, 6, padLeft, capTopY, 0.62f, 0.90f, textHeight, density)
            }
            drawWidgetSantaHatRight(
                canvas = canvas,
                anchorX = lastCharLeft + lastCharWidth * 0.24f,
                anchorY = capTopY + textHeight * 0.03f,
                hatWidth = lastCharWidth * 1.25f
            )
            drawWidgetStaticSnowflakes(canvas, padLeft - 3f * density, 1f * density, textWidth + 12f * density, bmpHeight - 2f * density, density)
        }
        SeasonalLogoTheme.THREE_KINGS -> {
            drawWidgetRoyalCrown(
                canvas = canvas,
                anchorX = lastCharLeft + lastCharWidth * 0.25f,
                anchorY = capTopY + textHeight * 0.03f,
                crownWidth = lastCharWidth * 1.18f,
                density = density
            )
        }
        else -> Unit
    }

    return bitmap
}

// =========================================================================
// NAVIDAD (Widget estático)
// =========================================================================

private fun drawWidgetSnowCapForChar(
    canvas: Canvas,
    textPaint: Paint,
    text: String,
    charIndex: Int,
    textStartX: Float,
    capTopY: Float,
    startFraction: Float,
    endFraction: Float,
    textHeight: Float,
    density: Float
) {
    val charLeft = textStartX + textPaint.measureText(text, 0, charIndex)
    val charWidth = textPaint.measureText(text, charIndex, charIndex + 1)
    val left = charLeft + charWidth * startFraction
    val right = charLeft + charWidth * endFraction
    val w = right - left
    val h = (textHeight * 0.13f).coerceAtLeast(2.0f * density)

    val path = Path().apply {
        moveTo(left, capTopY + h * 0.35f)
        cubicTo(left + w * 0.12f, capTopY - h * 0.55f, left + w * 0.48f, capTopY - h * 0.65f, left + w * 0.65f, capTopY - h * 0.22f)
        cubicTo(left + w * 0.82f, capTopY - h * 0.52f, right - w * 0.06f, capTopY - h * 0.20f, right, capTopY + h * 0.32f)
        cubicTo(right - w * 0.18f, capTopY + h * 0.85f, left + w * 0.58f, capTopY + h * 0.30f, left + w * 0.42f, capTopY + h * 0.72f)
        cubicTo(left + w * 0.24f, capTopY + h * 0.92f, left + w * 0.08f, capTopY + h * 0.60f, left, capTopY + h * 0.35f)
        close()
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, capTopY - h, 0f, capTopY + h, Color.WHITE, Color.rgb(227, 238, 248), Shader.TileMode.CLAMP)
    }
    canvas.drawPath(path, paint)
}

private fun drawWidgetSantaHatRight(
    canvas: Canvas,
    anchorX: Float,
    anchorY: Float,
    hatWidth: Float
) {
    val hatHeight = hatWidth * 0.92f
    canvas.withSave {
        translate(anchorX, anchorY)
        rotate(18f)

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 0, 0, 0) }
        drawOval(RectF(-hatWidth * 0.50f, -hatHeight * 0.04f, hatWidth * 0.50f, hatHeight * 0.20f), shadowPaint)

        val redBody = Path().apply {
            moveTo(-hatWidth * 0.44f, 0f)
            cubicTo(-hatWidth * 0.36f, -hatHeight * 0.88f, hatWidth * 0.20f, -hatHeight * 1.08f, hatWidth * 0.68f, -hatHeight * 0.42f)
            cubicTo(hatWidth * 0.78f, -hatHeight * 0.28f, hatWidth * 0.56f, -hatHeight * 0.16f, hatWidth * 0.44f, -hatHeight * 0.28f)
            cubicTo(hatWidth * 0.30f, -hatHeight * 0.40f, hatWidth * 0.36f, -hatHeight * 0.14f, hatWidth * 0.44f, 0f)
            close()
        }
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                -hatWidth * 0.30f, -hatHeight * 0.90f,
                hatWidth * 0.55f, 0f,
                intArrayOf(Color.rgb(255, 69, 58), Color.rgb(217, 38, 38), Color.rgb(158, 21, 21)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        drawPath(redBody, redPaint)

        val pomX = hatWidth * 0.68f
        val pomY = -hatHeight * 0.34f
        val pomR = hatWidth * 0.19f
        val whiteShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(208, 215, 226) }
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        drawCircle(pomX, pomY + hatWidth * 0.03f, pomR, whiteShadow)
        drawCircle(pomX - hatWidth * 0.02f, pomY - hatWidth * 0.02f, pomR * 0.90f, whitePaint)

        val brimH = hatHeight * 0.28f
        val brimY = -brimH * 0.32f
        val puffs = floatArrayOf(-0.36f, -0.18f, 0f, 0.18f, 0.36f)
        puffs.forEach { f -> drawCircle(hatWidth * f, brimY + brimH * 0.10f, brimH * 0.64f, whiteShadow) }
        puffs.forEach { f -> drawCircle(hatWidth * f, brimY, brimH * 0.56f, whitePaint) }
    }
}

private fun drawWidgetStaticSnowflakes(
    canvas: Canvas,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    density: Float
) {
    val flakes = arrayOf(
        floatArrayOf(0.05f, 0.16f, 1.1f, 0.75f, 0f),
        floatArrayOf(0.16f, 0.45f, 1.8f, 0.85f, 1f),
        floatArrayOf(0.32f, 0.12f, 1.6f, 0.80f, 1f),
        floatArrayOf(0.48f, 0.84f, 1.1f, 0.65f, 0f),
        floatArrayOf(0.62f, 0.20f, 1.2f, 0.70f, 0f),
        floatArrayOf(0.78f, 0.14f, 1.8f, 0.85f, 1f),
        floatArrayOf(0.94f, 0.68f, 1.1f, 0.65f, 0f),
        floatArrayOf(0.98f, 0.26f, 1.5f, 0.75f, 1f)
    )
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val crystalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    flakes.forEachIndexed { idx, f ->
        val cx = left + f[0] * width
        val cy = top + f[1] * height
        val r = f[2] * density
        val alphaInt = (f[3] * 255).toInt().coerceIn(0, 255)
        if (f[4] > 0.5f) {
            crystalPaint.color = Color.argb(alphaInt, 255, 255, 255)
            crystalPaint.strokeWidth = (r * 0.30f).coerceAtLeast(0.8f * density)
            val step = PI / 3.0
            for (i in 0 until 3) {
                val a = idx * 0.45 + i * step
                val dx = (cos(a) * r).toFloat()
                val dy = (sin(a) * r).toFloat()
                canvas.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, crystalPaint)
            }
        } else {
            dotPaint.color = Color.argb(alphaInt, 255, 255, 255)
            canvas.drawCircle(cx, cy, r, dotPaint)
        }
    }
}

// =========================================================================
// FIN E INICIO DE AÑO (Widget estático)
// =========================================================================

private fun drawWidgetNewYearFireworks(
    canvas: Canvas,
    startX: Float,
    topY: Float,
    width: Float,
    height: Float,
    density: Float
) {
    drawWidgetFireworkBurst(canvas, startX + width * 0.12f, topY + height * 0.12f, 13f * density, 0.60f, Color.rgb(255, 107, 157), Color.rgb(255, 213, 79), 10, density)
    drawWidgetFireworkBurst(canvas, startX + width * 0.54f, topY + height * 0.06f, 15f * density, 0.70f, Color.rgb(64, 224, 208), Color.WHITE, 12, density)
    drawWidgetFireworkBurst(canvas, startX + width * 0.84f, topY + height * 0.66f, 11f * density, 0.45f, Color.rgb(255, 213, 79), Color.rgb(255, 138, 101), 10, density)
    drawWidgetFireworkBurst(canvas, startX + width * 1.06f, topY + height * 0.20f, 12f * density, 0.65f, Color.rgb(179, 136, 255), Color.rgb(255, 245, 157), 10, density)
}

private fun drawWidgetFireworkBurst(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    maxRadius: Float,
    progress: Float,
    primaryColor: Int,
    secondaryColor: Int,
    rayCount: Int,
    density: Float
) {
    val currentRadius = maxRadius * (0.25f + 0.75f * progress)
    val tailStart = currentRadius * (0.35f + 0.35f * progress)

    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cx, cy, currentRadius * 1.15f,
            Color.argb(90, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(cx, cy, currentRadius * 1.15f, glowPaint)

    val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 1.0f * density
    }
    val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(230, 255, 255, 255) }

    val step = (2.0 * PI) / rayCount
    for (i in 0 until rayCount) {
        val angle = i * step + 0.22
        val rayScale = if (i % 2 == 0) 1.0f else 0.74f
        val rEnd = currentRadius * rayScale
        val rStart = tailStart * rayScale
        val drop = progress * progress * maxRadius * 0.16f
        val sx = cx + (cos(angle) * rStart).toFloat()
        val sy = cy + (sin(angle) * rStart).toFloat() + drop * 0.4f
        val ex = cx + (cos(angle) * rEnd).toFloat()
        val ey = cy + (sin(angle) * rEnd).toFloat() + drop

        val base = if (i % 2 == 0) primaryColor else secondaryColor
        rayPaint.shader = LinearGradient(
            sx, sy, ex, ey,
            Color.TRANSPARENT,
            Color.argb(215, Color.red(base), Color.green(base), Color.blue(base)),
            Shader.TileMode.CLAMP
        )
        canvas.drawLine(sx, sy, ex, ey, rayPaint)
        canvas.drawCircle(ex, ey, 0.9f * density, sparkPaint)
    }
}

private fun drawWidgetChampagneFlute(
    canvas: Canvas,
    anchorX: Float,
    anchorY: Float,
    glassHeight: Float,
    density: Float
) {
    val bowlWidth = glassHeight * 0.34f
    val bowlTopY = -glassHeight * 0.58f
    val bowlBottomY = glassHeight * 0.06f
    val baseY = glassHeight * 0.44f

    canvas.withSave {
        translate(anchorX, anchorY)
        rotate(17f)

        val bowlPath = Path().apply {
            moveTo(-bowlWidth * 0.46f, bowlTopY)
            lineTo(bowlWidth * 0.46f, bowlTopY)
            cubicTo(bowlWidth * 0.50f, bowlTopY + (bowlBottomY - bowlTopY) * 0.68f, bowlWidth * 0.24f, bowlBottomY, 0f, bowlBottomY)
            cubicTo(-bowlWidth * 0.24f, bowlBottomY, -bowlWidth * 0.50f, bowlTopY + (bowlBottomY - bowlTopY) * 0.68f, -bowlWidth * 0.46f, bowlTopY)
            close()
        }
        val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(55, 255, 255, 255) }
        drawPath(bowlPath, glassFill)

        val liquidTopY = bowlTopY + (bowlBottomY - bowlTopY) * 0.26f
        val liquidPath = Path().apply {
            moveTo(-bowlWidth * 0.44f, liquidTopY)
            quadTo(0f, liquidTopY + glassHeight * 0.04f, bowlWidth * 0.44f, liquidTopY)
            cubicTo(bowlWidth * 0.44f, bowlTopY + (bowlBottomY - bowlTopY) * 0.72f, bowlWidth * 0.22f, bowlBottomY - 0.6f * density, 0f, bowlBottomY - 0.6f * density)
            cubicTo(-bowlWidth * 0.22f, bowlBottomY - 0.6f * density, -bowlWidth * 0.44f, bowlTopY + (bowlBottomY - bowlTopY) * 0.72f, -bowlWidth * 0.44f, liquidTopY)
            close()
        }
        val liquidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, liquidTopY, 0f, bowlBottomY, Color.rgb(255, 245, 157), Color.rgb(230, 161, 0), Shader.TileMode.CLAMP)
        }
        drawPath(liquidPath, liquidPaint)

        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 0.9f * density
            strokeCap = Paint.Cap.ROUND
        }
        drawPath(bowlPath, outlinePaint)
        drawLine(0f, bowlBottomY, 0f, baseY, outlinePaint)
        drawLine(-bowlWidth * 0.36f, baseY, bowlWidth * 0.36f, baseY, outlinePaint)

        val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(225, 255, 248, 225) }
        drawCircle(bowlWidth * 0.14f, bowlTopY - glassHeight * 0.08f, 0.9f * density, bubblePaint)
        drawCircle(-bowlWidth * 0.12f, bowlTopY - glassHeight * 0.16f, 0.75f * density, bubblePaint)
        drawCircle(bowlWidth * 0.04f, bowlTopY - glassHeight * 0.24f, 1.0f * density, bubblePaint)
    }
}

// =========================================================================
// REYES MAGOS (Widget estático: corona en la 'b' + Estrella de Oriente)
// =========================================================================

private fun drawWidgetFourPointStar(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    outerRadius: Float,
    color: Int,
    alpha: Int,
    hasDiagonalRays: Boolean
) {
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cx, cy, outerRadius * 1.55f,
            Color.argb((alpha * 0.36f).toInt(), Color.red(color), Color.green(color), Color.blue(color)),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(cx, cy, outerRadius * 1.55f, haloPaint)

    if (hasDiagonalRays) {
        val diag = outerRadius * 0.52f
        val diagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb((alpha * 0.72f).toInt(), Color.red(color), Color.green(color), Color.blue(color))
            strokeWidth = (outerRadius * 0.14f).coerceAtLeast(0.8f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx - diag, cy - diag, cx + diag, cy + diag, diagPaint)
        canvas.drawLine(cx + diag, cy - diag, cx - diag, cy + diag, diagPaint)
    }

    val inner = outerRadius * 0.22f
    val path = Path().apply {
        moveTo(cx, cy - outerRadius)
        quadTo(cx + inner * 0.4f, cy - inner * 0.4f, cx + outerRadius, cy)
        quadTo(cx + inner * 0.4f, cy + inner * 0.4f, cx, cy + outerRadius)
        quadTo(cx - inner * 0.4f, cy + inner * 0.4f, cx - outerRadius, cy)
        quadTo(cx - inner * 0.4f, cy - inner * 0.4f, cx, cy - outerRadius)
        close()
    }
    val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }
    canvas.drawPath(path, starPaint)
    starPaint.color = Color.argb(alpha, 255, 255, 255)
    canvas.drawCircle(cx, cy, outerRadius * 0.20f, starPaint)
}

private fun drawWidgetStarOfEast(
    canvas: Canvas,
    startX: Float,
    topY: Float,
    width: Float,
    height: Float,
    density: Float
) {
    val starX = startX + width * 0.03f
    val starY = topY - 3.0f * density
    val trailPath = Path().apply {
        moveTo(startX + width * 1.08f, topY + height * 0.56f)
        cubicTo(
            startX + width * 0.74f, topY + height * 0.62f,
            startX + width * 0.42f, topY - 2.0f * density,
            starX, starY
        )
    }
    val glowTrail = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 4.2f * density
        shader = LinearGradient(
            startX + width * 1.08f, topY + height * 0.65f,
            starX, starY,
            intArrayOf(Color.TRANSPARENT, Color.argb(35, 124, 77, 255), Color.argb(80, 255, 213, 79), Color.argb(120, 255, 248, 225)),
            null,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawPath(trailPath, glowTrail)

    val coreTrail = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 1.2f * density
        shader = LinearGradient(
            startX + width * 1.08f, topY + height * 0.65f,
            starX, starY,
            intArrayOf(Color.TRANSPARENT, Color.argb(65, 255, 224, 130), Color.argb(130, 255, 255, 255)),
            null,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawPath(trailPath, coreTrail)

    drawWidgetFourPointStar(canvas, startX + width * 0.26f, topY - 2.2f * density, 2.2f * density, Color.rgb(255, 245, 157), 190, false)
    drawWidgetFourPointStar(canvas, startX + width * 0.68f, topY + 0.5f * density, 2.0f * density, Color.rgb(128, 222, 234), 170, false)
    drawWidgetFourPointStar(canvas, starX, starY, 6.2f * density, Color.rgb(255, 243, 196), 245, true)
}

private fun drawWidgetRoyalCrown(
    canvas: Canvas,
    anchorX: Float,
    anchorY: Float,
    crownWidth: Float,
    density: Float
) {
    val crownHeight = crownWidth * 0.72f
    canvas.withSave {
        translate(anchorX, anchorY)
        rotate(17f)

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 0, 0, 0) }
        drawOval(RectF(-crownWidth * 0.46f, -crownHeight * 0.06f, crownWidth * 0.46f, crownHeight * 0.16f), shadowPaint)

        val velvetPath = Path().apply {
            moveTo(-crownWidth * 0.36f, -crownHeight * 0.14f)
            quadTo(0f, -crownHeight * 0.95f, crownWidth * 0.36f, -crownHeight * 0.14f)
            close()
        }
        val velvetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, -crownHeight * 0.85f, 0f, -crownHeight * 0.12f, Color.rgb(198, 40, 40), Color.rgb(123, 16, 32), Shader.TileMode.CLAMP)
        }
        drawPath(velvetPath, velvetPaint)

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
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                -crownWidth * 0.4f, -crownHeight,
                crownWidth * 0.4f, 0f,
                intArrayOf(Color.rgb(255, 245, 157), Color.rgb(255, 202, 40), Color.rgb(230, 145, 0)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        drawPath(crownPath, goldPaint)

        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, 255, 253, 231)
            style = Paint.Style.STROKE
            strokeWidth = 0.6f * density
        }
        drawPath(crownPath, outlinePaint)

        val pearlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 245, 157) }
        val pearlR = crownWidth * 0.085f
        drawCircle(-crownWidth * 0.48f, -crownHeight * 0.76f, pearlR, pearlPaint)
        drawCircle(0f, -crownHeight * 0.98f, pearlR, pearlPaint)
        drawCircle(crownWidth * 0.48f, -crownHeight * 0.76f, pearlR, pearlPaint)

        val gemY = -crownHeight * 0.20f
        val gemR = crownWidth * 0.09f
        val gemPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        gemPaint.color = Color.rgb(41, 182, 246)
        drawCircle(-crownWidth * 0.24f, gemY, gemR, gemPaint)
        gemPaint.color = Color.rgb(255, 23, 68)
        drawCircle(0f, gemY - crownHeight * 0.04f, gemR * 1.15f, gemPaint)
        gemPaint.color = Color.rgb(0, 230, 118)
        drawCircle(crownWidth * 0.24f, gemY, gemR, gemPaint)
    }
}
