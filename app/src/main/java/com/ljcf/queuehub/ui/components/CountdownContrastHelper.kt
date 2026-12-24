package com.ljcf.queuehub.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.get
import com.ljcf.queuehub.data.CountdownBackgroundType
import com.ljcf.queuehub.data.CountdownTextColorMode
import com.ljcf.queuehub.data.TripCountdownEvent
import com.ljcf.queuehub.data.TripCountdownPresets
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class ResolvedCountdownColors(
    val primaryTextColor: Color,
    val secondaryTextColor: Color,
    val badgeBgColor: Color,
    val isDarkBackground: Boolean,
    val imageScrimColor: Color,
    val wasContrastAutoAdjusted: Boolean
)

object CountdownContrastHelper {
    private const val MIN_READABLE_CONTRAST = 3.2
    private const val WHITE_HEX = 0xFFFFFFFFL
    private const val DARK_HEX = 0xFF131524L
    private const val GOLD_HEX = 0xFFFFD54FL
    private const val DARK_GOLD_HEX = 0xFF4A3700L

    private val imageLuminanceCache = ConcurrentHashMap<Int, Double>()
    private val fileLuminanceCache = ConcurrentHashMap<String, Double>()

    /**
     * Calcula la luminancia relativa WCAG 2.1 (0.0 = negro puro, 1.0 = blanco puro).
     */
    fun relativeLuminance(argbHex: Long): Double {
        val r = ((argbHex shr 16) and 0xFF) / 255.0
        val g = ((argbHex shr 8) and 0xFF) / 255.0
        val b = (argbHex and 0xFF) / 255.0

        fun linearize(channel: Double): Double =
            if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)

        return 0.2126 * linearize(r) + 0.7152 * linearize(g) + 0.0722 * linearize(b)
    }

    /**
     * Calcula la relación de contraste WCAG entre dos luminancias (rango 1.0 a 21.0).
     */
    fun contrastRatio(lumA: Double, lumB: Double): Double {
        val lighter = max(lumA, lumB)
        val darker = min(lumA, lumB)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Estima la luminancia efectiva de un fondo sólido, degradado o imagen de parque.
     */
    fun backgroundLuminance(
        backgroundType: CountdownBackgroundType,
        backgroundPresetId: String,
        sampledImageLuminance: Double? = null
    ): Double {
        return when (backgroundType) {
            CountdownBackgroundType.SOLID -> {
                relativeLuminance(TripCountdownPresets.findSolid(backgroundPresetId).colorHex)
            }
            CountdownBackgroundType.GRADIENT -> {
                val grad = TripCountdownPresets.findGradient(backgroundPresetId)
                val startLum = relativeLuminance(grad.startColorHex)
                val endLum = relativeLuminance(grad.endColorHex)
                0.45 * startLum + 0.55 * endLum
            }
            CountdownBackgroundType.PARK_IMAGE,
            CountdownBackgroundType.CUSTOM_IMAGE -> {
                sampledImageLuminance ?: 0.22
            }
        }
    }

    /**
     * Resuelve el color de texto final aplicando lógica de contraste inteligente:
     * - En modo AUTO_SMART elige blanco o azul noche según luminancia del fondo.
     * - En modo CUSTOM respeta el color elegido salvo si el contraste con el fondo es
     *   insuficiente (< 3.2), en cuyo caso lo adapta automáticamente para asegurar legibilidad.
     */
    fun resolveColors(
        backgroundType: CountdownBackgroundType,
        backgroundPresetId: String,
        textColorMode: CountdownTextColorMode,
        customTextColorHex: Long?,
        sampledImageLuminance: Double? = null
    ): ResolvedCountdownColors {
        val rawBgLum = backgroundLuminance(backgroundType, backgroundPresetId, sampledImageLuminance)

        // Para imagen (parque o personalizada), aplicamos un scrim suave orientado a legibilidad
        val isPhotoBackground = backgroundType == CountdownBackgroundType.PARK_IMAGE ||
            backgroundType == CountdownBackgroundType.CUSTOM_IMAGE
        val isImageVeryLight = isPhotoBackground && rawBgLum > 0.62
        val effectiveBgLum = if (isPhotoBackground) {
            if (isImageVeryLight) {
                // Scrim claro suave sobre foto muy luminosa
                (rawBgLum * 0.60 + 0.92 * 0.40).coerceIn(0.0, 1.0)
            } else {
                // Scrim oscuro elegante sobre foto normal/oscura
                (rawBgLum * 0.48 + 0.02 * 0.52).coerceIn(0.0, 1.0)
            }
        } else {
            rawBgLum
        }

        val isDarkBackground = effectiveBgLum < 0.38
        val imageScrimColor = if (isImageVeryLight) {
            Color(0xFFF6F4EE).copy(alpha = 0.52f)
        } else {
            Color(0xFF0C0E1B).copy(alpha = 0.52f)
        }

        val bestAutoHex = if (isDarkBackground) WHITE_HEX else DARK_HEX

        val resolvedPair = when {
            textColorMode == CountdownTextColorMode.AUTO_SMART || customTextColorHex == null -> {
                bestAutoHex to false
            }
            else -> {
                val customLum = relativeLuminance(customTextColorHex)
                val ratio = contrastRatio(customLum, effectiveBgLum)
                if (ratio >= MIN_READABLE_CONTRAST) {
                    customTextColorHex to false
                } else {
                    // Contraste insuficiente: elegir la alternativa más legible respetando el tono cuando sea posible
                    val goldContrast = contrastRatio(relativeLuminance(GOLD_HEX), effectiveBgLum)
                    val darkGoldContrast = contrastRatio(relativeLuminance(DARK_GOLD_HEX), effectiveBgLum)
                    val fallbackHex = when {
                        customTextColorHex == GOLD_HEX && !isDarkBackground && darkGoldContrast >= MIN_READABLE_CONTRAST -> DARK_GOLD_HEX
                        customTextColorHex == DARK_HEX && isDarkBackground -> WHITE_HEX
                        isDarkBackground && goldContrast >= 5.0 && isWarmTone(customTextColorHex) -> GOLD_HEX
                        else -> bestAutoHex
                    }
                    fallbackHex to true
                }
            }
        }
        val finalPrimaryHex = resolvedPair.first
        val wasAdjusted = resolvedPair.second

        val primaryColor = Color(finalPrimaryHex)
        val secondaryColor = primaryColor.copy(alpha = 0.84f)
        val badgeBgColor = if (isDarkBackground) {
            Color.Black.copy(alpha = 0.28f)
        } else {
            Color.White.copy(alpha = 0.48f)
        }

        return ResolvedCountdownColors(
            primaryTextColor = primaryColor,
            secondaryTextColor = secondaryColor,
            badgeBgColor = badgeBgColor,
            isDarkBackground = isDarkBackground,
            imageScrimColor = imageScrimColor,
            wasContrastAutoAdjusted = wasAdjusted
        )
    }

    fun resolveColors(
        event: TripCountdownEvent,
        sampledImageLuminance: Double? = null
    ): ResolvedCountdownColors = resolveColors(
        backgroundType = event.backgroundType,
        backgroundPresetId = event.backgroundPresetId,
        textColorMode = event.textColorMode,
        customTextColorHex = event.customTextColorHex,
        sampledImageLuminance = sampledImageLuminance
    )

    /**
     * Muestrea la luminancia media de la región central de un recurso drawable de forma rápida y cacheada.
     */
    fun sampleDrawableLuminance(context: Context, @DrawableRes resId: Int): Double {
        imageLuminanceCache[resId]?.let { return it }
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            val sampleSize = (maxDim / 48).coerceAtLeast(1)

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
                ?: return 0.22

            val avg = sampleBitmapCenterLuminance(bitmap)
            bitmap.recycle()
            imageLuminanceCache[resId] = avg
            avg
        } catch (_: Exception) {
            0.22
        }
    }

    /**
     * Muestrea la luminancia media de la región central de una imagen personalizada guardada en disco.
     */
    fun sampleFileLuminance(file: File): Double {
        if (!file.exists() || !file.isFile) return 0.22
        val cacheKey = "${file.absolutePath}:${file.lastModified()}"
        fileLuminanceCache[cacheKey]?.let { return it }
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            val sampleSize = (maxDim / 48).coerceAtLeast(1)

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return 0.22
            val avg = sampleBitmapCenterLuminance(bitmap)
            bitmap.recycle()
            fileLuminanceCache[cacheKey] = avg
            avg
        } catch (_: Exception) {
            0.22
        }
    }

    private fun sampleBitmapCenterLuminance(bitmap: Bitmap): Double {
        val startX = (bitmap.width * 0.15f).toInt()
        val endX = (bitmap.width * 0.85f).toInt().coerceAtLeast(startX + 1)
        val startY = (bitmap.height * 0.20f).toInt()
        val endY = (bitmap.height * 0.85f).toInt().coerceAtLeast(startY + 1)

        var lumSum = 0.0
        var count = 0
        for (y in startY until endY step 2) {
            for (x in startX until endX step 2) {
                val pixel = bitmap[x, y].toLong() and 0xFFFFFFFFL
                lumSum += relativeLuminance(pixel)
                count++
            }
        }
        return if (count > 0) lumSum / count else 0.22
    }

    private fun isWarmTone(argbHex: Long): Boolean {
        val r = (argbHex shr 16) and 0xFF
        val g = (argbHex shr 8) and 0xFF
        val b = argbHex and 0xFF
        return r > 180 && g > 110 && b < 140
    }
}
