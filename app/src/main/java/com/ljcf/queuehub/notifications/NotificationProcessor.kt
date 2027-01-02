package com.ljcf.queuehub.notifications

import android.content.Context
import com.ljcf.queuehub.data.LocalRideObservationStore
import com.ljcf.queuehub.data.QueueTimesApi
import com.ljcf.queuehub.data.Ride
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.R
import com.ljcf.queuehub.notifications.data.AlertType
import com.ljcf.queuehub.notifications.data.AppDatabase
import kotlinx.coroutines.coroutineScope

class NotificationProcessor(private val context: Context) {

    private val database = AppDatabase.getDatabase(context)
    private val alertDao = database.alertDao()
    private val notificationHelper = NotificationHelper(context)

    suspend fun processNotifications() = coroutineScope {
        val prefs = context.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
        val notificationsEnabled = prefs.getBoolean("global_notifications_enabled", true)
        if (!notificationsEnabled) return@coroutineScope

        val allAlerts = alertDao.getAllAlerts()
        if (allAlerts.isEmpty()) return@coroutineScope

        // Agrupar alertas por parque para hacer menos llamadas a la API
        val alertsByPark = allAlerts.groupBy { it.parkId }

        alertsByPark.forEach { [parkId, alerts] ->
            val park = ThemePark.entries.find { it.id == parkId } ?: return@forEach
            
            try {
                // Verificar si el parque está abierto antes de procesar
                val isParkOpen = QueueTimesApi.instance.isParkOpen(park)
                
                if (!isParkOpen) {
                    // Si el parque está cerrado, comprobamos el horario para ver si toca borrar o solo resetear
                    val schedule = QueueTimesApi.instance.getParkSchedule(park)
                    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    sdf.timeZone = java.util.TimeZone.getTimeZone(park.timeZone)
                    val nowMillis = System.currentTimeMillis()
                    val todayStr = sdf.format(java.util.Date(nowMillis))
                    
                    // Buscamos la hora de cierre oficial más tardía para hoy
                    val latestClosingTimeMillis = schedule
                        .filter { it.date.startsWith(todayStr) }
                        .mapNotNull { scheduleDay ->
                            val closingTime = scheduleDay.closingTime ?: return@mapNotNull null
                            val clean = closingTime.replace("Z", "+00:00")
                            try {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                    java.time.OffsetDateTime.parse(clean).toInstant().toEpochMilli()
                                } else {
                                    val sdfParser = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.getDefault())
                                    sdfParser.timeZone = java.util.TimeZone.getTimeZone("UTC")
                                    sdfParser.parse(closingTime.substringBefore("+").substringBefore("Z"))?.time ?: 0L
                                }
                            } catch (_: Exception) { 0L }
                        }
                        .maxOrNull() ?: 0L

                    val oneHourMargin = 60 * 60 * 1000
                    
                    // Si ya ha pasado más de 1 hora del cierre oficial, borramos las alertas definitivamente
                    if (latestClosingTimeMillis > 0 && nowMillis > (latestClosingTimeMillis + oneHourMargin)) {
                        alertDao.clearParkAlerts(parkId)
                    } else {
                        // Si está cerrado, pero aún no ha pasado el margen (o es temprano),
                        // reseteamos triggers solo de ESTE parque por si hay reaperturas o extensiones.
                        alertDao.resetParkTriggered(parkId)
                    }
                    return@forEach
                }

                // Obtener tiempos actuales
                val response = QueueTimesApi.instance.getQueueTimes(park)
                val currentRides = mutableListOf<Ride>()
                response.lands.forEach { currentRides.addAll(it.rides) }
                currentRides.addAll(response.rides)

                // Aprovechar el refresco en segundo plano para registrar paradas cortas localmente
                LocalRideObservationStore.recordObservations(
                    context = context,
                    park = park,
                    rides = currentRides,
                    isParkOpen = true,
                )

                alerts.forEach { alert ->
                    val currentRide = currentRides.find { it.name == alert.rideName } ?: return@forEach

                    // Lógica 1: Cerrado -> Abierto
                    if (alert.type == AlertType.OPENING) {
                        if (!alert.lastStateOpen && currentRide.isOpen && !alert.isTriggered) {
                            notificationHelper.sendRideNotification(
                                parkId = parkId,
                                rideName = alert.rideName,
                                message = context.getString(R.string.notification_ride_opened),
                                notificationId = alert.rideId.hashCode()
                            )
                            alertDao.setTriggered(alert.rideId, true)
                        }
                        // Actualizar último estado conocido para la próxima comprobación
                        if (alert.lastStateOpen != currentRide.isOpen) {
                            alertDao.updateLastState(alert.rideId, currentRide.isOpen)
                        }
                    }

                    // Lógica 2: Tiempo de espera <= X
                    if (alert.type == AlertType.WAIT_TIME && alert.waitTimeThreshold != null) {
                        if (currentRide.isOpen && currentRide.waitTime <= alert.waitTimeThreshold) {
                            if (!alert.isTriggered) {
                                val message = if (currentRide.waitTime == alert.waitTimeThreshold) {
                                    context.getString(R.string.notification_wait_time_exact, currentRide.waitTime)
                                } else {
                                    context.getString(R.string.notification_wait_time_lower, currentRide.waitTime)
                                }
                                notificationHelper.sendRideNotification(
                                    parkId = parkId,
                                    rideName = alert.rideName,
                                    message = message,
                                    notificationId = alert.rideId.hashCode()
                                )
                                alertDao.setTriggered(alert.rideId, true)
                            }
                        } else {
                            // Si el tiempo está por encima del umbral, reseteamos el trigger 
                            // para que pueda volver a avisar si vuelve a bajar.
                            if (alert.isTriggered) {
                                alertDao.setTriggered(alert.rideId, false)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
