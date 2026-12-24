@file:Suppress("ExifInterface")

package com.ljcf.queuehub.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CountdownCropTransform(
    val zoom: Float = 1f,
    val normalizedOffsetX: Float = 0f,
    val normalizedOffsetY: Float = 0f
)

data class CountdownCropRectF(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

data class SavedCustomImageDraft(
    val cropFileName: String,
    val sourceFileName: String,
    val transform: CountdownCropTransform
)

/**
 * Matemática pura de encuadre y límites para el visor cuadrado 2×2.
 * Garantiza que la imagen siempre cubra el 100 % del visor sin bordes vacíos.
 */
object CountdownCropMath {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 4f
    const val ZOOM_STEP = 0.25f

    fun clampZoom(zoom: Float): Float = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)

    /**
     * Escala base ("cover") para que el lado menor de la imagen llene exactamente el visor cuadrado.
     */
    fun baseCoverScale(imageWidth: Int, imageHeight: Int, viewportSize: Float): Float {
        if (imageWidth <= 0 || imageHeight <= 0 || viewportSize <= 0f) return 1f
        return max(viewportSize / imageWidth.toFloat(), viewportSize / imageHeight.toFloat())
    }

    /**
     * Desplazamiento máximo permitido en píxeles de visor (desde el centro) en X e Y
     * para mantener la imagen siempre dentro del tamaño del visor 2×2.
     */
    fun maxOffsetPx(
        imageWidth: Int,
        imageHeight: Int,
        viewportSize: Float,
        zoom: Float
    ): Pair<Float, Float> {
        if (imageWidth <= 0 || imageHeight <= 0 || viewportSize <= 0f) return 0f to 0f
        val clampedZoom = clampZoom(zoom)
        val totalScale = baseCoverScale(imageWidth, imageHeight, viewportSize) * clampedZoom
        val drawW = imageWidth * totalScale
        val drawH = imageHeight * totalScale
        val maxX = ((drawW - viewportSize) / 2f).coerceAtLeast(0f)
        val maxY = ((drawH - viewportSize) / 2f).coerceAtLeast(0f)
        return maxX to maxY
    }

    fun clampOffsetPx(
        offsetX: Float,
        offsetY: Float,
        imageWidth: Int,
        imageHeight: Int,
        viewportSize: Float,
        zoom: Float
    ): Pair<Float, Float> {
        val limits = maxOffsetPx(imageWidth, imageHeight, viewportSize, zoom)
        return offsetX.coerceIn(-limits.first, limits.first) to
            offsetY.coerceIn(-limits.second, limits.second)
    }

    fun toNormalizedOffset(
        offsetX: Float,
        offsetY: Float,
        imageWidth: Int,
        imageHeight: Int,
        viewportSize: Float,
        zoom: Float
    ): Pair<Float, Float> {
        val limits = maxOffsetPx(imageWidth, imageHeight, viewportSize, zoom)
        val normX = if (limits.first > 0.0001f) {
            (offsetX / limits.first).coerceIn(-1f, 1f)
        } else {
            0f
        }
        val normY = if (limits.second > 0.0001f) {
            (offsetY / limits.second).coerceIn(-1f, 1f)
        } else {
            0f
        }
        return normX to normY
    }

    fun fromNormalizedOffset(
        normalizedOffsetX: Float,
        normalizedOffsetY: Float,
        imageWidth: Int,
        imageHeight: Int,
        viewportSize: Float,
        zoom: Float
    ): Pair<Float, Float> {
        val limits = maxOffsetPx(imageWidth, imageHeight, viewportSize, zoom)
        return (normalizedOffsetX.coerceIn(-1f, 1f) * limits.first) to
            (normalizedOffsetY.coerceIn(-1f, 1f) * limits.second)
    }

    /**
     * Calcula el rectángulo cuadrado exacto en coordenadas de píxeles de la imagen original
     * que corresponde a la vista encuadrada dentro del visor 2×2.
     */
    fun computeSourceCropRect(
        imageWidth: Int,
        imageHeight: Int,
        transform: CountdownCropTransform
    ): CountdownCropRectF {
        if (imageWidth <= 0 || imageHeight <= 0) {
            return CountdownCropRectF(0f, 0f, 0f, 0f)
        }
        val clampedZoom = clampZoom(transform.zoom)
        val normX = transform.normalizedOffsetX.coerceIn(-1f, 1f)
        val normY = transform.normalizedOffsetY.coerceIn(-1f, 1f)

        val minSide = min(imageWidth, imageHeight).toFloat()
        val cropSide = (minSide / clampedZoom).coerceAtMost(minSide)
        val maxShiftX = ((imageWidth - cropSide) / 2f).coerceAtLeast(0f)
        val maxShiftY = ((imageHeight - cropSide) / 2f).coerceAtLeast(0f)

        val left = (maxShiftX * (1f - normX)).coerceIn(0f, (imageWidth - cropSide).coerceAtLeast(0f))
        val top = (maxShiftY * (1f - normY)).coerceIn(0f, (imageHeight - cropSide).coerceAtLeast(0f))
        return CountdownCropRectF(
            left = left,
            top = top,
            right = (left + cropSide).coerceAtMost(imageWidth.toFloat()),
            bottom = (top + cropSide).coerceAtMost(imageHeight.toFloat())
        )
    }
}

/**
 * Gestiona la importación, recorte 2×2, almacenamiento interno y limpieza de imágenes personalizadas
 * para los eventos de "Días para....".
 *
 * - Borradores (mientras el usuario edita antes de guardar): `cacheDir/countdown_drafts/`
 * - Imágenes confirmadas (eventos guardados): `filesDir/countdown_images/`
 */
object TripCountdownImageStore {
    const val PERMANENT_DIR_NAME = "countdown_images"
    const val DRAFT_DIR_NAME = "countdown_drafts"
    const val MAX_SOURCE_DIMENSION_PX = 1440
    const val CROP_OUTPUT_SIZE_PX = 720
    private const val SOURCE_JPEG_QUALITY = 90
    private const val CROP_JPEG_QUALITY = 90

    fun permanentDir(context: Context): File =
        File(context.applicationContext.filesDir, PERMANENT_DIR_NAME).apply { mkdirs() }

    fun draftDir(context: Context): File =
        File(context.applicationContext.cacheDir, DRAFT_DIR_NAME).apply { mkdirs() }

    private fun isSafeFileName(fileName: String?): Boolean =
        !fileName.isNullOrBlank() &&
            !fileName.contains('/') &&
            !fileName.contains('\\') &&
            !fileName.contains("..")

    /**
     * Resuelve un archivo de imagen comprobando primero la carpeta definitiva
     * y después la carpeta de borradores activos.
     */
    fun resolveImageFile(context: Context, fileName: String?): File? {
        if (!isSafeFileName(fileName)) return null
        val permanent = File(permanentDir(context), fileName!!)
        if (permanent.exists() && permanent.isFile) return permanent
        val draft = File(draftDir(context), fileName)
        if (draft.exists() && draft.isFile) return draft
        return null
    }

    /**
     * Importa una imagen desde el Photo Picker (`Uri`), aplica su orientación EXIF y la escala
     * de forma segura hasta un máximo de [MAX_SOURCE_DIMENSION_PX] px.
     */
    fun decodeNormalizedBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        val appContext = context.applicationContext
        return try {
            val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(appContext.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val maxDim = max(info.size.width, info.size.height)
                    if (maxDim > MAX_SOURCE_DIMENSION_PX) {
                        val ratio = MAX_SOURCE_DIMENSION_PX.toFloat() / maxDim.toFloat()
                        val targetW = (info.size.width * ratio).roundToInt().coerceAtLeast(1)
                        val targetH = (info.size.height * ratio).roundToInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            } else {
                decodeLegacyBitmapWithExif(appContext, uri)
            } ?: return null

            scaleDownIfNeeded(rawBitmap)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Carga el bitmap fuente guardado (de un evento ya existente o de un borrador) para re-encuadrarlo.
     */
    fun decodeSourceBitmap(context: Context, fileName: String?): Bitmap? {
        val file = resolveImageFile(context, fileName) ?: return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Genera el recorte cuadrado 720×720 exacto a partir de un bitmap fuente y el transform del editor.
     */
    fun renderCroppedSquareBitmap(
        sourceBitmap: Bitmap,
        transform: CountdownCropTransform,
        outputSizePx: Int = CROP_OUTPUT_SIZE_PX
    ): Bitmap {
        val srcRectF = CountdownCropMath.computeSourceCropRect(
            imageWidth = sourceBitmap.width,
            imageHeight = sourceBitmap.height,
            transform = transform
        )
        val srcRect = Rect(
            srcRectF.left.roundToInt().coerceIn(0, (sourceBitmap.width - 1).coerceAtLeast(0)),
            srcRectF.top.roundToInt().coerceIn(0, (sourceBitmap.height - 1).coerceAtLeast(0)),
            srcRectF.right.roundToInt().coerceIn(1, sourceBitmap.width),
            srcRectF.bottom.roundToInt().coerceIn(1, sourceBitmap.height)
        )
        val output = createBitmap(outputSizePx, outputSizePx)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            sourceBitmap,
            srcRect,
            RectF(0f, 0f, outputSizePx.toFloat(), outputSizePx.toFloat()),
            paint
        )
        return output
    }

    /**
     * Guarda tanto el recorte 2×2 como la copia optimizada del original en la carpeta de borradores.
     * Solo se moverán a almacenamiento permanente cuando el usuario pulse Aceptar/Guardar.
     */
    fun saveCroppedDraft(
        context: Context,
        sourceBitmap: Bitmap,
        transform: CountdownCropTransform,
        existingSourceFileName: String? = null
    ): SavedCustomImageDraft? {
        return try {
            val dir = draftDir(context)
            val token = UUID.randomUUID().toString().replace("-", "").take(12)

            // Si ya tenemos una copia fuente válida (al re-encuadrar sin cambiar de foto), la reutilizamos
            val reusableSource = if (existingSourceFileName != null && resolveImageFile(context, existingSourceFileName) != null) {
                existingSourceFileName
            } else {
                val newSourceName = "src_$token.jpg"
                val srcFile = File(dir, newSourceName)
                writeJpeg(sourceBitmap, srcFile, SOURCE_JPEG_QUALITY)
                newSourceName
            }

            val croppedBitmap = renderCroppedSquareBitmap(sourceBitmap, transform)
            val cropName = "crop_$token.jpg"
            val cropFile = File(dir, cropName)
            try {
                writeJpeg(croppedBitmap, cropFile, CROP_JPEG_QUALITY)
            } finally {
                croppedBitmap.recycle()
            }

            SavedCustomImageDraft(
                cropFileName = cropName,
                sourceFileName = reusableSource,
                transform = CountdownCropTransform(
                    zoom = CountdownCropMath.clampZoom(transform.zoom),
                    normalizedOffsetX = transform.normalizedOffsetX.coerceIn(-1f, 1f),
                    normalizedOffsetY = transform.normalizedOffsetY.coerceIn(-1f, 1f)
                )
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Mueve los archivos de borrador de un evento a almacenamiento permanente (`filesDir/countdown_images/`)
     * y limpia los campos de imagen si el evento ya no usa `CUSTOM_IMAGE`.
     */
    fun finalizeEventImagesForSave(context: Context, event: TripCountdownEvent): TripCountdownEvent {
        if (!event.isCustomPark() || event.backgroundType != CountdownBackgroundType.CUSTOM_IMAGE) {
            return event.copy(
                customImageFileName = null,
                customImageSourceFileName = null,
                customImageZoom = 1f,
                customImageOffsetX = 0f,
                customImageOffsetY = 0f
            )
        }
        promoteFileFromDraftToPermanent(context, event.customImageFileName)
        promoteFileFromDraftToPermanent(context, event.customImageSourceFileName)
        return event
    }

    /**
     * Elimina cualquier archivo en `filesDir/countdown_images/` que no esté referenciado
     * por ninguno de los eventos guardados actualmente.
     */
    fun pruneOrphanPermanentImages(context: Context, activeEvents: List<TripCountdownEvent>) {
        val referenced = buildSet {
            activeEvents.forEach { event ->
                if (event.isCustomPark() && event.backgroundType == CountdownBackgroundType.CUSTOM_IMAGE) {
                    event.customImageFileName?.takeIf { isSafeFileName(it) }?.let { add(it) }
                    event.customImageSourceFileName?.takeIf { isSafeFileName(it) }?.let { add(it) }
                }
            }
        }
        val dir = permanentDir(context)
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name !in referenced) {
                file.delete()
            }
        }
    }

    /**
     * Elimina de forma directa los archivos asociados a un evento concreto.
     */
    fun deleteImagesForEvent(context: Context, event: TripCountdownEvent) {
        listOf(event.customImageFileName, event.customImageSourceFileName).forEach { name ->
            if (isSafeFileName(name)) {
                File(permanentDir(context), name!!).delete()
                File(draftDir(context), name).delete()
            }
        }
    }

    /**
     * Limpia todos los archivos temporales de borradores en `cacheDir/countdown_drafts/`.
     */
    fun clearDraftImages(context: Context) {
        draftDir(context).listFiles()?.forEach { file ->
            if (file.isFile) {
                file.delete()
            }
        }
    }

    private fun promoteFileFromDraftToPermanent(context: Context, fileName: String?) {
        if (!isSafeFileName(fileName)) return
        val src = File(draftDir(context), fileName!!)
        val dst = File(permanentDir(context), fileName)
        if (!src.exists()) return
        if (dst.exists()) {
            src.delete()
            return
        }
        if (!src.renameTo(dst)) {
            src.copyTo(dst, overwrite = true)
            src.delete()
        }
    }

    private fun writeJpeg(bitmap: Bitmap, dest: File, quality: Int) {
        FileOutputStream(dest).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.flush()
        }
    }

    private fun decodeLegacyBitmapWithExif(context: Context, uri: Uri): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
        if (maxDim <= 0) return null

        var sampleSize = 1
        while ((maxDim / sampleSize) > MAX_SOURCE_DIMENSION_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        return applyExifOrientation(decoded, orientation)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap) {
            bitmap.recycle()
        }
        return transformed
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap): Bitmap {
        val maxDim = max(bitmap.width, bitmap.height)
        if (maxDim <= MAX_SOURCE_DIMENSION_PX) return bitmap
        val ratio = MAX_SOURCE_DIMENSION_PX.toFloat() / maxDim.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        val scaled = bitmap.scale(targetW, targetH)
        if (scaled !== bitmap) {
            bitmap.recycle()
        }
        return scaled
    }
}
