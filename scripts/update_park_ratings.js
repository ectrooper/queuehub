const admin = require('firebase-admin');

// 1. Configuración de Firebase usando la Service Account de GitHub Secrets
if (!process.env.FIREBASE_SERVICE_ACCOUNT) {
    console.error('ERROR: No se ha encontrado la variable FIREBASE_SERVICE_ACCOUNT');
    process.exit(1);
}

const serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT);

admin.initializeApp({
    credential: admin.credential.cert(serviceAccount)
});

const db = admin.firestore();

// API Key de Google Maps / Places
const GOOGLE_MAPS_API_KEY = process.env.GOOGLE_MAPS_API_KEY;
if (!GOOGLE_MAPS_API_KEY) {
    console.error('ERROR: No se ha encontrado la variable GOOGLE_MAPS_API_KEY');
    process.exit(1);
}

// Búsquedas optimizadas para cada parque
const PARKS_SEARCH_QUERIES = {
    'WARNER': 'Parque Warner Madrid',
    'PORT_AVENTURA': 'PortAventura World Tarragona',
    'PAM': 'Parque de Atracciones de Madrid',
    'FERRARI_LAND': 'Ferrari Land Salou',
    'EFTELING': 'Efteling Kaatsheuvel',
    'PHANTASIALAND': 'Phantasialand Brühl',
    'DISNEYLAND_PARIS': 'Disneyland Park Paris',
    'DISNEY_ADVENTURE_WORLD': 'Walt Disney Studios Park Paris',
    'EUROPA_PARK': 'Europa-Park Rust',
    'PARC_ASTERIX': 'Parc Astérix Plailly',
    'WALIBI_RA': 'Walibi Rhône-Alpes',
    'WALIBI_HOLLAND': 'Walibi Holland',
    'WALIBI_BELGIUM': 'Walibi Belgium Wavre',
    'GARDALAND': 'Gardaland Resort',
    'UNIVERSAL_HOLLYWOOD': 'Universal Studios Hollywood',
    'SILVER_DOLLAR_CITY': 'Silver Dollar City Branson',
    'DISNEYLAND_CALIFORNIA': 'Disneyland Park Anaheim',
    'DISNEY_CALIFORNIA_ADVENTURE': 'Disney California Adventure Park',
    'DMK': 'Magic Kingdom Park Orlando',
    'EPCOT': 'Epcot Orlando',
    'DHS': 'Disneys Hollywood Studios Orlando',
    'MOVIE_PARK_GER': 'Movie Park Germany',
    'ANIMAL_KINGDOM': 'Disneys Animal Kingdom Orlando',
    'UNIVERSAL_EPIC_UNIVERSE': 'Universal Epic Universe Orlando',
    'UNIVERSAL_STUDIOS_FLORIDA': 'Universal Studios Florida',
    'UNIVERSAL_ISLANDS_ADVENTURE': 'Universal Islands of Adventure Orlando',
    'SEAWORLD_ORLANDO': 'SeaWorld Orlando',
    'BUSCH_GARDENS_TAMPA': 'Busch Gardens Tampa Bay',
    'DOLLYWOOD': 'Dollywood Pigeon Forge',
    'PLOPSA_BELGIUM': 'Plopsaland De Panne',
    'PLOPSA_DE': 'Holiday Park Haßloch',
    'MIRABILANDIA': 'Mirabilandia Ravenna',
    'BOBBEJAANLAND': 'Bobbejaanland Kasterlee',
    'ALTON_TOWERS': 'Alton Towers Theme Park',
    'THORPE_PARK': 'Thorpe Park Chertsey',
    'CHESSINGTON': 'Chessington World of Adventures',
    'PAULTONS_PARK': 'Paultons Park Home of Peppa Pig',
    'BLACKPOOL': 'Blackpool Pleasure Beach',
    'TOVERLAND': 'Toverland Sevenum',
    'ENERGYLANDIA': 'Energylandia Zator',
    'HEIDE_PARK': 'Heide Park Resort',
    'HANSA_PARK': 'Hansa-Park Sierksdorf',
    'BELLEWAERDE': 'Bellewaerde Park',
    'LISEBERG': 'Liseberg Gothenburg',
    'CANADA_WONDERLAND': 'Canadas Wonderland Vaughan'
};

async function updateParkRatings() {
    console.log('--- Iniciando actualización de valoraciones de Google Maps ---');

    for (const [parkId, searchQuery] of Object.entries(PARKS_SEARCH_QUERIES)) {
        try {
            console.log(`Buscando valoraciones para ${parkId} (${searchQuery})...`);

            const url = `https://maps.googleapis.com/maps/api/place/textsearch/json?query=${encodeURIComponent(searchQuery)}&key=${GOOGLE_MAPS_API_KEY}`;
            const response = await fetch(url);

            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`);
            }

            const data = await response.json();

            if (data.status === 'OK' && data.results && data.results.length > 0) {
                const place = data.results[0];
                const rating = place.rating || null;
                const userRatingsTotal = place.user_ratings_total || null;

                console.log(`Resultado ${parkId}: ⭐ ${rating} (${userRatingsTotal} reseñas)`);

                // Guardar en Firestore colección 'park_ratings'
                await db.collection('park_ratings').doc(parkId).set({
                    parkId: parkId,
                    rating: rating,
                    userRatingsTotal: userRatingsTotal,
                    placeName: place.name || searchQuery,
                    lastUpdated: admin.firestore.FieldValue.serverTimestamp()
                });

                console.log(`✅ ${parkId} actualizado en Firestore.`);
            } else {
                console.warn(`⚠️ No se encontraron resultados en Google Places para ${parkId}: ${data.status}`);
            }

            // Pausa de 300ms entre llamadas
            await new Promise(resolve => setTimeout(resolve, 300));

        } catch (error) {
            console.error(`❌ Error actualizando valoraciones de ${parkId}:`, error.message);
        }
    }

    console.log('--- Proceso finalizado ---');
    process.exit(0);
}

updateParkRatings();
