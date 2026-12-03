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

The ViewModel applies the last valid cached payload during initialization, then performs a network refresh on the IO dispatcher. A successful refresh emits a schedule-version update so Compose recalculates the visible state. Widgets are refreshed when personal settings change as before; remote schedule refresh does not yet trigger a widget refresh.
