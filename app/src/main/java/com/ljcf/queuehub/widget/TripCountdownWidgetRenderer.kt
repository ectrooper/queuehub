package com.ljcf.queuehub.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.view.WindowManager
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import com.ljcf.queuehub.R
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.CountdownBackgroundType
import com.ljcf.queuehub.data.CountdownCalculator
import com.ljcf.queuehub.data.CountdownDisplayStyle
import com.ljcf.queuehub.data.CountdownFontStyle
import com.ljcf.queuehub.data.CountdownFrameStyle
import com.ljcf.queuehub.data.CountdownStatus
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.data.TripCountdownEvent
import com.ljcf.queuehub.data.TripCountdownImageStore
import com.ljcf.queuehub.data.TripCountdownPresets
import com.ljcf.queuehub.data.getStatsBannerRes
import com.ljcf.queuehub.ui.components.CountdownContrastHelper
import java.io.File
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Reglas puras de presupuesto de memoria para bitmaps de RemoteViews (Android 17: tope 6 * W * H).
 */
object TripCountdownWidgetBudget {
    const val MIN_CARD_PX = 180
    const val MAX_CARD_PX = 520
    const val BYTES_PER_ARGB_8888_PIXEL = 4
    private const val DEFAULT_SAFE_BUDGET_FRACTION = 0.50

    /**
     * Límite máximo de bytes de bitmap en RemoteViews según la pantalla del dispositivo: 6 * W * H.
     */
    fun calculateWidgetMemoryCapBytes(screenWidthPx: Int, screenHeightPx: Int): Long {
        val safeW = screenWidthPx.coerceAtLeast(1).toLong()
        val safeH = screenHeightPx.coerceAtLeast(1).toLong()
        return 6L * safeW * safeH
    }

    /**
     * Determina el lado en píxeles de la tarjeta cuadrada 2×2 acotado al tamaño real del widget
     * y garantizando que el bitmap final queda holgadamente por debajo del límite 6 * W * H.
     */
    fun resolveSquareBitmapSizePx(
        targetWidthPx: Int,
        targetHeightPx: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        maxPreferredPx: Int = MAX_CARD_PX,
        bytesPerPixel: Int = BYTES_PER_ARGB_8888_PIXEL,
        budgetFraction: Double = DEFAULT_SAFE_BUDGET_FRACTION
    ): Int {
        val desiredRaw = when {
            targetWidthPx > 0 && targetHeightPx > 0 -> min(targetWidthPx, targetHeightPx)
            targetWidthPx > 0 -> targetWidthPx
            targetHeightPx > 0 -> targetHeightPx
            else -> maxPreferredPx
        }
        val clampedDesired = desiredRaw.coerceIn(MIN_CARD_PX, maxPreferredPx.coerceAtLeast(MIN_CARD_PX))

        val capBytes = calculateWidgetMemoryCapBytes(screenWidthPx, screenHeightPx)
        val allowedBytes = (capBytes * budgetFraction.coerceIn(0.1, 0.9)).toLong().coerceAtLeast(1L)
        val safeBpp = bytesPerPixel.coerceAtLeast(1).toLong()
        val maxSideByMemory = floor(sqrt((allowedBytes / safeBpp).toDouble())).toInt().coerceAtLeast(64)

        return min(clampedDesired, maxSideByMemory)
    }

    /**
     * Calcula el factor inSampleSize (potencia de 2) para decodificar imágenes fuente sin picos de RAM.
     */
    fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, reqWidth: Int, reqHeight: Int): Int {
        if (srcWidth <= 0 || srcHeight <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
        var inSampleSize = 1
        if (srcHeight > reqHeight || srcWidth > reqWidth) {
            val halfHeight = srcHeight / 2
            val halfWidth = srcWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}

/**
 * Motor Canvas de renderizado 1:1 con [com.ljcf.queuehub.ui.components.TripCountdownCard2x2].
 * Produce un único Bitmap cuadrado optimizado con soporte completo para las 6 tipografías,
 * los 5 marcos, los 4 tipos de fondo (incluyendo foto personalizada) y contraste WCAG 2.1.
 */
object TripCountdownWidgetRenderer {

    private const val REFERENCE_CARD_DP = 162f

    private data class ResolvedTypefaces(
        val number: Typeface,
        val label: Typeface
    )

    fun resolveDeviceScreenSizePx(context: Context): Pair<Int, Int> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val wm = context.getSystemService(WindowManager::class.java)
                val bounds = wm?.currentWindowMetrics?.bounds
                if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                    return bounds.width() to bounds.height()
                }
            }
            val dm = context.resources.displayMetrics
            dm.widthPixels.coerceAtLeast(320) to dm.heightPixels.coerceAtLeast(480)
        } catch (_: Exception) {
            1080 to 1920
        }
    }

    fun renderEventCard(
        context: Context,
        event: TripCountdownEvent,
        lang: AppLanguage,
        targetWidthPx: Int,
        targetHeightPx: Int
    ): Bitmap {
        val screenSize = resolveDeviceScreenSizePx(context)
        val sizePx = TripCountdownWidgetBudget.resolveSquareBitmapSizePx(
            targetWidthPx = targetWidthPx,
            targetHeightPx = targetHeightPx,
            screenWidthPx = screenSize.first,
            screenHeightPx = screenSize.second
        )
        val u = sizePx / REFERENCE_CARD_DP
        val bitmap = createBitmap(sizePx, sizePx)
        val canvas = Canvas(bitmap)

        val park = event.resolveParkOrNull()
        val bannerRes = park?.getStatsBannerRes()
        val customImageFile = if (event.isCustomPark() && event.backgroundType == CountdownBackgroundType.CUSTOM_IMAGE) {
            TripCountdownImageStore.resolveImageFile(context, event.customImageFileName)
        } else {
            null
        }
        val effectiveBackgroundType = when (event.backgroundType) {
            CountdownBackgroundType.PARK_IMAGE ->
                if (bannerRes == null) CountdownBackgroundType.GRADIENT else CountdownBackgroundType.PARK_IMAGE
            CountdownBackgroundType.CUSTOM_IMAGE ->
                if (customImageFile == null) CountdownBackgroundType.GRADIENT else CountdownBackgroundType.CUSTOM_IMAGE
            else -> event.backgroundType
        }

        val sampledLuminance = when (effectiveBackgroundType) {
            CountdownBackgroundType.PARK_IMAGE ->
                bannerRes?.let { CountdownContrastHelper.sampleDrawableLuminance(context, it) }
            CountdownBackgroundType.CUSTOM_IMAGE ->
                customImageFile?.let { CountdownContrastHelper.sampleFileLuminance(it) }
            else -> null
        }

        val resolvedColors = CountdownContrastHelper.resolveColors(
            backgroundType = effectiveBackgroundType,
            backgroundPresetId = event.backgroundPresetId,
            textColorMode = event.textColorMode,
            customTextColorHex = event.customTextColorHex,
            sampledImageLuminance = sampledLuminance
        )

        val primaryColor = resolvedColors.primaryTextColor.toArgb()
        val secondaryColor = resolvedColors.secondaryTextColor.toArgb()
        val badgeBgColor = resolvedColors.badgeBgColor.toArgb()
        val isPhotoBg = effectiveBackgroundType == CountdownBackgroundType.PARK_IMAGE ||
            effectiveBackgroundType == CountdownBackgroundType.CUSTOM_IMAGE
        val applyShadow = isPhotoBg || resolvedColors.isDarkBackground
        val shadowColor = if (resolvedColors.isDarkBackground) {
            Color.argb(140, 0, 0, 0)
        } else {
            Color.argb(115, 255, 255, 255)
        }

        val cardRect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val cornerRadius = 24f * u
        val clipPath = Path().apply {
            addRoundRect(cardRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }

        canvas.withClip(clipPath) {
            // 1. Capa de fondo
            drawBackground(
                context = context,
                canvas = this,
                sizePx = sizePx,
                effectiveBackgroundType = effectiveBackgroundType,
                backgroundPresetId = event.backgroundPresetId,
                bannerRes = bannerRes,
                customImageFile = customImageFile,
                scrimArgb = resolvedColors.imageScrimColor.toArgb()
            )

            // 2. Marco exterior + marco doble interior
            drawFrame(
                canvas = this,
                sizePx = sizePx,
                u = u,
                cornerRadius = cornerRadius,
                frameStyle = event.frameStyle,
                primaryColor = primaryColor
            )

            val typefaces = resolveTypefaces(context, event.fontStyle)
            val displayTitle = event.resolveDisplayName(
                TranslationProvider.translate("COUNTDOWN_CUSTOM_PARK_OPTION", lang)
            )

            // 3. Cabecera (pill con logo de parque o icono Días para.... + título)
            val headerBottomY = drawHeaderPill(
                context = context,
                canvas = this,
                sizePx = sizePx,
                u = u,
                parkLogoRes = park?.logoRes,
                title = displayTitle,
                badgeBgColor = badgeBgColor,
                primaryColor = primaryColor,
                isDarkBackground = resolvedColors.isDarkBackground,
                labelTypeface = typefaces.label,
                applyShadow = applyShadow,
                shadowColor = shadowColor
            )

            // 4. Pie (pill con fecha formateada)
            val formattedDate = CountdownCalculator.formatDisplayDate(event.targetDateIso, lang, shortMonth = true)
            val footerTopY = drawFooterDatePill(
                canvas = this,
                sizePx = sizePx,
                u = u,
                formattedDate = formattedDate,
                badgeBgColor = badgeBgColor,
                secondaryColor = secondaryColor,
                labelTypeface = typefaces.label,
                applyShadow = applyShadow,
                shadowColor = shadowColor
            )

            // 5. Bloque central: cuenta atrás
            val countdown = CountdownCalculator.calculate(event.targetDateIso)
            drawCenterCountdown(
                canvas = this,
                sizePx = sizePx,
                u = u,
                topBoundY = headerBottomY,
                bottomBoundY = footerTopY,
                event = event,
                countdown = countdown,
                lang = lang,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                typefaces = typefaces,
                applyShadow = applyShadow,
                shadowColor = shadowColor
            )
        }
        return bitmap
    }

    /**
     * Renderiza una tarjeta elegante cuando el evento vinculado se eliminó o aún no hay selección.
     */
    fun renderPlaceholderCard(
        context: Context,
        lang: AppLanguage,
        isDeletedEvent: Boolean,
        targetWidthPx: Int,
        targetHeightPx: Int
    ): Bitmap {
        val screenSize = resolveDeviceScreenSizePx(context)
        val sizePx = TripCountdownWidgetBudget.resolveSquareBitmapSizePx(
            targetWidthPx = targetWidthPx,
            targetHeightPx = targetHeightPx,
            screenWidthPx = screenSize.first,
            screenHeightPx = screenSize.second
        )
        val u = sizePx / REFERENCE_CARD_DP
        val bitmap = createBitmap(sizePx, sizePx)
        val canvas = Canvas(bitmap)

        val cardRect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val cornerRadius = 24f * u
        val clipPath = Path().apply {
            addRoundRect(cardRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }

        canvas.withClip(clipPath) {
            // Fondo degradado noche Queue Hub
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                    "#0E1226".toColorInt(),
                    "#242B54".toColorInt(),
                    Shader.TileMode.CLAMP
                )
            }
            drawRect(cardRect, bgPaint)

            // Borde dorado sutil
            val borderWidth = 1.8f * u
            val halfBorder = borderWidth / 2f
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = borderWidth
                color = Color.argb(190, 255, 213, 79)
            }
            drawRoundRect(
                RectF(halfBorder, halfBorder, sizePx - halfBorder, sizePx - halfBorder),
                (cornerRadius - halfBorder).coerceAtLeast(0f),
                (cornerRadius - halfBorder).coerceAtLeast(0f),
                borderPaint
            )

            // Icono superior en círculo
            val iconCircleRadius = 20f * u
            val iconCenterY = 44f * u
            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(38, 255, 213, 79)
            }
            drawCircle(sizePx / 2f, iconCenterY, iconCircleRadius, circlePaint)
            drawTintedDrawable(
                context = context,
                canvas = this,
                resId = R.drawable.ico_dias_para_256,
                centerX = sizePx / 2f,
                centerY = iconCenterY,
                size = 24f * u,
                tintColor = "#FFD54F".toColorInt()
            )

            val typefaces = resolveTypefaces(context, CountdownFontStyle.OUTFIT_EXTRABOLD)
            val titleText = TranslationProvider.translate(
                if (isDeletedEvent) "COUNTDOWN_WIDGET_DELETED_TITLE" else "COUNTDOWN_TITLE",
                lang
            )
            val subtitleText = TranslationProvider.translate(
                if (isDeletedEvent) "COUNTDOWN_WIDGET_DELETED_SUBTITLE" else "COUNTDOWN_WIDGET_EMPTY_SUBTITLE",
                lang
            )

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = typefaces.number
                textSize = 13.5f * u
                textAlign = Paint.Align.CENTER
            }
            val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(215, 255, 213, 79)
                typeface = typefaces.label
                textSize = 10.5f * u
                textAlign = Paint.Align.CENTER
            }

            val maxTextWidth = (sizePx - 28f * u).roundToInt().coerceAtLeast(40)
            drawMultilineCentered(
                canvas = this,
                text = titleText,
                paint = titlePaint,
                centerX = sizePx / 2f,
                topY = 74f * u,
                maxWidthPx = maxTextWidth
            )
            drawMultilineCentered(
                canvas = this,
                text = subtitleText,
                paint = subtitlePaint,
                centerX = sizePx / 2f,
                topY = 112f * u,
                maxWidthPx = maxTextWidth
            )
        }
        return bitmap
    }

    private fun drawBackground(
        context: Context,
        canvas: Canvas,
        sizePx: Int,
        effectiveBackgroundType: CountdownBackgroundType,
        backgroundPresetId: String,
        @DrawableRes bannerRes: Int?,
        customImageFile: File?,
        scrimArgb: Int
    ) {
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        when (effectiveBackgroundType) {
            CountdownBackgroundType.SOLID -> {
                val solid = TripCountdownPresets.findSolid(backgroundPresetId)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = solid.colorHex.toInt()
                }
                canvas.drawRect(rect, paint)
            }
            CountdownBackgroundType.GRADIENT -> {
                drawGradientFallback(canvas, rect, backgroundPresetId)
            }
            CountdownBackgroundType.PARK_IMAGE -> {
                val decoded = bannerRes?.let { decodeSampledDrawable(context, it, sizePx, sizePx) }
                if (decoded != null) {
                    drawCenterCropBitmap(canvas, decoded, rect)
                    decoded.recycle()
                    drawPhotoScrim(canvas, rect, scrimArgb)
                } else {
                    drawGradientFallback(canvas, rect, backgroundPresetId)
                }
            }
            CountdownBackgroundType.CUSTOM_IMAGE -> {
                val decoded = customImageFile?.let { decodeSampledFile(it, sizePx, sizePx) }
                if (decoded != null) {
                    drawCenterCropBitmap(canvas, decoded, rect)
                    decoded.recycle()
                    drawPhotoScrim(canvas, rect, scrimArgb)
                } else {
                    drawGradientFallback(canvas, rect, backgroundPresetId)
                }
            }
        }
    }

    private fun drawGradientFallback(canvas: Canvas, rect: RectF, presetId: String) {
        val grad = TripCountdownPresets.findGradient(presetId)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, rect.width(), rect.height(),
                grad.startColorHex.toInt(),
                grad.endColorHex.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, paint)
    }

    private fun drawPhotoScrim(canvas: Canvas, rect: RectF, scrimArgb: Int) {
        val baseAlpha = Color.alpha(scrimArgb)
        val r = Color.red(scrimArgb)
        val g = Color.green(scrimArgb)
        val b = Color.blue(scrimArgb)

        val topAlpha = (baseAlpha * 0.85f).roundToInt().coerceIn(0, 255)
        val bottomAlpha = min((baseAlpha * 1.25f).roundToInt(), (255 * 0.78f).roundToInt()).coerceIn(0, 255)

        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, rect.height(),
                intArrayOf(
                    Color.argb(topAlpha, r, g, b),
                    Color.argb(baseAlpha, r, g, b),
                    Color.argb(bottomAlpha, r, g, b)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, scrimPaint)
    }

    private fun drawFrame(
        canvas: Canvas,
        sizePx: Int,
        u: Float,
        cornerRadius: Float,
        frameStyle: CountdownFrameStyle,
        primaryColor: Int
    ) {
        when (frameStyle) {
            CountdownFrameStyle.NONE -> Unit
            CountdownFrameStyle.THIN -> {
                val stroke = 1.5f * u
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                    color = withAlpha(primaryColor, 0.45f)
                }
                drawInsetRoundRect(canvas, sizePx, stroke / 2f, cornerRadius - stroke / 2f, paint)
            }
            CountdownFrameStyle.GOLD -> {
                val stroke = 2.0f * u
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                    color = "#FFD54F".toColorInt()
                }
                drawInsetRoundRect(canvas, sizePx, stroke / 2f, cornerRadius - stroke / 2f, paint)
            }
            CountdownFrameStyle.DOUBLE -> {
                val outerStroke = 1.5f * u
                val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = outerStroke
                    color = withAlpha("#FFD54F".toColorInt(), 0.85f)
                }
                drawInsetRoundRect(canvas, sizePx, outerStroke / 2f, cornerRadius - outerStroke / 2f, outerPaint)

                val innerStroke = 1.0f * u
                val innerInset = 5f * u + innerStroke / 2f
                val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = innerStroke
                    color = withAlpha(primaryColor, 0.45f)
                }
                drawInsetRoundRect(canvas, sizePx, innerInset, 19f * u, innerPaint)
            }
            CountdownFrameStyle.GLOW -> {
                val stroke = 2.5f * u
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                    shader = LinearGradient(
                        0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                        intArrayOf(
                            "#FFE58F".toColorInt(),
                            "#FFD54F".toColorInt(),
                            "#B38728".toColorInt(),
                            "#FFE58F".toColorInt()
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                drawInsetRoundRect(canvas, sizePx, stroke / 2f, cornerRadius - stroke / 2f, paint)
            }
        }
    }

    private fun drawInsetRoundRect(
        canvas: Canvas,
        sizePx: Int,
        inset: Float,
        radius: Float,
        paint: Paint
    ) {
        val r = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val safeRadius = radius.coerceAtLeast(0f)
        canvas.drawRoundRect(r, safeRadius, safeRadius, paint)
    }

    private fun drawHeaderPill(
        context: Context,
        canvas: Canvas,
        sizePx: Int,
        u: Float,
        @DrawableRes parkLogoRes: Int?,
        title: String,
        badgeBgColor: Int,
        primaryColor: Int,
        isDarkBackground: Boolean,
        labelTypeface: Typeface,
        applyShadow: Boolean,
        shadowColor: Int
    ): Float {
        val outerPad = 12f * u
        val pillRight = sizePx - outerPad
        val iconSize = 20f * u
        val vertPad = 5f * u
        val horizPad = 7f * u
        val gap = 6f * u
        val pillHeight = iconSize + vertPad * 2f
        val pillBottom = outerPad + pillHeight
        val pillRadius = 12f * u

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeBgColor
        }
        canvas.drawRoundRect(RectF(outerPad, outerPad, pillRight, pillBottom), pillRadius, pillRadius, pillPaint)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            typeface = labelTypeface
            textSize = 11f * u
            if (applyShadow) {
                setShadowLayer(2.2f * u, 0f, 0.8f * u, shadowColor)
            }
        }

        val maxInnerWidth = (pillRight - outerPad) - horizPad * 2f
        val maxTextWidth = (maxInnerWidth - iconSize - gap).coerceAtLeast(16f * u)
        val ellipsizedTitle = TextUtils.ellipsize(title, textPaint, maxTextWidth, TextUtils.TruncateAt.END).toString()
        val textWidth = textPaint.measureText(ellipsizedTitle)

        val totalContentWidth = iconSize + gap + textWidth
        val contentStartX = (outerPad + pillRight) / 2f - totalContentWidth / 2f
        val centerY = (outerPad + pillBottom) / 2f

        val iconCenterX = contentStartX + iconSize / 2f
        val iconRadius = iconSize / 2f

        if (parkLogoRes != null) {
            // Fondo blanco circular + logo del parque recortado en círculo
            val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawCircle(iconCenterX, centerY, iconRadius, whitePaint)

            val logoSizePx = iconSize.roundToInt().coerceAtLeast(24)
            val logoBmp = decodeSampledDrawable(context, parkLogoRes, logoSizePx, logoSizePx)
            if (logoBmp != null) {
                val circleClip = Path().apply {
                    addCircle(iconCenterX, centerY, iconRadius, Path.Direction.CW)
                }
                canvas.withClip(circleClip) {
                    drawCenterCropBitmap(
                        this,
                        logoBmp,
                        RectF(iconCenterX - iconRadius, centerY - iconRadius, iconCenterX + iconRadius, centerY + iconRadius)
                    )
                }
                logoBmp.recycle()
            }
        } else {
            val circleBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDarkBackground) Color.argb(36, 255, 255, 255) else Color.argb(20, 0, 0, 0)
            }
            canvas.drawCircle(iconCenterX, centerY, iconRadius, circleBgPaint)
            drawTintedDrawable(
                context = context,
                canvas = canvas,
                resId = R.drawable.ico_dias_para_256,
                centerX = iconCenterX,
                centerY = centerY,
                size = 13f * u,
                tintColor = primaryColor
            )
        }

        val textX = contentStartX + iconSize + gap
        val textBaseline = centerY - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(ellipsizedTitle, textX, textBaseline, textPaint)

        return pillBottom
    }

    private fun drawFooterDatePill(
        canvas: Canvas,
        sizePx: Int,
        u: Float,
        formattedDate: String,
        badgeBgColor: Int,
        secondaryColor: Int,
        labelTypeface: Typeface,
        applyShadow: Boolean,
        shadowColor: Int
    ): Float {
        val outerPad = 12f * u
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            typeface = labelTypeface
            textSize = 10f * u
            textAlign = Paint.Align.CENTER
            if (applyShadow) {
                setShadowLayer(2.0f * u, 0f, 0.7f * u, shadowColor)
            }
        }
        val maxTextWidth = sizePx - outerPad * 2f - 16f * u
        val ellipsized = TextUtils.ellipsize(formattedDate, textPaint, maxTextWidth, TextUtils.TruncateAt.END).toString()
        val textWidth = textPaint.measureText(ellipsized)
        val fm = textPaint.fontMetrics
        val textHeight = fm.descent - fm.ascent

        val pillWidth = textWidth + 16f * u
        val pillHeight = max(textHeight + 6f * u, 18f * u)
        val pillBottom = sizePx - outerPad
        val pillTop = pillBottom - pillHeight
        val pillLeft = (sizePx - pillWidth) / 2f
        val pillRight = pillLeft + pillWidth
        val pillRadius = 10f * u

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeBgColor
        }
        canvas.drawRoundRect(RectF(pillLeft, pillTop, pillRight, pillBottom), pillRadius, pillRadius, pillPaint)

        val centerY = (pillTop + pillBottom) / 2f
        val baseline = centerY - (fm.descent + fm.ascent) / 2f
        canvas.drawText(ellipsized, sizePx / 2f, baseline, textPaint)

        return pillTop
    }

    private fun drawCenterCountdown(
        canvas: Canvas,
        sizePx: Int,
        u: Float,
        topBoundY: Float,
        bottomBoundY: Float,
        event: TripCountdownEvent,
        countdown: com.ljcf.queuehub.data.CountdownResult,
        lang: AppLanguage,
        primaryColor: Int,
        secondaryColor: Int,
        typefaces: ResolvedTypefaces,
        applyShadow: Boolean,
        shadowColor: Int
    ) {
        val centerY = (topBoundY + bottomBoundY) / 2f
        val centerX = sizePx / 2f
        val innerWidth = sizePx - 24f * u

        fun createPaint(
            color: Int,
            typeface: Typeface,
            sizeSp: Float,
            align: Paint.Align = Paint.Align.CENTER
        ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.typeface = typeface
            this.textSize = sizeSp * u
            this.textAlign = align
            if (applyShadow) {
                setShadowLayer(2.5f * u, 0f, 1.0f * u, shadowColor)
            }
        }

        when (countdown.status) {
            CountdownStatus.TODAY -> {
                val badgeText = TranslationProvider.translate("COUNTDOWN_TODAY_BADGE", lang)
                val enjoyText = TranslationProvider.translate(event.todaySubtitleKey(), lang)

                val numberPaint = createPaint(primaryColor, typefaces.number, 28f)
                fitTextToWidth(numberPaint, badgeText, innerWidth, minSizePx = 16f * u)
                val labelPaint = createPaint(secondaryColor, typefaces.label, 11f)

                val numH = numberPaint.descent() - numberPaint.ascent()
                val lblH = labelPaint.descent() - labelPaint.ascent()
                val gap = 2f * u
                val totalH = numH + gap + lblH
                val startY = centerY - totalH / 2f

                canvas.drawText(badgeText, centerX, startY - numberPaint.ascent(), numberPaint)
                val ellipsizedEnjoy = TextUtils.ellipsize(enjoyText, labelPaint, innerWidth, TextUtils.TruncateAt.END).toString()
                canvas.drawText(ellipsizedEnjoy, centerX, startY + numH + gap - labelPaint.ascent(), labelPaint)
            }

            CountdownStatus.PAST -> {
                val pastText = TranslationProvider.translate("COUNTDOWN_PAST_BADGE", lang)
                val pastPaint = createPaint(primaryColor, typefaces.number, 18f)
                val layout = buildStaticLayout(pastText, pastPaint, innerWidth.roundToInt().coerceAtLeast(32))
                val startY = centerY - layout.height / 2f
                canvas.withTranslation(centerX - layout.width / 2f, startY) {
                    layout.draw(this)
                }
            }

            CountdownStatus.UPCOMING -> {
                val showMonthsAndDays =
                    event.displayStyle == CountdownDisplayStyle.MONTHS_AND_DAYS && countdown.months > 0

                if (showMonthsAndDays) {
                    val monthLabel = if (countdown.months == 1) {
                        TranslationProvider.translate("COUNTDOWN_UNIT_MONTH_SINGULAR", lang)
                    } else {
                        TranslationProvider.translate("COUNTDOWN_UNIT_MONTH_PLURAL", lang)
                    }
                    val dayLabel = if (countdown.remainingDays == 1) {
                        TranslationProvider.translate("COUNTDOWN_UNIT_DAY_SINGULAR", lang)
                    } else {
                        TranslationProvider.translate("COUNTDOWN_UNIT_DAY_PLURAL", lang)
                    }

                    if (countdown.remainingDays > 0) {
                        val bothDoubleDigit = countdown.months >= 10 && countdown.remainingDays >= 10
                        val numSp = if (bothDoubleDigit) 34f else 38f
                        val numPaint = createPaint(primaryColor, typefaces.number, numSp)
                        val lblPaint = createPaint(secondaryColor, typefaces.label, 11.5f)

                        val dividerW = 1.2f * u
                        val dividerMargin = 4f * u
                        val rowPadding = 2f * u
                        val usableRowWidth = innerWidth - rowPadding * 2f
                        val colWidth = (usableRowWidth - dividerW - dividerMargin * 2f) / 2f
                        val leftColCenterX = 12f * u + rowPadding + colWidth / 2f
                        val rightColCenterX = sizePx - 12f * u - rowPadding - colWidth / 2f

                        val monthsStr = countdown.months.toString()
                        val daysStr = countdown.remainingDays.toString()
                        // Ajuste fino solo si alguna cifra desbordase la columna
                        fitTextToWidth(numPaint, monthsStr, colWidth - 2f * u, minSizePx = 22f * u)
                        fitTextToWidth(numPaint, daysStr, colWidth - 2f * u, minSizePx = 22f * u)

                        val numVisualH = -numPaint.ascent() + numPaint.descent() * 0.45f
                        val lblH = lblPaint.descent() - lblPaint.ascent()
                        val gap = 1f * u
                        val totalH = numVisualH + gap + lblH
                        val blockTopY = centerY - totalH / 2f
                        val numBaseline = blockTopY - numPaint.ascent()
                        val lblBaseline = blockTopY + numVisualH + gap - lblPaint.ascent()

                        canvas.drawText(monthsStr, leftColCenterX, numBaseline, numPaint)
                        val ellipMonth = TextUtils.ellipsize(monthLabel, lblPaint, colWidth, TextUtils.TruncateAt.END).toString()
                        canvas.drawText(ellipMonth, leftColCenterX, lblBaseline, lblPaint)

                        // Separador vertical central
                        val dividerH = 34f * u
                        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = withAlpha(primaryColor, 0.28f)
                        }
                        canvas.drawRect(
                            centerX - dividerW / 2f,
                            centerY - dividerH / 2f,
                            centerX + dividerW / 2f,
                            centerY + dividerH / 2f,
                            dividerPaint
                        )

                        canvas.drawText(daysStr, rightColCenterX, numBaseline, numPaint)
                        val ellipDay = TextUtils.ellipsize(dayLabel, lblPaint, colWidth, TextUtils.TruncateAt.END).toString()
                        canvas.drawText(ellipDay, rightColCenterX, lblBaseline, lblPaint)
                    } else {
                        drawSingleNumberBlock(
                            canvas = canvas,
                            centerX = centerX,
                            centerY = centerY,
                            maxWidth = innerWidth,
                            numberText = countdown.months.toString(),
                            unitLabel = monthLabel,
                            numberPaint = createPaint(primaryColor, typefaces.number, 40f),
                            labelPaint = createPaint(secondaryColor, typefaces.label, 12f),
                            u = u
                        )
                    }
                } else {
                    val dayLabel = if (countdown.totalDays == 1) {
                        TranslationProvider.translate("COUNTDOWN_UNIT_DAY_SINGULAR", lang)
                    } else {
                        TranslationProvider.translate("COUNTDOWN_UNIT_DAY_PLURAL", lang)
                    }
                    val numSp = if (countdown.totalDays >= 1000) 32f else 42f
                    drawSingleNumberBlock(
                        canvas = canvas,
                        centerX = centerX,
                        centerY = centerY,
                        maxWidth = innerWidth,
                        numberText = countdown.totalDays.toString(),
                        unitLabel = dayLabel,
                        numberPaint = createPaint(primaryColor, typefaces.number, numSp),
                        labelPaint = createPaint(secondaryColor, typefaces.label, 12f),
                        u = u
                    )
                }
            }
        }
    }

    private fun drawSingleNumberBlock(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        maxWidth: Float,
        numberText: String,
        unitLabel: String,
        numberPaint: TextPaint,
        labelPaint: TextPaint,
        u: Float
    ) {
        fitTextToWidth(numberPaint, numberText, maxWidth, minSizePx = 22f * u)
        val numVisualH = -numberPaint.ascent() + numberPaint.descent() * 0.4f
        val lblH = labelPaint.descent() - labelPaint.ascent()
        val gap = 1f * u
        val totalH = numVisualH + gap + lblH
        val blockTopY = centerY - totalH / 2f

        canvas.drawText(numberText, centerX, blockTopY - numberPaint.ascent(), numberPaint)
        val ellipLabel = TextUtils.ellipsize(unitLabel, labelPaint, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipLabel, centerX, blockTopY + numVisualH + gap - labelPaint.ascent(), labelPaint)
    }

    private fun drawMultilineCentered(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        centerX: Float,
        topY: Float,
        maxWidthPx: Int
    ) {
        // StaticLayout con ALIGN_CENTER requiere textAlign = LEFT en el paint para no desplazar x
        val layoutPaint = TextPaint(paint).apply {
            textAlign = Paint.Align.LEFT
        }
        val layout = buildStaticLayout(text, layoutPaint, maxWidthPx)
        canvas.withTranslation(centerX - layout.width / 2f, topY) {
            layout.draw(this)
        }
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        widthPx: Int
    ): StaticLayout {
        val leftPaint = TextPaint(paint).apply { textAlign = Paint.Align.LEFT }
        return StaticLayout.Builder.obtain(text, 0, text.length, leftPaint, widthPx.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setMaxLines(2)
            .setIncludePad(false)
            .build()
    }

    private fun fitTextToWidth(paint: TextPaint, text: String, maxWidth: Float, minSizePx: Float) {
        var measured = paint.measureText(text)
        while (measured > maxWidth && paint.textSize > minSizePx) {
            paint.textSize = (paint.textSize - 1f).coerceAtLeast(minSizePx)
            measured = paint.measureText(text)
        }
    }

    private fun resolveTypefaces(context: Context, style: CountdownFontStyle): ResolvedTypefaces {
        fun loadFont(resId: Int, fallback: Typeface): Typeface = try {
            ResourcesCompat.getFont(context, resId) ?: fallback
        } catch (_: Exception) {
            fallback
        }

        return when (style) {
            CountdownFontStyle.OUTFIT_EXTRABOLD -> ResolvedTypefaces(
                number = loadFont(R.font.outfit_extrabold, Typeface.DEFAULT_BOLD),
                label = loadFont(R.font.outfit_semibold, Typeface.DEFAULT_BOLD)
            )
            CountdownFontStyle.OUTFIT_REGULAR -> ResolvedTypefaces(
                number = loadFont(R.font.outfit_semibold, Typeface.DEFAULT_BOLD),
                label = loadFont(R.font.outfit_medium, Typeface.DEFAULT)
            )
            CountdownFontStyle.OUTFIT_LIGHT -> ResolvedTypefaces(
                number = loadFont(R.font.outfit_light, Typeface.DEFAULT),
                label = loadFont(R.font.outfit_regular, Typeface.DEFAULT)
            )
            CountdownFontStyle.SERIF -> ResolvedTypefaces(
                number = Typeface.create(Typeface.SERIF, Typeface.BOLD),
                label = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            )
            CountdownFontStyle.MONOSPACE -> ResolvedTypefaces(
                number = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD),
                label = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            )
            CountdownFontStyle.CURSIVE -> ResolvedTypefaces(
                number = Typeface.create("cursive", Typeface.BOLD),
                label = Typeface.create("cursive", Typeface.BOLD)
            )
        }
    }

    private fun decodeSampledDrawable(
        context: Context,
        @DrawableRes resId: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                // Puede ser un VectorDrawable o XML drawable
                val drawable = ContextCompat.getDrawable(context, resId) ?: return null
                val bmp = createBitmap(reqWidth.coerceAtLeast(1), reqHeight.coerceAtLeast(1))
                val c = Canvas(bmp)
                drawable.setBounds(0, 0, c.width, c.height)
                drawable.draw(c)
                return bmp
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = TripCountdownWidgetBudget.calculateInSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    reqWidth,
                    reqHeight
                )
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSampledFile(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
        if (!file.exists() || !file.isFile) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = TripCountdownWidgetBudget.calculateInSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    reqWidth,
                    reqHeight
                )
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    private fun drawCenterCropBitmap(canvas: Canvas, source: Bitmap, dest: RectF) {
        val srcW = source.width.toFloat().coerceAtLeast(1f)
        val srcH = source.height.toFloat().coerceAtLeast(1f)
        val dstW = dest.width().coerceAtLeast(1f)
        val dstH = dest.height().coerceAtLeast(1f)

        val scale = max(dstW / srcW, dstH / srcH)
        val cropW = dstW / scale
        val cropH = dstH / scale
        val left = ((srcW - cropW) / 2f).roundToInt().coerceIn(0, source.width - 1)
        val top = ((srcH - cropH) / 2f).roundToInt().coerceIn(0, source.height - 1)
        val right = (left + cropW).roundToInt().coerceIn(left + 1, source.width)
        val bottom = (top + cropH).roundToInt().coerceIn(top + 1, source.height)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, Rect(left, top, right, bottom), dest, paint)
    }

    private fun drawTintedDrawable(
        context: Context,
        canvas: Canvas,
        @DrawableRes resId: Int,
        centerX: Float,
        centerY: Float,
        size: Float,
        tintColor: Int
    ) {
        val drawable = ContextCompat.getDrawable(context, resId)?.mutate() ?: return
        drawable.colorFilter = PorterDuffColorFilter(tintColor, PorterDuff.Mode.SRC_IN)
        val half = (size / 2f).roundToInt().coerceAtLeast(1)
        val cx = centerX.roundToInt()
        val cy = centerY.roundToInt()
        drawable.setBounds(cx - half, cy - half, cx + half, cy + half)
        drawable.draw(canvas)
    }

    private fun withAlpha(argb: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt()
        return Color.argb(a, Color.red(argb), Color.green(argb), Color.blue(argb))
    }
}
