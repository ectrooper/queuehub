package com.ljcf.queuehub.data

import java.text.Normalizer
import java.util.Locale

/**
 * Módulo de normalización de nombres de atracciones aisladas por parque.
 */
fun simplifyRideName(fullName: String, park: ThemePark? = null): String {
    val upperOriginal = fullName.uppercase()
    val isHsnTag = upperOriginal.contains("[HSN]") || upperOriginal.contains("HSN")
    val cleanName = fullName.replace(Regex("\\[.*?]"), "").trim()
    val upper = cleanName.uppercase()

    val simplified = if (park != null) {
        when (park) {
            ThemePark.WARNER -> normalizeWarner(upper, isHsnTag, cleanName)
            ThemePark.BOBBEJAANLAND -> normalizeBobbejaanland(upper, cleanName)
            ThemePark.ALTON_TOWERS -> normalizeAltonTowers(upper, cleanName)
            ThemePark.THORPE_PARK -> normalizeThorpePark(upper, cleanName)
            ThemePark.WALIBI_BELGIUM -> normalizeWalibiBelgium(upper, cleanName)
            ThemePark.GARDALAND -> normalizeGardaland(upper, cleanName)
            ThemePark.UNIVERSAL_HOLLYWOOD -> normalizeUniversalHollywood(upper, cleanName)
            ThemePark.UNIVERSAL_STUDIOS_FLORIDA -> normalizeUniversalFlorida(upper, cleanName)
            ThemePark.UNIVERSAL_ISLANDS_ADVENTURE -> normalizeUniversalIslands(upper, cleanName)
            ThemePark.SEAWORLD_ORLANDO -> normalizeSeaWorldOrlando(upper, cleanName)
            ThemePark.SILVER_DOLLAR_CITY -> normalizeSilverDollarCity(upper, cleanName)
            ThemePark.DISNEYLAND_CALIFORNIA -> normalizeDisneylandCalifornia(upper, cleanName)
            ThemePark.EPCOT -> normalizeEpcot(upper, cleanName)
            ThemePark.DISNEY_CALIFORNIA_ADVENTURE -> normalizeDisneyCaliforniaAdventure(upper, cleanName)
            ThemePark.MOVIE_PARK_GER -> normalizeMovieParkGermany(upper, cleanName)
            ThemePark.DHS -> normalizeHollywoodStudios(upper, cleanName)
            ThemePark.PAULTONS_PARK -> normalizePaultonsPark(upper, cleanName)
            ThemePark.BLACKPOOL -> normalizeBlackpool(upper, cleanName)
            ThemePark.TOVERLAND -> normalizeToverland(upper, cleanName)
            ThemePark.HANSA_PARK -> normalizeHansaPark(upper, cleanName)
            ThemePark.BELLEWAERDE -> normalizeBellewaerde(upper, cleanName)
            ThemePark.LISEBERG -> normalizeLiseberg(upper, cleanName)
            ThemePark.CANADA_WONDERLAND -> normalizeCanadaWonderland(upper, cleanName)
            else -> cleanName
        }
    } else {
        // Fallback cuando no se proporciona parque explícito: evaluar por orden seguro
        normalizeWarner(upper, isHsnTag, cleanName).takeIf { it != cleanName }
            ?: normalizeBobbejaanland(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeAltonTowers(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeThorpePark(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeWalibiBelgium(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeGardaland(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeUniversalHollywood(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeUniversalFlorida(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeUniversalIslands(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeSeaWorldOrlando(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeSilverDollarCity(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeDisneylandCalifornia(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeEpcot(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeDisneyCaliforniaAdventure(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeMovieParkGermany(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeHollywoodStudios(upper, cleanName).takeIf { it != cleanName }
            ?: normalizePaultonsPark(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeBlackpool(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeToverland(upper, cleanName).takeIf { it != cleanName }
            ?: normalizeHansaPark(upper, cleanName).takeIf { it != cleanName }
            ?: cleanName
    }

    return formatTitleCaseIfNeeded(simplified)
}

private fun formatTitleCaseIfNeeded(simplified: String): String {
    return if (simplified.all { it.isUpperCase() || !it.isLetter() } && simplified.length > 4) {
        simplified.lowercase().split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }
    } else {
        simplified
    }
}

// --- WARNER ---
private fun normalizeWarner(upper: String, isHsnTag: Boolean, cleanName: String): String {
    if (upper.contains("KIOSKO") || upper.contains("SNACK") || upper.contains("FOOD") || 
        upper.contains("RESTAURANTE") || upper.contains("TIENDA") || upper.contains("BUFFET") || upper.contains("GRILL")) {
        return cleanName
    }
    return when {
        isHsnTag && (upper.contains("ARKHAM") || upper.contains("SHADOWS OF ARKHAM")) -> "Arkham"
        isHsnTag && (upper.contains("RÍO BRAVO") || upper.contains("RIO BRAVO")) -> "La Maldición de Río Bravo"
        isHsnTag && upper.contains("LLORONA") -> "La Llorona"
        isHsnTag && upper.contains("HUNT CLUB") -> "The Hunt Club"
        isHsnTag && upper.contains("SLASHER") -> "Slasher Royale"

        !isHsnTag && upper.contains("IT EXPERIENCE") -> "IT Experience 🎃"
        !isHsnTag && upper.contains("CRIME ALLEY") -> "Crime Alley 🎃"
        !isHsnTag && (upper.contains("LA MONJA") || (upper.contains("MONJA") && !upper.contains("MONJAS"))) -> "La Monja 🎃"
        !isHsnTag && (upper.contains("EXPEDIENTES") || upper.contains("WARREN")) -> "Expedientes Warren"
        !isHsnTag && (upper.contains("CANDIES") || upper.contains("CHRISTMAS CANDIES")) -> "ACME Factory: Christmas Candies 🎄"
        !isHsnTag && (upper.contains("TRUCO") || upper.contains("TRATO")) -> "ACME Factory: Truco o Trato 🎃"
        upper.contains("ACME FACTORY") -> "ACME Factory"
        !isHsnTag && upper.contains("GHOST TOWN") -> "Ghost Town Scare Zone 🎃"
        !isHsnTag && upper.contains("DIONESIUM") -> "Dionesium Escape 🎃"

        upper.contains("GOTHAM CITY ESCAPE") || (upper.contains("BATMAN") && upper.contains("GOTHAM")) -> "Batman Gotham City Scape"
        upper.contains("SUPERMAN") -> "Superman"
        upper.contains("SHADOWS OF ARKHAM") || upper.contains("ARKHAM") -> "Shadows of Arkham"
        upper.contains("STUNT FALL") || upper.contains("STUNTFALL") -> "Stuntfall"
        upper.contains("ENIGMA") && !upper.contains("ENIGMATIX") -> "Venganza de Enigma"
        upper.contains("ENIGMATIX") -> "Enigmatix"
        upper.contains("CORRECAMINOS") -> "Correcaminos Bip Bip"
        upper.contains("TOM & JERRY") || upper.contains("TOM Y JERRY") || upper.contains("PICNIC") -> "Tom & Jerry Picnic en el parque"
        upper.contains("COASTER EXPRESS") || upper.contains("COASTER-EXPRESS") -> "Coaster Express"
        upper.contains("RÁPIDOS ACME") || upper.contains("RAPIDOS ACME") -> "Rápidos ACME"
        upper.contains("RÍO BRAVO") || upper.contains("RIO BRAVO") -> "Río Bravo"
        upper.contains("CATARATAS SALVAJES") -> "Cataratas Salvajes"
        upper.contains("HOTEL EMBRUJADO") -> "Hotel Embrujado"
        upper.contains("CINE TOUR") -> "Cine Tour"
        upper.contains("CARROS DE LA MINA") -> "Los Carros de la Mina"
        upper.contains("COCHES LOCOS") && upper.contains("PATO LUCAS") -> "Los Coches Locos del Pato Lucas"
        upper.contains("COCHES DE CHOQUE") && upper.contains("JOKER") -> "Los Coches de Choque de El Joker"
        upper.contains("ACADEMIA DE PILOTOS") -> "Academia de Pilotos"
        upper.contains("CARROUSEL") || upper.contains("CARRUSEL") || upper.contains("CAROUSEL") -> "Cartoon Carousel"
        upper.contains("LA AVENTURA DE SCOOBY-DOO") || (upper.contains("SCOOBY") && (upper.contains("AVENTURA") || upper.contains("ADVENTURE"))) -> "La Aventura de Scooby-Doo"
        (upper.contains("SCOOBY") && (upper.contains("TAZAS") || upper.contains("TEA") || upper.contains("MISTERY") || upper.contains("MYSTERY") || upper.contains("SCOOBY-DOO'S"))) -> "Las Tazas de Scooby-Doo"
        upper.contains("CORREO AÉREO") -> "Correo Aéreo"
        upper.contains("COHETES ESPACIALES") || (upper.contains("COHETES") && upper.contains("MARCIANO")) -> "Cohetes Espaciales"
        upper.contains("CONVOY DE CAMIONES") -> "Convoy de Camiones"
        upper.contains("PIOLÍN") && upper.contains("AUTOBÚS") -> "Paseo en Autobús de Piolín y Silvestre"
        upper.contains("EMERGENCIAS PATO LUCAS") -> "Emergencias Pato Lucas"
        upper.contains("LINDO GATITO") -> "He Visto un Lindo Gatito"
        upper.contains("COYOTE") && (upper.contains("EXPLOSIÓN") || upper.contains("EXPLOSION")) -> "Wile E. Coyote: Zona de Explosión"
        upper.contains("ESCUELA DE CONDUCCIÓN") || upper.contains("ESCUELA DE CONDUCCION") -> "Escuela de Conducción Yabba-Dabba-Doo"
        upper.contains("CAPTURA DE GOSSAMER") -> "La Captura de Gossamer"
        upper.contains("A TODA MÁQUINA") || upper.contains("A TODA MAQUINA") -> "¡A Toda Máquina!"
        upper.contains("LEX LUTHOR") -> "Lex Luthor Invertatrón"
        upper.contains("FREEZE") -> "Mr. Freeze: Fábrica de Hielo"
        upper.contains("OSO YOGUI") -> "Oso Yogui"

        upper.contains("GENERATOR") -> "The Generator"
        upper.contains("YOY") && upper.contains("THRILL") -> "YoY Thrill"
        upper.contains("YOY") && upper.contains("CHILL") -> "YoY Chill"
        upper.contains("YOY") -> "YoY"

        else -> cleanName
    }
}

// --- BOBBEJAANLAND ---
private fun normalizeBobbejaanland(upper: String, cleanName: String): String {
    return when {
        upper.contains("TERRA MAGMA") || upper.contains("INDIANA RIVER") -> "Terra Magma"
        upper.contains("MOUNT MARA") -> "Mount Mara (VR)"
        upper.contains("REVOLUTION") && !upper.contains("MOUNT MARA") -> "Revolution"
        upper.contains("FORBIDDEN CAVES") -> "The Forbidden Caves"
        upper.contains("SLEDGE HAMMER") -> "Sledge Hammer"
        upper.contains("DREAMCATCHER") && upper.contains("VR") -> "Dreamcatcher VR"
        upper.contains("DREAMCATCHER") && !upper.contains("VR") -> "Dreamcatcher"
        upper.contains("EL PASO") -> "El Paso Special"
        upper.contains("AZTEK EXPRESS") -> "Aztek Express"
        upper.contains("BIG BANG") -> "Big Bang"
        upper.contains("KINDERLAND") -> "Kinderland"
        upper.contains("WONDERGARDEN") || upper.contains("WONDER GARDEN") -> "Wondergarden"
        upper.contains("WILD WATER SLIDE") -> "Wild Water Slide"
        upper.contains("CONVOY TRUCKS") -> "Convoy Trucks"
        upper.contains("PONY RIDE") || upper.contains("PONYRIDE") -> "Pony Ride"
        upper.contains("DINO RIDE") -> "Dino Ride"
        upper.contains("BANANA BATTLE") -> "Banana Battle"
        upper.contains("OKI DOKI") -> "Oki Doki"
        upper.contains("SPEEDY BOB") -> "Speedy Bob"
        upper.contains("BOB EXPRESS") -> "Bob Express"
        upper.contains("EL RIO") -> "El Rio"
        upper.contains("NAGA BAY") -> "Naga Bay"
        upper.contains("REUZENRAD") -> "Reuzenrad"
        upper.contains("KETTINGMOLEN") -> "Kettingmolen"
        upper.contains("FLY AWAY") -> "Fly Away"
        upper.contains("BOOTSTOCHT") || upper.contains("BOOTJES") || upper.contains("BOOTVAART") -> "Bootvaart"
        else -> cleanName
    }
}

// --- ALTON TOWERS ---
private fun normalizeAltonTowers(upper: String, cleanName: String): String {
    return when {
        upper.contains("SMILER") -> "The Smiler"
        upper.contains("NEMESIS REBORN") -> "Nemesis Reborn"
        upper.contains("WICKER MAN") -> "Wicker Man"
        upper.contains("OBLIVION") && !upper.contains("BLACK HOLE") -> "Oblivion"
        upper.contains("RITA") -> "Rita"
        upper.contains("TH13TEEN") || upper.contains("THIRTEEN") -> "TH13TEEN"
        upper.contains("GALACTICA") -> "Galactica"
        upper.contains("CURSE AT ALTON MANOR") || upper.contains("ALTON MANOR") -> "The Curse at Alton Manor"
        upper.contains("SUB-TERRA") || upper.contains("NEMESIS SUB-TERRA") -> "Nemesis Sub-Terra"
        upper.contains("TOXICATOR") -> "Toxicator"
        upper.contains("SPINBALL WHIZZER") -> "Spinball Whizzer"
        upper.contains("CONGO RIVER") -> "Congo River Rapids"
        upper.contains("RUNAWAY MINE TRAIN") -> "Runaway Mine Train"
        upper.contains("MARAUDER") || upper.contains("MARAUDER'S MAYHEM") -> "Marauder's Mayhem"
        upper.contains("CUCKOO CARS") -> "Cuckoo Cars Driving School"
        upper.contains("HEX") -> "Hex – The Legend of the Towers"
        upper.contains("GANGSTA GRANNY") -> "Gangsta Granny: The Ride"
        upper.contains("RAJ") || upper.contains("BOTTOM BURP") -> "Raj's Bouncy Bottom Burp"
        upper.contains("BATTLE GALLEONS") -> "Battle Galleons"
        upper.contains("HEAVE HO") -> "Heave Ho!"
        upper.contains("OCTONAUTS") -> "Octonauts Rollercoaster Adventure"
        upper.contains("BLUEY") -> "Bluey the Ride: Here Come the Grannies!"
        upper.contains("VROOMSTER") || upper.contains("GO JETTERS") -> "Go Jetters Vroomster Zoom Ride"
        upper.contains("PETER RABBIT") || upper.contains("HIPPITY HOP") -> "Peter Rabbit Hippity Hop"
        upper.contains("JUSTIN'S HOUSE") || upper.contains("PIE-O-MATIC") -> "Justin's House Pie-O-Matic Factory"
        upper.contains("ROYAL CAROUSEL") -> "Royal Carousel"
        upper.contains("TREE TOP ADVENTURE") || upper.contains("GET! SET! GO!") -> "Get! Set! Go! Tree Top Adventure"
        upper.contains("IN THE NIGHT GARDEN") || upper.contains("MAGICAL BOAT RIDE") -> "In the Night Garden Magical Boat Ride"
        upper.contains("BUGBIE") -> "Bugbie-Go-Round"
        upper.contains("SKYRIDE") -> "Skyride"
        upper.contains("MONORAIL") -> "Alton Towers Monorail"
        upper.contains("SHARKBAIT") || upper.contains("SEA LIFE") -> "Sharkbait Reef by SEA LIFE"
        upper.contains("DUGGEE") -> "Hey Duggee's Big Adventure Badge"
        upper.contains("JOJO") -> "JoJo & Gran Gran at Home"
        upper.contains("ANDY'S") -> "Andy's Adventures Dinosaur Dig"
        upper.contains("SOMETHING SPECIAL") -> "Something Special Sensory Garden"
        upper.contains("SHOWTIME") || upper.contains("FURCHESTER") -> "Big Fun Showtime / Furchester Hotel"
        upper.contains("CBEEBIES LAND PHOTO STUDIO") || upper.contains("PHOTO STUDIO") -> "CBeebies Land Photo Studio"
        upper.contains("HAUNTED HOLLOW") -> "Haunted Hollow"
        upper.contains("ALTON TOWERS EXHIBITION") || upper.contains("EXHIBITION") -> "The Alton Towers Exhibition"
        upper.contains("THE GARDENS") || upper.contains("GARDENS") -> "The Gardens"
        else -> cleanName
    }
}

// --- THORPE PARK ---
private fun normalizeThorpePark(upper: String, cleanName: String): String {
    return when {
        upper.contains("HYPERIA") -> "Hyperia"
        upper.contains("STEALTH") -> "Stealth"
        upper.contains("SWARM") || upper.contains("THE SWARM") -> "THE SWARM"
        upper.contains("COLOSSUS") -> "Colossus"
        upper.contains("SAW") -> "SAW - The Ride"
        upper.contains("NEMESIS INFERNO") || upper.contains("INFERNO") -> "Nemesis Inferno"
        upper.contains("TIDAL WAVE") -> "Tidal Wave"
        upper.contains("SAMURAI") -> "Samurai"
        upper.contains("VORTEX") -> "Vortex"
        upper.contains("RUSH") -> "Rush"
        upper.contains("DETONATOR") -> "Detonator"
        upper.contains("GHOST TRAIN") -> "Ghost Train"
        upper.contains("QUANTUM") -> "Quantum"
        upper.contains("STORM SURGE") -> "Storm Surge"
        upper.contains("RUMBA RAPIDS") -> "Rumba Rapids"
        upper.contains("ZODIAC") -> "Zodiac"
        upper.contains("FLYING FISH") -> "Flying Fish"
        upper.contains("HIGH STRIKER") -> "High Striker"
        upper.contains("DEPTH CHARGE") -> "Depth Charge"
        upper.contains("MR MONKEY") || upper.contains("BANANA RIDE") -> "Mr Monkey's Banana Ride"
        upper.contains("DOBBLE") || upper.contains("TEACUP") || upper.contains("STORM IN A TEACUP") || (upper.contains("TEA PARTY") && !upper.contains("SCOOBY") && !upper.contains("ROYAL") && !upper.contains("MAD")) -> "Dobble Tea Party"
        upper.contains("AMITY BEACH") -> "Amity Beach"
        upper.contains("WET WET WET") -> "Wet Wet Wet"
        upper.contains("BIG EASY BUMPERS") -> "Big Easy Bumpers"
        upper.contains("READY PLAYER ONE") -> "Ready Player One 4D Experience | Age Rating 12A"
        upper.contains("THE PLAYGROUND") || upper.contains("PLAYGROUND") -> "The Playground"
        upper.contains("WALKING DEAD") -> "The Walking Dead®: The Ride"
        else -> cleanName
    }
}

// --- WALIBI BELGIUM ---
private fun normalizeWalibiBelgium(upper: String, cleanName: String): String {
    return when {
        upper.contains("KONDAA") -> "Kondaa"
        upper.contains("MECALODON") -> "Mecalodon"
        upper.contains("PULSAR") -> "Pulsar"
        upper.contains("TIKI-WAKA") -> "Tiki-Waka"
        upper.contains("COBRA") -> "Cobra"
        upper.contains("LOUP-GAROU") || upper.contains("LOUP GAROU") || upper == "WEREWOLF" -> "Loup-Garou"
        upper.contains("VAMPIRE") -> "Vampire"
        upper.contains("RADJA RIVER") -> "Radja River"
        upper.contains("DALTON TERROR") -> "Dalton Terror"
        upper.contains("FLASH-BACK") || upper.contains("FLASH BACK") -> "Flash-Back"
        upper.contains("POPCORN REVENGE") -> "Popcorn Revenge"
        upper.contains("TURBINE") || upper.contains("PSYKE") -> "Turbine"
        upper.contains("PALAIS DU G") -> "Palais du Génie"
        upper.contains("TUTANKHAMON") -> "Challenge of Tutankhamon"
        upper.contains("CALAMITY MINE") -> "Calamity Mine"
        upper.contains("FUN PILOT") -> "Fun Pilot"
        upper.contains("WAVE SWINGER") -> "Wave Swinger"
        upper.contains("OCTOPUS") -> "Octopus"
        upper.contains("GRANDE ROUE") || upper.contains("BIG WHEEL") -> "Grande Roue"
        upper.contains("BUZZSAW") -> "Buzzsaw"
        upper.contains("STORMY") -> "Stormy"
        upper.contains("TOUS EN BO") -> "Tous en Boîte"
        upper.contains("SILVERTON") -> "Silverton"
        upper.contains("MELODY ROAD") -> "Melody Road"
        upper.contains("TIKI-TRAIL") || upper.contains("TIKI TRAIL") -> "Tiki-Trail"
        else -> cleanName
    }
}

// --- GARDALAND ---
private fun normalizeGardaland(upper: String, cleanName: String): String {
    return when {
        upper.contains("OBLIVION") -> "Oblivion - The Black Hole"
        upper.contains("BLUE TORNADO") -> "Blue Tornado"
        upper.contains("RED LITE") || (upper.contains("SHAMAN") && !upper.contains("LITE")) -> "Shaman"
        upper.contains("WOLF LEGEND") -> "Wolf Legend"
        upper.contains("JUMANJI") && upper.contains("ADVENTURE") -> "Jumanji - The Adventure"
        upper.contains("JUMANJI") && upper.contains("LABYRINTH") -> "Jumanji - The Labyrinth"
        upper.contains("CORSARI") -> "I Corsari"
        upper.contains("FUGA") && upper.contains("ATLANTIDE") -> "Fuga da Atlantide"
        upper.contains("COLORADO BOAT") -> "Colorado Boat"
        upper.contains("JUNGLE RAPIDS") -> "Jungle Rapids"
        upper.contains("KUNG FU PANDA") -> "Kung Fu Panda Master"
        upper.contains("SPACE VERTIGO") -> "Space Vertigo"
        upper.contains("ORTOBRUCO") -> "Ortobruco Tour"
        upper.contains("NONNO PIG") -> "Il Trenino di Nonno Pig"
        upper.contains("MONGOLFIERA") -> "La Mongolfiera di Peppa Pig"
        upper.contains("ISOLA DEI PIRATI") -> "L'Isola dei Pirati"
        else -> cleanName
    }
}

// --- UNIVERSAL STUDIOS HOLLYWOOD ---
private fun normalizeUniversalHollywood(upper: String, cleanName: String): String {
    return when {
        upper.contains("HOLLYWOOD DRIFT") || (upper.contains("FAST") && upper.contains("FURIOUS")) -> "Fast & Furious: Hollywood Drift"
        upper.contains("STUDIO TOUR") -> "Studio Tour"
        upper.contains("FORBIDDEN JOURNEY") -> "Harry Potter and the Forbidden Journey"
        upper.contains("MARIO KART") || upper.contains("BOWSER") -> "Mario Kart: Bowser's Challenge"
        upper.contains("JURASSIC WORLD") -> "Jurassic World – The Ride"
        upper.contains("REVENGE OF THE MUMMY") -> "Revenge of the Mummy – The Ride"
        upper.contains("HIPPOGRIFF") -> "Flight of the Hippogriff"
        upper.contains("SIMPSONS RIDE") -> "The Simpsons Ride"
        upper.contains("TRANSFORMERS") -> "Transformers: The Ride-3D"
        upper.contains("MINION MAYHEM") -> "Despicable Me Minion Mayhem"
        upper.contains("SECRET LIFE OF PETS") -> "The Secret Life of Pets: Off the Leash"
        upper.contains("SILLY SWIRLY") -> "Silly Swirly Fun Ride"
        else -> cleanName
    }
}

// --- UNIVERSAL STUDIOS FLORIDA ---
private fun normalizeUniversalFlorida(upper: String, cleanName: String): String {
    return when {
        upper.contains("ESCAPE FROM GRINGOTTS") || upper.contains("GRINGOTTS") -> "Harry Potter and the Escape from Gringotts"
        upper.contains("REVENGE OF THE MUMMY") || (upper.contains("MUMMY") && !upper.contains("JURASSIC")) -> "Revenge of the Mummy"
        upper.contains("TRANSFORMERS") -> "Transformers: The Ride-3D"
        upper.contains("MEN IN BLACK") || upper.contains("ALIEN ATTACK") -> "MEN IN BLACK Alien Attack"
        upper.contains("E.T. ADVENTURE") || upper.contains("E.T.") -> "E.T. Adventure"
        upper.contains("MINION MAYHEM") -> "Despicable Me Minion Mayhem"
        upper.contains("VILLAIN-CON") || upper.contains("MINION BLAST") -> "Illumination's Villain-Con Minion Blast"
        upper.contains("SIMPSONS RIDE") -> "The Simpsons Ride"
        upper.contains("RIP RIDE ROCKIT") -> "Hollywood Rip Ride Rockit"
        upper.contains("JIMMY FALLON") || upper.contains("RACE THROUGH NEW YORK") -> "Race Through New York Starring Jimmy Fallon"
        upper.contains("FAST & FURIOUS") -> "Fast & Furious - Supercharged"
        upper.contains("HOGWARTS EXPRESS") -> "Hogwarts™ Express – King's Cross Station"
        upper.contains("KANG & KODOS") -> "Kang & Kodos' Twirl 'n' Hurl"
        upper.contains("TROLLS") && upper.contains("ROLLERCOASTER") -> "Trollercoaster"
        upper.contains("PO LIVE") -> "Po Live!"
        else -> cleanName
    }
}

// --- UNIVERSAL ISLANDS OF ADVENTURE ---
private fun normalizeUniversalIslands(upper: String, cleanName: String): String {
    return when {
        upper.contains("HAGRID") -> "Hagrid’s Magical Creatures Motorbike Adventure"
        upper.contains("VELOCICOASTER") -> "Jurassic World VelociCoaster"
        upper.contains("JURASSIC WORLD") && !upper.contains("VELOCICOASTER") -> "Jurassic World"
        upper.contains("RIVER ADVENTURE") -> "Jurassic Park River Adventure"
        upper.contains("FORBIDDEN JOURNEY") -> "Harry Potter and the Forbidden Journey"
        upper.contains("HIPPOGRIFF") -> "Flight of the Hippogriff"
        upper.contains("SPIDER-MAN") -> "The Amazing Adventures of Spider-Man"
        upper.contains("INCREDIBLE HULK") -> "The Incredible Hulk Coaster"
        upper.contains("REIGN OF KONG") || upper.contains("SKULL ISLAND") -> "Skull Island: Reign of Kong"
        upper.contains("DOCTOR DOOM") -> "Doctor Doom's Fearfall"
        upper.contains("RIPSAW FALLS") -> "Dudley Do-Right's Ripsaw Falls"
        upper.contains("BILGE-RAT BARGES") -> "Popeye & Bluto's Bilge-Rat Barges"
        upper.contains("HOGWARTS EXPRESS") -> "Hogwarts™ Express – Hogsmeade Station"
        upper.contains("CAT IN THE HAT") -> "The Cat in the Hat"
        upper.contains("HIGH IN THE SKY") || upper.contains("TROLLEY") -> "High in the Sky Seuss Trolley Train Ride!"
        upper.contains("ONE FISH") || upper.contains("RED FISH") -> "One Fish, Two Fish, Red Fish, Blue Fish"
        upper.contains("CARO-SEUSS-EL") -> "Caro-Seuss-el"
        upper.contains("RAN THE ZOO") -> "If I Ran the Zoo"
        upper.contains("PTERANODON FLYERS") -> "Pteranodon Flyers"
        upper.contains("STORM FORCE") || upper.contains("ACCELATRON") -> "Storm Force Accelatron"
        upper.contains("CAMP JURASSIC") -> "Camp Jurassic"
        upper.contains("ME SHIP") || upper.contains("THE OLIVE") -> "Me Ship, The Olive"
        else -> cleanName
    }
}

// --- SEAWORLD ORLANDO ---
private fun normalizeSeaWorldOrlando(upper: String, cleanName: String): String {
    return when {
        upper.contains("MAKO") -> "Mako"
        upper.contains("MANTA") -> "Manta"
        upper.contains("PIPELINE") -> "Pipeline: The Surf Coaster"
        upper.contains("PENGUIN TREK") -> "Penguin Trek"
        upper.contains("ICE BREAKER") -> "Ice Breaker"
        upper.contains("KRAKEN") -> "Kraken"
        upper.contains("INFINITY FALLS") -> "Infinity Falls"
        upper.contains("JOURNEY TO ATLANTIS") -> "Journey to Atlantis"
        upper.contains("SUPER GROVER") -> "Super Grover's Box Car Racer"
        upper.contains("SOARING BUS") -> "Sesame Street Soaring Bus"
        upper.contains("CHOO CHOO TRAIN") -> "Elmo's Choo Choo Train"
        upper.contains("TOUR BUS") -> "Big Bird's Tour Bus"
        upper.contains("FLOWER TOWER") -> "Abby's Flower Tower"
        upper.contains("SLIMEY'S SLIDER") -> "Slimey's Slider"
        upper.contains("COOKIE DROP") -> "Cookie Drop!"
        upper.contains("SUNNY DAY CAROUSEL") -> "Sunny Day Carousel"
        upper.contains("ANTARCTICA") || upper.contains("EMPIRE OF THE PENGUIN") -> "Antarctica: Empire of the Penguin"
        upper.contains("SHARK ENCOUNTER") -> "Shark Encounter"
        upper.contains("WILD ARCTIC") -> "Wild Arctic"
        upper.contains("SKY TOWER") -> "Sky Tower"
        upper.contains("DOLPHIN COVE") -> "Dolphin Cove"
        upper.contains("STINGRAY LAGOON") -> "Stingray Lagoon"
        upper.contains("MANATEE RESCUE") -> "Manatee Rescue"
        upper.contains("SEA TURTLE THEATER") -> "Sea Turtle Theater"
        upper.contains("EXPEDITION ODYSSEY") || upper.contains("FIRE & ICE") -> "Expedition Odyssey: Fire & Ice"
        upper.contains("ROSITA") || upper.contains("HARMONY HILLS") -> "Rosita's Harmony Hills"
        upper.contains("FLAMINGO PADDLE BOATS") -> "Flamingo Paddle Boats"
        else -> cleanName
    }
}

// --- SILVER DOLLAR CITY ---
private fun normalizeSilverDollarCity(upper: String, cleanName: String): String {
    return when {
        upper.contains("TIME TRAVELER") -> "Time Traveler"
        upper.contains("OUTLAW RUN") -> "Outlaw Run"
        upper.contains("POWDERKEG") || (upper.contains("POWDER") && upper.contains("KEG")) -> "PowderKeg"
        upper.contains("WILDFIRE") -> "Wildfire"
        upper.contains("FIRE IN THE HOLE") -> "Fire in the Hole"
        upper.contains("MYSTIC RIVER FALLS") -> "Mystic River Falls"
        upper.contains("MARVEL CAVE") -> "Marvel Cave"
        upper.contains("THUNDERATION") -> "Thunderation"
        upper.contains("GIANT BARN SWING") -> "The Giant Barn Swing"
        upper.contains("STEAM TRAIN") -> "Frisco Silver Dollar Line Steam Train"
        upper.contains("FLOODED MINE") -> "The Flooded Mine"
        upper.contains("GRAND EXPOSITION COASTER") -> "Grand Exposition Coaster"
        upper.contains("ROYAL TEA PARTY") -> "Royal Tea Party"
        upper.contains("HAPPY FROGS") -> "Happy Frogs"
        upper.contains("WAVE CAROUSEL") -> "Magnificent Wave Carousel"
        upper.contains("ELECTRO SPIN") -> "Electro Spin"
        upper.contains("MIGHTY GALLEON") -> "The Mighty Galleon"
        upper.contains("RACING REGATTA") -> "Racing Regatta"
        upper.contains("WINGS OF WONDER") -> "Wings of Wonder"
        upper.contains("LADYBUGS") -> "Ladybugs"
        upper.contains("ELEPHANT MARCH") -> "Elephant March"
        upper.contains("FIRE SPOTTER") -> "Fire Spotter"
        upper.contains("FIREMAN'S FLYER") -> "Fireman's Flyer"
        upper.contains("UP THE LADDER") -> "Up the Ladder"
        upper.contains("LUCKY'S DIZZY DOGS") || upper.contains("DIZZY DOGS") -> "Lucky's Dizzy Dogs"
        upper.contains("FIRE WAGON FRENZY") -> "Fire Wagon Frenzy"
        upper.contains("HIGH-LOW SILOS") -> "High-Low Silos"
        upper.contains("AMERICAN PLUNGE") -> "American Plunge"
        upper.contains("RIVERBLAST") -> "RiverBlast"
        upper.contains("FIREFALL") -> "FireFall"
        upper.contains("FIREHOUSE PLAY PLACE") -> "FireHouse Play Place"
        upper.contains("HUGO & MARY") -> "Hugo & Mary's Carousel"
        upper.contains("GRANDFATHER'S MANSION") -> "Grandfather's Mansion"
        else -> cleanName
    }
}

// --- DISNEYLAND CALIFORNIA ---
private fun normalizeDisneylandCalifornia(upper: String, cleanName: String): String {
    return when {
        upper.contains("SPACE MOUNTAIN") -> "Space Mountain"
        upper.contains("PIRATES OF THE CARIBBEAN") -> "Pirates of the Caribbean"
        upper.contains("INDIANA JONES") -> "Indiana Jones Adventure"
        upper.contains("HAUNTED MANSION") -> "The Haunted Mansion"
        upper.contains("BIG THUNDER MOUNTAIN") -> "Big Thunder Mountain Railroad"
        upper.contains("RUNAWAY RAILWAY") -> "Mickey & Minnie's Runaway Railway"
        upper.contains("MATTERHORN BOBSLEDS") -> "Matterhorn Bobsleds"
        upper.contains("RISE OF THE RESISTANCE") -> "Star Wars: Rise of the Resistance"
        upper.contains("SMUGGLERS RUN") -> "Millennium Falcon: Smugglers Run"
        upper.contains("GADGETCOASTER") || upper.contains("GADGET'S") -> "Chip 'n' Dale's GADGETcoaster"
        upper.contains("STAR TOURS") -> "Star Tours — The Adventures Continue"
        upper.contains("TIANA") || upper.contains("BAYOU ADVENTURE") -> "Tiana's Bayou Adventure"
        upper.contains("ROGER RABBIT") -> "Roger Rabbit's Car Toon Spin"
        upper.contains("BUZZ LIGHTYEAR") -> "Buzz Lightyear Astro Blasters"
        upper.contains("FINDING NEMO") || upper.contains("SUBMARINE VOYAGE") -> "Finding Nemo Submarine Voyage"
        upper.contains("JUNGLE CRUISE") -> "Jungle Cruise"
        upper.contains("TIKI ROOM") -> "Walt Disney's Enchanted Tiki Room"
        upper.contains("MARK TWAIN") -> "Mark Twain Riverboat"
        upper.contains("COLUMBIA") && (upper.contains("SAILING") || upper.contains("SHIP") || !upper.contains("OIL TOWER")) -> "Sailing Ship Columbia"
        upper.contains("TOM SAWYER") -> "Pirate's Lair on Tom Sawyer Island"
        upper.contains("CASEY JR") -> "Casey Jr. Circus Train"
        upper.contains("STORYBOOK LAND") -> "Storybook Land Canal Boats"
        upper.contains("DUMBO") -> "Dumbo the Flying Elephant"
        upper.contains("MAD TEA PARTY") -> "Mad Tea Party"
        upper.contains("KING ARTHUR CARROUSEL") -> "King Arthur Carrousel"
        upper.contains("WINNIE THE POOH") -> "The Many Adventures of Winnie the Pooh"
        upper.contains("ASTRO ORBITOR") -> "Astro Orbitor"
        upper.contains("MAIN STREET CINEMA") -> "Main Street Cinema"
        upper.contains("DONALD'S DUCK POND") -> "Donald's Duck Pond"
        upper.contains("MINNIE'S HOUSE") -> "Minnie's House"
        upper.contains("MICKEY'S HOUSE") -> "Mickey's House and Meet Mickey Mouse"
        upper.contains("PIXAR SHORT FILM") -> "Pixar Short Film Spotlight"
        upper.contains("SLEEPING BEAUTY CASTLE") -> "Sleeping Beauty Castle Walkthrough"
        upper.contains("MAGICAL LIFE") || (upper.contains("OPERA HOUSE") && upper.contains("WALT DISNEY")) -> "Walt Disney - A Magical Life"
        upper.contains("BLUEY") && upper.contains("FANTASYLAND THEATRE") -> "Bluey's Best Day Ever!"
        upper.contains("RAILROAD") && !upper.contains("STATION") -> "Disneyland Railroad"
        else -> cleanName
    }
}

// --- EPCOT ---
private fun normalizeEpcot(upper: String, cleanName: String): String {
    return when {
        upper.contains("COSMIC REWIND") || (upper.contains("GUARDIANS") && upper.contains("GALAXY")) -> "Guardians of the Galaxy: Cosmic Rewind"
        upper.contains("TEST TRACK") -> "Test Track"
        upper.contains("SOARIN") -> "Soarin' Around the World"
        upper.contains("RATATOUILLE") || upper.contains("REMY") -> "Remy's Ratatouille Adventure"
        upper.contains("FROZEN") -> "Frozen Ever After"
        upper.contains("SPACESHIP EARTH") -> "Spaceship Earth"
        upper.contains("ORANGE MISSION") || (upper.contains("MISSION") && upper.contains("SPACE") && upper.contains("ORANGE")) -> "Mission: SPACE Orange Mission"
        upper.contains("GREEN MISSION") || (upper.contains("MISSION") && upper.contains("SPACE") && upper.contains("GREEN")) -> "Mission: SPACE Green Mission"
        upper.contains("MISSION") && upper.contains("SPACE") -> "Mission: SPACE"
        upper.contains("LIVING WITH THE LAND") -> "Living with the Land"
        upper.contains("NEMO") || upper.contains("THE SEAS") -> "The Seas with Nemo & Friends"
        upper.contains("FIGMENT") || upper.contains("IMAGINATION") -> "Journey Into Imagination with Figment"
        upper.contains("MOANA") || upper.contains("JOURNEY OF WATER") -> "Journey of Water, Inspired by Moana"
        upper.contains("GRAN FIESTA TOUR") -> "Gran Fiesta Tour Starring The Three Caballeros"
        upper.contains("BEAUTY AND THE BEAST") -> "Beauty and the Beast Sing-Along"
        upper.contains("AMERICAN ADVENTURE") -> "The American Adventure"
        upper.contains("AWESOME PLANET") -> "Awesome Planet"
        upper.contains("TURTLE TALK") -> "Turtle Talk with Crush"
        upper.contains("SHORT FILM FESTIVAL") -> "Disney & Pixar Short Film Festival"
        upper.contains("REFLECTIONS OF CHINA") -> "Reflections of China"
        upper.contains("CANADA FAR AND WIDE") -> "Canada Far and Wide in 360°"
        upper.contains("IMPRESSIONS DE FRANCE") -> "Impressions de France"
        else -> cleanName
    }
}

// --- DISNEY CALIFORNIA ADVENTURE ---
private fun normalizeDisneyCaliforniaAdventure(upper: String, cleanName: String): String {
    return when {
        upper.contains("RADIATOR SPRINGS") -> "Radiator Springs Racers"
        upper.contains("MISSION: BREAKOUT") || (upper.contains("GUARDIANS") && upper.contains("BREAKOUT")) -> "Guardians of the Galaxy - Mission: BREAKOUT!"
        upper.contains("WEB SLINGERS") || (upper.contains("SPIDER") && upper.contains("WEB")) -> "WEB SLINGERS: A Spider-Man Adventure"
        upper.contains("INCREDICOASTER") -> "Incredicoaster"
        upper.contains("SOARIN") -> "Soarin' Around the World"
        upper.contains("TOY STORY") && upper.contains("MANIA") -> "Toy Story Midway Mania!"
        upper.contains("PAL-A-ROUND") && upper.contains("SWINGING") && !upper.contains("NON") -> "Pixar Pal-A-Round - Swinging"
        upper.contains("PAL-A-ROUND") && upper.contains("NON-SWINGING") -> "Pixar Pal-A-Round - Non-Swinging"
        upper.contains("GRIZZLY RIVER") -> "Grizzly River Run"
        upper.contains("MONSTERS") && upper.contains("MIKE") -> "Monsters, Inc. Mike & Sulley to the Rescue!"
        upper.contains("LITTLE MERMAID") || upper.contains("ARIEL'S UNDERSEA") -> "The Little Mermaid ~ Ariel's Undersea Adventure"
        upper.contains("MATER") && upper.contains("JUNKYARD") -> "Mater's Junkyard Jamboree"
        upper.contains("LUIGI") && upper.contains("ROLLICKIN") -> "Luigi's Rollickin' Roadsters"
        upper.contains("GOOFY'S SKY SCHOOL") -> "Goofy's Sky School"
        upper.contains("SYMPHONY SWINGS") -> "Silly Symphony Swings"
        upper.contains("EMOTIONAL WHIRLWIND") -> "Inside Out Emotional Whirlwind"
        upper.contains("GOLDEN ZEPHYR") -> "Golden Zephyr"
        upper.contains("JUMPIN' JELLYFISH") -> "Jumpin' Jellyfish"
        upper.contains("ANIMATION ACADEMY") -> "Animation Academy"
        upper.contains("TURTLE TALK") -> "Turtle Talk with Crush"
        upper.contains("RED CAR TROLLEY") -> "Red Car Trolley"
        upper.contains("PHILHARMAGIC") -> "Mickey's PhilharMagic"
        upper.contains("JESSIE") && upper.contains("CAROUSEL") -> "Jessie's Critter Carousel"
        upper.contains("GAMES OF PIXAR PIER") -> "Games of Pixar Pier"
        upper.contains("BAKERY TOUR") -> "The Bakery Tour"
        else -> cleanName
    }
}

// --- MOVIE PARK GERMANY ---
private fun normalizeMovieParkGermany(upper: String, cleanName: String): String {
    return when {
        upper.contains("STAR TREK") -> "Star Trek™: Operation Enterprise"
        upper.contains("STUDIO TOUR") && (upper.contains("MOVIE PARK") || !upper.contains("UNIVERSAL")) -> "Movie Park Studio Tour"
        upper.contains("VAN HELSING") -> "Van Helsing's Factory"
        upper.contains("HIGH FALL") -> "The High Fall"
        upper.contains("AREA 51") -> "Area 51 – Top Secret"
        upper.contains("BANDIT") -> "The Bandit"
        upper.contains("EXCALIBUR") -> "Excalibur – Secrets of the Dark Forest"
        upper.contains("TIME RIDERS") -> "Time Riders"
        upper.contains("MP-XPRESS") || upper.contains("IRON CLAW") -> "Iron Claw"
        upper.contains("CRAZY SURFER") -> "Crazy Surfer"
        upper.contains("SPLAT-O-SPHERE") -> "Splat-O-Sphere"
        upper.contains("RESCUE 112") -> "Rescue 112"
        upper.contains("ADVENTURE TOUR") && !upper.contains("JUMANJI") -> "PAW Patrol - Adventure Tour"
        upper.contains("BACKYARDIGANS") -> "Backyardigans Mission to Mars"
        upper.contains("ZUMA") -> "Zuma's Zoomers"
        upper.contains("SPONGEBOB") -> "SpongeBob Splash Bash"
        upper.contains("FAIRY WORLD") -> "Fairy World Spin"
        upper.contains("AVATAR") -> "Avatar Air Glider"
        upper.contains("NINJA TURTLES") -> "Teenage Mutant Ninja Turtles"
        upper.contains("DORA") && (upper.contains("EXPLORER") || upper.contains("BIG RIVER") || !upper.contains("DORADO")) -> "Dora’s Big River Adventure"
        upper.contains("DIEGO") -> "Diego's Rescue Rider"
        upper.contains("SEA SWING") -> "Sea Swing"
        upper.contains("SANTA MONICA") && upper.contains("WHEEL") -> "Santa Monica Wheel"
        upper.contains("STORMY CRUISE") -> "Stormy Cruise"
        upper.contains("SKYE") -> "Skye's High Flyer"
        else -> cleanName
    }
}

// --- DISNEY'S HOLLYWOOD STUDIOS ---
private fun normalizeHollywoodStudios(upper: String, cleanName: String): String {
    return when {
        upper.contains("VACATION FUN") -> "Vacation Fun (Animated Short)"
        upper.contains("LIGHTNING MCQUEEN") || upper.contains("RACING ACADEMY") -> "Lightning McQueen's Racing Academy"
        upper.contains("VILLAINS") && upper.contains("EVER AFTER") -> "Disney Villains: Unfairly Ever After"
        upper.contains("DISNEY JUNIOR") -> "Disney Junior Play & Dance!"
        upper.contains("RED CARPET DREAMS") -> "Meet Disney Stars at Red Carpet Dreams"
        upper.contains("CELEBRITY SPOTLIGHT") -> "Meet Olaf at Celebrity Spotlight"
        upper.contains("ARIEL") && upper.contains("PRESENTS") -> "Meet Ariel at Walt Disney Presents"
        upper.contains("JOY") && upper.contains("PIXAR") -> "Meet Joy at Pixar Plaza"
        upper.contains("EDNA MODE") -> "Meet Edna Mode at the Edna Mode Experience"
        else -> cleanName
    }
}

// --- HANSA-PARK ---
private fun normalizeHansaPark(upper: String, cleanName: String): String {
    return when {
        upper.contains("KÄRNAN") || upper.contains("KARNAN") || upper.contains("OATH OF KÄRNAN") || upper.contains("SCHWUR DES KÄRNAN") -> "Der Schwur des Kärnan"
        upper.contains("NOVGOROD") || upper.contains("FLUCH VON NOVGOROD") || upper.contains("ESCAPE OF NOVGOROD") -> "Fluch von Novgorod"
        upper.contains("HIGHLANDER") -> "Highlander"
        upper.contains("NESSIE") -> "Nessie"
        upper.contains("STÖRTEBEKER") || upper.contains("STORTEBEKER") -> "Störtebekers Kaperfahrt"
        upper.contains("CRAZY MINE") -> "Crazy Mine"
        upper.contains("MIDGARD") || upper.contains("SCHLANGE VON MIDGARD") || upper.contains("MIDGARD SERPENT") -> "Die Schlange von Midgard"
        upper.contains("KÄRNAPULTEN") || upper.contains("KARNAPULTEN") -> "Kärnapulten"
        upper.contains("ROYAL SCOTSMAN") || upper.contains("RASENDER ROLAND") -> "Royal Scotsman"
        upper.contains("KLEINE ZAR") || upper.contains("LITTLE TSAR") -> "Kleine Zar"
        upper.contains("SUPER-SPLASH") || upper.contains("SUPER SPLASH") -> "Super-Splash"
        upper.contains("WILDWASSERFAHRT") || (upper.contains("WILD WATER") && upper.contains("PIKE")) -> "Wildwasserfahrt"
        upper.contains("AWILDA") && (upper.contains("ABENTEUER") || upper.contains("ADVENTURE")) -> "Awilda's Abenteuerfahrt"
        upper.contains("AWILDA") && (upper.contains("AUSGUCK") || upper.contains("LOOKOUT")) -> "Awilda's Ausguck"
        upper.contains("FLIEGENDER HAI") || upper.contains("FLYING SHARK") -> "Fliegender Hai"
        upper.contains("WELLENREITER") || upper.contains("WAVE RIDER") -> "Wellenreiter"
        upper.contains("KOGGENFAHRT") || upper.contains("COG SHIP") -> "Koggenfahrt"
        upper.contains("BARCOS DE CHOQUE") || upper.contains("BUMPER BOATS") -> "Barcos de Choque"
        upper.contains("PONY POST") || upper.contains("PONY EXPRESS") -> "Pony Post"
        upper.contains("BLUMENMEER") || upper.contains("FLOWER MAGIC") -> "Blumenmeer-Bootsfahrt"
        upper.contains("LIVINGSTONE") || upper.contains("SAFARI-FLUG") || upper.contains("SAFARI-FLIGHT") -> "Dr. Livingstone's Safari-Flug"
        upper.contains("KIDDIE-CAMP") || upper.contains("MINI-AUTOS") || upper.contains("BEACH TRUCKS") -> "Kiddie-Camp / Mini-Autos"
        upper.contains("HOLSTEIN") -> "Holstein-Turm"
        upper.contains("EXPRESS") -> "Hansa-Park Express"
        upper.contains("HANSE-FLIEGER") || upper.contains("HANSE FLIEGER") || upper.contains("HANSA SWING") -> "Hanse-Flieger"
        upper.contains("WIKINGER-BOOTSFAHRT") || upper.contains("VIKING BOAT") -> "Wikinger-Bootsfahrt"
        upper.contains("ODYSSEUS") -> "Odysseus Meerfahrt"
        upper.contains("PIRATENSPEKTAKEL") -> "Piratenspektakel"
        upper.contains("FONDACO") -> "Fondaco dei Tedeschi"
        upper.contains("MINI-CARROUSEL") || upper.contains("CARROUSEL BALTIQUE") -> "Mini-Carrousel"
        upper.contains("BÄREN-CAMP") || upper.contains("BAREN-CAMP") -> "Bären-Camp"
        upper.contains("SOMERSET") -> "1903 Somerset Traffic"
        upper.contains("ANIMAL BABIES") || upper.contains("TIERKINDER") -> "Die Tierkinder vom Peterhof"
        upper.contains("BARRACUDA") -> "Barracuda Slide"
        upper.contains("EINAR") || upper.contains("FJORD") -> "Einars Fjordfahrt"
        upper.contains("ELIN") || upper.contains("LUFTREISE") -> "Elins Luftreise"
        upper.contains("FLYING ORCAS") || upper.contains("ORCAS") -> "Flying Orcas"
        upper.contains("INDIAN RIVER") -> "Indian River"
        upper.contains("LUFTIKUS") -> "Luftikus"
        upper.contains("POW WOW") -> "Pow Wow"
        upper.contains("SAFARI") -> "Safari-Jeeps"
        upper.contains("SPACE SCOOTER") -> "Space Scooter"
        upper.contains("STORMY DRAGON") || upper.contains("DRACHENBOOTE") -> "Sturmfahrt der Drachenboote"
        upper.contains("SWING BOAT") || upper.contains("SCHIFFSCHAUKEL") -> "Schiffschaukel"
        upper.contains("PETERHOF TOWER") || upper.contains("TURM VOM PETERHOF") -> "Turm vom Peterhof"
        upper.contains("CORNWALL") -> "Cornwall Coaster"
        else -> cleanName
    }
}

// --- PAULTONS PARK ---
private fun normalizePaultonsPark(upper: String, cleanName: String): String {
    return when {
        upper.contains("STORM CHASER") -> "Storm Chaser"
        upper.contains("CYCLONATOR") -> "Cyclonator"
        upper.contains("FARMHOUSE FLYER") || upper.contains("FARMYARD FLYER") -> "Farmhouse Flyer"
        upper.contains("AL'S AUTO") || upper.contains("AUTO ACADEMY") -> "Al's Auto Academy"
        upper.contains("TREKKING TRACTORS") -> "Trekking Tractors"
        upper.contains("WINDMILL TOWERS") -> "Windmill Towers"
        upper.contains("JUNKYARD JUNCTION") -> "Junkyard Junction"
        upper.contains("FLIGHT OF THE PTEROSAUR") -> "Flight of the Pterosaur"
        upper.contains("VELOCIRAPTOR") -> "Velociraptor"
        upper.contains("DINO CHASE") -> "Dino Chase"
        upper.contains("DINO TOUR") || upper.contains("DINOSAUR TOUR") -> "Dino Tour Co."
        upper.contains("TEMPLE HEIGHTS") -> "Temple Heights"
        upper.contains("BOULDER DASH") || upper.contains("THE BOULDER DASH") -> "The Boulder Dash"
        upper.contains("LITTLE EXPLORERS") -> "Little Explorers Adventure Play"
        upper.contains("PEPPA") && upper.contains("BALLOON") -> "Peppa's Big Balloon Ride"
        upper.contains("GEORGE") && upper.contains("DINOSAUR") -> "George's Dinosaur Adventure"
        upper.contains("DADDY PIG") -> "Daddy Pig's Car Ride"
        upper.contains("GRAMPY RABBIT") && upper.contains("SAILING") -> "Grampy Rabbit's Sailing Club"
        upper.contains("MISS RABBIT") || upper.contains("HELICOPTER") -> "Miss Rabbit's Helicopter Flight"
        upper.contains("QUEEN") && upper.contains("COACH") -> "Queen's Flying Coach Ride"
        upper.contains("GRANDPA PIG") && upper.contains("TRAIN") -> "Grandpa Pig's Little Train"
        upper.contains("GRANDPA PIG") && upper.contains("BOAT") -> "Grandpa Pig's Boat Trip"
        upper.contains("GRAMPY RABBIT") && upper.contains("SPLASH") -> "Grampy Rabbit's Splash Park"
        upper.contains("WINDY CASTLE") -> "Windy Castle"
        upper.contains("SPACESHIP PLAYZONE") || upper.contains("GEORGE'S SPACESHIP") -> "George's Spaceship Playzone"
        upper.contains("MUDDY PUDDLES") -> "Muddy Puddles"
        upper.contains("PEPPA PIG'S HOUSE") || upper.contains("PEPPA'S HOUSE") -> "Peppa Pig's House"
        upper.contains("CAT-O-PILLAR") || upper.contains("CAT O PILLAR") || upper.contains("CATOPILLAR") -> "Cat-O-Pillar Coaster"
        upper.contains("PROFESSOR BLAST") || upper.contains("EXPEDITION EXPRESS") -> "Professor Blast's Expedition Express"
        upper.contains("BEASTIE BURROW") -> "Beastie Burrow"
        upper.contains("VOLKIE") -> "Volkie's Coaster"
        upper.contains("COBRA") -> "Cobra"
        upper.contains("EDGE") -> "Edge"
        upper.contains("MAGMA") -> "Magma"
        upper.contains("RAGING RIVER") || upper.contains("LOG FLUME") -> "Raging River Log Flume"
        upper.contains("BUFFALO FALLS") -> "Buffalo Falls"
        upper.contains("VIKINGS") -> "Vikings River Splash"
        upper.contains("RIO GRANDE") -> "Rio Grande Train"
        upper.contains("DRAGON ROUNDABOUT") -> "Dragon Roundabout"
        upper.contains("SEAL FALLS") -> "Seal Falls"
        upper.contains("SKY SWINGS") || upper.contains("SKY SWINGER") -> "Sky Swings"
        upper.contains("WATER KINGDOM") -> "Water Kingdom"
        upper.contains("VICTORIAN CAROUSEL") -> "Victorian Carousel"
        upper.contains("GHOSTLY MANOR") -> "Ghostly Manor"
        upper.contains("VILD SWING") -> "Vild Swing"
        upper.contains("RAVEN") -> "Raven"
        upper.contains("DRAKON") -> "Drakon"
        upper.contains("SPLASH LAGOON") -> "Splash Lagoon"
        upper.contains("DIGGER") -> "Digger Ride"
        upper.contains("VIKING BOATS") -> "Viking Boats"
        upper.contains("GO KARTS") -> "Go Karts"
        upper.contains("4D CINEMA") -> "4D Cinema"
        upper.contains("KONTIKI") -> "Kontiki"
        upper.contains("PIRATE SHIP") -> "Pirate Ship"
        upper.contains("TEA CUP") || upper.contains("TEACUP") -> "Tea Cup Ride"
        upper.contains("WILD LANDS") -> "Wild Lands"
        upper.contains("PENGUIN") -> "Penguin Enclosure"
        else -> cleanName
    }
}

// --- BLACKPOOL PLEASURE BEACH ---
private fun normalizeBlackpool(upper: String, cleanName: String): String {
    return when {
        upper.contains("BIG ONE") -> "The Big One"
        upper.contains("ICON") -> "ICON"
        upper.contains("ENSO") || upper.contains("ENSŌ") -> "Ensō"
        upper.contains("VALHALLA") -> "Valhalla"
        upper.contains("REVOLUTION") -> "Revolution"
        upper.contains("INFUSION") -> "Infusion"
        upper.contains("GRAND NATIONAL") -> "Grand National"
        upper.contains("BIG DIPPER") -> "Big Dipper"
        upper.contains("STEEPLECHASE") -> "Steeplechase"
        upper.contains("LAUNCH PAD") || upper.contains("ICE BLAST") -> "Launch Pad"
        upper.contains("DERBY RACER") -> "Derby Racer"
        upper.contains("DODGEMS") -> "Dodgems"
        upper.contains("SKYFORCE") || upper.contains("RED ARROWS") -> "Red Arrows Skyforce"
        upper.contains("AVATAR AIRBENDER") || upper.contains("AIRBENDER") -> "Avatar Airbender"
        upper.contains("NICKELODEON STREAK") -> "Nickelodeon Streak"
        upper.contains("WALLACE") || upper.contains("THRILL-O-MATIC") || upper.contains("THRILL O MATIC") -> "Wallace & Gromit's Thrill-O-Matic"
        upper.contains("HIRAM") || upper.contains("FLYING MACHINES") -> "Sir Hiram Maxim's Flying Machines"
        upper.contains("ALICE") -> "Alice in Wonderland"
        upper.contains("GHOST TRAIN") -> "Ghost Train"
        upper.contains("RIVER CAVES") -> "River Caves"
        upper.contains("RUGRATS") || upper.contains("LOST RIVER") -> "Rugrats Lost River"
        upper.contains("AVALANCHE") -> "Avalanche"
        upper.contains("KRUSTY KRAB") || upper.contains("ORDER UP") -> "Krusty Krab Order Up"
        upper.contains("SPONGEBOB") || upper.contains("SPLASH BASH") -> "SpongeBob's Splash Bash"
        upper.contains("BLUE FLYER") -> "Blue Flyer"
        upper.contains("DORA") -> "Dora's World Voyage"
        upper.contains("DIEGO") -> "Diego's Rainforest Rescue"
        upper.contains("FAIRY WORLD") || upper.contains("TAXI SPIN") -> "Fairy World Taxi Spin"
        upper.contains("BIKINI BOTTOM") || upper.contains("BUS TOUR") -> "Bikini Bottom Bus Tour"
        upper.contains("WONDER PETS") || upper.contains("CIRCUS BOUNCE") -> "Wonder Pets Big Circus Bounce"
        upper.contains("GALLOPERS") || upper.contains("THOMPSON CAROUSEL") -> "Gallopers / Thompson Carousel"
        upper.contains("STOBART") || upper.contains("CONVOY") -> "Eddie Stobart Convoy Ride"
        upper.contains("EXPRESS") && (upper.contains("PLEASURE") || upper.contains("BEACH")) -> "Pleasure Beach Express"
        upper.contains("ALPINE RALLYE") || upper.contains("RALLYE") -> "Alpine Rallye"
        upper.contains("BACKYARDIGANS") -> "Backyardigans Pirate Treasure"
        upper.contains("CHINESE PUZZLE") || upper.contains("MAZE") -> "Chinese Puzzle Maze"
        upper.contains("IMPOSSIBLE") -> "Impossible"
        upper.contains("AVIKTAS") -> "Aviktas"
        else -> cleanName
    }
}

// --- ATTRACTIEPARK TOVERLAND ---
private fun normalizeToverland(upper: String, cleanName: String): String {
    return when {
        upper.contains("FENIX") || upper.contains("FĒNIX") -> "Fēnix"
        upper.contains("PIXARUS") -> "Pixarus"
        upper.contains("DRAGONWATCH") -> "Dragonwatch"
        upper.contains("MERLIN") -> "Merlin's Quest"
        upper.contains("GARDEN TOUR") -> "Garden Tour"
        upper.contains("JUMPING JUJU") || upper.contains("JUJU") -> "Jumping Juju"
        upper.contains("TROY") -> "Troy"
        upper.contains("SCORPIOS") -> "Scorpios"
        upper.contains("PAARDEN") -> "Paarden van Ithaka"
        upper.contains("DJENGU") -> "Djengu River"
        upper.contains("WERVELWIND") || upper.contains("D'N WERVELWIND") -> "D'n Wervelwind"
        upper.contains("TOLLY MOLLY") -> "Tolly Molly"
        upper.contains("COCO PAULTJE") -> "Coco Paultje"
        upper.contains("DWERVELKRING") || upper.contains("DWERVELKOLDER") -> "Dwervelkolder"
        upper.contains("EXPEDITION ZORK") || upper.contains("ZORK") -> "Expedition Zork"
        upper.contains("BOOSTER BIKE") -> "Booster Bike"
        upper.contains("MAXIMUS") || upper.contains("BLITZ BAHN") -> "Maximus' Blitz Bahn"
        upper.contains("VILLA FIASKO") || upper.contains("FIASKO") -> "Villa Fiasko"
        upper.contains("WIRBELBAUM") -> "Wirbelbaum"
        upper.contains("TOOS") || upper.contains("TOOS-EXPRESS") -> "Toos-Express"
        upper.contains("APPELCARROUSEL") -> "Appelcarrousel"
        upper.contains("DJUMBO") -> "Djumbo"
        upper.contains("THEEKOPJES") -> "Theekopjes"
        upper.contains("MORREL BOOT") -> "Morrel Boot"
        upper.contains("SIM SA LA SWING") || upper.contains("SIMSALA") -> "Sim sa La Swing"
        upper.contains("DRAKENSLANGEN") -> "Drakenslangen"
        upper.contains("TOVERHUIS") -> "Toverhuis"
        upper.contains("KLIMHOED") -> "Klimhoed"
        upper.contains("DOOLHOF") -> "Doolhof"
        upper.contains("MAGISTRALIS") -> "Magistralis' Magic Store"
        upper.contains("WATERFESTIJN") -> "Waterfestijn"
        upper.contains("KLETTERABENTEUER") -> "Kletterabenteuer"
        upper.contains("LITTLE DRAGONS") -> "Little Dragons"
        upper.contains("JUMPING JUNA") || upper.contains("JUNA") -> "Jumping Juna"
        upper.contains("SIM SA LA KLIM") -> "Sim sa la Klim"
        upper.contains("KARUSSELL") -> "Karussell"
        upper.contains("KLOKHUIS") -> "Klokhuis"
        upper.contains("TOVERTUIN") -> "Tovertuin"
        upper.contains("DWAALHOF") -> "Dwaalhof"
        upper.contains("MORRELS TRUCKJES") || upper.contains("TRUCKJES") -> "Morrels Truckjes"
        upper.contains("EXPLORIA MAGICA") -> "Exploria Magica"
        upper.contains("VLIEGEND TAPIJT") -> "Vliegend Tapijt"
        upper.contains("WATERDWARF ALLEY") -> "Waterdwarf Alley"
        upper.contains("VILLA TOVERHOED") -> "Villa Toverhoed"
        upper.contains("ALPENRUTSCHE") -> "Alpenrutsche"
        upper.contains("COCO BOLO") -> "Coco Bolo"
        upper.contains("SPEELKASTEEL") -> "Speelkasteel"
        upper.contains("FORT BOREAS") -> "Fort Boreas"
        upper.contains("DJINN") -> "Djinn"
        upper.contains("WAKU WAKU") -> "Waku Waku"
        else -> cleanName
    }
}

// --- BELLEWAERDE ---
private fun normalizeBellewaerde(upper: String, cleanName: String): String {
    return when {
        upper.contains("HOUDINI") -> "Het Huis Van Houdini"
        upper.contains("PIRATENBOOT") || upper.contains("PIRATE") -> "Piratenboot"
        upper.contains("4D-CINEMA") || upper.contains("4D CINEMA") || upper.contains("BIGFOOT") -> "4D-Cinema"
        upper.contains("BIG CHUTE") -> "Big Chute"
        upper.contains("NIAGARA") || upper.contains("RIVER SPLASH") -> "Niagara"
        upper.contains("RIO DO CAFÉ") || upper.contains("RIO DO CAFE") -> "Rio Do Café"
        upper.contains("RIO DO CACAO") -> "Rio Do Cacao"
        upper.contains("BRAZILIAN BUGGIES") -> "Brazilian Buggies"
        upper.contains("SEESAW SWING") -> "Seesaw Swing"
        upper.contains("TIMBER TRAIL") -> "Timber Trail"
        upper.contains("AMAZONIA") -> "Amazonia"
        upper.contains("WAKALA") -> "Wakala"
        upper.contains("DAWSON DUEL") -> "Dawson Duel"
        upper.contains("SCREAMING EAGLE") -> "Screaming Eagle"
        upper.contains("BENGAL RAPID RIVER") -> "Bengal Rapid River"
        upper.contains("BENGAL EXPRESS") -> "Bengal Express"
        upper.contains("EL VOLADOR") -> "El Volador"
        upper.contains("EL TORO") -> "El Toro"
        upper.contains("BOOMERANG") -> "Boomerang"
        upper.contains("HURACAN") -> "Huracan"
        upper.contains("HAMPI PLAYGROUND") -> "Hampi Playground"
        upper.contains("HAMPI") -> "Hampi"
        upper.contains("PALENDORP") -> "Palendorp"
        upper.contains("KIKKER") -> "Kikker"
        upper.contains("VLINDERS") -> "Vlinders"
        upper.contains("DANSENDE BALLONNEN") -> "Dansende Ballonnen"
        upper.contains("GEKKE KOETS") -> "Gekke Koets"
        upper.contains("PSSSHT STATION") -> "Psssht Station"
        upper.contains("KOFFIETASSEN") -> "Koffietassen"
        upper.contains("FLYING CARROUSEL") -> "Flying Carrousel"
        upper.contains("CARROUSEL") -> "Carrousel"
        upper.contains("PETER PAN") -> "Peter Pan"
        upper.contains("MINIRAD") -> "Minirad"
        upper.contains("TUFF-TUFF") || upper.contains("TUFF TUFF") -> "Tuff-Tuff"
        upper.contains("EXPRESSTREIN") -> "Expresstrein"
        upper.contains("JUNGLE MISSION") -> "Jungle Mission"
        else -> cleanName
    }
}

// --- LISEBERG ---
private fun normalizeLiseberg(upper: String, cleanName: String): String {
    return when {
        upper.contains("GASTEN") || upper.contains("SPÖKHOTELLET") || upper.contains("SPOKHOTELLET") -> "Spökhotellet Gasten"
        upper.contains("SEVEN") -> "Seven"
        upper.contains("SKOGEN") -> "Skogen"
        upper.contains("VINDEN") -> "Vinden"
        upper.contains("ZOMBIE") -> "Zombie"
        upper.contains("FLUMERIDE") -> "FlumeRide"
        upper.contains("KÅLLERADO") || upper.contains("KALLERADO") -> "Kållerado"
        upper.contains("UNDERLANDET") -> "Underlandet"
        upper.contains("LISEBERGBANAN") -> "Lisebergbanan"
        upper.contains("LISEBERGSHJULET") -> "Lisebergshjulet"
        upper.contains("ATMOSFEAR") -> "AtmosFear"
        upper.contains("VALKYRIA") -> "Valkyria"
        upper.contains("HELIX") -> "Helix"
        upper.contains("RABALDER") -> "Rabalder"
        upper.contains("BALDER") -> "Balder"
        upper.contains("LOKE") -> "Loke"
        upper.contains("AEROSPIN") -> "AeroSpin"
        upper.contains("UPPSWINGET") -> "Uppswinget"
        upper.contains("HANGHAI") -> "Hanghai"
        upper.contains("KRAFTVERKET") -> "Kraftverket"
        upper.contains("LUNA") -> "Luna"
        upper.contains("STORMVÅG") || upper.contains("STORMVAG") -> "Stormvåg"
        upper.contains("TEMPUS") -> "Tempus"
        upper.contains("TURBO") -> "Turbo"
        upper.contains("JUKEBOX") -> "JukeBox"
        upper.contains("SLÄNGGUNGAN") || upper.contains("SLANGGUNGAN") -> "Slänggungan"
        upper.contains("RABALDER") -> "Rabalder"
        upper.contains("STAMPBANAN") -> "Stampbanan"
        upper.contains("HÖGSPÄNNINGEN") || upper.contains("HOGSPANNINGEN") -> "Högspänningen"
        upper.contains("HISSNINGEN") -> "Hissningen"
        upper.contains("CYKLONEN") -> "Cyklonen"
        upper.contains("FISKETUREN") -> "Fisketuren"
        upper.contains("KAFFEKOPPEN") -> "Kaffekoppen"
        upper.contains("KANINLANDSBANAN") -> "Kaninlandsbanan"
        upper.contains("LILLA LOTS") -> "Lilla Lots"
        upper.contains("SKEPP") -> "Skepp o' skoj"
        upper.contains("MOROTSRESAN") -> "Morotsresan"
        upper.contains("BLOMSTERKARUSELLEN") -> "Blomsterkarusellen"
        upper.contains("FARFARS BIL") -> "Farfars Bil"
        upper.contains("FLYGIS") -> "Flygis"
        upper.contains("HOPPALÅNG") || upper.contains("HOPPALANG") -> "Hoppalång"
        upper.contains("BARNENS PARADIS") -> "Barnens paradis"
        else -> cleanName
    }
}

// --- CANADA'S WONDERLAND ---
private fun normalizeCanadaWonderland(upper: String, cleanName: String): String {
    return when {
        upper.contains("ALPENFURY") -> "AlpenFury"
        upper.contains("LEVIATHAN") -> "Leviathan"
        upper.contains("YUKON STRIKER") || upper.contains("YUKON") -> "Yukon Striker"
        upper.contains("BEHEMOTH") -> "Behemoth"
        upper.contains("FLIGHT DECK") -> "Flight Deck"
        upper.contains("TIME WARP") -> "Time Warp"
        upper.contains("VORTEX") -> "Vortex"
        upper.contains("MIGHTY CANADIAN MINEBUSTER") || upper.contains("MINEBUSTER") -> "Mighty Canadian Minebuster"
        upper.contains("WILDE BEAST") -> "Wilde Beast"
        upper.contains("THE BAT") || upper.contains("BAT") -> "The Bat"
        upper.contains("DRAGON FYRE") -> "Dragon Fyre"
        upper.contains("BACKLOT STUNT COASTER") || upper.contains("BACKLOT") -> "Backlot Stunt Coaster"
        upper.contains("THE FLY") -> "The Fly"
        upper.contains("THUNDER RUN") -> "Thunder Run"
        upper.contains("SILVER STREAK") -> "Silver Streak"
        upper.contains("GHOSTER COASTER") -> "Ghoster Coaster"
        upper.contains("SNOOPY'S RACING RAILWAY") || upper.contains("SNOOPY’S RACING") || upper.contains("RACING RAILWAY") -> "Snoopy's Racing Railway"
        upper.contains("TAXI JAM") -> "Taxi Jam"
        upper.contains("DROP TOWER") -> "Drop Tower"
        upper.contains("PSYCLONE") -> "Psyclone"
        upper.contains("SLEDGE HAMMER") -> "Sledge Hammer"
        upper.contains("SHOCKWAVE") -> "Shockwave"
        upper.contains("RIPTIDE") -> "Riptide"
        upper.contains("NIGHT MARES") -> "Night Mares"
        upper.contains("THE CRYPT") || upper.contains("CRYPT") -> "The Crypt"
        upper.contains("KRACHENWAGEN") -> "Krachenwagen"
        upper.contains("WINDSEEKER") -> "WindSeeker"
        upper.contains("TUNDRA TWISTER") || upper.contains("TUNDRA") -> "Tundra Twister"
        upper.contains("LUMBERJACK") -> "Lumberjack"
        upper.contains("SOARING TIMBERS") -> "Soaring Timbers"
        upper.contains("SKYHAWK") -> "Skyhawk"
        upper.contains("SWING OF THE CENTURY") -> "Swing of the Century"
        upper.contains("VIKING'S RAGE") || upper.contains("VIKING") -> "Viking's Rage"
        upper.contains("KLOCKWERKS") -> "Klockwerks"
        upper.contains("SPINOVATOR") -> "Spinovator"
        upper.contains("FLYING CANOES") -> "Flying Canoes"
        upper.contains("TIMBERWOLF FALLS") -> "Timberwolf Falls"
        upper.contains("WHITE WATER CANYON") -> "White Water Canyon"
        upper.contains("BOO BLASTERS") -> "Boo Blasters on Boo Hill"
        upper.contains("GUARDIAN") || upper.contains("WONDER MOUNTAIN'S GUARDIAN") -> "Wonder Mountain's Guardian"
        upper.contains("ANTIQUE CARROUSEL") -> "Antique Carrousel"
        upper.contains("CHARACTER CARROUSEL") -> "Character Carrousel"
        upper.contains("SWAN LAKE") -> "Swan Lake"
        upper.contains("KIDZVILLE STATION") -> "KidZville Station"
        upper.contains("FLYING EAGLES") -> "Flying Eagles"
        upper.contains("JOKEY'S JALOPIES") || upper.contains("JOKEYS JALOPIES") -> "Jokey's Jalopies"
        upper.contains("PEANUTS") && upper.contains("500") -> "Peanuts 500"
        upper.contains("SLINGSHOT") -> "SlingShot"
        upper.contains("SNOOPY'S REVOLUTION") || upper.contains("SNOOPY’S REVOLUTION") || upper.contains("REVOLUTION") -> "Snoopy's Revolution"
        upper.contains("SPEED CITY") || upper.contains("RACEWAY") -> "Speed City Raceway"
        upper.contains("SWING TIME") -> "Swing Time"
        upper.contains("TREETOP ADVENTURE") -> "Treetop Adventure"
        upper.contains("WOODSTOCK WHIRLYBIRDS") || upper.contains("WOODSTOCK") -> "Woodstock Whirlybirds"
        upper.contains("BARRACUDA BLASTER") -> "Barracuda Blaster"
        upper.contains("BLACK HOLE") -> "Black Hole"
        upper.contains("CARNEVIL") -> "CarnEvil"
        upper.contains("CORNSTALKERS") -> "Cornstalkers"
        upper.contains("DARK RIDE") -> "Dark Ride"
        upper.contains("DEMONS OF THE DEEP") -> "Demons of the Deep"
        upper.contains("GATES OF TERROR") -> "Gates of Terror"
        upper.contains("KINGDOM OF CARNAGE") -> "Kingdom of Carnage"
        upper.contains("LAKESIDE LAGOON POOL") -> "Lakeside Lagoon Pool"
        upper.contains("LAKESIDE LAGOON SLIDES") -> "Lakeside Lagoon Slides"
        upper.contains("LAZY RIVER") -> "Lazy River"
        upper.contains("MOOSEHORN FALLS") -> "Moosehorn Falls"
        upper.contains("MOUNTAIN BAY CLIFFS") -> "Mountain Bay Cliffs"
        upper.contains("MUSKOKA PLUNGE") -> "Muskoka Plunge"
        upper.contains("NECROPOLIS") -> "Necropolis"
        upper.contains("PUMPHOUSE") -> "Pumphouse"
        upper.contains("SPIRIT MANOR") -> "Spirit Manor"
        upper.contains("SPLASH STATION") -> "Splash Station"
        upper.contains("SPRAYGROUND") -> "Sprayground"
        upper.contains("STREETS OF THE UNDEAD") -> "Streets of the Undead"
        upper.contains("SUPER SOAKER") -> "Super Soaker"
        upper.contains("THE CONJURING") -> "The Conjuring: Beyond Fear"
        upper.contains("THE DAREDEVILER") || upper.contains("DAREDEVILER") -> "The DareDeviler"
        upper.contains("THE PLUNGE") -> "The Plunge"
        upper.contains("THE RUINS") -> "The Ruins"
        upper.contains("TRICK-OR-TREAT") || upper.contains("TRICK OR TREAT") -> "Trick-or-Treat Street"
        upper.contains("TYPHOON") -> "Typhoon"
        upper.contains("WATERWAYS") -> "Waterways"
        upper.contains("WHIRLWINDS") -> "Whirlwinds"
        upper.contains("WHITE WATER BAY") -> "White Water Bay"
        upper.contains("WICKED HOLLOW") -> "Wicked Hollow"
        else -> cleanName
    }
}

private val COMBINING_DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
private val BRACKET_TAG_REGEX = Regex("\\[.*?]")
private val NON_ALPHANUMERIC_REGEX = Regex("[^a-z0-9]+")

/**
 * Clave canónica normalizada compartida entre Android y los scripts de Node.js
 * (sin tildes, sin símbolos ™/®/©, sin puntuación y segura para claves de mapa en Firestore).
 */
fun normalizeRideKey(rawName: String): String {
    if (rawName.isBlank()) return ""
    val withoutTags = rawName.replace(BRACKET_TAG_REGEX, " ")
    val decomposed = Normalizer.normalize(withoutTags, Normalizer.Form.NFD)
    val ascii = decomposed.replace(COMBINING_DIACRITICS_REGEX, "")
    return ascii
        .lowercase(Locale.ROOT)
        .replace(NON_ALPHANUMERIC_REGEX, " ")
        .trim()
}

/**
 * Devuelve una lista ordenada y sin duplicados de claves candidatas para emparejar una atracción
 * entre ThemeParks.wiki, Coasterpedia, Wikidata y park.fan.
 */
fun buildRideMatchCandidates(rawName: String, park: ThemePark? = null): List<String> {
    val candidates = LinkedHashSet<String>()
    val rawKey = normalizeRideKey(rawName)
    if (rawKey.isNotEmpty()) candidates.add(rawKey)
    val simplifiedKey = normalizeRideKey(simplifyRideName(rawName, park))
    if (simplifiedKey.isNotEmpty()) candidates.add(simplifiedKey)
    return candidates.toList()
}




