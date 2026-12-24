package com.ljcf.queuehub.widget

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Constantes compartidas y coordinador de refresco inmediato para todos los widgets 2×2
 * de «Días para....» activos en la pantalla de inicio.
 */
object TripCountdownWidgetUpdater {
    const val EXTRA_OPEN_COUNTDOWNS = "open_countdowns"
    val KEY_EVENT_ID = stringPreferencesKey("selected_event_id")
    val KEY_REVISION = longPreferencesKey("update_revision")

    private val updaterScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Lanza un refresco asíncrono sin bloquear el hilo principal (ideal desde ViewModel/Activity).
     */
    fun refreshAllAsync(context: Context) {
        val appContext = context.applicationContext
        updaterScope.launch {
            refreshAll(appContext)
        }
    }

    /**
     * Actualiza el estado DataStore de cada widget activo y fuerza su repintado explícito.
     */
    suspend fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        try {
            val manager = GlanceAppWidgetManager(appContext)
            val glanceIds = manager.getGlanceIds(TripCountdownWidget::class.java)
            if (glanceIds.isEmpty()) return

            val widget = TripCountdownWidget()
            val revision = System.currentTimeMillis()
            for (glanceId in glanceIds) {
                try {
                    updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[KEY_REVISION] = revision
                        }
                    }
                    widget.update(appContext, glanceId)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
