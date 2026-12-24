package com.ljcf.queuehub.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttractionDetailRepositoryTest {

    @Test
    fun normalizeRideKey_stripsAccentsSymbolsTagsAndFirestoreSpecialChars() {
        assertEquals(
            "batman gotham city escape",
            normalizeRideKey("BATMAN™: Gotham City Escape® [HSN]"),
        )
        assertEquals(
            "rapidos acme warner park 2026",
            normalizeRideKey("Rápidos ACME / Warner.Park *2026*"),
        )
        assertEquals(
            "tarantula",
            normalizeRideKey("Tarántula"),
        )
        assertEquals("", normalizeRideKey("   "))
    }

    @Test
    fun computeAvailabilitySummary_explicitDownAndReopenCalculatesMetricsAndIntervals() {
        val samples = listOf(
            RideDailySample("11:12", 25, RideSampleStatus.OPERATING),
            RideDailySample("11:42", 40, RideSampleStatus.OPERATING),
            RideDailySample("12:12", null, RideSampleStatus.DOWN),
            RideDailySample("12:42", null, RideSampleStatus.DOWN),
            RideDailySample("13:12", 55, RideSampleStatus.OPERATING),
            RideDailySample("13:42", 45, RideSampleStatus.OPERATING),
        )
        val liveRide = Ride(
            id = 1,
            name = "Batman Gotham City Escape",
            isOpen = true,
            waitTime = 35,
            status = RideStatus.OPERATING,
        )

        val summary = computeAvailabilitySummary(
            samples = samples,
            intervalMinutes = 30,
            liveRide = liveRide,
            todayDate = "2026-12-23",
            nowLocalTime = "14:00",
        )

        assertEquals(25, summary.minWaitToday)
        assertEquals(41, summary.avgWaitToday) // (25+40+55+45)/4 = 41.25 -> 41
        assertEquals(55, summary.maxWaitToday)
        assertEquals("13:12", summary.maxWaitTimeToday)
        assertEquals(1, summary.interruptionCount)
        assertEquals(60, summary.confirmedDownMinutes)
        assertEquals(0, summary.tempClosureMinutes)
        assertEquals(66, summary.availabilityPercentage) // 4 / 6
        assertEquals(RideWaitTrend.DOWN, summary.trend) // 35 vs 45 = -10
        assertNull(summary.currentStopNotice)

        val interval = summary.intervals.single()
        assertEquals("12:12", interval.startTime)
        assertEquals("13:12", interval.endTime)
        assertEquals(60, interval.estimatedMinutes)
        assertEquals(RideAvailabilityIssueType.CONFIRMED_DOWN, interval.type)
        assertFalse(interval.isOngoing)
    }

    @Test
    fun computeAvailabilitySummary_sandwichClosedCountsAsTempClosureWithoutFalsePositives() {
        // C antes de abrir (apertura tardía) + C entre O y O (cierre temporal) + C al final (cierre anticipado)
        val samples = listOf(
            RideDailySample("10:12", null, RideSampleStatus.CLOSED), // apertura tardía -> NO incidencia
            RideDailySample("10:42", null, RideSampleStatus.CLOSED), // apertura tardía -> NO incidencia
            RideDailySample("11:12", 20, RideSampleStatus.OPERATING),
            RideDailySample("11:42", null, RideSampleStatus.CLOSED), // sándwich -> SÍ cierre temporal
            RideDailySample("12:12", 30, RideSampleStatus.OPERATING),
            RideDailySample("17:12", null, RideSampleStatus.CLOSED), // cierre final -> NO incidencia
        )
        val liveClosed = Ride(
            id = 2,
            name = "Tutuki Splash",
            isOpen = false,
            waitTime = 0,
            status = RideStatus.CLOSED,
        )

        val summary = computeAvailabilitySummary(
            samples = samples,
            intervalMinutes = 30,
            liveRide = liveClosed,
            todayDate = "2026-12-23",
            nowLocalTime = "18:00",
        )

        assertEquals(1, summary.interruptionCount)
        assertEquals(0, summary.confirmedDownMinutes)
        assertEquals(30, summary.tempClosureMinutes)
        assertEquals(RideAvailabilityIssueType.TEMP_CLOSURE, summary.intervals.single().type)
        assertEquals("11:42", summary.intervals.single().startTime)
        assertEquals("12:12", summary.intervals.single().endTime)

        // Aunque el cierre final NO es avería, sí informa objetivamente desde cuándo está cerrada hoy
        val stop = summary.currentStopNotice
        assertNotNull(stop)
        assertEquals(RideSampleStatus.CLOSED, stop!!.status)
        assertEquals("17:12", stop.sinceTime)
        assertFalse(stop.isMultiDay)
        assertEquals(48, stop.elapsedMinutesToday)
    }

    @Test
    fun computeAvailabilitySummary_refurbishmentNeverCountsAsDailyDowntime() {
        val samples = listOf(
            RideDailySample("10:12", null, RideSampleStatus.REFURBISHMENT),
            RideDailySample("10:42", null, RideSampleStatus.REFURBISHMENT),
            RideDailySample("11:12", null, RideSampleStatus.REFURBISHMENT),
        )
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "stampida",
            currentStatus = RideSampleStatus.REFURBISHMENT,
            statusSinceDate = "2026-12-14",
            statusSinceTime = "10:12",
            observedTransition = true,
        )
        val liveRefurb = Ride(
            id = 3,
            name = "Stampida",
            isOpen = false,
            waitTime = 0,
            status = RideStatus.REFURBISHMENT,
        )

        val summary = computeAvailabilitySummary(
            samples = samples,
            intervalMinutes = 30,
            liveRide = liveRefurb,
            trackerEntry = tracker,
            todayDate = "2026-12-23",
            nowLocalTime = "11:30",
        )

        assertEquals(0, summary.interruptionCount)
        assertEquals(0, summary.confirmedDownMinutes)
        assertEquals(0, summary.tempClosureMinutes)
        assertNull(summary.availabilityPercentage)

        val stop = summary.currentStopNotice
        assertNotNull(stop)
        assertEquals(RideSampleStatus.REFURBISHMENT, stop!!.status)
        assertEquals("2026-12-14", stop.sinceDate)
        assertTrue(stop.isMultiDay)
        assertFalse(stop.isUnobservedOrigin)
    }

    @Test
    fun computeAvailabilitySummary_trackerRefinesSameDayDownTimeFromIsoLastUpdated() {
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "shambhala",
            currentStatus = RideSampleStatus.DOWN,
            statusSinceDate = "2026-12-23",
            statusSinceTime = "13:42",
            observedTransition = true,
        )
        // 12:25Z en Europe/Madrid (CET +1 en diciembre) = 13:25, dentro de [13:12..13:42]
        val liveDown = Ride(
            id = 4,
            name = "Shambhala",
            isOpen = false,
            waitTime = 0,
            lastUpdated = "2026-12-23T12:25:00.000Z",
            status = RideStatus.DOWN,
        )

        val summary = computeAvailabilitySummary(
            samples = listOf(
                RideDailySample("13:12", 40, RideSampleStatus.OPERATING),
                RideDailySample("13:42", null, RideSampleStatus.DOWN),
            ),
            intervalMinutes = 30,
            liveRide = liveDown,
            trackerEntry = tracker,
            todayDate = "2026-12-23",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "14:00",
        )

        val stop = summary.currentStopNotice
        assertNotNull(stop)
        assertEquals("13:25", stop!!.sinceTime)
        assertFalse(stop.isApproximate)
        assertEquals(35, stop.elapsedMinutesToday)
    }

    @Test
    fun computeAvailabilitySummary_unobservedMultiDayTrackerMarksOriginUnobserved() {
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "expedientes warren",
            currentStatus = RideSampleStatus.DOWN,
            statusSinceDate = "2026-12-20",
            statusSinceTime = "12:12",
            observedTransition = false,
        )
        val liveDown = Ride(
            id = 5,
            name = "Expedientes Warren",
            isOpen = false,
            waitTime = 0,
            status = RideStatus.DOWN,
        )

        val summary = computeAvailabilitySummary(
            samples = emptyList(),
            liveRide = liveDown,
            trackerEntry = tracker,
            todayDate = "2026-12-23",
        )

        val stop = summary.currentStopNotice
        assertNotNull(stop)
        assertTrue(stop!!.isMultiDay)
        assertTrue(stop.isUnobservedOrigin)
    }

    @Test
    fun resolveSpecsAndParseDocuments_matchesByExternalIdAndAliases() {
        val rawSpecs = mapOf<String, Any>(
            "parkId" to "warner",
            "attribution" to "Coasterpedia (CC BY-SA 4.0) & Wikimedia Commons",
            "attractions" to mapOf(
                "batman gotham city escape" to mapOf(
                    "themeParksEntityId" to "455256f3-84a5-4738-9534-3ad2fb5ef768",
                    "parkFanSlug" to "batman-gotham-city-escape",
                    "name" to "Batman Gotham City Escape",
                    "aliases" to listOf("BGCE", "Batman Escape"),
                    "manufacturer" to "Intamin",
                    "model" to "LSM Launch Coaster",
                    "minHeightCm" to 130,
                    "stats" to mapOf("speedKmh" to 104, "heightM" to 45, "inversions" to 4),
                    "elements" to listOf("LSM Launch", "Top Hat", "Zero-G Stall"),
                ),
            ),
        )

        val doc = parseSpecsDocument("warner", rawSpecs)
        assertEquals(1, doc.attractions.size)

        val byId = resolveSpecsForRide(
            attractions = doc.attractions,
            externalId = "455256f3-84a5-4738-9534-3ad2fb5ef768",
            candidates = listOf("otro nombre"),
        )
        assertNotNull(byId)
        assertEquals("Intamin", byId!!.manufacturer)
        assertTrue(byId.hasTechnicalContent())
        assertTrue(byId.hasExpandableDetails())

        val byAlias = resolveSpecsForRide(
            attractions = doc.attractions,
            externalId = null,
            candidates = listOf("bgce"),
        )
        assertNotNull(byAlias)
        assertEquals(104.0, byAlias!!.stats.speedKmh!!, 0.01)
    }

    @Test
    fun parseIsoToLocalDateTime_convertsUtcToParkTimezone() {
        val madridSummer = parseIsoToLocalDateTime("2026-08-15T18:00:00.000Z", "Europe/Madrid")
        assertEquals("2026-08-15" to "20:00", madridSummer)

        val orlandoSummer = parseIsoToLocalDateTime("2026-08-15T18:00:00+00:00", "America/New_York")
        assertEquals("2026-08-15" to "14:00", orlandoSummer)
    }
}
