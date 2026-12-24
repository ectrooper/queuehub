package com.ljcf.queuehub.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ljcf.queuehub.R
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.CountdownBackgroundType
import com.ljcf.queuehub.data.CountdownCalculator
import com.ljcf.queuehub.data.CountdownDisplayStyle
import com.ljcf.queuehub.data.CountdownFontStyle
import com.ljcf.queuehub.data.CountdownFrameStyle
import com.ljcf.queuehub.data.CountdownStatus
import com.ljcf.queuehub.data.CountdownTextColorMode
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.data.TripCountdownEvent
import com.ljcf.queuehub.data.TripCountdownImageStore
import com.ljcf.queuehub.data.TripCountdownPresets
import com.ljcf.queuehub.data.getStatsBannerRes
import com.ljcf.queuehub.ui.theme.QueueHubTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val EDIT_HOLD_DURATION_MS = 1000L

private val customCardBitmapCache = LruCache<String, ImageBitmap>(8)

internal fun clearCustomCardBitmapCache() {
    customCardBitmapCache.evictAll()
}

private fun loadCachedCustomImageBitmap(file: File): ImageBitmap? {
    if (!file.exists() || !file.isFile) return null
    val key = "${file.absolutePath}:${file.lastModified()}"
    customCardBitmapCache.get(key)?.let { return it }
    val decoded = try {
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
    if (decoded != null) {
        customCardBitmapCache.put(key, decoded)
    }
    return decoded
}

private val OutfitExtraBoldFamily = FontFamily(
    Font(R.font.outfit_extrabold, FontWeight.ExtraBold),
    Font(R.font.outfit_bold, FontWeight.Bold),
    Font(R.font.outfit_semibold, FontWeight.SemiBold)
)

private val OutfitRegularFamily = FontFamily(
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
    Font(R.font.outfit_semibold, FontWeight.SemiBold)
)

private val OutfitLightFamily = FontFamily(
    Font(R.font.outfit_light, FontWeight.Light),
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium)
)

data class ResolvedCountdownTypography(
    val fontFamily: FontFamily,
    val numberWeight: FontWeight,
    val labelWeight: FontWeight
)

fun CountdownFontStyle.resolveTypography(): ResolvedCountdownTypography = when (this) {
    CountdownFontStyle.OUTFIT_EXTRABOLD -> ResolvedCountdownTypography(
        fontFamily = OutfitExtraBoldFamily,
        numberWeight = FontWeight.ExtraBold,
        labelWeight = FontWeight.SemiBold
    )
    CountdownFontStyle.OUTFIT_REGULAR -> ResolvedCountdownTypography(
        fontFamily = OutfitRegularFamily,
        numberWeight = FontWeight.SemiBold,
        labelWeight = FontWeight.Medium
    )
    CountdownFontStyle.OUTFIT_LIGHT -> ResolvedCountdownTypography(
        fontFamily = OutfitLightFamily,
        numberWeight = FontWeight.Light,
        labelWeight = FontWeight.Normal
    )
    CountdownFontStyle.SERIF -> ResolvedCountdownTypography(
        fontFamily = FontFamily.Serif,
        numberWeight = FontWeight.Bold,
        labelWeight = FontWeight.Medium
    )
    CountdownFontStyle.MONOSPACE -> ResolvedCountdownTypography(
        fontFamily = FontFamily.Monospace,
        numberWeight = FontWeight.Bold,
        labelWeight = FontWeight.Medium
    )
    CountdownFontStyle.CURSIVE -> ResolvedCountdownTypography(
        fontFamily = FontFamily.Cursive,
        numberWeight = FontWeight.Bold,
        labelWeight = FontWeight.SemiBold
    )
}

/**
 * Elemento cuadrado estilo widget 2x2 con esquinas redondeadas (24.dp, igual que WarnerWidget),
 * contraste inteligente y soporte opcional de pulsación prolongada de 1 segundo para editar.
 */
@Composable
fun TripCountdownCard2x2(
    event: TripCountdownEvent,
    currentLang: AppLanguage,
    modifier: Modifier = Modifier,
    enableLongPressEdit: Boolean = false,
    onLongPressEdit: ((TripCountdownEvent) -> Unit)? = null,
    onContrastAdjustedChange: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val park = remember(event.parkId) { event.resolveParkOrNull() }
    val bannerRes = remember(park) { park?.getStatsBannerRes() }
    val customImageFile = remember(event.parkId, event.backgroundType, event.customImageFileName) {
        if (event.isCustomPark() && event.backgroundType == CountdownBackgroundType.CUSTOM_IMAGE) {
            TripCountdownImageStore.resolveImageFile(context, event.customImageFileName)
        } else {
            null
        }
    }
    val effectiveBackgroundType = remember(event.backgroundType, bannerRes, customImageFile) {
        when (event.backgroundType) {
            CountdownBackgroundType.PARK_IMAGE -> {
                if (bannerRes == null) CountdownBackgroundType.GRADIENT else CountdownBackgroundType.PARK_IMAGE
            }
            CountdownBackgroundType.CUSTOM_IMAGE -> {
                if (customImageFile == null) CountdownBackgroundType.GRADIENT else CountdownBackgroundType.CUSTOM_IMAGE
            }
            else -> event.backgroundType
        }
    }
    val displayTitle = remember(event.parkId, event.customParkName, currentLang) {
        event.resolveDisplayName(TranslationProvider.translate("COUNTDOWN_CUSTOM_PARK_OPTION", currentLang))
    }

    var customImageBitmap by remember(customImageFile?.absolutePath, customImageFile?.lastModified()) {
        mutableStateOf<ImageBitmap?>(null)
    }
    var sampledImageLuminance by remember(
        effectiveBackgroundType,
        bannerRes,
        customImageFile?.absolutePath,
        customImageFile?.lastModified()
    ) {
        mutableStateOf<Double?>(null)
    }
    LaunchedEffect(
        effectiveBackgroundType,
        bannerRes,
        customImageFile?.absolutePath,
        customImageFile?.lastModified()
    ) {
        when (effectiveBackgroundType) {
            CountdownBackgroundType.PARK_IMAGE -> {
                customImageBitmap = null
                sampledImageLuminance = if (bannerRes != null) {
                    withContext(Dispatchers.Default) {
                        CountdownContrastHelper.sampleDrawableLuminance(context, bannerRes)
                    }
                } else {
                    null
                }
            }
            CountdownBackgroundType.CUSTOM_IMAGE -> {
                if (customImageFile != null) {
                    val loaded = withContext(Dispatchers.IO) {
                        val bmp = loadCachedCustomImageBitmap(customImageFile)
                        val lum = CountdownContrastHelper.sampleFileLuminance(customImageFile)
                        bmp to lum
                    }
                    customImageBitmap = loaded.first
                    sampledImageLuminance = loaded.second
                } else {
                    customImageBitmap = null
                    sampledImageLuminance = null
                }
            }
            else -> {
                customImageBitmap = null
                sampledImageLuminance = null
            }
        }
    }

    val resolvedColors = remember(
        effectiveBackgroundType,
        event.backgroundPresetId,
        event.textColorMode,
        event.customTextColorHex,
        sampledImageLuminance
    ) {
        CountdownContrastHelper.resolveColors(
            backgroundType = effectiveBackgroundType,
            backgroundPresetId = event.backgroundPresetId,
            textColorMode = event.textColorMode,
            customTextColorHex = event.customTextColorHex,
            sampledImageLuminance = sampledImageLuminance
        )
    }

    LaunchedEffect(resolvedColors.wasContrastAutoAdjusted) {
        onContrastAdjustedChange?.invoke(resolvedColors.wasContrastAutoAdjusted)
    }

    val countdown = remember(event.targetDateIso) {
        CountdownCalculator.calculate(event.targetDateIso)
    }
    val formattedDate = remember(event.targetDateIso, currentLang) {
        CountdownCalculator.formatDisplayDate(event.targetDateIso, currentLang, shortMonth = true)
    }
    val typography = remember(event.fontStyle) { event.fontStyle.resolveTypography() }

    // Estado de pulsación larga de 1 segundo con feedback visual progresivo
    val holdProgress = remember(event.id) { Animatable(0f) }
    var isHolding by remember(event.id) { mutableStateOf(false) }
    val cardScale by animateFloatAsState(
        targetValue = if (isHolding) 0.96f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "countdownHoldScale"
    )

    val cardShape = RoundedCornerShape(24.dp)
    val isPhotoBackground = effectiveBackgroundType == CountdownBackgroundType.PARK_IMAGE ||
        effectiveBackgroundType == CountdownBackgroundType.CUSTOM_IMAGE
    val textShadow = remember(resolvedColors.isDarkBackground, isPhotoBackground) {
        if (isPhotoBackground || resolvedColors.isDarkBackground) {
            Shadow(
                color = if (resolvedColors.isDarkBackground) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.45f),
                offset = Offset(0f, 2f),
                blurRadius = 6f
            )
        } else {
            Shadow.None
        }
    }

    val frameModifier = when (event.frameStyle) {
        CountdownFrameStyle.NONE -> Modifier
        CountdownFrameStyle.THIN -> Modifier.border(
            width = 1.5.dp,
            color = resolvedColors.primaryTextColor.copy(alpha = 0.45f),
            shape = cardShape
        )
        CountdownFrameStyle.GOLD -> Modifier.border(
            width = 2.dp,
            color = Color(0xFFFFD54F),
            shape = cardShape
        )
        CountdownFrameStyle.DOUBLE -> Modifier.border(
            width = 1.5.dp,
            color = Color(0xFFFFD54F).copy(alpha = 0.85f),
            shape = cardShape
        )
        CountdownFrameStyle.GLOW -> Modifier.border(
            width = 2.5.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFE58F),
                    Color(0xFFFFD54F),
                    Color(0xFFB38728),
                    Color(0xFFFFE58F)
                )
            ),
            shape = cardShape
        )
    }

    val longPressModifier = if (enableLongPressEdit && onLongPressEdit != null) {
        Modifier.pointerInput(event.id, onLongPressEdit) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val downPos = down.position
                var triggered = false
                isHolding = true

                val timerJob: Job = scope.launch {
                    holdProgress.snapTo(0f)
                    holdProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = EDIT_HOLD_DURATION_MS.toInt(),
                            easing = LinearEasing
                        )
                    )
                    if (!triggered) {
                        triggered = true
                        isHolding = false
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressEdit(event)
                        holdProgress.snapTo(0f)
                    }
                }

                try {
                    while (true) {
                        val pointerEvent = awaitPointerEvent()
                        val change = pointerEvent.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            break
                        }
                        if (triggered) {
                            // Una vez disparada la edición, consumimos cualquier movimiento residual y
                            // el levantamiento del dedo para que no inicie un arrastre en el
                            // ModalBottomSheet mientras cambia de altura.
                            change.consume()
                            if (!change.pressed) {
                                break
                            }
                            continue
                        }
                        if (!change.pressed) {
                            break
                        }
                        if ((change.position - downPos).getDistance() > touchSlop) {
                            break
                        }
                    }
                } finally {
                    timerJob.cancel()
                    isHolding = false
                    if (!triggered) {
                        scope.launch {
                            holdProgress.animateTo(0f, animationSpec = tween(140))
                        }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .shadow(
                elevation = if (event.frameStyle == CountdownFrameStyle.GLOW) 10.dp else 6.dp,
                shape = cardShape,
                ambientColor = if (event.frameStyle == CountdownFrameStyle.GLOW) Color(0xFFFFD54F) else Color.Black,
                spotColor = if (event.frameStyle == CountdownFrameStyle.GLOW) Color(0xFFFFD54F) else Color.Black
            )
            .clip(cardShape)
            .then(longPressModifier)
    ) {
        // Proporción exacta bloqueada a la geometría de la tarjeta (referencia ideal: 162.dp)
        // así se ve idéntica tanto en la vista previa compacta del editor como en el listado grande.
        val scale = (maxWidth.value / 162f).coerceIn(0.75f, 1.45f)
        val density = LocalDensity.current
        fun scaledSp(baseSp: Float) = with(density) { (baseSp * scale).dp.toSp() }
        fun scaledDp(baseDp: Float) = (baseDp * scale).dp
        // 1. Capa de fondo
        when (effectiveBackgroundType) {
            CountdownBackgroundType.SOLID -> {
                val solid = remember(event.backgroundPresetId) {
                    TripCountdownPresets.findSolid(event.backgroundPresetId)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(solid.colorHex))
                )
            }
            CountdownBackgroundType.GRADIENT -> {
                val grad = remember(event.backgroundPresetId) {
                    TripCountdownPresets.findGradient(event.backgroundPresetId)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(grad.startColorHex), Color(grad.endColorHex)),
                                start = Offset(0f, 0f),
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                            )
                        )
                )
            }
            CountdownBackgroundType.PARK_IMAGE -> {
                if (bannerRes != null) {
                    Image(
                        painter = painterResource(id = bannerRes),
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        resolvedColors.imageScrimColor.copy(alpha = resolvedColors.imageScrimColor.alpha * 0.85f),
                                        resolvedColors.imageScrimColor,
                                        resolvedColors.imageScrimColor.copy(alpha = (resolvedColors.imageScrimColor.alpha * 1.25f).coerceAtMost(0.78f))
                                    )
                                )
                            )
                    )
                }
            }
            CountdownBackgroundType.CUSTOM_IMAGE -> {
                val bitmapToDraw = customImageBitmap
                if (bitmapToDraw != null) {
                    Image(
                        bitmap = bitmapToDraw,
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        resolvedColors.imageScrimColor.copy(alpha = resolvedColors.imageScrimColor.alpha * 0.85f),
                                        resolvedColors.imageScrimColor,
                                        resolvedColors.imageScrimColor.copy(alpha = (resolvedColors.imageScrimColor.alpha * 1.25f).coerceAtMost(0.78f))
                                    )
                                )
                            )
                    )
                } else {
                    val fallbackGrad = remember(event.backgroundPresetId) {
                        TripCountdownPresets.findGradient(event.backgroundPresetId)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(fallbackGrad.startColorHex), Color(fallbackGrad.endColorHex)),
                                    start = Offset(0f, 0f),
                                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                )
                            )
                    )
                }
            }
        }

        // 2. Marco exterior y marco doble interior (si aplica)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(frameModifier)
        )
        if (event.frameStyle == CountdownFrameStyle.DOUBLE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaledDp(5f))
                    .border(
                        width = 1.dp,
                        color = resolvedColors.primaryTextColor.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(19.dp)
                    )
            )
        }

        // 3. Contenido principal del widget 2x2 (escalado proporcional al ancho de la tarjeta)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = scaledDp(12f), vertical = scaledDp(12f)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Cabecera: logo del parque (o icono de Días para.... si es personalizado) + nombre
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(scaledDp(12f)))
                    .background(resolvedColors.badgeBgColor)
                    .padding(horizontal = scaledDp(7f), vertical = scaledDp(5f)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (park != null) {
                    Image(
                        painter = painterResource(id = park.logoRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(scaledDp(20f))
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(scaledDp(20f))
                            .clip(CircleShape)
                            .background(
                                if (resolvedColors.isDarkBackground) Color.White.copy(alpha = 0.14f)
                                else Color.Black.copy(alpha = 0.08f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ico_dias_para_256),
                            contentDescription = null,
                            tint = resolvedColors.primaryTextColor,
                            modifier = Modifier.size(scaledDp(13f))
                        )
                    }
                }
                Spacer(modifier = Modifier.width(scaledDp(6f)))
                Text(
                    text = displayTitle,
                    style = TextStyle(
                        color = resolvedColors.primaryTextColor,
                        fontFamily = typography.fontFamily,
                        fontWeight = typography.labelWeight,
                        fontSize = scaledSp(11f),
                        lineHeight = scaledSp(13f),
                        shadow = textShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            // Bloque central: cuenta atrás
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                when (countdown.status) {
                    CountdownStatus.TODAY -> {
                        Text(
                            text = TranslationProvider.translate("COUNTDOWN_TODAY_BADGE", currentLang),
                            style = TextStyle(
                                color = resolvedColors.primaryTextColor,
                                fontFamily = typography.fontFamily,
                                fontWeight = typography.numberWeight,
                                fontSize = scaledSp(28f),
                                lineHeight = scaledSp(32f),
                                shadow = textShadow
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(scaledDp(2f)))
                        Text(
                            text = TranslationProvider.translate(event.todaySubtitleKey(), currentLang),
                            style = TextStyle(
                                color = resolvedColors.secondaryTextColor,
                                fontFamily = typography.fontFamily,
                                fontWeight = typography.labelWeight,
                                fontSize = scaledSp(11f),
                                shadow = textShadow
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    CountdownStatus.PAST -> {
                        Text(
                            text = TranslationProvider.translate("COUNTDOWN_PAST_BADGE", currentLang),
                            style = TextStyle(
                                color = resolvedColors.primaryTextColor,
                                fontFamily = typography.fontFamily,
                                fontWeight = typography.numberWeight,
                                fontSize = scaledSp(18f),
                                shadow = textShadow
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }

                    CountdownStatus.UPCOMING -> {
                        val showMonthsAndDays =
                            event.displayStyle == CountdownDisplayStyle.MONTHS_AND_DAYS && countdown.months > 0

                        if (showMonthsAndDays) {
                            val monthLabel = if (countdown.months == 1) {
                                TranslationProvider.translate("COUNTDOWN_UNIT_MONTH_SINGULAR", currentLang)
                            } else {
                                TranslationProvider.translate("COUNTDOWN_UNIT_MONTH_PLURAL", currentLang)
                            }
                            val dayLabel = if (countdown.remainingDays == 1) {
                                TranslationProvider.translate("COUNTDOWN_UNIT_DAY_SINGULAR", currentLang)
                            } else {
                                TranslationProvider.translate("COUNTDOWN_UNIT_DAY_PLURAL", currentLang)
                            }

                            if (countdown.remainingDays > 0) {
                                val bothDoubleDigit = countdown.months >= 10 && countdown.remainingDays >= 10
                                val splitNumberFontSize = scaledSp(if (bothDoubleDigit) 34f else 38f)
                                val splitNumberLineHeight = scaledSp(if (bothDoubleDigit) 36f else 40f)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = scaledDp(2f)),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = countdown.months.toString(),
                                            style = TextStyle(
                                                color = resolvedColors.primaryTextColor,
                                                fontFamily = typography.fontFamily,
                                                fontWeight = typography.numberWeight,
                                                fontSize = splitNumberFontSize,
                                                lineHeight = splitNumberLineHeight,
                                                shadow = textShadow
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.height(scaledDp(1f)))
                                        Text(
                                            text = monthLabel,
                                            style = TextStyle(
                                                color = resolvedColors.secondaryTextColor,
                                                fontFamily = typography.fontFamily,
                                                fontWeight = typography.labelWeight,
                                                fontSize = scaledSp(11.5f),
                                                shadow = textShadow
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = scaledDp(4f))
                                            .width(scaledDp(1.2f))
                                            .height(scaledDp(34f))
                                            .background(resolvedColors.primaryTextColor.copy(alpha = 0.28f))
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = countdown.remainingDays.toString(),
                                            style = TextStyle(
                                                color = resolvedColors.primaryTextColor,
                                                fontFamily = typography.fontFamily,
                                                fontWeight = typography.numberWeight,
                                                fontSize = splitNumberFontSize,
                                                lineHeight = splitNumberLineHeight,
                                                shadow = textShadow
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.height(scaledDp(1f)))
                                        Text(
                                            text = dayLabel,
                                            style = TextStyle(
                                                color = resolvedColors.secondaryTextColor,
                                                fontFamily = typography.fontFamily,
                                                fontWeight = typography.labelWeight,
                                                fontSize = scaledSp(11.5f),
                                                shadow = textShadow
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = countdown.months.toString(),
                                    style = TextStyle(
                                        color = resolvedColors.primaryTextColor,
                                        fontFamily = typography.fontFamily,
                                        fontWeight = typography.numberWeight,
                                        fontSize = scaledSp(40f),
                                        lineHeight = scaledSp(42f),
                                        shadow = textShadow
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = monthLabel,
                                    style = TextStyle(
                                        color = resolvedColors.secondaryTextColor,
                                        fontFamily = typography.fontFamily,
                                        fontWeight = typography.labelWeight,
                                        fontSize = scaledSp(12f),
                                        shadow = textShadow
                                    ),
                                    maxLines = 1
                                )
                            }
                        } else {
                            val dayLabel = if (countdown.totalDays == 1) {
                                TranslationProvider.translate("COUNTDOWN_UNIT_DAY_SINGULAR", currentLang)
                            } else {
                                TranslationProvider.translate("COUNTDOWN_UNIT_DAY_PLURAL", currentLang)
                            }
                            Text(
                                text = countdown.totalDays.toString(),
                                style = TextStyle(
                                    color = resolvedColors.primaryTextColor,
                                    fontFamily = typography.fontFamily,
                                    fontWeight = typography.numberWeight,
                                    fontSize = scaledSp(if (countdown.totalDays >= 1000) 32f else 42f),
                                    lineHeight = scaledSp(if (countdown.totalDays >= 1000) 34f else 44f),
                                    shadow = textShadow
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = dayLabel,
                                style = TextStyle(
                                    color = resolvedColors.secondaryTextColor,
                                    fontFamily = typography.fontFamily,
                                    fontWeight = typography.labelWeight,
                                    fontSize = scaledSp(12f),
                                    shadow = textShadow
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Pie: fecha de la visita
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(scaledDp(10f)))
                    .background(resolvedColors.badgeBgColor)
                    .padding(horizontal = scaledDp(8f), vertical = scaledDp(3f))
            ) {
                Text(
                    text = formattedDate,
                    style = TextStyle(
                        color = resolvedColors.secondaryTextColor,
                        fontFamily = typography.fontFamily,
                        fontWeight = typography.labelWeight,
                        fontSize = scaledSp(10f),
                        lineHeight = scaledSp(12f),
                        shadow = textShadow
                    ),
                    maxLines = 1
                )
            }
        }

        // 4. Overlay progresivo mientras el usuario mantiene pulsado 1 segundo para editar
        if (holdProgress.value > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF131524).copy(alpha = 0.55f * holdProgress.value))
                    .border(
                        width = 2.5.dp,
                        color = Color(0xFFFFD54F).copy(alpha = holdProgress.value.coerceIn(0.25f, 1f)),
                        shape = cardShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { holdProgress.value },
                    modifier = Modifier.size(44.dp),
                    color = Color(0xFFFFD54F),
                    trackColor = Color.White.copy(alpha = 0.2f),
                    strokeWidth = 3.5.dp
                )
            }
        }
    }
}

@Preview(name = "Tarjeta 2x2 Degradado")
@Composable
private fun TripCountdownCardGradientPreview() {
    QueueHubTheme(darkTheme = true, dynamicColor = false) {
        Box(modifier = Modifier.size(170.dp).padding(4.dp)) {
            TripCountdownCard2x2(
                event = TripCountdownEvent(
                    parkId = ThemePark.WARNER.id,
                    targetDateIso = CountdownCalculator.defaultFutureIso(47),
                    displayStyle = CountdownDisplayStyle.MONTHS_AND_DAYS,
                    fontStyle = CountdownFontStyle.OUTFIT_EXTRABOLD,
                    textColorMode = CountdownTextColorMode.AUTO_SMART,
                    frameStyle = CountdownFrameStyle.GOLD,
                    backgroundType = CountdownBackgroundType.GRADIENT,
                    backgroundPresetId = "starry_night"
                ),
                currentLang = AppLanguage.ES
            )
        }
    }
}

@Preview(name = "Tarjeta 2x2 Fondo Claro Contraste Auto")
@Composable
private fun TripCountdownCardLightContrastPreview() {
    QueueHubTheme(darkTheme = true, dynamicColor = false) {
        Box(modifier = Modifier.size(170.dp).padding(4.dp)) {
            TripCountdownCard2x2(
                event = TripCountdownEvent(
                    parkId = ThemePark.DISNEYLAND_PARIS.id,
                    targetDateIso = CountdownCalculator.defaultFutureIso(19),
                    displayStyle = CountdownDisplayStyle.DAYS_ONLY,
                    fontStyle = CountdownFontStyle.SERIF,
                    textColorMode = CountdownTextColorMode.AUTO_SMART,
                    frameStyle = CountdownFrameStyle.DOUBLE,
                    backgroundType = CountdownBackgroundType.SOLID,
                    backgroundPresetId = "warm_cream"
                ),
                currentLang = AppLanguage.ES
            )
        }
    }
}
