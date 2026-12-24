package com.ljcf.queuehub.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ljcf.queuehub.R
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.RideFilterHelper
import com.ljcf.queuehub.data.RideStatus
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.data.simplifyRideName
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElevationCalculatorBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    selectedPark: ThemePark,
    mapAttractions: List<MapPOI>,
    userLocation: GeoPoint?,
    isInPark: Boolean = false,
    currentLang: AppLanguage,
    onCalculateRoute: suspend (
        startLat: Double, startLon: Double, originName: String,
        destLat: Double, destLon: Double, destinationName: String,
        originPoiId: String?, destPoiId: String?
    ) -> ElevationRouteResult
) {
    if (!show) return

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val scope = rememberCoroutineScope()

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

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = null,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = true, shouldDismissOnClickOutside = false)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.85f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFF131524))
                    .graphicsLayer {
                        alpha = contentAlpha
                        translationY = contentTranslationY
                    }
            ) {
                // Tirador personalizado (Arrastrar hacia abajo para cerrar)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { change, dragAmount ->
                                if (dragAmount > 8f) {
                                    change.consume()
                                    animateAndDismiss()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 4.dp)
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                    )
                }

                val scrollState = rememberScrollState()

                val nestedScrollConnection = remember {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            return if (available.y > 0 && scrollState.value == 0) {
                                available
                            } else {
                                Offset.Zero
                            }
                        }

                        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                            return available
                        }
                    }
                }

                ScrollableContentWithIndicators(
                    scrollState = scrollState,
                    horizontalPadding = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .nestedScroll(nestedScrollConnection)
                        .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                        .padding(top = 12.dp, bottom = 12.dp)
                ) {
                    ElevationCalculatorCard(
                        selectedPark = selectedPark,
                        mapAttractions = mapAttractions,
                        userLocation = userLocation,
                        isInPark = isInPark,
                        currentLang = currentLang,
                        onCalculateRoute = onCalculateRoute
                    )
                }
            }

            // Botón flotante circular de cerrar (X)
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
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun ElevationCalculatorCard(
    selectedPark: ThemePark,
    mapAttractions: List<MapPOI>,
    userLocation: GeoPoint?,
    currentLang: AppLanguage,
    onCalculateRoute: suspend (
        startLat: Double, startLon: Double, originName: String,
        destLat: Double, destLon: Double, destinationName: String,
        originPoiId: String?, destPoiId: String?
    ) -> ElevationRouteResult,
    modifier: Modifier = Modifier,
    isInPark: Boolean = false
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Featured, 1: Location, 2: Calculator

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // Encabezado
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                contentDescription = null,
                tint = Color(0xFFFFD54F),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = TranslationProvider.translate("ACCESSIBILITY_ELEVATION_BTN", currentLang),
                color = Color(0xFFFFD54F),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = String.format(TranslationProvider.translate("ELEVATION_SUBTITLE", currentLang), selectedPark.displayName.replace(" ", "\u00A0")),
            color = Color(0xFFE6E1E5),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            maxLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            textAlign = TextAlign.Center
        )

        // Selector de Pestañas con animación de deslizamiento
        SlidingTabSelector(
            options = listOf(
                TranslationProvider.translate("ELEVATION_TAB_FEATURED", currentLang),
                TranslationProvider.translate("ELEVATION_TAB_LOCATION", currentLang),
                TranslationProvider.translate("ELEVATION_TAB_CALCULATOR", currentLang)
            ),
            selectedIndex = selectedTab,
            onOptionSelected = { selectedTab = it }
        )

        Spacer(modifier = Modifier.height(12.dp))

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally(animationSpec = tween(300)) { width -> width } + fadeIn(animationSpec = tween(300)))
                        .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { width -> -width } + fadeOut(animationSpec = tween(300)))
                } else {
                    (slideInHorizontally(animationSpec = tween(300)) { width -> -width } + fadeIn(animationSpec = tween(300)))
                        .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { width -> width } + fadeOut(animationSpec = tween(300)))
                }
            },
            label = "ElevationTabContentTransition"
        ) { targetTab ->
            when (targetTab) {
                0 -> FeaturedSection(selectedPark, mapAttractions, currentLang, onCalculateRoute)
                1 -> LocationSection(selectedPark, mapAttractions, userLocation, isInPark, currentLang, onCalculateRoute)
                2 -> FreeCalculatorSection(selectedPark, mapAttractions, currentLang, onCalculateRoute)
            }
        }
    }
}

@Composable
private fun SlidingTabSelector(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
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

        // Indicador Deslizante
        Box(
            modifier = Modifier
                .offset { IntOffset(x = indicatorOffset.value.roundToPx(), y = 0) }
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
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedSection(
    selectedPark: ThemePark,
    mapAttractions: List<MapPOI>,
    currentLang: AppLanguage,
    onCalculateRoute: suspend (
        startLat: Double, startLon: Double, originName: String,
        destLat: Double, destLon: Double, destinationName: String,
        originPoiId: String?, destPoiId: String?
    ) -> ElevationRouteResult
) {
    val featuredPois = remember(mapAttractions, selectedPark) {
        val parkPois = mapAttractions.filter { it.parkId == selectedPark.id }
        val officialZones = getOfficialZonesForPark(parkPois, selectedPark)
        if (officialZones.isNotEmpty()) {
            officialZones.sortedBy { zonePoi ->
                val dx = (selectedPark.entranceLon - zonePoi.longitude) * 85000.0
                val dy = (selectedPark.entranceLat - zonePoi.latitude) * 111000.0
                dx * dx + dy * dy
            }
        } else {
            parkPois
                .filter { it.type == POIType.ATTRACTION }
                .sortedBy { poi ->
                    val dx = (selectedPark.entranceLon - poi.longitude) * 85000.0
                    val dy = (selectedPark.entranceLat - poi.latitude) * 111000.0
                    dx * dx + dy * dy
                }
                .take(5)
        }
    }

    var routeResults by remember { mutableStateOf<List<ElevationRouteResult>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(featuredPois, selectedPark) {
        isLoading = true
        val results = mutableListOf<ElevationRouteResult>()
        val entranceName = TranslationProvider.translate("ELEVATION_ENTRANCE", currentLang)
        featuredPois.forEach { poi ->
            val res = onCalculateRoute(
                selectedPark.entranceLat, selectedPark.entranceLon, entranceName,
                poi.latitude, poi.longitude, poi.name,
                "entrance", poi.id
            )
            results.add(res)
        }
        routeResults = results
        isLoading = false
    }

    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxWidth().height(100.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "...",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp
            )
        }
    } else {
        val mobilityScore = remember(routeResults) { calculateParkMobilityScore(routeResults) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ParkMobilityScoreCard(mobilityScore, currentLang)
            routeResults.forEach { result ->
                RouteResultCard(result, currentLang)
            }
        }
    }
}

private enum class MobilityScoreLevel {
    EXCELLENT,
    MODERATE,
    DEMANDING
}

private data class ParkMobilityScore(
    val level: MobilityScoreLevel,
    val avgSlope: Double,
    val accessibleRatioPercentage: Int,
    val maxElevDiff: Double
)

private fun calculateParkMobilityScore(results: List<ElevationRouteResult>): ParkMobilityScore {
    if (results.isEmpty()) {
        return ParkMobilityScore(MobilityScoreLevel.EXCELLENT, 0.0, 100, 0.0)
    }

    val avgSlope = results.map { kotlin.math.abs(it.slopePercentage) }.average()
    val easyCount = results.count { it.hardnessLevel == HardnessLevel.EASY }
    val accessibleRatio = (easyCount.toDouble() / results.size * 100).roundToInt()
    val maxElevDiff = results.maxOfOrNull { kotlin.math.abs(it.elevationDiffMeters) } ?: 0.0

    val level = when {
        avgSlope < 2.5 && accessibleRatio >= 65 -> MobilityScoreLevel.EXCELLENT
        avgSlope < 5.0 -> MobilityScoreLevel.MODERATE
        else -> MobilityScoreLevel.DEMANDING
    }

    return ParkMobilityScore(level, avgSlope, accessibleRatio, maxElevDiff)
}

@Composable
private fun ParkMobilityScoreCard(
    score: ParkMobilityScore,
    currentLang: AppLanguage
) {
    val (titleText, descText, badgeColor) = when (score.level) {
        MobilityScoreLevel.EXCELLENT -> Triple(
            TranslationProvider.translate("MOBILITY_EXCELLENT", currentLang),
            TranslationProvider.translate("MOBILITY_EXCELLENT_DESC", currentLang),
            Color(0xFF4CAF50)
        )
        MobilityScoreLevel.MODERATE -> Triple(
            TranslationProvider.translate("MOBILITY_MODERATE", currentLang),
            TranslationProvider.translate("MOBILITY_MODERATE_DESC", currentLang),
            Color(0xFFFFC107)
        )
        MobilityScoreLevel.DEMANDING -> Triple(
            TranslationProvider.translate("MOBILITY_DEMANDING", currentLang),
            TranslationProvider.translate("MOBILITY_DEMANDING_DESC", currentLang),
            Color(0xFFFF9800)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E2135))
            .padding(12.dp)
    ) {
        Text(
            text = TranslationProvider.translate("MOBILITY_INDEX_TITLE", currentLang),
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(badgeColor.copy(alpha = 0.2f))
                .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = titleText,
                color = badgeColor,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = descText,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 13.sp,
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = TranslationProvider.translate("MOBILITY_AVG_SLOPE", currentLang),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
                Text(
                    text = "${String.format(java.util.Locale.US, "%.1f", score.avgSlope)} %",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Column {
                Text(
                    text = TranslationProvider.translate("MOBILITY_ACCESSIBLE_ZONES", currentLang),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
                Text(
                    text = "${score.accessibleRatioPercentage} %",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Column {
                Text(
                    text = TranslationProvider.translate("MOBILITY_MAX_ELEVATION", currentLang),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
                Text(
                    text = "${String.format(java.util.Locale.US, "%.1f", score.maxElevDiff)} m",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun LocationSection(
    selectedPark: ThemePark,
    mapAttractions: List<MapPOI>,
    userLocation: GeoPoint?,
    isInPark: Boolean,
    currentLang: AppLanguage,
    onCalculateRoute: suspend (
        startLat: Double, startLon: Double, originName: String,
        destLat: Double, destLon: Double, destinationName: String,
        originPoiId: String?, destPoiId: String?
    ) -> ElevationRouteResult
) {
    val scope = rememberCoroutineScope()

    var selectedCat by remember { mutableStateOf("ATTRACTION") }
    var catDropdownExpanded by remember { mutableStateOf(false) }

    val filteredPois = remember(selectedCat, mapAttractions, currentLang) {
        getFilteredPois(selectedCat, mapAttractions, selectedPark, currentLang)
    }

    var selectedPoi by remember(selectedCat) { mutableStateOf(filteredPois.firstOrNull()) }
    var poiDropdownExpanded by remember { mutableStateOf(false) }

    var calculationResult by remember { mutableStateOf<ElevationRouteResult?>(null) }
    var isCalculating by remember { mutableStateOf(false) }

    Column {
        Text(
            text = if (isInPark) {
                TranslationProvider.translate("ELEVATION_LOCATION_AVAILABLE", currentLang)
            } else {
                TranslationProvider.translate("ELEVATION_LOCATION_UNAVAILABLE", currentLang)
            },
            color = Color.White.copy(alpha = 0.8f),
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        )

        Text(
            text = TranslationProvider.translate("ELEVATION_SELECT_DEST", currentLang),
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Desplegable 1: Categoría
        CategoryDropdown(
            selectedCategoryKey = selectedCat,
            expanded = catDropdownExpanded,
            onExpandedChange = { catDropdownExpanded = it },
            onCategorySelected = { key ->
                selectedCat = key
                catDropdownExpanded = false
            },
            currentLang = currentLang,
            enabled = isInPark
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Desplegable 2: POI
        PoiDropdown(
            poiList = filteredPois,
            selectedPoi = selectedPoi,
            expanded = poiDropdownExpanded,
            onExpandedChange = { poiDropdownExpanded = it },
            onPoiSelected = { poi ->
                selectedPoi = poi
                poiDropdownExpanded = false
            },
            selectedPark = selectedPark,
            currentLang = currentLang,
            enabled = isInPark
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                val target = selectedPoi ?: return@Button
                val loc = userLocation ?: return@Button
                scope.launch {
                    isCalculating = true
                    val originText = "Mi Ubicación"
                    calculationResult = onCalculateRoute(
                        loc.latitude, loc.longitude, originText,
                        target.latitude, target.longitude, target.name,
                        null, target.id
                    )
                    isCalculating = false
                }
            },
            enabled = isInPark && selectedPoi != null && userLocation != null && !isCalculating,
            modifier = Modifier.fillMaxWidth().height(44.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFFD54F),
                contentColor = Color(0xFF131524),
                disabledContainerColor = Color(0xFFFFD54F).copy(alpha = 0.3f),
                disabledContentColor = Color(0xFF131524).copy(alpha = 0.4f)
            )
        ) {
            Text(
                text = if (isCalculating) "..." else TranslationProvider.translate("ELEVATION_CALCULATE_BTN", currentLang),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        if (isInPark) {
            calculationResult?.let { result ->
                Spacer(modifier = Modifier.height(12.dp))
                RouteResultCard(result, currentLang)
            }
        }
    }
}

@Composable
private fun FreeCalculatorSection(
    selectedPark: ThemePark,
    mapAttractions: List<MapPOI>,
    currentLang: AppLanguage,
    onCalculateRoute: suspend (
        startLat: Double, startLon: Double, originName: String,
        destLat: Double, destLon: Double, destinationName: String,
        originPoiId: String?, destPoiId: String?
    ) -> ElevationRouteResult
) {
    val scope = rememberCoroutineScope()

    // ORIGEN
    var originCat by remember { mutableStateOf("ATTRACTION") }
    var originCatExpanded by remember { mutableStateOf(false) }

    val originFilteredPois = remember(originCat, mapAttractions, currentLang) {
        getFilteredPois(originCat, mapAttractions, selectedPark, currentLang)
    }
    var originPoi by remember(originCat) { mutableStateOf(originFilteredPois.firstOrNull()) }
    var originPoiExpanded by remember { mutableStateOf(false) }

    // DESTINO
    var destCat by remember { mutableStateOf("ATTRACTION") }
    var destCatExpanded by remember { mutableStateOf(false) }

    val destFilteredPois = remember(destCat, mapAttractions, currentLang) {
        getFilteredPois(destCat, mapAttractions, selectedPark, currentLang)
    }
    var destPoi by remember(destCat) { mutableStateOf(destFilteredPois.getOrNull(1) ?: destFilteredPois.firstOrNull()) }
    var destPoiExpanded by remember { mutableStateOf(false) }

    var calculationResult by remember { mutableStateOf<ElevationRouteResult?>(null) }
    var isCalculating by remember { mutableStateOf(false) }

    Column {
        // SECCIÓN ORIGEN
        Text(
            text = TranslationProvider.translate("ELEVATION_SELECT_ORIGIN", currentLang),
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(0.4f)) {
                CategoryDropdown(
                    selectedCategoryKey = originCat,
                    expanded = originCatExpanded,
                    onExpandedChange = { originCatExpanded = it },
                    onCategorySelected = { originCat = it; originCatExpanded = false },
                    currentLang = currentLang
                )
            }
            Box(modifier = Modifier.weight(0.6f)) {
                PoiDropdown(
                    poiList = originFilteredPois,
                    selectedPoi = originPoi,
                    expanded = originPoiExpanded,
                    onExpandedChange = { originPoiExpanded = it },
                    onPoiSelected = { originPoi = it; originPoiExpanded = false },
                    selectedPark = selectedPark,
                    currentLang = currentLang
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // SECCIÓN DESTINO
        Text(
            text = TranslationProvider.translate("ELEVATION_SELECT_DEST", currentLang),
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(0.4f)) {
                CategoryDropdown(
                    selectedCategoryKey = destCat,
                    expanded = destCatExpanded,
                    onExpandedChange = { destCatExpanded = it },
                    onCategorySelected = { destCat = it; destCatExpanded = false },
                    currentLang = currentLang
                )
            }
            Box(modifier = Modifier.weight(0.6f)) {
                PoiDropdown(
                    poiList = destFilteredPois,
                    selectedPoi = destPoi,
                    expanded = destPoiExpanded,
                    onExpandedChange = { destPoiExpanded = it },
                    onPoiSelected = { destPoi = it; destPoiExpanded = false },
                    selectedPark = selectedPark,
                    currentLang = currentLang
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = {
                val orig = originPoi ?: return@Button
                val dest = destPoi ?: return@Button
                scope.launch {
                    isCalculating = true
                    calculationResult = onCalculateRoute(
                        orig.latitude, orig.longitude, orig.name,
                        dest.latitude, dest.longitude, dest.name,
                        orig.id, dest.id
                    )
                    isCalculating = false
                }
            },
            enabled = originPoi != null && destPoi != null && !isCalculating,
            modifier = Modifier.fillMaxWidth().height(44.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFFD54F),
                contentColor = Color(0xFF131524)
            )
        ) {
            Text(
                text = if (isCalculating) "..." else TranslationProvider.translate("ELEVATION_CALCULATE_BTN", currentLang),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        calculationResult?.let { result ->
            Spacer(modifier = Modifier.height(12.dp))
            RouteResultCard(result, currentLang)
        }
    }
}

private fun getOfficialZonesForPark(
    mapAttractions: List<MapPOI>,
    selectedPark: ThemePark
): List<MapPOI> {
    val zoneToPois = mutableMapOf<String, MutableList<MapPOI>>()
    val parkPois = mapAttractions.filter { it.parkId == selectedPark.id }

    for (poi in parkPois) {
        val officialZone = RideFilterHelper.getZoneForRide(selectedPark, poi.name)
        if (officialZone.isNotBlank() && officialZone != selectedPark.displayName) {
            zoneToPois.getOrPut(officialZone) { mutableListOf() }.add(poi)
        }
    }

    return zoneToPois.map { (zoneName, pois) ->
        val manualPoi = pois.find { it.id.startsWith("hsn-") || it.id.startsWith("manual-") || it.id.startsWith("custom-") }
        val reprLat = manualPoi?.latitude ?: pois.map { it.latitude }.average()
        val reprLon = manualPoi?.longitude ?: pois.map { it.longitude }.average()

        MapPOI(
            id = "zone_${selectedPark.id}_${zoneName.lowercase().replace(" ", "_")}",
            name = zoneName,
            latitude = reprLat,
            longitude = reprLon,
            waitTime = 0,
            status = RideStatus.OPERATING,
            type = POIType.ATTRACTION,
            parkId = selectedPark.id,
            zoneName = zoneName
        )
    }
}

private fun getFilteredPois(catKey: String, mapAttractions: List<MapPOI>, selectedPark: ThemePark, currentLang: AppLanguage): List<MapPOI> {
    val entrancePoi = MapPOI(
        id = "entrance",
        name = TranslationProvider.translate("ELEVATION_ENTRANCE", currentLang),
        latitude = selectedPark.entranceLat,
        longitude = selectedPark.entranceLon,
        waitTime = 0,
        status = RideStatus.OPERATING,
        type = POIType.ATTRACTION,
        parkId = selectedPark.id
    )

    val parkPois = mapAttractions.filter { it.parkId == selectedPark.id }

    val categoryPois = when (catKey) {
        "ATTRACTION" -> parkPois.filter { it.type == POIType.ATTRACTION }
        "ZONE" -> getOfficialZonesForPark(parkPois, selectedPark)
        "SHOW" -> parkPois.filter { it.type == POIType.SHOW }
        "RESTAURANT" -> parkPois.filter { it.type == POIType.RESTAURANT }
        else -> parkPois
    }

    val sortedCategoryPois = categoryPois.sortedBy { simplifyRideName(it.name, selectedPark).lowercase() }

    return listOf(entrancePoi) + sortedCategoryPois
}

@Composable
private fun CategoryDropdown(
    selectedCategoryKey: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onCategorySelected: (String) -> Unit,
    currentLang: AppLanguage,
    enabled: Boolean = true
) {
    val categories = listOf(
        "ATTRACTION" to TranslationProvider.translate("CAT_ATTRACTIONS", currentLang),
        "ZONE" to TranslationProvider.translate("CAT_ZONES", currentLang),
        "SHOW" to TranslationProvider.translate("CAT_SHOWS", currentLang),
        "RESTAURANT" to TranslationProvider.translate("CAT_RESTAURANTS", currentLang)
    )

    val currentText = categories.find { it.first == selectedCategoryKey }?.second ?: ""

    Box(modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = if (enabled) 1f else 0.5f }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1E2135))
                .clickable(enabled = enabled) { onExpandedChange(true) }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = currentText,
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(Icons.Default.ArrowDropDown, null, tint = if (enabled) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.3f))
        }

        if (enabled) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .background(Color(0xFF1E2135))
            ) {
                categories.forEach { (key, label) ->
                    DropdownMenuItem(
                        text = { Text(label, color = Color.White, fontSize = 13.sp) },
                        onClick = { onCategorySelected(key) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PoiDropdown(
    poiList: List<MapPOI>,
    selectedPoi: MapPOI?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onPoiSelected: (MapPOI) -> Unit,
    selectedPark: ThemePark,
    currentLang: AppLanguage,
    enabled: Boolean = true
) {
    val scrollState = rememberScrollState()
    val scrollFraction by remember {
        derivedStateOf {
            if (scrollState.maxValue > 0) scrollState.value.toFloat() / scrollState.maxValue else 0f
        }
    }

    Box(modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = if (enabled) 1f else 0.5f }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1E2135))
                .clickable(enabled = enabled && poiList.isNotEmpty()) { onExpandedChange(true) }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = selectedPoi?.let { simplifyRideName(it.name, selectedPark) }
                    ?: TranslationProvider.translate("ELEVATION_SELECT_POI", currentLang),
                color = if (enabled && selectedPoi != null) Color.White else Color.White.copy(alpha = 0.4f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(Icons.Default.ArrowDropDown, null, tint = if (enabled) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.3f))
        }

        if (enabled) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .background(Color(0xFF1E2135))
            ) {
                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(end = 8.dp)
                    ) {
                        poiList.forEach { poi ->
                            val isEntrance = poi.id == "entrance"
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = simplifyRideName(poi.name, selectedPark),
                                        color = if (isEntrance) Color(0xFFFFD54F) else Color.White,
                                        fontWeight = if (isEntrance) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = { onPoiSelected(poi) }
                            )
                            if (isEntrance && poiList.size > 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                    color = Color.White.copy(alpha = 0.15f)
                                )
                            }
                        }
                    }

                    if (poiList.size > 5) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(top = 8.dp, bottom = 8.dp, end = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(0.3f)
                                        .align(Alignment.TopCenter)
                                        .graphicsLayer {
                                            val thumbHeight = size.height
                                            val trackHeight = thumbHeight / 0.3f
                                            val scrollRange = trackHeight - thumbHeight
                                            translationY = scrollRange * scrollFraction.coerceIn(0f, 1f)
                                        }
                                        .background(Color(0xFFFFD54F).copy(alpha = 0.4f), CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedNumericText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    fontSize: TextUnit = 13.sp,
    fontWeight: FontWeight = FontWeight.Bold
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        text.forEachIndexed { index, char ->
            AnimatedContent(
                targetState = char,
                transitionSpec = {
                    (slideInVertically(animationSpec = tween(280)) { height -> height } + fadeIn(animationSpec = tween(280)))
                        .togetherWith(slideOutVertically(animationSpec = tween(280)) { height -> -height } + fadeOut(animationSpec = tween(280)))
                },
                label = "CharAnimation_$index"
            ) { currentChar ->
                Text(
                    text = currentChar.toString(),
                    color = color,
                    fontWeight = fontWeight,
                    fontSize = fontSize
                )
            }
        }
    }
}

@Composable
private fun AnimatedArrowIcon(
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val symbol = if (isPositive) "↗" else "↘"
    val color = if (isPositive) Color(0xFFF44336) else Color(0xFF4CAF50)

    AnimatedContent(
        targetState = symbol to color,
        transitionSpec = {
            (slideInVertically(animationSpec = tween(300)) { height -> if (isPositive) height else -height } + fadeIn(animationSpec = tween(300)))
                .togetherWith(slideOutVertically(animationSpec = tween(300)) { height -> if (isPositive) -height else height } + fadeOut(animationSpec = tween(300)))
        },
        label = "ArrowAnimation"
    ) { (currentSymbol, currentColor) ->
        Text(
            text = currentSymbol,
            color = currentColor,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = modifier
        )
    }
}

@Composable
private fun AnimatedHardnessBadge(
    hardnessLevel: HardnessLevel,
    currentLang: AppLanguage
) {
    val (badgeText, badgeColor) = remember(hardnessLevel, currentLang) {
        when (hardnessLevel) {
            HardnessLevel.EASY -> TranslationProvider.translate("HARDNESS_EASY", currentLang) to Color(0xFF4CAF50)
            HardnessLevel.MODERATE -> TranslationProvider.translate("HARDNESS_MODERATE", currentLang) to Color(0xFFFFC107)
            HardnessLevel.HIGH -> TranslationProvider.translate("HARDNESS_HIGH", currentLang) to Color(0xFFFF9800)
            HardnessLevel.VERY_HIGH -> TranslationProvider.translate("HARDNESS_VERY_HIGH", currentLang) to Color(0xFFF44336)
        }
    }

    var rotationAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(hardnessLevel) {
        animate(
            initialValue = 0f,
            targetValue = 180f,
            animationSpec = tween(durationMillis = 350)
        ) { value, _ ->
            rotationAngle = value
        }
        rotationAngle = 0f
    }

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = R.drawable.icono_accesebilidad),
            contentDescription = null,
            tint = Color(0xFFFFD54F),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .graphicsLayer {
                    rotationY = rotationAngle
                    cameraDistance = 12f * density
                }
                .clip(RoundedCornerShape(5.dp))
                .background(badgeColor.copy(alpha = 0.2f))
                .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = badgeText,
                color = badgeColor,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier.graphicsLayer {
                    if (rotationAngle > 90f) {
                        rotationY = 180f
                    }
                }
            )
        }
    }
}

@Composable
private fun RouteResultCard(result: ElevationRouteResult, currentLang: AppLanguage) {
    val elevSign = if (result.elevationDiffMeters >= 0) "+" else ""

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                val trend = if (result.elevationDiffMeters >= 0) "subida" else "bajada"
                contentDescription = "Ruta a ${result.destinationName}. Elevación: $elevSign${result.elevationDiffMeters.toInt()} metros de $trend"
            }
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E2135))
            .padding(12.dp)
    ) {
        val routeTitle = "${result.originName} → ${result.destinationName}"
        AnimatedContent(
            targetState = routeTitle,
            transitionSpec = {
                (expandHorizontally(animationSpec = tween(500), expandFrom = Alignment.Start) + fadeIn(tween(300)))
                    .togetherWith(shrinkHorizontally(animationSpec = tween(500), shrinkTowards = Alignment.End) + fadeOut(tween(300)))
            },
            label = "RouteTitleTransition"
        ) { targetTitle ->
            Text(
                text = targetTitle,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        AnimatedHardnessBadge(
            hardnessLevel = result.hardnessLevel,
            currentLang = currentLang
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = TranslationProvider.translate("ELEVATION_DISTANCE", currentLang),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
                AnimatedNumericText(
                    text = "${result.distanceMeters.roundToInt()} m",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Column {
                Text(
                    text = TranslationProvider.translate("ELEVATION_DIFFERENCE", currentLang),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
                AnimatedNumericText(
                    text = "$elevSign${String.format(java.util.Locale.US, "%.1f", result.elevationDiffMeters)} m",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Column {
                Text(
                    text = TranslationProvider.translate("ELEVATION_SLOPE", currentLang),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedNumericText(
                        text = "${String.format(java.util.Locale.US, "%.1f", result.slopePercentage)} %",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    val isPositive = result.elevationDiffMeters >= 0
                    AnimatedArrowIcon(isPositive = isPositive)
                }
            }
        }
    }
}

@Composable
private fun ScrollableContentWithIndicators(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 12.dp,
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
            // Flecha Arriba
            AnimatedVisibility(
                visible = !isAtTop,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 6.dp)
            ) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F).copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }

            // Barra de Scroll (Thumb)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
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

            // Flecha Abajo
            AnimatedVisibility(
                visible = !isAtBottom,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 4.dp, end = 6.dp)
            ) {
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F).copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
