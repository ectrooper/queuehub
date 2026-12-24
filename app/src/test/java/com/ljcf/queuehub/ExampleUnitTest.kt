package com.ljcf.queuehub

import com.ljcf.queuehub.data.Ride
import com.ljcf.queuehub.data.RideFilterHelper
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.simplifyRideName
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.TranslationProvider
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testPortugueseTranslations() {
        val pt = AppLanguage.PT
        assertEquals("TEMPOS DE ESPERA", TranslationProvider.translate("TIEMPOS_DE_ESPERA", pt))
        assertEquals("LEGENDA DE HORÁRIOS", TranslationProvider.translate("LEYENDA_HORARIOS", pt))
        assertEquals("Horários", TranslationProvider.translate("TAB_SCHEDULE", pt))
        assertEquals("Afluência", TranslationProvider.translate("TAB_CROWD", pt))
        assertEquals("ATRAÇÕES DESTACADAS", TranslationProvider.translate("PINNED_RIDES_HEADER", pt))
        assertEquals("OUTRAS ATRAÇÕES", TranslationProvider.translate("OTHER_RIDES_HEADER", pt))
        assertEquals("Fechar", TranslationProvider.translate("CERRAR", pt))
        assertEquals("Escrito por:", TranslationProvider.translate("ESCRITO_POR", pt))
        assertEquals("TOQUE PARA CARREGAR", TranslationProvider.translate("PULSE_PARA_CARGAR", pt))
        assertEquals("SEM DADOS DE ESPERA", TranslationProvider.translate("WIDGET_SIN_DATOS", pt))
        assertEquals("Recarregar tempos de espera", TranslationProvider.translate("WIDGET_RECARGAR", pt))
        assertEquals("Guia de Alertas", TranslationProvider.translate("NOTIF_GUIDE_TITLE", pt))
        assertEquals("Aceitar", TranslationProvider.translate("NOTIF_ACCEPT", pt))

        // Park info tab
        val warnerInfo = TranslationProvider.translateInfoTab("contact", ThemePark.WARNER, pt)
        assertEquals("Contacto Oficial", warnerInfo.title)
    }

    @Test
    fun testDutchTranslations() {
        val nl = AppLanguage.NL
        assertEquals("WACHTTIJDEN", TranslationProvider.translate("TIEMPOS_DE_ESPERA", nl))
        assertEquals("OPENINGSTIJDEN LEGENDA", TranslationProvider.translate("LEYENDA_HORARIOS", nl))
        assertEquals("Openingstijden", TranslationProvider.translate("TAB_SCHEDULE", nl))
        assertEquals("Drukte", TranslationProvider.translate("TAB_CROWD", nl))
        assertEquals("UITGELICHTE ATTRACTIES", TranslationProvider.translate("PINNED_RIDES_HEADER", nl))
        assertEquals("OVERIGE ATTRACTIES", TranslationProvider.translate("OTHER_RIDES_HEADER", nl))
        assertEquals("Sluiten", TranslationProvider.translate("CERRAR", nl))
        assertEquals("Geschreven door:", TranslationProvider.translate("ESCRITO_POR", nl))
        assertEquals("TIK OM TE LADEN", TranslationProvider.translate("PULSE_PARA_CARGAR", nl))
        assertEquals("GEEN WACHTGEGEVENS", TranslationProvider.translate("WIDGET_SIN_DATOS", nl))
        assertEquals("Wachttijden herladen", TranslationProvider.translate("WIDGET_RECARGAR", nl))
        assertEquals("Meldingengids", TranslationProvider.translate("NOTIF_GUIDE_TITLE", nl))
        assertEquals("Accepteren", TranslationProvider.translate("NOTIF_ACCEPT", nl))

        // Park info tab in Dutch
        val eftelingInfo = TranslationProvider.translateInfoTab("contact", ThemePark.EFTELING, nl)
        assertEquals("Officiëel Contact", eftelingInfo.title)
    }

    @Test
    fun testUniversalHollywoodFastAndFurious() {
        val park = ThemePark.UNIVERSAL_HOLLYWOOD
        assertEquals(0, park.getPinnedIndex("Fast & Furious: Hollywood Drift"))
        assertEquals(0, park.getPinnedIndex("Hollywood Drift"))
        assertEquals("🏎️", park.getEmojiForRide("Fast & Furious: Hollywood Drift"))
        assertEquals("Upper Lot - Fast & Furious", RideFilterHelper.getZoneForRide(park, "Fast & Furious: Hollywood Drift"))
        assertEquals(122, RideFilterHelper.getMinimumHeight(park, "Fast & Furious: Hollywood Drift"))
        assertEquals(122, RideFilterHelper.getMinSoloHeight(park, "Fast & Furious: Hollywood Drift"))
        assertEquals("Fast & Furious: Hollywood Drift", simplifyRideName("Fast & Furious: Hollywood Drift", park))
        assertEquals("Fast & Furious: Hollywood Drift", simplifyRideName("Hollywood Drift", park))
    }

    @Test
    fun testGetPinnedIndex() {
        assertEquals(0, ThemePark.WARNER.getPinnedIndex("Batman Gotham City Escape"))
        assertEquals(0, ThemePark.WARNER.getPinnedIndex("BATMAN GOTHAM CITY SCAPE"))
        assertEquals(1, ThemePark.WARNER.getPinnedIndex("Superman"))
        assertEquals(1, ThemePark.WARNER.getPinnedIndex("Superman Coaster"))
        assertEquals(2, ThemePark.WARNER.getPinnedIndex("Shadows of Arkham"))
        assertEquals(2, ThemePark.WARNER.getPinnedIndex("Arkham"))
        assertEquals(3, ThemePark.WARNER.getPinnedIndex("Coaster Express"))
        assertEquals(4, ThemePark.WARNER.getPinnedIndex("Stuntfall"))
        assertEquals(4, ThemePark.WARNER.getPinnedIndex("Stunt Fall"))
        assertEquals(5, ThemePark.WARNER.getPinnedIndex("Venganza de Enigma"))
        assertEquals(6, ThemePark.WARNER.getPinnedIndex("Correcaminos Bip Bip"))
        assertEquals(7, ThemePark.WARNER.getPinnedIndex("Tom & Jerry Picnic en el parque"))
        assertEquals(-1, ThemePark.WARNER.getPinnedIndex("Cine Tour"))
    }

    @Test
    fun testSimplifyRideName() {
        assertEquals("Batman Gotham City Scape", simplifyRideName("Batman Gotham City Escape"))
        assertEquals("Superman", simplifyRideName("SUPERMAN"))
        assertEquals("Shadows of Arkham", simplifyRideName("SHADOWS OF ARKHAM"))
        assertEquals("Stuntfall", simplifyRideName("STUNT FALL"))
        assertEquals("Venganza de Enigma", simplifyRideName("LA VENGANZA DEL ENIGMA"))
        assertEquals("Correcaminos Bip Bip", simplifyRideName("CORRECAMINOS"))
        assertEquals("Tom & Jerry Picnic en el parque", simplifyRideName("TOM & JERRY"))
        assertEquals("Coaster Express", simplifyRideName("COASTER EXPRESS"))
        assertEquals("Atraccion Random", simplifyRideName("Atraccion Random"))
        
        // Scooby & Tea Party Normalization
        assertEquals("Las Tazas de Scooby-Doo", simplifyRideName("Scooby-Doo's Tea Party Mistery"))
        assertEquals("Las Tazas de Scooby-Doo", simplifyRideName("Scooby-Doo's Tea Party Mystery"))
        assertEquals("Las Tazas de Scooby-Doo", simplifyRideName("Las Tazas de Scooby-Doo"))
        assertEquals("La Aventura de Scooby-Doo", simplifyRideName("La Aventura de Scooby-Doo"))
        assertEquals("La Aventura de Scooby-Doo", simplifyRideName("Scooby-Doo's Adventure"))
        assertEquals("Dobble Tea Party", simplifyRideName("Dobble Tea Party"))
        assertEquals("Dobble Tea Party", simplifyRideName("Storm in a Teacup"))
    }

    @Test
    fun testRideSpecsAndMatching() {
        val warnerScoobyZone = RideFilterHelper.getZoneForRide(ThemePark.WARNER, "Scooby-Doo's Tea Party Mistery")
        assertEquals("Cartoon Village", warnerScoobyZone)

        val thorpeTeaZone = RideFilterHelper.getZoneForRide(ThemePark.THORPE_PARK, "Dobble Tea Party")
        assertEquals("Amity", thorpeTeaZone)
    }

    @Test
    fun testParkIsolatedNormalization() {
        assertEquals("Las Tazas de Scooby-Doo", simplifyRideName("Scooby-Doo's Tea Party Mistery", ThemePark.WARNER))
        assertEquals("Dobble Tea Party", simplifyRideName("Dobble Tea Party", ThemePark.THORPE_PARK))
        assertEquals("Royal Tea Party", simplifyRideName("Royal Tea Party", ThemePark.SILVER_DOLLAR_CITY))
        assertEquals("Mad Tea Party", simplifyRideName("Mad Tea Party", ThemePark.DISNEYLAND_CALIFORNIA))
    }

    @Test
    fun testEmojiMapping() {
        assertEquals("🦇", ThemePark.WARNER.getEmojiForRide("BATMAN GOTHAM CITY ESCAPE"))
        assertEquals("🦇", ThemePark.WARNER.getEmojiForRide("Gotham"))
        assertEquals("🦸", ThemePark.WARNER.getEmojiForRide("Superman Coaster"))
        assertEquals("🎢", ThemePark.WARNER.getEmojiForRide("Coaster Express"))
        assertEquals("🎭", ThemePark.WARNER.getEmojiForRide("Stunt Fall"))
        assertEquals("💥", ThemePark.WARNER.getEmojiForRide("La Venganza de Enigma"))
        assertEquals("🧟", ThemePark.WARNER.getEmojiForRide("Shadows of Arkham"))
        assertEquals("🐦", ThemePark.WARNER.getEmojiForRide("Correcaminos Bip Bip"))
        assertEquals("🐱", ThemePark.WARNER.getEmojiForRide("Tom & Jerry"))
        assertEquals("🐶", ThemePark.WARNER.getEmojiForRide("Scooby-Doo"))
        assertEquals("❄️", ThemePark.WARNER.getEmojiForRide("Frozen Fountain"))
        assertEquals("🐻", ThemePark.WARNER.getEmojiForRide("Yogui Bubu"))
        assertEquals("🎢", ThemePark.WARNER.getEmojiForRide("Atraccion Generica"))
    }

    @Test
    fun testWarnerHalloweenPassages() {
        val park = ThemePark.WARNER
        
        // Emojis
        assertEquals("🏚️", park.getEmojiForRide("Expedientes Warren"))
        assertEquals("✝️", park.getEmojiForRide("La Monja"))
        assertEquals("🎈", park.getEmojiForRide("IT Experience"))
        assertEquals("🤡", park.getEmojiForRide("Crime Alley"))
        
        // Normalization
        assertEquals("IT Experience 🎃", simplifyRideName("IT Experience", park))
        assertEquals("Crime Alley 🎃", simplifyRideName("Crime Alley", park))
        assertEquals("La Monja 🎃", simplifyRideName("La Monja", park))
        assertEquals("Expedientes Warren", simplifyRideName("Expedientes Warren", park))
        assertEquals("ACME Factory: Truco o Trato 🎃", simplifyRideName("Pasaje Infantil ACME Truco o Trato", park))
        assertEquals("ACME Factory: Truco o Trato 🎃", simplifyRideName("ACME FACTORY: TRUCO O TRATO", park))
        assertEquals("Ghost Town Scare Zone 🎃", simplifyRideName("Ghost Town Scare Zone", park))
        assertEquals("Dionesium Escape 🎃", simplifyRideName("Dionesium Escape", park))
        
        // Zones
        assertEquals("DC Super Heroes World", RideFilterHelper.getZoneForRide(park, "Crime Alley"))
        assertEquals("DC Super Heroes World", RideFilterHelper.getZoneForRide(park, "Dionesium Escape"))
        assertEquals("Movie World Studios", RideFilterHelper.getZoneForRide(park, "IT Experience"))
        assertEquals("Movie World Studios", RideFilterHelper.getZoneForRide(park, "La Monja"))
        assertEquals("Old West Territory", RideFilterHelper.getZoneForRide(park, "Expedientes Warren"))
        assertEquals("Old West Territory", RideFilterHelper.getZoneForRide(park, "Ghost Town Scare Zone"))
        assertEquals("Cartoon Village", RideFilterHelper.getZoneForRide(park, "ACME Truco o Trato"))
    }

    @Test
    fun testParkFanApi() {
        val parks = ThemePark.entries
        val api = com.ljcf.queuehub.data.QueueTimesApi.instance
        
        for (park in parks) {
            try {
                val crowdLevel = kotlinx.coroutines.runBlocking {
                    api.getParkCrowdLevel(park)
                }
                println("--- PARK: ${park.name} -> Live Crowd Level: $crowdLevel")
            } catch (e: Exception) {
                println("--- PARK: ${park.name} -> FAILED: ${e.message}")
            }
        }
    }

    @Test
    fun testComprehensiveSortingLogic() {
        // Prepare list of mock rides to fully test sorting rules
        val rides = listOf(
            Ride(1, "Sillas Voladoras", isOpen = true, waitTime = 15),
            Ride(2, "Superman", isOpen = true, waitTime = 30), // Pinned (Index 1)
            Ride(3, "Cine Tour", isOpen = false, waitTime = 0), // Rest - Closed
            Ride(4, "Batman Gotham City Escape", isOpen = false, waitTime = 0), // Pinned (Index 0, should be on top even if closed)
            Ride(5, "Acme Juegos", isOpen = false, waitTime = 0), // Rest - Closed (A, should come first in alphabetical closed)
            Ride(6, "Coaster Express", isOpen = true, waitTime = 45), // Rest - Open (45 mins)
            Ride(7, "Yogui", isOpen = true, waitTime = 10), // Rest - Open (10 mins)
            Ride(8, "Stunt Fall", isOpen = true, waitTime = 5), // Pinned (Index 4)
            Ride(9, "Tom & Jerry", isOpen = false, waitTime = 0) // Pinned (Index 7)
        )

        // Simulate our ViewModel & Widget sorting logic
        val allUnique = rides.distinctBy { it.id }
        
        val pinnedRides = allUnique.filter { ThemePark.WARNER.getPinnedIndex(it.name) != -1 }
            .sortedBy { ThemePark.WARNER.getPinnedIndex(it.name) }
        
        val restRides = allUnique.filter { ThemePark.WARNER.getPinnedIndex(it.name) == -1 }
        val openRest = restRides.filter { it.isOpen }.sortedByDescending { it.waitTime }
        val closedRest = restRides.filter { !it.isOpen }.sortedBy { it.name }
        
        val orderedRides = pinnedRides + openRest + closedRest

        assertEquals(9, orderedRides.size)
        
        // Pinned
        assertEquals("Batman Gotham City Escape", orderedRides[0].name)
        assertEquals("Superman", orderedRides[1].name)
        assertEquals("Coaster Express", orderedRides[2].name)
        assertEquals("Stunt Fall", orderedRides[3].name)
        assertEquals("Tom & Jerry", orderedRides[4].name)
        
        // Open Rest (descending wait times)
        assertEquals("Sillas Voladoras", orderedRides[5].name)
        assertEquals(15, orderedRides[5].waitTime)
        assertEquals("Yogui", orderedRides[6].name)
        assertEquals(10, orderedRides[6].waitTime)
        
        // Closed Rest (alphabetical)
        assertEquals("Acme Juegos", orderedRides[7].name)
        assertEquals("Cine Tour", orderedRides[8].name)
    }
}


