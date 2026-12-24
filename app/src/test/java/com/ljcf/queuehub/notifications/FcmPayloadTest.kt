package com.ljcf.queuehub.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FcmPayloadTest {

    @Test
    fun `prefers notification title and body over data payload`() {
        val payload = FcmPayloadParser.parse(
            notificationTitle = "¡Nueva versión 2.3.0!",
            notificationBody = "Ya disponible en Google Play",
            data = mapOf(
                "title" to "Fallback title",
                "body" to "Fallback body",
                "action" to "open_store",
            ),
            messageId = "msg-123",
        )

        assertNotNull(payload)
        assertEquals("¡Nueva versión 2.3.0!", payload!!.title)
        assertEquals("Ya disponible en Google Play", payload.body)
        assertEquals(FcmPushAction.OPEN_STORE, payload.action)
        assertEquals(NotificationHelper.ACTION_OPEN_STORE, payload.rawAction)
        assertTrue(payload.notificationId > 0)
    }

    @Test
    fun `falls back to data title and body for data-only messages`() {
        val payload = FcmPayloadParser.parse(
            notificationTitle = null,
            notificationBody = null,
            data = mapOf(
                "title" to "Nuevo parque",
                "body" to "Hemos añadido tiempos de espera de PortAventura",
                "action" to "open_park",
                "park_id" to "portaventura",
                "open_tab" to "map",
            ),
        )

        assertNotNull(payload)
        assertEquals("Nuevo parque", payload!!.title)
        assertEquals("Hemos añadido tiempos de espera de PortAventura", payload.body)
        assertEquals(FcmPushAction.OPEN_PARK, payload.action)
        assertEquals("portaventura", payload.parkId)
        assertEquals("map", payload.openTab)
    }

    @Test
    fun `returns null when both title and body are blank`() {
        val payload = FcmPayloadParser.parse(
            notificationTitle = "   ",
            notificationBody = "",
            data = emptyMap(),
        )
        assertNull(payload)
    }

    @Test
    fun `accepts valid https url and rejects non-https schemes`() {
        assertEquals(
            "https://queuehub.app/news?id=1",
            FcmPayloadParser.sanitizeHttpsUrl("https://queuehub.app/news?id=1"),
        )
        assertNull(FcmPayloadParser.sanitizeHttpsUrl("http://queuehub.app/news"))
        assertNull(FcmPayloadParser.sanitizeHttpsUrl("javascript:alert(1)"))
        assertNull(FcmPayloadParser.sanitizeHttpsUrl("file:///etc/passwd"))
        assertNull(FcmPayloadParser.sanitizeHttpsUrl("https://"))
        assertNull(FcmPayloadParser.sanitizeHttpsUrl("https://bad host/path"))

        val unsafePayload = FcmPayloadParser.parse(
            notificationTitle = "Aviso",
            notificationBody = "Detalle",
            data = mapOf(
                "action" to "open_url",
                "url" to "http://insecure.example.com",
            ),
        )
        assertNotNull(unsafePayload)
        assertEquals(FcmPushAction.NONE, unsafePayload!!.action)
        assertNull(unsafePayload.safeUrl)
    }
}
