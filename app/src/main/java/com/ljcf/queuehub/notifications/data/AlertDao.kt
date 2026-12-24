package com.ljcf.queuehub.notifications.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertDao {
    @Query("SELECT * FROM ride_alerts")
    fun getAllAlertsFlow(): Flow<List<AlertEntity>>

    @Query("SELECT * FROM ride_alerts")
    suspend fun getAllAlerts(): List<AlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: AlertEntity)

    @Query("DELETE FROM ride_alerts WHERE rideId = :rideId")
    suspend fun deleteAlert(rideId: String)

    @Query("UPDATE ride_alerts SET isTriggered = :triggered WHERE rideId = :rideId")
    suspend fun setTriggered(rideId: String, triggered: Boolean)

    @Query("UPDATE ride_alerts SET lastStateOpen = :isOpen WHERE rideId = :rideId")
    suspend fun updateLastState(rideId: String, isOpen: Boolean)

    @Query("UPDATE ride_alerts SET isTriggered = 0 WHERE parkId = :parkId")
    suspend fun resetParkTriggered(parkId: String)

    @Query("UPDATE ride_alerts SET isTriggered = 0")
    suspend fun resetAllTriggered()

    @Query("DELETE FROM ride_alerts WHERE parkId = :parkId")
    suspend fun clearParkAlerts(parkId: String)

    @Query("DELETE FROM ride_alerts")
    suspend fun clearAll()
}
