package com.ljcf.queuehub.wear.data

import android.content.Context
import androidx.core.content.edit
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class WearRideState(
    val name: String,
    val waitTime: Int,
    val isOpen: Boolean,
    val status: String? = null,
)

@JsonClass(generateAdapter = true)
data class WearShowState(
    val id: String = "",
    val name: String = "",
    val locationName: String? = null,
    @param:Json(name = "status") val status: String = "OPERATING",
    val dates: Map<String, List<String>> = emptyMap(),
    val showtimes: List<String> = emptyList(),
    val durationMinutes: Int? = null,
    val durationText: String? = null,
    val source: String = "Web Oficial",
)

@JsonClass(generateAdapter = true)
data class WearQueueData(
    val parkId: String,
    val parkName: String,
    val lastUpdated: String,
    val isParkOpen: Boolean,
    val crowdLevel: String? = null,
    val temp: Double? = null,
    val weatherCode: Int? = null,
    val rides: List<WearRideState> = emptyList(),
    val shows: List<WearShowState> = emptyList(),
    val timeZone: String? = null,
    val languageCode: String? = "es"
)

object WearDataStore {

    private const val PREFS_NAME = "queue_hub_wear_prefs"
    private const val KEY_QUEUE_DATA = "key_queue_data"
    private const val KEY_SELECTED_PARK_ID = "key_selected_park_id"
    private const val KEY_LAST_UPDATED_MILLIS = "key_last_updated_millis"
    private const val KEY_LANGUAGE_CODE = "key_language_code"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(WearQueueData::class.java)

    fun saveQueueData(context: Context, json: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putString(KEY_QUEUE_DATA, json)
            putLong(KEY_LAST_UPDATED_MILLIS, System.currentTimeMillis())
        }

        val parsed = parseQueueData(json)
        if (parsed != null) {
            prefs.edit { putString(KEY_SELECTED_PARK_ID, parsed.parkId) }
            if (!parsed.languageCode.isNullOrEmpty()) {
                saveLanguageCode(context, parsed.languageCode)
            }
        }
    }

    fun getQueueData(context: Context): WearQueueData? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_QUEUE_DATA, null) ?: return null
        return parseQueueData(json)
    }

    fun getLastUpdatedMillis(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_UPDATED_MILLIS, 0L)
    }

    fun getSelectedParkId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_SELECTED_PARK_ID, "warner") ?: "warner"
    }

    fun saveSelectedParkId(context: Context, parkId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_SELECTED_PARK_ID, parkId) }
    }

    fun saveLanguageCode(context: Context, langCode: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_LANGUAGE_CODE, langCode.lowercase()) }
    }

    fun getLanguageCode(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LANGUAGE_CODE, null)
        if (!saved.isNullOrEmpty()) return saved

        val systemLang = java.util.Locale.getDefault().language.lowercase()
        return if (systemLang in listOf("es", "en", "fr", "de", "it")) systemLang else "en"
    }

    private fun parseQueueData(json: String): WearQueueData? {
        return try {
            adapter.fromJson(json)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
