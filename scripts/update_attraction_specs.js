const admin = require('firebase-admin');
const fs = require('fs');
const path = require('path');

// =========================================================================
// Argumentos CLI:
//   --dry-run                Simula sin escribir en Firestore
//   --park=warner,portaventura  Filtra uno o varios parques por park.id
//   --skip-wikidata          Omite consultas a Wikidata/Wikimedia Commons
//   --verbose                Muestra detalle de atracciones sin emparejar y muestra JSON
// =========================================================================
const args = process.argv.slice(2);
const DRY_RUN = args.includes('--dry-run');
const SKIP_WIKIDATA = args.includes('--skip-wikidata');
const VERBOSE = args.includes('--verbose');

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

const USER_AGENT = 'QueueHub/2.2 (mailto:queuehub.inc@gmail.com)';
const COASTERPEDIA_BASE = 'https://api.coasterpedia.net/v1';
const COASTERPEDIA_API_KEY = (process.env.COASTERPEDIA_API_KEY || '').trim();
const PARK_FAN_API_KEY = (process.env.PARK_FAN_API_KEY || '').trim();

const MIN_COASTERPEDIA_GAP_MS = 1150; // < 52 req/min (límite API: 60 req/min + burst Cloudflare)
const MIN_WIKIDATA_GAP_MS = 1100;
const MIN_COMMONS_GAP_MS = 220; // MediaWiki Action API en commons.wikimedia.org (~4.5 req/s)
const MAX_COMMONS_SEARCHES_PER_PARK = 10;
const MAX_RIDE_SUBCAT_FETCHES_PER_PARK = 28;

const OVERRIDES_PATH = path.join(__dirname, 'attraction_id_overrides.json');
const OVERRIDES = loadOverrides();

let db = null;
if (!DRY_RUN) {
    if (!process.env.FIREBASE_SERVICE_ACCOUNT) {
        console.error('ERROR: No se ha encontrado la variable FIREBASE_SERVICE_ACCOUNT');
        process.exit(1);
    }
    const serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT);
    admin.initializeApp({
        credential: admin.credential.cert(serviceAccount)
    });
    db = admin.firestore();
} else {
    console.log('[DRY-RUN] Modo simulación activado: no se escribirá en Firestore.');
}

// =========================================================================
// Catálogo completo de los 46 parques (mismo park.id que ThemePark.kt y Layer 3)
// =========================================================================
const PARKS_DATA = [
    { id: 'warner', name: 'Parque Warner Madrid', entityId: '5adbd2f7-3694-4d23-aaec-4037a056573f', parkFanPath: 'v1/parks/europe/spain/san-martin-de-la-vega/parque-warner-madrid', country: 'ES', coasterpediaQueries: ['Parque Warner Madrid'] },
    { id: 'portaventura', name: 'PortAventura Park', entityId: '32608bdc-b3fa-478e-a8c0-9dde197a4212', parkFanPath: 'v1/parks/europe/spain/vila-seca/portaventura-park', country: 'ES', coasterpediaQueries: ['PortAventura Park', 'PortAventura'] },
    { id: 'pam', name: 'Parque de Atracciones de Madrid', entityId: '1ea86991-e2c2-4771-8a32-c6e14c8298a9', parkFanPath: 'v1/parks/europe/spain/madrid/parque-de-atracciones-de-madrid', country: 'ES', coasterpediaQueries: ['Parque de Atracciones de Madrid'] },
    { id: 'ferrariland', name: 'Ferrari Land', entityId: 'd06d91b8-7702-42c3-a8af-7d0161d471bf', parkFanPath: 'v1/parks/europe/spain/vila-seca/ferrari-land', country: 'ES', coasterpediaQueries: ['Ferrari Land'] },
    { id: 'isla_magica', name: 'Isla Mágica', entityId: null, type: 'ISLA_MAGICA', parkFanPath: null, country: 'ES', coasterpediaQueries: ['Isla Mágica', 'Isla Magica'] },
    { id: 'efteling', name: 'Efteling', entityId: '30713cf6-69a9-47c9-a505-52bb965f01be', parkFanPath: 'v1/parks/europe/netherlands/kaatsheuvel/efteling', country: 'NL', coasterpediaQueries: ['Efteling'] },
    { id: 'phantasialand', name: 'Phantasialand', entityId: 'abb67808-61e3-49ef-996c-1b97ed64fac6', parkFanPath: 'v1/parks/europe/germany/bruehl/phantasialand', country: 'DE', coasterpediaQueries: ['Phantasialand'] },
    { id: 'dlp', name: 'Disneyland Park', entityId: 'dae968d5-630d-4719-8b06-3d107e944401', parkFanPath: 'v1/parks/europe/france/paris/disneyland-park', country: 'FR', coasterpediaQueries: ['Disneyland Park', 'Disneyland Paris'] },
    { id: 'daw', name: 'Disney Adventure World', entityId: 'ca888437-ebb4-4d50-aed2-d227f7096968', parkFanPath: 'v1/parks/europe/france/paris/disney-adventure-world', country: 'FR', coasterpediaQueries: ['Disney Adventure World', 'Walt Disney Studios Park'] },
    { id: 'europapark', name: 'Europa-Park', entityId: '639738d3-9574-4f60-ab5b-4c392901320b', parkFanPath: 'v1/parks/europe/germany/rust/europa-park', country: 'DE', coasterpediaQueries: ['Europa-Park', 'Europa Park'] },
    { id: 'parcasterix', name: 'Parc Astérix', entityId: '9e938687-fd99-46f3-986a-1878210378f8', parkFanPath: 'v1/parks/europe/france/plailly/parc-asterix', country: 'FR', coasterpediaQueries: ['Parc Astérix', 'Parc Asterix'] },
    { id: 'walibi_ra', name: 'Walibi Rhône-Alpes', entityId: '28aee1df-1d05-4f53-bbf5-08f7aabff3a1', parkFanPath: 'v1/parks/europe/france/lyon/walibi-rhone-alpes', country: 'FR', coasterpediaQueries: ['Walibi Rhône-Alpes', 'Walibi Rhone-Alpes'] },
    { id: 'walibi_holland', name: 'Walibi Holland', entityId: '18635b3e-fa23-4284-89dd-9fcd0aaa9c9c', parkFanPath: 'v1/parks/europe/netherlands/biddinghuizen/walibi-holland', country: 'NL', coasterpediaQueries: ['Walibi Holland'] },
    { id: 'walibibelgium', name: 'Walibi Belgium', entityId: '21897ba2-cc63-460e-99b0-fcd4ca7c18ef', parkFanPath: 'v1/parks/europe/belgium/wavre/walibi-belgium', country: 'BE', coasterpediaQueries: ['Walibi Belgium'] },
    { id: 'gardaland', name: 'Gardaland', entityId: '043211c0-76f2-4456-89f8-4001be01018d', parkFanPath: 'v1/parks/europe/italy/ronchi/gardaland', country: 'IT', coasterpediaQueries: ['Gardaland'] },
    { id: 'universal_hollywood', name: 'Universal Studios Hollywood', entityId: 'bc4005c5-8c7e-41d7-b349-cdddf1796427', parkFanPath: 'v1/parks/north-america/united-states/los-angeles/universal-studios-hollywood', country: 'US', state: 'California', coasterpediaQueries: ['Universal Studios Hollywood'] },
    { id: 'silver_dollar_city', name: 'Silver Dollar City', entityId: 'd21fac4f-1099-4461-849c-0f8e0d6e85a6', parkFanPath: 'v1/parks/north-america/united-states/branson/silver-dollar-city', country: 'US', state: 'Missouri', coasterpediaQueries: ['Silver Dollar City'] },
    { id: 'dlc', name: 'Disneyland', entityId: '7340550b-c14d-4def-80bb-acdb51d49a66', parkFanPath: 'v1/parks/north-america/united-states/anaheim/disneyland-park', country: 'US', state: 'California', coasterpediaQueries: ['Disneyland', 'Disneyland Park'] },
    { id: 'dca', name: 'Disney California Adventure', entityId: '832fcd51-ea19-4e77-85c7-75d5843b127c', parkFanPath: 'v1/parks/north-america/united-states/anaheim/disney-california-adventure-park', country: 'US', state: 'California', coasterpediaQueries: ['Disney California Adventure'] },
    { id: 'dmk', name: 'Magic Kingdom', entityId: '75ea578a-adc8-4116-a54d-dccb60765ef9', parkFanPath: 'v1/parks/north-america/united-states/orlando/magic-kingdom-park', country: 'US', state: 'Florida', coasterpediaQueries: ['Magic Kingdom'] },
    { id: 'epcot', name: 'Epcot', entityId: '47f90d2c-e191-4239-a466-5892ef59a88b', parkFanPath: 'v1/parks/north-america/united-states/orlando/epcot', country: 'US', state: 'Florida', coasterpediaQueries: ['Epcot'] },
    { id: 'dhs', name: "Disney's Hollywood Studios", entityId: '288747d1-8b4f-4a64-867e-ea7c9b27bad8', parkFanPath: 'v1/parks/north-america/united-states/orlando/disneys-hollywood-studios', country: 'US', state: 'Florida', coasterpediaQueries: ["Disney's Hollywood Studios", 'Hollywood Studios'] },
    { id: 'movie_park_ger', name: 'Movie Park Germany', entityId: 'bb26f3ad-3cad-4565-81b1-1ced1ed802c4', parkFanPath: 'v1/parks/europe/germany/bottrop/movie-park-germany', country: 'DE', coasterpediaQueries: ['Movie Park Germany'] },
    { id: 'plopsa_de', name: 'Plopsaland Deutschland', entityId: '3ad67aac-0b97-4961-8aa8-c3b8d2350873', parkFanPath: 'v1/parks/europe/germany/hassloch/plopsaland-deutschland', country: 'DE', coasterpediaQueries: ['Plopsaland Deutschland', 'Holiday Park'] },
    { id: 'dak', name: "Disney's Animal Kingdom", entityId: '1c84a229-8862-4648-9c71-378ddd2c7693', parkFanPath: 'v1/parks/north-america/united-states/orlando/disneys-animal-kingdom-theme-park', country: 'US', state: 'Florida', coasterpediaQueries: ["Disney's Animal Kingdom", 'Animal Kingdom'] },
    { id: 'epic_universe', name: 'Universal Epic Universe', entityId: '12dbb85b-265f-44e6-bccf-f1faa17211fc', parkFanPath: 'v1/parks/north-america/united-states/orlando/universal-epic-universe', country: 'US', state: 'Florida', coasterpediaQueries: ['Universal Epic Universe', 'Epic Universe'] },
    { id: 'usf', name: 'Universal Studios Florida', entityId: 'eb3f4560-2383-4a36-9152-6b3e5ed6bc57', parkFanPath: 'v1/parks/north-america/united-states/orlando/universal-studios-florida', country: 'US', state: 'Florida', coasterpediaQueries: ['Universal Studios Florida'] },
    { id: 'islands_adventure', name: 'Universal Islands of Adventure', entityId: '267615cc-8943-4c2a-ae2c-5da728ca591f', parkFanPath: 'v1/parks/north-america/united-states/orlando/universal-islands-of-adventure', country: 'US', state: 'Florida', coasterpediaQueries: ['Universal Islands of Adventure', 'Islands of Adventure'] },
    { id: 'seaworld_orl', name: 'SeaWorld Orlando', entityId: '27d64dee-d85e-48dc-ad6d-8077445cd946', parkFanPath: 'v1/parks/north-america/united-states/orlando/seaworld-orlando', country: 'US', state: 'Florida', coasterpediaQueries: ['SeaWorld Orlando'] },
    { id: 'plopsa_belg', name: 'Plopsaland Belgium', entityId: 'f0ea9b9c-1ccb-4860-bfe6-b5aea7e4db2b', parkFanPath: 'v1/parks/europe/belgium/de-panne/plopsaland-belgium', country: 'BE', coasterpediaQueries: ['Plopsaland Belgium', 'Plopsaland De Panne'] },
    { id: 'bg_tampa', name: 'Busch Gardens Tampa Bay', entityId: 'fc40c99a-be0a-42f4-a483-1e939db275c2', parkFanPath: 'v1/parks/north-america/united-states/tampa/busch-gardens-tampa', country: 'US', state: 'Florida', coasterpediaQueries: ['Busch Gardens Tampa Bay', 'Busch Gardens Tampa'] },
    { id: 'dollywood', name: 'Dollywood', entityId: '7502308a-de08-41a3-b997-961f8275ab3c', parkFanPath: 'v1/parks/north-america/united-states/pigeon-forge/dollywood', country: 'US', state: 'Tennessee', coasterpediaQueries: ['Dollywood'] },
    { id: 'mirabilandia', name: 'Mirabilandia', entityId: '8bd6937c-71da-4c56-b780-600de69ba874', parkFanPath: 'v1/parks/europe/italy/ravenna/mirabilandia', country: 'IT', coasterpediaQueries: ['Mirabilandia'] },
    { id: 'bobbejaanland', name: 'Bobbejaanland', entityId: 'b4c6ca41-1cf6-465b-9f65-aea736a308cb', parkFanPath: 'v1/parks/europe/belgium/kasterlee/bobbejaanland', country: 'BE', coasterpediaQueries: ['Bobbejaanland'] },
    { id: 'altontowers', name: 'Alton Towers', entityId: '0d8ea921-37b1-4a9a-b8ef-5b45afea847b', parkFanPath: 'v1/parks/europe/united-kingdom/farley/alton-towers', country: 'GB', coasterpediaQueries: ['Alton Towers'] },
    { id: 'thorpe', name: 'Thorpe Park', entityId: 'b08d9272-d070-4580-9fcd-375270b191a7', parkFanPath: 'v1/parks/europe/united-kingdom/chertsey/thorpe-park', country: 'GB', coasterpediaQueries: ['Thorpe Park'] },
    { id: 'chessington', name: 'Chessington World of Adventures', entityId: 'ae959d1f-9fcc-4aab-8063-71e641fa57f4', parkFanPath: 'v1/parks/europe/united-kingdom/chessington/chessington-world-of-adventures', country: 'GB', coasterpediaQueries: ['Chessington World of Adventures'] },
    { id: 'paultons', name: 'Paultons Park', entityId: '6535c36f-ea51-4156-824e-f304b27fb1f6', parkFanPath: 'v1/parks/europe/united-kingdom/havant/paultons-park', country: 'GB', coasterpediaQueries: ['Paultons Park'] },
    { id: 'blackpool', name: 'Blackpool Pleasure Beach', entityId: '3782a489-b9ca-428f-8bb5-4de4fc38d815', parkFanPath: 'v1/parks/europe/united-kingdom/blackpool/blackpool-pleasure-beach', country: 'GB', coasterpediaQueries: ['Pleasure Beach Resort', 'Blackpool Pleasure Beach'] },
    { id: 'toverland', name: 'Toverland', entityId: 'c11ad942-8f5d-4642-862c-30d8b7a414e3', parkFanPath: 'v1/parks/europe/netherlands/sevenum/attractiepark-toverland', country: 'NL', coasterpediaQueries: ['Toverland', 'Attractiepark Toverland'] },
    { id: 'energylandia', name: 'Energylandia', entityId: 'd13baede-ab6d-419e-930a-ce7029a092e5', parkFanPath: 'v1/parks/europe/poland/zator/energylandia', country: 'PL', coasterpediaQueries: ['Energylandia'] },
    { id: 'heide', name: 'Heide Park', entityId: '66e12a41-3a09-40cd-8f55-8d335d9d7d93', parkFanPath: 'v1/parks/europe/germany/soltau/heide-park', country: 'DE', coasterpediaQueries: ['Heide Park'] },
    { id: 'hansa', name: 'Hansa-Park', entityId: '5f28a518-dfb4-4650-a642-2d88c8e30d8e', parkFanPath: 'v1/parks/europe/germany/sierksdorf/hansa-park', country: 'DE', coasterpediaQueries: ['Hansa-Park', 'Hansa Park'] },
    { id: 'bellewaerde', name: 'Bellewaerde', entityId: '164f3ee7-5fd7-47ac-addc-40b5e3e2b144', parkFanPath: 'v1/parks/europe/belgium/ieper/bellewaerde', country: 'BE', coasterpediaQueries: ['Bellewaerde'] },
    { id: 'liseberg', name: 'Liseberg', entityId: '93142d7e-024a-4877-9c72-f8e904a37c0c', parkFanPath: 'v1/parks/europe/sweden/gothenburg/liseberg', country: 'SE', coasterpediaQueries: ['Liseberg'] },
    { id: 'canadaw', name: "Canada's Wonderland", entityId: '66f5d97a-a530-40bf-a712-a6317c96b06d', parkFanPath: 'v1/parks/north-america/canada/vaughan/canadas-wonderland', country: 'CA', coasterpediaQueries: ["Canada's Wonderland"] }
];

const INACTIVE_COASTERPEDIA_STATUSES = new Set([
    'defunct',
    'removed',
    'relocated',
    'destroyed',
    'demolished',
    'cancelled',
    'never_built',
    'scrapped'
]);

const STOP_WORDS = new Set([
    'the', 'a', 'an', 'of', 'and', 'in', 'at', 'by', 'for', 'to', 'on', 'with',
    'el', 'la', 'los', 'las', 'de', 'del', 'y', 'en', 'por',
    'le', 'les', 'du', 'des', 'et', 'au', 'aux',
    'der', 'die', 'das', 'und', 'von', 'mit', 'im',
    'het', 'van', 'il', 'lo', 'gli', 'di', 'da', 'e',
    'ride', 'attraction', 'coaster', 'roller', 'rollercoaster',
    'powered', 'presented', 'featuring', 'single', 'rider', 'express'
]);

// =========================================================================
// Utilidades generales y normalización (100% alineada con RideNormalizer.kt)
// =========================================================================
function loadOverrides() {
    try {
        const raw = fs.readFileSync(OVERRIDES_PATH, 'utf8');
        const parsed = JSON.parse(raw);
        return {
            parks: parsed.parks || {},
            attractions: parsed.attractions || {}
        };
    } catch (err) {
        console.warn(`Aviso: no se pudo leer ${OVERRIDES_PATH} (${err.message}); continuando sin overrides.`);
        return { parks: {}, attractions: {} };
    }
}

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

function stripSponsorSuffix(rawName) {
    if (!rawName) return '';
    return String(rawName)
        .replace(/\b(presented|powered|sponsored)\s+by\b.*$/i, '')
        .replace(/\bsingle\s+rider\b/gi, '')
        .replace(/\(.*?\)/g, ' ')
        .trim();
}

function tokenizeForMatch(rawName) {
    const key = normalizeRideKey(stripSponsorSuffix(rawName));
    if (!key) return [];
    const rawTokens = key.split(' ').filter(Boolean);
    const filtered = rawTokens.filter(t => t.length > 1 && !STOP_WORDS.has(t));
    return filtered.length > 0 ? filtered : rawTokens;
}

function computeNameSimilarity(nameListA, nameListB) {
    let best = 0;

    for (const aRaw of nameListA) {
        const aKey = normalizeRideKey(aRaw);
        const aStripped = normalizeRideKey(stripSponsorSuffix(aRaw));
        if (!aKey) continue;
        const aTokens = tokenizeForMatch(aRaw);

        for (const bRaw of nameListB) {
            const bKey = normalizeRideKey(bRaw);
            const bStripped = normalizeRideKey(stripSponsorSuffix(bRaw));
            if (!bKey) continue;

            if (aKey === bKey) return 1.0;
            if (aStripped && bStripped && aStripped === bStripped) {
                best = Math.max(best, 0.96);
                continue;
            }

            // Comparación sin espacios (ej. "Roller Coaster" vs "Rollercoaster", "F.L.Y." vs "FLY")
            const aCompact = aKey.replace(/\s+/g, '');
            const bCompact = bKey.replace(/\s+/g, '');
            if (aCompact.length >= 3 && aCompact === bCompact) {
                best = Math.max(best, 0.95);
                continue;
            }

            const bTokens = tokenizeForMatch(bRaw);
            if (aTokens.length === 0 || bTokens.length === 0) continue;

            const setA = new Set(aTokens);
            const setB = new Set(bTokens);
            let intersection = 0;
            for (const t of setA) {
                if (setB.has(t)) intersection++;
            }

            if (intersection > 0) {
                const dice = (2 * intersection) / (setA.size + setB.size);
                const minSize = Math.min(setA.size, setB.size);
                const coverage = intersection / minSize;

                // Alta cobertura de tokens significativos (ej. "Shambhala" vs "Shambhala Expedición al Himalaya")
                let score = dice;
                if (coverage === 1.0 && minSize >= 2) {
                    score = Math.max(score, 0.86);
                } else if (coverage === 1.0 && minSize === 1) {
                    const onlyToken = (setA.size === 1 ? aTokens[0] : bTokens[0]);
                    if (onlyToken.length >= 6) {
                        score = Math.max(score, 0.80);
                    }
                }
                best = Math.max(best, score);
            }

            // Contención de cadena solo si la corta es lo bastante distintiva (>= 6 chars)
            if (aStripped.length >= 6 && bStripped.length >= 6) {
                if (aStripped.includes(bStripped) || bStripped.includes(aStripped)) {
                    const ratio = Math.min(aStripped.length, bStripped.length) / Math.max(aStripped.length, bStripped.length);
                    if (ratio >= 0.52) {
                        best = Math.max(best, 0.74 + ratio * 0.16);
                    }
                }
            }
        }
    }

    return best;
}

function sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
}

function stripNullishDeep(value) {
    if (Array.isArray(value)) {
        return value.map(stripNullishDeep).filter(v => v !== undefined && v !== null);
    }
    if (value && typeof value === 'object') {
        const out = {};
        for (const [k, v] of Object.entries(value)) {
            if (v === undefined || v === null) continue;
            const cleaned = stripNullishDeep(v);
            if (cleaned === undefined || cleaned === null) continue;
            out[k] = cleaned;
        }
        return out;
    }
    return value;
}

function humanizeToken(raw) {
    if (!raw || typeof raw !== 'string') return null;
    const trimmed = raw.trim();
    if (!trimmed) return null;
    return trimmed
        .replace(/_/g, ' ')
        .replace(/\b\w/g, c => c.toUpperCase());
}

function cleanHtmlText(html) {
    if (!html || typeof html !== 'string') return '';
    return html
        .replace(/<[^>]*>/g, ' ')
        .replace(/&amp;/g, '&')
        .replace(/&quot;/g, '"')
        .replace(/&#039;/g, "'")
        .replace(/&lt;/g, '<')
        .replace(/&gt;/g, '>')
        .replace(/&nbsp;/g, ' ')
        .replace(/\s+/g, ' ')
        .trim();
}

function roundDecimal(val, decimals = 1) {
    if (typeof val !== 'number' || !Number.isFinite(val)) return null;
    const factor = Math.pow(10, decimals);
    return Math.round(val * factor) / factor;
}

function toFiniteNumber(val) {
    if (val === null || val === undefined || val === '') return null;
    const n = Number(val);
    return Number.isFinite(n) ? n : null;
}

function toPositiveInt(val) {
    const n = toFiniteNumber(val);
    if (n === null || n <= 0) return null;
    return Math.round(n);
}

function toNonNegativeInt(val) {
    const n = toFiniteNumber(val);
    if (n === null || n < 0) return null;
    return Math.round(n);
}

function extractMeasurementValue(measurement, expectedUnit) {
    if (measurement === null || measurement === undefined) return null;
    if (typeof measurement === 'number') return Number.isFinite(measurement) ? measurement : null;
    if (typeof measurement === 'object') {
        const val = toFiniteNumber(measurement.value);
        if (val === null) return null;
        const unit = String(measurement.unit || '').toLowerCase();
        if (!expectedUnit || !unit || unit === expectedUnit.toLowerCase()) return val;
        // Conversión defensiva si la API devolviese otra unidad
        if (expectedUnit === 'km/h' && unit === 'mph') return val * 1.60934;
        if (expectedUnit === 'km/h' && unit === 'm/s') return val * 3.6;
        if (expectedUnit === 'm' && unit === 'ft') return val * 0.3048;
        if (expectedUnit === 'cm' && unit === 'in') return val * 2.54;
        if (expectedUnit === 'cm' && unit === 'm') return val * 100;
        return val;
    }
    return null;
}

function formatOpenedDate(openedObj) {
    if (!openedObj) return null;
    if (typeof openedObj === 'string') {
        const match = openedObj.match(/^(\d{4}(?:-\d{2}(?:-\d{2})?)?)/);
        return match ? match[1] : null;
    }
    const candidate = openedObj.edtf || openedObj.earliest || null;
    if (!candidate || typeof candidate !== 'string') return null;
    const cleaned = candidate.replace(/[~?%[\]]/g, '').trim();
    const match = cleaned.match(/^(\d{4}(?:-\d{2}(?:-\d{2})?)?)/);
    return match ? match[1] : null;
}

// =========================================================================
// Cliente Coasterpedia API v1 (con rate limiting y retries)
// =========================================================================
let lastCoasterpediaCallAt = 0;
let coasterpediaAuthFailed = false;

async function coasterpediaGet(endpointPath, queryParams = {}) {
    if (!COASTERPEDIA_API_KEY || coasterpediaAuthFailed) return null;

    const url = new URL(`${COASTERPEDIA_BASE}${endpointPath}`);
    for (const [k, v] of Object.entries(queryParams)) {
        if (v !== undefined && v !== null && v !== '') {
            url.searchParams.append(k, String(v));
        }
    }

    for (let attempt = 0; attempt < 3; attempt++) {
        const waitMs = Math.max(0, MIN_COASTERPEDIA_GAP_MS - (Date.now() - lastCoasterpediaCallAt));
        if (waitMs > 0) await sleep(waitMs);
        lastCoasterpediaCallAt = Date.now();

        try {
            const res = await fetch(url.toString(), {
                headers: {
                    'Authorization': `Bearer ${COASTERPEDIA_API_KEY}`,
                    'User-Agent': USER_AGENT,
                    'Accept': 'application/json'
                }
            });

            if (res.status === 401 || res.status === 403) {
                const body = await res.text().catch(() => '');
                console.error(`[Coasterpedia] Error de autenticación HTTP ${res.status}: ${body.slice(0, 300)}`);
                coasterpediaAuthFailed = true;
                return null;
            }

            if (res.status === 429) {
                const retryAfter = parseInt(res.headers.get('retry-after') || '15', 10);
                const delayMs = Math.max(5000, (isNaN(retryAfter) ? 15 : retryAfter) * 1000);
                console.warn(`[Coasterpedia] HTTP 429 en ${endpointPath}, esperando ${Math.round(delayMs / 1000)}s...`);
                await sleep(delayMs);
                continue;
            }

            if (res.status >= 500) {
                console.warn(`[Coasterpedia] HTTP ${res.status} en ${endpointPath} (intento ${attempt + 1}/3)`);
                await sleep(2000 * (attempt + 1));
                continue;
            }

            if (res.status === 404) return null;

            if (!res.ok) {
                const body = await res.text().catch(() => '');
                console.warn(`[Coasterpedia] HTTP ${res.status} en ${endpointPath}: ${body.slice(0, 200)}`);
                return null;
            }

            return await res.json();
        } catch (err) {
            console.warn(`[Coasterpedia] Error de red en ${endpointPath} (intento ${attempt + 1}/3): ${err.message}`);
            await sleep(2000 * (attempt + 1));
        }
    }

    return null;
}

async function resolveCoasterpediaParkId(park, cachedParkId) {
    const parkOverride = OVERRIDES.parks[park.id] || {};
    if (parkOverride.coasterpediaParkId) {
        return Number(parkOverride.coasterpediaParkId);
    }
    if (cachedParkId && Number.isInteger(cachedParkId)) {
        return cachedParkId;
    }

    const queries = parkOverride.coasterpediaQueries || park.coasterpediaQueries || [park.name];
    let bestCandidate = null;
    let bestScore = -1;

    for (const q of queries) {
        const params = { q, country: park.country, limit: 25 };
        if (park.state) params.state = park.state;

        const resp = await coasterpediaGet('/parks', params);
        const candidates = (resp && Array.isArray(resp.data)) ? resp.data : [];

        for (const c of candidates) {
            const nameScore = computeNameSimilarity(queries, [c.name]);
            const statusBonus = c.status === 'operating' ? 0.15 : (c.status === 'defunct' ? -0.35 : 0);
            const total = nameScore + statusBonus;
            if (total > bestScore) {
                bestScore = total;
                bestCandidate = c;
            }
        }

        if (bestScore >= 1.1) break; // Coincidencia exacta operativa
    }

    if (bestCandidate && bestScore >= 0.70) {
        console.log(`  [${park.id}] Coasterpedia park resuelto: "${bestCandidate.name}" (id=${bestCandidate.id}, score=${bestScore.toFixed(2)})`);
        return bestCandidate.id;
    }

    console.warn(`  [${park.id}] No se pudo resolver coasterpediaParkId con seguridad (mejor=${bestCandidate ? `${bestCandidate.name}:${bestScore.toFixed(2)}` : 'ninguno'})`);
    return null;
}

async function fetchCoasterpediaAttractions(park, coasterpediaParkId) {
    if (!coasterpediaParkId || !COASTERPEDIA_API_KEY || coasterpediaAuthFailed) return [];

    // 1. Listar atracciones actuales del parque (paginado con cursor)
    const summaries = [];
    let cursor = null;
    let pageCount = 0;

    do {
        const params = { include: 'current', limit: 100 };
        if (cursor) params.cursor = cursor;
        const resp = await coasterpediaGet(`/parks/${coasterpediaParkId}/attractions`, params);
        if (!resp || !Array.isArray(resp.data)) break;
        summaries.push(...resp.data);
        cursor = resp.meta && resp.meta.next_cursor ? resp.meta.next_cursor : null;
        pageCount++;
    } while (cursor && pageCount < 10);

    // Filtrar definitivamente cerradas/desmanteladas
    const activeIds = new Set(
        summaries
            .filter(item => !INACTIVE_COASTERPEDIA_STATUSES.has(String(item.status || '').toLowerCase()))
            .map(item => item.id)
            .filter(id => Number.isInteger(id))
    );

    // Añadir cualquier coasterpediaId forzado manualmente en overrides
    const rideOverrides = OVERRIDES.attractions[park.id] || {};
    for (const ov of Object.values(rideOverrides)) {
        if (ov && Number.isInteger(ov.coasterpediaId)) {
            activeIds.add(ov.coasterpediaId);
        }
    }

    const idList = Array.from(activeIds);
    if (idList.length === 0) return [];

    // 2. Descargar fichas completas en lotes de 50 (1 sola llamada por cada 50 atracciones)
    const fullRecords = [];
    for (let i = 0; i < idList.length; i += 50) {
        const chunk = idList.slice(i, i + 50);
        const batchResp = await coasterpediaGet('/attractions', { ids: chunk.join(',') });
        if (batchResp && Array.isArray(batchResp.data)) {
            fullRecords.push(...batchResp.data);
        }
    }

    return fullRecords;
}

function getCoasterpediaNames(cp) {
    const names = [];
    if (cp.name) names.push(cp.name);
    if (cp.title && cp.title !== cp.name) names.push(cp.title);
    if (cp.history && Array.isArray(cp.history.names)) {
        for (const h of cp.history.names) {
            if (typeof h === 'string') names.push(h);
            else if (h && h.name) names.push(h.name);
        }
    }
    return names;
}

function formatCoasterpediaCategory(cp) {
    const parts = [];
    const type = String(cp.type || '').toLowerCase();
    const categories = Array.isArray(cp.categories) ? cp.categories.filter(Boolean) : [];
    const trackMaterial = cp.coaster && cp.coaster.track_material ? String(cp.coaster.track_material).toLowerCase() : null;

    if (type === 'coaster') {
        if (trackMaterial === 'wooden') parts.push('Wooden Roller Coaster');
        else if (trackMaterial === 'mixed') parts.push('Hybrid Roller Coaster');
        else parts.push('Roller Coaster');
    } else if (type === 'water_slide') {
        parts.push('Water Slide');
    } else if (cp.ride && cp.ride.dark_ride) {
        parts.push('Dark Ride');
    } else if (type === 'ride') {
        if (categories.length === 0) parts.push('Attraction');
    }

    for (const cat of categories.slice(0, 2)) {
        const cleanCat = String(cat).trim();
        if (cleanCat && !parts.some(p => p.toLowerCase().includes(cleanCat.toLowerCase()))) {
            parts.push(cleanCat);
        }
    }

    return parts.length > 0 ? parts.join(' · ') : null;
}

function formatCoasterpediaModel(cp) {
    if (!Array.isArray(cp.products) || cp.products.length === 0) return null;
    const formatted = cp.products
        .map(entry => {
            const prodName = entry && entry.product && entry.product.name ? entry.product.name.trim() : null;
            const variant = entry && entry.variant ? String(entry.variant).trim() : null;
            if (!prodName) return null;
            return variant ? `${prodName} (${variant})` : prodName;
        })
        .filter(Boolean);
    return formatted.length > 0 ? formatted.join(' / ') : null;
}

const COASTERPEDIA_UNBUILT_STATUSES = new Set(['cancelled', 'planned']);
const coasterpediaProductStatsCache = new Map(); // "productId|variantLower" -> { total, operating } | null

function extractPrimaryCoasterpediaProduct(cp) {
    if (!cp || !Array.isArray(cp.products) || cp.products.length === 0) return null;
    for (const entry of cp.products) {
        const productId = entry && entry.product && Number.isInteger(entry.product.id)
            ? entry.product.id
            : null;
        if (!productId) continue;
        const rawVariant = entry && entry.variant ? String(entry.variant).trim() : '';
        const variant = rawVariant && rawVariant.toLowerCase() !== 'custom' ? rawVariant : null;
        return { productId, variant };
    }
    return null;
}

function parseCoasterpediaModelFacets(resp) {
    const data = resp && resp.data;
    if (!data || typeof data.total !== 'number' || data.total <= 0) return null;
    const statusList = data.dimensions && Array.isArray(data.dimensions.status)
        ? data.dimensions.status
        : null;
    if (!statusList || statusList.length === 0) {
        return { total: data.total, operating: null };
    }
    let total = 0;
    let operating = 0;
    for (const item of statusList) {
        if (!item || typeof item.count !== 'number') continue;
        const statusVal = String(item.value || '').toLowerCase();
        if (COASTERPEDIA_UNBUILT_STATUSES.has(statusVal)) continue;
        total += item.count;
        if (statusVal === 'operating') {
            operating += item.count;
        }
    }
    if (total <= 0) return null;
    return {
        total: Math.max(total, operating),
        operating
    };
}

async function fetchCoasterpediaModelCounts(cp) {
    if (!COASTERPEDIA_API_KEY || coasterpediaAuthFailed) return null;
    const primary = extractPrimaryCoasterpediaProduct(cp);
    if (!primary) return null;

    const cacheKey = `${primary.productId}|${primary.variant ? primary.variant.toLowerCase() : ''}`;
    if (coasterpediaProductStatsCache.has(cacheKey)) {
        return coasterpediaProductStatsCache.get(cacheKey);
    }

    const params = { product: primary.productId };
    if (primary.variant) params.variant = primary.variant;

    let parsed = parseCoasterpediaModelFacets(await coasterpediaGet('/attractions/facets', params));

    // Si la variante específica no devolvió resultados en facets, reintentar a nivel de producto base
    if (!parsed && primary.variant) {
        const baseKey = `${primary.productId}|`;
        if (coasterpediaProductStatsCache.has(baseKey)) {
            parsed = coasterpediaProductStatsCache.get(baseKey);
        } else {
            parsed = parseCoasterpediaModelFacets(
                await coasterpediaGet('/attractions/facets', { product: primary.productId })
            );
            coasterpediaProductStatsCache.set(baseKey, parsed);
        }
    }

    coasterpediaProductStatsCache.set(cacheKey, parsed);
    return parsed;
}

function formatCoasterpediaRestraints(cp) {
    if (!Array.isArray(cp.restraints) || cp.restraints.length === 0) return null;
    const list = cp.restraints.map(humanizeToken).filter(Boolean);
    return list.length > 0 ? list.join(' · ') : null;
}

function formatCoasterpediaElements(cp) {
    const rawElements = cp.coaster && Array.isArray(cp.coaster.elements) ? cp.coaster.elements : [];
    if (rawElements.length === 0) return [];
    const out = [];
    for (const el of rawElements) {
        if (!el) continue;
        let label = el.name || el.text || '';
        label = String(label)
            .replace(/\s*\(element\)\s*$/i, '')
            .replace(/\s*\(roller coaster element\)\s*$/i, '')
            .trim();
        if (label) out.push(label);
        if (out.length >= 25) break;
    }
    return out;
}

function buildCoasterpediaTrains(cp) {
    const layouts = cp.coaster && Array.isArray(cp.coaster.trains) ? cp.coaster.trains : [];
    const layout = layouts.length > 0 ? layouts[layouts.length - 1] : null;
    const trainMfrs = cp.coaster && Array.isArray(cp.coaster.train_manufacturers)
        ? cp.coaster.train_manufacturers.map(m => m && m.name).filter(Boolean)
        : [];
    const ridersPerTrainDirect = toPositiveInt(cp.stats && cp.stats.riders_per_train);

    const count = layout ? toPositiveInt(layout.count) : null;
    const carsPerTrain = layout ? toPositiveInt(layout.cars_per_train) : null;
    const rowsPerCar = layout ? toPositiveInt(layout.rows_per_car) : null;
    const ridersPerRow = layout ? toPositiveInt(layout.riders_per_row) : null;

    let ridersPerTrain = ridersPerTrainDirect;
    if (!ridersPerTrain && carsPerTrain && rowsPerCar && ridersPerRow) {
        ridersPerTrain = carsPerTrain * rowsPerCar * ridersPerRow;
    } else if (!ridersPerTrain && !carsPerTrain && rowsPerCar && ridersPerRow && layout && layout.vehicle === 'car') {
        ridersPerTrain = rowsPerCar * ridersPerRow;
    }

    const trainManufacturer = trainMfrs.length > 0 ? trainMfrs.join(' / ') : null;

    if (!count && !carsPerTrain && !rowsPerCar && !ridersPerRow && !ridersPerTrain && !trainManufacturer) {
        return null;
    }

    return stripNullishDeep({
        count,
        carsPerTrain,
        rowsPerCar,
        ridersPerRow,
        ridersPerTrain,
        trainManufacturer
    });
}

// =========================================================================
// Cliente Wikidata SPARQL + Wikimedia Commons (fotos con atribución + fallback)
// =========================================================================
let lastWikidataCallAt = 0;
let lastCommonsCallAt = 0;

async function throttledWikidataFetch(url, accept = 'application/json') {
    const waitMs = Math.max(0, MIN_WIKIDATA_GAP_MS - (Date.now() - lastWikidataCallAt));
    if (waitMs > 0) await sleep(waitMs);
    lastWikidataCallAt = Date.now();

    const res = await fetch(url, {
        headers: {
            'User-Agent': USER_AGENT,
            'Accept': accept
        }
    });
    if (!res.ok) return null;
    return await res.json();
}

async function throttledCommonsFetch(url) {
    for (let attempt = 0; attempt < 2; attempt++) {
        const waitMs = Math.max(0, MIN_COMMONS_GAP_MS - (Date.now() - lastCommonsCallAt));
        if (waitMs > 0) await sleep(waitMs);
        lastCommonsCallAt = Date.now();

        try {
            const res = await fetch(url, {
                headers: {
                    'User-Agent': USER_AGENT,
                    'Accept': 'application/json'
                }
            });
            if (res.status === 429 && attempt === 0) {
                const retrySec = parseInt(res.headers.get('retry-after') || '3', 10);
                await sleep(Math.min(10000, Math.max(2000, retrySec * 1000)));
                continue;
            }
            if (!res.ok) return null;
            return await res.json();
        } catch (_err) {
            if (attempt === 0) {
                await sleep(800);
                continue;
            }
            return null;
        }
    }
    return null;
}

async function resolveWikidataParkId(park, cachedQid) {
    const parkOverride = OVERRIDES.parks[park.id] || {};
    if (parkOverride.wikidataParkId) return parkOverride.wikidataParkId;
    if (cachedQid && /^Q\d+$/.test(cachedQid)) return cachedQid;

    const queries = parkOverride.wikidataQueries || park.coasterpediaQueries || [park.name];

    for (const q of queries) {
        try {
            const url = `https://www.wikidata.org/w/api.php?action=wbsearchentities&search=${encodeURIComponent(q)}&language=en&format=json&limit=8&type=item`;
            const json = await throttledWikidataFetch(url);
            const results = (json && Array.isArray(json.search)) ? json.search : [];

            let best = null;
            let bestScore = -1;

            for (const r of results) {
                const desc = String(r.description || '').toLowerCase();
                const label = String(r.label || '');
                const isParkDesc = /(amusement park|theme park|funfair|pleasure beach|resort|theme|attraction)/.test(desc);
                const isWrongType = /(hotel|station|railway|song|film|album|episode|video game|company|disambiguation|neighbourhood|neighborhood|suburb|village|city|town|municipality|district)/.test(desc);
                if (isWrongType && !isParkDesc) continue;

                let score = computeNameSimilarity(queries, [label]);
                if (isParkDesc) score += 0.25;
                if (score > bestScore) {
                    bestScore = score;
                    best = r;
                }
            }

            if (best && bestScore >= 0.85) {
                console.log(`  [${park.id}] Wikidata park resuelto: "${best.label}" (${best.id}, "${best.description || ''}")`);
                return best.id;
            }
        } catch (err) {
            console.warn(`  [${park.id}] Error buscando Wikidata park (${q}): ${err.message}`);
        }
    }

    return null;
}

function isUsableRasterImage(filename) {
    if (!filename || typeof filename !== 'string') return false;
    return /\.(jpe?g|png|webp)$/i.test(filename.trim());
}

const BAD_PHOTO_FILENAME_RE = /(?:^|[\s_\-.(])(logo|logotipo|wordmark|icon|icono|symbol|emblem|badge|seal|crest|flag|map|mapa|plan|plano|layout|diagram|blueprint|schematic|chart|graph|sign|signage|cartel|letrero|plaque|placa|board|panel|menu|ticket|entrada|entrance|queue|cola|waiting|exit|salida|shop|tienda|gift|store|souvenir|restaurant|cafe|toilet|restroom|wc|parking|aparcamiento|poster|brochure|flyer|leaflet|banner|merch|merchandise|shirt|tshirt|mug|pin|medal|coin|stamp|construction|construccion|demolition|demolicion|wreck|accident|crash|fire|abandoned|ruin|concept[\s_-]?art|screenshot|render|selfie|portrait)(?:$|[\s_\-.)0-9])/i;

const BAD_PHOTO_COMPACT_RE = /(logo|wordmark|icon|mapa|plano|diagram|blueprint|ticket|poster|flyer|banner|construction|demolition)\.(jpe?g|png|webp)$/i;

const GENERIC_RIDE_KEYS = new Set([
    'carousel', 'carrousel', 'carrusel', 'train', 'tren', 'express', 'splash',
    'kids', 'playground', 'arcade', 'cinema', 'theatre', 'theater', 'show',
    'meet', 'photo', 'shop', 'ferris wheel', 'bumper cars', 'autos de choque',
    'teacups', 'tazas', 'swing', 'drop tower', 'log flume', 'rapids', 'rapidos',
    'monorail', 'skyride', 'cable car', 'teleferico', 'pirate ship', 'barco pirata',
    'haunted house', 'casa del terror', 'mirror maze', 'laberinto', '4d cinema'
]);

const RIDE_GROUP_SUBCAT_RE = /(rides|attractions|roller\s*coasters?|water\s*rides|dark\s*rides|thrill\s*rides|atracciones|monta[nñ]as?\s*rusas?|attraktionen|achterbahnen|fahrattraktionen|attracties|achtbanen|man[eè]ges|montagnes\s*russes|attrazioni|montagne\s*russe)/i;

function isGoodAttractionPhotoFilename(filename) {
    if (!isUsableRasterImage(filename)) return false;
    const clean = filename.replace(/^File:/i, '').trim();
    if (BAD_PHOTO_FILENAME_RE.test(clean)) return false;
    if (BAD_PHOTO_COMPACT_RE.test(clean)) return false;
    return true;
}

function scoreCommonsPhotoFilename(filename, rideNames = []) {
    const clean = String(filename || '').replace(/^File:/i, '').trim();
    if (!isUsableRasterImage(clean)) return -1000;
    let score = 0;
    if (!isGoodAttractionPhotoFilename(clean)) score -= 250;
    if (/\.jpe?g$/i.test(clean)) score += 12;
    else if (/\.webp$/i.test(clean)) score += 8;
    else if (/\.png$/i.test(clean)) score -= 8; // PNG suele ser logo/gráfico con más frecuencia que JPG

    if (/(panoramio|dscf?\d|img[_\s-]?\d|p10\d{4}|whatsapp|pxl_\d)/i.test(clean)) score -= 6;
    if (/(night|noche|halloween|christmas|navidad|detail|detalle|close[\s_-]?up|interior|station|estacion|queue|cola|entry|entree|view from|on[\s_-]?ride|pov)/i.test(clean)) score -= 12;
    if (/(overview|panorama|coaster|drop|loop|tower|torre|train|tren|track|corkscrew|stall|inversion|ride)/i.test(clean)) score += 8;

    if (rideNames.length > 0) {
        const stem = clean.replace(/\.[a-z0-9]+$/i, '').replace(/[_-]+/g, ' ');
        const sim = computeNameSimilarity(rideNames, [stem]);
        score += Math.round(sim * 25);
    }
    return score;
}

function scoreCommonsPhotoWithMeta(filename, meta, rideNames = []) {
    let score = scoreCommonsPhotoFilename(filename, rideNames);
    if (!meta) return score;
    if (meta.isFreeLicense === false) return -2000;

    const w = meta.width || 0;
    const h = meta.height || 0;
    if (w > 0 && h > 0) {
        if (w < 400 || h < 250) return -1500;
        const aspect = w / h;
        if (aspect >= 1.15 && aspect <= 2.15) score += 32; // Formato apaisado ideal para Hero 16:9
        else if (aspect >= 0.85 && aspect < 1.15) score += 16;
        else if (aspect >= 0.62 && aspect < 0.85) score += 6; // Vertical aceptable (torres de caída)
        else score -= 25; // Demasiado estrecho o panorámico extremo

        if (w >= 1200) score += 14;
        else if (w >= 800) score += 8;
    }
    return score;
}

function extractCommonsFilename(p18Uri) {
    if (!p18Uri || typeof p18Uri !== 'string') return null;
    const match = p18Uri.match(/Special:FilePath\/(.+)$/i);
    if (!match) return null;
    try {
        return decodeURIComponent(match[1]).replace(/_/g, ' ').trim();
    } catch (_err) {
        return match[1].replace(/_/g, ' ').trim();
    }
}

function getParkHintTokens(park) {
    const raw = [
        park.name,
        ...(park.coasterpediaQueries || []),
        ...((OVERRIDES.parks[park.id] && OVERRIDES.parks[park.id].wikidataQueries) || [])
    ];
    const genericParkWords = new Set([
        'parque', 'park', 'theme', 'amusement', 'resort', 'world', 'land', 'studios',
        'adventure', 'adventures', 'universal', 'disney', 'disneyland', 'madrid',
        'de', 'la', 'el', 'the', 'of', 'at', 'and', 'du', 'des', 'atracciones'
    ]);
    const allTokens = new Set();
    const distinctiveTokens = new Set();
    for (const s of raw) {
        const key = normalizeRideKey(s);
        if (!key) continue;
        for (const tok of key.split(' ')) {
            if (tok.length < 3) continue;
            allTokens.add(tok);
            if (!genericParkWords.has(tok)) distinctiveTokens.add(tok);
        }
    }
    if (park.parkFanPath) {
        const parts = park.parkFanPath.split('/');
        const city = normalizeRideKey(parts[parts.length - 2] || '');
        if (city && city.length >= 4) allTokens.add(city);
    }
    return {
        allTokens,
        distinctiveTokens,
        searchHint: Array.from(distinctiveTokens)[0] || park.name
    };
}

function cleanCommonsTitleForMatch(rawTitle, parkTokens) {
    let text = String(rawTitle || '')
        .replace(/^(File|Category):/i, '')
        .replace(/\.[a-z0-9]{2,5}$/i, '')
        .replace(/[_]+/g, ' ')
        .replace(/\s*-\s*panoramio.*$/i, '')
        .replace(/\s*\((?:19|20)\d{2}\)\s*/g, ' ')
        .replace(/\b(?:19|20)\d{2}\b/g, ' ')
        .replace(/\b(?:img|dscf?|pxl|p10)\s*\d+\b/gi, ' ')
        .replace(/\s*\(\d+\)\s*$/g, ' ')
        .replace(/\s+\d{1,3}$/g, ' ')
        .replace(/\s*\([^)]*(?:park|parque|resort|portaventura|warner|madrid|salou|efteling|europa|paris|orlando|florida|california|germany|spain|france|italy|belgium|netherlands|roller\s*coaster|attraction|ride)[^)]*\)\s*/gi, ' ')
        .replace(/\s+(?:at|in|en|de|a)\s+(?:parque|portaventura|warner|efteling|europa[\s-]?park|phantasialand|disneyland|universal|alton\s+towers|thorpe\s+park|gardaland|mirabilandia|heide[\s-]?park|hansa[\s-]?park|walibi|liseberg|energylandia|toverland|bobbejaanland|bellewaerde|dollywood|seaworld|busch\s+gardens|magic\s+kingdom|epcot|isla\s+m[aá]gica).*$/i, '')
        .trim();

    const baseNorm = normalizeRideKey(text);
    const variants = [];
    if (baseNorm) variants.push(baseNorm);

    if (parkTokens && parkTokens.size > 0 && baseNorm) {
        const stripped = baseNorm
            .split(' ')
            .filter(t => t && !parkTokens.has(t))
            .join(' ')
            .trim();
        if (stripped && stripped !== baseNorm && stripped.length >= 4) {
            variants.push(stripped);
        }
    }
    return variants;
}

function matchCommonsFilenameToRide(filename, rideNames, parkHint) {
    if (!isGoodAttractionPhotoFilename(filename)) return 0;
    const cleanedVariants = cleanCommonsTitleForMatch(filename, parkHint.allTokens);
    if (cleanedVariants.length === 0) return 0;

    let best = computeNameSimilarity(rideNames, cleanedVariants);

    // También comprobar contención exacta de frase o forma compacta sin espacios (ej. "BatmanGothamCityEscape.jpg")
    const rawStem = normalizeRideKey(String(filename).replace(/^File:/i, '').replace(/\.[a-z0-9]{2,5}$/i, ''));
    const rawCompact = rawStem.replace(/\s+/g, '');

    for (const rName of rideNames) {
        const rKey = normalizeRideKey(stripSponsorSuffix(rName));
        if (!rKey || rKey.length < 5 || GENERIC_RIDE_KEYS.has(rKey)) continue;

        const rTokens = tokenizeForMatch(rName);
        if (rTokens.length === 0) continue;

        const rCompact = rKey.replace(/\s+/g, '');
        if (rCompact.length >= 7 && rawCompact.includes(rCompact)) {
            best = Math.max(best, 0.90);
            continue;
        }

        const escaped = rKey.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
        if (new RegExp(`(?:^|\\s)${escaped}(?:$|\\s)`).test(rawStem)) {
            const score = rTokens.length >= 2 ? 0.88 : (rKey.length >= 7 ? 0.82 : 0.76);
            best = Math.max(best, score);
        }
    }

    return best;
}

async function fetchWikidataParkAttractions(park, wikidataParkId) {
    if (SKIP_WIKIDATA || !wikidataParkId) return { attractions: [], parkCommonsCategory: null };

    // 1 sola consulta SPARQL rápida por parque combinando:
    //  1) Vínculo directo al parque (P276/P361/P131)
    //  2) Vínculo al resort padre (ej. Shambhala/Dragon Khan -> PortAventura World)
    //  3) Vínculo a áreas temáticas hijas (ej. Klugheim -> Phantasialand)
    //  4) Proximidad geográfica <= 1.5 km alrededor de las coordenadas del parque (P625) con foto (P18)
    // Incluye además wdt:P373 (categoría de Wikimedia Commons) del item y del parque.
    const buildSparql = (includeGeoAndLands) => `
SELECT ?item ?labelEn ?labelEs ?labelLocal
       (GROUP_CONCAT(DISTINCT ?altLabel; separator="|") AS ?alts)
       (SAMPLE(?image) AS ?imageSample)
       (SAMPLE(?commonsCat) AS ?commonsCatSample)
       (SAMPLE(?parkCommonsCat) AS ?parkCommonsCatSample)
       (SAMPLE(?mfrLabel) AS ?mfrSample)
       (SAMPLE(?inception) AS ?inceptionSample)
       (SAMPLE(?height) AS ?heightSample)
       (SAMPLE(?length) AS ?lengthSample)
       (SAMPLE(?speed) AS ?speedSample)
WHERE {
  {
    ?item (wdt:P276|wdt:P361|wdt:P131) wd:${wikidataParkId} .
  } UNION {
    wd:${wikidataParkId} wdt:P361 ?resort .
    ?item (wdt:P276|wdt:P361|wdt:P131) ?resort .
  }${includeGeoAndLands ? ` UNION {
    ?area (wdt:P276|wdt:P361) wd:${wikidataParkId} .
    ?item (wdt:P276|wdt:P361) ?area .
  } UNION {
    wd:${wikidataParkId} wdt:P625 ?parkLoc .
    SERVICE wikibase:around {
      ?item wdt:P625 ?itemLoc .
      bd:serviceParam wikibase:center ?parkLoc .
      bd:serviceParam wikibase:radius "1.5" .
    }
    ?item wdt:P18 ?geoImg .
  }` : ''}
  OPTIONAL { wd:${wikidataParkId} wdt:P373 ?parkCommonsCat . }
  OPTIONAL { ?item rdfs:label ?labelEn . FILTER(LANG(?labelEn) = "en") }
  OPTIONAL { ?item rdfs:label ?labelEs . FILTER(LANG(?labelEs) = "es") }
  OPTIONAL { ?item rdfs:label ?labelLocal . FILTER(LANG(?labelLocal) IN ("ca","fr","de","nl","it","pl","sv")) }
  OPTIONAL { ?item skos:altLabel ?altLabel . FILTER(LANG(?altLabel) IN ("en","es","ca","fr","de","nl","it")) }
  OPTIONAL { ?item wdt:P18 ?image . }
  OPTIONAL { ?item wdt:P373 ?commonsCat . }
  OPTIONAL {
    ?item wdt:P176 ?mfr .
    ?mfr rdfs:label ?mfrLabel .
    FILTER(LANG(?mfrLabel) = "en")
  }
  OPTIONAL { ?item wdt:P571 ?inception . }
  OPTIONAL { ?item wdt:P2048 ?height . }
  OPTIONAL { ?item wdt:P2043 ?length . }
  OPTIONAL { ?item wdt:P2052 ?speed . }
}
GROUP BY ?item ?labelEn ?labelEs ?labelLocal
LIMIT 800
`.trim();

    try {
        let url = `https://query.wikidata.org/sparql?format=json&query=${encodeURIComponent(buildSparql(true))}`;
        let json = await throttledWikidataFetch(url, 'application/sparql-results+json');
        if (!json) {
            // Fallback ligero si la consulta ampliada excedió el tiempo de Wikidata
            url = `https://query.wikidata.org/sparql?format=json&query=${encodeURIComponent(buildSparql(false))}`;
            json = await throttledWikidataFetch(url, 'application/sparql-results+json');
        }
        const bindings = (json && json.results && Array.isArray(json.results.bindings)) ? json.results.bindings : [];

        // Agrupar por QID (un item puede aparecer en varias filas si tiene varios labelLocal)
        const byQid = new Map();
        let parkCommonsCategory = null;

        for (const row of bindings) {
            if (!parkCommonsCategory && row.parkCommonsCatSample && row.parkCommonsCatSample.value) {
                parkCommonsCategory = row.parkCommonsCatSample.value.trim();
            }

            const uri = row.item && row.item.value;
            if (!uri) continue;
            const qid = uri.split('/').pop();
            if (!qid || !/^Q\d+$/.test(qid)) continue;

            let entry = byQid.get(qid);
            if (!entry) {
                entry = {
                    wikidataId: qid,
                    names: new Set(),
                    primaryName: null,
                    imageFilename: null,
                    commonsCategory: null,
                    manufacturer: null,
                    opened: null,
                    heightM: null,
                    lengthM: null,
                    speedKmh: null
                };
                byQid.set(qid, entry);
            }

            const labelEn = row.labelEn && row.labelEn.value;
            const labelEs = row.labelEs && row.labelEs.value;
            const labelLocal = row.labelLocal && row.labelLocal.value;
            if (labelEn) {
                entry.names.add(labelEn);
                if (!entry.primaryName) entry.primaryName = labelEn;
            }
            if (labelEs) {
                entry.names.add(labelEs);
                if (!entry.primaryName) entry.primaryName = labelEs;
            }
            if (labelLocal) {
                entry.names.add(labelLocal);
                if (!entry.primaryName) entry.primaryName = labelLocal;
            }
            if (row.alts && row.alts.value) {
                for (const alt of row.alts.value.split('|')) {
                    const clean = alt.trim();
                    if (clean) entry.names.add(clean);
                }
            }

            if (!entry.imageFilename && row.imageSample && row.imageSample.value) {
                const file = extractCommonsFilename(row.imageSample.value);
                if (isUsableRasterImage(file)) entry.imageFilename = file;
            }
            if (!entry.commonsCategory && row.commonsCatSample && row.commonsCatSample.value) {
                entry.commonsCategory = row.commonsCatSample.value.trim();
            }
            if (!entry.manufacturer && row.mfrSample && row.mfrSample.value) {
                entry.manufacturer = row.mfrSample.value.trim();
            }
            if (!entry.opened && row.inceptionSample && row.inceptionSample.value) {
                entry.opened = formatOpenedDate(row.inceptionSample.value);
            }
            if (entry.heightM === null && row.heightSample && row.heightSample.value) {
                const h = toFiniteNumber(row.heightSample.value);
                if (h !== null && h > 0 && h < 250) entry.heightM = roundDecimal(h, 1);
            }
            if (entry.lengthM === null && row.lengthSample && row.lengthSample.value) {
                const l = toFiniteNumber(row.lengthSample.value);
                if (l !== null && l > 0 && l < 10000) entry.lengthM = roundDecimal(l, 1);
            }
            if (entry.speedKmh === null && row.speedSample && row.speedSample.value) {
                const s = toFiniteNumber(row.speedSample.value);
                if (s !== null && s > 0 && s < 300) entry.speedKmh = roundDecimal(s, 1);
            }
        }

        const attractions = Array.from(byQid.values())
            .filter(e => e.names.size > 0)
            .map(e => ({ ...e, names: Array.from(e.names) }));

        return { attractions, parkCommonsCategory };
    } catch (err) {
        console.warn(`  [${park.id}] Error consultando Wikidata SPARQL: ${err.message}`);
        return { attractions: [], parkCommonsCategory: null };
    }
}

async function fetchCommonsCategoryMembers(categoryName, cmtype = 'file|subcat', limit = 500) {
    if (!categoryName) return { files: [], subcats: [] };
    const cleanCat = String(categoryName).replace(/^Category:/i, '').trim();
    if (!cleanCat) return { files: [], subcats: [] };

    const url = `https://commons.wikimedia.org/w/api.php?action=query&list=categorymembers&cmtitle=${encodeURIComponent(`Category:${cleanCat}`)}&cmtype=${encodeURIComponent(cmtype)}&cmlimit=${limit}&format=json`;
    const json = await throttledCommonsFetch(url);
    const members = (json && json.query && Array.isArray(json.query.categorymembers))
        ? json.query.categorymembers
        : [];

    const files = [];
    const subcats = [];
    for (const m of members) {
        if (!m || !m.title) continue;
        if (m.ns === 6) {
            const fname = m.title.replace(/^File:/i, '').trim();
            if (isGoodAttractionPhotoFilename(fname)) files.push(fname);
        } else if (m.ns === 14) {
            const cname = m.title.replace(/^Category:/i, '').trim();
            if (cname) subcats.push(cname);
        }
    }
    return { files, subcats };
}

/**
 * Obtiene en 1-5 peticiones el árbol ligero de Wikimedia Commons de un parque:
 * archivos directos de su categoría + subcategorías de atracciones (1 nivel).
 */
async function fetchParkCommonsCatalog(park, wdParkCommonsCat) {
    if (SKIP_WIKIDATA) return { directFiles: [], rideSubcats: [], rootCategory: null };

    const parkOverride = OVERRIDES.parks[park.id] || {};
    const candidates = Array.from(new Set([
        parkOverride.commonsCategory,
        wdParkCommonsCat,
        park.name,
        ...(park.coasterpediaQueries || [])
    ].filter(Boolean)));

    let rootCategory = null;
    let rootMembers = { files: [], subcats: [] };

    for (const cat of candidates.slice(0, 3)) {
        const res = await fetchCommonsCategoryMembers(cat, 'file|subcat', 500);
        if (res.files.length > 0 || res.subcats.length > 0) {
            rootCategory = cat;
            rootMembers = res;
            break;
        }
    }

    if (!rootCategory) return { directFiles: [], rideSubcats: [], rootCategory: null };

    const directFilesSet = new Set(rootMembers.files);
    const rideSubcatsSet = new Set(rootMembers.subcats);

    // Expandir hasta 4 subcategorías agrupadoras (ej. "Rides at ...", "Roller coasters at ...", "Atracciones de ...")
    const groupSubcats = rootMembers.subcats
        .filter(c => RIDE_GROUP_SUBCAT_RE.test(c))
        .slice(0, 4);

    for (const groupCat of groupSubcats) {
        const sub = await fetchCommonsCategoryMembers(groupCat, 'file|subcat', 500);
        sub.files.forEach(f => directFilesSet.add(f));
        sub.subcats.forEach(c => rideSubcatsSet.add(c));
    }

    return {
        rootCategory,
        directFiles: Array.from(directFilesSet),
        rideSubcats: Array.from(rideSubcatsSet)
    };
}

/**
 * Búsqueda estricta en Wikimedia Commons (Nivel 4) solo para atracciones prioritarias
 * sin foto tras Wikidata P18, P373 y categorías del parque.
 */
async function searchCommonsFilesForRide(rideNames, parkHint) {
    const primary = rideNames.find(n => {
        const k = normalizeRideKey(stripSponsorSuffix(n));
        return k.length >= 5 && !GENERIC_RIDE_KEYS.has(k);
    });
    if (!primary) return [];

    const cleanPrimary = stripSponsorSuffix(primary).replace(/["']/g, '').trim();
    const query = `"${cleanPrimary}" ${parkHint.searchHint}`;
    const url = `https://commons.wikimedia.org/w/api.php?action=query&list=search&srnamespace=6&srlimit=8&format=json&srsearch=${encodeURIComponent(query)}`;
    const json = await throttledCommonsFetch(url);
    const results = (json && json.query && Array.isArray(json.query.search)) ? json.query.search : [];

    const primaryTokens = tokenizeForMatch(primary);
    const needsParkContext = primaryTokens.length < 2;

    const scored = [];
    for (const item of results) {
        if (!item || !item.title) continue;
        const filename = item.title.replace(/^File:/i, '').trim();
        const nameScore = matchCommonsFilenameToRide(filename, rideNames, parkHint);
        if (nameScore < 0.80) continue;

        if (needsParkContext) {
            const combined = normalizeRideKey(`${filename} ${cleanHtmlText(item.snippet || '')}`);
            const hasParkEvidence = Array.from(parkHint.allTokens).some(tok =>
                tok.length >= 4 && combined.includes(tok)
            );
            if (!hasParkEvidence) continue;
        }

        scored.push({
            filename,
            rank: nameScore * 100 + scoreCommonsPhotoFilename(filename, rideNames)
        });
    }

    scored.sort((a, b) => b.rank - a.rank);
    return scored.slice(0, 3).map(s => s.filename);
}

async function fetchCommonsMetadataBatch(filenames) {
    const result = new Map();
    const unique = Array.from(new Set(filenames.filter(Boolean)));
    if (unique.length === 0) return result;

    // Wikimedia Commons admite hasta 50 títulos por petición (extmetadata + dimensiones en 1 sola llamada)
    for (let i = 0; i < unique.length; i += 50) {
        const chunk = unique.slice(i, i + 50);
        const titles = chunk.map(f => `File:${f}`).join('|');
        const url = `https://commons.wikimedia.org/w/api.php?action=query&prop=imageinfo&iiprop=extmetadata|size&format=json&titles=${encodeURIComponent(titles)}`;

        try {
            const json = await throttledCommonsFetch(url);
            const pages = (json && json.query && json.query.pages) ? Object.values(json.query.pages) : [];
            const normalizedMap = new Map();
            if (json && json.query && Array.isArray(json.query.normalized)) {
                for (const n of json.query.normalized) {
                    normalizedMap.set(n.to, n.from);
                }
            }

            for (const page of pages) {
                if (!page || !page.title || page.missing !== undefined) continue;
                const info = Array.isArray(page.imageinfo) ? page.imageinfo[0] : null;
                const meta = info && info.extmetadata ? info.extmetadata : {};
                const rawArtist = meta.Artist && meta.Artist.value ? cleanHtmlText(meta.Artist.value) : '';
                const rawLicense = meta.LicenseShortName && meta.LicenseShortName.value ? cleanHtmlText(meta.LicenseShortName.value) : '';
                const nonFreeFlag = meta.NonFree && String(meta.NonFree.value || '').toLowerCase() === 'true';
                const isRestricted = nonFreeFlag || /(fair\s*use|non[\s-]?free|all\s*rights\s*reserved|copyrighted)/i.test(rawLicense);

                const artist = rawArtist.length > 60 ? `${rawArtist.slice(0, 57)}...` : rawArtist;
                let attribution = 'Wikimedia Commons';
                if (artist && rawLicense) attribution = `${artist} · Wikimedia Commons (${rawLicense})`;
                else if (artist) attribution = `${artist} · Wikimedia Commons`;
                else if (rawLicense) attribution = `Wikimedia Commons (${rawLicense})`;

                const entry = {
                    attribution,
                    width: info && Number.isFinite(info.width) ? info.width : 0,
                    height: info && Number.isFinite(info.height) ? info.height : 0,
                    isFreeLicense: !isRestricted
                };

                const cleanTitle = page.title.replace(/^File:/i, '').trim();
                result.set(cleanTitle.toLowerCase(), entry);

                const originalTitle = normalizedMap.get(page.title);
                if (originalTitle) {
                    result.set(originalTitle.replace(/^File:/i, '').trim().toLowerCase(), entry);
                }
            }
        } catch (err) {
            console.warn(`  Aviso Wikimedia Commons metadata: ${err.message}`);
        }
    }

    return result;
}

function buildCommonsImageUrl(filename) {
    if (!filename) return null;
    const encoded = encodeURIComponent(filename.replace(/\s+/g, '_'));
    return `https://commons.wikimedia.org/wiki/Special:FilePath/${encoded}?width=960`;
}

// =========================================================================
// Lectura de catálogo maestro del parque (ThemeParks.wiki / Isla Mágica / park.fan)
// =========================================================================
async function fetchParkMasterAttractions(park) {
    if (park.type === 'ISLA_MAGICA') {
        try {
            const res = await fetch('https://www.islamagica.es/wp-json/im/v1/attractions', {
                headers: { 'User-Agent': USER_AGENT, 'Accept': 'application/json' }
            });
            if (!res.ok) return [];
            const json = await res.json();
            const list = Array.isArray(json) ? json : (json.attractions || []);
            return list
                .map(a => {
                    const name = String(a.nombre || a.name || '').trim();
                    const key = normalizeRideKey(name);
                    if (!key) return null;
                    return {
                        entityId: a.id != null ? String(a.id) : null,
                        name,
                        key
                    };
                })
                .filter(Boolean);
        } catch (err) {
            console.warn(`  [${park.id}] Error leyendo Isla Mágica API: ${err.message}`);
            return [];
        }
    }

    try {
        const res = await fetch(`https://api.themeparks.wiki/v1/entity/${park.entityId}/children`, {
            headers: { 'User-Agent': USER_AGENT, 'Accept': 'application/json' }
        });
        if (!res.ok) return [];
        const json = await res.json();
        const children = Array.isArray(json.children) ? json.children : [];
        return children
            .filter(c => c && c.entityType === 'ATTRACTION' && c.name)
            .map(c => ({
                entityId: c.id || null,
                name: String(c.name).trim(),
                key: normalizeRideKey(c.name)
            }))
            .filter(c => c.key.length > 0);
    } catch (err) {
        console.warn(`  [${park.id}] Error leyendo ThemeParks.wiki /children: ${err.message}`);
        return [];
    }
}

async function fetchParkFanAttractionList(park) {
    if (!PARK_FAN_API_KEY || !park.parkFanPath) return [];
    const headers = {
        'x-api-key': PARK_FAN_API_KEY,
        'User-Agent': USER_AGENT,
        'Accept': 'application/json'
    };

    const extractItems = json => {
        if (!json) return [];
        if (Array.isArray(json)) return json;
        if (Array.isArray(json.attractions)) return json.attractions;
        if (Array.isArray(json.data)) return json.data;
        if (json.data && Array.isArray(json.data.attractions)) return json.data.attractions;
        return [];
    };

    // Probar endpoint raíz del parque primero y caer a /attractions si hace falta (igual que Fase 6)
    const endpoints = [`/${park.parkFanPath}`, `/${park.parkFanPath}/attractions`];
    for (const ep of endpoints) {
        try {
            const res = await fetch(`https://api.park.fan${ep}`, { headers });
            if (!res.ok) continue;
            const json = await res.json();
            const list = extractItems(json)
                .map(a => ({
                    slug: a && a.slug ? String(a.slug).trim() : null,
                    name: a && a.name ? String(a.name).trim() : '',
                    land: (a && (a.land || a.area)) || null
                }))
                .filter(a => a.slug && a.name);
            if (list.length > 0) return list;
        } catch (_err) {
            // Probar siguiente endpoint
        }
    }
    return [];
}

// =========================================================================
// Motor de emparejamiento 1:1 (greedy por mejor puntuación + overrides)
// =========================================================================
function assignBestMatches(anchors, candidates, getAnchorNames, getCandidateNames, getForcedCandidateId, getCandidateId, minScore = 0.72) {
    const matchedByAnchorIdx = new Map();
    const usedCandidateIds = new Set();

    // 1. Overrides explícitos primero
    const candidateById = new Map();
    for (const c of candidates) {
        const cid = getCandidateId(c);
        if (cid !== null && cid !== undefined) candidateById.set(String(cid), c);
    }

    anchors.forEach((anchor, idx) => {
        const forcedId = getForcedCandidateId(anchor);
        if (forcedId !== null && forcedId !== undefined) {
            const found = candidateById.get(String(forcedId));
            if (found) {
                matchedByAnchorIdx.set(idx, found);
                usedCandidateIds.add(String(getCandidateId(found)));
            }
        }
    });

    // 2. Puntuar todos los pares restantes y asignar de mayor a menor similitud sin colisiones
    const pairs = [];
    anchors.forEach((anchor, idx) => {
        if (matchedByAnchorIdx.has(idx)) return;
        const aNames = getAnchorNames(anchor);
        for (const cand of candidates) {
            const cid = String(getCandidateId(cand));
            if (usedCandidateIds.has(cid)) continue;
            const score = computeNameSimilarity(aNames, getCandidateNames(cand));
            if (score >= minScore) {
                pairs.push({ idx, cand, cid, score });
            }
        }
    });

    pairs.sort((a, b) => b.score - a.score);

    for (const pair of pairs) {
        if (matchedByAnchorIdx.has(pair.idx)) continue;
        if (usedCandidateIds.has(pair.cid)) continue;
        matchedByAnchorIdx.set(pair.idx, pair.cand);
        usedCandidateIds.add(pair.cid);
    }

    return { matchedByAnchorIdx, usedCandidateIds };
}

// =========================================================================
// Consolidación de ficha técnica por atracción (esquema exacto Android)
// =========================================================================
function buildAttractionRecord({ tpRide, cp, wd, pf, override, resolvedImageFilename, commonsMeta, modelCounts }) {
    const name = (tpRide && tpRide.name) || (cp && cp.name) || (wd && wd.primaryName) || (pf && pf.name) || '';
    const canonicalKey = normalizeRideKey(name);
    if (!canonicalKey) return null;

    const aliasSet = new Set();
    const addAlias = val => {
        if (!val || typeof val !== 'string') return;
        const clean = val.trim();
        if (clean && normalizeRideKey(clean) !== canonicalKey) {
            aliasSet.add(clean);
        }
    };

    if (tpRide) addAlias(tpRide.name);
    if (cp) getCoasterpediaNames(cp).forEach(addAlias);
    if (wd && Array.isArray(wd.names)) wd.names.forEach(addAlias);
    if (pf) {
        addAlias(pf.name);
        if (pf.slug) addAlias(pf.slug.replace(/-/g, ' '));
    }
    if (override && Array.isArray(override.aliases)) {
        override.aliases.forEach(addAlias);
    }

    // Estadísticas técnicas (Coasterpedia prioritario, Wikidata como respaldo)
    const cpStats = (cp && cp.stats) || {};
    const speedKmh = roundDecimal(extractMeasurementValue(cpStats.speed, 'km/h'), 1)
        ?? (wd ? wd.speedKmh : null);
    const heightM = roundDecimal(extractMeasurementValue(cpStats.height, 'm'), 1)
        ?? (wd ? wd.heightM : null);
    const dropM = roundDecimal(extractMeasurementValue(cpStats.drop, 'm'), 1);
    const lengthM = roundDecimal(extractMeasurementValue(cpStats.length, 'm'), 1)
        ?? (wd ? wd.lengthM : null);

    let inversions = null;
    if (cpStats.inversions && typeof cpStats.inversions === 'object') {
        inversions = toNonNegativeInt(cpStats.inversions.track ?? cpStats.inversions.rider);
    } else if (typeof cpStats.inversions === 'number') {
        inversions = toNonNegativeInt(cpStats.inversions);
    }

    const maxAngleDeg = roundDecimal(toFiniteNumber(cpStats.max_angle), 1);
    const gForce = roundDecimal(toFiniteNumber(cpStats.g_force), 1);
    const durationSec = toPositiveInt(extractMeasurementValue(cpStats.duration, 's'));
    const capacityPerHour = toPositiveInt(cpStats.riders_per_hour);
    const tracks = toPositiveInt(cpStats.tracks);

    const statsObj = stripNullishDeep({
        speedKmh,
        heightM,
        dropM,
        lengthM,
        inversions,
        maxAngleDeg,
        gForce,
        durationSec,
        capacityPerHour,
        tracks
    });

    // Restricciones de altura
    const cpRestr = (cp && cp.restrictions) || {};
    const minHeightCm = toPositiveInt(extractMeasurementValue(cpRestr.min_height, 'cm'));
    const maxHeightCm = toPositiveInt(extractMeasurementValue(cpRestr.max_height, 'cm'));

    // Fabricante, modelo, fecha, área, categoría
    const cpMfrs = cp && Array.isArray(cp.manufacturers)
        ? cp.manufacturers.map(m => m && m.name).filter(Boolean)
        : [];
    const manufacturer = (cpMfrs.length > 0 ? cpMfrs.join(' / ') : null)
        || (wd && wd.manufacturer)
        || null;
    const model = cp ? formatCoasterpediaModel(cp) : null;
    const opened = (cp && cp.dates && formatOpenedDate(cp.dates.opened))
        || (wd && wd.opened)
        || null;
    const area = (cp && cp.location && cp.location.area && cp.location.area.section)
        || (pf && pf.land)
        || null;
    const category = cp ? formatCoasterpediaCategory(cp) : null;
    const restraints = cp ? formatCoasterpediaRestraints(cp) : null;
    const propulsion = cp && cp.coaster && cp.coaster.propulsion ? humanizeToken(cp.coaster.propulsion) : null;
    const trackMaterial = cp && cp.coaster && cp.coaster.track_material ? humanizeToken(cp.coaster.track_material) : null;
    const trains = cp ? buildCoasterpediaTrains(cp) : null;
    const elements = cp ? formatCoasterpediaElements(cp) : [];

    // Imagen Hero + atribución (override manual > mejor foto resuelta en Wikimedia Commons)
    let imageUrl = (override && override.imageUrl) || null;
    let imageAttribution = (override && override.imageAttribution) || null;
    const finalImageFile = resolvedImageFilename || (wd && wd.imageFilename) || null;
    if (!imageUrl && finalImageFile) {
        const metaEntry = commonsMeta.get(finalImageFile.toLowerCase());
        if (!metaEntry || metaEntry.isFreeLicense !== false) {
            imageUrl = buildCommonsImageUrl(finalImageFile);
            imageAttribution = (metaEntry && metaEntry.attribution) || 'Wikimedia Commons';
        }
    }

    const sources = [];
    if (cp) sources.push('coasterpedia');
    if (wd) sources.push('wikidata');
    else if (imageUrl && !(override && override.imageUrl)) sources.push('wikimedia');
    const source = sources.length > 0 ? sources.join('+') : (pf ? 'park.fan' : null);

    // No guardar stubs vacíos sin ningún dato técnico, foto ni slug útil
    const hasUsefulData = Boolean(
        cp ||
        imageUrl ||
        manufacturer ||
        opened ||
        Object.keys(statsObj).length > 0 ||
        (pf && pf.slug) ||
        (override && override.parkFanSlug)
    );
    if (!hasUsefulData) return null;

    const record = stripNullishDeep({
        coasterpediaId: cp ? cp.id : null,
        wikidataId: wd ? wd.wikidataId : null,
        parkFanSlug: (override && override.parkFanSlug) || (pf && pf.slug) || null,
        themeParksEntityId: (tpRide && tpRide.entityId) || null,
        name,
        aliases: Array.from(aliasSet).slice(0, 12),
        category,
        area,
        opened,
        manufacturer,
        model,
        modelTotalCount: modelCounts && Number.isInteger(modelCounts.total) && modelCounts.total > 0 ? modelCounts.total : null,
        modelOperatingCount: modelCounts && Number.isInteger(modelCounts.operating) && modelCounts.operating >= 0 ? modelCounts.operating : null,
        restraints,
        propulsion,
        trackMaterial,
        minHeightCm,
        maxHeightCm,
        imageUrl,
        imageAttribution,
        source,
        stats: Object.keys(statsObj).length > 0 ? statsObj : undefined,
        trains: trains || undefined,
        elements: elements.length > 0 ? elements : undefined
    });

    return { canonicalKey, record };
}

function buildAttributionHeader(hasCoasterpedia, hasWikidata) {
    const parts = [];
    if (hasCoasterpedia) parts.push('Coasterpedia (CC BY-SA 4.0)');
    if (hasWikidata) parts.push('Wikidata (CC0) & Wikimedia Commons');
    return parts.length > 0 ? `Data from ${parts.join(' · ')}` : null;
}

// =========================================================================
// Procesamiento por parque
// =========================================================================
async function processPark(park) {
    // 1. Leer IDs ya cacheados en Firestore si existe el documento
    let cachedCoasterpediaParkId = null;
    let cachedWikidataParkId = null;
    if (!DRY_RUN && db) {
        try {
            const snap = await db.collection('park_attraction_specs').doc(park.id).get();
            if (snap.exists) {
                const existing = snap.data() || {};
                if (Number.isInteger(existing.coasterpediaParkId)) {
                    cachedCoasterpediaParkId = existing.coasterpediaParkId;
                }
                if (typeof existing.wikidataParkId === 'string' && (existing.statsSummary?.matchedWikidata || 0) > 0) {
                    cachedWikidataParkId = existing.wikidataParkId;
                }
            }
        } catch (_err) {
            // Continuar normalmente
        }
    }

    // 2. Obtener catálogo maestro del parque (ThemeParks.wiki / Isla Mágica) y slugs opcionales de park.fan
    const [tpAttractions, pfAttractions] = await Promise.all([
        fetchParkMasterAttractions(park),
        fetchParkFanAttractionList(park)
    ]);

    // 3. Consultar Coasterpedia API v1 (si hay clave configurada)
    let coasterpediaParkId = null;
    let cpAttractions = [];
    if (COASTERPEDIA_API_KEY && !coasterpediaAuthFailed) {
        coasterpediaParkId = await resolveCoasterpediaParkId(park, cachedCoasterpediaParkId);
        if (coasterpediaParkId) {
            cpAttractions = await fetchCoasterpediaAttractions(park, coasterpediaParkId);
        }
    }

    // 4. Consultar Wikidata SPARQL (1 petición por parque: atracciones + categoría Commons P373 del parque)
    let wikidataParkId = null;
    let wdAttractions = [];
    let wdParkCommonsCat = null;
    if (!SKIP_WIKIDATA) {
        wikidataParkId = await resolveWikidataParkId(park, cachedWikidataParkId);
        if (wikidataParkId) {
            const wdResult = await fetchWikidataParkAttractions(park, wikidataParkId);
            wdAttractions = wdResult.attractions;
            wdParkCommonsCat = wdResult.parkCommonsCategory;
        }
    }

    const parkRideOverrides = OVERRIDES.attractions[park.id] || {};
    const getAnchorNames = anchor => {
        const ov = parkRideOverrides[anchor.key];
        const list = [anchor.name];
        if (ov && Array.isArray(ov.aliases)) list.push(...ov.aliases);
        return list;
    };

    // 5. Emparejar anclas de ThemeParks.wiki contra Coasterpedia, Wikidata y park.fan
    const cpMatch = assignBestMatches(
        tpAttractions,
        cpAttractions,
        getAnchorNames,
        getCoasterpediaNames,
        anchor => (parkRideOverrides[anchor.key] && parkRideOverrides[anchor.key].coasterpediaId) || null,
        c => c.id,
        0.72
    );

    const wdMatch = assignBestMatches(
        tpAttractions,
        wdAttractions,
        anchor => {
            const list = getAnchorNames(anchor);
            const idx = tpAttractions.indexOf(anchor);
            const cp = cpMatch.matchedByAnchorIdx.get(idx);
            if (cp) list.push(...getCoasterpediaNames(cp));
            return list;
        },
        w => w.names,
        anchor => (parkRideOverrides[anchor.key] && parkRideOverrides[anchor.key].wikidataId) || null,
        w => w.wikidataId,
        0.74
    );

    const pfMatch = assignBestMatches(
        tpAttractions,
        pfAttractions,
        getAnchorNames,
        p => [p.name, p.slug.replace(/-/g, ' ')],
        anchor => (parkRideOverrides[anchor.key] && parkRideOverrides[anchor.key].parkFanSlug) || null,
        p => p.slug,
        0.72
    );

    // 6. Resolución de fotos en 4 niveles:
    //    Nivel 1: Wikidata P18
    //    Nivel 2: Wikidata P373 (categoría Commons de la atracción)
    //    Nivel 3: Categoría Commons del parque (subcategorías de atracciones + archivos directos)
    //    Nivel 4: Búsqueda estricta en Commons (solo atracciones prioritarias aún sin foto)
    const unmatchedCp = cpAttractions.filter(cp => !cpMatch.usedCandidateIds.has(String(cp.id)));
    const unmatchedWd = wdAttractions.filter(wd => !wdMatch.usedCandidateIds.has(String(wd.wikidataId)));
    const extraWdMatch = assignBestMatches(
        unmatchedCp,
        unmatchedWd,
        getCoasterpediaNames,
        w => w.names,
        () => null,
        w => w.wikidataId,
        0.78
    );

    const parkHint = getParkHintTokens(park);
    const slotCandidates = new Map(); // slotKey -> { rideNames, p18File, fallbackFiles: string[] }
    const slotsNeedingFallback = [];

    const registerPhotoSlot = (slotKey, { rideNames, cp, wd, override }) => {
        if (override && override.imageUrl) return;
        const p18File = (wd && wd.imageFilename) || null;
        const p18IsClean = Boolean(p18File && isGoodAttractionPhotoFilename(p18File));
        const slot = {
            slotKey,
            rideNames: Array.from(new Set(rideNames.filter(Boolean))),
            cp,
            wd,
            override,
            p18File,
            p18IsClean,
            fallbackFiles: []
        };
        slotCandidates.set(slotKey, slot);
        if (!p18IsClean) {
            slotsNeedingFallback.push(slot);
        }
    };

    tpAttractions.forEach((tpRide, idx) => {
        const cp = cpMatch.matchedByAnchorIdx.get(idx) || null;
        const wd = wdMatch.matchedByAnchorIdx.get(idx) || null;
        const override = parkRideOverrides[tpRide.key] || null;
        const rideNames = [
            ...getAnchorNames(tpRide),
            ...(cp ? getCoasterpediaNames(cp) : []),
            ...(wd && Array.isArray(wd.names) ? wd.names : [])
        ];
        registerPhotoSlot(`tp:${idx}`, { rideNames, cp, wd, override });
    });

    unmatchedCp.forEach((cp, idx) => {
        const wd = extraWdMatch.matchedByAnchorIdx.get(idx) || null;
        const rideNames = [
            ...getCoasterpediaNames(cp),
            ...(wd && Array.isArray(wd.names) ? wd.names : [])
        ];
        registerPhotoSlot(`extra:${idx}`, { rideNames, cp, wd, override: null });
    });

    if (!SKIP_WIKIDATA && slotsNeedingFallback.length > 0) {
        const commonsCatalog = await fetchParkCommonsCatalog(park, wdParkCommonsCat);
        const categoryFilesCache = new Map();
        let subcatFetches = 0;

        const getCategoryTopFiles = async (catName, rideNames) => {
            const cacheKey = String(catName).toLowerCase();
            let files = categoryFilesCache.get(cacheKey);
            if (!files) {
                if (subcatFetches >= MAX_RIDE_SUBCAT_FETCHES_PER_PARK) return [];
                subcatFetches++;
                const members = await fetchCommonsCategoryMembers(catName, 'file', 30);
                files = members.files;
                categoryFilesCache.set(cacheKey, files);
            }
            return files
                .map(f => ({ f, s: scoreCommonsPhotoFilename(f, rideNames) }))
                .sort((a, b) => b.s - a.s)
                .slice(0, 5)
                .map(x => x.f);
        };

        // Pre-limpiar subcategorías del parque (descartando categorías agrupadoras genéricas)
        const rideSubcatEntries = commonsCatalog.rideSubcats
            .filter(c => !RIDE_GROUP_SUBCAT_RE.test(c))
            .map(c => ({
                cat: c,
                variants: cleanCommonsTitleForMatch(c, parkHint.allTokens)
            }))
            .filter(e => e.variants.length > 0);

        // Nivel 2 (Wikidata P373) y Nivel 3a (subcategorías de atracción del parque)
        for (const slot of slotsNeedingFallback) {
            let matchedCat = (slot.wd && slot.wd.commonsCategory) || null;
            if (!matchedCat && rideSubcatEntries.length > 0) {
                let bestCat = null;
                let bestScore = 0;
                for (const entry of rideSubcatEntries) {
                    const sim = computeNameSimilarity(slot.rideNames, entry.variants);
                    if (sim >= 0.78 && sim > bestScore) {
                        bestScore = sim;
                        bestCat = entry.cat;
                    }
                }
                matchedCat = bestCat;
            }
            if (matchedCat) {
                const topFiles = await getCategoryTopFiles(matchedCat, slot.rideNames);
                if (topFiles.length > 0) {
                    slot.fallbackFiles.push(...topFiles);
                }
            }
        }

        // Nivel 3b: archivos directos dentro de la categoría del parque (ej. File:La Lanzadera.JPG)
        if (commonsCatalog.directFiles.length > 0) {
            for (const slot of slotsNeedingFallback) {
                if (slot.fallbackFiles.length > 0) continue;
                const matchedDirect = [];
                for (const file of commonsCatalog.directFiles) {
                    const score = matchCommonsFilenameToRide(file, slot.rideNames, parkHint);
                    if (score >= 0.80) {
                        matchedDirect.push({
                            file,
                            rank: score * 100 + scoreCommonsPhotoFilename(file, slot.rideNames)
                        });
                    }
                }
                if (matchedDirect.length > 0) {
                    matchedDirect.sort((a, b) => b.rank - a.rank);
                    slot.fallbackFiles.push(...matchedDirect.slice(0, 3).map(m => m.file));
                }
            }
        }

        // Nivel 4: búsqueda estricta en Commons solo para atracciones prioritarias aún sin foto
        const remainingForSearch = slotsNeedingFallback
            .filter(slot => slot.fallbackFiles.length === 0 && !slot.p18File)
            .map(slot => {
                let priority = 0;
                if (slot.override) priority += 100;
                if (slot.cp) {
                    priority += 50;
                    const cpStats = slot.cp.stats || {};
                    if (cpStats.height || cpStats.speed || cpStats.inversions) priority += 20;
                }
                if (slot.wd) priority += 15;
                const primaryKey = normalizeRideKey(stripSponsorSuffix(slot.rideNames[0] || ''));
                if (primaryKey.length >= 6 && !GENERIC_RIDE_KEYS.has(primaryKey)) priority += 5;
                return { slot, priority };
            })
            .filter(x => x.priority >= 5)
            .sort((a, b) => b.priority - a.priority)
            .slice(0, MAX_COMMONS_SEARCHES_PER_PARK);

        for (const { slot } of remainingForSearch) {
            const searched = await searchCommonsFilesForRide(slot.rideNames, parkHint);
            if (searched.length > 0) {
                slot.fallbackFiles.push(...searched);
            }
        }
    }

    // Batch único de metadatos (artista, licencia, dimensiones) para todas las fotos candidatas
    const allImageFilenames = [];
    for (const slot of slotCandidates.values()) {
        if (slot.p18File) allImageFilenames.push(slot.p18File);
        for (const f of slot.fallbackFiles) allImageFilenames.push(f);
    }
    const commonsMeta = await fetchCommonsMetadataBatch(allImageFilenames);

    const pickFinalImageForSlot = slotKey => {
        const slot = slotCandidates.get(slotKey);
        if (!slot) return { filename: null, fromFallback: false };

        // Si Nivel 1 (Wikidata P18) ya es una foto limpia y libre, conservarla siempre
        if (slot.p18File && slot.p18IsClean) {
            const p18Meta = commonsMeta.get(slot.p18File.toLowerCase());
            if (!p18Meta || p18Meta.isFreeLicense !== false) {
                return { filename: slot.p18File, fromFallback: false };
            }
        }

        // Elegir la mejor candidata validada de Niveles 2-4
        let bestFallback = null;
        let bestScore = -500;
        for (const f of slot.fallbackFiles) {
            const meta = commonsMeta.get(f.toLowerCase());
            const score = scoreCommonsPhotoWithMeta(f, meta, slot.rideNames);
            if (score > bestScore) {
                bestScore = score;
                bestFallback = f;
            }
        }
        if (bestFallback) {
            return { filename: bestFallback, fromFallback: true };
        }

        // Respaldo final: si P18 existía (aunque fuese logo/PNG) y es libre, no perderlo
        if (slot.p18File) {
            const p18Meta = commonsMeta.get(slot.p18File.toLowerCase());
            if (!p18Meta || p18Meta.isFreeLicense !== false) {
                return { filename: slot.p18File, fromFallback: false };
            }
        }
        return { filename: null, fromFallback: false };
    };

    // 6b. Resolver conteo mundial por modelo (Totales / Operativas en Coasterpedia, cacheado entre parques)
    const modelCountsByCpId = new Map();
    if (COASTERPEDIA_API_KEY && !coasterpediaAuthFailed) {
        const cpRecordsToCount = [];
        tpAttractions.forEach((_, idx) => {
            const cp = cpMatch.matchedByAnchorIdx.get(idx);
            if (cp) cpRecordsToCount.push(cp);
        });
        unmatchedCp.forEach(cp => {
            if (cp) cpRecordsToCount.push(cp);
        });
        for (const cp of cpRecordsToCount) {
            if (modelCountsByCpId.has(cp.id)) continue;
            const counts = await fetchCoasterpediaModelCounts(cp);
            if (counts) modelCountsByCpId.set(cp.id, counts);
        }
    }

    // 7. Construir el mapa final de atracciones
    const attractionsMap = {};
    let matchedCoasterpedia = 0;
    let matchedWikidata = 0;
    let matchedImages = 0;
    let wdImages = 0;
    let commonsFallbackImages = 0;
    let matchedParkFan = 0;
    let hasAnyCoasterpedia = false;
    let hasAnyWikidata = false;
    const unmatchedTpNames = [];

    tpAttractions.forEach((tpRide, idx) => {
        const cp = cpMatch.matchedByAnchorIdx.get(idx) || null;
        const wd = wdMatch.matchedByAnchorIdx.get(idx) || null;
        const pf = pfMatch.matchedByAnchorIdx.get(idx) || null;
        const override = parkRideOverrides[tpRide.key] || null;
        const picked = pickFinalImageForSlot(`tp:${idx}`);
        const modelCounts = cp ? (modelCountsByCpId.get(cp.id) || null) : null;

        if (cp) { matchedCoasterpedia++; hasAnyCoasterpedia = true; }
        else unmatchedTpNames.push(tpRide.name);
        if (wd) { matchedWikidata++; hasAnyWikidata = true; }
        if (pf) matchedParkFan++;

        const built = buildAttractionRecord({
            tpRide,
            cp,
            wd,
            pf,
            override,
            resolvedImageFilename: picked.filename,
            commonsMeta,
            modelCounts
        });
        if (built) {
            if (built.record.imageUrl) {
                matchedImages++;
                hasAnyWikidata = true;
                if (picked.fromFallback) commonsFallbackImages++;
                else if (picked.filename) wdImages++;
            }
            attractionsMap[built.canonicalKey] = built.record;
        }
    });

    // Añadir también atracciones operativas de Coasterpedia que no estaban en ThemeParks.wiki (fallback por nombre/alias)
    let extraCpAdded = 0;
    unmatchedCp.forEach((cp, idx) => {
        const wd = extraWdMatch.matchedByAnchorIdx.get(idx) || null;
        const picked = pickFinalImageForSlot(`extra:${idx}`);
        const modelCounts = modelCountsByCpId.get(cp.id) || null;
        const built = buildAttractionRecord({
            tpRide: null,
            cp,
            wd,
            pf: null,
            override: null,
            resolvedImageFilename: picked.filename,
            commonsMeta,
            modelCounts
        });
        if (built && !attractionsMap[built.canonicalKey]) {
            hasAnyCoasterpedia = true;
            if (wd) hasAnyWikidata = true;
            if (built.record.imageUrl) {
                matchedImages++;
                hasAnyWikidata = true;
                if (picked.fromFallback) commonsFallbackImages++;
                else if (picked.filename) wdImages++;
            }
            attractionsMap[built.canonicalKey] = built.record;
            extraCpAdded++;
        }
    });

    const totalSaved = Object.keys(attractionsMap).length;
    const pctCp = tpAttractions.length > 0 ? Math.round((matchedCoasterpedia / tpAttractions.length) * 100) : 0;

    console.log(
        `[${park.id}] TP=${tpAttractions.length} | CP=${matchedCoasterpedia}/${tpAttractions.length} (${pctCp}%, +${extraCpAdded} extra) | ` +
        `WD=${matchedWikidata} | Fotos=${matchedImages} (wd=${wdImages}, commons=${commonsFallbackImages}) | park.fan=${matchedParkFan} | Guardadas=${totalSaved}`
    );

    if (VERBOSE && unmatchedTpNames.length > 0) {
        console.log(`  [${park.id}] Sin match en Coasterpedia (${unmatchedTpNames.length}): ${unmatchedTpNames.slice(0, 15).join(', ')}${unmatchedTpNames.length > 15 ? '...' : ''}`);
    }

    if (totalSaved === 0) {
        console.warn(`  [${park.id}] Sin fichas enriquecidas; se omite escritura para proteger datos existentes.`);
        return;
    }

    const payload = stripNullishDeep({
        parkId: park.id,
        coasterpediaParkId,
        wikidataParkId,
        lastUpdated: new Date().toISOString(),
        attribution: buildAttributionHeader(hasAnyCoasterpedia, hasAnyWikidata),
        statsSummary: {
            totalParkAttractions: tpAttractions.length,
            matchedCoasterpedia,
            matchedWikidata,
            matchedImages,
            matchedParkFan,
            totalSaved
        },
        attractions: attractionsMap
    });

    const approxSizeKb = Math.round(Buffer.byteLength(JSON.stringify(payload), 'utf8') / 1024);

    if (DRY_RUN) {
        console.log(`  [DRY-RUN] [${park.id}] Documento park_attraction_specs/${park.id} listo (~${approxSizeKb} KB).`);
        if (VERBOSE) {
            const sampleKey = Object.keys(attractionsMap).find(k => attractionsMap[k].coasterpediaId && attractionsMap[k].stats)
                || Object.keys(attractionsMap)[0];
            if (sampleKey) {
                console.log(`  [DRY-RUN] [${park.id}] Muestra "${sampleKey}":\n${JSON.stringify(attractionsMap[sampleKey], null, 2)}`);
            }
        }
        return;
    }

    await db.collection('park_attraction_specs').doc(park.id).set(payload, { merge: false });
    console.log(`  [${park.id}] Guardado en Firestore park_attraction_specs/${park.id} (~${approxSizeKb} KB).`);
}

// =========================================================================
// Punto de entrada
// =========================================================================
async function run() {
    console.log('--- Iniciando actualización de fichas técnicas (Capa 1: Coasterpedia + Wikidata) ---');
    console.log(`Configuración: Coasterpedia=${COASTERPEDIA_API_KEY ? 'ACTIVA' : 'NO CONFIGURADA'} | Wikidata=${SKIP_WIKIDATA ? 'OMITIDA' : 'ACTIVA'} | park.fan slugs=${PARK_FAN_API_KEY ? 'ACTIVO' : 'OMITIDO'} | DRY_RUN=${DRY_RUN}`);

    if (!COASTERPEDIA_API_KEY) {
        console.warn('AVISO: COASTERPEDIA_API_KEY no está definida. Se enriquecerá solo con Wikidata + Wikimedia Commons.');
    }

    const parksToProcess = PARK_FILTERS
        ? PARKS_DATA.filter(p => PARK_FILTERS.has(p.id.toLowerCase()))
        : PARKS_DATA;

    if (PARK_FILTERS && parksToProcess.length === 0) {
        console.error(`ERROR: Ningún parque coincide con --park=${Array.from(PARK_FILTERS).join(',')}`);
        process.exit(1);
    }

    let okCount = 0;
    let errCount = 0;

    for (const park of parksToProcess) {
        try {
            await processPark(park);
            okCount++;
        } catch (err) {
            errCount++;
            console.error(`[${park.id}] Error procesando parque: ${err.message}`);
        }
    }

    console.log(`--- Actualización de fichas técnicas finalizada (ok=${okCount}, errores=${errCount}) ---`);
    if (coasterpediaAuthFailed) {
        console.error('ERROR: Falló la autenticación con Coasterpedia API. Revisa COASTERPEDIA_API_KEY en GitHub Secrets.');
        process.exit(1);
    }
}

run().catch(err => {
    console.error('Error fatal en update_attraction_specs.js:', err);
    process.exit(1);
});
