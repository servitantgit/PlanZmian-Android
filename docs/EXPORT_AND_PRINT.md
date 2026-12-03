# Export and printing

## ICS calendar export

The Export Center saves one `.ics` file for the selected brigade and year through Android's system document picker. It does not request broad storage access.

The exported calendar contains:

- Working shifts from the factory schedule plus personal shift overrides.
- Night shifts with an end time on the following day.
- Full-day vacation events for every recorded vacation date in the selected year.
- No shift event on vacation dates, matching the web export behavior.

Times are floating local times, as in the current web export. The file is generated locally by `domain/export/IcsExporter.kt`.

## Printing

The Export Center can print the currently selected view through Android's system print service:

- Dashboard: the current Monday–Sunday week.
- Month/table: the selected month.
- Month/table in year mode: all twelve months.

The printable document is generated locally by `ui/export/SchedulePrintHtml.kt`. A local WebView renders this HTML for Android's `PrintManager`; it does not load the web app or use a remote service.

When Privacy Mode is enabled, personal notes and overtime details are omitted from the printout.