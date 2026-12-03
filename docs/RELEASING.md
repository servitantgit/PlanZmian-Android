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
3. Push a version tag, for example:

   ```bash
   git tag v1.0.1
   git push origin v1.0.1
   ```

4. GitHub Actions runs unit tests, builds a signed release APK, and publishes it as an asset on the matching GitHub Release.

The release workflow fails before building if any signing secret is missing. It never falls back to a debug key.

## In-app update behavior

The app checks the latest stable release through the GitHub Releases API. The release must contain an asset named `app-release.apk`; the app compares the release tag version with the installed `versionName`. The user starts the check from **Settings → App updates** and downloads the APK through the browser. Android handles the installation confirmation. Keep the application ID and release signing key unchanged so updates can be installed over the existing app.

## Local signed release build

Set the same four environment variables locally, set `ANDROID_KEYSTORE_FILE` to the local keystore path, then run:

```bash
./gradlew :app:assembleRelease
```

The stable application ID is `com.grafik`. Do not change it as part of branding work; changing it would make Android treat the app as a different application.
