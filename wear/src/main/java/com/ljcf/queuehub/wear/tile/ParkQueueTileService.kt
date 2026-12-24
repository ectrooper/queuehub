package com.ljcf.queuehub.wear.tile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.material3.*
import androidx.wear.protolayout.types.LayoutColor
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.ResourceBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.ljcf.queuehub.wear.R
import com.ljcf.queuehub.wear.data.WearDataStore
import com.ljcf.queuehub.wear.data.WearQueueData
import com.ljcf.queuehub.wear.data.WearQueueRepository
import com.ljcf.queuehub.wear.data.WearRideState
import com.ljcf.queuehub.wear.data.WearTranslationProvider
import com.ljcf.queuehub.wear.presentation.POPULAR_PARKS
import android.annotation.SuppressLint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import kotlin.time.Duration.Companion.milliseconds
import kotlin.math.roundToInt

@Suppress("DEPRECATION")
class ParkQueueTileService : TileService() {

    private val resourcesVersion = "10"

    private val parkLogos: Map<String, Int> = POPULAR_PARKS
        .mapNotNull { park -> park.logoRes?.let { park.id to it } }
        .toMap()

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val future = SettableFuture.create<TileBuilders.Tile>()
        val savedData = WearDataStore.getQueueData(this)
        val currentParkId = savedData?.parkId ?: "warner"

        val requestResult = runBlocking {
            withContext(Dispatchers.IO) {
                try {
                    withTimeoutOrNull(2500.milliseconds) {
                        WearQueueRepository.requestParkData(this@ParkQueueTileService, currentParkId)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }
        }

        val queueData = if (requestResult is com.ljcf.queuehub.wear.data.WearRequestResult.Success) {
            requestResult.data
        } else {
            savedData
        }

        val deviceParameters = requestParams.deviceConfiguration

        val tileLayout = if (queueData != null) {
            buildQueueTileLayout(this, queueData, deviceParameters)
        } else {
            buildEmptyTileLayout(this)
        }

        val timeline = TimelineBuilders.Timeline.Builder()
            .addTimelineEntry(
                TimelineBuilders.TimelineEntry.Builder()
                    .setLayout(tileLayout)
                    .build()
            )
            .build()

        val tile = TileBuilders.Tile.Builder()
            .setResourcesVersion(resourcesVersion)
            .setTileTimeline(timeline)
            .build()

        future.set(tile)
        return future
    }

    @Deprecated("Deprecated in Java")
    @SuppressLint("WrongThread")
    @Suppress("DEPRECATION", "WorkerThread", "WrongThread")
    override fun onResourcesRequest(requestParams: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> {
        val future = SettableFuture.create<ResourceBuilders.Resources>()
        val resources = ResourceBuilders.Resources.Builder()
            .setVersion(resourcesVersion)

        // Registrar Logo App
        val appLogoAndroidRes = ResourceBuilders.AndroidImageResourceByResId.Builder()
            .setResourceId(R.drawable.app_logo)
            .build()

        val appLogoImageRes = ResourceBuilders.ImageResource.Builder()
            .setAndroidResourceByResId(appLogoAndroidRes)
            .build()

        resources.addIdToImageMapping("app_logo", appLogoImageRes)

        // Registrar Icono de Refresco en negro idéntico al de la app
        val refreshBytes = getBlackRefreshIconBytes(this)
        if (refreshBytes.isNotEmpty()) {
            val inlineImage = ResourceBuilders.InlineImageResource.Builder()
                .setData(refreshBytes)
                .setWidthPx(48)
                .setHeightPx(48)
                .setFormat(ResourceBuilders.IMAGE_FORMAT_UNDEFINED)
                .build()

            val imageRes = ResourceBuilders.ImageResource.Builder()
                .setInlineResource(inlineImage)
                .build()

            resources.addIdToImageMapping("ic_refresh", imageRes)
        }

        // Registrar Logos de Parques
        parkLogos.entries.forEach { entry ->
            val parkAndroidRes = ResourceBuilders.AndroidImageResourceByResId.Builder()
                .setResourceId(entry.value)
                .build()

            val parkImageRes = ResourceBuilders.ImageResource.Builder()
                .setAndroidResourceByResId(parkAndroidRes)
                .build()

            resources.addIdToImageMapping("park_logo_${entry.key}", parkImageRes)
        }

        future.set(resources.build())
        return future
    }

    private fun getBlackRefreshIconBytes(context: Context): ByteArray {
        return try {
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_refresh)?.mutate() ?: return ByteArray(0)
            DrawableCompat.setTint(drawable, Color.BLACK)
            val bitmap = drawable.toBitmap(48, 48, Bitmap.Config.ARGB_8888)
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.toByteArray()
        } catch (_: Exception) {
            ByteArray(0)
        }
    }

    private fun buildQueueTileLayout(
        context: Context,
        data: WearQueueData,
        deviceParameters: androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
    ): LayoutElementBuilders.Layout {
        val primaryColor = 0xFFFFD54F.toInt()
        val subtextColor = 0xFF90A4AE.toInt()

        val launchIntent = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(context.packageName)
                    .setClassName("com.ljcf.queuehub.wear.presentation.MainActivity")
                    .build()
            )
            .build()

        val reloadAction = ActionBuilders.LoadAction.Builder().build()

        // 1. Logo de la App encima de QUEUE HUB
        val appLogoImage = buildCircularImage("app_logo", 14f)

        val appTitleText = LayoutElementBuilders.Text.Builder()
            .setText("QUEUE HUB")
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(10f))
                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                    .setColor(argb(primaryColor))
                    .build()
            )
            .build()

        val appHeaderColumn = LayoutElementBuilders.Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(appLogoImage)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(1f)).build())
            .addContent(appTitleText)
            .build()

        // 2. Logo del Parque + Nombre del Parque
        val parkTitleText = LayoutElementBuilders.Text.Builder()
            .setText(data.parkName)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(14f))
                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                    .setColor(argb(0xFFFFFFFF.toInt()))
                    .build()
            )
            .build()

        val parkTitleRowBuilder = LayoutElementBuilders.Row.Builder()
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)

        if (parkLogos.containsKey(data.parkId)) {
            val parkLogoImage = buildCircularImage("park_logo_${data.parkId}", 16f)
            parkTitleRowBuilder.addContent(parkLogoImage)
            parkTitleRowBuilder.addContent(LayoutElementBuilders.Spacer.Builder().setWidth(dp(5f)).build())
        }

        parkTitleRowBuilder.addContent(parkTitleText)

        // 3. Info Row (Insignia Afluencia | Clima)
        val infoRowBuilder = LayoutElementBuilders.Row.Builder()
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)

        var hasPreviousItem = false

        // Afluencia / Cerrado Badge
        val displayCrowd = if (!data.isParkOpen) "CERRADO" else (data.crowdLevel ?: "CERRADO")
        if (displayCrowd.isNotEmpty()) {
            val crowdBgInt = when (displayCrowd.uppercase()) {
                "MUY BAJA", "BAJA" -> 0xFF1B3821.toInt()
                "MEDIA" -> 0xFF38321B.toInt()
                "ALTA" -> 0xFF38291B.toInt()
                "MUY ALTA" -> 0xFF381B1B.toInt()
                "EXTREMA" -> 0xFF381B38.toInt()
                else -> 0xFF381B1B.toInt()
            }
            val crowdTextColorInt = when (displayCrowd.uppercase()) {
                "MUY BAJA", "BAJA" -> 0xFF81C784.toInt()
                "MEDIA" -> 0xFFFFD54F.toInt()
                "ALTA" -> 0xFFFFB74D.toInt()
                "MUY ALTA" -> 0xFFE57373.toInt()
                "EXTREMA" -> 0xFFE040FB.toInt()
                else -> 0xFFE57373.toInt()
            }

            val badgeText = LayoutElementBuilders.Text.Builder()
                .setText(displayCrowd)
                .setFontStyle(
                    LayoutElementBuilders.FontStyle.Builder()
                        .setSize(sp(9f))
                        .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                        .setColor(argb(crowdTextColorInt))
                        .build()
                )
                .build()

            val badgeBox = LayoutElementBuilders.Box.Builder()
                .setModifiers(
                    ModifiersBuilders.Modifiers.Builder()
                        .setBackground(
                            ModifiersBuilders.Background.Builder()
                                .setColor(argb(crowdBgInt))
                                .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(4f)).build())
                                .build()
                        )
                        .setPadding(
                            ModifiersBuilders.Padding.Builder()
                                .setStart(dp(5f))
                                .setEnd(dp(5f))
                                .setTop(dp(2f))
                                .setBottom(dp(2f))
                                .build()
                        )
                        .build()
                )
                .addContent(badgeText)
                .build()

            infoRowBuilder.addContent(badgeBox)
            hasPreviousItem = true
        }

        // Clima
        if (data.temp != null) {
            if (hasPreviousItem) {
                val pipeSeparator = LayoutElementBuilders.Text.Builder()
                    .setText(" | ")
                    .setFontStyle(
                        LayoutElementBuilders.FontStyle.Builder()
                            .setSize(sp(9f))
                            .setColor(argb(subtextColor))
                            .build()
                    )
                    .build()
                infoRowBuilder.addContent(pipeSeparator)
            }
            val emoji = getWeatherEmoji(data.weatherCode)
            val weatherText = LayoutElementBuilders.Text.Builder()
                .setText("$emoji ${data.temp.roundToInt()}°C")
                .setFontStyle(
                    LayoutElementBuilders.FontStyle.Builder()
                        .setSize(sp(9f))
                        .setColor(argb(0xFFFFFFFF.toInt()))
                        .build()
                )
                .build()

            infoRowBuilder.addContent(weatherText)
        }

        // 4. Hora de actualización
        val updateTimeText = LayoutElementBuilders.Text.Builder()
            .setText("Act: ${data.lastUpdated}")
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(8f))
                    .setColor(argb(subtextColor))
                    .build()
            )
            .build()

        // 5. Botón de actualización manual estilo Material 3 EdgeButton (forma de judía)
        val refreshClickable = ModifiersBuilders.Clickable.Builder()
            .setOnClick(reloadAction)
            .setId("refresh_tile_now_btn")
            .build()

        val refreshButtonBox = materialScope(context, deviceParameters) {
            val goldColor = LayoutColor(primaryColor)
            val blackColor = LayoutColor(0xFF000000.toInt())
            iconEdgeButton(
                onClick = refreshClickable,
                iconContent = { icon("ic_refresh") },
                colors = ButtonColors(
                    containerColor = goldColor,
                    iconColor = blackColor
                )
            )
        }

        // Cabecera interactiva que abre la app con intros
        val appHeaderBox = LayoutElementBuilders.Box.Builder()
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(
                        ModifiersBuilders.Clickable.Builder()
                            .setOnClick(launchIntent)
                            .setId("open_app_header")
                            .build()
                    )
                    .build()
            )
            .addContent(
                LayoutElementBuilders.Column.Builder()
                    .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                    .addContent(appHeaderColumn)
                    // Intro 1: Entre Queue Hub y Nombre del parque
                    .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(6f)).build())
                    .addContent(parkTitleRowBuilder.build())
                    // Intro 2: Entre Nombre del parque y cartel de afluencia/clima (aumentado espacio)
                    .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(8f)).build())
                    .addContent(infoRowBuilder.build())
                    .build()
            )
            .build()

        // Top 5 Atracciones interactivas que abren la app
        val ridesColumn = LayoutElementBuilders.Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)

        val ridesToDisplay = data.rides
            .sortedWith(compareByDescending<WearRideState> { it.isOpen }.thenByDescending { it.waitTime })
            .take(5)

        if (ridesToDisplay.isNotEmpty()) {
            ridesToDisplay.forEach { ride ->
                ridesColumn.addContent(buildRideRow(context, ride))
                ridesColumn.addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(1.5f)).build())
            }
        } else {
            val noRidesText = LayoutElementBuilders.Text.Builder()
                .setText("Sin atracciones activas")
                .setFontStyle(
                    LayoutElementBuilders.FontStyle.Builder()
                        .setSize(sp(11f))
                        .setColor(argb(subtextColor))
                        .build()
                )
                .build()
            ridesColumn.addContent(noRidesText)
        }

        val ridesBox = LayoutElementBuilders.Box.Builder()
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(
                        ModifiersBuilders.Clickable.Builder()
                            .setOnClick(launchIntent)
                            .setId("open_app_rides")
                            .build()
                    )
                    .build()
            )
            .addContent(ridesColumn.build())
            .build()

        // Column principal uniendo bloques con centrado e intros
        val columnBuilder = LayoutElementBuilders.Column.Builder()
            .setWidth(expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(appHeaderBox)
            // Intro 3: Entre afluencia/clima y la lista de atracciones (aumentado espacio)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(8.5f)).build())
            .addContent(ridesBox)
            // Intro 4: Entre la lista de atracciones y la hora de actualización
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(6f)).build())
            .addContent(updateTimeText)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(3f)).build())
            .addContent(refreshButtonBox)

        // Aro perimetral adaptativo en el borde del reloj con el color de afluencia
        val ringColorInt = when (displayCrowd.uppercase()) {
            "MUY BAJA", "BAJA" -> 0xFF81C784.toInt()
            "MEDIA" -> 0xFFFFD54F.toInt()
            "ALTA" -> 0xFFFFB74D.toInt()
            "MUY ALTA" -> 0xFFE57373.toInt()
            "EXTREMA" -> 0xFFE040FB.toInt()
            else -> 0xFFE57373.toInt()
        }

        val outerArcLine = LayoutElementBuilders.ArcLine.Builder()
            .setLength(DimensionBuilders.degrees(360f))
            .setThickness(dp(3.5f))
            .setColor(argb(ringColorInt))
            .build()

        val outerArc = LayoutElementBuilders.Arc.Builder()
            .addContent(outerArcLine)
            .build()

        val rootBox = LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(columnBuilder.build())
            .addContent(outerArc)
            .build()

        return LayoutElementBuilders.Layout.Builder()
            .setRoot(rootBox)
            .build()
    }

    private fun buildCircularImage(resourceId: String, sizeDp: Float): LayoutElementBuilders.LayoutElement {
        val image = LayoutElementBuilders.Image.Builder()
            .setResourceId(resourceId)
            .setWidth(dp(sizeDp))
            .setHeight(dp(sizeDp))
            .build()

        return LayoutElementBuilders.Box.Builder()
            .setWidth(dp(sizeDp))
            .setHeight(dp(sizeDp))
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setBackground(
                        ModifiersBuilders.Background.Builder()
                            .setColor(argb(0xFFFFFFFF.toInt()))
                            .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(sizeDp / 2f)).build())
                            .build()
                    )
                    .build()
            )
            .addContent(image)
            .build()
    }

    private fun buildRideRow(context: Context, ride: WearRideState): LayoutElementBuilders.LayoutElement {
        val rideName = if (ride.name.length > 18) ride.name.substring(0, 17) + "…" else ride.name
        val statusUpper = ride.status?.uppercase()
        val isSpecialStatus = !ride.isOpen && (statusUpper == "DOWN" || statusUpper == "NOT_OPERATING" || statusUpper == "REFURBISHMENT" || statusUpper == "CLOSED_TODAY")
        val waitText = when {
            ride.isOpen || statusUpper == "OPERATING" || statusUpper == "FULL" -> "${ride.waitTime} min"
            statusUpper == "DOWN" -> WearTranslationProvider.getString(context, "STATUS_DOWN")
            statusUpper == "NOT_OPERATING" -> WearTranslationProvider.getString(context, "STATUS_NOT_OPERATING")
            statusUpper == "REFURBISHMENT" -> WearTranslationProvider.getString(context, "STATUS_REFURBISHMENT")
            statusUpper == "CLOSED_TODAY" -> WearTranslationProvider.getString(context, "STATUS_CLOSED_TODAY")
            else -> WearTranslationProvider.getString(context, "CERRADO_RIDE")
        }
        val waitColor = when {
            ride.isOpen || statusUpper == "OPERATING" || statusUpper == "FULL" -> when {
                ride.waitTime <= 15 -> 0xFF81C784.toInt()
                ride.waitTime <= 40 -> 0xFFFFB74D.toInt()
                else -> 0xFFE57373.toInt()
            }
            statusUpper == "DOWN" || statusUpper == "NOT_OPERATING" -> 0xFFFFD54F.toInt()
            statusUpper == "REFURBISHMENT" -> 0xFF90A4AE.toInt()
            else -> 0xFFE57373.toInt()
        }

        val nameElement = LayoutElementBuilders.Text.Builder()
            .setText(rideName)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(10.5f))
                    .setColor(argb(0xFFFFFFFF.toInt()))
                    .build()
            )
            .build()

        val timeElement = LayoutElementBuilders.Text.Builder()
            .setText(waitText)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(if (isSpecialStatus) 8.5f else 10.5f))
                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                    .setColor(argb(waitColor))
                    .build()
            )
            .build()

        return LayoutElementBuilders.Row.Builder()
            .setWidth(dp(185f))
            .addContent(nameElement)
            .addContent(LayoutElementBuilders.Spacer.Builder().setWidth(expand()).build())
            .addContent(timeElement)
            .build()
    }

    private fun buildEmptyTileLayout(context: Context): LayoutElementBuilders.Layout {
        val primaryColor = 0xFFFFD54F.toInt()

        val text1 = LayoutElementBuilders.Text.Builder()
            .setText("QUEUE HUB")
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(13f))
                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                    .setColor(argb(primaryColor))
                    .build()
            )
            .build()

        val text2 = LayoutElementBuilders.Text.Builder()
            .setText("Abre la app o selecciona parque")
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(10f))
                    .setColor(argb(0xFFFFFFFF.toInt()))
                    .build()
            )
            .build()

        val column = LayoutElementBuilders.Column.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(text1)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(4f)).build())
            .addContent(text2)
            .build()

        val launchIntent = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(context.packageName)
                    .setClassName("com.ljcf.queuehub.wear.presentation.MainActivity")
                    .build()
            )
            .build()

        val rootBox = LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(
                        ModifiersBuilders.Clickable.Builder()
                            .setOnClick(launchIntent)
                            .setId("open_app")
                            .build()
                    )
                    .build()
            )
            .addContent(column)
            .build()

        return LayoutElementBuilders.Layout.Builder()
            .setRoot(rootBox)
            .build()
    }

    private fun getWeatherEmoji(code: Int?): String {
        if (code == null) return "☀️"
        return when (code) {
            0 -> "☀️"
            1, 2 -> "⛅"
            3 -> "☁️"
            45, 48 -> "🌫️"
            51, 53, 55, 56, 57 -> "🌦️"
            61, 63, 65, 80, 81, 82 -> "🌧️"
            66, 67, 71, 73, 75, 77, 85, 86 -> "❄️"
            95, 96, 99 -> "⛈️"
            else -> "☀️"
        }
    }
}
