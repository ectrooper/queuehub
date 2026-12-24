package com.ljcf.queuehub.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class WarnerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WarnerWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // Asegurar que el worker de actualización periódica esté funcionando
        WidgetUpdateWorker.scheduleNext(context)

        // Trigger background data fetch when widget updates
        MainScope().launch {
            try {
                WarnerWidget.refreshData(context)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }
}
