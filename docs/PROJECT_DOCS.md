# PROJECT_DOCS.md

## 1. Product and repository

- Product: **PlanZmian**, native Android app for a factory shift schedule.
- Android repository: https://github.com/servitantgit/PlanZmian-Android
- Main branch: `main`
- Web reference repository: https://github.com/servitantgit/PlanZmian
- Web app and schedule API: https://planzmian.pages.dev/
- Sole author/maintainer: repository owner.
- Android namespace and application ID: `com.grafik` (compatibility-critical; do not rename).
- UI stack: Kotlin, Jetpack Compose, Material 3.
- Minimum SDK: 26. Languages: Ukrainian, English, Polish.

## 2. Current implementation map

Source root: `app/src/main/java/com/grafik/`

| Area | Main files | Responsibility |
|---|---|---|
| Entry point | `MainActivity.kt` | Android activity and Compose app entry |
| Domain | `domain/Models.kt`, `ScheduleEngine.kt`, `HandoffLogic.kt`, `Holidays.kt`, `domain/schedule/ShiftResolver.kt`, `domain/vacation/VacationCalculator.kt`, `domain/overtime/OvertimeCalculator.kt`, `domain/export/IcsExporter.kt` | Small `ScheduleEngine` facade over pure shift, vacation and overtime rules; see [SCHEDULE_LOGIC.md](SCHEDULE_LOGIC.md) |
| Factory schedule data | `data/Schedule2026.kt`, `FactoryScheduleCatalog.kt`, `RemoteScheduleRepository.kt` | Bundled fallback, validated year catalog, remote API/cache |
| Personal data | `data/PersonalRepository.kt`, `data/PersonalDataJson.kt` | Preferences DataStore and personal JSON validation |
| View state | `ui/GrafikViewModel.kt`, `ui/UiState.kt` | State, orchestration, schedule refresh and sync events |
| Screens/components | `ui/screens/`, `ui/components/`, `ui/ComposeMod.kt`, `ui/share/ShareLinkBuilder.kt` | Compose screens, contextual web links and reusable UI |
| Localization | `util/I18n.kt` | Ukrainian, English, Polish strings |
| Google Drive | `sync/GoogleDriveService.kt` | User-triggered app-data backup/restore |
| Notifications | `notify/ShiftNotifier.kt`, `notify/ShiftReminderLogic.kt` | Periodic shift reminders, permission checks and deduplication |
| Widgets | `widget/` | Day/week/month/shift/handoff widgets and refresh helpers; see [NOTIFICATIONS_AND_WIDGETS.md](NOTIFICATIONS_AND_WIDGETS.md) |
| App updates | `update/UpdateChecker.kt` | Stable GitHub Release lookup and update flow |

Tests are under `app/src/test/java/com/grafik/`. CI is defined in `.github/workflows/ci.yml`; release automation is in `.github/workflows/release.yml`.

## 3. Factory schedule data flow

1. The app applies the last valid cached remote schedule during startup.
2. It refreshes from `https://planzmian.pages.dev/api/schedule`.
3. Remote payloads are validated before application and cached locally. ETag/304 support avoids unnecessary downloads.
4. The bundled 2026 schedule is the offline fallback.
5. The catalog is year-aware. Do not make 2026 or 2027 a permanent current-year assumption.
6. If a requested year/date has no validated schedule, the domain returns `ShiftType.UNKNOWN`, not a free day.
7. Compose state and widgets are refreshed when a valid schedule is applied.

API contract, validation and fallback details: [FACTORY_SCHEDULE_API.md](FACTORY_SCHEDULE_API.md).

## 4. Personal data and backup boundaries

- Personal profile data is stored locally in Preferences DataStore through `PersonalRepository`.
- Profile fields include user-entered schedule information such as vacations, notes, overtime (before/after/weekend hours), custom shifts, vacation limits and pre-tracking vacation use per brigade, notification preferences, colors and country.
- Selected brigade/language preferences are separate DataStore preferences.
- The factory schedule API must not receive personal data.
- Google Drive backup/restore is handled by `GoogleDriveService` and initiated through the ViewModel.
- Validate local data before backup and validate remote JSON before restore.
- A missing profile can represent first launch; malformed, structurally invalid, or unrecognized non-empty JSON is an error. Never silently replace it with an empty profile.
- Android backup rules must include the DataStore directory. System backup execution itself is controlled by Android and cannot be inferred from a successful build.

Detailed storage and backup scope: [PERSONAL_DATA_AND_BACKUP.md](PERSONAL_DATA_AND_BACKUP.md).

## 5. User-facing capabilities currently represented in source

- Dashboard with today's shift and schedule information.
- Month and year/table schedule views.
- Vacation tracking with per-brigade limits, pre-tracking usage, and working-day counting based on effective personal shifts.
- Overtime breakdown into +50%, +100% and +200% based on actual time, holidays, weekend-hours entries, and extra shifts.
- Personal notes with auto-save.
- Shift notifications. Posting checks both the Android 13+ runtime permission and the app-level notification switch on all supported Android versions. The settings screen refreshes this status when returning to the app.
- Home-screen widgets (day, week, month, shift, handoff) display the selected brigade’s effective schedule, including personal shift overrides, vacations and overtime.
- Google Drive profile backup/restore.
- Remote factory schedule refresh and offline fallback.
- In-app stable GitHub Release update check.
- Contextual Share Center with links matching the web URL parameters and locally generated QR for the web app.
- ICS calendar export for the selected brigade and year.

This is a source-based inventory, not a promise that every device-specific path has been manually verified.

## 6. Build, tests and release

Local commands:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Release automation and signing requirements: [RELEASING.md](RELEASING.md).

- Keep the package ID `com.grafik` and release signing key stable.
- A push to `main` whose commit message contains `[publish-release]` triggers the signed release workflow.
- The release tag is the exact Gradle `versionName`; an existing release receives a replacement APK asset, otherwise a new release is created.
- Ordinary commits do not publish releases.
- Do not publish a release without explicit user approval.
- A green test/CI result is not the same as a device-level backup/restore test.

## 7. Current project status

Last documentation update: 2026-12-22.

Merged work on `main`:
- App branding changed to PlanZmian while retaining `com.grafik`.
- In-app update checker added.
- Remote factory schedule API integration, validated cache and offline fallback merged in PR #1.
- Missing-year behavior merged in PR #2. Unknown schedule dates are not treated as days off.
- Year-dependent initial UI state and unknown result for days-until-free merged in PR #3.

Completed since the previous documentation update:
- PR #4 merged as `96567ad`; personal data integrity and backup protection are on `main`, and merge CI passed.
- Direct-main development workflow and the no-legacy-migration constraint are documented in `AGENT.md`.

Completed in the current implementation:
- Shift, vacation and overtime logic now lives in pure domain modules with `ScheduleEngine` as the facade.
- Overtime stores before/after/weekend durations; +50/+100/+200 rates are calculated from time ranges, holidays and overtime position. Factory-free added shifts, Sunday/holiday rules and duration limits are covered.
- Vacation accounting includes per-brigade pre-tracking use and counts calendar days using personal shift overrides.
- Widgets, month/table screens, dashboard and handoff flow use the calculated overtime breakdown.
- Regression tests and debug build passed CI on `main` commit `3bde4cc`. Device-level behavior has not yet been verified manually.
- Detailed rules and module boundaries: [SCHEDULE_LOGIC.md](SCHEDULE_LOGIC.md).

Current status:
- Contextual Share Center and ICS calendar export are implemented. Current-view printing is intentionally omitted from the Android app.
- Notification permission handling, widget refresh triggers and shift-color contrast have been audited and covered by focused regression tests. App-level notification blocking is checked on every supported Android version; settings status refreshes on resume. Displayed personal-data changes refresh widgets through the repository, while remote schedule updates and the periodic worker also refresh them.
- WorkManager reminder execution is periodic and inexact. Android may defer delivery due to system scheduling and battery management; exact-minute delivery and widget behavior still require manual device verification.
- ICS export details: [EXPORT.md](EXPORT.md).
- Notification and widget behavior: [NOTIFICATIONS_AND_WIDGETS.md](NOTIFICATIONS_AND_WIDGETS.md).

No release is implied by these merges.

## 8. Agreed implementation roadmap

Maintain this order and update statuses as work is completed:

1. Factory schedule synchronization (API, validation, cache, ETag, offline fallback, widget refresh) — done.
2. Missing-year handling; unknown schedule is not a free day — done.
3. Remove hardcoded-year assumptions and verify planned-hours calculations — addressed in PR #3; continue to check future-year behavior when relevant.
4. Protect personal data from destructive read errors and validate backups — done; PR #4 merged to `main`, merge CI successful.
5. Align overtime, vacation and shift logic with the web PlanZmian reference — implemented; CI green on `main` commit `c3d9301`, manual device verification pending.
6. Port confirmed web capabilities: contextual sharing/QR and ICS export — implemented; printing intentionally omitted. The web README also mentions search and Ctrl-click brigade comparison, but neither implementation was found in the current web JavaScript source; do not treat those README claims as a specification until verified.
7. Notifications, widget refresh and UI contrast audit — code review and regression tests done; device-level behavior and reminder timing remain to be verified manually.
8. Full regression testing and release, only with user approval.

## 9. Working agreement

Read `AGENT.md` and this document before every task. The owner prefers direct work on `main`; do not create branches or PRs unless requested or technically necessary. Inspect current source and CI; do not rely on stale conversation summaries when repository state can be checked. Make small, cause-driven changes, add regression tests, update these docs and the relevant feature docs, and report only verified results. Keep unimplemented ideas separate from completed work.
