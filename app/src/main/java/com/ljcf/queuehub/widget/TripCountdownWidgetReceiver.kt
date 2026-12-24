package com.ljcf.queuehub.widget

import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receiver del widget 2×2 «Días para....».
 * Gestiona el respaldo periódico en onEnabled/onDisabled y escucha cambios de fecha/hora/zona
 * para descontar días exactamente al llegar la medianoche local.
 */
class TripCountdownWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = TripCountdownWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        TripCountdownWidgetWorker.schedulePeriodic(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        TripCountdownWidgetWorker.cancel(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                val pendingResult = goAsync()
                val appContext = context.applicationContext
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        TripCountdownWidgetUpdater.refreshAll(appContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
