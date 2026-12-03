# Personal data and backups

## Local storage

The app stores personal calendar data in the Preferences DataStore file
`files/datastore/grafik_prefs.preferences_pb`. This includes vacations, notes,
overtime (before/after/weekend hours), custom shifts, vacation limits and pre-tracking vacation use per brigade, notification settings, privacy mode,
colors, and country selection. The same DataStore also stores the selected
brigade and language.

## Android Auto Backup and device transfer

Both legacy full backup rules and Android 12+ data-extraction rules explicitly
include the `datastore/` directory. This preserves the Preferences DataStore
file during supported cloud backup/restore and device transfer.

Android controls when backups run. The app does not force an immediate system
backup, and a successful build does not prove that a device has completed one.

## Google Drive backup

Google Drive synchronization stores the `personal_data_json` profile in the
app's private Drive app-data area. It does not currently include the separate
selected-brigade and language preferences.

Before upload, the local JSON is parsed and checked. Before restore, the remote
JSON is parsed and checked before any local write begins. Invalid data is
rejected and cannot replace the local profile. Overtime records store only before-,
after-, and weekend-hours durations. The +50%, +100%, and +200% breakdown is
derived from shift times, the selected holiday calendar, and the overtime position.

## Corrupt local data

A missing local profile is treated as a new profile. A non-empty profile that
cannot be parsed, or that contains no recognized fields, is an error. Updates
must fail without writing a replacement profile. The UI receives a sync error
for failed Google Drive backup or restore operations.
