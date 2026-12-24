package com.ljcf.queuehub.data

import com.squareup.moshi.JsonClass
import java.util.UUID

const val MAX_TRIP_COUNTDOWNS = 4
const val CUSTOM_PARK_ID = "custom"
const val MAX_CUSTOM_PARK_NAME_LENGTH = 28

enum class CountdownDisplayStyle {
    DAYS_ONLY,
    MONTHS_AND_DAYS
}

enum class CountdownFontStyle {
    OUTFIT_EXTRABOLD,
    OUTFIT_REGULAR,
    OUTFIT_LIGHT,
    SERIF,
    MONOSPACE,
    CURSIVE
}

enum class CountdownTextColorMode {
    AUTO_SMART,
    CUSTOM
}

enum class CountdownFrameStyle {
    NONE,
    THIN,
    GOLD,
    DOUBLE,
    GLOW
}

enum class CountdownBackgroundType {
    SOLID,
    GRADIENT,
    PARK_IMAGE,
    CUSTOM_IMAGE
}

data class CountdownSolidPreset(
    val id: String,
    val labelKey: String,
    val colorHex: Long
)

data class CountdownGradientPreset(
    val id: String,
    val labelKey: String,
    val startColorHex: Long,
    val endColorHex: Long
)

data class CountdownTextColorOption(
    val id: String,
    val colorHex: Long
)

object TripCountdownPresets {
    const val DEFAULT_SOLID_ID = "night_navy"
    const val DEFAULT_GRADIENT_ID = "starry_night"

    val solidPresets: List<CountdownSolidPreset> = listOf(
        CountdownSolidPreset("night_navy", "COUNTDOWN_COLOR_NIGHT_NAVY", 0xFF131524L),
        CountdownSolidPreset("deep_indigo", "COUNTDOWN_COLOR_DEEP_INDIGO", 0xFF1E2240L),
        CountdownSolidPreset("royal_burgundy", "COUNTDOWN_COLOR_BURGUNDY", 0xFF5A182EL),
        CountdownSolidPreset("forest_emerald", "COUNTDOWN_COLOR_EMERALD", 0xFF133A3AL),
        CountdownSolidPreset("sunset_terracotta", "COUNTDOWN_COLOR_TERRACOTTA", 0xFF8C3A2BL),
        CountdownSolidPreset("amber_gold", "COUNTDOWN_COLOR_AMBER_GOLD", 0xFFD4A637L),
        CountdownSolidPreset("warm_cream", "COUNTDOWN_COLOR_WARM_CREAM", 0xFFF3EDE2L),
        CountdownSolidPreset("ice_sky", "COUNTDOWN_COLOR_ICE_SKY", 0xFFDCE8F8L)
    )

    val gradientPresets: List<CountdownGradientPreset> = listOf(
        CountdownGradientPreset("starry_night", "COUNTDOWN_GRAD_STARRY", 0xFF0E1226L, 0xFF282E5CL),
        CountdownGradientPreset("park_sunset", "COUNTDOWN_GRAD_SUNSET", 0xFF4A1942L, 0xFFC94B4BL),
        CountdownGradientPreset("royal_gold", "COUNTDOWN_GRAD_GOLD", 0xFF2B2212L, 0xFF8A6820L),
        CountdownGradientPreset("aurora_teal", "COUNTDOWN_GRAD_AURORA", 0xFF0F2027L, 0xFF2C5364L),
        CountdownGradientPreset("cosmic_purple", "COUNTDOWN_GRAD_GALAXY", 0xFF1F1135L, 0xFF512B81L),
        CountdownGradientPreset("warm_dawn", "COUNTDOWN_GRAD_DAWN", 0xFFF6D365L, 0xFFFDA085L),
        CountdownGradientPreset("pastel_cloud", "COUNTDOWN_GRAD_CLOUD", 0xFFE0EAFCL, 0xFFCFDEF3L)
    )

    val textColorOptions: List<CountdownTextColorOption> = listOf(
        CountdownTextColorOption("white", 0xFFFFFFFFL),
        CountdownTextColorOption("gold", 0xFFFFD54FL),
        CountdownTextColorOption("midnight", 0xFF131524L),
        CountdownTextColorOption("ivory", 0xFFFFF8E7L),
        CountdownTextColorOption("ice_blue", 0xFFA8D8FFL),
        CountdownTextColorOption("coral", 0xFFFF8A80L),
        CountdownTextColorOption("mint", 0xFF80CBC4L),
        CountdownTextColorOption("plum", 0xFF2E1236L)
    )

    fun findSolid(id: String): CountdownSolidPreset =
        solidPresets.find { it.id == id } ?: solidPresets.first()

    fun findGradient(id: String): CountdownGradientPreset =
        gradientPresets.find { it.id == id } ?: gradientPresets.first()
}

@JsonClass(generateAdapter = true)
data class TripCountdownEvent(
    val id: String = UUID.randomUUID().toString(),
    val parkId: String,
    val customParkName: String? = null,
    val targetDateIso: String,
    val displayStyle: CountdownDisplayStyle = CountdownDisplayStyle.DAYS_ONLY,
    val fontStyle: CountdownFontStyle = CountdownFontStyle.OUTFIT_EXTRABOLD,
    val textColorMode: CountdownTextColorMode = CountdownTextColorMode.AUTO_SMART,
    val customTextColorHex: Long? = null,
    val frameStyle: CountdownFrameStyle = CountdownFrameStyle.GOLD,
    val backgroundType: CountdownBackgroundType = CountdownBackgroundType.GRADIENT,
    val backgroundPresetId: String = TripCountdownPresets.DEFAULT_GRADIENT_ID,
    val customImageFileName: String? = null,
    val customImageSourceFileName: String? = null,
    val customImageZoom: Float = 1f,
    val customImageOffsetX: Float = 0f,
    val customImageOffsetY: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isCustomPark(): Boolean = parkId == CUSTOM_PARK_ID

    fun hasCustomImage(): Boolean = !customImageFileName.isNullOrBlank()

    fun resolveParkOrNull(): ThemePark? =
        if (isCustomPark()) null else ThemePark.entries.find { it.id == parkId }

    fun resolveDisplayName(customFallback: String): String =
        if (isCustomPark()) {
            customParkName?.trim()?.takeIf { it.isNotEmpty() } ?: customFallback
        } else {
            resolveParkOrNull()?.displayName ?: ThemePark.WARNER.displayName
        }

    fun todaySubtitleKey(): String =
        if (isCustomPark()) "COUNTDOWN_CUSTOM_TODAY_SUBTITLE" else "COUNTDOWN_ENJOY_DAY"
}

@JsonClass(generateAdapter = true)
data class TripCountdownListPayload(
    val events: List<TripCountdownEvent> = emptyList()
)
