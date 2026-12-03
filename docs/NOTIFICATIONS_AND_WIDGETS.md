# Notifications and widgets

## Shift reminders

- `GrafikApp` registers one unique WorkManager periodic worker named `shift_reminder_periodic`.
- The worker interval is 15 minutes. `ExistingPeriodicWorkPolicy.UPDATE` keeps a single periodic job while allowing its request to be updated.
- Each run checks today and tomorrow for the user's selected brigade.
- A reminder is eligible from the configured lead time before shift start through the next 30 minutes.
- The worker stores a deduplication key containing date, brigade, lead time and shift-start hour after attempting to post a reminder.
- Posting requires both the Android 13+ runtime permission (where applicable) and app-level notifications to be enabled.
- The notification settings screen refreshes permission state when the activity resumes. If app-level notifications are blocked, it opens the app's notification settings.
- Sound and vibration preferences select the notification channel.

WorkManager periodic execution is not an exact alarm. Android may defer a run due to Doze, battery optimization or system scheduling. The 15-minute interval and 30-minute eligibility window do not guarantee delivery at an exact minute; device-level behavior must be verified on a real phone.

## Widget refresh

The app has Day, Week, Month, Shift and Handoff Glance widgets.

Widgets refresh when:
- A displayed personal schedule value changes, including custom shifts, vacations and overtime.
- The selected brigade, personal widget brigade or app language changes.
- The factory schedule is refreshed successfully or a valid cached schedule is applied.
- A backup is restored.
- The periodic reminder worker runs. It refreshes widgets even when reminders are disabled.

Repository updates that affect no widget content intentionally skip widget refreshes. These include notes, vacation quota/pre-used values, notification preferences, country/holiday selection, custom shift colors and cell skin. Cell opacity refreshes widgets because the Month widget uses it.

## Color contrast

Shift-colored labels use the shared luminance-based foreground color helper. In-app shift cells, dashboard cards, handoff flows and widget shift cells use dark text on bright backgrounds and light text on dark backgrounds.
