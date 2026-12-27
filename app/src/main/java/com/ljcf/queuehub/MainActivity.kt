package com.ljcf.queuehub

import com.ljcf.queuehub.ui.components.ParkScheduleCalendarView
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.text.LineBreaker
import android.text.Html
import android.text.Layout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.URLSpan
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import androidx.core.text.parseAsHtml
import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.ljcf.queuehub.data.RoutingService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.*
import com.ljcf.queuehub.ui.components.AttractionDetailBottomSheet
import com.ljcf.queuehub.ui.components.RollerCoasterLoader
import com.ljcf.queuehub.ui.components.ParkStatisticsBottomSheet
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ljcf.queuehub.data.*
import com.ljcf.queuehub.ui.*
import com.ljcf.queuehub.ui.components.QueueHubSeasonalTitle
import androidx.compose.material.icons.filled.TheaterComedy
import com.ljcf.queuehub.ui.theme.Outfit
import com.ljcf.queuehub.ui.theme.QueueHubTheme
import com.ljcf.queuehub.notifications.data.*
import com.ljcf.queuehub.widget.TripCountdownWidgetUpdater
import com.ljcf.queuehub.widget.WarnerWidget
import com.ljcf.queuehub.widget.WidgetUpdateWorker
import com.ljcf.weather.ui.WeatherScreen
import com.google.firebase.database.*
import androidx.core.content.pm.PackageInfoCompat
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import java.text.SimpleDateFormat
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.IMyLocationConsumer
import java.util.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.unit.Dp
import com.ljcf.queuehub.notifications.FcmPayloadParser
import com.ljcf.queuehub.notifications.FcmPushAction
import com.ljcf.queuehub.notifications.FcmTopicManager
import com.ljcf.queuehub.notifications.NotificationHelper
import com.ljcf.queuehub.ui.components.HalloweenOverlay
import com.ljcf.queuehub.ui.components.TriggerSpookyHaptics


class MainActivity : ComponentActivity() {
    private val viewModel: WarnerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        NotificationHelper(this).createNotificationChannels()
        WidgetUpdateWorker.startImmediately(this)
        handleIntent(intent)

        RoutingService.checkAndTriggerAllParksBackgroundUpdate(applicationContext)

        // Comenta/Descomenta esta línea cuando necesites subir datos a Firebase
        // importCustomPois()

        setContent {
            val currentDensity = LocalDensity.current
            val fixedDensity = Density(density = currentDensity.density, fontScale = 1f)

            CompositionLocalProvider(LocalDensity provides fixedDensity) {
                QueueHubTheme(darkTheme = true, dynamicColor = false) {
                    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
                        ImmersiveDashboardScreen(viewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent?.getStringExtra("park_id")?.let { parkId ->
            ThemePark.entries.find { it.id == parkId }?.let { park ->
                viewModel.selectPark(park)
            }
        }
        intent?.getStringExtra("open_tab")?.let { tab ->
            viewModel.setPendingTab(tab)
        }
        intent?.getStringExtra("target_ride_name")?.let { rideName ->
            viewModel.setTargetRideName(rideName)
        }
        if (intent?.getBooleanExtra(TripCountdownWidgetUpdater.EXTRA_OPEN_COUNTDOWNS, false) == true) {
            viewModel.setPendingOpenCountdowns(true)
        }

        val fcmAction = FcmPayloadParser.fromIntent(intent)
        when (fcmAction?.action) {
            FcmPushAction.OPEN_STORE -> openPlayStoreListing()
            FcmPushAction.OPEN_URL -> {
                fcmAction.safeUrl?.let { safeUrl ->
                    try {
                        val browserIntent = Intent(Intent.ACTION_VIEW, safeUrl.toUri()).apply {
                            addCategory(Intent.CATEGORY_BROWSABLE)
                        }
                        startActivity(browserIntent)
                    } catch (_: Exception) {}
                }
            }
            else -> Unit
        }
    }

    private fun openPlayStoreListing() {
        try {
            val marketIntent = Intent(Intent.ACTION_VIEW).apply {
                data = "market://details?id=$packageName".toUri()
                setPackage("com.android.vending")
            }
            startActivity(marketIntent)
        } catch (_: Exception) {
            try {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    "https://play.google.com/store/apps/details?id=$packageName".toUri()
                )
                startActivity(webIntent)
            } catch (_: Exception) {}
        }
    }

    @Suppress("unused")
    private fun importCustomPois() {
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        val portAventuraPois = listOf(
            mapOf("id" to "pa-cantina", "name" to "La Cantina", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0909171, "longitude" to 1.1589326)),
            mapOf("id" to "pa-cocina-epi", "name" to "La Cocina de Epi", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0869769, "longitude" to 1.159791)),
            mapOf("id" to "pa-posit", "name" to "El Pòsit", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0849902, "longitude" to 1.1555844)),
            mapOf("id" to "pa-canton", "name" to "Canton", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0890154, "longitude" to 1.1609112)),
            mapOf("id" to "pa-jiangsu", "name" to "Jiangsu", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0886563, "longitude" to 1.160239)),
            mapOf("id" to "pa-cal-caramel", "name" to "Cal Caramel", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0858367, "longitude" to 1.1542153)),
            mapOf("id" to "pa-moll-vell", "name" to "El Moll Vell", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0851906, "longitude" to 1.15549)),
            mapOf("id" to "pa-king-kamehameha", "name" to "King Kamehameha", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0855147, "longitude" to 1.158097)),
            mapOf("id" to "pa-bora-bora-cafe", "name" to "Cafetería Bora Bora", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0853989, "longitude" to 1.1582706)),
            mapOf("id" to "pa-marco-polo", "name" to "Marco Polo", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0876018, "longitude" to 1.1587943)),
            mapOf("id" to "pa-altai", "name" to "Altai", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0880141, "longitude" to 1.1592997)),
            mapOf("id" to "pa-bufalo", "name" to "El Búfalo", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0876871, "longitude" to 1.1566083)),
            mapOf("id" to "pa-yoghourteria-west", "name" to "La Yoghourtería", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0881586, "longitude" to 1.1559768)),
            mapOf("id" to "pa-old-steak-house", "name" to "The Old Steak House", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0893943, "longitude" to 1.1556378)),
            mapOf("id" to "pa-hacienda", "name" to "La Hacienda", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0902153, "longitude" to 1.1577746)),
            mapOf("id" to "pa-taxco", "name" to "Taxco", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0898941, "longitude" to 1.1579415)),
            mapOf("id" to "pa-taqueria", "name" to "La Taqueria", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0897612, "longitude" to 1.1577252)),
            mapOf("id" to "pa-economato", "name" to "Economato", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0898486, "longitude" to 1.1593719)),
            mapOf("id" to "pa-raco-de-mar", "name" to "Racó de Mar", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0850359, "longitude" to 1.1551563)),
            mapOf("id" to "pa-iron-horse", "name" to "The Iron Horse", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0878668, "longitude" to 1.1556275)),
            mapOf("id" to "pa-bora-bora-rest", "name" to "Restaurante Bora Bora", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0853645, "longitude" to 1.1588436)),
            mapOf("id" to "pa-erawan", "name" to "Erawan", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0869818, "longitude" to 1.1614471)),
            mapOf("id" to "pa-jeremias-food", "name" to "Jeremias' Food", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0874334, "longitude" to 1.1568049)),
            mapOf("id" to "pa-ice-cream-shop", "name" to "Ice Cream Shop", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0888348, "longitude" to 1.1601519)),
            mapOf("id" to "pa-cactus-express", "name" to "Cactus Express", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0901817, "longitude" to 1.1589718)),
            mapOf("id" to "pa-waitan", "name" to "Waitan", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0877404, "longitude" to 1.1583652)),
            mapOf("id" to "pa-el-molino", "name" to "El Molino", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0897867, "longitude" to 1.1572661)),
            mapOf("id" to "pa-4-de-julio", "name" to "4 de Julio", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0890517, "longitude" to 1.1559967)),
            mapOf("id" to "pa-sweet-house", "name" to "Sweet House", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0896075, "longitude" to 1.1556089)),
            mapOf("id" to "pa-la-cara", "name" to "La Cara", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0894624, "longitude" to 1.1588581)),
            mapOf("id" to "pa-yoghourteria-med", "name" to "Yoghourtería", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0852345, "longitude" to 1.1568417)),
            mapOf("id" to "pa-spirello", "name" to "Spirello", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0874162, "longitude" to 1.1570004)),
            mapOf("id" to "pa-capitans-refuge", "name" to "Capitan's Refuge", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0858866, "longitude" to 1.1589836)),
            mapOf("id" to "pa-aloha", "name" to "Aloha", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0857075, "longitude" to 1.1585564)),
            mapOf("id" to "pa-cookie-monster", "name" to "Cookie Monster Corner", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0864822, "longitude" to 1.1594171)),
            mapOf("id" to "pa-cafe-saula", "name" to "Café Saula", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0848742, "longitude" to 1.1554543)),
            mapOf("id" to "pa-carte-dor", "name" to "Carte d’Or", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0848095, "longitude" to 1.1556668)),
            mapOf("id" to "pa-vinoteca", "name" to "Restaurant Vinoteca", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0847485, "longitude" to 1.1557763)),
            mapOf("id" to "pa-hot-dogs", "name" to "Hot Dogs", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0861061, "longitude" to 1.1565455)),
            mapOf("id" to "pa-cerveseria", "name" to "Cerveseria L’Estació", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.084834, "longitude" to 1.1558875)),
            mapOf("id" to "pa-la-cantonada", "name" to "La Cantonada", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.085779, "longitude" to 1.1544657)),
            mapOf("id" to "pa-dagana", "name" to "Dagana", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.088053, "longitude" to 1.1614089)),
            mapOf("id" to "pa-stunt-popcorn", "name" to "Stunt Pop Corn", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0887875, "longitude" to 1.1558746)),
            mapOf("id" to "pa-grand-canyon-drinks", "name" to "Grand Canyon Drinks", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0865316, "longitude" to 1.156733)),
            mapOf("id" to "pa-black-smith", "name" to "Black Smith", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0896655, "longitude" to 1.15639)),
            mapOf("id" to "pa-ben-jerry", "name" to "Ben & Jerry's", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0894192, "longitude" to 1.1560908)),
            mapOf("id" to "pa-sweets-treats", "name" to "Sweets & Treats", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.0884935, "longitude" to 1.1560772)),
            mapOf("id" to "pa-el-kaktus", "name" to "El Kaktus", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.08705003469466, "longitude" to 1.1568789613125907)),
            mapOf("id" to "pa-chickens-stampida", "name" to "Chickens' Stampida", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.09016014932443, "longitude" to 1.155916590012977)),
            mapOf("id" to "pa-tropical-juice", "name" to "Tropical Juice", "entityType" to "RESTAURANT", "location" to mapOf("latitude" to 41.086690600199525, "longitude" to 1.1586795993953136)),
            mapOf("id" to "pa-western-stunt", "name" to "The Western Stunt Show", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.0887548, "longitude" to 1.1552429)),
            mapOf("id" to "pa-teatre-imperial", "name" to "Gran Teatre Imperial", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.0893454, "longitude" to 1.1598078)),
            mapOf("id" to "pa-temple-magic", "name" to "Temple Màgic Jing Chou", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.0880435, "longitude" to 1.1581135)),
            mapOf("id" to "pa-makamanu", "name" to "Makamanu", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.0866669, "longitude" to 1.1575364)),
            mapOf("id" to "pa-polynesian-show", "name" to "Polynesian Show", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.0858778, "longitude" to 1.1583338)),
            mapOf("id" to "pa-saloon", "name" to "Saloon", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.0884288, "longitude" to 1.1557136)),
            mapOf("id" to "pa-teatro-aventura", "name" to "TeatroAventura", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.0869627, "longitude" to 1.1595123)),
            mapOf("id" to "pa-teatre-maya", "name" to "Gran Teatro Maya", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.0894066, "longitude" to 1.1593376)),
            mapOf("id" to "pa-gradas-lago", "name" to "Gradas para Parade y Show del lago", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.085649376514915, "longitude" to 1.154643091172697)),
            mapOf("id" to "pa-mexico-lindo", "name" to "La Cantina: Mexico Lindo", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.09061519116233, "longitude" to 1.1589260410018567)),
            mapOf("id" to "pa-escenario-generic", "name" to "Escenario", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.08602715868605, "longitude" to 1.1586978509865118)),
            mapOf("id" to "pa-bora-bora-shows", "name" to "Pareos en Bora Bora", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.085456479913596, "longitude" to 1.1587036131068547)),
            mapOf("id" to "pa-show-tio-nadal", "name" to "El tió de Nadal", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.085894466175446, "longitude" to 1.1546086319194695)),
            mapOf("id" to "pa-show-winter-china", "name" to "Winter Imperial China", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.08879612406139, "longitude" to 1.160350253812741)),
            mapOf("id" to "pa-show-locura-navidad", "name" to "¡Qué locura de Navidad!", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.088964972166735, "longitude" to 1.1562241498442831)),
            mapOf("id" to "pa-show-mexico-navidad", "name" to "México suena a Navidad", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.09026865084261, "longitude" to 1.1592580300664994)),
            mapOf("id" to "pa-show-bosque-encantado", "name" to "El Bosque Encantado", "entityType" to "SHOW", "location" to mapOf("latitude" to 41.09034508295342, "longitude" to 1.158694262421134))
        )

        db.collection("custom_park_pois").document("portaventura").set(mapOf("pois" to portAventuraPois))
            .addOnSuccessListener { android.util.Log.d("IMPORTADOR", "¡Éxito! Puntos de PortAventura subidos a Firebase.") }
            .addOnFailureListener { e -> android.util.Log.e("IMPORTADOR", "Error al subir PortAventura: ${e.message}") }
    }

}

@Composable
fun ImmersiveDashboardScreen(viewModel: WarnerViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedPark by viewModel.selectedPark.collectAsState()
    val isHsnActive by viewModel.isHsnActive.collectAsState()
    val isHsnVisible by viewModel.isHsnVisible.collectAsState()
    val activeNotificationsCount by viewModel.activeNotificationsCount.collectAsState()
    val activeParkAlerts by viewModel.activeParkAlerts.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val prefs = remember { context.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE) }
    var isLocationEnabled by remember { mutableStateOf(prefs.getBoolean("location_usage_enabled", false)) }
    var isDeviceGpsEnabled by remember { mutableStateOf(isDeviceLocationEnabled(context)) }
    var tempUnit by remember { mutableStateOf(prefs.getString("temp_unit", "C") ?: "C") }
    var distUnit by remember { mutableStateOf(prefs.getString("dist_unit", "KM") ?: "KM") }
    var isNotifEnabled by remember { mutableStateOf(prefs.getBoolean("global_notifications_enabled", true)) }
    var isAnnouncementsEnabled by remember { mutableStateOf(FcmTopicManager.isAnnouncementsEnabled(context)) }
    var showLocationOnboarding by remember { mutableStateOf(false) }
    var sortParksByDistance by remember { mutableStateOf(false) }
    var pendingSortParksByDistance by remember { mutableStateOf(false) }
    var showNotificationOnboarding by remember { mutableStateOf(false) }
    var whatsNewChecked by remember { mutableStateOf(false) }
    var pendingNotificationPermissionTarget by remember { mutableStateOf<String?>(null) }
    
    var userLocation by remember { mutableStateOf<GeoPoint?>(null) }
    val locationProvider = remember { GpsMyLocationProvider(context) }

    fun seedAndRequestLocationIfNeeded() {
        isDeviceGpsEnabled = isDeviceLocationEnabled(context)
        if (!hasLocationPermission(context)) return
        if (userLocation == null) {
            userLocation = getBestLastKnownLocation(context)
        }
        if (userLocation == null && isDeviceGpsEnabled) {
            requestImmediateLocation(context) { loc ->
                userLocation = loc
            }
        }
    }

    DisposableEffect(isLocationEnabled, lifecycleOwner) {
        val listener = IMyLocationConsumer { location, _ ->
            if (location != null && (location.latitude != 0.0 || location.longitude != 0.0)) {
                userLocation = GeoPoint(location.latitude, location.longitude)
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshData(isSilent = true)
                FcmTopicManager.syncSubscriptions(context)
                isDeviceGpsEnabled = isDeviceLocationEnabled(context)
                
                val userPref = prefs.getBoolean("location_usage_enabled", false)
                val hasPerm = hasLocationPermission(context)
                
                if (userPref && hasPerm) {
                    isLocationEnabled = true
                    seedAndRequestLocationIfNeeded()
                    try {
                        locationProvider.startLocationProvider(listener)
                    } catch (_: Exception) {}
                } else if (!hasPerm) {
                    isLocationEnabled = false
                    userLocation = null
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                try {
                    locationProvider.stopLocationProvider()
                } catch (_: Exception) {}
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        if (isLocationEnabled && hasLocationPermission(context)) {
            seedAndRequestLocationIfNeeded()
            try {
                locationProvider.startLocationProvider(listener)
            } catch (_: Exception) {}
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                locationProvider.stopLocationProvider()
            } catch (_: Exception) {}
        }
    }

    val pendingTab by viewModel.pendingTab.collectAsState()
    val targetRideName by viewModel.targetRideName.collectAsState()

    var selectedInfoTab by remember { mutableStateOf<String?>(null) }
    var utilitySheetTab by remember { mutableStateOf<String?>(null) }
    var activeInfoTabForDisplay by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingTab) {
        if (pendingTab != null) {
            selectedInfoTab = pendingTab
            viewModel.setPendingTab(null)
        }
    }

    val isInPark = remember(userLocation, selectedPark, isLocationEnabled, isDeviceGpsEnabled, utilitySheetTab) {
        if (isLocationEnabled && hasLocationPermission(context) && isDeviceLocationEnabled(context) && userLocation != null) {
            val parkPos = GeoPoint(selectedPark.lat, selectedPark.lon)
            userLocation!!.distanceToAsDouble(parkPos) <= IN_PARK_RADIUS_METERS
        } else {
            false
        }
    }
    
    if (selectedInfoTab == "map") {
        activeInfoTabForDisplay = selectedInfoTab
    } else if (selectedInfoTab == null) {
        activeInfoTabForDisplay = null
    }

    LaunchedEffect(selectedInfoTab) {
        if (selectedInfoTab == "map") {
            val hasPerm = hasLocationPermission(context)
            val prefSet = prefs.contains("location_usage_enabled")
            val prefEnabled = prefs.getBoolean("location_usage_enabled", false)
            
            if (!prefSet || (prefEnabled && !hasPerm)) {
                showLocationOnboarding = true
            }
        }
    }



    var currentLang by remember { mutableStateOf(AppLanguage.getSelectedLanguage(context)) }
    var animatingLang by remember { mutableStateOf<AppLanguage?>(null) }
    var showParkSheet by remember { mutableStateOf(false) }
    var showStatisticsSheet by remember { mutableStateOf(false) }
    var selectedRideForDetail by remember { mutableStateOf<Ride?>(null) }
    var alertToEditFromDetail by remember { mutableStateOf<AlertEntity?>(null) }
    val coroutineScope = rememberCoroutineScope()
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    val whatsNewScrollState = rememberScrollState()
    var showUpdateDialog by remember { mutableStateOf(false) }
    var latestVersionName by remember { mutableStateOf("") }
    var selectedMonthStr by remember { mutableStateOf("") }
    var isCalendarInfoVisible by remember { mutableStateOf(false) }
    var isMapFullscreen by rememberSaveable { mutableStateOf(false) }
    var showNotificationSettings by remember { mutableStateOf(false) }
    var showShowsDialog by remember { mutableStateOf(false) }
    var showCountdownSheet by remember { mutableStateOf(false) }
    val tripCountdowns by viewModel.tripCountdowns.collectAsState()
    val pendingOpenCountdowns by viewModel.pendingOpenCountdowns.collectAsState()
    LaunchedEffect(pendingOpenCountdowns) {
        if (pendingOpenCountdowns) {
            showCountdownSheet = true
            viewModel.setPendingOpenCountdowns(false)
        }
    }
    var showWeatherDetails by remember { mutableStateOf(false) }
    var showSpookyAnimation by remember { mutableStateOf(false) }
    var initialTutorialTypeForSheet by remember { mutableStateOf<TutorialType?>(null) }
    var isTutorialStepActive by remember { mutableStateOf(false) }

    LaunchedEffect(isMapFullscreen) {
        val activity = context as? android.app.Activity
        activity?.requestedOrientation = if (isMapFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.any { it }
        if (granted) {
            isLocationEnabled = true
            prefs.edit { putBoolean("location_usage_enabled", true) }
            seedAndRequestLocationIfNeeded()
        } else {
            isLocationEnabled = false
            prefs.edit { putBoolean("location_usage_enabled", false) }
            Toast.makeText(context, "Permiso de ubicación denegado", Toast.LENGTH_SHORT).show()
        }
    }
    var remoteBanners by remember { mutableStateOf<List<RemoteBanner>>(emptyList()) }

    LaunchedEffect(Unit) {
        val dbUrl = "https://proyecto-queue-hub-default-rtdb.europe-west1.firebasedatabase.app"
        val bannerRef = FirebaseDatabase.getInstance(dbUrl).getReference("config/banner")
        while(true) {
            bannerRef.get().addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    val banners = mutableListOf<RemoteBanner>()
                    
                    // 1. Buscar módulos (alerta_01, alerta_02...)
                    snapshot.children.forEach { child ->
                        if (child.children.any { it.key?.startsWith("message_") == true }) {
                            banners.add(mapSnapshotToBanner(child))
                        }
                    }
                    
                    // 2. Compatibilidad: raíz (formato antiguo)
                    if (snapshot.children.any { it.key?.startsWith("message_") == true }) {
                        val rootId = snapshot.child("id").getValue(String::class.java) ?: "root"
                        if (banners.none { it.id == rootId }) {
                            banners.add(mapSnapshotToBanner(snapshot))
                        }
                    }
                    
                    remoteBanners = banners
                } else {
                    remoteBanners = emptyList()
                }
            }
            delay(60.seconds)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val target = pendingNotificationPermissionTarget
        pendingNotificationPermissionTarget = null

        if (isGranted) {
            when (target) {
                "onboarding" -> {
                    FcmTopicManager.onInitialPermissionGranted(context)
                    isNotifEnabled = true
                    isAnnouncementsEnabled = true
                }
                "announcements_toggle" -> {
                    isAnnouncementsEnabled = true
                    FcmTopicManager.setAnnouncementsEnabled(context, true)
                }
                "alerts_toggle" -> {
                    isNotifEnabled = true
                    prefs.edit { putBoolean("global_notifications_enabled", true) }
                    FcmTopicManager.syncSubscriptions(context)
                }
                else -> {
                    // Flujo desde el botón de campana de alertas de atracciones
                    if (!FcmTopicManager.hasPromptedForPermission(context)) {
                        FcmTopicManager.onInitialPermissionGranted(context)
                        isNotifEnabled = true
                        isAnnouncementsEnabled = true
                    } else {
                        FcmTopicManager.syncSubscriptions(context)
                    }
                    showNotificationSettings = true
                }
            }
        } else {
            when (target) {
                "onboarding" -> {
                    FcmTopicManager.onInitialPermissionDeclined(context)
                    isAnnouncementsEnabled = false
                }
                "announcements_toggle" -> {
                    isAnnouncementsEnabled = false
                    FcmTopicManager.setAnnouncementsEnabled(context, false)
                    val activity = context as? android.app.Activity
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        activity != null &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
                    ) {
                        openAppNotificationSettings(context)
                    }
                }
                "alerts_toggle" -> {
                    isNotifEnabled = false
                    prefs.edit { putBoolean("global_notifications_enabled", false) }
                    val activity = context as? android.app.Activity
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        activity != null &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
                    ) {
                        openAppNotificationSettings(context)
                    }
                }
                else -> Unit
            }
            Toast.makeText(context, "Permiso de notificaciones denegado", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        try {
            val currentVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName
            val prefs = context.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
            val initialSeen = prefs.getBoolean("initial_tutorial_seen", false)
            val lastSeenVersion = prefs.getString("last_seen_version", "")
            if ((!initialSeen || lastSeenVersion != currentVersion) && !currentVersion.isNullOrEmpty()) {
                showWhatsNewDialog = true
            }
        } catch (_: Exception) {}
        whatsNewChecked = true
        
        try {
            val dbUrl = "https://proyecto-queue-hub-default-rtdb.europe-west1.firebasedatabase.app"
            val database = FirebaseDatabase.getInstance(dbUrl).getReference("config")
            database.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val remoteVersionCode = snapshot.child("latest_version_code").getValue(Long::class.java) ?: 0L
                    val remoteVersionName = snapshot.child("latest_version_name").getValue(String::class.java) ?: ""
                    val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                    val currentVersionCode = PackageInfoCompat.getLongVersionCode(pInfo)
                    if (remoteVersionCode > currentVersionCode) {
                        latestVersionName = remoteVersionName
                        showUpdateDialog = true
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        } catch (_: Exception) {}
    }

    LaunchedEffect(whatsNewChecked, showWhatsNewDialog, showUpdateDialog) {
        if (!whatsNewChecked || showWhatsNewDialog || showUpdateDialog) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                if (!FcmTopicManager.hasPromptedForPermission(context)) {
                    FcmTopicManager.markPermissionPrompted(context)
                }
                FcmTopicManager.syncSubscriptions(context)
            } else if (!FcmTopicManager.hasPromptedForPermission(context)) {
                showNotificationOnboarding = true
            }
        } else {
            if (!FcmTopicManager.hasPromptedForPermission(context)) {
                FcmTopicManager.markPermissionPrompted(context)
            }
            FcmTopicManager.syncSubscriptions(context)
        }
    }

    var currentTime by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while(true) {
            delay(30.seconds)
            currentTime = Date()
        }
    }

    val backgroundBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF2D1640), Color(0xFF1C1B1F), Color(0xFF0D1B2A))
    )

    Box(modifier = Modifier.fillMaxSize().background(backgroundBrush)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.15f)))

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = { Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars)) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .fillMaxWidth(0.97f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Box(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.CenterStart) {
                    QueueHubSeasonalTitle(
                        currentDate = currentTime,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    val isTopRefreshing = (uiState as? WarnerUiState.Success)?.let { it.isRefreshing || it.isParkingRefreshing } ?: false
                    
                    if (isTopRefreshing) {
                        Box(
                            modifier = Modifier
                                .size(0.dp)
                                .alpha(0f)
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Text(
                                text = TranslationProvider.translate("ACTUALIZANDO_DATOS", currentLang),
                                modifier = Modifier.clearAndSetSemantics { }
                            )
                        }
                    }
                    
                    val topRotationAngle by rememberInfiniteTransition().animateFloat(
                        0f, 360f,
                        infiniteRepeatable(tween(1200, easing = LinearEasing)),
                        label = "topRefreshAngle"
                    ).takeIf { isTopRefreshing } ?: remember { mutableFloatStateOf(0f) }

                    val topRefreshBg = if (isTopRefreshing) Color(0xFFFFD54F).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f)
                    val topRefreshBorder = if (isTopRefreshing) Color(0xFFFFD54F).copy(alpha = 0.60f) else Color.White.copy(alpha = 0.05f)

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(48.dp) // Minimum touch target size
                            .semantics { contentDescription = "Actualizar datos" }
                            .clickable(onClickLabel = TranslationProvider.translate("WIDGET_RECARGAR", currentLang)) { viewModel.refreshData() },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .shadow(4.dp, RoundedCornerShape(12.dp))
                                .background(topRefreshBg, RoundedCornerShape(12.dp))
                                .border(1.dp, topRefreshBorder, RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = topRotationAngle }
                            )
                        }
                    }
                }

                remoteBanners.forEach { banner ->
                    key(banner.id) {
                        val isParkMatch = banner.parkId.isEmpty() || banner.parkId.split(",").map { it.trim().lowercase() }.contains(selectedPark.id.lowercase())

                        AnimatedVisibility(
                            visible = banner.active && isParkMatch,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            val message = when(currentLang) {
                                AppLanguage.ES -> banner.messageEs
                                AppLanguage.EN -> banner.messageEn
                                AppLanguage.FR -> banner.messageFr
                                AppLanguage.DE -> banner.messageDe
                                AppLanguage.IT -> banner.messageIt
                                AppLanguage.PT -> banner.messagePt.ifEmpty { banner.messageEn.ifEmpty { banner.messageEs } }
                                AppLanguage.NL -> banner.messageNl.ifEmpty { banner.messageEn.ifEmpty { banner.messageEs } }
                            }

                            if (message.isNotEmpty()) {
                                val bannerStyle = when(banner.type) {
                                    "error" -> Triple(Color(0xFFFF5252).copy(alpha = 0.15f), Color(0xFFFF5252), "🚫")
                                    "warning" -> Triple(Color(0xFFFFD54F).copy(alpha = 0.15f), Color(0xFFFFD54F), "⚠️")
                                    else -> Triple(Color(0xFF64B5F6).copy(alpha = 0.15f), Color(0xFF64B5F6), "ℹ️")
                                }
                                val bgColor = bannerStyle.first
                                val borderColor = bannerStyle.second
                                val icon = bannerStyle.third

                                Surface(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    color = bgColor,
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.3f))
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = icon, fontSize = 14.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = message, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                val locale = LocalConfiguration.current.locales[0]

                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when (val state = uiState) {
                        is WarnerUiState.Loading -> {
                            Card(
                                modifier = Modifier.fillMaxWidth().shadow(32.dp, RoundedCornerShape(24.dp)),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF131524)),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.2f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    RollerCoasterLoader(
                                        modifier = Modifier.width(120.dp).height(60.dp),
                                        color = Color(0xFFFFD54F)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = TranslationProvider.translate("ACTUALIZANDO_DATOS", currentLang),
                                        color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp
                                    )
                                }
                            }
                        }
                        is WarnerUiState.Success -> {
                            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                                InteractiveWidgetMockupCard(
                                    modifier = Modifier.weight(1f),
                                    park = selectedPark,
                                    isHsnActive = isHsnActive,
                                    isHsnVisible = isHsnVisible,
                                    lastUpdated = state.lastUpdated,
                                    rides = state.rides,
                                    isRefreshing = state.isRefreshing,
                                    isParkOpen = state.isParkOpen,
                                    temp = state.temp,
                                    weatherCode = state.weatherCode,
                                    crowdLevel = state.crowdLevel,
                                    currentLang = currentLang,
                                    activeNotificationsCount = activeNotificationsCount,
                                    isNotificationSettingsOpen = showNotificationSettings,
                                    parkingWaitTime = state.parkingWaitTime,
                                    parkingWaitLastUpdate = state.parkingWaitLastUpdate,
                                    parkingWaitRoutes = state.parkingWaitRoutes,
                                    isParkingRefreshing = state.isParkingRefreshing,
                                    onRefresh = { viewModel.refreshData() },
                                    onTrafficRefresh = { viewModel.refreshParkingTraffic() },
                                    onHsnToggle = { 
                                        viewModel.toggleHsnMode() 
                                        if (!isHsnActive) {
                                            coroutineScope.launch {
                                                delay(800.milliseconds) // Retardo para dejar que termine el giro del logo y el re-layout
                                                showSpookyAnimation = true
                                            }
                                        }
                                    },
                                    onNotificationsClick = { 
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                                                showNotificationSettings = true
                                            } else {
                                                pendingNotificationPermissionTarget = "bell_icon"
                                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        } else {
                                            showNotificationSettings = true
                                        }
                                    },
                                    onWeatherClick = { showWeatherDetails = true },
                                    onStatisticsClick = { showStatisticsSheet = true },
                                    onRideDetailOpen = { ride -> selectedRideForDetail = ride },
                                    tempUnit = tempUnit,
                                    userLocation = userLocation,
                                    isInPark = isInPark,
                                    mapAttractions = state.mapAttractions,
                                    distUnit = distUnit
                                )
                            }
                        }
                        is WarnerUiState.Error -> {
                            Card(
                                modifier = Modifier.fillMaxWidth().shadow(32.dp, RoundedCornerShape(24.dp)),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF131524)),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.2f))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(text = "⚠️", fontSize = 36.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Text(text = "Error de conexión", fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F), fontSize = 18.sp, modifier = Modifier.padding(bottom = 6.dp))
                                    Text(text = state.message, color = Color(0xFFFF5252), textAlign = TextAlign.Center, fontSize = 13.sp, modifier = Modifier.padding(bottom = 16.dp))
                                    Button(onClick = { viewModel.refreshData() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F), contentColor = Color.Black), shape = RoundedCornerShape(12.dp)) {
                                        Text(text = "Reintentar", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    LanguageTransitionOverlay(
                        targetLang = animatingLang,
                        onTransitionHalfway = {
                            animatingLang?.let { lang ->
                                AppLanguage.saveSelectedLanguage(context, lang)
                                FcmTopicManager.onLanguageChanged(context, lang)
                                currentLang = lang
                                coroutineScope.launch { try { WarnerWidget.refreshData(context) } catch (_: Exception) {} }
                                TripCountdownWidgetUpdater.refreshAllAsync(context)
                            }
                        },
                        onTransitionFinished = { animatingLang = null }
                    )
                }

                val scheduleInfo = remember(uiState, currentTime, currentLang, isHsnActive, locale, selectedPark) {
                    if (uiState is WarnerUiState.Success) {
                        val state = uiState as WarnerUiState.Success
                        val sdf = SimpleDateFormat("yyyy-MM-dd", locale)
                        sdf.timeZone = TimeZone.getTimeZone(selectedPark.timeZone)
                        val todayDateStr = sdf.format(Date())

                        val activeSchedule = state.parkSchedule.find { day ->
                            if (day.type == "CLOSED") false
                            else {
                                val reg = isTimeWithinHelper(currentTime, day.openingTime, day.closingTime)
                                val ext = day.hasExtended && isTimeWithinHelper(currentTime, day.extendedOpeningTime, day.extendedClosingTime)
                                val spec = day.hasSpecial && isTimeWithinHelper(currentTime, day.specialOpeningTime, day.specialClosingTime)
                                reg || ext || spec
                            }
                        }
                        val todaySchedule = activeSchedule ?: state.parkSchedule.find { it.date == todayDateStr }

                        val text = if (todaySchedule != null) {
                            if (todaySchedule.type == "CLOSED") TranslationProvider.translate("HORARIO_CERRADO", currentLang)
                            else {
                                val regHours = formatHourRangeHelper(todaySchedule.openingTime, todaySchedule.closingTime, locale, selectedPark.timeZone, if (isHsnActive) todaySchedule.specialOpeningTime else null)
                                val isBeforeRegularStart = todaySchedule.openingTime?.let { isTimeBeforeStartHelper(currentTime, it) } ?: true
                                val isAfterRegularEnd = todaySchedule.closingTime?.let { !isTimeBeforeEndHelper(currentTime, it) } ?: false
                                
                                val isStillEMT = todaySchedule.hasExtended && isTimeBeforeEndHelper(currentTime, todaySchedule.extendedClosingTime) && isBeforeRegularStart
                                val isSpecialEvent = todaySchedule.hasSpecial && isTimeWithinHelper(currentTime, todaySchedule.specialOpeningTime, todaySchedule.specialClosingTime) && isAfterRegularEnd

                                if (isStillEMT) {
                                    val extHours = formatHourRangeHelper(todaySchedule.extendedOpeningTime, todaySchedule.extendedClosingTime, locale, selectedPark.timeZone)
                                    val labelEMT = when (selectedPark) {
                                        ThemePark.EUROPA_PARK -> "Early Entry"
                                        ThemePark.UNIVERSAL_HOLLYWOOD -> "Early Access"
                                        ThemePark.UNIVERSAL_EPIC_UNIVERSE -> "Early Park Admission"
                                        ThemePark.UNIVERSAL_ISLANDS_ADVENTURE -> "Early Park Admission"
                                        ThemePark.DMK -> "Early Entry"
                                        ThemePark.EPCOT -> "Early Entry"
                                        ThemePark.ANIMAL_KINGDOM -> "Early Entry"
                                        ThemePark.CANADA_WONDERLAND -> "Halloween Haunt"
                                        else -> "Extra Magic Time"
                                    }
                                    "${TranslationProvider.translate("HORARIO_HOY_PREFIX", currentLang)}$extHours ($labelEMT)"
                                } else if (isSpecialEvent) {
                                    val specHours = formatHourRangeHelper(todaySchedule.specialOpeningTime, todaySchedule.specialClosingTime, locale, selectedPark.timeZone)
                                    val labelSpec = when (selectedPark) {
                                        ThemePark.EPCOT -> "Special Ticketed Event"
                                        ThemePark.WARNER -> "HSN Halloween Scary Nights"
                                        ThemePark.CANADA_WONDERLAND -> "Halloween Haunt"
                                        else -> "Special Event"
                                    }
                                    "${TranslationProvider.translate("HORARIO_HOY_PREFIX", currentLang)}$specHours ($labelSpec)"
                                } else "${TranslationProvider.translate("HORARIO_HOY_PREFIX", currentLang)}$regHours"
                            }
                        } else {
                            if (state.isParkOpen) "${TranslationProvider.translate("HORARIO_HOY_PREFIX", currentLang)}${TranslationProvider.translate("CONSULTAR_CALENDARIO", currentLang)}" else TranslationProvider.translate("HORARIO_HOY_CLOSED", currentLang)
                        }

                        val isClosed = (todaySchedule?.type == "CLOSED" || !state.isParkOpen)
                        Pair(text, isClosed)
                    } else Pair(null, false)
                }
                val scheduleText = scheduleInfo.first
                val isScheduleClosed = scheduleInfo.second

                BottomUtilityNavigation(
                    currentLang = currentLang,
                    scheduleText = scheduleText,
                    isParkOpen = (uiState as? WarnerUiState.Success)?.isParkOpen ?: true,
                    isScheduleClosed = isScheduleClosed,
                    activeTab = if (showCountdownSheet) "countdown" else if (showShowsDialog) "shows" else if (activeInfoTabForDisplay == "map" || selectedInfoTab == "map") "map" else utilitySheetTab,
                    isParkSheetOpen = showParkSheet,
                    onScheduleClick = if (uiState is WarnerUiState.Success) {
                        {
                            val state = uiState as WarnerUiState.Success
                            val months = state.parkSchedule.map { it.date.substring(0, 7) }.distinct().sorted()
                            val todayStr = SimpleDateFormat("yyyy-MM", locale).format(Date())
                            selectedMonthStr = if (months.contains(todayStr)) todayStr else (months.firstOrNull() ?: "")
                            utilitySheetTab = "schedule"
                        }
                    } else null,
                    onParkSelectionClick = {
                        sortParksByDistance = false
                        pendingSortParksByDistance = false
                        isDeviceGpsEnabled = isDeviceLocationEnabled(context)
                        showParkSheet = true
                    },
                    onMapClick = { selectedInfoTab = "map" },
                    onAccessibilityClick = { utilitySheetTab = "accessibility" },
                    onShowsClick = { showShowsDialog = true },
                    onCountdownClick = { showCountdownSheet = true },
                    onContactClick = { utilitySheetTab = "contact" },
                    onHowToClick = { utilitySheetTab = "howto" },
                    onSmartWatchClick = { utilitySheetTab = "smartwatch" },
                    onCodeClick = { utilitySheetTab = "code" },
                    onLanguageClick = { utilitySheetTab = "language" },
                    onTutorialsClick = { initialTutorialTypeForSheet = null; utilitySheetTab = "tutorials" }
                )
            }
        }

        NotificationSettingsDialog(
            show = showNotificationSettings,
            onDismissRequest = { showNotificationSettings = false },
            park = selectedPark,
            rides = if (uiState is WarnerUiState.Success) (uiState as WarnerUiState.Success).rides else emptyList(),
            activeAlerts = activeParkAlerts,
            currentLang = currentLang,
            onAddAlert = { viewModel.addRideAlert(it) },
            onDeleteAlert = { viewModel.deleteRideAlert(it) },
            onClearParkAlerts = { viewModel.clearParkAlerts(it) }
        )

        ShowsDialog(
            show = showShowsDialog,
            onDismissRequest = { showShowsDialog = false },
            park = selectedPark,
            shows = if (uiState is WarnerUiState.Success) (uiState as WarnerUiState.Success).shows else emptyList(),
            currentLang = currentLang
        )

        TripCountdownSheet(
            show = showCountdownSheet,
            onDismissRequest = { showCountdownSheet = false },
            events = tripCountdowns,
            defaultPark = selectedPark,
            currentLang = currentLang,
            onAddEvent = { viewModel.addTripCountdown(it) },
            onUpdateEvent = { viewModel.updateTripCountdown(it) },
            onDeleteEvent = { viewModel.deleteTripCountdown(it) }
        )

        AnimatedVisibility(visible = showUpdateDialog, enter = fadeIn(), exit = fadeOut()) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.75f)).clickable {}, contentAlignment = Alignment.Center) {
                Card(
                    modifier = Modifier.fillMaxWidth(0.85f).shadow(32.dp, RoundedCornerShape(28.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131524)),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = TranslationProvider.translate("UPDATE_AVAILABLE_TITLE", currentLang), color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 19.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(20.dp))
                        Box(modifier = Modifier.size(90.dp).padding(8.dp), contentAlignment = Alignment.Center) {
                            Image(painter = painterResource(id = R.drawable.logogps), contentDescription = null, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = TranslationProvider.translate("UPDATE_AVAILABLE_MSG", currentLang), color = Color(0xFFE6E1E5), fontSize = 14.sp, textAlign = TextAlign.Center)
                        Text(text = "${TranslationProvider.translate("NEW_VERSION_LABEL", currentLang)}v.$latestVersionName", color = Color(0xFFFFD54F), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    data = "market://details?id=${context.packageName}".toUri()
                                    setPackage("com.android.vending")
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW).apply { data = "https://play.google.com/store/apps/details?id=${context.packageName}".toUri() }
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F), contentColor = Color.Black), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text(text = TranslationProvider.translate("GO_TO_PLAY_STORE", currentLang), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { showUpdateDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f), contentColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text(text = TranslationProvider.translate("ENTENDIDO", currentLang), fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // Control de la barra de estado según el modo de pantalla completa
        androidx.compose.ui.platform.LocalView.current.let { view ->
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                val isLightStatusBars = isMapFullscreen && activeInfoTabForDisplay == "map"
                androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = isLightStatusBars
            }
        }

        if (selectedInfoTab == "map") {
            @OptIn(ExperimentalMaterial3Api::class)
            val sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
            val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
            val scope = rememberCoroutineScope()

            val expansionProgress by animateFloatAsState(
                targetValue = if (isMapFullscreen) 1f else 0f,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "expansionProgress"
            )

            val animatedCornerRadius = 28.dp * (1f - expansionProgress)
            val animatedPadding = 16.dp * (1f - expansionProgress)
            val animatedHeight = if (isMapFullscreen) screenHeight else screenHeight * 0.95f

            val cardBgColor by animateColorAsState(
                targetValue = if (isMapFullscreen) Color.Black else Color(0xFF131524),
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "cardColor"
            )

            @OptIn(ExperimentalMaterial3Api::class)
            ModalBottomSheet(
                onDismissRequest = { 
                    selectedInfoTab = null
                    isMapFullscreen = false
                },
                sheetState = sheetState,
                sheetMaxWidth = if (isMapFullscreen) Dp.Unspecified else BottomSheetDefaults.SheetMaxWidth,
                containerColor = Color.Transparent,
                scrimColor = Color.Black.copy(alpha = if (isMapFullscreen) 0f else 0.6f),
                dragHandle = null,
                contentWindowInsets = { if (isMapFullscreen) WindowInsets(0) else BottomSheetDefaults.modalWindowInsets },
                properties = ModalBottomSheetProperties(shouldDismissOnBackPress = true, shouldDismissOnClickOutside = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isMapFullscreen) Modifier.fillMaxSize() else Modifier.heightIn(max = animatedHeight))
                        .padding(top = if (isMapFullscreen) 0.dp else 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isMapFullscreen) Modifier.fillMaxSize() else Modifier.heightIn(max = animatedHeight))
                            .clip(RoundedCornerShape(topStart = animatedCornerRadius, topEnd = animatedCornerRadius))
                            .background(cardBgColor),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Tirador personalizado (desaparece en fullscreen)
                        AnimatedVisibility(
                            visible = !isMapFullscreen,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 32.dp, height = 4.dp)
                                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = animatedPadding, vertical = animatedPadding),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Header / Título (desaparece en fullscreen)
                            AnimatedVisibility(
                                visible = !isMapFullscreen,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = TranslationProvider.translate("MAP_TITLE", currentLang),
                                    color = Color(0xFFFFD54F),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                    textAlign = TextAlign.Center
                                )
                            }

                            val mapAttractions = (uiState as? WarnerUiState.Success)?.mapAttractions ?: emptyList()
                            val mapSavedState by viewModel.mapSavedState.collectAsState()

                            val innerMapCornerRadius = 16.dp * (1f - expansionProgress)
                            val mapBorderAlpha = 0.1f * (1f - expansionProgress)

                            Box(modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(innerMapCornerRadius))
                                .border(1.dp, Color.White.copy(alpha = mapBorderAlpha), RoundedCornerShape(innerMapCornerRadius))
                            ) {
                                ParkMapContent(
                                    park = selectedPark,
                                    attractions = mapAttractions,
                                    savedState = mapSavedState,
                                    onStateChanged = { viewModel.updateMapSavedState(it) },
                                    currentLang = currentLang,
                                    isFullscreen = isMapFullscreen,
                                    onFullscreenToggle = { isMapFullscreen = !isMapFullscreen },
                                    isLocationEnabled = isLocationEnabled,
                                    distUnit = distUnit,
                                    isHsnActive = isHsnActive,
                                    targetRideName = targetRideName,
                                    onTargetRideConsumed = { viewModel.setTargetRideName(null) },
                                    onOpenRideDetail = { rideName ->
                                        val successState = uiState as? WarnerUiState.Success
                                        val rides = successState?.rides.orEmpty()
                                        val targetKey = normalizeRideKey(rideName)
                                        val targetSimple = simplifyRideName(rideName, selectedPark)
                                        val resolved = rides.find { it.name.equals(rideName, ignoreCase = true) }
                                            ?: rides.find { simplifyRideName(it.name, selectedPark).equals(targetSimple, ignoreCase = true) }
                                            ?: rides.find { normalizeRideKey(it.name) == targetKey }
                                            ?: run {
                                                val poi = mapAttractions.find { it.name.equals(rideName, ignoreCase = true) }
                                                Ride(
                                                    id = poi?.id?.hashCode() ?: rideName.hashCode(),
                                                    name = poi?.name ?: rideName,
                                                    isOpen = poi?.status == RideStatus.OPERATING,
                                                    waitTime = poi?.waitTime ?: 0,
                                                    status = poi?.status ?: RideStatus.NO_DATA
                                                )
                                            }
                                        selectedRideForDetail = resolved
                                    },
                                )
                            }
                        }
                    }

                    // Botón flotante circular de cerrar (X) (desaparece en fullscreen)
                    if (!isMapFullscreen) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-16).dp, y = (-14).dp)
                                .size(28.dp)
                                .shadow(4.dp, CircleShape)
                                .background(Color(0xFF131524), CircleShape)
                                .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                                .clickable {
                                    scope.launch {
                                        sheetState.hide()
                                        selectedInfoTab = null
                                        isMapFullscreen = false
                                    }
                                },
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
        }

        if (utilitySheetTab != null) {
            UtilityBottomSheet(
                onDismissRequest = { 
                    utilitySheetTab = null
                    isCalendarInfoVisible = false
                },
                tab = utilitySheetTab!!,
                currentLang = currentLang,
                selectedPark = selectedPark,
                uiState = uiState,
                isNotifEnabled = isNotifEnabled,
                onNotifEnabledChange = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        pendingNotificationPermissionTarget = "alerts_toggle"
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        isNotifEnabled = enabled
                        prefs.edit { putBoolean("global_notifications_enabled", enabled) }
                    }
                },
                isAnnouncementsEnabled = isAnnouncementsEnabled,
                onAnnouncementsEnabledChange = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        pendingNotificationPermissionTarget = "announcements_toggle"
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        isAnnouncementsEnabled = enabled
                        FcmTopicManager.setAnnouncementsEnabled(context, enabled)
                    }
                },
                isLocationEnabled = isLocationEnabled,
                onLocationRequest = {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onLocationDisable = {
                    isLocationEnabled = false
                    prefs.edit { putBoolean("location_usage_enabled", false) }
                },
                tempUnit = tempUnit,
                onTempUnitChange = {
                    tempUnit = it
                    prefs.edit { putString("temp_unit", it) }
                },
                distUnit = distUnit,
                onDistUnitChange = {
                    distUnit = it
                    prefs.edit { putString("dist_unit", it) }
                },
                selectedMonthStr = selectedMonthStr,
                onMonthChange = { selectedMonthStr = it },
                isHsnActive = isHsnActive,
                onInfoVisibilityChange = { isCalendarInfoVisible = it },
                onLanguageSelect = { lang -> animatingLang = lang },
                initialTutorialType = initialTutorialTypeForSheet,
                isTutorialStepActive = isTutorialStepActive,
                onTutorialStepActiveChange = { isTutorialStepActive = it },
                userLocation = userLocation,
                viewModel = viewModel
            )
        }

        NotificationOnboardingDialog(
            show = showNotificationOnboarding,
            currentLang = currentLang,
            onEnableClick = {
                showNotificationOnboarding = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pendingNotificationPermissionTarget = "onboarding"
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    FcmTopicManager.onInitialPermissionGranted(context)
                    isNotifEnabled = true
                    isAnnouncementsEnabled = true
                }
            },
            onDismissRequest = {
                showNotificationOnboarding = false
                FcmTopicManager.onInitialPermissionDeclined(context)
                isAnnouncementsEnabled = false
            }
        )

        if (showParkSheet) {
            ParkSelectionBottomSheet(
                onDismissRequest = {
                    sortParksByDistance = false
                    pendingSortParksByDistance = false
                    showParkSheet = false
                },
                onParkSelected = {
                    viewModel.selectPark(it)
                    sortParksByDistance = false
                    pendingSortParksByDistance = false
                    showParkSheet = false
                },
                currentLang = currentLang,
                selectedPark = selectedPark,
                userLocation = userLocation,
                distUnit = distUnit,
                isSortedByDistance = sortParksByDistance,
                isDeviceGpsEnabled = isDeviceGpsEnabled,
                onToggleSortByDistance = {
                    if (sortParksByDistance) {
                        sortParksByDistance = false
                    } else if (isLocationEnabled && hasLocationPermission(context)) {
                        seedAndRequestLocationIfNeeded()
                        sortParksByDistance = true
                    } else {
                        pendingSortParksByDistance = true
                        showLocationOnboarding = true
                    }
                }
            )
        }

        LocationOnboardingDialog(
            show = showLocationOnboarding,
            onDismissRequest = {
                if (!prefs.contains("location_usage_enabled")) {
                    prefs.edit { putBoolean("location_usage_enabled", isLocationEnabled) }
                }
                showLocationOnboarding = false
                if (pendingSortParksByDistance) {
                    if (isLocationEnabled && hasLocationPermission(context)) {
                        seedAndRequestLocationIfNeeded()
                        sortParksByDistance = true
                    }
                    pendingSortParksByDistance = false
                }
            },
            currentLang = currentLang,
            isLocationEnabled = isLocationEnabled,
            onToggleLocation = { enabled: Boolean ->
                if (enabled) {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                } else {
                    isLocationEnabled = false
                    prefs.edit { putBoolean("location_usage_enabled", false) }
                }
            }
        )

        if (showStatisticsSheet) {
            val successState = uiState as? WarnerUiState.Success
            ParkStatisticsBottomSheet(
                onDismissRequest = { showStatisticsSheet = false },
                park = selectedPark,
                rides = successState?.rides ?: emptyList(),
                parkForecast = successState?.parkForecast,
                crowdLevel = successState?.crowdLevel,
                isParkOpen = successState?.isParkOpen ?: false,
                currentLang = currentLang
            )
        }

        val activeDetailRide = selectedRideForDetail
        if (activeDetailRide != null) {
            val detailSuccessState = uiState as? WarnerUiState.Success
            val latestRide = detailSuccessState?.rides
                ?.find { it.name.equals(activeDetailRide.name, ignoreCase = true) }
                ?: activeDetailRide
            AttractionDetailBottomSheet(
                onDismissRequest = { selectedRideForDetail = null },
                park = selectedPark,
                ride = latestRide,
                currentLang = currentLang,
                isParkOpen = detailSuccessState?.isParkOpen,
                parkSchedule = detailSuccessState?.parkSchedule.orEmpty(),
                onCreateAlert = { ride ->
                    val existing = activeParkAlerts.find { it.rideId == ride.id.toString() }
                    val draft = existing ?: if (ride.isOpen || ride.status == RideStatus.OPERATING) {
                        val defaultThreshold = (ride.waitTime - 10).coerceIn(5, 60)
                        val snapped = ((defaultThreshold + 2) / 5 * 5).coerceIn(5, 60)
                        AlertEntity(
                            rideId = ride.id.toString(),
                            rideName = ride.name,
                            parkId = selectedPark.id,
                            type = AlertType.WAIT_TIME,
                            waitTimeThreshold = snapped
                        )
                    } else {
                        AlertEntity(
                            rideId = ride.id.toString(),
                            rideName = ride.name,
                            parkId = selectedPark.id,
                            type = AlertType.OPENING,
                            lastStateOpen = false
                        )
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    alertToEditFromDetail = draft
                },
                onViewOnMap = { ride ->
                    selectedRideForDetail = null
                    viewModel.setTargetRideName(ride.name)
                    selectedInfoTab = "map"
                }
            )
        }

        if (alertToEditFromDetail != null) {
            EditAlertDialog(
                alert = alertToEditFromDetail,
                onDismissRequest = { alertToEditFromDetail = null },
                onDelete = { viewModel.deleteRideAlert(it.rideId) },
                onSave = { viewModel.addRideAlert(it) },
                currentLang = currentLang
            )
        }

        AnimatedVisibility(
            visible = showWhatsNewDialog,
            enter = fadeIn(animationSpec = tween(300)) + slideInVertically(animationSpec = tween(300)) { fullHeight -> fullHeight / 3 },
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
            ) { fullHeight -> -fullHeight } + fadeOut(animationSpec = tween(durationMillis = 300, delayMillis = 250))
        ) {
            val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.75f)).clickable {}, contentAlignment = Alignment.Center) {
                Card(
                    modifier = Modifier.fillMaxWidth(0.85f).heightIn(max = screenHeight * 0.85f).shadow(32.dp, RoundedCornerShape(28.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131524)),
                    shape = RoundedCornerShape(28.dp), border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = TranslationProvider.translate("WHATS_NEW_TITLE", currentLang),
                                color = Color(0xFFFFD54F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                            )
                            IconButton(
                                onClick = {
                                    try {
                                        val currentVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName
                                        context.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE).edit {
                                            putBoolean("initial_tutorial_seen", true)
                                            putString("last_seen_version", currentVersion)
                                        }
                                    } catch (_: Exception) {}
                                    showWhatsNewDialog = false
                                },
                                modifier = Modifier.align(Alignment.TopEnd).size(32.dp).offset(x = 8.dp, y = (-8).dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color(0xFFFFD54F).copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))

                        ScrollableContentWithIndicators(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.03f))
                                .padding(16.dp),
                            scrollState = whatsNewScrollState
                        ) {
                            Text(
                                text = TranslationProvider.translate("WHATS_NEW_LIST", currentLang),
                                color = Color(0xFFE6E1E5),
                                fontSize = 13.sp,
                                lineHeight = 22.sp,
                                textAlign = TextAlign.Start
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = {
                            try {
                                val prefs = context.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
                                val initialSeen = prefs.getBoolean("initial_tutorial_seen", false)
                                val currentVersion = try { context.packageManager.getPackageInfo(context.packageName, 0).versionName } catch (_: Exception) { "" } ?: ""
                                
                                initialTutorialTypeForSheet = if (!initialSeen) {
                                    TutorialType.INITIAL
                                } else {
                                    TutorialType.UPDATE
                                }
                                prefs.edit {
                                    putBoolean("initial_tutorial_seen", true)
                                    putString("last_seen_version", currentVersion)
                                }
                            } catch (_: Exception) {
                                initialTutorialTypeForSheet = TutorialType.INITIAL
                            }
                            showWhatsNewDialog = false
                            utilitySheetTab = "tutorials"
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F), contentColor = Color.Black), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text(text = TranslationProvider.translate("WHATS_NEW_TUTORIAL_BTN", currentLang), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
        TriggerSpookyHaptics(trigger = showSpookyAnimation)
        if (showSpookyAnimation) {
            HalloweenOverlay(onAnimationEnd = { showSpookyAnimation = false })
        }
    }

    val locationText = remember(selectedPark) {
        when (selectedPark) {
            ThemePark.WARNER -> "San Martín de la Vega, Madrid, España"
            ThemePark.PORT_AVENTURA -> "Vila-seca, Tarragona, España"
            ThemePark.PAM -> "Madrid, Madrid, España"
            ThemePark.FERRARI_LAND -> "Vila-seca, Tarragona, España"
            ThemePark.EFTELING -> "Kaatsheuvel, Brabante Septent., Países Bajos"
            ThemePark.PHANTASIALAND -> "Brühl, Renania del Norte, Alemania"
            ThemePark.DISNEYLAND_PARIS, ThemePark.DISNEY_ADVENTURE_WORLD -> "Marne-la-Vallée, Sena y Marne, Francia"
            ThemePark.EUROPA_PARK -> "Rust, Baden-Wurtemberg, Alemania"
            ThemePark.PARC_ASTERIX -> "Plailly, Oise, Francia"
            ThemePark.WALIBI_RA -> "Les Avenières, Isère, Francia"
            ThemePark.WALIBI_HOLLAND -> "Biddinghuizen, Flevoland, Países Bajos"
            ThemePark.WALIBI_BELGIUM -> "Wavre, Brabante Valón, Bélgica"
            ThemePark.GARDALAND -> "Castelnuovo del Garda, Verona, Italia"
            ThemePark.UNIVERSAL_HOLLYWOOD -> "Los Ángeles, California, USA"
            ThemePark.SILVER_DOLLAR_CITY -> "Branson, Missouri, USA"
            ThemePark.DISNEYLAND_CALIFORNIA, ThemePark.DISNEY_CALIFORNIA_ADVENTURE -> "Anaheim, California, USA"
            ThemePark.DMK, ThemePark.EPCOT, ThemePark.DHS, ThemePark.ANIMAL_KINGDOM,
            ThemePark.UNIVERSAL_EPIC_UNIVERSE, ThemePark.UNIVERSAL_STUDIOS_FLORIDA,
            ThemePark.UNIVERSAL_ISLANDS_ADVENTURE, ThemePark.SEAWORLD_ORLANDO -> "Orlando, Florida, USA"
            ThemePark.BUSCH_GARDENS_TAMPA -> "Tampa, Florida, USA"
            ThemePark.MOVIE_PARK_GER -> "Bottrop, Renania del Norte, Alemania"
            ThemePark.ISLA_MAGICA -> "Sevilla, Sevilla, España"
            ThemePark.DOLLYWOOD -> "Pigeon Forge, Tennessee, USA"
            ThemePark.PLOPSA_BELGIUM -> "Adinkerke, Flandes Occidental, Bélgica"
            ThemePark.PLOPSA_DE -> "Haßloch, Renania-Palatinado, Alemania"
            ThemePark.MIRABILANDIA -> "Savio, Rávena, Italia"
            ThemePark.BOBBEJAANLAND -> "Lichtaart, Amberes, Bélgica"
            ThemePark.ALTON_TOWERS -> "Staffordshire, Inglaterra, Reino Unido"
            ThemePark.THORPE_PARK -> "Chertsey, Surrey, Reino Unido"
            ThemePark.CHESSINGTON -> "Chessington, Surrey, Reino Unido"
            ThemePark.PAULTONS_PARK -> "Hampshire, Reino Unido"
            ThemePark.BLACKPOOL -> "Blackpool, Lancashire, Reino Unido"
            ThemePark.TOVERLAND -> "Sevenum, Limburgo, Países Bajos"
            ThemePark.ENERGYLANDIA -> "Zator, Małopolska, Polonia"
            ThemePark.HEIDE_PARK -> "Soltau, Niedersachsen, Alemania"
            ThemePark.HANSA_PARK -> "Sierksdorf, Schleswig-Holstein, Alemania"
            ThemePark.BELLEWAERDE -> "Ieper, Flandes Occidental, Bélgica"
            ThemePark.LISEBERG -> "Gotemburgo, Västra Götaland, Suecia"
            ThemePark.CANADA_WONDERLAND -> "Vaughan, Ontario, Canadá"
        }
    }

    WeatherScreen(
        lat = selectedPark.lat,
        lon = selectedPark.lon,
        parkName = selectedPark.displayName,
        locationText = locationText,
        logoRes = selectedPark.logoRes,
        fontFamily = Outfit,
        currentLangCode = currentLang.code,
        isVisible = showWeatherDetails,
        onDismiss = { showWeatherDetails = false },
        tempUnit = tempUnit,
        distUnit = distUnit
    )
}

@Composable
fun LocationOnboardingDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    currentLang: AppLanguage,
    isLocationEnabled: Boolean,
    onToggleLocation: (Boolean) -> Unit
) {
    if (!show) return
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        val scrollState = rememberScrollState()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .clickable { onDismissRequest() },
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .heightIn(max = screenHeight * 0.85f)
                    .shadow(32.dp, RoundedCornerShape(28.dp))
                    .clickable(enabled = false) {},
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131524)),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = TranslationProvider.translate("LOCATION_ONBOARDING_TITLE", currentLang),
                        color = Color(0xFFFFD54F),
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(20.dp))

                    ScrollableContentWithIndicators(
                        modifier = Modifier.weight(1f, fill = false),
                        scrollState = scrollState
                    ) {
                        Text(
                            text = TranslationProvider.translate("LOCATION_ONBOARDING_DESC", currentLang),
                            color = Color(0xFFE6E1E5),
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Start
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Aviso de privacidad
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text("🛡️", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = TranslationProvider.translate("LOCATION_PRIVACY_NOTICE", currentLang),
                                    color = Color(0xFFFFD54F),
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = TranslationProvider.translate("LOCATION_OPTION_WITH", currentLang),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Switch(
                                checked = isLocationEnabled,
                                onCheckedChange = { onToggleLocation(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFFFFD54F),
                                    checkedTrackColor = Color(0xFFFFD54F).copy(alpha = 0.4f),
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = Color.Gray.copy(alpha = 0.4f)
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Button(
                        onClick = { onDismissRequest() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F), contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(text = TranslationProvider.translate("SAVE_PREFERENCE", currentLang), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

private fun openAppNotificationSettings(context: Context) {
    try {
        val settingsIntent = Intent().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                data = "package:${context.packageName}".toUri()
            }
        }
        context.startActivity(settingsIntent)
    } catch (_: Exception) {}
}

@Composable
fun NotificationOnboardingDialog(
    show: Boolean,
    currentLang: AppLanguage,
    onEnableClick: () -> Unit,
    onDismissRequest: () -> Unit
) {
    if (!show) return
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        val scrollState = rememberScrollState()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .clickable { onDismissRequest() },
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .heightIn(max = screenHeight * 0.85f)
                    .shadow(32.dp, RoundedCornerShape(28.dp))
                    .clickable(enabled = false) {},
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131524)),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = TranslationProvider.translate("NOTIF_ONBOARDING_TITLE", currentLang),
                        color = Color(0xFFFFD54F),
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ScrollableContentWithIndicators(
                        modifier = Modifier.weight(1f, fill = false),
                        scrollState = scrollState
                    ) {
                        Text(
                            text = TranslationProvider.translate("NOTIF_ONBOARDING_DESC", currentLang),
                            color = Color(0xFFE6E1E5),
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Start
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text("✨", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = TranslationProvider.translate("NOTIF_ONBOARDING_NO_ADS", currentLang),
                                    color = Color(0xFFFFD54F),
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onEnableClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F), contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(
                            text = TranslationProvider.translate("NOTIF_ONBOARDING_ENABLE", currentLang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onDismissRequest,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f), contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(
                            text = TranslationProvider.translate("NOTIF_ONBOARDING_LATER", currentLang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageTransitionOverlay(targetLang: AppLanguage?, onTransitionHalfway: () -> Unit, onTransitionFinished: () -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    var isFadingOut by remember { mutableStateOf(false) }
    LaunchedEffect(targetLang) {
        if (targetLang != null) {
            isFadingOut = false; isExpanded = true
            delay(500.milliseconds); onTransitionHalfway()
            delay(600.milliseconds); isFadingOut = true
            delay(400.milliseconds); onTransitionFinished()
            isExpanded = false
        }
    }
    if (targetLang != null) {
        val animProgress by animateFloatAsState(targetValue = if (isExpanded) 1f else 0f, animationSpec = tween(500, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)), label = "progress")
        val fadeAlpha by animateFloatAsState(targetValue = if (isFadingOut) 0f else 1f, animationSpec = tween(400), label = "fade")
        Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = fadeAlpha }, contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (isExpanded) 1f else 0.05f).fillMaxHeight(if (isExpanded) 1f else 0.05f)
                    .clip(RoundedCornerShape((12f + (28f - 12f) * animProgress).dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF2D1640), Color(0xFF131524), Color(0xFF0D1B2A))))
                    .border(width = 1.dp, color = Color(0xFFFFD54F).copy(alpha = 0.2f * animProgress), shape = RoundedCornerShape((12f + (28f - 12f) * animProgress).dp)),
                contentAlignment = Alignment.Center
            ) {
                if (animProgress > 0.1f) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(24.dp)) {
                        Text(text = targetLang.flag, fontSize = (24 + (56 * animProgress)).sp, modifier = Modifier.graphicsLayer { scaleX = 0.8f + (0.2f * animProgress); scaleY = 0.8f + (0.2f * animProgress) })
                        Spacer(modifier = Modifier.height(16.dp))
                        AnimatedVisibility(visible = animProgress > 0.8f, enter = fadeIn(tween(300)) + expandVertically(tween(300))) {
                            Text(text = when (targetLang) { AppLanguage.ES -> "Español"; AppLanguage.EN -> "English"; AppLanguage.FR -> "Français"; AppLanguage.DE -> "Deutsch"; AppLanguage.IT -> "Italiano"; AppLanguage.PT -> "Português"; AppLanguage.NL -> "Nederlands" }, color = Color(0xFFFFD54F), fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, letterSpacing = 2.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }

}

@Composable
fun InteractiveWidgetMockupCard(
    modifier: Modifier = Modifier, park: ThemePark, isHsnActive: Boolean = false, isHsnVisible: Boolean = false, lastUpdated: String, rides: List<Ride>, isRefreshing: Boolean = false, isParkOpen: Boolean = true,
    temp: Double? = null, weatherCode: Int? = null, crowdLevel: String? = null, currentLang: AppLanguage, activeNotificationsCount: Int = 0,
    isNotificationSettingsOpen: Boolean = false,
    parkingWaitTime: Int? = null, parkingWaitLastUpdate: String? = null,
    parkingWaitRoutes: List<ParkingRoute>? = null,
    isParkingRefreshing: Boolean = false,
    onRefresh: () -> Unit, onTrafficRefresh: () -> Unit = {}, 
    onHsnToggle: () -> Unit = {},
    onNotificationsClick: () -> Unit,
    onStatisticsClick: () -> Unit = {},
    onWeatherClick: () -> Unit = {},
    onRideDetailOpen: (Ride) -> Unit = {},
    tempUnit: String = "C",
    userLocation: GeoPoint? = null,
    isInPark: Boolean = false,
    mapAttractions: List<MapPOI> = emptyList(),
    distUnit: String = "KM"
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showFilterMenu by remember { mutableStateOf(false) }
    var showTrafficMenu by remember { mutableStateOf(false) }
    var showHistoryEasterEgg by remember { mutableStateOf(false) }
    var logoScreenPosition by remember { mutableStateOf<Offset?>(null) }
    var activeFilter by remember { mutableStateOf(context.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE).getString("active_filter", "destacadas") ?: "destacadas") }

    val rotationY = remember { Animatable(0f) }
    var displayedPark by remember { mutableStateOf(park) }
    val hasHistory = remember(displayedPark, currentLang) {
        LongTextProvider.hasParkHistory(context, displayedPark, currentLang)
    }
    var displayedHsn by remember { mutableStateOf(isHsnActive) }
    
    LaunchedEffect(park, isHsnActive) {
        if (park != displayedPark || (park == ThemePark.WARNER && isHsnActive != displayedHsn)) {
            showFilterMenu = false
            showTrafficMenu = false
            rotationY.animateTo(90f, tween(200, easing = LinearOutSlowInEasing))
            displayedPark = park
            displayedHsn = isHsnActive
            rotationY.animateTo(180f, tween(200, easing = FastOutLinearInEasing))
            rotationY.snapTo(0f)
        }
    }

    Card(
        modifier = modifier.fillMaxWidth().shadow(32.dp, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131524)), shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 12.dp)) {
            // 1. Zona Superior (Zona Verde): Logo + Nombre del Parque a ancho completo
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(60.dp).graphicsLayer { this.rotationY = rotationY.value; cameraDistance = 12f * density }, contentAlignment = Alignment.Center) {
                    repeat(3) { i -> Box(modifier = Modifier.size(60.dp).graphicsLayer { translationX = (i + 1).toFloat() * 0.5f }.background(Color(0xFFBDBDBD), CircleShape).border(0.5.dp, Color.Black.copy(alpha = 0.1f), CircleShape)) }
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .shadow(if (rotationY.value > 80f && rotationY.value < 100f) 0.dp else 4.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color.White)
                                .onGloballyPositioned { coordinates ->
                                    val windowPos = coordinates.positionInWindow()
                                    logoScreenPosition = Offset(
                                        windowPos.x + coordinates.size.width / 2f,
                                        windowPos.y + coordinates.size.height / 2f
                                    )
                                }
                                .graphicsLayer { alpha = 1f }
                                .semantics { contentDescription = "Logo de ${displayedPark.displayName}" }
                                .clickable(
                                    enabled = hasHistory,
                                    onClickLabel = if (hasHistory) "Ver historia del parque" else null
                                ) { showHistoryEasterEgg = true },
                            contentAlignment = Alignment.Center
                        ) {
                        val logoRes = if (displayedPark == ThemePark.WARNER && displayedHsn) R.drawable.logo_pw_hsn else displayedPark.logoRes
                        Image(painter = painterResource(id = logoRes), contentDescription = null, modifier = Modifier.size(54.dp).graphicsLayer { if (rotationY.value > 90f) this.rotationY = 180f })
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val displayName = if (displayedPark == ThemePark.WARNER && displayedHsn) "HSN Parque Warner" else displayedPark.displayName

                    AnimatedContent(
                        targetState = displayName,
                        transitionSpec = {
                            (slideInVertically(animationSpec = tween(350)) { height -> height / 2 } + fadeIn(tween(350)))
                                .togetherWith(slideOutVertically(animationSpec = tween(350)) { height -> -height / 2 } + fadeOut(tween(350)))
                        },
                        label = "ParkNameTransition"
                    ) { targetName ->
                        Text(
                            text = targetName,
                            color = Color.White,
                            fontFamily = Outfit,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            letterSpacing = 0.2.sp,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Izquierda: Clima / Afluencia
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val displayTemp = if (temp != null) {
                                if (tempUnit == "F") (temp * 9.0 / 5.0 + 32.0).toInt() else temp.toInt()
                            } else null
                            val tempSuffix = if (tempUnit == "F") "°F" else "°C"
                            
                            Text(
                                text = if (displayTemp != null) "${getWeatherEmoji(weatherCode)} $displayTemp$tempSuffix" else "☁️ --$tempSuffix", 
                                color = if (isRefreshing) Color(0xFFFFD54F) else Color(0xFF989DB0), 
                                fontWeight = if (isRefreshing) FontWeight.Bold else FontWeight.Medium, 
                                fontSize = 10.sp,
                                modifier = Modifier.clickable { onWeatherClick() }
                            )
                            if (!isParkOpen) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Row(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFFFF5252).copy(alpha = 0.2f)).border(0.5.dp, Color(0xFFFF5252).copy(alpha = 0.4f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp)) {
                                    Text(text = TranslationProvider.translate("CERRADO_UPPER", currentLang), color = Color(0xFFFFCDD2), fontWeight = FontWeight.Bold, fontSize = 8.sp)
                                }
                            }
                            if (isParkOpen && !crowdLevel.isNullOrEmpty()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(getCrowdLevelColor(crowdLevel).copy(alpha = 0.2f))
                                        .border(0.5.dp, getCrowdLevelColor(crowdLevel).copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_groups),
                                        contentDescription = null,
                                        tint = getCrowdLevelColor(crowdLevel),
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(text = TranslationProvider.translateCrowdLevel(crowdLevel, currentLang).uppercase(), color = getCrowdLevelColor(crowdLevel), fontWeight = FontWeight.Bold, fontSize = 8.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .minimumInteractiveComponentSize()
                                    .semantics { contentDescription = "Estadísticas del parque" }
                                    .shadow(4.dp, RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1E2135), RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        onClickLabel = TranslationProvider.translate("WIDGET_STATS", currentLang)
                                    ) { onStatisticsClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BarChart,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (isRefreshing) { Spacer(modifier = Modifier.width(6.dp)); Text(text = "...", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 10.sp) }
                        }

                        // Derecha: Primera fila de botones (HSN + Notificaciones)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (park == ThemePark.WARNER && isHsnVisible) {
                                val hsnBg = if (isHsnActive) Color(0xFFFFD54F).copy(alpha = 0.22f) else Color(0xFF1E2135)
                                val hsnBorder = if (isHsnActive) Color(0xFFFFD54F).copy(alpha = 0.60f) else Color.White.copy(alpha = 0.05f)
                                Box(
                                    modifier = Modifier
                                        .height(30.dp)
                                        .minimumInteractiveComponentSize()
                                        .semantics { contentDescription = "Modo Halloween" }
                                        .shadow(4.dp, RoundedCornerShape(12.dp))
                                        .background(hsnBg, RoundedCornerShape(12.dp))
                                        .border(1.dp, hsnBorder, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(
                                            onClickLabel = "Activar"
                                        ) { onHsnToggle() }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "HSN 🎃",
                                        color = Color(0xFFFFD54F),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            val notifActive = isNotificationSettingsOpen || activeNotificationsCount > 0
                            val notifBg = if (notifActive) Color(0xFFFFD54F).copy(alpha = 0.22f) else Color(0xFF1E2135)
                            val notifBorder = if (notifActive) Color(0xFFFFD54F).copy(alpha = 0.60f) else Color.White.copy(alpha = 0.05f)
                            Row(
                                modifier = Modifier
                                    .height(30.dp)
                                    .width(54.dp)
                                    .minimumInteractiveComponentSize()
                                    .semantics { contentDescription = "Alertas y Notificaciones" }
                                    .shadow(4.dp, RoundedCornerShape(12.dp))
                                    .background(notifBg, RoundedCornerShape(12.dp))
                                    .border(1.dp, notifBorder, RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        onClickLabel = TranslationProvider.translate("NOTIFICACIONES", currentLang)
                                    ) { onNotificationsClick() },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Image(painter = painterResource(id = R.drawable.bellicon), contentDescription = null, modifier = Modifier.size(12.dp))
                                if (activeNotificationsCount > 0) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = activeNotificationsCount.toString(), color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 2. Zona Inferior: TIEMPOS DE ESPERA (Izquierda) + Segunda fila de botones (Tráfico + Filtros) (Derecha)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(text = TranslationProvider.translate("TIEMPOS_DE_ESPERA", currentLang), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F).copy(alpha = 0.8f), letterSpacing = 1.5.sp, modifier = Modifier.padding(start = 2.dp))

                // Fila Inferior de Botones: Tráfico + Filtros
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Botón de Tráfico
                    if (park == ThemePark.WARNER || park == ThemePark.PORT_AVENTURA) {
                        val trafficBg = if (showTrafficMenu) Color(0xFFFFD54F).copy(alpha = 0.22f) else Color(0xFF1E2135)
                        val trafficBorder = if (showTrafficMenu) Color(0xFFFFD54F).copy(alpha = 0.60f) else Color.White.copy(alpha = 0.05f)
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .width(54.dp)
                                .minimumInteractiveComponentSize()
                                .semantics { contentDescription = "Información de tráfico" }
                                .shadow(4.dp, RoundedCornerShape(12.dp))
                                .background(trafficBg, RoundedCornerShape(12.dp))
                                .border(1.dp, trafficBorder, RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    onClickLabel = TranslationProvider.translate("TRAFFIC_INFO", currentLang)
                                ) {
                                    if (!showTrafficMenu) {
                                        showFilterMenu = false
                                        onTrafficRefresh()
                                        showTrafficMenu = true
                                    } else {
                                        showTrafficMenu = false
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Botón de Filtros
                    val filterEmoji = when (activeFilter) { 
                        "destacadas" -> "⭐"
                        "tiempos" -> "⏱️"
                        "zonas" -> "🗺️"
                        "acuaticas" -> "🌊"
                        "distancia" -> "📍"
                        "solo" -> "👤"
                        "maxima" -> "🚫"
                        "hsn_atracciones" -> "🎢"
                        "hsn_pasajes" -> "👻"
                        else -> "📏" 
                    }
                    val filterBg = if (showFilterMenu) Color(0xFFFFD54F).copy(alpha = 0.22f) else Color(0xFF1E2135)
                    val filterBorder = if (showFilterMenu) Color(0xFFFFD54F).copy(alpha = 0.60f) else Color.White.copy(alpha = 0.05f)
                    Row(
                        modifier = Modifier
                            .height(30.dp)
                            .width(54.dp)
                            .minimumInteractiveComponentSize()
                            .semantics { contentDescription = "Filtros de atracciones" }
                            .shadow(4.dp, RoundedCornerShape(12.dp))
                            .background(filterBg, RoundedCornerShape(12.dp))
                            .border(1.dp, filterBorder, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                onClickLabel = TranslationProvider.translate("FILTROS", currentLang)
                            ) {
                                if (!showFilterMenu) {
                                    showTrafficMenu = false
                                    showFilterMenu = true
                                } else {
                                    showFilterMenu = false
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_filter),
                            null,
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = filterEmoji,
                            fontSize = 12.sp,
                            color = if (showFilterMenu) Color(0xFF131524) else Color(0xFFFFD54F),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            val listState = rememberLazyListState()
            val showScrollToTop by remember {
                derivedStateOf {
                    listState.firstVisibleItemIndex > 2 || listState.firstVisibleItemScrollOffset > 100
                }
            }

            val filterRows = remember(rides, activeFilter, currentLang, isHsnActive, userLocation, mapAttractions) { 
                RideFilterHelper.getFilteredRows(
                    park, 
                    rides, 
                    activeFilter, 
                    currentLang, 
                    isHsnActive, 
                    userLocation, 
                    mapAttractions,
                    distUnit
                ) 
            }

            var isUserPullRefreshing by remember { mutableStateOf(false) }

            LaunchedEffect(isRefreshing) {
                if (!isRefreshing) {
                    isUserPullRefreshing = false
                }
            }

            val pullToRefreshState = rememberPullToRefreshState()
            val density = LocalDensity.current
            val thresholdPx = with(density) { 68.dp.toPx() }
            val contentOffsetY by remember(isRefreshing, isUserPullRefreshing, pullToRefreshState.distanceFraction) {
                derivedStateOf {
                    if (isUserPullRefreshing && isRefreshing) {
                        thresholdPx
                    } else if (pullToRefreshState.distanceFraction > 0f) {
                        (pullToRefreshState.distanceFraction * thresholdPx).coerceAtLeast(0f)
                    } else {
                        0f
                    }
                }
            }
            val animatedOffsetY by animateFloatAsState(
                targetValue = contentOffsetY,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "pullToRefreshContentOffset"
            )

            PullToRefreshBox(
                isRefreshing = isUserPullRefreshing && isRefreshing,
                onRefresh = {
                    isUserPullRefreshing = true
                    onRefresh()
                },
                state = pullToRefreshState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                indicator = {}
            ) {
                Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                    if (animatedOffsetY > 0.5f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(with(density) { animatedOffsetY.toDp() }),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = Color(0xFF1E2135),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                shadowElevation = 4.dp
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(top = 9.dp, bottom = 7.dp, start = 16.dp, end = 16.dp)
                                ) {
                                    RollerCoasterLoader(
                                        modifier = Modifier
                                            .width(44.dp)
                                            .height(22.dp),
                                        color = Color(0xFFFFD54F),
                                        strokeWidthDp = 1.5f,
                                        particleRadiusDp = 2.0f
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = TranslationProvider.translate("ACTUALIZANDO_DATOS", currentLang),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                item {
                    if (showTrafficMenu || showFilterMenu) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    // Menú de Tráfico
                    AnimatedVisibility(
                        visible = showTrafficMenu,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .semantics(mergeDescendants = true) {},
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2135).copy(alpha = 0.95f)),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.DirectionsCar,
                                                null,
                                                tint = Color(0xFFFFD54F),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = TranslationProvider.translate("TRAFFIC_INFO", currentLang),
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                fontFamily = Outfit
                                            )
                                        }

                                        if (parkingWaitTime != null) {
                                            val trafficStatusColor = when {
                                                parkingWaitTime < 2 -> Color(0xFF4CAF50)
                                                parkingWaitTime < 5 -> Color(0xFFFFC107)
                                                parkingWaitTime < 12 -> Color(0xFFF44336)
                                                else -> Color(0xFFE040FB)
                                            }
                                            val trafficStatusText = when {
                                                parkingWaitTime < 2 -> TranslationProvider.translate("REAL_TIME_TRAFFIC", currentLang)
                                                parkingWaitTime < 5 -> TranslationProvider.translate("TRAFFIC_LEVEL_LOW", currentLang)
                                                parkingWaitTime < 12 -> TranslationProvider.translate("TRAFFIC_LEVEL_MED", currentLang)
                                                else -> TranslationProvider.translate("TRAFFIC_LEVEL_HIGH", currentLang)
                                            }

                                            Surface(
                                                color = trafficStatusColor.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.padding(start = 30.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(trafficStatusColor)
                                                    )
                                                    Text(
                                                        text = trafficStatusText.uppercase(),
                                                        color = trafficStatusColor,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        letterSpacing = 0.5.sp
                                                    )
                                                }
                                            }
                                        } else {
                                            // Placeholder para reservar espacio y evitar saltos de UI durante la carga
                                            Box(
                                                modifier = Modifier
                                                    .padding(start = 30.dp)
                                                    .height(18.dp)
                                                    .width(130.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.White.copy(alpha = 0.05f))
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Bloques paralelos para Espera y Última Actualización
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Bloque de Espera
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF131524).copy(alpha = 0.5f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = TranslationProvider.translate("PARKING_WAIT_TIME", currentLang),
                                                color = Color(0xFF989DB0),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.align(Alignment.Start)
                                            )
                                            Text(
                                                text = when {
                                                    isParkingRefreshing -> TranslationProvider.translate("TRAFFIC_ACCESING", currentLang)
                                                    parkingWaitTime == null -> "—"
                                                    parkingWaitTime == 0 -> TranslationProvider.translate("TRAFFIC_NO_WAIT", currentLang)
                                                    else -> "+ $parkingWaitTime min"
                                                },
                                                color = when {
                                                    parkingWaitTime == null || parkingWaitTime < 2 -> Color(0xFF4CAF50)
                                                    parkingWaitTime < 5 -> Color(0xFFFFC107)
                                                    parkingWaitTime < 12 -> Color(0xFFF44336)
                                                    else -> Color(0xFFE040FB)
                                                },
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFamily = Outfit,
                                                modifier = Modifier.align(Alignment.End)
                                            )
                                        }
                                    }

                                    // Bloque de Última Actualización
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF131524).copy(alpha = 0.5f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = TranslationProvider.translate("LAST_UPDATE_TRAFFIC", currentLang),
                                                color = Color(0xFF989DB0),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.align(Alignment.Start)
                                            )
                                            Text(
                                                text = parkingWaitLastUpdate ?: "—",
                                                color = Color(0xFFFFD54F),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = Outfit,
                                                modifier = Modifier.align(Alignment.End)
                                            )
                                        }
                                    }
                                }

                                if (parkingWaitRoutes != null && parkingWaitRoutes.size > 1) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "DESGLOSE POR RUTAS",
                                        color = Color(0xFFFFD54F).copy(alpha = 0.6f),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                    parkingWaitRoutes.forEach { route ->
                                        val routeColor = when {
                                            route.waitTimeMin < 2 -> Color(0xFF4CAF50)
                                            route.waitTimeMin < 5 -> Color(0xFFFFC107)
                                            route.waitTimeMin < 12 -> Color(0xFFF44336)
                                            else -> Color(0xFFE040FB)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color.White.copy(alpha = 0.03f))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Default.Place,
                                                    null,
                                                    tint = routeColor.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = TranslationProvider.translate(route.nameKey, currentLang),
                                                    color = Color.White.copy(alpha = 0.85f),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = if (route.waitTimeMin == 0) TranslationProvider.translate("TRAFFIC_NO_WAIT", currentLang) else "+ ${route.waitTimeMin} min",
                                                color = when {
                                                    route.waitTimeMin < 2 -> Color(0xFF4CAF50)
                                                    route.waitTimeMin < 5 -> Color(0xFFFFC107)
                                                    route.waitTimeMin < 12 -> Color(0xFFF44336)
                                                    else -> Color(0xFFE040FB)
                                                },
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFFFD54F).copy(alpha = 0.05f))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        null,
                                        tint = Color(0xFFFFD54F).copy(alpha = 0.5f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = TranslationProvider.translate("TRAFFIC_SHARED_INFO", currentLang),
                                        color = Color(0xFF989DB0).copy(alpha = 0.8f),
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showFilterMenu, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        Card(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }, colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2135)), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.25f))) {
                            Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val filterOptions = if (park == ThemePark.WARNER && isHsnActive) {
                                    listOf(
                                        "tiempos" to "FILTER_TIEMPOS",
                                        "zonas" to "FILTER_ZONAS",
                                        "hsn_atracciones" to "HSN_FILTER_ATTRACTIONS",
                                        "hsn_pasajes" to "HSN_FILTER_PASSAGES"
                                    ).let { list ->
                                        if (isInPark) list + ("distancia" to "FILTER_DISTANCIA") else list
                                    }
                                } else {
                                    listOf(
                                        "destacadas" to "FILTER_DESTACADAS",
                                        "tiempos" to "FILTER_TIEMPOS",
                                        "zonas" to "FILTER_ZONAS",
                                        "acuaticas" to "FILTER_ACUATICAS",
                                        "altura" to "FILTER_ALTURA",
                                        "solo" to "FILTER_SOLO",
                                        "maxima" to "FILTER_MAXIMA"
                                    ).let { list ->
                                        if (isInPark) list + ("distancia" to "FILTER_DISTANCIA") else list
                                    }
                                }
                                
                                filterOptions.forEach { option ->
                                    val filterKey = option.first
                                    val translationKey = option.second
                                    val isSelected = activeFilter == filterKey
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (isSelected) Color(0xFFFFD54F).copy(alpha = 0.15f) else Color.Transparent).clickable {
                                            activeFilter = filterKey
                                            context.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE).edit { putString("active_filter", filterKey); putBoolean("sort_by_wait_time_only", filterKey == "tiempos") }
                                            onRefresh(); showFilterMenu = false
                                            coroutineScope.launch(Dispatchers.IO) { try { WarnerWidget.refreshData(context) } catch (_: Exception) {} }
                                        }.padding(horizontal = 12.dp, vertical = 8.dp)
                                        .semantics(mergeDescendants = true) {
                                            selected = isSelected
                                            role = Role.RadioButton
                                        }, 
                                        verticalAlignment = Alignment.CenterVertically, 
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            val icon = when(filterKey) { 
                                                "destacadas" -> "⭐"
                                                "tiempos" -> "⏱️"
                                                "zonas" -> "🗺️"
                                                "distancia" -> "📍"
                                                "acuaticas" -> "🌊"
                                                "solo" -> "👤"
                                                "maxima" -> "🚫"
                                                "hsn_atracciones" -> "🎢"
                                                "hsn_pasajes" -> "👻"
                                                else -> "📏" 
                                            }
                                            Text(icon, fontSize = 14.sp)
                                            Text(text = TranslationProvider.translate(translationKey, currentLang), color = if (isSelected) Color(0xFFFFD54F) else Color.White, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, fontSize = 12.sp)
                                        }
                                        if (isSelected) Text("✔", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.clearAndSetSemantics { })
                                    }
                                }
                            }
                        }
                    }
                }

                if (filterRows.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite }, 
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = TranslationProvider.translate("SIN_ATRACCIONES_ACTIVAS", currentLang), color = Color(0xFF989DB0).copy(alpha = 0.6f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                } else {
                    itemsIndexed(items = filterRows, key = { index, rowItem -> when (rowItem) { is RideRowItem.HeaderRow -> "header_${rowItem.title}_$index"; is RideRowItem.RideRow -> "ride_${rowItem.ride.name}_$index" } }) { index, rowItem ->
                        when (rowItem) {
                            is RideRowItem.HeaderRow -> {
                                val solidGold = Color(0xFFFFD54F)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp, horizontal = 4.dp)
                                        .semantics(mergeDescendants = true) {
                                            heading()
                                            contentDescription = rowItem.title.uppercase()
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer {
                                                alpha = 0.30f
                                                compositingStrategy = CompositingStrategy.Offscreen
                                            },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        QueueHubMiniLogo(
                                            tint = solidGold,
                                            modifier = Modifier.size(12.dp).offset(x = 0.8.dp)
                                        )

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(1.6.dp)
                                                .background(solidGold)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Text(
                                        text = rowItem.title.uppercase(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFD54F).copy(alpha = 0.6f),
                                        letterSpacing = 1.sp
                                    )

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer {
                                                alpha = 0.30f
                                                compositingStrategy = CompositingStrategy.Offscreen
                                            },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(1.6.dp)
                                                .background(solidGold)
                                        )

                                        QueueHubMiniLogo(
                                            tint = solidGold,
                                            modifier = Modifier.size(12.dp).offset(x = (-0.8).dp)
                                        )
                                    }
                                }
                            }
                            is RideRowItem.RideRow -> {
                                val ride = rowItem.ride
                                val emoji = park.getEmojiForRide(ride.name)
                                val haptic = LocalHapticFeedback.current
                                val holdProgress = remember(ride.name) { Animatable(0f) }
                                val latestRide by rememberUpdatedState(ride)
                                val latestOnRideDetailOpen by rememberUpdatedState(onRideDetailOpen)
                                val animAlpha = remember(ride.name, lastUpdated) { Animatable(0f) }
                                val animOffsetY = remember(ride.name, lastUpdated) { Animatable(30f) }
                                LaunchedEffect(ride.name, lastUpdated) {
                                    delay((index * 40).milliseconds)
                                    launch { animAlpha.animateTo(1f, spring(stiffness = Spring.StiffnessLow)) }
                                    launch { animOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().graphicsLayer(alpha = animAlpha.value, translationY = animOffsetY.value)
                                        .clip(RoundedCornerShape(12.dp))
                                        .drawBehind {
                                            drawRect(color = Color(0xFF1E2135))
                                            val p = holdProgress.value
                                            if (p > 0f) {
                                                drawRect(
                                                    color = Color(0xFFFFD54F).copy(alpha = 0.25f),
                                                    size = Size(size.width * p.coerceIn(0f, 1f), size.height)
                                                )
                                            }
                                        }
                                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                        .pointerInput(ride.name) {
                                            val touchSlop = viewConfiguration.touchSlop
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val downPos = down.position
                                                var triggered = false
                                                val timerJob: Job = coroutineScope.launch {
                                                    holdProgress.snapTo(0f)
                                                    holdProgress.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = tween(
                                                            durationMillis = 1000,
                                                            easing = LinearEasing
                                                        )
                                                    )
                                                    if (!triggered) {
                                                        triggered = true
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        latestOnRideDetailOpen(latestRide)
                                                        holdProgress.snapTo(0f)
                                                    }
                                                }
                                                try {
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                        if (triggered) {
                                                            change.consume()
                                                            if (!change.pressed) break
                                                            continue
                                                        }
                                                        if (!change.pressed) break
                                                        if ((change.position - downPos).getDistance() > touchSlop) break
                                                    }
                                                } finally {
                                                    timerJob.cancel()
                                                    if (!triggered) {
                                                        coroutineScope.launch {
                                                            holdProgress.animateTo(0f, animationSpec = tween(140))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        .padding(start = if (rowItem.distanceText != null) 6.dp else 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
                                        .semantics(mergeDescendants = true) {
                                            val statusText = when (ride.status) {
                                                RideStatus.OPERATING, RideStatus.FULL -> "${ride.waitTime} minutos de espera"
                                                RideStatus.DOWN -> TranslationProvider.translate("STATUS_DOWN", currentLang)
                                                RideStatus.NOT_OPERATING -> TranslationProvider.translate("STATUS_NOT_OPERATING", currentLang)
                                                RideStatus.REFURBISHMENT -> TranslationProvider.translate("STATUS_REFURBISHMENT", currentLang)
                                                RideStatus.CLOSED_TODAY -> TranslationProvider.translate("STATUS_CLOSED_TODAY", currentLang)
                                                RideStatus.CLOSED -> TranslationProvider.translate("CERRADA", currentLang)
                                                else -> "Sin datos"
                                            }
                                            val distText = if (rowItem.distanceText != null) ". A ${rowItem.distanceText}" else ""
                                            val subtext = if (rowItem.displaySubtext != null) ". ${rowItem.displaySubtext}" else ""
                                            
                                            contentDescription = "${simplifyRideName(ride.name, park)}$subtext. $statusText$distText"
                                            
                                            customActions = listOf(
                                                CustomAccessibilityAction(
                                                    label = TranslationProvider.translate("WIDGET_ADD_FAV", currentLang)
                                                ) {
                                                    coroutineScope.launch {
                                                        WarnerWidget.refreshData(context)
                                                    }
                                                    true
                                                },
                                                CustomAccessibilityAction(
                                                    label = TranslationProvider.translate("RIDE_DETAIL_OPEN_ACTION", currentLang)
                                                ) {
                                                    latestOnRideDetailOpen(latestRide)
                                                    true
                                                }
                                            )
                                        },
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (rowItem.distanceText != null) {
                                        Text(
                                            text = rowItem.distanceText,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFD54F),
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(52.dp).padding(end = 4.dp).clearAndSetSemantics { }
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        if (emoji.startsWith("RES:")) {
                                            val resName = emoji.substring(4)
                                            @Suppress("DiscouragedApi", "LocalContextResourcesRead")
                                            val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
                                            if (resId != 0) {
                                                Image(
                                                    painter = painterResource(id = resId),
                                                    contentDescription = null,
                                                    modifier = Modifier.padding(end = 8.dp).size(20.dp).clearAndSetSemantics { }
                                                )
                                            } else {
                                                Text(text = "🎢", fontSize = 16.sp, modifier = Modifier.padding(end = 8.dp).clearAndSetSemantics { })
                                            }
                                        } else {
                                            Text(text = emoji, fontSize = 16.sp, modifier = Modifier.padding(end = 8.dp).clearAndSetSemantics { })
                                        }
                                        Column {
                                            Text(text = simplifyRideName(ride.name, park), fontWeight = FontWeight.SemiBold, color = Color.White, fontSize = 12.sp, modifier = Modifier.clearAndSetSemantics { })
                                            if (rowItem.displaySubtext != null) Text(text = rowItem.displaySubtext, fontSize = 9.sp, color = Color(0xFFFFD54F).copy(alpha = 0.6f), fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp).clearAndSetSemantics { })
                                        }
                                    }
                                    when (ride.status) {
                                        RideStatus.OPERATING, RideStatus.FULL -> {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.padding(start = 8.dp)) {
                                                if (ride.isHighWait) Image(painter = painterResource(id = R.drawable.ic_high_wait), null, modifier = Modifier.size(16.dp).padding(end = 4.dp).clearAndSetSemantics { })
                                                Text(text = "${ride.waitTime} min", fontWeight = FontWeight.Bold, color = if (ride.isHighWait) Color(0xFFFF5252) else Color(0xFF69F0AE), fontSize = 12.sp, modifier = Modifier.clearAndSetSemantics { })
                                            }
                                        }
                                        RideStatus.DOWN, RideStatus.NOT_OPERATING -> {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.padding(start = 8.dp)) {
                                                val textKey = if (ride.status == RideStatus.DOWN) "STATUS_DOWN" else "STATUS_NOT_OPERATING"
                                                Text(text = TranslationProvider.translate(textKey, currentLang), fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F), fontSize = 9.sp, modifier = Modifier.clearAndSetSemantics { })
                                            }
                                        }
                                        RideStatus.REFURBISHMENT -> {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.padding(start = 8.dp)) {
                                                Text(text = TranslationProvider.translate("STATUS_REFURBISHMENT", currentLang), fontWeight = FontWeight.Bold, color = Color(0xFF90A4AE), fontSize = 9.sp, modifier = Modifier.clearAndSetSemantics { })
                                            }
                                        }
                                        RideStatus.CLOSED_TODAY -> {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.padding(start = 8.dp)) {
                                                Text(text = TranslationProvider.translate("STATUS_CLOSED_TODAY", currentLang), fontWeight = FontWeight.Bold, color = Color(0xFFFF5252), fontSize = 9.sp, modifier = Modifier.clearAndSetSemantics { })
                                            }
                                        }
                                        RideStatus.CLOSED -> {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.padding(start = 8.dp)) {
                                                Text(text = TranslationProvider.translate("CERRADA", currentLang), fontWeight = FontWeight.Bold, color = Color(0xFFFF5252), fontSize = 11.sp, modifier = Modifier.clearAndSetSemantics { })
                                            }
                                        }
                                        RideStatus.NO_DATA -> {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.padding(start = 8.dp)) {
                                                Text(text = "—", fontWeight = FontWeight.Bold, color = Color(0xFF989DB0), fontSize = 12.sp, modifier = Modifier.clearAndSetSemantics { })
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
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Powered by Themeparks.wiki",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFFD54F).copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "${TranslationProvider.translate("ACTUALIZADO", currentLang)}$lastUpdated",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF989DB0),
                        letterSpacing = 0.5.sp
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showScrollToTop,
                    enter = fadeIn(animationSpec = tween(250)) + scaleIn(animationSpec = spring(stiffness = Spring.StiffnessLow)),
                    exit = fadeOut(animationSpec = tween(200)) + scaleOut(animationSpec = tween(200)),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Box(
                        modifier = Modifier
                            .height(26.dp)
                            .width(42.dp)
                            .shadow(4.dp, RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E2135), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                coroutineScope.launch {
                                    if (listState.firstVisibleItemIndex > 5) {
                                        listState.scrollToItem(5)
                                    }
                                    listState.animateScrollToItem(0)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Volver al inicio",
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showHistoryEasterEgg) {
        HistoryDialog(
            park = displayedPark,
            currentLanguage = currentLang,
            initialPosition = logoScreenPosition,
            logoRes = displayedPark.logoRes,
            onDismissRequest = { showHistoryEasterEgg = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsDialog(
    show: Boolean, onDismissRequest: () -> Unit, park: ThemePark, rides: List<Ride>, activeAlerts: List<AlertEntity>, currentLang: AppLanguage,
    onAddAlert: (AlertEntity) -> Unit, onDeleteAlert: (String) -> Unit, onClearParkAlerts: (String) -> Unit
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

    var showGuide by remember { mutableStateOf(false) }
    var alertToEdit by remember { mutableStateOf<AlertEntity?>(null) }
    val closedRides = remember(rides) { 
        rides.filter { !it.isOpen && it.status != RideStatus.NO_DATA }
            .sortedBy { simplifyRideName(it.name, park) } 
    }
    var selectedRideOpening by remember(park.id) { mutableStateOf<Ride?>(null) }
    var openingDropdownExpanded by remember { mutableStateOf(false) }
    val openRides = remember(rides) { rides.filter { it.isOpen }.sortedBy { simplifyRideName(it.name, park) } }
    var selectedRideWait by remember(park.id) { mutableStateOf<Ride?>(null) }
    var waitDropdownExpanded by remember { mutableStateOf(false) }
    var waitTimeThreshold by remember { mutableIntStateOf(15) }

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
                // Tirador personalizado
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                        .align(Alignment.CenterHorizontally)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = TranslationProvider.translate("NOTIF_SETTINGS_TITLE", currentLang),
                            color = Color(0xFFFFD54F),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        IconButton(onClick = { showGuide = !showGuide }) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = if (showGuide) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showGuide,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .background(Color(0xFF1E2135), RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(16.dp)
                        ) {
                            Text(
                                text = TranslationProvider.translate("NOTIF_GUIDE_TITLE", currentLang),
                                color = Color(0xFFFFD54F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Text(
                                text = TranslationProvider.translate("NOTIF_GUIDE_BODY", currentLang),
                                color = Color(0xFFE6E1E5),
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    if (!showGuide) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = TranslationProvider.translate("NOTIF_WHEN_OPEN", currentLang),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1E2135))
                                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                    .clickable { if (closedRides.isNotEmpty()) openingDropdownExpanded = true }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (selectedRideOpening != null) simplifyRideName(selectedRideOpening!!.name, park) else TranslationProvider.translate("NOTIF_SELECT_RIDE", currentLang),
                                    color = if (selectedRideOpening != null) Color.White else Color.White.copy(alpha = 0.4f),
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                                Icon(Icons.Default.ArrowDropDown, null, tint = Color(0xFFFFD54F))
                            }
                            DropdownMenu(
                                expanded = openingDropdownExpanded,
                                onDismissRequest = { openingDropdownExpanded = false },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .background(Color(0xFF1E2135))
                                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                    .fillMaxWidth(0.8f)
                            ) {
                                val scrollState = rememberScrollState()
                                val scrollFraction by remember {
                                    derivedStateOf {
                                        if (scrollState.maxValue > 0) scrollState.value.toFloat() / scrollState.maxValue else 0f
                                    }
                                }

                                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(scrollState)
                                            .padding(end = 8.dp)
                                    ) {
                                        closedRides.forEach { ride ->
                                            DropdownMenuItem(
                                                text = { Text(simplifyRideName(ride.name, park), color = Color.White, fontSize = 13.sp) },
                                                onClick = {
                                                    selectedRideOpening = ride
                                                    openingDropdownExpanded = false
                                                    onAddAlert(AlertEntity(rideId = ride.id.toString(), rideName = ride.name, parkId = park.id, type = AlertType.OPENING, lastStateOpen = false))
                                                }
                                            )
                                        }
                                    }

                                    if (closedRides.size > 5) {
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

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = TranslationProvider.translate("NOTIF_WAIT_BELOW", currentLang),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            IconButton(
                                onClick = { if (waitTimeThreshold > 5) waitTimeThreshold -= 5 },
                                modifier = Modifier
                                    .background(Color(0xFF1E2135), CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.05f), CircleShape)
                                    .size(36.dp)
                            ) { Text("-", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 20.sp) }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                                val thresholdStr = waitTimeThreshold.toString()
                                thresholdStr.forEach { char ->
                                    AnimatedContent(
                                        targetState = char,
                                        transitionSpec = {
                                            if (thresholdStr.length > initialState.toString().length || (thresholdStr.length == initialState.toString().length && targetState > initialState)) {
                                                (slideInVertically { height -> height } + fadeIn()).togetherWith(slideOutVertically { height -> -height } + fadeOut())
                                            } else {
                                                (slideInVertically { height -> -height } + fadeIn()).togetherWith(slideOutVertically { height -> height } + fadeOut())
                                            }.using(SizeTransform(clip = false))
                                        },
                                        label = "WaitTimeDigitAnimation"
                                    ) { digit ->
                                        Text(text = digit.toString(), color = Color(0xFFFFD54F), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = TranslationProvider.translate("NOTIF_MINUTES", currentLang), color = Color(0xFFFFD54F), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                            }
                            IconButton(
                                onClick = { if (waitTimeThreshold < 120) waitTimeThreshold += 5 },
                                modifier = Modifier
                                    .background(Color(0xFF1E2135), CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.05f), CircleShape)
                                    .size(36.dp)
                            ) { Text("+", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1E2135))
                                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                    .clickable { if (openRides.isNotEmpty()) waitDropdownExpanded = true }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (selectedRideWait != null) simplifyRideName(selectedRideWait!!.name, park) else TranslationProvider.translate("NOTIF_SELECT_RIDE", currentLang),
                                    color = if (selectedRideWait != null) Color.White else Color.White.copy(alpha = 0.4f),
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                                Icon(Icons.Default.ArrowDropDown, null, tint = Color(0xFFFFD54F))
                            }
                            DropdownMenu(
                                expanded = waitDropdownExpanded,
                                onDismissRequest = { waitDropdownExpanded = false },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .background(Color(0xFF1E2135))
                                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                    .fillMaxWidth(0.8f)
                            ) {
                                val scrollState = rememberScrollState()
                                val scrollFraction by remember {
                                    derivedStateOf {
                                        if (scrollState.maxValue > 0) scrollState.value.toFloat() / scrollState.maxValue else 0f
                                    }
                                }

                                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(scrollState)
                                            .padding(end = 8.dp)
                                    ) {
                                        openRides.forEach { ride ->
                                            DropdownMenuItem(
                                                text = { Text(simplifyRideName(ride.name, park), color = Color.White, fontSize = 13.sp) },
                                                onClick = {
                                                    selectedRideWait = ride
                                                    waitDropdownExpanded = false
                                                    onAddAlert(AlertEntity(rideId = ride.id.toString(), rideName = ride.name, parkId = park.id, type = AlertType.WAIT_TIME, waitTimeThreshold = waitTimeThreshold))
                                                }
                                            )
                                        }
                                    }

                                    if (openRides.size > 5) {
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

                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = TranslationProvider.translate("NOTIF_ACTIVE_TITLE", currentLang),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (activeAlerts.isEmpty()) {
                            Text(
                                text = TranslationProvider.translate("NOTIF_NO_ALERTS", currentLang),
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            val listState = rememberLazyListState()

                            val scrollFraction by remember(activeAlerts.size) {
                                derivedStateOf {
                                    val layoutInfo = listState.layoutInfo
                                    val visibleItemsCount = layoutInfo.visibleItemsInfo.size
                                    val totalItemsCount = layoutInfo.totalItemsCount
                                    val firstVisibleItemIndex = listState.firstVisibleItemIndex

                                    val totalScrollableItems = (totalItemsCount - visibleItemsCount).coerceAtLeast(1)
                                    firstVisibleItemIndex.toFloat() / totalScrollableItems.toFloat()
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp)) {
                                LazyColumn(
                                    state = listState,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxWidth().padding(end = 8.dp)
                                ) {
                                    items(activeAlerts) { alert ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF1E2135))
                                                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                                .clickable { alertToEdit = alert }
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(text = simplifyRideName(alert.rideName, park), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text(
                                                    text = if (alert.type == AlertType.OPENING) TranslationProvider.translate("NOTIF_TYPE_OPEN", currentLang)
                                                    else "${TranslationProvider.translate("NOTIF_TYPE_WAIT", currentLang)} ${alert.waitTimeThreshold} min",
                                                    color = Color(0xFFFFD54F),
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Icon(imageVector = Icons_Default_ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                if (activeAlerts.size > 3) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .background(Color.White.copy(alpha = 0.05f), CircleShape)
                                    ) {
                                        val thumbHeightWeight = remember(activeAlerts.size) {
                                            derivedStateOf {
                                                val layoutInfo = listState.layoutInfo
                                                val visibleCount = layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
                                                (visibleCount.toFloat() / activeAlerts.size.toFloat()).coerceIn(0.1f, 1f)
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(thumbHeightWeight.value)
                                                .align(Alignment.TopCenter)
                                                .graphicsLayer {
                                                    val trackHeight = size.height / thumbHeightWeight.value
                                                    val scrollRange = trackHeight - size.height
                                                    translationY = scrollRange * scrollFraction.coerceIn(0f, 1f)
                                                }
                                                .background(Color(0xFFFFD54F).copy(alpha = 0.4f), CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { if (showGuide) showGuide = false else animateAndDismiss() },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(TranslationProvider.translate("NOTIF_ACCEPT", currentLang), color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                        if (!showGuide) {
                            Button(
                                onClick = { animateAndDismiss { onClearParkAlerts(park.id) } },
                                enabled = activeAlerts.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFF5252).copy(alpha = 0.2f),
                                    contentColor = Color(0xFFFF5252),
                                    disabledContainerColor = Color.White.copy(alpha = 0.1f),
                                    disabledContentColor = Color.White.copy(alpha = 0.4f)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(TranslationProvider.translate("NOTIF_CANCEL_ALL", currentLang), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Botón flotante circular de cerrar (X)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-12).dp, y = (-14).dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .background(Color(0xFF131524), CircleShape)
                    .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                    .clickable {
                        animateAndDismiss()
                    },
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

    if (alertToEdit != null) {
        EditAlertDialog(
            alert = alertToEdit,
            onDismissRequest = { alertToEdit = null },
            onDelete = {
                onDeleteAlert(it.rideId)
            },
            onSave = {
                onAddAlert(it)
            },
            currentLang = currentLang
        )
    }

}

@Composable
fun EditAlertDialog(
    alert: AlertEntity?,
    onDismissRequest: () -> Unit,
    onDelete: (AlertEntity) -> Unit,
    onSave: (AlertEntity) -> Unit,
    currentLang: AppLanguage
) {
    if (alert == null) return
    var tempThreshold by remember(alert) { mutableIntStateOf(alert.waitTimeThreshold ?: 15) }
    var isVisible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Animación de entrada al componerse
    LaunchedEffect(Unit) { isVisible = true }

    // Función para cerrar con animación de salida
    fun animateAndDismiss(action: () -> Unit = {}) {
        isVisible = false
        scope.launch {
            delay(400.milliseconds) // Tiempo de la animación de salida
            action()
            onDismissRequest()
        }
    }

    Dialog(
        onDismissRequest = { animateAndDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(tween(400)),
            exit = fadeOut(tween(400))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { animateAndDismiss() }, 
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = expandVertically(animationSpec = tween(500)) + fadeIn(animationSpec = tween(500)),
                    exit = shrinkVertically(animationSpec = tween(500)) + fadeOut(animationSpec = tween(500))
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.8f).clickable(enabled = false) {},
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF131524)),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = TranslationProvider.translate("EDIT_ALERT", currentLang), color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(16.dp))
                            val alertPark = ThemePark.entries.find { it.id == alert.parkId }
                            Text(text = simplifyRideName(alert.rideName, alertPark), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, textAlign = TextAlign.Center)
                            Text(text = if (alert.type == AlertType.OPENING) TranslationProvider.translate("NOTIF_TYPE_OPEN", currentLang) else TranslationProvider.translate("NOTIF_TYPE_WAIT", currentLang), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)

                            if (alert.type == AlertType.WAIT_TIME) {
                                Spacer(modifier = Modifier.height(20.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { if (tempThreshold > 5) tempThreshold -= 5 }, modifier = Modifier.background(Color(0xFF1E2135), CircleShape).border(1.dp, Color.White.copy(alpha = 0.05f), CircleShape).size(32.dp)) { Text("-", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        val tempStr = tempThreshold.toString()
                                        tempStr.forEach { char ->
                                            AnimatedContent(
                                                targetState = char,
                                                transitionSpec = {
                                                    if (tempStr.length > initialState.toString().length || (tempStr.length == initialState.toString().length && targetState > initialState)) {
                                                        (slideInVertically { height -> height } + fadeIn()).togetherWith(slideOutVertically { height -> -height } + fadeOut())
                                                    } else {
                                                        (slideInVertically { height -> -height } + fadeIn()).togetherWith(slideOutVertically { height -> height } + fadeOut())
                                                    }.using(SizeTransform(clip = false))
                                                },
                                                label = "TempThresholdDigitAnimation"
                                            ) { digit ->
                                                Text(text = digit.toString(), color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = "min", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    }
                                    IconButton(onClick = { if (tempThreshold < 120) tempThreshold += 5 }, modifier = Modifier.background(Color(0xFF1E2135), CircleShape).border(1.dp, Color.White.copy(alpha = 0.05f), CircleShape).size(32.dp)) { Text("+", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold) }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { animateAndDismiss { onDelete(alert) } }, 
                                    modifier = Modifier.weight(1f), 
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252).copy(alpha = 0.15f), contentColor = Color(0xFFFF5252)), 
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(TranslationProvider.translate("DELETE_ALERT", currentLang), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Button(
                                    onClick = { animateAndDismiss { onSave(alert.copy(waitTimeThreshold = if (alert.type == AlertType.WAIT_TIME) tempThreshold else null)) } }, 
                                    modifier = Modifier.weight(1f), 
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)), 
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(TranslationProvider.translate("NOTIF_ACCEPT", currentLang), color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

}

@Composable
fun UnitSelector(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(4.dp)
    ) {
        val tabWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = spring(stiffness = Spring.StiffnessLow),
            label = "unitIndicator"
        )

        // Indicador Deslizante
        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(x = indicatorOffset.roundToPx(), y = 0) }
                .width(tabWidth)
                .height(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFFFD54F))
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, text ->
                val isSelected = selectedIndex == index
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color.Black else Color.White.copy(alpha = 0.6f),
                    animationSpec = tween(durationMillis = 200),
                    label = "unitTextColor"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onOptionSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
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
fun ContactContent(selectedPark: ThemePark, currentLang: AppLanguage) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val contactScrollState = rememberScrollState()
    
    ScrollableContentWithIndicators(
        modifier = Modifier.fillMaxWidth(),
        scrollState = contactScrollState
    ) {
        Text(text = TranslationProvider.translate("CONTACT_OFFICIAL_TITLE", currentLang), color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), textAlign = TextAlign.Center)
        Text(text = String.format(TranslationProvider.translate("CONTACT_OFFICIAL_DESC", currentLang), selectedPark.displayName.replace(" ", "\u00A0")), color = Color(0xFFE6E1E5), fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp), textAlign = TextAlign.Center)
        
        val phoneInfo = TranslationProvider.translateInfoTab("phone", selectedPark, currentLang)
        val mailInfo = TranslationProvider.translateInfoTab("mail", selectedPark, currentLang)
        val globeInfo = TranslationProvider.translateInfoTab("globe", selectedPark, currentLang)
        
        val phoneValue = phoneInfo.body.split("\n\n").getOrNull(1)?.trim() ?: ""
        val mailValue = mailInfo.body.split("\n\n").getOrNull(1)?.trim() ?: ""
        val globeValue = globeInfo.body.split("\n\n").getOrNull(1)?.trim() ?: ""
        
        if (phoneValue.isNotEmpty()) {
            Text(text = TranslationProvider.translate("CONTACT_LABEL_PHONE", currentLang), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp))
            ContactRow(Icons.Default.Phone, phoneValue) {
                try { 
                    val dialIntent = Intent(Intent.ACTION_DIAL, "tel:${phoneValue.replace(" ", "")}".toUri())
                    context.startActivity(dialIntent) 
                } catch (_: Exception) {}
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        if (mailValue.isNotEmpty()) {
            Text(text = TranslationProvider.translate("CONTACT_LABEL_EMAIL", currentLang), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp))
            ContactRow(Icons.Default.Email, mailValue) {
                coroutineScope.launch {
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Text", mailValue)))
                }
                Toast.makeText(context, TranslationProvider.translate("CORREO_COPIADO", currentLang), Toast.LENGTH_SHORT).show()
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        if (globeValue.isNotEmpty()) {
            Text(text = TranslationProvider.translate("CONTACT_LABEL_WEB", currentLang), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp))
            ContactRow(Icons_Default_Language, globeValue) {
                try { 
                    val url = if (!globeValue.startsWith("http")) "https://$globeValue" else globeValue
                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                } catch (_: Exception) {}
            }
        }
        
        val appName = selectedPark.officialAppName
        val appPackage = selectedPark.playStorePackage
        if (!appName.isNullOrEmpty() && !appPackage.isNullOrEmpty()) {
            if (phoneValue.isNotEmpty() || mailValue.isNotEmpty() || globeValue.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
            }
            Text(text = TranslationProvider.translate("CONTACT_LABEL_APP", currentLang), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp))
            ContactRow(Icons_Default_PlayStore, appName) {
                try {
                    val playStoreIntent = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$appPackage".toUri())
                    context.startActivity(playStoreIntent)
                } catch (_: Exception) {}
            }
        }
    }
}

@Composable
fun HelpContent(currentLang: AppLanguage) {
    val context = LocalContext.current
    var activeTabInDialog by remember { mutableIntStateOf(0) }
    
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        SlidingTabSelector(
            options = listOf(
                TranslationProvider.translate("GLANCE_WIDGET", currentLang),
                TranslationProvider.translate("SEGUNDO_PLANO", currentLang)
            ),
            selectedIndex = activeTabInDialog,
            onOptionSelected = { activeTabInDialog = it }
        )
        
        val helpScrollState = rememberScrollState()
        ScrollableContentWithIndicators(
            modifier = Modifier.fillMaxWidth(),
            scrollState = helpScrollState
        ) {
            AnimatedContent(
                targetState = activeTabInDialog,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(animationSpec = tween(300)) { width -> width } + fadeIn(animationSpec = tween(300)))
                            .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { width -> -width } + fadeOut(animationSpec = tween(300)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(300)) { width -> -width } + fadeIn(animationSpec = tween(300)))
                            .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { width -> width } + fadeOut(animationSpec = tween(300)))
                    }
                },
                modifier = Modifier.animateContentSize(),
                label = "HowToTab"
            ) { tab ->
                if (tab == 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = TranslationProvider.translate("INSTALAR_GLANCE", currentLang), color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), textAlign = TextAlign.Center)
                        Text(text = TranslationProvider.translate("COMO_INSTALAR", currentLang), color = Color(0xFFE6E1E5), fontSize = 14.sp, lineHeight = 20.sp)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = TranslationProvider.translate("OPTIMIZACION_BATERIA", currentLang), color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), textAlign = TextAlign.Center)
                        Text(text = TranslationProvider.translate("COMO_OPTIMIZAR", currentLang), color = Color(0xFFE6E1E5), fontSize = 13.sp, lineHeight = 18.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = "package:${context.packageName}".toUri() }
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.15f), contentColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(TranslationProvider.translate("ABRIR_AJUSTES", currentLang), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmartWatchContent(currentLang: AppLanguage) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = TranslationProvider.translate("SMARTWATCH_APP_TITLE", currentLang),
            color = Color(0xFFFFD54F),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            textAlign = TextAlign.Center
        )
        val scrollState = rememberScrollState()
        ScrollableContentWithIndicators(
            modifier = Modifier.fillMaxWidth(),
            scrollState = scrollState
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = TranslationProvider.translate("SMARTWATCH_APP_BODY", currentLang),
                    color = Color(0xFFE6E1E5),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFF1E2135))
                        .border(2.dp, Color(0xFFFFD54F).copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.wearosapp_captura),
                        contentDescription = "WearOS App Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun DeveloperSettingsContent(
    currentLang: AppLanguage,
    isNotifEnabled: Boolean,
    onNotifEnabledChange: (Boolean) -> Unit,
    isAnnouncementsEnabled: Boolean,
    onAnnouncementsEnabledChange: (Boolean) -> Unit,
    isLocationEnabled: Boolean,
    onLocationRequest: () -> Unit,
    onLocationDisable: () -> Unit,
    tempUnit: String,
    onTempUnitChange: (String) -> Unit,
    distUnit: String,
    onDistUnitChange: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    var activeTabInDeveloper by remember { mutableIntStateOf(0) }
    
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        SlidingTabSelector(
            options = listOf(
                TranslationProvider.translate("TAB_ABOUT_APP", currentLang),
                TranslationProvider.translate("TAB_CREDITS", currentLang)
            ),
            selectedIndex = activeTabInDeveloper,
            onOptionSelected = { activeTabInDeveloper = it }
        )
        
        val devScrollState = rememberScrollState()
        LaunchedEffect(activeTabInDeveloper) {
            devScrollState.scrollTo(0)
        }
        ScrollableContentWithIndicators(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            scrollState = devScrollState
        ) {
            AnimatedContent(
                targetState = activeTabInDeveloper,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(animationSpec = tween(300)) { width -> width } + fadeIn(animationSpec = tween(300)))
                            .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { width -> -width } + fadeOut(animationSpec = tween(300)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(300)) { width -> -width } + fadeIn(animationSpec = tween(300)))
                            .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { width -> width } + fadeOut(animationSpec = tween(300)))
                    }
                },
                modifier = Modifier.animateContentSize(),
                label = "DeveloperTab"
            ) { tab ->
                if (tab == 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = TranslationProvider.translate("ABOUT_TITLE", currentLang), color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), textAlign = TextAlign.Center)
                        Text(text = TranslationProvider.translate("ABOUT_DEVELOPER", currentLang), color = Color(0xFFE6E1E5), fontSize = 14.sp, textAlign = TextAlign.Center)
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val uri = "https://www.instagram.com/queue_hub/".toUri()
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    intent.setPackage("com.instagram.android")
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logoinstagramblanco),
                                contentDescription = "Instagram",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "queue_hub",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f)).clickable {
                            coroutineScope.launch {
                                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Email", "queuehub.inc@gmail.com")))
                            }
                            Toast.makeText(context, "Correo copiado", Toast.LENGTH_SHORT).show()
                        }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(imageVector = Icons.Default.Email, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "queuehub.inc@gmail.com", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = TranslationProvider.translate("ABOUT_DESC", currentLang), color = Color(0xFFE6E1E5), fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = TranslationProvider.translate("NOTIFICATIONS_SETTINGS", currentLang).replace(" ", "   "),
                                color = Color(0xFFFFD54F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                            Switch(
                                checked = isNotifEnabled,
                                onCheckedChange = onNotifEnabledChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFFFFD54F),
                                    checkedTrackColor = Color(0xFFFFD54F).copy(alpha = 0.4f),
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = Color.Gray.copy(alpha = 0.4f)
                                )
                            )
                        }
                        Text(
                            text = TranslationProvider.translate("NOTIF_ABOUT_DESC", currentLang),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = TranslationProvider.translate("ANNOUNCEMENTS_SETTINGS", currentLang),
                                color = Color(0xFFFFD54F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f).padding(start = 10.dp, end = 8.dp)
                            )
                            Switch(
                                checked = isAnnouncementsEnabled,
                                onCheckedChange = onAnnouncementsEnabledChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFFFFD54F),
                                    checkedTrackColor = Color(0xFFFFD54F).copy(alpha = 0.4f),
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = Color.Gray.copy(alpha = 0.4f)
                                )
                            )
                        }
                        Text(
                            text = TranslationProvider.translate("ANNOUNCEMENTS_ABOUT_DESC", currentLang),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = TranslationProvider.translate("LOCATION_SETTINGS_TITLE", currentLang).replace(" ", "   "),
                                color = Color(0xFFFFD54F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                            Switch(
                                checked = isLocationEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) onLocationRequest() else onLocationDisable()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFFFFD54F),
                                    checkedTrackColor = Color(0xFFFFD54F).copy(alpha = 0.4f),
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = Color.Gray.copy(alpha = 0.4f)
                                )
                            )
                        }
                        Text(
                            text = TranslationProvider.translate("LOCATION_ABOUT_DESC", currentLang),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = TranslationProvider.translate("LOCATION_PRIVACY_NOTICE_SHORT", currentLang),
                            color = Color(0xFFFFD54F),
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = TranslationProvider.translate("TEMP_SETTINGS_TITLE", currentLang).replace(" ", "   "),
                                color = Color(0xFFFFD54F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                            UnitSelector(
                                options = listOf(
                                    TranslationProvider.translate("TEMP_UNIT_C", currentLang),
                                    TranslationProvider.translate("TEMP_UNIT_F", currentLang)
                                ),
                                selectedIndex = if (tempUnit == "C") 0 else 1,
                                onOptionSelected = { idx -> onTempUnitChange(if (idx == 0) "C" else "F") },
                                modifier = Modifier.width(120.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = TranslationProvider.translate("DIST_SETTINGS_TITLE", currentLang).replace(" ", "   "),
                                color = Color(0xFFFFD54F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                            UnitSelector(
                                options = listOf(
                                    TranslationProvider.translate("DIST_UNIT_KM", currentLang),
                                    TranslationProvider.translate("DIST_UNIT_MI", currentLang)
                                ),
                                selectedIndex = if (distUnit == "KM") 0 else 1,
                                onOptionSelected = { idx -> onDistUnitChange(if (idx == 0) "KM" else "MI") },
                                modifier = Modifier.width(120.dp)
                            )
                        }
                    }
                } else {
                    val uriHandler = LocalUriHandler.current
                    val creditSources = remember {
                        listOf(
                            CreditSourceItem("themeparks.wiki", "https://themeparks.wiki", "CREDITS_DESC_THEMEPARKS"),
                            CreditSourceItem("park.fan", "https://park.fan", "CREDITS_DESC_PARKFAN"),
                            CreditSourceItem("coasterpedia.net", "https://coasterpedia.net", "CREDITS_DESC_COASTERPEDIA"),
                            CreditSourceItem("wikidata.org", "https://www.wikidata.org", "CREDITS_DESC_WIKIDATA"),
                            CreditSourceItem("commons.wikimedia.org", "https://commons.wikimedia.org", "CREDITS_DESC_COMMONS"),
                            CreditSourceItem("open-meteo.com", "https://open-meteo.com", "CREDITS_DESC_OPENMETEO"),
                            CreditSourceItem("openstreetmap.org", "https://www.openstreetmap.org", "CREDITS_DESC_OSM"),
                            CreditSourceItem("AdGuard DNS", "https://adguard-dns.io", "CREDITS_DESC_ADGUARD")
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = TranslationProvider.translate("TAB_CREDITS", currentLang),
                            color = Color(0xFFFFD54F),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                            textAlign = TextAlign.Center
                        )
                        creditSources.forEach { source ->
                            CreditLinkCard(
                                domain = source.domain,
                                description = TranslationProvider.translate(source.descriptionKey, currentLang),
                                onClick = {
                                    try {
                                        uriHandler.openUri(source.url)
                                    } catch (_: Exception) {
                                        // Ignorar si no hay navegador disponible
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class CreditSourceItem(
    val domain: String,
    val url: String,
    val descriptionKey: String
)

@Composable
private fun CreditLinkCard(
    domain: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = domain,
                color = Color(0xFFFFD54F),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                color = Color(0xFFE6E1E5).copy(alpha = 0.85f),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = domain,
            tint = Color(0xFFFFD54F).copy(alpha = 0.8f),
            modifier = Modifier.size(16.dp)
        )
    }
}

data class BottomNavItem(
    val id: String,
    val title: String,
    val icon: @Composable (isSelected: Boolean) -> Unit,
    val isSelected: Boolean = false,
    val badgeCount: Int = 0,
    val isPrimary: Boolean = true,
    val onClick: () -> Unit
)

@Composable
fun QueueHubMiniLogo(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFFFFD54F)
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.6.dp.toPx()
        val radius = (size.minDimension - strokeWidth) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Circulo Q
        drawCircle(
            color = tint,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // Rabillo de la Q
        val tailStart = Offset(center.x + radius * 0.45f, center.y + radius * 0.45f)
        val tailEnd = Offset(center.x + radius * 0.95f, center.y + radius * 0.95f)
        drawLine(
            color = tint,
            start = tailStart,
            end = tailEnd,
            strokeWidth = strokeWidth * 1.2f,
            cap = StrokeCap.Round
        )

        // Centro/eje
        drawCircle(
            color = tint,
            radius = strokeWidth * 0.7f,
            center = center
        )

        // Aguja minutero
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x, center.y - radius * 0.60f),
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )

        // Aguja horaria
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x + radius * 0.42f, center.y - radius * 0.25f),
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun QueueHubDecoratedDivider(
    modifier: Modifier = Modifier,
    alpha: Float = 0.30f,
    solidColor: Color = Color(0xFFFFD54F)
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 0.dp)
            .graphicsLayer {
                this.alpha = alpha
                compositingStrategy = CompositingStrategy.Offscreen
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        QueueHubMiniLogo(
            tint = solidColor,
            modifier = Modifier.size(14.dp).offset(x = 0.8.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.6.dp)
                .background(solidColor)
        )

        QueueHubMiniLogo(
            tint = solidColor,
            modifier = Modifier.size(14.dp).offset(x = (-0.8).dp)
        )
    }
}

@Composable
fun BottomUtilityNavigation(
    currentLang: AppLanguage,
    scheduleText: String? = null,
    isParkOpen: Boolean = true,
    isScheduleClosed: Boolean = false,
    activeTab: String? = null,
    isParkSheetOpen: Boolean = false,
    onScheduleClick: (() -> Unit)? = null,
    onParkSelectionClick: () -> Unit,
    onMapClick: () -> Unit,
    onAccessibilityClick: () -> Unit,
    onShowsClick: () -> Unit = {},
    onCountdownClick: () -> Unit = {},
    onContactClick: () -> Unit,
    onHowToClick: () -> Unit,
    onSmartWatchClick: () -> Unit,
    onCodeClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onTutorialsClick: () -> Unit = {}
) {
    var isDrawerExpanded by remember { mutableStateOf(false) }

    val leftItems = remember(currentLang, activeTab, isParkSheetOpen, onParkSelectionClick, onMapClick) {
        listOf(
            BottomNavItem(
                id = "park_selection",
                title = TranslationProvider.translate("NAV_PARKS", currentLang),
                isSelected = isParkSheetOpen,
                icon = { isSelected ->
                    Icon(
                        painter = painterResource(id = R.drawable.iconoparque),
                        contentDescription = "Parque",
                        tint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(26.dp)
                    )
                },
                onClick = {
                    isDrawerExpanded = false
                    onParkSelectionClick()
                }
            ),
            BottomNavItem(
                id = "map",
                title = TranslationProvider.translate("NAV_MAP", currentLang),
                isSelected = activeTab == "map",
                icon = { isSelected -> MapLocationIcon(isSelected = isSelected, modifier = Modifier.size(26.dp)) },
                onClick = {
                    isDrawerExpanded = false
                    onMapClick()
                }
            )
        )
    }

    val rightItems = remember(currentLang, activeTab, onAccessibilityClick, onShowsClick) {
        listOf(
            BottomNavItem(
                id = "accessibility",
                title = TranslationProvider.translate("NAV_ACCESSIBILITY", currentLang),
                isSelected = activeTab == "accessibility",
                icon = { isSelected ->
                    Icon(
                        painter = painterResource(id = R.drawable.iconoaccesibilidad),
                        contentDescription = TranslationProvider.translate("NAV_ACCESSIBILITY", currentLang),
                        tint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(26.dp)
                    )
                },
                onClick = {
                    isDrawerExpanded = false
                    onAccessibilityClick()
                }
            ),
            BottomNavItem(
                id = "shows",
                title = TranslationProvider.translate("NAV_SHOWS", currentLang),
                isSelected = activeTab == "shows",
                icon = { isSelected ->
                    Icon(
                        imageVector = Icons.Default.TheaterComedy,
                        contentDescription = TranslationProvider.translate("NAV_SHOWS", currentLang),
                        tint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(26.dp)
                    )
                },
                onClick = {
                    isDrawerExpanded = false
                    onShowsClick()
                }
            )
        )
    }

    val drawerRow1Items = remember(currentLang, activeTab, onContactClick, onHowToClick, onSmartWatchClick, onTutorialsClick) {
        listOf(
            BottomNavItem(
                id = "contact",
                title = TranslationProvider.translate("NAV_CONTACT", currentLang),
                isSelected = activeTab == "contact",
                icon = { isSelected -> UnifiedContactIcon(tint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.85f), modifier = Modifier.size(26.dp)) },
                onClick = {
                    isDrawerExpanded = false
                    onContactClick()
                }
            ),
            BottomNavItem(
                id = "howto",
                title = TranslationProvider.translate("NAV_INFO", currentLang),
                isSelected = activeTab == "howto",
                icon = { isSelected ->
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = TranslationProvider.translate("NAV_INFO", currentLang),
                        tint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                },
                onClick = {
                    isDrawerExpanded = false
                    onHowToClick()
                }
            ),
            BottomNavItem(
                id = "smartwatch",
                title = TranslationProvider.translate("NAV_SMARTWATCH", currentLang),
                isSelected = activeTab == "smartwatch",
                icon = { isSelected ->
                    Icon(
                        painter = painterResource(id = R.drawable.iconoreloj),
                        contentDescription = TranslationProvider.translate("NAV_SMARTWATCH", currentLang),
                        tint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                },
                onClick = {
                    isDrawerExpanded = false
                    onSmartWatchClick()
                }
            ),
            BottomNavItem(
                id = "tutorials",
                title = TranslationProvider.translate("NAV_TUTORIALS", currentLang),
                isSelected = false,
                icon = { isSelected ->
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = TranslationProvider.translate("NAV_TUTORIALS", currentLang),
                        tint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                },
                onClick = {
                    isDrawerExpanded = false
                    onTutorialsClick()
                }
            )
        )
    }

    val drawerRow2Items = remember(currentLang, activeTab, onCountdownClick, onCodeClick, onLanguageClick) {
        listOf(
            BottomNavItem(
                id = "countdown",
                title = TranslationProvider.translate("NAV_COUNTDOWN", currentLang),
                isSelected = activeTab == "countdown",
                icon = { isSelected ->
                    Icon(
                        painter = painterResource(id = R.drawable.ico_dias_para_256),
                        contentDescription = TranslationProvider.translate("NAV_COUNTDOWN", currentLang),
                        tint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                },
                onClick = {
                    isDrawerExpanded = false
                    onCountdownClick()
                }
            ),
            BottomNavItem(
                id = "code",
                title = TranslationProvider.translate("NAV_CODE", currentLang),
                isSelected = activeTab == "code",
                icon = { isSelected ->
                    Icon(
                        imageVector = Icons_Default_Code,
                        contentDescription = TranslationProvider.translate("NAV_CODE", currentLang),
                        tint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                },
                onClick = {
                    isDrawerExpanded = false
                    onCodeClick()
                }
            ),
            BottomNavItem(
                id = "language",
                title = when (currentLang) {
                    AppLanguage.ES -> "Idioma"
                    AppLanguage.EN -> "Language"
                    AppLanguage.FR -> "Langue"
                    AppLanguage.DE -> "Sprache"
                    AppLanguage.IT -> "Lingua"
                    AppLanguage.PT -> "Língua"
                    AppLanguage.NL -> "Taal"
                },
                isSelected = false,
                icon = { _ ->
                    Text(
                        text = currentLang.flag,
                        fontSize = 22.sp,
                        textAlign = TextAlign.Center
                    )
                },
                onClick = {
                    isDrawerExpanded = false
                    onLanguageClick()
                }
            )
        )
    }

    val calendarInteractionSource = remember { MutableInteractionSource() }
    val isCalendarPressed by calendarInteractionSource.collectIsPressedAsState()
    val isCalendarSelected = activeTab == "schedule" || isCalendarPressed

    val calAnimatedBgColor by animateColorAsState(
        targetValue = if (isCalendarSelected) Color(0xFFFFD54F).copy(alpha = 0.22f) else Color.Transparent,
        animationSpec = tween(durationMillis = 300),
        label = "CalendarBgAnimation"
    )

    val calAnimatedBorderColor by animateColorAsState(
        targetValue = if (isCalendarSelected) Color(0xFFFFD54F).copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(durationMillis = 300),
        label = "CalendarBorderAnimation"
    )

    val calAnimatedScale by animateFloatAsState(
        targetValue = if (isCalendarSelected) 1.02f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "CalendarScaleAnimation"
    )

    val logoRotation by animateFloatAsState(
        targetValue = if (isDrawerExpanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "LogoRotationAnimation"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(26.dp),
                    spotColor = Color(0xFFFFD54F).copy(alpha = 0.38f),
                    ambientColor = Color.Black.copy(alpha = 0.65f)
                )
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount < -8f) {
                            isDrawerExpanded = true
                        } else if (dragAmount > 8f) {
                            isDrawerExpanded = false
                        }
                    }
                },
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF131524).copy(alpha = 0.92f),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.20f),
                        Color(0xFFFFD54F).copy(alpha = 0.30f)
                    )
                )
            )
        ) {
            Column(modifier = Modifier.fillMaxWidth().animateContentSize()) {
                if (scheduleText != null && onScheduleClick != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 2.dp)
                            .scale(calAnimatedScale)
                            .clip(RoundedCornerShape(18.dp))
                            .background(calAnimatedBgColor)
                            .border(1.dp, calAnimatedBorderColor, RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = calendarInteractionSource,
                                indication = null
                            ) { onScheduleClick() }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "📅", fontSize = 15.sp, modifier = Modifier.padding(end = 8.dp))
                                AnimatedContent(targetState = scheduleText, transitionSpec = {
                                    (expandHorizontally(animationSpec = tween(500), expandFrom = Alignment.Start) + fadeIn(tween(300)))
                                        .togetherWith(shrinkHorizontally(animationSpec = tween(500), shrinkTowards = Alignment.End) + fadeOut(tween(300)))
                                }, label = "ScheduleTextTransition") { targetText ->
                                    Text(
                                        text = targetText,
                                        color = if (isScheduleClosed || !isParkOpen) Color(0xFFFF5252) else Color(0xFFFFD54F),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        softWrap = false
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons_Default_ChevronRight,
                                contentDescription = null,
                                tint = if (isCalendarSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    QueueHubDecoratedDivider(
                        alpha = 0.30f,
                        solidColor = Color(0xFFFFD54F)
                    )
                }

                // Fila Principal de Navegación (Siempre en la parte superior del módulo de botones)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Botones de la izquierda
                    leftItems.forEachIndexed { index, item ->
                        key(item.id) {
                            BottomNavItemCell(item = item, index = index)
                        }
                    }

                    // Botón Central del Logo Real (Disparador del Cajón) sin texto
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        val logoBgColor by animateColorAsState(
                            targetValue = if (isDrawerExpanded) Color(0xFFFFD54F).copy(alpha = 0.25f) else Color(0xFF1B1E32),
                            animationSpec = tween(durationMillis = 300),
                            label = "LogoBgAnimation"
                        )
                        val logoBorderColor by animateColorAsState(
                            targetValue = if (isDrawerExpanded) Color(0xFFFFD54F) else Color(0xFFFFD54F).copy(alpha = 0.6f),
                            animationSpec = tween(durationMillis = 300),
                            label = "LogoBorderAnimation"
                        )
                        val logoScale by animateFloatAsState(
                            targetValue = if (isDrawerExpanded) 1.08f else 1.0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "LogoScaleAnimation"
                        )
                        Box(
                            modifier = Modifier
                                .scale(logoScale)
                                .size(60.dp) // Accessibility touch target
                                .semantics { contentDescription = "Menú principal" }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClickLabel = TranslationProvider.translate("OPEN_MENU", currentLang)
                                ) { isDrawerExpanded = !isDrawerExpanded },
                            contentAlignment = Alignment.Center
                        ) {
                            // Círculo Central con el Logo
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .shadow(
                                        elevation = if (isDrawerExpanded) 10.dp else 6.dp,
                                        shape = CircleShape,
                                        spotColor = Color(0xFFFFD54F).copy(alpha = 0.5f)
                                    )
                                    .clip(CircleShape)
                                    .background(logoBgColor)
                                    .border(1.5.dp, logoBorderColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.logoqhdorado),
                                    contentDescription = null, // Handled by onClickLabel
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize(0.80f)
                                        .clip(CircleShape)
                                        .graphicsLayer { rotationZ = logoRotation }
                                )
                            }

                            // Flecha Orbital Exterior: Recorre la circunferencia por la derecha de 12h a 6h sincronizada con el logo
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .graphicsLayer { rotationZ = logoRotation },
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier
                                        .offset(y = (-11).dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }

                    // Botones de la derecha
                    rightItems.forEachIndexed { index, item ->
                        key(item.id) {
                            BottomNavItemCell(item = item, index = index + leftItems.size + 1)
                        }
                    }
                }

                // Sección del Cajón Expandible (Aparece DEBAJO de la Fila Principal al deslizarse hacia arriba)
                AnimatedVisibility(
                    visible = isDrawerExpanded,
                    enter = expandVertically(expandFrom = Alignment.Top, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(250)),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(tween(200))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 6.dp)
                    ) {
                        QueueHubDecoratedDivider(
                            alpha = 0.25f,
                            solidColor = Color(0xFFFFD54F)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            drawerRow1Items.forEachIndexed { index, item ->
                                key(item.id) {
                                    BottomNavItemCell(item = item, index = index)
                                }
                            }
                        }

                        QueueHubDecoratedDivider(
                            alpha = 0.20f,
                            solidColor = Color(0xFFFFD54F)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            drawerRow2Items.forEachIndexed { index, item ->
                                key(item.id) {
                                    BottomNavItemCell(item = item, index = index + drawerRow1Items.size)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RowScope.BottomNavItemCell(
    item: BottomNavItem,
    modifier: Modifier = Modifier,
    index: Int = 0
) {
    val isSelected = item.isSelected

    var displayedTitle by remember { mutableStateOf(item.title) }

    LaunchedEffect(item.title) {
        if (displayedTitle != item.title) {
            delay((index * 60).milliseconds)
            displayedTitle = item.title
        }
    }

    val animatedBgColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFFFFD54F).copy(alpha = 0.22f) else Color.Transparent,
        animationSpec = tween(durationMillis = 300),
        label = "NavItemBgAnimation"
    )

    val animatedBorderColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFFFFD54F).copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(durationMillis = 300),
        label = "NavItemBorderAnimation"
    )

    val animatedScale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "NavItemScaleAnimation"
    )

    Box(
        modifier = modifier
            .weight(1f)
            .fillMaxHeight()
            .scale(animatedScale)
            .clip(RoundedCornerShape(22.dp))
            .background(animatedBgColor)
            .border(1.dp, animatedBorderColor, RoundedCornerShape(22.dp))
            .clickable(onClickLabel = item.title) { item.onClick() }
            .semantics { contentDescription = item.title },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 1.dp).clearAndSetSemantics { }
        ) {
            item.icon(isSelected)
            AnimatedContent(
                targetState = displayedTitle,
                transitionSpec = {
                    (expandHorizontally(animationSpec = tween(400), expandFrom = Alignment.Start) + fadeIn(tween(250)))
                        .togetherWith(shrinkHorizontally(animationSpec = tween(400), shrinkTowards = Alignment.End) + fadeOut(tween(250)))
                },
                label = "NavItemTitleTransition"
            ) { targetText ->
                Text(
                    text = targetText,
                    color = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.75f),
                    fontSize = 9.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = Outfit,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    lineHeight = 10.sp
                )
            }
        }
    }
}

@Composable
fun UnifiedContactIcon(modifier: Modifier = Modifier, tint: Color = Color.White) {
    Icon(
        painter = painterResource(id = R.drawable.ic_contact_custom),
        contentDescription = "Contact",
        modifier = modifier,
        tint = tint
    )
}

@Composable
fun MapLocationIcon(modifier: Modifier = Modifier, isSelected: Boolean = false) {
    val mapTint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.85f)
    val pinTint = if (isSelected) Color(0xFFFFD54F) else Color.White
    Box(modifier = modifier) {
        // Mapa al fondo
        Icon(
            imageVector = Icons_Default_Map,
            contentDescription = null,
            modifier = Modifier
                .size(22.dp)
                .align(Alignment.CenterStart)
                .offset(x = (-1).dp),
            tint = mapTint
        )
        
        // Máscara para el Pin (borde negro)
        Icon(
            imageVector = Icons.Default.Place,
            contentDescription = null,
            modifier = Modifier
                .size(17.dp)
                .align(Alignment.TopEnd)
                .offset(x = 1.dp, y = (-1).dp),
            tint = Color.Black.copy(alpha = 0.9f)
        )

        // Pin de localización al frente
        Icon(
            imageVector = Icons.Default.Place,
            contentDescription = null,
            modifier = Modifier
                .size(15.dp)
                .align(Alignment.TopEnd)
                .offset(y = (-1).dp),
            tint = pinTint
        )
    }
}

@Suppress("unused")
@Composable
fun BottomIconWrapper(icon: ImageVector, description: String, onClick: () -> Unit) {
    BottomIconWrapper(description, onClick) {
        Icon(imageVector = icon, contentDescription = description, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(26.dp))
    }
}

@Composable
fun BottomIconWrapper(description: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
            .clickable(onClickLabel = description) { onClick() }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun ContactRow(icon: ImageVector, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = value, color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }

}



fun getWeatherEmoji(code: Int?): String = when (code) {
    0 -> "☀️"; 1, 2 -> "⛅"; 3 -> "☁️"; 45, 48 -> "🌫️"; 51, 53, 55, 56, 57 -> "🌦️"; 61, 63, 65 -> "🌧️"; 66, 67 -> "🌨️"; 71, 73, 75, 77 -> "❄️"; 80, 81, 82 -> "🌧️"; 85, 86 -> "❄️"; 95, 96, 99 -> "⛈️"; else -> "☀️"
}

fun getCrowdLevelColor(level: String): Color {
    val upper = level.uppercase()
    return when {
        upper.contains("MUY BAJA") || upper.contains("VERY_LOW") || upper.contains("VACIO") || upper.contains("VACÍO") -> Color(0xFF00C853) // Verde Intenso (Bosque)
        upper.contains("BAJA") || upper.contains("LOW") -> Color(0xFFB2FF59)      // Verde Lima (Claro)
        upper.contains("EXTREME") || upper.contains("EXTREMA") -> Color(0xFFE040FB) // Púrpura
        upper.contains("MUY ALTA") || upper.contains("VERY_HIGH") -> Color(0xFFD32F2F) // Rojo Oscuro
        upper.contains("ALTA") || upper.contains("HIGH") -> Color(0xFFFF9100)    // Naranja brillante
        upper.contains("MODERATE") || upper.contains("MODERADA") || upper.contains("MEDIA") -> Color(0xFFFFD54F) // Amarillo (Moderate / Media)
        else -> Color(0x33989DB0)                                                // Gris translúcido (Sin datos)
    }

}

val Icons_Default_Language: ImageVector
    get() {
        if (languageVector != null) return languageVector!!
        languageVector = ImageVector.Builder(name = "Filled.Language", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveTo(6.47f, 22f, 11.99f, 22f); curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); reflectiveCurveTo(17.52f, 2f, 11.99f, 2f); close()
                moveTo(18.92f, 8f); horizontalLineTo(15.97f); curveTo(15.65f, 6.75f, 15.19f, 5.55f, 14.59f, 4.44f); curveTo(16.43f, 5.07f, 17.96f, 6.35f, 18.92f, 8f); close()
                moveTo(12f, 4.04f); curveTo(12.83f, 5.24f, 13.48f, 6.57f, 13.91f, 8f); horizontalLineTo(10.09f); curveTo(10.52f, 6.57f, 11.17f, 5.24f, 12f, 4.04f); close()
                moveTo(4.26f, 14f); curveTo(4.1f, 13.36f, 4f, 12.69f, 4f, 12f); reflectiveCurveTo(4.1f, 10.64f, 4.26f, 10f); horizontalLineTo(7.64f); curveTo(7.56f, 10.66f, 7.5f, 11.32f, 7.5f, 12f); reflectiveCurveTo(7.56f, 12.68f, 7.64f, 14f); horizontalLineTo(4.26f); close()
                moveTo(4.74f, 16f); horizontalLineTo(7.69f); curveTo(8.01f, 17.25f, 8.47f, 18.45f, 9.07f, 19.56f); curveTo(7.23f, 18.93f, 5.7f, 17.65f, 4.74f, 16f); close()
                moveTo(4.74f, 8f); curveTo(5.72f, 6.35f, 7.25f, 5.07f, 9.09f, 4.44f); curveTo(8.49f, 5.55f, 8.03f, 6.75f, 7.71f, 8f); horizontalLineTo(4.74f); close()
                moveTo(12f, 19.96f); curveTo(11.17f, 18.76f, 10.52f, 17.43f, 10.09f, 16f); horizontalLineTo(13.91f); curveTo(13.48f, 17.43f, 12.83f, 18.76f, 12f, 19.96f); close()
                moveTo(14.34f, 14f); horizontalLineTo(9.66f); curveTo(9.57f, 13.34f, 9.5f, 12.68f, 9.5f, 12f); reflectiveCurveTo(9.57f, 11.34f, 9.66f, 10f); horizontalLineTo(14.34f); curveTo(14.43f, 10.66f, 14.5f, 11.32f, 14.5f, 12f); reflectiveCurveTo(14.43f, 12.68f, 14.34f, 14f); close()
                moveTo(15.08f, 19.56f); curveTo(15.68f, 18.45f, 16.14f, 17.25f, 16.46f, 16f); horizontalLineTo(19.41f); curveTo(18.45f, 17.65f, 16.92f, 18.93f, 15.08f, 19.56f); close()
                moveTo(16.42f, 14f); curveTo(16.5f, 13.34f, 16.56f, 12.68f, 16.56f, 12f); reflectiveCurveTo(16.5f, 11.34f, 16.42f, 10f); horizontalLineTo(19.74f); curveTo(19.9f, 10.64f, 20f, 11.31f, 20f, 12f); reflectiveCurveTo(19.9f, 12.69f, 19.74f, 14f); horizontalLineTo(16.42f); close()
            }
        }.build()
        return languageVector!!
    }

val Icons_Default_Code: ImageVector
    get() {
        if (codeVector != null) return codeVector!!
        codeVector = ImageVector.Builder(name = "Filled.Code", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(9.4f, 16.6f); lineTo(4.8f, 12f); lineTo(9.4f, 7.4f); lineTo(8f, 6f); lineTo(2f, 12f); lineTo(8f, 18f); close()
                moveTo(14.6f, 16.6f); lineTo(19.2f, 12f); lineTo(14.6f, 7.4f); lineTo(16f, 6f); lineTo(22f, 12f); lineTo(16f, 18f); close()
            }
        }.build()
        return codeVector!!
    }

val Icons_Default_Map: ImageVector
    get() {
        if (mapVector != null) return mapVector!!
        mapVector = ImageVector.Builder(name = "Filled.Map", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(20.5f, 3f); lineToRelative(-0.16f, 0.03f); lineTo(15f, 5.1f); lineTo(9f, 3f); lineTo(3.36f, 4.9f); curveTo(3.15f, 4.97f, 3f, 5.15f, 3f, 5.38f); verticalLineTo(20.5f); curveToRelative(0f, 0.28f, 0.22f, 0.5f, 0.5f, 0.5f); lineToRelative(0.16f, -0.03f); lineTo(9f, 18.9f); lineToRelative(6f, 2.1f); lineToRelative(5.64f, -1.9f); curveToRelative(0.21f, -0.07f, 0.36f, -0.25f, 0.36f, -0.48f); verticalLineTo(3.5f); curveToRelative(0f, -0.28f, -0.22f, -0.5f, -0.5f, -0.5f); close()
                moveTo(15f, 19f); lineToRelative(-6f, -2.11f); verticalLineTo(5f); lineToRelative(6f, 2.11f); verticalLineTo(19f); close()
            }
        }.build()
        return mapVector!!
    }

val Icons_Default_ChevronRight: ImageVector
    get() {
        if (chevronRightVector != null) return chevronRightVector!!
        chevronRightVector = ImageVector.Builder(name = "Filled.ChevronRight", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.White)) { moveTo(10f, 6f); lineTo(8.59f, 7.41f); lineTo(13.17f, 12f); lineTo(8.59f, 16.59f); lineTo(10f, 18f); lineTo(16f, 12f); close() }
        }.build()
        return chevronRightVector!!
    }

val Icons_Default_ChevronLeft: ImageVector
    get() {
        if (chevronLeftVector != null) return chevronLeftVector!!
        chevronLeftVector = ImageVector.Builder(name = "Filled.ChevronLeft", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.White)) { moveTo(15.41f, 7.41f); lineTo(14f, 6f); lineTo(8f, 12f); lineTo(14f, 18f); lineTo(15.41f, 16.59f); lineTo(10.83f, 12f); close() }
        }.build()
        return chevronLeftVector!!
    }

val Icons_Default_PlayStore: ImageVector
    get() {
        if (playStoreVector != null) return playStoreVector!!
        playStoreVector = ImageVector.Builder(
            name = "Filled.PlayStore",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 512f,
            viewportHeight = 512f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(48f, 59.49f)
                verticalLineToRelative(393f)
                curveToRelative(0f, 2.7f, 3.23f, 4.31f, 7.37f, 3.07f)
                lineTo(260f, 256f)
                lineTo(55.37f, 56.42f)
                curveTo(50.84f, 52.88f, 48f, 55.49f, 48f, 59.49f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(345.8f, 174f)
                lineTo(89.22f, 32.64f)
                lineToRelative(-0.16f, -0.09f)
                curveToRelative(-4.42f, -2.4f, -8.62f, 3.58f, -5f, 7.06f)
                lineTo(285.19f, 231.93f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(84.08f, 472.39f)
                curveToRelative(-3.64f, 3.48f, 0.56f, 9.46f, 5f, 7.06f)
                lineToRelative(0.16f, -0.09f)
                lineTo(345.8f, 338f)
                lineToRelative(-60.61f, -57.95f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(449.38f, 231f)
                lineToRelative(-71.65f, -39.46f)
                lineTo(310.36f, 256f)
                lineToRelative(67.37f, 64.43f)
                lineTo(449.38f, 281f)
                curveToRelative(19.49f, -10.77f, 19.49f, -39.23f, 0f, -50f)
                close()
            }
        }.build()
        return playStoreVector!!
    }

private var mapVector: ImageVector? = null
private var languageVector: ImageVector? = null
private var playStoreVector: ImageVector? = null
private var codeVector: ImageVector? = null
private var chevronRightVector: ImageVector? = null
private var chevronLeftVector: ImageVector? = null

private fun mapSnapshotToBanner(snapshot: DataSnapshot): RemoteBanner {
    val isActive = when (val activeVal = snapshot.child("active").value) {
        is Boolean -> activeVal
        is String -> activeVal.lowercase() == "true"
        else -> false
    }
    return RemoteBanner(
        active = isActive,
        id = snapshot.child("id").getValue(String::class.java) ?: snapshot.key ?: "",
        messageEs = snapshot.child("message_es").getValue(String::class.java) ?: "",
        messageEn = snapshot.child("message_en").getValue(String::class.java) ?: "",
        messageFr = snapshot.child("message_fr").getValue(String::class.java) ?: "",
        messageDe = snapshot.child("message_de").getValue(String::class.java) ?: "",
        messageIt = snapshot.child("message_it").getValue(String::class.java) ?: "",
        messagePt = snapshot.child("message_pt").getValue(String::class.java) ?: "",
        messageNl = snapshot.child("message_nl").getValue(String::class.java) ?: "",
        type = snapshot.child("type").getValue(String::class.java) ?: "info",
        parkId = snapshot.child("park_id").getValue(String::class.java) ?: ""
    )
}

data class RemoteBanner(
    val active: Boolean = false,
    val id: String = "",
    val messageEs: String = "",
    val messageEn: String = "",
    val messageFr: String = "",
    val messageDe: String = "",
    val messageIt: String = "",
    val messagePt: String = "",
    val messageNl: String = "",
    val type: String = "info",
    val parkId: String = ""
)

@Composable
fun ScrollableContentWithIndicators(
    modifier: Modifier = Modifier,
    scrollState: ScrollState,
    horizontalPadding: Dp = 12.dp,
    topIndicatorPadding: Dp = 4.dp,
    bottomIndicatorPadding: Dp = 4.dp,
    endIndicatorPadding: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val canScroll by remember(scrollState) { derivedStateOf { scrollState.maxValue > 0 } }
    val isAtTop by remember(scrollState) { derivedStateOf { scrollState.value == 0 } }
    val isAtBottom by remember(scrollState) { derivedStateOf { scrollState.value == scrollState.maxValue } }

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
                modifier = Modifier.align(Alignment.TopEnd).padding(top = topIndicatorPadding, end = endIndicatorPadding)
            ) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    null,
                    tint = Color(0xFFFFD54F).copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }

            // Barra de Scroll (Thumb)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = endIndicatorPadding)
                    .width(2.dp)
                    .fillMaxHeight(0.6f) // Centrada sin ocupar la altura completa
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.2f) // Tamaño fijo del thumb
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
                modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = bottomIndicatorPadding, end = endIndicatorPadding)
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
fun SlidingTabSelector(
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

        // Indicador Deslizante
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

fun mapHasKey(map: Map<String, Color>, key: String): Boolean = map.containsKey(key)

fun formatHourRangeHelper(start: String?, end: String?, locale: Locale = Locale.getDefault(), parkTimeZone: String = "Europe/Madrid", specialStart: String? = null): String {
    if (start.isNullOrEmpty() || end.isNullOrEmpty()) return "Cerrado"
    try {
        val s = start.replace("Z", "+00:00"); val e = end.replace("Z", "+00:00")
        val z = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ZoneId.of(parkTimeZone) else null
        val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) DateTimeFormatter.ofPattern("HH:mm") else null
        
        val baseRange = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            "${ZonedDateTime.ofInstant(OffsetDateTime.parse(s).toInstant(), z!!).format(fmt)} - ${ZonedDateTime.ofInstant(OffsetDateTime.parse(e).toInstant(), z).format(fmt)}"
        } else {
            val sIn = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val sOut = SimpleDateFormat("HH:mm", locale).apply { timeZone = TimeZone.getTimeZone(parkTimeZone) }
            val dS = sIn.parse(s.substringBefore("+")); val dE = sIn.parse(e.substringBefore("+"))
            if (dS != null && dE != null) "${sOut.format(dS)} - ${sOut.format(dE)}" else "Abierto"
        }
        
        if (specialStart != null) {
            val ss = specialStart.replace("Z", "+00:00")
            val accessTime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ZonedDateTime.ofInstant(OffsetDateTime.parse(ss).toInstant(), z!!).format(fmt)
            } else {
                val sIn = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                val sOut = SimpleDateFormat("HH:mm", locale).apply { timeZone = TimeZone.getTimeZone(parkTimeZone) }
                sIn.parse(ss.substringBefore("+"))?.let { sOut.format(it) } ?: ""
            }
            if (accessTime.isNotEmpty()) return "$baseRange (Acceso $accessTime)"
        }
        return baseRange
    } catch (_: Exception) {}
    return "Abierto"
}

fun formatYearMonthTitle(ym: String, lang: AppLanguage): String {
    try {
        val pts = ym.split("-"); val m = pts[1].toInt()
        val names = listOf("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre")
        if (m in 1..12) return "${TranslationProvider.translateMonthName(names[m-1], lang)} ${pts[0]}"
    } catch (_: Exception) {}
    return ym
}

fun isTimeWithinHelper(now: Date, start: String?, end: String?): Boolean {
    if (start.isNullOrEmpty() || end.isNullOrEmpty()) return false
    try {
        val s = start.replace("Z", "+00:00"); val e = end.replace("Z", "+00:00")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nI = now.toInstant(); val sI = OffsetDateTime.parse(s).toInstant(); var eI = OffsetDateTime.parse(e).toInstant()
            if (eI.isBefore(sI)) eI = eI.plus(1, ChronoUnit.DAYS)
            return (nI == sI || nI.isAfter(sI)) && nI.isBefore(eI)
        } else {
            val sIn = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val dS = sIn.parse(s.substringBefore("+")); var dE = sIn.parse(e.substringBefore("+"))
            if (dS != null && dE != null) { if (dE.before(dS)) dE = Date(dE.time + 86400000); return (now == dS || now.after(dS)) && now.before(dE) }
        }
    } catch (_: Exception) {}
    return false
}

fun isTimeBeforeEndHelper(now: Date, end: String?): Boolean {
    if (end.isNullOrEmpty()) return false
    try {
        val e = end.replace("Z", "+00:00")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) return now.toInstant().isBefore(OffsetDateTime.parse(e).toInstant())
        val dE = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(e.substringBefore("+"))
        if (dE != null) return now.before(dE)
    } catch (_: Exception) {}
    return false
}

fun isTimeBeforeStartHelper(now: Date, start: String?): Boolean {
    if (start.isNullOrEmpty()) return false
    try {
        val s = start.replace("Z", "+00:00")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) return now.toInstant().isBefore(OffsetDateTime.parse(s).toInstant())
        val dS = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s.substringBefore("+"))
        if (dS != null) return now.before(dS)
    } catch (_: Exception) {}
    return false
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParkSelectionBottomSheet(
    onDismissRequest: () -> Unit,
    onParkSelected: (ThemePark) -> Unit,
    currentLang: AppLanguage,
    selectedPark: ThemePark,
    userLocation: GeoPoint? = null,
    distUnit: String = "KM",
    isSortedByDistance: Boolean = false,
    isDeviceGpsEnabled: Boolean = true,
    onToggleSortByDistance: () -> Unit = {}
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val context = LocalContext.current
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    var searchQuery by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    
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

    val filteredParks = remember(searchQuery, currentLang) {
        ThemePark.entries.filter { 
            it.displayName.contains(searchQuery, ignoreCase = true) || 
            TranslationProvider.translate(it.country, currentLang).contains(searchQuery, ignoreCase = true)
        }
    }
    
    val groupedParks = remember(filteredParks, currentLang) {
        groupAndSortParks(filteredParks, currentLang)
    }

    val parksByDistance = remember(filteredParks, userLocation, isSortedByDistance, isDeviceGpsEnabled) {
        if (isSortedByDistance && isDeviceGpsEnabled && userLocation != null) {
            sortParksByDistance(
                parks = filteredParks,
                userLat = userLocation.latitude,
                userLon = userLocation.longitude
            )
        } else {
            emptyList()
        }
    }

    val showDistanceList = isSortedByDistance && isDeviceGpsEnabled && userLocation != null

    LaunchedEffect(showDistanceList) {
        listState.scrollToItem(0)
    }

    // Estado para el desplazamiento visual del rebote (feedback de fin de lista)
    var overscrollOffset by remember { mutableFloatStateOf(0f) }
    val animatedOverscroll by animateFloatAsState(
        targetValue = overscrollOffset,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "overscrollAnimation"
    )

    // Solución para el bug de rebote constante en el ModalBottomSheet al llegar al final del scroll.
    // Consumimos el scroll que sobra al final (hacia abajo) para que no llegue al BottomSheet
    // y provoque un conflicto con su estado interno, pero generamos un efecto visual manual.
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Si el scroll es hacia arriba (dedo sube, lista baja hacia el final) y ya no hay más que consumir
                if (available.y < 0) {
                    // Acumulamos un pequeño porcentaje del scroll para el efecto visual (amortiguado al 10%)
                    overscrollOffset = (overscrollOffset + available.y * 0.1f).coerceAtLeast(-60f)
                    return Offset(0f, available.y)
                }
                // Si el usuario cambia de dirección hacia abajo mientras hay overscroll, lo reducimos
                if (available.y > 0 && overscrollOffset < 0f) {
                    overscrollOffset = (overscrollOffset + available.y).coerceAtMost(0f)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // Al soltar el dedo o terminar el lanzamiento, volvemos a la posición 0
                overscrollOffset = 0f
                return if (available.y < 0) available else Velocity.Zero
            }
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
                // Tirador personalizado
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                        .align(Alignment.CenterHorizontally)
                )

                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp)) {
                    Text(
                        text = TranslationProvider.translate("SELECCIONAR_PARQUE", currentLang),
                        color = Color(0xFFFFD54F),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text(TranslationProvider.translate("BUSCAR_PARQUE", currentLang), color = Color.White.copy(alpha = 0.4f)) },
                            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFFFFD54F)) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                { IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Close, null, tint = Color.White) } }
                            } else null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFFFD54F),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                                cursorColor = Color(0xFFFFD54F)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )

                        val sortByDistanceLabel = TranslationProvider.translate("PARK_SORT_BY_DISTANCE", currentLang)
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSortedByDistance) Color(0xFFFFD54F).copy(alpha = 0.2f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSortedByDistance) Color(0xFFFFD54F)
                                    else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable(onClick = onToggleSortByDistance)
                                .semantics {
                                    contentDescription = sortByDistanceLabel
                                    role = Role.Button
                                    selected = isSortedByDistance
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSortedByDistance) Icons.Default.MyLocation else Icons.Default.LocationSearching,
                                contentDescription = null,
                                tint = if (isSortedByDistance) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (isSortedByDistance && !isDeviceGpsEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFD54F).copy(alpha = 0.1f))
                                .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOff,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = TranslationProvider.translate("PARK_GPS_DISABLED_MSG", currentLang),
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = TranslationProvider.translate("PARK_OPEN_LOCATION_SETTINGS", currentLang),
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFFD54F))
                                    .clickable {
                                        try {
                                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        } catch (_: Exception) {}
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    } else if (isSortedByDistance && userLocation == null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFFFFD54F)
                            )
                            Text(
                                text = TranslationProvider.translate("PARK_LOCATION_FETCHING", currentLang),
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .nestedScroll(nestedScrollConnection)
                            .graphicsLayer { translationY = animatedOverscroll },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (showDistanceList) {
                            if (parksByDistance.isNotEmpty()) {
                                item(key = "header_distance") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp, start = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MyLocation,
                                            contentDescription = null,
                                            tint = Color(0xFFFFD54F),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = TranslationProvider.translate("PARK_SORTED_BY_DISTANCE_HEADER", currentLang).uppercase(),
                                            color = Color(0xFFFFD54F).copy(alpha = 0.85f),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 1.sp
                                        )
                                    }
                                }

                                items(parksByDistance, key = { "dist_${it.park.id}" }) { parkItem ->
                                    val targetPark = parkItem.park
                                    val countrySubtitle = "${targetPark.getCountryFlag()} ${TranslationProvider.translate(targetPark.country, currentLang)}".trim()
                                    val distanceLabel = if (parkItem.isInsidePark) null else formatParkDistance(parkItem.distanceMeters, distUnit)
                                    ParkSelectionRow(
                                        targetPark = targetPark,
                                        isSelected = selectedPark == targetPark,
                                        subtitle = countrySubtitle,
                                        distanceLabel = distanceLabel,
                                        isInsidePark = parkItem.isInsidePark,
                                        insideParkLabel = TranslationProvider.translate("PARK_YOU_ARE_HERE", currentLang),
                                        onClick = {
                                            scope.launch {
                                                isClosing = true
                                                delay(100.milliseconds)
                                                sheetState.hide()
                                                delay(200.milliseconds)
                                                onParkSelected(targetPark)
                                            }
                                        }
                                    )
                                }
                            }
                        } else {
                            groupedParks.forEach { entry ->
                                val country = entry.key
                                val parksInCountry = entry.value
                                item(key = "country_$country") {
                                    val flag = parksInCountry.firstOrNull()?.getCountryFlag() ?: ""
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp, start = 4.dp)
                                    ) {
                                        if (flag.isNotEmpty()) {
                                            Text(
                                                text = flag,
                                                fontSize = 14.sp,
                                                modifier = Modifier.padding(end = 6.dp)
                                            )
                                        }
                                        Text(
                                            text = country.uppercase(),
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 1.sp
                                        )
                                    }
                                }
                                
                                items(parksInCountry, key = { "grouped_${it.id}" }) { targetPark ->
                                    ParkSelectionRow(
                                        targetPark = targetPark,
                                        isSelected = selectedPark == targetPark,
                                        onClick = {
                                            scope.launch {
                                                isClosing = true
                                                delay(100.milliseconds)
                                                sheetState.hide()
                                                delay(200.milliseconds)
                                                onParkSelected(targetPark)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        
                        if (filteredParks.isEmpty()) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    Text(TranslationProvider.translate("SIN_RESULTADOS", currentLang), color = Color.White.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }
                }
            }

            // Botón flotante circular de cerrar (X)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-12).dp, y = (-14).dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .background(Color(0xFF131524), CircleShape)
                    .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                    .clickable {
                        scope.launch {
                            isClosing = true
                            delay(100.milliseconds)
                            sheetState.hide()
                            delay(200.milliseconds)
                            onDismissRequest()
                        }
                    },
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

@Composable
private fun ParkSelectionRow(
    targetPark: ThemePark,
    isSelected: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
    distanceLabel: String? = null,
    isInsidePark: Boolean = false,
    insideParkLabel: String = ""
) {
    val borderColor = when {
        isSelected -> Color(0xFFFFD54F).copy(alpha = 0.35f)
        isInsidePark -> Color(0xFF4CAF50).copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val backgroundColor = when {
        isSelected -> Color(0xFFFFD54F).copy(alpha = 0.15f)
        isInsidePark -> Color(0xFF4CAF50).copy(alpha = 0.10f)
        else -> Color.White.copy(alpha = 0.05f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = targetPark.logoRes),
                contentDescription = null,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = targetPark.displayName,
                color = if (isSelected) Color(0xFFFFD54F) else Color.White,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isInsidePark && insideParkLabel.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF4CAF50).copy(alpha = 0.2f))
                        .border(1.dp, Color(0xFF4CAF50).copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFF81C784),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = insideParkLabel,
                        color = Color(0xFFA5D6A7),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (distanceLabel != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = distanceLabel,
                color = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.8f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        if (isSelected) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "✔", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun ScheduleContent(
    uiState: WarnerUiState,
    selectedMonthStr: String,
    currentLang: AppLanguage,
    selectedPark: ThemePark,
    isHsnActive: Boolean,
    onInfoVisibilityChange: (Boolean) -> Unit,
    onMonthChange: (String) -> Unit
) {
    if (uiState is WarnerUiState.Success) {
        ParkScheduleCalendarView(
            parkSchedule = uiState.parkSchedule,
            parkForecast = uiState.parkForecast,
            currentMonthStr = selectedMonthStr,
            currentLang = currentLang,
            selectedPark = selectedPark,
            isHsnActive = isHsnActive,
            onInfoVisibilityChange = onInfoVisibilityChange,
            onMonthChange = onMonthChange
        )
    }
}

@Composable
fun LanguageContent(
    currentLang: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit
) {
    val scrollState = rememberScrollState()

    ScrollableContentWithIndicators(
        modifier = Modifier.fillMaxWidth(),
        scrollState = scrollState
    ) {
        Text(
            text = when (currentLang) {
                AppLanguage.ES -> "Seleccionar Idioma"
                AppLanguage.EN -> "Select Language"
                AppLanguage.FR -> "Choisir la Langue"
                AppLanguage.DE -> "Sprache Wählen"
                AppLanguage.IT -> "Seleziona Lingua"
                AppLanguage.PT -> "Selecionar Idioma"
                AppLanguage.NL -> "Taal Selecteren"
            },
            color = Color(0xFFFFD54F),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = when (currentLang) {
                AppLanguage.ES -> "Elige el idioma preferido para la interfaz de Queue Hub"
                AppLanguage.EN -> "Choose your preferred language for Queue Hub"
                AppLanguage.FR -> "Choisissez votre langue préférée pour Queue Hub"
                AppLanguage.DE -> "Wählen Sie Ihre bevorzugte Sprache für Queue Hub"
                AppLanguage.IT -> "Scegli la tua lingua preferita per Queue Hub"
                AppLanguage.PT -> "Escolha o seu idioma preferido para a interface do Queue Hub"
                AppLanguage.NL -> "Kies je voorkeurstaal voor de Queue Hub-interface"
            },
            color = Color(0xFFE6E1E5),
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
            textAlign = TextAlign.Center
        )

        AppLanguage.entries.forEach { lang ->
            val isSelected = currentLang == lang
            val title = when (lang) {
                AppLanguage.ES -> "Español"
                AppLanguage.EN -> "English"
                AppLanguage.FR -> "Français"
                AppLanguage.DE -> "Deutsch"
                AppLanguage.IT -> "Italiano"
                AppLanguage.PT -> "Português"
                AppLanguage.NL -> "Nederlands"
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) Color(0xFFFFD54F).copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
                    .border(
                        1.dp,
                        if (isSelected) Color(0xFFFFD54F).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.10f),
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { onLanguageSelect(lang) }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = lang.flag, fontSize = 24.sp, modifier = Modifier.padding(end = 14.dp))
                        Text(
                            text = title,
                            color = if (isSelected) Color(0xFFFFD54F) else Color.White,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 15.sp
                        )
                    }

                    if (isSelected) {
                        Text(text = "✔", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UtilityBottomSheet(
    onDismissRequest: () -> Unit,
    tab: String,
    currentLang: AppLanguage,
    selectedPark: ThemePark,
    uiState: WarnerUiState,
    isNotifEnabled: Boolean,
    onNotifEnabledChange: (Boolean) -> Unit,
    isAnnouncementsEnabled: Boolean,
    onAnnouncementsEnabledChange: (Boolean) -> Unit,
    isLocationEnabled: Boolean,
    onLocationRequest: () -> Unit,
    onLocationDisable: () -> Unit,
    tempUnit: String,
    onTempUnitChange: (String) -> Unit,
    distUnit: String,
    onDistUnitChange: (String) -> Unit,
    selectedMonthStr: String,
    onMonthChange: (String) -> Unit,
    isHsnActive: Boolean,
    onInfoVisibilityChange: (Boolean) -> Unit,
    onLanguageSelect: (AppLanguage) -> Unit,
    initialTutorialType: TutorialType? = null,
    isTutorialStepActive: Boolean = false,
    onTutorialStepActiveChange: (Boolean) -> Unit = {},
    userLocation: GeoPoint? = null,
    viewModel: WarnerViewModel? = null
) {
    val ctx = LocalContext.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val scope = rememberCoroutineScope()

    var overscrollOffset by remember { mutableFloatStateOf(0f) }
    val animatedOverscroll by animateFloatAsState(
        targetValue = overscrollOffset,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "overscrollAnimation"
    )

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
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
                return if (available.y < 0) available else Velocity.Zero
            }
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
                    .heightIn(
                        min = if (tab == "tutorials" && isTutorialStepActive) screenHeight * 0.60f else Dp.Unspecified,
                        max = if (tab == "accessibility" || tab == "tutorials") screenHeight * 0.95f else screenHeight * 0.85f
                    )
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFF131524))
                    .graphicsLayer { translationY = animatedOverscroll }
            ) {
                // Tirador personalizado
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                        .align(Alignment.CenterHorizontally)
                )

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .then(if (tab != "accessibility") Modifier.nestedScroll(nestedScrollConnection) else Modifier)
                            .padding(bottom = 8.dp)
                    ) {
                        when (tab) {
                            "contact" -> ContactContent(selectedPark, currentLang)
                            "howto" -> HelpContent(currentLang)
                            "smartwatch" -> SmartWatchContent(currentLang)
                            "code" -> DeveloperSettingsContent(
                                currentLang, isNotifEnabled, onNotifEnabledChange,
                                isAnnouncementsEnabled, onAnnouncementsEnabledChange,
                                isLocationEnabled, onLocationRequest, onLocationDisable,
                                tempUnit, onTempUnitChange, distUnit, onDistUnitChange
                            )
                            "schedule" -> ScheduleContent(
                                uiState, selectedMonthStr, currentLang, selectedPark,
                                isHsnActive, onInfoVisibilityChange, onMonthChange
                            )
                            "accessibility" -> {
                                val mapAttractions = (uiState as? WarnerUiState.Success)?.mapAttractions ?: emptyList()
                                val isGpsActive = isLocationEnabled && hasLocationPermission(ctx) && isDeviceLocationEnabled(ctx)
                                val activeUserLoc = if (isGpsActive) userLocation else null
                                val realTimeInPark = isGpsActive && activeUserLoc != null && activeUserLoc.distanceToAsDouble(GeoPoint(selectedPark.lat, selectedPark.lon)) <= IN_PARK_RADIUS_METERS

                                AccessibilityContent(selectedPark, currentLang, mapAttractions, activeUserLoc, realTimeInPark, viewModel)
                            }
                            "language" -> LanguageContent(currentLang, onLanguageSelect = { lang -> onLanguageSelect(lang); scope.launch { sheetState.hide(); onDismissRequest() } })
                            "tutorials" -> TutorialSheetContent(
                                currentLang = currentLang,
                                initialType = initialTutorialType,
                                onTutorialStepActiveChange = onTutorialStepActiveChange,
                                onDismissSheet = { scope.launch { sheetState.hide(); onDismissRequest() } }
                            )
                        }
                    }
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
                    .clickable {
                        scope.launch {
                            sheetState.hide()
                            onDismissRequest()
                        }
                    },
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

@Composable
fun AccessibilityContent(
    selectedPark: ThemePark,
    currentLang: AppLanguage,
    mapAttractions: List<MapPOI> = emptyList(),
    userLocation: GeoPoint? = null,
    isInPark: Boolean = false,
    viewModel: WarnerViewModel? = null
) {
    val context = LocalContext.current
    var activeSubTab by remember { mutableIntStateOf(0) }

    val summaryText = remember(selectedPark, currentLang) {
        LongTextProvider.getParkAccessibilitySummary(context, selectedPark, currentLang)
    }
    val extendedText = remember(selectedPark, currentLang) {
        LongTextProvider.getParkAccessibilityExtended(context, selectedPark, currentLang)
    }

    // Rebote elástico exclusivo del marco de texto
    var textOverscrollOffset by remember { mutableFloatStateOf(0f) }
    val animatedTextOverscroll by animateFloatAsState(
        targetValue = textOverscrollOffset,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "textFrameOverscrollAnimation"
    )

    val textOverscrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y != 0f) {
                    textOverscrollOffset = (textOverscrollOffset + available.y * 0.25f).coerceIn(-70f, 70f)
                    return available
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                textOverscrollOffset = 0f
                return available
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Cabecera estática
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = TranslationProvider.translate("ACCESSIBILITY_TITLE", currentLang),
                color = Color(0xFFFFD54F),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                textAlign = TextAlign.Center
            )
            Text(
                text = String.format(TranslationProvider.translate("ACCESSIBILITY_DESC", currentLang), selectedPark.displayName.replace(" ", "\u00A0")),
                color = Color(0xFFE6E1E5),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                textAlign = TextAlign.Center
            )
        }

        // Selector deslizante de pestañas (2 opciones: Resumen e Informe Detallado)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                    }
                }
        ) {
            SlidingTabSelector(
                options = listOf(
                    TranslationProvider.translate("ACCESSIBILITY_TAB_SUMMARY", currentLang),
                    TranslationProvider.translate("ACCESSIBILITY_TAB_DETAILED", currentLang)
                ),
                selectedIndex = activeSubTab,
                onOptionSelected = { activeSubTab = it },
                modifier = Modifier.padding(bottom = 0.dp)
            )
        }

        // Marco de texto fijo con rebote exclusivo de su contenido interno
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = Color.White.copy(alpha = 0.04f),
            border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.3f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .padding(vertical = 12.dp)
                    .nestedScroll(textOverscrollConnection)
            ) {
                AnimatedContent(
                    targetState = activeSubTab,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally(animationSpec = tween(300)) { width -> width } + fadeIn(animationSpec = tween(300)))
                                .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { width -> -width } + fadeOut(animationSpec = tween(300)))
                        } else {
                            (slideInHorizontally(animationSpec = tween(300)) { width -> -width } + fadeIn(animationSpec = tween(300)))
                                .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { width -> width } + fadeOut(animationSpec = tween(300)))
                        }
                    },
                    label = "AccessibilityTextTransition"
                ) { targetTab ->
                    val textToDisplay = if (targetTab == 0) summaryText else extendedText

                    if (textToDisplay.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures { change, _ ->
                                        change.consume()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = TranslationProvider.translate("ACCESSIBILITY_NO_DATA", currentLang),
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        val scrollState = rememberScrollState()

                        LaunchedEffect(targetTab) {
                            textOverscrollOffset = 0f
                        }

                        ScrollableContentWithIndicators(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationY = animatedTextOverscroll
                                },
                            scrollState = scrollState
                        ) {
                            val textColor = Color.White.copy(alpha = 0.9f).toArgb()
                            val linkColor = Color(0xFFFFD54F).toArgb()

                            AndroidView(
                                factory = { ctx ->
                                    TextView(ctx).apply {
                                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                                        setTextColor(textColor)
                                        setLinkTextColor(linkColor)
                                        movementMethod = LinkMovementMethod.getInstance()
                                        setLineSpacing(0f, 1.2f)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                justificationMode = LineBreaker.JUSTIFICATION_MODE_INTER_WORD
                                            } else {
                                                @Suppress("WrongConstant")
                                                justificationMode = Layout.JUSTIFICATION_MODE_INTER_WORD
                                            }
                                        }
                                    }
                                },
                                update = { textView ->
                                    val imageGetter = Html.ImageGetter { source: String? ->
                                        val viewContext = textView.context
                                        val resourceName = source?.substringAfterLast("/")?.substringBeforeLast(".") ?: ""
                                        @SuppressLint("DiscouragedApi")
                                        val resId = viewContext.resources.getIdentifier(resourceName, "drawable", viewContext.packageName)
                                        if (resId != 0) {
                                            viewContext.getDrawable(resId)?.apply {
                                                setBounds(0, 0, intrinsicWidth, intrinsicHeight)
                                            }
                                        } else null
                                    }

                                    val spanned = textToDisplay.parseAsHtml(
                                        flags = HtmlCompat.FROM_HTML_MODE_LEGACY,
                                        imageGetter = imageGetter
                                    )

                                    val spannable = SpannableStringBuilder(spanned)
                                    val spans = spannable.getSpans(0, spannable.length, URLSpan::class.java)
                                    for (span in spans) {
                                        val start = spannable.getSpanStart(span)
                                        val end = spannable.getSpanEnd(span)
                                        spannable.removeSpan(span)
                                        spannable.setSpan(object : URLSpan(span.url) {
                                            override fun updateDrawState(ds: TextPaint) {
                                                super.updateDrawState(ds)
                                                ds.isUnderlineText = false
                                            }
                                        }, start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                                    }

                                    textView.text = spannable
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Botón de enlace a la web de accesibilidad (En la parte inferior de la tarjeta)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable {
                    try {
                        val url = TranslationProvider.getParkAccessibilityUrl(selectedPark)
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                    } catch (_: Exception) {}
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                    }
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons_Default_Language,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = TranslationProvider.translate("ACCESSIBILITY_TAB_WEB", currentLang),
                    color = Color(0xFFFFD54F),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Botón de Altitud, Rutas y Dureza
        var showElevationSheet by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { showElevationSheet = true }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                    }
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = TranslationProvider.translate("ACCESSIBILITY_ELEVATION_BTN", currentLang),
                    color = Color(0xFFFFD54F),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        ElevationCalculatorBottomSheet(
            show = showElevationSheet,
            onDismissRequest = { showElevationSheet = false },
            selectedPark = selectedPark,
            mapAttractions = mapAttractions,
            userLocation = userLocation,
            isInPark = isInPark,
            currentLang = currentLang,
            onCalculateRoute = { startLat, startLon, originName, destLat, destLon, destinationName, originPoiId, destPoiId ->
                viewModel?.calculateElevationRoute(
                    context = context,
                    park = selectedPark,
                    startLat = startLat,
                    startLon = startLon,
                    originName = originName,
                    destLat = destLat,
                    destLon = destLon,
                    destinationName = destinationName,
                    originPoiId = originPoiId,
                    destPoiId = destPoiId
                ) ?: ElevationRouteResult(
                    originName = originName,
                    destinationName = destinationName,
                    distanceMeters = 0.0,
                    elevationDiffMeters = 0.0,
                    slopePercentage = 0.0,
                    hardnessLevel = HardnessLevel.EASY
                )
            }
        )
    }
}

