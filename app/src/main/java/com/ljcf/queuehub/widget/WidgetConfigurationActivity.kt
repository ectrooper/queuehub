package com.ljcf.queuehub.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.ui.components.QueueHubSeasonalTitle
import com.ljcf.queuehub.ui.theme.QueueHubTheme
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close

class WidgetConfigurationActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Find the widget id from the intent.
        val extras = intent.extras
        if (extras != null) {
            appWidgetId = extras.getInt(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
        }

        // If this activity was started with an invalid widget ID, finish with canceled.
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        // Set the result to CANCELED by default, in case the user backs out.
        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_CANCELED, resultValue)

        setContent {
            val currentDensity = LocalDensity.current
            val fixedDensity = Density(density = currentDensity.density, fontScale = 1f)

            CompositionLocalProvider(LocalDensity provides fixedDensity) {
                QueueHubTheme(darkTheme = true, dynamicColor = false) {
                    WidgetConfigScreen(
                        onParkSelected = { park ->
                            handleParkSelection(park)
                        }
                    )
                }
            }
        }
    }

    private fun handleParkSelection(park: ThemePark) {
        val context = this
        MainScope().launch {
            try {
                // Get Glance ID for this widget instance
                val manager = GlanceAppWidgetManager(context)
                val glanceId = manager.getGlanceIdBy(appWidgetId)

                // Save selected park ID into the widget preferences
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    val globalPrefs = context.getSharedPreferences("QueueHubExperimentalPrefs", MODE_PRIVATE)
                    val isHsnActive = globalPrefs.getBoolean("is_hsn_active", false)
                    
                    prefs.toMutablePreferences().apply {
                        this[stringPreferencesKey("selected_park_id")] = park.id
                        this[booleanPreferencesKey("is_hsn_active")] = isHsnActive
                    }
                }

                // Trigger refresh for the widget to load immediate correct details
                WarnerWidget.refreshData(context)

                // Return RESULT_OK to the host
                val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setResult(RESULT_OK, resultValue)
                finish()
            } catch (e: Throwable) {
                e.printStackTrace()
                // Return RESULT_OK anyway to make sure we don't block
                val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setResult(RESULT_OK, resultValue)
                finish()
            }
        }
    }
}

@Composable
fun WidgetConfigScreen(onParkSelected: (ThemePark) -> Unit) {
    val context = LocalContext.current
    val currentLang = remember { AppLanguage.getSelectedLanguage(context) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredParks = remember(searchQuery, currentLang) {
        ThemePark.entries.filter {
            it.displayName.contains(searchQuery, ignoreCase = true) ||
            TranslationProvider.translate(it.country, currentLang).contains(searchQuery, ignoreCase = true)
        }
    }

    val groupedParks = remember(filteredParks, currentLang) {
        val spainTitle = TranslationProvider.translate("COUNTRY_SPAIN", currentLang)
        filteredParks.groupBy { TranslationProvider.translate(it.country, currentLang) }
            .toList()
            .sortedWith(compareBy { pair ->
                val country = pair.first
                if (country == spainTitle) "" else country
            })
            .associate { pair ->
                val country = pair.first
                val parks = pair.second
                val sortedParks = if (country == spainTitle) {
                    parks // Mantener orden original para España
                } else {
                    parks.sortedBy { it.displayName }
                }
                country to sortedParks
            }
    }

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
            .background(backgroundBrush),
        contentAlignment = Alignment.Center
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = 32.dp, bottom = 24.dp)
        ) {
            item {
                QueueHubSeasonalTitle(
                    fontSize = 28.sp,
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                )

                Text(
                    text = TranslationProvider.translate("SELECCIONA_PARQUE_WIDGET", currentLang),
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    placeholder = { 
                        Text(
                            TranslationProvider.translate("BUSCAR_PARQUE", currentLang), 
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 14.sp
                        ) 
                    },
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
            }

            groupedParks.forEach { entry ->
                val country = entry.key
                val parksInCountry = entry.value
                item {
                    val flag = parksInCountry.firstOrNull()?.getCountryFlag() ?: ""
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 8.dp, start = 4.dp)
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

                items(parksInCountry) { park ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .shadow(12.dp, RoundedCornerShape(20.dp))
                            .clickable { onParkSelected(park) },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF131524)),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.15f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = park.logoRes),
                                    contentDescription = park.displayName,
                                    modifier = Modifier.size(38.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = park.displayName,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = TranslationProvider.translate("VER_TIEMPOS_WIDGET", currentLang),
                                    color = Color(0xFF989DB0),
                                    fontSize = 11.sp
                                )
                            }
                        }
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
