package com.ljcf.queuehub.wear.data

object WearRideFilterHelper {

    data class RideSpecs(
        val zone: String,
        val minAcc: Int = 0,    // Mínimo acompañado (cm)
        val minSolo: Int = 0,   // Mínimo solo (cm)
        val max: Int? = null,   // Máximo (cm)
        val isWater: Boolean = false,
    )

    fun getSpecs(parkId: String, rideName: String): RideSpecs? {
        val upper = rideName.uppercase()
        return when (parkId) {
            "warner" -> when {
                // DC SUPER HEROES WORLD
                upper.contains("GOTHAM CITY ESCAPE") || upper.contains("GOTHAM CITY SCAPE") || (upper.contains("BATMAN") && upper.contains("GOTHAM")) -> RideSpecs("DC Super Heroes World", 140, 140, 196)
                upper.contains("SUPERMAN") -> RideSpecs("DC Super Heroes World", 132, 132)
                upper.contains("ARKHAM") -> RideSpecs("DC Super Heroes World", 132, 132)
                upper.contains("ENIGMA") && !upper.contains("ENIGMATIX") -> RideSpecs("DC Super Heroes World", 132, 132, 195)
                upper.contains("LEX LUTHOR") -> RideSpecs("DC Super Heroes World", 140, 140, 195)
                upper.contains("JOKER") && upper.contains("CHOQUE") -> RideSpecs("DC Super Heroes World", 105, 140)
                upper.contains("CRIME ALLEY") -> RideSpecs("DC Super Heroes World", 140, 140)
                upper.contains("DIONESIUM") -> RideSpecs("DC Super Heroes World", 0, 0)

                // MOVIE WORLD STUDIOS
                upper.contains("STUNT FALL") || upper.contains("STUNTFALL") -> RideSpecs("Movie World Studios", 137, 137, 195)
                upper.contains("HOTEL EMBRUJADO") -> RideSpecs("Movie World Studios", 90, 120)
                upper.contains("CINE TOUR") -> RideSpecs("Movie World Studios", 0, 100)
                upper.contains("OSO YOGUI") || upper.contains("YOGUI") -> RideSpecs("Movie World Studios", 100, 130, isWater = true)

                // OLD WEST TERRITORY
                upper.contains("COASTER-EXPRESS") || upper.contains("COASTER EXPRESS") -> RideSpecs("Old West Territory", 121, 121, 197)
                upper.contains("RÍO BRAVO") || upper.contains("RIO BRAVO") -> RideSpecs("Old West Territory", 100, 120, 197, isWater = true)
                upper.contains("CATARATAS SALVAJES") -> RideSpecs("Old West Territory", 100, 122, 197, isWater = true)
                upper.contains("CARROS DE LA MINA") -> RideSpecs("Old West Territory", 120, 120)
                upper.contains("WARREN") || upper.contains("EXPEDIENTES") -> RideSpecs("Old West Territory", 140, 140)
                upper.contains("GHOST TOWN") -> RideSpecs("Old West Territory", 0, 0)

                // CARTOON VILLAGE
                upper.contains("CORRECAMINOS") -> RideSpecs("Cartoon Village", 100, 130)
                upper.contains("TOM & JERRY") || upper.contains("TOM Y JERRY") || upper.contains("PICNIC") -> RideSpecs("Cartoon Village", 100, 120)
                upper.contains("RÁPIDOS ACME") || upper.contains("RAPIDOS ACME") -> RideSpecs("Cartoon Village", 110, 122, 197, isWater = true)
                (upper.contains("ACME") && (upper.contains("TRUCO") || upper.contains("CANDIES") || upper.contains("FACTORY"))) || upper.contains("TRUCO O TRATO") || upper.contains("CANDIES") -> RideSpecs("Cartoon Village", 0, 0)
                upper.contains("FREEZE") -> RideSpecs("Cartoon Village", 100, 120)
                upper.contains("SCOOBY") && (upper.contains("AVENTURA") || upper.contains("ADVENTURE")) -> RideSpecs("Cartoon Village", 0, 110)
                upper.contains("SCOOBY") && (upper.contains("TAZAS") || upper.contains("TEA") || upper.contains("MISTERY") || upper.contains("MYSTERY") || upper.contains("SCOOBY-DOO'S")) -> RideSpecs("Cartoon Village", 80, 105)
                upper.contains("SCOOBY") -> RideSpecs("Cartoon Village", 0, 110)
                upper.contains("A TODA MÁQUINA") || upper.contains("A TODA MAQUINA") -> RideSpecs("Cartoon Village", 110, 110)
                upper.contains("GATITO") -> RideSpecs("Cartoon Village", 110, 120)
                upper.contains("PATO LUCAS") && upper.contains("COCHES LOCOS") -> RideSpecs("Cartoon Village", 99, 99, 140)
                upper.contains("COYOTE") -> RideSpecs("Cartoon Village", 92, 105)
                upper.contains("YABBA-DABBA-DOO") || upper.contains("ESCUELA DE CONDUCCIÓN") || upper.contains("ESCUELA DE CONDUCCION") -> RideSpecs("Cartoon Village", 105, 105, 170)
                upper.contains("ACADEMIA DE PILOTOS") -> RideSpecs("Cartoon Village", 100, 140)
                upper.contains("GOSSAMER") || upper.contains("CAPTURA") -> RideSpecs("Cartoon Village", 100, 140)
                upper.contains("CARROUSEL") || upper.contains("CARRUSEL") || upper.contains("CAROUSEL") -> RideSpecs("Cartoon Village", 0, 105)
                upper.contains("CORREO AÉREO") || upper.contains("CORREO AEREO") -> RideSpecs("Cartoon Village", 92, 92)
                upper.contains("COHETES") -> RideSpecs("Cartoon Village", 0, 105)
                upper.contains("CONVOY") || upper.contains("CAMIONES") -> RideSpecs("Cartoon Village", 0, 105)
                upper.contains("BOEING") || upper.contains("PIOLÍN") || upper.contains("PIOLIN") -> RideSpecs("Cartoon Village", 0, 105)
                upper.contains("HELICÓPTEROS") || upper.contains("HELICOPTEROS") -> RideSpecs("Cartoon Village", 0, 105)
                upper.contains("EMERGENCIAS") -> RideSpecs("Cartoon Village", 0, 105)

                else -> RideSpecs("Hollywood Boulevard")
            }
            "portaventura" -> when {
                upper.contains("FURIUS BACO") -> RideSpecs("Mediterrània", 140, 140, 195)
                upper.contains("TUTUKI") -> RideSpecs("Polynesia", 120, 140, isWater = true)
                upper.contains("KONTIKI") -> RideSpecs("Polynesia", 110, 120)
                upper.contains("SHAMBHALA") -> RideSpecs("China", 140, 140)
                upper.contains("DRAGON KHAN") -> RideSpecs("China", 140, 140)
                upper.contains("WAITAN") -> RideSpecs("China", 0, 100)
                upper.contains("HURAKAN") || upper.contains("HURACAN") -> RideSpecs("México", 140, 140, 195)
                upper.contains("EL DIABLO") -> RideSpecs("México", 110, 140)
                upper.contains("SERPIENTE") -> RideSpecs("México", 100, 120)
                upper.contains("STAMPIDA") -> RideSpecs("Far West", 120, 120)
                upper.contains("TOMAHAWK") -> RideSpecs("Far West", 100, 120)
                upper.contains("SILVER RIVER") -> RideSpecs("Far West", 100, 140, isWater = true)
                upper.contains("GRAND CANYON") -> RideSpecs("Far West", 0, 110, isWater = true)
                upper.contains("UNCHARTED") -> RideSpecs("Far West", 130, 130, 195)
                else -> RideSpecs("SésamoAventura")
            }
            "pam" -> when {
                upper.contains("ABISMO") -> RideSpecs("Zona Maquinismo", 135, 135, 197)
                upper.contains("TARÁNTULA") || upper.contains("TARANTULA") -> RideSpecs("Zona Maquinismo", 120, 140)
                upper.contains("TORNADO") -> RideSpecs("Zona Maquinismo", 120, 120)
                upper.contains("LANZADERA") -> RideSpecs("Zona Maquinismo", 120, 130)
                upper.contains("FIORDOS") -> RideSpecs("Zona Naturaleza", 100, 110, isWater = true)
                upper.contains("RÁPIDOS") || upper.contains("RAPIDOS") -> RideSpecs("Zona Naturaleza", 0, 110, isWater = true)
                upper.contains("TNT") || upper.contains("TREN DE LA MINA") -> RideSpecs("Zona Naturaleza", 100, 120)
                else -> RideSpecs("Zona Maquinismo")
            }
            "ferrariland" -> when {
                upper.contains("RED FORCE") -> RideSpecs("Ferrari Land", 140, 140, 195)
                upper.contains("FLYING DREAMS") -> RideSpecs("Ferrari Land", 100, 120)
                upper.contains("THRILL TOWERS") || upper.contains("TOWER") -> RideSpecs("Ferrari Land", 130, 140, 195)
                else -> RideSpecs("Ferrari Land")
            }
            "dlp" -> when {
                upper.contains("BIG THUNDER") -> RideSpecs("Frontierland", 102, 102)
                upper.contains("PHANTOM") -> RideSpecs("Frontierland", 0, 0)
                upper.contains("PIRATES") || upper.contains("PIRATAS") -> RideSpecs("Adventureland", 0, 0, isWater = true)
                upper.contains("INDIANA JONES") -> RideSpecs("Adventureland", 140, 140)
                upper.contains("HYPERSPACE") || upper.contains("SPACE MOUNTAIN") -> RideSpecs("Discoveryland", 120, 120)
                upper.contains("BUZZ") -> RideSpecs("Discoveryland", 0, 0)
                upper.contains("PETER PAN") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("SMALL WORLD") -> RideSpecs("Fantasyland", 0, 0, isWater = true)
                else -> RideSpecs("Main Street, U.S.A.")
            }
            "daw" -> when {
                upper.contains("AVENGERS") || upper.contains("FLIGHT FORCE") -> RideSpecs("Avengers Campus", 120, 120)
                upper.contains("WEB SLINGERS") || upper.contains("SPIDER-MAN") -> RideSpecs("Avengers Campus", 0, 0)
                upper.contains("CRUSH") -> RideSpecs("Toon Studio", 107, 107)
                upper.contains("RATATOUILLE") -> RideSpecs("Worlds of Pixar", 0, 0)
                upper.contains("TOWER OF TERROR") -> RideSpecs("Production Courtyard", 102, 102)
                else -> RideSpecs("Disney Adventure World")
            }
            "europapark" -> when {
                upper.contains("VOLTRON") -> RideSpecs("Croacia", 130, 130, 195)
                upper.contains("VOLETARIUM") -> RideSpecs("Alemania", 100, 100)
                upper.contains("EP EXPRESS") || upper.contains("EP-EXPRESS") -> RideSpecs("Alemania", 0, 120)
                upper.contains("SILVER STAR") -> RideSpecs("Francia", 140, 140)
                upper.contains("CAN CAN") || upper.contains("CANCAN") || upper.contains("EUROSAT") -> RideSpecs("Francia", 120, 120, 195)
                upper.contains("BLUE FIRE") -> RideSpecs("Islandia", 130, 130)
                upper.contains("WODAN") -> RideSpecs("Islandia", 120, 120)
                upper.contains("POSEIDON") -> RideSpecs("Grecia", 120, 130, isWater = true)
                upper.contains("PEGASUS") -> RideSpecs("Grecia", 100, 120)
                upper.contains("BOBBAHN") || upper.contains("MATTERHORN") -> RideSpecs("Suiza", 120, 120)
                upper.contains("FJORD") || upper.contains("RAFTING") -> RideSpecs("Escandinavia", 100, 140, isWater = true)
                upper.contains("PIRATEN") || upper.contains("BATAVIA") -> RideSpecs("Holanda", 0, 100)
                upper.contains("WILDWASSERBAHN") || upper.contains("ALPENEXPRESS") -> RideSpecs("Austria", 100, 120, isWater = true)
                upper.contains("EURO-MIR") || upper.contains("EUROMIR") -> RideSpecs("Rusia", 130, 130, 195)
                upper.contains("ARTHUR") -> RideSpecs("Reino de los Minimoys", 100, 130, 195)
                upper.contains("ATLANTICA") -> RideSpecs("Portugal", 100, 140, isWater = true)
                else -> RideSpecs("Europa Park")
            }
            "efteling" -> when {
                upper.contains("BARON 1898") -> RideSpecs("Anderrijk", 132, 132, 195)
                upper.contains("VLIEGENDE HOLLANDER") -> RideSpecs("Ruigrijk", 120, 120, isWater = true)
                upper.contains("PYTHON") -> RideSpecs("Ruigrijk", 120, 120)
                upper.contains("JORIS EN DE DRAAK") -> RideSpecs("Ruigrijk", 110, 120)
                upper.contains("SYMBOLICA") -> RideSpecs("Fantasierijk", 0, 0)
                upper.contains("DANSE MACABRE") -> RideSpecs("Anderrijk", 100, 120)
                else -> RideSpecs("Marerijk")
            }
            "phantasialand" -> when {
                upper.contains("TARON") || upper.contains("RAIK") -> RideSpecs("Klugheim", 130, 130)
                upper.contains("F.L.Y.") || upper.contains("FLY") -> RideSpecs("Rookburgh", 130, 130, 205)
                upper.contains("BLACK MAMBA") -> RideSpecs("Deep in Africa", 140, 140, 195)
                upper.contains("COLORADO") -> RideSpecs("Mexico", 100, 120)
                upper.contains("CHIAPAS") -> RideSpecs("Mexico", 120, 130, isWater = true)
                upper.contains("TALOCAN") -> RideSpecs("Mexico", 140, 140, 195)
                upper.contains("WINJA") -> RideSpecs("Wuze Town", 120, 120, 200)
                upper.contains("RIVER QUEST") -> RideSpecs("Mystery", 120, 140, isWater = true)
                else -> RideSpecs("Fantasy")
            }
            "parcasterix" -> when {
                upper.contains("TOUTATIS") -> RideSpecs("Festival de Toutatis", 130, 130, 196)
                upper.contains("TONNERRE") || upper.contains("ZEUS") -> RideSpecs("La Grèce Antique", 120, 130)
                upper.contains("OZIRIS") -> RideSpecs("L'Égypte", 130, 130)
                upper.contains("GOUDURIX") -> RideSpecs("Les Vikings", 140, 140)
                upper.contains("MENHIR") || upper.contains("SPLATCH") -> RideSpecs("La Gaule", 100, 130, isWater = true)
                upper.contains("TRACE DU HOURRA") -> RideSpecs("À travers le Temps", 120, 130)
                else -> RideSpecs("La Gaule")
            }
            "isla_magica" -> when {
                upper.contains("JAGUAR") -> RideSpecs("Amazonia", 130, 130)
                upper.contains("ANACONDA") -> RideSpecs("Amazonia", 110, 120, isWater = true)
                upper.contains("IGUAZÚ") || upper.contains("IGUAZU") -> RideSpecs("Amazonia", 110, 120, isWater = true)
                upper.contains("EL DESAFÍO") || upper.contains("EL DESAFIO") -> RideSpecs("Puerto de Indias", 120, 140)
                upper.contains("CAPITÁN BALAS") -> RideSpecs("Puerta de América", 90, 110)
                upper.contains("LOS RÁPIDOS") || upper.contains("RAPIDOS") -> RideSpecs("Puerta de América", 95, 120, isWater = true)
                else -> RideSpecs("Isla Mágica")
            }
            "gardaland" -> when {
                upper.contains("OBLIVION") || upper.contains("RAPTOR") || upper.contains("BLUE TORNADO") || upper.contains("RED LITE") || upper.contains("SHAMAN") || upper.contains("WOLF") || upper.contains("SPACE VERTIGO") -> RideSpecs("Adrenaline", 140, 140)
                upper.contains("MAMMUT") || upper.contains("KUNG FU") || upper.contains("PANDA") || upper.contains("MR. PING") || upper.contains("ATLANTIDE") || upper.contains("COLORADO") || upper.contains("JUNGLE") || upper.contains("JUMANJI") || upper.contains("CORSARI") || upper.contains("CINEMA") || upper.contains("MAGIC HOUSE") -> RideSpecs("Adventure", 110, 130)
                upper.contains("PEPPA") || upper.contains("PIG") || upper.contains("NONNO") || upper.contains("MONGOLFIERA") || upper.contains("ISOLA DEI PIRATI") -> RideSpecs("Peppa Pig Land", 0, 100)
                else -> RideSpecs("Fantasy Kingdom")
            }
            "walibi_ra" -> when {
                upper.contains("MAHUKA") || upper.contains("MYSTIC") || upper.contains("AIRBOAT") || upper.contains("TIKI") || upper.contains("GOLD RIVER") || upper.contains("TAM TAM") || upper.contains("SURF MUSIC") || upper.contains("KAR") -> RideSpecs("Exotic Island", 110, 130)
                upper.contains("TIMBER") || upper.contains("GENERATOR") || upper.contains("EQWALIZER") || upper.contains("BAMBOOZ") || upper.contains("TOTEM") || upper.contains("MONORAIL") || upper.contains("MELODY") || upper.contains("WOODSTOCK") || upper.contains("COCCINELLE") || upper.contains("CHEVAUCHÉE") || upper.contains("CHEVAUCHEE") -> RideSpecs("Explorer Adventure", 110, 130)
                else -> RideSpecs("Festival City")
            }
            "altontowers" -> when {
                upper.contains("SMILER") -> RideSpecs("X-Sector", 140, 140)
                upper.contains("OBLIVION") -> RideSpecs("X-Sector", 140, 140, 195)
                upper.contains("NEMESIS") -> RideSpecs("Forbidden Valley", 140, 140, 196)
                upper.contains("WICKER MAN") -> RideSpecs("Mutiny Bay", 120, 120)
                upper.contains("RITA") || upper.contains("THIRTEEN") -> RideSpecs("Dark Forest", 120, 120)
                upper.contains("GALACTICA") -> RideSpecs("Forbidden Valley", 120, 120)
                else -> RideSpecs("Alton Towers")
            }
            "thorpe" -> when {
                upper.contains("HYPERIA") -> RideSpecs("Fearless", 130, 130)
                upper.contains("STEALTH") -> RideSpecs("Amity", 140, 140, 195)
                upper.contains("SWARM") -> RideSpecs("Swarm Island", 140, 140, 195)
                upper.contains("COLOSSUS") || upper.contains("SAW") -> RideSpecs("Lost City", 140, 140, 195)
                upper.contains("INFERNO") -> RideSpecs("Calypso Cove", 140, 140, 195)
                upper.contains("TIDAL WAVE") -> RideSpecs("Amity", 120, 120, isWater = true)
                else -> RideSpecs("Thorpe Park")
            }
            "dmk" -> when {
                upper.contains("TRON") -> RideSpecs("Tomorrowland", 122, 122)
                upper.contains("SPACE MOUNTAIN") -> RideSpecs("Tomorrowland", 113, 113)
                upper.contains("BIG THUNDER") -> RideSpecs("Frontierland", 102, 102)
                upper.contains("SEVEN DWARFS") -> RideSpecs("Fantasyland", 97, 97)
                upper.contains("HAUNTED MANSION") -> RideSpecs("Liberty Square", 0, 0)
                upper.contains("PIRATES") -> RideSpecs("Adventureland", 0, 0, isWater = true)
                else -> RideSpecs("Magic Kingdom")
            }
            "epcot" -> when {
                upper.contains("GUARDIANS") || upper.contains("COSMIC REWIND") -> RideSpecs("World Discovery", 107, 107)
                upper.contains("TEST TRACK") -> RideSpecs("World Discovery", 102, 102)
                upper.contains("SOARIN") -> RideSpecs("World Nature", 102, 102)
                upper.contains("FROZEN") -> RideSpecs("World Showcase", 0, 0, isWater = true)
                upper.contains("REMY") || upper.contains("RATATOUILLE") -> RideSpecs("World Showcase", 0, 0)
                else -> RideSpecs("EPCOT")
            }
            "dhs" -> when {
                upper.contains("RISE OF THE RESISTANCE") -> RideSpecs("Star Wars: Galaxy's Edge", 102, 102)
                upper.contains("SMUGGLERS RUN") -> RideSpecs("Star Wars: Galaxy's Edge", 97, 97)
                upper.contains("SLINKY DOG") -> RideSpecs("Toy Story Land", 97, 97)
                upper.contains("TOWER OF TERROR") -> RideSpecs("Sunset Boulevard", 102, 102)
                upper.contains("ROCK 'N' ROLLER") || upper.contains("ROCK N ROLLER") -> RideSpecs("Sunset Boulevard", 122, 122)
                else -> RideSpecs("Hollywood Studios")
            }
            "usf" -> when {
                upper.contains("RIP RIDE ROCKIT") -> RideSpecs("Production Central", 130, 130, 200)
                upper.contains("MUMMY") -> RideSpecs("New York", 122, 122)
                upper.contains("HARRY POTTER") || upper.contains("ESCAPE FROM GRINGOTTS") -> RideSpecs("Diagon Alley", 107, 107)
                upper.contains("TRANSFORMERS") || upper.contains("DESPICABLE ME") -> RideSpecs("Production Central", 102, 102)
                else -> RideSpecs("Universal Studios Florida")
            }
            "islands_adventure" -> when {
                upper.contains("VELOCICOASTER") -> RideSpecs("Jurassic Park", 130, 130)
                upper.contains("HAGRID") -> RideSpecs("Hogsmeade", 122, 122)
                upper.contains("HULK") -> RideSpecs("Marvel Super Hero Island", 137, 137)
                upper.contains("SPIDER-MAN") -> RideSpecs("Marvel Super Hero Island", 102, 102)
                upper.contains("DUDLEY") || upper.contains("RIPSIT") || upper.contains("POPEYE") -> RideSpecs("Toon Lagoon", 112, 122, isWater = true)
                upper.contains("RIVER ADVENTURE") -> RideSpecs("Jurassic Park", 107, 107, isWater = true)
                else -> RideSpecs("Islands of Adventure")
            }
            else -> RideSpecs("Zona Principal")
        }
    }

    fun getZoneForRide(parkId: String, rideName: String): String {
        return getSpecs(parkId, rideName)?.zone ?: "Zona Principal"
    }

    fun getMinimumHeight(parkId: String, rideName: String): Int {
        return getSpecs(parkId, rideName)?.minAcc ?: 0
    }

    fun getMinSoloHeight(parkId: String, rideName: String): Int {
        return getSpecs(parkId, rideName)?.minSolo ?: 0
    }

    fun getMaximumHeight(parkId: String, rideName: String): Int? {
        return getSpecs(parkId, rideName)?.max
    }

    fun isWaterRide(parkId: String, rideName: String): Boolean {
        val specs = getSpecs(parkId, rideName)
        if (specs != null) return specs.isWater
        val upper = rideName.uppercase()
        return upper.contains("AGUA") || upper.contains("ACUÁTI") || upper.contains("ACUATI") ||
               upper.contains("CATARATAS") || upper.contains("RÁPIDOS") || upper.contains("RAPIDOS") ||
               upper.contains("RIO") || upper.contains("RÍO") || upper.contains("SPLASH") ||
               upper.contains("IGUAZÚ") || upper.contains("IGUAZU") || upper.contains("WATER") ||
               upper.contains("FLUME") || upper.contains("LOG")
    }

    fun getPinnedIndex(parkId: String, rideName: String): Int {
        val upper = rideName.uppercase()
        return when (parkId) {
            "warner" -> when {
                upper.contains("GOTHAM CITY ESCAPE") || upper.contains("GOTHAM CITY SCAPE") || (upper.contains("BATMAN") && upper.contains("GOTHAM")) -> 0
                upper.contains("SUPERMAN") -> 1
                upper.contains("SHADOWS OF ARKHAM") || upper.contains("ARKHAM") -> 2
                upper.contains("COASTER EXPRESS") || upper.contains("COASTER") -> 3
                upper.contains("STUNT FALL") || upper.contains("STUNTFALL") -> 4
                upper.contains("ENIGMA") && !upper.contains("ENIGMATIX") -> 5
                upper.contains("CORRECAMINOS") -> 6
                upper.contains("TOM & JERRY") || upper.contains("TOM Y JERRY") || upper.contains("PICNIC") -> 7
                else -> -1
            }
            "portaventura" -> when {
                upper.contains("FURIUS BACO") || upper.contains("FURIUS") -> 0
                upper.contains("SHAMBHALA") || upper.contains("SHAMABALA") -> 1
                upper.contains("DRAGON KHAN") -> 2
                upper.contains("UNCHARTED") -> 3
                upper.contains("STAMPIDA") -> 4
                upper.contains("TOMAHAWK") -> 5
                upper.contains("HURAKAN CONDOR") || upper.contains("HURACAN CONDOR") || upper.contains("HURAKAN") -> 6
                upper.contains("STREET MISSION") || upper.contains("MISSION") -> 7
                else -> -1
            }
            "pam" -> when {
                upper.contains("ABISMO") -> 0
                upper.contains("TORNADO") -> 1
                upper.contains("TARÁNTULA") || upper.contains("TARANTULA") -> 2
                upper.contains("LANZADERA") -> 3
                upper.contains("TNT") || upper.contains("TREN DE LA MINA") -> 4
                upper.contains("JUNGLA") -> 5
                else -> -1
            }
            "dlp" -> when {
                upper.contains("BIG THUNDER") -> 0
                upper.contains("HYPERSPACE MOUNTAIN") || upper.contains("SPACE MOUNTAIN") -> 1
                upper.contains("INDIANA JONES") -> 2
                upper.contains("PIRATES OF THE CARIBBEAN") || upper.contains("PIRATAS") -> 3
                upper.contains("PHANTAM MANOR") -> 4
                upper.contains("PETER PAN") -> 5
                upper.contains("SMALL WORLD") -> 6
                else -> -1
            }
            "europapark" -> when {
                upper.contains("VOLTRON") -> 0
                upper.contains("BLUE FIRE") -> 1
                upper.contains("SILVER STAR") -> 2
                upper.contains("WODAN") -> 3
                upper.contains("EUROSAT") || upper.contains("CANANCAN") -> 4
                upper.contains("ARTHUR") -> 5
                upper.contains("POSEIDON") -> 6
                upper.contains("EURO-MIR") || upper.contains("EUROMIR") -> 7
                else -> -1
            }
            "efteling" -> when {
                upper.contains("BARON 1898") -> 0
                upper.contains("VLIEGENDE HOLLANDER") -> 1
                upper.contains("SYMBOLICA") -> 2
                upper.contains("DANSE MACABRE") -> 3
                upper.contains("JORIS EN DE DRAAK") -> 4
                upper.contains("PYTHON") -> 5
                upper.contains("PAGODE") -> 6
                upper.contains("DROOMVLUCHT") -> 7
                else -> -1
            }
            "isla_magica" -> when {
                upper.contains("JAGUAR") -> 0
                upper.contains("ANACONDA") -> 1
                upper.contains("IGUAZÚ") || upper.contains("IGUAZU") -> 2
                upper.contains("EL DESAFÍO") || upper.contains("EL DESAFIO") -> 3
                upper.contains("CAPITÁN BALAS") -> 4
                else -> -1
            }
            "heide" -> when {
                upper.contains("COLOSSOS") -> 0
                upper.contains("FLUG DER DÄMONEN") || upper.contains("FLUG DER DAMONEN") -> 1
                upper.contains("KRAKE") -> 2
                upper.contains("DESERT RACE") -> 3
                upper.contains("BIG LOOP") -> 4
                upper.contains("TOXIC GARDEN") || upper.contains("LIMIT") -> 5
                upper.contains("GHOSTBUSTERS") -> 6
                upper.contains("SCREAM") -> 7
                else -> -1
            }
            "hansa" -> when {
                upper.contains("KÄRNAN") || upper.contains("KARNAN") -> 0
                upper.contains("NOVGOROD") -> 1
                upper.contains("HIGHLANDER") -> 2
                upper.contains("NESSIE") -> 3
                upper.contains("STÖRTEBEKER") || upper.contains("STORTEBEKER") -> 4
                upper.contains("CRAZY MINE") -> 5
                upper.contains("MIDGARD") -> 6
                upper.contains("KÄRNAPULTEN") -> 7
                else -> -1
            }
            "bellewaerde" -> when {
                upper.contains("AMAZONIA") -> 0
                upper.contains("HURACAN") -> 1
                upper.contains("WAKALA") -> 2
                upper.contains("BOOMERANG") -> 3
                upper.contains("DAWSON DUEL") -> 4
                upper.contains("SCREAMING EAGLE") -> 5
                upper.contains("BENGAL RAPID RIVER") -> 6
                upper.contains("RIVER SPLASH") -> 7
                else -> -1
            }
            "liseberg" -> when {
                upper.contains("HELIX") -> 0
                upper.contains("BALDER") -> 1
                upper.contains("VALKYRIA") -> 2
                upper.contains("LISEBERGBANAN") -> 3
                upper.contains("ATMOSFEAR") -> 4
                upper.contains("LUNA") -> 5
                upper.contains("MECHANICA") -> 6
                upper.contains("LOKE") -> 7
                else -> -1
            }
            "canadaw" -> when {
                upper.contains("LEVIATHAN") -> 0
                upper.contains("BEHEMOTH") -> 1
                upper.contains("YUKON STRIKER") -> 2
                upper.contains("ALPENFURY") -> 3
                upper.contains("VORTEX") -> 4
                upper.contains("GUARDIAN") -> 5
                upper.contains("BACKLOT STUNT") -> 6
                upper.contains("DROP TOWER") -> 7
                else -> -1
            }
            "mirabilandia" -> when {
                upper.contains("KATUN") -> 0
                upper.contains("ISPEED") -> 1
                upper.contains("DIVERTICAL") -> 2
                upper.contains("MASTER THAI") -> 3
                upper.contains("DESMO RACE") -> 4
                else -> -1
            }
            "energylandia" -> when {
                upper.contains("ZADRA") -> 0
                upper.contains("HYPERION") -> 1
                upper.contains("ABYSSUS") -> 2
                upper.contains("FORMULA") -> 3
                upper.contains("MAYAN") -> 4
                upper.contains("SPEED") -> 5
                else -> -1
            }
            else -> -1
        }
    }
}
