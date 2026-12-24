package com.ljcf.queuehub.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeParksShowsMappingTest {

    @Test
    fun punctualShow_keepsStartTimesAndSetsDurationMinutes() {
        val response = ThemeParksWikiResponse(
            id = "park-1",
            name = "Europa-Park",
            entityType = "PARK",
            liveData = listOf(
                ThemeParksLiveData(
                    id = "show-1",
                    name = "Surpr'Ice",
                    entityType = "SHOW",
                    status = "OPERATING",
                    showtimes = listOf(
                        ThemeParkShowtime(
                            type = "Performance Time",
                            startTime = "2026-12-12T12:15:00+01:00",
                            endTime = "2026-12-12T12:45:00+01:00"
                        ),
                        ThemeParkShowtime(
                            type = "Performance Time",
                            startTime = "2026-12-12T15:00:00+01:00",
                            endTime = "2026-12-12T15:30:00+01:00"
                        )
                    )
                )
            )
        )

        val shows = response.toShowsList()
        assertEquals(1, shows.size)
        assertEquals(listOf("12:15", "15:00"), shows[0].showtimes)
        assertEquals(30, shows[0].durationMinutes)
        assertNull(shows[0].durationText)
    }

    @Test
    fun continuousShowOver45Min_savesFullRangeAndClearsDurationMinutes() {
        val response = ThemeParksWikiResponse(
            id = "park-2",
            name = "Efteling",
            entityType = "PARK",
            liveData = listOf(
                ThemeParksLiveData(
                    id = "show-2",
                    name = "Raveleijn Experience",
                    entityType = "SHOW",
                    status = "OPERATING",
                    showtimes = listOf(
                        ThemeParkShowtime(
                            type = "Performance Time",
                            startTime = "2026-12-12T09:00:00+01:00",
                            endTime = "2026-12-12T11:45:00+01:00"
                        ),
                        ThemeParkShowtime(
                            type = "Performance Time",
                            startTime = "2026-12-12T13:35:00+01:00",
                            endTime = "2026-12-12T14:30:00+01:00"
                        )
                    )
                )
            )
        )

        val shows = response.toShowsList()
        assertEquals(1, shows.size)
        assertEquals(listOf("09:00 - 11:45", "13:35 - 14:30"), shows[0].showtimes)
        assertNull(shows[0].durationMinutes)
    }

    @Test
    fun operatingTypeShowtime_alwaysSavesFullRange() {
        val response = ThemeParksWikiResponse(
            id = "park-3",
            name = "EPCOT",
            entityType = "PARK",
            liveData = listOf(
                ThemeParksLiveData(
                    id = "show-3",
                    name = "Meet Anna and Elsa",
                    entityType = "SHOW",
                    status = "OPERATING",
                    showtimes = listOf(
                        ThemeParkShowtime(
                            type = "Operating",
                            startTime = "2026-12-12T09:15:00-05:00",
                            endTime = "2026-12-12T18:30:00-05:00"
                        )
                    )
                )
            )
        )

        val shows = response.toShowsList()
        assertEquals(1, shows.size)
        assertEquals(listOf("09:15 - 18:30"), shows[0].showtimes)
        assertNull(shows[0].durationMinutes)
    }

    @Test
    fun equalOrMissingEndTime_keepsStartTimeWithoutDuration() {
        val response = ThemeParksWikiResponse(
            id = "park-4",
            name = "Universal Studios Florida",
            entityType = "PARK",
            liveData = listOf(
                ThemeParksLiveData(
                    id = "show-4",
                    name = "Bourne Stuntacular",
                    entityType = "SHOW",
                    status = "OPERATING",
                    showtimes = listOf(
                        ThemeParkShowtime(
                            type = "Performance Time",
                            startTime = "2026-12-12T11:30:00-05:00",
                            endTime = "2026-12-12T11:30:00-05:00"
                        ),
                        ThemeParkShowtime(
                            type = "Performance Time",
                            startTime = "2026-12-12T14:00:00-05:00",
                            endTime = null
                        )
                    )
                )
            )
        )

        val shows = response.toShowsList()
        assertEquals(1, shows.size)
        assertEquals(listOf("11:30", "14:00"), shows[0].showtimes)
        assertNull(shows[0].durationMinutes)
    }

    @Test
    fun overnightContinuousShow_handlesMidnightWraparound() {
        val response = ThemeParksWikiResponse(
            id = "park-5",
            name = "Night Park",
            entityType = "PARK",
            liveData = listOf(
                ThemeParksLiveData(
                    id = "show-5",
                    name = "Midnight Passage",
                    entityType = "SHOW",
                    status = "OPERATING",
                    showtimes = listOf(
                        ThemeParkShowtime(
                            type = "Performance Time",
                            startTime = "2026-12-12T23:30:00+01:00",
                            endTime = "2026-12-13T00:30:00+01:00"
                        )
                    )
                )
            )
        )

        val shows = response.toShowsList()
        assertEquals(1, shows.size)
        assertEquals(listOf("23:30 - 00:30"), shows[0].showtimes)
        assertNull(shows[0].durationMinutes)
    }

    @Test
    fun showsDurationTranslation_formatsSingleAndRangeForAllLanguages() {
        for (lang in AppLanguage.entries) {
            val template = TranslationProvider.translate("SHOWS_DURATION", lang)
            val single = String.format(template, "16")
            val range = String.format(template, "20-30")
            assertTrue("Missing 16 for $lang: $single", single.contains("16"))
            assertTrue("Missing 20-30 for $lang: $range", range.contains("20-30"))
        }
    }
}
