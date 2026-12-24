package com.ljcf.queuehub.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.ljcf.queuehub.BuildConfig

class QueueHubFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "QueueHubFCM"
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        if (!FcmTopicManager.isAnnouncementsEnabled(applicationContext)) {
            return
        }

        val payload = FcmPayloadParser.fromRemoteMessage(remoteMessage) ?: return

        NotificationHelper(applicationContext).sendAnnouncementNotification(
            title = payload.title,
            body = payload.body,
            notificationId = payload.notificationId,
            action = payload.rawAction,
            parkId = payload.parkId,
            openTab = payload.openTab,
            url = payload.safeUrl,
        )
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "FCM registration token (debug): $token")
        }
        FcmTopicManager.syncSubscriptions(applicationContext, forceResync = true)
    }
}
