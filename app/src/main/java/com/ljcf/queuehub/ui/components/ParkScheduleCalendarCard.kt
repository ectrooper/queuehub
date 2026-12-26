package com.ljcf.queuehub.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ljcf.queuehub.Icons_Default_ChevronLeft
import com.ljcf.queuehub.Icons_Default_ChevronRight
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.ParkForecast
import com.ljcf.queuehub.data.ParkScheduleDay
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.formatHourRangeHelper
import com.ljcf.queuehub.formatYearMonthTitle
import com.ljcf.queuehub.getCrowdLevelColor
import com.ljcf.queuehub.mapHasKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun formatGroupedHolidayDates(dates: List<String>, langCode: String): String {
    if (dates.isEmpty()) return ""
    val sdfInput = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val parsedDates = dates.mapNotNull {
        try {
            val d = sdfInput.parse(it)
            if (d != null) {
                val cal = Calendar.getInstance().apply { time = d }
                Triple(cal.get(Calendar.DAY_OF_MONTH), d, it)
            } else null
        } catch (_: Exception) { null }
    }.sortedBy { it.first }

    if (parsedDates.isEmpty()) return dates.joinToString(", ")

    val dayNumbers = parsedDates.map { it.first }.distinct().sorted()
    val runs = mutableListOf<MutableList<Int>>()
    var currentRun = mutableListOf<Int>()

    for (day in dayNumbers) {
        if (currentRun.isEmpty() || day == currentRun.last() + 1) {
            currentRun.add(day)
        } else {
            runs.add(currentRun)
            currentRun = mutableListOf(day)
        }
    }
    if (currentRun.isNotEmpty()) runs.add(currentRun)

    val runsFormatted = runs.joinToString(", ") { run ->
        when (run.size) {
            1 -> "${run[0]}"
            else -> "${run.first()}-${run.last()}"
        }
    }

    val sampleDate = parsedDates.first().second
    val monthFmt = SimpleDateFormat("MMM", Locale.forLanguageTag(langCode)).format(sampleDate)

    return "$runsFormatted $monthFmt"
}

data class CalendarHolidayLegendItem(
    val index: Int,
    val dateFormatted: String,
    val description: String
)

@Composable
fun Star3dIcon(modifier: Modifier = Modifier, size: Dp = 12.dp) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = Color(0xFFE65100),
            modifier = Modifier.size(size)
        )
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = Color(0xFFFFD54F),
            modifier = Modifier
                .size(size * 0.83f)
                .offset(x = (-0.5).dp, y = (-0.5).dp)
        )
    }
}

fun getCalendarDaysForMonth(yearMonthStr: String): List<Date?> {
    val res = mutableListOf<Date?>()
    try {
        val pts = yearMonthStr.split("-")
        val cal = Calendar.getInstance()
        cal.set(pts[0].toInt(), pts[1].toInt() - 1, 1)
        repeat(
            when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
        ) { res.add(null) }
        for (i in 1..cal.getActualMaximum(Calendar.DAY_OF_MONTH)) {
            cal.set(Calendar.DAY_OF_MONTH, i)
            res.add(cal.time)
        }
    } catch (_: Exception) {}
    return res
}

@Composable
fun CalendarScrollableContentWithIndicators(
    modifier: Modifier = Modifier,
    scrollState: ScrollState,
    horizontalPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val canScroll by remember { derivedStateOf { scrollState.maxValue > 0 } }
    val isAtTop by remember { derivedStateOf { scrollState.value == 0 } }
    val isAtBottom by remember { derivedStateOf { scrollState.value == scrollState.maxValue } }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = horizontalPadding),
            content = content
        )

        if (canScroll) {
            AnimatedVisibility(
                visible = !isAtTop,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 1.dp)
            ) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    null,
                    tint = Color(0xFFFFD54F).copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 1.dp)
                    .width(2.dp)
                    .fillMaxHeight(0.6f)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.2f)
                        .align(Alignment.TopCenter)
                        .graphicsLayer {
                            val scrollFraction = if (scrollState.maxValue > 0) scrollState.value.toFloat() / scrollState.maxValue.toFloat() else 0f
                            val thumbHeight = size.height
                            val trackHeight = thumbHeight / 0.2f
                            val scrollRange = trackHeight - thumbHeight
                            translationY = scrollRange * scrollFraction
                        }
                        .background(Color(0xFFFFD54F).copy(alpha = 0.4f), CircleShape)
                )
            }

            AnimatedVisibility(
                visible = !isAtBottom,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 4.dp, end = 1.dp)
            ) {
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    null,
                    tint = Color(0xFFFFD54F).copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun CalendarSlidingTabSelector(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
            .padding(4.dp)
    ) {
        val currentMaxWidth = maxWidth
        val tabWidth = remember(currentMaxWidth, options.size) { currentMaxWidth / options.size }
        val indicatorOffset = animateDpAsState(
            targetValue = remember(tabWidth, selectedIndex) { tabWidth * selectedIndex },
            animationSpec = spring(stiffness = Spring.StiffnessLow),
            label = "tabIndicator"
        )

        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(x = indicatorOffset.value.roundToPx(), y = 0) }
                .width(tabWidth)
                .height(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFFFD54F))
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color.Black else Color.White,
                    animationSpec = tween(durationMillis = 200),
                    label = "textColor"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onOptionSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ParkScheduleCalendarView(
    parkSchedule: List<ParkScheduleDay>,
    parkForecast: ParkForecast?,
    currentMonthStr: String,
    currentLang: AppLanguage,
    selectedPark: ThemePark,
    isHsnActive: Boolean = false,
    onInfoVisibilityChange: (Boolean) -> Unit = {},
    onMonthChange: (String) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Horarios, 1: Afluencia
    var showCrowdInfo by remember { mutableStateOf(false) }

    val monthsIncluded = remember(parkSchedule, parkForecast, selectedTab) {
        if (selectedTab == 0) {
            if (parkSchedule.isEmpty()) {
                val list = mutableListOf<String>()
                val cal = Calendar.getInstance(TimeZone.getTimeZone(selectedPark.timeZone), locale)
                val sdf = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = TimeZone.getTimeZone(selectedPark.timeZone) }
                repeat(6) { list.add(sdf.format(cal.time)); cal.add(Calendar.MONTH, 1) }
                list
            } else parkSchedule.map { it.date.substring(0, 7) }.distinct().sorted()
        } else {
            if (parkForecast == null || parkForecast.predictions.isEmpty()) {
                val list = mutableListOf<String>()
                val cal = Calendar.getInstance(TimeZone.getTimeZone(selectedPark.timeZone), locale)
                val sdf = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = TimeZone.getTimeZone(selectedPark.timeZone) }
                repeat(6) { list.add(sdf.format(cal.time)); cal.add(Calendar.MONTH, 1) }
                list
            } else {
                val limitDate = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 60) }.time
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                parkForecast.predictions
                    .filter {
                        try {
                            val pDate = sdf.parse(it.date)
                            pDate != null && pDate.before(limitDate)
                        } catch (_: Exception) { true }
                    }
                    .map { it.date.substring(0, 7) }
                    .distinct()
                    .sorted()
            }
        }
    }

    LaunchedEffect(monthsIncluded, currentMonthStr) {
        if (currentMonthStr.isEmpty() && monthsIncluded.isNotEmpty()) {
            val todayStr = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
            onMonthChange(if (monthsIncluded.contains(todayStr)) todayStr else monthsIncluded.first())
        } else if (currentMonthStr.isNotEmpty() && !monthsIncluded.contains(currentMonthStr)) {
            onMonthChange(monthsIncluded.first())
        }
    }

    // Identificación y mapeo de festivos del mes activo (agrupados por tipo)
    val holidayLegendItems = remember { mutableListOf<CalendarHolidayLegendItem>() }
    val holidayDayIndicesMap = remember(parkForecast, currentMonthStr, currentLang) {
        holidayLegendItems.clear()
        val indexMap = mutableMapOf<String, Int>()
        if (parkForecast != null && currentMonthStr.isNotEmpty()) {
            val monthPredictions = parkForecast.predictions.filter { it.date.startsWith(currentMonthStr) }
            
            // 1. Recopilar días especiales con su descripción
            val predWithDesc = monthPredictions.mapNotNull { pred ->
                val isHoliday = pred.isHoliday
                val isBridgeDay = pred.isBridgeDay
                val isSchoolVacation = pred.isSchoolVacation || pred.holidayName.equals("Festivo", ignoreCase = true)
                val holidayName = pred.holidayName

                if (isHoliday || isBridgeDay || isSchoolVacation || !holidayName.isNullOrEmpty()) {
                    val desc = when {
                        !holidayName.isNullOrEmpty() && !holidayName.equals("Festivo", ignoreCase = true) -> holidayName
                        isSchoolVacation -> TranslationProvider.translate("HOLIDAY_SCHOOL_VACATION", currentLang)
                        isBridgeDay -> TranslationProvider.translate("HOLIDAY_BRIDGE", currentLang)
                        isHoliday -> TranslationProvider.translate("HOLIDAY_PUBLIC", currentLang)
                        else -> TranslationProvider.translate("HOLIDAY_SPECIAL", currentLang)
                    }
                    Pair(pred.date, desc)
                } else null
            }

            // 2. Agrupar por descripción para asignar un único número de insignia por grupo
            val groupedByDesc = predWithDesc.groupBy { it.second }
            var counter = 1

            groupedByDesc.forEach { (desc, items) ->
                val idx = counter++
                val dateList = items.map { it.first }.sorted()

                dateList.forEach { dateStr ->
                    indexMap[dateStr] = idx
                }

                val dateFmt = formatGroupedHolidayDates(dateList, currentLang.code)
                holidayLegendItems.add(CalendarHolidayLegendItem(idx, dateFmt, desc))
            }
        }
        indexMap
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        CalendarSlidingTabSelector(
            options = listOf(
                TranslationProvider.translate("TAB_SCHEDULE", currentLang) + " ⏰",
                TranslationProvider.translate("TAB_CROWD", currentLang) + " 📈"
            ),
            selectedIndex = selectedTab,
            onOptionSelected = {
                selectedTab = it
                if (it == 0) {
                    showCrowdInfo = false
                    onInfoVisibilityChange(false)
                }
            }
        )

        val scrollState = rememberScrollState()
        CalendarScrollableContentWithIndicators(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            scrollState = scrollState
        ) {
            Column(modifier = Modifier.fillMaxWidth().animateContentSize()) {
                if (currentMonthStr.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                        RollerCoasterLoader(modifier = Modifier.width(100.dp).height(50.dp), color = Color(0xFFFFD54F))
                    }
                    return@Column
                }

                val currentIndex = monthsIncluded.indexOf(currentMonthStr).coerceAtLeast(0)
                val hasPrev = currentIndex > 0
                val hasNext = currentIndex < monthsIncluded.size - 1

                AnimatedVisibility(
                    visible = showCrowdInfo && selectedTab == 1,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(text = TranslationProvider.translate("CROWD_INFO_TITLE", currentLang), color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp)).padding(16.dp)) {
                            val crowdInfoRaw = TranslationProvider.translate("CROWD_INFO_BODY", currentLang)
                            val parkFanLinkStyles = remember {
                                TextLinkStyles(
                                    style = SpanStyle(
                                        color = Color(0xFFFFD54F),
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = TextDecoration.Underline
                                    ),
                                    pressedStyle = SpanStyle(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = TextDecoration.Underline
                                    )
                                )
                            }
                            val crowdInfoAnnotated = remember(crowdInfoRaw, parkFanLinkStyles) {
                                buildAnnotatedString {
                                    val token = "park.fan"
                                    val idx = crowdInfoRaw.indexOf(token, ignoreCase = true)
                                    if (idx >= 0) {
                                        append(crowdInfoRaw.substring(0, idx))
                                        withLink(LinkAnnotation.Url(url = "https://park.fan", styles = parkFanLinkStyles)) {
                                            append(crowdInfoRaw.substring(idx, idx + token.length))
                                        }
                                        append(crowdInfoRaw.substring(idx + token.length))
                                    } else {
                                        append(crowdInfoRaw)
                                    }
                                }
                            }
                            Text(text = crowdInfoAnnotated, color = Color(0xFFE6E1E5), fontSize = 13.sp, lineHeight = 18.sp)
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                showCrowdInfo = false
                                onInfoVisibilityChange(false)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F), contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(TranslationProvider.translate("ENTENDIDO", currentLang), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (!showCrowdInfo || selectedTab != 1) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (hasPrev) onMonthChange(monthsIncluded[currentIndex - 1]) }, enabled = hasPrev) {
                            Icon(Icons_Default_ChevronLeft, null, tint = if (hasPrev) Color(0xFFFFD54F) else Color.Gray.copy(alpha = 0.4f))
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
                            AnimatedContent(
                                targetState = currentMonthStr,
                                transitionSpec = {
                                    if (monthsIncluded.indexOf(targetState) > monthsIncluded.indexOf(initialState)) slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
                                    else slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                                },
                                label = "MonthTitle"
                            ) { targetMonth ->
                                Text(
                                    text = formatYearMonthTitle(targetMonth, currentLang).uppercase(),
                                    color = Color(0xFFFFD54F),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    letterSpacing = 1.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        IconButton(onClick = { if (hasNext) onMonthChange(monthsIncluded[currentIndex + 1]) }, enabled = hasNext) {
                            Icon(Icons_Default_ChevronRight, null, tint = if (hasNext) Color(0xFFFFD54F) else Color.Gray.copy(alpha = 0.4f))
                        }
                    }

                    val weekDays = when (currentLang) {
                        AppLanguage.EN -> listOf("M", "T", "W", "T", "F", "S", "S")
                        AppLanguage.FR -> listOf("L", "M", "M", "J", "V", "S", "D")
                        AppLanguage.DE -> listOf("M", "D", "M", "D", "F", "S", "S")
                        AppLanguage.IT -> listOf("L", "M", "M", "G", "V", "S", "D")
                        AppLanguage.PT -> listOf("S", "T", "Q", "Q", "S", "S", "D")
                        else -> listOf("L", "M", "X", "J", "V", "S", "D")
                    }

                    val activeMonthSchedule = remember(parkSchedule, currentMonthStr) {
                        if (currentMonthStr.isNotEmpty()) parkSchedule.filter { it.date.startsWith(currentMonthStr) }
                        else emptyList()
                    }

                    val scheduleColorsMap = remember(activeMonthSchedule, isHsnActive, locale, selectedPark) {
                        val map = mutableMapOf<String, Color>()
                        map["Cerrado"] = Color(0xFFFF5252).copy(alpha = 0.6f)
                        map["Sin horario"] = Color(0x33989DB0)

                        val regularPalette = listOf(
                            Color(0xFF00E676), // Verde esmeralda brillante
                            Color(0xFF00E5FF), // Cian / Azul eléctrico
                            Color(0xFFFFEA00), // Amarillo oro brillante
                            Color(0xFFE040FB), // Magenta / Púrpura brillante
                            Color(0xFFFF6D00), // Naranja Intenso
                            Color(0xFF2979FF), // Azul real brillante
                            Color(0xFFFF4081), // Rosa brillante
                            Color(0xFF1DE9B6)  // Menta / Turquesa
                        )

                        val extendedPalette = listOf(
                            Color(0xFF8E24AA), // Morado profundo
                            Color(0xFF1565C0), // Azul oscuro
                            Color(0xFFFFAB00), // Ámbar intenso
                            Color(0xFFFF6E40), // Coral brillante
                            Color(0xFF3D5AFE)  // Índigo brillante
                        )

                        val uniqueReg = activeMonthSchedule.map {
                            if (it.type == "CLOSED") "Cerrado"
                            else formatHourRangeHelper(it.openingTime, it.closingTime, locale, selectedPark.timeZone, if (isHsnActive) it.specialOpeningTime else null)
                        }.distinct().filter { it != "Cerrado" && it != "Sin horario" }

                        uniqueReg.sorted().forEachIndexed { index, range ->
                            map[range] = regularPalette[index % regularPalette.size]
                        }

                        val uniqueExt = activeMonthSchedule.filter { it.hasExtended }.map {
                            formatHourRangeHelper(it.extendedOpeningTime, it.extendedClosingTime, locale, selectedPark.timeZone)
                        }.distinct()

                        uniqueExt.sorted().forEachIndexed { index, range ->
                            map["EXT_$range"] = extendedPalette[index % extendedPalette.size]
                        }

                        map
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            weekDays.forEach {
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Text(text = it, color = Color(0xFF989DB0), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = currentMonthStr,
                            transitionSpec = {
                                if (monthsIncluded.indexOf(targetState) > monthsIncluded.indexOf(initialState)) slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
                                else slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                            },
                            label = "MonthSlide"
                        ) { targetMonth ->
                            if ((selectedPark == ThemePark.ISLA_MAGICA || (selectedPark == ThemePark.WARNER && isHsnActive)) && selectedTab == 1) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val msg = if (isHsnActive) TranslationProvider.translate("HSN_CROWD_NO_DATA", currentLang) else TranslationProvider.translate("SIN_PREVISION_AFLUENCIA", currentLang)
                                    Text(
                                        text = msg,
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 14.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 20.sp
                                    )
                                }
                            } else {
                                val daysList = getCalendarDaysForMonth(targetMonth)

                                val tabRotation by animateFloatAsState(
                                    targetValue = if (selectedTab == 0) 0f else 180f,
                                    animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                                    label = "TabFlip"
                                )

                                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    daysList.chunked(7).filter { row -> row.any { it != null } }.forEach { rowDays ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            rowDays.forEach { dateItem ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(0.82f)
                                                        .padding(1.5.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (dateItem != null) {
                                                        val cal = Calendar.getInstance(locale).apply { time = dateItem }
                                                        val dayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                                            timeZone = TimeZone.getTimeZone(selectedPark.timeZone)
                                                        }.format(dateItem)

                                                        val todayCal = Calendar.getInstance(TimeZone.getTimeZone(selectedPark.timeZone)).apply {
                                                            set(Calendar.HOUR_OF_DAY, 0)
                                                            set(Calendar.MINUTE, 0)
                                                            set(Calendar.SECOND, 0)
                                                            set(Calendar.MILLISECOND, 0)
                                                        }
                                                        val isPast = cal.before(todayCal)
                                                        val isToday = cal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                                                                      cal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
                                                        val badgeIdx = holidayDayIndicesMap[dayStr]

                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .graphicsLayer {
                                                                    rotationY = tabRotation
                                                                    cameraDistance = 12f * density
                                                                },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (tabRotation <= 90f) {
                                                                // CARA A: HORARIOS
                                                                val daySched = parkSchedule.find { it.date == dayStr }
                                                                val dayForecastPred = parkForecast?.predictions?.find { it.date == dayStr }
                                                                val isClosedByForecast = dayForecastPred != null && (
                                                                    dayForecastPred.status.equals("CLOSED", ignoreCase = true) ||
                                                                    dayForecastPred.crowdLevel.equals("CLOSED", ignoreCase = true) ||
                                                                    dayForecastPred.crowdLevel.isBlank()
                                                                )

                                                                val range = if (daySched != null) {
                                                                    if (daySched.type == "CLOSED" || (daySched.openingTime.isNullOrEmpty() && daySched.closingTime.isNullOrEmpty())) "Cerrado"
                                                                    else formatHourRangeHelper(daySched.openingTime, daySched.closingTime, locale, selectedPark.timeZone, if (isHsnActive) daySched.specialOpeningTime else null)
                                                                } else if (isClosedByForecast) {
                                                                    "Cerrado"
                                                                } else {
                                                                    "Sin horario"
                                                                }
                                                                val rawColor = scheduleColorsMap[range] ?: Color(0xFFE0E0E0)

                                                                Box(modifier = Modifier.fillMaxSize().semantics(mergeDescendants = true) {
                                                                    val dayNumber = cal.get(Calendar.DAY_OF_MONTH)
                                                                    contentDescription = "Día $dayNumber: $range"
                                                                }) {
                                                                    Card(
                                                                        modifier = Modifier.fillMaxSize(),
                                                                        colors = CardDefaults.cardColors(
                                                                            containerColor = if (isPast) Color(0xFF1E2135).copy(alpha = 0.4f) else Color(0xFF1E2135)
                                                                        ),
                                                                        shape = RoundedCornerShape(8.dp),
                                                                        border = BorderStroke(
                                                                            1.dp,
                                                                            if (badgeIdx != null) Color(0xFFFFD54F).copy(alpha = 0.6f)
                                                                            else if (isPast) Color.White.copy(alpha = 0.03f)
                                                                            else Color.White.copy(alpha = 0.06f)
                                                                        )
                                                                    ) {
                                                                        Column(
                                                                            modifier = Modifier
                                                                                .fillMaxSize()
                                                                                .padding(vertical = 4.dp, horizontal = 2.dp),
                                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                                            verticalArrangement = Arrangement.SpaceBetween
                                                                        ) {
                                                                            Box(contentAlignment = Alignment.Center) {
                                                                                if (isToday) {
                                                                                    Box(
                                                                                        modifier = Modifier
                                                                                            .size(22.dp)
                                                                                            .clip(CircleShape)
                                                                                            .background(
                                                                                                Brush.radialGradient(
                                                                                                    colors = listOf(
                                                                                                        Color(0xFFFFD54F).copy(alpha = 0.6f),
                                                                                                        Color(0xFFFFD54F).copy(alpha = 0.2f),
                                                                                                        Color.Transparent
                                                                                                    )
                                                                                                )
                                                                                            )
                                                                                    )
                                                                                    Text(
                                                                                        text = cal.get(Calendar.DAY_OF_MONTH).toString(),
                                                                                        color = Color.Black,
                                                                                        fontWeight = FontWeight.ExtraBold,
                                                                                        fontSize = 12.sp,
                                                                                        textAlign = TextAlign.Center,
                                                                                        style = TextStyle(
                                                                                            drawStyle = Stroke(
                                                                                                width = 2.5f,
                                                                                                join = StrokeJoin.Round
                                                                                            )
                                                                                        )
                                                                                    )
                                                                                }
                                                                                Text(
                                                                                    text = cal.get(Calendar.DAY_OF_MONTH).toString(),
                                                                                    color = if (isToday) Color(0xFFFFD54F) else if (isPast) Color.White.copy(alpha = 0.35f) else Color.White,
                                                                                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                                                                                    fontSize = if (isToday) 12.sp else 11.5.sp,
                                                                                    textAlign = TextAlign.Center
                                                                                )
                                                                            }

                                                                            if (!isPast && daySched?.hasExtended == true) {
                                                                                val extColor = scheduleColorsMap["EXT_${formatHourRangeHelper(daySched.extendedOpeningTime, daySched.extendedClosingTime, locale, selectedPark.timeZone)}"] ?: Color(0xFFBA68C8)
                                                                                val isExtendedEarlier = try {
                                                                                    val regStart = daySched.openingTime
                                                                                    val extStart = daySched.extendedOpeningTime
                                                                                    !regStart.isNullOrEmpty() && !extStart.isNullOrEmpty() && extStart < regStart
                                                                                } catch (_: Exception) { false }

                                                                                val topColor = if (isExtendedEarlier) extColor else rawColor
                                                                                val bottomColor = if (isExtendedEarlier) rawColor else extColor

                                                                                Column(
                                                                                    modifier = Modifier
                                                                                        .fillMaxWidth()
                                                                                        .padding(horizontal = 4.dp),
                                                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                                                ) {
                                                                                    Box(
                                                                                        modifier = Modifier
                                                                                            .fillMaxWidth()
                                                                                            .height(6.dp)
                                                                                            .clip(CircleShape)
                                                                                            .background(topColor)
                                                                                    )
                                                                                    Box(
                                                                                        modifier = Modifier
                                                                                            .fillMaxWidth()
                                                                                            .height(6.dp)
                                                                                            .clip(CircleShape)
                                                                                            .background(bottomColor)
                                                                                    )
                                                                                }
                                                                            } else {
                                                                                Box(
                                                                                    modifier = Modifier
                                                                                        .fillMaxWidth()
                                                                                        .padding(horizontal = 4.dp)
                                                                                        .height(6.dp)
                                                                                        .clip(CircleShape)
                                                                                        .background(if (isPast) rawColor.copy(alpha = 0.35f) else rawColor)
                                                                                )
                                                                            }

                                                                            Spacer(modifier = Modifier.height(12.dp))
                                                                        }
                                                                    }

                                                                    if (badgeIdx != null) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .align(Alignment.TopEnd)
                                                                                .offset(x = 3.dp, y = (-3).dp)
                                                                                .size(15.dp)
                                                                                .clip(CircleShape)
                                                                                .background(Color(0xFFFFD54F))
                                                                                .border(1.dp, Color(0xFF131524), CircleShape),
                                                                            contentAlignment = Alignment.Center
                                                                        ) {
                                                                            Text(
                                                                                text = badgeIdx.toString(),
                                                                                color = Color.Black,
                                                                                fontSize = 9.5.sp,
                                                                                fontWeight = FontWeight.ExtraBold,
                                                                                textAlign = TextAlign.Center,
                                                                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            } else {
                                                                // CARA B: AFLUENCIA
                                                                val prediction = parkForecast?.predictions?.find { it.date == dayStr }
                                                                val daySched = parkSchedule.find { it.date == dayStr }
                                                                
                                                                val isClosedBySchedule = daySched != null && (
                                                                                         daySched.type == "CLOSED" || 
                                                                                         (daySched.openingTime.isNullOrEmpty() && daySched.closingTime.isNullOrEmpty())
                                                                                     )
                                                                val isClosedByPrediction = prediction == null || 
                                                                                           prediction.crowdLevel.isBlank() || 
                                                                                           prediction.crowdLevel.equals("CLOSED", ignoreCase = true) || 
                                                                                           prediction.status.equals("CLOSED", ignoreCase = true)
                                                                val isParkClosed = isClosedBySchedule || isClosedByPrediction

                                                                val rawCrowdColor = when {
                                                                    daySched?.type == "CLOSED" || prediction?.crowdLevel?.equals("CLOSED", ignoreCase = true) == true -> Color(0x66FF5252)
                                                                    isParkClosed -> Color(0x33989DB0)
                                                                    else -> getCrowdLevelColor(prediction.crowdLevel)
                                                                }
                                                                val crowdColor = if (isPast) Color(0x33989DB0) else rawCrowdColor
                                                                val isRecommended = !isPast && !isParkClosed && prediction.recommendation.lowercase() == "highly_recommended"

                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .graphicsLayer { rotationY = 180f }
                                                                        .semantics(mergeDescendants = true) {
                                                                            val dayNumber = cal.get(Calendar.DAY_OF_MONTH)
                                                                            
                                                                            val dayForecastPred = parkForecast?.predictions?.find { it.date == dayStr }
                                                                            val crowdLvl = dayForecastPred?.crowdLevel
                                                                            
                                                                            val isClosed = crowdLvl.isNullOrBlank() || crowdLvl.equals("CLOSED", ignoreCase = true)
                                                                            
                                                                            val crowdDesc = if (isClosed) "Cerrado" else "Afluencia $crowdLvl"
                                                                            contentDescription = "Día $dayNumber: $crowdDesc"
                                                                        }
                                                                ) {
                                                                    Card(
                                                                        modifier = Modifier.fillMaxSize(),
                                                                        colors = CardDefaults.cardColors(
                                                                            containerColor = if (isPast) Color(0xFF1E2135).copy(alpha = 0.4f) else Color(0xFF1E2135)
                                                                        ),
                                                                        shape = RoundedCornerShape(8.dp),
                                                                        border = BorderStroke(
                                                                            1.dp,
                                                                            if (badgeIdx != null) Color(0xFFFFD54F).copy(alpha = 0.6f)
                                                                            else if (isPast) Color.White.copy(alpha = 0.03f)
                                                                            else Color.White.copy(alpha = 0.06f)
                                                                        )
                                                                    ) {
                                                                        Column(
                                                                            modifier = Modifier
                                                                                .fillMaxSize()
                                                                                .padding(vertical = 4.dp, horizontal = 2.dp),
                                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                                            verticalArrangement = Arrangement.SpaceBetween
                                                                        ) {
                                                                            Box(contentAlignment = Alignment.Center) {
                                                                                if (isToday) {
                                                                                    Box(
                                                                                        modifier = Modifier
                                                                                            .size(22.dp)
                                                                                            .clip(CircleShape)
                                                                                            .background(
                                                                                                Brush.radialGradient(
                                                                                                    colors = listOf(
                                                                                                        Color(0xFFFFD54F).copy(alpha = 0.6f),
                                                                                                        Color(0xFFFFD54F).copy(alpha = 0.2f),
                                                                                                        Color.Transparent
                                                                                                    )
                                                                                                )
                                                                                            )
                                                                                    )
                                                                                    Text(
                                                                                        text = cal.get(Calendar.DAY_OF_MONTH).toString(),
                                                                                        color = Color.Black,
                                                                                        fontWeight = FontWeight.ExtraBold,
                                                                                        fontSize = 12.sp,
                                                                                        textAlign = TextAlign.Center,
                                                                                        style = TextStyle(
                                                                                            drawStyle = Stroke(
                                                                                                width = 2.5f,
                                                                                                join = StrokeJoin.Round
                                                                                            )
                                                                                        )
                                                                                    )
                                                                                }
                                                                                Text(
                                                                                    text = cal.get(Calendar.DAY_OF_MONTH).toString(),
                                                                                    color = if (isToday) Color(0xFFFFD54F) else if (isPast) Color.White.copy(alpha = 0.35f) else Color.White,
                                                                                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                                                                                    fontSize = if (isToday) 12.sp else 11.5.sp,
                                                                                    textAlign = TextAlign.Center
                                                                                )
                                                                            }

                                                                            Box(
                                                                                modifier = Modifier
                                                                                    .fillMaxWidth()
                                                                                    .padding(horizontal = 4.dp)
                                                                                    .height(6.dp)
                                                                                    .clip(CircleShape)
                                                                                    .background(crowdColor)
                                                                            )

                                                                            val avgWaitText = if (!isPast && !isParkClosed && prediction.avgWaitTime > 0) {
                                                                                "${prediction.avgWaitTime}m"
                                                                            } else {
                                                                                "--"
                                                                            }

                                                                            Text(
                                                                                text = avgWaitText,
                                                                                color = if (isPast) Color.White.copy(alpha = 0.35f)
                                                                                        else if (isParkClosed) Color.White.copy(alpha = 0.4f)
                                                                                        else Color.White.copy(alpha = 0.9f),
                                                                                fontSize = 10.sp,
                                                                                fontWeight = FontWeight.Bold,
                                                                                textAlign = TextAlign.Center,
                                                                                maxLines = 1
                                                                            )
                                                                        }
                                                                    }

                                                                    if (badgeIdx != null) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .align(Alignment.TopEnd)
                                                                                .offset(x = 3.dp, y = (-3).dp)
                                                                                .size(15.dp)
                                                                                .clip(CircleShape)
                                                                                .background(Color(0xFFFFD54F))
                                                                                .border(1.dp, Color(0xFF131524), CircleShape),
                                                                            contentAlignment = Alignment.Center
                                                                        ) {
                                                                            Text(
                                                                                text = badgeIdx.toString(),
                                                                                color = Color.Black,
                                                                                fontSize = 9.5.sp,
                                                                                fontWeight = FontWeight.ExtraBold,
                                                                                textAlign = TextAlign.Center,
                                                                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                                                            )
                                                                        }
                                                                    }

                                                                    if (isRecommended) {
                                                                        Star3dIcon(
                                                                            modifier = Modifier
                                                                                .align(Alignment.TopStart)
                                                                                .offset(x = 3.dp, y = 3.dp),
                                                                            size = 12.dp
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (rowDays.size < 7) repeat(7 - rowDays.size) { Spacer(modifier = Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }
                        }

                        // LEYENDAS (con animación de persiana al cambiar de mes o de pestaña)
                        Spacer(modifier = Modifier.height(12.dp))
                        AnimatedContent(
                            targetState = Pair(selectedTab, currentMonthStr),
                            transitionSpec = {
                                (expandVertically(expandFrom = Alignment.Top, animationSpec = tween(650, easing = FastOutSlowInEasing)) + fadeIn(animationSpec = tween(500))) togetherWith
                                (shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(650, easing = FastOutSlowInEasing)) + fadeOut(animationSpec = tween(400)))
                            },
                            label = "LegendShutterAnimation"
                        ) { (tab, _) ->
                            if (tab == 0) {
                                val uniqueRanges = remember(scheduleColorsMap) {
                                    val list = mutableListOf<String>()
                                    if (mapHasKey(scheduleColorsMap, "Cerrado")) list.add("Cerrado")
                                    scheduleColorsMap.keys.filter { it.startsWith("EXT_") }.sorted().forEach { list.add(it) }
                                    list.addAll(scheduleColorsMap.keys.filter { it != "Cerrado" && it != "Sin horario" && !it.startsWith("EXT_") }.sorted())
                                    list.add("Sin horario")
                                    list
                                }

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp)
                                    ) {
                                        Text(
                                            text = TranslationProvider.translate("LEYENDA_HORARIOS", currentLang),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFD54F).copy(alpha = 0.8f),
                                            letterSpacing = 1.sp
                                        )
                                    }
                                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        uniqueRanges.forEach { range ->
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(scheduleColorsMap[range] ?: Color(0xFFE0E0E0)))
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = when {
                                                        range == "Cerrado" -> TranslationProvider.translate("HORARIO_CERRADO", currentLang)
                                                        range == "Sin horario" -> TranslationProvider.translate("HORARIO_SIN_CONFIRMAR", currentLang)
                                                        range.startsWith("EXT_") -> {
                                                            val label = when (selectedPark) {
                                                                ThemePark.EUROPA_PARK -> "Early Entry"
                                                                ThemePark.UNIVERSAL_HOLLYWOOD -> "Early Access"
                                                                ThemePark.UNIVERSAL_EPIC_UNIVERSE -> "Early Park Admission"
                                                                ThemePark.UNIVERSAL_ISLANDS_ADVENTURE -> "Early Park Admission"
                                                                ThemePark.DMK -> "Early Entry"
                                                                ThemePark.EPCOT -> "Early Entry"
                                                                ThemePark.ANIMAL_KINGDOM -> "Early Entry"
                                                                ThemePark.WARNER -> "HSN Halloween Scary Nights"
                                                                ThemePark.CANADA_WONDERLAND -> "Halloween Haunt"
                                                                else -> "Extra Magic Time"
                                                            }
                                                            "$label: ${range.substringAfter("EXT_")}"
                                                        }
                                                        else -> TranslationProvider.translate("HORARIO_ABIERTO", currentLang) + range
                                                    },
                                                    color = Color(0xFFE6E1E5),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }

                                        if (holidayLegendItems.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            holidayLegendItems.forEach { item ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = "(${item.index})",
                                                        color = Color(0xFFFFD54F),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "${item.dateFormatted}: ${item.description}",
                                                        color = Color.White.copy(alpha = 0.85f),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp)
                                    ) {
                                        Text(
                                            text = TranslationProvider.translate("LEYENDA_AFLUENCIA", currentLang),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFD54F).copy(alpha = 0.8f),
                                            letterSpacing = 1.sp
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        IconButton(
                                            onClick = {
                                                showCrowdInfo = !showCrowdInfo
                                                onInfoVisibilityChange(showCrowdInfo)
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.Info, null, tint = if (showCrowdInfo) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("VERY_LOW", "LOW", "MODERATE", "HIGH", "VERY_HIGH", "EXTREME").forEach { level ->
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(getCrowdLevelColor(level)))
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = TranslationProvider.translate("CROWD_$level", currentLang),
                                                    color = Color(0xFFE6E1E5),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            Star3dIcon(size = 12.dp)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = TranslationProvider.translate("RECOMMENDED_DAY", currentLang),
                                                color = Color(0xFFE6E1E5),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }

                                        if (holidayLegendItems.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            holidayLegendItems.forEach { item ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = "(${item.index})",
                                                        color = Color(0xFFFFD54F),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "${item.dateFormatted}: ${item.description}",
                                                        color = Color.White.copy(alpha = 0.85f),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
