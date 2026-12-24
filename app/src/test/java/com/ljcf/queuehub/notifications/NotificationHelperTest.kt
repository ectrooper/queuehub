package com.ljcf.queuehub.notifications

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationHelperTest {

    @Test
    fun `creates both ride alerts and announcements notification channels`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NotificationHelper(context).createNotificationChannels()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alertsChannel = manager.getNotificationChannel(NotificationHelper.CHANNEL_ID)
        val announcementsChannel = manager.getNotificationChannel(NotificationHelper.ANNOUNCEMENTS_CHANNEL_ID)

        assertNotNull(alertsChannel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, alertsChannel.importance)

        assertNotNull(announcementsChannel)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, announcementsChannel.importance)
        assertEquals(alertsChannel.sound, announcementsChannel.sound)
    }

    @Test
    fun `parses and consumes push action extras from launch intent`() {
        val intent = Intent().apply {
            putExtra(NotificationHelper.EXTRA_ACTION, NotificationHelper.ACTION_OPEN_STORE)
            putExtra(NotificationHelper.EXTRA_URL, "https://queuehub.app/release")
        }

        val firstRead = FcmPayloadParser.fromIntent(intent)
        assertNotNull(firstRead)
        assertEquals(FcmPushAction.OPEN_STORE, firstRead!!.action)
        assertEquals("https://queuehub.app/release", firstRead.safeUrl)

        // Los extras externos deben haberse consumido para no re-abrir la tienda al recrear Activity
        val secondRead = FcmPayloadParser.fromIntent(intent)
        assertNull(secondRead)
    }

    @Test
    fun `initial permission grant enables both ride alerts and announcements preferences`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        FcmTopicManager.onInitialPermissionGranted(context)

        assertTrue(FcmTopicManager.hasPromptedForPermission(context))
        assertTrue(prefs.getBoolean(FcmTopicManager.PREF_GLOBAL_NOTIFICATIONS_ENABLED, false))
        assertTrue(FcmTopicManager.isAnnouncementsEnabled(context))
    }

    @Test
    fun `initial permission decline marks prompted and disables announcements`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("QueueHubExperimentalPrefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        FcmTopicManager.onInitialPermissionDeclined(context)

        assertTrue(FcmTopicManager.hasPromptedForPermission(context))
        assertFalse(FcmTopicManager.isAnnouncementsEnabled(context))
    }
}
