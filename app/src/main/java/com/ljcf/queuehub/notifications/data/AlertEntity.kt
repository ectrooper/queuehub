package com.ljcf.queuehub.notifications.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ride_alerts")
data class AlertEntity(
    @PrimaryKey val rideId: String,
    val rideName: String,
    val parkId: String,
    val type: AlertType,
    val waitTimeThreshold: Int? = null,
    val isTriggered: Boolean = false,
    val lastStateOpen: Boolean = true // Para detectar el cambio de cerrado a abierto
)

enum class AlertType {
    OPENING,
    WAIT_TIME
}
