package com.ljcf.queuehub.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ljcf.queuehub.QueueHubDecoratedDivider
import com.ljcf.queuehub.R
import com.ljcf.queuehub.ScrollableContentWithIndicators
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.CUSTOM_PARK_ID
import com.ljcf.queuehub.data.CountdownBackgroundType
import com.ljcf.queuehub.data.CountdownCalculator
import com.ljcf.queuehub.data.CountdownCropTransform
import com.ljcf.queuehub.data.CountdownDisplayStyle
import com.ljcf.queuehub.data.CountdownFontStyle
import com.ljcf.queuehub.data.CountdownFrameStyle
import com.ljcf.queuehub.data.CountdownTextColorMode
import com.ljcf.queuehub.data.MAX_CUSTOM_PARK_NAME_LENGTH
import com.ljcf.queuehub.data.MAX_TRIP_COUNTDOWNS
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.data.TripCountdownEvent
import com.ljcf.queuehub.data.TripCountdownImageStore
import com.ljcf.queuehub.data.TripCountdownPresets
import com.ljcf.queuehub.data.getStatsBannerRes
import com.ljcf.queuehub.data.groupAndSortParks
import com.ljcf.queuehub.ui.components.CountdownImageCropSheet
import com.ljcf.queuehub.ui.components.TripCountdownCard2x2
import com.ljcf.queuehub.ui.components.resolveTypography
import com.ljcf.queuehub.ui.theme.QueueHubTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private enum class CountdownSheetViewMode {
    LIST,
    CREATE,
    EDIT
}

private val SheetBgColor = Color(0xFF131524)
private val SheetGoldColor = Color(0xFFFFD54F)
private val StepCardBgColor = Color(0xFF1C1E30)
private val DropdownSurfaceColor = Color(0xFF1E2135)
private val FieldSurfaceColor = Color(0xFF24273C)
private val SubtleBorderColor = Color.White.copy(alpha = 0.06f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripCountdownSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    events: List<TripCountdownEvent>,
    defaultPark: ThemePark,
    currentLang: AppLanguage,
    onAddEvent: (TripCountdownEvent) -> Unit,
    onUpdateEvent: (TripCountdownEvent) -> Unit,
    onDeleteEvent: (String) -> Unit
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
        animationSpec = tween(durationMillis = 280),
        label = "countdownSheetAlpha"
    )
    val contentTranslationY by animateFloatAsState(
        targetValue = if (isClosing) 100f else 0f,
        animationSpec = tween(durationMillis = 330),
        label = "countdownSheetTranslationY"
    )

    val context = LocalContext.current

    fun animateAndDismiss() {
        scope.launch {
            isClosing = true
            delay(100.milliseconds)
            sheetState.hide()
            delay(180.milliseconds)
            TripCountdownImageStore.clearDraftImages(context)
            onDismissRequest()
        }
    }

    // Estado del efecto persiana (desaparece hacia abajo -> cambia contenido -> emerge desde abajo)
    var currentMode by remember { mutableStateOf(CountdownSheetViewMode.LIST) }
    var isContentVisible by remember { mutableStateOf(true) }
    var isTransitioning by remember { mutableStateOf(false) }

    var editorDraft by remember {
        mutableStateOf(
            TripCountdownEvent(
                parkId = defaultPark.id,
                targetDateIso = CountdownCalculator.defaultFutureIso(30)
            )
        )
    }

    fun transitionWithBlindEffect(
        targetMode: CountdownSheetViewMode,
        prepareState: () -> Unit = {}
    ) {
        if (isTransitioning) return
        scope.launch {
            isTransitioning = true
            isContentVisible = false
            delay(310.milliseconds)
            prepareState()
            currentMode = targetMode
            delay(40.milliseconds)
            isContentVisible = true
            delay(360.milliseconds)
            if (!isClosing && sheetState.isAnimationRunning) {
                sheetState.expand()
            }
            isTransitioning = false
        }
    }

    // Rescate ante el bug de AnchoredDraggableState (Compose Foundation 1.13.1) en el que un cambio
    // de altura del sheet durante un drag/fling deja dragTarget != null permanentemente, provocando
    // que ModalBottomSheet intercepte todos los ACTION_DOWN en PointerEventPass.Initial.
    LaunchedEffect(
        sheetState.isAnimationRunning,
        sheetState.currentValue,
        sheetState.targetValue,
        isClosing,
        isTransitioning
    ) {
        if (
            sheetState.isAnimationRunning &&
            !isClosing &&
            !isTransitioning &&
            sheetState.currentValue == SheetValue.Expanded &&
            sheetState.targetValue == SheetValue.Expanded
        ) {
            delay(450.milliseconds)
            if (
                sheetState.isAnimationRunning &&
                !isClosing &&
                sheetState.currentValue == SheetValue.Expanded &&
                sheetState.targetValue == SheetValue.Expanded
            ) {
                sheetState.expand()
            }
        }
    }

    var overscrollOffset by remember { mutableFloatStateOf(0f) }
    val animatedOverscroll by animateFloatAsState(
        targetValue = overscrollOffset,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "countdownOverscroll"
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
        onDismissRequest = {
            TripCountdownImageStore.clearDraftImages(context)
            onDismissRequest()
        },
        sheetState = sheetState,
        sheetGesturesEnabled = !isTransitioning,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = null,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = true,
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
                    .heightIn(max = screenHeight * 0.90f)
                    .animateContentSize(animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(SheetBgColor)
                    .graphicsLayer {
                        alpha = contentAlpha
                        translationY = contentTranslationY + animatedOverscroll
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Tirador superior estándar de Queue Hub
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 10.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                )

                // Contenedor con recorte para el efecto persiana (baja y vuelve a subir)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .clipToBounds()
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isContentVisible,
                        enter = slideInVertically(
                            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                            initialOffsetY = { fullHeight -> fullHeight }
                        ) + fadeIn(
                            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                        ),
                        exit = slideOutVertically(
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                            targetOffsetY = { fullHeight -> fullHeight }
                        ) + fadeOut(
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        )
                    ) {
                        when (currentMode) {
                            CountdownSheetViewMode.LIST -> {
                                TripCountdownListContent(
                                    events = events,
                                    currentLang = currentLang,
                                    nestedScrollConnection = nestedScrollConnection,
                                    onCreateClick = {
                                        transitionWithBlindEffect(CountdownSheetViewMode.CREATE) {
                                            editorDraft = TripCountdownEvent(
                                                id = UUID.randomUUID().toString(),
                                                parkId = defaultPark.id,
                                                targetDateIso = CountdownCalculator.defaultFutureIso(30),
                                                displayStyle = CountdownDisplayStyle.DAYS_ONLY,
                                                fontStyle = CountdownFontStyle.OUTFIT_EXTRABOLD,
                                                textColorMode = CountdownTextColorMode.AUTO_SMART,
                                                customTextColorHex = null,
                                                frameStyle = CountdownFrameStyle.GOLD,
                                                backgroundType = CountdownBackgroundType.GRADIENT,
                                                backgroundPresetId = TripCountdownPresets.DEFAULT_GRADIENT_ID
                                            )
                                        }
                                    },
                                    onLongPressEdit = { eventToEdit ->
                                        transitionWithBlindEffect(CountdownSheetViewMode.EDIT) {
                                            editorDraft = eventToEdit
                                        }
                                    }
                                )
                            }

                            CountdownSheetViewMode.CREATE,
                            CountdownSheetViewMode.EDIT -> {
                                TripCountdownEditorContent(
                                    draft = editorDraft,
                                    isEditMode = currentMode == CountdownSheetViewMode.EDIT,
                                    currentLang = currentLang,
                                    nestedScrollConnection = nestedScrollConnection,
                                    onDraftChange = { editorDraft = it },
                                    onCancel = {
                                        TripCountdownImageStore.clearDraftImages(context)
                                        transitionWithBlindEffect(CountdownSheetViewMode.LIST)
                                    },
                                    onConfirm = { finalEvent ->
                                        if (currentMode == CountdownSheetViewMode.EDIT) {
                                            onUpdateEvent(finalEvent)
                                        } else {
                                            onAddEvent(finalEvent)
                                        }
                                        transitionWithBlindEffect(CountdownSheetViewMode.LIST)
                                    },
                                    onDelete = { eventId ->
                                        onDeleteEvent(eventId)
                                        transitionWithBlindEffect(CountdownSheetViewMode.LIST)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Botón flotante circular de cerrar (X) dorado idéntico al resto de tarjetas
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-16).dp, y = (-14).dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .background(SheetBgColor, CircleShape)
                    .border(1.5.dp, SheetGoldColor, CircleShape)
                    .clickable { animateAndDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar",
                    tint = SheetGoldColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun TripCountdownListContent(
    events: List<TripCountdownEvent>,
    currentLang: AppLanguage,
    nestedScrollConnection: NestedScrollConnection,
    onCreateClick: () -> Unit,
    onLongPressEdit: (TripCountdownEvent) -> Unit
) {
    val canCreateMore = events.size < MAX_TRIP_COUNTDOWNS
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Título y subtítulo superior
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = TranslationProvider.translate("COUNTDOWN_TITLE", currentLang),
                color = SheetGoldColor,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .semantics { heading() }
            )
            Text(
                text = TranslationProvider.translate("COUNTDOWN_SUBTITLE", currentLang),
                color = Color(0xFFE6E1E5),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            )
        }

        QueueHubDecoratedDivider(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )

        if (events.isEmpty()) {
            // Estado vacío con icono grande de la sección
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .background(StepCardBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ico_dias_para_256),
                        contentDescription = null,
                        tint = SheetGoldColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(64.dp)
                    )
                }

                Text(
                    text = TranslationProvider.translate("COUNTDOWN_EMPTY_TITLE", currentLang),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = TranslationProvider.translate("COUNTDOWN_EMPTY_DESC", currentLang),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            ScrollableContentWithIndicators(
                scrollState = scrollState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .nestedScroll(nestedScrollConnection),
                horizontalPadding = 16.dp
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                if (events.size == 1) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TripCountdownCard2x2(
                            event = events.first(),
                            currentLang = currentLang,
                            enableLongPressEdit = true,
                            onLongPressEdit = onLongPressEdit,
                            modifier = Modifier.width(196.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        events.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { event ->
                                    TripCountdownCard2x2(
                                        event = event,
                                        currentLang = currentLang,
                                        enableLongPressEdit = true,
                                        onLongPressEdit = onLongPressEdit,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Indicación de pulsación de 2s + contador X/4
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StepCardBgColor)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = SheetGoldColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = TranslationProvider.translate("COUNTDOWN_HOLD_TO_EDIT_HINT", currentLang),
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${events.size}/$MAX_TRIP_COUNTDOWNS",
                        color = SheetGoldColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Botón inferior de Crear evento
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Button(
                onClick = onCreateClick,
                enabled = canCreateMore,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SheetGoldColor,
                    contentColor = SheetBgColor,
                    disabledContainerColor = Color.White.copy(alpha = 0.08f),
                    disabledContentColor = Color.White.copy(alpha = 0.45f)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (canCreateMore) {
                        TranslationProvider.translate("COUNTDOWN_CREATE_BTN", currentLang)
                    } else {
                        TranslationProvider.translate("COUNTDOWN_MAX_REACHED", currentLang)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripCountdownEditorContent(
    draft: TripCountdownEvent,
    isEditMode: Boolean,
    currentLang: AppLanguage,
    nestedScrollConnection: NestedScrollConnection,
    onDraftChange: (TripCountdownEvent) -> Unit,
    onCancel: () -> Unit,
    onConfirm: (TripCountdownEvent) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    val editorScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val isCustomPark = draft.isCustomPark()
    val selectedPark = remember(draft.parkId) { draft.resolveParkOrNull() }
    val hasValidCustomName = !isCustomPark || !draft.customParkName.isNullOrBlank()
    val hasValidCustomImage = draft.backgroundType != CountdownBackgroundType.CUSTOM_IMAGE || draft.hasCustomImage()
    val canConfirm = hasValidCustomName && hasValidCustomImage
    val groupedParks = remember(currentLang) {
        groupAndSortParks(ThemePark.entries, currentLang)
    }

    var isParkMenuExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var wasContrastAdjusted by remember { mutableStateOf(false) }

    // Estado del selector de imagen personalizada y mini editor 2×2
    var cropSourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cropInitialTransform by remember { mutableStateOf(CountdownCropTransform()) }
    var cropReusingSourceFileName by remember { mutableStateOf<String?>(null) }
    var isLoadingCustomImage by remember { mutableStateOf(false) }
    var isSavingCrop by remember { mutableStateOf(false) }
    var customImageLoadError by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            cropSourceBitmap?.recycle()
            cropSourceBitmap = null
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            customImageLoadError = false
            isLoadingCustomImage = true
            editorScope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    TripCountdownImageStore.decodeNormalizedBitmapFromUri(context, uri)
                }
                isLoadingCustomImage = false
                if (decoded != null) {
                    cropSourceBitmap?.recycle()
                    cropSourceBitmap = decoded
                    cropInitialTransform = CountdownCropTransform()
                    cropReusingSourceFileName = null
                } else {
                    customImageLoadError = true
                }
            }
        }
    }

    fun launchPhotoPicker() {
        customImageLoadError = false
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun openCropForCurrentImage() {
        val sourceName = draft.customImageSourceFileName ?: draft.customImageFileName ?: return
        customImageLoadError = false
        isLoadingCustomImage = true
        editorScope.launch {
            val decoded = withContext(Dispatchers.IO) {
                TripCountdownImageStore.decodeSourceBitmap(context, sourceName)
            }
            isLoadingCustomImage = false
            if (decoded != null) {
                cropSourceBitmap?.recycle()
                cropSourceBitmap = decoded
                cropInitialTransform = if (draft.customImageSourceFileName != null) {
                    CountdownCropTransform(
                        zoom = draft.customImageZoom,
                        normalizedOffsetX = draft.customImageOffsetX,
                        normalizedOffsetY = draft.customImageOffsetY
                    )
                } else {
                    CountdownCropTransform()
                }
                cropReusingSourceFileName = draft.customImageSourceFileName
            } else {
                customImageLoadError = true
            }
        }
    }

    // Miniatura del recorte actual para mostrar en el Paso 7
    val customThumbFile = remember(draft.customImageFileName, draft.backgroundType, isCustomPark) {
        if (isCustomPark && draft.backgroundType == CountdownBackgroundType.CUSTOM_IMAGE) {
            TripCountdownImageStore.resolveImageFile(context, draft.customImageFileName)
        } else {
            null
        }
    }
    var customThumbBitmap by remember(customThumbFile?.absolutePath, customThumbFile?.lastModified()) {
        mutableStateOf<ImageBitmap?>(null)
    }
    LaunchedEffect(customThumbFile?.absolutePath, customThumbFile?.lastModified()) {
        customThumbBitmap = if (customThumbFile != null) {
            withContext(Dispatchers.IO) {
                try {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeFile(customThumbFile.absolutePath, opts)?.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        } else {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Cabecera del editor
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = TranslationProvider.translate(
                    if (isEditMode) "COUNTDOWN_EDIT_TITLE" else "COUNTDOWN_CREATE_TITLE",
                    currentLang
                ),
                color = SheetGoldColor,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = TranslationProvider.translate("COUNTDOWN_EDITOR_SUBTITLE", currentLang),
                color = Color(0xFFE6E1E5),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
            )
        }

        // Vista previa 2x2 fija arriba para ver cada cambio en tiempo real
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            TripCountdownCard2x2(
                event = draft,
                currentLang = currentLang,
                enableLongPressEdit = false,
                onContrastAdjustedChange = { wasContrastAdjusted = it },
                modifier = Modifier.width(142.dp)
            )
        }

        AnimatedVisibility(visible = wasContrastAdjusted) {
            Row(
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StepCardBgColor)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = SheetGoldColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = TranslationProvider.translate("COUNTDOWN_CONTRAST_ADJUSTED", currentLang),
                    color = SheetGoldColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        QueueHubDecoratedDivider(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )

        // Pasos 1 a 7 desplazables
        ScrollableContentWithIndicators(
            scrollState = scrollState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .nestedScroll(nestedScrollConnection),
            horizontalPadding = 16.dp
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // PASO 1: Parque al que viajarás / Evento personalizado
            EditorStepCard(
                stepNumber = 1,
                title = TranslationProvider.translate(
                    if (isCustomPark) "COUNTDOWN_STEP_1_CUSTOM_EVENT" else "COUNTDOWN_STEP_1_PARK",
                    currentLang
                )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val dropdownWidth = maxWidth
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(FieldSurfaceColor)
                                .border(1.dp, SubtleBorderColor, RoundedCornerShape(12.dp))
                                .clickable { isParkMenuExpanded = true }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectedPark != null) {
                                Image(
                                    painter = painterResource(id = selectedPark.logoRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(SheetGoldColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = SheetGoldColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedPark != null) {
                                        selectedPark.displayName
                                    } else {
                                        draft.resolveDisplayName(
                                            TranslationProvider.translate("COUNTDOWN_CUSTOM_PARK_OPTION", currentLang)
                                        )
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (selectedPark != null) {
                                        "${selectedPark.getCountryFlag()} ${TranslationProvider.translate(selectedPark.country, currentLang)}"
                                    } else {
                                        TranslationProvider.translate("COUNTDOWN_CUSTOM_PARK_SUBTITLE", currentLang)
                                    },
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = SheetGoldColor
                            )
                        }

                        DropdownMenu(
                            expanded = isParkMenuExpanded,
                            onDismissRequest = { isParkMenuExpanded = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .width(dropdownWidth)
                                .background(DropdownSurfaceColor)
                                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        ) {
                            val parkDropdownScrollState = rememberScrollState()
                            val parkScrollFraction by remember {
                                derivedStateOf {
                                    if (parkDropdownScrollState.maxValue > 0) {
                                        parkDropdownScrollState.value.toFloat() / parkDropdownScrollState.maxValue
                                    } else {
                                        0f
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 360.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(parkDropdownScrollState)
                                        .padding(end = 8.dp)
                                ) {
                                    groupedParks.forEach { entry ->
                                        val countryName = entry.key
                                        val parksInCountry = entry.value
                                        val flag = parksInCountry.firstOrNull()?.getCountryFlag() ?: ""

                                        // Encabezado de país
                                        DropdownMenuItem(
                                            enabled = false,
                                            text = {
                                                Text(
                                                    text = "$flag  ${countryName.uppercase()}",
                                                    color = SheetGoldColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            },
                                            onClick = {}
                                        )

                                        parksInCountry.forEach { park ->
                                            val isSelected = park.id == draft.parkId
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Image(
                                                            painter = painterResource(id = park.logoRes),
                                                            contentDescription = null,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.White)
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Text(
                                                            text = park.displayName,
                                                            color = if (isSelected) SheetGoldColor else Color.White,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            fontSize = 13.sp,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = SheetGoldColor,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    val updatedBgType = if (draft.backgroundType == CountdownBackgroundType.CUSTOM_IMAGE) {
                                                        CountdownBackgroundType.GRADIENT
                                                    } else {
                                                        draft.backgroundType
                                                    }
                                                    val updatedPresetId = if (
                                                        updatedBgType == CountdownBackgroundType.GRADIENT &&
                                                        TripCountdownPresets.gradientPresets.none { it.id == draft.backgroundPresetId }
                                                    ) {
                                                        TripCountdownPresets.DEFAULT_GRADIENT_ID
                                                    } else {
                                                        draft.backgroundPresetId
                                                    }
                                                    onDraftChange(
                                                        draft.copy(
                                                            parkId = park.id,
                                                            customParkName = null,
                                                            backgroundType = updatedBgType,
                                                            backgroundPresetId = updatedPresetId
                                                        )
                                                    )
                                                    isParkMenuExpanded = false
                                                }
                                            )
                                        }
                                    }

                                    // Separador + opción "Personalizar" al final del listado
                                    HorizontalDivider(
                                        color = Color.White.copy(alpha = 0.08f),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(SheetGoldColor.copy(alpha = 0.16f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Edit,
                                                        contentDescription = null,
                                                        tint = SheetGoldColor,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = TranslationProvider.translate("COUNTDOWN_CUSTOM_PARK_OPTION", currentLang),
                                                    color = if (isCustomPark) SheetGoldColor else Color.White,
                                                    fontWeight = if (isCustomPark) FontWeight.Bold else FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (isCustomPark) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = SheetGoldColor,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            val updatedBgType = if (draft.backgroundType == CountdownBackgroundType.PARK_IMAGE) {
                                                CountdownBackgroundType.GRADIENT
                                            } else {
                                                draft.backgroundType
                                            }
                                            val updatedPresetId = if (
                                                updatedBgType == CountdownBackgroundType.GRADIENT &&
                                                TripCountdownPresets.gradientPresets.none { it.id == draft.backgroundPresetId }
                                            ) {
                                                TripCountdownPresets.DEFAULT_GRADIENT_ID
                                            } else {
                                                draft.backgroundPresetId
                                            }
                                            onDraftChange(
                                                draft.copy(
                                                    parkId = CUSTOM_PARK_ID,
                                                    customParkName = draft.customParkName ?: "",
                                                    backgroundType = updatedBgType,
                                                    backgroundPresetId = updatedPresetId
                                                )
                                            )
                                            isParkMenuExpanded = false
                                        }
                                    )
                                }

                                // Barra de scroll sutil idéntica a Configuración de Alertas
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
                                                .fillMaxHeight(0.25f)
                                                .align(Alignment.TopCenter)
                                                .graphicsLayer {
                                                    val thumbHeight = size.height
                                                    val trackHeight = thumbHeight / 0.25f
                                                    val scrollRange = trackHeight - thumbHeight
                                                    translationY = scrollRange * parkScrollFraction.coerceIn(0f, 1f)
                                                }
                                                .background(SheetGoldColor.copy(alpha = 0.4f), CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Campo de texto personalizado cuando se elige "Personalizar"
                    AnimatedVisibility(visible = isCustomPark) {
                        val currentCustomText = draft.customParkName.orEmpty()
                        OutlinedTextField(
                            value = currentCustomText,
                            onValueChange = { rawInput ->
                                val cleaned = rawInput
                                    .replace("\n", " ")
                                    .replace("\r", " ")
                                    .take(MAX_CUSTOM_PARK_NAME_LENGTH)
                                onDraftChange(draft.copy(customParkName = cleaned))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = {
                                Text(
                                    text = TranslationProvider.translate("COUNTDOWN_CUSTOM_PARK_LABEL", currentLang),
                                    fontSize = 12.sp
                                )
                            },
                            supportingText = {
                                Text(
                                    text = "${currentCustomText.length}/$MAX_CUSTOM_PARK_NAME_LENGTH",
                                    fontSize = 11.sp,
                                    color = if (currentCustomText.length >= MAX_CUSTOM_PARK_NAME_LENGTH) {
                                        SheetGoldColor
                                    } else {
                                        Color.White.copy(alpha = 0.55f)
                                    },
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = FieldSurfaceColor,
                                unfocusedContainerColor = FieldSurfaceColor,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = SheetGoldColor,
                                focusedBorderColor = SheetGoldColor,
                                unfocusedBorderColor = SubtleBorderColor,
                                focusedLabelColor = SheetGoldColor,
                                unfocusedLabelColor = Color.White.copy(alpha = 0.65f)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // PASO 2: Fecha de la visita al parque / Fecha del evento
            EditorStepCard(
                stepNumber = 2,
                title = TranslationProvider.translate(
                    if (isCustomPark) "COUNTDOWN_STEP_2_CUSTOM_DATE" else "COUNTDOWN_STEP_2_DATE",
                    currentLang
                )
            ) {
                val displayFullDate = remember(draft.targetDateIso, currentLang) {
                    CountdownCalculator.formatDisplayDate(draft.targetDateIso, currentLang, shortMonth = false)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FieldSurfaceColor)
                        .border(1.dp, SubtleBorderColor, RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = SheetGoldColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = displayFullDate,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = TranslationProvider.translate("COUNTDOWN_CHANGE_DATE", currentLang),
                        color = SheetGoldColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // PASO 3: Estilo de cuenta atrás
            EditorStepCard(
                stepNumber = 3,
                title = TranslationProvider.translate("COUNTDOWN_STEP_3_STYLE", currentLang)
            ) {
                SlidingSegmentedControl(
                    options = listOf(
                        TranslationProvider.translate("COUNTDOWN_STYLE_DAYS_ONLY", currentLang),
                        TranslationProvider.translate("COUNTDOWN_STYLE_MONTHS_DAYS", currentLang)
                    ),
                    selectedIndex = if (draft.displayStyle == CountdownDisplayStyle.DAYS_ONLY) 0 else 1,
                    onSelect = { idx ->
                        val style = if (idx == 0) {
                            CountdownDisplayStyle.DAYS_ONLY
                        } else {
                            CountdownDisplayStyle.MONTHS_AND_DAYS
                        }
                        onDraftChange(draft.copy(displayStyle = style))
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // PASO 4: Fuente del texto
            EditorStepCard(
                stepNumber = 4,
                title = TranslationProvider.translate("COUNTDOWN_STEP_4_FONT", currentLang)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CountdownFontStyle.entries.forEach { fontOption ->
                        val isSelected = draft.fontStyle == fontOption
                        val typo = remember(fontOption) { fontOption.resolveTypography() }
                        val labelKey = when (fontOption) {
                            CountdownFontStyle.OUTFIT_EXTRABOLD -> "COUNTDOWN_FONT_OUTFIT_BOLD"
                            CountdownFontStyle.OUTFIT_REGULAR -> "COUNTDOWN_FONT_OUTFIT_REGULAR"
                            CountdownFontStyle.OUTFIT_LIGHT -> "COUNTDOWN_FONT_OUTFIT_LIGHT"
                            CountdownFontStyle.SERIF -> "COUNTDOWN_FONT_SERIF"
                            CountdownFontStyle.MONOSPACE -> "COUNTDOWN_FONT_MONO"
                            CountdownFontStyle.CURSIVE -> "COUNTDOWN_FONT_CURSIVE"
                        }

                        Column(
                            modifier = Modifier
                                .width(86.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) SheetGoldColor.copy(alpha = 0.18f)
                                    else FieldSurfaceColor
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) SheetGoldColor else SubtleBorderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onDraftChange(draft.copy(fontStyle = fontOption)) }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "42",
                                fontFamily = typo.fontFamily,
                                fontWeight = typo.numberWeight,
                                fontSize = 20.sp,
                                color = if (isSelected) SheetGoldColor else Color.White
                            )
                            Text(
                                text = TranslationProvider.translate(labelKey, currentLang),
                                fontFamily = typo.fontFamily,
                                fontWeight = typo.labelWeight,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // PASO 5: Color del texto (con contraste inteligente)
            EditorStepCard(
                stepNumber = 5,
                title = TranslationProvider.translate("COUNTDOWN_STEP_5_TEXT_COLOR", currentLang)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Chip Automático (Contraste Inteligente)
                        val isAutoSelected = draft.textColorMode == CountdownTextColorMode.AUTO_SMART
                        Row(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isAutoSelected) SheetGoldColor
                                    else FieldSurfaceColor
                                )
                                .border(
                                    width = if (isAutoSelected) 2.5.dp else 1.dp,
                                    color = if (isAutoSelected) SheetGoldColor else Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onDraftChange(
                                        draft.copy(
                                            textColorMode = CountdownTextColorMode.AUTO_SMART,
                                            customTextColorHex = null
                                        )
                                    )
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (isAutoSelected) SheetBgColor else SheetGoldColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = TranslationProvider.translate("COUNTDOWN_COLOR_AUTO", currentLang),
                                color = if (isAutoSelected) SheetBgColor else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        // Muestras manuales (mismo estilo cuadrado redondeado del paso 7)
                        TripCountdownPresets.textColorOptions.forEach { colorOption ->
                            val isSelected = draft.textColorMode == CountdownTextColorMode.CUSTOM &&
                                draft.customTextColorHex == colorOption.colorHex
                            val swatchColor = Color(colorOption.colorHex)
                            val checkTint = if (colorOption.colorHex == 0xFF131524L || colorOption.colorHex == 0xFF2E1236L) {
                                Color.White
                            } else {
                                SheetBgColor
                            }

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) SheetGoldColor else Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        onDraftChange(
                                            draft.copy(
                                                textColorMode = CountdownTextColorMode.CUSTOM,
                                                customTextColorHex = colorOption.colorHex
                                            )
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = TranslationProvider.translate("COUNTDOWN_SMART_CONTRAST_INFO", currentLang),
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // PASO 6: Marco del elemento
            EditorStepCard(
                stepNumber = 6,
                title = TranslationProvider.translate("COUNTDOWN_STEP_6_FRAME", currentLang)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CountdownFrameStyle.entries.forEach { frameOption ->
                        val isSelected = draft.frameStyle == frameOption
                        val labelKey = when (frameOption) {
                            CountdownFrameStyle.NONE -> "COUNTDOWN_FRAME_NONE"
                            CountdownFrameStyle.THIN -> "COUNTDOWN_FRAME_THIN"
                            CountdownFrameStyle.GOLD -> "COUNTDOWN_FRAME_GOLD"
                            CountdownFrameStyle.DOUBLE -> "COUNTDOWN_FRAME_DOUBLE"
                            CountdownFrameStyle.GLOW -> "COUNTDOWN_FRAME_GLOW"
                        }

                        Column(
                            modifier = Modifier
                                .width(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) SheetGoldColor.copy(alpha = 0.18f)
                                    else FieldSurfaceColor
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) SheetGoldColor else SubtleBorderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onDraftChange(draft.copy(frameStyle = frameOption)) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Mini muestra del estilo de marco
                            val sampleShape = RoundedCornerShape(8.dp)
                            val sampleBorder = when (frameOption) {
                                CountdownFrameStyle.NONE -> Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), sampleShape)
                                CountdownFrameStyle.THIN -> Modifier.border(1.5.dp, Color.White.copy(alpha = 0.65f), sampleShape)
                                CountdownFrameStyle.GOLD -> Modifier.border(2.dp, SheetGoldColor, sampleShape)
                                CountdownFrameStyle.DOUBLE -> Modifier.border(1.5.dp, SheetGoldColor, sampleShape)
                                CountdownFrameStyle.GLOW -> Modifier.border(
                                    2.5.dp,
                                    Brush.linearGradient(listOf(Color(0xFFFFE58F), SheetGoldColor, Color(0xFFB38728))),
                                    sampleShape
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(sampleShape)
                                    .background(Color(0xFF1E2240))
                                    .then(sampleBorder),
                                contentAlignment = Alignment.Center
                            ) {
                                if (frameOption == CountdownFrameStyle.DOUBLE) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                                    )
                                }
                            }

                            Text(
                                text = TranslationProvider.translate(labelKey, currentLang),
                                color = if (isSelected) SheetGoldColor else Color.White.copy(alpha = 0.85f),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // PASO 7: Fondo (Color sólido, Degradado o Imagen)
            EditorStepCard(
                stepNumber = 7,
                title = TranslationProvider.translate("COUNTDOWN_STEP_7_BG", currentLang)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val bgOptions = listOf(
                        TranslationProvider.translate("COUNTDOWN_BG_SOLID", currentLang),
                        TranslationProvider.translate("COUNTDOWN_BG_GRADIENT", currentLang),
                        TranslationProvider.translate("COUNTDOWN_BG_PARK_IMAGE", currentLang)
                    )
                    SlidingSegmentedControl(
                        options = bgOptions,
                        selectedIndex = when (draft.backgroundType) {
                            CountdownBackgroundType.SOLID -> 0
                            CountdownBackgroundType.GRADIENT -> 1
                            CountdownBackgroundType.PARK_IMAGE,
                            CountdownBackgroundType.CUSTOM_IMAGE -> 2
                        },
                        onSelect = { idx ->
                            when (idx) {
                                0 -> {
                                    val presetId = if (TripCountdownPresets.solidPresets.any { it.id == draft.backgroundPresetId }) {
                                        draft.backgroundPresetId
                                    } else {
                                        TripCountdownPresets.DEFAULT_SOLID_ID
                                    }
                                    onDraftChange(
                                        draft.copy(
                                            backgroundType = CountdownBackgroundType.SOLID,
                                            backgroundPresetId = presetId
                                        )
                                    )
                                }
                                1 -> {
                                    val presetId = if (TripCountdownPresets.gradientPresets.any { it.id == draft.backgroundPresetId }) {
                                        draft.backgroundPresetId
                                    } else {
                                        TripCountdownPresets.DEFAULT_GRADIENT_ID
                                    }
                                    onDraftChange(
                                        draft.copy(
                                            backgroundType = CountdownBackgroundType.GRADIENT,
                                            backgroundPresetId = presetId
                                        )
                                    )
                                }
                                else -> {
                                    if (selectedPark != null) {
                                        onDraftChange(
                                            draft.copy(backgroundType = CountdownBackgroundType.PARK_IMAGE)
                                        )
                                    } else if (isCustomPark) {
                                        onDraftChange(
                                            draft.copy(backgroundType = CountdownBackgroundType.CUSTOM_IMAGE)
                                        )
                                    }
                                }
                            }
                        }
                    )

                    when (draft.backgroundType) {
                        CountdownBackgroundType.SOLID -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TripCountdownPresets.solidPresets.forEach { preset ->
                                    val isSelected = draft.backgroundPresetId == preset.id
                                    val isLightPreset = preset.id in setOf("amber_gold", "warm_cream", "ice_sky")
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(62.dp)
                                            .clickable {
                                                onDraftChange(
                                                    draft.copy(
                                                        backgroundType = CountdownBackgroundType.SOLID,
                                                        backgroundPresetId = preset.id
                                                    )
                                                )
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(preset.colorHex))
                                                .border(
                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                    color = if (isSelected) SheetGoldColor else Color.White.copy(alpha = 0.25f),
                                                    shape = RoundedCornerShape(12.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = if (isLightPreset) SheetBgColor else SheetGoldColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = TranslationProvider.translate(preset.labelKey, currentLang),
                                            color = if (isSelected) SheetGoldColor else Color.White.copy(alpha = 0.72f),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        CountdownBackgroundType.GRADIENT -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TripCountdownPresets.gradientPresets.forEach { preset ->
                                    val isSelected = draft.backgroundPresetId == preset.id
                                    val isLightPreset = preset.id in setOf("warm_dawn", "pastel_cloud")
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(66.dp)
                                            .clickable {
                                                onDraftChange(
                                                    draft.copy(
                                                        backgroundType = CountdownBackgroundType.GRADIENT,
                                                        backgroundPresetId = preset.id
                                                    )
                                                )
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        colors = listOf(Color(preset.startColorHex), Color(preset.endColorHex)),
                                                        start = Offset(0f, 0f),
                                                        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                                    )
                                                )
                                                .border(
                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                    color = if (isSelected) SheetGoldColor else Color.White.copy(alpha = 0.25f),
                                                    shape = RoundedCornerShape(12.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = if (isLightPreset) SheetBgColor else SheetGoldColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = TranslationProvider.translate(preset.labelKey, currentLang),
                                            color = if (isSelected) SheetGoldColor else Color.White.copy(alpha = 0.72f),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        CountdownBackgroundType.PARK_IMAGE -> {
                            if (selectedPark != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FieldSurfaceColor)
                                        .border(1.dp, SubtleBorderColor, RoundedCornerShape(12.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(id = selectedPark.getStatsBannerRes()),
                                        contentDescription = selectedPark.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedPark.displayName,
                                            color = SheetGoldColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = TranslationProvider.translate("COUNTDOWN_BG_PARK_IMAGE_DESC", currentLang),
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }

                        CountdownBackgroundType.CUSTOM_IMAGE -> {
                            if (isCustomPark) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FieldSurfaceColor)
                                        .border(1.dp, SubtleBorderColor, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (draft.hasCustomImage()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(StepCardBgColor)
                                                    .border(1.dp, SubtleBorderColor, RoundedCornerShape(10.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val thumb = customThumbBitmap
                                                if (thumb != null) {
                                                    Image(
                                                        bitmap = thumb,
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(56.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.PhotoLibrary,
                                                        contentDescription = null,
                                                        tint = SheetGoldColor.copy(alpha = 0.75f),
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = TranslationProvider.translate("COUNTDOWN_CUSTOM_IMG_TITLE", currentLang),
                                                    color = SheetGoldColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val roundedZoom = (draft.customImageZoom * 100f).roundToInt() / 100f
                                                val zoomStr = if (abs(roundedZoom * 10f - (roundedZoom * 10f).roundToInt()) < 0.05f) {
                                                    String.format(Locale.US, "%.1f×", roundedZoom)
                                                } else {
                                                    String.format(Locale.US, "%.2f×", roundedZoom)
                                                }
                                                Text(
                                                    text = "${TranslationProvider.translate("COUNTDOWN_CUSTOM_IMG_READY_DESC", currentLang)} · $zoomStr",
                                                    color = Color.White.copy(alpha = 0.72f),
                                                    fontSize = 11.sp,
                                                    lineHeight = 15.sp
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.White.copy(alpha = 0.08f))
                                                    .clickable(enabled = !isLoadingCustomImage) {
                                                        openCropForCurrentImage()
                                                    },
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Crop,
                                                    contentDescription = null,
                                                    tint = SheetGoldColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = TranslationProvider.translate("COUNTDOWN_CUSTOM_IMG_ADJUST", currentLang),
                                                    color = Color.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(SheetGoldColor.copy(alpha = 0.14f))
                                                    .border(1.dp, SheetGoldColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                                    .clickable(enabled = !isLoadingCustomImage) {
                                                        launchPhotoPicker()
                                                    },
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PhotoLibrary,
                                                    contentDescription = null,
                                                    tint = SheetGoldColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = TranslationProvider.translate("COUNTDOWN_CUSTOM_IMG_CHANGE", currentLang),
                                                    color = SheetGoldColor,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(SheetGoldColor.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PhotoLibrary,
                                                    contentDescription = null,
                                                    tint = SheetGoldColor,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = TranslationProvider.translate("COUNTDOWN_CUSTOM_IMG_TITLE", currentLang),
                                                    color = Color.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = TranslationProvider.translate("COUNTDOWN_CUSTOM_IMG_EMPTY_DESC", currentLang),
                                                    color = Color.White.copy(alpha = 0.68f),
                                                    fontSize = 11.sp,
                                                    lineHeight = 15.sp
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(SheetGoldColor.copy(alpha = 0.14f))
                                                .border(1.dp, SheetGoldColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                                .clickable(enabled = !isLoadingCustomImage) {
                                                    launchPhotoPicker()
                                                },
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isLoadingCustomImage) {
                                                CircularProgressIndicator(
                                                    color = SheetGoldColor,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.PhotoLibrary,
                                                    contentDescription = null,
                                                    tint = SheetGoldColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = TranslationProvider.translate("COUNTDOWN_CUSTOM_IMG_UPLOAD", currentLang),
                                                    color = SheetGoldColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }

                                    if (isLoadingCustomImage && draft.hasCustomImage()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CircularProgressIndicator(
                                                color = SheetGoldColor,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    if (customImageLoadError) {
                                        Text(
                                            text = TranslationProvider.translate("COUNTDOWN_CUSTOM_IMG_ERROR", currentLang),
                                            color = Color(0xFFFF8A80),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        // Botonera inferior fija del editor (Eliminar en edición + Cancelar + Guardar/Crear)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isEditMode) {
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFF5252).copy(alpha = 0.2f))
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ico_eliminar),
                        contentDescription = TranslationProvider.translate("COUNTDOWN_DELETE_BTN", currentLang),
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Button(
                onClick = onCancel,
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
                    val sanitized = if (draft.isCustomPark()) {
                        draft.copy(customParkName = draft.customParkName?.trim())
                    } else {
                        draft.copy(customParkName = null)
                    }
                    onConfirm(sanitized)
                },
                enabled = canConfirm,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SheetGoldColor,
                    contentColor = Color.Black,
                    disabledContainerColor = Color.White.copy(alpha = 0.08f),
                    disabledContentColor = Color.White.copy(alpha = 0.4f)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = TranslationProvider.translate(
                        if (isEditMode) "COUNTDOWN_SAVE_BTN" else "COUNTDOWN_ACCEPT_BTN",
                        currentLang
                    ),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }

    // Selector de fecha integrado en tarjeta inferior estilo Queue Hub
    if (showDatePicker) {
        TripCountdownDatePickerSheet(
            initialDateIso = draft.targetDateIso,
            isCustomEvent = isCustomPark,
            currentLang = currentLang,
            onDismissRequest = { showDatePicker = false },
            onDateConfirmed = { selectedIso ->
                onDraftChange(draft.copy(targetDateIso = selectedIso))
                showDatePicker = false
            }
        )
    }

    // Mini editor minimalista de encuadre 2×2 para imágenes personalizadas
    val activeCropBitmap = cropSourceBitmap
    if (activeCropBitmap != null) {
        CountdownImageCropSheet(
            sourceBitmap = activeCropBitmap,
            initialTransform = cropInitialTransform,
            currentLang = currentLang,
            isSaving = isSavingCrop,
            onDismissRequest = {
                if (!isSavingCrop) {
                    cropSourceBitmap?.recycle()
                    cropSourceBitmap = null
                    cropReusingSourceFileName = null
                }
            },
            onApplyCrop = { transform ->
                if (isSavingCrop) return@CountdownImageCropSheet
                isSavingCrop = true
                editorScope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        TripCountdownImageStore.saveCroppedDraft(
                            context = context,
                            sourceBitmap = activeCropBitmap,
                            transform = transform,
                            existingSourceFileName = cropReusingSourceFileName
                        )
                    }
                    isSavingCrop = false
                    if (saved != null) {
                        onDraftChange(
                            draft.copy(
                                backgroundType = CountdownBackgroundType.CUSTOM_IMAGE,
                                customImageFileName = saved.cropFileName,
                                customImageSourceFileName = saved.sourceFileName,
                                customImageZoom = saved.transform.zoom,
                                customImageOffsetX = saved.transform.normalizedOffsetX,
                                customImageOffsetY = saved.transform.normalizedOffsetY
                            )
                        )
                    } else {
                        customImageLoadError = true
                    }
                    cropSourceBitmap?.recycle()
                    cropSourceBitmap = null
                    cropReusingSourceFileName = null
                }
            }
        )
    }

    // Confirmación de borrado en modo edición (mismo estilo de diálogo unificado de Queue Hub)
    if (showDeleteConfirm) {
        TripCountdownDeleteConfirmDialog(
            currentLang = currentLang,
            onDismiss = { showDeleteConfirm = false },
            onConfirmDelete = {
                showDeleteConfirm = false
                onDelete(draft.id)
            }
        )
    }
}

@Composable
private fun TripCountdownDeleteConfirmDialog(
    currentLang: AppLanguage,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    var isVisible by remember { mutableStateOf(false) }
    val dialogScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        isVisible = true
    }

    fun animateAndDismiss(afterDismiss: () -> Unit = onDismiss) {
        dialogScope.launch {
            isVisible = false
            delay(220.milliseconds)
            afterDismiss()
        }
    }

    Dialog(
        onDismissRequest = { animateAndDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(200))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { animateAndDismiss() },
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = expandVertically(animationSpec = tween(260)) + fadeIn(animationSpec = tween(260)),
                    exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(200))
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {},
                        colors = CardDefaults.cardColors(containerColor = SheetBgColor),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, SheetGoldColor.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = TranslationProvider.translate("COUNTDOWN_DELETE_CONFIRM_TITLE", currentLang),
                                color = SheetGoldColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = TranslationProvider.translate("COUNTDOWN_DELETE_CONFIRM_MSG", currentLang),
                                color = Color(0xFFE6E1E5),
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(22.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { animateAndDismiss() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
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
                                    onClick = { animateAndDismiss(onConfirmDelete) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFF5252).copy(alpha = 0.15f),
                                        contentColor = Color(0xFFFF5252)
                                    )
                                ) {
                                    Text(
                                        text = TranslationProvider.translate("COUNTDOWN_DELETE_BTN", currentLang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripCountdownDatePickerSheet(
    initialDateIso: String,
    isCustomEvent: Boolean,
    currentLang: AppLanguage,
    onDismissRequest: () -> Unit,
    onDateConfirmed: (String) -> Unit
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
        animationSpec = tween(durationMillis = 250),
        label = "dateSheetAlpha"
    )
    val contentTranslationY by animateFloatAsState(
        targetValue = if (isClosing) 90f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "dateSheetTranslationY"
    )

    fun animateAndDismiss(afterClose: () -> Unit = onDismissRequest) {
        scope.launch {
            isClosing = true
            delay(90.milliseconds)
            sheetState.hide()
            delay(150.milliseconds)
            afterClose()
        }
    }

    val todayUtcMillis = remember {
        CountdownCalculator.isoToUtcMidnightMillis(CountdownCalculator.todayIso()) ?: System.currentTimeMillis()
    }
    val initialMillis = remember(initialDateIso) {
        CountdownCalculator.isoToUtcMidnightMillis(initialDateIso)
            ?.coerceAtLeast(todayUtcMillis)
            ?: todayUtcMillis
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis >= todayUtcMillis
            }
        }
    )

    val previewSelectedIso = remember(datePickerState.selectedDateMillis, initialDateIso) {
        datePickerState.selectedDateMillis?.let { CountdownCalculator.utcMillisToIso(it) } ?: initialDateIso
    }
    val previewFormattedDate = remember(previewSelectedIso, currentLang) {
        CountdownCalculator.formatDisplayDate(previewSelectedIso, currentLang, shortMonth = false)
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        dragHandle = null,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = true,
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
                    .background(SheetBgColor)
                    .graphicsLayer {
                        alpha = contentAlpha
                        translationY = contentTranslationY
                    }
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Tirador superior estándar
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 10.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                )

                // Título dorado centrado
                Text(
                    text = TranslationProvider.translate(
                        if (isCustomEvent) "COUNTDOWN_STEP_2_CUSTOM_DATE" else "COUNTDOWN_STEP_2_DATE",
                        currentLang
                    ),
                    color = SheetGoldColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                )

                QueueHubDecoratedDivider(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )

                // Calendario estándar Material 3 dentro de contenedor estilizado Queue Hub
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = StepCardBgColor,
                    contentColor = SheetGoldColor
                ) {
                    MaterialTheme(
                        colorScheme = darkColorScheme(
                            primary = SheetGoldColor,
                            onPrimary = Color.Black,
                            surface = StepCardBgColor,
                            onSurface = Color.White,
                            surfaceVariant = FieldSurfaceColor,
                            onSurfaceVariant = Color(0xFFE6E1E5),
                            outlineVariant = Color.White.copy(alpha = 0.08f)
                        ),
                        typography = MaterialTheme.typography
                    ) {
                        CompositionLocalProvider(LocalContentColor provides SheetGoldColor) {
                            DatePicker(
                                state = datePickerState,
                                title = null,
                                headline = {
                                    Text(
                                        text = previewFormattedDate,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 17.sp,
                                        modifier = Modifier.padding(start = 18.dp, top = 8.dp, bottom = 8.dp)
                                    )
                                },
                                showModeToggle = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                colors = DatePickerDefaults.colors(
                                    containerColor = StepCardBgColor,
                                    headlineContentColor = SheetGoldColor,
                                    navigationContentColor = SheetGoldColor,
                                    weekdayContentColor = SheetGoldColor.copy(alpha = 0.85f),
                                    subheadContentColor = Color.White,
                                    yearContentColor = Color.White,
                                    currentYearContentColor = SheetGoldColor,
                                    selectedYearContentColor = Color.Black,
                                    selectedYearContainerColor = SheetGoldColor,
                                    dayContentColor = Color.White,
                                    disabledDayContentColor = Color.White.copy(alpha = 0.22f),
                                    selectedDayContentColor = Color.Black,
                                    selectedDayContainerColor = SheetGoldColor,
                                    todayContentColor = SheetGoldColor,
                                    todayDateBorderColor = SheetGoldColor,
                                    dividerColor = Color.White.copy(alpha = 0.08f),
                                    dateTextFieldColors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        cursorColor = SheetGoldColor,
                                        focusedBorderColor = SheetGoldColor,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                        focusedLabelColor = SheetGoldColor,
                                        unfocusedLabelColor = Color.White.copy(alpha = 0.7f),
                                        focusedPlaceholderColor = Color.White.copy(alpha = 0.45f),
                                        unfocusedPlaceholderColor = Color.White.copy(alpha = 0.45f),
                                        errorTextColor = Color.White,
                                        errorBorderColor = Color(0xFFFF8A80),
                                        errorLabelColor = Color(0xFFFF8A80),
                                        errorSupportingTextColor = Color(0xFFFF8A80),
                                        focusedSupportingTextColor = Color.White.copy(alpha = 0.7f),
                                        unfocusedSupportingTextColor = Color.White.copy(alpha = 0.6f)
                                    )
                                )
                            )
                        }
                    }
                }

                // Botones inferiores igualados al editor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { animateAndDismiss() },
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
                            val selectedIso = datePickerState.selectedDateMillis?.let {
                                CountdownCalculator.utcMillisToIso(it)
                            } ?: initialDateIso
                            animateAndDismiss { onDateConfirmed(selectedIso) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SheetGoldColor,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = TranslationProvider.translate("COUNTDOWN_ACCEPT_BTN", currentLang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Botón flotante circular de cerrar (X) dorado estándar
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-16).dp, y = (-14).dp)
                    .size(28.dp)
                    .shadow(4.dp, CircleShape)
                    .background(SheetBgColor, CircleShape)
                    .border(1.5.dp, SheetGoldColor, CircleShape)
                    .clickable { animateAndDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar",
                    tint = SheetGoldColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EditorStepCard(
    stepNumber: Int,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = StepCardBgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(SheetGoldColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stepNumber.toString(),
                        color = SheetBgColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
            content()
        }
    }
}

@Composable
private fun SlidingSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(FieldSurfaceColor, RoundedCornerShape(12.dp))
            .padding(3.dp)
    ) {
        val tabWidth = maxWidth / options.size.coerceAtLeast(1)
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "countdownSegmentIndicator"
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(x = indicatorOffset.roundToPx(), y = 0) }
                .width(tabWidth)
                .height(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(SheetGoldColor)
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) SheetBgColor else Color.White.copy(alpha = 0.85f),
                    animationSpec = tween(200),
                    label = "segmentTextColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Preview(name = "Días para.... Estado Vacío")
@Composable
private fun TripCountdownEmptyPreview() {
    QueueHubTheme(darkTheme = true, dynamicColor = false) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(SheetBgColor)
                .padding(top = 16.dp)
        ) {
            TripCountdownListContent(
                events = emptyList(),
                currentLang = AppLanguage.ES,
                nestedScrollConnection = remember { object : NestedScrollConnection {} },
                onCreateClick = {},
                onLongPressEdit = {}
            )
        }
    }
}

@Preview(name = "Días para.... Con 2 Viajes")
@Composable
private fun TripCountdownPopulatedPreview() {
    QueueHubTheme(darkTheme = true, dynamicColor = false) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(SheetBgColor)
                .padding(top = 16.dp)
        ) {
            TripCountdownListContent(
                events = listOf(
                    TripCountdownEvent(
                        parkId = ThemePark.WARNER.id,
                        targetDateIso = CountdownCalculator.defaultFutureIso(24),
                        displayStyle = CountdownDisplayStyle.DAYS_ONLY,
                        fontStyle = CountdownFontStyle.OUTFIT_EXTRABOLD,
                        frameStyle = CountdownFrameStyle.GOLD,
                        backgroundType = CountdownBackgroundType.GRADIENT,
                        backgroundPresetId = "starry_night"
                    ),
                    TripCountdownEvent(
                        parkId = ThemePark.EUROPA_PARK.id,
                        targetDateIso = CountdownCalculator.defaultFutureIso(78),
                        displayStyle = CountdownDisplayStyle.MONTHS_AND_DAYS,
                        fontStyle = CountdownFontStyle.SERIF,
                        frameStyle = CountdownFrameStyle.DOUBLE,
                        backgroundType = CountdownBackgroundType.SOLID,
                        backgroundPresetId = "warm_cream"
                    )
                ),
                currentLang = AppLanguage.ES,
                nestedScrollConnection = remember { object : NestedScrollConnection {} },
                onCreateClick = {},
                onLongPressEdit = {}
            )
        }
    }
}
