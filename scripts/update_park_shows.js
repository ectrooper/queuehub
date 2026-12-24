const admin = require('firebase-admin');

// 1. Configuración de Firebase Admin
if (process.env.FIREBASE_SERVICE_ACCOUNT) {
    try {
        const serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT);
        if (admin.apps.length === 0) {
            admin.initializeApp({
                credential: admin.credential.cert(serviceAccount)
            });
        }
    } catch (e) {
        console.error('Error al inicializar Firebase Admin:', e.message);
    }
}

const db = admin.apps.length > 0 ? admin.firestore() : null;

const USER_AGENT = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36';

function getUpcomingOperatingDates(daysCount = 30) {
    const dates = [];
    const now = new Date();
    for (let i = 0; i < daysCount; i++) {
        const d = new Date(now.getTime() + i * 86400000);
        dates.push(d.toISOString().split('T')[0]);
    }
    return dates;
}

function formatDateForOpenDays(dateStr) {
    if (!dateStr || typeof dateStr !== 'string') return dateStr;
    const parts = dateStr.split('-');
    if (parts.length === 3) {
        const year = parts[0];
        const month = parseInt(parts[1], 10);
        const day = parseInt(parts[2], 10);
        return `${year}-${month}-${day}`;
    }
    return dateStr;
}

const CONTINUOUS_THRESHOLD_MINUTES = 45;

function normalizeTimeHHMM(raw) {
    if (!raw || typeof raw !== 'string') return '';
    const match = raw.trim().match(/^(\d{1,2}):(\d{1,2})/);
    if (!match) return '';
    const hNum = parseInt(match[1], 10);
    const minStr = match[2].length === 1 ? match[2].padEnd(2, '0') : match[2];
    const mNum = parseInt(minStr, 10);
    if (isNaN(hNum) || isNaN(mNum) || hNum < 0 || hNum > 23 || mNum < 0 || mNum > 59) return '';
    return `${String(hNum).padStart(2, '0')}:${String(mNum).padStart(2, '0')}`;
}

function timeToMinutes(hhmm) {
    const norm = normalizeTimeHHMM(hhmm);
    if (!norm) return null;
    const [h, m] = norm.split(':').map(Number);
    return h * 60 + m;
}

function computeDurationMinutes(startHHMM, endHHMM) {
    const s = timeToMinutes(startHHMM);
    const e = timeToMinutes(endHHMM);
    if (s === null || e === null) return null;
    let diff = e - s;
    if (diff < 0) diff += 1440;
    return diff > 0 ? diff : null;
}

function buildFormattedTimeSlot(startRaw, endRaw) {
    const start = normalizeTimeHHMM(startRaw);
    if (!start) return null;
    const end = normalizeTimeHHMM(endRaw);
    if (end) {
        const dur = computeDurationMinutes(start, end);
        if (dur !== null && dur > CONTINUOUS_THRESHOLD_MINUTES) {
            return { formatted: `${start} - ${end}`, durationMinutes: null, isRange: true };
        }
        if (dur !== null && dur > 0) {
            return { formatted: start, durationMinutes: dur, isRange: false };
        }
    }
    return { formatted: start, durationMinutes: null, isRange: false };
}

function parseSessionWithDuration(startRaw, durRaw) {
    const start = normalizeTimeHHMM(startRaw);
    if (!start) return null;
    if (!durRaw || typeof durRaw !== 'string' || !durRaw.trim()) {
        return { formatted: start, durationMinutes: null, isRange: false };
    }

    const durClean = durRaw.replace(/\s+/g, ' ').trim();
    const endMatch = durClean.match(/^-?\s*(\d{1,2}:\d{1,2})(.*)$/);
    if (endMatch) {
        const end = normalizeTimeHHMM(endMatch[1]);
        const suffix = (endMatch[2] || '').trim();
        if (end && suffix) {
            return { formatted: `${start} - ${end} ${suffix}`, durationMinutes: null, isRange: true };
        }
        if (end) {
            return buildFormattedTimeSlot(start, end);
        }
    }

    const minsMatch = durClean.match(/^(\d{1,3})\s*(?:min|mins|minutos|m|')\.?$/i);
    if (minsMatch) {
        const mins = parseInt(minsMatch[1], 10);
        if (mins > 0 && mins <= CONTINUOUS_THRESHOLD_MINUTES) {
            return { formatted: start, durationMinutes: mins, isRange: false };
        }
    }

    return { formatted: `${start} ${durClean}`.replace(/\s+/g, ' ').trim(), durationMinutes: null, isRange: durClean.includes('-') };
}

function parseTextTimeEntry(textRaw) {
    if (!textRaw || typeof textRaw !== 'string') return null;
    const clean = textRaw.replace(/\s+/g, ' ').trim();
    if (!clean) return null;

    const rangeMatch = clean.match(/^(\d{1,2}:\d{1,2})\s*[-–a]\s*(\d{1,2}:\d{1,2})(.*)$/i);
    if (rangeMatch) {
        const start = normalizeTimeHHMM(rangeMatch[1]);
        const end = normalizeTimeHHMM(rangeMatch[2]);
        const suffix = (rangeMatch[3] || '').trim();
        if (start && end) {
            if (suffix) {
                return { formatted: `${start} - ${end} ${suffix}`, durationMinutes: null, isRange: true };
            }
            return buildFormattedTimeSlot(start, end);
        }
    }

    const singleMatch = clean.match(/^(\d{1,2}:\d{1,2})$/);
    if (singleMatch) {
        const start = normalizeTimeHHMM(singleMatch[1]);
        if (start) return { formatted: start, durationMinutes: null, isRange: false };
    }

    return { formatted: clean, durationMinutes: null, isRange: clean.includes('-') };
}

function sortTimesByStart(timesList) {
    return timesList.sort((a, b) => {
        const ma = String(a).match(/(\d{1,2}:\d{2})/);
        const mb = String(b).match(/(\d{1,2}:\d{2})/);
        const ta = ma ? normalizeTimeHHMM(ma[1]) : String(a);
        const tb = mb ? normalizeTimeHHMM(mb[1]) : String(b);
        return ta.localeCompare(tb);
    });
}

function isDateRangeMatch(startRaw, endRaw, targetDateIso) {
    if (!targetDateIso || !startRaw || !endRaw) return true;
    const startParts = String(startRaw).split('-');
    const endParts = String(endRaw).split('-');
    if (startParts.length === 3 && endParts.length === 3) {
        const drStartIso = `${startParts[2]}-${startParts[1].padStart(2, '0')}-${startParts[0].padStart(2, '0')}`;
        const drEndIso = `${endParts[2]}-${endParts[1].padStart(2, '0')}-${endParts[0].padStart(2, '0')}`;
        return targetDateIso >= drStartIso && targetDateIso <= drEndIso;
    }
    return true;
}

function parseShowtimesFromDoc(doc, targetDateIso) {
    const times = [];
    let durationMinutes = null;
    let hasRange = false;

    const addSlot = (slot) => {
        if (!slot || !slot.formatted) return;
        if (!times.includes(slot.formatted)) {
            times.push(slot.formatted);
        }
        if (slot.isRange) {
            hasRange = true;
        } else if (slot.durationMinutes != null && durationMinutes === null) {
            durationMinutes = slot.durationMinutes;
        }
    };

    const extractFromDateRange = (dr) => {
        const timeRanges = dr.timeRanges || dr['Time Ranges'] || [];
        timeRanges.forEach(tr => {
            const start = tr.timeStart || tr['Start Time'] || tr.startTime;
            const end = tr.timeEnd || tr['End Time'] || tr.endTime;
            addSlot(buildFormattedTimeSlot(start, end));
        });

        const sessionRanges = dr.sessionRanges || dr['Session Ranges'] || [];
        sessionRanges.forEach(sr => {
            const start = sr.startSession || sr['Start Session'] || sr.start;
            const dur = sr.duration || sr['Duration'];
            addSlot(parseSessionWithDuration(start, dur));
        });

        const textRanges = dr.textProductRanges || dr['Text Product Ranges'] || [];
        textRanges.forEach(tpr => {
            const txt = tpr.text || tpr['Text'];
            addSlot(parseTextTimeEntry(txt));
        });
    };

    // 1. Parsear schedules_s (soporta timeRanges, sessionRanges y textProductRanges)
    if (doc.schedules_s) {
        try {
            const parsed = typeof doc.schedules_s === 'string' ? JSON.parse(doc.schedules_s) : doc.schedules_s;
            const schedArr = Array.isArray(parsed) ? parsed : (parsed ? [parsed] : []);
            schedArr.forEach(sch => {
                const dateRanges = sch.dateRanges || sch['Date Ranges'] || [];
                dateRanges.forEach(dr => {
                    const startRaw = dr.startDate || dr['Start Date'];
                    const endRaw = dr.endDate || dr['End Date'];
                    if (isDateRangeMatch(startRaw, endRaw, targetDateIso)) {
                        extractFromDateRange(dr);
                    }
                });
            });
        } catch (_) {}
    }

    // 2. Parsear openinghour (puede venir como objeto único o array)
    if (times.length === 0 && doc.openinghour) {
        try {
            const parsed = typeof doc.openinghour === 'string' ? JSON.parse(doc.openinghour) : doc.openinghour;
            const ohArr = Array.isArray(parsed) ? parsed : (parsed ? [parsed] : []);
            ohArr.forEach(oh => {
                const ranges = oh['Date Ranges'] || oh.dateRanges || [];
                ranges.forEach(dr => {
                    const startRaw = dr['Start Date'] || dr.startDate;
                    const endRaw = dr['End Date'] || dr.endDate;
                    if (isDateRangeMatch(startRaw, endRaw, targetDateIso)) {
                        extractFromDateRange(dr);
                    }
                });
            });
        } catch (_) {}
    }

    // 3. Fallback hours_ss
    if (times.length === 0 && doc.hours_ss) {
        const rawHours = Array.isArray(doc.hours_ss) ? doc.hours_ss : [doc.hours_ss.toString()];
        rawHours.forEach(h => addSlot(parseTextTimeEntry(String(h))));
    }

    sortTimesByStart(times);
    return {
        times,
        durationMinutes: hasRange ? null : durationMinutes
    };
}

// Conector Stay App API
const STAY_PARK_CONFIG = {
    '32581':          { hash: 'QboN', type: 'service',  id: 114530 }, // Parque Warner Madrid
    '1088':           { hash: 'QboN', type: 'service',  id: 114530 },
    '32580':          { hash: 'QRMy', type: 'service',  id: 117626 }, // Parque de Atracciones de Madrid
    '1104':           { hash: 'QRMy', type: 'service',  id: 117626 },
    'movie_park_ger': { hash: '24678714-3889-4f52-86be-770d5b066924', type: 'category', id: 19022 }, // Movie Park Germany
    'mirabilandia':   { hash: 'm5Oo', type: 'category', id: 22495 },  // Mirabilandia
    '1111':           { hash: 'm5Oo', type: 'category', id: 22495 },
    'bobbejaanland':  { hash: 'mGvE', type: 'category', id: 68273 },  // Bobbejaanland
    '1109':           { hash: 'mGvE', type: 'category', id: 68273 }
};

const STAY_CMS_JWT = (process.env.STAY_CMS_JWT || '').trim();

function getStayAppLocation(item, establishmentId) {
    const name = (item.translatableName?.es || item.translatableName?.en || item.translatableName?.de || item.translatableName?.it || item.translatableName?.nl || item.name || '').trim();
    const nameLower = name.toLowerCase();

    let venue = "";
    let area = "";

    if (establishmentId === '32581' || establishmentId === '1088') { // Parque Warner
        if (nameLower.includes("santa's magical bell") || nameLower.includes('christmas tale') || nameLower.includes('musical') || nameLower.includes('dreamers') || nameLower.includes('drácula') || nameLower.includes('rockin')) {
            venue = "Teatro Hollywood";
            area = "Hollywood Boulevard";
        } else if (nameLower.includes('reino de cristal') || nameLower.includes('bubble christmas') || nameLower.includes('cine') || nameLower.includes('4d')) {
            venue = "Teatro Chino";
            area = "Hollywood Boulevard";
        } else if (nameLower.includes('stunt') || nameLower.includes('policía') || nameLower.includes('policia')) {
            venue = "Stunt Arena";
            area = nameLower.includes('policía') ? "Movie World Studios" : "DC Super Heroes World";
        } else if (nameLower.includes('dance festival') || (nameLower.includes('looney tunes') && nameLower.includes('festival'))) {
            venue = "Teatro de Mascotas";
            area = "Cartoon Village";
        } else if (nameLower.includes('taller de papá noel') || nameLower.includes('taller de papa noel')) {
            venue = "Refugio de Papá Noel";
            area = "Old West Territory";
        } else if (nameLower.includes('reyes magos')) {
            venue = "Jaima de los Reyes Magos";
            area = "Hollywood Boulevard";
        } else if (nameLower.includes('happy holiday') || nameLower.includes('parade') || nameLower.includes('desfile') || nameLower.includes('árbol') || nameLower.includes('arbol')) {
            venue = "Avenida Principal";
            area = "Hollywood Boulevard";
        } else if (nameLower.includes('dodge city') || nameLower.includes('saloon')) {
            venue = "Plaza Old West";
            area = "Old West Territory";
        } else if (nameLower.includes('acme')) {
            venue = "Fábrica ACME";
            area = "Cartoon Village";
        } else {
            if (nameLower.includes('hollywood')) area = "Hollywood Boulevard";
            else if (nameLower.includes('cartoon')) area = "Cartoon Village";
            else if (nameLower.includes('old west')) area = "Old West Territory";
            else if (nameLower.includes('dc') || nameLower.includes('batman') || nameLower.includes('gotham') || nameLower.includes('supervillanos') || nameLower.includes('superhéroes') || nameLower.includes('superheroes') || nameLower.includes('justice league')) area = "DC Super Heroes World";
            else if (nameLower.includes('movie world') || nameLower.includes('studios') || nameLower.includes('casablanca') || nameLower.includes('new york')) area = "Movie World Studios";
        }

        if (!area) {
            const lat = item.place?.point?.latitude;
            const lon = item.place?.point?.longitude;
            if (lat && lon) {
                if (lon < -3.5950) {
                    area = lat > 40.2300 ? 'Cartoon Village' : 'Old West Territory';
                } else if (lon > -3.5930) {
                    area = lat < 40.2300 ? 'DC Super Heroes World' : 'Movie World Studios';
                } else {
                    area = 'Hollywood Boulevard';
                }
            }
        }

        if (!area) area = "Parque Warner Madrid";
        return venue ? `${venue} (${area})` : area;

    } else if (establishmentId === '32580' || establishmentId === '1104') { // PAM
        if (nameLower.includes('teatro') || nameLower.includes('lumina') || nameLower.includes('reyes magos') || nameLower.includes('carta')) {
            venue = "Gran Teatro Auditorio";
            area = "Plaza Central";
        } else if (nameLower.includes('nickelodeon') || nameLower.includes('esponja') || nameLower.includes('patrulla')) {
            venue = "Escenario Nickelodeon";
            area = "Nickelodeon Land";
        } else if (nameLower.includes('papá noel') || nameLower.includes('papa noel')) {
            venue = "Casita de Papá Noel";
            area = "Zona Infantil";
        } else if (nameLower.includes('walking dead')) {
            venue = "Pasaje The Walking Dead";
            area = "Zona de Naturaleza";
        } else {
            area = "Parque de Atracciones de Madrid";
        }

        return venue ? `${venue} (${area})` : area;
    }

    // Ubicación directa de la API de Stay App si existe
    const directLoc = item.locationDescription?.es || item.locationDescription?.en || item.locationDescription?.de || item.locationDescription?.it || item.locationDescription?.nl;
    if (directLoc && directLoc.trim()) {
        return directLoc.trim();
    }

    return "Parque";
}

async function fetchStayAppShows(establishmentId, sourceName) {
    try {
        const cfg = STAY_PARK_CONFIG[establishmentId];
        if (!cfg) return [];
        if (!STAY_CMS_JWT) {
            console.log(`Nota: STAY_CMS_JWT no configurada; se omite Stay App API para ${establishmentId}.`);
            return [];
        }

        const showsMap = new Map();

        const recordEventOnShow = (show, eventDay, startRaw, endRaw) => {
            if (!eventDay || !startRaw) return;
            const slot = buildFormattedTimeSlot(startRaw, endRaw);
            if (!slot || !slot.formatted) return;

            if (!show.dates[eventDay]) show.dates[eventDay] = [];
            if (!show.dates[eventDay].includes(slot.formatted)) {
                show.dates[eventDay].push(slot.formatted);
            }
            if (!show.showtimes.includes(slot.formatted)) {
                show.showtimes.push(slot.formatted);
            }
            if (slot.isRange) {
                show._hasRange = true;
                show.durationMinutes = null;
            } else if (!show._hasRange && slot.durationMinutes != null && show.durationMinutes == null) {
                show.durationMinutes = slot.durationMinutes;
            }
        };

        if (cfg.type === 'service') {
            // RUTA TIPO A: Servicio Contenedor (Grouping)
            const url = `https://api-manager.production.stay-app.com/api/v1/service/${cfg.id}`;
            const res = await fetch(url, {
                headers: {
                    'User-Agent': 'ParqueWarner/3.2.0 (Android; Mobile)',
                    'Authorization': `Bearer ${STAY_CMS_JWT}`,
                    'Stay-Establishment': cfg.hash,
                    'Accept': 'application/json'
                }
            });

            if (res.ok) {
                const json = await res.json();
                const groupings = json.data?.grouping || [];

                groupings.forEach(g => {
                    const items = g.list || [];
                    items.forEach(item => {
                        const name = item.translatableName?.es || item.translatableName?.en || item.translatableName?.de || item.translatableName?.it || item.translatableName?.nl;
                        const itemId = item.id;
                        if (itemId && name) {
                            const location = getStayAppLocation(item, establishmentId);
                            showsMap.set(itemId, {
                                id: `stay_${itemId}`,
                                name: name.trim(),
                                locationName: location,
                                status: 'OPERATING',
                                dates: {},
                                showtimes: [],
                                durationMinutes: null,
                                source: sourceName,
                                _hasRange: false
                            });
                        }
                    });

                    const calendar = g.calendar || [];
                    calendar.forEach(ev => {
                        const svcId = ev.service;
                        if (showsMap.has(svcId)) {
                            recordEventOnShow(showsMap.get(svcId), ev.eventDay, ev.hour, ev.endHour);
                        }
                    });
                });
            }
        } else if (cfg.type === 'category') {
            // RUTA TIPO B: Calendario por Categoría con Rango de Fechas
            const now = new Date();
            const startStr = now.toISOString().split('T')[0];
            const end = new Date(now.getTime() + 30 * 86400000);
            const endStr = end.toISOString().split('T')[0];

            const url = `https://api-manager.production.stay-app.com/api/v1/service/37/category/${cfg.id}/calendar?startDate=${startStr}&endDate=${endStr}`;
            const res = await fetch(url, {
                headers: {
                    'User-Agent': 'ParqueWarner/3.2.0 (Android; Mobile)',
                    'Authorization': `Bearer ${STAY_CMS_JWT}`,
                    'Stay-Establishment': cfg.hash,
                    'Accept': 'application/json'
                }
            });

            if (res.ok) {
                const json = await res.json();
                const events = Array.isArray(json.data) ? json.data : (Array.isArray(json) ? json : []);

                events.forEach(ev => {
                    const name = ev.translatableName?.es || ev.translatableName?.en || ev.translatableName?.de || ev.translatableName?.it || ev.translatableName?.nl;
                    if (!name || name.toLowerCase().includes('geschlossen') || name.toLowerCase().includes('chiuso')) return;

                    const svcId = ev.service || ev.id;
                    const keyName = name.trim();
                    const location = getStayAppLocation(ev, establishmentId);

                    if (!showsMap.has(keyName)) {
                        showsMap.set(keyName, {
                            id: `stay_${svcId}`,
                            name: keyName,
                            locationName: location,
                            status: 'OPERATING',
                            dates: {},
                            showtimes: [],
                            durationMinutes: null,
                            source: sourceName,
                            _hasRange: false
                        });
                    }

                    recordEventOnShow(showsMap.get(keyName), ev.eventDay, ev.hour, ev.endHour);
                });
            }
        }

        // Devolver solo espectáculos que tengan pases o eventos programados, ordenados por fecha y hora
        const activeShows = Array.from(showsMap.values())
            .filter(s => Object.keys(s.dates).length > 0)
            .map(s => {
                const sortedDates = {};
                Object.keys(s.dates).sort().forEach(day => {
                    sortedDates[day] = sortTimesByStart([...s.dates[day]]);
                });
                const firstDay = Object.keys(sortedDates)[0];
                const out = {
                    id: s.id,
                    name: s.name,
                    locationName: s.locationName,
                    status: s.status,
                    dates: sortedDates,
                    showtimes: firstDay ? [...sortedDates[firstDay]] : sortTimesByStart([...s.showtimes]),
                    source: s.source
                };
                if (!s._hasRange && s.durationMinutes != null) {
                    out.durationMinutes = s.durationMinutes;
                }
                return out;
            });
        return activeShows;
    } catch (e) {
        console.log(`Nota: Stay App API para ${establishmentId} no devolvió datos adicionales:`, e.message);
    }
    return [];
}

const MATCH_STOP_WORDS = new Set([
    'el', 'la', 'los', 'las', 'de', 'del', 'en', 'con', 'y', 'al', 'un', 'una', 'por', 'para',
    'the', 'of', 'and', 'with', 'a', 'an', 'in', 'on', 'at', 'by', 'for', 'to',
    'der', 'die', 'das', 'und', 'mit', 'im', 'in', 'von', 'zu',
    'il', 'lo', 'gli', 'le', 'di', 'da', 'e', 'con', 'nel', 'nella',
    'het', 'van', 'en', 'met', 'op', 'in'
]);

function normalizeShowName(name) {
    return String(name || '')
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toLowerCase()
        .replace(/[™®©]/g, '')
        .replace(/[^a-z0-9\s]/g, ' ')
        .replace(/\s+/g, ' ')
        .trim();
}

function getCoreTokens(name) {
    return normalizeShowName(name)
        .split(' ')
        .filter(t => t.length > 0 && !MATCH_STOP_WORDS.has(t));
}

function isOrderedTokenSubset(shorter, longer) {
    if (shorter.length < 2 || shorter.length > longer.length) return false;
    let i = 0;
    for (let j = 0; j < longer.length && i < shorter.length; j++) {
        if (longer[j] === shorter[i]) i++;
    }
    return i === shorter.length;
}

function areSameShow(nameA, nameB) {
    const normA = normalizeShowName(nameA);
    const normB = normalizeShowName(nameB);
    if (!normA || !normB) return false;
    if (normA === normB) return true;

    const tokensA = getCoreTokens(nameA);
    const tokensB = getCoreTokens(nameB);
    if (tokensA.length === 0 || tokensB.length === 0) return false;
    if (tokensA.join(' ') === tokensB.join(' ')) return true;

    if (isOrderedTokenSubset(tokensA, tokensB) || isOrderedTokenSubset(tokensB, tokensA)) {
        return true;
    }

    return false;
}

function pickBestLocation(webLoc, appLoc) {
    const generic = new Set(['', 'parque', 'parque warner madrid', 'parque de atracciones de madrid', 'movie park germany', 'mirabilandia', 'bobbejaanland']);
    const w = (webLoc || '').trim();
    const a = (appLoc || '').trim();
    if (a && a.includes('(')) return a;
    if (a && !generic.has(a.toLowerCase()) && generic.has(w.toLowerCase())) return a;
    return w || a || 'Parque';
}

function mergeShowsList(webShows, appShows) {
    const merged = (webShows || []).map(w => ({
        ...w,
        name: (w.name || '').trim(),
        dates: Object.fromEntries(
            Object.entries(w.dates || {})
                .filter(([, arr]) => Array.isArray(arr) && arr.length > 0)
                .map(([d, arr]) => [d, sortTimesByStart([...arr])])
        ),
        showtimes: sortTimesByStart([...(w.showtimes || [])])
    }));

    (appShows || []).forEach(appShow => {
        const matchIdx = merged.findIndex(existing => areSameShow(existing.name, appShow.name));

        if (matchIdx !== -1) {
            const existing = merged[matchIdx];
            const mergedDates = {};
            const allDateKeys = new Set([
                ...Object.keys(existing.dates || {}),
                ...Object.keys(appShow.dates || {})
            ]);

            Array.from(allDateKeys).sort().forEach(dateKey => {
                const appTimes = appShow.dates?.[dateKey] || [];
                const webTimes = existing.dates?.[dateKey] || [];
                // Para días presentes en Stay App, priorizar sus horarios en vivo; para fechas futuras, conservar Web
                if (appTimes.length > 0) {
                    mergedDates[dateKey] = sortTimesByStart([...appTimes]);
                } else if (webTimes.length > 0) {
                    mergedDates[dateKey] = sortTimesByStart([...webTimes]);
                }
            });

            const sortedDateKeys = Object.keys(mergedDates).sort();
            const primaryShowtimes = sortedDateKeys.length > 0
                ? [...mergedDates[sortedDateKeys[0]]]
                : sortTimesByStart([...(appShow.showtimes || existing.showtimes || [])]);

            const resolvedDuration = appShow.durationMinutes ?? existing.durationMinutes ?? null;

            const updated = {
                id: existing.id,
                name: (appShow.name || existing.name).trim(),
                locationName: pickBestLocation(existing.locationName, appShow.locationName),
                status: existing.status || appShow.status || 'OPERATING',
                dates: mergedDates,
                showtimes: primaryShowtimes,
                source: appShow.source || existing.source
            };
            if (resolvedDuration != null) {
                updated.durationMinutes = resolvedDuration;
            }
            merged[matchIdx] = updated;
        } else {
            merged.push(appShow);
        }
    });

    // Limpiar entradas huérfanas sin ningún pase en ninguna fecha y recalcular showtimes por fecha más próxima
    return merged
        .filter(s => Object.keys(s.dates || {}).length > 0 || (s.showtimes || []).length > 0)
        .map(s => {
            const sortedDates = {};
            Object.keys(s.dates || {}).sort().forEach(d => {
                if (Array.isArray(s.dates[d]) && s.dates[d].length > 0) {
                    sortedDates[d] = sortTimesByStart([...s.dates[d]]);
                }
            });
            const firstDay = Object.keys(sortedDates)[0];
            const cleanShow = {
                id: s.id,
                name: s.name.trim(),
                locationName: s.locationName,
                status: s.status || 'OPERATING',
                dates: sortedDates,
                showtimes: firstDay ? [...sortedDates[firstDay]] : sortTimesByStart([...(s.showtimes || [])]),
                source: s.source
            };
            if (s.durationMinutes != null) {
                cleanShow.durationMinutes = s.durationMinutes;
            }
            return cleanShow;
        });
}

function parsePortAventuraDuration(text) {
    if (!text || typeof text !== 'string') {
        return { durationMinutes: null, durationText: null };
    }
    const normalized = text.trim();
    // 1. Rango de minutos: ej. "Duración: 20-30 min", "20 - 30 min.", "15–20 minutos"
    const rangeMatch = normalized.match(/(\d{1,3})\s*[-–]\s*(\d{1,3})\s*(?:min(?:utos?)?\.?|m\b)/i);
    if (rangeMatch) {
        const minVal = parseInt(rangeMatch[1], 10);
        const maxVal = parseInt(rangeMatch[2], 10);
        if (minVal > 0 && maxVal >= minVal && maxVal <= 240) {
            if (minVal === maxVal) {
                return { durationMinutes: minVal, durationText: null };
            }
            return { durationMinutes: null, durationText: `${minVal}-${maxVal}` };
        }
    }
    // 2. Duración única en minutos: ej. "Duración: 16 min.", "8 minutos", "30 min aprox."
    const singleMatch = normalized.match(/(\d{1,3})\s*(?:min(?:utos?)?\.?|m\b)/i);
    if (singleMatch) {
        const mins = parseInt(singleMatch[1], 10);
        if (mins > 0 && mins <= 240) {
            return { durationMinutes: mins, durationText: null };
        }
    }
    return { durationMinutes: null, durationText: null };
}

// 2. Extractor Dinámico de PortAventura World (PortAventura Park y Ferrari Land via API Club)
async function fetchPortAventuraResortShows({
    catalogUrl,
    parkDisplayName,
    defaultLocation,
    idPrefix,
    sourceName,
    excludeLocationSubstrings = []
}) {
    console.log(`--- Extrayendo shows y horarios desglosados de ${parkDisplayName} (API Club) ---`);
    try {
        const resCat = await fetch(catalogUrl, { headers: { 'User-Agent': USER_AGENT } });
        if (!resCat.ok) throw new Error(`HTTP ${resCat.status}`);
        const htmlCat = await resCat.text();

        const showCards = [];
        const seenUrls = new Set();
        const nextDataMatchCat = htmlCat.match(/<script id="__NEXT_DATA__" type="application\/json">([\s\S]*?)<\/script>/);

        if (nextDataMatchCat) {
            try {
                const dataCat = JSON.parse(nextDataMatchCat[1]);
                const comps = dataCat.props?.pageProps?.page?.components || [];
                comps.forEach(c => {
                    if (Array.isArray(c.cards)) {
                        c.cards.forEach(card => {
                            const detailPath = card.buttonPrimary?.action?.url || card.buttonSecondary?.action?.url;
                            if (card.name && detailPath) {
                                const locationItem = (card.items || []).find(i => i.icon === 'location');
                                const locationName = locationItem ? locationItem.text : defaultLocation;
                                const locLower = locationName.toLowerCase();
                                if (excludeLocationSubstrings.some(excl => locLower.includes(excl))) {
                                    return;
                                }
                                const fullUrl = detailPath.startsWith('http')
                                    ? detailPath
                                    : `https://www.portaventuraworld.com${detailPath}`;
                                if (seenUrls.has(fullUrl)) return;
                                seenUrls.add(fullUrl);
                                showCards.push({
                                    name: card.name,
                                    url: fullUrl,
                                    locationName
                                });
                            }
                        });
                    }
                });
            } catch (e) {
                console.log(`Error parseando catálogo de ${parkDisplayName}:`, e.message);
            }
        }

        const shows = [];

        // Calcular dinámicamente mes actual y próximo mes
        const now = new Date();
        const curMonth = String(now.getMonth() + 1).padStart(2, '0');
        const curYear = now.getFullYear();
        const nextMonthDate = new Date(now.getFullYear(), now.getMonth() + 1, 1);
        const nextMonth = String(nextMonthDate.getMonth() + 1).padStart(2, '0');
        const nextYear = nextMonthDate.getFullYear();

        const monthsToFetch = [`${curMonth}/${curYear}`, `${nextMonth}/${nextYear}`];

        for (const [idx, show] of showCards.entries()) {
            try {
                let activityId = null;
                let durationMinutes = null;
                let durationText = null;
                const resShow = await fetch(show.url, { headers: { 'User-Agent': USER_AGENT } });
                if (resShow.ok) {
                    const htmlShow = await resShow.text();
                    const showMatch = htmlShow.match(/<script id="__NEXT_DATA__" type="application\/json">([\s\S]*?)<\/script>/);
                    if (showMatch) {
                        const showData = JSON.parse(showMatch[1]);
                        const showComps = showData.props?.pageProps?.page?.components || [];
                        const globalInfo = showComps.find(c => c.type === 'OutputGlobalInformation');
                        activityId = globalInfo?.activityId;

                        const featureBoxes = showComps.filter(c => c.type === 'OutputFeatureBox');
                        for (const box of featureBoxes) {
                            const clockFeature = (box.features || []).find(f => f.icon === 'clock' && f.text);
                            if (clockFeature) {
                                const parsed = parsePortAventuraDuration(clockFeature.text);
                                if (parsed.durationText || parsed.durationMinutes != null) {
                                    durationMinutes = parsed.durationMinutes;
                                    durationText = parsed.durationText;
                                    break;
                                }
                            }
                        }
                    }
                }

                const datesMap = {};
                let primaryShowtimes = [];

                if (activityId) {
                    for (const mStr of monthsToFetch) {
                        const apiUrl = `https://www.portaventuraworld.com/api/club/calendar/${activityId}/${mStr}`;
                        try {
                            const resApi = await fetch(apiUrl, { headers: { 'User-Agent': USER_AGENT } });
                            if (resApi.ok) {
                                const calendarArr = await resApi.json();
                                (calendarArr || []).forEach(dayEntry => {
                                    if (dayEntry.date && Array.isArray(dayEntry.sessions) && dayEntry.sessions.length > 0) {
                                        const parsedSessions = [];
                                        dayEntry.sessions.forEach(sessStr => {
                                            if (sessStr.includes(' ')) {
                                                const subRanges = sessStr.split(' ');
                                                subRanges.forEach(sr => {
                                                    if (sr.includes('-')) {
                                                        const parts = sr.split('-');
                                                        if (parts.length === 2) {
                                                            const formatted = `${parts[0].trim()} - ${parts[1].trim()}`;
                                                            if (!parsedSessions.includes(formatted)) {
                                                                parsedSessions.push(formatted);
                                                            }
                                                        }
                                                    } else {
                                                        const clean = sr.trim();
                                                        if (clean && !parsedSessions.includes(clean)) {
                                                            parsedSessions.push(clean);
                                                        }
                                                    }
                                                });
                                            } else {
                                                sessStr.split('-').forEach(p => {
                                                    const cleanP = p.trim();
                                                    if (cleanP && !parsedSessions.includes(cleanP)) {
                                                        parsedSessions.push(cleanP);
                                                    }
                                                });
                                            }
                                        });
                                        datesMap[dayEntry.date] = parsedSessions;
                                        if (primaryShowtimes.length === 0) {
                                            primaryShowtimes = [...parsedSessions];
                                        }
                                    }
                                });
                            }
                        } catch (_) {}
                    }
                }

                const showEntry = {
                    id: `${idPrefix}_${idx}_${show.name.replace(/[^a-zA-Z0-9]/g, '')}`,
                    name: show.name,
                    locationName: show.locationName,
                    status: 'OPERATING',
                    dates: datesMap,
                    showtimes: primaryShowtimes,
                    source: sourceName
                };
                if (durationMinutes != null) {
                    showEntry.durationMinutes = durationMinutes;
                }
                if (durationText != null) {
                    showEntry.durationText = durationText;
                }
                shows.push(showEntry);
            } catch (err) {
                console.error(`Error procesando show ${show.name}:`, err.message);
            }
        }

        console.log(`${parkDisplayName}: ${shows.length} shows procesados con API Club.`);
        return shows;
    } catch (err) {
        console.error(`Error ${parkDisplayName}:`, err.message);
        return [];
    }
}

async function fetchPortAventuraShows() {
    return fetchPortAventuraResortShows({
        catalogUrl: 'https://www.portaventuraworld.com/espectaculos',
        parkDisplayName: 'PortAventura Park',
        defaultLocation: 'PortAventura Park',
        idPrefix: 'pa_show',
        sourceName: 'Web Oficial PortAventura',
        excludeLocationSubstrings: ['caribe aquatic']
    });
}

async function fetchFerrariLandShows() {
    return fetchPortAventuraResortShows({
        catalogUrl: 'https://www.portaventuraworld.com/ferrari-land/espectaculos',
        parkDisplayName: 'Ferrari Land',
        defaultLocation: 'Ferrari Land',
        idPrefix: 'fl_show',
        sourceName: 'Web Oficial Ferrari Land'
    });
}

// Extractor genérico multi-semana para parques de Parques Reunidos (searchservlet.json + Stay App)
async function fetchParquesReunidosShows({
    displayName,
    idPrefix,
    defaultLocation,
    webSourceName,
    appSourceName,
    stayEstablishmentId,
    acceptLanguage,
    referer,
    buildUrl
}) {
    const targetDates = getUpcomingOperatingDates(30);
    console.log(`--- Extrayendo shows de ${displayName} para ${targetDates.length} fechas futuras ---`);

    const showsMap = new Map();

    for (const dateStr of targetDates) {
        const formattedDate = formatDateForOpenDays(dateStr);
        const url = buildUrl(formattedDate);
        try {
            const res = await fetch(url, {
                headers: {
                    'User-Agent': USER_AGENT,
                    'Accept': 'application/json, text/javascript, */*; q=0.01',
                    'Accept-Language': acceptLanguage,
                    'X-Requested-With': 'XMLHttpRequest',
                    'Referer': referer
                }
            });
            if (res.ok) {
                const data = await res.json();
                const docs = data.docs || data.documents || [];

                docs.forEach((doc) => {
                    const name = (doc.eventName_s || doc.descriptionTitle_s || doc.title || doc.name || '').trim();
                    if (name) {
                        const { times: parsedTimes, durationMinutes } = parseShowtimesFromDoc(doc, dateStr);
                        const showId = doc.id || `${idPrefix}_${name.toLowerCase().replace(/[^a-z0-9]/g, '_')}`;
                        let location = (doc.theme_areas_ss && doc.theme_areas_ss[0]) || doc.locationIndications_s || doc.areaName_s || defaultLocation;
                        if (location) {
                            location = location.replace(/Cartonn/gi, 'Cartoon').trim();
                        }

                        if (!showsMap.has(showId)) {
                            showsMap.set(showId, {
                                id: showId,
                                name: name,
                                locationName: location,
                                status: 'OPERATING',
                                dates: {},
                                showtimes: [],
                                durationMinutes: null,
                                source: webSourceName
                            });
                        }

                        const showObj = showsMap.get(showId);
                        if (parsedTimes.length > 0) {
                            showObj.dates[dateStr] = [...parsedTimes];
                            if (showObj.showtimes.length === 0) {
                                showObj.showtimes = [...parsedTimes];
                            }
                        }
                        if (durationMinutes != null && showObj.durationMinutes == null) {
                            showObj.durationMinutes = durationMinutes;
                        }
                    }
                });
            }
        } catch (e) {
            console.error(`Error ${displayName} en fecha ${dateStr}:`, e.message);
        }
    }

    const webShows = Array.from(showsMap.values()).map(s => {
        const hasRange = Object.values(s.dates).some(arr => arr.some(t => String(t).includes('-')));
        if (hasRange) {
            delete s.durationMinutes;
        } else if (s.durationMinutes == null) {
            delete s.durationMinutes;
        }
        return s;
    });
    const appShows = await fetchStayAppShows(stayEstablishmentId, appSourceName);
    const shows = mergeShowsList(webShows, appShows);

    console.log(`${displayName}: ${shows.length} shows acumulados para las próximas semanas.`);
    return shows;
}

// 3. Parque Warner Madrid (searchservlet.json + Stay App)
async function fetchWarnerShows() {
    return fetchParquesReunidosShows({
        displayName: 'Parque Warner Madrid',
        idPrefix: 'pw',
        defaultLocation: 'Parque Warner Madrid',
        webSourceName: 'Web Oficial Parque Warner',
        appSourceName: 'App Oficial Parque Warner',
        stayEstablishmentId: '32581',
        acceptLanguage: 'es-ES,es;q=0.9',
        referer: 'https://www.parquewarner.com/horarios-y-precios/horarios',
        buildUrl: (d) => `https://www.parquewarner.com/content/warner/es/horarios-y-precios/horarios.searchservlet.json?type_primary=parques-reunidos%3Aevents&type_secondary=&fqs%5B%5D=openDays_ss%3A${d}&type=calendarexcel&lang=es`
    });
}

// 4. Parque de Atracciones de Madrid (searchservlet.json + Stay App)
async function fetchPAMShows() {
    return fetchParquesReunidosShows({
        displayName: 'Parque Atracciones Madrid',
        idPrefix: 'pam',
        defaultLocation: 'Parque de Atracciones de Madrid',
        webSourceName: 'Web Oficial PAM',
        appSourceName: 'App Oficial PAM',
        stayEstablishmentId: '32580',
        acceptLanguage: 'es-ES,es;q=0.9',
        referer: 'https://www.parquedeatracciones.es/horarios-y-precios/horarios',
        buildUrl: (d) => `https://www.parquedeatracciones.es/content/pam/es/horarios-y-precios/horarios.searchservlet.json?type_primary=parques-reunidos%3Aevents&type_secondary=&fqs%5B%5D=openDays_ss%3A${d}&type=calendarexcel&lang=es`
    });
}

// 5. Movie Park Germany (searchservlet.json + Stay App)
async function fetchMovieParkShows() {
    return fetchParquesReunidosShows({
        displayName: 'Movie Park Germany',
        idPrefix: 'mpg',
        defaultLocation: 'Movie Park Germany',
        webSourceName: 'Web Oficial Movie Park Germany',
        appSourceName: 'App Oficial Movie Park Germany',
        stayEstablishmentId: 'movie_park_ger',
        acceptLanguage: 'de-DE,de;q=0.9',
        referer: 'https://www.movieparkgermany.de/oeffnungszeiten',
        buildUrl: (d) => `https://www.movieparkgermany.de/content/mpg/de/oeffnungszeiten.searchservlet.json?type_primary=parques-reunidos%3Aevents&type_secondary=&fqs%5B%5D=openDays_ss%3A${d}&type=calendarexcel&lang=de`
    });
}

// 6. Mirabilandia (searchservlet.json + Stay App)
async function fetchMirabilandiaShows() {
    return fetchParquesReunidosShows({
        displayName: 'Mirabilandia',
        idPrefix: 'mir',
        defaultLocation: 'Mirabilandia',
        webSourceName: 'Web Oficial Mirabilandia',
        appSourceName: 'App Oficial Mirabilandia',
        stayEstablishmentId: 'mirabilandia',
        acceptLanguage: 'it-IT,it;q=0.9',
        referer: 'https://www.mirabilandia.it/orari-e-prezzi/orari',
        buildUrl: (d) => `https://www.mirabilandia.it/content/mir/it/orari-e-prezzi/orari.searchservlet.json?type_primary=parques-reunidos%3Aevents&type_secondary=&fqs%5B%5D=openDays_ss%3A${d}&type=calendarexcel&lang=it`
    });
}

// 7. Bobbejaanland (searchservlet.json + Stay App)
async function fetchBobbejaanlandShows() {
    return fetchParquesReunidosShows({
        displayName: 'Bobbejaanland',
        idPrefix: 'bjl',
        defaultLocation: 'Bobbejaanland',
        webSourceName: 'Web Oficial Bobbejaanland',
        appSourceName: 'App Oficial Bobbejaanland',
        stayEstablishmentId: 'bobbejaanland',
        acceptLanguage: 'nl-NL,nl;q=0.9',
        referer: 'https://www.bobbejaanland.be/openingsuren-en-prijzen/openingsuren',
        buildUrl: (d) => `https://www.bobbejaanland.be/content/bjl/nl/openingsuren-en-prijzen/openingsuren.searchservlet.json?type_primary=parques-reunidos%3Aevents&type_secondary=&fqs%5B%5D=openDays_ss%3A${d}&type=calendarexcel&lang=nl`
    });
}

// 8. Proceso Principal
async function updateAllParkShows() {
    console.log('=== Iniciando actualización multi-semana de espectáculos desde webs oficiales ===');

    const parkTasks = [
        { parkId: 'warner', fn: fetchWarnerShows },
        { parkId: 'portaventura', fn: fetchPortAventuraShows },
        { parkId: 'ferrariland', fn: fetchFerrariLandShows },
        { parkId: 'pam', fn: fetchPAMShows },
        { parkId: 'movie_park_ger', fn: fetchMovieParkShows },
        { parkId: 'mirabilandia', fn: fetchMirabilandiaShows },
        { parkId: 'bobbejaanland', fn: fetchBobbejaanlandShows }
    ];

    for (const task of parkTasks) {
        const showsList = await task.fn();
        if (showsList.length > 0 && db) {
            try {
                const docData = {
                    shows: showsList,
                    raw_json: JSON.stringify(showsList, null, 2),
                    lastUpdated: admin.firestore.FieldValue.serverTimestamp()
                };
                await db.collection('park_shows').doc(task.parkId).set(docData);
                console.log(`✅ Documento 'park_shows/${task.parkId}' actualizado en Firestore (${showsList.length} shows).`);
            } catch (err) {
                console.error(`❌ Error al guardar en Firestore (${task.parkId}):`, err.message);
            }
        }
    }

    console.log('=== Proceso de actualización de shows finalizado ===');
    if (require.main === module) {
        process.exit(0);
    }
}

if (require.main === module) {
    updateAllParkShows();
}

module.exports = { updateAllParkShows };
