package com.ljcf.queuehub.notifications

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.google.firebase.messaging.FirebaseMessaging
import com.ljcf.queuehub.BuildConfig
import com.ljcf.queuehub.data.AppLanguage

internal data class TopicSyncPlan(
    val toSubscribe: Set<String>,
    val toUnsubscribe: Set<String>,
)

object FcmTopicManager {

    private const val TAG = "QueueHubFCM"
    private const val PREFS_NAME = "QueueHubExperimentalPrefs"

    const val PREF_GLOBAL_NOTIFICATIONS_ENABLED = "global_notifications_enabled"
    const val PREF_ANNOUNCEMENTS_ENABLED = "announcements_notifications_enabled"
    const val PREF_PERMISSION_PROMPTED_V1 = "fcm_permission_prompted_v1"
    private const val PREF_SUBSCRIBED_TOPICS = "fcm_subscribed_topics"

    const val TOPIC_ANNOUNCEMENTS = "announcements"
    const val TOPIC_ANNOUNCEMENTS_ANDROID = "announcements_android"
    const val TOPIC_ANNOUNCEMENTS_DEBUG = "announcements_debug"

    private val prefsLock = Any()

    fun languageTopic(language: AppLanguage): String = "announcements_${language.code}"

    val allManagedTopics: Set<String> by lazy {
        buildSet {
            add(TOPIC_ANNOUNCEMENTS)
            add(TOPIC_ANNOUNCEMENTS_ANDROID)
            add(TOPIC_ANNOUNCEMENTS_DEBUG)
            AppLanguage.entries.forEach { add(languageTopic(it)) }
        }
    }

    fun isAnnouncementsEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(PREF_ANNOUNCEMENTS_ENABLED, true)
    }

    fun setAnnouncementsEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(PREF_ANNOUNCEMENTS_ENABLED, enabled) }
        syncSubscriptions(context, forceResync = !enabled)
    }

    fun hasPromptedForPermission(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(PREF_PERMISSION_PROMPTED_V1, false)
    }

    fun markPermissionPrompted(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(PREF_PERMISSION_PROMPTED_V1, true) }
    }

    /**
     * Al aceptar el permiso por primera vez (nueva instalación o actualización),
     * activamos ambos interruptores a la vez (alertas de atracciones + anuncios)
     * y sincronizamos los topics inmediatamente.
     */
    fun onInitialPermissionGranted(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putBoolean(PREF_PERMISSION_PROMPTED_V1, true)
            putBoolean(PREF_GLOBAL_NOTIFICATIONS_ENABLED, true)
            putBoolean(PREF_ANNOUNCEMENTS_ENABLED, true)
        }
        syncSubscriptions(context, forceResync = true)
    }

    fun onInitialPermissionDeclined(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putBoolean(PREF_PERMISSION_PROMPTED_V1, true)
            putBoolean(PREF_ANNOUNCEMENTS_ENABLED, false)
        }
        syncSubscriptions(context, forceResync = true)
    }

    fun onLanguageChanged(context: Context, newLanguage: AppLanguage) {
        syncSubscriptions(context, languageOverride = newLanguage)
    }

    internal fun computeDesiredTopics(
        announcementsEnabled: Boolean,
        canPostNotifications: Boolean,
        language: AppLanguage,
        isDebugBuild: Boolean,
    ): Set<String> {
        if (!announcementsEnabled || !canPostNotifications) {
            return emptySet()
        }
        return buildSet {
            add(TOPIC_ANNOUNCEMENTS)
            add(TOPIC_ANNOUNCEMENTS_ANDROID)
            add(languageTopic(language))
            if (isDebugBuild) {
                add(TOPIC_ANNOUNCEMENTS_DEBUG)
            }
        }
    }

    internal fun computeSyncPlan(
        currentlySubscribed: Set<String>,
        desiredTopics: Set<String>,
        forceResync: Boolean = false,
    ): TopicSyncPlan {
        return if (forceResync) {
            val toUnsubscribe = if (desiredTopics.isEmpty()) {
                currentlySubscribed + allManagedTopics
            } else {
                currentlySubscribed - desiredTopics
            }
            TopicSyncPlan(
                toSubscribe = desiredTopics,
                toUnsubscribe = toUnsubscribe,
            )
        } else {
            TopicSyncPlan(
                toSubscribe = desiredTopics - currentlySubscribed,
                toUnsubscribe = currentlySubscribed - desiredTopics,
            )
        }
    }

    fun syncSubscriptions(
        context: Context,
        forceResync: Boolean = false,
        languageOverride: AppLanguage? = null,
    ) {
        val appContext = context.applicationContext
        val announcementsEnabled = isAnnouncementsEnabled(appContext)
        val canPostNotifications = NotificationHelper(appContext).canPostNotifications()
        val currentLanguage = languageOverride ?: AppLanguage.getSelectedLanguage(appContext)

        val desiredTopics = computeDesiredTopics(
            announcementsEnabled = announcementsEnabled,
            canPostNotifications = canPostNotifications,
            language = currentLanguage,
            isDebugBuild = BuildConfig.DEBUG,
        )

        val currentlySubscribed = getStoredSubscribedTopics(appContext)
        val plan = computeSyncPlan(
            currentlySubscribed = currentlySubscribed,
            desiredTopics = desiredTopics,
            forceResync = forceResync,
        )

        if (plan.toSubscribe.isEmpty() && plan.toUnsubscribe.isEmpty()) {
            return
        }

        val messaging = try {
            FirebaseMessaging.getInstance()
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "FirebaseMessaging no disponible todavía: ${e.message}")
            }
            return
        }

        plan.toUnsubscribe.forEach { topic ->
            messaging.unsubscribeFromTopic(topic)
                .addOnSuccessListener {
                    updateStoredSubscribedTopics(appContext) { current -> current - topic }
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Desuscrito del topic: $topic")
                    }
                }
                .addOnFailureListener { error ->
                    if (BuildConfig.DEBUG) {
                        Log.w(TAG, "Error al desuscribirse de $topic: ${error.message}")
                    }
                }
        }

        plan.toSubscribe.forEach { topic ->
            messaging.subscribeToTopic(topic)
                .addOnSuccessListener {
                    updateStoredSubscribedTopics(appContext) { current -> current + topic }
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Suscrito al topic: $topic")
                    }
                }
                .addOnFailureListener { error ->
                    if (BuildConfig.DEBUG) {
                        Log.w(TAG, "Error al suscribirse a $topic: ${error.message}")
                    }
                }
        }
    }

    @Suppress("DEPRECATION")
    fun logDebugTokenIfEnabled() {
        if (!BuildConfig.DEBUG) return
        try {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token ->
                    Log.d(TAG, "FCM registration token (debug): $token")
                }
        } catch (_: Exception) {
        }
    }

    private fun getStoredSubscribedTopics(context: Context): Set<String> {
        synchronized(prefsLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getStringSet(PREF_SUBSCRIBED_TOPICS, emptySet())?.toSet() ?: emptySet()
        }
    }

    private fun updateStoredSubscribedTopics(
        context: Context,
        transform: (Set<String>) -> Set<String>,
    ) {
        synchronized(prefsLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val current = prefs.getStringSet(PREF_SUBSCRIBED_TOPICS, emptySet())?.toSet() ?: emptySet()
            val updated = transform(current)
            prefs.edit { putStringSet(PREF_SUBSCRIBED_TOPICS, updated) }
        }
    }
}
