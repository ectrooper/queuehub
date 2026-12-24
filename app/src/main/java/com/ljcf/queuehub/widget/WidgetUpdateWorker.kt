package com.ljcf.queuehub.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.ExistingWorkPolicy
import com.ljcf.queuehub.notifications.NotificationProcessor
import com.ljcf.queuehub.wear.PhoneWearableSyncManager
import java.util.concurrent.TimeUnit

class WidgetUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            // Actualizar Widget
            WarnerWidget.refreshData(applicationContext)
            
            // Sincronizar parque activo con Wear OS
            val globalPrefs = applicationContext.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
            val selectedParkId = globalPrefs.getString("selected_park_id", "warner") ?: "warner"
            PhoneWearableSyncManager.fetchAndSyncPark(applicationContext, selectedParkId)

            // Procesar Notificaciones
            NotificationProcessor(applicationContext).processNotifications()
            
            // Programar la siguiente actualización en 5 minutos
            scheduleNext(applicationContext)
            
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "WidgetUpdateWork"

        fun scheduleNext(context: Context) {
            val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>()
                .setInitialDelay(5, TimeUnit.MINUTES)
                .build()
            
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
        
        fun startImmediately(context: Context) {
            val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>()
                .build()
            
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
