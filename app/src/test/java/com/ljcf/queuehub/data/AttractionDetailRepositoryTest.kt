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
        assertEquals("11:12", summary.minWaitTimeToday)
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

        // 3) Faltando >30 min al cierre (40 min) -> sí cuenta como cierre temporal en curso (p. ej. Furius Baco a las 18:17 con cierre 19:00)
        val beforeClosingGuard = computeAvailabilitySummary(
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
        assertEquals(1, beforeClosingGuard.interruptionCount)
        assertTrue(beforeClosingGuard.intervals.single().isOngoing)

        // 4) En los últimos 30 min antes del cierre oficial (<=30 min) -> NO falso positivo por corte de colas
        val nearClosing = computeAvailabilitySummary(
            samples = listOf(
                RideDailySample("16:31", 25, RideSampleStatus.OPERATING),
                RideDailySample("17:31", null, RideSampleStatus.CLOSED),
            ),
            intervalMinutes = 30,
            liveRide = liveClosed,
            todayDate = "2026-12-26",
            nowLocalTime = "17:35",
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

    @Test
    fun parseSpecsDocument_parsesModelWorldCounts() {
        val raw = mapOf<String, Any>(
            "parkId" to "warner",
            "attractions" to mapOf(
                "stunt fall" to mapOf(
                    "name" to "Stunt Fall",
                    "manufacturer" to "Vekoma",
                    "model" to "Giant Inverted Boomerang",
                    "modelTotalCount" to 6L,
                    "modelOperatingCount" to 3L,
                ),
                "invalid_zero_model" to mapOf(
                    "name" to "Test Ride",
                    "model" to "Generic",
                    "modelTotalCount" to 0L,
                    "modelOperatingCount" to -1L,
                ),
            ),
        )

        val doc = parseSpecsDocument("warner", raw)
        val stuntFall = doc.attractions["stunt fall"]
        assertNotNull(stuntFall)
        assertEquals("Giant Inverted Boomerang", stuntFall!!.model)
        assertEquals(6, stuntFall.modelTotalCount)
        assertEquals(3, stuntFall.modelOperatingCount)

        val invalid = doc.attractions["invalid zero model"]
        assertNotNull(invalid)
        assertNull(invalid!!.modelTotalCount)
        assertNull(invalid.modelOperatingCount)
    }

    @Test
    fun notOperatingStuntfall_cleansLegacyLocalDownSamplesAndUsesMultiDayUnobservedNotice() {
        // Escenario real Stuntfall (Warner): Firestore todo CLOSED desde 12:01, local tenía puntos DOWN heredados,
        // liveRide llega como NOT_OPERATING y tracker tiene status=C desde 2026-12-26 sin haber operado nunca.
        val firestoreSamples = listOf(
            RideDailySample("12:01", null, RideSampleStatus.CLOSED),
            RideDailySample("17:41", null, RideSampleStatus.CLOSED),
            RideDailySample("18:25", null, RideSampleStatus.CLOSED),
        )
        val staleLocalSamples = listOf(
            RideDailySample("17:40", null, RideSampleStatus.DOWN, isLocalOrLive = true),
            RideDailySample("18:29", null, RideSampleStatus.DOWN, isLocalOrLive = true),
        )
        val liveRide = Ride(
            id = 50,
            name = "Stunt Fall",
            isOpen = false,
            waitTime = 0,
            status = RideStatus.NOT_OPERATING,
        )
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "stunt fall",
            name = "Stunt Fall",
            currentStatus = RideSampleStatus.CLOSED,
            statusSinceDate = "2026-12-26",
            statusSinceTime = "12:01",
            lastOperatingDate = null,
            observedTransition = false,
        )

        val merged = mergeDailySamples(
            firestoreSamples = firestoreSamples,
            localSamples = staleLocalSamples,
            liveRide = liveRide,
            todayDate = "2026-12-28",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "18:29",
        )
        val summary = computeAvailabilitySummary(
            samples = merged,
            intervalMinutes = 15,
            liveRide = liveRide,
            trackerEntry = tracker,
            todayDate = "2026-12-28",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "18:29",
            isParkOpen = true,
            parkClosingTimeHHmm = "21:00",
        )

        assertTrue(summary.intervals.isEmpty())
        assertFalse(summary.hasChartData())
        assertNull(summary.availabilityPercentage)
        assertEquals(0, summary.interruptionCount)

        val notice = summary.currentStopNotice
        assertNotNull(notice)
        assertEquals(RideSampleStatus.CLOSED, notice!!.status)
        assertEquals("2026-12-26", notice.sinceDate)
        assertTrue(notice.isMultiDay)
        assertTrue(notice.isUnobservedOrigin)
    }

    @Test
    fun notOperatingWinterWaterRides_suppressesRedBlockAndBogus30dStops() {
        // Escenario real Cataratas Salvajes / Rápidos ACME (Warner) y Aserradero / Los Fiordos (PAM):
        // ThemeParks.wiki reporta DOWN todo el día sin abrir nunca, liveRide es NOT_OPERATING,
        // tracker tiene currentStatus=D con observedTransition=true (por C->D) pero lastOperatingDate=null
        // y h30 contiene 3 días con om=0, s=1.
        val firestoreAllDown = listOf(
            RideDailySample("12:01", null, RideSampleStatus.DOWN),
            RideDailySample("15:01", null, RideSampleStatus.DOWN),
            RideDailySample("18:25", null, RideSampleStatus.DOWN),
        )
        val liveRide = Ride(
            id = 51,
            name = "Cataratas Salvajes",
            isOpen = false,
            waitTime = 0,
            status = RideStatus.NOT_OPERATING,
        )
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "cataratas salvajes",
            name = "Cataratas Salvajes",
            currentStatus = RideSampleStatus.DOWN,
            statusSinceDate = "2026-12-26",
            statusSinceTime = "13:31",
            lastOperatingDate = null,
            observedTransition = true, // falsa transición C -> D sin haber operado nunca
            recent30d = mapOf(
                "2026-12-26" to DailyReliabilityEntry(stops = 1, operatingMinutes = 0, downMinutes = 472),
                "2026-12-27" to DailyReliabilityEntry(stops = 1, operatingMinutes = 0, downMinutes = 524),
                "2026-12-28" to DailyReliabilityEntry(stops = 1, operatingMinutes = 0, downMinutes = 389),
            ),
        )

        val merged = mergeDailySamples(
            firestoreSamples = firestoreAllDown,
            localSamples = emptyList(),
            liveRide = liveRide,
            todayDate = "2026-12-28",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "18:30",
        )
        val summary = computeAvailabilitySummary(
            samples = merged,
            intervalMinutes = 15,
            liveRide = liveRide,
            trackerEntry = tracker,
            todayDate = "2026-12-28",
            parkTimeZoneId = "Europe/Madrid",
            nowLocalTime = "18:30",
            isParkOpen = true,
            parkClosingTimeHHmm = "21:00",
        )

        assertTrue(summary.intervals.isEmpty())
        assertFalse(summary.hasChartData())
        assertNull(summary.availabilityPercentage)
        assertEquals(0, summary.confirmedDownMinutes)

        // El aviso superior debe indicar "Sin operar al menos desde el 26 dic" en estilo neutro (CLOSED + unobserved)
        val notice = summary.currentStopNotice
        assertNotNull(notice)
        assertEquals(RideSampleStatus.CLOSED, notice!!.status)
        assertEquals("2026-12-26", notice.sinceDate)
        assertTrue(notice.isMultiDay)
        assertTrue(notice.isUnobservedOrigin)

        // Fiabilidad 30d debe ser null tanto en Warner (parkReportsDownInParkFan=false) como en PAM (true sin datos park.fan)
        val relWarner = computeMergedReliability30d(
            parkFanReliability = null,
            trackerEntry = tracker,
            todayAvailability = summary,
            todayDate = "2026-12-28",
            parkReportsDownInParkFan = false,
        )
        assertNull(relWarner)

        val relPam = computeMergedReliability30d(
            parkFanReliability = null,
            trackerEntry = tracker,
            todayAvailability = summary,
            todayDate = "2026-12-28",
            parkReportsDownInParkFan = true,
        )
        assertNull(relPam)
    }

    @Test
    fun computeMergedReliability30d_withoutParkFanDataForRide_usesRealWindowDaysInsteadOf30() {
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "abismo",
            recent30d = mapOf(
                "2026-12-26" to DailyReliabilityEntry(stops = 1, operatingMinutes = 400, downMinutes = 20),
                "2026-12-27" to DailyReliabilityEntry(stops = 0, operatingMinutes = 420, downMinutes = 0),
                "2026-12-28" to DailyReliabilityEntry(stops = 0, operatingMinutes = 300, downMinutes = 0),
            ),
        )
        val today = RideAvailabilitySummary(operatingMinutesToday = 300, unavailableMinutesToday = 0, interruptionCount = 0)

        // Aunque el parque tenga parkReportsDownInParkFan=true, esta atracción no tiene datos de park.fan -> windowDays=3
        val merged = computeMergedReliability30d(
            parkFanReliability = null,
            trackerEntry = tracker,
            todayAvailability = today,
            todayDate = "2026-12-28",
            parkReportsDownInParkFan = true,
        )
        assertNotNull(merged)
        assertEquals(3, merged!!.windowDays)
        assertEquals(1, merged.totalDownCount)
        assertEquals(20, merged.avgDownDurationMinutes)
    }

    @Test
    fun computeMergedReliability30d_computesAverageOutageDurationFromOwnStopsOnly() {
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "batman",
            recent30d = mapOf(
                "2026-12-26" to DailyReliabilityEntry(stops = 2, operatingMinutes = 400, downMinutes = 50),
                "2026-12-27" to DailyReliabilityEntry(stops = 1, operatingMinutes = 420, downMinutes = 25),
            ),
        )
        val today = RideAvailabilitySummary(
            operatingMinutesToday = 300,
            unavailableMinutesToday = 15,
            interruptionCount = 1,
            intervals = listOf(
                RideAvailabilityInterval("12:30", "12:45", 15, RideAvailabilityIssueType.TEMP_CLOSURE, isOngoing = false),
            ),
        )
        val parkFan = Reliability30dSummary(
            daysTracked = 30,
            operatingDays = 29,
            totalDownCount = 20,
        )

        // Propios: 4 paradas y 90 min -> 22.5 -> 23 min (nunca 90 / 21)
        val mergedWithParkFan = computeMergedReliability30d(
            parkFanReliability = parkFan,
            trackerEntry = tracker,
            todayAvailability = today,
            todayDate = "2026-12-29",
            parkReportsDownInParkFan = true,
        )
        assertNotNull(mergedWithParkFan)
        assertEquals(21, mergedWithParkFan!!.totalDownCount)
        assertEquals(23, mergedWithParkFan.avgDownDurationMinutes)
    }

    @Test
    fun computeMergedReliability30d_hidesAverageOutageDurationForSingleOngoingStop() {
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "superman",
            recent30d = mapOf(
                "2026-12-28" to DailyReliabilityEntry(stops = 0, operatingMinutes = 420, downMinutes = 0),
            ),
        )
        val today = RideAvailabilitySummary(
            operatingMinutesToday = 200,
            unavailableMinutesToday = 3,
            interruptionCount = 1,
            intervals = listOf(
                RideAvailabilityInterval("17:50", "17:53", 3, RideAvailabilityIssueType.CONFIRMED_DOWN, isOngoing = true),
            ),
        )

        val merged = computeMergedReliability30d(
            parkFanReliability = null,
            trackerEntry = tracker,
            todayAvailability = today,
            todayDate = "2026-12-29",
            parkReportsDownInParkFan = false,
        )
        assertNotNull(merged)
        assertEquals(1, merged!!.totalDownCount)
        assertNull(merged.avgDownDurationMinutes)
    }

    @Test
    fun parseStatsDocument_parsesParkFanDowntimeSummary() {
        val raw = mapOf<String, Any>(
            "parkId" to "dlp",
            "attractions" to mapOf(
                "big thunder mountain" to mapOf(
                    "slug" to "big-thunder-mountain",
                    "name" to "Big Thunder Mountain",
                    "downtime" to mapOf(
                        "basis" to "operating_hours",
                        "windowDays" to 90L,
                        "outages" to 105L,
                        "observedDays" to 88L,
                        "medianMinutes" to 60L,
                        "longestMinutes" to 210L,
                        "downShare" to 0.0869,
                    ),
                ),
                "empty_downtime" to mapOf(
                    "slug" to "empty",
                    "name" to "Empty",
                    "downtime" to mapOf(
                        "windowDays" to 90L,
                        "observedDays" to 0L,
                        "outages" to 0L,
                    ),
                ),
            ),
        )

        val parsed = parseStatsDocument(raw)
        val btm = parsed["big thunder mountain"]
        assertNotNull(btm)
        val dt = btm!!.downtime
        assertNotNull(dt)
        assertTrue(dt!!.hasMeaningfulData())
        assertEquals(90, dt.windowDays)
        assertEquals(105, dt.outages)
        assertEquals(88, dt.observedDays)
        assertEquals(60, dt.medianMinutes)
        assertEquals(210, dt.longestMinutes)
        assertEquals(0.0869, dt.downShare!!, 0.0001)

        val empty = parsed["empty downtime"]
        assertNotNull(empty)
        assertNull(empty!!.downtime)
    }

    @Test
    fun parseStatusTrackerDocument_parsesMonthly12mRollupsAndMetadata() {
        val raw = mapOf<String, Any>(
            "parkId" to "warner",
            "rides" to mapOf(
                "batman gotham city escape" to mapOf(
                    "name" to "Batman Gotham City Escape",
                    "st" to "O",
                    "hmCut" to "2027-05-31",
                    "hmStart" to "2027-01-02",
                    "hm" to mapOf(
                        "2027-01" to mapOf("d" to 20L, "s" to 4L, "om" to 9600L, "dm" to 180L),
                        "2027-02" to mapOf("d" to 15L, "s" to 2L, "om" to 7200L, "dm" to 90L),
                        "2027-03" to mapOf("d" to 0L, "s" to 0L, "om" to 0L, "dm" to 0L),
                    ),
                ),
            ),
        )

        val parsed = parseStatusTrackerDocument(raw)
        val entry = parsed["batman gotham city escape"]
        assertNotNull(entry)
        assertEquals("2027-05-31", entry!!.monthlyCutoffDate)
        assertEquals("2027-01-02", entry.monthlyStartDate)
        assertEquals(2, entry.monthly12m.size)
        assertEquals(
            MonthlyReliabilityEntry(operatingDays = 20, stops = 4, operatingMinutes = 9600, downMinutes = 180),
            entry.monthly12m["2027-01"],
        )
        assertEquals(
            MonthlyReliabilityEntry(operatingDays = 15, stops = 2, operatingMinutes = 7200, downMinutes = 90),
            entry.monthly12m["2027-02"],
        )
    }

    @Test
    fun computeLongTermReliability_usesParkFan90dWhileOwnHistoryUnder90Days() {
        val parkFanDowntime = ParkFanDowntimeSummary(
            basis = "operating_hours",
            windowDays = 90,
            outages = 105,
            observedDays = 88,
            medianMinutes = 60,
            downShare = 0.0869,
        )
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "big thunder mountain",
            monthlyStartDate = "2027-01-02",
            monthlyCutoffDate = "2027-02-28",
            monthly12m = mapOf(
                "2027-01" to MonthlyReliabilityEntry(operatingDays = 25, stops = 10, operatingMinutes = 12000, downMinutes = 400),
                "2027-02" to MonthlyReliabilityEntry(operatingDays = 20, stops = 8, operatingMinutes = 9600, downMinutes = 300),
            ),
        )
        val today = RideAvailabilitySummary(operatingMinutesToday = 300, unavailableMinutesToday = 0, interruptionCount = 0)

        // Span de 62 días (<= 90d) -> debe seguir usando park.fan 90d mientras se llena nuestra BD
        val result = computeLongTermReliability(
            parkFanDowntime = parkFanDowntime,
            trackerEntry = tracker,
            todayAvailability = today,
            todayDate = "2027-03-05",
        )
        assertNotNull(result)
        assertEquals(LongTermReliabilitySource.PARK_FAN_90D, result!!.source)
        assertEquals(90, result.windowDays)
        assertNull(result.windowMonths)
        assertEquals(91, result.availabilityPercentage)
        assertEquals(105, result.totalStops)
        assertEquals(60, result.medianDownMinutes)
    }

    @Test
    fun computeLongTermReliability_hidesOwnDataWithoutParkFanUntilThresholdReached() {
        val trackerShortSpan = RideStatusTrackerEntry(
            canonicalKey = "superman",
            monthlyStartDate = "2027-01-02",
            monthlyCutoffDate = "2027-02-01",
            monthly12m = mapOf(
                "2027-01" to MonthlyReliabilityEntry(operatingDays = 20, stops = 3, operatingMinutes = 9000, downMinutes = 120),
            ),
        )
        val today = RideAvailabilitySummary(operatingMinutesToday = 300, unavailableMinutesToday = 0, interruptionCount = 0)

        // 35 días de span (< 45d) -> oculto para no duplicar la línea de últimos 30 días
        assertNull(
            computeLongTermReliability(
                parkFanDowntime = null,
                trackerEntry = trackerShortSpan,
                todayAvailability = today,
                todayDate = "2027-02-06",
            ),
        )

        // 60 días de span pero solo 10 días operativos (< 15) -> todavía oculto
        val trackerFewOpDays = RideStatusTrackerEntry(
            canonicalKey = "superman",
            monthlyStartDate = "2027-01-02",
            monthlyCutoffDate = "2027-02-28",
            monthly12m = mapOf(
                "2027-01" to MonthlyReliabilityEntry(operatingDays = 5, stops = 1, operatingMinutes = 2000, downMinutes = 30),
                "2027-02" to MonthlyReliabilityEntry(operatingDays = 4, stops = 1, operatingMinutes = 1800, downMinutes = 20),
            ),
        )
        assertNull(
            computeLongTermReliability(
                parkFanDowntime = null,
                trackerEntry = trackerFewOpDays,
                todayAvailability = today,
                todayDate = "2027-03-03",
            ),
        )
    }

    @Test
    fun computeLongTermReliability_showsDynamicMonthsWithoutParkFanAndAvoidsDoubleCounting() {
        // 5 meses de datos en un parque sin park.fan downtime (ej. Warner):
        // hm cubre hasta hmCut=2027-05-31, h30 tiene un día ya plegado (2027-05-31, debe ignorarse)
        // y un día posterior (2027-06-01, debe sumarse) + hoy en vivo (2027-06-02).
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "batman gotham city escape",
            monthlyStartDate = "2027-01-02",
            monthlyCutoffDate = "2027-05-31",
            monthly12m = mapOf(
                "2027-01" to MonthlyReliabilityEntry(operatingDays = 10, stops = 2, operatingMinutes = 4800, downMinutes = 100),
                "2027-02" to MonthlyReliabilityEntry(operatingDays = 10, stops = 2, operatingMinutes = 4800, downMinutes = 100),
                "2027-03" to MonthlyReliabilityEntry(operatingDays = 12, stops = 3, operatingMinutes = 5760, downMinutes = 120),
                "2027-04" to MonthlyReliabilityEntry(operatingDays = 14, stops = 2, operatingMinutes = 6720, downMinutes = 140),
                "2027-05" to MonthlyReliabilityEntry(operatingDays = 12, stops = 3, operatingMinutes = 5760, downMinutes = 140),
            ),
            recent30d = mapOf(
                // Ya incluido en hm (<= hmCut) -> NO debe sumarse dos veces
                "2027-05-31" to DailyReliabilityEntry(stops = 9, operatingMinutes = 9999, downMinutes = 999),
                // Posterior a hmCut y anterior a today -> SÍ debe sumarse
                "2027-06-01" to DailyReliabilityEntry(stops = 1, operatingMinutes = 500, downMinutes = 60),
                // Día de hoy en tracker con datos parciales (se fusiona con maxOf frente a todayAvailability en vivo)
                "2027-06-02" to DailyReliabilityEntry(stops = 1, operatingMinutes = 100, downMinutes = 20),
            ),
        )
        val today = RideAvailabilitySummary(
            operatingMinutesToday = 460,
            unavailableMinutesToday = 60,
            interruptionCount = 1,
        )

        // Totales esperados:
        // opDays = 10+10+12+14+12 + 1 (06-01) + 1 (06-02) = 60 días
        // stops = 2+2+3+2+3 + 1 + 1 = 14 paradas
        // dm = 100+100+120+140+140 + 60 + 60 = 720 min -> 720 / 60 = 12 min/día
        // om = 4800+4800+5760+6720+5760 + 500 + 460 = 28800 -> pct = 28800 / (28800 + 720) = 97.56% -> 98%
        // span = 2027-01-02 a 2027-06-02 = 152 días -> (152 + 15) / 30 = 5 meses
        val result = computeLongTermReliability(
            parkFanDowntime = null,
            trackerEntry = tracker,
            todayAvailability = today,
            todayDate = "2027-06-02",
        )
        assertNotNull(result)
        assertEquals(LongTermReliabilitySource.OWN_TRACKER, result!!.source)
        assertEquals(5, result.windowMonths)
        assertEquals(60, result.operatingDays)
        assertEquals(14, result.totalStops)
        assertEquals(12, result.avgDownMinutesPerDay)
        assertEquals(98, result.availabilityPercentage)
    }

    @Test
    fun computeLongTermReliability_takesOverFromParkFanAfter90DaysAndCapsAt12Months() {
        val parkFanDowntime = ParkFanDowntimeSummary(
            basis = "operating_hours",
            windowDays = 90,
            outages = 105,
            observedDays = 88,
            medianMinutes = 60,
            downShare = 0.0869,
        )
        // 14 meses de historia -> solo deben entrar los últimos 12 meses (excluyendo 2026-01 y 2026-02)
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "big thunder mountain",
            monthlyStartDate = "2026-01-01",
            monthlyCutoffDate = "2027-02-28",
            monthly12m = mapOf(
                "2026-01" to MonthlyReliabilityEntry(operatingDays = 25, stops = 50, operatingMinutes = 10000, downMinutes = 5000),
                "2026-02" to MonthlyReliabilityEntry(operatingDays = 25, stops = 50, operatingMinutes = 10000, downMinutes = 5000),
                "2026-04" to MonthlyReliabilityEntry(operatingDays = 20, stops = 5, operatingMinutes = 10000, downMinutes = 400),
                "2026-10" to MonthlyReliabilityEntry(operatingDays = 20, stops = 5, operatingMinutes = 10000, downMinutes = 400),
                "2027-02" to MonthlyReliabilityEntry(operatingDays = 20, stops = 5, operatingMinutes = 10000, downMinutes = 400),
            ),
        )
        val today = RideAvailabilitySummary(operatingMinutesToday = 0, unavailableMinutesToday = 0, interruptionCount = 0)

        val result = computeLongTermReliability(
            parkFanDowntime = parkFanDowntime,
            trackerEntry = tracker,
            todayAvailability = today,
            todayDate = "2027-03-15",
        )
        assertNotNull(result)
        assertEquals(LongTermReliabilitySource.OWN_TRACKER, result!!.source)
        assertEquals(12, result.windowMonths)
        assertEquals(60, result.operatingDays)
        assertEquals(15, result.totalStops) // 2026-01 y 2026-02 ignorados
        assertEquals(20, result.avgDownMinutesPerDay) // 1200 / 60
        assertEquals(96, result.availabilityPercentage) // 30000 / 31200 = 96.15%
    }

    @Test
    fun parseStatusTrackerAvailableDates_filtersAndSortsValidIsoDates() {
        val raw = mapOf<String, Any>(
            "availableDates" to listOf("2027-01-01", "invalid", "2026-12-28", "2027-01-01", 123, "2026-12-30"),
        )
        val dates = parseStatusTrackerAvailableDates(raw)
        assertEquals(listOf("2026-12-28", "2026-12-30", "2027-01-01"), dates)
    }

    @Test
    fun resolveAvailablePastDates_usesRideH30ForLast30DaysAndParkIndexBeyond30Days() {
        val tracker = RideStatusTrackerEntry(
            canonicalKey = "batman",
            recent30d = mapOf(
                "2026-12-29" to DailyReliabilityEntry(stops = 0, operatingMinutes = 400, downMinutes = 0),
                // Día con om=0 (no operó) -> debe quedar excluido
                "2026-12-30" to DailyReliabilityEntry(stops = 1, operatingMinutes = 0, downMinutes = 300),
                "2027-01-01" to DailyReliabilityEntry(stops = 1, operatingMinutes = 420, downMinutes = 30),
                // Hoy -> nunca debe aparecer como día pasado
                "2027-01-02" to DailyReliabilityEntry(stops = 0, operatingMinutes = 120, downMinutes = 0),
            ),
        )
        val parkDates = listOf(
            "2026-10-15", // > 30d -> permitido desde índice de parque
            "2026-12-30", // <= 30d pero la atracción no operó -> NO se añade porque en <=30d manda h30
            "2026-12-31", // <= 30d y sin entrada en h30 -> NO se añade
            "2027-01-01",
            "2027-01-02", // hoy -> excluido
            "2027-01-03", // futuro -> excluido
        )

        val resolved = resolveAvailablePastDates(
            trackerEntry = tracker,
            parkAvailableDates = parkDates,
            todayDate = "2027-01-02",
        )
        assertEquals(listOf("2026-10-15", "2026-12-29", "2027-01-01"), resolved)
    }

    @Test
    fun computeAvailabilitySummary_historicalDay_disablesOngoingTrendAndBogusAllDayDown() {
        // 1. Jornada cerrada que termina en DOWN -> nunca debe marcarse isOngoing=true ni trend ni notice
        val samplesWithEndDown = listOf(
            RideDailySample("12:00", 15, RideSampleStatus.OPERATING),
            RideDailySample("14:00", 35, RideSampleStatus.OPERATING),
            RideDailySample("16:00", 55, RideSampleStatus.OPERATING),
            RideDailySample("18:00", null, RideSampleStatus.DOWN),
            RideDailySample("18:30", null, RideSampleStatus.DOWN),
        )
        val closedDay = computeAvailabilitySummary(
            samples = samplesWithEndDown,
            intervalMinutes = 15,
            liveRide = null,
            trackerEntry = null,
            todayDate = "2027-01-01",
            isParkOpen = false,
            isHistoricalDay = true,
        )
        assertNull(closedDay.trend)
        assertNull(closedDay.currentStopNotice)
        assertEquals(15, closedDay.minWaitToday)
        assertEquals(55, closedDay.maxWaitToday)
        assertEquals(1, closedDay.intervals.size)
        assertFalse(closedDay.intervals.first().isOngoing)

        // 2. Jornada cerrada con todo DOWN sin abrir nunca -> suprime falsas averías rojas
        val allDownClosedDay = computeAvailabilitySummary(
            samples = listOf(
                RideDailySample("12:00", null, RideSampleStatus.DOWN),
                RideDailySample("15:00", null, RideSampleStatus.DOWN),
            ),
            intervalMinutes = 15,
            todayDate = "2027-01-01",
            isParkOpen = false,
            isHistoricalDay = true,
        )
        assertTrue(allDownClosedDay.intervals.isEmpty())
        assertFalse(allDownClosedDay.hasChartData())
        assertNull(allDownClosedDay.availabilityPercentage)
    }

    @Test
    fun countdownCalculator_formatDisplayDate_includesNaturalPrepositions() {
        val es = CountdownCalculator.formatDisplayDate("2027-02-01", AppLanguage.ES, shortMonth = false)
        assertEquals("1 de febrero de 2027", es.lowercase(java.util.Locale.forLanguageTag("es")))

        val pt = CountdownCalculator.formatDisplayDate("2027-02-01", AppLanguage.PT, shortMonth = false)
        assertEquals("1 de fevereiro de 2027", pt.lowercase(java.util.Locale.forLanguageTag("pt")))

        val de = CountdownCalculator.formatDisplayDate("2027-02-01", AppLanguage.DE, shortMonth = false)
        assertTrue("Expected German ordinal dot in '$de'", de.startsWith("1. "))
    }
}
