package com.ljcf.queuehub.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class CountdownStatus {
    UPCOMING,
    TODAY,
    PAST
}

data class CountdownResult(
    val totalDays: Int,
    val months: Int,
    val remainingDays: Int,
    val status: CountdownStatus
)

object CountdownCalculator {
    private const val MILLIS_PER_DAY = 86_400_000L
    private val UTC_TZ: TimeZone = TimeZone.getTimeZone("UTC")

    fun todayIso(now: Calendar = Calendar.getInstance()): String {
        return formatIso(
            year = now.get(Calendar.YEAR),
            monthZeroBased = now.get(Calendar.MONTH),
            day = now.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun defaultFutureIso(daysAhead: Int = 30, now: Calendar = Calendar.getInstance()): String {
        val cal = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, daysAhead)
        }
        return formatIso(
            year = cal.get(Calendar.YEAR),
            monthZeroBased = cal.get(Calendar.MONTH),
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun calculate(
        targetDateIso: String,
        todayIso: String = todayIso()
    ): CountdownResult {
        val targetParts = parseIso(targetDateIso) ?: return CountdownResult(0, 0, 0, CountdownStatus.TODAY)
        val todayParts = parseIso(todayIso) ?: return CountdownResult(0, 0, 0, CountdownStatus.TODAY)

        val todayUtc = toUtcMidnightMillis(todayParts.first, todayParts.second, todayParts.third)
        val targetUtc = toUtcMidnightMillis(targetParts.first, targetParts.second, targetParts.third)
        val totalDays = ((targetUtc - todayUtc) / MILLIS_PER_DAY).toInt()

        if (totalDays == 0) {
            return CountdownResult(0, 0, 0, CountdownStatus.TODAY)
        }
        if (totalDays < 0) {
            return CountdownResult(totalDays, 0, 0, CountdownStatus.PAST)
        }

        // Cálculo exacto de meses calendario + días restantes sin deriva de fin de mes
        var months = 0
        var anchorUtc = todayUtc
        while (true) {
            val nextMonths = months + 1
            val candidateCal = Calendar.getInstance(UTC_TZ).apply {
                clear()
                set(todayParts.first, todayParts.second, todayParts.third, 0, 0, 0)
                add(Calendar.MONTH, nextMonths)
            }
            val candidateUtc = toUtcMidnightMillis(
                candidateCal.get(Calendar.YEAR),
                candidateCal.get(Calendar.MONTH),
                candidateCal.get(Calendar.DAY_OF_MONTH)
            )
            if (candidateUtc <= targetUtc) {
                months = nextMonths
                anchorUtc = candidateUtc
            } else {
                break
            }
        }

        val remainingDays = ((targetUtc - anchorUtc) / MILLIS_PER_DAY).toInt().coerceAtLeast(0)
        return CountdownResult(
            totalDays = totalDays,
            months = months,
            remainingDays = remainingDays,
            status = CountdownStatus.UPCOMING
        )
    }

    fun isoToUtcMidnightMillis(isoDate: String): Long? {
        val parts = parseIso(isoDate) ?: return null
        return toUtcMidnightMillis(parts.first, parts.second, parts.third)
    }

    fun utcMillisToIso(utcMillis: Long): String {
        val cal = Calendar.getInstance(UTC_TZ).apply {
            timeInMillis = utcMillis
        }
        return formatIso(
            year = cal.get(Calendar.YEAR),
            monthZeroBased = cal.get(Calendar.MONTH),
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatDisplayDate(isoDate: String, lang: AppLanguage, shortMonth: Boolean = true): String {
        val utcMillis = isoToUtcMidnightMillis(isoDate) ?: return isoDate
        val locale = Locale.forLanguageTag(lang.code)
        val pattern = if (shortMonth) {
            "d MMM yyyy"
        } else {
            when (lang) {
                AppLanguage.ES, AppLanguage.PT -> "d 'de' MMMM 'de' yyyy"
                AppLanguage.DE -> "d'.' MMMM yyyy"
                else -> "d MMMM yyyy"
            }
        }
        return try {
            val sdf = SimpleDateFormat(pattern, locale).apply {
                timeZone = UTC_TZ
            }
            sdf.format(utcMillis)
        } catch (_: Exception) {
            isoDate
        }
    }

    internal fun parseIso(isoDate: String): Triple<Int, Int, Int>? {
        val segments = isoDate.trim().split("-")
        if (segments.size != 3) return null
        val year = segments[0].toIntOrNull() ?: return null
        val month = segments[1].toIntOrNull() ?: return null
        val day = segments[2].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31) return null
        return Triple(year, month - 1, day)
    }

    private fun toUtcMidnightMillis(year: Int, monthZeroBased: Int, day: Int): Long {
        val cal = Calendar.getInstance(UTC_TZ).apply {
            clear()
            set(year, monthZeroBased, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun formatIso(year: Int, monthZeroBased: Int, day: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)
    }
}
