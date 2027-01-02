package com.ljcf.queuehub.data

import com.ljcf.queuehub.ui.MapPOI
import com.ljcf.queuehub.ui.POIType
import org.osmdroid.util.GeoPoint
import java.util.Locale
import kotlin.math.roundToInt

object RideFilterHelper {

    data class RideSpecs(
        val zone: String,
        val minAcc: Int = 0,    // Mínimo acompañado (cm)
        val minSolo: Int = 0,   // Mínimo solo (cm)
        val max: Int? = null,   // Máximo (cm)
        val isWater: Boolean = false
    )

    private fun getSpecs(park: ThemePark, rideName: String): RideSpecs? {
        val upper = rideName.uppercase()
        return when (park) {
            ThemePark.WARNER -> when {
                // --- HOLLYWOOD BOULEVARD ---
                upper.contains("HOLLYWOOD") -> RideSpecs("Hollywood Boulevard", 0, 0)
                upper.contains("STAR DINER") -> RideSpecs("Hollywood Boulevard", 0, 0)
                upper.contains("STUDIO CAFE") -> RideSpecs("Hollywood Boulevard", 0, 0)
                upper.contains("DEPARTMENT STORE") -> RideSpecs("Hollywood Boulevard", 0, 0)
                upper.contains("VALENTINE") -> RideSpecs("Hollywood Boulevard", 0, 0)
                upper.contains("TEATRO HOLLYWOOD") -> RideSpecs("Hollywood Boulevard", 0, 0)

                // --- DC SUPER HEROES WORLD ---
                upper.contains("GOTHAM CITY ESCAPE") -> RideSpecs("DC Super Heroes World", 140, 140, 196)
                upper.contains("SUPERMAN") -> RideSpecs("DC Super Heroes World", 132, 132)
                upper.contains("ARKHAM") -> RideSpecs("DC Super Heroes World", 132, 132)
                upper.contains("ENIGMA") -> RideSpecs("DC Super Heroes World", 132, 132, 195)
                upper.contains("LEX LUTHOR") -> RideSpecs("DC Super Heroes World", 140, 140, 195)
                upper.contains("JOKER") && upper.contains("CHOQUE") -> RideSpecs("DC Super Heroes World", 105, 140)
                upper.contains("CRIME ALLEY") -> RideSpecs("DC Super Heroes World", 140, 140)
                upper.contains("DIONESIUM") -> RideSpecs("DC Super Heroes World", 0, 0)

                // --- MOVIE WORLD STUDIOS ---
                upper.contains("STUNT FALL") || upper.contains("STUNTFALL") -> RideSpecs("Movie World Studios", 137, 137, 195)
                upper.contains("HOTEL EMBRUJADO") -> RideSpecs("Movie World Studios", 90, 120)
                upper.contains("CINE TOUR") -> RideSpecs("Movie World Studios", 0, 100)
                upper.contains("IT EXPERIENCE") -> RideSpecs("Movie World Studios", 140, 140)
                upper.contains("MONJA") -> RideSpecs("Movie World Studios", 140, 140)
                upper.contains("HUNT CLUB") -> RideSpecs("Movie World Studios", 140, 140)

                // --- OLD WEST TERRITORY ---
                upper.contains("COASTER-EXPRESS") || upper.contains("COASTER EXPRESS") -> RideSpecs("Old West Territory", 121, 121, 197)
                upper.contains("RÍO BRAVO") || upper.contains("RIO BRAVO") -> RideSpecs("Old West Territory", 100, 120, 197, isWater = true)
                upper.contains("CATARATAS SALVAJES") -> RideSpecs("Old West Territory", 100, 122, 197, isWater = true)
                upper.contains("CARROS DE LA MINA") -> RideSpecs("Old West Territory", 120, 120)
                upper.contains("WARREN") || upper.contains("EXPEDIENTES") -> RideSpecs("Old West Territory", 140, 140)
                upper.contains("LLORONA") -> RideSpecs("Old West Territory", 140, 140)
                upper.contains("GHOST TOWN") -> RideSpecs("Old West Territory", 0, 0)

                // --- CARTOON VILLAGE ---
                upper.contains("CORRECAMINOS") -> RideSpecs("Cartoon Village", 100, 130)
                upper.contains("TOM & JERRY") || upper.contains("TOM Y JERRY") -> RideSpecs("Cartoon Village", 100, 120)
                upper.contains("RÁPIDOS ACME") || upper.contains("RAPIDOS ACME") -> RideSpecs("Cartoon Village", 110, 122, 197, isWater = true)
                (upper.contains("ACME") && (upper.contains("TRUCO") || upper.contains("CANDIES") || upper.contains("FACTORY"))) || upper.contains("TRUCO O TRATO") || upper.contains("CANDIES") -> RideSpecs("Cartoon Village", 0, 0)
                upper.contains("OSO YOGUI") || upper.contains("YOGUI") -> RideSpecs("Movie World Studios", 100, 130, isWater = true)
                upper.contains("FREEZE") -> RideSpecs("Cartoon Village", 100, 120)
                upper.contains("SCOOBY") && (upper.contains("AVENTURA") || upper.contains("ADVENTURE")) -> RideSpecs("Cartoon Village", 0, 110)
                (upper.contains("SCOOBY") && (upper.contains("TAZAS") || upper.contains("TEA") || upper.contains("MISTERY") || upper.contains("MYSTERY") || upper.contains("SCOOBY-DOO'S"))) -> RideSpecs("Cartoon Village", 80, 105)
                upper.contains("A TODA MÁQUINA") -> RideSpecs("Cartoon Village", 110, 110)
                upper.contains("GATITO") -> RideSpecs("Cartoon Village", 110, 120)
                upper.contains("PATO LUCAS") && upper.contains("COCHES LOCOS") -> RideSpecs("Cartoon Village", 99, 99, 140)
                upper.contains("COYOTE") -> RideSpecs("Cartoon Village", 92, 105)
                upper.contains("YABBA-DABBA-DOO") || upper.contains("ESCUELA DE CONDUCCIÓN") -> RideSpecs("Cartoon Village", 105, 105, 170)
                upper.contains("ACADEMIA DE PILOTOS") -> RideSpecs("Cartoon Village", 100, 140)
                upper.contains("GOSSAMER") || upper.contains("CAPTURA") -> RideSpecs("Cartoon Village", 100, 140)
                upper.contains("CARROUSEL") || upper.contains("CARRUSEL") || upper.contains("CAROUSEL") -> RideSpecs("Cartoon Village", 0, 105)
                upper.contains("CORREO AÉREO") -> RideSpecs("Cartoon Village", 92, 92)
                upper.contains("COHETES") -> RideSpecs("Cartoon Village", 0, 105)
                upper.contains("CONVOY") || upper.contains("CAMIONES") -> RideSpecs("Cartoon Village", 0, 105)
                upper.contains("BOEING") || upper.contains("PIOLÍN") -> RideSpecs("Cartoon Village", 0, 105)
                upper.contains("HELICÓPTEROS") -> RideSpecs("Cartoon Village", 0, 105)
                upper.contains("EMERGENCIAS") -> RideSpecs("Cartoon Village", 0, 105)

                else -> null
            }
            ThemePark.PAM -> when {
                // --- MAQUINISMO ---
                upper.contains("ABISMO") -> RideSpecs("Zona Maquinismo", 135, 135, 197)
                upper.contains("TARÁNTULA") || upper.contains("TARANTULA") -> RideSpecs("Zona Maquinismo", 120, 140)
                upper.contains("TORNADO") -> RideSpecs("Zona Maquinismo", 120, 120)
                upper.contains("LANZADERA") -> RideSpecs("Zona Maquinismo", 120, 130)
                upper.contains("MÁQUINA") || upper.contains("MAQUINA") -> RideSpecs("Zona Maquinismo", 130, 140)
                upper.contains("TOP SPIN") -> RideSpecs("Zona Maquinismo", 140, 140)
                upper.contains("TIFÓN") || upper.contains("TIFON") -> RideSpecs("Zona Maquinismo", 120, 120, 195)
                upper.contains("SHANARKAI") || upper.contains("TEMPLO") -> RideSpecs("Zona Maquinismo")
                upper.contains("CASERÓN") || upper.contains("CASERON") || upper.contains("VIEJO") -> RideSpecs("Zona Maquinismo")
                upper.contains("ASYLUM") -> RideSpecs("Zona Maquinismo")
                upper.contains("RESERVA") -> RideSpecs("Zona Maquinismo")

                // --- NATURALEZA ---
                upper.contains("FIORDOS") -> RideSpecs("Zona Naturaleza", 100, 110, isWater = true)
                upper.contains("RÁPIDOS") || upper.contains("RAPIDOS") -> RideSpecs("Zona Naturaleza", 0, 110, isWater = true)
                upper.contains("ASERRADERO") -> RideSpecs("Zona Naturaleza", 0, 110, isWater = true)
                upper.contains("CINE 4D") -> RideSpecs("Zona Naturaleza", 0, 120)
                upper.contains("VÉRTIGO") || upper.contains("VERTIGO") -> RideSpecs("Zona Naturaleza", 110, 110)
                upper.contains("TNT") || upper.contains("TREN DE LA MINA") -> RideSpecs("Zona Naturaleza", 100, 120)
                upper.contains("ROTOR") -> RideSpecs("Zona Naturaleza", 110, 140, 195)
                upper.contains("NOSFERATU") -> RideSpecs("Zona Naturaleza")

                // --- TRANQUILIDAD ---
                upper.contains("CUEVA") && upper.contains("TARÁNTULAS") -> RideSpecs("Zona Tranquilidad", 0, 120)
                upper.contains("ZEPPELIN") -> RideSpecs("Zona Tranquilidad", 0, 140)
                upper.contains("STAR FLYER") -> RideSpecs("Zona Tranquilidad", 120, 130)
                upper.contains("SIMULADOR VIRTUAL") -> RideSpecs("Zona Tranquilidad", 110, 120)
                upper.contains("TIOVIVO") -> RideSpecs("Zona Tranquilidad", 0, 110)
                upper.contains("CARROUSEL") || upper.contains("CARRUSEL") -> RideSpecs("Zona Tranquilidad", 0, 110)
                upper.contains("SILLAS VOLADORAS") -> RideSpecs("Zona Tranquilidad", 120, 120)
                upper.contains("JUNGLA") -> RideSpecs("Zona Tranquilidad", 0, 140)

                // --- NICKELODEON LAND ---
                upper.contains("PATRULLA CANINA") -> RideSpecs("Nickelodeon Land", 90, 105)
                upper.contains("MAGNETO") -> RideSpecs("Nickelodeon Land", 90, 120)
                upper.contains("CAZAMEDUSAS") -> RideSpecs("Nickelodeon Land", 90, 120)
                upper.contains("HERO ZONE") || upper.contains("TORTUGAS NINJA") || upper.contains("HERO SPIN") -> RideSpecs("Nickelodeon Land", 90, 140)
                upper.contains("ADVENTURE") || (upper.contains("AVENTURA") && upper.contains("DORA")) -> RideSpecs("Nickelodeon Land", 90, 130)
                upper.contains("RUGRATS") || (upper.contains("COCHES") && upper.contains("CHOQUE")) -> RideSpecs("Nickelodeon Land", 90, 90, 140)
                upper.contains("SPLASH BASH") -> RideSpecs("Nickelodeon Land", 95, 120, isWater = true)
                upper.contains("PADRINOS MÁGICOS") || upper.contains("PADRINOS MAGICOS") || upper.contains("PADRINOS VOLADORES") -> RideSpecs("Nickelodeon Land", 90, 120)
                upper.contains("NICKELODEON EXPRESS") -> RideSpecs("Nickelodeon Land")

                else -> null
            }
            ThemePark.PORT_AVENTURA -> when {
                // --- Mediterrània ---
                upper.contains("FURIUS") || upper.contains("BACO") -> RideSpecs("Mediterrània", 140, 140, 195)
                upper.contains("DRASSANA") || (upper.contains("PORT") && upper.contains("DRASSANA")) -> RideSpecs("Mediterrània", 0, 0)
                upper.contains("NORD") || (upper.contains("ESTACIÓ") && upper.contains("NORD")) -> RideSpecs("Mediterrània", 0, 0)

                // --- Polynesia ---
                upper.contains("TUTUKI") || upper.contains("SPLASH") -> RideSpecs("Polynesia", 120, 140, isWater = true)
                upper.contains("KONTIKI") -> RideSpecs("Polynesia", 130, 140)
                upper.contains("CANOES") || (upper.contains("CANOAS") && !upper.contains("GRAND")) -> RideSpecs("Polynesia", 0, 0, 140, isWater = true)

                // --- China ---
                upper.contains("SHAMBHALA") -> RideSpecs("China", 140, 140)
                upper.contains("DRAGON KHAN") || upper.contains("KHAN") -> RideSpecs("China", 140, 140, 195)
                upper.contains("ANGKOR") -> RideSpecs("China", 130, 130, isWater = true)
                upper.contains("COBRA") || upper.contains("COBRA IMPERIAL") -> RideSpecs("China", 0, 130)
                upper.contains("TEA CUPS") || upper.contains("TAZAS") -> RideSpecs("China", 90, 130)
                upper.contains("WAITAN") || upper.contains("WAITAN PORT") -> RideSpecs("China", 0, 0)
                upper.contains("KIDDIE KITIES") || upper.contains("KIDDIE KITTIES") -> RideSpecs("China", 0, 0)

                // --- México ---
                upper.contains("HURAKAN") || upper.contains("HURACAN") || upper.contains("CONDOR") -> RideSpecs("México", 140, 140, 195)
                upper.contains("DIABLO") || (upper.contains("TREN") && upper.contains("MINA")) -> RideSpecs("México", 110, 140)
                upper.contains("YUCATAN") || upper.contains("YUCATÁN") -> RideSpecs("México", 130, 140)
                upper.contains("ARMADILLOS") -> RideSpecs("México", 0, 105)
                upper.contains("POTRILLOS") -> RideSpecs("México", 0, 115)
                upper.contains("SERPIENTE") || upper.contains("SERPIENTE EMPLUMADA") -> RideSpecs("México", 120, 130)
                upper.contains("TEMPLO DEL FUEGO") || (upper.contains("TEMPLO") && upper.contains("FUEGO")) -> RideSpecs("México", 100, 140)
                upper.contains("MAYAS") || upper.contains("SECRETO DE LOS MAYAS") -> RideSpecs("México", 0, 110)

                // --- Far West ---
                upper.contains("UNCHARTED") -> RideSpecs("Far West", 110, 110, 195)
                upper.contains("STAMPIDA") -> RideSpecs("Far West", 120, 120)
                upper.contains("TOMAHAWK") -> RideSpecs("Far West", 105, 105, 185)
                upper.contains("SILVER RIVER") || upper.contains("FLUME") || upper.contains("TRONCOS") -> RideSpecs("Far West", 100, 140, isWater = true)
                upper.contains("GRAND CANYON") || upper.contains("RAPIDS") -> RideSpecs("Far West", 110, 130, isWater = true)
                upper.contains("VOLPAIUTE") -> RideSpecs("Far West", 120, 130)
                upper.contains("CRAZY BARRELS") || upper.contains("BARRILES") -> RideSpecs("Far West", 110, 130)
                upper.contains("WILD BUFFALOS") -> RideSpecs("Far West", 110, 140)
                upper.contains("BUFFALO VOLATORI") -> RideSpecs("Far West", 0, 115, 140)
                upper.contains("BUFFALO RODEO") -> RideSpecs("Far West", 0, 0)
                upper.contains("CAROUSEL") || upper.contains("CARRUSEL") -> RideSpecs("Far West", 0, 120)
                upper.contains("PENITENCE") || upper.contains("PENITENCE STATION") -> RideSpecs("Far West", 0, 0)
                upper.contains("BLACKSMITH") || upper.contains("LABERINTO") -> RideSpecs("Far West", 0, 0)
                upper.contains("ULUM") -> RideSpecs("Far West", 0, 0)

                // --- Sésamo Aventura ---
                upper.contains("STREET MISSION") -> RideSpecs("Sésamo Aventura", 90, 120)
                upper.contains("TAMI") -> RideSpecs("Sésamo Aventura", 100, 130)
                upper.contains("GRANJA DE ELMO") || (upper.contains("ELMO") && upper.contains("GRANJA")) -> RideSpecs("Sésamo Aventura", 0, 120)
                upper.contains("COCO PILOTO") || upper.contains("COCO") -> RideSpecs("Sésamo Aventura", 100, 130)
                upper.contains("SALTO DE BLAS") || upper.contains("BLAS") -> RideSpecs("Sésamo Aventura", 95, 130)
                upper.contains("MARIPOSAS") || upper.contains("MARIPOSAS SALTARINAS") -> RideSpecs("Sésamo Aventura", 105, 130)
                upper.contains("MAGIC FISH") || upper.contains("PECES") -> RideSpecs("Sésamo Aventura", 120, 140, isWater = true)
                upper.contains("KIDDIE BALLOONS") || upper.contains("GLOBOS") -> RideSpecs("Sésamo Aventura", 0, 130)
                upper.contains("WAIKIKI") -> RideSpecs("Sésamo Aventura", 0, 0, 120)
                upper.contains("HUERTO DE ELMO") || upper.contains("HUERTO") -> RideSpecs("Sésamo Aventura", 0, 100)
                upper.contains("ÁRBOL MÁGICO") || upper.contains("ARBOL MAGICO") -> RideSpecs("Sésamo Aventura", 0, 0)
                upper.contains("HUERTO ENCANTADO") -> RideSpecs("Sésamo Aventura", 0, 0)
                upper.contains("SÉSAMOAVENTURA STATION") || upper.contains("SESAMOAVENTURA STATION") -> RideSpecs("Sésamo Aventura", 0, 0)
                upper.contains("KIDDIE DRAGONS") -> RideSpecs("Sésamo Aventura", 0, 0)

                else -> null
            }
            ThemePark.FERRARI_LAND -> when {
                // --- Zona Central ---
                upper.contains("RED FORCE") && !upper.contains("JUNIOR") -> RideSpecs("Zona Central", 140, 140, 195)
                upper.contains("TORRE") || upper.contains("THRILL") || upper.contains("TOWERS") -> RideSpecs("Zona Central", 130, 140, 195)
                upper.contains("FLYING DREAMS") -> RideSpecs("Zona Central", 100, 130)
                upper.contains("RACING LEGENDS") -> RideSpecs("Zona Central", 110, 130)

                // --- Plaza Italia ---
                upper.contains("MARANELLO") || upper.contains("GRAND RACE") -> RideSpecs("Plaza Italia", 100, 130)
                upper.contains("POLE POSITION") || upper.contains("CHALLENGE") -> RideSpecs("Plaza Italia", 110, 140)
                upper.contains("JUNIOR CHAMPIONSHIP") || (upper.contains("JUNIOR") && upper.contains("CHAMPIONSHIP")) -> RideSpecs("Plaza Italia", 90, 120)
                upper.contains("GALLERY") -> RideSpecs("Plaza Italia", 0, 0)

                // --- Kids' Area ---
                upper.contains("JUNIOR RED FORCE") -> RideSpecs("Kids' Area", 95, 120)
                upper.contains("CHAMPIONS RACE") -> RideSpecs("Kids' Area", 90, 120)
                upper.contains("CRAZY PISTONS") -> RideSpecs("Kids' Area", 120, 130, 195)
                upper.contains("FLYING RACE") -> RideSpecs("Kids' Area", 90, 110)
                upper.contains("KID'S TOWER") || upper.contains("KIDS TOWER") -> RideSpecs("Kids' Area", 90, 100)

                else -> null
            }
            ThemePark.EFTELING -> when {
                // --- Marerijk (El Reino de las Hadas) ---
                upper.contains("SYMBOLICA") -> RideSpecs("Marerijk", 0, 120)
                upper.contains("DROOMVLUCHT") -> RideSpecs("Marerijk", 0, 120)
                upper.contains("VILLA VOLTA") -> RideSpecs("Marerijk", 0, 120)
                upper.contains("STOOMTREIN") -> RideSpecs("Marerijk", 0, 100)
                upper.contains("MONORAIL") || upper.contains("LAAF") -> RideSpecs("Marerijk", 0, 120)
                upper.contains("TIOVIVO") || upper.contains("CARROUSEL") || upper.contains("CARRUSEL") || upper.contains("PIECK") -> RideSpecs("Marerijk", 0, 110)
                upper.contains("FAIRYTALE FOREST") || upper.contains("SPROOKJESBOS") -> RideSpecs("Marerijk", 0, 0)
                upper.contains("MUSEUM") -> RideSpecs("Marerijk", 0, 0)
                upper.contains("DIORAMA") -> RideSpecs("Marerijk", 0, 0)
                upper.contains("KINDERVREUGD") -> RideSpecs("Marerijk", 0, 0)

                // --- Ruigrijk (El Reino de la Acción) ---
                upper.contains("BARON 1898") -> RideSpecs("Ruigrijk", 132, 132, 195)
                upper.contains("PYTHON") -> RideSpecs("Ruigrijk", 120, 120)
                upper.contains("JORIS EN DE DRAAK") || upper.contains("JORIS") -> RideSpecs("Ruigrijk", 110, 120)
                upper.contains("VLIEGENDE HOLLANDER") || upper.contains("HOLLANDER") -> RideSpecs("Ruigrijk", 120, 120, isWater = true)
                upper.contains("HALVE MAEN") -> RideSpecs("Ruigrijk", 0, 120)
                upper.contains("OUDE TUFFER") || upper.contains("TUFFERBAAN") -> RideSpecs("Ruigrijk", 0, 110)
                upper.contains("HOOGHMOED") -> RideSpecs("Ruigrijk", 90, 130)
                upper.contains("NEST") -> RideSpecs("Ruigrijk", 0, 0)

                // --- Reizerijk (El Reino de los Viajes) ---
                upper.contains("VOGEL ROK") || upper.contains("VOGEL") -> RideSpecs("Reizerijk", 120, 120)
                upper.contains("CARNAVAL FESTIVAL") -> RideSpecs("Reizerijk", 0, 100)
                upper.contains("SIROCCO") -> RideSpecs("Reizerijk", 0, 110)
                upper.contains("PAGODE") -> RideSpecs("Reizerijk", 0, 120)
                upper.contains("GONDOLETTA") -> RideSpecs("Reizerijk", 0, 120)
                upper.contains("ARCHIPEL") -> RideSpecs("Reizerijk", 0, 0, isWater = true)
                upper.contains("KINDERSP") || upper.contains("KINDER SPOOR") -> RideSpecs("Reizerijk", 0, 120)
                upper.contains("KLEUTERHOF") -> RideSpecs("Reizerijk", 0, 0)

                // --- Anderrijk (Mundos Diferentes) ---
                upper.contains("MAX & MORITZ") || upper.contains("MAX EN MORITZ") -> RideSpecs("Anderrijk", 100, 130)
                upper.contains("FATA MORGANA") -> RideSpecs("Anderrijk", 0, 120)
                upper.contains("PIRANA") || upper.contains("PIRAÑA") -> RideSpecs("Anderrijk", 0, 100, isWater = true)
                upper.contains("FABULA") -> RideSpecs("Anderrijk", 0, 120)
                upper.contains("DANSE MACABRE") -> RideSpecs("Anderrijk", 120, 120)

                else -> null
            }
            ThemePark.PHANTASIALAND -> when {
                // --- Klugheim ---
                upper.contains("TARON") -> RideSpecs("Klugheim", 130, 130, 200)
                upper.contains("RAIK") -> RideSpecs("Klugheim", 100, 100)

                // --- Rookburgh ---
                upper.contains("F.L.Y.") || upper.contains("FLY") -> RideSpecs("Rookburgh", 130, 130, 205)

                // --- Deep in Africa ---
                upper.contains("BLACK MAMBA") -> RideSpecs("Deep in Africa", 140, 140)
                upper.contains("ADVENTURE TRAIL") -> RideSpecs("Deep in Africa", 0, 0)

                // --- Mexico ---
                upper.contains("CHIAPAS") -> RideSpecs("Mexico", 120, 130, isWater = true)
                upper.contains("TALOCAN") -> RideSpecs("Mexico", 140, 140, 195)
                upper.contains("COLORADO ADVENTURE") || upper.contains("COLORADO") -> RideSpecs("Mexico", 100, 120)
                upper.contains("TIKAL") -> RideSpecs("Mexico", 100, 100)

                // --- Mystery ---
                upper.contains("MYSTERY CASTLE") -> RideSpecs("Mystery", 130, 130, 195)
                upper.contains("RIVER QUEST") -> RideSpecs("Mystery", 140, 140, isWater = true)

                // --- Berlin ---
                upper.contains("MAUS AU CHOCOLAT") || upper.contains("CHOCOLAT") -> RideSpecs("Berlin", 0, 120)
                upper.contains("WELLENFLUG") -> RideSpecs("Berlin", 100, 120)
                upper.contains("HOTEL TARTÜFF") || upper.contains("TARTUFF") -> RideSpecs("Berlin", 0, 0)
                upper.contains("PFERDEKARUSSELL") || upper.contains("CAROUSEL") || upper.contains("PFERDE") -> RideSpecs("Berlin", 0, 0)
                upper.contains("BOLLES FLUGSCHULE") || upper.contains("FLUGSCHULE") -> RideSpecs("Berlin", 0, 100)
                upper.contains("BOLLES RIESENRAD") || upper.contains("RIESENRAD") -> RideSpecs("Berlin", 0, 100)
                upper.contains("MAUSKETIERE") || upper.contains("MUSKETIERE") -> RideSpecs("Berlin", 90, 120)
                upper.contains("EISLAUFEN") || upper.contains("ICE SKATE") -> RideSpecs("Berlin", 0, 0)

                // --- China Town ---
                upper.contains("FENG JU") || upper.contains("PALACE") -> RideSpecs("China Town", 0, 120)
                upper.contains("GEISTER RIKSCHA") || upper.contains("RIKSCHA") -> RideSpecs("China Town", 0, 100)

                // --- Fantasy ---
                upper.contains("WINJA") && (upper.contains("FEAR") || upper.contains("FORCE")) -> RideSpecs("Fantasy", 130, 130)
                upper.contains("CRAZY BATS") -> RideSpecs("Fantasy", 100, 120)
                upper.contains("TITTLE TATTLE") -> RideSpecs("Fantasy", 0, 120)
                upper.contains("WÜRMLING") || upper.contains("WURMLING") -> RideSpecs("Fantasy", 0, 120)
                upper.contains("WAKOBATO") -> RideSpecs("Fantasy", 0, 120, isWater = true)
                upper.contains("WOLKE") || upper.contains("LUFTPOST") -> RideSpecs("Fantasy", 0, 120)
                upper.contains("PAPAGEI") -> RideSpecs("Fantasy", 0, 100)
                upper.contains("BIENCHENJAGD") -> RideSpecs("Fantasy", 0, 100)
                upper.contains("DUCK WASHER") -> RideSpecs("Fantasy", 0, 105)
                upper.contains("TAUBENTURM") -> RideSpecs("Fantasy", 0, 120)
                upper.contains("WASSERTRETER") || upper.contains("WOZL") -> RideSpecs("Fantasy", 0, 120)
                upper.contains("BUMPER KLUMPEN") -> RideSpecs("Fantasy", 0, 120)
                upper.contains("WABI WIPPER") || upper.contains("WUPI") -> RideSpecs("Fantasy", 0, 100)
                upper.contains("AVORAS") -> RideSpecs("Fantasy", 0, 0)

                else -> null
            }
            ThemePark.DISNEYLAND_PARIS -> when {
                // --- Frontierland ---
                upper.contains("BIG THUNDER MOUNTAIN") -> RideSpecs("Frontierland", 102, 102)
                upper.contains("PHANTAM MANOR") || upper.contains("PHANTOM MANOR") -> RideSpecs("Frontierland", 0, 100)
                upper.contains("RIVERBOAT") || upper.contains("MOLLEY BROWN") || upper.contains("THUNDER MESA") -> RideSpecs("Frontierland", 0, 100)
                upper.contains("RUSTLER ROUNDUP") || upper.contains("SHOOTIN") -> RideSpecs("Frontierland", 0, 100)
                upper.contains("FRONTIERLAND PLAYGROUND") || upper.contains("POCAHONTAS") -> RideSpecs("Frontierland", 0, 100)

                // --- Adventureland ---
                upper.contains("PIRATES") || upper.contains("PIRATAS") -> RideSpecs("Adventureland", 0, 100)
                upper.contains("INDIANA JONES") -> RideSpecs("Adventureland", 140, 140)
                upper.contains("CABANE") || upper.contains("ROBINSON") -> RideSpecs("Adventureland", 0, 100)
                upper.contains("ADVENTURE ISLE") -> RideSpecs("Adventureland", 0, 100)
                upper.contains("PASSAGE ENCHANTÉ") || upper.contains("ALADDIN") -> RideSpecs("Adventureland", 0, 100)
                upper.contains("PIRATE GALLEON") -> RideSpecs("Adventureland", 0, 100)

                // --- Fantasyland ---
                upper.contains("PETER PAN") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("SMALL WORLD") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("BUZZ LIGHTYEAR") || upper.contains("LASER BLAST") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("BLANCHE-NEIGE") || upper.contains("SNOW WHITE") || upper.contains("BLANCANIEVES") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("PINOCCHIO") || upper.contains("PINOCHO") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("CARROUSEL") || upper.contains("LANCELOT") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("TEA CUPS") || upper.contains("TAZAS") || upper.contains("MAD HATTER") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("DUMBO") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("CASEY JR") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("CONTES DE FÉES") || upper.contains("STORYBOOK") || upper.contains("FEES") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("ALICE") || upper.contains("LABYRINTH") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("TANIÈRE DU DRAGON") || upper.contains("DRAGON") -> RideSpecs("Fantasyland", 0, 100)
                upper.contains("GALERIE") || upper.contains("BELLE AU BOIS DORMANT") || upper.contains("CASTLE WALKTHROUGH") -> RideSpecs("Fantasyland", 0, 100)

                // --- Discoveryland ---
                upper.contains("HYPERSPACE MOUNTAIN") || upper.contains("SPACE MOUNTAIN") -> RideSpecs("Discoveryland", 120, 120)
                upper.contains("STAR TOURS") -> RideSpecs("Discoveryland", 102, 102)
                upper.contains("AUTOPIA") -> RideSpecs("Discoveryland", 81, 132)
                upper.contains("ORBITRON") -> RideSpecs("Discoveryland", 0, 110)
                upper.contains("NAUTILUS") -> RideSpecs("Discoveryland", 0, 100)

                // --- Global / Main Street ---
                upper.contains("RAILROAD") || upper.contains("TREN") -> RideSpecs("Main Street, U.S.A.", 0, 100)
                upper.contains("VEHICLES") || upper.contains("STREETCARS") -> RideSpecs("Main Street, U.S.A.", 0, 100)
                upper.contains("ARCADE") -> RideSpecs("Main Street, U.S.A.", 0, 100)

                else -> null
            }
            ThemePark.DISNEY_ADVENTURE_WORLD -> when {
                // --- World Premiere Plaza ---
                upper.contains("TOWER OF TERROR") || upper.contains("TERROR") -> RideSpecs("World Premiere Plaza", 102, 102)
                upper.contains("STITCH LIVE") -> RideSpecs("World Premiere Plaza", 0, 0)
                upper.contains("ANIMATION ACADEMY") -> RideSpecs("World Premiere Plaza", 0, 0)
                upper.contains("DREAM FACTORY") || upper.contains("FABRIQUE DES RÊVES") -> RideSpecs("World Premiere Plaza", 0, 0)
                upper.contains("MICKEY") && upper.contains("MAGICIAN") -> RideSpecs("World Premiere Plaza", 0, 0)
                upper.contains("ALICE") && upper.contains("QUEEN OF HEARTS") -> RideSpecs("World Premiere Plaza", 0, 0)
                upper.contains("FLYING CARPETS") || upper.contains("TAPIS VOLANTS") -> RideSpecs("World Premiere Plaza", 0, 0)

                // --- Avengers Campus ---
                upper.contains("FLIGHT FORCE") || upper.contains("AVENGERS ASSEMBLE") -> RideSpecs("Avengers Campus", 120, 120)
                upper.contains("WEB ADVENTURE") || (upper.contains("SPIDER") && upper.contains("ADVENTURE")) -> RideSpecs("Avengers Campus", 0, 0)
                upper.contains("HERO TRAINING CENTER") -> RideSpecs("Avengers Campus", 0, 0)

                // --- Worlds of Pixar ---
                upper.contains("CRUSH") -> RideSpecs("Worlds of Pixar", 107, 107)
                upper.contains("PARACHUTE") -> RideSpecs("Worlds of Pixar", 81, 120)
                upper.contains("RATATOUILLE") -> RideSpecs("Worlds of Pixar", 0, 0)
                upper.contains("RC RACER") -> RideSpecs("Worlds of Pixar", 120, 120)
                upper.contains("SLINKY") -> RideSpecs("Worlds of Pixar", 0, 0)
                upper.contains("QUATRE ROUES") || (upper.contains("CARS") && upper.contains("RALLYE")) -> RideSpecs("Worlds of Pixar", 0, 0)
                upper.contains("ROAD TRIP") || (upper.contains("CARS") && upper.contains("TRIP")) -> RideSpecs("Worlds of Pixar", 0, 0)
                upper.contains("TOGETHER") && upper.contains("PIXAR") -> RideSpecs("Worlds of Pixar", 0, 0)

                // --- World of Frozen ---
                upper.contains("FROZEN EVER AFTER") || (upper.contains("FROZEN") && upper.contains("ADVENTURE")) -> RideSpecs("World of Frozen", 0, 0)
                upper.contains("ROYAL WELCOME") -> RideSpecs("World of Frozen", 0, 0)

                // --- Adventure Way & Bay ---
                upper.contains("TANGLED SPIN") || upper.contains("RAIPONCE") -> RideSpecs("Adventure Way", 0, 0)
                upper.contains("CASCADE OF LIGHTS") -> RideSpecs("Adventure Bay", 0, 0)

                else -> null
            }
            ThemePark.EUROPA_PARK -> when {
                // --- Croacia ---
                upper.contains("VOLTRON") -> RideSpecs("Croacia", 130, 130, 195)

                // --- Alemania ---
                upper.contains("VOLETARIUM") -> RideSpecs("Alemania", 100, 100)
                upper.contains("EP EXPRESS") || upper.contains("EP-EXPRESS") -> when {
                    upper.contains("ALEXANDERPLATZ") || upper.contains("MAIN ENTRANCE") -> RideSpecs("Alemania", 0, 120)
                    upper.contains("GREECE") || upper.contains("GRECIA") -> RideSpecs("Grecia", 0, 120)
                    upper.contains("SPANIEN") || upper.contains("SPAIN") || upper.contains("HOTELS") -> RideSpecs("España", 0, 120)
                    else -> RideSpecs("Alemania", 0, 120)
                }
                upper.contains("PANORAMA") && (upper.contains("CAMPANILE") || upper.contains("GERMANY")) -> RideSpecs("Alemania", 0, 0)
                upper.contains("ELFENFAHRT") || upper.contains("ELF RIDE") -> RideSpecs("Alemania", 0, 0)
                upper.contains("JIM BUTTON") || (upper.contains("JIM") && upper.contains("BOTON")) -> RideSpecs("Alemania", 0, 120)

                // --- Francia ---
                upper.contains("SILVER STAR") -> RideSpecs("Francia", 140, 140)
                upper.contains("CAN CAN") || upper.contains("CANCAN") || upper.contains("EUROSAT") -> RideSpecs("Francia", 120, 120, 195)
                upper.contains("COASTIALITY") -> RideSpecs("Francia", 120, 120)
                upper.contains("FREUDENREICH") -> RideSpecs("Francia", 0, 100)
                upper.contains("EURO-TOWER") || upper.contains("EURO TOWER") -> RideSpecs("Francia", 120, 120)

                // --- Islandia ---
                upper.contains("BLUE FIRE") -> RideSpecs("Islandia", 130, 130)
                upper.contains("WODAN") -> RideSpecs("Islandia", 120, 120)
                upper.contains("WHALE ADVENTURES") || upper.contains("NORTHERN LIGHTS") -> RideSpecs("Islandia", 0, 0, isWater = true)

                // --- Grecia ---
                upper.contains("POSEIDON") -> RideSpecs("Grecia", 120, 130, isWater = true)
                upper.contains("CASSANDRA") || upper.contains("KASSANDRA") -> RideSpecs("Grecia", 0, 120)
                upper.contains("PEGASUS") -> RideSpecs("Grecia", 100, 120)
                upper.contains("ATLANTIS") || upper.contains("ABENTEUER ATLANTIS") -> RideSpecs("Grecia", 0, 0)

                // --- Suiza ---
                upper.contains("BOBBAHN") || upper.contains("BOB RUN") -> RideSpecs("Suiza", 120, 120)
                upper.contains("MATTERHORN") -> RideSpecs("Suiza", 120, 120)
                upper.contains("JUNGFRAU") || upper.contains("GLETSCHERFLIEGER") -> RideSpecs("Suiza", 0, 0)

                // --- Escandinavia ---
                upper.contains("FJORD") || upper.contains("RAFTING") -> RideSpecs("Escandinavia", 100, 140, isWater = true)
                upper.contains("SNORRI") -> RideSpecs("Escandinavia", 0, 100)
                upper.contains("VINDJAMMER") -> RideSpecs("Escandinavia", 0, 0)

                // --- Holanda ---
                upper.contains("PIRATEN") || upper.contains("BATAVIA") || upper.contains("PIRATES IN BATAVIA") -> RideSpecs("Holanda", 0, 100)
                upper.contains("KOFFIEKOPJES") || upper.contains("COFFEE CUPS") -> RideSpecs("Holanda", 0, 0)

                // --- Austria ---
                upper.contains("WILDWASSERBAHN") || upper.contains("LOG FLUME") -> RideSpecs("Austria", 100, 120, isWater = true)
                upper.contains("ALPENEXPRESS") || upper.contains("ENZIAN") -> RideSpecs("Austria", 100, 120)
                upper.contains("VIENNA") || upper.contains("WAVE SWING") || upper.contains("GLÜCKSPILZ") || upper.contains("GLUCKSPILZ") -> RideSpecs("Austria", 100, 120)

                // --- España ---
                upper.contains("FERIA SWING") -> RideSpecs("España", 0, 0)
                upper.contains("KOLUMBUSJOLLE") -> RideSpecs("España", 0, 0)

                // --- Irlanda ---
                upper.contains("BA-A-A") -> RideSpecs("Irlanda", 95, 105)
                upper.contains("DANCING DINGIE") -> RideSpecs("Irlanda", 90, 105)
                upper.contains("SHEEP ROCK") -> RideSpecs("Irlanda", 0, 105, 140, isWater = true)
                upper.contains("TRACTOR") || upper.contains("OLD MAC DONALD") -> RideSpecs("Irlanda", 0, 120)

                // --- Reino Unido ---
                upper.contains("SILVERSTONE") -> RideSpecs("Reino Unido", 0, 0)
                upper.contains("BRITISH CAROUSEL") -> RideSpecs("Reino Unido", 0, 0)
                upper.contains("ARENA OF FOOTBALL") -> RideSpecs("Reino Unido", 100, 130)

                // --- Italia ---
                upper.contains("GEISTERSCHLOSS") || upper.contains("CASTELLO DEI MEDICI") || upper.contains("GHOST CASTLE") -> RideSpecs("Italia", 0, 0)
                upper.contains("VOLO DA VINCI") -> RideSpecs("Italia", 0, 0)

                // --- Portugal ---
                upper.contains("ATLANTICA") -> RideSpecs("Portugal", 100, 140, isWater = true)

                // --- Luxemburgo ---
                upper.contains("GRAND PRIX") || upper.contains("EDVENTURE") -> RideSpecs("Luxemburgo", 90, 120)

                // --- Otros ---
                upper.contains("EURO-MIR") -> RideSpecs("Rusia", 130, 130, 195)
                upper.contains("ARTHUR") -> RideSpecs("Reino de los Minimoys", 100, 130, 195)
                upper.contains("POPPY TOWERS") -> RideSpecs("Reino de los Minimoys", 100, 120)
                upper.contains("JOSEFINA") -> RideSpecs("Austria", 0, 0)

                else -> null
            }
            ThemePark.PARC_ASTERIX -> when {
                // --- La Gaule & Festival de Toutatis ---
                upper.contains("TOUTATIS") -> RideSpecs("La Gaule", 130, 130, 196)
                upper.contains("MENHIR") -> RideSpecs("La Gaule", 100, 130, isWater = true)
                upper.contains("GRAND SPLATCH") || upper.contains("PIRATE'S REVENGE") -> RideSpecs("La Gaule", 100, 130, isWater = true)
                upper.contains("CHAUDRONS") || upper.contains("CAULDRONS") -> RideSpecs("La Gaule", 0, 0)
                upper.contains("PETITE TEMPÊTE") || upper.contains("TEMPETE") || upper.contains("MINI STORM") -> RideSpecs("La Gaule", 0, 0)
                upper.contains("EPIDEMAÏS") || upper.contains("EPIDEMAIS") || upper.contains("CROISIÈRES") || upper.contains("CROISIERES") || upper.contains("EKONOMIKRISIS") -> RideSpecs("La Gaule", 0, 0)
                upper.contains("OBELIX") -> RideSpecs("La Gaule", 0, 0)
                upper.contains("GYROTECHNIX") || upper.contains("INTHAMIX") || upper.contains("GYROFOLIX") -> RideSpecs("La Gaule", 0, 0)
                upper.contains("GOLDEN BOAR") || upper.contains("SANGLIER D'OR") -> RideSpecs("La Gaule", 0, 0)
                
                // Subzona: La Forêt d'Idéfix / Getafix
                upper.contains("AÉRODYNAMIX") || upper.contains("AERODYNAMIX") -> RideSpecs("La Gaule (Forêt d'Idéfix)", 90, 120)
                upper.contains("ENIGMATIX") -> RideSpecs("La Gaule (Forêt d'Idéfix)", 90, 120)
                upper.contains("LAVOMATIX") || upper.contains("LAUNDROMATIX") -> RideSpecs("La Gaule (Forêt d'Idéfix)", 90, 120)
                upper.contains("HYDROLIX") -> RideSpecs("La Gaule (Forêt d'Idéfix)", 80, 105, isWater = true)
                upper.contains("ETAMINE") -> RideSpecs("La Gaule (Forêt d'Idéfix)", 90, 120)
                upper.contains("CÉTAUTOMATIX") || upper.contains("CETAUTOMATIX") || upper.contains("FULLIAUTOMATIX") -> RideSpecs("La Gaule", 100, 100)
                upper.contains("PETIT CHÊNE") || upper.contains("PETIT CHENE") || upper.contains("LITTLE OAKS") || upper.contains("PANORAMIX") || upper.contains("GETAFIX") -> RideSpecs("La Gaule (Forêt d'Idéfix)", 0, 0)

                // --- L'Empire Romain ---
                upper.contains("ROMUS") || upper.contains("RAPIDUS") || upper.contains("ROMULUS") -> RideSpecs("L'Empire Romain", 100, 140, isWater = true)
                upper.contains("DÉFI DE CÉSAR") || upper.contains("DEFI DE CESAR") || upper.contains("CHALLENGE OF CAESAR") -> RideSpecs("L'Empire Romain", 0, 120)
                upper.contains("ESPIONS DE CÉSAR") || upper.contains("ESPIONS DE CESAR") || upper.contains("CAESAR'S SPIES") -> RideSpecs("L'Empire Romain", 0, 130)
                upper.contains("CARROUSEL DE CÉSAR") || upper.contains("CARROUSEL DE CESAR") || upper.contains("CAESAR'S CAROUSEL") -> RideSpecs("L'Empire Romain", 0, 0)
                upper.contains("DRAKKARS") || upper.contains("LES PETITS DRAKKARS") || upper.contains("DRAGON SHIP") -> RideSpecs("L'Empire Romain", 0, 105)
                upper.contains("PETIT TRAIN") || upper.contains("LE PETIT TRAIN") || upper.contains("MINI TRAIN") -> RideSpecs("L'Empire Romain", 0, 0)
                upper.contains("PETITS CHARS") || upper.contains("TAMPONNEURS") || upper.contains("BUMPER CHARIOT") -> RideSpecs("L'Empire Romain", 0, 105)
                upper.contains("AVENTURE ASTÉRIX") || upper.contains("AVENTURE ASTERIX") || upper.contains("ASTERIX ADVENTURE") -> RideSpecs("L'Empire Romain", 0, 0)
                upper.contains("POMPEII") || upper.contains("POMPÉI") -> RideSpecs("L'Empire Romain", 0, 0)

                // --- La Grèce Antique ---
                upper.contains("TONNERRE") || upper.contains("ZEUS") -> RideSpecs("La Grèce Antique", 120, 130)
                upper.contains("PÉGASE") || upper.contains("PEGASE") || upper.contains("PEGASUS") -> RideSpecs("La Grèce Antique", 100, 130)
                upper.contains("VOL D'ICARE") || upper.contains("VOL D ICARE") || upper.contains("ICARUS") -> RideSpecs("La Grèce Antique", 100, 130)
                upper.contains("CHEVAL DE TROIE") || upper.contains("TROJAN HORSE") -> RideSpecs("La Grèce Antique", 140, 140)
                upper.contains("RIVIÈRE D'ÉLIS") || upper.contains("RIVIERE D ELIS") || upper.contains("RIVIÈRE D'ELIS") || upper.contains("RIVER IN ILIA") -> RideSpecs("La Grèce Antique", 0, 120)
                upper.contains("HYDRE DE LERNE") || upper.contains("HYDRA OF LERNE") || upper.contains("HYDRA OF LERNA") -> RideSpecs("La Grèce Antique", 100, 130)
                upper.contains("CHAISES VOLANTES") || upper.contains("FLYING CHAIRS") -> RideSpecs("La Grèce Antique", 120, 120)
                upper.contains("DISCOBÉLIX") || upper.contains("DISCOBELIX") -> RideSpecs("La Grèce Antique", 120, 120)
                upper.contains("TOMB OF THE GODS") || upper.contains("TOMBEAU DES DIEUX") -> RideSpecs("La Grèce Antique", 0, 0)

                // --- L'Égypte ---
                upper.contains("OZIRIS") || upper.contains("OSIRIS") -> RideSpecs("L'Égypte", 130, 130)
                upper.contains("NUMÉROBIS") || upper.contains("NUMEROBIS") || upper.contains("TOUR DE NUMEROBIS") || upper.contains("SOS TOURNEVIS") || upper.contains("HIEROGLYPHIX") || upper.contains("EDIFIS") -> RideSpecs("L'Égypte", 90, 120)
                upper.contains("DESCENT OF THE NILE") || upper.contains("DESCENTE DU NIL") -> RideSpecs("L'Égypte", 100, 130, isWater = true)
                upper.contains("FLIGHT OF IBIS") || upper.contains("ENVOL D'IBIS") -> RideSpecs("L'Égypte", 120, 120)
                upper.contains("ANUBIS") -> RideSpecs("L'Égypte", 0, 0)

                // --- Les Vikings ---
                upper.contains("GOUDURIX") || upper.contains("JUSTFORKIX") -> RideSpecs("Les Vikings", 140, 140)
                upper.contains("GALÈRE") || upper.contains("GALERE") || upper.contains("LA GALERE") || upper.contains("GALLEY") -> RideSpecs("Les Vikings", 0, 0)
                upper.contains("ESCADRILLE") || upper.contains("FLYING SQUADRON") -> RideSpecs("Les Vikings", 0, 0)
                upper.contains("MINI CARROUSEL") -> RideSpecs("Les Vikings", 0, 0)
                upper.contains("VIKING ICE RINK") || upper.contains("PATINAGE") -> RideSpecs("Les Vikings", 0, 0)

                // --- À travers le Temps ---
                upper.contains("TRACE DU HOURRA") || upper.contains("HOURRA") || upper.contains("HURRA") -> RideSpecs("À travers le Temps", 120, 130)
                upper.contains("OXYGÉNARIUM") || upper.contains("OXYGENARIUM") -> RideSpecs("À travers le Temps", 100, 130, isWater = true)
                upper.contains("CHARIOTS D'ONDINE") -> RideSpecs("À travers le Temps", 0, 0)
                upper.contains("CATACOMBS") || upper.contains("CATACOMBES") -> RideSpecs("À travers le Temps", 0, 0)
                upper.contains("ENCHANTING GARDENS") || upper.contains("JARDINS MERVEILLEUX") || upper.contains("FATHER CHRISTMAS") -> RideSpecs("À travers le Temps", 0, 0)
                upper.contains("FOREST OF NO RETURN") || upper.contains("FORÊT SANS RETOUR") || upper.contains("FORET SANS RETOUR") -> RideSpecs("La Gaule", 0, 0)

                else -> null
            }
            ThemePark.WALIBI_RA -> when {
                // --- Exotic Island ---
                upper.contains("MAHUKA") -> RideSpecs("Exotic Island", 120, 130, 200)
                upper.contains("MYSTIC") -> RideSpecs("Exotic Island", 130, 130, 195)
                upper.contains("AIRBOAT") -> RideSpecs("Exotic Island", 110, 130)
                upper.contains("TIKI ACADEMY") -> RideSpecs("Exotic Island", 90, 120, isWater = true)
                upper.contains("GOLD RIVER") -> RideSpecs("Exotic Island", 90, 130, isWater = true)
                upper.contains("TAM TAM TOUR") -> RideSpecs("Exotic Island", 0, 120, isWater = true)
                upper.contains("SURF MUSIC") -> RideSpecs("Exotic Island", 100, 130, isWater = true)
                upper.contains("REPAR'TA KAR") -> RideSpecs("Exotic Island", 90, 105)

                // --- Explorer Adventure ---
                upper.contains("TIMBER") -> RideSpecs("Explorer Adventure", 110, 130)
                upper.contains("GENERATOR") || upper.contains("EQWALIZER") -> RideSpecs("Explorer Adventure", 130, 130)
                upper.contains("BAMBOOZ RIVER") -> RideSpecs("Explorer Adventure", 100, 130, isWater = true)
                upper.contains("TOTEM") -> RideSpecs("Explorer Adventure", 140, 140)
                upper.contains("VOLANTIX") -> RideSpecs("Explorer Adventure", 0, 0)
                upper.contains("MONORAIL") -> RideSpecs("Explorer Adventure", 0, 110)
                upper.contains("MELODY ROAD") -> RideSpecs("Explorer Adventure", 0, 120)
                upper.contains("WOODSTOCK EXPRESS") -> RideSpecs("Explorer Adventure", 120, 120)
                upper.contains("COCCINELLE") -> RideSpecs("Explorer Adventure", 90, 120)
                upper.contains("CHEVAUCHÉE") || upper.contains("CHEVAUCHEE") -> RideSpecs("Explorer Adventure", 0, 90, 140)

                // --- Festival City ---
                upper.contains("HURRICANE") -> RideSpecs("Festival City", 120, 130)
                upper.contains("BALLOON RACE") -> RideSpecs("Festival City", 0, 120)
                upper.contains("ROCKIN' TUG") -> RideSpecs("Festival City", 90, 105)
                upper.contains("CARROUSEL") -> RideSpecs("Festival City", 0, 0)
                upper.contains("CONCERT'O") -> RideSpecs("Festival City", 0, 90, 140, isWater = true)
                upper.contains("P'TITS CHAUDRONS") -> RideSpecs("Festival City", 0, 0)
                upper.contains("FESTIVAL STATION") -> RideSpecs("Festival City", 50, 120)
                upper.contains("PETIT VAPEUR") -> RideSpecs("Festival City", 90, 100)
                upper.contains("VOLT-O-VENT") -> RideSpecs("Festival City", 80, 105)
                upper.contains("BAND TOUR") || upper.contains("W.A.B") -> RideSpecs("Festival City", 50, 105)
                upper.contains("DOCK'N ROLL") || upper.contains("DOCK N ROLL") -> RideSpecs("Festival City", 90, 120)
                upper.contains("ON AIR") -> RideSpecs("Festival City", 90, 120)

                else -> null
            }
            ThemePark.WALIBI_HOLLAND -> when {
                // --- Main Street ---
                upper.contains("XPRESS") || upper.contains("PLATFORM 13") -> RideSpecs("Main Street", 140, 140)
                upper.contains("ROUE") || upper.contains("NORIA") || upper.contains("GRANDE ROUE") -> RideSpecs("Main Street", 0, 120)
                upper.contains("PAVILLON DE THÉ") || upper.contains("TAZAS") -> RideSpecs("Main Street", 0, 120)
                upper.contains("TOUR DES JARDINS") || upper.contains("COCHES") -> RideSpecs("Main Street", 0, 120)
                upper.contains("SUPER SWING") -> RideSpecs("Main Street", 100, 120)

                // --- Wilderness ---
                upper.contains("UNTAMED") -> RideSpecs("Wilderness", 120, 120)
                upper.contains("BLAST") -> RideSpecs("Wilderness", 140, 140)
                upper.contains("CASTLE") || upper.contains("MERLIN") -> RideSpecs("Wilderness", 0, 120)
                upper.contains("SKYDIVER") -> RideSpecs("Wilderness", 120, 120)

                // --- Speed Zone ---
                upper.contains("GOLIATH") -> RideSpecs("Speed Zone", 140, 140)
                upper.contains("SPACE SHOT") -> RideSpecs("Speed Zone", 140, 140)
                upper.contains("G-FORCE") || upper.contains("ENTERPRISE") -> RideSpecs("Speed Zone", 140, 140)
                upper.contains("SPACE KIDZ") -> RideSpecs("Speed Zone", 90, 90)

                // --- Speed Zone OFF_ROAD ---
                upper.contains("EAT MY DUST") -> RideSpecs("Speed Zone OFF_ROAD", 90, 120)
                upper.contains("WIND SEEKERS") -> RideSpecs("Speed Zone OFF_ROAD", 90, 105)
                upper.contains("COOL DOWN") || upper.contains("COOLDOWN") -> RideSpecs("Speed Zone OFF_ROAD", 0, 0, isWater = true)

                // --- Exotic ---
                upper.contains("CONDOR") -> RideSpecs("Exotic", 140, 140, 200)
                upper.contains("RIO GRANDE") -> RideSpecs("Exotic", 90, 140, isWater = true)
                upper.contains("SOMBREROS") -> RideSpecs("Exotic", 105, 120)
                upper.contains("TEQUILA TAXI") -> RideSpecs("Exotic", 110, 130)
                upper.contains("MINI TAXI") -> RideSpecs("Exotic", 0, 0, 140)

                // --- Zero Zone ---
                upper.contains("LOST GRAVITY") -> RideSpecs("Zero Zone", 140, 140)
                upper.contains("CRAZY RIVER") -> RideSpecs("Zero Zone", 100, 140, isWater = true)
                upper.contains("DRAKO") -> RideSpecs("Zero Zone", 90, 120)
                upper.contains("TOMAHAWK") -> RideSpecs("Zero Zone", 120, 120)
                upper.contains("EXPRESS") && !upper.contains("XPRESS") -> RideSpecs("Zero Zone", 0, 0)

                // --- Play Ground ---
                upper.contains("SPEED OF SOUND") -> RideSpecs("Play Ground", 130, 130)
                upper.contains("SPLASH BATTLE") -> RideSpecs("Play Ground", 90, 120, isWater = true)
                upper.contains("SPINNING VIBE") -> RideSpecs("Play Ground", 120, 120)
                upper.contains("MERRIE GO") || upper.contains("CARRUSEL") -> RideSpecs("Play Ground", 0, 110)

                // --- Walibi Play Land ---
                upper.contains("STUNT FLIGHT") -> RideSpecs("Walibi Play Land", 0, 105, 150)
                upper.contains("BUBBLE SWIRL") -> RideSpecs("Walibi Play Land", 0, 105)
                upper.contains("ZENITH") || upper.contains("GRAFFITI") -> RideSpecs("Walibi Play Land", 0, 105)
                upper.contains("HAUNTED HOUSE") || upper.contains("FUN RECORDER") -> RideSpecs("Walibi Play Land", 0, 105)
                upper.contains("HAAZ") || upper.contains("GARAGE") -> RideSpecs("Walibi Play Land", 0, 105)
                upper.contains("SHUTTLE") -> RideSpecs("Walibi Play Land", 0, 120)
                upper.contains("WORLD TOUR") -> RideSpecs("Walibi Play Land", 0, 105)

                // --- Novedad 2025 ---
                upper.contains("YOY") -> RideSpecs("YoY", 120, 120)

                else -> null
            }
            ThemePark.WALIBI_BELGIUM -> when {
                // --- Exotic World ---
                upper.contains("KONDAA") -> RideSpecs("Exotic World", 130, 130)
                upper.contains("TIKI-WAKA") -> RideSpecs("Exotic World", 100, 130)
                upper.contains("TIKI-TRAIL") || upper.contains("TIKI TRAIL") -> RideSpecs("Exotic World", 90, 120)

                // --- Karma World ---
                upper.contains("POPCORN REVENGE") -> RideSpecs("Karma World", 0, 120)
                upper.contains("COBRA") -> RideSpecs("Karma World", 130, 130)
                upper.contains("RADJA RIVER") -> RideSpecs("Karma World", 0, 140, isWater = true)
                upper.contains("PALAIS DU GÉNIE") || upper.contains("PALAIS DU GENIE") -> RideSpecs("Karma World", 105, 120)

                // --- Fun World ---
                upper.contains("FUN PILOT") -> RideSpecs("Fun World", 90, 120)
                upper.contains("GRAFFITI SHUTTLE") -> RideSpecs("Fun World", 90, 105)
                upper.contains("FUN PLAN") -> RideSpecs("Fun World", 0, 105)
                upper.contains("SQUAD") && upper.contains("TAXI") -> RideSpecs("Fun World", 0, 105)
                upper.contains("4X4 ADVENTURE") -> RideSpecs("Fun World", 0, 105)
                upper.contains("LITTLE SWING") -> RideSpecs("Fun World", 90, 105)

                // --- Wild West ---
                upper.contains("CALAMITY MINE") -> RideSpecs("Wild West", 100, 120)
                upper.contains("DALTON TERROR") -> RideSpecs("Wild West", 120, 140)
                upper.contains("BUZZSAW") -> RideSpecs("Wild West", 140, 140)
                upper.contains("SILVERTON") -> RideSpecs("Wild West", 90, 130)

                // --- Werewolf Zone (formerly Explorer's) ---
                upper.contains("WEREWOLF") || upper.contains("LOUP-GAROU") || upper.contains("LOUP GAROU") -> RideSpecs("Werewolf Zone", 120, 120)
                upper.contains("VAMPIRE") -> RideSpecs("Werewolf Zone", 130, 130, 200)
                upper.contains("WAVE SWINGER") -> RideSpecs("Werewolf Zone", 100, 120)
                upper.contains("MELODY ROAD") -> RideSpecs("Werewolf Zone", 0, 120)

                // --- Dock World (New 2025) ---
                upper.contains("PULSAR") -> RideSpecs("Dock World", 120, 120, isWater = true)
                upper.contains("PSYKÉ") || upper.contains("PSYKE") || upper.contains("TURBINE") -> RideSpecs("Dock World", 130, 140, 195)
                upper.contains("FLASH BACK") || upper.contains("FLASH-BACK") -> RideSpecs("Dock World", 100, 140, isWater = true)
                upper.contains("GRANDE ROUE") || upper.contains("BIG WHEEL") -> RideSpecs("Dock World", 0, 120)
                upper.contains("OCTOPUS") -> RideSpecs("Dock World", 110, 130)
                upper.contains("MECALODON") || upper.contains("MEGALODON") -> RideSpecs("Dock World", 100, 120, 195)
                upper.contains("STORMY") || upper.contains("DRAGON BOAT") -> RideSpecs("Dock World", 0, 105, isWater = true)

                // --- Ali Baba Zone ---
                upper.contains("TUTANKHAMON") -> RideSpecs("Ali Baba Zone", 0, 120)

                else -> null
            }
            ThemePark.GARDALAND -> when {
                // --- ADRENALINE ---
                upper.contains("OBLIVION") -> RideSpecs("Adrenaline", 140, 140, 195)
                upper.contains("RAPTOR") -> RideSpecs("Adrenaline", 140, 140, 195)
                upper.contains("BLUE TORNADO") -> RideSpecs("Adrenaline", 140, 140, 200)
                upper.contains("RED LITE") || upper.contains("SHAMAN") -> RideSpecs("Adrenaline", 120, 130)
                upper.contains("WOLF LEGEND") -> RideSpecs("Adrenaline", 105, 120) // New 2024
                upper.contains("SPACE VERTIGO") -> RideSpecs("Adrenaline", 130, 130, 190)

                // --- ADVENTURE ---
                upper.contains("MAMMUT") -> RideSpecs("Adventure", 110, 130)
                upper.contains("KUNG FU PANDA") || upper.contains("DRAGON RUSH") -> RideSpecs("Adventure", 110, 130, 200)
                upper.contains("MR. PING") || upper.contains("ROCKET FACTORY") -> RideSpecs("Adventure", 0, 110)
                upper.contains("FUGA DA ATLANTIDE") || upper.contains("ATLANTIDE") -> RideSpecs("Adventure", 110, 130, isWater = true)
                upper.contains("COLORADO BOAT") || upper.contains("COLORADO") -> RideSpecs("Adventure", 100, 130, isWater = true)
                upper.contains("JUNGLE RAPIDS") || upper.contains("RAPIDS") -> RideSpecs("Adventure", 0, 120, isWater = true)
                upper.contains("JUMANJI") && upper.contains("ADVENTURE") -> RideSpecs("Adventure", 0, 107)
                upper.contains("JUMANJI") && upper.contains("LABYRINTH") -> RideSpecs("Adventure", 0, 100)
                upper.contains("CORSARI") || upper.contains("ANIMAL TREASURE") -> RideSpecs("Adventure", 0, 107)
                upper.contains("CINEMA 4D") -> RideSpecs("Adventure", 0, 120)
                upper.contains("MAGIC HOUSE") -> RideSpecs("Adventure", 0, 120)

                // --- FANTASY (Fantasy Kingdom) ---
                upper.contains("VOLAPLANO") -> RideSpecs("Fantasy Kingdom", 0, 105)
                upper.contains("ORTOBRUCO") -> RideSpecs("Fantasy Kingdom", 100, 110)
                upper.contains("DOREMISOLAS") || upper.contains("DOREMIFARM") -> RideSpecs("Fantasy Kingdom", 0, 105)
                upper.contains("PETER PAN") -> RideSpecs("Fantasy Kingdom", 0, 105)
                upper.contains("BABY PILOTA") || upper.contains("BABY CORSARO") || upper.contains("BABY TOUR") || upper.contains("BABY CANOE") || upper.contains("BABY CAVALLI") -> RideSpecs("Fantasy Kingdom", 0, 105)
                upper.contains("ALBERO") -> RideSpecs("Fantasy Kingdom", 0, 0)
                upper.contains("FLYING ISLAND") -> RideSpecs("Fantasy Kingdom", 0, 130)
                upper.contains("TRANSGARDALAND") || upper.contains("MONOROTAIA") -> RideSpecs("Fantasy Kingdom", 0, 120)
                upper.contains("GIOSTRA CAVALLI") -> RideSpecs("Fantasy Kingdom", 0, 105)
                upper.contains("FUNNY EXPRESS") -> RideSpecs("Fantasy Kingdom", 0, 105)
                upper.contains("SUPERBABY") -> RideSpecs("Fantasy Kingdom", 0, 0, 100)
                upper.contains("SALTOMATTO") -> RideSpecs("Fantasy Kingdom", 90, 105)
                upper.contains("PREZZEMOLO LAND") || upper.contains("PREZZEMOLO MAGIC") -> RideSpecs("Fantasy Kingdom", 0, 0)

                // --- FANTASY (Peppa Pig Land) ---
                upper.contains("NONNO PIG") || upper.contains("TRENINO") -> RideSpecs("Peppa Pig Land", 0, 100)
                upper.contains("MONGOLFIERA") -> RideSpecs("Peppa Pig Land", 0, 100)
                upper.contains("ISOLA DEI PIRATI") -> RideSpecs("Peppa Pig Land", 0, 100)
                upper.contains("PEPPA") -> RideSpecs("Peppa Pig Land", 0, 100)

                else -> null
            }
            ThemePark.UNIVERSAL_HOLLYWOOD -> when {
                // --- UPPER LOT ---
                upper.contains("HOLLYWOOD DRIFT") || (upper.contains("FAST") && upper.contains("FURIOUS")) -> RideSpecs("Upper Lot - Fast & Furious", 122, 122)
                upper.contains("FORBIDDEN JOURNEY") -> RideSpecs("Upper Lot - Wizarding World", 122, 122)
                upper.contains("HIPPOGRIFF") -> RideSpecs("Upper Lot - Wizarding World", 99, 122)
                upper.contains("SIMPSONS") -> RideSpecs("Upper Lot - Springfield", 102, 122)
                upper.contains("MINION MAYHEM") -> RideSpecs("Upper Lot - Minion Land", 102, 122)
                upper.contains("SECRET LIFE OF PETS") || upper.contains("OFF THE LEASH") -> RideSpecs("Upper Lot - Pets Place", 86, 122)
                upper.contains("SILLY SWIRLY") -> RideSpecs("Upper Lot - Super Silly Fun Land", 0, 122)
                upper.contains("STUDIO TOUR") -> RideSpecs("Upper Lot - Backlot Access", 0, 0)

                // --- LOWER LOT ---
                upper.contains("MARIO KART") || upper.contains("BOWSER") -> RideSpecs("Lower Lot - Nintendo World", 107, 122)
                upper.contains("JURASSIC WORLD") -> RideSpecs("Lower Lot - Jurassic Cove", 107, 122, isWater = true)
                upper.contains("MUMMY") -> RideSpecs("Lower Lot - Production Plaza", 122, 122, 203)
                upper.contains("TRANSFORMERS") -> RideSpecs("Lower Lot - Production Plaza", 102, 122)

                else -> null
            }
            ThemePark.SILVER_DOLLAR_CITY -> when {
                // --- Mid-Town ---
                upper.contains("WILDFIRE") -> RideSpecs("Mid-Town", 132, 132)
                upper.contains("BARN SWING") -> RideSpecs("Mid-Town", 122, 122)
                upper.contains("STEAM TRAIN") -> RideSpecs("Mid-Town", 0, 0)
                upper.contains("MARVEL CAVE") -> RideSpecs("Mid-Town", 0, 0)
                upper.contains("GRANDFATHER'S MANSION") -> RideSpecs("Mid-Town", 0, 0)

                // --- Time Traveler Area ---
                upper.contains("TIME TRAVELER") -> RideSpecs("Time Traveler Area", 130, 130)

                // --- Hugo's Hill Street & Outlaw Run Area ---
                upper.contains("OUTLAW RUN") -> RideSpecs("Hugo's Hill Street & Outlaw Run Area", 122, 122)
                upper.contains("THUNDERATION") -> RideSpecs("Hugo's Hill Street & Outlaw Run Area", 91, 107)

                // --- Fireman's Landing ---
                upper.contains("FIREFALL") -> RideSpecs("Fireman's Landing", 117, 132)
                upper.contains("FIRE SPOTTER") -> RideSpecs("Fireman's Landing", 0, 91)
                upper.contains("FIREMAN'S FLYER") -> RideSpecs("Fireman's Landing", 91, 102)
                upper.contains("UP THE LADDER") -> RideSpecs("Fireman's Landing", 91, 91, 142)
                upper.contains("DIZZY DOGS") -> RideSpecs("Fireman's Landing", 0, 91)
                upper.contains("FIRE WAGON FRENZY") -> RideSpecs("Fireman's Landing", 0, 91)
                upper.contains("FIREHOUSE PLAY PLACE") -> RideSpecs("Fireman's Landing", 0, 0)

                // --- Grand Exposition ---
                upper.contains("GRAND EXPOSITION COASTER") -> RideSpecs("Grand Exposition", 91, 91, 142)
                upper.contains("TEA PARTY") -> RideSpecs("Grand Exposition", 0, 91)
                upper.contains("HAPPY FROGS") -> RideSpecs("Grand Exposition", 0, 91, 142)
                upper.contains("WAVE CAROUSEL") -> RideSpecs("Grand Exposition", 91, 122)
                upper.contains("ELECTRO SPIN") -> RideSpecs("Grand Exposition", 122, 122)
                upper.contains("MIGHTY GALLEON") -> RideSpecs("Grand Exposition", 91, 122)
                upper.contains("RACING REGATTA") -> RideSpecs("Grand Exposition", 91, 122)
                upper.contains("WINGS OF WONDER") -> RideSpecs("Grand Exposition", 0, 91)
                upper.contains("LADYBUGS") -> RideSpecs("Grand Exposition", 91, 91, 140)
                upper.contains("ELEPHANT MARCH") -> RideSpecs("Grand Exposition", 91, 122)

                // --- The Riverfront & Riverblast Area ---
                upper.contains("MYSTIC RIVER FALLS") -> RideSpecs("The Riverfront & Riverblast Area", 102, 122, isWater = true)
                upper.contains("FLOODED MINE") -> RideSpecs("The Riverfront & Riverblast Area", 0, 91)
                upper.contains("AMERICAN PLUNGE") -> RideSpecs("The Riverfront & Riverblast Area", 91, 122, isWater = true)
                upper.contains("RIVERBLAST") -> RideSpecs("The Riverfront & Riverblast Area", 0, 122, isWater = true)

                // --- Crossroads & The Fire District ---
                upper.contains("FIRE IN THE HOLE") -> RideSpecs("Crossroads & The Fire District", 91, 122)
                upper.contains("POWDERKEG") || upper.contains("POWDER KEG") -> RideSpecs("Crossroads & The Fire District", 107, 122)

                // --- Half Dollar Holler ---
                upper.contains("HIGH-LOW SILOS") -> RideSpecs("Half Dollar Holler", 102, 122, 203)
                upper.contains("HUGO & MARY") -> RideSpecs("Half Dollar Holler", 0, 107)

                else -> null
            }
            ThemePark.DISNEYLAND_CALIFORNIA -> when {
                // --- Main Street, U.S.A. ---
                upper.contains("MAIN STREET VEHICLES") || upper.contains("OMNIBUS") || upper.contains("STREETCAR") || upper.contains("FIRE ENGINE") || upper.contains("CARNATION CAR") -> RideSpecs("Main Street, U.S.A.", 0, 0)
                upper.contains("MR. LINCOLN") || upper.contains("DISNEY GALLERY") || upper.contains("OPERA HOUSE") || upper.contains("MAGICAL LIFE") || upper.contains("MAIN STREET CINEMA") -> RideSpecs("Main Street, U.S.A.", 0, 0)
                upper.contains("RAILROAD") && !upper.contains("NEW ORLEANS") && !upper.contains("FANTASYLAND") && !upper.contains("TOMORROWLAND") && !upper.contains("TOONTOWN") -> RideSpecs("Main Street, U.S.A.", 0, 0)

                // --- Adventureland ---
                upper.contains("INDIANA JONES") -> RideSpecs("Adventureland", 117, 117)
                upper.contains("JUNGLE CRUISE") -> RideSpecs("Adventureland", 0, 0)
                upper.contains("TIKI ROOM") -> RideSpecs("Adventureland", 0, 0)
                upper.contains("ADVENTURELAND TREEHOUSE") || upper.contains("TARZAN'S TREEHOUSE") -> RideSpecs("Adventureland", 0, 0)

                // --- New Orleans Square ---
                upper.contains("PIRATES OF THE CARIBBEAN") -> RideSpecs("New Orleans Square", 0, 0)
                upper.contains("HAUNTED MANSION") -> RideSpecs("New Orleans Square", 0, 0)
                upper.contains("RAILROAD") && upper.contains("NEW ORLEANS") -> RideSpecs("New Orleans Square", 0, 0)

                // --- Critter Country ---
                upper.contains("TIANA") || upper.contains("BAYOU ADVENTURE") -> RideSpecs("Critter Country", 102, 102, isWater = true)
                upper.contains("WINNIE THE POOH") -> RideSpecs("Critter Country", 0, 0)
                upper.contains("EXPLORER CANOES") -> RideSpecs("Critter Country", 0, 0)

                // --- Frontierland ---
                upper.contains("BIG THUNDER MOUNTAIN") -> RideSpecs("Frontierland", 102, 102)
                upper.contains("MARK TWAIN") -> RideSpecs("Frontierland", 0, 0)
                upper.contains("SAILING SHIP COLUMBIA") -> RideSpecs("Frontierland", 0, 0)
                upper.contains("TOM SAWYER ISLAND") || upper.contains("PIRATE'S LAIR") -> RideSpecs("Frontierland", 0, 0)
                upper.contains("FRONTIERLAND SHOOTIN") -> RideSpecs("Frontierland", 0, 0)

                // --- Star Wars: Galaxy's Edge ---
                upper.contains("RISE OF THE RESISTANCE") -> RideSpecs("Star Wars: Galaxy's Edge", 102, 102)
                upper.contains("SMUGGLERS RUN") || upper.contains("MILLENNIUM FALCON") -> RideSpecs("Star Wars: Galaxy's Edge", 97, 97)

                // --- Fantasyland ---
                upper.contains("MATTERHORN BOBSLEDS") -> RideSpecs("Fantasyland", 107, 107)
                upper.contains("PETER PAN") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("ALICE IN WONDERLAND") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("SNOW WHITE") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("PINOCCHIO") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("MR. TOAD") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("SMALL WORLD") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("STORYBOOK LAND") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("CASEY JR") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("DUMBO") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("MAD TEA PARTY") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("KING ARTHUR CARROUSEL") || upper.contains("CARROUSEL") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("SLEEPING BEAUTY CASTLE") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("FANTASYLAND THEATRE") || upper.contains("BLUEY") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("RAILROAD") && (upper.contains("FANTASYLAND") || upper.contains("TOONTOWN")) -> RideSpecs("Fantasyland", 0, 0)

                // --- Mickey's Toontown ---
                upper.contains("RUNAWAY RAILWAY") -> RideSpecs("Mickey's Toontown", 0, 0)
                upper.contains("ROGER RABBIT") -> RideSpecs("Mickey's Toontown", 0, 0)
                upper.contains("GADGETCOASTER") || upper.contains("GADGET'S") -> RideSpecs("Mickey's Toontown", 89, 89)
                upper.contains("CENToONIAL PARK") || upper.contains("GOOFY'S HOW-TO-PLAY") || upper.contains("DONALD'S DUCK POND") -> RideSpecs("Mickey's Toontown", 0, 0)
                upper.contains("MICKEY'S HOUSE") || upper.contains("MINNIE'S HOUSE") -> RideSpecs("Mickey's Toontown", 0, 0)

                // --- Tomorrowland ---
                upper.contains("SPACE MOUNTAIN") -> RideSpecs("Tomorrowland", 102, 102)
                upper.contains("STAR TOURS") -> RideSpecs("Tomorrowland", 102, 102)
                upper.contains("BUZZ LIGHTYEAR") -> RideSpecs("Tomorrowland", 0, 0)
                upper.contains("FINDING NEMO") || upper.contains("SUBMARINE VOYAGE") -> RideSpecs("Tomorrowland", 0, 0)
                upper.contains("AUTOPIA") -> RideSpecs("Tomorrowland", 81, 137)
                upper.contains("MONORAIL") -> RideSpecs("Tomorrowland", 0, 0)
                upper.contains("ASTRO ORBITOR") -> RideSpecs("Tomorrowland", 0, 0)
                upper.contains("PIXAR SHORT FILM") -> RideSpecs("Tomorrowland", 0, 0)
                upper.contains("RAILROAD") && upper.contains("TOMORROWLAND") -> RideSpecs("Tomorrowland", 0, 0)

                else -> null
            }
            ThemePark.DISNEY_CALIFORNIA_ADVENTURE -> when {
                // --- Buena Vista Street ---
                upper.contains("RED CAR TROLLEY") -> RideSpecs("Buena Vista Street", 0, 0)

                // --- Hollywood Land ---
                upper.contains("MONSTERS") && upper.contains("MIKE") -> RideSpecs("Hollywood Land", 0, 0)
                upper.contains("ANIMATION ACADEMY") -> RideSpecs("Hollywood Land", 0, 0)
                upper.contains("SORCERER'S WORKSHOP") -> RideSpecs("Hollywood Land", 0, 0)
                upper.contains("TURTLE TALK") -> RideSpecs("Hollywood Land", 0, 0)
                upper.contains("PHILHARMAGIC") -> RideSpecs("Hollywood Land", 0, 0)

                // --- Avengers Campus ---
                upper.contains("MISSION: BREAKOUT") || upper.contains("GUARDIANS") -> RideSpecs("Avengers Campus", 102, 102)
                upper.contains("WEB SLINGERS") || upper.contains("SPIDER") -> RideSpecs("Avengers Campus", 0, 0)

                // --- Cars Land ---
                upper.contains("RADIATOR SPRINGS") -> RideSpecs("Cars Land", 102, 102)
                upper.contains("MATER") && upper.contains("JUNKYARD") -> RideSpecs("Cars Land", 81, 81)
                upper.contains("LUIGI") && upper.contains("ROLLICKIN") -> RideSpecs("Cars Land", 81, 81)

                // --- San Fransokyo Square ---
                upper.contains("BAKERY TOUR") -> RideSpecs("San Fransokyo Square", 0, 0)

                // --- Pixar Pier ---
                upper.contains("INCREDICOASTER") -> RideSpecs("Pixar Pier", 122, 122)
                upper.contains("TOY STORY") && upper.contains("MANIA") -> RideSpecs("Pixar Pier", 0, 0)
                upper.contains("PAL-A-ROUND") && upper.contains("SWINGING") && !upper.contains("NON") -> RideSpecs("Pixar Pier", 0, 0)
                upper.contains("PAL-A-ROUND") && upper.contains("NON-SWINGING") -> RideSpecs("Pixar Pier", 0, 0)
                upper.contains("INSIDE OUT") || upper.contains("EMOTIONAL WHIRLWIND") -> RideSpecs("Pixar Pier", 0, 0)
                upper.contains("JESSIE") && upper.contains("CAROUSEL") -> RideSpecs("Pixar Pier", 0, 0)
                upper.contains("GAMES OF PIXAR PIER") -> RideSpecs("Pixar Pier", 0, 0)

                // --- Paradise Gardens Park ---
                upper.contains("LITTLE MERMAID") || upper.contains("ARIEL") -> RideSpecs("Paradise Gardens Park", 0, 0)
                upper.contains("GOOFY'S SKY SCHOOL") -> RideSpecs("Paradise Gardens Park", 107, 107)
                upper.contains("SYMPHONY SWINGS") -> RideSpecs("Paradise Gardens Park", 102, 122)
                upper.contains("GOLDEN ZEPHYR") -> RideSpecs("Paradise Gardens Park", 0, 0)
                upper.contains("JUMPIN' JELLYFISH") -> RideSpecs("Paradise Gardens Park", 102, 102)

                // --- Grizzly Peak ---
                upper.contains("SOARIN") -> RideSpecs("Grizzly Peak", 102, 102)
                upper.contains("GRIZZLY RIVER") -> RideSpecs("Grizzly Peak", 107, 107, isWater = true)
                upper.contains("REDWOOD CREEK") -> RideSpecs("Grizzly Peak", 0, 0)

                else -> null
            }
            ThemePark.MOVIE_PARK_GER -> when {
                // --- Hollywood Street Set ---
                upper.contains("STUDIO TOUR") -> RideSpecs("Hollywood Street Set", 110, 130)
                upper.contains("AREA 51") -> RideSpecs("Hollywood Street Set", 120, 140, isWater = true)
                upper.contains("TIME RIDERS") -> RideSpecs("Hollywood Street Set", 0, 0)
                upper.contains("FORBIDDEN CHAMBER") -> RideSpecs("Hollywood Street Set", 0, 0)

                // --- Streets of New York ---
                upper.contains("NYC TRANSFORMER") -> RideSpecs("Streets of New York", 140, 140, 195)
                upper.contains("VAN HELSING") -> RideSpecs("Streets of New York", 120, 120)

                // --- Federation Plaza ---
                upper.contains("STAR TREK") -> RideSpecs("Federation Plaza", 130, 130, 195)

                // --- The Old West ---
                upper.contains("BANDIT") -> RideSpecs("The Old West", 120, 140)
                upper.contains("HIGH FALL") -> RideSpecs("The Old West", 145, 145, 195)
                upper.contains("SIDE KICK") -> RideSpecs("The Old West", 120, 140)
                upper.contains("MP-XPRESS") || upper.contains("IRON CLAW") -> RideSpecs("The Old West", 130, 130, 200)

                // --- Nickland ---
                upper.contains("JIMMY NEUTRON") -> RideSpecs("Nickland", 95, 130)
                upper.contains("BACKYARDIGANS") || upper.contains("MISSION TO MARS") -> RideSpecs("Nickland", 95, 120)
                upper.contains("PAW PATROL") || upper.contains("ADVENTURE TOUR") -> RideSpecs("Nickland", 90, 120)
                upper.contains("ZUMA") -> RideSpecs("Nickland", 90, 120)
                upper.contains("SPONGEBOB") -> RideSpecs("Nickland", 90, 120, isWater = true)
                upper.contains("FAIRY WORLD") -> RideSpecs("Nickland", 90, 120)
                upper.contains("AVATAR") -> RideSpecs("Nickland", 100, 120, 195)
                upper.contains("NINJA TURTLES") -> RideSpecs("Nickland", 105, 120)
                upper.contains("DORA") -> RideSpecs("Nickland", 85, 120, isWater = true)
                upper.contains("DIEGO") -> RideSpecs("Nickland", 90, 105)
                upper.contains("SEA SWING") -> RideSpecs("Nickland", 100, 120)
                upper.contains("BARNYARD BUMPERS") -> RideSpecs("Nickland", 100, 120)
                upper.contains("SPLISH SPLASH") -> RideSpecs("Nickland", 90, 120, isWater = true)
                upper.contains("SKYE") -> RideSpecs("Nickland", 0, 0)
                upper.contains("SPLAT-O-SPHERE") -> RideSpecs("Nickland", 120, 120)
                upper.contains("RESCUE 112") -> RideSpecs("Nickland", 90, 105)

                // --- Santa Monica Pier ---
                upper.contains("GHOST CHASERS") -> RideSpecs("Santa Monica Pier", 110, 120, 195)
                upper.contains("SANTA MONICA WHEEL") -> RideSpecs("Santa Monica Pier", 0, 0)
                upper.contains("CRAZY SURF") -> RideSpecs("Santa Monica Pier", 120, 120)
                upper.contains("STORMY CRUISE") -> RideSpecs("Santa Monica Pier", 0, 0)
                upper.contains("PIER SIDE CAROUSEL") || upper.contains("PIER 51") || upper.contains("FAIRGROUND") -> RideSpecs("Santa Monica Pier", 100, 120)

                // --- Adventure Lagoon ---
                upper.contains("EXCALIBUR") -> RideSpecs("Adventure Lagoon", 110, 130, isWater = true)

                else -> null
            }
            ThemePark.DMK -> when {
                // --- MAIN STREET, U.S.A. ---
                upper.contains("RAILROAD") && upper.contains("MAIN STREET") -> RideSpecs("Main Street, U.S.A.", 0, 0)
                upper.contains("VEHICLES") -> RideSpecs("Main Street, U.S.A.", 0, 0)
                upper.contains("TOWN SQUARE THEATER") || upper.contains("MICKEY") -> RideSpecs("Main Street, U.S.A.", 0, 0)

                // --- ADVENTURELAND ---
                upper.contains("PIRATE") -> RideSpecs("Adventureland", 0, 0)
                upper.contains("JUNGLE CRUISE") -> RideSpecs("Adventureland", 0, 0)
                upper.contains("MAGIC CARPETS") -> RideSpecs("Adventureland", 0, 0)
                upper.contains("TIKI ROOM") -> RideSpecs("Adventureland", 0, 0)
                upper.contains("SWISS FAMILY TREEHOUSE") -> RideSpecs("Adventureland", 0, 0)
                upper.contains("SEVEN SEAS") -> RideSpecs("Adventureland", 0, 0)

                // --- FRONTIERLAND ---
                upper.contains("BIG THUNDER") -> RideSpecs("Frontierland", 102, 102)
                upper.contains("TIANA") -> RideSpecs("Frontierland", 102, 102, isWater = true)
                upper.contains("COUNTRY BEAR") -> RideSpecs("Frontierland", 0, 0)
                upper.contains("TOM SAWYER") -> RideSpecs("Frontierland", 0, 0)
                upper.contains("RAILROAD") && upper.contains("FRONTIERLAND") -> RideSpecs("Frontierland", 0, 0)

                // --- LIBERTY SQUARE ---
                upper.contains("HAUNTED MANSION") -> RideSpecs("Liberty Square", 0, 0)
                upper.contains("RIVERBOAT") -> RideSpecs("Liberty Square", 0, 0)
                upper.contains("HALL OF PRESIDENTS") -> RideSpecs("Liberty Square", 0, 0)

                // --- FANTASYLAND ---
                upper.contains("SEVEN DWARFS") -> RideSpecs("Fantasyland", 97, 97)
                upper.contains("PETER PAN") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("MERMAID") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("SMALL WORLD") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("WINNIE THE POOH") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("MAD TEA PARTY") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("CARROUSEL") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("DUMBO") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("BARNSTORMER") -> RideSpecs("Fantasyland", 89, 89)
                upper.contains("PHILHARMAGIC") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("BELLE") || upper.contains("ENCHANTED TALES") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("CASEY JR") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("CASTLE") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("FAIRYTALE HALL") || upper.contains("PRINCESS") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("ARIEL") && upper.contains("GROTTO") -> RideSpecs("Fantasyland", 0, 0)
                upper.contains("RAILROAD") && upper.contains("FANTASYLAND") -> RideSpecs("Fantasyland", 0, 0)

                // --- TOMORROWLAND ---
                upper.contains("TRON") -> RideSpecs("Tomorrowland", 122, 122)
                upper.contains("SPACE MOUNTAIN") -> RideSpecs("Tomorrowland", 112, 112)
                upper.contains("BUZZ LIGHTYEAR") -> RideSpecs("Tomorrowland", 0, 0)
                upper.contains("PEOPLEMOVER") -> RideSpecs("Tomorrowland", 0, 0)
                upper.contains("SPEEDWAY") -> RideSpecs("Tomorrowland", 81, 137)
                upper.contains("ASTRO ORBITER") -> RideSpecs("Tomorrowland", 0, 0)
                upper.contains("CAROUSEL OF PROGRESS") -> RideSpecs("Tomorrowland", 0, 0)
                upper.contains("LAUGH FLOOR") -> RideSpecs("Tomorrowland", 0, 0)

                else -> null
            }
            ThemePark.EPCOT -> when {
                // --- WORLD CELEBRATION ---
                upper.contains("SPACESHIP EARTH") || upper.contains("PROJECT TOMORROW") -> RideSpecs("World Celebration", 0, 0)
                upper.contains("FIGMENT") || upper.contains("IMAGINATION") || upper.contains("IMAGEWORKS") -> RideSpecs("World Celebration", 0, 0)
                upper.contains("SHORT FILM") || upper.contains("PIXAR SHORT FILM") || upper.contains("MAGIC EYE") -> RideSpecs("World Celebration", 0, 0)
                upper.contains("MEET") && (upper.contains("MICKEY") || upper.contains("MINNIE") || upper.contains("GOOFY") || upper.contains("JOY") || upper.contains("FIGMENT")) -> RideSpecs("World Celebration", 0, 0)
                upper.contains("ODYSSEY") -> RideSpecs("World Celebration", 0, 0)

                // --- WORLD DISCOVERY ---
                upper.contains("COSMIC REWIND") || upper.contains("GUARDIANS") -> RideSpecs("World Discovery", 107, 107)
                upper.contains("TEST TRACK") -> RideSpecs("World Discovery", 102, 102)
                upper.contains("ORANGE MISSION") || (upper.contains("MISSION") && upper.contains("SPACE") && (upper.contains("ORANGE") || upper.contains("NARANJA"))) -> RideSpecs("World Discovery", 112, 112)
                upper.contains("GREEN MISSION") || (upper.contains("MISSION") && upper.contains("SPACE") && (upper.contains("GREEN") || upper.contains("VERDE"))) -> RideSpecs("World Discovery", 102, 102)
                upper.contains("ADVANCED TRAINING LAB") || (upper.contains("MISSION") && upper.contains("SPACE")) -> RideSpecs("World Discovery", 112, 112)

                // --- WORLD NATURE ---
                upper.contains("SOARIN") || upper.contains("AWESOME PLANET") || upper.contains("LIVING WITH THE LAND") -> RideSpecs("World Nature", 102, 102) // Soarin specs
                // Resetting for non-thrill Land rides
                upper.contains("LIVING WITH THE LAND") || upper.contains("AWESOME PLANET") -> RideSpecs("World Nature", 0, 0)
                upper.contains("NEMO") || upper.contains("THE SEAS") || upper.contains("SEABASE") || upper.contains("TURTLE TALK") || upper.contains("BRUCE") || upper.contains("SHARK WORLD") -> RideSpecs("World Nature", 0, 0)
                upper.contains("MOANA") || upper.contains("JOURNEY OF WATER") -> RideSpecs("World Nature", 0, 0)

                // --- WORLD SHOWCASE (General Rules for Countries) ---
                upper.contains("MEXICO") || upper.contains("GRAN FIESTA") || upper.contains("DONALD") || upper.contains("THREE CABALLEROS") -> RideSpecs("World Showcase", 0, 0, isWater = true)
                upper.contains("NORWAY") || upper.contains("FROZEN") || upper.contains("ANNA") || upper.contains("ELSA") || upper.contains("STAVE CHURCH") -> RideSpecs("World Showcase", 0, 0, isWater = true)
                upper.contains("CHINA") || upper.contains("REFLECTIONS OF CHINA") || upper.contains("MULAN") || upper.contains("WHISPERING WILLOWS") -> RideSpecs("World Showcase", 0, 0)
                upper.contains("GERMANY") || upper.contains("SNOW WHITE") -> RideSpecs("World Showcase", 0, 0)
                upper.contains("ITALY") -> RideSpecs("World Showcase", 0, 0)
                upper.contains("AMERICAN ADVENTURE") || upper.contains("AMERICAN HERITAGE") || upper.contains("ARTS AND HISTORY") -> RideSpecs("World Showcase", 0, 0)
                upper.contains("JAPAN") || upper.contains("BIJUTSU-KAN") -> RideSpecs("World Showcase", 0, 0)
                upper.contains("MOROCCO") || upper.contains("JASMINE") -> RideSpecs("World Showcase", 0, 0)
                upper.contains("FRANCE") || upper.contains("RATATOUILLE") || upper.contains("REMY") || upper.contains("BEAUTY AND THE BEAST") || upper.contains("IMPRESSIONS DE FRANCE") || upper.contains("PALAIS DU CIN") -> RideSpecs("World Showcase", 0, 0)
                upper.contains("UNITED KINGDOM") || upper.contains("ALICE") || upper.contains("MARY POPPINS") || upper.contains("WINNIE THE POOH") -> RideSpecs("World Showcase", 0, 0)
                upper.contains("CANADA") || upper.contains("CANADA FAR AND WIDE") -> RideSpecs("World Showcase", 0, 0)
                
                // Generic characters and events in Showcase
                upper.contains("MEET") && (upper.contains("PRINCESS") || upper.contains("AURORA") || upper.contains("BELLE") || upper.contains("MULAN") || upper.contains("SNOW WHITE")) -> RideSpecs("World Showcase", 0, 0)
                upper.contains("KIDCOT") || upper.contains("INTERNATIONAL GATEWAY") -> RideSpecs("World Showcase", 0, 0)

                else -> null
            }
            ThemePark.DHS -> when {
                // --- Hollywood Boulevard ---
                upper.contains("RUNAWAY RAILWAY") -> RideSpecs("Hollywood Boulevard", 0, 0)

                // --- Sunset Boulevard ---
                upper.contains("TOWER OF TERROR") -> RideSpecs("Sunset Boulevard", 102, 102)
                upper.contains("ROCK 'N' ROLLER COASTER") -> RideSpecs("Sunset Boulevard", 122, 122)
                upper.contains("BEAUTY AND THE BEAST") -> RideSpecs("Sunset Boulevard", 0, 0)
                upper.contains("LIGHTNING MCQUEEN") || upper.contains("RACING ACADEMY") || upper.contains("VILLAINS") -> RideSpecs("Sunset Boulevard", 0, 0)

                // --- Echo Lake ---
                upper.contains("STAR TOURS") -> RideSpecs("Echo Lake", 102, 102)
                upper.contains("INDIANA JONES") -> RideSpecs("Echo Lake", 0, 0)
                upper.contains("FROZEN SING-ALONG") -> RideSpecs("Echo Lake", 0, 0)
                upper.contains("VACATION FUN") -> RideSpecs("Echo Lake", 0, 0)
                upper.contains("CELEBRITY SPOTLIGHT") || upper.contains("OLAF") -> RideSpecs("Echo Lake", 0, 0)
                upper.contains("RED CARPET DREAMS") || upper.contains("MICKEY") && upper.contains("MINNIE") && !upper.contains("RAILWAY") -> RideSpecs("Echo Lake", 0, 0)

                // --- Grand Avenue & Muppet Courtyard ---
                upper.contains("MUPPET*VISION") || upper.contains("MUPPET") -> RideSpecs("Grand Avenue & Muppet Courtyard", 0, 0)

                // --- Star Wars: Galaxy's Edge ---
                upper.contains("RISE OF THE RESISTANCE") -> RideSpecs("Star Wars: Galaxy's Edge", 102, 102)
                upper.contains("SMUGGLERS RUN") || upper.contains("MILLENNIUM FALCON") -> RideSpecs("Star Wars: Galaxy's Edge", 97, 97)

                // --- Toy Story Land ---
                upper.contains("SLINKY DOG DASH") -> RideSpecs("Toy Story Land", 97, 97)
                upper.contains("TOY STORY") && upper.contains("MANIA") -> RideSpecs("Toy Story Land", 0, 0)
                upper.contains("ALIEN SWIRLING SAUCERS") -> RideSpecs("Toy Story Land", 81, 81)
                upper.contains("PIXAR PLAZA") || upper.contains("JOY") || upper.contains("EDNA MODE") -> RideSpecs("Toy Story Land", 0, 0)

                // --- Animation Courtyard ---
                upper.contains("WALT DISNEY PRESENTS") -> RideSpecs("Animation Courtyard", 0, 0)
                upper.contains("DISNEY JUNIOR") -> RideSpecs("Animation Courtyard", 0, 0)
                upper.contains("ARIEL") -> RideSpecs("Animation Courtyard", 0, 0)

                else -> null
            }
            ThemePark.ANIMAL_KINGDOM -> when {
                // --- PANDORA ---
                upper.contains("FLIGHT OF PASSAGE") || (upper.contains("FLIGHT") && upper.contains("PASSAGE")) -> RideSpecs("Pandora – The World of Avatar", 112, 112)
                upper.contains("NA'VI RIVER") || upper.contains("NAVI RIVER") -> RideSpecs("Pandora – The World of Avatar", 0, 0, isWater = true)

                // --- ASIA ---
                upper.contains("EXPEDITION EVEREST") || upper.contains("EVEREST") -> RideSpecs("Asia", 112, 112)
                upper.contains("KALI RIVER") || upper.contains("KALI RAPIDS") -> RideSpecs("Asia", 97, 97, isWater = true)
                upper.contains("MAHARAJAH") || upper.contains("JUNGLE TREK") -> RideSpecs("Asia", 0, 0)
                upper.contains("FEATHERED FRIENDS") -> RideSpecs("Asia", 0, 0)

                // --- AFRICA ---
                upper.contains("KILIMANJARO") || upper.contains("SAFARIS") -> RideSpecs("Africa", 0, 0)
                upper.contains("GORILLA FALLS") || upper.contains("EXPLORATION TRAIL") -> RideSpecs("Africa", 0, 0)
                upper.contains("WILDLIFE EXPRESS") && upper.contains("TRAIN") -> RideSpecs("Africa", 0, 0)

                // --- DINOLAND U.S.A. ---
                upper.contains("DINOSAUR") -> RideSpecs("DinoLand U.S.A.", 102, 102)
                upper.contains("TRICERATOP") -> RideSpecs("DinoLand U.S.A.", 0, 0)
                upper.contains("BONEYARD") -> RideSpecs("DinoLand U.S.A.", 0, 0)

                // --- DISCOVERY ISLAND ---
                upper.contains("BUG") || upper.contains("TOUGH TO BE A BUG") -> RideSpecs("Discovery Island", 0, 0)
                upper.contains("DISCOVERY ISLAND TRAILS") -> RideSpecs("Discovery Island", 0, 0)
                upper.contains("ADVENTURERS OUTPOST") || (upper.contains("MEET") && upper.contains("MICKEY")) -> RideSpecs("Discovery Island", 0, 0)
                upper.contains("WILDERNESS EXPLORERS") -> RideSpecs("Discovery Island", 0, 0)
                upper.contains("TREE OF LIFE") -> RideSpecs("Discovery Island", 0, 0)
                upper.contains("ZOOTOPIA") -> RideSpecs("Discovery Island", 0, 0)

                // --- RAFIKI'S PLANET WATCH ---
                upper.contains("AFFECTION SECTION") -> RideSpecs("Rafiki's Planet Watch", 0, 0)
                upper.contains("CONSERVATION STATION") || upper.contains("ANIMATION EXPERIENCE") || upper.contains("ANIMAL CARE") -> RideSpecs("Rafiki's Planet Watch", 0, 0)

                // --- OASIS ---
                upper.contains("OASIS EXHIBITS") -> RideSpecs("Oasis", 0, 0)

                else -> null
            }
            ThemePark.UNIVERSAL_EPIC_UNIVERSE -> when {
                // --- Celestial Park ---
                upper.contains("STARDUST RACERS") -> RideSpecs("Celestial Park", 122, 122)
                upper.contains("CONSTELLATION CAROUSEL") || (upper.contains("CAROUSEL") && (upper.contains("CELESTIAL") || upper.contains("CONSTELLATION"))) -> RideSpecs("Celestial Park", 0, 122)
                upper.contains("ASTRONOMICAL WATER PLAY") || (upper.contains("WATER") && upper.contains("ASTRONOMICAL")) -> RideSpecs("Celestial Park", 0, 0, isWater = true)

                // --- The Wizarding World of Harry Potter – Ministry of Magic ---
                upper.contains("BATTLE AT THE MINISTRY") || (upper.contains("HARRY POTTER") && upper.contains("MINISTRY")) -> RideSpecs("The Wizarding World of Harry Potter – Ministry of Magic", 102, 122)

                // --- Super Nintendo World ---
                upper.contains("BOWSER") && upper.contains("CHALLENGE") -> RideSpecs("Super Nintendo World", 102, 122)
                upper.contains("YOSHI") -> RideSpecs("Super Nintendo World", 86, 122)
                upper.contains("MINE-CART MADNESS") || (upper.contains("DONKEY KONG") && upper.contains("MINE")) -> RideSpecs("Super Nintendo World", 92, 122)

                // --- How to Train Your Dragon – Isle of Berk ---
                upper.contains("WING GLIDERS") || (upper.contains("HICCUP") && upper.contains("GLIDERS")) -> RideSpecs("How to Train Your Dragon – Isle of Berk", 102, 122)
                upper.contains("RACER'S RALLY") || (upper.contains("DRAGON") && upper.contains("RALLY")) -> RideSpecs("How to Train Your Dragon – Isle of Berk", 122, 122)
                upper.contains("FYRE DRILL") -> RideSpecs("How to Train Your Dragon – Isle of Berk", 92, 122, isWater = true)
                upper.contains("VIKING TRAINING CAMP") || (upper.contains("VIKING") && upper.contains("CAMP")) -> RideSpecs("How to Train Your Dragon – Isle of Berk", 0, 0)

                // --- Dark Universe ---
                upper.contains("MONSTERS UNCHAINED") || upper.contains("FRANKENSTEIN") -> RideSpecs("Dark Universe", 122, 122)
                upper.contains("WEREWOLF") -> RideSpecs("Dark Universe", 102, 122)

                else -> null
            }
            ThemePark.UNIVERSAL_STUDIOS_FLORIDA -> when {
                // --- Illumination's Minion Land ---
                upper.contains("MINION MAYHEM") -> RideSpecs("Illumination's Minion Land", 102, 122)
                upper.contains("VILLAIN-CON") || upper.contains("MINION BLAST") -> RideSpecs("Illumination's Minion Land", 0, 0)

                // --- Production Central & Hollywood ---
                upper.contains("RIP RIDE ROCKIT") -> RideSpecs("Production Central & Hollywood", 130, 130, 201)
                upper.contains("E.T. ADVENTURE") || upper.contains("E.T.") -> RideSpecs("Production Central & Hollywood", 86, 122)
                upper.contains("BOURNE STUNTACULAR") || upper.contains("BOURNE") -> RideSpecs("Production Central & Hollywood", 0, 0)
                upper.contains("TRANSFORMERS") -> RideSpecs("Production Central & Hollywood", 102, 122)

                // --- New York ---
                upper.contains("REVENGE OF THE MUMMY") || (upper.contains("MUMMY") && !upper.contains("JURASSIC")) -> RideSpecs("New York", 122, 122)
                upper.contains("JIMMY FALLON") || upper.contains("RACE THROUGH NEW YORK") -> RideSpecs("New York", 102, 122)

                // --- San Francisco ---
                upper.contains("FAST & FURIOUS") -> RideSpecs("San Francisco", 0, 0)

                // --- The Wizarding World of Harry Potter – Diagon Alley ---
                upper.contains("ESCAPE FROM GRINGOTTS") || upper.contains("GRINGOTTS") -> RideSpecs("The Wizarding World of Harry Potter – Diagon Alley", 107, 122)
                upper.contains("HOGWARTS EXPRESS") -> RideSpecs("The Wizarding World of Harry Potter – Diagon Alley", 0, 0)

                // --- World Expo ---
                upper.contains("MEN IN BLACK") || upper.contains("ALIEN ATTACK") -> RideSpecs("World Expo", 107, 122)

                // --- Springfield: Home of The Simpsons ---
                upper.contains("SIMPSONS RIDE") -> RideSpecs("Springfield: Home of The Simpsons", 0, 0)
                upper.contains("KANG & KODOS") -> RideSpecs("Springfield: Home of The Simpsons", 0, 122)

                // --- DreamWorks Land ---
                upper.contains("TROLLS' TROLLERCOASTER") || upper.contains("TROLLERCOASTER") -> RideSpecs("DreamWorks Land", 92, 122)
                upper.contains("PO LIVE") || upper.contains("KUNG FU") -> RideSpecs("DreamWorks Land", 0, 0)
                upper.contains("SHREK'S SWAMP") -> RideSpecs("DreamWorks Land", 0, 0)

                else -> null
            }
            ThemePark.UNIVERSAL_ISLANDS_ADVENTURE -> when {
                // --- Marvel Super Hero Island ---
                upper.contains("INCREDIBLE HULK") -> RideSpecs("Marvel Super Hero Island", 137, 137)
                upper.contains("SPIDER-MAN") -> RideSpecs("Marvel Super Hero Island", 102, 122)
                upper.contains("DOCTOR DOOM") -> RideSpecs("Marvel Super Hero Island", 132, 132)
                upper.contains("STORM FORCE") || upper.contains("ACCELATRON") -> RideSpecs("Marvel Super Hero Island", 0, 122)

                // --- Toon Lagoon ---
                upper.contains("RIPSAW FALLS") -> RideSpecs("Toon Lagoon", 112, 122, isWater = true)
                upper.contains("BILGE-RAT BARGES") -> RideSpecs("Toon Lagoon", 107, 122, isWater = true)
                upper.contains("ME SHIP") || upper.contains("THE OLIVE") -> RideSpecs("Toon Lagoon", 0, 0)

                // --- Skull Island ---
                upper.contains("REIGN OF KONG") || upper.contains("SKULL ISLAND") -> RideSpecs("Skull Island", 92, 122)

                // --- Jurassic Park ---
                upper.contains("VELOCICOASTER") -> RideSpecs("Jurassic Park", 130, 130)
                upper.contains("RIVER ADVENTURE") -> RideSpecs("Jurassic Park", 107, 122, isWater = true)
                upper.contains("PTERANODON FLYERS") -> RideSpecs("Jurassic Park", 92, 92, 142)
                upper.contains("CAMP JURASSIC") -> RideSpecs("Jurassic Park", 0, 0)
                upper.contains("DISCOVERY CENTER") -> RideSpecs("Jurassic Park", 0, 0)

                // --- The Wizarding World of Harry Potter – Hogsmeade ---
                upper.contains("HAGRID") -> RideSpecs("The Wizarding World of Harry Potter – Hogsmeade", 122, 122)
                upper.contains("FORBIDDEN JOURNEY") -> RideSpecs("The Wizarding World of Harry Potter – Hogsmeade", 122, 122)
                upper.contains("FLIGHT OF THE HIPPOGRIFF") -> RideSpecs("The Wizarding World of Harry Potter – Hogsmeade", 92, 122)
                upper.contains("HOGWARTS EXPRESS") -> RideSpecs("The Wizarding World of Harry Potter – Hogsmeade", 0, 0)

                // --- Seuss Landing ---
                upper.contains("CAT IN THE HAT") -> RideSpecs("Seuss Landing", 0, 122)
                upper.contains("HIGH IN THE SKY") || upper.contains("TROLLEY") -> RideSpecs("Seuss Landing", 92, 122)
                upper.contains("ONE FISH") || upper.contains("RED FISH") -> RideSpecs("Seuss Landing", 0, 122, isWater = true)
                upper.contains("CARO-SEUSS-EL") -> RideSpecs("Seuss Landing", 0, 122)
                upper.contains("RAN THE ZOO") -> RideSpecs("Seuss Landing", 0, 0)

                else -> null
            }
            ThemePark.SEAWORLD_ORLANDO -> when {
                // --- Port of Entry & Sea of Shallows ---
                upper.contains("MANTA") -> RideSpecs("Port of Entry & Sea of Shallows", 137, 137)
                upper.contains("DOLPHIN COVE") || upper.contains("KEY WEST LAGOON") -> RideSpecs("Port of Entry & Sea of Shallows", 0, 0)
                upper.contains("STINGRAY LAGOON") -> RideSpecs("Port of Entry & Sea of Shallows", 0, 0)

                // --- Sea of Mystery ---
                upper.contains("MAKO") -> RideSpecs("Sea of Mystery", 137, 137)
                upper.contains("KRAKEN") -> RideSpecs("Sea of Mystery", 137, 137)
                upper.contains("PIPELINE") -> RideSpecs("Sea of Mystery", 137, 137, 198)
                upper.contains("SHARK ENCOUNTER") -> RideSpecs("Sea of Mystery", 0, 0)
                upper.contains("SKY TOWER") -> RideSpecs("Sea of Mystery", 0, 122)

                // --- Sea of Ice ---
                upper.contains("PENGUIN TREK") -> RideSpecs("Sea of Ice", 107, 122)
                upper.contains("ANTARCTICA") || upper.contains("EMPIRE OF THE PENGUIN") -> RideSpecs("Sea of Ice", 0, 0)
                upper.contains("WILD ARCTIC") -> RideSpecs("Sea of Ice", 0, 0)
                upper.contains("ICE BREAKER") -> RideSpecs("Sea of Ice", 122, 122)

                // --- Sea of Delight ---
                upper.contains("JOURNEY TO ATLANTIS") -> RideSpecs("Sea of Delight", 107, 122, isWater = true)
                upper.contains("MANATEE RESCUE") || upper.contains("SEA TURTLE THEATER") -> RideSpecs("Sea of Delight", 0, 0)

                // --- Sea of Power & Sea of Legends ---
                upper.contains("INFINITY FALLS") -> RideSpecs("Sea of Power & Sea of Legends", 107, 122, isWater = true)

                // --- Sesame Street Land ---
                upper.contains("SUPER GROVER") -> RideSpecs("Sesame Street Land", 97, 107)
                upper.contains("SOARING BUS") -> RideSpecs("Sesame Street Land", 92, 122)
                upper.contains("CHOO CHOO TRAIN") -> RideSpecs("Sesame Street Land", 92, 122)
                upper.contains("TOUR BUS") -> RideSpecs("Sesame Street Land", 92, 122)
                upper.contains("FLOWER TOWER") -> RideSpecs("Sesame Street Land", 92, 122)
                upper.contains("SLIMEY'S SLIDER") -> RideSpecs("Sesame Street Land", 92, 122)
                upper.contains("COOKIE DROP") -> RideSpecs("Sesame Street Land", 97, 107)
                upper.contains("SUNNY DAY CAROUSEL") -> RideSpecs("Sesame Street Land", 0, 107)
                upper.contains("RUBBER DUCKIE") -> RideSpecs("Sesame Street Land", 0, 0)
                upper.contains("ROSITA") || upper.contains("HARMONY HILLS") -> RideSpecs("Sesame Street Land", 0, 0)

                // --- Otras ---
                upper.contains("EXPEDITION ODYSSEY") || upper.contains("FIRE & ICE") -> RideSpecs("Sea of Ice", 0, 0)
                upper.contains("FLAMINGO PADDLE BOATS") -> RideSpecs("Port of Entry & Sea of Shallows", 0, 0)

                else -> null
            }
            ThemePark.ISLA_MAGICA -> when {
                // --- Sevilla, Puerto de Indias ---
                upper.contains("DESAFÍO") || upper.contains("DESAFIO") -> RideSpecs("Sevilla, Puerto de Indias", 140, 140, 195)
                upper.contains("FLOTA MERCANTE") -> RideSpecs("Sevilla, Puerto de Indias", 0, 0, isWater = true)
                upper.contains("TRAVESÍA") || upper.contains("TRAVESIA") -> RideSpecs("Sevilla, Puerto de Indias", 0, 0, isWater = true)
                upper.contains("NAO VIGÍA") || upper.contains("NAO VIGIA") -> RideSpecs("Sevilla, Puerto de Indias", 0, 0)
                upper.contains("CARABELAS") -> RideSpecs("Sevilla, Puerto de Indias", 0, 0)

                // --- Puerta de América ---
                upper.contains("ANACONDA") -> RideSpecs("Puerta de América", 110, 140, isWater = true)
                upper.contains("CARRUSEL MÁGICO") || upper.contains("CARRUSEL MAGICO") -> RideSpecs("Puerta de América", 0, 0)
                upper.contains("TREN DE POTOSÍ") || upper.contains("TREN DE POTOSI") -> RideSpecs("Puerta de América", 90, 120)
                upper.contains("NAVÍO BARBARROJA") || upper.contains("NAVIO BARBARROJA") -> RideSpecs("Puerta de América", 110, 140)

                // --- Amazonia ---
                upper.contains("IGUAZÚ") || upper.contains("IGUAZU") -> RideSpecs("Amazonia", 110, 140, isWater = true)
                upper.contains("JAGUAR") -> RideSpecs("Amazonia", 130, 130, 200)
                upper.contains("LLAMAS") -> RideSpecs("Amazonia", 0, 0)
                upper.contains("TOPETAZÚ") || upper.contains("TOPETAZU") -> RideSpecs("Amazonia", 0, 0)

                // --- Guarida de los Piratas ---
                upper.contains("CAPITÁN BALAS") || upper.contains("CAPITAN BALAS") -> RideSpecs("Guarida de los Piratas", 90, 120)
                upper.contains("DIMENSIÓN 4") || upper.contains("DIMENSION 4") -> RideSpecs("Guarida de los Piratas", 0, 0)
                upper.contains("DESFILADERO") -> RideSpecs("Guarida de los Piratas", 0, 0)
                upper.contains("NÁUFRAGOS") || upper.contains("NAUFRAGOS") -> RideSpecs("Guarida de los Piratas", 0, 0, isWater = true)
                upper.contains("TONELES") -> RideSpecs("Guarida de los Piratas", 90, 120)
                upper.contains("CAÑONES") -> RideSpecs("Guarida de los Piratas", 0, 0, isWater = true)

                // --- La Fuente de la Juventud ---
                upper.contains("CAIMÁN BAILÓN") || upper.contains("CAIMAN BAILON") -> RideSpecs("La Fuente de la Juventud", 90, 125, 155, isWater = true)
                upper.contains("CRISÁLIDA") || upper.contains("CRISALIDA") -> RideSpecs("La Fuente de la Juventud", 90, 120)
                upper.contains("RANA SALTARINA") -> RideSpecs("La Fuente de la Juventud", 90, 105)
                upper.contains("RUEDA PRIMAVERA") -> RideSpecs("La Fuente de la Juventud", 90, 120)
                upper.contains("SAPO SALTÓN") || upper.contains("SAPO SALTON") -> RideSpecs("La Fuente de la Juventud", 90, 105)
                upper.contains("ZUM ZUM") -> RideSpecs("La Fuente de la Juventud", 0, 0, isWater = true)
                upper.contains("TIOVIVO") -> RideSpecs("La Fuente de la Juventud", 0, 0)

                // --- El Dorado ---
                upper.contains("VUELO DEL HALCÓN") || upper.contains("VUELO DEL HALCON") -> RideSpecs("El Dorado", 110, 130)
                upper.contains("RÁPIDOS DEL ORINOCO") || upper.contains("RAPIDOS DEL ORINOCO") -> RideSpecs("El Dorado", 110, 140, isWater = true)
                upper.contains("TEMPLO DEL TERROR") -> RideSpecs("El Dorado", 0, 0)

                else -> null
            }
            ThemePark.BUSCH_GARDENS_TAMPA -> when {
                // --- Morocco ---
                upper.contains("MYOMBE") -> RideSpecs("Morocco", 0, 0)

                // --- Sesame Street Safari of Fun ---
                upper.contains("AIR GROVER") -> RideSpecs("Sesame Street Safari of Fun", 97, 107)
                upper.contains("WILD SURGE") -> RideSpecs("Sesame Street Safari of Fun", 97, 107)
                upper.contains("GRAND CARAVAN CAROUSEL") -> RideSpecs("Sesame Street Safari of Fun", 92, 122)
                upper.contains("GWAZI GLIDERS") -> RideSpecs("Sesame Street Safari of Fun", 0, 0, 142)
                upper.contains("BIG BIRD") || upper.contains("WHIRLY") -> RideSpecs("Sesame Street Safari of Fun", 0, 92, 142)
                upper.contains("ELMO") && upper.contains("SAFARI") -> RideSpecs("Sesame Street Safari of Fun", 0, 92)
                upper.contains("ZAMBEZI") || upper.contains("RALLY") -> RideSpecs("Sesame Street Safari of Fun", 0, 92, 142)
                upper.contains("ZOE") || upper.contains("HIPPO") -> RideSpecs("Sesame Street Safari of Fun", 0, 92, 142)
                upper.contains("ROSITA") || upper.contains("HARMONY") -> RideSpecs("Sesame Street Safari of Fun", 0, 0)
                upper.contains("SESAME") && (upper.contains("PLAY") || upper.contains("JUEGOS")) -> RideSpecs("Sesame Street Safari of Fun", 0, 0, isWater = true)

                // --- Egypt ---
                upper.contains("MONTU") -> RideSpecs("Egypt", 137, 137)
                upper.contains("COBRA") -> RideSpecs("Egypt", 107, 122)
                upper.contains("SKYRIDE") && upper.contains("EGYPT") -> RideSpecs("Egypt", 0, 122)

                // --- Edge of Africa ---
                upper.contains("EDGE OF AFRICA") -> RideSpecs("Edge of Africa", 0, 0)

                // --- Pantopia ---
                upper.contains("FALCON") -> RideSpecs("Pantopia", 137, 137, 195)
                upper.contains("PHOENIX RISING") -> RideSpecs("Pantopia", 107, 122)
                upper.contains("SCORPION") -> RideSpecs("Pantopia", 107, 122)
                upper.contains("UBANGA") || upper.contains("BUMPER") -> RideSpecs("Pantopia", 107, 132)
                upper.contains("PANTOPIA THEATER") -> RideSpecs("Pantopia", 0, 0)

                // --- Nairobi ---
                upper.contains("ANIMAL CARE") -> RideSpecs("Nairobi", 0, 0)
                upper.contains("PENGUIN") -> RideSpecs("Nairobi", 0, 0)
                upper.contains("ELEPHANT") -> RideSpecs("Nairobi", 0, 0)
                upper.contains("SERENGETI FLYER") -> RideSpecs("Nairobi", 122, 122)

                // --- Congo ---
                upper.contains("KUMBA") -> RideSpecs("Congo", 137, 137)
                upper.contains("CONGO RIVER") || upper.contains("RAPIDS") -> RideSpecs("Congo", 107, 122, isWater = true)
                upper.contains("SKYRIDE") && (upper.contains("CONGO") || upper.contains("JUNGALA")) -> RideSpecs("Congo", 0, 122)

                // --- Jungala ---
                upper.contains("TREE TOP") -> RideSpecs("Jungala", 97, 107)
                upper.contains("TIGER TRAIL") || upper.contains("ORANGUTAN") -> RideSpecs("Jungala", 0, 0)

                // --- Stanleyville ---
                upper.contains("SHEIKRA") -> RideSpecs("Stanleyville", 137, 137)
                upper.contains("TIGRIS") -> RideSpecs("Stanleyville", 137, 137)
                upper.contains("STANLEY FALLS") || upper.contains("FLUME") -> RideSpecs("Stanleyville", 117, 122, isWater = true)

                // --- Serengeti Plain & Bird Gardens ---
                upper.contains("IRON GWAZI") -> RideSpecs("Serengeti Plain & Bird Gardens", 122, 122)
                upper.contains("CHEETAH HUNT") -> RideSpecs("Serengeti Plain & Bird Gardens", 122, 122)
                upper.contains("SERENGETI EXPRESS") || upper.contains("TRAIN") -> RideSpecs("Serengeti Plain & Bird Gardens", 0, 0)
                upper.contains("LORY LANDING") -> RideSpecs("Serengeti Plain & Bird Gardens", 0, 0)

                else -> null
            }
            ThemePark.DOLLYWOOD -> when {
                // --- Showstreet ---
                upper.contains("DOLLY PARTON EXPERIENCE") || upper.contains("CHASING RAINBOWS") -> RideSpecs("Showstreet", 0, 0)

                // --- Rivertown Junction ---
                upper.contains("RIVER RAMPAGE") -> RideSpecs("Rivertown Junction", 92, 122, isWater = true)
                upper.contains("DOLLY'S HOMEPLACE") -> RideSpecs("Rivertown Junction", 0, 0)

                // --- Craftsman's Valley ---
                upper.contains("TENNESSEE TORNADO") -> RideSpecs("Craftsman's Valley", 122, 122)
                upper.contains("BLAZING FURY") -> RideSpecs("Craftsman's Valley", 107, 122)
                upper.contains("DAREDEVIL FALLS") -> RideSpecs("Craftsman's Valley", 107, 122, isWater = true)
                upper.contains("EAGLE MOUNTAIN") -> RideSpecs("Craftsman's Valley", 0, 0)

                // --- The Village ---
                upper.contains("DOLLYWOOD EXPRESS") -> RideSpecs("The Village", 0, 0)
                upper.contains("VILLAGE CAROUSEL") || upper.contains("CAROUSEL") -> RideSpecs("The Village", 0, 0)

                // --- Country Fair ---
                upper.contains("SCRAMBLER") -> RideSpecs("Country Fair", 92, 122)
                upper.contains("WALTZING SWINGER") -> RideSpecs("Country Fair", 107, 122)
                upper.contains("DEMOLITION DERBY") -> RideSpecs("Country Fair", 107, 137)
                upper.contains("SKY RIDER") -> RideSpecs("Country Fair", 107, 122)
                upper.contains("ROCKIN' ROADWAY") -> RideSpecs("Country Fair", 92, 122)
                upper.contains("BUSY BEES") -> RideSpecs("Country Fair", 92, 107)
                upper.contains("LUCKY DUCKY") -> RideSpecs("Country Fair", 92, 107)
                upper.contains("PIGGY PARADE") -> RideSpecs("Country Fair", 92, 107)

                // --- Timber Canyon ---
                upper.contains("THUNDERHEAD") -> RideSpecs("Timber Canyon", 122, 122)
                upper.contains("MYSTERY MINE") -> RideSpecs("Timber Canyon", 122, 122)
                upper.contains("LUMBERJACK LIFTS") -> RideSpecs("Timber Canyon", 96, 122)
                upper.contains("WHISTLE") && upper.contains("CHASER") -> RideSpecs("Timber Canyon", 92, 107)
                upper.contains("DROP LINE") -> RideSpecs("Timber Canyon", 122, 122)

                // --- Wilderness Pass ---
                upper.contains("WILD EAGLE") || upper.contains("NIGHTFLIGHT") -> RideSpecs("Wilderness Pass", 127, 127, 198)
                upper.contains("FIRECHASER EXPRESS") -> RideSpecs("Wilderness Pass", 99, 122)
                upper.contains("FIREHOUSE FUN YARD") -> RideSpecs("Wilderness Pass", 0, 0)

                // --- Jukebox Junction ---
                upper.contains("LIGHTNING ROD") -> RideSpecs("Jukebox Junction", 122, 122)

                // --- Owens Farm ---
                upper.contains("BARNSTORMER") -> RideSpecs("Owens Farm", 122, 122)

                // --- Wildwood Grove ---
                upper.contains("BIG BEAR MOUNTAIN") -> RideSpecs("Wildwood Grove", 99, 122)
                upper.contains("DRAGONFLIER") -> RideSpecs("Wildwood Grove", 99, 122)
                upper.contains("BLACK BEAR TRAIL") -> RideSpecs("Wildwood Grove", 92, 107)
                upper.contains("MAD MOCKINGBIRD") -> RideSpecs("Wildwood Grove", 92, 122)
                upper.contains("GREAT TREE SWING") -> RideSpecs("Wildwood Grove", 99, 122)
                upper.contains("TREETOP TOWER") -> RideSpecs("Wildwood Grove", 96, 122)
                upper.contains("FROGS") && upper.contains("FIREFLIES") -> RideSpecs("Wildwood Grove", 92, 107)
                upper.contains("HIDDEN HOLLOW") || upper.contains("GRANNY") || upper.contains("PILOTS PLAYGROUND") -> RideSpecs("Wildwood Grove", 0, 0)

                // --- Country Fair ---
                upper.contains("SCRAMBLER") -> RideSpecs("Country Fair", 92, 122)
                upper.contains("WALTZING SWINGER") -> RideSpecs("Country Fair", 107, 122)
                upper.contains("DEMOLITION DERBY") -> RideSpecs("Country Fair", 107, 137)
                upper.contains("SKY RIDER") -> RideSpecs("Country Fair", 107, 122)
                upper.contains("ROCKIN' ROADWAY") -> RideSpecs("Country Fair", 92, 122)
                upper.contains("BUSY BEES") -> RideSpecs("Country Fair", 92, 107)
                upper.contains("LUCKY DUCKY") -> RideSpecs("Country Fair", 92, 107)
                upper.contains("PIGGY PARADE") -> RideSpecs("Country Fair", 92, 107)
                upper.contains("LEMON TWIST") -> RideSpecs("Country Fair", 92, 122)
                upper.contains("FLYING ELEPHANTS") -> RideSpecs("Country Fair", 92, 122)
                upper.contains("SHOOTING STAR") -> RideSpecs("Country Fair", 92, 107)

                else -> null
            }
            ThemePark.PLOPSA_BELGIUM -> when {
                // --- Dorpsplein (Plaza Principal) ---
                upper.contains("CARROUSEL") || upper.contains("MERRY-GO-ROUND") || upper.contains("CAROUSEL") -> RideSpecs("Dorpsplein", 0, 105)
                upper.contains("EXPRESS") && (upper.contains("PLOPSA") || upper.contains("ESTACIÓN")) -> RideSpecs("Dorpsplein", 0, 0)
                upper.contains("WIENERWALZ") || upper.contains("VIENNA SWING") -> RideSpecs("Dorpsplein", 100, 120)
                upper.contains("SAFARI") -> RideSpecs("Dorpsplein", 0, 120)
                upper.contains("KOFFIEKOPJES") || upper.contains("COFFEE CUPS") -> RideSpecs("Dorpsplein", 0, 110)
                upper.contains("DANCING FOUNTAINS") || upper.contains("DANSENDE FONTEINEN") -> RideSpecs("Dorpsplein", 0, 0)

                // --- The Big Wave & Tomorrowland Zone ---
                upper.contains("RIDE TO HAPPINESS") -> RideSpecs("The Big Wave & Tomorrowland Zone", 130, 140, 195)
                upper.contains("BIG WAVE") || upper.contains("GROTE GOLF") || upper.contains("CHUTE") -> RideSpecs("The Big Wave & Tomorrowland Zone", 120, 140)

                // --- Wickieland ---
                upper.contains("DINO SPLASH") || upper.contains("DINOSPLASH") -> RideSpecs("Wickieland", 100, 120, isWater = true)
                upper.contains("DRAAK") || upper.contains("DRACONIS") -> RideSpecs("Wickieland", 96, 120)
                upper.contains("HALVAR") || upper.contains("WICKIE THE BATTLE") -> RideSpecs("Wickieland", 0, 110, isWater = true)
                upper.contains("VIC'S WHIRLWIND") || upper.contains("VIC'S WELLENFLUG") -> RideSpecs("Wickieland", 100, 120)
                upper.contains("RAFT") || upper.contains("VLOT") -> RideSpecs("Wickieland", 0, 0, isWater = true)
                upper.contains("PEDAL BOATS") || upper.contains("PEDALOWS") -> RideSpecs("Wickieland", 0, 0, isWater = true)
                upper.contains("SUSPENSION BRIDGE") || upper.contains("HANGBRUG") -> RideSpecs("Wickieland", 0, 0)

                // --- Anubis Zone & Ketnet Zone ---
                upper.contains("ANUBIS") -> RideSpecs("Anubis Zone & Ketnet Zone", 125, 140)
                upper.contains("NACHTWACHT-FLYER") || upper.contains("NACHTWACHT FLYER") -> RideSpecs("Anubis Zone & Ketnet Zone", 120, 140)
                upper.contains("K3 ROLLER SKATER") || upper.contains("ROLLER SKATER") || upper.contains("#LIKEME") -> RideSpecs("Anubis Zone & Ketnet Zone", 90, 120)
                upper.contains("BUMPER CARS") || upper.contains("BOTSAUTO") -> RideSpecs("Anubis Zone & Ketnet Zone", 100, 120)
                upper.contains("CRAZY BUS") || upper.contains("GEKKE BUS") -> RideSpecs("Anubis Zone & Ketnet Zone", 90, 120)

                // --- Heidiland ---
                upper.contains("HEIDI") -> RideSpecs("Heidiland", 120, 140)
                upper.contains("HOUTEN KOP") || upper.contains("DIERENWEIDE") || upper.contains("GOAT") -> RideSpecs("Heidiland", 0, 0)

                // --- Het Bos van Plop ---
                upper.contains("BOS VAN PLOP") || upper.contains("PLOP'S WOODS") -> RideSpecs("Het Bos van Plop", 0, 120)
                upper.contains("PLOP'S GARDEN") || upper.contains("TUIN VAN PLOP") -> RideSpecs("Het Bos van Plop", 0, 0)

                // --- Mayaland (Indoor) ---
                upper.contains("BLOEMENMOLEN") || upper.contains("FLOWERY") -> RideSpecs("Mayaland", 85, 120, isWater = true)
                upper.contains("WATERLELIES") || upper.contains("WATER LILIES") -> RideSpecs("Mayaland", 90, 120)
                upper.contains("VALTOREN") || upper.contains("FALLING TOWER") -> RideSpecs("Mayaland", 90, 120)
                upper.contains("VIETSEN") || upper.contains("FLYING BIKES") -> RideSpecs("Mayaland", 85, 120)
                upper.contains("WIPPER") -> RideSpecs("Mayaland", 90, 105)
                upper.contains("REIS MET BUMBA") || upper.contains("BUMBA'S WORLD TRIP") -> RideSpecs("Mayaland", 85, 120)
                upper.contains("AARDBEIENMOLEN") || upper.contains("STRAWBERRY") -> RideSpecs("Mayaland", 85, 120)
                upper.contains("SWINGING TREE") || upper.contains("ZWAAIENDE BOOM") -> RideSpecs("Mayaland", 100, 120)
                upper.contains("MAYA'S SPEELTUIN") || upper.contains("PLAYGROUND") || upper.contains("MAYALAND") -> RideSpecs("Mayaland", 0, 0)
                upper.contains("POPPA'S") && upper.contains("TOWER") -> RideSpecs("Mayaland", 0, 0)
                upper.contains("BIG'S GARDEN") || upper.contains("TUIN VAN BIG") -> RideSpecs("Mayaland", 0, 0)
                upper.contains("SPIDER'S WEB") || upper.contains("SPINNENWEB") -> RideSpecs("Mayaland", 0, 0)
                upper.contains("BALL BATH") || upper.contains("BALLENBAD") -> RideSpecs("Mayaland", 0, 0)
                upper.contains("WILLY'S PLAYGROUND") || upper.contains("WILLY'S SPEELTUIN") -> RideSpecs("Mayaland", 0, 0)
                upper.contains("BUCKET") || upper.contains("EMMER") -> RideSpecs("Mayaland", 0, 0)
                upper.contains("CLIMBING TREE") || upper.contains("KLIMBOOM") -> RideSpecs("Mayaland", 0, 0)

                // --- Circus Bumba ---
                upper.contains("BUMBA’S DARK RIDE") || upper.contains("BUMBA'S DARK RIDE") -> RideSpecs("Circus Bumba", 85, 120)
                upper.contains("BALLONNENKOETS") || upper.contains("BALLOON RACE") || upper.contains("BUMBALLOON") -> RideSpecs("Circus Bumba", 90, 120)
                upper.contains("TOREN VAN BUMBA") || (upper.contains("BUMBA") && upper.contains("TOWER")) -> RideSpecs("Circus Bumba", 85, 120)
                upper.contains("BUMBA'S SPEELTUIN") || upper.contains("BUMBA PLAYGROUND") -> RideSpecs("Circus Bumba", 0, 0)
                upper.contains("TUMBI") && upper.contains("POOL") -> RideSpecs("Circus Bumba", 0, 0)
                upper.contains("TIK TAK") -> RideSpecs("Circus Bumba", 0, 0)

                // --- De Zone van Mega Mindy & Piet Piraat ---
                upper.contains("SUPERSPLASH") -> RideSpecs("De Zone van Mega Mindy & Piet Piraat", 100, 120, isWater = true)
                upper.contains("JET-SKI") || upper.contains("JETSKI") -> RideSpecs("De Zone van Mega Mindy & Piet Piraat", 100, 120, isWater = true)
                upper.contains("STORMOPWIND") || upper.contains("ROCKIN' TUG") || upper.contains("STORM AT SEA") -> RideSpecs("De Zone van Mega Mindy & Piet Piraat", 90, 120)
                upper.contains("PIRATE SHIP") || upper.contains("PIRATENSCHIP") -> RideSpecs("De Zone van Mega Mindy & Piet Piraat", 110, 120)
                upper.contains("WATERGEVECHT") || upper.contains("WATER BATTLE") -> RideSpecs("De Zone van Mega Mindy & Piet Piraat", 0, 110, isWater = true)

                // --- De Farm van Samson & Marie ---
                upper.contains("TRACTORRIDE") || upper.contains("TRACTORS") -> RideSpecs("De Farm van Samson & Marie", 85, 120)
                upper.contains("KONIJNTJES") || upper.contains("RABBITS") -> RideSpecs("De Farm van Samson & Marie", 85, 110)
                upper.contains("KIKKERS") || upper.contains("FROGS") -> RideSpecs("De Farm van Samson & Marie", 90, 120)
                upper.contains("EENDJES") || upper.contains("DUCKS") -> RideSpecs("De Farm van Samson & Marie", 85, 105)
                upper.contains("DIERENMOLEN") || upper.contains("ANIMAL CAROUSEL") -> RideSpecs("De Farm van Samson & Marie", 85, 105)
                upper.contains("BRANDWEERMOLEN") || upper.contains("FIRE BRIGADE") -> RideSpecs("De Farm van Samson & Marie", 85, 120)
                upper.contains("VERKEERSPARK") || upper.contains("TRAFFIC PARK") -> RideSpecs("De Farm van Samson & Marie", 100, 100, 150)
                upper.contains("DOORLOOPWEIDE") || upper.contains("ANIMAL FARM") -> RideSpecs("De Farm van Samson & Marie", 0, 0)
                upper.contains("BIG & BETSY") -> RideSpecs("De Farm van Samson & Marie", 0, 0)
                upper.contains("BALLOON RACE") -> RideSpecs("De Farm van Samson & Marie", 90, 120)

                else -> null
            }
            ThemePark.PLOPSA_DE -> when {
                // --- Pfälzer Dorf & Fontänenplatz ---
                upper.contains("ANNABERG") || upper.contains("FONTÄNEN") || upper.contains("FOUNTAIN") || upper.contains("DANCING") -> RideSpecs("Pfälzer Dorf & Fontänenplatz", 0, 0, isWater = true)
                upper.contains("HISTORICAL CAROUSEL") || upper.contains("KARUSSELL") || upper.contains("MERRY-GO-ROUND") || upper.contains("CAROUSEL") || upper.contains("HORSE") || upper.contains("HISTORISCH") -> RideSpecs("Pfälzer Dorf & Fontänenplatz", 0, 0)
                upper.contains("BALLOON RACE") || upper.contains("BALLOON") || upper.contains("BALLON") -> RideSpecs("Pfälzer Dorf & Fontänenplatz", 0, 90)
                upper.contains("EXPRESS") || upper.contains("ZUG") -> RideSpecs("Pfälzer Dorf & Fontänenplatz", 0, 0)
                upper.contains("GIANT SLIDE") || upper.contains("RIESENRUTSCHE") || upper.contains("RUTSCHE") -> RideSpecs("Pfälzer Dorf & Fontänenplatz", 100, 120)
                upper.contains("EXPERIENCE") || upper.contains("SCHNITZEL") -> RideSpecs("Pfälzer Dorf & Fontänenplatz", 0, 0)

                // --- Majaland ---
                upper.contains("FROGS") || upper.contains("FRÖSCHE") -> RideSpecs("Majaland", 90, 120)
                upper.contains("FLOWER MILL") || upper.contains("BLÜTENSPLASH") || upper.contains("BLOSSOM SPLASH") || upper.contains("BLUMEN-SPLASHTOUR") || upper.contains("BLOSSOM") -> RideSpecs("Majaland", 85, 120, isWater = true)
                upper.contains("LADYBUG") || upper.contains("MARIENKÄFER") || upper.contains("LARA") -> RideSpecs("Majaland", 96, 120)
                upper.contains("SWINGING TREE") || upper.contains("VERRÜCKTER BAUM") || upper.contains("CRAZY TREE") -> RideSpecs("Majaland", 90, 120)
                upper.contains("FLOWER TOWER") || upper.contains("BLUMENTURM") -> RideSpecs("Majaland", 90, 120)
                upper.contains("GRASSHOPPER") || upper.contains("GRASHÜPFER") || upper.contains("FLIP") -> RideSpecs("Majaland", 85, 120)
                upper.contains("WILLY") || upper.contains("WILLI") -> RideSpecs("Majaland", 0, 90, isWater = true)
                upper.contains("BUTTERFLY") || upper.contains("SCHMETTERLING") -> RideSpecs("Majaland", 96, 120)
                upper.contains("BEE WHIRL") || upper.contains("BIENCHENWIRBEL") || upper.contains("BIENCHEN") || upper.contains("BEE") -> RideSpecs("Majaland", 90, 120)
                upper.contains("MINI-CARS") || upper.contains("MINI CARS") -> RideSpecs("Majaland", 0, 90)
                upper.contains("BALL POOL") || upper.contains("BÄLLEBAD") || upper.contains("BALL BATH") -> RideSpecs("Majaland", 0, 0)
                upper.contains("BIENENBAUM") -> RideSpecs("Majaland", 0, 0)
                upper.contains("MAYA") && upper.contains("PLAYGROUND") -> RideSpecs("Majaland", 0, 0)

                // --- Die Schlumpf-Welt ---
                upper.contains("SMURF") || upper.contains("SCHLUMPF") || upper.contains("GHOST") || upper.contains("FALKENSTEIN") -> RideSpecs("Die Schlumpf-Welt", 0, 0)
                upper.contains("FREE FALL") || upper.contains("ANUBIS") -> RideSpecs("Die Schlumpf-Welt", 140, 140)

                // --- Wickieland ---
                upper.contains("WICKIE") && upper.contains("SPLASH") -> RideSpecs("Wickieland", 100, 130, isWater = true)
                upper.contains("BIG WAVE") || upper.contains("WELLE") -> RideSpecs("Wickieland", 120, 140)
                upper.contains("SPLASH BATTLE") || upper.contains("SPLASHBATTLE") -> RideSpecs("Wickieland", 0, 120, isWater = true)
                upper.contains("WICKIE") && upper.contains("PLAYGROUND") -> RideSpecs("Wickieland", 0, 0)
                upper.contains("GIANT BUCKET") -> RideSpecs("Wickieland", 0, 0, isWater = true)
                upper.contains("BOUNTY") -> RideSpecs("Wickieland", 100, 130)

                // --- Expedition GeForce & Dino-Zone ---
                upper.contains("GEFORCE") -> RideSpecs("Expedition GeForce & Dino-Zone", 140, 140)
                upper.contains("DINO") -> RideSpecs("Expedition GeForce & Dino-Zone", 100, 130, isWater = true)

                // --- The Beach Area ---
                upper.contains("SKY SCREAM") -> RideSpecs("The Beach Area", 140, 140)
                upper.contains("LIGHTHOUSE") || upper.contains("LEUCHTTURM") -> RideSpecs("The Beach Area", 120, 140)
                upper.contains("BEACH RESCUE") || upper.contains("JETSKI") -> RideSpecs("The Beach Area", 90, 120, isWater = true)
                upper.contains("FISHING BOATS") || upper.contains("FISCHERBOOTE") || upper.contains("FISCHER") -> RideSpecs("The Beach Area", 90, 120, isWater = true)
                upper.contains("WELLENFLUG") -> RideSpecs("The Beach Area", 90, 120)
                upper.contains("BEACH") && upper.contains("PLAYGROUND") -> RideSpecs("The Beach Area", 0, 0)

                // --- Blinky Bill's Greenville & 100% Wolf ---
                upper.contains("WOLF") -> RideSpecs("Blinky Bill's Greenville & 100% Wolf", 100, 130)
                upper.contains("SOAPBOX") -> RideSpecs("Blinky Bill's Greenville & 100% Wolf", 100, 120)
                upper.contains("OUTBACK") -> RideSpecs("Blinky Bill's Greenville & 100% Wolf", 90, 120)
                upper.contains("GREENVILLE") || upper.contains("BLINKY") -> RideSpecs("Blinky Bill's Greenville & 100% Wolf", 90, 120)

                // --- Holly's Fahrschule & Super Wings Water Park ---
                upper.contains("SKY FLY") || upper.contains("SUPER WINGS FLIGHT ACADEMY") || upper.contains("SKYFLY") -> RideSpecs("Holly's Fahrschule & Super Wings Water Park", 125, 125)
                upper.contains("AQUA TEAM") || upper.contains("SUPER WINGS") || upper.contains("WASSERSPIELPLATZ") || upper.contains("DONNIE") || upper.contains("JETT") || upper.contains("DIZZY") -> RideSpecs("Holly's Fahrschule & Super Wings Water Park", 0, 0, isWater = true)
                upper.contains("FAHRSCHULE") || upper.contains("DRIVING SCHOOL") || upper.contains("HOLLY") -> RideSpecs("Holly's Fahrschule & Super Wings Water Park", 100, 100, 150)
                upper.contains("RED BARON") -> RideSpecs("Holly's Fahrschule & Super Wings Water Park", 90, 120)
                upper.contains("JEROME") -> RideSpecs("Holly's Fahrschule & Super Wings Water Park", 100, 120)

                // --- Indoor Zone & Tabaluga / Heidi World ---
                upper.contains("TABALUGA") -> RideSpecs("Indoor Zone & Tabaluga / Heidi World", 100, 130)
                upper.contains("ELF FLIGHT") || upper.contains("ELFENFLUG") || upper.contains("MIA") -> RideSpecs("Indoor Zone & Tabaluga / Heidi World", 90, 120)
                upper.contains("FARM CAROUSEL") || upper.contains("BAUERNHOF") -> RideSpecs("Indoor Zone & Tabaluga / Heidi World", 0, 0)
                upper.contains("ADVENTURE FOREST") || upper.contains("ABENTEUERWALD") || upper.contains("FOREST") -> RideSpecs("Indoor Zone & Tabaluga / Heidi World", 0, 0)
                upper.contains("HEIDI") -> RideSpecs("Indoor Zone & Tabaluga / Heidi World", 0, 0)

                // --- Seasonal / Special Maze ---
                upper.contains("FREAKS") || upper.contains("LOST") || upper.contains("MAD RAT") || upper.contains("SKRÄMMA") || upper.contains("SCARECROW") || upper.contains("MURDER") || upper.contains("NEXUS") || upper.contains("TITTY") -> RideSpecs("Fright Festival / Special", 120, 140)

                else -> null
            }
            ThemePark.MIRABILANDIA -> when {
                // --- Route 66 ---
                upper.contains("ISPEED") -> RideSpecs("Route 66", 140, 140, 195)
                upper.contains("DIVERTICAL") -> RideSpecs("Route 66", 140, 140, 195, isWater = true)
                upper.contains("AUTOPOLIS") || upper.contains("SAN FRANCISCO") -> RideSpecs("Route 66", 110, 140)
                upper.contains("BRONTOCARS") -> RideSpecs("Route 66", 90, 105, 140)
                upper.contains("AUTOSPLASH") -> RideSpecs("Route 66", 110, 130, isWater = true)
                upper.contains("EUROWHEEL") -> RideSpecs("Route 66", 0, 0)
                upper.contains("GROTTO DE LA FRUTTA") -> RideSpecs("Route 66", 0, 0)
                upper.contains("WALKING DEAD") -> RideSpecs("Route 66", 120, 120)

                // --- Far West Valley ---
                upper.contains("OIL TOWER 1") || upper.contains("FREE FALL") || upper.contains("DISCOVERY") -> RideSpecs("Far West Valley", 130, 130, 200)
                upper.contains("OIL TOWER 2") || upper.contains("SPACE SHOT") || upper.contains("COLUMBIA") -> RideSpecs("Far West Valley", 130, 130, 200)
                upper.contains("GOLD DIGGER") || upper.contains("GOLD RIVER") -> RideSpecs("Far West Valley", 120, 140)
                upper.contains("EL DORADO FALLS") -> RideSpecs("Far West Valley", 110, 130, isWater = true)
                upper.contains("BUFFALO BILL COASTER") -> RideSpecs("Far West Valley", 100, 120)
                upper.contains("BUFFALO BILL RODEO") || upper.contains("RODEO") -> RideSpecs("Far West Valley", 120, 120)
                upper.contains("GRIZZLY RIVER") -> RideSpecs("Far West Valley", 110, 130, isWater = true)
                upper.contains("CAMPO GERONIMO") || upper.contains("TORRI GERONIMO") -> RideSpecs("Far West Valley", 90, 105)
                upper.contains("AQUILA TONANTE") -> RideSpecs("Far West Valley", 90, 120)

                // --- Katun & Adventureland ---
                upper.contains("KATUN") -> RideSpecs("Katun & Adventureland", 140, 140, 200)
                upper.contains("MASTER THAI") -> RideSpecs("Katun & Adventureland", 100, 120)
                upper.contains("RARATONGA") -> RideSpecs("Katun & Adventureland", 100, 120, isWater = true)
                upper.contains("RIO BRAVO") -> RideSpecs("Katun & Adventureland", 110, 130, isWater = true)
                upper.contains("RESET") -> RideSpecs("Katun & Adventureland", 110, 130)

                // --- Ducati World ---
                upper.contains("DESMO RACE") -> RideSpecs("Ducati World", 120, 140, 200)
                upper.contains("KMOTION") || upper.contains("K动力") || upper.contains("K2") -> RideSpecs("Ducati World", 120, 140, 200)
                upper.contains("DIAVEL RING") -> RideSpecs("Ducati World", 90, 105)
                upper.contains("STREET FIGHTER") -> RideSpecs("Ducati World", 90, 105)
                upper.contains("SCRAMBLER RUN") -> RideSpecs("Ducati World", 100, 120)
                upper.contains("EXPERIENCE CENTER") || upper.contains("SIMULATORE") || upper.contains("SIMULATORI") -> RideSpecs("Ducati World", 0, 0)
                upper.contains("KIDDY MONSTER") -> RideSpecs("Ducati World", 90, 105)

                // --- Dinoland ---
                upper.contains("MONOSAURUS") || upper.contains("MONOSAURO") -> RideSpecs("Dinoland", 90, 120)
                upper.contains("RAPTOTANA") -> RideSpecs("Dinoland", 90, 120)
                upper.contains("REXPLORER") -> RideSpecs("Dinoland", 100, 120)
                upper.contains("REPTILIUM") -> RideSpecs("Dinoland", 90, 120)
                upper.contains("BIKATONGA") -> RideSpecs("Dinoland", 90, 105)
                upper.contains("BICISAURO") -> RideSpecs("Dinoland", 90, 120)
                upper.contains("CAMPO DINO") -> RideSpecs("Dinoland", 0, 0)

                // --- Bimbopoli ---
                upper.contains("LEPROTTO EXPRESS") -> RideSpecs("Bimbopoli", 90, 110)
                upper.contains("CASA MATTA") -> RideSpecs("Bimbopoli", 90, 105)
                upper.contains("SANTA FE EXPRESS") -> RideSpecs("Bimbopoli", 90, 105)
                upper.contains("CAROSELLO") || upper.contains("CAROUSEL") -> RideSpecs("Bimbopoli", 0, 0)
                upper.contains("OTTOLAND") -> RideSpecs("Bimbopoli", 90, 105, 140)
                upper.contains("CASA DELLE LECCORNIE") -> RideSpecs("Bimbopoli", 90, 105)
                upper.contains("MINI RAPIDA") -> RideSpecs("Bimbopoli", 0, 0, isWater = true)
                upper.contains("BLU RIVER") -> RideSpecs("Bimbopoli", 90, 105, isWater = true)

                // --- Nickelodeon Land ---
                upper.contains("PAW PATROL") -> RideSpecs("Nickelodeon Land", 90, 105)
                upper.contains("BIKINI BOTTOM") -> RideSpecs("Nickelodeon Land", 90, 105)
                upper.contains("RUBBLE") && upper.contains("RAPIDS") -> RideSpecs("Nickelodeon Land", 90, 120, isWater = true)
                upper.contains("JELLYFISH JAM") -> RideSpecs("Nickelodeon Land", 90, 120)
                upper.contains("DORA") -> RideSpecs("Nickelodeon Land", 90, 120, isWater = true)
                upper.contains("BOOTS") && upper.contains("BALLOON") -> RideSpecs("Nickelodeon Land", 90, 120)
                upper.contains("COWABUNGA") -> RideSpecs("Nickelodeon Land", 90, 105)

                else -> null
            }
            ThemePark.BOBBEJAANLAND -> when {
                // --- Land of Legends ---
                upper.contains("FURY") -> RideSpecs("Land of Legends", 130, 130, 195)
                upper.contains("TYPHOON") -> RideSpecs("Land of Legends", 125, 125, 195)
                upper.contains("SLEDGE HAMMER") -> RideSpecs("Land of Legends", 130, 130, 195)
                upper.contains("NAIADS WATERS") -> RideSpecs("Land of Legends", 0, 0, isWater = true)

                // --- Adventure Valley ---
                upper.contains("NAGA BAY") -> RideSpecs("Adventure Valley", 110, 130, 200)
                upper.contains("FORBIDDEN CAVES") -> RideSpecs("Adventure Valley", 0, 0)
                upper.contains("MOUNT MARA") -> RideSpecs("Adventure Valley", 130, 130)
                upper.contains("REVOLUTION") -> RideSpecs("Adventure Valley", 100, 120)
                upper.contains("BANANA BATTLE") -> RideSpecs("Adventure Valley", 0, 0, isWater = true)
                upper.contains("KING KONG") -> RideSpecs("Adventure Valley", 90, 120)
                upper.contains("KETTINGMOLEN") -> RideSpecs("Adventure Valley", 100, 120)

                // --- Desperado City ---
                upper.contains("SPEEDY BOB") -> RideSpecs("Desperado City", 110, 140)
                upper.contains("EL RIO") -> RideSpecs("Desperado City", 100, 120, isWater = true)
                upper.contains("WILD WATER SLIDE") -> RideSpecs("Desperado City", 100, 130, isWater = true)
                upper.contains("BIG BANG") -> RideSpecs("Desperado City", 100, 120, isWater = true)
                upper.contains("EL PASO") -> RideSpecs("Desperado City", 100, 120)
                upper.contains("AZTEK EXPRESS") -> RideSpecs("Desperado City", 100, 120)
                upper.contains("PONY RIDE") || upper.contains("PONYRIDE") -> RideSpecs("Desperado City", 90, 105, 140)
                upper.contains("HORSE PEDALO") -> RideSpecs("Desperado City", 0, 0)
                upper.contains("LOCOMOTION") -> RideSpecs("Desperado City", 0, 0)

                // --- Mystery Bay ---
                upper.contains("TERRA MAGMA") || upper.contains("INDIANA RIVER") -> RideSpecs("Mystery Bay", 100, 120, isWater = true)
                upper.contains("DREAMCATCHER") -> if (upper.contains("VR")) RideSpecs("Mystery Bay", 130, 130, 200) else RideSpecs("Mystery Bay", 100, 120, 200)
                upper.contains("BOB EXPRESS") -> RideSpecs("Mystery Bay", 100, 120)

                // --- Kinderland ---
                upper.contains("OKI DOKI") -> RideSpecs("Kinderland", 95, 110)
                upper.contains("CONVOY TRUCKS") -> RideSpecs("Kinderland", 90, 105, 150)
                upper.contains("GLIJBAAN") || (upper.contains("PLAYGROUND") && upper.contains("KINDERLAND")) || upper.contains("KINDERLAND") -> RideSpecs("Kinderland", 0, 0)
                upper.contains("DRAAIMOLEN") || (upper.contains("OLD") && upper.contains("CARROUSEL")) -> RideSpecs("Kinderland", 0, 0)
                upper.contains("DUBBELDEK") || (upper.contains("DOUBLE") && upper.contains("CARROUSEL")) -> RideSpecs("Kinderland", 0, 0)
                upper.contains("MINI RAD") -> RideSpecs("Kinderland", 0, 0)
                upper.contains("MINI TREIN") -> RideSpecs("Kinderland", 0, 0)
                upper.contains("BALLOON RACE") -> RideSpecs("Kinderland", 0, 0)
                upper.contains("WONDER GARDEN") || upper.contains("WONDERGARDEN") -> RideSpecs("Wondergarden", 0, 0)

                // --- Wondergarden ---
                upper.contains("MONORAIL") -> RideSpecs("Wondergarden", 0, 0)
                upper.contains("BOOTVAART") || upper.contains("BOOTSTOCHT") || upper.contains("BOOTJES") -> RideSpecs("Wondergarden", 0, 0)
                upper.contains("RODE BARON") -> RideSpecs("Wondergarden", 0, 0)
                upper.contains("FLYING ORCA") -> RideSpecs("Wondergarden", 0, 0)

                // --- Bobbejaan Schoepenplein ---
                upper.contains("REUZENRAD") -> RideSpecs("Bobbejaan Schoepenplein", 0, 0)
                upper.contains("THEATER") -> RideSpecs("Bobbejaan Schoepenplein", 0, 0)

                // --- Other ---
                upper.contains("WILD WHIRL") -> RideSpecs("Adventure Valley", 90, 120)
                upper.contains("FLY AWAY") -> RideSpecs("Wondergarden", 105, 120)
                upper.contains("DINO RIDE") -> RideSpecs("Wondergarden", 90, 105)

                else -> null
            }
            ThemePark.ALTON_TOWERS, ThemePark.THORPE_PARK, ThemePark.CHESSINGTON, ThemePark.PAULTONS_PARK, ThemePark.BLACKPOOL -> getUkSpecs(park, upper)
            ThemePark.TOVERLAND -> getToverlandSpecs(upper)
            ThemePark.ENERGYLANDIA -> getEnergylandiaSpecs(upper)
            ThemePark.HEIDE_PARK -> getHeideParkSpecs(upper)
            ThemePark.HANSA_PARK -> getHansaParkSpecs(upper)
            ThemePark.BELLEWAERDE -> getBellewaerdeSpecs(upper)
            ThemePark.LISEBERG -> getLisebergSpecs(upper)
            ThemePark.CANADA_WONDERLAND -> getCanadaWonderlandSpecs(upper)
        }
    }

    private fun getUkSpecs(park: ThemePark, upper: String): RideSpecs? {
        return when (park) {
            ThemePark.ALTON_TOWERS -> when {
                // --- Forbidden Valley ---
                upper.contains("NEMESIS REBORN") || upper.contains("NEMESIS") -> RideSpecs("Forbidden Valley", 140, 140)
                upper.contains("GALACTICA") -> RideSpecs("Forbidden Valley", 140, 140)
                upper.contains("TOXICATOR") -> RideSpecs("Forbidden Valley", 140, 140, 195)
                upper.contains("SUB-TERRA") || upper.contains("NEMESIS SUB-TERRA") -> RideSpecs("Forbidden Valley", 140, 140)

                // --- X-Sector ---
                upper.contains("SMILER") || upper.contains("THE SMILER") -> RideSpecs("X-Sector", 140, 140)
                upper.contains("OBLIVION") -> RideSpecs("X-Sector", 140, 140)

                // --- Dark Forest ---
                upper.contains("RITA") -> RideSpecs("Dark Forest", 140, 140, 195)
                upper.contains("TH13TEEN") || upper.contains("THIRTEEN") -> RideSpecs("Dark Forest", 120, 120, 196)

                // --- Mutiny Bay ---
                upper.contains("WICKER MAN") -> RideSpecs("Mutiny Bay", 120, 120)
                upper.contains("MARAUDER") || upper.contains("MARAUDER'S MAYHEM") -> RideSpecs("Mutiny Bay", 110, 130)
                upper.contains("BATTLE GALLEONS") -> RideSpecs("Mutiny Bay", 90, 110, isWater = true)
                upper.contains("HEAVE HO") -> RideSpecs("Mutiny Bay", 90, 110)
                upper.contains("SHARKBAIT") || upper.contains("SEA LIFE") -> RideSpecs("Mutiny Bay", 0, 0)
                upper.contains("PIRATE QUEST") -> RideSpecs("Mutiny Bay", 0, 0)

                // --- Katanga Canyon ---
                upper.contains("CONGO RIVER") || upper.contains("RAPIDS") -> RideSpecs("Katanga Canyon", 110, 130, isWater = true)
                upper.contains("RUNAWAY MINE TRAIN") || upper.contains("MINE TRAIN") -> RideSpecs("Katanga Canyon", 110, 130)

                // --- Gloomy Wood ---
                upper.contains("CURSE AT ALTON MANOR") || upper.contains("ALTON MANOR") -> RideSpecs("Gloomy Wood", 90, 110)
                upper.contains("HAUNTED HOLLOW") -> RideSpecs("Gloomy Wood", 0, 0)

                // --- The Towers ---
                upper.contains("SPINBALL WHIZZER") -> RideSpecs("The Towers", 120, 120, 195)
                upper.contains("CUCKOO CARS") || upper.contains("DRIVING SCHOOL") -> RideSpecs("The Towers", 100, 100, 140)
                upper.contains("HEX") || upper.contains("LEGEND OF THE TOWERS") -> RideSpecs("The Towers", 90, 120)
                upper.contains("ALTON TOWERS EXHIBITION") || upper.contains("EXHIBITION") -> RideSpecs("The Towers", 0, 0)
                upper.contains("THE GARDENS") || upper.contains("GARDENS") -> RideSpecs("The Towers", 0, 0)

                // --- The World of David Walliams ---
                upper.contains("GANGSTA GRANNY") -> RideSpecs("The World of David Walliams", 90, 120)
                upper.contains("RAJ") || upper.contains("BOUNCY BOTTOM BURP") -> RideSpecs("The World of David Walliams", 90, 120)
                upper.contains("ROYAL CAROUSEL") || upper.contains("CAROUSEL") -> RideSpecs("The World of David Walliams", 0, 0)

                // --- CBeebies Land ---
                upper.contains("BLUEY") -> RideSpecs("CBeebies Land", 90, 110)
                upper.contains("OCTONAUTS") -> RideSpecs("CBeebies Land", 90, 110)
                upper.contains("TREE TOP ADVENTURE") || upper.contains("GET! SET! GO!") -> RideSpecs("CBeebies Land", 0, 0)
                upper.contains("IN THE NIGHT GARDEN") || upper.contains("MAGICAL BOAT RIDE") -> RideSpecs("CBeebies Land", 0, 0)
                upper.contains("BUGBIE") -> RideSpecs("CBeebies Land", 0, 0)
                upper.contains("VROOMSTER") || upper.contains("GO JETTERS") -> RideSpecs("CBeebies Land", 90, 125)
                upper.contains("PETER RABBIT") || upper.contains("HIPPITY HOP") -> RideSpecs("CBeebies Land", 90, 90)
                upper.contains("JUSTIN'S HOUSE") || upper.contains("PIE-O-MATIC") -> RideSpecs("CBeebies Land", 90, 90)
                upper.contains("DUGGEE") || upper.contains("BIG ADVENTURE") -> RideSpecs("CBeebies Land", 0, 0)
                upper.contains("JOJO") || upper.contains("GRAN GRAN") -> RideSpecs("CBeebies Land", 0, 0)
                upper.contains("ANDY'S") || upper.contains("DINOSAUR DIG") -> RideSpecs("CBeebies Land", 0, 0)
                upper.contains("SOMETHING SPECIAL") || upper.contains("SENSORY GARDEN") -> RideSpecs("CBeebies Land", 0, 0)
                upper.contains("SHOWTIME") || upper.contains("FURCHESTER") -> RideSpecs("CBeebies Land", 0, 0)
                upper.contains("CBEEBIES LAND PHOTO STUDIO") || upper.contains("PHOTO STUDIO") -> RideSpecs("CBeebies Land", 0, 0)

                // --- Towers Street & Transport ---
                upper.contains("SKYRIDE") -> RideSpecs("Towers Street", 0, 0)
                upper.contains("MONORAIL") -> RideSpecs("Towers Street", 0, 0)

                else -> null
            }
            ThemePark.THORPE_PARK -> when {
                // --- Fearless Valley ---
                upper.contains("HYPERIA") -> RideSpecs("Fearless Valley", 130, 130)

                // --- Amity ---
                upper.contains("STEALTH") -> RideSpecs("Amity", 140, 140, 195)
                upper.contains("RUSH") -> RideSpecs("Amity", 130, 130)
                upper.contains("DETONATOR") -> RideSpecs("Amity", 130, 130)
                upper.contains("TIDAL WAVE") -> RideSpecs("Amity", 120, 120, isWater = true)
                upper.contains("STORM SURGE") -> RideSpecs("Amity", 110, 120, isWater = true)
                upper.contains("FLYING FISH") -> RideSpecs("Amity", 90, 110)
                upper.contains("HIGH STRIKER") -> RideSpecs("Amity", 90, 110)
                upper.contains("DEPTH CHARGE") -> RideSpecs("Amity", 90, 120, isWater = true)
                upper.contains("DOBBLE") || (upper.contains("TEA PARTY") && !upper.contains("SCOOBY") && !upper.contains("ROYAL") && !upper.contains("MAD")) || upper.contains("STORM IN A TEACUP") || upper.contains("TEACUP") -> RideSpecs("Amity", 90, 110)
                upper.contains("AMITY BEACH") || upper.contains("WET WET WET") -> RideSpecs("Amity", 0, 0)
                upper.contains("BIG EASY BUMPERS") -> RideSpecs("Amity", 110, 130)
                upper.contains("THE PLAYGROUND") || upper.contains("PLAYGROUND") -> RideSpecs("Amity", 0, 0)

                // --- Swarm Island ---
                upper.contains("SWARM") || upper.contains("THE SWARM") -> RideSpecs("Swarm Island", 140, 140)

                // --- Saw Plaza ---
                upper.contains("SAW") || upper.contains("SAW - THE RIDE") -> RideSpecs("Saw Plaza", 140, 140)

                // --- Lost City ---
                upper.contains("COLOSSUS") -> RideSpecs("Lost City", 140, 140, 195)
                upper.contains("SAMURAI") -> RideSpecs("Lost City", 140, 140)
                upper.contains("VORTEX") -> RideSpecs("Lost City", 140, 140)
                upper.contains("QUANTUM") -> RideSpecs("Lost City", 120, 120)
                upper.contains("ZODIAC") -> RideSpecs("Lost City", 110, 140)

                // --- Calypso Creek ---
                upper.contains("NEMESIS INFERNO") || upper.contains("INFERNO") -> RideSpecs("Calypso Creek", 140, 140)
                upper.contains("RUMBA RAPIDS") || upper.contains("RAPIDS") -> RideSpecs("Calypso Creek", 110, 130, isWater = true)
                upper.contains("MR MONKEY") || upper.contains("BANANA RIDE") -> RideSpecs("Calypso Creek", 90, 120)

                // --- The Dock Yards ---
                upper.contains("GHOST TRAIN") -> RideSpecs("The Dock Yards", 120, 120)
                upper.contains("READY PLAYER ONE") || upper.contains("4D EXPERIENCE") -> RideSpecs("The Dock Yards", 0, 0)
                upper.contains("WALKING DEAD") -> RideSpecs("The Dock Yards", 140, 140)

                else -> null
            }
            ThemePark.CHESSINGTON -> when {
                // --- World of Jumanji ---
                upper.contains("MANDRILL MAYHEM") -> RideSpecs("World of Jumanji", 120, 120, 205)
                upper.contains("OSTRICH STAMPEDE") -> RideSpecs("World of Jumanji", 120, 130)
                upper.contains("MAMBA STRIKE") -> RideSpecs("World of Jumanji", 120, 130)

                // --- Adventure Point ---
                upper.contains("ADVENTURE TREE CAROUSEL") -> RideSpecs("Adventure Point", 0, 110)
                upper.contains("ELMER") -> RideSpecs("Adventure Point", 90, 110)
                upper.contains("SEA LIFE") -> RideSpecs("Adventure Point", 0, 0)
                upper.contains("RUBBLE") || upper.contains("CHASE") || upper.contains("SKYE") ||
                upper.contains("MARSHALL") || upper.contains("ZUMA") || upper.contains("PAW PATROL") -> RideSpecs("Adventure Point", 0, 110)

                // --- Wild Woods ---
                upper.contains("VAMPIRE") -> RideSpecs("Wild Woods", 110, 130)
                upper.contains("GRUFFALO") -> RideSpecs("Wild Woods", 90, 110, isWater = true)
                upper.contains("ROOM ON THE BROOM") -> RideSpecs("Wild Woods", 0, 0)

                // --- Forbidden Kingdom ---
                upper.contains("CROC DROP") -> RideSpecs("Forbidden Kingdom", 120, 130)
                upper.contains("TOMB BLASTER") -> RideSpecs("Forbidden Kingdom", 90, 110)

                // --- Land of the Tiger ---
                upper.contains("TIGER ROCK") -> RideSpecs("Land of the Tiger", 120, 130, isWater = true)
                upper.contains("TIGER TRAIL") -> RideSpecs("Land of the Tiger", 0, 0)

                // --- Wild Asia ---
                upper.contains("KOBRA") -> RideSpecs("Wild Asia", 120, 130)
                upper.contains("TUK TUK") -> RideSpecs("Wild Asia", 110, 130)
                upper.contains("MONKEY SWINGER") -> RideSpecs("Wild Asia", 120, 120)
                upper.contains("JUNGLE BUS") -> RideSpecs("Wild Asia", 0, 110)

                // --- Shipwreck Coast ---
                upper.contains("BARREL BAIL") -> RideSpecs("Shipwreck Coast", 90, 130, isWater = true)
                upper.contains("TRAWLER TROUBLE") -> RideSpecs("Shipwreck Coast", 90, 120)
                upper.contains("SEASTORM") -> RideSpecs("Shipwreck Coast", 90, 110)
                upper.contains("TINY TRUCKERS") -> RideSpecs("Shipwreck Coast", 90, 110)
                upper.contains("BLUE BARNACLE") -> RideSpecs("Shipwreck Coast", 110, 130)
                upper.contains("GRIFFIN") -> RideSpecs("Shipwreck Coast", 90, 110)

                // --- Rainforest ---
                upper.contains("JUNGLE RANGERS") -> RideSpecs("Rainforest", 90, 130)
                upper.contains("RIVER RAFTS") -> RideSpecs("Rainforest", 90, 110, isWater = true)
                upper.contains("TREETOP HOPPERS") -> RideSpecs("Rainforest", 90, 110)
                upper.contains("AMAZU") -> RideSpecs("Rainforest", 0, 110)

                // --- Land of the Dragons ---
                upper.contains("DRAGON") && upper.contains("FURY") -> RideSpecs("Land of the Dragons", 120, 130, 196)
                upper.contains("DRAGON") && upper.contains("APPRENTICE") -> RideSpecs("Land of the Dragons", 90, 110)
                upper.contains("PLAYHOUSE") -> RideSpecs("Land of the Dragons", 0, 110)
                upper.contains("CANOPY CAPERS") -> RideSpecs("Land of the Dragons", 90, 110)
                upper.contains("BOULDERDASH") -> RideSpecs("Land of the Dragons", 90, 110)
                upper.contains("SEA DRAGONS") -> RideSpecs("Land of the Dragons", 0, 110)

                // --- Azteca ---
                upper.contains("RATTLESNAKE") -> RideSpecs("Azteca", 140, 140, 196)

                // --- ZUFARI & Chessington Zoo ---
                upper.contains("ZUFARI") -> RideSpecs("ZUFARI & Chessington Zoo", 0, 110)
                upper.contains("CHESSINGTON ZOO") || upper.contains("TRAIL OF THE KINGS") -> RideSpecs("ZUFARI & Chessington Zoo", 0, 0)

                else -> null
            }
            ThemePark.PAULTONS_PARK -> when {
                // --- Tornado Springs ---
                upper.contains("STORM CHASER") -> RideSpecs("Tornado Springs", 100, 120)
                upper.contains("CYCLONATOR") -> RideSpecs("Tornado Springs", 120, 120)
                upper.contains("FARMHOUSE FLYER") || upper.contains("FARMYARD FLYER") || upper.contains("FARM") -> RideSpecs("Tornado Springs", 90, 110)
                upper.contains("AUTO ACADEMY") || upper.contains("AL'S AUTO") -> RideSpecs("Tornado Springs", 100, 100, 150)
                upper.contains("TREKKING TRACTORS") || upper.contains("TRACTORS") -> RideSpecs("Tornado Springs", 0, 110)
                upper.contains("WINDMILL TOWERS") || upper.contains("WINDMILL") -> RideSpecs("Tornado Springs", 90, 110)
                upper.contains("JUNKYARD JUNCTION") || upper.contains("PARKING LOT PLAY") -> RideSpecs("Tornado Springs", 0, 0)

                // --- Peppa Pig World ---
                upper.contains("WINDY CASTLE") -> RideSpecs("Peppa Pig World", 0, 110)
                upper.contains("PEPPA") && upper.contains("BALLOON") -> RideSpecs("Peppa Pig World", 0, 110)
                upper.contains("GEORGE") && upper.contains("DINOSAUR") -> RideSpecs("Peppa Pig World", 0, 110)
                upper.contains("DADDY PIG") -> RideSpecs("Peppa Pig World", 0, 110)
                upper.contains("GRAMPY RABBIT") && upper.contains("SAILING") -> RideSpecs("Peppa Pig World", 0, 110, isWater = true)
                upper.contains("MISS RABBIT") || upper.contains("HELICOPTER") -> RideSpecs("Peppa Pig World", 0, 110)
                upper.contains("QUEEN") && upper.contains("COACH") -> RideSpecs("Peppa Pig World", 0, 110)
                upper.contains("GRANDPA PIG") && upper.contains("TRAIN") -> RideSpecs("Peppa Pig World", 0, 110)
                upper.contains("GRANDPA PIG") && upper.contains("BOAT") -> RideSpecs("Peppa Pig World", 0, 110, isWater = true)
                upper.contains("GRAMPY RABBIT") && upper.contains("SPLASH") -> RideSpecs("Peppa Pig World", 0, 110, isWater = true)
                upper.contains("SPACESHIP PLAYZONE") || upper.contains("GEORGE'S SPACESHIP") -> RideSpecs("Peppa Pig World", 0, 0)
                upper.contains("MUDDY PUDDLES") -> RideSpecs("Peppa Pig World", 0, 0, isWater = true)
                upper.contains("PEPPA PIG'S HOUSE") || upper.contains("PEPPA'S HOUSE") -> RideSpecs("Peppa Pig World", 0, 0)

                // --- Lost Kingdom ---
                upper.contains("FLIGHT OF THE PTEROSAUR") || upper.contains("PTEROSAUR") -> RideSpecs("Lost Kingdom", 100, 120)
                upper.contains("VELOCIRAPTOR") -> RideSpecs("Lost Kingdom", 100, 120)
                upper.contains("DINO CHASE") -> RideSpecs("Lost Kingdom", 90, 110)
                upper.contains("DINO TOUR") || upper.contains("DINOSAUR TOUR") || upper.contains("JEEPS") -> RideSpecs("Lost Kingdom", 0, 110)
                upper.contains("TEMPLE HEIGHTS") || upper.contains("TEMPLE") -> RideSpecs("Lost Kingdom", 0, 110)
                upper.contains("BOULDER DASH") || upper.contains("PTEROSAUR RANGERS") -> RideSpecs("Lost Kingdom", 90, 110)
                upper.contains("DRAKON") -> RideSpecs("Lost Kingdom", 100, 120)
                upper.contains("LITTLE EXPLORERS") -> RideSpecs("Lost Kingdom", 0, 0)

                // --- Critter Creek ---
                upper.contains("CAT-O-PILLAR") || upper.contains("CAT O PILLAR") || upper.contains("CATOPILLAR") -> RideSpecs("Critter Creek", 90, 110)
                upper.contains("PROFESSOR BLAST") || upper.contains("EXPEDITION EXPRESS") -> RideSpecs("Critter Creek", 90, 110)
                upper.contains("BEASTIE BURROW") -> RideSpecs("Critter Creek", 0, 0)

                // --- Main Park, Water Kingdom & Gardens ---
                upper.contains("VOLKIE") -> RideSpecs("Main Park", 90, 110)
                upper.contains("COBRA") -> RideSpecs("Main Park", 110, 120)
                upper.contains("EDGE") -> RideSpecs("Main Park", 120, 120)
                upper.contains("MAGMA") -> RideSpecs("Main Park", 110, 110)
                upper.contains("GHOSTLY MANOR") -> RideSpecs("Main Park", 0, 110)
                upper.contains("VILD SWING") -> RideSpecs("Main Park", 100, 120)
                upper.contains("RAVEN") -> RideSpecs("Main Park", 100, 120)
                upper.contains("SPLASH LAGOON") -> RideSpecs("Main Park", 90, 110, isWater = true)
                upper.contains("RAGING RIVER") || upper.contains("LOG FLUME") -> RideSpecs("Main Park", 0, 110, isWater = true)
                upper.contains("BUFFALO FALLS") || upper.contains("BUFFALO") -> RideSpecs("Main Park", 90, 110, isWater = true)
                upper.contains("VIKINGS RIVER") || upper.contains("VIKINGS") -> RideSpecs("Main Park", 0, 110, isWater = true)
                upper.contains("RIO GRANDE") -> RideSpecs("Main Park", 0, 110)
                upper.contains("DRAGON ROUNDABOUT") -> RideSpecs("Main Park", 90, 110)
                upper.contains("SEAL FALLS") -> RideSpecs("Main Park", 0, 110, isWater = true)
                upper.contains("SKY SWINGS") || upper.contains("SKY SWINGER") -> RideSpecs("Main Park", 0, 110)
                upper.contains("DIGGER") -> RideSpecs("Main Park", 90, 110)
                upper.contains("VIKING") -> RideSpecs("Main Park", 0, 110, isWater = true)
                upper.contains("GO KARTS") || upper.contains("KART") -> RideSpecs("Main Park", 100, 120)
                upper.contains("4D CINEMA") || upper.contains("CINEMA") -> RideSpecs("Main Park", 0, 0)
                upper.contains("KONTIKI") || upper.contains("KON-TIKI") -> RideSpecs("Main Park", 90, 110)
                upper.contains("PIRATE SHIP") -> RideSpecs("Main Park", 90, 110)
                upper.contains("TEA CUP") || upper.contains("TEACUP") -> RideSpecs("Main Park", 0, 110)
                upper.contains("WATER KINGDOM") -> RideSpecs("Main Park", 90, 90, isWater = true)
                upper.contains("VICTORIAN CAROUSEL") || upper.contains("CAROUSEL") || upper.contains("CARRUSEL") -> RideSpecs("Main Park", 0, 110)

                // --- Wild Lands & Animal Enclosures ---
                upper.contains("WILD LANDS") -> RideSpecs("Wild Lands", 0, 0)
                upper.contains("PENGUIN ENCLOSURE") || upper.contains("PENGUIN") -> RideSpecs("Wild Lands", 0, 0)
                upper.contains("AVIARIES") || upper.contains("FLAMINGO") -> RideSpecs("Wild Lands", 0, 0)

                else -> null
            }
            ThemePark.BLACKPOOL -> when {
                // --- Nickelodeon Land ---
                upper.contains("AVATAR AIRBENDER") || upper.contains("AIRBENDER") -> RideSpecs("Nickelodeon Land", 120, 120)
                upper.contains("NICKELODEON STREAK") -> RideSpecs("Nickelodeon Land", 117, 117)
                upper.contains("BLUE FLYER") -> RideSpecs("Nickelodeon Land", 90, 117)
                upper.contains("RUGRATS") || upper.contains("LOST RIVER") -> RideSpecs("Nickelodeon Land", 117, 132, isWater = true)
                upper.contains("SPONGEBOB") || upper.contains("SPLASH BASH") -> RideSpecs("Nickelodeon Land", 95, 120, isWater = true)
                upper.contains("DORA") -> RideSpecs("Nickelodeon Land", 90, 120, isWater = true)
                upper.contains("DIEGO") -> RideSpecs("Nickelodeon Land", 90, 120)
                upper.contains("FAIRY WORLD") || upper.contains("TAXI SPIN") -> RideSpecs("Nickelodeon Land", 90, 120)
                upper.contains("BIKINI BOTTOM") || upper.contains("BUS TOUR") -> RideSpecs("Nickelodeon Land", 90, 105)
                upper.contains("KRUSTY KRAB") || upper.contains("ORDER UP") -> RideSpecs("Nickelodeon Land", 92, 107)
                upper.contains("WONDER PETS") || upper.contains("CIRCUS BOUNCE") -> RideSpecs("Nickelodeon Land", 90, 90)
                upper.contains("BACKYARDIGANS") -> RideSpecs("Nickelodeon Land", 0, 102)

                // --- Zona Norte (North Promenade & Family Classics) ---
                upper.contains("BIG ONE") -> RideSpecs("Zona Norte", 132, 132)
                upper.contains("INFUSION") -> RideSpecs("Zona Norte", 132, 132, 200)
                upper.contains("VALHALLA") -> RideSpecs("Zona Norte", 117, 130, isWater = true)
                upper.contains("DERBY RACER") -> RideSpecs("Zona Norte", 132, 132)
                upper.contains("ALICE") -> RideSpecs("Zona Norte", 117, 117)
                upper.contains("GHOST TRAIN") -> RideSpecs("Zona Norte", 117, 117)
                upper.contains("LAUNCH PAD") || upper.contains("ICE BLAST") -> RideSpecs("Zona Norte", 132, 132)
                upper.contains("GALLOPERS") || upper.contains("THOMPSON CAROUSEL") -> RideSpecs("Zona Norte", 92, 117)

                // --- Zona Central (Plaza & Historic Coasters) ---
                upper.contains("GRAND NATIONAL") -> RideSpecs("Zona Central", 140, 140)
                upper.contains("BIG DIPPER") -> RideSpecs("Zona Central", 117, 117)
                upper.contains("WALLACE") || upper.contains("THRILL-O-MATIC") || upper.contains("THRILL O MATIC") -> RideSpecs("Zona Central", 90, 117)
                upper.contains("RIVER CAVES") -> RideSpecs("Zona Central", 117, 132, isWater = true)
                upper.contains("DODGEMS") -> RideSpecs("Zona Central", 132, 132)
                upper.contains("IMPOSSIBLE") -> RideSpecs("Zona Central", 0, 117)

                // --- Zona Sur (South Plaza & Modern Thrills) ---
                upper.contains("ICON") || upper.contains("ENSO") || upper.contains("ENSŌ") -> RideSpecs("Zona Sur", 130, 130)
                upper.contains("REVOLUTION") -> RideSpecs("Zona Sur", 127, 127)
                upper.contains("STEEPLECHASE") -> RideSpecs("Zona Sur", 127, 127)
                upper.contains("AVALANCHE") -> RideSpecs("Zona Sur", 112, 132)
                upper.contains("SKYFORCE") || upper.contains("RED ARROWS") -> RideSpecs("Zona Sur", 125, 125)
                upper.contains("AVIKTAS") -> RideSpecs("Zona Sur", 120, 120)

                // --- Paseos Tradicionales y Recorridos ---
                upper.contains("HIRAM") || upper.contains("FLYING MACHINES") -> RideSpecs("Paseos Tradicionales", 117, 117)
                upper.contains("PLEASURE BEACH EXPRESS") || (upper.contains("EXPRESS") && upper.contains("BEACH")) -> RideSpecs("Paseos Tradicionales", 0, 117)
                upper.contains("ALPINE RALLYE") || upper.contains("RALLYE") -> RideSpecs("Paseos Tradicionales", 0, 117)
                upper.contains("STOBART") || upper.contains("CONVOY") -> RideSpecs("Paseos Tradicionales", 91, 117)
                upper.contains("CHINESE PUZZLE") || upper.contains("MAZE") -> RideSpecs("Paseos Tradicionales", 0, 0)

                else -> null
            }
            else -> null
        }
    }

    private fun getToverlandSpecs(upper: String): RideSpecs? {
        return when {
            // --- Port Laguna ---
            upper.contains("MAGISTRALIS") || upper.contains("EXPLORIA MAGICA") -> RideSpecs("Port Laguna", 0, 0)
            upper.contains("WATERFESTIJN") -> RideSpecs("Port Laguna", 0, 0, isWater = true)

            // --- Avalon ---
            upper.contains("FENIX") || upper.contains("FĒNIX") -> RideSpecs("Avalon", 132, 140, 195)
            upper.contains("PIXARUS") -> RideSpecs("Avalon", 100, 120, 195)
            upper.contains("DRAGONWATCH") || upper.contains("LITTLE DRAGONS") -> RideSpecs("Avalon", 100, 120)
            upper.contains("MERLIN") -> RideSpecs("Avalon", 90, 120, isWater = true)
            upper.contains("GARDEN TOUR") -> RideSpecs("Avalon", 90, 120)
            upper.contains("JUMPING JUJU") || upper.contains("JUJU") || upper.contains("JUNA") || upper.contains("JUMPING JUNA") -> RideSpecs("Avalon", 90, 120)
            upper.contains("ARTHUR") || upper.contains("TOURNAMENT") -> RideSpecs("Avalon", 0, 0)
            upper.contains("SPARKY") || upper.contains("SPLASH DOCK") -> RideSpecs("Avalon", 0, 0, isWater = true)

            // --- Ithaka ---
            upper.contains("TROY") -> RideSpecs("Ithaka", 120, 120)
            upper.contains("SCORPIOS") -> RideSpecs("Ithaka", 120, 120)
            upper.contains("PAARDEN") -> RideSpecs("Ithaka", 90, 110)

            // --- Magische Vallei ---
            upper.contains("DJENGU") -> RideSpecs("Magische Vallei", 100, 120, isWater = true)
            upper.contains("WERVELWIND") -> RideSpecs("Magische Vallei", 100, 120)
            upper.contains("DWERVELKRING") || upper.contains("DWERVELKOLDER") -> RideSpecs("Magische Vallei", 120, 120)
            upper.contains("TOLLY MOLLY") -> RideSpecs("Magische Vallei", 90, 120, isWater = true)
            upper.contains("COCO PAULTJE") || upper.contains("COCO BOLO") -> RideSpecs("Magische Vallei", 90, 120)
            upper.contains("WATERDWARF ALLEY") -> RideSpecs("Magische Vallei", 0, 0)
            upper.contains("WAKU WAKU") -> RideSpecs("Magische Vallei", 0, 0, isWater = true)
            upper.contains("SPEELTOESTELLEN") || upper.contains("MAGISCHE VALLEI PLAY") -> RideSpecs("Magische Vallei", 0, 100)

            // --- Wunderwald ---
            upper.contains("EXPEDITION ZORK") || upper.contains("ZORK") || upper.contains("FORT BOREAS") -> RideSpecs("Wunderwald", 100, 120, isWater = true)
            upper.contains("BOOSTER BIKE") -> RideSpecs("Wunderwald", 120, 140)
            upper.contains("MAXIMUS") && upper.contains("BLITZ") -> RideSpecs("Wunderwald", 100, 120)
            upper.contains("VILLA FIASKO") || upper.contains("FIASKO") || upper.contains("ALPENRUTSCHE") -> RideSpecs("Wunderwald", 90, 120)
            upper.contains("WIRBELBAUM") -> RideSpecs("Wunderwald", 90, 120)
            upper.contains("WUNDERBALL") -> RideSpecs("Wunderwald", 0, 0)

            // --- Land van Toos ---
            upper.contains("TOOS") || upper.contains("TOOS-EXPRESS") -> RideSpecs("Land van Toos", 90, 120)
            upper.contains("APPELCARROUSEL") || upper.contains("KARUSSELL") -> RideSpecs("Land van Toos", 100, 120)
            upper.contains("DJUMBO") -> RideSpecs("Land van Toos", 0, 100)
            upper.contains("THEEKOPJES") -> RideSpecs("Land van Toos", 0, 100)
            upper.contains("MORREL BOOT") || upper.contains("TRUCKJES") -> RideSpecs("Land van Toos", 90, 120, isWater = true)
            upper.contains("SIM SA LA SWING") || upper.contains("SIMSALA") || upper.contains("SIM SA LA KLIM") || upper.contains("VLIEGEND TAPIJT") || upper.contains("DJINN") -> RideSpecs("Land van Toos", 90, 120)
            upper.contains("DRAKENSLANGEN") -> RideSpecs("Land van Toos", 0, 100)
            upper.contains("TOVERHUIS") || upper.contains("KLOKHUIS") || upper.contains("VILLA TOVERHOED") -> RideSpecs("Land van Toos", 0, 0)
            upper.contains("KLIMHOED") || upper.contains("DOOLHOF") || upper.contains("DWAALHOF") || upper.contains("KLETTERABENTEUER") || upper.contains("TOVERTUIN") || upper.contains("SPEELKASTEEL") -> RideSpecs("Land van Toos", 0, 0)

            else -> null
        }
    }

    private fun getEnergylandiaSpecs(upper: String): RideSpecs? {
        return when {
            // --- Strefa Ekstremalna ---
            upper.contains("HYPERION") -> RideSpecs("Strefa Ekstremalna", 140, 140, 195)
            upper.contains("SPEED") && !upper.contains("HIGH") -> RideSpecs("Strefa Ekstremalna", 140, 140, isWater = true)
            upper.contains("MAYAN") -> RideSpecs("Strefa Ekstremalna", 140, 140, 195)
            upper.contains("FORMULA") || upper.contains("FORMUŁA") -> RideSpecs("Strefa Ekstremalna", 120, 140, 195)
            upper.contains("TSUNAMI DROP") || (upper.contains("TSUNAMI") && upper.contains("DROP")) -> RideSpecs("Strefa Ekstremalna", 130, 130, 195)
            upper.contains("AZTEK") || upper.contains("AZTEC") -> RideSpecs("Strefa Ekstremalna", 140, 140, 195)
            upper.contains("SPACE BOOSTER") -> RideSpecs("Strefa Ekstremalna", 140, 140, 195)
            upper.contains("SPACE GUN") -> RideSpecs("Strefa Ekstremalna", 140, 140, 195)
            upper.contains("APOCALYPTO") -> RideSpecs("Strefa Ekstremalna", 140, 140, 195)
            upper.contains("VIKING") && !upper.contains("RIDE") -> RideSpecs("Strefa Ekstremalna", 120, 140, 195)

            // --- Smoczy Gród ---
            upper.contains("ZADRA") -> RideSpecs("Smoczy Gród", 140, 140)
            upper.contains("FRIDA") -> RideSpecs("Smoczy Gród", 100, 120)
            upper.contains("DRAKEN") -> RideSpecs("Smoczy Gród", 90, 120)
            upper.contains("WONDER WHEEL") -> RideSpecs("Smoczy Gród", 100, 140)
            upper.contains("DRAGON ADVENTURE") || upper.contains("PODNIEBNE STATKI") -> RideSpecs("Smoczy Gród", 0, 120)

            // --- Aqualantis ---
            upper.contains("ABYSSUS") -> RideSpecs("Aqualantis", 120, 140, 200)
            upper.contains("LIGHT EXPLORERS") -> RideSpecs("Aqualantis", 100, 120)
            upper.contains("TIKI TOMB") -> RideSpecs("Aqualantis", 120, 140, 195)
            upper.contains("GROTTO EXPEDITION") || upper.contains("GROTTO") -> RideSpecs("Aqualantis", 100, 120, isWater = true)
            upper.contains("BURNING ENGINE") -> RideSpecs("Aqualantis", 100, 120)
            upper.contains("SUBMARINE DIVE") || upper.contains("SUBMARINE") -> RideSpecs("Aqualantis", 100, 120, isWater = true)
            upper.contains("STORMY SHIP") || (upper.contains("STATEK") && !upper.contains("PODNIEBNE")) -> RideSpecs("Aqualantis", 100, 120)

            // --- Sweet Valley ---
            upper.contains("CHOCO CHIP CREEK") || upper.contains("CHADRICK") || (upper.contains("CHOCO") && !upper.contains("MINI")) -> RideSpecs("Sweet Valley", 120, 140)
            upper.contains("MINI CHOCO CHIP") -> RideSpecs("Sweet Valley", 0, 120)
            upper.contains("HONEY HARBOUR") -> RideSpecs("Sweet Valley", 100, 120)
            upper.contains("CRAZY BARN") -> RideSpecs("Sweet Valley", 100, 120)
            upper.contains("CANDY CRITTERS") -> RideSpecs("Sweet Valley", 100, 120)
            upper.contains("BON BON BALLOON") || upper.contains("BON BON") -> RideSpecs("Sweet Valley", 100, 120)
            upper.contains("TWISTER") -> RideSpecs("Sweet Valley", 120, 140)
            upper.contains("CANDY CAROUSEL") -> RideSpecs("Sweet Valley", 0, 120)
            upper.contains("TEA CUPS") || upper.contains("MOKATE TWIST") -> RideSpecs("Sweet Valley", 0, 120)

            // --- Strefa Familijna ---
            upper.contains("RMF DRAGON") || upper.contains("RFF DRAGON") || (upper.contains("DRAGON") && !upper.contains("ADVENTURE") && !upper.contains("DRAKEN")) -> RideSpecs("Strefa Familijna", 120, 130)
            upper.contains("BOOMERANG") -> RideSpecs("Strefa Familijna", 100, 120)
            upper.contains("MARS") -> RideSpecs("Strefa Familijna", 90, 120)
            upper.contains("ANACONDA") -> RideSpecs("Strefa Familijna", 120, 140, isWater = true)
            upper.contains("JUNGLE ADVENTURE") -> RideSpecs("Strefa Familijna", 120, 140, isWater = true)
            upper.contains("ATLANTIS") -> RideSpecs("Strefa Familijna", 90, 140, isWater = true)
            upper.contains("TOFFIFEE GOLD MINE") || upper.contains("TOFFIFEE") -> RideSpecs("Strefa Familijna", 110, 140, isWater = true)
            upper.contains("SPLASH BATTLE") || upper.contains("WHIRLPOOL WATER FIGHT") -> RideSpecs("Strefa Familijna", 90, 120, isWater = true)
            upper.contains("MONSTER ATTACK") || upper.contains("MONSTER HOUSE") -> RideSpecs("Strefa Familijna", 90, 120)
            upper.contains("SWISS WATER CUPS") -> RideSpecs("Strefa Familijna", 90, 120, isWater = true)
            upper.contains("VIKING RIDE") -> RideSpecs("Strefa Familijna", 90, 120, isWater = true)
            upper.contains("FORMUŁA AUTODROM") || upper.contains("FORMULA AUTODROM") -> RideSpecs("Strefa Familijna", 100, 140)
            upper.contains("PLANETARIUM") || upper.contains("TOFFEE THEATRE") -> RideSpecs("Strefa Familijna", 90, 120)
            upper.contains("ACROBATIC SHOW") -> RideSpecs("Strefa Familijna", 0, 0)

            // --- Bajkolandia ---
            upper.contains("ŚMIEJ-ŻELKI") || upper.contains("ENERGUŚ") || upper.contains("ENERGUS") -> RideSpecs("Bajkolandia", 100, 120)
            upper.contains("HAPPY LOOPS") -> RideSpecs("Bajkolandia", 90, 120)
            upper.contains("CIRCUS COASTER") -> RideSpecs("Bajkolandia", 90, 120)
            upper.contains("SISSI CAROUSEL") || upper.contains("SISSI") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("LEO POND") || upper.contains("LEOŚ") || upper.contains("LEOS") -> RideSpecs("Bajkolandia", 0, 120, isWater = true)
            upper.contains("FLYING SWINGS") || upper.contains("LATAJĄCE HUŚTAWKI") || upper.contains("LATAJACE HUSTAWKI") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("MAGIC FLY") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("AIR SHOW") || upper.contains("SAMOLOTY") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("CRAZY BUS") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("CIRCUS DRIFT") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("WRC AUTO ZDERZAKI") || upper.contains("WRC") || upper.contains("FUNNY CARS") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("SUPER PUMP") || upper.contains("SUPER POMPA") || upper.contains("MAGIC PUMP") -> RideSpecs("Bajkolandia", 0, 120, isWater = true)
            upper.contains("JEEP SAFARI") || upper.contains("FARMA KRASNALI") || upper.contains("MINI TRACK") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("TREASURE ISLAND") || upper.contains("WYSPA SKARBÓW") || upper.contains("WYSPA SKARBOW") -> RideSpecs("Bajkolandia", 0, 120, isWater = true)
            upper.contains("ARCTIC FUN") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("CRAZY CLOWN") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("FUNKY MONKEY") -> RideSpecs("Bajkolandia", 0, 120)
            upper.contains("BUMBLE BOATS") -> RideSpecs("Bajkolandia", 0, 120, isWater = true)

            // --- Water Park / Splash Zones ---
            upper.contains("ADVENTURE RIVER") || upper.contains("ALOHA SLIDE") || upper.contains("BASEN TROPIKALNY") ||
            upper.contains("EXOTIC FUN") || upper.contains("FRUTTI LOOP") || upper.contains("FUEGO") ||
            upper.contains("OASIS") || upper.contains("PAPALIA") || upper.contains("PLUM") ||
            upper.contains("POOLS") || upper.contains("KAMIKADZE") || upper.contains("RUBA") ||
            upper.contains("STREFA TROPICAL FUN") || upper.contains("TIKI RIDE") || upper.contains("TIRIKI") ||
            upper.contains("BAMBAM BAY") || upper.contains("TROPICAL SPLASH") || upper.contains("EXOTIC ISLAND") ||
            upper.contains("BAMBOO BAY") || upper.contains("WATER PARK") -> RideSpecs("Water Park", 0, 0, isWater = true)

            else -> null
        }
    }

    private fun getHeideParkSpecs(upper: String): RideSpecs? {
        return when {
            // --- Transsilvanien ---
            upper.contains("FLUG DER DÄMONEN") || upper.contains("FLUG DER DAMONEN") -> RideSpecs("Transsilvanien", 140, 140, 195)
            upper.contains("TOXIC GARDEN") || upper.contains("LIMIT") -> RideSpecs("Transsilvanien", 130, 130, 195)
            upper.contains("BOBBAHN") -> RideSpecs("Transsilvanien", 120, 130)
            upper.contains("DÄMONEN GRUFT") || upper.contains("DAMONEN GRUFT") -> RideSpecs("Transsilvanien", 120, 130)

            // --- Bucht der Piraten ---
            upper.contains("KRAKE") && !upper.contains("DESERT") -> RideSpecs("Bucht der Piraten", 140, 140, 195)
            upper.contains("BIG LOOP") -> RideSpecs("Bucht der Piraten", 120, 140, 195)
            upper.contains("BOUNTY") -> RideSpecs("Bucht der Piraten", 120, 140)
            upper.contains("TOPILAULA") || upper.contains("SCHLACHT") -> RideSpecs("Bucht der Piraten", 90, 120, isWater = true)
            upper.contains("KÄPT'NS TÖRN") || upper.contains("KAPTN") || upper.contains("KÄPT'N") -> RideSpecs("Bucht der Piraten", 100, 120, isWater = true)
            upper.contains("FLOßFAHRT") || upper.contains("FLOSSFAHRT") -> RideSpecs("Bucht der Piraten", 0, 110, isWater = true)
            upper.contains("PIRATENSHOW") || upper.contains("PIRATE") -> RideSpecs("Bucht der Piraten", 0, 0)

            // --- Land der Vergessenen ---
            upper.contains("COLOSSOS") -> RideSpecs("Land der Vergessenen", 140, 140)
            upper.contains("DESERT RACE") -> RideSpecs("Land der Vergessenen", 140, 140, 195)
            upper.contains("MOUNTAIN RAFTING") || upper.contains("RAFTING") -> RideSpecs("Land der Vergessenen", 110, 120, isWater = true)
            upper.contains("WILDWASSERBAHN") -> RideSpecs("Land der Vergessenen", 100, 120, isWater = true)
            upper.contains("GROTTENBLITZ") -> RideSpecs("Land der Vergessenen", 100, 120)
            upper.contains("LA OLA") -> RideSpecs("Land der Vergessenen", 100, 120)
            upper.contains("MAGIC") -> RideSpecs("Land der Vergessenen", 120, 140)
            upper.contains("BREAKDANCE") -> RideSpecs("Land der Vergessenen", 120, 140)
            upper.contains("INDY-BLITZ") || upper.contains("INDY BLITZ") -> RideSpecs("Land der Vergessenen", 90, 110, 140)
            upper.contains("EXPRESS") || upper.contains("MONORAIL") || upper.contains("PANORAMABAHN") -> RideSpecs("Land der Vergessenen", 0, 110)
            upper.contains("RIESENRAD") || upper.contains("WESTERN") -> RideSpecs("Land der Vergessenen", 0, 110)
            upper.contains("OLDTIMER") -> RideSpecs("Land der Vergessenen", 0, 110)
            upper.contains("DAMPFKARUSSELL") || upper.contains("NOSTALGIEKARUSSELL") || (upper.contains("KARUSSELL") && !upper.contains("APPEL")) -> RideSpecs("Land der Vergessenen", 0, 110)
            upper.contains("WÜSTENFLITZER") || upper.contains("WUSTENFLITZER") -> RideSpecs("Land der Vergessenen", 0, 100)

            // --- Drachenzähmen leicht gemacht ---
            upper.contains("HICK") || upper.contains("HIMMEL") -> RideSpecs("Drachenzähmen leicht gemacht", 100, 120)
            upper.contains("GROBIAN") || upper.contains("WOLKENSPRINGER") || upper.contains("WASSERFLIEGER") || upper.contains("RAFFNUSS") -> RideSpecs("Drachenzähmen leicht gemacht", 100, 120, isWater = true)
            upper.contains("DRACHENGROTTE") -> RideSpecs("Drachenzähmen leicht gemacht", 100, 120, isWater = true)
            upper.contains("DRACHEN-FREUNDSCHAFT") || upper.contains("DRACHEN FREUNDSCHAFT") -> RideSpecs("Drachenzähmen leicht gemacht", 0, 0)

            // --- Peppa Pig Land & Mystery ---
            upper.contains("SCREAM") && !upper.contains("SCREAMIE") -> RideSpecs("Peppa Pig Land & Mystery", 130, 130, 195)
            upper.contains("SCREAMIE") -> RideSpecs("Peppa Pig Land & Mystery", 90, 100)
            upper.contains("GHOSTBUSTERS") -> RideSpecs("Peppa Pig Land & Mystery", 110, 120)
            upper.contains("BALLONFAHRT") || (upper.contains("PEPPA") && upper.contains("BALLON")) -> RideSpecs("Peppa Pig Land & Mystery", 90, 110)
            upper.contains("GEORGE") || upper.contains("DINO ADVENTURE") || upper.contains("DINOSAURIER") || upper.contains("SCHORSCH") -> RideSpecs("Peppa Pig Land & Mystery", 90, 110)
            upper.contains("OPA PIG") || upper.contains("OPA WUTZ") || (upper.contains("KLEINER") && upper.contains("ZUG")) || upper.contains("ZUGFAHRT") -> RideSpecs("Peppa Pig Land & Mystery", 90, 110)
            upper.contains("KLÄFFS") || upper.contains("KLAFFS") || (upper.contains("BOOTSFAHRT") && upper.contains("PEPPA")) -> RideSpecs("Peppa Pig Land & Mystery", 90, 110, isWater = true)
            upper.contains("PEPPAS HOUSE") || upper.contains("PEPPAS HAUS") || (upper.contains("PEPPA") && (upper.contains("HAUS") || upper.contains("HOUSE"))) -> RideSpecs("Peppa Pig Land & Mystery", 0, 0)
            upper.contains("PLAYGROUND") || upper.contains("SPIELPLATZ") -> RideSpecs("Peppa Pig Land & Mystery", 0, 0)

            else -> null
        }
    }

    private fun getHansaParkSpecs(upper: String): RideSpecs? {
        return when {
            // --- 1. Hanse in Europa ---
            upper.contains("HANSE-FLIEGER") || upper.contains("HANSE FLIEGER") || upper.contains("HANSA SWING RIDE") || upper.contains("HANSA SWING") -> RideSpecs("Hanse in Europa", 0, 110)
            upper.contains("FONDACO DEI TEDESCHI") || upper.contains("FONDACO") -> RideSpecs("Hanse in Europa", 0, 0)
            upper.contains("WELTUMSEGLER") -> RideSpecs("Hanse in Europa", 0, 0)
            (upper.contains("EXPRESS") || upper.contains("HANSA-PARK EXPRESS")) && (upper.contains("HANSE") || upper.contains("HOLSTENTOR") || !upper.contains("BLUMENMEER")) -> RideSpecs("Hanse in Europa", 0, 110)

            // --- 2. Reiche des Nordens ---
            upper.contains("KÄRNAN") || upper.contains("KARNAN") || upper.contains("OATH OF KÄRNAN") || upper.contains("SCHWUR DES KÄRNAN") -> RideSpecs("Reiche des Nordens", 130, 130, 205)
            upper.contains("KÄRNAPULTEN") || upper.contains("KARNAPULTEN") -> RideSpecs("Reiche des Nordens", 125, 125, 195)
            upper.contains("SCHLANGE VON MIDGARD") || upper.contains("MIDGARD") -> RideSpecs("Reiche des Nordens", 100, 120)
            upper.contains("EINAR") || upper.contains("FJORD") -> RideSpecs("Reiche des Nordens", 0, 110, isWater = true)
            upper.contains("ELIN") || upper.contains("TRAVELS THROUGH THE SKY") || upper.contains("LUFTREISE") -> RideSpecs("Reiche des Nordens", 90, 105)

            // --- 3. Bezauberndes Britannien ---
            upper.contains("HIGHLANDER") -> RideSpecs("Bezauberndes Britannien", 140, 140, 200)
            upper.contains("NESSIE") -> RideSpecs("Bezauberndes Britannien", 120, 140)
            upper.contains("ROYAL SCOTSMAN") || upper.contains("RASENDER ROLAND") || upper.contains("CORNWALL") -> RideSpecs("Bezauberndes Britannien", 100, 120)
            upper.contains("SOMERSET") -> RideSpecs("Bezauberndes Britannien", 0, 110)

            // --- 4. Die Reiche des Ostens ---
            upper.contains("NOVGOROD") || upper.contains("FLUCH VON NOVGOROD") || upper.contains("ESCAPE OF NOVGOROD") -> RideSpecs("Die Reiche des Ostens", 125, 125, 195)
            upper.contains("KLEINE ZAR") || upper.contains("LITTLE TSAR") -> RideSpecs("Die Reiche des Ostens", 95, 105, 135)
            upper.contains("ARTISTA") -> RideSpecs("Die Reiche des Ostens", 0, 0)

            // --- 5. Wikingerland ---
            upper.contains("STÖRTEBEKERS KAPERFAHRT") || upper.contains("STÖRTEBEKER") || upper.contains("STORTEBEKER") -> RideSpecs("Wikingerland", 110, 130, isWater = true)
            upper.contains("WIKINGER-BOOTSFAHRT") || upper.contains("VIKING BOAT") || upper.contains("WIKINGER") -> RideSpecs("Wikingerland", 0, 110, isWater = true)
            upper.contains("STORMY DRAGON") || upper.contains("DRACHENBOOTE") -> RideSpecs("Wikingerland", 100, 120, isWater = true)

            // --- 6. Fiesta del Mar ---
            upper.contains("CRAZY MINE") -> RideSpecs("Fiesta del Mar", 110, 120, 195)
            upper.contains("FLIEGENDER HAI") || upper.contains("FLYING SHARK") || upper.contains("HAI") -> RideSpecs("Fiesta del Mar", 140, 140, 195)
            upper.contains("BUMPER BOATS") || upper.contains("BARCOS DE CHOQUE") || upper.contains("BARCOS DEL MAR") -> RideSpecs("Fiesta del Mar", 100, 120, isWater = true)
            upper.contains("POW WOW") -> RideSpecs("Fiesta del Mar", 100, 120)
            upper.contains("SALOON") || upper.contains("NEW CHANCE") -> RideSpecs("Fiesta del Mar", 0, 0)

            // --- 7. Der Holsteinturm & Blumenmeer ---
            upper.contains("HOLSTEIN-TURM") || upper.contains("HOLSTEINTURM") || upper.contains("HOLSTEIN") -> RideSpecs("Der Holsteinturm & Blumenmeer", 0, 110)
            upper.contains("BLUMENMEER") || upper.contains("FLOWER MAGIC") -> RideSpecs("Der Holsteinturm & Blumenmeer", 90, 110, isWater = true)

            // --- 8. Abenteuerland ---
            upper.contains("SUPER-SPLASH") || upper.contains("SUPER SPLASH") -> RideSpecs("Abenteuerland", 110, 130, isWater = true)
            upper.contains("LIVINGSTONE") || upper.contains("SAFARI-FLUG") || upper.contains("SAFARI FLIGHT") -> RideSpecs("Abenteuerland", 90, 110)
            upper.contains("PONY POST") || upper.contains("PONY EXPRESS") -> RideSpecs("Abenteuerland", 90, 110, 140)
            upper.contains("SAFARI JEEPS") || upper.contains("DSCHUNGEL-JEEP") || upper.contains("SAFARI-JEEP") || upper.contains("SAFARI") -> RideSpecs("Abenteuerland", 90, 110)
            upper.contains("INDIAN RIVER") -> RideSpecs("Abenteuerland", 90, 110, isWater = true)
            upper.contains("BÄREN-CAMP") || upper.contains("BAREN-CAMP") || upper.contains("BEAR CAMP") || upper.contains("BEAR CAVE") || upper.contains("PLAYGROUND") -> RideSpecs("Abenteuerland", 0, 0)

            // --- 9. Peterhof von Novgorod & Awilda's Welt ---
            upper.contains("AWILDA") && (upper.contains("ABENTEUER") || upper.contains("ADVENTURE")) -> RideSpecs("Peterhof von Novgorod & Awilda's Welt", 90, 105, 140, isWater = true)
            upper.contains("AWILDA") && (upper.contains("AUSGUCK") || upper.contains("LOOKOUT")) -> RideSpecs("Peterhof von Novgorod & Awilda's Welt", 90, 105)
            upper.contains("KIDDIE-CAMP") || upper.contains("MINI-AUTOS") || upper.contains("PETERHOF TOWER") || upper.contains("BEACH TRUCKS") -> RideSpecs("Peterhof von Novgorod & Awilda's Welt", 90, 105, 135)
            upper.contains("ANIMAL BABIES") || upper.contains("TIERKINDER") -> RideSpecs("Peterhof von Novgorod & Awilda's Welt", 0, 105)

            // --- 10. Wasserspaß & Piratenland ---
            upper.contains("WILDWASSERFAHRT") || upper.contains("WILD WATER") || upper.contains("GREAT PIKE") -> RideSpecs("Wasserspaß & Piratenland", 100, 120, isWater = true)
            upper.contains("KOGGENFAHRT") || upper.contains("COG SHIP") -> RideSpecs("Wasserspaß & Piratenland", 100, 120, isWater = true)
            upper.contains("ODYSSEUS") -> RideSpecs("Wasserspaß & Piratenland", 0, 110, isWater = true)
            upper.contains("PIRATENSPEKTAKEL") || upper.contains("PIRATE") -> RideSpecs("Wasserspaß & Piratenland", 0, 0)
            upper.contains("BARRACUDA") -> RideSpecs("Wasserspaß & Piratenland", 100, 120, isWater = true)
            upper.contains("FLYING ORCAS") || upper.contains("ORCAS") -> RideSpecs("Wasserspaß & Piratenland", 90, 110)
            upper.contains("SWING BOAT") || upper.contains("SCHIFFSCHAUKEL") -> RideSpecs("Wasserspaß & Piratenland", 90, 110)

            // --- 11. Hansa-Garten & Jahrmarkt ---
            upper.contains("WELLENREITER") || upper.contains("WAVE RIDER") -> RideSpecs("Hansa-Garten & Jahrmarkt", 110, 130)
            upper.contains("MINI-CARROUSEL") || upper.contains("CARROUSEL BALTIQUE") || upper.contains("HANSA CAROUSEL") -> RideSpecs("Hansa-Garten & Jahrmarkt", 0, 100)
            upper.contains("LUFTIKUS") -> RideSpecs("Hansa-Garten & Jahrmarkt", 90, 105)
            upper.contains("SPACE SCOOTER") -> RideSpecs("Hansa-Garten & Jahrmarkt", 100, 120)
            upper.contains("HANSA-PARK EXPRESS") || upper.contains("EXPRESS") -> RideSpecs("Hanse in Europa", 0, 110)

            else -> null
        }
    }

    fun getRideSpecs(park: ThemePark, rideName: String): RideSpecs? {
        return getSpecs(park, rideName)
    }

    fun getZoneForRide(park: ThemePark, rideName: String): String {
        return getSpecs(park, rideName)?.zone ?: park.displayName
    }

    fun isWaterRide(rideName: String, park: ThemePark): Boolean {
        return getSpecs(park, rideName)?.isWater ?: false
    }

    fun getMinimumHeight(park: ThemePark, rideName: String): Int {
        return getSpecs(park, rideName)?.minAcc ?: 0
    }

    fun getMinSoloHeight(park: ThemePark, rideName: String): Int {
        return getSpecs(park, rideName)?.minSolo ?: 0
    }

    fun getMaxHeight(park: ThemePark, rideName: String): Int? {
        return getSpecs(park, rideName)?.max
    }

    fun getFilteredRows(
        park: ThemePark,
        rides: List<Ride>,
        filter: String,
        lang: AppLanguage,
        isHsn: Boolean = false,
        userLocation: GeoPoint? = null,
        mapAttractions: List<MapPOI> = emptyList(),
        distUnit: String = "KM"
    ): List<RideRowItem> {
        val result = mutableListOf<RideRowItem>()
        if (rides.isEmpty()) return result

        if (filter == "distancia" && userLocation != null) {
            val attractionsWithDist = mapAttractions
                .filter { it.type == POIType.ATTRACTION || it.type == POIType.TERROR_PASSAGE }
                .map { poi ->
                    val dist = userLocation.distanceToAsDouble(GeoPoint(poi.latitude, poi.longitude))
                    
                    val distStr = if (distUnit == "MI") {
                        val miles = dist / 1609.34
                        "${String.format(Locale.US, "%.1f", miles)} mi"
                    } else {
                        if (dist < 1000) "${dist.roundToInt()} m"
                        else "${String.format(Locale.US, "%.1f", dist / 1000.0)} km"
                    }
                    
                    // Reconstruir el objeto Ride usando los datos ya normalizados de MapPOI
                    val reconstructedRide = Ride(
                        id = poi.id.hashCode(),
                        name = poi.name,
                        isOpen = poi.status == RideStatus.OPERATING || poi.status == RideStatus.FULL,
                        waitTime = poi.waitTime,
                        isHighWait = poi.waitTime >= 46,
                        status = poi.status
                    )
                    
                    RideRowItem.RideRow(reconstructedRide, distanceText = distStr) to dist
                }
                .sortedBy { it.second }
            
            if (attractionsWithDist.isNotEmpty()) {
                result.add(RideRowItem.HeaderRow(TranslationProvider.translate("FILTER_DISTANCIA", lang)))
                attractionsWithDist.forEach { result.add(it.first) }
            }
            return result
        }

        if (isHsn && park == ThemePark.WARNER) {
            when (filter) {
                "tiempos" -> {
                    val mechanical = rides.filter { r ->
                        val up = r.name.uppercase()
                        !up.startsWith("[") && (
                            up.contains("GOTHAM CITY ESCAPE") || 
                            up.contains("ENIGMA") || 
                            up.contains("SUPERMAN") || 
                            up.contains("ARKHAM") ||
                            up.contains("HOTEL") ||
                            up.contains("LEX LUTHOR") ||
                            up.contains("COASTER") ||
                            up.contains("JOKER") ||
                            up.contains("CHOQUE")
                        )
                    }.sortedWith(compareBy<Ride> { if (it.isOpen) 0 else 1 }.thenByDescending { it.waitTime })

                    val passages = rides.filter { r ->
                        !mechanical.any { m -> m.id == r.id }
                    }.sortedWith(compareBy<Ride> { if (it.isOpen) 0 else 1 }.thenByDescending { it.waitTime })

                    if (mechanical.isNotEmpty()) {
                        result.add(RideRowItem.HeaderRow(TranslationProvider.translate("HSN_HEADER_ATTRACTIONS", lang)))
                        mechanical.forEach { result.add(RideRowItem.RideRow(it)) }
                    }
                    if (passages.isNotEmpty()) {
                        result.add(RideRowItem.HeaderRow(TranslationProvider.translate("HSN_HEADER_PASSAGES", lang)))
                        passages.forEach { result.add(RideRowItem.RideRow(it)) }
                    }
                }
                "zonas" -> {
                    val zones = rides.groupBy { getZoneForRide(park, it.name) }
                    for ([zoneName, zoneRides] in zones.entries.sortedBy { it.key }) {
                        result.add(RideRowItem.HeaderRow(zoneName))
                        zoneRides.asSequence()
                            .sortedWith(compareBy<Ride> { if (it.isOpen) 0 else 1 }.thenByDescending { it.waitTime })
                            .forEach { result.add(RideRowItem.RideRow(it)) }
                    }
                }
                "hsn_atracciones" -> {
                    val mechanical = rides.filter { r ->
                        val up = r.name.uppercase()
                        !up.startsWith("[") && (
                            up.contains("GOTHAM CITY ESCAPE") || 
                            up.contains("ENIGMA") || 
                            up.contains("SUPERMAN") || 
                            up.contains("ARKHAM") ||
                            up.contains("HOTEL") ||
                            up.contains("LEX LUTHOR") ||
                            up.contains("COASTER") ||
                            up.contains("JOKER") ||
                            up.contains("CHOQUE")
                        )
                    }.sortedWith(compareBy<Ride> { if (it.isOpen) 0 else 1 }.thenByDescending { it.waitTime })
                    
                    if (mechanical.isNotEmpty()) {
                        result.add(RideRowItem.HeaderRow(TranslationProvider.translate("HSN_HEADER_ATTRACTIONS", lang)))
                        mechanical.forEach { result.add(RideRowItem.RideRow(it)) }
                    }
                }
                "hsn_pasajes" -> {
                    val passages = rides.filter { r ->
                        val up = r.name.uppercase()
                        up.startsWith("[") || !(
                            up.contains("GOTHAM CITY ESCAPE") || 
                            up.contains("ENIGMA") || 
                            up.contains("SUPERMAN") || 
                            up.contains("ARKHAM") ||
                            up.contains("HOTEL") ||
                            up.contains("LEX LUTHOR") ||
                            up.contains("COASTER") ||
                            up.contains("JOKER") ||
                            up.contains("CHOQUE")
                        )
                    }.sortedWith(compareBy<Ride> { if (it.isOpen) 0 else 1 }.thenByDescending { it.waitTime })
                    
                    if (passages.isNotEmpty()) {
                        result.add(RideRowItem.HeaderRow(TranslationProvider.translate("HSN_HEADER_PASSAGES", lang)))
                        passages.forEach { result.add(RideRowItem.RideRow(it)) }
                    }
                }
                else -> {
                    // Por defecto en HSN usamos la misma lógica que tiempos si no se especifica
                    rides.sortedWith(compareBy<Ride> { if (it.isOpen) 0 else 1 }.thenByDescending { it.waitTime })
                        .forEach { result.add(RideRowItem.RideRow(it)) }
                }
            }
            return result
        }

        when (filter) {
            "tiempos" -> {
                rides.asSequence()
                    .sortedWith(compareBy<Ride> { if (it.isOpen) 0 else 1 }.thenByDescending { it.waitTime })
                    .forEach { result.add(RideRowItem.RideRow(it)) }
            }
            "zonas" -> {
                val zones = rides.groupBy { getZoneForRide(park, it.name) }
                for ([zoneName, zoneRides] in zones.entries.sortedBy { it.key }) {
                    result.add(RideRowItem.HeaderRow(zoneName))
                    zoneRides.asSequence()
                        .sortedWith(compareBy<Ride> { if (it.isOpen) 0 else 1 }.thenByDescending { it.waitTime })
                        .forEach { result.add(RideRowItem.RideRow(it)) }
                }
            }
            "acuaticas" -> {
                val waterRides = rides.filter { isWaterRide(it.name, park) }
                if (waterRides.isNotEmpty()) {
                    result.add(RideRowItem.HeaderRow(TranslationProvider.translate("FILTER_ACUATICAS", lang)))
                    waterRides.asSequence()
                        .sortedWith(compareBy<Ride> { if (it.isOpen) 0 else 1 }.thenByDescending { it.waitTime })
                        .forEach { result.add(RideRowItem.RideRow(it)) }
                }
            }
            "altura" -> {
                val brackets = rides.groupBy { r ->
                    val h = getMinimumHeight(park, r.name)
                    when {
                        h >= 140 -> 0
                        h >= 120 -> 1
                        h >= 100 -> 2
                        else -> 3
                    }
                }
                val labels = listOf("≥ 140 cm", "120 - 139 cm", "100 - 119 cm", "< 100 cm")
                for (i in 0..3) {
                    val list = brackets[i] ?: continue
                    result.add(RideRowItem.HeaderRow(labels[i]))
                    list.asSequence().sortedByDescending { it.waitTime }.forEach { r ->
                        val h = getMinimumHeight(park, r.name)
                        val solo = getMinSoloHeight(park, r.name)
                        val subtext = "Mín: ${h}cm | Solo: ${solo}cm"
                        result.add(RideRowItem.RideRow(r, subtext))
                    }
                }
            }
            "solo" -> {
                val brackets = rides.groupBy { r ->
                    val h = getMinSoloHeight(park, r.name)
                    when {
                        h >= 140 -> 0
                        h >= 120 -> 1
                        h >= 100 -> 2
                        else -> 3
                    }
                }
                val labels = listOf("Solo ≥ 140 cm", "Solo 120-139 cm", "Solo 100-119 cm", "Solo < 100 cm")
                for (i in 0..3) {
                    val list = brackets[i] ?: continue
                    result.add(RideRowItem.HeaderRow(labels[i]))
                    list.asSequence().sortedByDescending { it.waitTime }.forEach { r ->
                        val h = getMinSoloHeight(park, r.name)
                        result.add(RideRowItem.RideRow(r, "Solo: ${h}cm"))
                    }
                }
            }
            "maxima" -> {
                val hasMax = rides.filter { getMaxHeight(park, it.name) != null }
                    .sortedBy { getMaxHeight(park, it.name) }
                if (hasMax.isNotEmpty()) {
                    result.add(RideRowItem.HeaderRow(when(lang) { AppLanguage.ES -> "LÍMITES MÁXIMOS"; AppLanguage.PT -> "LIMITES MÁXIMOS"; AppLanguage.NL -> "MAXIMALE LIMITEN"; else -> "MAXIMUM LIMITS" }))
                    hasMax.forEach { r ->
                        val max = getMaxHeight(park, r.name)
                        result.add(RideRowItem.RideRow(r, "Máximo: ${max}cm"))
                    }
                }
            }
            else -> {
                val pinnedRides = rides.filter { park.getPinnedIndex(it.name) != -1 }.sortedBy { park.getPinnedIndex(it.name) }
                val restRides = rides.filter { park.getPinnedIndex(it.name) == -1 }
                if (pinnedRides.isNotEmpty()) {
                    result.add(RideRowItem.HeaderRow(TranslationProvider.translate("PINNED_RIDES_HEADER", lang)))
                    pinnedRides.forEach { result.add(RideRowItem.RideRow(it)) }
                }
                if (restRides.isNotEmpty()) {
                    result.add(RideRowItem.HeaderRow(TranslationProvider.translate("OTHER_RIDES_HEADER", lang)))
                    restRides.asSequence().sortedByDescending { it.waitTime }.forEach { result.add(RideRowItem.RideRow(it)) }
                }
            }
        }
        return result
    }

    private fun getBellewaerdeSpecs(upper: String): RideSpecs? {
        return when {
            // --- Mundo Amazonia ---
            upper.contains("AMAZONIA") -> RideSpecs("Mundo Amazonia", 105, 130, isWater = true)
            upper.contains("RIO DO CAFÉ") || upper.contains("RIO DO CAFE") -> RideSpecs("Mundo Amazonia", 90, 120, isWater = true)
            upper.contains("BRAZILIAN BUGGIES") -> RideSpecs("Mundo Amazonia", 90, 120)
            upper.contains("RIO DO CACAO") -> RideSpecs("Mundo Amazonia", 80, 90, 140, isWater = true)

            // --- Canada ---
            upper.contains("WAKALA") -> RideSpecs("Canada", 100, 120)
            upper.contains("SCREAMING EAGLE") -> RideSpecs("Canada", 140, 140, 195)
            upper.contains("NIAGARA") || upper.contains("RIVER SPLASH") -> RideSpecs("Canada", 90, 120, isWater = true)
            upper.contains("DAWSON DUEL") -> RideSpecs("Canada", 100, 120)
            upper.contains("SEESAW SWING") -> RideSpecs("Canada", 95, 120)
            upper.contains("TIMBER TRAIL") -> RideSpecs("Canada", 100, 140)
            upper.contains("PIRATENBOOT") || upper.contains("PIRATE SHIP") || upper.contains("PIRATE") -> RideSpecs("Canada", 130, 130)
            upper.contains("BIG CHUTE") -> RideSpecs("Canada", 90, 120, isWater = true)
            upper.contains("PETER PAN") -> RideSpecs("Canada", 90, 120)

            // --- Mexico ---
            upper.contains("BOOMERANG") -> RideSpecs("Mexico", 130, 130)
            upper.contains("HURACAN") -> RideSpecs("Mexico", 100, 120)
            upper.contains("EL VOLADOR") -> RideSpecs("Mexico", 120, 120, 195)
            upper.contains("EL TORO") -> RideSpecs("Mexico", 120, 120)
            upper.contains("4D-CINEMA") || upper.contains("4D CINEMA") || upper.contains("BIGFOOT") -> RideSpecs("Mexico", 90, 120)

            // --- India ---
            upper.contains("BENGAL RAPID RIVER") -> RideSpecs("India", 100, 140, isWater = true)
            upper.contains("BENGAL EXPRESS") -> RideSpecs("India", 0, 120)
            upper.contains("HAMPI PLAYGROUND") -> RideSpecs("India", 100, 100, 160)
            upper.contains("HAMPI") -> RideSpecs("India", 100, 120)
            upper.contains("PALENDORP") -> RideSpecs("India", 100, 100, 160)
            upper.contains("STUNT & DIVE") || upper.contains("AZURIA") -> RideSpecs("India", 0, 0)

            // --- KidsPark ---
            upper.contains("HOUDINI") -> RideSpecs("KidsPark", 105, 120)
            upper.contains("FLYING CARROUSEL") -> RideSpecs("KidsPark", 120, 120)
            upper.contains("KOFFIETASSEN") || upper.contains("COFFEE CUPS") -> RideSpecs("KidsPark", 90, 120)
            upper.contains("KIKKER") || upper.contains("FROG") -> RideSpecs("KidsPark", 90, 105)
            upper.contains("CARROUSEL") -> RideSpecs("KidsPark", 0, 105)
            upper.contains("DANSENDE BALLONNEN") || upper.contains("DANCING BALLOONS") -> RideSpecs("KidsPark", 80, 105)
            upper.contains("VLINDERS") || upper.contains("BUTTERFLIES") -> RideSpecs("KidsPark", 80, 105)
            upper.contains("GEKKE KOETS") || upper.contains("CRAZY CARRIAGE") -> RideSpecs("KidsPark", 80, 105)
            upper.contains("PSSSHT STATION") -> RideSpecs("KidsPark", 80, 105)
            upper.contains("TUFF-TUFF") || upper.contains("TUFF TUFF") -> RideSpecs("KidsPark", 0, 105)
            upper.contains("MINIRAD") || upper.contains("MINI WHEEL") -> RideSpecs("KidsPark", 0, 105)
            upper.contains("EXPRESSTREIN") || upper.contains("EXPRESS TRAIN") -> RideSpecs("KidsPark", 0, 105)

            // --- Jungle ---
            upper.contains("JUNGLE MISSION") -> RideSpecs("Jungle", 0, 120, isWater = true)
            upper.contains("JUNGLE") || upper.contains("FAUNA") -> RideSpecs("Jungle", 0, 0)

            // --- Savanne ---
            upper.contains("SAVANNE") || upper.contains("SABANA") || upper.contains("LEMURES") || upper.contains("LÉMURES") -> RideSpecs("Savanne", 0, 0)

            else -> null
        }
    }

    private fun getLisebergSpecs(upper: String): RideSpecs? {
        return when {
            // --- Lisebergberget ---
            upper.contains("HELIX") -> RideSpecs("Lisebergberget", 130, 130)
            upper.contains("ATMOSFEAR") -> RideSpecs("Lisebergberget", 140, 140)
            upper.contains("VALKYRIA") -> RideSpecs("Lisebergberget", 132, 132)
            upper.contains("LOKE") -> RideSpecs("Lisebergberget", 130, 130, max = 206)
            upper.contains("LISEBERGBANAN") -> RideSpecs("Lisebergberget", 110, 130)
            upper.contains("UPPSWINGET") -> RideSpecs("Lisebergberget", 140, 140)
            upper.contains("AEROSPIN") -> RideSpecs("Lisebergberget", 130, 130)
            upper.contains("SEVEN") -> RideSpecs("Lisebergberget", 0, 140)
            upper.contains("SKOGEN") -> RideSpecs("Lisebergberget", 0, 140)

            // --- Luna Park ---
            upper.contains("LUNA") -> RideSpecs("Luna Park", 95, 120)
            upper.contains("TURBO") -> RideSpecs("Luna Park", 90, 130)
            upper.contains("TEMPUS") -> RideSpecs("Luna Park", 105, 120)
            upper.contains("KRAFTVERKET") -> RideSpecs("Luna Park", 120, 130)

            // --- Kaninlandet ---
            upper.contains("UNDERLANDET") -> RideSpecs("Kaninlandet", 90, 130)
            upper.contains("RABALDER") -> RideSpecs("Kaninlandet", 90, 110)
            upper.contains("STAMPBANAN") -> RideSpecs("Kaninlandet", 90, 110)
            upper.contains("MOROTSRESAN") -> RideSpecs("Kaninlandet", 0, 130, isWater = true)
            upper.contains("KANINLANDSBANAN") -> RideSpecs("Kaninlandet", 90, 130)
            upper.contains("HISSNINGEN") -> RideSpecs("Kaninlandet", 90, 110)
            upper.contains("HÖGSPÄNNINGEN") || upper.contains("HOGSPANNINGEN") -> RideSpecs("Kaninlandet", 90, 130)
            upper.contains("CYKLONEN") -> RideSpecs("Kaninlandet", 90, 110)
            upper.contains("FISKETUREN") -> RideSpecs("Kaninlandet", 90, 110)
            upper.contains("KAFFEKOPPEN") -> RideSpecs("Kaninlandet", 90, 110)
            upper.contains("LILLA LOTS") -> RideSpecs("Kaninlandet", 90, 110)
            upper.contains("SKEPP") -> RideSpecs("Kaninlandet", 90, 110, isWater = true)
            upper.contains("FLYGIS") -> RideSpecs("Kaninlandet", 0, 90)
            upper.contains("HOPPALÅNG") || upper.contains("HOPPALANG") -> RideSpecs("Kaninlandet", 0, 90)
            upper.contains("BARNENS PARADIS") -> RideSpecs("Kaninlandet", 0, 0)
            upper.contains("BUSHÅLLPLATSEN") || upper.contains("BUSHALLPLATSEN") || upper.contains("TUTA") -> RideSpecs("Kaninlandet", 0, 90)

            // --- Trädgårdsföreningen & Hamnområdet ---
            upper.contains("BALDER") -> RideSpecs("Trädgårdsföreningen & Hamnområdet", 130, 130)
            upper.contains("MECHANICA") -> RideSpecs("Trädgårdsföreningen & Hamnområdet", 140, 140, max = 195)
            upper.contains("JUKEBOX") -> RideSpecs("Trädgårdsföreningen & Hamnområdet", 110, 110)
            upper.contains("SLÄNGGUNGAN") || upper.contains("SLANGGUNGAN") -> RideSpecs("Trädgårdsföreningen & Hamnområdet", 120, 120)
            upper.contains("BLOMSTERKARUSELLEN") -> RideSpecs("Trädgårdsföreningen & Hamnområdet", 0, 110)
            upper.contains("FARFARS BIL") -> RideSpecs("Trädgårdsföreningen & Hamnområdet", 0, 110)
            upper.contains("GASTEN") || upper.contains("SPÖKHOTELLET") || upper.contains("SPOKHOTELLET") -> RideSpecs("Trädgårdsföreningen & Hamnområdet", 0, 140)
            upper.contains("VINDEN") -> RideSpecs("Trädgårdsföreningen & Hamnområdet", 0, 140)
            upper.contains("ZOMBIE") -> RideSpecs("Trädgårdsföreningen & Hamnområdet", 0, 140)
            upper.contains("RADIOBILARNA") -> RideSpecs("Trädgårdsföreningen & Hamnområdet", 120, 140)

            // --- Vatten & Centrum ---
            upper.contains("FLUMERIDE") -> RideSpecs("Vatten & Centrum", 100, 130, isWater = true)
            upper.contains("KÅLLERADO") || upper.contains("KALLERADO") -> RideSpecs("Vatten & Centrum", 110, 130, isWater = true)
            upper.contains("HANGHAI") -> RideSpecs("Vatten & Centrum", 130, 130)
            upper.contains("LISEBERGSHJULET") -> RideSpecs("Vatten & Centrum", 0, 130)
            upper.contains("STORMVÅG") || upper.contains("STORMVAG") -> RideSpecs("Vatten & Centrum", 95, 120)

            else -> null
        }
    }

    private fun getCanadaWonderlandSpecs(upper: String): RideSpecs? {
        return when {
            // --- Wonder Mountain & Alpenfest ---
            upper.contains("ALPENFURY") -> RideSpecs("Wonder Mountain & Alpenfest", 137, 137, max = 205)
            upper.contains("VORTEX") -> RideSpecs("Wonder Mountain & Alpenfest", 122, 122)
            upper.contains("THUNDER RUN") -> RideSpecs("Wonder Mountain & Alpenfest", 102, 122)
            upper.contains("GUARDIAN") || upper.contains("WONDER MOUNTAIN") -> RideSpecs("Wonder Mountain & Alpenfest", 107, 122)

            // --- Medieval Faire ---
            upper.contains("LEVIATHAN") -> RideSpecs("Medieval Faire", 137, 137)
            upper.contains("WILDE BEAST") -> RideSpecs("Medieval Faire", 122, 122)
            upper.contains("THE BAT") || upper.contains("BAT") -> RideSpecs("Medieval Faire", 122, 122)
            upper.contains("DRAGON FYRE") -> RideSpecs("Medieval Faire", 122, 122)
            upper.contains("DROP TOWER") -> RideSpecs("Medieval Faire", 137, 137)
            upper.contains("PSYCLONE") -> RideSpecs("Medieval Faire", 137, 137)
            upper.contains("RIPTIDE") -> RideSpecs("Medieval Faire", 137, 137, isWater = true)
            upper.contains("NIGHT MARES") -> RideSpecs("Medieval Faire", 137, 137)
            upper.contains("KRACHENWAGEN") -> RideSpecs("Medieval Faire", 122, 137)
            upper.contains("SPINOVATOR") -> RideSpecs("Medieval Faire", 112, 122)
            upper.contains("VIKING'S RAGE") || upper.contains("VIKING") -> RideSpecs("Medieval Faire", 102, 122)

            // --- Frontier Canada ---
            upper.contains("YUKON STRIKER") || upper.contains("YUKON") -> RideSpecs("Frontier Canada", 137, 137, max = 195)
            upper.contains("TUNDRA TWISTER") || upper.contains("TUNDRA") -> RideSpecs("Frontier Canada", 122, 122)
            upper.contains("LUMBERJACK") -> RideSpecs("Frontier Canada", 122, 122)
            upper.contains("SOARING TIMBERS") -> RideSpecs("Frontier Canada", 122, 122)
            upper.contains("SKYHAWK") -> RideSpecs("Frontier Canada", 122, 122)
            upper.contains("WHITE WATER CANYON") -> RideSpecs("Frontier Canada", 102, 117, isWater = true)
            upper.contains("TIMBERWOLF FALLS") -> RideSpecs("Frontier Canada", 102, 122, isWater = true)
            upper.contains("THE CRYPT") || upper.contains("CRYPT") -> RideSpecs("Frontier Canada", 137, 137)
            upper.contains("SWING OF THE CENTURY") -> RideSpecs("Frontier Canada", 102, 122)
            upper.contains("FLYING CANOES") -> RideSpecs("Frontier Canada", 91, 112)

            // --- Action Zone ---
            upper.contains("BEHEMOTH") -> RideSpecs("Action Zone", 137, 137, max = 203)
            upper.contains("BACKLOT STUNT COASTER") || upper.contains("BACKLOT") -> RideSpecs("Action Zone", 122, 122)
            upper.contains("FLIGHT DECK") -> RideSpecs("Action Zone", 132, 132, max = 198)
            upper.contains("TIME WARP") -> RideSpecs("Action Zone", 137, 137)
            upper.contains("MIGHTY CANADIAN MINEBUSTER") || upper.contains("MINEBUSTER") -> RideSpecs("Action Zone", 122, 122)
            upper.contains("WINDSEEKER") -> RideSpecs("Action Zone", 132, 132)
            upper.contains("SLEDGE HAMMER") -> RideSpecs("Action Zone", 137, 137)
            upper.contains("FLYING EAGLES") -> RideSpecs("Action Zone", 91, 112)
            upper.contains("SLINGSHOT") -> RideSpecs("Action Zone", 122, 122)
            upper.contains("SPEED CITY") || upper.contains("RACEWAY") -> RideSpecs("Action Zone", 132, 147)

            // --- International Festival & International Street ---
            upper.contains("THE FLY") -> RideSpecs("International Festival & International Street", 112, 137)
            upper.contains("SHOCKWAVE") -> RideSpecs("International Festival & International Street", 137, 137)
            upper.contains("KLOCKWERKS") -> RideSpecs("International Festival & International Street", 91, 122)
            upper.contains("ANTIQUE CARROUSEL") -> RideSpecs("International Festival & International Street", 0, 117)

            // --- Planet Snoopy ---
            upper.contains("SNOOPY'S RACING RAILWAY") || upper.contains("SNOOPY’S RACING") || upper.contains("RACING RAILWAY") -> RideSpecs("Planet Snoopy", 91, 107)
            upper.contains("GHOSTER COASTER") -> RideSpecs("Planet Snoopy", 102, 117)
            upper.contains("BOO BLASTERS") -> RideSpecs("Planet Snoopy", 0, 107)
            upper.contains("CHARACTER CARROUSEL") -> RideSpecs("Planet Snoopy", 0, 107)
            upper.contains("JOE COOL") -> RideSpecs("Planet Snoopy", 91, 107, max = 137)
            upper.contains("BEAGLE BRIGADE") -> RideSpecs("Planet Snoopy", 91, 107)
            upper.contains("CHARLIE BROWN") -> RideSpecs("Planet Snoopy", 91, 107)
            upper.contains("LUCY'S TUGBOAT") || upper.contains("TUGBOAT") -> RideSpecs("Planet Snoopy", 91, 107)
            upper.contains("PUMPKIN PATCH") -> RideSpecs("Planet Snoopy", 91, 107)
            upper.contains("SPACE RACE") -> RideSpecs("Planet Snoopy", 91, 91, max = 152)
            upper.contains("RED BARON") -> RideSpecs("Planet Snoopy", 91, 91, max = 152)
            upper.contains("PEANUTS") && upper.contains("500") -> RideSpecs("Planet Snoopy", 91, 91, max = 137)
            upper.contains("SALLY'S LOVE") || upper.contains("LOVE BUGGIES") -> RideSpecs("Planet Snoopy", 91, 91, max = 137)
            upper.contains("SWAN LAKE") -> RideSpecs("Planet Snoopy", 0, 107, isWater = true)
            upper.contains("SNOOPY'S REVOLUTION") || upper.contains("SNOOPY’S REVOLUTION") || upper.contains("REVOLUTION") -> RideSpecs("Planet Snoopy", 91, 107)
            upper.contains("WOODSTOCK") -> RideSpecs("Planet Snoopy", 91, 107)

            // --- KidZville ---
            upper.contains("SILVER STREAK") -> RideSpecs("KidZville", 112, 137)
            upper.contains("TAXI JAM") -> RideSpecs("KidZville", 91, 107, max = 152)
            upper.contains("KIDZVILLE STATION") -> RideSpecs("KidZville", 0, 107)
            upper.contains("FLYING SCHOOLBUS") || upper.contains("SCHOOLBUS") -> RideSpecs("KidZville", 91, 107)
            upper.contains("BLAST OFF") -> RideSpecs("KidZville", 91, 107, max = 152)
            upper.contains("FREQUENT FLYERS") -> RideSpecs("KidZville", 91, 107, max = 137)
            upper.contains("JOKERS HAZARD") -> RideSpecs("KidZville", 91, 107, max = 152)
            upper.contains("JOKEY'S JALOPIES") || upper.contains("JOKEYS") -> RideSpecs("KidZville", 0, 107)
            upper.contains("SWING TIME") -> RideSpecs("KidZville", 91, 107, max = 137)
            upper.contains("TREETOP ADVENTURE") -> RideSpecs("KidZville", 0, 107)
            upper.contains("JUMPIN' JET") || upper.contains("JUMPIN JET") -> RideSpecs("KidZville", 91, 107)
            upper.contains("SUGAR SHACK") -> RideSpecs("KidZville", 91, 107)
            upper.contains("TREE ESCAPE") || upper.contains("TREEHOUSE") || upper.contains("MAPLE PARK") -> RideSpecs("KidZville", 0, 107)

            // --- Splash Works ---
            upper.contains("BARRACUDA BLASTER") -> RideSpecs("Splash Works", 122, 122, isWater = true)
            upper.contains("BLACK HOLE") -> RideSpecs("Splash Works", 122, 122, isWater = true)
            upper.contains("LAKESIDE LAGOON POOL") -> RideSpecs("Splash Works", 0, 107, isWater = true)
            upper.contains("LAKESIDE LAGOON SLIDES") -> RideSpecs("Splash Works", 0, 107, max = 137, isWater = true)
            upper.contains("LAZY RIVER") -> RideSpecs("Splash Works", 0, 107, isWater = true)
            upper.contains("MOOSEHORN FALLS") -> RideSpecs("Splash Works", 107, 122, isWater = true)
            upper.contains("MOUNTAIN BAY CLIFFS") -> RideSpecs("Splash Works", 122, 122, isWater = true)
            upper.contains("MUSKOKA PLUNGE") -> RideSpecs("Splash Works", 122, 122, isWater = true)
            upper.contains("PUMPHOUSE") -> RideSpecs("Splash Works", 0, 107, isWater = true)
            upper.contains("SPLASH STATION") -> RideSpecs("Splash Works", 0, 107, isWater = true)
            upper.contains("SPRAYGROUND") -> RideSpecs("Splash Works", 0, 107, isWater = true)
            upper.contains("SUPER SOAKER") -> RideSpecs("Splash Works", 122, 122, isWater = true)
            upper.contains("THE DAREDEVILER") || upper.contains("DAREDEVILER") -> RideSpecs("Splash Works", 122, 122, isWater = true)
            upper.contains("THE PLUNGE") -> RideSpecs("Splash Works", 122, 122, isWater = true)
            upper.contains("TYPHOON") -> RideSpecs("Splash Works", 122, 122, isWater = true)
            upper.contains("WATERWAYS") -> RideSpecs("Splash Works", 107, 122, isWater = true)
            upper.contains("WHIRLWINDS") -> RideSpecs("Splash Works", 107, 122, isWater = true)
            upper.contains("WHITE WATER BAY") -> RideSpecs("Splash Works", 0, 122, isWater = true)

            // --- Halloween Haunt ---
            upper.contains("CARNEVIL") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("CORNSTALKERS") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("DARK RIDE") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("DEMONS OF THE DEEP") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("GATES OF TERROR") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("KINGDOM OF CARNAGE") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("NECROPOLIS") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("SPIRIT MANOR") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("STREETS OF THE UNDEAD") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("THE CONJURING") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("THE RUINS") -> RideSpecs("Halloween Haunt", 0, 137)
            upper.contains("TRICK-OR-TREAT") || upper.contains("TRICK OR TREAT") -> RideSpecs("Halloween Haunt", 0, 0)
            upper.contains("WICKED HOLLOW") -> RideSpecs("Halloween Haunt", 0, 137)

            else -> null
        }
    }
}

sealed class RideRowItem {
    data class HeaderRow(val title: String) : RideRowItem()
    data class RideRow(val ride: Ride, val displaySubtext: String? = null, val distanceText: String? = null) : RideRowItem()
}
