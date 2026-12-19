# Publishing NAS-Sync

Application id: `com.galynte.nassync`

The launcher name is **NAS Sync**.

## GitHub releases

The workflow in `.github/workflows/build-and-release.yml` follows the Shush release pipeline.

- Pull requests run unit tests, a debug APK, a release APK, and a release bundle. The release APK and the bundle are built in separate Gradle runs so packaging does not run out of heap.
- Pushes to `main` and manual runs also build a release APK and AAB and upload them as workflow artifacts.
- A tag named `0.0.2` (three numbers, no `v`) sets `versionName` and `versionCode`, creates a GitHub Release, and attaches `NAS-Sync-0.0.2.apk`, `NAS-Sync-0.0.2.aab`, and `NAS-Sync-0.0.2-native-debug-symbols.zip` when native libraries are in the bundle.

`versionCode` is `major * 10000 + minor * 100 + patch`, so `0.0.1` is `1`, `0.0.2` is `2`, and `1.2.3` is `10203`. Play requires this number to increase on every upload.

### Signing secrets

Add these repository secrets before cutting a tag. The names match Shush.

| Secret | Value |
| --- | --- |
| `SIGNING_KEY` | Base64 of the upload keystore (`base64 -w0 upload-keystore.jks`) |
| `SIGNING_STORE_PASSWORD` | Keystore password |
| `SIGNING_ALIAS` | Key alias |
| `SIGNING_KEY_PASSWORD` | Key password |

A tag push without `SIGNING_KEY` fails on purpose, so a public release is not signed with a throwaway debug key. Pushes to `main` still produce an installable APK signed with the CI debug keystore when the secrets are absent. That APK is for trying the pipeline. Do not upload it to Play Console, and do not expect it to update over a later upload-key build.

Keep the upload keystore offline. Play App Signing can hold the app signing key; the keystore in `SIGNING_KEY` is the upload key.

## Play Console

1. Create the app with package name `com.galynte.nassync`.
2. Download `NAS-Sync-X.Y.Z.aab` from the GitHub release (or build it with `./gradlew bundleRelease` against the upload keystore).
3. Open **Release > Production** (or a test track) and create a release.
4. Upload the `.aab`. If Play asks for native debug symbols, upload the matching `NAS-Sync-X.Y.Z-native-debug-symbols.zip` from the same release. Compose pulls in a small native graphics library; the zip is produced when those libraries are in the bundle.

NAS-Sync stores the NAS login on the phone and talks only to the Samba share you configure. It does not use an account, ads, or an advertising ID.

## Local release build

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew bundleRelease
```

A debug build creates `~/.android/debug.keystore`. Later release builds on that machine sign with it until you point at an upload keystore through the environment (so passwords never land on the Gradle process argv):

```bash
export SIGNING_STORE_FILE="$PWD/upload-keystore.jks"
export SIGNING_STORE_PASSWORD="$STORE_PASSWORD"
export SIGNING_ALIAS="$ALIAS"
export SIGNING_KEY_PASSWORD="$KEY_PASSWORD"
./gradlew bundleRelease
```
