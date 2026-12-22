# AGENT.md

## Mandatory start-up procedure

1. Read this file completely.
2. Read [PROJECT_DOCS.md](PROJECT_DOCS.md) completely.
3. Read the relevant feature documentation under `docs/`.
4. Inspect the current repository source and tests on the target branch. The current source is authoritative; this document is a guide, not a substitute for code inspection.
5. Check the current branch, working tree/PR state, and CI before making changes.

If either required document is missing or stale, repair it as part of the task. Keep both documents synchronized with meaningful architecture, behavior, workflow, and status changes.

## Project identity and compatibility

- Product name: **PlanZmian**.
- Android repository: https://github.com/servitantgit/PlanZmian-Android
- Web reference: https://github.com/servitantgit/PlanZmian
- Web deployment/API: https://planzmian.pages.dev/
- Author/maintainer: repository owner only.
- Kotlin + Jetpack Compose + Material 3. This is a native Android application, not a WebView wrapper.
- **Never change** namespace or application ID `com.grafik` as part of branding work. Android update compatibility depends on this.
- Do not change the release signing identity or release process without explicit approval.

## Branch and commit workflow

- Work directly on `main` by default, as explicitly requested by the repository owner.
- Do not create feature branches or pull requests unless the owner asks for them or a technical constraint makes direct work on `main` impossible.
- Make small, logically grouped commits directly on `main`; run CI after each meaningful change and verify the exact commit.

## Change discipline

- Make the smallest targeted change that fixes a demonstrated cause.
- Do not refactor unrelated code, rename unrelated files, or change UX beyond the request.
- Do not infer requirements or invent behavior. If a necessary product decision is unclear, stop and ask.
- Explain the root cause before implementing a non-trivial fix.
- Separate implemented work from follow-up suggestions/TODOs.
- Do not repeat audits that have already produced a confirmed result unless new evidence requires it.
- Do not create speculative commits or repeatedly modify code without checking the actual failure.
- Preserve user data created by the current app. Do not spend effort on legacy-data compatibility or migrations unless explicitly requested; the owner confirmed there are no existing personal records or other users. Treat new storage/schema changes as high risk.
- Keep documentation accurate; remove obsolete statements when behavior changes.
- Add focused regression tests for each behavior change. Run the relevant tests and build before declaring success.
- Never claim tests, builds, merges, or releases succeeded unless the corresponding result is verified.
- Do not merge a PR or publish a release unless the user explicitly authorizes it.
- The user is the sole author. Do not add other author/contributor identities.

## PlanZmian-specific requirements

- The web project is a behavioral/reference implementation. Port behavior into native Kotlin/Compose; do not replace the Android app with a WebView.
- Factory schedule data comes from the public PlanZmian schedule API. Keep validation, cache, ETag handling, offline fallback, and unknown-year behavior intact.
- The bundled 2026 schedule is an intentional offline fallback, not the permanent source of truth. Do not hardcode 2027 or any future year.
- A missing or invalid factory schedule must never be represented as a day off/free shift. Preserve the explicit unknown state.
- Keep personal data separate from factory schedule API requests.
- Never overwrite a non-empty profile after a read/parse/validation error with an empty default profile.
- Validate imported/restored backup data before writing it to local storage.
- Preserve existing custom shifts/vacations when factory schedule data is unavailable.
- Keep widget state consistent with validated schedule updates.
- Release automation: only a push to `main` with `[publish-release]` in the pushed commit message runs the signed release workflow. The workflow reads `versionName` from `app/build.gradle.kts`, tests and builds the APK, then uploads it to the GitHub Release tagged with that exact version. See [RELEASING.md](RELEASING.md). Do not use manual Git tags for publishing.

## Validation and delivery

- Add/update unit tests with each behavior change; add UI/instrumentation tests where behavior requires them and the project supports it.
- At minimum, run:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ./gradlew :app:assembleDebug
  ```
- Inspect CI results for the exact latest commit/PR head, not an earlier commit.
- Summarize changed behavior, tests actually run and their result, PR link/status, and any remaining limitations.
- Keep release creation separate. A green CI does not authorize publishing a release.

## Documentation maintenance

Update [PROJECT_DOCS.md](PROJECT_DOCS.md) whenever architecture, data flow, storage, integrations, tests, or project status materially changes. Update the relevant feature document for detailed behavior. Keep this file current when workflow or non-negotiable project constraints change.
