package com.ljcf.queuehub.wear

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.ljcf.queuehub.widget.WarnerWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PhoneWearableListenerService : WearableListenerService() {

    override fun onMessageReceived(messageEvent: MessageEvent) {
        super.onMessageReceived(messageEvent)

        val scope = CoroutineScope(Dispatchers.IO)

        when (messageEvent.path) {
            "/select_park" -> {
                val parkId = String(messageEvent.data, Charsets.UTF_8)
                if (parkId.isNotEmpty()) {
                    scope.launch {
                        // 1. Guardar el parque seleccionado en las preferencias globales de la app
                        saveGlobalSelectedPark(applicationContext, parkId)
                        
                        // 2. Obtener datos y sincronizar con Wear OS de forma totalmente independiente
                        PhoneWearableSyncManager.fetchAndSyncPark(applicationContext, parkId)

                        // 3. Si además hay widgets instalados en el teléfono, actualizarlos también
                        tryUpdateWidget(applicationContext, parkId)
                    }
                }
            }
            "/request_update" -> {
                val parkId = String(messageEvent.data, Charsets.UTF_8).ifEmpty {
                    getGlobalSelectedPark(applicationContext)
                }
                PhoneWearableSyncManager.fetchAndSyncPark(applicationContext, parkId)
            }
        }
    }

    private fun saveGlobalSelectedPark(context: Context, parkId: String) {
        val globalPrefs = context.getSharedPreferences("QueueHubExperimentalPrefs", MODE_PRIVATE)
        globalPrefs.edit { putString("selected_park_id", parkId) }
    }

    private fun getGlobalSelectedPark(context: Context): String {
        val globalPrefs = context.getSharedPreferences("QueueHubExperimentalPrefs", MODE_PRIVATE)
        return globalPrefs.getString("selected_park_id", "warner") ?: "warner"
    }

    private suspend fun tryUpdateWidget(context: Context, parkId: String) {
        try {
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(WarnerWidget::class.java)
            if (glanceIds.isNotEmpty()) {
                glanceIds.forEach { glanceId ->
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[stringPreferencesKey("selected_park_id")] = parkId
                        }
                    }
                }
                WarnerWidget.refreshData(context)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
