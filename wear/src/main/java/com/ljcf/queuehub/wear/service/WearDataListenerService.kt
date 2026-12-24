package com.ljcf.queuehub.wear.service

import androidx.wear.tiles.TileService
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import com.ljcf.queuehub.wear.data.WearDataStore
import com.ljcf.queuehub.wear.tile.ParkQueueTileService
import com.ljcf.queuehub.wear.tile.ParkShowsTileService

class WearDataListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        super.onDataChanged(dataEvents)

        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED && event.dataItem.uri.path == "/queue_data") {
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                val json = dataMap.getString("json_data")
                val langCode = dataMap.getString("language_code")
                if (!langCode.isNullOrEmpty()) {
                    WearDataStore.saveLanguageCode(applicationContext, langCode)
                }
                if (!json.isNullOrEmpty()) {
                    WearDataStore.saveQueueData(applicationContext, json)

                    try {
                        val updater = TileService.getUpdater(applicationContext)
                        updater.requestUpdate(ParkQueueTileService::class.java)
                        updater.requestUpdate(ParkShowsTileService::class.java)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }
}
