package com.ljcf.queuehub.data

data class ParkMetadata(
    val park: ThemePark,
    val flagEmoji: String,
    val city: String,
    val openingYear: Int,
    val totalAttractionsCount: Int,
    val totalZonesCount: Int,
    val coastersCount: Int = 0,
    val waterRidesCount: Int = 0,
    val familyRidesCount: Int = 0,
    val zonesList: List<String> = emptyList(),
    val surfaceAreaHectares: Int? = null,
    val operatorOwner: String? = null,
    val googleRating: Float? = null,
    val userRatingsTotal: Int? = null
)

object ParkMetadataProvider {
    private val metadataMap: Map<ThemePark, ParkMetadata> = mapOf(
        ThemePark.WARNER to ParkMetadata(
            park = ThemePark.WARNER,
            flagEmoji = "🇪🇸",
            city = "San Martín de la Vega, Madrid",
            openingYear = 2002,
            totalAttractionsCount = 35,
            totalZonesCount = 5,
            coastersCount = 7,
            waterRidesCount = 4,
            familyRidesCount = 24,
            zonesList = listOf(
                "Hollywood Boulevard",
                "Movie World Studios",
                "DC Super Heroes World",
                "Cartoon Village",
                "Old West Territory"
            ),
            surfaceAreaHectares = 70,
            operatorOwner = "Parques Reunidos",
            googleRating = 4.2f,
            userRatingsTotal = 92450
        ),
        ThemePark.PORT_AVENTURA to ParkMetadata(
            park = ThemePark.PORT_AVENTURA,
            flagEmoji = "🇪🇸",
            city = "Vila-seca, Tarragona",
            openingYear = 1995,
            totalAttractionsCount = 41,
            totalZonesCount = 6,
            coastersCount = 9,
            waterRidesCount = 3,
            zonesList = listOf("Mediterrània", "Polynesia", "China", "México", "Far West", "SésamoAventura"),
            surfaceAreaHectares = 119,
            operatorOwner = "Investindustrial",
            googleRating = 4.4f,
            userRatingsTotal = 115000
        ),
        ThemePark.FERRARI_LAND to ParkMetadata(
            park = ThemePark.FERRARI_LAND,
            flagEmoji = "🇪🇸",
            city = "Vila-seca, Tarragona",
            openingYear = 2017,
            totalAttractionsCount = 16,
            totalZonesCount = 1,
            coastersCount = 2,
            surfaceAreaHectares = 7,
            operatorOwner = "Investindustrial",
            googleRating = 4.3f,
            userRatingsTotal = 28000
        ),
        ThemePark.PAM to ParkMetadata(
            park = ThemePark.PAM,
            flagEmoji = "🇪🇸",
            city = "Casa de Campo, Madrid",
            openingYear = 1969,
            totalAttractionsCount = 36,
            totalZonesCount = 4,
            coastersCount = 6,
            waterRidesCount = 3,
            zonesList = listOf("Tranquilidad", "Maquinismo", "Naturaleza", "Nickelodeon Land"),
            surfaceAreaHectares = 20,
            operatorOwner = "Parques Reunidos",
            googleRating = 4.1f,
            userRatingsTotal = 42000
        ),
        ThemePark.ISLA_MAGICA to ParkMetadata(
            park = ThemePark.ISLA_MAGICA,
            flagEmoji = "🇪🇸",
            city = "Sevilla",
            openingYear = 1997,
            totalAttractionsCount = 26,
            totalZonesCount = 6,
            coastersCount = 2,
            waterRidesCount = 4,
            surfaceAreaHectares = 40,
            operatorOwner = "Loopings Group",
            googleRating = 4.3f,
            userRatingsTotal = 38000
        ),
        ThemePark.DISNEYLAND_PARIS to ParkMetadata(
            park = ThemePark.DISNEYLAND_PARIS,
            flagEmoji = "🇫🇷",
            city = "Marne-la-Vallée, París",
            openingYear = 1992,
            totalAttractionsCount = 42,
            totalZonesCount = 5,
            coastersCount = 4,
            zonesList = listOf("Main Street, U.S.A.", "Adventureland", "Frontierland", "Fantasyland", "Discoveryland"),
            surfaceAreaHectares = 51,
            operatorOwner = "The Walt Disney Company",
            googleRating = 4.5f,
            userRatingsTotal = 210000
        ),
        ThemePark.DISNEY_ADVENTURE_WORLD to ParkMetadata(
            park = ThemePark.DISNEY_ADVENTURE_WORLD,
            flagEmoji = "🇫🇷",
            city = "Marne-la-Vallée, París",
            openingYear = 2002,
            totalAttractionsCount = 19,
            totalZonesCount = 4,
            coastersCount = 2,
            surfaceAreaHectares = 25,
            operatorOwner = "The Walt Disney Company",
            googleRating = 4.3f,
            userRatingsTotal = 82000
        ),
        ThemePark.PARC_ASTERIX to ParkMetadata(
            park = ThemePark.PARC_ASTERIX,
            flagEmoji = "🇫🇷",
            city = "Plailly, París",
            openingYear = 1989,
            totalAttractionsCount = 50,
            totalZonesCount = 6,
            coastersCount = 8,
            surfaceAreaHectares = 34,
            operatorOwner = "Compagnie des Alpes",
            googleRating = 4.5f,
            userRatingsTotal = 78000
        ),
        ThemePark.WALIBI_RA to ParkMetadata(
            park = ThemePark.WALIBI_RA,
            flagEmoji = "🇫🇷",
            city = "Les Avenières, Lyon",
            openingYear = 1979,
            totalAttractionsCount = 33,
            totalZonesCount = 3,
            coastersCount = 5,
            surfaceAreaHectares = 35,
            operatorOwner = "Compagnie des Alpes",
            googleRating = 4.4f,
            userRatingsTotal = 22000
        ),
        ThemePark.EFTELING to ParkMetadata(
            park = ThemePark.EFTELING,
            flagEmoji = "🇳🇱",
            city = "Kaatsheuvel",
            openingYear = 1952,
            totalAttractionsCount = 35,
            totalZonesCount = 5,
            coastersCount = 6,
            zonesList = listOf("Marerijk", "Anderrijk", "Ruigrijk", "Reizenrijk", "Fantasierijk"),
            surfaceAreaHectares = 72,
            operatorOwner = "Stichting Efteling",
            googleRating = 4.6f,
            userRatingsTotal = 85000
        ),
        ThemePark.WALIBI_HOLLAND to ParkMetadata(
            park = ThemePark.WALIBI_HOLLAND,
            flagEmoji = "🇳🇱",
            city = "Biddinghuizen",
            openingYear = 1971,
            totalAttractionsCount = 38,
            totalZonesCount = 8,
            coastersCount = 8,
            surfaceAreaHectares = 40,
            operatorOwner = "Compagnie des Alpes",
            googleRating = 4.4f,
            userRatingsTotal = 31000
        ),
        ThemePark.TOVERLAND to ParkMetadata(
            park = ThemePark.TOVERLAND,
            flagEmoji = "🇳🇱",
            city = "Sevenum",
            openingYear = 2001,
            totalAttractionsCount = 36,
            totalZonesCount = 6,
            coastersCount = 5,
            surfaceAreaHectares = 25,
            operatorOwner = "Familia Gelissen",
            googleRating = 4.6f,
            userRatingsTotal = 29000
        ),
        ThemePark.PHANTASIALAND to ParkMetadata(
            park = ThemePark.PHANTASIALAND,
            flagEmoji = "🇩🇪",
            city = "Brühl, Colonia",
            openingYear = 1967,
            totalAttractionsCount = 38,
            totalZonesCount = 6,
            coastersCount = 7,
            zonesList = listOf("Berlin", "Mexico", "China Town", "Deep in Africa", "Fantasy", "Rookburgh"),
            surfaceAreaHectares = 28,
            operatorOwner = "Familie Löffelhardt",
            googleRating = 4.7f,
            userRatingsTotal = 95000
        ),
        ThemePark.EUROPA_PARK to ParkMetadata(
            park = ThemePark.EUROPA_PARK,
            flagEmoji = "🇩🇪",
            city = "Rust, Baden-Wurtemberg",
            openingYear = 1975,
            totalAttractionsCount = 100,
            totalZonesCount = 18,
            coastersCount = 14,
            surfaceAreaHectares = 95,
            operatorOwner = "Familie Mack",
            googleRating = 4.8f,
            userRatingsTotal = 145000
        ),
        ThemePark.MOVIE_PARK_GER to ParkMetadata(
            park = ThemePark.MOVIE_PARK_GER,
            flagEmoji = "🇩🇪",
            city = "Bottrop, Renania",
            openingYear = 1996,
            totalAttractionsCount = 40,
            totalZonesCount = 7,
            coastersCount = 6,
            surfaceAreaHectares = 45,
            operatorOwner = "Parques Reunidos",
            googleRating = 4.1f,
            userRatingsTotal = 41000
        ),
        ThemePark.HEIDE_PARK to ParkMetadata(
            park = ThemePark.HEIDE_PARK,
            flagEmoji = "🇩🇪",
            city = "Soltau, Baja Sajonia",
            openingYear = 1978,
            totalAttractionsCount = 40,
            totalZonesCount = 5,
            coastersCount = 9,
            surfaceAreaHectares = 85,
            operatorOwner = "Merlin Entertainments",
            googleRating = 4.4f,
            userRatingsTotal = 48000
        ),
        ThemePark.HANSA_PARK to ParkMetadata(
            park = ThemePark.HANSA_PARK,
            flagEmoji = "🇩🇪",
            city = "Sierksdorf",
            openingYear = 1977,
            totalAttractionsCount = 42,
            totalZonesCount = 12,
            coastersCount = 7,
            surfaceAreaHectares = 46,
            operatorOwner = "Familie Leicht",
            googleRating = 4.6f,
            userRatingsTotal = 33000
        ),
        ThemePark.PLOPSA_DE to ParkMetadata(
            park = ThemePark.PLOPSA_DE,
            flagEmoji = "🇩🇪",
            city = "Haßloch",
            openingYear = 1971,
            totalAttractionsCount = 28,
            totalZonesCount = 4,
            coastersCount = 3,
            surfaceAreaHectares = 40,
            operatorOwner = "Plopsa / Studio 100",
            googleRating = 4.2f,
            userRatingsTotal = 19000
        ),
        ThemePark.WALIBI_BELGIUM to ParkMetadata(
            park = ThemePark.WALIBI_BELGIUM,
            flagEmoji = "🇧🇪",
            city = "Wavre, Brabante",
            openingYear = 1975,
            totalAttractionsCount = 42,
            totalZonesCount = 6,
            coastersCount = 9,
            surfaceAreaHectares = 45,
            operatorOwner = "Compagnie des Alpes",
            googleRating = 4.4f,
            userRatingsTotal = 42000
        ),
        ThemePark.PLOPSA_BELGIUM to ParkMetadata(
            park = ThemePark.PLOPSA_BELGIUM,
            flagEmoji = "🇧🇪",
            city = "De Panne",
            openingYear = 1935,
            totalAttractionsCount = 50,
            totalZonesCount = 8,
            coastersCount = 6,
            surfaceAreaHectares = 30,
            operatorOwner = "Plopsa / Studio 100",
            googleRating = 4.4f,
            userRatingsTotal = 38000
        ),
        ThemePark.BOBBEJAANLAND to ParkMetadata(
            park = ThemePark.BOBBEJAANLAND,
            flagEmoji = "🇧🇪",
            city = "Kasterlee",
            openingYear = 1961,
            totalAttractionsCount = 43,
            totalZonesCount = 7,
            coastersCount = 7,
            surfaceAreaHectares = 30,
            operatorOwner = "Parques Reunidos",
            googleRating = 4.3f,
            userRatingsTotal = 27000
        ),
        ThemePark.BELLEWAERDE to ParkMetadata(
            park = ThemePark.BELLEWAERDE,
            flagEmoji = "🇧🇪",
            city = "Ieper, Flandes",
            openingYear = 1954,
            totalAttractionsCount = 36,
            totalZonesCount = 6,
            coastersCount = 5,
            surfaceAreaHectares = 54,
            operatorOwner = "Compagnie des Alpes",
            googleRating = 4.3f,
            userRatingsTotal = 21000
        ),
        ThemePark.GARDALAND to ParkMetadata(
            park = ThemePark.GARDALAND,
            flagEmoji = "🇮🇹",
            city = "Castelnuovo del Garda",
            openingYear = 1975,
            totalAttractionsCount = 40,
            totalZonesCount = 8,
            coastersCount = 8,
            surfaceAreaHectares = 40,
            operatorOwner = "Merlin Entertainments",
            googleRating = 4.4f,
            userRatingsTotal = 98000
        ),
        ThemePark.MIRABILANDIA to ParkMetadata(
            park = ThemePark.MIRABILANDIA,
            flagEmoji = "🇮🇹",
            city = "Ravenna, Emilia-Romaña",
            openingYear = 1992,
            totalAttractionsCount = 45,
            totalZonesCount = 6,
            coastersCount = 8,
            surfaceAreaHectares = 55,
            operatorOwner = "Parques Reunidos",
            googleRating = 4.4f,
            userRatingsTotal = 52000
        ),
        ThemePark.ALTON_TOWERS to ParkMetadata(
            park = ThemePark.ALTON_TOWERS,
            flagEmoji = "🇬🇧",
            city = "Staffordshire",
            openingYear = 1980,
            totalAttractionsCount = 40,
            totalZonesCount = 10,
            coastersCount = 10,
            surfaceAreaHectares = 220,
            operatorOwner = "Merlin Entertainments",
            googleRating = 4.5f,
            userRatingsTotal = 68000
        ),
        ThemePark.THORPE_PARK to ParkMetadata(
            park = ThemePark.THORPE_PARK,
            flagEmoji = "🇬🇧",
            city = "Chertsey, Surrey",
            openingYear = 1979,
            totalAttractionsCount = 30,
            totalZonesCount = 7,
            coastersCount = 8,
            surfaceAreaHectares = 20,
            operatorOwner = "Merlin Entertainments",
            googleRating = 4.4f,
            userRatingsTotal = 54000
        ),
        ThemePark.CHESSINGTON to ParkMetadata(
            park = ThemePark.CHESSINGTON,
            flagEmoji = "🇬🇧",
            city = "Chessington, Londres",
            openingYear = 1987,
            totalAttractionsCount = 40,
            totalZonesCount = 10,
            coastersCount = 5,
            surfaceAreaHectares = 52,
            operatorOwner = "Merlin Entertainments",
            googleRating = 4.3f,
            userRatingsTotal = 36000
        ),
        ThemePark.PAULTONS_PARK to ParkMetadata(
            park = ThemePark.PAULTONS_PARK,
            flagEmoji = "🇬🇧",
            city = "Romsey, Hampshire",
            openingYear = 1983,
            totalAttractionsCount = 70,
            totalZonesCount = 5,
            coastersCount = 5,
            surfaceAreaHectares = 57,
            operatorOwner = "Familia Mancey",
            googleRating = 4.8f,
            userRatingsTotal = 41000
        ),
        ThemePark.BLACKPOOL to ParkMetadata(
            park = ThemePark.BLACKPOOL,
            flagEmoji = "🇬🇧",
            city = "Blackpool, Lancashire",
            openingYear = 1896,
            totalAttractionsCount = 38,
            totalZonesCount = 4,
            coastersCount = 10,
            surfaceAreaHectares = 17,
            operatorOwner = "Familia Thompson",
            googleRating = 4.3f,
            userRatingsTotal = 47000
        ),
        ThemePark.ENERGYLANDIA to ParkMetadata(
            park = ThemePark.ENERGYLANDIA,
            flagEmoji = "🇵🇱",
            city = "Zator, Pequeña Polonia",
            openingYear = 2014,
            totalAttractionsCount = 120,
            totalZonesCount = 6,
            coastersCount = 19,
            surfaceAreaHectares = 70,
            operatorOwner = "Familia Goczał",
            googleRating = 4.8f,
            userRatingsTotal = 165000
        ),
        ThemePark.LISEBERG to ParkMetadata(
            park = ThemePark.LISEBERG,
            flagEmoji = "🇸🇪",
            city = "Gotemburgo",
            openingYear = 1923,
            totalAttractionsCount = 41,
            totalZonesCount = 5,
            coastersCount = 7,
            surfaceAreaHectares = 18,
            operatorOwner = "Liseberg AB",
            googleRating = 4.6f,
            userRatingsTotal = 52000
        ),
        ThemePark.UNIVERSAL_HOLLYWOOD to ParkMetadata(
            park = ThemePark.UNIVERSAL_HOLLYWOOD,
            flagEmoji = "🇺🇸",
            city = "Los Ángeles, California",
            openingYear = 1964,
            totalAttractionsCount = 18,
            totalZonesCount = 4,
            coastersCount = 2,
            surfaceAreaHectares = 170,
            operatorOwner = "NBCUniversal",
            googleRating = 4.6f,
            userRatingsTotal = 125000
        ),
        ThemePark.UNIVERSAL_STUDIOS_FLORIDA to ParkMetadata(
            park = ThemePark.UNIVERSAL_STUDIOS_FLORIDA,
            flagEmoji = "🇺🇸",
            city = "Orlando, Florida",
            openingYear = 1990,
            totalAttractionsCount = 25,
            totalZonesCount = 8,
            coastersCount = 3,
            surfaceAreaHectares = 175,
            operatorOwner = "NBCUniversal",
            googleRating = 4.7f,
            userRatingsTotal = 142000
        ),
        ThemePark.UNIVERSAL_ISLANDS_ADVENTURE to ParkMetadata(
            park = ThemePark.UNIVERSAL_ISLANDS_ADVENTURE,
            flagEmoji = "🇺🇸",
            city = "Orlando, Florida",
            openingYear = 1999,
            totalAttractionsCount = 20,
            totalZonesCount = 8,
            coastersCount = 5,
            surfaceAreaHectares = 110,
            operatorOwner = "NBCUniversal",
            googleRating = 4.8f,
            userRatingsTotal = 158000
        ),
        ThemePark.UNIVERSAL_EPIC_UNIVERSE to ParkMetadata(
            park = ThemePark.UNIVERSAL_EPIC_UNIVERSE,
            flagEmoji = "🇺🇸",
            city = "Orlando, Florida",
            openingYear = 2025,
            totalAttractionsCount = 22,
            totalZonesCount = 5,
            coastersCount = 4,
            surfaceAreaHectares = 300,
            operatorOwner = "NBCUniversal",
            googleRating = 4.9f,
            userRatingsTotal = 15000
        ),
        ThemePark.DISNEYLAND_CALIFORNIA to ParkMetadata(
            park = ThemePark.DISNEYLAND_CALIFORNIA,
            flagEmoji = "🇺🇸",
            city = "Anaheim, California",
            openingYear = 1955,
            totalAttractionsCount = 53,
            totalZonesCount = 9,
            coastersCount = 2,
            surfaceAreaHectares = 34,
            operatorOwner = "The Walt Disney Company",
            googleRating = 4.7f,
            userRatingsTotal = 185000
        ),
        ThemePark.DISNEY_CALIFORNIA_ADVENTURE to ParkMetadata(
            park = ThemePark.DISNEY_CALIFORNIA_ADVENTURE,
            flagEmoji = "🇺🇸",
            city = "Anaheim, California",
            openingYear = 2001,
            totalAttractionsCount = 38,
            totalZonesCount = 8,
            coastersCount = 2,
            surfaceAreaHectares = 29,
            operatorOwner = "The Walt Disney Company",
            googleRating = 4.7f,
            userRatingsTotal = 112000
        ),
        ThemePark.DMK to ParkMetadata(
            park = ThemePark.DMK,
            flagEmoji = "🇺🇸",
            city = "Orlando, Florida",
            openingYear = 1971,
            totalAttractionsCount = 45,
            totalZonesCount = 6,
            coastersCount = 4,
            surfaceAreaHectares = 43,
            operatorOwner = "The Walt Disney Company",
            googleRating = 4.7f,
            userRatingsTotal = 230000
        ),
        ThemePark.EPCOT to ParkMetadata(
            park = ThemePark.EPCOT,
            flagEmoji = "🇺🇸",
            city = "Orlando, Florida",
            openingYear = 1982,
            totalAttractionsCount = 30,
            totalZonesCount = 4,
            coastersCount = 1,
            surfaceAreaHectares = 120,
            operatorOwner = "The Walt Disney Company",
            googleRating = 4.7f,
            userRatingsTotal = 148000
        ),
        ThemePark.DHS to ParkMetadata(
            park = ThemePark.DHS,
            flagEmoji = "🇺🇸",
            city = "Orlando, Florida",
            openingYear = 1989,
            totalAttractionsCount = 20,
            totalZonesCount = 6,
            coastersCount = 2,
            surfaceAreaHectares = 54,
            operatorOwner = "The Walt Disney Company",
            googleRating = 4.7f,
            userRatingsTotal = 135000
        ),
        ThemePark.ANIMAL_KINGDOM to ParkMetadata(
            park = ThemePark.ANIMAL_KINGDOM,
            flagEmoji = "🇺🇸",
            city = "Orlando, Florida",
            openingYear = 1998,
            totalAttractionsCount = 22,
            totalZonesCount = 6,
            coastersCount = 1,
            surfaceAreaHectares = 200,
            operatorOwner = "The Walt Disney Company",
            googleRating = 4.7f,
            userRatingsTotal = 128000
        ),
        ThemePark.SEAWORLD_ORLANDO to ParkMetadata(
            park = ThemePark.SEAWORLD_ORLANDO,
            flagEmoji = "🇺🇸",
            city = "Orlando, Florida",
            openingYear = 1973,
            totalAttractionsCount = 28,
            totalZonesCount = 5,
            coastersCount = 7,
            surfaceAreaHectares = 81,
            operatorOwner = "United Parks & Resorts",
            googleRating = 4.5f,
            userRatingsTotal = 84000
        ),
        ThemePark.BUSCH_GARDENS_TAMPA to ParkMetadata(
            park = ThemePark.BUSCH_GARDENS_TAMPA,
            flagEmoji = "🇺🇸",
            city = "Tampa, Florida",
            openingYear = 1959,
            totalAttractionsCount = 35,
            totalZonesCount = 9,
            coastersCount = 10,
            surfaceAreaHectares = 136,
            operatorOwner = "United Parks & Resorts",
            googleRating = 4.6f,
            userRatingsTotal = 72000
        ),
        ThemePark.SILVER_DOLLAR_CITY to ParkMetadata(
            park = ThemePark.SILVER_DOLLAR_CITY,
            flagEmoji = "🇺🇸",
            city = "Branson, Missouri",
            openingYear = 1960,
            totalAttractionsCount = 40,
            totalZonesCount = 10,
            coastersCount = 8,
            surfaceAreaHectares = 40,
            operatorOwner = "Herschend Family Entertainment",
            googleRating = 4.8f,
            userRatingsTotal = 38000
        ),
        ThemePark.DOLLYWOOD to ParkMetadata(
            park = ThemePark.DOLLYWOOD,
            flagEmoji = "🇺🇸",
            city = "Pigeon Forge, Tennessee",
            openingYear = 1986,
            totalAttractionsCount = 50,
            totalZonesCount = 11,
            coastersCount = 10,
            surfaceAreaHectares = 65,
            operatorOwner = "Herschend / Dolly Parton",
            googleRating = 4.8f,
            userRatingsTotal = 62000
        ),
        ThemePark.CANADA_WONDERLAND to ParkMetadata(
            park = ThemePark.CANADA_WONDERLAND,
            flagEmoji = "🇨🇦",
            city = "Vaughan, Ontario",
            openingYear = 1981,
            totalAttractionsCount = 70,
            totalZonesCount = 8,
            coastersCount = 18,
            surfaceAreaHectares = 134,
            operatorOwner = "Six Flags Entertainment",
            googleRating = 4.5f,
            userRatingsTotal = 58000
        )
    )

    private val ratingsCache = mutableMapOf<ThemePark, Pair<Float, Int>>()

    fun updateRating(park: ThemePark, rating: Float, userRatingsTotal: Int) {
        ratingsCache[park] = rating to userRatingsTotal
    }

    fun getMetadata(park: ThemePark): ParkMetadata {
        val base = metadataMap[park] ?: ParkMetadata(
            park = park,
            flagEmoji = getCountryFlag(park.country),
            city = park.displayName,
            openingYear = 2000,
            totalAttractionsCount = 30,
            totalZonesCount = 4
        )
        val cachedRating = ratingsCache[park]
        return if (cachedRating != null) {
            base.copy(googleRating = cachedRating.first, userRatingsTotal = cachedRating.second)
        } else {
            base
        }
    }

    fun getCountryFlag(countryKey: String): String {
        return when (countryKey) {
            "COUNTRY_SPAIN" -> "🇪🇸"
            "COUNTRY_FRANCE" -> "🇫🇷"
            "COUNTRY_NETHERLANDS" -> "🇳🇱"
            "COUNTRY_GERMANY" -> "🇩🇪"
            "COUNTRY_BELGIUM" -> "🇧🇪"
            "COUNTRY_ITALY" -> "🇮🇹"
            "COUNTRY_UK" -> "🇬🇧"
            "COUNTRY_SWEDEN" -> "🇸🇪"
            "COUNTRY_POLAND" -> "🇵🇱"
            "COUNTRY_USA" -> "🇺🇸"
            "COUNTRY_CANADA" -> "🇨🇦"
            else -> "🌍"
        }
    }
}
