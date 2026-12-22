# Android release and signing

## One-time signing setup

The Android release signing key is generated separately for PlanZmian. It must remain private and must be backed up securely. Do not commit the keystore or passwords to this repository.

Add these four repository secrets in **Settings → Secrets and variables → Actions**:

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded contents of `planzmian-release.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Key alias |
| `ANDROID_KEY_PASSWORD` | Key password |

The signing archive delivered to the repository owner contains the keystore, credentials, and a prepared `github-secrets.txt` file with the exact values. Keep the archive in a secure backup location.

## Publishing a release

1. Ensure the four Actions secrets above are configured.
2. Update `versionCode` and `versionName` in `app/build.gradle.kts`. Every published APK must have a higher `versionCode` than the previous one.
3. Commit the version change to `main`.
4. Create a separate commit on `main` whose message contains the exact marker `[publish-release]`, for example:

   ```text
   [publish-release] Publish PlanZmian 1.0.2
   ```

5. Push that commit to `main`. GitHub Actions detects the marker, runs unit tests, builds the signed release APK, then uploads `app-release.apk` to the GitHub Release whose tag is exactly the Gradle `versionName`.
6. If that release already exists, the workflow replaces its `app-release.apk` asset. Otherwise, it creates the release and uploads the APK.

Do not create or push a Git tag manually. A normal commit without `[publish-release]` does not run the release job. The separate Android CI workflow continues to run on every push to `main` and pull request.

The release workflow fails before building if any signing secret is missing or the Base64 keystore cannot be decoded. It never falls back to a debug key.

## In-app update behavior

The app checks the latest stable release through the GitHub Releases API. The release must contain an asset named `app-release.apk`; the app compares the release tag version with the installed `versionName`. The user starts the check from **Settings → App updates** and downloads the APK through the browser. Android handles the installation confirmation. Keep the application ID and release signing key unchanged so updates can be installed over the existing app.

## Local signed release build

Set the same four environment variables locally, set `ANDROID_KEYSTORE_FILE` to the local keystore path, then run:

```bash
./gradlew :app:assembleRelease
```

The stable application ID is `com.grafik`. Do not change it as part of branding work; changing it would make Android treat the app as a different application.
