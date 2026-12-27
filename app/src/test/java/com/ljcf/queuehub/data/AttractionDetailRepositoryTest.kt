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

    @Test
    fun mergeAndCompute_bgcsRealScenario_closesSandwichImmediatelyWithExactReopenMinute() {
        val firestoreSamples = listOf(
            RideDailySample("12:01", null, RideSampleStatus.CLOSED),
            RideDailySample("12:30", 30, RideSampleStatus.OPERATING),
            RideDailySample("13:01", 91, RideSampleStatus.OPERATING),
            RideDailySample("13:31", 90, RideSampleStatus.OPERATING),
            RideDailySample("14:01", 90, RideSampleStatus.OPERATING),
            RideDailySample("14:31", null, RideSampleStatus.CLOSED),
        )
        // Reabrió a las 14:36 hora Madrid (13:36:48Z) con 45 min
        val liveRide = Ride(
            id = 10,
            name = "Batman Gotham City Escape",
            isOpen = true,
            waitTime = 45,
            lastUpdated = "2026-12-26T13:36:48.884Z",
            status = RideStatus.OPERATING,
        )

        val merged = mergeDailySamples(
            firestoreSamples = firestoreSamples,
            localSamples = emptyList(),
            liveRide = liveRide,
            todayDate = "2026-12-26",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "14:52",
        )
        val summary = computeAvailabilitySummary(
            samples = merged,
            intervalMinutes = 30,
            liveRide = liveRide,
            todayDate = "2026-12-26",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "14:52",
            isParkOpen = true,
            parkClosingTimeHHmm = "22:00",
        )

        assertEquals(1, summary.interruptionCount)
        assertEquals(5, summary.tempClosureMinutes)
        assertEquals(96, summary.availabilityPercentage)
        assertEquals("14:52", summary.samples.last().time)
        assertEquals(45, summary.samples.last().waitTime)

        val interval = summary.intervals.single()
        assertEquals(RideAvailabilityIssueType.TEMP_CLOSURE, interval.type)
        assertEquals("14:31", interval.startTime)
        assertEquals("14:36", interval.endTime)
        assertEquals(5, interval.estimatedMinutes)
        assertFalse(interval.isOngoing)
        assertFalse(interval.isDurationApproximate)
    }

    @Test
    fun mergeAndCompute_shortLocalStopBetweenFirestoreTicksIsPreserved() {
        val firestoreSamples = listOf(
            RideDailySample("14:01", 90, RideSampleStatus.OPERATING),
            RideDailySample("14:31", 85, RideSampleStatus.OPERATING),
        )
        val localSamples = listOf(
            RideDailySample("14:10", null, RideSampleStatus.CLOSED, isLocalOrLive = true),
            RideDailySample("14:18", 80, RideSampleStatus.OPERATING, isLocalOrLive = true),
        )
        val liveRide = Ride(
            id = 11,
            name = "Batman Gotham City Escape",
            isOpen = true,
            waitTime = 85,
            status = RideStatus.OPERATING,
        )

        val merged = mergeDailySamples(
            firestoreSamples = firestoreSamples,
            localSamples = localSamples,
            liveRide = liveRide,
            todayDate = "2026-12-26",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "14:35",
        )
        val summary = computeAvailabilitySummary(
            samples = merged,
            intervalMinutes = 30,
            liveRide = liveRide,
            todayDate = "2026-12-26",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "14:35",
            isParkOpen = true,
            parkClosingTimeHHmm = "22:00",
        )

        assertEquals(1, summary.interruptionCount)
        val interval = summary.intervals.single()
        assertEquals(RideAvailabilityIssueType.TEMP_CLOSURE, interval.type)
        assertEquals("14:10", interval.startTime)
        assertEquals("14:18", interval.endTime)
        assertEquals(8, interval.estimatedMinutes)
        assertFalse(interval.isDurationApproximate)
    }

    @Test
    fun mergeAndCompute_liveOngoingDownAppearsImmediatelyWithExactElapsedMinutes() {
        val firestoreSamples = listOf(
            RideDailySample("14:01", 60, RideSampleStatus.OPERATING),
        )
        // 13:12Z -> 14:12 Madrid
        val liveDown = Ride(
            id = 12,
            name = "Superman",
            isOpen = false,
            waitTime = 0,
            lastUpdated = "2026-12-26T13:12:00.000Z",
            status = RideStatus.DOWN,
        )

        val merged = mergeDailySamples(
            firestoreSamples = firestoreSamples,
            localSamples = emptyList(),
            liveRide = liveDown,
            todayDate = "2026-12-26",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "14:25",
        )
        val summary = computeAvailabilitySummary(
            samples = merged,
            intervalMinutes = 30,
            liveRide = liveDown,
            todayDate = "2026-12-26",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "14:25",
            isParkOpen = true,
            parkClosingTimeHHmm = "22:00",
        )

        assertEquals(1, summary.interruptionCount)
        val interval = summary.intervals.single()
        assertEquals(RideAvailabilityIssueType.CONFIRMED_DOWN, interval.type)
        assertEquals("14:12", interval.startTime)
        assertEquals("14:25", interval.endTime)
        assertEquals(13, interval.estimatedMinutes)
        assertTrue(interval.isOngoing)
        assertFalse(interval.isDurationApproximate)
    }

    @Test
    fun computeAvailabilitySummary_ongoingClosedRespectsMidDayAndClosingGuards() {
        val midDaySamples = listOf(
            RideDailySample("14:01", 60, RideSampleStatus.OPERATING),
            RideDailySample("14:31", null, RideSampleStatus.CLOSED),
        )
        val liveClosed = Ride(id = 13, name = "BGCS", isOpen = false, waitTime = 0, status = RideStatus.CLOSED)

        // 1) Parque abierto, faltan >60 min al cierre y lleva 15 min cerrada -> cierre temporal en curso
        val midDay = computeAvailabilitySummary(
            samples = midDaySamples,
            intervalMinutes = 30,
            liveRide = liveClosed,
            todayDate = "2026-12-26",
            nowLocalTime = "14:46",
            isParkOpen = true,
            parkClosingTimeHHmm = "22:00",
        )
        assertEquals(1, midDay.interruptionCount)
        assertTrue(midDay.intervals.single().isOngoing)
        assertEquals(RideAvailabilityIssueType.TEMP_CLOSURE, midDay.intervals.single().type)
        assertEquals(15, midDay.intervals.single().estimatedMinutes)

        // 2) Lleva >90 min cerrada sin reabrir (caso Looney Tunes) -> NO falso positivo
        val longClosed = computeAvailabilitySummary(
            samples = listOf(
                RideDailySample("12:01", 5, RideSampleStatus.OPERATING),
                RideDailySample("13:01", null, RideSampleStatus.CLOSED),
            ),
            intervalMinutes = 30,
            liveRide = liveClosed,
            todayDate = "2026-12-26",
            nowLocalTime = "14:50",
            isParkOpen = true,
            parkClosingTimeHHmm = "22:00",
        )
        assertEquals(0, longClosed.interruptionCount)

        // 3) En la última hora antes del cierre oficial (<=60 min) -> NO falso positivo
        val nearClosing = computeAvailabilitySummary(
            samples = listOf(
                RideDailySample("16:31", 25, RideSampleStatus.OPERATING),
                RideDailySample("17:15", null, RideSampleStatus.CLOSED),
            ),
            intervalMinutes = 30,
            liveRide = liveClosed,
            todayDate = "2026-12-26",
            nowLocalTime = "17:20",
            isParkOpen = true,
            parkClosingTimeHHmm = "18:00",
        )
        assertEquals(0, nearClosing.interruptionCount)
    }

    @Test
    fun localRideObservationStore_recordsTransitionsAndSkipsNoisyDuplicates() {
        val list = mutableListOf<RideDailySample>()
        assertTrue(LocalRideObservationStore.appendLocalSampleIfNeeded(list, RideDailySample("14:00", 40, RideSampleStatus.OPERATING, true)))
        // 3 min después, mismo estado y +5 min espera -> no merece guardar
        assertFalse(LocalRideObservationStore.appendLocalSampleIfNeeded(list, RideDailySample("14:03", 45, RideSampleStatus.OPERATING, true)))
        // Cambio de estado a CLOSED a los 2 min -> SIEMPRE se guarda
        assertTrue(LocalRideObservationStore.appendLocalSampleIfNeeded(list, RideDailySample("14:05", null, RideSampleStatus.CLOSED, true)))
        // Sigue CLOSED -> no duplica
        assertFalse(LocalRideObservationStore.appendLocalSampleIfNeeded(list, RideDailySample("14:08", null, RideSampleStatus.CLOSED, true)))
        // Vuelve a OPERATING -> SIEMPRE se guarda
        assertTrue(LocalRideObservationStore.appendLocalSampleIfNeeded(list, RideDailySample("14:11", 30, RideSampleStatus.OPERATING, true)))

        assertEquals(3, list.size)
        assertEquals(listOf("14:00", "14:05", "14:11"), list.map { it.time })
    }

    @Test
    fun extractTodayClosingTimeHHmm_handlesIsoAndAfterMidnightClosing() {
        val schedule = listOf(
            ParkScheduleDay(
                date = "2026-12-26",
                type = "OPEN",
                openingTime = "2026-12-26T11:00:00Z",
                closingTime = "2026-12-26T21:00:00Z", // 22:00 Madrid
                specialClosingTime = "2026-12-27T00:00:00Z", // 01:00 Madrid (tras medianoche)
            )
        )
        assertEquals("01:00", extractTodayClosingTimeHHmm(schedule, "2026-12-26", "Europe/Madrid"))
    }

    @Test
    fun computeMergedReliability30d_warnerHidesOnDay1AndShowsRealWindowDaysFromDay2() {
        val parkFan = Reliability30dSummary(daysTracked = 20, operatingDays = 20, totalDownCount = 0)
        val today = RideAvailabilitySummary(
            operatingMinutesToday = 320,
            unavailableMinutesToday = 40,
            interruptionCount = 2,
        )

        // Día 1 en parque donde park.fan no reporta DOWN -> se oculta (no finge "Últimos 30 días")
        val day1Only = computeMergedReliability30d(
            parkFanReliability = parkFan,
            trackerEntry = null,
            todayAvailability = today,
            todayDate = "2026-12-26",
            parkReportsDownInParkFan = false,
        )
        assertNull(day1Only)

        // Día 2+ -> muestra exactamente la ventana real acumulada (windowDays = 2) + % real
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "batman gotham city escape",
            recent30d = mapOf(
                "2026-12-25" to DailyReliabilityEntry(stops = 1, operatingMinutes = 400, downMinutes = 20),
                "2026-11-10" to DailyReliabilityEntry(stops = 9, operatingMinutes = 300, downMinutes = 100), // > 30d: se descarta
            ),
        )
        val merged = computeMergedReliability30d(
            parkFanReliability = parkFan,
            trackerEntry = tracker,
            todayAvailability = today,
            todayDate = "2026-12-26",
            parkReportsDownInParkFan = false,
        )

        assertNotNull(merged)
        assertEquals(2, merged!!.windowDays)
        // 1 de ayer + 2 de hoy = 3 (se ignora el 2026-11-10 de hace >30d)
        assertEquals(3, merged.totalDownCount)
        // (400 + 320) / (420 + 360) = 720 / 780 = 92%
        assertEquals(92, merged.availabilityPercentage)
        assertEquals(2, merged.daysTracked)
    }

    @Test
    fun computeMergedReliability30d_addsTodayLiveStopToParkFanWithoutDoubleCountingYesterday() {
        val parkFan = Reliability30dSummary(daysTracked = 30, operatingDays = 30, totalDownCount = 5)
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "big thunder mountain",
            recent30d = mapOf(
                "2026-12-26" to DailyReliabilityEntry(stops = 1, operatingMinutes = 300, downMinutes = 15),
            ),
        )
        val today = RideAvailabilitySummary(
            operatingMinutesToday = 300,
            unavailableMinutesToday = 15,
            interruptionCount = 1,
        )

        val mergedToday = computeMergedReliability30d(parkFan, tracker, today, "2026-12-26")
        assertNotNull(mergedToday)
        // 5 de días anteriores en park.fan + 1 de hoy = 6
        assertEquals(6, mergedToday!!.totalDownCount)
        // Con solo 1 día propio vs 6 paradas totales (5 de park.fan), no se muestra aún % parcial
        assertNull(mergedToday.availabilityPercentage)

        // Al día siguiente park.fan ya subió a 6 y hoy tiene 0 paradas -> sigue en 6 (sin duplicar)
        val parkFanNextDay = Reliability30dSummary(daysTracked = 30, operatingDays = 30, totalDownCount = 6)
        val todayZero = RideAvailabilitySummary(
            operatingMinutesToday = 180,
            unavailableMinutesToday = 0,
            interruptionCount = 0,
        )
        val mergedNextDay = computeMergedReliability30d(parkFanNextDay, tracker, todayZero, "2026-12-27")
        assertEquals(6, mergedNextDay!!.totalDownCount)
        assertNull(mergedNextDay.availabilityPercentage)
    }

    @Test
    fun computeMergedReliability30d_neverShows100PercentWhenParkFanHasHistoricalOutages() {
        // Caso real Indiana Jones (DLP): 33 paradas en 30d en park.fan, 0 paradas hoy (100% hoy)
        val parkFan = Reliability30dSummary(daysTracked = 30, operatingDays = 30, totalDownCount = 33)
        val today = RideAvailabilitySummary(
            operatingMinutesToday = 540,
            unavailableMinutesToday = 0,
            interruptionCount = 0,
        )

        val merged = computeMergedReliability30d(
            parkFanReliability = parkFan,
            trackerEntry = null,
            todayAvailability = today,
            todayDate = "2026-12-26",
        )

        assertNotNull(merged)
        assertEquals(33, merged!!.totalDownCount)
        assertNull(merged.availabilityPercentage)
    }

    @Test
    fun parseStatusTrackerDocument_parsesRollingH30Entries() {
        val raw = mapOf<String, Any>(
            "rides" to mapOf(
                "batman gotham city escape" to mapOf(
                    "name" to "Batman Gotham City Escape",
                    "currentStatus" to "O",
                    "h30" to mapOf(
                        "2026-12-26" to mapOf("s" to 2L, "om" to 320L, "dm" to 40L),
                    ),
                ),
            ),
        )
        val parsed = parseStatusTrackerDocument(raw)
        val entry = parsed["batman gotham city escape"]
        assertNotNull(entry)
        val day = entry!!.recent30d["2026-12-26"]
        assertNotNull(day)
        assertEquals(2, day!!.stops)
        assertEquals(320, day.operatingMinutes)
        assertEquals(40, day.downMinutes)
    }

    @Test
    fun parseRatingsDocument_and_resolveRatingForRide_workAndFilterInvalidEntries() {
        val raw = mapOf<String, Any>(
            "parkId" to "warner",
            "attractions" to mapOf(
                "batman gotham city escape" to mapOf(
                    "name" to "Batman Gotham City Escape",
                    "googlePlaceName" to "Batman Gotham City Escape",
                    "rating" to 4.8,
                    "userRatingCount" to 1842L,
                    "placeId" to "ChIJ_test_123",
                    "googleMapsUri" to "https://maps.google.com/?cid=12345",
                ),
                "invalid_zero_rating" to mapOf(
                    "name" to "Broken",
                    "rating" to 0.0,
                    "userRatingCount" to 10L,
                ),
            ),
        )

        val parsed = parseRatingsDocument(raw)
        assertEquals(1, parsed.size)

        val resolved = resolveRatingForRide(
            ratings = parsed,
            candidates = listOf("batman gotham city escape"),
        )
        assertNotNull(resolved)
        assertEquals(4.8f, resolved!!.rating, 0.01f)
        assertEquals(1842, resolved.userRatingCount)
        assertEquals("https://maps.google.com/?cid=12345", resolved.googleMapsUri)

        // También debe emparejar por nombre parcial descriptivo
        val resolvedPartial = resolveRatingForRide(
            ratings = parsed,
            candidates = listOf("batman gotham city"),
        )
        assertNotNull(resolvedPartial)
        assertEquals("ChIJ_test_123", resolvedPartial!!.placeId)
    }
}
