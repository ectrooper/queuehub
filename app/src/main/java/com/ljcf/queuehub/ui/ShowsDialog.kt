package com.ljcf.queuehub.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ljcf.queuehub.QueueHubDecoratedDivider
import com.ljcf.queuehub.ScrollableContentWithIndicators
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.RideStatus
import com.ljcf.queuehub.data.ShowItem
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TranslationProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShowsDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    park: ThemePark,
    shows: List<ShowItem>,
    currentLang: AppLanguage
) {
    if (!show) return

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val scope = rememberCoroutineScope()

    // Estado para controlar la animación manual de salida
    var isClosing by remember { mutableStateOf(false) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (isClosing) 0f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "contentAlpha"
    )
    val contentTranslationY by animateFloatAsState(
        targetValue = if (isClosing) 100f else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "contentTranslationY"
    )

    fun animateAndDismiss(action: () -> Unit = {}) {
        scope.launch {
            isClosing = true
            delay(100.milliseconds)
            sheetState.hide()
            delay(200.milliseconds)
            action()
            onDismissRequest()
        }
    }

    // Obtenemos la fecha actual del dispositivo
    val todayStr = remember {
        try {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        } catch (_: Exception) {
            ""
        }
    }

    val tomorrowStr = remember(todayStr) {
        try {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, 1)
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        } catch (_: Exception) {
            ""
        }
    }

    // Obtenemos la fecha y hora actual según la ZONA HORARIA REAL DEL PARQUE
    val todayParkStr = remember(park) {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone(park.timeZone)
            sdf.format(Date())
        } catch (_: Exception) {
            todayStr
        }
    }

    val currentParkTimeStr = remember(park) {
        try {
            val sdf = SimpleDateFormat("HH:mm", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone(park.timeZone)
            sdf.format(Date())
        } catch (_: Exception) {
            "00:00"
        }
    }

    // Detección de origen ThemeParks.wiki (solo pases de hoy)
    val isOnlyTodayAvailable = remember(shows) {
        shows.isNotEmpty() && shows.all { it.dates.isEmpty() || it.source == "ThemeParks.wiki" }
    }

    var showTomorrowUnavailableMessage by remember { mutableStateOf(false) }
    var toastJob by remember { mutableStateOf<Job?>(null) }

    fun triggerTomorrowUnavailableToast() {
        toastJob?.cancel()
        toastJob = scope.launch {
            showTomorrowUnavailableMessage = true
            delay(2500.milliseconds)
            showTomorrowUnavailableMessage = false
        }
    }

    // Extracción de todas las fechas disponibles en el dataset incluyendo siempre Hoy y Mañana
    val availableDates = remember(shows, todayStr, tomorrowStr) {
        val allKeys = shows.flatMap { it.dates.keys }.toMutableSet()
        if (todayStr.isNotEmpty()) allKeys.add(todayStr)
        if (tomorrowStr.isNotEmpty()) allKeys.add(tomorrowStr)

        val sortedFutureKeys = if (todayStr.isNotEmpty()) {
            allKeys.filter { it >= todayStr }.sorted()
        } else {
            allKeys.sorted()
        }

        if (sortedFutureKeys.isNotEmpty()) {
            sortedFutureKeys
        } else {
            listOf(todayStr, tomorrowStr).filter { it.isNotEmpty() }
        }
    }

    // Seleccionar por defecto siempre la fecha del día de Hoy
    var selectedDate by remember(shows, availableDates) {
        mutableStateOf(if (todayStr.isNotEmpty()) todayStr else availableDates.firstOrNull() ?: "")
    }

    // Filtrar y ordenar los espectáculos usando la ZONA HORARIA REAL DEL PARQUE para estado pasados/próximos
    val processedShows = remember(shows, selectedDate, todayParkStr, currentParkTimeStr) {
        shows.mapNotNull { showItem ->
            val timesForDate = if (showItem.dates.isNotEmpty()) {
                showItem.dates[selectedDate] ?: emptyList()
            } else if (selectedDate == todayParkStr) {
                showItem.showtimes
            } else {
                emptyList()
            }

            if (timesForDate.isEmpty()) {
                null // Excluir espectáculos que no tengan pases en esta fecha
            } else {
                val nextUpcomingTime = getNextUpcomingShowtime(timesForDate, selectedDate, todayParkStr, currentParkTimeStr)
                val hasRemainingShowtimes = (selectedDate > todayParkStr) || (selectedDate == todayParkStr && nextUpcomingTime != null)
                Triple(showItem, timesForDate, Pair(hasRemainingShowtimes, nextUpcomingTime))
            }
        }.sortedWith { (showA, _, navA), (showB, _, navB) ->
            val (hasRemainingA, nextTimeA) = navA
            val (hasRemainingB, nextTimeB) = navB

            when {
                // Grupo 1 (con pases futuros o activos) va antes que Grupo 2 (todos los pases pasaron)
                hasRemainingA && !hasRemainingB -> -1
                !hasRemainingA && hasRemainingB -> 1
                hasRemainingA && hasRemainingB -> {
                    // Ambos tienen pases próximos: ordenar por hora del próximo pase ascendente
                    val timeCompare = (nextTimeA ?: "99:99").compareTo(nextTimeB ?: "99:99")
                    if (timeCompare != 0) timeCompare else showA.name.compareTo(showB.name, ignoreCase = true)
                }
                else -> {
                    // Ambos han finalizado todas sus funciones: ordenar alfabéticamente
                    showA.name.compareTo(showB.name, ignoreCase = true)
                }
            }
        }
    }

    // Conector de scroll anidado para evitar el rebote y cierre accidental del ModalBottomSheet al hacer scroll
    var overscrollOffset by remember { mutableFloatStateOf(0f) }
    val animatedOverscroll by animateFloatAsState(
        targetValue = overscrollOffset,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "overscrollAnimation"
    )

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y < 0) {
                    overscrollOffset = (overscrollOffset + available.y * 0.1f).coerceAtLeast(-60f)
                    return Offset(0f, available.y)
                }
                if (available.y > 0) {
                    if (overscrollOffset < 0f) {
                        overscrollOffset = (overscrollOffset + available.y).coerceAtMost(0f)
                    }
                    // Consumir el scroll descendente en el cuerpo para evitar cierres accidentales al deslizar la tarjeta
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                overscrollOffset = 0f
                return available
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = null,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = true,
            shouldDismissOnClickOutside = false
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.85f)
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessLow))
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFF131524))
                    .graphicsLayer {
                        alpha = contentAlpha
                        translationY = contentTranslationY
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Tirador personalizado estándar de la app
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 12.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                        .align(Alignment.CenterHorizontally)
                )

                // Encabezado traducido al estilo Contacto Oficial (Título dorado centrado y subtítulo blanco)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = TranslationProvider.translate("SHOWS_TITLE", currentLang),
                        color = Color(0xFFFFD54F),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                            .semantics { heading() },
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = String.format(
                            TranslationProvider.translate("SHOWS_SUBTITLE", currentLang),
                            park.displayName.replace(" ", "\u00A0")
                        ),
                        color = Color(0xFFE6E1E5),
                        fontSize = 13.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        textAlign = TextAlign.Center
                    )
                }

                // Selector de Fechas (Pestañas deslizantes animadas de Hoy/Mañana + Selector con Flechas)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Pestañas Deslizantes Animadas para "Hoy" y "Mañana"
                    val activeTabIndex = when (selectedDate) {
                        todayStr -> 0
                        tomorrowStr -> 1
                        else -> -1
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .width(160.dp)
                            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                            .padding(3.dp)
                    ) {
                        val tabWidth = maxWidth / 2
                        val indicatorOffset by animateDpAsState(
                            targetValue = if (activeTabIndex >= 0) tabWidth * activeTabIndex else -tabWidth,
                            animationSpec = spring(stiffness = Spring.StiffnessLow),
                            label = "tabIndicator"
                        )

                        if (activeTabIndex >= 0) {
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(x = indicatorOffset.roundToPx(), y = 0) }
                                    .width(tabWidth)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFFD54F))
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                TranslationProvider.translate("SHOWS_TODAY", currentLang),
                                TranslationProvider.translate("SHOWS_TOMORROW", currentLang)
                            ).forEachIndexed { index, title ->
                                val isSelected = (activeTabIndex == index)
                                val textColor by animateColorAsState(
                                    targetValue = if (isSelected) Color(0xFF131524) else Color.White.copy(alpha = if (index == 1 && isOnlyTodayAvailable) 0.35f else 0.85f),
                                    animationSpec = tween(durationMillis = 200),
                                    label = "textColor"
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            if (index == 1 && isOnlyTodayAvailable) {
                                                triggerTomorrowUnavailableToast()
                                            } else {
                                                selectedDate = if (index == 0) todayStr else tomorrowStr
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title,
                                        color = textColor,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    // Selector de Días con Flechas (desactivado en ThemeParks.wiki)
                    val currentIndex = availableDates.indexOf(selectedDate)
                    val canGoPrevious = !isOnlyTodayAvailable && currentIndex > 0
                    val canGoNext = !isOnlyTodayAvailable && currentIndex >= 0 && currentIndex < availableDates.size - 1

                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                if (canGoPrevious) {
                                    selectedDate = availableDates[currentIndex - 1]
                                }
                            },
                            enabled = canGoPrevious,
                            modifier = Modifier.size(36.dp).semantics { role = Role.Button }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Día anterior",
                                tint = if (canGoPrevious) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.2f)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clipToBounds(),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = selectedDate,
                                transitionSpec = {
                                    if (targetState > initialState) {
                                        (slideInHorizontally(
                                            animationSpec = tween(300, easing = FastOutSlowInEasing),
                                            initialOffsetX = { width -> width }
                                        ) + fadeIn(tween(300))) togetherWith
                                        (slideOutHorizontally(
                                            animationSpec = tween(300, easing = FastOutSlowInEasing),
                                            targetOffsetX = { width -> -width }
                                        ) + fadeOut(tween(300)))
                                    } else {
                                        (slideInHorizontally(
                                            animationSpec = tween(300, easing = FastOutSlowInEasing),
                                            initialOffsetX = { width -> -width }
                                        ) + fadeIn(tween(300))) togetherWith
                                        (slideOutHorizontally(
                                            animationSpec = tween(300, easing = FastOutSlowInEasing),
                                            targetOffsetX = { width -> width }
                                        ) + fadeOut(tween(300)))
                                    }.using(SizeTransform(clip = true))
                                },
                                label = "showsDateHeaderTransition"
                            ) { dateStr ->
                                Text(
                                    text = formatDateHeaderLabel(dateStr, currentLang),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (canGoNext) {
                                    selectedDate = availableDates[currentIndex + 1]
                                }
                            },
                            enabled = canGoNext,
                            modifier = Modifier.size(36.dp).semantics { role = Role.Button }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Día siguiente",
                                tint = if (canGoNext) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.2f)
                            )
                        }
                    }
                }

                QueueHubDecoratedDivider(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )

                // Contenido de espectáculos con contenedor de scroll estándar e indicadores
                if (processedShows.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TheaterComedy,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = String.format(
                                    TranslationProvider.translate("SHOWS_NO_DATA_PARK", currentLang),
                                    park.displayName
                                ),
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    val scrollState = rememberScrollState()

                    ScrollableContentWithIndicators(
                        scrollState = scrollState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .nestedScroll(nestedScrollConnection)
                            .graphicsLayer { translationY = animatedOverscroll },
                        horizontalPadding = 16.dp
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedContent(
                            targetState = selectedDate,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    (slideInHorizontally(
                                        animationSpec = tween(300, easing = FastOutSlowInEasing),
                                        initialOffsetX = { width -> width }
                                    ) + fadeIn(tween(300))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(300, easing = FastOutSlowInEasing),
                                        targetOffsetX = { width -> -width }
                                    ) + fadeOut(tween(300)))
                                } else {
                                    (slideInHorizontally(
                                        animationSpec = tween(300, easing = FastOutSlowInEasing),
                                        initialOffsetX = { width -> -width }
                                    ) + fadeIn(tween(300))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(300, easing = FastOutSlowInEasing),
                                        targetOffsetX = { width -> width }
                                    ) + fadeOut(tween(300)))
                                }
                            },
                            label = "showsContentDateTransition"
                        ) { activeDate ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                processedShows.forEach { (showItem, timesForDate, navInfo) ->
                                    ShowCardItem(
                                        showItem = showItem,
                                        timesForDate = timesForDate,
                                        navInfo = navInfo,
                                        selectedDate = activeDate,
                                        todayParkStr = todayParkStr,
                                        currentParkTimeStr = currentParkTimeStr,
                                        parkTimeZone = park.timeZone,
                                        currentLang = currentLang
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }

            // Cartel flotante de sistema "Horarios de mañana no disponibles"
            androidx.compose.animation.AnimatedVisibility(
                visible = showTomorrowUnavailableMessage,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF1E1D24).copy(alpha = 0.95f))
                        .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = TranslationProvider.translate("SHOWS_TOMORROW_UNAVAILABLE", currentLang),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Botón de cierre (X) flotante dorado idéntico al resto de tarjetas de la app
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-16).dp, y = (-14).dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .background(Color(0xFF131524), CircleShape)
                    .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                    .clickable { animateAndDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar",
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private val SHOWTIME_HHMM_REGEX = Regex("""\b(\d{1,2}):(\d{2})\b""")
private val LEGACY_SPACE_RANGE_REGEX = Regex("""^(\d{1,2}:\d{2})\s+(\d{1,2}:\d{2})(.*)$""")

internal fun normalizeShowtimeDisplay(timeStr: String): String {
    val clean = timeStr.trim()
    val spaceRange = LEGACY_SPACE_RANGE_REGEX.matchEntire(clean)
    return if (spaceRange != null) {
        val start = parseShowtimeStart(spaceRange.groupValues[1])
        val end = parseShowtimeStart(spaceRange.groupValues[2])
        val suffix = spaceRange.groupValues[3].trim()
        if (suffix.isNotEmpty()) "$start - $end $suffix" else "$start - $end"
    } else {
        clean
    }
}

internal fun parseShowtimeStart(timeStr: String): String {
    val clean = timeStr.trim()
    val first = SHOWTIME_HHMM_REGEX.find(clean)
    if (first != null) {
        val h = first.groupValues[1].padStart(2, '0')
        val m = first.groupValues[2]
        return "$h:$m"
    }
    return if (clean.contains("-")) {
        clean.substringBefore("-").trim()
    } else {
        clean.substringBefore(" ").trim()
    }
}

internal fun parseShowtimeEnd(timeStr: String): String {
    val clean = timeStr.trim()
    val last = SHOWTIME_HHMM_REGEX.findAll(clean).lastOrNull()
    if (last != null) {
        val h = last.groupValues[1].padStart(2, '0')
        val m = last.groupValues[2]
        return "$h:$m"
    }
    return parseShowtimeStart(clean)
}

internal fun hasShowtimePassed(
    timeStr: String,
    selectedDate: String,
    todayParkStr: String,
    currentParkTimeStr: String
): Boolean {
    if (selectedDate < todayParkStr) return true
    if (selectedDate > todayParkStr) return false
    val startTime = parseShowtimeStart(timeStr)
    val endTime = parseShowtimeEnd(timeStr)
    // Si la hora fin es menor que la hora inicio (ej. 23:30 - 00:30), termina al día siguiente
    if (endTime < startTime) return false
    return endTime < currentParkTimeStr
}

internal fun getNextUpcomingShowtime(
    timesForDate: List<String>,
    selectedDate: String,
    todayParkStr: String,
    currentParkTimeStr: String
): String? {
    if (selectedDate < todayParkStr) return null
    if (selectedDate > todayParkStr) return timesForDate.minOfOrNull { parseShowtimeStart(it) }

    val upcomingStarts = timesForDate.filter { t ->
        !hasShowtimePassed(t, selectedDate, todayParkStr, currentParkTimeStr)
    }.map { parseShowtimeStart(it) }

    return upcomingStarts.minOrNull()
}

internal fun convertShowtimeToDevice(
    timeStr: String,
    selectedDate: String,
    parkTimeZone: String
): String {
    val normalized = normalizeShowtimeDisplay(timeStr)
    if (selectedDate.isEmpty()) return normalized
    return try {
        val parkZone = TimeZone.getTimeZone(parkTimeZone)
        val deviceZone = TimeZone.getDefault()
        if (parkZone.id == deviceZone.id) return normalized

        val inputSdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = parkZone
        }
        val outputSdf = SimpleDateFormat("HH:mm", Locale.US).apply {
            timeZone = deviceZone
        }

        SHOWTIME_HHMM_REGEX.replace(normalized) { match ->
            val rawHHMM = "${match.groupValues[1].padStart(2, '0')}:${match.groupValues[2]}"
            val parsed = inputSdf.parse("$selectedDate $rawHHMM")
            if (parsed != null) outputSdf.format(parsed) else match.value
        }
    } catch (_: Exception) {
        normalized
    }
}

private fun formatDateHeaderLabel(dateStr: String, currentLang: AppLanguage): String {
    return try {
        val locale = Locale.forLanguageTag(currentLang.code)
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsedDate = inputFormat.parse(dateStr) ?: return dateStr
        val outputFormat = SimpleDateFormat("EEEE, d 'de' MMMM", locale)
        val formatted = outputFormat.format(parsedDate)
        formatted.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    } catch (_: Exception) {
        dateStr
    }
}

@Composable
private fun ShowCardItem(
    showItem: ShowItem,
    timesForDate: List<String>,
    navInfo: Pair<Boolean, String?>,
    selectedDate: String,
    todayParkStr: String,
    currentParkTimeStr: String,
    parkTimeZone: String,
    currentLang: AppLanguage
) {
    val sortedTimesForDate = remember(timesForDate) {
        timesForDate.sortedBy { parseShowtimeStart(it) }
    }

    val durationText = remember(showItem.durationText, showItem.durationMinutes, sortedTimesForDate, currentLang) {
        val rawDuration = showItem.durationText?.trim()?.takeIf { it.isNotEmpty() }
            ?: showItem.durationMinutes?.takeIf { it > 0 }?.toString()
        if (rawDuration != null && sortedTimesForDate.none { parseShowtimeStart(it) != parseShowtimeEnd(it) }) {
            String.format(
                TranslationProvider.translate("SHOWS_DURATION", currentLang),
                rawDuration
            )
        } else {
            null
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            val showStatusText = when {
                showItem.status == RideStatus.DOWN -> TranslationProvider.translate("SHOWS_STATUS_DOWN", currentLang)
                showItem.status == RideStatus.REFURBISHMENT -> TranslationProvider.translate("SHOWS_STATUS_REFURBISHMENT", currentLang)
                selectedDate == todayParkStr && navInfo.first && showItem.status == RideStatus.OPERATING -> TranslationProvider.translate("SHOWS_STATUS_OPEN", currentLang)
                selectedDate == todayParkStr -> TranslationProvider.translate("SHOWS_STATUS_FINISHED", currentLang)
                else -> ""
            }
            val timesText = sortedTimesForDate.joinToString(", ")
            val locationText = if (navInfo.second != null) "A ${navInfo.second}" else ""
            val durationDesc = if (durationText != null) "$durationText. " else ""

            contentDescription = "${showItem.name}. $showStatusText. $locationText. ${durationDesc}Pases: $timesText"
        },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E30))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = showItem.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )

                if (selectedDate == todayParkStr) {
                    val (hasRemaining, _) = navInfo
                    val (statusText, statusBg, statusFg) = when {
                        showItem.status == RideStatus.DOWN -> Triple(
                            TranslationProvider.translate("SHOWS_STATUS_DOWN", currentLang),
                            Color(0xFFC62828).copy(alpha = 0.2f),
                            Color(0xFFE57373)
                        )
                        showItem.status == RideStatus.REFURBISHMENT -> Triple(
                            TranslationProvider.translate("SHOWS_STATUS_REFURBISHMENT", currentLang),
                            Color(0xFFEF6C00).copy(alpha = 0.2f),
                            Color(0xFFFFB74D)
                        )
                        hasRemaining && showItem.status == RideStatus.OPERATING -> Triple(
                            TranslationProvider.translate("SHOWS_STATUS_OPEN", currentLang),
                            Color(0xFF2E7D32).copy(alpha = 0.2f),
                            Color(0xFF81C784)
                        )
                        else -> Triple(
                            TranslationProvider.translate("SHOWS_STATUS_FINISHED", currentLang),
                            Color.White.copy(alpha = 0.1f),
                            Color.White.copy(alpha = 0.6f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(statusBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = statusText,
                            color = statusFg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (!showItem.locationName.isNullOrEmpty() || durationText != null) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (!showItem.locationName.isNullOrEmpty()) {
                        Text(
                            text = "📍 ${showItem.locationName}",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    }
                    if (durationText != null) {
                        Text(
                            text = "⏱️ $durationText",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            if (sortedTimesForDate.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = TranslationProvider.translate("SHOWS_LABEL_TIMES", currentLang),
                        color = Color(0xFFFFD54F),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sortedTimesForDate.forEach { time ->
                            val isPassed = hasShowtimePassed(time, selectedDate, todayParkStr, currentParkTimeStr)
                            val displayTime = convertShowtimeToDevice(time, selectedDate, parkTimeZone)
                            val chipBg = if (isPassed) Color.White.copy(alpha = 0.05f) else Color(0xFFFFD54F).copy(alpha = 0.12f)
                            val chipFg = if (isPassed) Color.White.copy(alpha = 0.35f) else Color(0xFFFFD54F)
                            val chipWeight = if (isPassed) FontWeight.Normal else FontWeight.Bold

                            val isComplexTime = displayTime.contains("-") || displayTime.contains(" ")
                            val chipSizeModifier = if (isComplexTime) {
                                Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 26.dp)
                            } else {
                                Modifier.width(52.dp).height(26.dp)
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(chipBg)
                                    .then(chipSizeModifier)
                                    .padding(horizontal = if (isComplexTime) 8.dp else 4.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayTime,
                                    color = chipFg,
                                    fontSize = 11.sp,
                                    fontWeight = chipWeight,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = TranslationProvider.translate("SHOWS_NO_PASSED", currentLang),
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp
                )
            }

            Text(
                text = String.format(
                    TranslationProvider.translate("SHOWS_SOURCE", currentLang),
                    showItem.source
                ),
                color = Color.White.copy(alpha = 0.3f),
                fontSize = 10.sp
            )
        }
    }
}
