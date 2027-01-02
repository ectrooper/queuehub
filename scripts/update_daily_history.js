const admin = require('firebase-admin');

// Argumentos CLI opcionales:
//   --dry-run        Simulación sin escribir en Firestore
//   --park=<id>      Filtrar un único parque (ej: --park=warner)
//   --samples=<N>    Número de capturas en memoria antes de volcar Capa 3 (defecto: 3)
//   --interval=<M>   Minutos entre capturas (defecto: 5)
const args = process.argv.slice(2);
const DRY_RUN = args.includes('--dry-run');
const PARK_FILTER = (() => {
    const arg = args.find(a => a.startsWith('--park='));
    return arg ? arg.split('=')[1].trim().toLowerCase() : null;
})();
const SAMPLES_COUNT = (() => {
    const arg = args.find(a => a.startsWith('--samples='));
    const parsed = arg ? parseInt(arg.split('=')[1], 10) : 3;
    return Number.isFinite(parsed) && parsed >= 1 ? Math.min(parsed, 12) : 3;
})();
const INTERVAL_MINUTES = (() => {
    const arg = args.find(a => a.startsWith('--interval='));
    const parsed = arg ? parseInt(arg.split('=')[1], 10) : 5;
    return Number.isFinite(parsed) && parsed >= 1 ? Math.min(parsed, 30) : 5;
})();
const MAX_BATCH_RUNTIME_MS = Math.min(26, Math.max(12, SAMPLES_COUNT * INTERVAL_MINUTES - 2)) * 60 * 1000;
const WAIT_DELTA_SAVE_THRESHOLD = 5;

function sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
}

let db = null;

// 1. Configuración de Firebase usando la Service Account de GitHub Secrets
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

// 2. Configuración de los 46 parques con sus entityIds y Husos Horarios
const PARKS_DATA = [
    { id: 'warner', entityId: '5adbd2f7-3694-4d23-aaec-4037a056573f', timeZone: 'Europe/Madrid' },
    { id: 'portaventura', entityId: '32608bdc-b3fa-478e-a8c0-9dde197a4212', timeZone: 'Europe/Madrid' },
    { id: 'pam', entityId: '1ea86991-e2c2-4771-8a32-c6e14c8298a9', timeZone: 'Europe/Madrid' },
    { id: 'ferrariland', entityId: 'd06d91b8-7702-42c3-a8af-7d0161d471bf', timeZone: 'Europe/Madrid' },
    { id: 'isla_magica', entityId: null, type: 'ISLA_MAGICA', timeZone: 'Europe/Madrid' },
    { id: 'efteling', entityId: '30713cf6-69a9-47c9-a505-52bb965f01be', timeZone: 'Europe/Amsterdam' },
    { id: 'phantasialand', entityId: 'abb67808-61e3-49ef-996c-1b97ed64fac6', timeZone: 'Europe/Berlin' },
    { id: 'dlp', entityId: 'dae968d5-630d-4719-8b06-3d107e944401', timeZone: 'Europe/Paris' },
    { id: 'daw', entityId: 'ca888437-ebb4-4d50-aed2-d227f7096968', timeZone: 'Europe/Paris' },
    { id: 'europapark', entityId: '639738d3-9574-4f60-ab5b-4c392901320b', timeZone: 'Europe/Berlin' },
    { id: 'parcasterix', entityId: '9e938687-fd99-46f3-986a-1878210378f8', timeZone: 'Europe/Paris' },
    { id: 'walibi_ra', entityId: '28aee1df-1d05-4f53-bbf5-08f7aabff3a1', timeZone: 'Europe/Paris' },
    { id: 'walibi_holland', entityId: '18635b3e-fa23-4284-89dd-9fcd0aaa9c9c', timeZone: 'Europe/Amsterdam' },
    { id: 'walibibelgium', entityId: '21897ba2-cc63-460e-99b0-fcd4ca7c18ef', timeZone: 'Europe/Brussels' },
    { id: 'gardaland', entityId: '043211c0-76f2-4456-89f8-4001be01018d', timeZone: 'Europe/Rome' },
    { id: 'universal_hollywood', entityId: 'bc4005c5-8c7e-41d7-b349-cdddf1796427', timeZone: 'America/Los_Angeles' },
    { id: 'silver_dollar_city', entityId: 'd21fac4f-1099-4461-849c-0f8e0d6e85a6', timeZone: 'America/Chicago' },
    { id: 'dlc', entityId: '7340550b-c14d-4def-80bb-acdb51d49a66', timeZone: 'America/Los_Angeles' },
    { id: 'dca', entityId: '832fcd51-ea19-4e77-85c7-75d5843b127c', timeZone: 'America/Los_Angeles' },
    { id: 'dmk', entityId: '75ea578a-adc8-4116-a54d-dccb60765ef9', timeZone: 'America/New_York' },
    { id: 'epcot', entityId: '47f90d2c-e191-4239-a466-5892ef59a88b', timeZone: 'America/New_York' },
    { id: 'dhs', entityId: '288747d1-8b4f-4a64-867e-ea7c9b27bad8', timeZone: 'America/New_York' },
    { id: 'movie_park_ger', entityId: 'bb26f3ad-3cad-4565-81b1-1ced1ed802c4', timeZone: 'Europe/Berlin' },
    { id: 'plopsa_de', entityId: '3ad67aac-0b97-4961-8aa8-c3b8d2350873', timeZone: 'Europe/Berlin' },
    { id: 'dak', entityId: '1c84a229-8862-4648-9c71-378ddd2c7693', timeZone: 'America/New_York' },
    { id: 'epic_universe', entityId: '12dbb85b-265f-44e6-bccf-f1faa17211fc', timeZone: 'America/New_York' },
    { id: 'usf', entityId: 'eb3f4560-2383-4a36-9152-6b3e5ed6bc57', timeZone: 'America/New_York' },
    { id: 'islands_adventure', entityId: '267615cc-8943-4c2a-ae2c-5da728ca591f', timeZone: 'America/New_York' },
    { id: 'seaworld_orl', entityId: '27d64dee-d85e-48dc-ad6d-8077445cd946', timeZone: 'America/New_York' },
    { id: 'plopsa_belg', entityId: 'f0ea9b9c-1ccb-4860-bfe6-b5aea7e4db2b', timeZone: 'Europe/Brussels' },
    { id: 'bg_tampa', entityId: 'fc40c99a-be0a-42f4-a483-1e939db275c2', timeZone: 'America/New_York' },
    { id: 'dollywood', entityId: '7502308a-de08-41a3-b997-961f8275ab3c', timeZone: 'America/New_York' },
    { id: 'mirabilandia', entityId: '8bd6937c-71da-4c56-b780-600de69ba874', timeZone: 'Europe/Rome' },
    { id: 'bobbejaanland', entityId: 'b4c6ca41-1cf6-465b-9f65-aea736a308cb', timeZone: 'Europe/Brussels' },
    { id: 'altontowers', entityId: '0d8ea921-37b1-4a9a-b8ef-5b45afea847b', timeZone: 'Europe/London' },
    { id: 'thorpe', entityId: 'b08d9272-d070-4580-9fcd-375270b191a7', timeZone: 'Europe/London' },
    { id: 'chessington', entityId: 'ae959d1f-9fcc-4aab-8063-71e641fa57f4', timeZone: 'Europe/London' },
    { id: 'paultons', entityId: '6535c36f-ea51-4156-824e-f304b27fb1f6', timeZone: 'Europe/London' },
    { id: 'blackpool', entityId: '3782a489-b9ca-428f-8bb5-4de4fc38d815', timeZone: 'Europe/London' },
    { id: 'toverland', entityId: 'c11ad942-8f5d-4642-862c-30d8b7a414e3', scheduleEntityId: 'f4bd1a23-44f0-444b-a91c-8d24f6ec5b1f', timeZone: 'Europe/Amsterdam' },
    { id: 'energylandia', entityId: 'd13baede-ab6d-419e-930a-ce7029a092e5', timeZone: 'Europe/Warsaw' },
    { id: 'heide', entityId: '66e12a41-3a09-40cd-8f55-8d335d9d7d93', timeZone: 'Europe/Berlin' },
    { id: 'hansa', entityId: '5f28a518-dfb4-4650-a642-2d88c8e30d8e', timeZone: 'Europe/Berlin' },
    { id: 'bellewaerde', entityId: '164f3ee7-5fd7-47ac-addc-40b5e3e2b144', timeZone: 'Europe/Brussels' },
    { id: 'liseberg', entityId: '93142d7e-024a-4877-9c72-f8e904a37c0c', timeZone: 'Europe/Stockholm' },
    { id: 'canadaw', entityId: '66f5d97a-a530-40bf-a712-a6317c96b06d', timeZone: 'America/Toronto' }
];

// Reglas explícitas idénticas a RideFilterHelper.kt / ParkStatisticsBottomSheet.kt
function isCoasterRide(rideName, parkId) {
    const upper = rideName.toUpperCase();

    return upper.includes('COASTER') || upper.includes('BATMAN') || upper.includes('SUPERMAN') ||
           upper.includes('STUNT FALL') || upper.includes('ARKHAM') || upper.includes('TARANTULA') || upper.includes('TARÁNTULA') ||
           upper.includes('ABISMO') || upper.includes('SHAMBHALA') || upper.includes('DRAGON KHAN') ||
           upper.includes('STAMPIDA') || upper.includes('RED FORCE') || upper.includes('BARON 1898') ||
           upper.includes('FLY') || upper.includes('TARON') || upper.includes('BLUE FIRE') ||
           upper.includes('SILVER STAR') || upper.includes('TOUTATIS') || upper.includes('KONDAA') ||
           upper.includes('KATUN') || upper.includes('BIP BIP') || upper.includes('CORRECAMINOS') ||
           upper.includes('TOM & JERRY') || upper.includes('TOM Y JERRY') || upper.includes('JERRY') ||
           upper.includes('TREN DE LA MINA') || upper.includes('VERTIGO') || upper.includes('VÉRTIGO') ||
           upper.includes('VAGONETA') || upper.includes('STARDUST') || upper.includes('GLIDERS') ||
           upper.includes('MINE-CART') || upper.includes('WEREWOLF') ||
           upper.includes('WODAN') || upper.includes('EUROSAT') || upper.includes('EURO-MIR') ||
           upper.includes('PEGASUS') || upper.includes('VOLTRON') || upper.includes('ALPENEXPRESS') ||
           upper.includes('BOBBAHN') || upper.includes('MATTERHORN') || upper.includes('BIG THUNDER') ||
           upper.includes('SPACE MOUNTAIN') || upper.includes('HYPERSPACE') || upper.includes('INDIANA JONES') ||
           upper.includes('FLIGHT FORCE') || upper.includes('CRUSH') || upper.includes('VELOCICOASTER') ||
           upper.includes('HULK') || upper.includes('HAGRID') || upper.includes('GRINGOTTS') ||
           upper.includes('MUMMY') || upper.includes('ROCKIT') || upper.includes('DESAFÍO') || upper.includes('DESAFIO') ||
           upper.includes('JAGUAR') || upper.includes('POTOSÍ') || upper.includes('POTOSI') ||
           upper.includes('JORIS') || upper.includes('PYRO') || upper.includes('PYTHON') || upper.includes('VOGEL ROK') ||
           upper.includes('MAX & MORITZ') || upper.includes('BLACK MAMBA') || upper.includes('COLORADO ADVENTURE') ||
           upper.includes('WINJA') || upper.includes('RAIK') || upper.includes('CRAZY BATS') || upper.includes('SHEIKRA') ||
           upper.includes('CHEETAH') || upper.includes('MONTU') || upper.includes('COBRA') || upper.includes('KUMBA') ||
           upper.includes('IRON GWAZI') || upper.includes('TIGRIS') || upper.includes('PHOENIX') || upper.includes('LIGHTNING ROD') ||
           upper.includes('WILD EAGLE') || upper.includes('MYSTERY MINE') || upper.includes('FIRECHASER') || upper.includes('TENNESSEE TORNADO') ||
           upper.includes('ISUPERMAN') || upper.includes('HYPERION') || upper.includes('ZADRA') || upper.includes('MAYAN') ||
           upper.includes('FORMULA') || upper.includes('ABYSS') || upper.includes('MOONSHINE') || upper.includes('DRAGON') ||
           upper.includes('LEVIATHAN') || upper.includes('BEHEMOTH') || upper.includes('YUKON') || upper.includes('VORTEX') ||
           upper.includes('FLIGHT DECK') || upper.includes('WONDER MOUNTAIN') || upper.includes('SNOOPY');
}

function isWaterRide(rideName) {
    const upper = rideName.toUpperCase();
    const isWater =
        upper.includes('BRAVO') || upper.includes('CATARATAS') || upper.includes('RAPIDOS') ||
        upper.includes('RÁPIDOS') || upper.includes('SPLASH') || upper.includes('RIVER') ||
        upper.includes('FLUME') || upper.includes('IGUAZU') || upper.includes('IGUAZÚ') ||
        upper.includes('YOGUI') || upper.includes('AGUA') || upper.includes('RAFT') ||
        upper.includes('BARCOS') || upper.includes('CASCADAS') || upper.includes('CANOES') ||
        upper.includes('CANOAS') || upper.includes('ANGKOR') || upper.includes('MAGIC FISH') ||
        upper.includes('PECES') || upper.includes('FIORDOS') || upper.includes('ASERRADERO') ||
        upper.includes('TUTUKI') || upper.includes('TRONCOS') || upper.includes('PIRANA') ||
        upper.includes('PIRAÑA') || upper.includes('CHIAPAS') || upper.includes('POSEIDON') ||
        upper.includes('ATLANTICA') || upper.includes('ATLANTIS') || upper.includes('VALHALLA') ||
        upper.includes('KALI') || upper.includes('TIANA') || upper.includes('BAYOU') ||
        upper.includes('GRIZZLY') || upper.includes('RIPSAW') || upper.includes('BILGE-RAT') ||
        upper.includes('INFINITY FALLS') || upper.includes('ANACONDA') || upper.includes('ORINOCO') ||
        upper.includes('DIVERTICAL') || upper.includes('AUTOSPLASH') || upper.includes('EL DORADO FALLS') ||
        upper.includes('RARATONGA') || upper.includes('BLU RIVER') || upper.includes('WATER') ||
        upper.includes('WASSERSPIELPLATZ') || upper.includes('PULSAR') || upper.includes('FLASH BACK') ||
        upper.includes('RADJA') || upper.includes('WILDWASSER') || upper.includes('JUNGLE RAPIDS') ||
        upper.includes('COLORADO BOAT') || upper.includes('FROZEN') || upper.includes('MEXICO') ||
        upper.includes('VIKINGS') || upper.includes('SEAL FALLS') || upper.includes('RUGRATS') ||
        upper.includes('ZORK') || upper.includes('AQUALANTIS') || upper.includes('DINO SPLASH') ||
        upper.includes('JETSKI') || upper.includes('JET-SKI') || upper.includes('SUPERSPLASH') ||
        upper.includes('WATERGEVECHT') || upper.includes('BLÜTENSPLASH') || upper.includes('FONTÄNEN') ||
        upper.includes('FOUNTAIN') || upper.includes('MUDDY PUDDLES') || upper.includes('BUFFALO FALLS') ||
        upper.includes('TIDAL WAVE') || upper.includes('STORM SURGE') || upper.includes('DEPTH CHARGE') ||
        upper.includes('GRUFFALO') || upper.includes('TIGER ROCK') || upper.includes('BARREL BAIL') ||
        upper.includes('RUMBA') || upper.includes('OXYGÉNARIUM') || upper.includes('OXYGENARIUM') ||
        upper.includes('MENHIR') || upper.includes('HYDROLIX') || upper.includes('ROMUS') ||
        upper.includes('RAPIDUS') || upper.includes('NIL') || upper.includes('TIKI') ||
        upper.includes('BAMBOOZ') || upper.includes('COOL DOWN') || upper.includes('CRAZY RIVER') ||
        upper.includes('CONGO') || upper.includes('STANLEY FALLS') || upper.includes('DAREDEVIL') ||
        upper.includes('AQUA') || upper.includes('WATERFESTIJN') || upper.includes('MERLIN') ||
        upper.includes('SPARKY') || upper.includes('DOLA') || upper.includes('NAUFRAGOS') ||
        upper.includes('CAÑONES') || upper.includes('CAIMÁN') || upper.includes('CAIMAN') ||
        upper.includes('FYRE') || upper.includes('DRILL') || upper.includes('ASTRONOMICAL');

    const isAcmeExclusion = upper.includes('ACME') && !upper.includes('RÁPIDOS ACME') && !upper.includes('RAPIDOS ACME');
    return isWater && !isAcmeExclusion;
}

function isTerrorPassage(rideName) {
    const upper = rideName.toUpperCase();
    const isKidTricked = upper.includes('TRUCO') || upper.includes('TRATO');
    const isTerror = upper.includes('IT EXPERIENCE') || upper.includes('CRIME ALLEY') ||
          upper.includes('LA MONJA') || (upper.includes('MONJA') && !upper.includes('MONJAS')) ||
          upper.includes('WARREN') || upper.includes('EXPEDIENTES') ||
          upper.includes('LLORONA') || upper.includes('HUNT CLUB') ||
          upper.includes('SLASHER') || upper.includes('GHOST TOWN') ||
          upper.includes('DIONESIUM') || upper.includes('CASERÓN') ||
          upper.includes('CASERON') || upper.includes('ASYLUM');
    return isTerror && !isKidTricked;
}

function calculateMedian(arr) {
    if (arr.length === 0) return 0;
    const sorted = [...arr].sort((a, b) => a - b);
    const mid = Math.floor(sorted.length / 2);
    return sorted.length % 2 !== 0 ? sorted[mid] : Math.round((sorted[mid - 1] + sorted[mid]) / 2);
}

function getParkLocalDateTime(timeZone) {
    const now = new Date();
    const isoParts = new Intl.DateTimeFormat('en-US', {
        timeZone,
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        hour12: false
    }).formatToParts(now);

    const year = isoParts.find(p => p.type === 'year').value;
    const month = isoParts.find(p => p.type === 'month').value;
    const day = isoParts.find(p => p.type === 'day').value;
    const rawHour = isoParts.find(p => p.type === 'hour').value;
    const hour = rawHour === '24' ? '00' : rawHour;
    const minute = isoParts.find(p => p.type === 'minute').value;

    const dateStr = `${year}-${month}-${day}`;
    const timeStr = `${hour}:${minute}`;

    return { dateStr, timeStr, nowIso: now.toISOString() };
}

/**
 * Clave canónica idéntica a `RideNormalizer.kt#normalizeRideKey` (segura para claves de mapa en Firestore).
 */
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

/**
 * Convierte estado de API a código compacto ('O', 'D', 'C', 'R').
 */
function mapStatusToCode(rawStatus) {
    const s = String(rawStatus || '').trim().toUpperCase();
    if (s === 'OPERATING' || s === 'OPEN') return 'O';
    if (s === 'DOWN' || s === 'BROKEN' || s === 'TECHNICAL_STOP') return 'D';
    if (s === 'REFURBISHMENT' || s === 'MAINTENANCE') return 'R';
    return 'C';
}

// Caché en memoria de horarios oficiales para toda la ejecución (0 lecturas repetidas en los 6 ticks)
const scheduleCache = new Map();
const POST_CLOSE_GRACE_MINUTES = 90;
const PRE_OPEN_BUFFER_MINUTES = 5;

async function getParkScheduleEntries(park) {
    if (scheduleCache.has(park.id)) return scheduleCache.get(park.id);

    let entries = null;
    if (park.type === 'ISLA_MAGICA') {
        if (!DRY_RUN && db) {
            try {
                const snap = await db.collection('park_schedules').doc(park.id).get();
                if (snap.exists) {
                    const data = snap.data();
                    if (typeof data?.raw_json === 'string' && data.raw_json.trim()) {
                        const parsed = JSON.parse(data.raw_json);
                        entries = Array.isArray(parsed)
                            ? parsed
                            : (Array.isArray(parsed?.schedule) ? parsed.schedule : null);
                    } else if (Array.isArray(data?.days)) {
                        entries = data.days;
                    }
                }
            } catch (_err) {
                entries = null;
            }
        }
    } else {
        const scheduleId = park.scheduleEntityId || park.entityId;
        if (scheduleId) {
            try {
                const res = await fetch(`https://api.themeparks.wiki/v1/entity/${scheduleId}/schedule`, {
                    headers: { 'Accept': 'application/json' }
                });
                if (res.ok) {
                    const json = await res.json();
                    if (Array.isArray(json?.schedule)) {
                        entries = json.schedule;
                    }
                }
            } catch (_err) {
                entries = null;
            }
        }
    }

    scheduleCache.set(park.id, entries);
    return entries;
}

/**
 * Evalúa el estado del horario oficial del parque en `nowMs` considerando TODOS los bloques activos
 * del día (regular, EXTRA_HOURS, eventos especiales) y el margen post-cierre para vaciado de colas.
 */
async function evaluateParkScheduleState(park, dateStr, timeStr, nowMs) {
    const entries = await getParkScheduleEntries(park);
    if (!Array.isArray(entries) || entries.length === 0) {
        return { status: 'UNKNOWN' };
    }

    let minActiveOpenMsToday = null;
    let latestClosedAgoMin = null;
    let hasTodayEntry = false;
    let hasTodayExplicitClosed = false;

    for (const entry of entries) {
        if (!entry || typeof entry !== 'object') continue;
        const entryDate = typeof entry.date === 'string' ? entry.date.substring(0, 10) : '';
        const type = String(entry.type || '').toUpperCase();

        if (entryDate === dateStr) {
            hasTodayEntry = true;
            if (type === 'CLOSED') {
                hasTodayExplicitClosed = true;
                continue;
            }
        }
        if (type === 'CLOSED') continue;

        const openRaw = entry.openingTime;
        const closeRaw = entry.closingTime;
        if (!openRaw || !closeRaw) continue;

        const openMs = Date.parse(openRaw);
        const closeMs = Date.parse(closeRaw);

        if (!Number.isNaN(openMs) && !Number.isNaN(closeMs) && closeMs > openMs) {
            // 1. Dentro de horario oficial (incluye cruces tras medianoche como 00:30/02:00)
            if (nowMs >= openMs - PRE_OPEN_BUFFER_MINUTES * 60 * 1000 && nowMs <= closeMs) {
                return { status: 'OPEN' };
            }
            // 2. Margen de gracia post-cierre (+90 min) para atracciones vaciando cola
            if (nowMs > closeMs) {
                const minutesSinceClose = (nowMs - closeMs) / 60000;
                if (minutesSinceClose <= POST_CLOSE_GRACE_MINUTES) {
                    if (latestClosedAgoMin === null || minutesSinceClose < latestClosedAgoMin) {
                        latestClosedAgoMin = minutesSinceClose;
                    }
                }
            }
            // 3. Apertura futura hoy
            if (entryDate === dateStr && openMs > nowMs) {
                if (minActiveOpenMsToday === null || openMs < minActiveOpenMsToday) {
                    minActiveOpenMsToday = openMs;
                }
            }
        } else if (entryDate === dateStr && openRaw.length >= 5 && closeRaw.length >= 5) {
            // Fallback para formatos simples HH:mm (ej. park_schedules legacy)
            const open = openRaw.substring(0, 5);
            const close = closeRaw.substring(0, 5);
            const isOpen = close < open
                ? (timeStr >= open || timeStr <= close)
                : (timeStr >= open && timeStr <= close);
            if (isOpen) return { status: 'OPEN' };
            if (timeStr < open) {
                return { status: 'BEFORE_OPEN' };
            }
        }
    }

    if (latestClosedAgoMin !== null) {
        return { status: 'POST_CLOSE_GRACE', minutesSinceClose: Math.round(latestClosedAgoMin) };
    }
    if (minActiveOpenMsToday !== null) {
        return { status: 'BEFORE_OPEN' };
    }
    if (hasTodayEntry || hasTodayExplicitClosed) {
        return { status: 'CLOSED' };
    }
    return { status: 'UNKNOWN' };
}

/**
 * Decide si una muestra en vivo debe grabarse replicando las políticas de `QueueTimesApi.kt`
 * y `NotificationProcessor.kt`:
 * - Inicio del día (BEFORE_OPEN / madrugada): estricto contra atracciones fantasma a 0 min (ej. Canoes 1/41).
 * - Dentro del horario oficial (OPEN): siempre graba con normalidad.
 * - Final del día (POST_CLOSE_GRACE +90m): flexible para colas vaciándose (>=2 operativas o >=1 con espera > 0).
 * - Extensiones dinámicas / excepciones: Europa-Park (>10 operativas sin límite), PAM (>7 operativas)
 *   y cualquier parque con apertura/extensión masiva real (>=max(5, 25%) con tiempos > 0).
 */
function shouldRecordParkTick(park, scheduleState, liveData) {
    if (!liveData || liveData.openRides <= 0) return false;

    const status = scheduleState?.status || 'UNKNOWN';
    if (status === 'OPEN') return true;

    const openRides = liveData.openRides;
    const totalRides = liveData.totalRides || openRides;
    const positiveWaitRides = liveData.positiveWaitRides || 0;

    // Excepciones explícitas heredadas de QueueTimesApi.kt#isParkOpen
    if (park.id === 'europapark' && openRides > 10) return true;
    if (park.id === 'pam' && openRides > 7) return true;

    // Margen post-cierre (+90 min) para atracciones agotando cola tras el cierre oficial
    if (status === 'POST_CLOSE_GRACE') {
        return openRides >= 2 || positiveWaitRides >= 1;
    }

    // Si el calendario no está disponible en la API, evitar al menos 1 atracción fantasma a 0 min
    if (status === 'UNKNOWN') {
        return openRides >= 2 || positiveWaitRides >= 1;
    }

    // BEFORE_OPEN o CLOSED (>90 min tras cierre): solo grabar si hay actividad masiva real (extensión o calendario obsoleto)
    const strongOpenThreshold = Math.max(5, Math.ceil(totalRides * 0.25));
    return openRides >= strongOpenThreshold && positiveWaitRides >= 2;
}

async function fetchLiveWaitTimes(park) {
    let operatingRides = [];
    let allRides = [];
    let totalCount = 0;

    if (park.type === 'ISLA_MAGICA') {
        const res = await fetch('https://www.islamagica.es/wp-json/im/v1/attractions', {
            headers: { 'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)' }
        });
        if (!res.ok) return null;
        const json = await res.json();
        const attractions = Array.isArray(json) ? json : (json.attractions || []);
        totalCount = attractions.length;

        operatingRides = attractions
            .filter(a => a.status === 'OPERATING' || a.tiempo_espera != null)
            .map(a => ({
                name: a.nombre || a.name || '',
                waitTime: parseInt(a.tiempo_espera || a.waitTime || 0, 10)
            }))
            .filter(a => !isNaN(a.waitTime) && a.waitTime >= 0);

        allRides = attractions
            .map(a => {
                const name = String(a.nombre || a.name || '').trim();
                const key = normalizeRideKey(name);
                if (!key) return null;
                const parsedWait = a.tiempo_espera != null
                    ? parseInt(a.tiempo_espera, 10)
                    : (a.waitTime != null ? parseInt(a.waitTime, 10) : null);
                const hasWait = typeof parsedWait === 'number' && !isNaN(parsedWait) && parsedWait >= 0;
                const statusCode = a.status
                    ? mapStatusToCode(a.status)
                    : (hasWait ? 'O' : 'C');
                return {
                    key,
                    entityId: a.id != null ? String(a.id) : null,
                    name,
                    statusCode,
                    waitTime: statusCode === 'O' && hasWait ? parsedWait : null,
                    lastUpdated: a.lastUpdated || null
                };
            })
            .filter(Boolean);
    } else {
        const url = `https://api.themeparks.wiki/v1/entity/${park.entityId}/live`;
        const res = await fetch(url, { headers: { 'Accept': 'application/json' } });
        if (!res.ok) return null;
        const json = await res.json();
        const liveData = json.liveData || [];
        totalCount = liveData.length;

        operatingRides = liveData
            .filter(item => item.status === 'OPERATING')
            .map(item => ({
                name: item.name || '',
                waitTime: item.queue?.STANDBY?.waitTime
            }))
            .filter(item => typeof item.waitTime === 'number' && item.waitTime >= 0);

        allRides = liveData
            .filter(item => !item.entityType || item.entityType === 'ATTRACTION')
            .map(item => {
                const name = String(item.name || '').trim();
                const key = normalizeRideKey(name);
                if (!key) return null;
                const statusCode = mapStatusToCode(item.status);
                const rawWait = item.queue?.STANDBY?.waitTime;
                const waitTime = statusCode === 'O' && typeof rawWait === 'number' && rawWait >= 0
                    ? Math.round(rawWait)
                    : null;
                return {
                    key,
                    entityId: item.id ? String(item.id) : null,
                    name,
                    statusCode,
                    waitTime,
                    lastUpdated: typeof item.lastUpdated === 'string' ? item.lastUpdated : null
                };
            })
            .filter(Boolean);
    }

    if (operatingRides.length === 0) return null;

    const waitTimes = operatingRides.map(item => item.waitTime);
    const avgWait = Math.round(waitTimes.reduce((a, b) => a + b, 0) / waitTimes.length);
    const minWait = Math.min(...waitTimes);
    const maxWait = Math.max(...waitTimes);
    const medianWait = calculateMedian(waitTimes);

    const coasterRides = operatingRides.filter(item => isCoasterRide(item.name, park.id));
    const waterRides = operatingRides.filter(item => isWaterRide(item.name, park.id));
    const familyRides = operatingRides.filter(item => !isCoasterRide(item.name, park.id) && !isWaterRide(item.name, park.id) && !isTerrorPassage(item.name, park.id));

    const coasterWaits = coasterRides.map(item => item.waitTime);
    const familyWaits = familyRides.map(item => item.waitTime);
    const waterWaits = waterRides.map(item => item.waitTime);

    const coastersAvg = coasterWaits.length > 0 ? Math.round(coasterWaits.reduce((a, b) => a + b, 0) / coasterWaits.length) : null;
    const familyAvg = familyWaits.length > 0 ? Math.round(familyWaits.reduce((a, b) => a + b, 0) / familyWaits.length) : null;
    const waterAvg = waterWaits.length > 0 ? Math.round(waterWaits.reduce((a, b) => a + b, 0) / waterWaits.length) : null;

    const positiveWaitRides = waitTimes.filter(w => w > 0).length;

    return {
        avgWait,
        minWait,
        maxWait,
        medianWait,
        coastersAvg,
        familyAvg,
        waterAvg,
        openRides: operatingRides.length,
        positiveWaitRides,
        totalRides: totalCount,
        allRides
    };
}

/**
 * Añade un punto compacto `{ t, s, w? }` preservando:
 * - SIEMPRE cualquier cambio de estado (`O`/`D`/`C`/`R`) a resolución de 5 min.
 * - SIEMPRE cualquier variación de tiempo de espera >= 5 min mientras está operativa.
 * - SIEMPRE el punto ancla final del lote de 30 min aunque no haya cambios (mantiene continuidad).
 */
function appendCompactRideSample(samples, newPoint, isAnchor) {
    const lastIdx = samples.length - 1;
    if (lastIdx < 0) {
        samples.push(newPoint);
        return;
    }

    const prev = samples[lastIdx];
    if (prev?.t === newPoint.t) {
        samples[lastIdx] = newPoint;
        return;
    }

    if (prev.s !== newPoint.s) {
        samples.push(newPoint);
        return;
    }

    if (newPoint.s === 'O') {
        const prevW = typeof prev.w === 'number' ? prev.w : null;
        const nextW = typeof newPoint.w === 'number' ? newPoint.w : null;
        if (prevW !== nextW && (prevW === null || nextW === null || Math.abs(nextW - prevW) >= WAIT_DELTA_SAVE_THRESHOLD)) {
            samples.push(newPoint);
            return;
        }
    }

    if (isAnchor) {
        samples.push(newPoint);
    }
}

function deduplicateRidesByKey(allRides) {
    const uniqueByKey = new Map();
    for (const ride of allRides) {
        const existing = uniqueByKey.get(ride.key);
        if (!existing || (existing.statusCode !== 'O' && ride.statusCode === 'O')) {
            uniqueByKey.set(ride.key, ride);
        }
    }
    return uniqueByKey;
}

function parseHHmmToMinutes(hhmm) {
    if (typeof hhmm !== 'string' || hhmm.length < 5) return null;
    const h = parseInt(hhmm.substring(0, 2), 10);
    const m = parseInt(hhmm.substring(3, 5), 10);
    if (!Number.isFinite(h) || !Number.isFinite(m) || h < 0 || h > 23 || m < 0 || m > 59) return null;
    return h * 60 + m;
}

/**
 * Resume la jornada de una atracción a partir de sus muestras compactas de hoy para el acumulado móvil de 30 días:
 * - Cuenta tanto paradas confirmadas (`D`) como cierres temporales intradía (`O -> C -> O`).
 * - Calcula minutos operativos (`om`) y minutos en parada (`dm`) ponderados por tiempo real dentro de la ventana activa.
 */
function summarizeRideDayFor30d(samples, intervalMinutes) {
    if (!Array.isArray(samples) || samples.length === 0) return null;
    const safeInterval = Math.max(1, Number(intervalMinutes) || 30);
    const maxSegMin = Math.max(safeInterval, 30);

    const parsed = samples
        .map(s => ({ t: s?.t, s: String(s?.s || 'C').toUpperCase(), min: parseHHmmToMinutes(s?.t) }))
        .filter(item => item.min !== null)
        .sort((a, b) => a.min - b.min);

    if (parsed.length === 0) return null;

    const firstOpIdx = parsed.findIndex(p => p.s === 'O');
    // Si la atracción no operó en ningún momento del día (p. ej. cierre invernal o no operativa todo el día),
    // no computar esta jornada como avería/parada en servicio en el acumulado móvil de 30 días.
    if (firstOpIdx < 0) return null;

    let lastOpIdx = -1;
    for (let i = parsed.length - 1; i >= 0; i--) {
        if (parsed[i].s === 'O') {
            lastOpIdx = i;
            break;
        }
    }

    let stops = 0;
    let idx = 0;
    while (idx < parsed.length) {
        const st = parsed[idx].s;
        if (st === 'D') {
            stops++;
            while (idx < parsed.length && parsed[idx].s === 'D') idx++;
        } else if (st === 'C') {
            const startIdx = idx;
            while (idx < parsed.length && parsed[idx].s === 'C') idx++;
            const endIdx = idx - 1;
            const hasOpBefore = firstOpIdx >= 0 && startIdx > firstOpIdx;
            const hasOpAfter = lastOpIdx >= 0 && endIdx < lastOpIdx;
            if (hasOpBefore && hasOpAfter) {
                stops++;
            }
        } else {
            idx++;
        }
    }

    // Ventana activa: desde primera operación (o primer DOWN si nunca abrió) hasta última operación (o último DOWN)
    let windowStart = firstOpIdx;
    let windowEnd = lastOpIdx;
    const firstDownIdx = parsed.findIndex(p => p.s === 'D');
    let lastDownIdx = -1;
    for (let i = parsed.length - 1; i >= 0; i--) {
        if (parsed[i].s === 'D') {
            lastDownIdx = i;
            break;
        }
    }
    if (firstDownIdx >= 0) {
        windowStart = windowStart < 0 ? firstDownIdx : Math.min(windowStart, firstDownIdx);
    }
    if (lastDownIdx >= 0) {
        windowEnd = windowEnd < 0 ? lastDownIdx : Math.max(windowEnd, lastDownIdx);
    }
    if (windowStart < 0 || windowEnd < windowStart) return null;

    let opMin = 0;
    let downMin = 0;
    if (windowStart === windowEnd) {
        const st = parsed[windowStart].s;
        if (st === 'O') opMin = safeInterval;
        else if (st === 'D') downMin = safeInterval;
    } else {
        for (let i = windowStart; i <= windowEnd; i++) {
            const cur = parsed[i];
            let seg = safeInterval;
            if (i < windowEnd) {
                const diff = parsed[i + 1].min - cur.min;
                if (diff > 0) seg = Math.min(diff, maxSegMin);
            }
            if (cur.s === 'O') {
                opMin += seg;
            } else if (cur.s === 'D') {
                downMin += seg;
            } else if (cur.s === 'C' && firstOpIdx >= 0 && i > firstOpIdx && i < lastOpIdx) {
                downMin += seg;
            }
        }
    }

    if (opMin <= 0 && downMin <= 0) return null;
    return {
        s: stops,
        om: Math.round(opMin),
        dm: Math.round(downMin)
    };
}

function pruneH30Map(rawH30, refDateStr) {
    const out = {};
    if (!rawH30 || typeof rawH30 !== 'object') return out;
    const refMs = Date.parse(`${refDateStr}T00:00:00Z`);
    const maxAgeMs = 30 * 24 * 60 * 60 * 1000;

    for (const [dKey, val] of Object.entries(rawH30)) {
        if (!/^\d{4}-\d{2}-\d{2}$/.test(dKey) || !val || typeof val !== 'object') continue;
        const dMs = Date.parse(`${dKey}T00:00:00Z`);
        if (Number.isNaN(dMs) || Number.isNaN(refMs)) continue;
        const diffMs = refMs - dMs;
        if (diffMs >= 0 && diffMs <= maxAgeMs) {
            const om = Math.max(0, Math.round(Number(val.om) || 0));
            // Purgar jornadas sin minutos operativos reales (falsas paradas por cierre invernal/no operativa todo el día)
            if (om <= 0) continue;
            out[dKey] = {
                s: Math.max(0, Math.round(Number(val.s) || 0)),
                om,
                dm: Math.max(0, Math.round(Number(val.dm) || 0))
            };
        }
    }
    return out;
}

function parseYearMonth(ym) {
    if (typeof ym !== 'string' || !/^\d{4}-\d{2}$/.test(ym)) return null;
    const y = parseInt(ym.slice(0, 4), 10);
    const m = parseInt(ym.slice(5, 7), 10);
    if (!Number.isFinite(y) || !Number.isFinite(m) || m < 1 || m > 12) return null;
    return y * 12 + (m - 1);
}

/**
 * Consolida en `hm` (resumen mensual móvil de hasta 12 meses) todas las jornadas cerradas (< dateStr)
 * que aún no se habían volcado (> hmCut), antes de purgar `h30`.
 * Es idempotente entre ticks del mismo día: el día en curso (`dateStr`) solo vive en `h30` hasta el día siguiente.
 */
function updateMonthlyHistory12m(trackerEntry, dateStr) {
    if (!trackerEntry || typeof trackerEntry !== 'object' || !/^\d{4}-\d{2}-\d{2}$/.test(dateStr)) return;
    const refYmIdx = parseYearMonth(dateStr.slice(0, 7));
    if (refYmIdx === null) return;

    const hm = {};
    if (trackerEntry.hm && typeof trackerEntry.hm === 'object') {
        for (const [ym, val] of Object.entries(trackerEntry.hm)) {
            const ymIdx = parseYearMonth(ym);
            if (ymIdx === null || !val || typeof val !== 'object') continue;
            const diff = refYmIdx - ymIdx;
            if (diff < 0 || diff > 11) continue;
            const d = Math.max(0, Math.round(Number(val.d) || 0));
            const om = Math.max(0, Math.round(Number(val.om) || 0));
            if (d <= 0 || om <= 0) continue;
            hm[ym] = {
                d,
                s: Math.max(0, Math.round(Number(val.s) || 0)),
                om,
                dm: Math.max(0, Math.round(Number(val.dm) || 0))
            };
        }
    }

    let hmCut = typeof trackerEntry.hmCut === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(trackerEntry.hmCut)
        ? trackerEntry.hmCut
        : null;
    let hmStart = typeof trackerEntry.hmStart === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(trackerEntry.hmStart)
        ? trackerEntry.hmStart
        : null;

    if (trackerEntry.h30 && typeof trackerEntry.h30 === 'object') {
        const closedDates = Object.keys(trackerEntry.h30)
            .filter(dKey => /^\d{4}-\d{2}-\d{2}$/.test(dKey) && dKey < dateStr && (!hmCut || dKey > hmCut))
            .sort();

        for (const dKey of closedDates) {
            const val = trackerEntry.h30[dKey];
            if (!val || typeof val !== 'object') continue;
            const om = Math.max(0, Math.round(Number(val.om) || 0));
            if (om <= 0) continue;

            const ym = dKey.slice(0, 7);
            const ymIdx = parseYearMonth(ym);
            if (ymIdx === null) continue;
            const diff = refYmIdx - ymIdx;
            if (diff >= 0 && diff <= 11) {
                const prev = hm[ym] || { d: 0, s: 0, om: 0, dm: 0 };
                hm[ym] = {
                    d: prev.d + 1,
                    s: prev.s + Math.max(0, Math.round(Number(val.s) || 0)),
                    om: prev.om + om,
                    dm: prev.dm + Math.max(0, Math.round(Number(val.dm) || 0))
                };
                if (!hmStart || dKey < hmStart) hmStart = dKey;
            }
            if (!hmCut || dKey > hmCut) hmCut = dKey;
        }
    }

    const remainingMonths = Object.keys(hm).sort();
    if (remainingMonths.length > 0) {
        const earliestYm = remainingMonths[0];
        if (!hmStart || hmStart.slice(0, 7) < earliestYm) {
            hmStart = `${earliestYm}-01`;
        }
        trackerEntry.hm = hm;
        if (hmCut) trackerEntry.hmCut = hmCut;
        trackerEntry.hmStart = hmStart;
    } else {
        delete trackerEntry.hm;
        delete trackerEntry.hmCut;
        delete trackerEntry.hmStart;
    }
}

/**
 * Capa 3 (volcado único por bloque de 30 min): escribe en UNA sola operación por parque:
 * 1) `park_rides_daily_history/{parkId}_{YYYY-MM-DD}` con todas las transiciones/cambios de los ticks del lote.
 * 2) `park_rides_status_tracker/{parkId}` reproduciendo los ticks en orden para registrar la hora exacta de inicio.
 */
async function flushPerRideBatch(park, dateStr, ticks) {
    if (!Array.isArray(ticks) || ticks.length === 0) return;

    const dailyDocId = `${park.id}_${dateStr}`;
    let existingDailyRides = {};
    let existingTrackerRides = {};
    let existingAvailableDates = [];
    if (!DRY_RUN && db) {
        const [dailySnap, trackerSnap] = await Promise.all([
            db.collection('park_rides_daily_history').doc(dailyDocId).get(),
            db.collection('park_rides_status_tracker').doc(park.id).get()
        ]);
        if (dailySnap.exists && dailySnap.data()?.rides && typeof dailySnap.data().rides === 'object') {
            existingDailyRides = dailySnap.data().rides;
        }
        if (trackerSnap.exists) {
            const trackerData = trackerSnap.data();
            if (trackerData?.rides && typeof trackerData.rides === 'object') {
                existingTrackerRides = trackerData.rides;
            }
            if (Array.isArray(trackerData?.availableDates)) {
                existingAvailableDates = trackerData.availableDates;
            }
        }
    }

    const updatedDailyRides = {};
    for (const [k, v] of Object.entries(existingDailyRides)) {
        updatedDailyRides[k] = {
            ...v,
            samples: Array.isArray(v?.samples) ? [...v.samples] : []
        };
    }
    const updatedTrackerRides = { ...existingTrackerRides };

    let lastNowIso = ticks[ticks.length - 1].nowIso;
    let lastTimeStr = ticks[ticks.length - 1].timeStr;
    let latestRideCount = 0;
    let latestDownCount = 0;
    let latestRefurbCount = 0;

    ticks.forEach((tick, tickIdx) => {
        const isAnchor = tickIdx === ticks.length - 1;
        const uniqueByKey = deduplicateRidesByKey(tick.allRides);
        lastNowIso = tick.nowIso;
        lastTimeStr = tick.timeStr;
        latestRideCount = uniqueByKey.size;
        latestDownCount = 0;
        latestRefurbCount = 0;

        for (const [key, ride] of uniqueByKey.entries()) {
            if (ride.statusCode === 'D') latestDownCount++;
            if (ride.statusCode === 'R') latestRefurbCount++;

            // 1. Serie diaria compacta
            const prevEntry = updatedDailyRides[key];
            const prevSamples = Array.isArray(prevEntry?.samples) ? prevEntry.samples : [];
            const newPoint = { t: tick.timeStr, s: ride.statusCode };
            if (ride.waitTime !== null && ride.waitTime !== undefined) {
                newPoint.w = ride.waitTime;
            }
            appendCompactRideSample(prevSamples, newPoint, isAnchor);

            const rideRecord = {
                name: ride.name,
                samples: prevSamples
            };
            if (ride.entityId) {
                rideRecord.entityId = ride.entityId;
            } else if (prevEntry?.entityId) {
                rideRecord.entityId = prevEntry.entityId;
            }
            updatedDailyRides[key] = rideRecord;

            // 2. Tracker de estado multidía (reproduciendo cada tick de 5 min en orden)
            const prevTracker = updatedTrackerRides[key];
            const currStatus = ride.statusCode;

            let trackerEntry;
            if (!prevTracker) {
                trackerEntry = {
                    name: ride.name,
                    currentStatus: currStatus,
                    statusSinceDate: dateStr,
                    statusSinceTime: tick.timeStr,
                    statusSinceIso: ride.lastUpdated || tick.nowIso,
                    lastOperatingDate: currStatus === 'O' ? dateStr : null,
                    lastOperatingTime: currStatus === 'O' ? tick.timeStr : null,
                    observedTransition: false
                };
            } else if (prevTracker.currentStatus !== currStatus) {
                const transitionedFromOperating = prevTracker.currentStatus === 'O';
                const bothNonOperating = prevTracker.currentStatus !== 'O' && currStatus !== 'O';
                trackerEntry = {
                    name: ride.name,
                    currentStatus: currStatus,
                    // Si pasó entre dos estados no operativos (ej. C -> D en cierre invernal) sin haber abierto,
                    // conservar la fecha original de inactividad y NO marcar observedTransition como avería real.
                    statusSinceDate: bothNonOperating ? (prevTracker.statusSinceDate || dateStr) : dateStr,
                    statusSinceTime: bothNonOperating ? (prevTracker.statusSinceTime || tick.timeStr) : tick.timeStr,
                    statusSinceIso: bothNonOperating
                        ? (prevTracker.statusSinceIso || ride.lastUpdated || tick.nowIso)
                        : (ride.lastUpdated || tick.nowIso),
                    lastOperatingDate: currStatus === 'O' ? dateStr : (prevTracker.lastOperatingDate || null),
                    lastOperatingTime: currStatus === 'O' ? tick.timeStr : (prevTracker.lastOperatingTime || null),
                    observedTransition: currStatus === 'O'
                        ? true
                        : (transitionedFromOperating ? true : Boolean(prevTracker.observedTransition))
                };
            } else {
                trackerEntry = {
                    name: ride.name,
                    currentStatus: currStatus,
                    statusSinceDate: prevTracker.statusSinceDate || dateStr,
                    statusSinceTime: prevTracker.statusSinceTime || tick.timeStr,
                    statusSinceIso: prevTracker.statusSinceIso || ride.lastUpdated || tick.nowIso,
                    lastOperatingDate: currStatus === 'O' ? dateStr : (prevTracker.lastOperatingDate || null),
                    lastOperatingTime: currStatus === 'O' ? tick.timeStr : (prevTracker.lastOperatingTime || null),
                    observedTransition: Boolean(prevTracker.observedTransition)
                };
            }

            if (ride.entityId) {
                trackerEntry.entityId = ride.entityId;
            } else if (prevTracker?.entityId) {
                trackerEntry.entityId = prevTracker.entityId;
            }
            if (prevTracker?.h30 && typeof prevTracker.h30 === 'object') {
                trackerEntry.h30 = prevTracker.h30;
            }
            if (prevTracker?.hm && typeof prevTracker.hm === 'object') {
                trackerEntry.hm = prevTracker.hm;
            }
            if (typeof prevTracker?.hmCut === 'string') {
                trackerEntry.hmCut = prevTracker.hmCut;
            }
            if (typeof prevTracker?.hmStart === 'string') {
                trackerEntry.hmStart = prevTracker.hmStart;
            }
            updatedTrackerRides[key] = trackerEntry;
        }
    });

    const effectiveIntervalMinutes = SAMPLES_COUNT > 1 ? INTERVAL_MINUTES : 30;

    // 3. Consolidar acumulado mensual de 12 meses (`hm`) antes de purgar `h30` y actualizar `h30` (0 escrituras extra)
    for (const [key, trackerEntry] of Object.entries(updatedTrackerRides)) {
        updateMonthlyHistory12m(trackerEntry, dateStr);
        const prunedH30 = pruneH30Map(trackerEntry?.h30, dateStr);
        const rideDailySamples = updatedDailyRides[key]?.samples;
        const todaySummary = summarizeRideDayFor30d(rideDailySamples, effectiveIntervalMinutes);
        if (todaySummary) {
            prunedH30[dateStr] = todaySummary;
        }
        if (Object.keys(prunedH30).length > 0) {
            trackerEntry.h30 = prunedH30;
        } else {
            delete trackerEntry.h30;
        }
    }

    // Índice ligero de días con historial por parque (hasta 366 días, ~4 KB máx., 0 escrituras extra)
    const availableDateSet = new Set();
    const refMs = Date.parse(`${dateStr}T00:00:00Z`);
    const maxHistoryAgeMs = 366 * 24 * 60 * 60 * 1000;
    const addDateIfRecent = (d) => {
        if (typeof d !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(d)) return;
        const dMs = Date.parse(`${d}T00:00:00Z`);
        if (Number.isNaN(dMs) || Number.isNaN(refMs)) return;
        const diff = refMs - dMs;
        if (diff >= 0 && diff <= maxHistoryAgeMs) {
            availableDateSet.add(d);
        }
    };
    existingAvailableDates.forEach(addDateIfRecent);
    for (const entry of Object.values(updatedTrackerRides)) {
        if (entry?.h30 && typeof entry.h30 === 'object') {
            Object.keys(entry.h30).forEach(addDateIfRecent);
        }
    }
    if (Object.keys(updatedDailyRides).length > 0) {
        addDateIfRecent(dateStr);
    }
    const availableDates = Array.from(availableDateSet).sort();

    const dailyPayload = {
        parkId: park.id,
        date: dateStr,
        intervalMinutes: effectiveIntervalMinutes,
        lastUpdated: lastNowIso,
        rides: updatedDailyRides
    };

    const trackerPayload = {
        parkId: park.id,
        lastUpdated: lastNowIso,
        availableDates,
        rides: updatedTrackerRides
    };

    if (DRY_RUN) {
        const dailyKb = (Buffer.byteLength(JSON.stringify(dailyPayload), 'utf8') / 1024).toFixed(1);
        const trackerKb = (Buffer.byteLength(JSON.stringify(trackerPayload), 'utf8') / 1024).toFixed(1);
        console.log(`[DRY-RUN][${park.id}] park_rides_daily_history/${dailyDocId}: ${ticks.length} ticks, ${latestRideCount} atracciones (${dailyKb} KB), down=${latestDownCount}, refurb=${latestRefurbCount}`);
        console.log(`[DRY-RUN][${park.id}] park_rides_status_tracker/${park.id}: ${Object.keys(updatedTrackerRides).length} atracciones (${trackerKb} KB)`);
        return;
    }

    await Promise.all([
        db.collection('park_rides_daily_history').doc(dailyDocId).set(dailyPayload, { merge: false }),
        db.collection('park_rides_status_tracker').doc(park.id).set(trackerPayload, { merge: false })
    ]);
    console.log(`[${park.id}] Capa 3 volcada (${dateStr} ${lastTimeStr}, ${ticks.length} ticks): ${latestRideCount} atracciones en daily_history + status_tracker`);
}

async function writeParkAggregateSample(park, dateStr, timeStr, nowIso, liveData) {
    if (DRY_RUN) {
        console.log(`[DRY-RUN][${park.id}] park_daily_history (${dateStr} ${timeStr}): media=${liveData.avgWait}m, ab=${liveData.openRides}/${liveData.totalRides}`);
        return;
    }

    const docRef = db.collection('park_daily_history').doc(`${park.id}_${dateStr}`);
    const existingSnap = await docRef.get();
    const existingSamples = existingSnap.exists && Array.isArray(existingSnap.data().samples) ? existingSnap.data().samples : [];

    const sample = {
        time: timeStr,
        avgWait: liveData.avgWait,
        minWait: liveData.minWait,
        maxWait: liveData.maxWait,
        medianWait: liveData.medianWait,
        coastersAvg: liveData.coastersAvg,
        familyAvg: liveData.familyAvg,
        waterAvg: liveData.waterAvg,
        openRides: liveData.openRides,
        totalRides: liveData.totalRides,
        timestamp: nowIso
    };

    const allSamples = [...existingSamples, sample];
    const validAvgWaits = allSamples.map(s => s.avgWait).filter(w => typeof w === 'number' && w >= 0);
    const actualAvgWait = validAvgWaits.length > 0 ? Math.round(validAvgWaits.reduce((a, b) => a + b, 0) / validAvgWaits.length) : liveData.avgWait;
    const actualCrowdPercentage = Math.min(100, Math.round((actualAvgWait / 50) * 100));

    let actualCrowdLevel = 'MODERATE';
    if (actualAvgWait < 8) actualCrowdLevel = 'VERY_LOW';
    else if (actualAvgWait < 16) actualCrowdLevel = 'LOW';
    else if (actualAvgWait < 31) actualCrowdLevel = 'MODERATE';
    else if (actualAvgWait < 46) actualCrowdLevel = 'HIGH';
    else if (actualAvgWait < 61) actualCrowdLevel = 'VERY_HIGH';
    else actualCrowdLevel = 'EXTREME';

    const peakSample = allSamples.reduce((max, curr) => (curr.maxWait > (max?.maxWait || 0) ? curr : max), allSamples[0]);
    const peakHour = peakSample ? peakSample.time : timeStr;
    const peakMaxWait = peakSample ? peakSample.maxWait : liveData.maxWait;

    const dailySummary = {
        actualAvgWait,
        actualCrowdPercentage,
        actualCrowdLevel,
        peakHour,
        peakMaxWait,
        totalSamples: allSamples.length
    };

    await docRef.set({
        parkId: park.id,
        date: dateStr,
        lastUpdated: nowIso,
        dailySummary,
        samples: admin.firestore.FieldValue.arrayUnion(sample)
    }, { merge: true });

    console.log(`[${park.id}] Muestra agregada registrada (${dateStr} ${timeStr}): media=${liveData.avgWait}m (acum=${actualAvgWait}m / ${actualCrowdPercentage}%), mín=${liveData.minWait}m, máx=${liveData.maxWait}m, coasters=${liveData.coastersAvg}m, water=${liveData.waterAvg}m, ab=${liveData.openRides}/${liveData.totalRides}`);
}

const CONCURRENCY = 8;

async function runWithConcurrency(items, limit, worker) {
    let nextIndex = 0;
    const workerCount = Math.min(limit, items.length);
    const runners = Array.from({ length: workerCount }, async () => {
        while (nextIndex < items.length) {
            const currentIndex = nextIndex++;
            const item = items[currentIndex];
            try {
                await worker(item);
            } catch (err) {
                console.error(`Error procesando ${item.id}:`, err.message);
            }
        }
    });
    await Promise.all(runners);
}

async function main() {
    const scriptStartMs = Date.now();
    console.log(`--- Iniciando recopilación del histórico diario (samples=${SAMPLES_COUNT}, interval=${INTERVAL_MINUTES}m, concurrencia=${CONCURRENCY}) ---`);
    const parksToProcess = PARK_FILTER
        ? PARKS_DATA.filter(p => p.id.toLowerCase() === PARK_FILTER)
        : PARKS_DATA;

    if (PARK_FILTER && parksToProcess.length === 0) {
        console.error(`ERROR: Parque '${PARK_FILTER}' no encontrado en PARKS_DATA.`);
        process.exit(1);
    }

    // Mantiene `park_daily_history` con 1 sola escritura cada 30 min (sin latencia añadida)
    const parkDailyHistoryWritten = new Set();
    // Acumula los ticks de 5 min en memoria para volcar Capa 3 en 1 sola escritura por parque al final
    const rideBatchBuffers = new Map();

    try {
        for (let tick = 1; tick <= SAMPLES_COUNT; tick++) {
            const tickStartMs = Date.now();
            console.log(`\n=== Tick ${tick}/${SAMPLES_COUNT} (${new Date(tickStartMs).toISOString()}) ===`);
            let openParksInTick = 0;

            await runWithConcurrency(parksToProcess, CONCURRENCY, async (park) => {
                const { dateStr, timeStr, nowIso } = getParkLocalDateTime(park.timeZone);
                const nowMs = Date.now();

                const [scheduleState, liveData] = await Promise.all([
                    evaluateParkScheduleState(park, dateStr, timeStr, nowMs),
                    fetchLiveWaitTimes(park)
                ]);

                if (!liveData || liveData.openRides === 0) {
                    if (tick === 1) {
                        console.log(`[${park.id}] Sin atracciones operativas en este momento (${dateStr} ${timeStr}, horario=${scheduleState.status})`);
                    }
                    return;
                }

                if (!shouldRecordParkTick(park, scheduleState, liveData)) {
                    if (tick === 1) {
                        console.log(`[${park.id}] Descartado fuera de horario (${dateStr} ${timeStr}, horario=${scheduleState.status}, open=${liveData.openRides}/${liveData.totalRides}, wait>0=${liveData.positiveWaitRides})`);
                    }
                    return;
                }

                if (tick === 1 && scheduleState.status !== 'OPEN') {
                    console.log(`[${park.id}] Excepción activa fuera de horario oficial (${dateStr} ${timeStr}, horario=${scheduleState.status}, open=${liveData.openRides}/${liveData.totalRides}, wait>0=${liveData.positiveWaitRides})`);
                }

                openParksInTick++;

                // 1. Colección agregada `park_daily_history` (INTACTA: 1 escritura cada 30 min en el primer tick abierto)
                if (!parkDailyHistoryWritten.has(park.id)) {
                    parkDailyHistoryWritten.add(park.id);
                    await writeParkAggregateSample(park, dateStr, timeStr, nowIso, liveData);
                }

                // 2. Acumular snapshot en memoria para Capa 3 (`park_rides_daily_history` + `status_tracker`)
                if (Array.isArray(liveData.allRides) && liveData.allRides.length > 0) {
                    const bufferKey = `${park.id}_${dateStr}`;
                    if (!rideBatchBuffers.has(bufferKey)) {
                        rideBatchBuffers.set(bufferKey, { park, dateStr, ticks: [] });
                    }
                    rideBatchBuffers.get(bufferKey).ticks.push({
                        timeStr,
                        nowIso,
                        allRides: liveData.allRides
                    });
                }
            });

            console.log(`--- Tick ${tick}/${SAMPLES_COUNT} completado: ${openParksInTick} parques abiertos ---`);

            // Esperar al siguiente tick respetando el presupuesto máximo de 26 min para evitar solapamientos
            if (tick < SAMPLES_COUNT) {
                const targetNextMs = tickStartMs + INTERVAL_MINUTES * 60 * 1000;
                const remainingBudgetMs = MAX_BATCH_RUNTIME_MS - (Date.now() - scriptStartMs);
                const sleepMs = targetNextMs - Date.now();
                if (remainingBudgetMs <= 60 * 1000 || sleepMs > remainingBudgetMs) {
                    console.log(`Presupuesto de tiempo alcanzado (${Math.round((Date.now() - scriptStartMs) / 1000)}s); volcando lote anticipadamente.`);
                    break;
                }
                if (sleepMs > 0) {
                    console.log(`Esperando ${Math.round(sleepMs / 1000)}s hasta el siguiente tick...`);
                    await sleep(sleepMs);
                }
            }
        }
    } finally {
        // Volcar en paralelo todos los lotes de Capa 3 en UNA sola escritura por parque
        const batchEntries = Array.from(rideBatchBuffers.values());
        console.log(`\n--- Volcando Capa 3 en Firestore para ${batchEntries.length} parques ---`);
        await runWithConcurrency(batchEntries, CONCURRENCY, async (entry) => {
            try {
                await flushPerRideBatch(entry.park, entry.dateStr, entry.ticks);
            } catch (err) {
                console.error(`[${entry.park.id}] Error volcando Capa 3 por atracción:`, err.message);
            }
        });
    }

    const totalSec = Math.round((Date.now() - scriptStartMs) / 1000);
    console.log(`--- Recopilación del histórico diario completada en ${totalSec}s ---`);
    process.exit(0);
}

main();
