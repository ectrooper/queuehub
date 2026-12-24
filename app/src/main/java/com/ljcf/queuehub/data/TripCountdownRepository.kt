package com.ljcf.queuehub.data

import android.content.Context
import androidx.core.content.edit
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class TripCountdownRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadEvents(): List<TripCountdownEvent> {
        val json = prefs.getString(KEY_EVENTS_JSON, null) ?: return emptyList()
        val parsed = deserializeEvents(json)
        return sortEvents(parsed).take(MAX_TRIP_COUNTDOWNS)
    }

    fun addEvent(event: TripCountdownEvent): List<TripCountdownEvent> {
        val current = loadEvents().toMutableList()
        if (current.size >= MAX_TRIP_COUNTDOWNS) {
            TripCountdownImageStore.clearDraftImages(appContext)
            return current
        }
        val finalized = TripCountdownImageStore.finalizeEventImagesForSave(appContext, event)
        current.add(finalized)
        val sorted = sortEvents(current).take(MAX_TRIP_COUNTDOWNS)
        saveEvents(sorted)
        TripCountdownImageStore.pruneOrphanPermanentImages(appContext, sorted)
        TripCountdownImageStore.clearDraftImages(appContext)
        return sorted
    }

    fun updateEvent(updated: TripCountdownEvent): List<TripCountdownEvent> {
        val finalized = TripCountdownImageStore.finalizeEventImagesForSave(appContext, updated)
        val current = loadEvents().map { existing ->
            if (existing.id == finalized.id) finalized else existing
        }
        val sorted = sortEvents(current).take(MAX_TRIP_COUNTDOWNS)
        saveEvents(sorted)
        TripCountdownImageStore.pruneOrphanPermanentImages(appContext, sorted)
        TripCountdownImageStore.clearDraftImages(appContext)
        return sorted
    }

    fun deleteEvent(eventId: String): List<TripCountdownEvent> {
        val existing = loadEvents()
        val deletedEvent = existing.firstOrNull { it.id == eventId }
        val remaining = existing.filterNot { it.id == eventId }
        val sorted = sortEvents(remaining)
        saveEvents(sorted)
        deletedEvent?.let { TripCountdownImageStore.deleteImagesForEvent(appContext, it) }
        TripCountdownImageStore.pruneOrphanPermanentImages(appContext, sorted)
        TripCountdownImageStore.clearDraftImages(appContext)
        return sorted
    }

    private fun saveEvents(events: List<TripCountdownEvent>) {
        prefs.edit {
            putString(KEY_EVENTS_JSON, serializeEvents(events))
        }
    }

    companion object {
        const val PREFS_NAME = "QueueHubTripCountdowns"
        const val KEY_EVENTS_JSON = "trip_countdown_events_v1"

        private val moshi: Moshi by lazy {
            Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
        }

        private val payloadAdapter by lazy {
            moshi.adapter(TripCountdownListPayload::class.java)
        }

        fun serializeEvents(events: List<TripCountdownEvent>): String {
            return payloadAdapter.toJson(TripCountdownListPayload(events))
        }

        fun deserializeEvents(json: String?): List<TripCountdownEvent> {
            if (json.isNullOrBlank()) return emptyList()
            return try {
                payloadAdapter.fromJson(json)?.events ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }

        /**
         * Ordena los viajes poniendo primero los próximos (más cercano primero)
         * y al final los ya finalizados (más reciente primero).
         */
        fun sortEvents(
            events: List<TripCountdownEvent>,
            todayIso: String = CountdownCalculator.todayIso()
        ): List<TripCountdownEvent> {
            val upcoming = events
                .filter { it.targetDateIso >= todayIso }
                .sortedWith(compareBy<TripCountdownEvent> { it.targetDateIso }.thenBy { it.createdAt })
            val past = events
                .filter { it.targetDateIso < todayIso }
                .sortedWith(compareByDescending<TripCountdownEvent> { it.targetDateIso }.thenBy { it.createdAt })
            return upcoming + past
        }

        fun loadEventsStatic(context: Context): List<TripCountdownEvent> {
            return TripCountdownRepository(context).loadEvents()
        }
    }
}
