package com.ljcf.queuehub.notifications

import android.content.Intent
import com.google.firebase.messaging.RemoteMessage
import java.net.URI

enum class FcmPushAction {
    NONE,
    OPEN_STORE,
    OPEN_PARK,
    OPEN_URL,
}

data class FcmPayload(
    val title: String,
    val body: String,
    val action: FcmPushAction,
    val rawAction: String?,
    val parkId: String?,
    val openTab: String?,
    val safeUrl: String?,
    val notificationId: Int,
)

data class FcmIntentAction(
    val action: FcmPushAction,
    val parkId: String?,
    val openTab: String?,
    val safeUrl: String?,
)

object FcmPayloadParser {

    private const val KEY_TITLE = "title"
    private const val KEY_BODY = "body"
    private const val KEY_ANNOUNCEMENT_ID = "announcement_id"

    fun parse(
        notificationTitle: String?,
        notificationBody: String?,
        data: Map<String, String>,
        messageId: String? = null,
    ): FcmPayload? {
        val title = notificationTitle?.trim()?.takeIf { it.isNotEmpty() }
            ?: data[KEY_TITLE]?.trim().orEmpty()
        val body = notificationBody?.trim()?.takeIf { it.isNotEmpty() }
            ?: data[KEY_BODY]?.trim().orEmpty()

        if (title.isBlank() && body.isBlank()) {
            return null
        }

        val rawAction = data[NotificationHelper.EXTRA_ACTION]
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotEmpty() }
        val parkId = data[NotificationHelper.EXTRA_PARK_ID]
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        val openTab = data[NotificationHelper.EXTRA_OPEN_TAB]
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotEmpty() }
        val safeUrl = sanitizeHttpsUrl(data[NotificationHelper.EXTRA_URL])

        val action = resolveAction(rawAction = rawAction, parkId = parkId, safeUrl = safeUrl)
        val effectiveRawAction = when (action) {
            FcmPushAction.OPEN_STORE -> NotificationHelper.ACTION_OPEN_STORE
            FcmPushAction.OPEN_PARK -> NotificationHelper.ACTION_OPEN_PARK
            FcmPushAction.OPEN_URL -> NotificationHelper.ACTION_OPEN_URL
            FcmPushAction.NONE -> null
        }

        val idSeed = data[KEY_ANNOUNCEMENT_ID]?.trim()?.takeIf { it.isNotEmpty() }
            ?: messageId?.trim()?.takeIf { it.isNotEmpty() }
            ?: "$title|$body"
        val notificationId = (idSeed.hashCode() and 0x7FFFFFFF).let { if (it == 0) 1 else it }

        return FcmPayload(
            title = title,
            body = body,
            action = action,
            rawAction = effectiveRawAction,
            parkId = parkId,
            openTab = openTab,
            safeUrl = safeUrl,
            notificationId = notificationId,
        )
    }

    fun fromRemoteMessage(remoteMessage: RemoteMessage): FcmPayload? {
        return parse(
            notificationTitle = remoteMessage.notification?.title,
            notificationBody = remoteMessage.notification?.body,
            data = remoteMessage.data,
            messageId = remoteMessage.messageId,
        )
    }

    fun fromIntent(intent: Intent?): FcmIntentAction? {
        if (intent == null) return null

        val rawAction = intent.getStringExtra(NotificationHelper.EXTRA_ACTION)
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotEmpty() }
        val parkId = intent.getStringExtra(NotificationHelper.EXTRA_PARK_ID)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        val openTab = intent.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB)
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotEmpty() }
        val safeUrl = sanitizeHttpsUrl(intent.getStringExtra(NotificationHelper.EXTRA_URL))

        val action = resolveAction(rawAction = rawAction, parkId = parkId, safeUrl = safeUrl)
        if (action == FcmPushAction.NONE && openTab == null) {
            return null
        }

        // Consumir extras de acciones externas para no re-dispararlos tras recrear Activity
        intent.removeExtra(NotificationHelper.EXTRA_ACTION)
        intent.removeExtra(NotificationHelper.EXTRA_URL)

        return FcmIntentAction(
            action = action,
            parkId = parkId,
            openTab = openTab,
            safeUrl = safeUrl,
        )
    }

    fun sanitizeHttpsUrl(rawUrl: String?): String? {
        val candidate = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (candidate.any { it.isWhitespace() || it.isISOControl() }) return null
        return try {
            val uri = URI(candidate)
            if (uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
                uri.toASCIIString()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveAction(
        rawAction: String?,
        parkId: String?,
        safeUrl: String?,
    ): FcmPushAction {
        return when (rawAction) {
            NotificationHelper.ACTION_OPEN_STORE -> FcmPushAction.OPEN_STORE
            NotificationHelper.ACTION_OPEN_PARK -> if (parkId != null) FcmPushAction.OPEN_PARK else FcmPushAction.NONE
            NotificationHelper.ACTION_OPEN_URL -> if (safeUrl != null) FcmPushAction.OPEN_URL else FcmPushAction.NONE
            else -> if (parkId != null) FcmPushAction.OPEN_PARK else FcmPushAction.NONE
        }
    }
}
