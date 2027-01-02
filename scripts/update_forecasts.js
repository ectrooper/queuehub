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

// 2. Configuración de los parques (coincide con ThemePark enum de Android)
const PARKS_CONFIG = {
    'WARNER': 'v1/parks/europe/spain/san-martin-de-la-vega/parque-warner-madrid',
    'PORT_AVENTURA': 'v1/parks/europe/spain/vila-seca/portaventura-park',
    'PAM': 'v1/parks/europe/spain/madrid/parque-de-atracciones-de-madrid',
    'FERRARI_LAND': 'v1/parks/europe/spain/vila-seca/ferrari-land',
    'EFTELING': 'v1/parks/europe/netherlands/kaatsheuvel/efteling',
    'PHANTASIALAND': 'v1/parks/europe/germany/bruehl/phantasialand',
    'DISNEYLAND_PARIS': 'v1/parks/europe/france/paris/disneyland-park',
    'DISNEY_ADVENTURE_WORLD': 'v1/parks/europe/france/paris/disney-adventure-world',
    'EUROPA_PARK': 'v1/parks/europe/germany/rust/europa-park',
    'PARC_ASTERIX': 'v1/parks/europe/france/plailly/parc-asterix',
    'WALIBI_RA': 'v1/parks/europe/france/lyon/walibi-rhone-alpes',
    'WALIBI_HOLLAND': 'v1/parks/europe/netherlands/biddinghuizen/walibi-holland',
    'WALIBI_BELGIUM': 'v1/parks/europe/belgium/wavre/walibi-belgium',
    'GARDALAND': 'v1/parks/europe/italy/ronchi/gardaland',
    'UNIVERSAL_HOLLYWOOD': 'v1/parks/north-america/united-states/los-angeles/universal-studios-hollywood',
    'SILVER_DOLLAR_CITY': 'v1/parks/north-america/united-states/branson/silver-dollar-city',
    'DISNEYLAND_CALIFORNIA': 'v1/parks/north-america/united-states/anaheim/disneyland-park',
    'DISNEY_CALIFORNIA_ADVENTURE': 'v1/parks/north-america/united-states/anaheim/disney-california-adventure-park',
    'DMK': 'v1/parks/north-america/united-states/orlando/magic-kingdom-park',
    'EPCOT': 'v1/parks/north-america/united-states/orlando/epcot',
    'DHS': 'v1/parks/north-america/united-states/orlando/disneys-hollywood-studios',
    'MOVIE_PARK_GER': 'v1/parks/europe/germany/bottrop/movie-park-germany',
    'ANIMAL_KINGDOM': 'v1/parks/north-america/united-states/orlando/disneys-animal-kingdom-theme-park',
    'UNIVERSAL_EPIC_UNIVERSE': 'v1/parks/north-america/united-states/orlando/universal-epic-universe',
    'UNIVERSAL_STUDIOS_FLORIDA': 'v1/parks/north-america/united-states/orlando/universal-studios-florida',
    'UNIVERSAL_ISLANDS_ADVENTURE': 'v1/parks/north-america/united-states/orlando/universal-islands-of-adventure',
    'SEAWORLD_ORLANDO': 'v1/parks/north-america/united-states/orlando/seaworld-orlando',
    'BUSCH_GARDENS_TAMPA': 'v1/parks/north-america/united-states/tampa/busch-gardens-tampa',
    'DOLLYWOOD': 'v1/parks/north-america/united-states/pigeon-forge/dollywood',
    'PLOPSA_BELGIUM': 'v1/parks/europe/belgium/de-panne/plopsaland-belgium',
    'PLOPSA_DE': 'v1/parks/europe/germany/hassloch/plopsaland-deutschland',
    'MIRABILANDIA': 'v1/parks/europe/italy/ravenna/mirabilandia',
    'BOBBEJAANLAND': 'v1/parks/europe/belgium/kasterlee/bobbejaanland',
    'ALTON_TOWERS': 'v1/parks/europe/united-kingdom/farley/alton-towers',
    'THORPE_PARK': 'v1/parks/europe/united-kingdom/chertsey/thorpe-park',
    'CHESSINGTON': 'v1/parks/europe/united-kingdom/chessington/chessington-world-of-adventures',
    'PAULTONS_PARK': 'v1/parks/europe/united-kingdom/havant/paultons-park',
    'BLACKPOOL': 'v1/parks/europe/united-kingdom/blackpool/blackpool-pleasure-beach',
    'TOVERLAND': 'v1/parks/europe/netherlands/sevenum/attractiepark-toverland',
    'ENERGYLANDIA': 'v1/parks/europe/poland/zator/energylandia',
    'HEIDE_PARK': 'v1/parks/europe/germany/soltau/heide-park',
    'HANSA_PARK': 'v1/parks/europe/germany/sierksdorf/hansa-park',
    'BELLEWAERDE': 'v1/parks/europe/belgium/ieper/bellewaerde',
    'LISEBERG': 'v1/parks/europe/sweden/gothenburg/liseberg',
    'CANADA_WONDERLAND': 'v1/parks/north-america/canada/vaughan/canadas-wonderland'
};

const API_KEY = (process.env.PARK_FAN_API_KEY || '').trim();
const USER_AGENT = 'QueueHub/2.2 (mailto:queuehub.inc@gmail.com)';
const MIN_REMAINING_QUOTA_GUARD = 5;

async function updateForecasts() {
    console.log('--- Iniciando actualización de previsiones puras de Park.fan ---');

    const headers = {
        'User-Agent': USER_AGENT,
        'Accept': 'application/json',
        ...(API_KEY ? { 'x-api-key': API_KEY } : {})
    };

    let okCount = 0;
    let failCount = 0;
    let authFailed = false;
    let rateLimitExhausted = false;
    let loggedKeyMeta = false;
    let lastRemainingHeader = null;

    function inspectQuotaHeaders(res, label) {
        const rem = res.headers.get('x-api-key-hourly-remaining') ?? res.headers.get('x-ratelimit-remaining');
        const exp = res.headers.get('x-api-key-expires');
        if (rem !== null) lastRemainingHeader = rem;
        if (!loggedKeyMeta && (rem !== null || exp !== null)) {
            console.log(`[park.fan] Key meta -> Hourly-Remaining: ${rem ?? 'n/a'} | Expires: ${exp ?? 'n/a'}`);
            loggedKeyMeta = true;
        }
        if (res.status === 429) {
            console.error(`[park.fan] Cuota horaria alcanzada (HTTP 429) en ${label}; deteniendo ejecución.`);
            rateLimitExhausted = true;
            return false;
        }
        const remNum = rem !== null ? parseInt(rem, 10) : NaN;
        if (!Number.isNaN(remNum) && remNum <= MIN_REMAINING_QUOTA_GUARD) {
            console.warn(`[park.fan] Freno preventivo activado (Hourly-Remaining=${remNum} <= ${MIN_REMAINING_QUOTA_GUARD}) en ${label}.`);
            rateLimitExhausted = true;
        }
        return true;
    }

    for (const [parkId, path] of Object.entries(PARKS_CONFIG)) {
        if (authFailed || rateLimitExhausted) break;

        try {
            console.log(`Procesando ${parkId}...`);

            // 1. Ruta /predictions/yearly (251+ días de calendario anual)
            const yearlyUrl = `https://api.park.fan/${path}/predictions/yearly`;
            const yearlyRes = await fetch(yearlyUrl, { headers });
            inspectQuotaHeaders(yearlyRes, `${parkId}/yearly`);

            if (!yearlyRes.ok) {
                const body = (await yearlyRes.text().catch(() => '')).slice(0, 400);
                if (yearlyRes.status === 401) {
                    authFailed = true;
                }
                if (yearlyRes.status === 429) {
                    break;
                }
                throw new Error(`Error en yearly HTTP: ${yearlyRes.status}${body ? ` | ${body}` : ''}`);
            }
            const yearlyData = await yearlyRes.json();

            // 2. Ruta /calendar (Detalle rico a 31 días con curva hourly, clima y atracciones)
            let calendarMapByDate = {};
            if (!rateLimitExhausted) {
                try {
                    const calendarUrl = `https://api.park.fan/${path}/calendar`;
                    const calRes = await fetch(calendarUrl, { headers });
                    inspectQuotaHeaders(calRes, `${parkId}/calendar`);
                    if (calRes.ok) {
                        const calData = await calRes.json();
                        (calData.days || []).forEach(d => {
                            if (d.date) calendarMapByDate[d.date] = d;
                        });
                    }
                } catch (err) {
                    console.log(`Info calendar ${parkId}: ${err.message}`);
                }
            }

            // 3. Ruta /best-days (Estadística de afluencia por día de la semana)
            let byDayOfWeek = [];
            if (!rateLimitExhausted) {
                try {
                    const bestDaysUrl = `https://api.park.fan/${path}/best-days`;
                    const bestRes = await fetch(bestDaysUrl, { headers });
                    inspectQuotaHeaders(bestRes, `${parkId}/best-days`);
                    if (bestRes.ok) {
                        const bestData = await bestRes.json();
                        byDayOfWeek = bestData.byDayOfWeek || [];
                    }
                } catch (err) {
                    console.log(`Info best-days ${parkId}: ${err.message}`);
                }
            }

            // 4. Mapear festivos y aplicar regla de traslado de domingo a lunes
            const holidayMap = {};
            (yearlyData.holidays || []).forEach(h => {
                if (!h.date) return;
                holidayMap[h.date] = {
                    isHoliday: h.isHoliday !== false,
                    isBridgeDay: !!h.isBridgeDay,
                    isSchoolVacation: !!h.isSchoolVacation,
                    holidayName: h.holidayName || null
                };

                // Si un festivo es en domingo, trasladarlo automáticamente al lunes posterior
                try {
                    const d = new Date(h.date + 'T00:00:00Z');
                    if (d.getUTCDay() === 0 && h.isHoliday !== false) {
                        d.setUTCDate(d.getUTCDate() + 1);
                        const monStr = d.toISOString().split('T')[0];
                        if (!holidayMap[monStr]) {
                            holidayMap[monStr] = {
                                isHoliday: true,
                                isBridgeDay: false,
                                isSchoolVacation: false,
                                holidayName: `${h.holidayName || "Festivo"} (Trasladado)`
                            };
                        }
                    }
                } catch (_) {}
            });

            // Fusionar predicciones anuales con el detalle rico de /calendar y la info de festivos
            const mergedPredictions = (yearlyData.predictions || []).map(p => {
                const calDay = calendarMapByDate[p.date];
                const holInfo = holidayMap[p.date];

                // Calcular menor y mayor hora prevista si existe el array hourly
                let minWaitPredictedTime = "";
                let maxWaitPredictedTime = "";
                if (calDay && Array.isArray(calDay.hourly) && calDay.hourly.length > 0) {
                    const minObj = calDay.hourly.reduce((prev, curr) => (curr.predictedWaitTime < prev.predictedWaitTime ? curr : prev), calDay.hourly[0]);
                    const maxObj = calDay.hourly.reduce((prev, curr) => (curr.predictedWaitTime >= prev.predictedWaitTime ? curr : prev), calDay.hourly[0]);

                    if (minObj && minObj.hour != null) {
                        minWaitPredictedTime = `${minObj.hour}:00h (~${minObj.predictedWaitTime} min)`;
                    }
                    if (maxObj && maxObj.hour != null) {
                        maxWaitPredictedTime = `${maxObj.hour}:00h (~${maxObj.predictedWaitTime} min)`;
                    }
                }

                // Calcular horas de apertura si existen en calDay.hours
                let operatingHours = "";
                if (calDay && calDay.hours && calDay.hours.openingTime && calDay.hours.closingTime) {
                    try {
                        const openDate = new Date(calDay.hours.openingTime);
                        const closeDate = new Date(calDay.hours.closingTime);
                        let diffMs = closeDate.getTime() - openDate.getTime();
                        if (diffMs < 0) diffMs += 24 * 60 * 60 * 1000;
                        const hours = Math.round(diffMs / (1000 * 60 * 60));
                        if (hours > 0 && hours <= 24) operatingHours = `${hours}h`;
                    } catch (_) {}
                }

                return {
                    ...p,
                    ...(calDay || {}),
                    date: p.date || "",
                    crowdLevel: p.crowdLevel || (calDay && calDay.crowdLevel) || "",
                    confidencePercentage: Number(p.confidencePercentage || 0),
                    recommendation: p.recommendation || (calDay && calDay.recommendation) || "",
                    avgWaitTime: Number(p.avgWaitTime || (calDay && calDay.headlinerForecast && calDay.headlinerForecast.avgWait) || 0),
                    operatingHours: operatingHours,
                    minWaitPredictedTime: minWaitPredictedTime,
                    maxWaitPredictedTime: maxWaitPredictedTime,
                    isHoliday: holInfo ? holInfo.isHoliday : (calDay && calDay.isHoliday) || false,
                    isBridgeDay: holInfo ? holInfo.isBridgeDay : (calDay && calDay.isBridgeDay) || false,
                    isSchoolVacation: holInfo ? holInfo.isSchoolVacation : (calDay && calDay.isSchoolVacation) || false,
                    holidayName: holInfo ? holInfo.holidayName : (calDay && calDay.holidayName) || null
                };
            });

            // Reconstruir lista consolidada de holidays
            const consolidatedHolidays = Object.entries(holidayMap).map(([date, h]) => ({
                date,
                isHoliday: h.isHoliday,
                isBridgeDay: h.isBridgeDay,
                isSchoolVacation: h.isSchoolVacation,
                holidayName: h.holidayName
            }));

            // Guardar documento consolidado en Firestore
            await db.collection('park_forecasts').doc(parkId).set({
                ...yearlyData,
                parkId: parkId,
                lastUpdated: admin.firestore.FieldValue.serverTimestamp(),
                byDayOfWeek: byDayOfWeek,
                holidays: consolidatedHolidays,
                predictions: mergedPredictions
            });

            okCount++;
            console.log(`✅ ${parkId} actualizado con éxito con predicciones puras.`);
            await new Promise(resolve => setTimeout(resolve, 300));

        } catch (error) {
            failCount++;
            console.error(`❌ Error procesando ${parkId}:`, error.message);
        }
    }

    console.log(
        `--- Proceso finalizado (ok=${okCount}, errores=${failCount}` +
        (lastRemainingHeader !== null ? `, rateRem=${lastRemainingHeader}` : '') +
        ') ---'
    );
    if (rateLimitExhausted) {
        console.warn('AVISO: Cuota horaria de park.fan próxima a agotarse o alcanzada; los parques ya procesados quedaron guardados.');
    }
    if (authFailed || (okCount === 0 && !rateLimitExhausted)) {
        console.error('ERROR: No se pudo actualizar ningún parque en park.fan. Revisa PARK_FAN_API_KEY y los permisos de la clave.');
        process.exit(1);
    }
    process.exit(0);
}

updateForecasts();
