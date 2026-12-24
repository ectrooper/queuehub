package com.ljcf.queuehub.data

import androidx.annotation.DrawableRes
import com.ljcf.queuehub.R

/**
 * Devuelve el recurso drawable de cabecera utilizado en la tarjeta de estadísticas de cada parque.
 */
@DrawableRes
fun ThemePark.getStatsBannerRes(): Int = when (this) {
    ThemePark.WARNER -> R.drawable.img_pw_stats
    ThemePark.PORT_AVENTURA -> R.drawable.img_portaventura_stats
    ThemePark.FERRARI_LAND -> R.drawable.img_ferrariland_stats
    ThemePark.PAM -> R.drawable.img_pam_stats
    ThemePark.ISLA_MAGICA -> R.drawable.img_islamagica_stats
    ThemePark.EUROPA_PARK -> R.drawable.img_europapark_stats
    ThemePark.HANSA_PARK -> R.drawable.img_hansapark_stats
    ThemePark.HEIDE_PARK -> R.drawable.img_heidepark_stats
    ThemePark.MOVIE_PARK_GER -> R.drawable.img_movieparkger_stats
    ThemePark.PHANTASIALAND -> R.drawable.img_phantasialand_stats
    ThemePark.PLOPSA_DE -> R.drawable.img_plopsalandutch_stats
    ThemePark.BELLEWAERDE -> R.drawable.img_bellewaerde_stats
    ThemePark.BOBBEJAANLAND -> R.drawable.img_bobbejaaland_stats
    ThemePark.PLOPSA_BELGIUM -> R.drawable.img_plopsalandbelg_stats
    ThemePark.WALIBI_BELGIUM -> R.drawable.img_walibibelg_stats
    ThemePark.CANADA_WONDERLAND -> R.drawable.img_canadaswonder_stats
    ThemePark.DISNEYLAND_PARIS -> R.drawable.img_dlp_stats
    ThemePark.DISNEY_ADVENTURE_WORLD -> R.drawable.img_daw_stats
    ThemePark.PARC_ASTERIX -> R.drawable.img_parcasterix_stats
    ThemePark.WALIBI_RA -> R.drawable.img_walibira_stats
    ThemePark.GARDALAND -> R.drawable.img_gardaland_stats
    ThemePark.MIRABILANDIA -> R.drawable.img_mirabilandia_stats
    ThemePark.TOVERLAND -> R.drawable.img_toverland_stats
    ThemePark.EFTELING -> R.drawable.img_efteling_stats
    ThemePark.WALIBI_HOLLAND -> R.drawable.img_walibiholland_stats
    ThemePark.ENERGYLANDIA -> R.drawable.img_energylandia_stats
    ThemePark.LISEBERG -> R.drawable.img_liseberg_stats
    ThemePark.ALTON_TOWERS -> R.drawable.img_altontowers_stats
    ThemePark.BLACKPOOL -> R.drawable.img_blackpool_stats
    ThemePark.CHESSINGTON -> R.drawable.img_chessington_stats
    ThemePark.PAULTONS_PARK -> R.drawable.img_paulston_stats
    ThemePark.THORPE_PARK -> R.drawable.img_thorpe_stats
    ThemePark.BUSCH_GARDENS_TAMPA -> R.drawable.img_buschgt_stats
    ThemePark.DISNEY_CALIFORNIA_ADVENTURE -> R.drawable.img_dca_stats
    ThemePark.EPCOT -> R.drawable.img_epcot_stats
    ThemePark.DMK -> R.drawable.img_dmk_stats
    ThemePark.ANIMAL_KINGDOM -> R.drawable.img_dak_stats
    ThemePark.DHS -> R.drawable.img_dhs_stats
    ThemePark.DISNEYLAND_CALIFORNIA -> R.drawable.img_disneyland_stats
    ThemePark.DOLLYWOOD -> R.drawable.img_dollywood_stats
    ThemePark.UNIVERSAL_ISLANDS_ADVENTURE -> R.drawable.img_ioa_stats
    ThemePark.SEAWORLD_ORLANDO -> R.drawable.img_seaworldorl_stats
    ThemePark.SILVER_DOLLAR_CITY -> R.drawable.img_silverdollarcity_stats
    ThemePark.UNIVERSAL_EPIC_UNIVERSE -> R.drawable.img_epic_stats
    ThemePark.UNIVERSAL_STUDIOS_FLORIDA -> R.drawable.img_usf_stats
    ThemePark.UNIVERSAL_HOLLYWOOD -> R.drawable.img_ush_stats
}

/**
 * Agrupa y ordena los parques exactamente igual que en la tarjeta selectora de parques:
 * España primero manteniendo su orden original, seguido del resto de países alfabéticamente
 * (con sus parques ordenados alfabéticamente).
 */
fun groupAndSortParks(
    parks: List<ThemePark>,
    currentLang: AppLanguage
): Map<String, List<ThemePark>> {
    val spainTitle = TranslationProvider.translate("COUNTRY_SPAIN", currentLang)
    return parks.groupBy { TranslationProvider.translate(it.country, currentLang) }
        .toList()
        .sortedWith(compareBy { pair ->
            if (pair.first == spainTitle) "" else pair.first
        })
        .associate { pair ->
            val country = pair.first
            val parksInCountry = pair.second
            val sortedParks = if (country == spainTitle) {
                parksInCountry
            } else {
                parksInCountry.sortedBy { it.displayName }
            }
            country to sortedParks
        }
}
