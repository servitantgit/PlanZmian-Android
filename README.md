# PlanZmian — Android (Kotlin)

Native Android app for a 4-brigade / 3-shift factory schedule (year 2026 data included).

**Package:** `com.grafik`  
**UI:** Jetpack Compose + Material 3  
**Min SDK:** 26

## Features (Phase A)

- Dashboard: today's shift, vacation quota, until day-off
- Month calendar with color-coded cells
- Vacations with **working-day** limit
- Overtime (before/after hours + 50/100/200%)
- Notes with auto-save
- Shift notifications (WorkManager)
- Languages: UK / EN / PL

## Open in Android Studio

1. **File → Open** this folder
2. Gradle Sync
3. Run on device/emulator

## Package layout

```
app/src/main/java/com/grafik/
  data/       Schedule2026, PersonalRepository
  domain/     Models, ScheduleEngine, OvertimeLogic
  notify/     ShiftNotifier + Worker
  ui/         ViewModel, screens, theme
  util/       I18n
  MainActivity.kt
```

## Build

```bash
./gradlew :app:assembleDebug
```

## GitHub

```bash
git init
git add .
git commit -m "Initial commit: PlanZmian Android (Kotlin/Compose)"
git branch -M main
git remote add origin https://github.com/servitantgit/PlanZmian-Android.git
git push -u origin main
```

Factory schedule data originates from the web PWA schedule.
