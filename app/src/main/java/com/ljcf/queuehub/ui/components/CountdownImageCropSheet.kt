package com.ljcf.queuehub.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ljcf.queuehub.QueueHubDecoratedDivider
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.CountdownCropMath
import com.ljcf.queuehub.data.CountdownCropTransform
import com.ljcf.queuehub.data.TranslationProvider
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val CropSheetBgColor = Color(0xFF131524)
private val CropCardBgColor = Color(0xFF1C1E30)
private val CropControlBgColor = Color(0xFF24273C)
private val CropGoldColor = Color(0xFFFFD54F)
private val CropSubtleBorderColor = Color.White.copy(alpha = 0.08f)

/**
 * Mini editor minimalista de encuadre 2×2 para imágenes personalizadas.
 * Permite hacer zoom con botones `-` / `+` o pellizco, y arrastrar la imagen
 * siempre acotada dentro de los límites exactos del cuadro 2×2.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountdownImageCropSheet(
    sourceBitmap: Bitmap,
    initialTransform: CountdownCropTransform = CountdownCropTransform(),
    currentLang: AppLanguage,
    isSaving: Boolean = false,
    onDismissRequest: () -> Unit,
    onApplyCrop: (CountdownCropTransform) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val scope = rememberCoroutineScope()

    var isClosing by remember { mutableStateOf(false) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (isClosing) 0f else 1f,
        animationSpec = tween(durationMillis = 240),
        label = "cropSheetAlpha"
    )
    val contentTranslationY by animateFloatAsState(
        targetValue = if (isClosing) 90f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "cropSheetTranslationY"
    )

    fun animateAndDismiss(afterClose: () -> Unit = onDismissRequest) {
        if (isSaving) return
        scope.launch {
            isClosing = true
            delay(80.milliseconds)
            sheetState.hide()
            delay(140.milliseconds)
            afterClose()
        }
    }

    val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
    val imgWidth = sourceBitmap.width
    val imgHeight = sourceBitmap.height

    var viewportSizePx by remember { mutableFloatStateOf(0f) }
    var zoom by remember(sourceBitmap, initialTransform) {
        mutableFloatStateOf(CountdownCropMath.clampZoom(initialTransform.zoom))
    }
    var offsetX by remember(sourceBitmap, initialTransform) { mutableFloatStateOf(0f) }
    var offsetY by remember(sourceBitmap, initialTransform) { mutableFloatStateOf(0f) }
    var hasInitializedOffsets by remember(sourceBitmap, initialTransform) { mutableStateOf(false) }
    var isInteracting by remember { mutableStateOf(false) }

    val gridAlpha by animateFloatAsState(
        targetValue = if (isInteracting) 0.34f else 0.14f,
        animationSpec = tween(durationMillis = 180),
        label = "cropGridAlpha"
    )

    fun applyZoomLevel(targetZoom: Float) {
        if (viewportSizePx <= 0f) return
        val clampedZoom = CountdownCropMath.clampZoom(targetZoom)
        val ratio = if (zoom > 0f) clampedZoom / zoom else 1f
        val clampedOffsets = CountdownCropMath.clampOffsetPx(
            offsetX = offsetX * ratio,
            offsetY = offsetY * ratio,
            imageWidth = imgWidth,
            imageHeight = imgHeight,
            viewportSize = viewportSizePx,
            zoom = clampedZoom
        )
        zoom = clampedZoom
        offsetX = clampedOffsets.first
        offsetY = clampedOffsets.second
    }

    val canZoomOut = zoom > CountdownCropMath.MIN_ZOOM + 0.01f
    val canZoomIn = zoom < CountdownCropMath.MAX_ZOOM - 0.01f
    val isDefaultTransform = abs(zoom - CountdownCropMath.MIN_ZOOM) < 0.01f &&
        abs(offsetX) < 1f &&
        abs(offsetY) < 1f

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismissRequest() },
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.68f),
        dragHandle = null,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = !isSaving,
            shouldDismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.88f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(CropSheetBgColor)
                    .graphicsLayer {
                        alpha = contentAlpha
                        translationY = contentTranslationY
                    }
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Tirador superior decorativo estándar
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 10.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                )

                Text(
                    text = TranslationProvider.translate("COUNTDOWN_CROP_TITLE", currentLang),
                    color = CropGoldColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = TranslationProvider.translate("COUNTDOWN_CROP_HINT", currentLang),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )

                QueueHubDecoratedDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )

                // Tarjeta del visor 2×2 + controles minimalistas
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CropCardBgColor)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val cropShape = RoundedCornerShape(24.dp)

                    Box(
                        modifier = Modifier
                            .widthIn(max = 276.dp)
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(cropShape)
                            .background(Color.Black)
                            .onSizeChanged { intSize ->
                                val side = intSize.width.toFloat()
                                if (side > 0f && side != viewportSizePx) {
                                    viewportSizePx = side
                                    if (!hasInitializedOffsets) {
                                        val initialOffsets = CountdownCropMath.fromNormalizedOffset(
                                            normalizedOffsetX = initialTransform.normalizedOffsetX,
                                            normalizedOffsetY = initialTransform.normalizedOffsetY,
                                            imageWidth = imgWidth,
                                            imageHeight = imgHeight,
                                            viewportSize = side,
                                            zoom = zoom
                                        )
                                        offsetX = initialOffsets.first
                                        offsetY = initialOffsets.second
                                        hasInitializedOffsets = true
                                    } else {
                                        val reclamped = CountdownCropMath.clampOffsetPx(
                                            offsetX = offsetX,
                                            offsetY = offsetY,
                                            imageWidth = imgWidth,
                                            imageHeight = imgHeight,
                                            viewportSize = side,
                                            zoom = zoom
                                        )
                                        offsetX = reclamped.first
                                        offsetY = reclamped.second
                                    }
                                }
                            }
                            .pointerInput(sourceBitmap, viewportSizePx) {
                                if (viewportSizePx <= 0f) return@pointerInput
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    isInteracting = true
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressedChanges = event.changes.filter { it.pressed }
                                            if (pressedChanges.isEmpty()) break

                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()

                                            if (zoomChange != 1f || panChange != Offset.Zero) {
                                                val newZoom = CountdownCropMath.clampZoom(zoom * zoomChange)
                                                val zoomRatio = if (zoom > 0f) newZoom / zoom else 1f
                                                val candidateX = offsetX * zoomRatio + panChange.x
                                                val candidateY = offsetY * zoomRatio + panChange.y
                                                val clamped = CountdownCropMath.clampOffsetPx(
                                                    offsetX = candidateX,
                                                    offsetY = candidateY,
                                                    imageWidth = imgWidth,
                                                    imageHeight = imgHeight,
                                                    viewportSize = viewportSizePx,
                                                    zoom = newZoom
                                                )
                                                zoom = newZoom
                                                offsetX = clamped.first
                                                offsetY = clamped.second

                                                event.changes.forEach { change ->
                                                    if (change.positionChanged()) {
                                                        change.consume()
                                                    }
                                                }
                                            }
                                        }
                                    } finally {
                                        isInteracting = false
                                    }
                                }
                            }
                            .border(
                                width = 2.dp,
                                color = CropGoldColor,
                                shape = cropShape
                            )
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val vpSide = size.width
                            if (vpSide > 0f && imgWidth > 0 && imgHeight > 0) {
                                val baseScale = CountdownCropMath.baseCoverScale(imgWidth, imgHeight, vpSide)
                                val totalScale = baseScale * zoom
                                val drawW = imgWidth * totalScale
                                val drawH = imgHeight * totalScale
                                val left = (vpSide - drawW) / 2f + offsetX
                                val top = (vpSide - drawH) / 2f + offsetY

                                drawImage(
                                    image = imageBitmap,
                                    dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                                    dstSize = IntSize(
                                        drawW.roundToInt().coerceAtLeast(1),
                                        drawH.roundToInt().coerceAtLeast(1)
                                    ),
                                    filterQuality = FilterQuality.High
                                )

                                // Rejilla 3×3 minimalista para ayudar a encuadrar el elemento 2×2
                                val lineColor = Color.White.copy(alpha = gridAlpha)
                                val third = vpSide / 3f
                                drawLine(
                                    color = lineColor,
                                    start = Offset(third, 0f),
                                    end = Offset(third, vpSide),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawLine(
                                    color = lineColor,
                                    start = Offset(third * 2f, 0f),
                                    end = Offset(third * 2f, vpSide),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawLine(
                                    color = lineColor,
                                    start = Offset(0f, third),
                                    end = Offset(vpSide, third),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawLine(
                                    color = lineColor,
                                    start = Offset(0f, third * 2f),
                                    end = Offset(vpSide, third * 2f),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Barra minimalista de zoom (- | 1.0× | +) + Restablecer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CropControlBgColor)
                                .border(1.dp, CropSubtleBorderColor, CircleShape)
                                .clickable(enabled = canZoomOut && !isSaving) {
                                    applyZoomLevel(zoom - CountdownCropMath.ZOOM_STEP)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = TranslationProvider.translate("COUNTDOWN_CROP_ZOOM_OUT", currentLang),
                                tint = if (canZoomOut) CropGoldColor else Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = formatZoomLabel(zoom),
                            color = CropGoldColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = 50.dp)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CropControlBgColor)
                                .border(1.dp, CropSubtleBorderColor, CircleShape)
                                .clickable(enabled = canZoomIn && !isSaving) {
                                    applyZoomLevel(zoom + CountdownCropMath.ZOOM_STEP)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = TranslationProvider.translate("COUNTDOWN_CROP_ZOOM_IN", currentLang),
                                tint = if (canZoomIn) CropGoldColor else Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Row(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(CropControlBgColor)
                                .border(1.dp, CropSubtleBorderColor, RoundedCornerShape(20.dp))
                                .clickable(enabled = !isDefaultTransform && !isSaving) {
                                    zoom = CountdownCropMath.MIN_ZOOM
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = if (!isDefaultTransform) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.28f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = TranslationProvider.translate("COUNTDOWN_CROP_RESET", currentLang),
                                color = if (!isDefaultTransform) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.28f),
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Botones inferiores igualados al editor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { animateAndDismiss() },
                        enabled = !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.1f),
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = TranslationProvider.translate("COUNTDOWN_CANCEL_BTN", currentLang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }

                    Button(
                        onClick = {
                            val norm = CountdownCropMath.toNormalizedOffset(
                                offsetX = offsetX,
                                offsetY = offsetY,
                                imageWidth = imgWidth,
                                imageHeight = imgHeight,
                                viewportSize = viewportSizePx,
                                zoom = zoom
                            )
                            onApplyCrop(
                                CountdownCropTransform(
                                    zoom = CountdownCropMath.clampZoom(zoom),
                                    normalizedOffsetX = norm.first,
                                    normalizedOffsetY = norm.second
                                )
                            )
                        },
                        enabled = !isSaving && viewportSizePx > 0f,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CropGoldColor,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.White.copy(alpha = 0.08f),
                            disabledContentColor = Color.White.copy(alpha = 0.4f)
                        )
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = TranslationProvider.translate("COUNTDOWN_CROP_APPLY", currentLang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Botón flotante circular dorado de cierre (estilo Queue Hub)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 18.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(CropSheetBgColor)
                    .border(1.5.dp, CropGoldColor, CircleShape)
                    .clickable(enabled = !isSaving) { animateAndDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = TranslationProvider.translate("CERRAR", currentLang),
                    tint = CropGoldColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun formatZoomLabel(zoom: Float): String {
    val rounded = (zoom * 100f).roundToInt() / 100f
    return if (abs(rounded * 10f - (rounded * 10f).roundToInt()) < 0.05f) {
        String.format(Locale.US, "%.1f×", rounded)
    } else {
        String.format(Locale.US, "%.2f×", rounded)
    }
}
