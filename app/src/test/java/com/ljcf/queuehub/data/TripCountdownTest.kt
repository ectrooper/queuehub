package com.ljcf.queuehub.data

import androidx.compose.ui.graphics.Color
import com.ljcf.queuehub.ui.components.CountdownContrastHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripCountdownTest {

    @Test
    fun calculate_upcomingDaysAndMonths_exactCalendarMath() {
        val res = CountdownCalculator.calculate(
            targetDateIso = "2027-07-15",
            todayIso = "2027-05-01"
        )
        assertEquals(CountdownStatus.UPCOMING, res.status)
        assertEquals(75, res.totalDays)
        assertEquals(2, res.months)
        assertEquals(14, res.remainingDays)
    }

    @Test
    fun calculate_monthEndNoDrift_jan31ToMar31() {
        val res = CountdownCalculator.calculate(
            targetDateIso = "2027-03-31",
            todayIso = "2027-01-31"
        )
        assertEquals(CountdownStatus.UPCOMING, res.status)
        assertEquals(59, res.totalDays)
        assertEquals(2, res.months)
        assertEquals(0, res.remainingDays)
    }

    @Test
    fun calculate_leapYear_feb28ToMar1() {
        val res = CountdownCalculator.calculate(
            targetDateIso = "2028-03-01",
            todayIso = "2028-02-28"
        )
        assertEquals(CountdownStatus.UPCOMING, res.status)
        assertEquals(2, res.totalDays)
        assertEquals(0, res.months)
        assertEquals(2, res.remainingDays)
    }

    @Test
    fun calculate_todayAndPastStatuses() {
        val todayRes = CountdownCalculator.calculate("2027-06-10", "2027-06-10")
        assertEquals(CountdownStatus.TODAY, todayRes.status)
        assertEquals(0, todayRes.totalDays)

        val pastRes = CountdownCalculator.calculate("2027-06-05", "2027-06-10")
        assertEquals(CountdownStatus.PAST, pastRes.status)
        assertEquals(-5, pastRes.totalDays)
    }

    @Test
    fun utcRoundTrip_preservesExactDate() {
        val iso = "2027-10-31"
        val millis = CountdownCalculator.isoToUtcMidnightMillis(iso)!!
        assertEquals(iso, CountdownCalculator.utcMillisToIso(millis))
    }

    @Test
    fun smartContrast_autoAdaptsToDarkAndLightBackgrounds() {
        val darkResolved = CountdownContrastHelper.resolveColors(
            backgroundType = CountdownBackgroundType.SOLID,
            backgroundPresetId = "night_navy",
            textColorMode = CountdownTextColorMode.AUTO_SMART,
            customTextColorHex = null
        )
        assertTrue(darkResolved.isDarkBackground)
        assertEquals(Color(0xFFFFFFFFL), darkResolved.primaryTextColor)
        assertFalse(darkResolved.wasContrastAutoAdjusted)

        val lightResolved = CountdownContrastHelper.resolveColors(
            backgroundType = CountdownBackgroundType.SOLID,
            backgroundPresetId = "warm_cream",
            textColorMode = CountdownTextColorMode.AUTO_SMART,
            customTextColorHex = null
        )
        assertFalse(lightResolved.isDarkBackground)
        assertEquals(Color(0xFF131524L), lightResolved.primaryTextColor)
        assertFalse(lightResolved.wasContrastAutoAdjusted)
    }

    @Test
    fun smartContrast_autoAdjustsIllegibleCustomColor() {
        // Texto blanco sobre fondo crema claro -> debe reajustarse automáticamente a oscuro
        val adjustedLight = CountdownContrastHelper.resolveColors(
            backgroundType = CountdownBackgroundType.SOLID,
            backgroundPresetId = "warm_cream",
            textColorMode = CountdownTextColorMode.CUSTOM,
            customTextColorHex = 0xFFFFFFFFL
        )
        assertTrue(adjustedLight.wasContrastAutoAdjusted)
        assertEquals(Color(0xFF131524L), adjustedLight.primaryTextColor)

        // Texto azul noche sobre fondo azul noche -> debe reajustarse automáticamente a blanco
        val adjustedDark = CountdownContrastHelper.resolveColors(
            backgroundType = CountdownBackgroundType.SOLID,
            backgroundPresetId = "night_navy",
            textColorMode = CountdownTextColorMode.CUSTOM,
            customTextColorHex = 0xFF131524L
        )
        assertTrue(adjustedDark.wasContrastAutoAdjusted)
        assertEquals(Color(0xFFFFFFFFL), adjustedDark.primaryTextColor)

        // Texto dorado sobre fondo azul noche -> contraste alto, debe respetarse sin ajustar
        val readableCustom = CountdownContrastHelper.resolveColors(
            backgroundType = CountdownBackgroundType.SOLID,
            backgroundPresetId = "night_navy",
            textColorMode = CountdownTextColorMode.CUSTOM,
            customTextColorHex = 0xFFFFD54FL
        )
        assertFalse(readableCustom.wasContrastAutoAdjusted)
        assertEquals(Color(0xFFFFD54FL), readableCustom.primaryTextColor)
    }

    @Test
    fun serializationAndSorting_preservesEventsAndOrder() {
        val pastEvent = TripCountdownEvent(
            id = "past",
            parkId = ThemePark.WARNER.id,
            targetDateIso = "2026-01-10"
        )
        val farEvent = TripCountdownEvent(
            id = "far",
            parkId = ThemePark.EUROPA_PARK.id,
            targetDateIso = "2027-09-20",
            displayStyle = CountdownDisplayStyle.MONTHS_AND_DAYS,
            fontStyle = CountdownFontStyle.SERIF,
            textColorMode = CountdownTextColorMode.CUSTOM,
            customTextColorHex = 0xFFFFD54FL,
            frameStyle = CountdownFrameStyle.DOUBLE,
            backgroundType = CountdownBackgroundType.PARK_IMAGE
        )
        val nearEvent = TripCountdownEvent(
            id = "near",
            parkId = ThemePark.PORT_AVENTURA.id,
            targetDateIso = "2027-02-14"
        )

        val sorted = TripCountdownRepository.sortEvents(
            events = listOf(pastEvent, farEvent, nearEvent),
            todayIso = "2026-12-14"
        )
        assertEquals(listOf("near", "far", "past"), sorted.map { it.id })

        val json = TripCountdownRepository.serializeEvents(sorted)
        val restored = TripCountdownRepository.deserializeEvents(json)
        assertEquals(sorted, restored)
    }

    @Test
    fun groupAndSortParks_putsSpainFirstAndAllParksHaveBanner() {
        val grouped = groupAndSortParks(ThemePark.entries, AppLanguage.ES)
        val firstCountry = grouped.keys.first()
        assertEquals(TranslationProvider.translate("COUNTRY_SPAIN", AppLanguage.ES), firstCountry)
        assertEquals(ThemePark.WARNER, grouped[firstCountry]?.first())

        ThemePark.entries.forEach { park ->
            assertNotEquals("Park ${park.id} missing banner", 0, park.getStatsBannerRes())
        }
    }

    @Test
    fun customPark_resolvesNameAndSerializesCleanly() {
        val customEvent = TripCountdownEvent(
            id = "custom-1",
            parkId = CUSTOM_PARK_ID,
            customParkName = "  Tokyo DisneySea  ",
            targetDateIso = "2027-08-20"
        )
        assertTrue(customEvent.isCustomPark())
        assertEquals(null, customEvent.resolveParkOrNull())
        assertEquals("Tokyo DisneySea", customEvent.resolveDisplayName("Personalizar"))

        val emptyCustom = customEvent.copy(customParkName = "   ")
        assertEquals("Personalizar", emptyCustom.resolveDisplayName("Personalizar"))

        val json = TripCountdownRepository.serializeEvents(listOf(customEvent))
        val restored = TripCountdownRepository.deserializeEvents(json)
        assertEquals(listOf(customEvent), restored)
    }

    @Test
    fun translations_allSevenLanguagesIncludeCountdownNavAndTitle() {
        assertEquals("Cuenta atrás", TranslationProvider.translate("COUNTDOWN_TITLE", AppLanguage.ES))
        assertEquals("Countdown", TranslationProvider.translate("COUNTDOWN_TITLE", AppLanguage.EN))
        AppLanguage.entries.forEach { lang ->
            val nav = TranslationProvider.translate("NAV_COUNTDOWN", lang)
            val title = TranslationProvider.translate("COUNTDOWN_TITLE", lang)
            assertNotEquals("Missing NAV_COUNTDOWN in $lang", "NAV_COUNTDOWN", nav)
            assertNotEquals("Missing COUNTDOWN_TITLE in $lang", "COUNTDOWN_TITLE", title)
            assertTrue("Blank NAV_COUNTDOWN in $lang", nav.isNotBlank())
            assertTrue("Blank COUNTDOWN_TITLE in $lang", title.isNotBlank())
        }
    }

    @Test
    fun cropMath_landscapePortraitAndSquare_alwaysClampedInsideViewport() {
        // Horizontal 1200×800 en visor 600px con zoom 1.0× -> desplazable en X (±150px), fijo en Y (0px)
        val landscapeLimits = CountdownCropMath.maxOffsetPx(1200, 800, 600f, 1f)
        assertEquals(150f, landscapeLimits.first, 0.01f)
        assertEquals(0f, landscapeLimits.second, 0.01f)

        val clampedLandscape = CountdownCropMath.clampOffsetPx(500f, -200f, 1200, 800, 600f, 1f)
        assertEquals(150f, clampedLandscape.first, 0.01f)
        assertEquals(0f, clampedLandscape.second, 0.01f)

        // Encuadre centrado horizontal 1200×800 a 1× -> [200, 0, 1000, 800]
        val centeredRect = CountdownCropMath.computeSourceCropRect(1200, 800, CountdownCropTransform(1f, 0f, 0f))
        assertEquals(200f, centeredRect.left, 0.01f)
        assertEquals(0f, centeredRect.top, 0.01f)
        assertEquals(1000f, centeredRect.right, 0.01f)
        assertEquals(800f, centeredRect.bottom, 0.01f)

        // Desplazado totalmente a la derecha (normX = +1) -> borde izquierdo de la foto en x = 0
        val leftEdgeRect = CountdownCropMath.computeSourceCropRect(1200, 800, CountdownCropTransform(1f, 1f, 0f))
        assertEquals(0f, leftEdgeRect.left, 0.01f)
        assertEquals(800f, leftEdgeRect.right, 0.01f)

        // Desplazado totalmente a la izquierda (normX = -1) -> borde derecho de la foto en x = 1200
        val rightEdgeRect = CountdownCropMath.computeSourceCropRect(1200, 800, CountdownCropTransform(1f, -1f, 0f))
        assertEquals(400f, rightEdgeRect.left, 0.01f)
        assertEquals(1200f, rightEdgeRect.right, 0.01f)

        // Vertical 800×1200 a zoom 2.0× -> cropSide = 400px, siempre dentro de [0..800] × [0..1200]
        val portraitZoomed = CountdownCropMath.computeSourceCropRect(
            800,
            1200,
            CountdownCropTransform(zoom = 2f, normalizedOffsetX = -1f, normalizedOffsetY = -1f)
        )
        assertEquals(400f, portraitZoomed.width, 0.01f)
        assertEquals(400f, portraitZoomed.height, 0.01f)
        assertEquals(800f, portraitZoomed.right, 0.01f)
        assertEquals(1200f, portraitZoomed.bottom, 0.01f)

        // Round-trip normalizado en cualquier tamaño de visor
        val norm = CountdownCropMath.toNormalizedOffset(75f, -50f, 1000, 1000, 500f, 2f)
        val restored = CountdownCropMath.fromNormalizedOffset(norm.first, norm.second, 1000, 1000, 500f, 2f)
        assertEquals(75f, restored.first, 0.01f)
        assertEquals(-50f, restored.second, 0.01f)
    }

    @Test
    fun customImageEvent_serializationAndSmartContrast() {
        val event = TripCountdownEvent(
            id = "custom-img-1",
            parkId = CUSTOM_PARK_ID,
            customParkName = "Mi cumpleaños",
            targetDateIso = "2027-09-10",
            backgroundType = CountdownBackgroundType.CUSTOM_IMAGE,
            customImageFileName = "crop_abc123.jpg",
            customImageSourceFileName = "src_abc123.jpg",
            customImageZoom = 1.75f,
            customImageOffsetX = 0.4f,
            customImageOffsetY = -0.25f
        )
        assertTrue(event.hasCustomImage())
        val json = TripCountdownRepository.serializeEvents(listOf(event))
        val restored = TripCountdownRepository.deserializeEvents(json)
        assertEquals(listOf(event), restored)

        // Contraste inteligente sobre imagen personalizada oscura vs muy luminosa
        val darkPhoto = CountdownContrastHelper.resolveColors(
            event = event,
            sampledImageLuminance = 0.14
        )
        assertTrue(darkPhoto.isDarkBackground)
        assertEquals(Color(0xFFFFFFFFL), darkPhoto.primaryTextColor)

        val brightPhoto = CountdownContrastHelper.resolveColors(
            event = event,
            sampledImageLuminance = 0.86
        )
        assertFalse(brightPhoto.isDarkBackground)
        assertEquals(Color(0xFF131524L), brightPhoto.primaryTextColor)
    }

    @Test
    fun translations_allSevenLanguagesIncludeCustomImageAndCropKeys() {
        val keys = listOf(
            "COUNTDOWN_CUSTOM_IMG_TITLE",
            "COUNTDOWN_CUSTOM_IMG_EMPTY_DESC",
            "COUNTDOWN_CUSTOM_IMG_READY_DESC",
            "COUNTDOWN_CUSTOM_IMG_UPLOAD",
            "COUNTDOWN_CUSTOM_IMG_ADJUST",
            "COUNTDOWN_CUSTOM_IMG_CHANGE",
            "COUNTDOWN_CUSTOM_IMG_ERROR",
            "COUNTDOWN_CROP_TITLE",
            "COUNTDOWN_CROP_HINT",
            "COUNTDOWN_CROP_ZOOM_IN",
            "COUNTDOWN_CROP_ZOOM_OUT",
            "COUNTDOWN_CROP_RESET",
            "COUNTDOWN_CROP_APPLY",
            "COUNTDOWN_STEP_1_CUSTOM_EVENT",
            "COUNTDOWN_STEP_2_CUSTOM_DATE"
        )
        AppLanguage.entries.forEach { lang ->
            keys.forEach { key ->
                val value = TranslationProvider.translate(key, lang)
                assertNotEquals("Missing translation for $key in $lang", key, value)
                assertTrue("Empty translation for $key in $lang", value.isNotBlank())
            }
        }
    }

    @Test
    fun todaySubtitleKey_distinguishesParkAndCustomEventsAcrossAllLanguages() {
        val parkEvent = TripCountdownEvent(
            parkId = ThemePark.WARNER.id,
            targetDateIso = "2027-06-10"
        )
        val customEvent = TripCountdownEvent(
            parkId = CUSTOM_PARK_ID,
            customParkName = "Mi cumple",
            targetDateIso = "2027-06-10"
        )

        assertEquals("COUNTDOWN_ENJOY_DAY", parkEvent.todaySubtitleKey())
        assertEquals("COUNTDOWN_CUSTOM_TODAY_SUBTITLE", customEvent.todaySubtitleKey())
        assertEquals(
            "¡Disfruta del parque!",
            TranslationProvider.translate(parkEvent.todaySubtitleKey(), AppLanguage.ES)
        )
        assertEquals(
            "¡Llegó el día!",
            TranslationProvider.translate(customEvent.todaySubtitleKey(), AppLanguage.ES)
        )

        AppLanguage.entries.forEach { lang ->
            val key = customEvent.todaySubtitleKey()
            val translated = TranslationProvider.translate(key, lang)
            assertNotEquals("Missing translation for $key in $lang", key, translated)
            assertTrue("Empty translation for $key in $lang", translated.isNotBlank())
        }
    }
}
