const admin = require('firebase-admin');

// =========================================================================
// Argumentos CLI:
//   --region=eu1a|eu1b|eu2a|eu2b|us1|us2|eu1|eu2|us|eu|all
//   --park=warner,portaventura   Filtra uno o varios parques por park.id
//   --days=30|365                Días de histórico solicitados a park.fan (defecto: 30, máx: 365)
//   --only-open                  Solo procesa parques con status OPERATING en park.fan
//   --dry-run                    Simula sin escribir en Firestore
//   --verbose                    Imprime detalle de endpoints y una muestra JSON
// =========================================================================
const args = process.argv.slice(2);
const DRY_RUN = args.includes('--dry-run');
const ONLY_OPEN = args.includes('--only-open');
const VERBOSE = args.includes('--verbose');

const HISTORY_DAYS = (() => {
    const arg = args.find(a => a.startsWith('--days='));
    if (!arg) return 30;
    const parsed = parseInt(arg.slice('--days='.length).trim(), 10);
    return Number.isFinite(parsed) && parsed >= 1 ? Math.min(parsed, 365) : 30;
})();

const REGION_FILTER = (() => {
    const arg = args.find(a => a.startsWith('--region='));
    return arg ? arg.slice('--region='.length).trim().toLowerCase() : 'all';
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

const USER_AGENT = 'QueueHub/2.2 (mailto:queuehub.inc@gmail.com)';
const PARK_FAN_API_KEY = (process.env.PARK_FAN_API_KEY || '').trim();
const PARK_FAN_BASE = 'https://api.park.fan';

// Concurrencia suave + ritmo estable para respetar el límite de 500 req/h y el burst por minuto sin 429
const ATTRACTION_CONCURRENCY = 2;
const REQUEST_GAP_MS = 350;
// Freno preventivo: detener antes de agotar la cuota horaria para no provocar rechazos HTTP 429
const MIN_REMAINING_QUOTA_GUARD = 5;

if (!PARK_FAN_API_KEY) {
    console.error('ERROR: No se ha encontrado la variable PARK_FAN_API_KEY');
    process.exit(1);
}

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
// Los 45 parques de Queue Hub disponibles en park.fan (divididos en 6 lotes <= 365 req/lote para el tope de 500 req/h)
// =========================================================================
const PARKS_DATA = [
    // --- Lote eu1a: España, Francia y Walibi Belgium (9 parques, ~360 req) ---
    { id: 'warner', region: 'eu1a', parkFanPath: 'v1/parks/europe/spain/san-martin-de-la-vega/parque-warner-madrid' },
    { id: 'portaventura', region: 'eu1a', parkFanPath: 'v1/parks/europe/spain/vila-seca/portaventura-park' },
    { id: 'pam', region: 'eu1a', parkFanPath: 'v1/parks/europe/spain/madrid/parque-de-atracciones-de-madrid' },
    { id: 'ferrariland', region: 'eu1a', parkFanPath: 'v1/parks/europe/spain/vila-seca/ferrari-land' },
    { id: 'dlp', region: 'eu1a', parkFanPath: 'v1/parks/europe/france/paris/disneyland-park' },
    { id: 'daw', region: 'eu1a', parkFanPath: 'v1/parks/europe/france/paris/disney-adventure-world' },
    { id: 'parcasterix', region: 'eu1a', parkFanPath: 'v1/parks/europe/france/plailly/parc-asterix' },
    { id: 'walibi_ra', region: 'eu1a', parkFanPath: 'v1/parks/europe/france/lyon/walibi-rhone-alpes' },
    { id: 'walibibelgium', region: 'eu1a', parkFanPath: 'v1/parks/europe/belgium/wavre/walibi-belgium' },

    // --- Lote eu1b: Italia, Reino Unido y Bellewaerde (8 parques, ~355 req) ---
    { id: 'gardaland', region: 'eu1b', parkFanPath: 'v1/parks/europe/italy/ronchi/gardaland' },
    { id: 'mirabilandia', region: 'eu1b', parkFanPath: 'v1/parks/europe/italy/ravenna/mirabilandia' },
    { id: 'altontowers', region: 'eu1b', parkFanPath: 'v1/parks/europe/united-kingdom/farley/alton-towers' },
    { id: 'thorpe', region: 'eu1b', parkFanPath: 'v1/parks/europe/united-kingdom/chertsey/thorpe-park' },
    { id: 'chessington', region: 'eu1b', parkFanPath: 'v1/parks/europe/united-kingdom/chessington/chessington-world-of-adventures' },
    { id: 'paultons', region: 'eu1b', parkFanPath: 'v1/parks/europe/united-kingdom/havant/paultons-park' },
    { id: 'blackpool', region: 'eu1b', parkFanPath: 'v1/parks/europe/united-kingdom/blackpool/blackpool-pleasure-beach' },
    { id: 'bellewaerde', region: 'eu1b', parkFanPath: 'v1/parks/europe/belgium/ieper/bellewaerde' },

    // --- Lote eu2a: Centroeuropa / Benelux A (7 parques, ~365 req) ---
    { id: 'efteling', region: 'eu2a', parkFanPath: 'v1/parks/europe/netherlands/kaatsheuvel/efteling' },
    { id: 'phantasialand', region: 'eu2a', parkFanPath: 'v1/parks/europe/germany/bruehl/phantasialand' },
    { id: 'europapark', region: 'eu2a', parkFanPath: 'v1/parks/europe/germany/rust/europa-park' },
    { id: 'walibi_holland', region: 'eu2a', parkFanPath: 'v1/parks/europe/netherlands/biddinghuizen/walibi-holland' },
    { id: 'movie_park_ger', region: 'eu2a', parkFanPath: 'v1/parks/europe/germany/bottrop/movie-park-germany' },
    { id: 'plopsa_de', region: 'eu2a', parkFanPath: 'v1/parks/europe/germany/hassloch/plopsaland-deutschland' },
    { id: 'plopsa_belg', region: 'eu2a', parkFanPath: 'v1/parks/europe/belgium/de-panne/plopsaland-belgium' },

    // --- Lote eu2b: Centroeuropa / Polonia / Suecia B (6 parques, ~360 req) ---
    { id: 'bobbejaanland', region: 'eu2b', parkFanPath: 'v1/parks/europe/belgium/kasterlee/bobbejaanland' },
    { id: 'toverland', region: 'eu2b', parkFanPath: 'v1/parks/europe/netherlands/sevenum/attractiepark-toverland' },
    { id: 'energylandia', region: 'eu2b', parkFanPath: 'v1/parks/europe/poland/zator/energylandia' },
    { id: 'heide', region: 'eu2b', parkFanPath: 'v1/parks/europe/germany/soltau/heide-park' },
    { id: 'hansa', region: 'eu2b', parkFanPath: 'v1/parks/europe/germany/sierksdorf/hansa-park' },
    { id: 'liseberg', region: 'eu2b', parkFanPath: 'v1/parks/europe/sweden/gothenburg/liseberg' },

    // --- Lote us1: Estados Unidos A (9 parques, ~305 req) ---
    { id: 'universal_hollywood', region: 'us1', parkFanPath: 'v1/parks/north-america/united-states/los-angeles/universal-studios-hollywood' },
    { id: 'silver_dollar_city', region: 'us1', parkFanPath: 'v1/parks/north-america/united-states/branson/silver-dollar-city' },
    { id: 'dlc', region: 'us1', parkFanPath: 'v1/parks/north-america/united-states/anaheim/disneyland-park' },
    { id: 'dca', region: 'us1', parkFanPath: 'v1/parks/north-america/united-states/anaheim/disney-california-adventure-park' },
    { id: 'dmk', region: 'us1', parkFanPath: 'v1/parks/north-america/united-states/orlando/magic-kingdom-park' },
    { id: 'epcot', region: 'us1', parkFanPath: 'v1/parks/north-america/united-states/orlando/epcot' },
    { id: 'dhs', region: 'us1', parkFanPath: 'v1/parks/north-america/united-states/orlando/disneys-hollywood-studios' },
    { id: 'dak', region: 'us1', parkFanPath: 'v1/parks/north-america/united-states/orlando/disneys-animal-kingdom-theme-park' },
    { id: 'epic_universe', region: 'us1', parkFanPath: 'v1/parks/north-america/united-states/orlando/universal-epic-universe' },

    // --- Lote us2: Estados Unidos B y Canadá (6 parques, ~285 req) ---
    { id: 'usf', region: 'us2', parkFanPath: 'v1/parks/north-america/united-states/orlando/universal-studios-florida' },
    { id: 'islands_adventure', region: 'us2', parkFanPath: 'v1/parks/north-america/united-states/orlando/universal-islands-of-adventure' },
    { id: 'seaworld_orl', region: 'us2', parkFanPath: 'v1/parks/north-america/united-states/orlando/seaworld-orlando' },
    { id: 'bg_tampa', region: 'us2', parkFanPath: 'v1/parks/north-america/united-states/tampa/busch-gardens-tampa' },
    { id: 'dollywood', region: 'us2', parkFanPath: 'v1/parks/north-america/united-states/pigeon-forge/dollywood' },
    { id: 'canadaw', region: 'us2', parkFanPath: 'v1/parks/north-america/canada/vaughan/canadas-wonderland' }
];

// =========================================================================
// Utilidades
// =========================================================================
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

function sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
}

function toFiniteNumber(val) {
    if (val === null || val === undefined || val === '') return null;
    const n = Number(val);
    return Number.isFinite(n) ? n : null;
}

function toIntOrNull(val) {
    const n = toFiniteNumber(val);
    return n === null ? null : Math.round(n);
}

function roundDecimal(val, decimals = 1) {
    const n = toFiniteNumber(val);
    if (n === null) return null;
    const f = Math.pow(10, decimals);
    return Math.round(n * f) / f;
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

async function runWithConcurrency(items, limit, worker) {
    let nextIndex = 0;
    const count = Math.min(limit, items.length);
    const runners = Array.from({ length: count }, async () => {
        while (nextIndex < items.length) {
            const idx = nextIndex++;
            await worker(items[idx], idx);
        }
    });
    await Promise.all(runners);
}

// =========================================================================
// Cliente HTTP park.fan con control de cuota y reintentos
// =========================================================================
let totalHttpRequests = 0;
let rateLimitExhausted = false;
let authFailed = false;
let permissionDeniedCount = 0;
let loggedKeyMeta = false;
let lastRemainingHeader = null;

async function parkFanGet(relativePath) {
    if (rateLimitExhausted || authFailed) return { ok: false, status: 0, data: null };

    const cleanPath = relativePath.startsWith('/') ? relativePath : `/${relativePath}`;
    const url = `${PARK_FAN_BASE}${cleanPath}`;

    for (let attempt = 0; attempt < 3; attempt++) {
        if (REQUEST_GAP_MS > 0) await sleep(REQUEST_GAP_MS);
        if (rateLimitExhausted || authFailed) return { ok: false, status: 0, data: null };
        totalHttpRequests++;

        try {
            const res = await fetch(url, {
                headers: {
                    'x-api-key': PARK_FAN_API_KEY,
                    'User-Agent': USER_AGENT,
                    'Accept': 'application/json'
                }
            });

            const remaining =
                res.headers.get('x-api-key-hourly-remaining') ??
                res.headers.get('x-ratelimit-remaining');
            const remainingNum = remaining !== null ? parseInt(remaining, 10) : NaN;
            if (remaining !== null) lastRemainingHeader = remaining;

            const expiresHeader = res.headers.get('x-api-key-expires');
            if (!loggedKeyMeta && (expiresHeader !== null || remaining !== null)) {
                console.log(`[park.fan] Key meta -> Hourly-Remaining: ${remaining ?? 'n/a'} | Expires: ${expiresHeader ?? 'n/a'}`);
                loggedKeyMeta = true;
            }

            if (res.status === 401) {
                const body = await res.text().catch(() => '');
                console.error(`[park.fan] Error de autenticación HTTP 401 en ${cleanPath}: ${body.slice(0, 1000)}`);
                authFailed = true;
                return { ok: false, status: 401, data: null };
            }

            if (res.status === 403) {
                permissionDeniedCount++;
                const body = await res.text().catch(() => '');
                if (VERBOSE || permissionDeniedCount <= 5) {
                    console.warn(`[park.fan] Permiso denegado HTTP 403 en ${cleanPath}: ${body.slice(0, 1000)}`);
                }
                return { ok: false, status: 403, data: null };
            }

            if (res.status === 429) {
                const body = await res.text().catch(() => '');
                console.error(`[park.fan] Cuota horaria alcanzada (HTTP 429) en ${cleanPath}: ${body.slice(0, 600)}`);
                rateLimitExhausted = true;
                return { ok: false, status: 429, data: null };
            }

            if (!Number.isNaN(remainingNum) && remainingNum <= MIN_REMAINING_QUOTA_GUARD) {
                console.warn(`[park.fan] Freno preventivo activado (Hourly-Remaining=${remainingNum} <= ${MIN_REMAINING_QUOTA_GUARD}); deteniendo nuevas peticiones.`);
                rateLimitExhausted = true;
            }

            if (res.status === 404) {
                return { ok: false, status: 404, data: null };
            }

            if (res.status >= 500) {
                if (attempt < 2) {
                    await sleep(1500 * (attempt + 1));
                    continue;
                }
                return { ok: false, status: res.status, data: null };
            }

            if (!res.ok) {
                return { ok: false, status: res.status, data: null };
            }

            const data = await res.json();
            return { ok: true, status: res.status, data };
        } catch (err) {
            if (attempt < 2) {
                await sleep(1500 * (attempt + 1));
                continue;
            }
            if (VERBOSE) console.warn(`[park.fan] Error de red en ${cleanPath}: ${err.message}`);
            return { ok: false, status: 0, data: null };
        }
    }

    return { ok: false, status: 0, data: null };
}

function extractSlugFromItem(item) {
    if (!item || typeof item !== 'object') return null;
    if (typeof item.slug === 'string' && item.slug.trim()) return item.slug.trim();
    if (typeof item.url === 'string' && item.url.includes('/attractions/')) {
        const tail = item.url.split('/attractions/')[1];
        if (tail) return tail.split(/[/?#]/)[0].trim();
    }
    return null;
}

function extractAttractionsArray(payload) {
    if (!payload) return [];
    if (Array.isArray(payload)) return payload;
    const candidates = [
        payload.attractions,
        payload.data && Array.isArray(payload.data) ? payload.data : null,
        payload.data && Array.isArray(payload.data.attractions) ? payload.data.attractions : null,
        payload.items,
        payload.rides,
        payload.results
    ];
    for (const c of candidates) {
        if (Array.isArray(c) && c.length > 0) return c;
    }
    return [];
}

/**
 * Descubre los slugs de atracciones de un parque probando primero el endpoint raíz del parque
 * (que además devuelve `status`) y luego `/attractions` si hace falta.
 */
async function discoverParkAttractions(park) {
    let parkStatus = null;
    let rawList = [];

    const rootRes = await parkFanGet(`/${park.parkFanPath}`);
    if (rootRes.ok && rootRes.data) {
        parkStatus = rootRes.data.status || rootRes.data.effectiveStatus || null;
        rawList = extractAttractionsArray(rootRes.data);
        if (VERBOSE) {
            console.log(`  [${park.id}] GET /${park.parkFanPath} -> status=${parkStatus}, keys=[${Object.keys(rootRes.data).join(',')}], items=${rawList.length}`);
        }
    }

    if (rawList.length === 0 && !authFailed && !rateLimitExhausted) {
        const listRes = await parkFanGet(`/${park.parkFanPath}/attractions`);
        if (listRes.ok && listRes.data) {
            rawList = extractAttractionsArray(listRes.data);
            if (VERBOSE) {
                const keys = Array.isArray(listRes.data) ? 'Array' : Object.keys(listRes.data).join(',');
                console.log(`  [${park.id}] GET /${park.parkFanPath}/attractions -> keys=[${keys}], items=${rawList.length}`);
            }
        } else if (VERBOSE) {
            console.log(`  [${park.id}] GET /${park.parkFanPath}/attractions -> HTTP ${listRes.status}`);
        }
    }

    // Deduplicar slugs
    const bySlug = new Map();
    for (const item of rawList) {
        const slug = extractSlugFromItem(item);
        if (!slug) continue;
        if (!bySlug.has(slug)) {
            bySlug.set(slug, {
                slug,
                id: item.id || null,
                name: typeof item.name === 'string' ? item.name.trim() : slug.replace(/-/g, ' ')
            });
        }
    }

    return {
        parkStatus,
        attractions: Array.from(bySlug.values())
    };
}

// =========================================================================
// Compactación 1:1 con `AttractionDetailRepository.kt#parseStatsDocument`
// =========================================================================
function compactHourlyForecast(rawList) {
    if (!Array.isArray(rawList) || rawList.length === 0) return [];

    // Deduplicar por predictedTime (park.fan ocasionalmente repite timestamps)
    const byTime = new Map();
    for (const item of rawList) {
        if (!item || typeof item !== 'object') continue;
        const predictedTime = item.predictedTime || item.t || null;
        const predictedWaitTime = toIntOrNull(item.predictedWaitTime ?? item.w);
        if (!predictedTime || predictedWaitTime === null || predictedWaitTime < 0) continue;

        if (!byTime.has(predictedTime)) {
            byTime.set(predictedTime, stripNullishDeep({
                predictedTime,
                predictedWaitTime,
                confidence: roundDecimal(item.confidence, 1),
                trend: typeof item.trend === 'string' ? item.trend : null
            }));
        }
    }

    const sorted = Array.from(byTime.values()).sort((a, b) =>
        String(a.predictedTime).localeCompare(String(b.predictedTime))
    );

    // Si supera 48 puntos (p. ej. >12 h en intervalos de 15 min), conservar 1 de cada 2 para mantener docs muy ligeros
    if (sorted.length > 48) {
        const thinned = sorted.filter((_, idx) => idx % 2 === 0 || idx === sorted.length - 1);
        return thinned.slice(0, 48);
    }
    return sorted;
}

function compactBestVisitTimes(rawList) {
    if (!Array.isArray(rawList) || rawList.length === 0) return [];
    const seen = new Set();
    const out = [];
    for (const item of rawList) {
        if (!item || typeof item !== 'object') continue;
        const time = item.time || null;
        const predictedWaitTime = toIntOrNull(item.predictedWaitTime);
        if (!time || predictedWaitTime === null || predictedWaitTime < 0) continue;
        if (seen.has(time)) continue;
        seen.add(time);
        out.push(stripNullishDeep({
            time,
            predictedWaitTime,
            rating: typeof item.rating === 'string' ? item.rating : 'good'
        }));
        if (out.length >= 8) break;
    }
    return out;
}

function compactRopeDrop(rd) {
    if (!rd || typeof rd !== 'object') return null;
    const openWait = toIntOrNull(rd.openWait);
    const busyPeak = toIntOrNull(rd.busyPeak);
    const savings = toIntOrNull(rd.savings);
    const endOfDaySavings = toIntOrNull(rd.endOfDaySavings);
    const worth = Boolean(rd.worth);
    const endOfDayWorth = Boolean(rd.endOfDayWorth);
    const rideByUtc = typeof rd.rideByUtc === 'string' ? rd.rideByUtc : null;
    const bestSlotUtc = typeof rd.bestSlotUtc === 'string' ? rd.bestSlotUtc : null;

    if (!worth && !endOfDayWorth && openWait === null && busyPeak === null && !rideByUtc && !bestSlotUtc) {
        return null;
    }

    return stripNullishDeep({
        worth,
        openWait,
        busyPeak,
        savings,
        rideByUtc,
        bestSlotUtc,
        endOfDayWorth,
        endOfDaySavings
    });
}

function compactTypicalWaits(tw) {
    if (!tw || typeof tw !== 'object') return null;
    const weekday = tw.weekday && typeof tw.weekday === 'object'
        ? stripNullishDeep({
            typical: toIntOrNull(tw.weekday.typical),
            busy: toIntOrNull(tw.weekday.busy)
        })
        : null;
    const weekend = tw.weekend && typeof tw.weekend === 'object'
        ? stripNullishDeep({
            typical: toIntOrNull(tw.weekend.typical),
            busy: toIntOrNull(tw.weekend.busy)
        })
        : null;
    const peak = tw.peak && typeof tw.peak === 'object'
        ? stripNullishDeep({
            value: toIntOrNull(tw.peak.value),
            date: typeof tw.peak.date === 'string' ? tw.peak.date : null
        })
        : null;

    const cleanWeekday = weekday && Object.keys(weekday).length > 0 ? weekday : null;
    const cleanWeekend = weekend && Object.keys(weekend).length > 0 ? weekend : null;
    const cleanPeak = peak && Object.keys(peak).length > 0 ? peak : null;

    if (!cleanWeekday && !cleanWeekend && !cleanPeak) return null;
    return stripNullishDeep({
        weekday: cleanWeekday,
        weekend: cleanWeekend,
        peak: cleanPeak
    });
}

function parseIsoDateUtcMs(dateStr) {
    if (typeof dateStr !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(dateStr)) return null;
    const ms = Date.parse(`${dateStr}T00:00:00Z`);
    return Number.isNaN(ms) ? null : ms;
}

function aggregateHistoryWindow(historyList, maxWindowDays) {
    if (!Array.isArray(historyList) || historyList.length === 0) return null;

    const validDays = historyList.filter(day => day && typeof day === 'object');
    if (validDays.length === 0) return null;

    const datedDays = validDays
        .map(day => ({ day, ms: parseIsoDateUtcMs(day.date) }))
        .filter(item => item.ms !== null)
        .sort((a, b) => a.ms - b.ms);

    let windowDaysList;
    let firstDate = null;
    let lastDate = null;
    if (datedDays.length > 0) {
        const newestMs = datedDays[datedDays.length - 1].ms;
        const maxDiffMs = (maxWindowDays - 1) * 24 * 60 * 60 * 1000;
        const filtered = datedDays.filter(item => newestMs - item.ms >= 0 && newestMs - item.ms <= maxDiffMs);
        windowDaysList = filtered.map(item => item.day);
        if (filtered.length > 0) {
            firstDate = filtered[0].day.date;
            lastDate = filtered[filtered.length - 1].day.date;
        }
    } else {
        windowDaysList = validDays.slice(-maxWindowDays);
    }

    let daysTracked = 0;
    let operatingDays = 0;
    let outageCountDays = 0;
    let totalOutageCount = 0;
    let outageMinutesDays = 0;
    let totalOutageMinutes = 0;
    let legacyDownCount = 0;

    for (const day of windowDaysList) {
        daysTracked++;
        const util = String(day.utilization || '').trim().toLowerCase();
        const hasHourlySamples = Array.isArray(day.hourlyP90) && day.hourlyP90.length > 0;
        const operated =
            (util && util !== 'closed' && util !== 'unknown' && util !== 'refurbishment') ||
            hasHourlySamples ||
            Boolean(day.withoutWait);
        if (operated) operatingDays++;

        const outageCount = toIntOrNull(day.outageCount);
        if (outageCount !== null) {
            outageCountDays++;
            if (outageCount > 0) totalOutageCount += outageCount;
        }

        const outageMinutes = toIntOrNull(day.outageMinutes);
        if (outageMinutes !== null) {
            outageMinutesDays++;
            if (outageMinutes > 0) totalOutageMinutes += outageMinutes;
        }

        const down = toIntOrNull(day.downCount);
        if (down !== null && down > 0) legacyDownCount += down;
    }

    if (daysTracked === 0) return null;
    return {
        daysTracked,
        operatingDays,
        outageCountDays,
        totalOutageCount,
        outageMinutesDays,
        totalOutageMinutes,
        legacyDownCount,
        firstDate,
        lastDate
    };
}

function aggregateHistory30d(historyList) {
    const agg = aggregateHistoryWindow(historyList, 30);
    if (!agg) return null;
    return stripNullishDeep({
        daysTracked: agg.daysTracked,
        operatingDays: agg.operatingDays,
        totalDownCount: agg.outageCountDays > 0 ? agg.totalOutageCount : agg.legacyDownCount,
        totalOutageMinutes: agg.outageMinutesDays > 0 ? agg.totalOutageMinutes : undefined
    });
}

function aggregateHistory365d(historyList) {
    if (HISTORY_DAYS <= 30) return null;
    const agg = aggregateHistoryWindow(historyList, 365);
    if (!agg) return null;
    const hasOutageCount = agg.outageCountDays > 0;
    const hasOutageMinutes = agg.outageMinutesDays > 0;
    const avgOutageMinutesPerOpDay =
        hasOutageMinutes && agg.operatingDays > 0
            ? roundDecimal(agg.totalOutageMinutes / agg.operatingDays, 1)
            : undefined;

    return stripNullishDeep({
        daysTracked: agg.daysTracked,
        operatingDays: agg.operatingDays,
        totalOutageCount: hasOutageCount ? agg.totalOutageCount : undefined,
        totalOutageMinutes: hasOutageMinutes ? agg.totalOutageMinutes : undefined,
        avgOutageMinutesPerOpDay
    });
}

function compactDowntime(dt) {
    if (!dt || typeof dt !== 'object' || dt.kind !== 'figures') return null;
    return stripNullishDeep({
        basis: typeof dt.basis === 'string' ? dt.basis : null,
        windowDays: toIntOrNull(dt.windowDays),
        outages: toIntOrNull(dt.outages),
        observedDays: toIntOrNull(dt.observedDays),
        medianMinutes: toIntOrNull(dt.medianMinutes),
        longestMinutes: toIntOrNull(dt.longestMinutes),
        downShare: roundDecimal(dt.downShare, 4)
    });
}

function buildCompactAttractionStats(detail, fallbackMeta) {
    if (!detail || typeof detail !== 'object') return null;
    const name = (typeof detail.name === 'string' && detail.name.trim()) || (fallbackMeta && fallbackMeta.name) || '';
    const slug = (typeof detail.slug === 'string' && detail.slug.trim()) || (fallbackMeta && fallbackMeta.slug) || '';
    const canonicalKey = normalizeRideKey(name) || normalizeRideKey(slug.replace(/-/g, ' '));
    if (!canonicalKey) return null;

    const hourlyForecast = compactHourlyForecast(detail.hourlyForecast);
    const bestVisitTimes = compactBestVisitTimes(detail.bestVisitTimes);
    const ropeDrop = compactRopeDrop(detail.ropeDrop);
    const typicalWaits = compactTypicalWaits(detail.typicalWaits);
    const history30d = aggregateHistory30d(detail.history);
    const history365d = aggregateHistory365d(detail.history);
    const downtime = compactDowntime(detail.downtime);

    // No guardar entradas completamente vacías sin ninguna estadística ni previsión
    const hasData =
        hourlyForecast.length > 0 ||
        bestVisitTimes.length > 0 ||
        ropeDrop !== null ||
        typicalWaits !== null ||
        history30d !== null ||
        history365d !== null ||
        downtime !== null;

    if (!hasData) return null;

    const record = stripNullishDeep({
        slug,
        entityId: detail.id ? String(detail.id) : (fallbackMeta && fallbackMeta.id ? String(fallbackMeta.id) : null),
        name,
        land: typeof detail.land === 'string' && detail.land.trim() ? detail.land.trim() : null,
        isSeasonal: Boolean(detail.isSeasonal),
        hourlyForecast: hourlyForecast.length > 0 ? hourlyForecast : undefined,
        bestVisitTimes: bestVisitTimes.length > 0 ? bestVisitTimes : undefined,
        ropeDrop: ropeDrop || undefined,
        typicalWaits: typicalWaits || undefined,
        history30d: history30d || undefined,
        history365d: history365d || undefined,
        downtime: downtime || undefined
    });

    return { canonicalKey, record };
}

// =========================================================================
// Procesamiento por parque
// =========================================================================
async function processPark(park) {
    if (rateLimitExhausted || authFailed) return false;
    const parkStartMs = Date.now();

    const { parkStatus, attractions } = await discoverParkAttractions(park);

    if (ONLY_OPEN && parkStatus && String(parkStatus).toUpperCase() !== 'OPERATING') {
        console.log(`[${park.id}] Omitido por --only-open (status=${parkStatus})`);
        return false;
    }

    if (attractions.length === 0) {
        console.warn(`[${park.id}] Sin atracciones descubiertas en park.fan (status=${parkStatus || 'desconocido'}); se omite escritura.`);
        return false;
    }

    const attractionsMap = {};
    const verboseProbes = [];
    let fetchedOk = 0;
    let failedCount = 0;
    let withForecast = 0;
    let withTypical = 0;
    let withHistory = 0;
    let withHistory365 = 0;
    let withOutageMin365 = 0;
    let withDowntimeFigures = 0;
    let totalRawBytes = 0;

    const daysQuery = HISTORY_DAYS !== 30 ? `&days=${HISTORY_DAYS}` : '';

    await runWithConcurrency(attractions, ATTRACTION_CONCURRENCY, async (item) => {
        if (rateLimitExhausted || authFailed) return;
        const res = await parkFanGet(`/${park.parkFanPath}/attractions/${encodeURIComponent(item.slug)}?forecast=true${daysQuery}`);
        if (!res.ok || !res.data) {
            failedCount++;
            return;
        }
        fetchedOk++;

        if (VERBOSE) {
            totalRawBytes += Buffer.byteLength(JSON.stringify(res.data), 'utf8');
        }

        const built = buildCompactAttractionStats(res.data, item);
        if (built) {
            if (built.record.hourlyForecast && built.record.hourlyForecast.length > 0) withForecast++;
            if (built.record.typicalWaits) withTypical++;
            if (built.record.history30d) withHistory++;
            if (built.record.history365d) {
                withHistory365++;
                if (typeof built.record.history365d.totalOutageMinutes === 'number' && built.record.history365d.totalOutageMinutes > 0) {
                    withOutageMin365++;
                }
            }
            if (built.record.downtime) withDowntimeFigures++;
            attractionsMap[built.canonicalKey] = built.record;

            if (VERBOSE) {
                const rawHist = Array.isArray(res.data.history) ? res.data.history : [];
                const rawAgg = aggregateHistoryWindow(rawHist, HISTORY_DAYS);
                const sampleOutageDay = rawHist.find(d =>
                    d && ((Number(d.outageMinutes) || 0) > 0 || (Number(d.outageCount) || 0) > 0 || (Number(d.downCount) || 0) > 0)
                ) || rawHist[rawHist.length - 1] || null;
                verboseProbes.push({
                    name: built.record.name,
                    histLen: rawHist.length,
                    range: rawAgg && rawAgg.firstDate ? `${rawAgg.firstDate}..${rawAgg.lastDate}` : 'n/a',
                    outageCountDays: rawAgg ? rawAgg.outageCountDays : 0,
                    outageMinutesDays: rawAgg ? rawAgg.outageMinutesDays : 0,
                    legacyDownCount: rawAgg ? rawAgg.legacyDownCount : 0,
                    history365d: built.record.history365d || null,
                    downtimeRaw: res.data.downtime || null,
                    sampleDay: sampleOutageDay ? {
                        date: sampleOutageDay.date,
                        utilization: sampleOutageDay.utilization,
                        hourlyP90Len: Array.isArray(sampleOutageDay.hourlyP90) ? sampleOutageDay.hourlyP90.length : 0,
                        downCount: sampleOutageDay.downCount,
                        outageCount: sampleOutageDay.outageCount,
                        outageMinutes: sampleOutageDay.outageMinutes,
                        withoutWait: sampleOutageDay.withoutWait
                    } : null
                });
            }
        }
    });

    const elapsedSec = ((Date.now() - parkStartMs) / 1000).toFixed(1);
    const savedCount = Object.keys(attractionsMap).length;
    console.log(
        `[${park.id}] Descubiertas=${attractions.length} | OK=${fetchedOk} (fail=${failedCount}) | ` +
        `Guardadas=${savedCount} (forecast=${withForecast}, typical=${withTypical}, hist30d=${withHistory}` +
        (HISTORY_DAYS > 30 ? `, hist365=${withHistory365}, conOutageMin=${withOutageMin365}` : '') +
        `, downtime=${withDowntimeFigures}) | ${elapsedSec}s | reqs=${totalHttpRequests}` +
        (lastRemainingHeader !== null ? ` | rateRem=${lastRemainingHeader}` : '')
    );

    if (VERBOSE && verboseProbes.length > 0) {
        const rawMb = (totalRawBytes / (1024 * 1024)).toFixed(2);
        console.log(`  [VERBOSE] [${park.id}] Descarga bruta park.fan (days=${HISTORY_DAYS}): ${rawMb} MB en ${elapsedSec}s`);
        const prioritized = [
            ...verboseProbes.filter(p => (p.history365d && (p.history365d.totalOutageMinutes || 0) > 0) || (p.downtimeRaw && p.downtimeRaw.kind === 'figures')),
            ...verboseProbes.filter(p => !((p.history365d && (p.history365d.totalOutageMinutes || 0) > 0) || (p.downtimeRaw && p.downtimeRaw.kind === 'figures')))
        ].slice(0, 8);
        for (const p of prioritized) {
            const dtSummary = !p.downtimeRaw
                ? 'none'
                : p.downtimeRaw.kind === 'figures'
                    ? `figures(basis=${p.downtimeRaw.basis}, win=${p.downtimeRaw.windowDays}d, out=${p.downtimeRaw.outages}, opDays=${p.downtimeRaw.observedDays}, med=${p.downtimeRaw.medianMinutes}m, max=${p.downtimeRaw.longestMinutes}m, share=${p.downtimeRaw.downShare})`
                    : `withheld(basis=${p.downtimeRaw.basis}, reason=${p.downtimeRaw.reason})`;
            const h365Summary = p.history365d
                ? `days=${p.history365d.daysTracked}, opDays=${p.history365d.operatingDays}, outCnt=${p.history365d.totalOutageCount ?? 'n/a'}, outMin=${p.history365d.totalOutageMinutes ?? 'n/a'}, avgMin/opDay=${p.history365d.avgOutageMinutesPerOpDay ?? 'n/a'}`
                : 'n/a';
            console.log(
                `  [PROBE][${park.id}] ${p.name} | hist=${p.histLen} (${p.range}) | fields(outCntDays=${p.outageCountDays}, outMinDays=${p.outageMinutesDays}, legacyDown=${p.legacyDownCount}) | ` +
                `h365={${h365Summary}} | downtime=${dtSummary}`
            );
            if (p.sampleDay) {
                console.log(`    sampleDay=${JSON.stringify(p.sampleDay)}`);
            }
        }
    }

    if (savedCount === 0) {
        console.warn(`  [${park.id}] Sin datos útiles obtenidos; se conserva el documento existente en Firestore.`);
        return false;
    }

    const payload = stripNullishDeep({
        parkId: park.id,
        parkFanPath: park.parkFanPath,
        lastUpdated: new Date().toISOString(),
        attribution: 'Predictions & statistics by park.fan',
        statsSummary: {
            totalDiscovered: attractions.length,
            fetchedOk,
            savedCount,
            failedCount
        },
        attractions: attractionsMap
    });

    const approxSizeKb = Math.round(Buffer.byteLength(JSON.stringify(payload), 'utf8') / 1024);

    if (DRY_RUN) {
        console.log(`  [DRY-RUN] [${park.id}] Documento park_attraction_stats/${park.id} listo (~${approxSizeKb} KB).`);
        if (VERBOSE) {
            const sampleKey = Object.keys(attractionsMap).find(k =>
                attractionsMap[k].hourlyForecast && attractionsMap[k].typicalWaits && attractionsMap[k].ropeDrop
            ) || Object.keys(attractionsMap)[0];
            if (sampleKey) {
                console.log(`  [DRY-RUN] [${park.id}] Muestra "${sampleKey}":\n${JSON.stringify(attractionsMap[sampleKey], null, 2)}`);
            }
        }
        return true;
    }

    await db.collection('park_attraction_stats').doc(park.id).set(payload, { merge: false });
    console.log(`  [${park.id}] Guardado en Firestore park_attraction_stats/${park.id} (~${approxSizeKb} KB).`);
    return true;
}

// =========================================================================
// Punto de entrada
// =========================================================================
function selectParks() {
    if (PARK_FILTERS) {
        return PARKS_DATA.filter(p => PARK_FILTERS.has(p.id.toLowerCase()));
    }
    if (REGION_FILTER === 'all') return PARKS_DATA;
    if (REGION_FILTER === 'eu') return PARKS_DATA.filter(p => p.region.startsWith('eu'));
    if (REGION_FILTER === 'eu1') return PARKS_DATA.filter(p => p.region === 'eu1a' || p.region === 'eu1b');
    if (REGION_FILTER === 'eu2') return PARKS_DATA.filter(p => p.region === 'eu2a' || p.region === 'eu2b');
    if (REGION_FILTER === 'us') return PARKS_DATA.filter(p => p.region === 'us1' || p.region === 'us2');
    return PARKS_DATA.filter(p => p.region === REGION_FILTER);
}

async function run() {
    console.log('--- Iniciando actualización de estadísticas por atracción (Capa 2: park.fan) ---');
    console.log(`Configuración: region=${REGION_FILTER} | park=${PARK_FILTERS ? Array.from(PARK_FILTERS).join(',') : 'todos'} | days=${HISTORY_DAYS} | onlyOpen=${ONLY_OPEN} | DRY_RUN=${DRY_RUN}`);

    const parksToProcess = selectParks();
    if (parksToProcess.length === 0) {
        console.error(`ERROR: Ningún parque coincide con el filtro (region=${REGION_FILTER}, park=${PARK_FILTERS ? Array.from(PARK_FILTERS).join(',') : ''}).`);
        process.exit(1);
    }

    if (VERBOSE) {
        const permRes = await parkFanGet('/v1/api-keys/permissions');
        if (permRes.ok && permRes.data) {
            console.log(`[park.fan] Permisos de la API key: ${JSON.stringify(permRes.data).slice(0, 600)}`);
        } else {
            console.log(`[park.fan] Sonda /v1/api-keys/permissions -> HTTP ${permRes.status}`);
        }
        if (authFailed) {
            console.error('ERROR: Falló la autenticación con park.fan. Revisa PARK_FAN_API_KEY.');
            process.exit(1);
        }
    }

    let okParks = 0;
    let parksWithData = 0;
    let errParks = 0;

    for (const park of parksToProcess) {
        if (rateLimitExhausted || authFailed) break;
        try {
            const saved = await processPark(park);
            okParks++;
            if (saved) parksWithData++;
        } catch (err) {
            errParks++;
            console.error(`[${park.id}] Error procesando parque: ${err.message}`);
        }
    }

    console.log(`--- Actualización de estadísticas park.fan finalizada (parquesOk=${okParks}, conDatos=${parksWithData}, errores=${errParks}, permisos403=${permissionDeniedCount}, totalReqs=${totalHttpRequests}) ---`);

    if (authFailed) {
        console.error('ERROR: Falló la autenticación con park.fan. Revisa PARK_FAN_API_KEY.');
        process.exit(1);
    }
    if (parksWithData === 0 && permissionDeniedCount > 0) {
        console.error('ERROR: Ningún parque obtuvo datos debido a permisos insuficientes (HTTP 403) en PARK_FAN_API_KEY.');
        process.exit(1);
    }
    if (rateLimitExhausted) {
        console.warn('AVISO: Se alcanzó temporalmente la cuota horaria de park.fan; los parques ya procesados quedaron guardados.');
    }
}

run().catch(err => {
    console.error('Error fatal en update_attraction_stats.js:', err);
    process.exit(1);
});
