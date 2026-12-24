package com.ljcf.queuehub.wear.tile

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material3.ButtonColors
import androidx.wear.protolayout.material3.icon
import androidx.wear.protolayout.material3.iconEdgeButton
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.types.LayoutColor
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
import com.ljcf.queuehub.wear.data.WearShowState
import com.ljcf.queuehub.wear.data.WearTranslationProvider
import com.ljcf.queuehub.wear.presentation.POPULAR_PARKS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.time.Duration.Companion.milliseconds

@Suppress("DEPRECATION")
class ParkShowsTileService : TileService() {

    private val resourcesVersion = "1"

    private val parkLogos: Map<String, Int> = POPULAR_PARKS
        .mapNotNull { park -> park.logoRes?.let { park.id to it } }
        .toMap()

    private data class UpcomingTileShow(
        val show: WearShowState,
        val startHHMM: String,
        val displayTime: String,
        val minutesUntil: Int
    )

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val future = SettableFuture.create<TileBuilders.Tile>()
        val savedData = WearDataStore.getQueueData(this)
        val currentParkId = savedData?.parkId ?: WearDataStore.getSelectedParkId(this)

        val requestResult = runBlocking {
            withContext(Dispatchers.IO) {
                try {
                    withTimeoutOrNull(2500.milliseconds) {
                        WearQueueRepository.requestParkData(this@ParkShowsTileService, currentParkId)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }
        }

        val baseData = if (requestResult is com.ljcf.queuehub.wear.data.WearRequestResult.Success) {
            requestResult.data
        } else {
            savedData
        }

        // Si los datos guardados/recibidos no incluyen shows, intentar descarga rápida directa
        val queueData = if (baseData != null && baseData.shows.isEmpty()) {
            val fetchedShows = runBlocking {
                withContext(Dispatchers.IO) {
                    try {
                        withTimeoutOrNull(2000.milliseconds) {
                            WearQueueRepository.fetchShowsDirect(baseData.parkId)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        null
                    }
                }
            }
            if (!fetchedShows.isNullOrEmpty()) {
                baseData.copy(
                    shows = fetchedShows,
                    timeZone = baseData.timeZone ?: WearQueueRepository.getTimeZoneForPark(baseData.parkId)
                )
            } else {
                baseData
            }
        } else {
            baseData
        }

        val deviceParameters = requestParams.deviceConfiguration

        val tileLayout = if (queueData != null) {
            buildShowsTileLayout(this, queueData, deviceParameters)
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
        resources.addIdToImageMapping(
            "app_logo",
            ResourceBuilders.ImageResource.Builder()
                .setAndroidResourceByResId(appLogoAndroidRes)
                .build()
        )

        // Registrar Icono de Refresco en negro idéntico al del Tile de colas
        val refreshBytes = getBlackRefreshIconBytes(this)
        if (refreshBytes.isNotEmpty()) {
            val inlineImage = ResourceBuilders.InlineImageResource.Builder()
                .setData(refreshBytes)
                .setWidthPx(48)
                .setHeightPx(48)
                .setFormat(ResourceBuilders.IMAGE_FORMAT_UNDEFINED)
                .build()

            resources.addIdToImageMapping(
                "ic_refresh",
                ResourceBuilders.ImageResource.Builder()
                    .setInlineResource(inlineImage)
                    .build()
            )
        }

        // Registrar Logos de los 46 Parques
        parkLogos.entries.forEach { entry ->
            val parkAndroidRes = ResourceBuilders.AndroidImageResourceByResId.Builder()
                .setResourceId(entry.value)
                .build()

            resources.addIdToImageMapping(
                "park_logo_${entry.key}",
                ResourceBuilders.ImageResource.Builder()
                    .setAndroidResourceByResId(parkAndroidRes)
                    .build()
            )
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
        } catch (e: Exception) {
            e.printStackTrace()
            ByteArray(0)
        }
    }

    private fun buildShowsTileLayout(
        context: Context,
        data: WearQueueData,
        deviceParameters: DeviceParameters
    ): LayoutElementBuilders.Layout {
        val screenWidth = deviceParameters.screenWidthDp.takeIf { it > 0 } ?: 227
        val isCompactScreen = screenWidth < 205
        val cardWidthDp = (screenWidth * 0.78f).coerceIn(148f, 178f)

        val launchShowsIntent = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(context.packageName)
                    .setClassName("com.ljcf.queuehub.wear.presentation.MainActivity")
                    .addKeyToExtraMapping(
                        "open_shows",
                        ActionBuilders.AndroidBooleanExtra.Builder().setValue(true).build()
                    )
                    .build()
            )
            .build()

        val reloadAction = ActionBuilders.LoadAction.Builder().build()

        // Calcular próximos shows en la zona horaria real del parque
        val parkTimeZone = data.timeZone ?: WearQueueRepository.getTimeZoneForPark(data.parkId)
        val parkZone = TimeZone.getTimeZone(parkTimeZone)
        val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = parkZone }
        val timeSdf = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = parkZone }
        val cal = Calendar.getInstance(parkZone)
        val todayParkStr = dateSdf.format(cal.time)
        val currentParkTimeStr = timeSdf.format(cal.time)
        val nowParkMinutes = parseMinutesOfDay(currentParkTimeStr)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val tomorrowParkStr = dateSdf.format(cal.time)

        val upcomingShows = data.shows.mapNotNull { show ->
            val timesForToday = if (show.dates.isNotEmpty()) {
                show.dates[todayParkStr] ?: emptyList()
            } else {
                show.showtimes
            }
            val nextRawTime = timesForToday
                .filter { !hasShowtimePassed(it, currentParkTimeStr) }
                .minByOrNull { parseShowtimeStart(it) }
                ?: return@mapNotNull null

            val startHHMM = parseShowtimeStart(nextRawTime)
            val startMinutes = parseMinutesOfDay(startHHMM)
            val minutesUntil = (startMinutes - nowParkMinutes).coerceAtLeast(0)
            val displayTime = convertTimeToDevice(startHHMM, todayParkStr, parkTimeZone)
            UpcomingTileShow(show, startHHMM, displayTime, minutesUntil)
        }.sortedWith(
            compareBy<UpcomingTileShow> { it.startHHMM }
                .thenBy { it.show.name.lowercase(Locale.ROOT) }
        ).take(3)

        val tomorrowShowsCount = data.shows.count { show ->
            (show.dates[tomorrowParkStr] ?: emptyList()).isNotEmpty()
        }

        // 1. Cabecera: Logo del parque + Nombre del parque + Insignia "PRÓXIMOS SHOWS"
        val maxParkChars = if (isCompactScreen) 15 else 18
        val displayParkName = if (data.parkName.length > maxParkChars) {
            data.parkName.substring(0, maxParkChars - 1).trimEnd() + "…"
        } else {
            data.parkName
        }

        val parkTitleText = LayoutElementBuilders.Text.Builder()
            .setText(displayParkName)
            .setMaxLines(1)
            .setOverflow(LayoutElementBuilders.TEXT_OVERFLOW_ELLIPSIZE_END)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(if (isCompactScreen) 12f else 13f))
                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                    .setColor(argb(0xFFFFFFFF.toInt()))
                    .build()
            )
            .build()

        val parkTitleRowBuilder = LayoutElementBuilders.Row.Builder()
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)

        if (parkLogos.containsKey(data.parkId)) {
            parkTitleRowBuilder.addContent(buildCircularImage("park_logo_${data.parkId}"))
            parkTitleRowBuilder.addContent(LayoutElementBuilders.Spacer.Builder().setWidth(dp(5f)).build())
        }
        parkTitleRowBuilder.addContent(parkTitleText)

        val badgeText = LayoutElementBuilders.Text.Builder()
            .setText("🎭 ${WearTranslationProvider.getString(context, "TILE_NEXT_SHOWS")}")
            .setMaxLines(1)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(8f))
                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                    .setColor(argb(PRIMARY_COLOR))
                    .build()
            )
            .build()

        val showsBadgeBox = LayoutElementBuilders.Box.Builder()
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setBackground(
                        ModifiersBuilders.Background.Builder()
                            .setColor(argb(SOFT_GOLD_BG))
                            .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(6f)).build())
                            .build()
                    )
                    .setBorder(
                        ModifiersBuilders.Border.Builder()
                            .setWidth(dp(0.8f))
                            .setColor(argb(0x80FFD54F.toInt()))
                            .build()
                    )
                    .setPadding(
                        ModifiersBuilders.Padding.Builder()
                            .setStart(dp(7f))
                            .setEnd(dp(7f))
                            .setTop(dp(1.5f))
                            .setBottom(dp(1.5f))
                            .build()
                    )
                    .build()
            )
            .addContent(badgeText)
            .build()

        val headerBox = LayoutElementBuilders.Box.Builder()
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(
                        ModifiersBuilders.Clickable.Builder()
                            .setOnClick(launchShowsIntent)
                            .setId("open_shows_header")
                            .build()
                    )
                    .build()
            )
            .addContent(
                LayoutElementBuilders.Column.Builder()
                    .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                    .addContent(parkTitleRowBuilder.build())
                    .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(3.5f)).build())
                    .addContent(showsBadgeBox)
                    .build()
            )
            .build()

        // 2. Contenido central: Top 3 tarjetas (Opción B) o estado vacío
        val centerColumn = LayoutElementBuilders.Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)

        if (upcomingShows.isNotEmpty()) {
            upcomingShows.forEachIndexed { index, item ->
                centerColumn.addContent(
                    buildShowCard(
                        context = context,
                        item = item,
                        isNext = index == 0,
                        cardWidthDp = cardWidthDp,
                        isCompactScreen = isCompactScreen
                    )
                )
                if (index < upcomingShows.lastIndex) {
                    centerColumn.addContent(
                        LayoutElementBuilders.Spacer.Builder()
                            .setHeight(dp(if (isCompactScreen) 2.5f else 3.5f))
                            .build()
                    )
                }
            }
        } else {
            val emptyTitle = if (data.shows.isEmpty()) {
                WearTranslationProvider.getString(context, "TILE_NO_SHOWS_PARK")
            } else {
                WearTranslationProvider.getString(context, "TILE_NO_MORE_SHOWS_TODAY")
            }
            centerColumn.addContent(
                LayoutElementBuilders.Text.Builder()
                    .setText(emptyTitle)
                    .setMaxLines(2)
                    .setMultilineAlignment(LayoutElementBuilders.TEXT_ALIGN_CENTER)
                    .setFontStyle(
                        LayoutElementBuilders.FontStyle.Builder()
                            .setSize(sp(10.5f))
                            .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                            .setColor(argb(0xFFCCCCCC.toInt()))
                            .build()
                    )
                    .build()
            )

            if (tomorrowShowsCount > 0) {
                val tomorrowLabel = String.format(
                    WearTranslationProvider.getString(context, "TILE_TOMORROW_SHOWS"),
                    tomorrowShowsCount
                )
                centerColumn.addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(6f)).build())
                centerColumn.addContent(
                    LayoutElementBuilders.Box.Builder()
                        .setModifiers(
                            ModifiersBuilders.Modifiers.Builder()
                                .setBackground(
                                    ModifiersBuilders.Background.Builder()
                                        .setColor(argb(SOFT_GOLD_BG))
                                        .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(10f)).build())
                                        .build()
                                )
                                .setBorder(
                                    ModifiersBuilders.Border.Builder()
                                        .setWidth(dp(0.8f))
                                        .setColor(argb(0x80FFD54F.toInt()))
                                        .build()
                                )
                                .setPadding(
                                    ModifiersBuilders.Padding.Builder()
                                        .setStart(dp(10f))
                                        .setEnd(dp(10f))
                                        .setTop(dp(4f))
                                        .setBottom(dp(4f))
                                        .build()
                                )
                                .build()
                        )
                        .addContent(
                            LayoutElementBuilders.Text.Builder()
                                .setText("📅 $tomorrowLabel")
                                .setMaxLines(1)
                                .setFontStyle(
                                    LayoutElementBuilders.FontStyle.Builder()
                                        .setSize(sp(9.5f))
                                        .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                        .setColor(argb(PRIMARY_COLOR))
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
            } else {
                centerColumn.addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(4f)).build())
                centerColumn.addContent(
                    LayoutElementBuilders.Text.Builder()
                        .setText(WearTranslationProvider.getString(context, "TILE_TAP_OPEN"))
                        .setMaxLines(1)
                        .setFontStyle(
                            LayoutElementBuilders.FontStyle.Builder()
                                .setSize(sp(9f))
                                .setColor(argb(SUBTEXT_COLOR))
                                .build()
                        )
                        .build()
                )
            }
        }

        val centerBox = LayoutElementBuilders.Box.Builder()
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(
                        ModifiersBuilders.Clickable.Builder()
                            .setOnClick(launchShowsIntent)
                            .setId("open_shows_list")
                            .build()
                    )
                    .build()
            )
            .addContent(centerColumn.build())
            .build()

        // 3. Hora de actualización
        val updatePrefix = WearTranslationProvider.getString(context, "ACTUALIZADO_PREFIX")
        val updateTimeText = LayoutElementBuilders.Text.Builder()
            .setText("$updatePrefix${data.lastUpdated}")
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(8f))
                    .setColor(argb(SUBTEXT_COLOR))
                    .build()
            )
            .build()

        // 4. Botón inferior de actualización manual — copia exacta del Tile de colas
        val refreshClickable = ModifiersBuilders.Clickable.Builder()
            .setOnClick(reloadAction)
            .setId("refresh_shows_tile_btn")
            .build()

        val refreshButtonBox = materialScope(context, deviceParameters) {
            val goldColor = LayoutColor(PRIMARY_COLOR)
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

        // Columna principal segura dentro del círculo del reloj (sin aro exterior)
        val mainColumn = LayoutElementBuilders.Column.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(if (isCompactScreen) 20f else 26f)).build())
            .addContent(headerBox)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(expand()).build())
            .addContent(centerBox)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(expand()).build())
            .addContent(updateTimeText)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(3f)).build())
            .addContent(refreshButtonBox)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(if (isCompactScreen) 7f else 9f)).build())
            .build()

        val rootBox = LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(mainColumn)
            .build()

        return LayoutElementBuilders.Layout.Builder()
            .setRoot(rootBox)
            .build()
    }

    private fun buildShowCard(
        context: Context,
        item: UpcomingTileShow,
        isNext: Boolean,
        cardWidthDp: Float,
        isCompactScreen: Boolean
    ): LayoutElementBuilders.LayoutElement {
        val countdown = formatCountdown(context, item.minutesUntil)
        val cleanLoc = item.show.locationName?.trim()?.takeIf { it.isNotEmpty() }
        val subtitleText = if (isNext) {
            if (cleanLoc != null) "$countdown · $cleanLoc" else countdown
        } else {
            if (cleanLoc != null) "📍 $cleanLoc" else countdown
        }

        val maxTitleChars = if (isCompactScreen) 17 else 21
        val maxSubChars = if (isCompactScreen) 20 else 24
        val truncatedTitle = if (item.show.name.length > maxTitleChars) {
            item.show.name.substring(0, maxTitleChars - 1).trimEnd() + "…"
        } else {
            item.show.name
        }
        val truncatedSub = if (subtitleText.length > maxSubChars) {
            subtitleText.substring(0, maxSubChars - 1).trimEnd() + "…"
        } else {
            subtitleText
        }

        val titleElem = LayoutElementBuilders.Text.Builder()
            .setText(truncatedTitle)
            .setMaxLines(1)
            .setOverflow(LayoutElementBuilders.TEXT_OVERFLOW_ELLIPSIZE_END)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(if (isCompactScreen) 9f else 9.5f))
                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                    .setColor(argb(0xFFFFFFFF.toInt()))
                    .build()
            )
            .build()

        val subtitleElem = LayoutElementBuilders.Text.Builder()
            .setText(truncatedSub)
            .setMaxLines(1)
            .setOverflow(LayoutElementBuilders.TEXT_OVERFLOW_ELLIPSIZE_END)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(if (isCompactScreen) 7.5f else 8f))
                    .setColor(argb(if (isNext) PRIMARY_COLOR else SUBTEXT_COLOR))
                    .build()
            )
            .build()

        val leftColumn = LayoutElementBuilders.Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_START)
            .addContent(titleElem)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(1f)).build())
            .addContent(subtitleElem)
            .build()

        val timeBadge = LayoutElementBuilders.Box.Builder()
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setBackground(
                        ModifiersBuilders.Background.Builder()
                            .setColor(argb(if (isNext) PRIMARY_COLOR else SOFT_GOLD_BG))
                            .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(5f)).build())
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
            .addContent(
                LayoutElementBuilders.Text.Builder()
                    .setText(item.displayTime)
                    .setMaxLines(1)
                    .setFontStyle(
                        LayoutElementBuilders.FontStyle.Builder()
                            .setSize(sp(9.5f))
                            .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                            .setColor(argb(if (isNext) 0xFF000000.toInt() else SOFT_GOLD_TEXT))
                            .build()
                    )
                    .build()
            )
            .build()

        val row = LayoutElementBuilders.Row.Builder()
            .setWidth(expand())
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(leftColumn)
            .addContent(LayoutElementBuilders.Spacer.Builder().setWidth(expand()).build())
            .addContent(timeBadge)
            .build()

        return LayoutElementBuilders.Box.Builder()
            .setWidth(dp(cardWidthDp))
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setBackground(
                        ModifiersBuilders.Background.Builder()
                            .setColor(argb(0xFF1A1A1A.toInt()))
                            .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(9f)).build())
                            .build()
                    )
                    .setBorder(
                        ModifiersBuilders.Border.Builder()
                            .setWidth(dp(0.8f))
                            .setColor(argb(if (isNext) 0xA6FFD54F.toInt() else 0xFF333333.toInt()))
                            .build()
                    )
                    .setPadding(
                        ModifiersBuilders.Padding.Builder()
                            .setStart(dp(8f))
                            .setEnd(dp(6f))
                            .setTop(dp(if (isCompactScreen) 3f else 4f))
                            .setBottom(dp(if (isCompactScreen) 3f else 4f))
                            .build()
                    )
                    .build()
            )
            .addContent(row)
            .build()
    }

    private fun buildCircularImage(resourceId: String): LayoutElementBuilders.LayoutElement {
        val image = LayoutElementBuilders.Image.Builder()
            .setResourceId(resourceId)
            .setWidth(dp(PARK_LOGO_SIZE_DP))
            .setHeight(dp(PARK_LOGO_SIZE_DP))
            .build()

        return LayoutElementBuilders.Box.Builder()
            .setWidth(dp(PARK_LOGO_SIZE_DP))
            .setHeight(dp(PARK_LOGO_SIZE_DP))
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setBackground(
                        ModifiersBuilders.Background.Builder()
                            .setColor(argb(0xFFFFFFFF.toInt()))
                            .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(PARK_LOGO_SIZE_DP / 2f)).build())
                            .build()
                    )
                    .build()
            )
            .addContent(image)
            .build()
    }

    private fun buildEmptyTileLayout(context: Context): LayoutElementBuilders.Layout {
        val text1 = LayoutElementBuilders.Text.Builder()
            .setText("🎭 ${WearTranslationProvider.getString(context, "SHOWS_TITLE")}")
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(13f))
                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                    .setColor(argb(PRIMARY_COLOR))
                    .build()
            )
            .build()

        val text2 = LayoutElementBuilders.Text.Builder()
            .setText(WearTranslationProvider.getString(context, "TILE_TAP_OPEN"))
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(10f))
                    .setColor(argb(0xFFFFFFFF.toInt()))
                    .build()
            )
            .build()

        val column = LayoutElementBuilders.Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(text1)
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(5f)).build())
            .addContent(text2)
            .build()

        val launchIntent = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(context.packageName)
                    .setClassName("com.ljcf.queuehub.wear.presentation.MainActivity")
                    .addKeyToExtraMapping(
                        "open_shows",
                        ActionBuilders.AndroidBooleanExtra.Builder().setValue(true).build()
                    )
                    .build()
            )
            .build()

        val rootBox = LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(
                        ModifiersBuilders.Clickable.Builder()
                            .setOnClick(launchIntent)
                            .setId("open_shows_empty")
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

    private fun formatCountdown(context: Context, minutesUntil: Int): String {
        return when {
            minutesUntil <= 1 -> WearTranslationProvider.getString(context, "TILE_NOW")
            minutesUntil < 60 -> String.format(
                WearTranslationProvider.getString(context, "TILE_IN_MIN"),
                minutesUntil
            )
            else -> String.format(
                WearTranslationProvider.getString(context, "TILE_IN_HOURS_MIN"),
                minutesUntil / 60,
                minutesUntil % 60
            )
        }
    }

    companion object {
        private const val PRIMARY_COLOR = 0xFFFFD54F.toInt()
        private const val SOFT_GOLD_BG = 0xFF2B2412.toInt()
        private const val SOFT_GOLD_TEXT = 0xFFFFE082.toInt()
        private const val SUBTEXT_COLOR = 0xFF90A4AE.toInt()
        private const val PARK_LOGO_SIZE_DP = 15f

        private val HHMM_REGEX = Regex("""\b(\d{1,2}):(\d{2})\b""")

        private fun parseShowtimeStart(timeStr: String): String {
            val clean = timeStr.trim()
            val first = HHMM_REGEX.find(clean)
            if (first != null) {
                return "${first.groupValues[1].padStart(2, '0')}:${first.groupValues[2]}"
            }
            return clean.substringBefore("-").substringBefore(" ").trim()
        }

        private fun parseShowtimeEnd(timeStr: String): String {
            val clean = timeStr.trim()
            val last = HHMM_REGEX.findAll(clean).lastOrNull()
            if (last != null) {
                return "${last.groupValues[1].padStart(2, '0')}:${last.groupValues[2]}"
            }
            return parseShowtimeStart(clean)
        }

        private fun hasShowtimePassed(timeStr: String, currentParkTimeStr: String): Boolean {
            val start = parseShowtimeStart(timeStr)
            val end = parseShowtimeEnd(timeStr)
            return end in start..<currentParkTimeStr
        }

        private fun parseMinutesOfDay(hhmm: String): Int {
            val parts = hhmm.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
            return h * 60 + m
        }

        private fun convertTimeToDevice(hhmm: String, dateStr: String, parkTimeZone: String): String {
            return try {
                val parkZone = TimeZone.getTimeZone(parkTimeZone)
                val deviceZone = TimeZone.getDefault()
                if (parkZone.id == deviceZone.id) return hhmm
                val inSdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = parkZone }
                val outSdf = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = deviceZone }
                val parsed = inSdf.parse("$dateStr $hhmm")
                if (parsed != null) outSdf.format(parsed) else hhmm
            } catch (_: Exception) {
                hhmm
            }
        }
    }
}
