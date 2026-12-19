# Publishing NAS-Sync

Application id: `com.galynte.nassync`

The launcher name is **NAS Sync**.

## GitHub releases

The workflow in `.github/workflows/build-and-release.yml` follows the Shush release pipeline.

- Pull requests and pushes to `main` run unit tests and build a debug APK.
- A tag named `0.0.1` (three numbers, no `v`) sets `versionName` and `versionCode`, creates a GitHub Release, and attaches `NAS-Sync-0.0.1.apk`.

`versionCode` is `major * 10000 + minor * 100 + patch`, so `0.0.1` is `1`.

### Signing

If these repository secrets are set, the release APK is signed with that keystore:

| Secret | Value |
| --- | --- |
| `SIGNING_KEY` | Base64 of the upload keystore (`base64 -w0 upload-keystore.jks`) |
| `SIGNING_STORE_PASSWORD` | Keystore password |
| `SIGNING_ALIAS` | Key alias |
| `SIGNING_KEY_PASSWORD` | Key password |

If `SIGNING_KEY` is absent, the tag build is signed with the CI debug keystore so the first release can still be installed. That APK is not a Play upload key build.

## Local release build

```bash
./gradlew assembleRelease
```
