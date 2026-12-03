# Factory schedule data

Android reads the public factory schedule from:

`https://planzmian.pages.dev/api/schedule`

The API response is validated before any remote year is applied. Supported fields are the `gillette` schedule ID, a `years` object, per-year revision, monthly shift arrays for brigades A-D, and monthly planned hours.

## Source priority

- The bundled `Schedule2026` remains the offline fallback.
- Valid remote years are stored in the app's private SharedPreferences cache and applied over the bundled data.
- The API ETag is sent with `If-None-Match`; a 304 response leaves the current catalog untouched.
- Network, HTTP, or parsing failures leave the last cached/bundled schedule in place.
- Personal data remains local / Google Drive data and is not sent to the schedule API.

## Validation

A remote year is applied only when it has all 12 months, all four brigades, exactly the calendar number of days in each month, shift codes limited to empty / R / P / N, and integer planned hours from 0 to 744. The API's planned hours are used as supplied; Android does not recalculate them from shift counts.

The catalog is year-aware. Shift lookup and planned-hours calculations use the selected year instead of assuming 2026.

## Refresh lifecycle

The ViewModel applies the last valid cached payload during initialization, then performs a network refresh on the IO dispatcher. A successful refresh emits a schedule-version update so Compose recalculates the visible state. Widgets are refreshed after a valid cached or newly downloaded schedule is applied.

## Missing-year behavior

A missing year is not treated as a day off. The domain model returns `ShiftType.UNKNOWN` when no validated schedule exists for the requested year/date. The UI renders `?` and the localized `noSchedule` message; it does not display a free-day label. Dashboard schedule-dependent summaries and handoff flow are suppressed while the current year's factory schedule is unavailable. Month and year views show an explicit warning, and schedule-dependent vacation/planned-hours summaries are not presented as valid values.

Personal custom shifts and vacation entries remain available without a factory schedule. A custom shift still takes precedence over the missing factory value. Notifications do not fire for unknown shifts because they have no start time.


## Year-dependent calculations

The initial UI state uses the device's current year and month rather than a fixed calendar year. The dashboard's days-until-free calculation returns an unknown result when it reaches a date whose effective shift cannot be determined; the UI displays a dash instead of treating missing schedule data as a free day.
