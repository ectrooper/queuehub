package com.ljcf.queuehub.notifications

import com.ljcf.queuehub.data.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FcmTopicManagerTest {

    @Test
    fun `release desired topics include global, android, and selected language only`() {
        val topics = FcmTopicManager.computeDesiredTopics(
            announcementsEnabled = true,
            canPostNotifications = true,
            language = AppLanguage.ES,
            isDebugBuild = false,
        )

        assertEquals(
            setOf("announcements", "announcements_android", "announcements_es"),
            topics,
        )
        assertFalse(topics.contains("announcements_debug"))
    }

    @Test
    fun `debug desired topics include announcements_debug`() {
        val topics = FcmTopicManager.computeDesiredTopics(
            announcementsEnabled = true,
            canPostNotifications = true,
            language = AppLanguage.FR,
            isDebugBuild = true,
        )

        assertEquals(
            setOf(
                "announcements",
                "announcements_android",
                "announcements_fr",
                "announcements_debug",
            ),
            topics,
        )
    }

    @Test
    fun `disabled preference or missing OS permission yields empty topics`() {
        assertTrue(
            FcmTopicManager.computeDesiredTopics(
                announcementsEnabled = false,
                canPostNotifications = true,
                language = AppLanguage.EN,
                isDebugBuild = true,
            ).isEmpty()
        )
        assertTrue(
            FcmTopicManager.computeDesiredTopics(
                announcementsEnabled = true,
                canPostNotifications = false,
                language = AppLanguage.EN,
                isDebugBuild = true,
            ).isEmpty()
        )
    }

    @Test
    fun `language switch unsubscribes previous language and subscribes new one`() {
        val current = setOf("announcements", "announcements_android", "announcements_es")
        val desired = setOf("announcements", "announcements_android", "announcements_de")

        val plan = FcmTopicManager.computeSyncPlan(
            currentlySubscribed = current,
            desiredTopics = desired,
            forceResync = false,
        )

        assertEquals(setOf("announcements_de"), plan.toSubscribe)
        assertEquals(setOf("announcements_es"), plan.toUnsubscribe)
    }

    @Test
    fun `opt-out with forceResync unsubscribes all managed topics`() {
        val plan = FcmTopicManager.computeSyncPlan(
            currentlySubscribed = setOf("announcements", "announcements_android", "announcements_es"),
            desiredTopics = emptySet(),
            forceResync = true,
        )

        assertTrue(plan.toSubscribe.isEmpty())
        assertTrue(plan.toUnsubscribe.containsAll(FcmTopicManager.allManagedTopics))
    }
}
