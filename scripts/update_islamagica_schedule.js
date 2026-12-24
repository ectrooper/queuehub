const admin = require('firebase-admin');

// 1. Configuración de Firebase
if (!process.env.FIREBASE_SERVICE_ACCOUNT) {
    console.error('ERROR: No se ha encontrado la variable FIREBASE_SERVICE_ACCOUNT');
    process.exit(1);
}

const serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT);

if (admin.apps.length === 0) {
    admin.initializeApp({
        credential: admin.credential.cert(serviceAccount)
    });
}

const db = admin.firestore();

async function updateIslaMagicaSchedule() {
    console.log('--- Iniciando scraping de horarios de Isla Mágica ---');

    let currentUrl = 'https://www.islamagica.es/calendar-1';
    const schedule = [];
    const processedDates = new Set();
    const monthsLimit = 6;
    let monthsProcessed = 0;

    try {
        while (currentUrl && monthsProcessed < monthsLimit) {
            console.log(`Procesando mes ${monthsProcessed + 1}: ${currentUrl}`);

            const response = await fetch(currentUrl, {
                headers: {
                    'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'
                }
            });

            if (!response.ok) {
                console.error(`Error al acceder a ${currentUrl}: ${response.status}`);
                break;
            }

            const html = await response.text();

            // Extraer bloques de días
            const dateBlocks = html.match(/<div class="events-articles" id="date(\d{8})"[^>]*>([\s\S]*?)(?=<div class="events-articles"|$)/g);

            if (dateBlocks) {
                for (const block of dateBlocks) {
                    const dateMatch = block.match(/id="date(\d{8})"/);
                    if (!dateMatch) continue;

                    const dateStr = dateMatch[1]; // YYYYMMDD
                    const formattedDate = `${dateStr.substring(0, 4)}-${dateStr.substring(4, 6)}-${dateStr.substring(6, 8)}`;

                    if (processedDates.has(formattedDate)) continue;

                    const imSection = block.match(/<strong>Isla\s+M[áa]gica<\/strong>([\s\S]*?)(?=<strong>|$)/i);

                    if (imSection) {
                        const text = imSection[1];
                        const timeMatch = text.match(/D[íi]a\s+completo[^\d]*(\d{2}:\d{2})\s*[\-–—]\s*(\d{2}:\d{2})h/i);

                        if (timeMatch) {
                            schedule.push({
                                date: formattedDate,
                                type: 'OPERATING',
                                openingTime: `${formattedDate}T${timeMatch[1]}:00+02:00`,
                                closingTime: `${formattedDate}T${timeMatch[2]}:00+02:00`
                            });
                            processedDates.add(formattedDate);
                        } else {
                            const tardeMatch = text.match(/Tarde:[^\d]*(\d{2}:\d{2})\s*[\-–—]\s*(\d{2}:\d{2})h/i)
                                             || text.match(/Tarde:\s*a partir de las\s*(\d{2}:\d{2})h/i);

                            if (tardeMatch) {
                                const start = tardeMatch[1];
                                const anyClosingMatch = text.match(/[\-–—]\s*(\d{2}:\d{2})h/);
                                const end = anyClosingMatch ? anyClosingMatch[1] : "23:00";

                                schedule.push({
                                    date: formattedDate,
                                    type: 'OPERATING',
                                    openingTime: `${formattedDate}T${start}:00+02:00`,
                                    closingTime: `${formattedDate}T${end}:00+02:00`
                                });
                                processedDates.add(formattedDate);
                            }
                        }
                    } else {
                        schedule.push({
                            date: formattedDate,
                            type: 'CLOSED'
                        });
                        processedDates.add(formattedDate);
                    }
                }
            }

            // Buscar enlace al mes siguiente
            const nextMatch = html.match(/<a class="nextmonth" href="([^"]+)"/);
            if (nextMatch) {
                let nextUrl = nextMatch[1].replace(/&amp;/g, '&');
                if (!nextUrl.startsWith('http')) {
                    nextUrl = 'https://www.islamagica.es' + (nextUrl.startsWith('/') ? '' : '/') + nextUrl;
                }
                currentUrl = nextUrl;
                monthsProcessed++;
            } else {
                console.log("No se encontró más enlaces a meses siguientes.");
                currentUrl = null;
            }
        }

        if (schedule.length > 0) {
            schedule.sort((a, b) => a.date.localeCompare(b.date));

            const apiCloneData = {
                id: "isla_magica_internal",
                name: "Isla Mágica",
                entityType: "PARK",
                timezone: "Europe/Madrid",
                schedule: schedule
            };

            // Guardamos el JSON estructurado (indentado con 2 espacios)
            await db.collection('park_schedules').doc('isla_magica').set({
                raw_json: JSON.stringify(apiCloneData, null, 2),
                lastUpdated: admin.firestore.FieldValue.serverTimestamp()
            });

            console.log(`✅ Horarios de Isla Mágica actualizados: ${schedule.length} días procesados en ${monthsProcessed + 1} meses.`);
        } else {
            console.warn('⚠️ No se pudo extraer ningún horario válido.');
        }

    } catch (error) {
        console.error('❌ Error general:', error.message);
    }

    console.log('--- Proceso finalizado ---');
    process.exit(0);
}

updateIslaMagicaSchedule();
