package com.ljcf.queuehub.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import com.ljcf.queuehub.MainActivity
import com.ljcf.queuehub.R
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.data.TripCountdownEvent
import com.ljcf.queuehub.data.TripCountdownRepository
import com.ljcf.queuehub.ui.components.QueueHubSeasonalTitle
import com.ljcf.queuehub.ui.components.TripCountdownCard2x2
import com.ljcf.queuehub.ui.theme.QueueHubTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Actividad de configuración (y reconfiguración) del widget 2×2 «Días para....».
 * Permite elegir cualquiera de los eventos creados en la app, o abrir directamente
 * «Días para....» para crear uno y seleccionarlo al volver.
 */
class TripCountdownWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var eventsState by mutableStateOf<List<TripCountdownEvent>>(emptyList())
    private var currentLangState by mutableStateOf(AppLanguage.ES)
    private var selectedEventIdState by mutableStateOf<String?>(null)
    private var isSavingState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        // Resultado por defecto CANCELED si el usuario pulsa atrás sin elegir evento
        val cancelResult = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_CANCELED, cancelResult)

        reloadState()
        loadCurrentAssignedEventId()

        setContent {
            val currentDensity = LocalDensity.current
            val fixedDensity = Density(density = currentDensity.density, fontScale = 1f)

            CompositionLocalProvider(LocalDensity provides fixedDensity) {
                QueueHubTheme(darkTheme = true, dynamicColor = false) {
                    TripCountdownWidgetConfigScreen(
                        events = eventsState,
                        currentLang = currentLangState,
                        currentSelectedEventId = selectedEventIdState,
                        isSaving = isSavingState,
                        onSelectEvent = { event -> handleEventSelected(event) },
                        onOpenCountdownsInApp = { openCountdownsInApp() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresca la lista automáticamente al volver de crear/editar un evento en la app
        reloadState()
    }

    private fun reloadState() {
        currentLangState = AppLanguage.getSelectedLanguage(this)
        eventsState = TripCountdownRepository.loadEventsStatic(this)
    }

    private fun loadCurrentAssignedEventId() {
        val context = this
        lifecycleScope.launch {
            try {
                val assignedId = withContext(Dispatchers.IO) {
                    val manager = GlanceAppWidgetManager(context)
                    val glanceId = manager.getGlanceIdBy(appWidgetId)
                    val prefs: Preferences = getAppWidgetState(
                        context,
                        PreferencesGlanceStateDefinition,
                        glanceId
                    )
                    prefs[TripCountdownWidgetUpdater.KEY_EVENT_ID]
                }
                selectedEventIdState = assignedId
            } catch (_: Exception) {
                // Primera configuración del widget (aún sin estado previo)
            }
        }
    }

    private fun openCountdownsInApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra(TripCountdownWidgetUpdater.EXTRA_OPEN_COUNTDOWNS, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
    }

    private fun handleEventSelected(event: TripCountdownEvent) {
        if (isSavingState) return
        isSavingState = true
        val context = this
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val manager = GlanceAppWidgetManager(context)
                    val glanceId = manager.getGlanceIdBy(appWidgetId)

                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[TripCountdownWidgetUpdater.KEY_EVENT_ID] = event.id
                            this[TripCountdownWidgetUpdater.KEY_REVISION] = System.currentTimeMillis()
                        }
                    }

                    TripCountdownWidget().update(context, glanceId)
                    TripCountdownWidgetWorker.schedulePeriodic(context)
                }

                val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setResult(RESULT_OK, resultValue)
                finish()
            } catch (e: Throwable) {
                e.printStackTrace()
                isSavingState = false
            }
        }
    }
}

@Composable
private fun TripCountdownWidgetConfigScreen(
    events: List<TripCountdownEvent>,
    currentLang: AppLanguage,
    currentSelectedEventId: String?,
    isSaving: Boolean,
    onSelectEvent: (TripCountdownEvent) -> Unit,
    onOpenCountdownsInApp: () -> Unit
) {
    val backgroundBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF2D1640),
            Color(0xFF1C1B1F),
            Color(0xFF0D1B2A)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            QueueHubSeasonalTitle(
                fontSize = 26.sp,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ico_dias_para_256),
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = TranslationProvider.translate("COUNTDOWN_TITLE", currentLang),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = TranslationProvider.translate("COUNTDOWN_WIDGET_CONFIG_SUBTITLE", currentLang),
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(22.dp))

            if (events.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF16192C)),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFD54F).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ico_dias_para_256),
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = TranslationProvider.translate("COUNTDOWN_WIDGET_CONFIG_EMPTY_TITLE", currentLang),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = TranslationProvider.translate("COUNTDOWN_WIDGET_CONFIG_EMPTY_DESC", currentLang),
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Button(
                            onClick = onOpenCountdownsInApp,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD54F),
                                contentColor = Color(0xFF131524)
                            ),
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = TranslationProvider.translate("COUNTDOWN_WIDGET_CREATE_CTA", currentLang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            } else {
                // Cuadrícula 2 columnas con las tarjetas reales 2×2
                val rows = events.chunked(2)
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rows.forEach { rowEvents ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowEvents.forEach { event ->
                                val isCurrent = event.id == currentSelectedEventId
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(24.dp))
                                        .then(
                                            if (isCurrent) {
                                                Modifier.border(
                                                    width = 2.5.dp,
                                                    color = Color(0xFFFFD54F),
                                                    shape = RoundedCornerShape(24.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable(enabled = !isSaving) {
                                            onSelectEvent(event)
                                        }
                                ) {
                                    TripCountdownCard2x2(
                                        event = event,
                                        currentLang = currentLang,
                                        modifier = Modifier.fillMaxWidth(),
                                        enableLongPressEdit = false
                                    )

                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFFD54F)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color(0xFF131524),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowEvents.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                OutlinedButton(
                    onClick = onOpenCountdownsInApp,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD54F)),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = TranslationProvider.translate("COUNTDOWN_WIDGET_MANAGE_CTA", currentLang),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (isSaving) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFFFFD54F))
            }
        }
    }
}
