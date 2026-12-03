# ICS calendar export

The app saves one `.ics` file for the selected brigade and year through Android's system document picker. It does not request broad storage access.

The exported calendar contains:

- Working shifts from the factory schedule plus personal shift overrides.
- Night shifts with an end time on the following day.
- Full-day vacation events for every recorded vacation date in the selected year.
- No shift event on vacation dates, matching the web export behavior.

Times are floating local times, as in the current web export. The file is generated locally by `domain/export/IcsExporter.kt`.
