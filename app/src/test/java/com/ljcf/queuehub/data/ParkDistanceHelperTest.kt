package com.ljcf.queuehub.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkDistanceHelperTest {

    @Test
    fun haversineDistanceMeters_samePointIsZero() {
        val dist = haversineDistanceMeters(
            ThemePark.WARNER.lat,
            ThemePark.WARNER.lon,
            ThemePark.WARNER.lat,
            ThemePark.WARNER.lon
        )
        assertEquals(0.0, dist, 0.001)
    }

    @Test
    fun haversineDistanceMeters_warnerToPamMatchesExpectedRange() {
        // Parque Warner (San Martín de la Vega) to PAM (Casa de Campo) is ~24 km
        val dist = haversineDistanceMeters(
            ThemePark.WARNER.lat,
            ThemePark.WARNER.lon,
            ThemePark.PAM.lat,
            ThemePark.PAM.lon
        )
        assertTrue("Expected ~24 km, got $dist m", dist in 22_000.0..26_000.0)
    }

    @Test
    fun detectCurrentPark_insideStandaloneParkWithin2Km() {
        // ~500m north of Parque Warner
        val detected = detectCurrentPark(
            userLat = ThemePark.WARNER.lat + 0.0045,
            userLon = ThemePark.WARNER.lon
        )
        assertEquals(ThemePark.WARNER, detected)
    }

    @Test
    fun detectCurrentPark_outside2KmReturnsNull() {
        // ~3.3 km north of Parque Warner
        val detected = detectCurrentPark(
            userLat = ThemePark.WARNER.lat + 0.03,
            userLon = ThemePark.WARNER.lon
        )
        assertNull(detected)
    }

    @Test
    fun detectCurrentPark_multiParkResortSelectsClosestOnly() {
        // At Ferrari Land center: both PortAventura and Ferrari Land are within 2 km,
        // only Ferrari Land should be detected as current park.
        val atFerrari = detectCurrentPark(
            userLat = ThemePark.FERRARI_LAND.lat,
            userLon = ThemePark.FERRARI_LAND.lon
        )
        assertEquals(ThemePark.FERRARI_LAND, atFerrari)

        // At PortAventura center: only PortAventura should be detected.
        val atPortAventura = detectCurrentPark(
            userLat = ThemePark.PORT_AVENTURA.lat,
            userLon = ThemePark.PORT_AVENTURA.lon
        )
        assertEquals(ThemePark.PORT_AVENTURA, atPortAventura)

        // At Disneyland Park Paris: only Disneyland Park (not Disney Adventure World ~200m away).
        val atDlp = detectCurrentPark(
            userLat = ThemePark.DISNEYLAND_PARIS.lat,
            userLon = ThemePark.DISNEYLAND_PARIS.lon
        )
        assertEquals(ThemePark.DISNEYLAND_PARIS, atDlp)
    }

    @Test
    fun sortParksByDistance_ordersAscendingAndMarksOnlyOneInsidePark() {
        val sorted = sortParksByDistance(
            parks = ThemePark.entries,
            userLat = ThemePark.PORT_AVENTURA.lat,
            userLon = ThemePark.PORT_AVENTURA.lon
        )

        assertEquals(ThemePark.entries.size, sorted.size)
        assertEquals(ThemePark.PORT_AVENTURA, sorted.first().park)
        assertTrue(sorted.first().isInsidePark)

        // Ferrari Land is second (~620m away) and must NOT be marked as inside park
        assertEquals(ThemePark.FERRARI_LAND, sorted[1].park)
        assertFalse(sorted[1].isInsidePark)

        // Verify strictly non-decreasing distances
        for (i in 1 until sorted.size) {
            assertTrue(sorted[i].distanceMeters >= sorted[i - 1].distanceMeters)
        }
        assertEquals(1, sorted.count { it.isInsidePark })
    }

    @Test
    fun sortParksByDistance_filteredSearchDoesNotFalselyMarkAdjacentPark() {
        // User is inside PortAventura, searching specifically for Ferrari Land
        val filteredSorted = sortParksByDistance(
            parks = listOf(ThemePark.FERRARI_LAND),
            userLat = ThemePark.PORT_AVENTURA.lat,
            userLon = ThemePark.PORT_AVENTURA.lon
        )

        assertEquals(1, filteredSorted.size)
        assertEquals(ThemePark.FERRARI_LAND, filteredSorted.first().park)
        assertFalse(filteredSorted.first().isInsidePark)
    }

    @Test
    fun formatParkDistance_kilometersAndMeters() {
        assertEquals("0 m", formatParkDistance(-10.0, "KM"))
        assertEquals("450 m", formatParkDistance(450.0, "KM"))
        assertEquals("1.2 km", formatParkDistance(1240.0, "KM"))
        assertEquals("24.5 km", formatParkDistance(24_500.0, "KM"))
        assertEquals("342 km", formatParkDistance(342_400.0, "KM"))
    }

    @Test
    fun formatParkDistance_miles() {
        assertEquals("< 0.1 mi", formatParkDistance(50.0, "MI"))
        assertEquals("0.5 mi", formatParkDistance(805.0, "MI"))
        assertEquals("15.2 mi", formatParkDistance(24_462.0, "MI"))
        assertEquals("213 mi", formatParkDistance(342_790.0, "MI"))
    }

    @Test
    fun parkDistanceTranslationKeys_existForAllSupportedLanguages() {
        val keys = listOf(
            "PARK_SORT_BY_DISTANCE",
            "PARK_SORTED_BY_DISTANCE_HEADER",
            "PARK_YOU_ARE_HERE",
            "PARK_LOCATION_FETCHING",
            "PARK_GPS_DISABLED_MSG",
            "PARK_OPEN_LOCATION_SETTINGS"
        )
        for (lang in AppLanguage.entries) {
            for (key in keys) {
                val translated = TranslationProvider.translate(key, lang)
                assertNotEquals("Missing translation for $key in $lang", key, translated)
                assertTrue("Empty translation for $key in $lang", translated.isNotBlank())
            }
        }
    }
}
