package com.ljcf.queuehub.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class ShowsDialogTimeParsingTest {

    @Test
    fun continuousRange_staysActiveUntilEndTime() {
        val timeRange = "15:45 - 19:15"
        assertEquals("15:45", parseShowtimeStart(timeRange))
        assertEquals("19:15", parseShowtimeEnd(timeRange))

        assertFalse(hasShowtimePassed(timeRange, "2026-12-12", "2026-12-12", "15:00"))
        assertFalse(hasShowtimePassed(timeRange, "2026-12-12", "2026-12-12", "16:30"))
        assertFalse(hasShowtimePassed(timeRange, "2026-12-12", "2026-12-12", "19:15"))
        assertTrue(hasShowtimePassed(timeRange, "2026-12-12", "2026-12-12", "19:16"))
    }

    @Test
    fun legacySpaceSeparatedRange_extractsEndAndNormalizesDisplay() {
        val legacyRange = "14:30 18:00"
        assertEquals("14:30", parseShowtimeStart(legacyRange))
        assertEquals("18:00", parseShowtimeEnd(legacyRange))
        assertEquals("14:30 - 18:00", normalizeShowtimeDisplay(legacyRange))

        assertFalse(hasShowtimePassed(legacyRange, "2026-12-12", "2026-12-12", "16:00"))
        assertTrue(hasShowtimePassed(legacyRange, "2026-12-12", "2026-12-12", "18:01"))
    }

    @Test
    fun rangeWithSuffix_extractsEndAndPreservesSuffixOnTimezoneConversion() {
        val rangeWithText = "13:00 - 19:00 cada 30 min"
        assertEquals("13:00", parseShowtimeStart(rangeWithText))
        assertEquals("19:00", parseShowtimeEnd(rangeWithText))

        assertFalse(hasShowtimePassed(rangeWithText, "2026-12-12", "2026-12-12", "18:45"))
        assertFalse(hasShowtimePassed(rangeWithText, "2026-12-12", "2026-12-12", "19:00"))
        assertTrue(hasShowtimePassed(rangeWithText, "2026-12-12", "2026-12-12", "19:01"))

        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Atlantic/Canary"))
            val converted = convertShowtimeToDevice(rangeWithText, "2026-12-12", "Europe/Madrid")
            assertEquals("12:00 - 18:00 cada 30 min", converted)
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun punctualShowtime_passesAfterStartTime() {
        assertEquals("13:30", parseShowtimeStart("13:30"))
        assertEquals("13:30", parseShowtimeEnd("13:30"))
        assertFalse(hasShowtimePassed("13:30", "2026-12-12", "2026-12-12", "13:30"))
        assertTrue(hasShowtimePassed("13:30", "2026-12-12", "2026-12-12", "13:31"))
    }

    @Test
    fun overnightRange_doesNotMarkPassedBeforeMidnight() {
        assertFalse(hasShowtimePassed("23:30 - 00:30", "2026-12-12", "2026-12-12", "23:45"))
    }

    @Test
    fun nextUpcomingShowtime_handlesMixedAndFutureDates() {
        val times = listOf("12:30 - 14:15", "16:00 - 18:00")
        assertEquals("12:30", getNextUpcomingShowtime(times, "2026-12-12", "2026-12-12", "13:30"))
        assertEquals("16:00", getNextUpcomingShowtime(times, "2026-12-12", "2026-12-12", "14:20"))
        assertNull(getNextUpcomingShowtime(times, "2026-12-12", "2026-12-12", "18:05"))
        assertEquals("12:30", getNextUpcomingShowtime(times, "2026-12-13", "2026-12-12", "20:00"))
    }
}
