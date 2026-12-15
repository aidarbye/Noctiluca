# Noctiluca

**Dark-Sky & Space-Weather Astrophotography Field Companion** built with Kotlin and Jetpack Compose.

Noctiluca helps amateur astronomers and night-sky photographers monitor live geomagnetic aurora activity, inspect astronomical cloud-cover and visibility windows at dark-sky locations, plan observing expeditions, calculate pinpoint star exposures offline, and log deep-sky targets in zero-signal areas.

## Implemented Features

- **Space Weather Dashboard (`Sky`)**: Live NOAA SWPC planetary Kp-index bar chart, 24-hour geomagnetic peak, storm scale classification, active SWPC alerts, Red Night-Vision Mode toggle, and pinned dark-sky site overview.
- **Dark-Sky Sites Explorer (`Sites` & `Site Detail`)**: Search and Bortle-class filters, favorites, live Open-Meteo hourly cloud cover/visibility/sunset forecasts cached in Room, and community observer sky condition reports.
- **Offline-First Field Logbook (`Field Log` & `Expedition Detail`)**: Relational Room CRUD for expeditions and nested celestial target observations (focal length, ISO, shutter speed, frames, integration time, capture checklist), plus an offline **NPF & 500-Rule Exposure Lab**.
- **Observer Account & Settings (`Profile` & `Auth`)**: Registration, sign-in, session persistence across restarts, remotely fetched and editable observatory profile, Kp alert threshold slider, notification permission management, and WorkManager controls.

## Guest vs. Authenticated User Roles

| Capability | Guest | Authenticated User |
| :--- | :---: | :---: |
| Live NOAA Kp telemetry, alerts & Room cache | Yes | Yes |
| Browse dark-sky sites & live Open-Meteo hourly forecasts | Yes | Yes |
| Local offline expeditions, target logs & NPF Exposure Lab | Yes | Yes |
| Red Night-Vision Mode & Aurora WorkManager alerts | Yes | Yes |
| Remote observatory profile (`GET /api/auth/me`, `PATCH /api/profile`) | — | Yes |
| Publish new community dark-sky sites (`POST /api/sites`) | — | Yes |
| Post live sky condition reports (`POST /api/sites/{id}/reports`) | — | Yes |
| Bidirectional cloud sync for expeditions (`POST/GET/DELETE /api/expeditions`) | — | Yes |

Restricted actions prompt guests to sign in or register and are enforced server-side with `401 Unauthorized`.

## Screenshots

| Sky Dashboard | Dark-Sky Sites | Site Telemetry & Reports | Field Logbook |
| :---: | :---: | :---: | :---: |
| ![Sky Dashboard](docs/screenshots/01_sky_dashboard.png) | ![Dark-Sky Sites](docs/screenshots/02_sites_catalog.png) | ![Site Detail](docs/screenshots/03_site_detail.png) | ![Field Logbook](docs/screenshots/04_field_log.png) |

| Expedition Targets | Offline NPF Exposure Lab | Sign In / Sign Up | Observer Profile & WorkManager |
| :---: | :---: | :---: | :---: |
| ![Expedition Detail](docs/screenshots/05_expedition_detail.png) | ![Exposure Lab](docs/screenshots/06_exposure_lab.png) | ![Auth Screen](docs/screenshots/07_auth.png) | ![Profile Screen](docs/screenshots/08_profile_authenticated.png) |

## Offline, Networking, Notifications & Background Tasks

- **Network Integration**: Retrofit 2 + OkHttp + Kotlinx Serialization + Coroutines connected to three APIs: NOAA SWPC (`noaa-planetary-k-index.json`, `alerts.json`), Open-Meteo (`v1/forecast`), and the custom Noctiluca REST API (`backend/server.py`). Includes staleness checks, pull-to-refresh, retry states, bearer token injection, and HTTP/network error mapping.
- **Room & Offline Support**: Seven Room entities (`kp_readings`, `space_alerts`, `dark_sky_sites`, `hourly_forecasts`, `sky_reports`, `expeditions`, `target_observations`) with foreign-key cascades, `@Relation` joins, reactive `Flow` UI updates, and `MIGRATION_1_2`. Previously loaded telemetry/forecasts remain viewable offline, and expedition CRUD + the NPF Exposure Calculator operate completely offline with queued sync (`LOCAL_ONLY`, `PENDING_UPLOAD`, `SYNCED`, `PENDING_DELETE`).
- **Notifications & WorkManager**: Registers two notification channels (`space_weather_alerts`, `expedition_sync`) with Android 13+ `POST_NOTIFICATIONS` runtime permission handling. `SpaceWeatherSyncWorker` runs periodically every 3 hours (network + battery-not-low constraints, exponential retry) and on demand, caching NOAA data and notifying when Kp crosses the user's threshold. `ExpeditionSyncWorker` synchronizes queued offline expeditions in the background when signed in and connected.

## Architecture & Technologies

- **Pattern**: MVVM + Repository Pattern with strict separation across `domain` (pure models & exposure math), `data/remote` (Retrofit APIs & DTOs), `data/local` (Room entities, DAOs, migrations, DataStore preferences), `data/repository`, `worker`, `notification`, and `ui` (Compose screens & `ViewModel` + `StateFlow` collected via `collectAsStateWithLifecycle`).
- **Stack**: Kotlin, Jetpack Compose (Material 3, Navigation Compose, custom Canvas charts), Coroutines & Flow, Room + KSP, DataStore Preferences, WorkManager, Retrofit 2, OkHttp, Kotlinx Serialization, Python 3 + SQLite REST backend.

## Installation & Configuration

### 1. Start the Backend API

Requires Python 3 (standard library only, no extra packages needed):

```bash
cd backend
python3 server.py
```

The API listens on `http://0.0.0.0:8080` and automatically initializes `backend/noctiluca.db`. Create your own account directly in the app's **Sign Up** screen.

### 2. Run the Android Application

1. Open the root `Noctiluca` folder in Android Studio (JDK 17+, Android SDK 35).
2. By default, the Android app connects to `http://10.0.2.2:8080/` (Android Emulator localhost). To target another host, add the following line to `local.properties`:
   ```properties
   backend.base.url=http://<YOUR_LAN_IP>:8080/
   ```
3. Sync Gradle and run the `app` configuration on an emulator or device, or build via CLI:
   ```bash
   ./gradlew assembleDebug
   ```
