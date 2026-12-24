# Queue Hub

**Queue Hub** is an open-source **Android & Wear OS** application for theme park enthusiasts, providing real-time attraction wait times, interactive park maps, show schedules, crowd calendars, weather forecasts, technical ride specs, and smart wait-time alerts across **46 theme parks** in Europe and North America.

> **Queue Hub** es una aplicación open-source para **Android y Wear OS** que reúne tiempos de espera en tiempo real, mapas interactivos, horarios de espectáculos, calendarios de afluencia, meteorología, fichas técnicas de atracciones y alertas personalizadas para **46 parques temáticos** de Europa y Norteamérica.

---

## Features / Funcionalidades

- **Live Wait Times & Alerts**: Real-time standby and virtual queue status with customizable push/local wait-time alerts.
- **Attraction Detail Sheets**: Technical specifications, hero photography, intraday wait-time curves, downtime tracking, and daily best-time recommendations.
- **Crowd & Weather Forecasts**: Multi-month park crowd calendars, holiday indicators, and hyperlocal park weather (`:weather` module).
- **Interactive Maps & Routing**: Offline-ready park GeoJSON maps with walking routes and elevation profiles.
- **Show Schedules**: Official daily showtimes for supported parks.
- **Wear OS Companion (`:wear`)**: Glanceable wait times and park status directly from your watch.

---

## Project Structure

- `:app` — Main Android application (Jetpack Compose, Material 3, Coroutines, Firebase Firestore & Messaging).
- `:wear` — Wear OS companion application.
- `:weather` — Weather forecast UI and data module.
- `:core` — Shared utilities and models.
- `scripts/` & `.github/workflows/` — Automated Node.js data synchronization pipelines backed by GitHub Actions and Cloud Firestore.

> **Note on Configuration**: Building the project locally requires private credentials (such as a Firebase project configuration and third-party API keys configured via `.env` / GitHub Secrets) that are intentionally excluded from this repository.

---

## Data Sources & Attribution

Queue Hub aggregates and attributes data from the following services and open-knowledge communities:

- **Wait-time predictions, attraction statistics & crowd forecasts**: [Park.fan](https://park.fan)
- **Live wait times & park entity data**: [ThemeParks.wiki](https://themeparks.wiki)
- **Roller coaster & ride technical specifications**: [Coasterpedia](https://coasterpedia.net) (licensed under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/))
- **Attraction metadata & photography**: [Wikidata](https://www.wikidata.org) (CC0) & [Wikimedia Commons](https://commons.wikimedia.org) (individual Creative Commons licenses attributed per photo inside the app)
- **Weather forecasts**: [Open-Meteo](https://open-meteo.com)

---

## Contact

- Email: `queuehub.inc@gmail.com`

---

## License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for details.
Any derivative work or redistributed build must remain open-source under the same GPL-3.0 license.
