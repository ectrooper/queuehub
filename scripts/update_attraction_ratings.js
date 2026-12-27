const admin = require('firebase-admin');

// =========================================================================
// Argumentos CLI:
//   --batch=all|eu_south|eu_central|eu_north_uk|us_ca   Lote a procesar (default: all — 46 parques, ~137 req)
//   --park=warner,portaventura                          Filtra uno o varios parques por park.id
//   --max-requests=160                                  Tope duro de llamadas a Places API (New) en esta ejecución
//   --dry-run                                           Simula sin escribir en Firestore (solo lee catálogo si hay credencial)
//   --verbose                                           Muestra cada POI y emparejamiento en detalle
// =========================================================================
const args = process.argv.slice(2);
const DRY_RUN = args.includes('--dry-run');
const VERBOSE = args.includes('--verbose');

const BATCH_FILTER = (() => {
    const arg = args.find(a => a.startsWith('--batch='));
    return arg ? arg.slice('--batch='.length).trim().toLowerCase() : null;
})();

const PARK_FILTERS = (() => {
    const arg = args.find(a => a.startsWith('--park='));
    if (!arg) return null;
    const list = arg
        .slice('--park='.length)
        .split(',')
        .map(s => s.trim().toLowerCase())
        .filter(Boolean);
    return list.length > 0 ? new Set(list) : null;
})();

const MAX_REQUESTS = (() => {
    const arg = args.find(a => a.startsWith('--max-requests='));
    const parsed = arg ? parseInt(arg.slice('--max-requests='.length).trim(), 10) : 160;
    if (!Number.isFinite(parsed) || parsed <= 0) return 160;
    return Math.min(parsed, 190); // Nunca superar el tope diario de 200 configurado en Cloud Console
})();

const GOOGLE_MAPS_API_KEY = (process.env.GOOGLE_MAPS_API_KEY || '').trim();
if (!GOOGLE_MAPS_API_KEY) {
    console.error('ERROR: No se ha encontrado la variable GOOGLE_MAPS_API_KEY');
    process.exit(1);
}

const PLACES_NEARBY_URL = 'https://places.googleapis.com/v1/places:searchNearby';
// FieldMask estrictamente Enterprise (rating + userRatingCount) + Pro básicos.
// NO incluir places.reviews ni "*" para evitar saltar al tier Enterprise + Atmosphere.
const PLACES_FIELD_MASK = [
    'places.id',
    'places.displayName',
    'places.rating',
    'places.userRatingCount',
    'places.location',
    'places.primaryType',
    'places.primaryTypeDisplayName',
    'places.types',
    'places.googleMapsUri'
].join(',');

// En Places API (New), muchas atracciones que NO son montañas rusas (torres de caída, rápidos,
// dark rides, etc.) están categorizadas en Maps como "Amusement park ride", que NO existe en
// la Tabla A de includedTypes. Por eso NO usamos includedTypes (que las descartaría antes de
// llegar al script) y en su lugar excluimos restaurantes, tiendas, hoteles y parkings.
const API_EXCLUDED_PRIMARY_TYPES = [
    'restaurant',
    'fast_food_restaurant',
    'cafe',
    'coffee_shop',
    'bar',
    'bakery',
    'ice_cream_shop',
    'pizza_restaurant',
    'hamburger_restaurant',
    'sandwich_shop',
    'store',
    'gift_shop',
    'clothing_store',
    'shopping_mall',
    'supermarket',
    'hotel',
    'resort_hotel',
    'motel',
    'lodging',
    'parking',
    'gas_station',
    'bus_station',
    'train_station',
    'transit_station',
    'atm',
    'bank',
    'hospital',
    'pharmacy',
    'school',
    'church',
    'performing_arts_theater',
    'movie_theater',
    'concert_hall'
];
const FALLBACK_EXCLUDED_PRIMARY_TYPES = [
    'restaurant',
    'fast_food_restaurant',
    'cafe',
    'bar',
    'store',
    'hotel',
    'lodging',
    'parking'
];

const REQUEST_GAP_MS = 350;
const MIN_USER_RATING_COUNT = 5;
const MIN_FALLBACK_RATING_COUNT = 10;

let db = null;
if (process.env.FIREBASE_SERVICE_ACCOUNT) {
    const serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT);
    admin.initializeApp({
        credential: admin.credential.cert(serviceAccount)
    });
    db = admin.firestore();
} else if (!DRY_RUN) {
    console.error('ERROR: No se ha encontrado la variable FIREBASE_SERVICE_ACCOUNT');
    process.exit(1);
} else {
    console.log('[DRY-RUN] Sin FIREBASE_SERVICE_ACCOUNT: se omitirá la lectura de catálogo y la escritura en Firestore.');
}

if (DRY_RUN) {
    console.log('[DRY-RUN] Modo simulación activado: NO se escribirá en Firestore.');
}

// =========================================================================
// Catálogo de los 46 parques de Queue Hub divididos en 4 lotes mensuales
//   tier 'S' = 1 petición (parque compacto)
//   tier 'M' = 3 peticiones (centro + 2 subcírculos)
//   tier 'L' = 4 peticiones (4 cuadrantes solapados para parques grandes)
// Total mensual estimado: 29 + 29 + 27 + 52 = 137 req/mes (límite gratuito: 1.000/mes)
// =========================================================================
const PARKS_CATALOG = [
    // --- Lote 1: eu_south (11 parques, 29 req) ---
    { id: 'warner', name: 'Parque Warner Madrid', batch: 'eu_south', lang: 'es', lat: 40.2288, lon: -3.5922, radiusM: 650, tier: 'M' },
    { id: 'portaventura', name: 'PortAventura Park', batch: 'eu_south', lang: 'es', lat: 41.0876, lon: 1.1572, radiusM: 650, tier: 'L' },
    { id: 'pam', name: 'Parque de Atracciones de Madrid', batch: 'eu_south', lang: 'es', lat: 40.4113, lon: -3.7518, radiusM: 450, tier: 'M' },
    { id: 'ferrariland', name: 'Ferrari Land', batch: 'eu_south', lang: 'es', lat: 41.0842, lon: 1.1513, radiusM: 280, tier: 'S' },
    { id: 'isla_magica', name: 'Isla Mágica', batch: 'eu_south', lang: 'es', lat: 37.4080, lon: -5.9995, radiusM: 420, tier: 'S' },
    { id: 'gardaland', name: 'Gardaland', batch: 'eu_south', lang: 'it', lat: 45.4550, lon: 10.7136, radiusM: 600, tier: 'M' },
    { id: 'mirabilandia', name: 'Mirabilandia', batch: 'eu_south', lang: 'it', lat: 44.337805, lon: 12.263399, radiusM: 600, tier: 'M' },
    { id: 'dlp', name: 'Disneyland Park Paris', batch: 'eu_south', lang: 'fr', lat: 48.8722, lon: 2.7758, radiusM: 520, tier: 'L' },
    { id: 'daw', name: 'Disney Adventure World', batch: 'eu_south', lang: 'fr', lat: 48.8673, lon: 2.7790, radiusM: 380, tier: 'M' },
    { id: 'parcasterix', name: 'Parc Astérix', batch: 'eu_south', lang: 'fr', lat: 49.1351, lon: 2.5710, radiusM: 600, tier: 'M' },
    { id: 'walibi_ra', name: 'Walibi Rhône-Alpes', batch: 'eu_south', lang: 'fr', lat: 45.6185, lon: 5.5691, radiusM: 500, tier: 'S' },

    // --- Lote 2: eu_central (11 parques, 29 req) ---
    { id: 'phantasialand', name: 'Phantasialand', batch: 'eu_central', lang: 'de', lat: 50.7989, lon: 6.8804, radiusM: 450, tier: 'M' },
    { id: 'europapark', name: 'Europa-Park', batch: 'eu_central', lang: 'de', lat: 48.2662, lon: 7.7220, radiusM: 700, tier: 'L' },
    { id: 'efteling', name: 'Efteling', batch: 'eu_central', lang: 'nl', lat: 51.6499, lon: 5.0435, radiusM: 750, tier: 'L' },
    { id: 'toverland', name: 'Attractiepark Toverland', batch: 'eu_central', lang: 'nl', lat: 51.3971, lon: 5.9836, radiusM: 550, tier: 'M' },
    { id: 'movie_park_ger', name: 'Movie Park Germany', batch: 'eu_central', lang: 'de', lat: 51.6200, lon: 6.9723, radiusM: 500, tier: 'M' },
    { id: 'plopsa_de', name: 'Plopsaland Deutschland', batch: 'eu_central', lang: 'de', lat: 49.3183, lon: 8.2966, radiusM: 500, tier: 'S' },
    { id: 'walibibelgium', name: 'Walibi Belgium', batch: 'eu_central', lang: 'fr', lat: 50.6997, lon: 4.5885, radiusM: 550, tier: 'M' },
    { id: 'plopsa_belg', name: 'Plopsaland Belgium', batch: 'eu_central', lang: 'nl', lat: 51.0804, lon: 2.5980, radiusM: 500, tier: 'M' },
    { id: 'bobbejaanland', name: 'Bobbejaanland', batch: 'eu_central', lang: 'nl', lat: 51.1993, lon: 4.9015, radiusM: 550, tier: 'S' },
    { id: 'bellewaerde', name: 'Bellewaerde', batch: 'eu_central', lang: 'nl', lat: 50.8468, lon: 2.9498, radiusM: 550, tier: 'S' },
    { id: 'walibi_holland', name: 'Walibi Holland', batch: 'eu_central', lang: 'nl', lat: 52.4381, lon: 5.7656, radiusM: 600, tier: 'M' },

    // --- Lote 3: eu_north_uk (9 parques, 27 req) ---
    { id: 'altontowers', name: 'Alton Towers', batch: 'eu_north_uk', lang: 'en', lat: 52.9874, lon: -1.8860, radiusM: 800, tier: 'L' },
    { id: 'thorpe', name: 'Thorpe Park', batch: 'eu_north_uk', lang: 'en', lat: 51.4045, lon: -0.5147, radiusM: 550, tier: 'M' },
    { id: 'chessington', name: 'Chessington World of Adventures', batch: 'eu_north_uk', lang: 'en', lat: 51.3478, lon: -0.3168, radiusM: 550, tier: 'M' },
    { id: 'paultons', name: 'Paultons Park', batch: 'eu_north_uk', lang: 'en', lat: 50.9472, lon: -1.5522, radiusM: 550, tier: 'S' },
    { id: 'blackpool', name: 'Blackpool Pleasure Beach', batch: 'eu_north_uk', lang: 'en', lat: 53.7915, lon: -3.0558, radiusM: 450, tier: 'M' },
    { id: 'energylandia', name: 'Energylandia', batch: 'eu_north_uk', lang: 'pl', lat: 49.9972, lon: 19.4124, radiusM: 750, tier: 'L' },
    { id: 'heide', name: 'Heide Park', batch: 'eu_north_uk', lang: 'de', lat: 53.0249, lon: 9.8781, radiusM: 700, tier: 'M' },
    { id: 'hansa', name: 'Hansa-Park', batch: 'eu_north_uk', lang: 'de', lat: 54.0754, lon: 10.7797, radiusM: 550, tier: 'M' },
    { id: 'liseberg', name: 'Liseberg', batch: 'eu_north_uk', lang: 'sv', lat: 57.6946, lon: 11.9934, radiusM: 480, tier: 'M' },

    // --- Lote 4: us_ca (15 parques, 52 req) ---
    { id: 'universal_hollywood', name: 'Universal Studios Hollywood', batch: 'us_ca', lang: 'en', lat: 34.1381, lon: -118.3534, radiusM: 600, tier: 'M' },
    { id: 'silver_dollar_city', name: 'Silver Dollar City', batch: 'us_ca', lang: 'en', lat: 36.6681, lon: -93.3387, radiusM: 550, tier: 'M' },
    { id: 'dlc', name: 'Disneyland Park', batch: 'us_ca', lang: 'en', lat: 33.8121, lon: -117.9190, radiusM: 480, tier: 'L' },
    { id: 'dca', name: 'Disney California Adventure', batch: 'us_ca', lang: 'en', lat: 33.8061, lon: -117.9208, radiusM: 420, tier: 'M' },
    { id: 'dmk', name: 'Magic Kingdom', batch: 'us_ca', lang: 'en', lat: 28.4191, lon: -81.5812, radiusM: 600, tier: 'L' },
    { id: 'epcot', name: 'EPCOT', batch: 'us_ca', lang: 'en', lat: 28.3715, lon: -81.5494, radiusM: 750, tier: 'L' },
    { id: 'dhs', name: "Disney's Hollywood Studios", batch: 'us_ca', lang: 'en', lat: 28.3575, lon: -81.5583, radiusM: 550, tier: 'M' },
    { id: 'dak', name: "Disney's Animal Kingdom", batch: 'us_ca', lang: 'en', lat: 28.3580, lon: -81.5901, radiusM: 750, tier: 'M' },
    { id: 'epic_universe', name: 'Universal Epic Universe', batch: 'us_ca', lang: 'en', lat: 28.4422, lon: -81.4490, radiusM: 650, tier: 'L' },
    { id: 'usf', name: 'Universal Studios Florida', batch: 'us_ca', lang: 'en', lat: 28.4750, lon: -81.4682, radiusM: 450, tier: 'L' },
    { id: 'islands_adventure', name: 'Universal Islands of Adventure', batch: 'us_ca', lang: 'en', lat: 28.4712, lon: -81.4725, radiusM: 450, tier: 'L' },
    { id: 'seaworld_orl', name: 'SeaWorld Orlando', batch: 'us_ca', lang: 'en', lat: 28.4116, lon: -81.4601, radiusM: 650, tier: 'M' },
    { id: 'bg_tampa', name: 'Busch Gardens Tampa', batch: 'us_ca', lang: 'en', lat: 28.0373, lon: -82.4214, radiusM: 750, tier: 'M' },
    { id: 'dollywood', name: 'Dollywood', batch: 'us_ca', lang: 'en', lat: 35.7953, lon: -83.5312, radiusM: 650, tier: 'M' },
    { id: 'canadaw', name: "Canada's Wonderland", batch: 'us_ca', lang: 'en', lat: 43.8430, lon: -79.5390, radiusM: 700, tier: 'L' }
];

// Tipos de POI claramente ajenos a atracciones mecánicas/recorridos
const EXCLUDED_PRIMARY_TYPES = new Set([
    'hotel', 'resort_hotel', 'motel', 'lodging', 'bed_and_breakfast', 'hostel', 'extended_stay_hotel',
    'restaurant', 'fast_food_restaurant', 'cafe', 'coffee_shop', 'bar', 'pub', 'bakery',
    'ice_cream_shop', 'sandwich_shop', 'pizza_restaurant', 'hamburger_restaurant', 'steak_house',
    'italian_restaurant', 'mexican_restaurant', 'american_restaurant', 'french_restaurant',
    'japanese_restaurant', 'chinese_restaurant', 'seafood_restaurant', 'mediterranean_restaurant',
    'store', 'gift_shop', 'clothing_store', 'department_store', 'convenience_store', 'shopping_mall',
    'supermarket', 'grocery_store', 'book_store', 'toy_store',
    'parking', 'gas_station', 'electric_vehicle_charging_station', 'car_rental',
    'transit_station', 'train_station', 'bus_station', 'bus_stop', 'subway_station', 'light_rail_station',
    'atm', 'bank', 'hospital', 'pharmacy', 'doctor', 'police', 'fire_station',
    'school', 'university', 'church', 'place_of_worship', 'cemetery',
    'campground', 'rv_park', 'restroom', 'public_bath', 'spa', 'gym', 'golf_course',
    'performing_arts_theater', 'movie_theater', 'concert_hall'
]);

const RIDE_STRONG_TYPES = new Set(['roller_coaster', 'ferris_wheel']);

const STOPWORDS = new Set([
    'the', 'of', 'and', 'at', 'in', 'on', 'to', 'for', 'by', 'with', 'a', 'an',
    'el', 'la', 'los', 'las', 'de', 'del', 'y', 'en', 'con', 'por', 'para',
    'le', 'la', 'les', 'des', 'du', 'et', 'au', 'aux',
    'der', 'die', 'das', 'und', 'von', 'mit', 'im', 'am',
    'het', 'van', 'een', 'il', 'lo', 'gli', 'di', 'da',
    'ride', 'coaster', 'roller', 'rollercoaster', 'attraction', 'atraccion'
]);

function normalizeRideKey(rawName) {
    if (!rawName || typeof rawName !== 'string') return '';
    return rawName
        .replace(/\[.*?\]/g, ' ')
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toLowerCase()
        .replace(/[^a-z0-9]+/g, ' ')
        .trim()
        .replace(/\s+/g, ' ');
}

function tokenizeSignificant(normalized) {
    if (!normalized) return [];
    const tokens = normalized.split(' ').filter(t => t.length >= 2 && !STOPWORDS.has(t));
    return tokens.length > 0 ? tokens : normalized.split(' ').filter(Boolean);
}

function sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
}

function haversineMeters(lat1, lon1, lat2, lon2) {
    const R = 6371000;
    const toRad = d => (d * Math.PI) / 180;
    const dLat = toRad(lat2 - lat1);
    const dLon = toRad(lon2 - lon1);
    const a =
        Math.sin(dLat / 2) ** 2 +
        Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2;
    return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function offsetCoords(lat, lon, northMeters, eastMeters) {
    const dLat = northMeters / 111320;
    const dLon = eastMeters / (111320 * Math.cos((lat * Math.PI) / 180));
    return {
        latitude: Number((lat + dLat).toFixed(6)),
        longitude: Number((lon + dLon).toFixed(6))
    };
}

function buildSearchCircles(park) {
    const r = park.radiusM;
    if (park.tier === 'S') {
        return [{ latitude: park.lat, longitude: park.lon, radius: r }];
    }
    if (park.tier === 'M') {
        // Triángulo equilátero de 3 círculos solapados para cubrir los 360° del parque sin sesgo Norte/Sur
        const subR = Math.round(r * 0.65);
        const off = Math.round(r * 0.34);
        return [
            { ...offsetCoords(park.lat, park.lon, off, 0), radius: subR },
            { ...offsetCoords(park.lat, park.lon, -Math.round(off * 0.5), Math.round(off * 0.866)), radius: subR },
            { ...offsetCoords(park.lat, park.lon, -Math.round(off * 0.5), -Math.round(off * 0.866)), radius: subR }
        ];
    }
    // tier 'L': 4 cuadrantes solapados para parques con >30 atracciones
    const subR = Math.round(r * 0.62);
    const off = Math.round(r * 0.34);
    return [
        { ...offsetCoords(park.lat, park.lon, off, off), radius: subR },
        { ...offsetCoords(park.lat, park.lon, off, -off), radius: subR },
        { ...offsetCoords(park.lat, park.lon, -off, off), radius: subR },
        { ...offsetCoords(park.lat, park.lon, -off, -off), radius: subR }
    ];
}

// =========================================================================
// Carga del catálogo de atracciones conocidas del parque desde Firestore
// (park_attraction_specs + park_attraction_stats) para emparejar claves exactas
// =========================================================================
async function loadKnownAttractions(parkId) {
    if (!db) return [];

    const byKey = new Map();

    const addEntry = (canonicalKey, name, aliases = []) => {
        const key = normalizeRideKey(canonicalKey) || normalizeRideKey(name);
        if (!key) return;
        const existing = byKey.get(key) || {
            canonicalKey: key,
            name: name || canonicalKey,
            variants: new Set()
        };
        if (name && !existing.name) existing.name = name;
        existing.variants.add(key);
        const normName = normalizeRideKey(name);
        if (normName) existing.variants.add(normName);
        for (const al of aliases) {
            const normAl = normalizeRideKey(al);
            if (normAl) existing.variants.add(normAl);
        }
        byKey.set(key, existing);
    };

    try {
        const [specsSnap, statsSnap] = await Promise.all([
            db.collection('park_attraction_specs').doc(parkId).get(),
            db.collection('park_attraction_stats').doc(parkId).get()
        ]);

        if (specsSnap.exists) {
            const attrs = specsSnap.data()?.attractions || {};
            for (const [k, v] of Object.entries(attrs)) {
                if (!v || typeof v !== 'object') continue;
                addEntry(k, v.name || k, Array.isArray(v.aliases) ? v.aliases : []);
            }
        }

        if (statsSnap.exists) {
            const attrs = statsSnap.data()?.attractions || {};
            for (const [k, v] of Object.entries(attrs)) {
                if (!v || typeof v !== 'object') continue;
                const extraAliases = [];
                if (v.slug) extraAliases.push(String(v.slug).replace(/-/g, ' '));
                addEntry(k, v.name || k, extraAliases);
            }
        }
    } catch (err) {
        console.warn(`⚠️ [${parkId}] No se pudo leer catálogo previo de Firestore: ${err.message}`);
    }

    return Array.from(byKey.values()).map(entry => ({
        canonicalKey: entry.canonicalKey,
        name: entry.name,
        variants: Array.from(entry.variants)
    }));
}

// =========================================================================
// Llamada a Places API (New) — searchNearby con control de cuota
// =========================================================================
let totalRequestsMade = 0;
let quotaExhaustedAbort = false;

async function callSearchNearby(circle, languageCode = 'en', excludedPrimaryTypes = API_EXCLUDED_PRIMARY_TYPES) {
    if (quotaExhaustedAbort) return [];
    if (totalRequestsMade >= MAX_REQUESTS) {
        console.warn(`🛑 Tope de seguridad alcanzado (${totalRequestsMade}/${MAX_REQUESTS} peticiones). Se detienen nuevas consultas.`);
        quotaExhaustedAbort = true;
        return [];
    }

    totalRequestsMade += 1;

    const body = {
        excludedPrimaryTypes,
        languageCode,
        maxResultCount: 20,
        rankPreference: 'POPULARITY',
        locationRestriction: {
            circle: {
                center: {
                    latitude: circle.latitude,
                    longitude: circle.longitude
                },
                radius: circle.radius
            }
        }
    };

    const res = await fetch(PLACES_NEARBY_URL, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'X-Goog-Api-Key': GOOGLE_MAPS_API_KEY,
            'X-Goog-FieldMask': PLACES_FIELD_MASK
        },
        body: JSON.stringify(body)
    });

    if (!res.ok) {
        const errText = await res.text().catch(() => '');
        // Si algún tipo excluido no fuese aceptado, reintentar 1 vez con el set base reducido
        if (res.status === 400 && excludedPrimaryTypes === API_EXCLUDED_PRIMARY_TYPES && errText.toLowerCase().includes('excluded')) {
            console.warn('⚠️ Tipo rechazado en excludedPrimaryTypes, reintentando con lista base...');
            await sleep(REQUEST_GAP_MS);
            return callSearchNearby(circle, languageCode, FALLBACK_EXCLUDED_PRIMARY_TYPES);
        }
        if (res.status === 429 || res.status === 403) {
            console.error(`🛑 Google Places API devolvió HTTP ${res.status} (cuota/permiso). Abortando para proteger cuota.`);
            if (VERBOSE && errText) console.error(errText.slice(0, 300));
            quotaExhaustedAbort = true;
            return [];
        }
        throw new Error(`HTTP ${res.status}: ${errText.slice(0, 220)}`);
    }

    const data = await res.json();
    return Array.isArray(data.places) ? data.places : [];
}

// =========================================================================
// Filtrado anti-falsos positivos y emparejamiento contra catálogo del parque
// =========================================================================
const ALL_PARK_NORM_NAMES = new Set(
    PARKS_CATALOG.flatMap(p => {
        const base = normalizeRideKey(p.name);
        return [base, normalizeRideKey(p.id)];
    }).filter(Boolean)
);

function isExplicitRideCategory(place) {
    const primaryType = (place.primaryType || '').toLowerCase();
    const types = Array.isArray(place.types) ? place.types.map(t => String(t).toLowerCase()) : [];
    const displayType = (place.primaryTypeDisplayName?.text || '').toLowerCase();

    if (RIDE_STRONG_TYPES.has(primaryType) || types.includes('roller_coaster') || types.includes('ferris_wheel')) {
        return true;
    }
    return /\b(amusement park ride|water ride|roller coaster|ferris wheel|carousel|haunted house|dark ride|drop tower|atraccion|atracción)\b/i.test(displayType);
}

function isLikelyParkItselfOrNonRide(place, park) {
    const rawName = place?.displayName?.text || '';
    const normName = normalizeRideKey(rawName);
    if (!normName) return true;

    const primaryType = (place.primaryType || '').toLowerCase();
    const types = Array.isArray(place.types) ? place.types.map(t => String(t).toLowerCase()) : [];
    const displayType = (place.primaryTypeDisplayName?.text || '').toLowerCase();
    const explicitRide = isExplicitRideCategory(place);

    if (EXCLUDED_PRIMARY_TYPES.has(primaryType)) return true;

    // Descartar por categoría textual de Maps cuando no haya primaryType en Tabla A (ej. teatros, tiendas, bares, aseos)
    if (
        !explicitRide &&
        /\b(restaurant|cafe|coffee|bar|pub|bakery|fast food|food court|ice cream|kiosk|shop|store|boutique|souvenir|hotel|resort|parking|restroom|toilet|bathroom|atm|first aid|ticket|guest services|information center|photo|locker)\b/i.test(displayType)
    ) {
        return true;
    }

    // Descartar hoteles/restaurantes/tiendas aunque vengan etiquetados como tourist_attraction
    if (
        !explicitRide &&
        /\b(hotel|resort|parking|aparcamiento|restaurante|restaurant|cafe|cafeteria|tienda|shop|store|boutique|taquilla|tickets?|entrance|entrada|salida|exit|aquatic park|water park|warner beach|caribe aquatic|rulantica|volcano bay|disney village|citywalk|downtown disney|aseos|banos|restroom)\b/i.test(normName)
    ) {
        return true;
    }

    // Descartar el POI del propio parque (o de un parque vecino del mismo resort)
    const parkNorm = normalizeRideKey(park.name);
    if (
        normName === parkNorm ||
        ALL_PARK_NORM_NAMES.has(normName) ||
        (primaryType === 'amusement_park' && (normName.includes(parkNorm) || parkNorm.includes(normName)))
    ) {
        return true;
    }

    // Si es un amusement_park o water_park genérico sin ser atracción concreta, evitar confundirlo con una atracción
    if ((primaryType === 'amusement_park' || primaryType === 'water_park') && !explicitRide) {
        if (normName.includes('park') || normName.includes('parque') || normName.includes('land') || normName.includes('resort')) {
            return true;
        }
    }

    return false;
}

function computeMatchScore(placeNorm, variantNorm) {
    if (!placeNorm || !variantNorm) return 0;
    if (placeNorm === variantNorm) return 1.0;

    // Contención segura para nombres descriptivos (ej: "shambhala" vs "shambhala expedicion al himalaya")
    const shorter = placeNorm.length <= variantNorm.length ? placeNorm : variantNorm;
    const longer = placeNorm.length <= variantNorm.length ? variantNorm : placeNorm;
    if (shorter.length >= 5) {
        const boundedRegex = new RegExp(`(^| )${shorter.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}( |$)`);
        if (boundedRegex.test(longer)) {
            const ratio = shorter.length / longer.length;
            return Math.min(0.95, 0.78 + ratio * 0.17);
        }
    }

    const tokensA = new Set(tokenizeSignificant(placeNorm));
    const tokensB = new Set(tokenizeSignificant(variantNorm));
    if (tokensA.size === 0 || tokensB.size === 0) return 0;

    let intersection = 0;
    for (const t of tokensA) {
        if (tokensB.has(t)) intersection += 1;
    }
    if (intersection === 0) return 0;

    const union = tokensA.size + tokensB.size - intersection;
    const jaccard = intersection / union;
    const coverageMin = intersection / Math.min(tokensA.size, tokensB.size);

    // Exigir buena superposición para evitar falsos positivos entre atracciones con 1 palabra en común
    if (intersection === 1 && Math.max(tokensA.size, tokensB.size) > 1) {
        const onlyToken = [...tokensA].find(t => tokensB.has(t)) || '';
        // Solo aceptar 1 palabra única si es muy específica (>= 7 letras) y cubre todo el nombre corto
        if (onlyToken.length >= 7 && coverageMin === 1.0 && jaccard >= 0.5) {
            return 0.76;
        }
        return 0;
    }

    if (jaccard >= 0.65 || (coverageMin >= 0.85 && intersection >= 2)) {
        return Math.min(0.92, 0.6 + jaccard * 0.32);
    }
    return 0;
}

function matchPlacesToPark(places, knownAttractions, park) {
    const maxDistM = Math.round(park.radiusM * 1.25);

    // 1. Filtrar POIs válidos con rating + suficientes reseñas + dentro del perímetro del parque
    const validPlaces = [];
    for (const place of places) {
        const rating = typeof place.rating === 'number' ? Number(place.rating.toFixed(1)) : null;
        const count = typeof place.userRatingCount === 'number' ? Math.round(place.userRatingCount) : 0;
        if (rating === null || rating < 1 || rating > 5 || count < MIN_USER_RATING_COUNT) continue;

        const loc = place.location;
        if (loc && typeof loc.latitude === 'number' && typeof loc.longitude === 'number') {
            const dist = haversineMeters(park.lat, park.lon, loc.latitude, loc.longitude);
            if (dist > maxDistM) continue;
        }

        if (isLikelyParkItselfOrNonRide(place, park)) continue;

        const displayName = (place.displayName?.text || '').trim();
        const normName = normalizeRideKey(displayName);
        if (!normName) continue;

        validPlaces.push({
            placeId: place.id || null,
            displayName,
            normName,
            rating,
            userRatingCount: count,
            googleMapsUri: place.googleMapsUri || null,
            primaryType: (place.primaryType || '').toLowerCase(),
            primaryTypeDisplayName: (place.primaryTypeDisplayName?.text || '').trim(),
            isExplicitRide: isExplicitRideCategory(place),
            types: Array.isArray(place.types) ? place.types.map(t => String(t).toLowerCase()) : []
        });
    }

    const matchedByKey = {};
    const usedPlaceIds = new Set();

    // 2. Emparejar cada atracción conocida contra el mejor POI disponible (greedy por mayor score)
    const pairs = [];
    for (const known of knownAttractions) {
        for (const p of validPlaces) {
            let bestVariantScore = 0;
            for (const v of known.variants) {
                const s = computeMatchScore(p.normName, v);
                if (s > bestVariantScore) bestVariantScore = s;
            }
            if (bestVariantScore >= 0.75) {
                pairs.push({ known, place: p, score: bestVariantScore });
            }
        }
    }

    pairs.sort((a, b) => {
        if (b.score !== a.score) return b.score - a.score;
        return b.place.userRatingCount - a.place.userRatingCount;
    });

    const assignedKnownKeys = new Set();
    for (const { known, place, score } of pairs) {
        if (assignedKnownKeys.has(known.canonicalKey)) continue;
        if (place.placeId && usedPlaceIds.has(place.placeId)) continue;

        assignedKnownKeys.add(known.canonicalKey);
        if (place.placeId) usedPlaceIds.add(place.placeId);

        matchedByKey[known.canonicalKey] = {
            name: known.name,
            googlePlaceName: place.displayName,
            rating: place.rating,
            userRatingCount: place.userRatingCount,
            placeId: place.placeId,
            googleMapsUri: place.googleMapsUri
        };

        if (VERBOSE) {
            console.log(`   ✔ [catalog ${score.toFixed(2)}] "${known.name}" <= "${place.displayName}" (${place.rating}★, ${place.userRatingCount}) [${place.primaryTypeDisplayName || place.primaryType || 'sin tipo'}]`);
        }
    }

    // 3. Fallback limpio para atracciones reales no listadas aún en specs/stats (ej. flat rides o Isla Mágica)
    let fallbackCount = 0;
    for (const place of validPlaces) {
        if (place.placeId && usedPlaceIds.has(place.placeId)) continue;
        if (matchedByKey[place.normName]) continue;

        if (!place.isExplicitRide && place.userRatingCount < MIN_FALLBACK_RATING_COUNT) continue;
        if (place.normName.length < 3) continue;

        matchedByKey[place.normName] = {
            name: place.displayName,
            googlePlaceName: place.displayName,
            rating: place.rating,
            userRatingCount: place.userRatingCount,
            placeId: place.placeId,
            googleMapsUri: place.googleMapsUri
        };
        if (place.placeId) usedPlaceIds.add(place.placeId);
        fallbackCount += 1;

        if (VERBOSE) {
            console.log(`   ➕ [poi_fallback] "${place.displayName}" (${place.rating}★, ${place.userRatingCount}) [${place.primaryTypeDisplayName || place.primaryType || 'sin tipo'}]`);
        }
    }

    return {
        attractions: matchedByKey,
        validPlacesCount: validPlaces.length,
        catalogMatchedCount: assignedKnownKeys.size,
        fallbackMatchedCount: fallbackCount
    };
}

// =========================================================================
// Ejecución principal
// =========================================================================
function selectTargetParks() {
    if (PARK_FILTERS) {
        const selected = PARKS_CATALOG.filter(p => PARK_FILTERS.has(p.id));
        if (selected.length === 0) {
            console.error(`ERROR: Ningún parque coincide con --park=${Array.from(PARK_FILTERS).join(',')}`);
            process.exit(1);
        }
        return selected;
    }

    const batch = BATCH_FILTER || 'all';
    if (batch === 'all') return PARKS_CATALOG;

    const selected = PARKS_CATALOG.filter(p => p.batch === batch);
    if (selected.length === 0) {
        console.error(`ERROR: Lote desconocido --batch=${batch}. Válidos: all, eu_south, eu_central, eu_north_uk, us_ca`);
        process.exit(1);
    }
    return selected;
}

async function processPark(park) {
    const circles = buildSearchCircles(park);
    if (totalRequestsMade + circles.length > MAX_REQUESTS && totalRequestsMade >= MAX_REQUESTS) {
        console.warn(`⏭️ [${park.id}] Saltado por tope --max-requests=${MAX_REQUESTS}.`);
        return null;
    }

    const knownAttractions = await loadKnownAttractions(park.id);
    const dedupedPlaces = new Map();
    let reqsForPark = 0;

    for (const circle of circles) {
        if (quotaExhaustedAbort) break;
        const places = await callSearchNearby(circle, park.lang || 'en');
        reqsForPark += 1;
        for (const p of places) {
            if (p && p.id && !dedupedPlaces.has(p.id)) {
                dedupedPlaces.set(p.id, p);
            }
        }
        await sleep(REQUEST_GAP_MS);
    }

    const uniquePlaces = Array.from(dedupedPlaces.values());
    const matchResult = matchPlacesToPark(uniquePlaces, knownAttractions, park);
    const totalMatched = Object.keys(matchResult.attractions).length;

    console.log(
        `✅ [${park.id}] ${park.name} | reqs=${reqsForPark} | POIs=${uniquePlaces.length} (válidos=${matchResult.validPlacesCount}) | guardadas=${totalMatched} (catálogo=${matchResult.catalogMatchedCount}, poi=${matchResult.fallbackMatchedCount})`
    );

    if (!DRY_RUN && db && totalMatched > 0) {
        await db.collection('park_attraction_ratings').doc(park.id).set({
            parkId: park.id,
            parkName: park.name,
            batch: park.batch,
            updatedAt: admin.firestore.FieldValue.serverTimestamp(),
            updatedAtIso: new Date().toISOString(),
            summary: {
                requestsUsed: reqsForPark,
                placesFetched: uniquePlaces.length,
                matchedCount: totalMatched,
                catalogMatchedCount: matchResult.catalogMatchedCount,
                fallbackMatchedCount: matchResult.fallbackMatchedCount
            },
            attractions: matchResult.attractions
        });
    } else if (!DRY_RUN && totalMatched === 0) {
        console.warn(`⚠️ [${park.id}] 0 atracciones emparejadas; no se sobrescribe el documento en Firestore.`);
    }

    return { parkId: park.id, reqsForPark, totalMatched };
}

async function main() {
    const targetParks = selectTargetParks();
    const plannedRequests = targetParks.reduce((acc, p) => acc + buildSearchCircles(p).length, 0);

    console.log('=========================================================================');
    console.log('Queue Hub — Actualización por lotes de valoraciones Google Maps (Places New)');
    console.log(`Parques objetivo: ${targetParks.length} | Peticiones estimadas: ${plannedRequests} | Tope duro: ${MAX_REQUESTS}`);
    console.log(`Batch: ${BATCH_FILTER || '(por --park)'} | Dry-run: ${DRY_RUN}`);
    console.log('=========================================================================');

    if (plannedRequests > MAX_REQUESTS) {
        console.warn(
            `⚠️ Las peticiones estimadas (${plannedRequests}) superan --max-requests=${MAX_REQUESTS}. El script se detendrá automáticamente al alcanzar el tope.`
        );
    }

    let parksProcessed = 0;
    let totalAttractionsSaved = 0;

    for (const park of targetParks) {
        if (quotaExhaustedAbort) break;
        try {
            const res = await processPark(park);
            if (res) {
                parksProcessed += 1;
                totalAttractionsSaved += res.totalMatched;
            }
        } catch (err) {
            console.error(`❌ [${park.id}] Error procesando parque: ${err.message}`);
        }
    }

    console.log('=========================================================================');
    console.log(`Resumen final: parques=${parksProcessed}/${targetParks.length} | atracciones=${totalAttractionsSaved} | peticiones API usadas=${totalRequestsMade}/${MAX_REQUESTS}`);
    console.log('=========================================================================');

    process.exit(quotaExhaustedAbort && parksProcessed === 0 ? 1 : 0);
}

main().catch(err => {
    console.error('❌ Error fatal:', err);
    process.exit(1);
});
