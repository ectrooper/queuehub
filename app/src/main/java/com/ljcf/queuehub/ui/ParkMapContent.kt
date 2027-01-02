package com.ljcf.queuehub.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.ViewConfiguration
import android.view.animation.LinearInterpolator
import com.ljcf.queuehub.data.ParkElevationManager
import android.graphics.*
import android.graphics.drawable.Drawable
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Attractions
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ljcf.queuehub.data.PedestrianRouteResult
import com.ljcf.queuehub.data.RouteCalculationStatus
import com.ljcf.queuehub.data.RoutingService
import com.ljcf.queuehub.ui.theme.Outfit
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.osmdroid.views.overlay.Polyline
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withClip
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ljcf.queuehub.R
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.RideStatus
import android.view.MotionEvent
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TranslationProvider
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.gestures.RotationGestureOverlay
import org.osmdroid.views.overlay.infowindow.MarkerInfoWindow
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import org.osmdroid.events.MapEventsReceiver
import android.view.View
import android.widget.TextView
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun ParkMapContent(
    park: ThemePark,
    attractions: List<MapPOI>,
    modifier: Modifier = Modifier,
    savedState: MapSavedState? = null,
    onStateChanged: (MapSavedState) -> Unit = {},
    currentLang: AppLanguage = AppLanguage.ES,
    isFullscreen: Boolean = false,
    onFullscreenToggle: () -> Unit = {},
    isLocationEnabled: Boolean = false,
    distUnit: String = "KM",
    isHsnActive: Boolean = false,
    targetRideName: String? = null,
    onTargetRideConsumed: () -> Unit = {},
    onOpenRideDetail: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnOpenRideDetail by rememberUpdatedState(onOpenRideDetail)
    var mapRotation by remember { mutableFloatStateOf(savedState?.orientation ?: 0f) }
    var zoomLevel by remember { mutableDoubleStateOf(savedState?.zoom ?: 17.8) }
    var activeFilters by remember { mutableStateOf(POIType.entries.toSet()) }
    
    // --- Animaciones de Capas ---
    val targetL0 = if (zoomLevel >= 17.2) 1f else 0f
    val targetL1 = if (zoomLevel in (16.6..17.199)) 1f else 0f
    val alphaL0 by animateFloatAsState(targetL0, tween(400), label = "AlphaL0")
    val alphaL1 by animateFloatAsState(targetL1, tween(400), label = "AlphaL1")

    val alphaCatAttraction by animateFloatAsState(if (activeFilters.contains(POIType.ATTRACTION)) 1f else 0f, tween(400), label = "AlphaCatAttraction")
    val alphaCatShow by animateFloatAsState(if (activeFilters.contains(POIType.SHOW)) 1f else 0f, tween(400), label = "AlphaCatShow")
    val alphaCatRestaurant by animateFloatAsState(if (activeFilters.contains(POIType.RESTAURANT)) 1f else 0f, tween(400), label = "AlphaCatRestaurant")
    val alphaCatShop by animateFloatAsState(if (activeFilters.contains(POIType.SHOP)) 1f else 0f, tween(400), label = "AlphaCatShop")
    val alphaCatPassage by animateFloatAsState(if (activeFilters.contains(POIType.TERROR_PASSAGE)) 1f else 0f, tween(400), label = "AlphaCatPassage")
    val alphaCatScareZone by animateFloatAsState(if (activeFilters.contains(POIType.SCARE_ZONE)) 1f else 0f, tween(400), label = "AlphaCatScareZone")

    var showNoTimeRides by remember { mutableStateOf(true) }
    val alphaNoTimeRides by animateFloatAsState(if (showNoTimeRides) 1f else 0f, tween(400), label = "AlphaNoTimeRides")

    fun getCategoryAlpha(type: POIType): Float = when(type) {
        POIType.ATTRACTION -> alphaCatAttraction
        POIType.SHOW -> alphaCatShow
        POIType.RESTAURANT -> alphaCatRestaurant
        POIType.SHOP -> alphaCatShop
        POIType.TERROR_PASSAGE -> alphaCatPassage
        POIType.SCARE_ZONE -> alphaCatScareZone
    }

    var showNoDataMessage by remember { mutableStateOf(false) }
    var showOutOfRangeMessage by remember { mutableStateOf(false) }
    var showRouteOutOfRangeMessage by remember { mutableStateOf(false) }
    val topExtraPadding by animateDpAsState(targetValue = if (isFullscreen) 8.dp else 16.dp, label = "topExtraPadding")
    val bottomExtraPadding by animateDpAsState(targetValue = if (isFullscreen) 32.dp else 16.dp, label = "bottomExtraPadding")

    LaunchedEffect(showNoDataMessage) { if (showNoDataMessage) { delay(2000.milliseconds); showNoDataMessage = false } }
    LaunchedEffect(showOutOfRangeMessage) { if (showOutOfRangeMessage) { delay(2000.milliseconds); showOutOfRangeMessage = false } }
    LaunchedEffect(showRouteOutOfRangeMessage) { if (showRouteOutOfRangeMessage) { delay(2000.milliseconds); showRouteOutOfRangeMessage = false } }
    LaunchedEffect(Unit) { Configuration.getInstance().userAgentValue = context.packageName }
    LaunchedEffect(park.id) { RoutingService.checkAndTriggerBackgroundMapUpdate(context, park.id, park.lat, park.lon) }

    val markerPool = remember { mutableMapOf<String, Marker>() }
    val clusterPool = remember { mutableMapOf<String, Marker>() }
    val iconCache = remember { mutableMapOf<String, Drawable>() }

    val coroutineScope = rememberCoroutineScope()
    var activeRouteResult by remember { mutableStateOf<PedestrianRouteResult?>(null) }
    var activeRouteDestinationName by remember { mutableStateOf<String?>(null) }
    var activeRouteElevationDiff by remember { mutableStateOf<Double?>(null) }
    var activeRouteSlopePercentage by remember { mutableStateOf<Double?>(null) }
    var activeRouteHardnessLevel by remember { mutableStateOf<HardnessLevel?>(null) }
    var isCalculatingRoute by remember { mutableStateOf(false) }
    var routeCalculationStatus by remember { mutableStateOf(RouteCalculationStatus.CALCULATING) }

    val mapView = remember(park) {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(savedState?.zoom ?: 17.8)
            controller.setCenter(if (savedState != null) GeoPoint(savedState.centerLatitude, savedState.centerLongitude) else GeoPoint(park.lat, park.lon))
            setMapOrientation(savedState?.orientation ?: 0f, false)
            
            // Overlay de Ubicación
            val locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(context), this)
            val blueDot = createBlueDotBitmap(context)
            locationOverlay.setPersonIcon(blueDot)
            @Suppress("DEPRECATION")
            locationOverlay.setDirectionArrow(blueDot, blueDot)
            locationOverlay.isDrawAccuracyEnabled = true
            overlays.add(locationOverlay)

            // Capa de eventos para cerrar con animación al pulsar fuera
            overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                    val openMarker = markerPool.values.firstOrNull { it.isInfoWindowOpen }
                    if (openMarker != null) {
                        (openMarker.infoWindow as? RideInfoWindow)?.closeAnimated()
                        return true
                    }
                    return false
                }
                override fun longPressHelper(p: GeoPoint?): Boolean = false
            }))
            
            overlays.add(RotationGestureOverlay(this).apply { isEnabled = true })
            
            addMapListener(object : org.osmdroid.events.MapListener {
                override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean { saveCurrentState(); return false }
                override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean { zoomLevel = event?.zoomLevel ?: zoomLevel; saveCurrentState(); return false }
                private fun saveCurrentState() {
                    onStateChanged(MapSavedState(mapCenter.latitude, mapCenter.longitude, zoomLevel, mapOrientation))
                }
            })

            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_MOVE -> {
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    MotionEvent.ACTION_UP -> {
                        v.performClick()
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                    MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
        }
    }

    LaunchedEffect(mapView) {
        while (true) {
            if (mapRotation != mapView.mapOrientation) {
                mapRotation = mapView.mapOrientation
                onStateChanged(MapSavedState(mapView.mapCenter.latitude, mapView.mapCenter.longitude, mapView.zoomLevelDouble, mapRotation))
            }
            delay(100.milliseconds)
        }
    }

    LaunchedEffect(isLocationEnabled) {
        val overlay = mapView.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()
        if (isLocationEnabled) {
            delay(500.milliseconds) // Pequeño margen para asegurar el inicio del proveedor
            overlay?.enableMyLocation()
            overlay?.runOnFirstFix {
                mapView.post { mapView.invalidate() }
            }
        } else {
            overlay?.disableMyLocation()
        }
        mapView.invalidate()
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            val overlay = mapView.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()
            if (event == Lifecycle.Event.ON_RESUME) {
                mapView.onResume()
                if (isLocationEnabled) {
                    overlay?.enableMyLocation()
                    mapView.invalidate()
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                mapView.onPause()
                overlay?.disableMyLocation()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
            iconCache.clear()
        }
    }
    
    val onRequestRoute: (Marker) -> Unit = remember(mapView, park) {
        { marker ->
            val currentLocOverlay = mapView.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()
            val userPos = currentLocOverlay?.myLocation
            val parkPos = GeoPoint(park.lat, park.lon)
            if (userPos != null) {
                val distance = userPos.distanceToAsDouble(parkPos)
                if (distance <= 3000.0) {
                    isCalculatingRoute = true
                    routeCalculationStatus = RouteCalculationStatus.CALCULATING
                    activeRouteDestinationName = marker.title
                    coroutineScope.launch {
                        val routeResult = RoutingService.getPedestrianRoute(
                            context = context,
                            parkId = park.id,
                            parkLat = park.lat,
                            parkLon = park.lon,
                            start = userPos,
                            destination = marker.position,
                            onStatusUpdate = { status ->
                                routeCalculationStatus = status
                            }
                        )
                        activeRouteResult = routeResult

                        val startElev = ParkElevationManager.getElevation(context, park.id, userPos.latitude, userPos.longitude, null) ?: 0.0
                        val destElev = ParkElevationManager.getElevation(context, park.id, marker.position.latitude, marker.position.longitude, marker.title) ?: 0.0
                        val elevDiff = destElev - startElev
                        val distMeters = routeResult.distanceMeters
                        val slope = if (distMeters > 0) (kotlin.math.abs(elevDiff) / distMeters) * 100.0 else 0.0

                        val hardness = when {
                            slope > 10.0 || kotlin.math.abs(elevDiff) > 10.0 -> HardnessLevel.VERY_HIGH
                            slope > 6.0 || kotlin.math.abs(elevDiff) > 5.0 -> HardnessLevel.HIGH
                            slope > 3.0 || kotlin.math.abs(elevDiff) > 2.0 -> HardnessLevel.MODERATE
                            else -> HardnessLevel.EASY
                        }

                        activeRouteElevationDiff = elevDiff
                        activeRouteSlopePercentage = slope
                        activeRouteHardnessLevel = hardness

                        isCalculatingRoute = false
                    }
                } else {
                    showRouteOutOfRangeMessage = true
                }
            } else {
                showNoDataMessage = true
            }
        }
    }

    var selectedMarker by remember { mutableStateOf<Marker?>(null) }

    LaunchedEffect(targetRideName, attractions) {
        if (!targetRideName.isNullOrEmpty() && attractions.isNotEmpty()) {
            val targetPoi = attractions.find { poi ->
                poi.name.equals(targetRideName, ignoreCase = true) ||
                poi.name.contains(targetRideName, ignoreCase = true) ||
                targetRideName.contains(poi.name, ignoreCase = true)
            }
            if (targetPoi != null) {
                val poiPos = GeoPoint(targetPoi.latitude, targetPoi.longitude)
                mapView.controller.animateTo(poiPos)
                mapView.controller.setZoom(18.5)

                delay(400.milliseconds)

                val markerKey = "poi_${targetPoi.id}"
                val marker = markerPool[markerKey]
                if (marker != null) {
                    marker.showInfoWindow()
                    selectedMarker = marker
                }
                onTargetRideConsumed()
            }
        }
    }
    val createRideInfoWindow = remember(onRequestRoute) {
        {
            RideInfoWindow(
                mapView,
                onRequestRoute,
                onOpenCallback = { m -> selectedMarker = m },
                onCloseCallback = { m -> if (selectedMarker == m) selectedMarker = null },
                onRideDetailLongPress = { poi -> latestOnOpenRideDetail(poi.name) }
            )
        }
    }

    LaunchedEffect(activeRouteResult) {
        mapView.overlays.removeAll { (it is Polyline || it is Marker) && (it.id?.startsWith("active_route_") == true) }

        val route = activeRouteResult
        if (route != null && route.waypoints.size >= 2) {
            val fullPoints = route.waypoints
            val distances = FloatArray(fullPoints.size - 1)
            var totalDist = 0f
            for (i in 0 until fullPoints.size - 1) {
                val d = fullPoints[i].distanceToAsDouble(fullPoints[i + 1]).toFloat()
                distances[i] = d
                totalDist += d
            }

            val glowPolyline = Polyline(mapView).apply {
                id = "active_route_line_glow"
                outlinePaint.color = "#00E5FF".toColorInt()
                outlinePaint.strokeWidth = 26f
                outlinePaint.alpha = 110
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
                if (route.isFallbackLine) {
                    outlinePaint.pathEffect = DashPathEffect(floatArrayOf(24f, 12f), 0f)
                }
            }

            val corePolyline = Polyline(mapView).apply {
                id = "active_route_line_core"
                outlinePaint.color = "#1565C0".toColorInt()
                outlinePaint.strokeWidth = 10f
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
                if (route.isFallbackLine) {
                    outlinePaint.pathEffect = DashPathEffect(floatArrayOf(24f, 12f), 0f)
                }
            }

            val tipMarker = Marker(mapView).apply {
                id = "active_route_tip_marker"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = createQLogoBitmap(context).toDrawable(mapView.resources)
                position = fullPoints.first()
            }

            mapView.overlays.add(glowPolyline)
            mapView.overlays.add(corePolyline)
            mapView.overlays.add(tipMarker)

            val durationMs = 1200L
            val startTime = System.currentTimeMillis()

            while (coroutineContext.isActive) {
                val elapsed = System.currentTimeMillis() - startTime
                val rawProgress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
                val progress = 1f - (1f - rawProgress) * (1f - rawProgress)

                val partialPoints = getPartialRoutePoints(fullPoints, distances, totalDist, progress)
                glowPolyline.setPoints(partialPoints)
                corePolyline.setPoints(partialPoints)
                if (partialPoints.isNotEmpty()) {
                    tipMarker.position = partialPoints.last()
                }
                mapView.postInvalidate()

                if (rawProgress >= 1f) break
                delay(16.milliseconds)
            }

            glowPolyline.setPoints(fullPoints)
            corePolyline.setPoints(fullPoints)
            mapView.overlays.remove(tipMarker)
            mapView.postInvalidate()
        } else if (route != null && route.waypoints.size == 1) {
            val corePolyline = Polyline(mapView).apply {
                id = "active_route_line_core"
                setPoints(route.waypoints)
                outlinePaint.color = "#1565C0".toColorInt()
                outlinePaint.strokeWidth = 12f
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
            }
            mapView.overlays.add(corePolyline)
            mapView.invalidate()
        } else {
            mapView.invalidate()
        }
    }

    // Pre-calentamiento del pool: cada marcador recibe su propia instancia de RideInfoWindow
    LaunchedEffect(park) {
        activeRouteResult = null
        activeRouteDestinationName = null
        mapView.overlays.removeAll { (it is Polyline || it is Marker) && (it.id?.startsWith("active_route_") == true) }
        iconCache.clear()
        repeat(50) { i ->
            if (!markerPool.containsKey("pre_$i")) {
                val m = Marker(mapView).apply { 
                    alpha = 0f
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    infoWindow = createRideInfoWindow()
                }
                markerPool["pre_$i"] = m; mapView.overlays.add(m)
            } else {
                val info = (markerPool["pre_$i"]?.infoWindow as? RideInfoWindow) ?: createRideInfoWindow()
                info.onRouteRequested = onRequestRoute
                info.onOpenCallback = { mark -> selectedMarker = mark }
                info.onCloseCallback = { mark -> if (selectedMarker == mark) selectedMarker = null }
                markerPool["pre_$i"]?.infoWindow = info
            }
        }
        repeat(15) { i ->
            if (!clusterPool.containsKey("pre_cluster_$i")) {
                val m = Marker(mapView).apply { 
                    alpha = 0f; setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER) 
                }
                clusterPool["pre_cluster_$i"] = m; mapView.overlays.add(m)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val bottomBarOpen = activeRouteDestinationName != null || isCalculatingRoute
        val mapBottomPadding by animateDpAsState(
            targetValue = if (bottomBarOpen) 96.dp else 0.dp,
            animationSpec = tween(250),
            label = "mapBottomPadding"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = mapBottomPadding)
        ) {
        AndroidView(
            factory = { mapView },
            update = { mv ->
                val visiblePOIs = attractions.filter { poi ->
                    val catAlpha = getCategoryAlpha(poi.type)
                    val noTimeAlpha = if (poi.status == RideStatus.NO_DATA) alphaNoTimeRides else 1f
                    catAlpha > 0.01f && noTimeAlpha > 0.01f
                }
                
                // --- Lógica de Adopción de Zona por Proximidad ---
                // Identificamos las zonas "reales" (distintas al nombre del parque) y calculamos sus centros preliminares
                val realZonePois = visiblePOIs.filter { it.zoneName != null && it.zoneName != park.displayName }
                val realZoneCenters = realZonePois.groupBy { it.zoneName!! }.mapValues { entry ->
                    val pois = entry.value
                    GeoPoint(pois.sumOf { it.latitude } / pois.size, pois.sumOf { it.longitude } / pois.size)
                }

                // Asignamos cada POI a una zona para clustering
                val assignedZoneNames = visiblePOIs.associate { poi ->
                    val finalZone = if (poi.zoneName != null && poi.zoneName != park.displayName) {
                        poi.zoneName
                    } else {
                        // Si el punto no tiene zona real, busca la zona temática más cercana
                        val poiPos = GeoPoint(poi.latitude, poi.longitude)
                        realZoneCenters.minByOrNull { entry -> poiPos.distanceToAsDouble(entry.value) }?.key 
                            ?: poi.zoneName 
                            ?: park.displayName
                    }
                    poi.id to finalZone
                }

                val zoneGroups = visiblePOIs.groupBy { assignedZoneNames[it.id] ?: "none" }
                val poiToZoneCenter = mutableMapOf<String, GeoPoint>()
                zoneGroups.forEach { entry ->
                    val pois = entry.value
                    val center = GeoPoint(pois.sumOf { it.latitude } / pois.size, pois.sumOf { it.longitude } / pois.size)
                    pois.forEach { poiToZoneCenter[it.id] = center }
                }
                val parkGroups = visiblePOIs.groupBy { it.parkId }
                val poiToParkCenter = mutableMapOf<String, GeoPoint>()
                parkGroups.forEach { entry ->
                    val pois = entry.value
                    val center = GeoPoint(pois.sumOf { it.latitude } / pois.size, pois.sumOf { it.longitude } / pois.size)
                    pois.forEach { poiToParkCenter[it.id] = center }
                }

                val activeMarkerIds = mutableSetOf<String>()
                val activeClusterIds = mutableSetOf<String>()

                fun getOrCreateMarker(id: String, isCluster: Boolean): Marker {
                    val pool = if (isCluster) clusterPool else markerPool
                    val marker = pool[id] ?: run {
                        val prefix = if (isCluster) "pre_cluster_" else "pre_"
                        val unused = pool.entries.find { it.key.startsWith(prefix) && it.value.alpha == 0f }
                        if (unused != null) {
                            val m = unused.value; pool.remove(unused.key); pool[id] = m
                            if (!isCluster) {
                                val info = (m.infoWindow as? RideInfoWindow) ?: createRideInfoWindow()
                                info.onRouteRequested = onRequestRoute
                                info.onOpenCallback = { mark -> selectedMarker = mark }
                                info.onCloseCallback = { mark -> if (selectedMarker == mark) selectedMarker = null }
                                info.onRideDetailLongPress = { poi -> latestOnOpenRideDetail(poi.name) }
                                m.infoWindow = info
                            }
                            m
                        } else {
                            Marker(mv).apply { 
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                if (!isCluster) infoWindow = createRideInfoWindow()
                                pool[id] = this
                            }
                        }
                    }
                    if (!isCluster) {
                        val info = (marker.infoWindow as? RideInfoWindow) ?: createRideInfoWindow()
                        info.onRouteRequested = onRequestRoute
                        info.onOpenCallback = { mark -> selectedMarker = mark }
                        info.onCloseCallback = { mark -> if (selectedMarker == mark) selectedMarker = null }
                        info.onRideDetailLongPress = { poi -> latestOnOpenRideDetail(poi.name) }
                        marker.infoWindow = info
                    }
                    
                    if (isCluster) activeClusterIds.add(id) else activeMarkerIds.add(id)
                    if (!mv.overlays.contains(marker)) mv.overlays.add(marker)
                    return marker
                }

                if (alphaL0 > 0.01f) {
                    visiblePOIs.forEach { poi ->
                        val catAlpha = getCategoryAlpha(poi.type)
                        if (catAlpha <= 0.01f) return@forEach
                        
                        val noTimeAlpha = if (poi.status == RideStatus.NO_DATA) alphaNoTimeRides else 1f
                        if (noTimeAlpha <= 0.01f) {
                            markerPool["poi_${poi.id}"]?.let { if (it.isInfoWindowOpen) it.closeInfoWindow() }
                        }

                        val marker = getOrCreateMarker("poi_${poi.id}", false)
                        val realPos = GeoPoint(poi.latitude, poi.longitude)
                        val zoneCenter = poiToZoneCenter[poi.id] ?: realPos
                        val interpLat = zoneCenter.latitude + (realPos.latitude - zoneCenter.latitude) * alphaL0
                        val interpLon = zoneCenter.longitude + (realPos.longitude - zoneCenter.longitude) * alphaL0
                        val finalAlpha = alphaL0 * catAlpha * noTimeAlpha
                        val scale = (0.6f + (0.4f * alphaL0)) * catAlpha * noTimeAlpha
                        val roundedScale = ((scale * 10).roundToInt() / 10f).coerceIn(0.1f, 1.2f)
                        
                        marker.position = GeoPoint(interpLat, interpLon)
                        marker.title = poi.name
                        marker.relatedObject = poi
                        
                        // Snippet base inicial (se actualizará con distancia al pulsar)
                        marker.snippet = if (!poi.scheduleText.isNullOrEmpty()) {
                            poi.scheduleText
                        } else when (poi.status) {
                            RideStatus.DOWN -> TranslationProvider.translate("STATUS_DOWN", currentLang)
                            RideStatus.REFURBISHMENT -> TranslationProvider.translate("STATUS_REFURBISHMENT", currentLang)
                            RideStatus.NOT_OPERATING -> TranslationProvider.translate("STATUS_NOT_OPERATING", currentLang)
                            RideStatus.CLOSED_TODAY -> TranslationProvider.translate("STATUS_CLOSED_TODAY", currentLang)
                            RideStatus.NO_DATA -> TranslationProvider.translate("STATUS_NO_TIME", currentLang)
                            else -> ""
                        }

                        marker.icon = iconCache.getOrPut("poi_${poi.id}_s$roundedScale") { createMarkerIcon(context, poi, roundedScale) }
                        marker.alpha = finalAlpha
                        
                        // LÓGICA DE SWITCH PERFECTO CON INSTANCIAS PROPIAS
                        marker.setOnMarkerClickListener { m, _ -> 
                            if (m.alpha > 0.6f) {
                                // Actualizar la distancia justo antes de abrir
                                val currentLocOverlay = mapView.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()
                                val currentUserPos = currentLocOverlay?.myLocation
                                val currentDistance = if (currentUserPos != null) realPos.distanceToAsDouble(currentUserPos) else null
                                
                                m.snippet = buildString {
                                    if (!poi.scheduleText.isNullOrEmpty()) {
                                        append(poi.scheduleText)
                                    } else {
                                        when (poi.status) {
                                            RideStatus.DOWN -> append(TranslationProvider.translate("STATUS_DOWN", currentLang))
                                            RideStatus.REFURBISHMENT -> append(TranslationProvider.translate("STATUS_REFURBISHMENT", currentLang))
                                            RideStatus.NOT_OPERATING -> append(TranslationProvider.translate("STATUS_NOT_OPERATING", currentLang))
                                            RideStatus.CLOSED_TODAY -> append(TranslationProvider.translate("STATUS_CLOSED_TODAY", currentLang))
                                            RideStatus.NO_DATA -> append(TranslationProvider.translate("STATUS_NO_TIME", currentLang))
                                            else -> {}
                                        }
                                    }
                                    
                                    if (currentDistance != null && currentDistance < 2000.0) {
                                        if (isNotEmpty()) append(" | ")
                                        if (distUnit == "MI") {
                                            val miles = currentDistance / 1609.34
                                            append("${String.format(Locale.US, "%.1f", miles)} mi")
                                        } else {
                                            if (currentDistance < 1000) {
                                                append("${currentDistance.roundToInt()} m")
                                            } else {
                                                append("${String.format(Locale.US, "%.1f", currentDistance / 1000.0)} km")
                                            }
                                        }
                                    }
                                }

                                // Buscamos si hay algún marcador con su globo visible en este momento
                                val currentlyOpenMarker = markerPool.values.firstOrNull { it.isInfoWindowOpen }

                                when {
                                    // Caso A: Se pulsa sobre el mismo pin que ya está abierto -> Cierre animado
                                    currentlyOpenMarker == m -> {
                                        (m.infoWindow as? RideInfoWindow)?.closeAnimated()
                                    }

                                    // Caso B: SWITCH -> Hay un pin abierto y pulsamos otro distinto
                                    currentlyOpenMarker != null -> {
                                        val window = currentlyOpenMarker.infoWindow as? RideInfoWindow
                                        window?.closeAnimated {
                                            // Se ejecuta justo cuando termina el fade-out/scale-down del anterior
                                            m.showInfoWindow()
                                        }
                                    }

                                    // Caso C: Ningún pin está abierto -> Apertura directa
                                    else -> {
                                        m.showInfoWindow()
                                    }
                                }
                            }
                            true 
                        }
                    }
                }

                if (alphaL1 > 0.01f) {
                    zoneGroups.forEach { entry ->
                        val name = entry.key
                        val pois = entry.value
                        val marker = getOrCreateMarker("zone_$name", true)
                        val center = GeoPoint(pois.sumOf { it.latitude } / pois.size, pois.sumOf { it.longitude } / pois.size)
                        val parkCenter = poiToParkCenter[pois[0].id] ?: center
                        marker.position = GeoPoint(parkCenter.latitude + (center.latitude - parkCenter.latitude) * alphaL1, parkCenter.longitude + (center.longitude - parkCenter.longitude) * alphaL1)
                        val scale = (0.6f + (0.4f * alphaL1))
                        marker.icon = iconCache.getOrPut("zone_${pois.size}_s$scale") { createClusterIcon(context, pois.size, scale) }
                        marker.alpha = alphaL1; marker.setOnMarkerClickListener { m, _ -> if (m.alpha > 0.6f) mv.controller.animateTo(m.position, 17.5, 500L); true }
                    }
                }

                markerPool.filter { it.key !in activeMarkerIds }.forEach { entry ->
                    val m = entry.value
                    if (m.isInfoWindowOpen) m.closeInfoWindow()
                    m.alpha = 0f
                }
                clusterPool.filter { it.key !in activeClusterIds }.forEach { entry ->
                    entry.value.alpha = 0f
                }
                mv.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // UI FILTERS
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(if (isFullscreen) Modifier.statusBarsPadding() else Modifier)
                .padding(top = topExtraPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            // El cartel se dibuja primero (debajo)
            AnimatedVisibility(
                visible = showNoDataMessage, 
                enter = fadeIn() + slideInVertically { -it }, 
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier.padding(top = 52.dp)
            ) {
                Box(modifier = Modifier.background(ComposeColor(0xFF1E1D24).copy(alpha = 0.8f), RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(text = TranslationProvider.translate("NO_DATA", currentLang), color = ComposeColor.White, fontSize = 12.sp, fontFamily = Outfit)
                }
            }

            // Los botones se dibujan después (encima)
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val hasAttr = attractions.any { it.type == POIType.ATTRACTION }
                val hasShow = attractions.any { it.type == POIType.SHOW }
                val hasRest = attractions.any { it.type == POIType.RESTAURANT }
                val hasShop = attractions.any { it.type == POIType.SHOP }
                val hasPassage = attractions.any { it.type == POIType.TERROR_PASSAGE }
                val hasSZ = attractions.any { it.type == POIType.SCARE_ZONE }

                FilterButton(Icons.Default.Attractions, activeFilters.contains(POIType.ATTRACTION), hasAttr) { 
                    if (hasAttr) activeFilters = if (activeFilters.contains(POIType.ATTRACTION)) activeFilters - POIType.ATTRACTION else activeFilters + POIType.ATTRACTION 
                    else showNoDataMessage = true
                }
                FilterButton(Icons.Default.TheaterComedy, activeFilters.contains(POIType.SHOW), hasShow) { 
                    if (hasShow) activeFilters = if (activeFilters.contains(POIType.SHOW)) activeFilters - POIType.SHOW else activeFilters + POIType.SHOW 
                    else showNoDataMessage = true
                }
                FilterButton(Icons.Default.Fastfood, activeFilters.contains(POIType.RESTAURANT), hasRest) { 
                    if (hasRest) activeFilters = if (activeFilters.contains(POIType.RESTAURANT)) activeFilters - POIType.RESTAURANT else activeFilters + POIType.RESTAURANT 
                    else showNoDataMessage = true
                }
                
                if (hasShop) {
                    FilterButton(Icons.Default.ShoppingBag, activeFilters.contains(POIType.SHOP), true) {
                        activeFilters = if (activeFilters.contains(POIType.SHOP)) activeFilters - POIType.SHOP else activeFilters + POIType.SHOP
                    }
                }
                if (hasPassage) {
                    FilterButton(painterResource(R.drawable.icono_pasaje), activeFilters.contains(POIType.TERROR_PASSAGE)) {
                        activeFilters = if (activeFilters.contains(POIType.TERROR_PASSAGE)) activeFilters - POIType.TERROR_PASSAGE else activeFilters + POIType.TERROR_PASSAGE
                    }
                }
                if (hasSZ) {
                    FilterButton(painterResource(R.drawable.icono_sz), activeFilters.contains(POIType.SCARE_ZONE)) {
                        activeFilters = if (activeFilters.contains(POIType.SCARE_ZONE)) activeFilters - POIType.SCARE_ZONE else activeFilters + POIType.SCARE_ZONE
                    }
                }

                if (!isHsnActive) {
                    val hasNoTime = attractions.any { it.status == RideStatus.NO_DATA }
                    FilterButton(Icons.Default.TimerOff, showNoTimeRides, hasNoTime) {
                        if (hasNoTime) showNoTimeRides = !showNoTimeRides
                        else showNoDataMessage = true
                    }
                }
            }
        }

        // OSM CREDITS
        Box(modifier = Modifier
            .align(Alignment.BottomStart)
            .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
            .padding(bottom = bottomExtraPadding, start = 8.dp)
            .background(ComposeColor.White.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .clickable(
                onClickLabel = TranslationProvider.translate("OSM_CREDITS", currentLang)
            ) { 
                try { 
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, "https://www.openstreetmap.org/copyright".toUri())) 
                } catch (_: Exception) {} 
            }
            .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = TranslationProvider.translate("OSM_CREDITS", currentLang), 
                color = ComposeColor.Black, 
                fontSize = 11.sp, 
                fontFamily = Outfit,
                fontWeight = FontWeight.Medium
            )
        }

        // NAV BUTTONS
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
                .padding(bottom = bottomExtraPadding, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            val isRouteBtnEnabled = selectedMarker != null

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(
                    visible = showRouteOutOfRangeMessage,
                    enter = fadeIn() + slideInHorizontally { it },
                    exit = fadeOut() + slideOutHorizontally { it }
                ) {
                    Box(
                        modifier = Modifier
                            .background(ComposeColor(0xFF1E1D24).copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = TranslationProvider.translate("OUT_OF_RANGE", currentLang),
                            color = ComposeColor.White,
                            fontSize = 12.sp,
                            fontFamily = Outfit
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ComposeColor(0xFF1E1D24).copy(alpha = if (isRouteBtnEnabled) 0.95f else 0.5f))
                        .clickable(
                            enabled = isRouteBtnEnabled,
                            onClickLabel = if (isRouteBtnEnabled) "Calcular Ruta" else null
                        ) {
                            selectedMarker?.let { marker ->
                                onRequestRoute(marker)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_navigation_route),
                        contentDescription = null,
                        tint = if (isRouteBtnEnabled) ComposeColor(0xFFFFD54F) else ComposeColor.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            NavButton(if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, "Toggle Fullscreen", onClick = { onFullscreenToggle() })
            NavButton(Icons.Default.KeyboardArrowUp, "Reset North", onClick = { mapView.controller.animateTo(mapView.mapCenter, mapView.zoomLevelDouble, 500L, 0f) }) {
                Box(modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = -mapRotation }, contentAlignment = Alignment.Center) {
                    Text(text = "N", color = ComposeColor.Red, fontFamily = Outfit, fontWeight = FontWeight.Black, fontSize = 12.sp, style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)), modifier = Modifier.align(Alignment.TopCenter))
                    Icon(imageVector = Icons.Default.KeyboardArrowUp, contentDescription = null, tint = ComposeColor(0xFFFFD54F), modifier = Modifier.size(26.dp))
                }
            }
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mensaje Fuera de Rango
                AnimatedVisibility(
                    visible = showOutOfRangeMessage,
                    enter = fadeIn() + slideInHorizontally { it },
                    exit = fadeOut() + slideOutHorizontally { it }
                ) {
                    Box(
                        modifier = Modifier
                            .background(ComposeColor(0xFF1E1D24).copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = TranslationProvider.translate("OUT_OF_RANGE", currentLang),
                            color = ComposeColor.White,
                            fontSize = 12.sp,
                            fontFamily = Outfit
                        )
                    }
                }

                NavButton(Icons.Default.LocationOn, "Recenter", onClick = {
                    val userPos = mapView.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()?.myLocation
                    val parkPos = GeoPoint(park.lat, park.lon)
                    
                    if (isLocationEnabled && userPos != null) {
                        val distance = userPos.distanceToAsDouble(parkPos)
                        if (distance <= 2000.0) {
                            mapView.controller.animateTo(userPos, 17.8, 500L)
                        } else {
                            showOutOfRangeMessage = true
                            mapView.controller.animateTo(parkPos, 17.8, 500L)
                        }
                    } else {
                        mapView.controller.animateTo(parkPos, 17.8, 500L)
                    }
                })
            }
        }

        } // Closes inner map Box

        AnimatedVisibility(
            visible = bottomBarOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = ComposeColor(0xFF1E1D24),
                shadowElevation = 16.dp
            ) {
                ActiveRouteBar(
                    destinationName = activeRouteDestinationName ?: "",
                    distanceMeters = activeRouteResult?.distanceMeters ?: 0.0,
                    durationSeconds = activeRouteResult?.durationSeconds ?: 0.0,
                    elevationDiffMeters = activeRouteElevationDiff,
                    slopePercentage = activeRouteSlopePercentage,
                    hardnessLevel = activeRouteHardnessLevel,
                    distUnit = distUnit,
                    isCalculating = isCalculatingRoute,
                    isFallbackLine = activeRouteResult?.isFallbackLine == true,
                    calculationStatus = routeCalculationStatus,
                    currentLang = currentLang,
                    onCancelRoute = {
                        activeRouteResult = null
                        activeRouteDestinationName = null
                        activeRouteElevationDiff = null
                        activeRouteSlopePercentage = null
                        activeRouteHardnessLevel = null
                        mapView.overlays.removeAll { (it is Polyline || it is Marker) && (it.id?.startsWith("active_route_") == true) }
                        mapView.invalidate()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
                )
            }
        }
    }
}

@Composable
private fun FilterButton(painter: Painter, isActive: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.88f else 1f, label = "buttonScale")
    val backgroundColor by animateColorAsState(targetValue = if (isActive) ComposeColor(0xFFFFD54F) else ComposeColor(0xFF1E1D24).copy(alpha = 0.8f), label = "buttonBackground")
    Box(modifier = Modifier.size(44.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape).background(backgroundColor).clickable(interactionSource = interactionSource, indication = null) { onClick() }, contentAlignment = Alignment.Center) {
        // Se ha eliminado el tintado manual para respetar los colores originales de los archivos PNG
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun FilterButton(icon: ImageVector, isActive: Boolean, isEnabled: Boolean = true, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.88f else 1f, label = "buttonScale")
    val backgroundColor by animateColorAsState(targetValue = if (!isEnabled) ComposeColor(0xFF1E1D24).copy(alpha = 0.8f) else if (isActive) ComposeColor(0xFFFFD54F) else ComposeColor(0xFF1E1D24).copy(alpha = 0.8f), label = "buttonBackground")
    val iconColor by animateColorAsState(targetValue = if (!isEnabled) ComposeColor.Gray else if (isActive) ComposeColor(0xFF1E1D24) else ComposeColor(0xFFFFD54F), label = "buttonIcon")
    Box(modifier = Modifier.size(44.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape).background(backgroundColor).clickable(interactionSource = interactionSource, indication = null, enabled = isEnabled) { onClick() }, contentAlignment = Alignment.Center) {
        Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun NavButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, tint: ComposeColor = ComposeColor(0xFFFFD54F), content: @Composable (() -> Unit)? = null) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.88f else 1f, label = "navButtonScale")
    Box(modifier = Modifier.size(48.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape).background(ComposeColor(0xFF1E1D24).copy(alpha = 0.8f)).clickable(
        interactionSource = interactionSource, 
        indication = null,
        onClickLabel = contentDescription
    ) { onClick() }, contentAlignment = Alignment.Center) {
        if (content != null) content() else Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun ActiveRouteBar(
    destinationName: String,
    distanceMeters: Double,
    durationSeconds: Double,
    distUnit: String,
    isCalculating: Boolean,
    calculationStatus: RouteCalculationStatus,
    currentLang: AppLanguage,
    onCancelRoute: () -> Unit,
    modifier: Modifier = Modifier,
    elevationDiffMeters: Double? = null,
    slopePercentage: Double? = null,
    hardnessLevel: HardnessLevel? = null,
    isFallbackLine: Boolean = false
) {
    val isErrorState = !isCalculating && isFallbackLine
    val accentColor = if (isErrorState) ComposeColor(0xFFFF8A80) else ComposeColor(0xFFFFD54F)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = ComposeColor(0xFF1E1D24).copy(alpha = 0.92f),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCalculating) {
                        CircularProgressIndicator(
                            color = ComposeColor(0xFF1E1D24),
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else if (isErrorState) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = ComposeColor(0xFF1E1D24),
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = null,
                            tint = ComposeColor(0xFF1E1D24),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = destinationName,
                        color = ComposeColor.White,
                        fontFamily = Outfit,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val formattedDist = if (distUnit == "MI") {
                        val miles = distanceMeters / 1609.34
                        String.format(Locale.US, "%.2f mi", miles)
                    } else {
                        if (distanceMeters < 1000) {
                            "${distanceMeters.roundToInt()} m"
                        } else {
                            String.format(Locale.US, "%.1f km", distanceMeters / 1000.0)
                        }
                    }

                    val mins = (durationSeconds / 60.0).roundToInt().coerceAtLeast(1)
                    val timeStr = "~$mins min"

                    val statusText = if (isCalculating) {
                        when (calculationStatus) {
                            RouteCalculationStatus.DOWNLOADING_PARK_DATA ->
                                TranslationProvider.translate("DOWNLOADING_PARK_DATA", currentLang)
                            RouteCalculationStatus.CALCULATING ->
                                TranslationProvider.translate("CALCULATING_ROUTE", currentLang)
                        }
                    } else if (isErrorState) {
                        TranslationProvider.translate("ROUTE_DOWNLOAD_ERROR", currentLang)
                    } else {
                        "$formattedDist · $timeStr"
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val metricsText = if (slopePercentage != null && !isCalculating && !isErrorState) {
                            "$statusText · ${String.format(Locale.US, "%.1f", slopePercentage)} % "
                        } else {
                            statusText
                        }

                        Text(
                            text = metricsText,
                            color = accentColor,
                            fontFamily = Outfit,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            lineHeight = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (elevationDiffMeters != null && slopePercentage != null && !isCalculating && !isErrorState) {
                            val isPositive = elevationDiffMeters >= 0
                            val arrowSymbol = if (isPositive) "↗" else "↘"
                            val arrowColor = if (isPositive) ComposeColor(0xFFF44336) else ComposeColor(0xFF4CAF50)

                            Text(
                                text = arrowSymbol,
                                color = arrowColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                    }

                    if (hardnessLevel != null && !isCalculating && !isErrorState) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val badgePair = when (hardnessLevel) {
                            HardnessLevel.EASY -> TranslationProvider.translate("HARDNESS_EASY", currentLang) to ComposeColor(0xFF4CAF50)
                            HardnessLevel.MODERATE -> TranslationProvider.translate("HARDNESS_MODERATE", currentLang) to ComposeColor(0xFFFFC107)
                            HardnessLevel.HIGH -> TranslationProvider.translate("HARDNESS_HIGH", currentLang) to ComposeColor(0xFFFF9800)
                            HardnessLevel.VERY_HIGH -> TranslationProvider.translate("HARDNESS_VERY_HIGH", currentLang) to ComposeColor(0xFFF44336)
                        }
                        val badgeText = badgePair.first
                        val badgeColor = badgePair.second
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.icono_accesebilidad),
                                contentDescription = null,
                                tint = ComposeColor(0xFFFFD54F),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(badgeColor.copy(alpha = 0.2f))
                                    .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
            }

            IconButton(
                onClick = onCancelRoute,
                modifier = Modifier
                    .size(48.dp) // Accessibility min touch target
                    .clip(CircleShape)
                    .background(ComposeColor(0xFF1E1D24))
                    .border(3.dp, accentColor, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancelar ruta",
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private fun getPartialRoutePoints(
    fullPoints: List<GeoPoint>,
    distances: FloatArray,
    totalDist: Float,
    progress: Float
): List<GeoPoint> {
    if (progress <= 0f) return listOf(fullPoints.first())
    if (progress >= 1f) return fullPoints
    if (totalDist <= 0f) return fullPoints

    val targetDist = totalDist * progress
    val partial = mutableListOf<GeoPoint>()
    partial.add(fullPoints.first())

    var accumulated = 0f
    for (i in distances.indices) {
        val segDist = distances[i]
        if (accumulated + segDist >= targetDist) {
            val remain = targetDist - accumulated
            val fraction = if (segDist > 0f) (remain / segDist).coerceIn(0f, 1f) else 1f
            val pStart = fullPoints[i]
            val pEnd = fullPoints[i + 1]
            val interpLat = pStart.latitude + (pEnd.latitude - pStart.latitude) * fraction
            val interpLon = pStart.longitude + (pEnd.longitude - pStart.longitude) * fraction
            partial.add(GeoPoint(interpLat, interpLon))
            break
        } else {
            accumulated += segDist
            partial.add(fullPoints[i + 1])
        }
    }
    return partial
}

private fun createQLogoBitmap(context: Context): Bitmap {
    val px = (36 * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
    val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round)
        ?: ContextCompat.getDrawable(context, R.drawable.logogps)
    val bitmap = createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable?.setBounds(0, 0, px, px)
    drawable?.draw(canvas)
    return bitmap
}

private class BubbleHoldProgressDrawable(private val cornerRadiusPx: Float) : Drawable() {
    var progress: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidateSelf()
            }
        }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#45FFD54F".toColorInt()
        style = Paint.Style.FILL
    }
    private val clipPath = Path()
    private val boundsRect = RectF()

    override fun draw(canvas: Canvas) {
        if (progress <= 0f || bounds.isEmpty) return
        boundsRect.set(bounds)
        clipPath.reset()
        clipPath.addRoundRect(boundsRect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        canvas.withClip(clipPath) {
            val fillRight = boundsRect.left + boundsRect.width() * progress
            drawRect(boundsRect.left, boundsRect.top, fillRight, boundsRect.bottom, fillPaint)
        }
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
    }

    @Deprecated(
        message = "Deprecated in Java",
        replaceWith = ReplaceWith("PixelFormat.TRANSLUCENT", "android.graphics.PixelFormat"),
    )
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

class RideInfoWindow(
    mapView: MapView,
    var onRouteRequested: ((Marker) -> Unit)? = null,
    var onOpenCallback: ((Marker) -> Unit)? = null,
    var onCloseCallback: ((Marker) -> Unit)? = null,
    var onRideDetailLongPress: ((MapPOI) -> Unit)? = null
) : MarkerInfoWindow(R.layout.map_info_window, mapView) {
    
    // Referencia rápida al marcador que posee actualmente esta InfoWindow
    var currentMarkerOwner: Marker? = null

    private var holdAnimator: ValueAnimator? = null
    private var resetAnimator: ValueAnimator? = null
    private var progressDrawable: BubbleHoldProgressDrawable? = null

    private fun cancelHoldProgress(animateBack: Boolean) {
        holdAnimator?.cancel()
        holdAnimator = null
        resetAnimator?.cancel()
        resetAnimator = null
        val drawable = progressDrawable ?: return
        if (!animateBack || drawable.progress <= 0f) {
            drawable.progress = 0f
        } else {
            resetAnimator = ValueAnimator.ofFloat(drawable.progress, 0f).apply {
                duration = 140L
                addUpdateListener { anim ->
                    drawable.progress = anim.animatedValue as Float
                }
                start()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onOpen(item: Any?) {
        val marker = item as? Marker ?: return
        currentMarkerOwner = marker
        onOpenCallback?.invoke(marker)
        val bubbleContainer = mView.findViewById<View>(R.id.bubble_container)
        val title = mView.findViewById<TextView>(R.id.bubble_title)
        val snippet = mView.findViewById<TextView>(R.id.bubble_description)

        title?.text = marker.title
        if (marker.snippet.isNullOrEmpty()) {
            snippet?.visibility = View.GONE
        } else {
            snippet?.text = marker.snippet
            snippet?.visibility = View.VISIBLE
        }

        cancelHoldProgress(animateBack = false)
        val poi = marker.relatedObject as? MapPOI
        val isDetailEligible = poi != null && (poi.type == POIType.ATTRACTION || poi.type == POIType.TERROR_PASSAGE)

        if (bubbleContainer != null) {
            if (isDetailEligible) {
                val radiusPx = 14f * bubbleContainer.resources.displayMetrics.density
                val drawable = progressDrawable ?: BubbleHoldProgressDrawable(radiusPx).also {
                    progressDrawable = it
                }
                drawable.progress = 0f
                bubbleContainer.foreground = drawable

                val touchSlop = ViewConfiguration.get(bubbleContainer.context).scaledTouchSlop.toFloat()
                var downX = 0f
                var downY = 0f
                var triggered = false

                bubbleContainer.setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = event.x
                            downY = event.y
                            triggered = false
                            cancelHoldProgress(animateBack = false)
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                            holdAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                                duration = 1000L
                                interpolator = LinearInterpolator()
                                addUpdateListener { anim ->
                                    drawable.progress = anim.animatedValue as Float
                                }
                                addListener(object : AnimatorListenerAdapter() {
                                    private var wasCancelled = false
                                    override fun onAnimationCancel(animation: Animator) {
                                        wasCancelled = true
                                    }
                                    override fun onAnimationEnd(animation: Animator) {
                                        if (!wasCancelled && !triggered && isOpen) {
                                            triggered = true
                                            drawable.progress = 0f
                                            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            onRideDetailLongPress?.invoke(poi)
                                        }
                                    }
                                })
                                start()
                            }
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (!triggered) {
                                val dx = event.x - downX
                                val dy = event.y - downY
                                if (dx * dx + dy * dy > touchSlop * touchSlop) {
                                    v.parent?.requestDisallowInterceptTouchEvent(false)
                                    cancelHoldProgress(animateBack = true)
                                    return@setOnTouchListener false
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                            if (!triggered) {
                                cancelHoldProgress(animateBack = true)
                            }
                            true
                        }
                        else -> false
                    }
                }
            } else {
                bubbleContainer.foreground = null
                bubbleContainer.setOnTouchListener(null)
            }
        }
        
        mView.animate().cancel()
        mView.alpha = 0f
        mView.scaleX = 0.8f
        mView.scaleY = 0.8f
        mView.visibility = View.VISIBLE
        
        mView.post {
            mView.pivotX = mView.width / 2f
            mView.pivotY = mView.height.toFloat()
            mView.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(180)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
        }
    }

    override fun onClose() {
        cancelHoldProgress(animateBack = false)
        super.onClose()
        mView.animate().cancel()
        currentMarkerOwner?.let { onCloseCallback?.invoke(it) }
        currentMarkerOwner = null
    }

    fun closeAnimated(onEnd: (() -> Unit)? = null) {
        cancelHoldProgress(animateBack = false)
        if (!isOpen) {
            onEnd?.invoke()
            return
        }
        mView.animate().cancel()
        mView.animate()
            .alpha(0f)
            .scaleX(0.8f)
            .scaleY(0.8f)
            .setDuration(150)
            .setInterpolator(android.view.animation.AccelerateInterpolator())
            .withEndAction { 
                close() 
                onEnd?.invoke()
            }
            .start()
    }
}

private fun createClusterIcon(context: Context, count: Int, scale: Float): Drawable {
    val density = context.resources.displayMetrics.density
    val size = (36 * density * scale).toInt().coerceAtLeast(1)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#FFD54F".toColorInt() }
    val bitmap = createBitmap(size, size).applyCanvas {
        drawCircle(size / 2f, size / 2f, (size / 2f) - (2 * density * scale), paint)
        paint.style = Paint.Style.STROKE; paint.color = Color.WHITE; paint.strokeWidth = 2 * density * scale
        drawCircle(size / 2f, size / 2f, (size / 2f) - (2 * density * scale), paint)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#1E1D24".toColorInt(); textAlign = Paint.Align.CENTER; textAlign = Paint.Align.CENTER; textSize = 14 * density * scale; isFakeBoldText = true }
        drawText(count.toString(), size / 2f, (size / 2f) - (tp.descent() + tp.ascent()) / 2f, tp)
    }
    return bitmap.toDrawable(context.resources)
}

private fun createBlueDotBitmap(context: Context): Bitmap {
    val density = context.resources.displayMetrics.density
    val size = (20 * density).toInt()
    val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    // Borde blanco exterior
    paint.color = Color.WHITE
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
    
    // Punto azul interior
    paint.color = "#1A73E8".toColorInt() // Azul Google Maps
    canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - (2 * density), paint)
    
    return bitmap
}

private fun createMarkerIcon(context: Context, poi: MapPOI, scale: Float): Drawable {
    val density = context.resources.displayMetrics.density
    val size = (32 * density * scale).toInt().coerceAtLeast(1)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = when (poi.type) {
            POIType.RESTAURANT -> "#2196F3".toColorInt()
            POIType.SHOW -> "#9C27B0".toColorInt()
            POIType.SHOP -> "#FF5722".toColorInt()
            POIType.TERROR_PASSAGE -> "#FFD54F".toColorInt()
            POIType.SCARE_ZONE -> "#FF6D00".toColorInt()
            POIType.ATTRACTION -> when (poi.status) {
                RideStatus.OPERATING -> when {
                    poi.waitTime < 20 -> "#4CAF50".toColorInt()
                    poi.waitTime < 45 -> "#FFC107".toColorInt()
                    poi.waitTime < 60 -> "#FF9800".toColorInt()
                    else -> "#F44336".toColorInt()
                }
                RideStatus.DOWN, RideStatus.NOT_OPERATING -> "#8A2BE2".toColorInt()
                RideStatus.REFURBISHMENT -> "#800000".toColorInt()
                RideStatus.NO_DATA -> "#90CAF9".toColorInt()
                else -> "#757575".toColorInt()
            }
        }
    }
    val bitmap = createBitmap(size, size).applyCanvas {
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; alpha = (50 * scale).toInt() }
        drawCircle(size / 2f + (1 * density * scale), size / 2f + (1 * density * scale), size / 2f, sp)
        drawCircle(size / 2f, size / 2f, (size / 2f) - (2 * density * scale), paint)
        paint.style = Paint.Style.STROKE; paint.color = Color.WHITE; paint.strokeWidth = 2 * density * scale
        drawCircle(size / 2f, size / 2f, (size / 2f) - (2 * density * scale), paint)
        
        when (poi.type) {
            POIType.ATTRACTION -> {
                when (poi.status) {
                    RideStatus.DOWN, RideStatus.NOT_OPERATING, RideStatus.REFURBISHMENT -> {
                        val drId = if (poi.status == RideStatus.REFURBISHMENT) R.drawable.ic_wrench_map else R.drawable.ic_gears
                        context.getDrawable(drId)?.let {
                            val isz = (18 * density * scale).toInt()
                            val l = (size - isz) / 2
                            it.setBounds(l, l, l + isz, l + isz); it.draw(this)
                        }
                    }
                    RideStatus.NO_DATA -> {
                        context.getDrawable(R.drawable.ic_no_time)?.let {
                            val isz = (22 * density * scale).toInt()
                            val l = (size - isz) / 2
                            it.setBounds(l, l, l + isz, l + isz)
                            it.draw(this)
                        }
                    }
                    else -> {
                        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; textSize = 13 * density * scale; isFakeBoldText = true }
                        val txt = if (poi.status == RideStatus.OPERATING || poi.status == RideStatus.FULL) poi.waitTime.toString() else "—"
                        drawText(txt, size / 2f, (size / 2f) - (tp.descent() + tp.ascent()) / 2f, tp)
                    }
                }
            }
            POIType.RESTAURANT, POIType.SHOW -> {
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; textSize = 16 * density * scale; isFakeBoldText = true }
                val txt = if (poi.type == POIType.RESTAURANT) "🍴" else "🎭"
                drawText(txt, size / 2f, (size / 2f) - (tp.descent() + tp.ascent()) / 2f, tp)
            }
            POIType.SHOP -> {
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; textSize = 16 * density * scale; isFakeBoldText = true }
                drawText("🛍️", size / 2f, (size / 2f) - (tp.descent() + tp.ascent()) / 2f, tp)
            }
            POIType.TERROR_PASSAGE -> {
                context.getDrawable(R.drawable.icono_pasaje)?.let {
                    val isz = (20 * density * scale).toInt()
                    val l = (size - isz) / 2
                    it.setBounds(l, l, l + isz, l + isz); it.draw(this)
                } ?: run {
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textAlign = Paint.Align.CENTER; textSize = 16 * density * scale; isFakeBoldText = true }
                    drawText("👻", size / 2f, (size / 2f) - (tp.descent() + tp.ascent()) / 2f, tp)
                }
            }
            POIType.SCARE_ZONE -> {
                context.getDrawable(R.drawable.icono_sz)?.let {
                    val isz = (20 * density * scale).toInt()
                    val l = (size - isz) / 2
                    it.setBounds(l, l, l + isz, l + isz); it.draw(this)
                } ?: run {
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textAlign = Paint.Align.CENTER; textSize = 16 * density * scale; isFakeBoldText = true }
                    drawText("🧟", size / 2f, (size / 2f) - (tp.descent() + tp.ascent()) / 2f, tp)
                }
            }
        }
    }
    return bitmap.toDrawable(context.resources)
}
