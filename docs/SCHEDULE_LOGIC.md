# Schedule, vacation and overtime rules

This document records the Android domain behavior ported from the PlanZmian web application. The calculation code is pure Kotlin and does not depend on Compose or `GrafikViewModel`.

## Module boundaries

- `domain/schedule/ShiftResolver.kt` — resolves factory shifts, personal overrides and the vacation overlay.
- `domain/vacation/VacationCalculator.kt` — calculates working-day usage, prior usage and remaining quota.
- `domain/overtime/OvertimeCalculator.kt` — calculates time ranges, rate categories and total hours.
- `domain/ScheduleEngine.kt` — facade used by the UI, widgets and other domain code.
- `domain/Holidays.kt` — holiday lookup for the country selected in personal settings.

## Shift resolution

1. A missing personal override means use the factory shift.
2. An empty-string override means an explicit day off.
3. A valid `R`, `P` or `N` override replaces the factory shift.
4. Vacation is an overlay for display and day-cycle calculations. It does not erase the underlying scheduled shift.
5. Unknown factory data remains `UNKNOWN`, not a free day. A valid personal override can still define a shift when factory data is unavailable.
6. Handoff brigade matching uses the scheduled shift underneath vacation, because vacation does not change the factory rotation.

## Vacation quota

- The default limit is 26 days per brigade.
- Limits and days used before tracking began are stored separately per brigade.
- Total used days = calendar vacation days on effective working shifts + pre-tracking days.
- Vacation on a free or unknown shift does not consume a working-day quota day.
- Personal shift overrides are included when deciding whether a vacation date is a working day.
- Remaining days are `max(0, limit - totalUsed)`.
- Pre-tracking usage is not tied to one calendar year, matching the web preference model.

## Overtime model and rates

An overtime record stores only durations:

- `beforeHours` — work before a scheduled shift.
- `afterHours` — work after a scheduled shift.
- `weekendHours` — hours worked on a factory-free day without adding a full shift.

Rates are derived and never manually selected or stored:

- Public holiday work: +200%, with precedence over all other rates.
- A `weekendHours` entry: +100% on a non-holiday day, +200% on a holiday.
- Before/after overtime: +100% during 22:00–06:00, +50% during 06:00–22:00. Classification is minute-accurate.
- Saturday and Sunday remain ordinary days for before/after overtime in the four-brigade rotation. The Sunday premium is not applied to these normal shift extensions.
- A personal shift added on a factory-free Sunday automatically adds 8 hours at +100%; on a public holiday it adds 8 hours at +200%.
- An added shift on Saturday or an ordinary weekday off does not create automatic 8-hour overtime.
- The automatic 8-hour rule does not apply on vacation or when a weekend-hours entry is present.
- Changing a personal shift clears an incompatible weekend-hours entry; before/after overtime on an added shift remains supported.

Input constraints follow the web duration contract:

- Before/after: greater than 0 and at most 5 hours.
- Factory-free day hours: 0.5–24 hours.
- Durations are stored as decimal hours and categorized to the nearest minute.

Android uses the holiday calendar selected in personal settings (Poland or Ukraine). The web calculator currently uses its Polish holiday calendar.

## Regression tests

The rules are covered by:

- `OvertimeCalculatorTest` — rate categories, midnight ranges, weekend/holiday precedence, extra shifts, and duration limits.
- `VacationCalculatorTest` — working-day counting, prior usage, quota limits and free-day behavior.
- `ShiftResolverTest` — factory fallback, explicit free days, personal overrides and unknown shifts.
- `FactoryScheduleCatalogTest` — vacation quota behavior when personal shifts override factory shifts.
- `PersonalDataJsonTest` — the new persisted overtime and vacation fields and their validation.
