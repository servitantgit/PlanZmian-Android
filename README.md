# PlanZmian — Android (Kotlin)

Native Android app for a 4-brigade / 3-shift factory schedule.

**Application ID:** `com.grafik` (kept stable for update compatibility)  
**UI:** Jetpack Compose + Material 3  
**Min SDK:** 26  
**Languages:** Ukrainian / English / Polish

## Features

- Dashboard with today's shift and schedule information
- Monthly shift calendar
- Vacation tracking with working-day limits
- Overtime calculations with automatic +50% / +100% / +200% breakdown
- Share Center with contextual links and locally generated QR codes
- ICS calendar export for the selected brigade and year
- Print the current schedule view through Android's system print service
- Notes with auto-save
- Shift notifications and home-screen widgets
- Google Drive synchronization with validation before backup restore and protection against overwriting corrupted personal data
- Remote factory schedule updates from the PlanZmian web API, with validated offline cache and bundled 2026 fallback

## Open in Android Studio

1. **File → Open** this folder.
2. Complete Gradle Sync.
3. Run the app on a device or emulator.

## Build

Debug APK:

```bash
./gradlew :app:assembleDebug
```

Unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

## Releases

Release builds are created by GitHub Actions when a tag matching `v*` is pushed. The workflow runs unit tests, signs the APK, and attaches it to a GitHub Release.

See [docs/RELEASING.md](docs/RELEASING.md) for one-time signing setup and release instructions. The signing keystore is not stored in this repository.

## Factory schedule data

Factory schedules are loaded from the public PlanZmian API and cached locally. The bundled 2026 schedule remains available offline. See [docs/FACTORY_SCHEDULE_API.md](docs/FACTORY_SCHEDULE_API.md) for the data contract and fallback behavior. See [docs/PERSONAL_DATA_AND_BACKUP.md](docs/PERSONAL_DATA_AND_BACKUP.md) for local storage and backup behavior.

## In-app updates

Open **Settings → App updates** to check the latest stable GitHub Release. If a newer APK is available, the app opens its download in the browser; Android then asks you to confirm installation. Updates are signed with the same private PlanZmian release key.

## Project documentation

Before changing code, read [docs/AGENT.md](docs/AGENT.md) and [docs/PROJECT_DOCS.md](docs/PROJECT_DOCS.md). The first defines the required development workflow and constraints; the second records architecture, data flows, current status, and the agreed roadmap.

## Repository

https://github.com/servitantgit/PlanZmian-Android
