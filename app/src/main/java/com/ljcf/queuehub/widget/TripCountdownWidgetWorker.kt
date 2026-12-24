package com.ljcf.queuehub.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Worker periódico ligero de respaldo para asegurar que los widgets 2×2 de «Días para....»
 * descuentan los días incluso en dispositivos que restringen broadcasts en reposo nocturno.
 */
class TripCountdownWidgetWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val manager = GlanceAppWidgetManager(applicationContext)
            val activeIds = manager.getGlanceIds(TripCountdownWidget::class.java)
            if (activeIds.isEmpty()) {
                cancel(applicationContext)
                return Result.success()
            }
            TripCountdownWidgetUpdater.refreshAll(applicationContext)
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "TripCountdownWidgetSync"
        private const val REPEAT_INTERVAL_HOURS = 6L

        /**
         * Calcula los milisegundos restantes hasta la próxima medianoche local (+30 s de margen).
         */
        fun millisUntilNextMidnight(now: Calendar = Calendar.getInstance()): Long {
            val nextMidnight = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 30)
                set(Calendar.MILLISECOND, 0)
            }
            return (nextMidnight.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
        }

        /**
         * Programa el trabajo periódico con política KEEP (nunca reinicia ni provoca bucles).
         */
        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<TripCountdownWidgetWorker>(
                REPEAT_INTERVAL_HOURS,
                TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
