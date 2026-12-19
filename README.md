# NAS-Sync

<p>
  <img alt="NAS-Sync mark" src="docs/assets/brand/mark.png" width="96">
</p>

NAS-Sync copies photos and files one way from an Android phone to a Samba share on your NAS. Save a folder pipeline, then tap play. Nothing syncs in the background.

The phone and the NAS need to be on Wi-Fi. The NAS login stays on the phone. Minimum Android version is 8.0 (API 26). The application id is `com.galynte.nassync`.

## Get the app

[![Get it on GitHub](docs/assets/images/github_badge.png)](https://github.com/Galynte/NAS-sync/releases)

Install a debug build from source, or take the APK from a [GitHub release](https://github.com/Galynte/NAS-sync/releases).

## Screenshots

| Home | Syncing |
| :--: | :-----: |
| <img width="270" alt="NAS-Sync home with saved pipelines" src="docs/assets/images/home.png"> | <img width="270" alt="A manual sync in progress" src="docs/assets/images/syncing.png"> |

| NAS settings | Pipeline |
| :----------: | :------: |
| <img width="270" alt="Destination server details" src="docs/assets/images/settings.png"> | <img width="270" alt="Camera roll pipeline" src="docs/assets/images/pipeline.png"> |

| Destination offline |
| :-----------------: |
| <img width="270" alt="Prompt that the sync destination is offline" src="docs/assets/images/offline.png"> |

## What it does

* **Manual pipelines.** Each pipeline remembers a folder on the phone and a folder on the share. Play copies new or changed files. A matching file already on the NAS is left alone. Deleting a file on the phone does not delete it on the NAS.
* **Wi-Fi only.** A sync or connection test starts only when the phone is on a local Wi-Fi network. Mobile data is refused.
* **Offline prompt.** If the NAS cannot be reached, the app says the sync destination is offline.
* **Saved login.** Host, share, username, and password are stored on the phone. The password is encrypted with a key held in the Android Keystore.

## Brand

The name is NAS-Sync. The mark is a phone sending photos to a small NAS. The home header and the launcher use that mark. The README copy is `docs/assets/brand/mark.png`.

| Role | Hex |
| --- | --- |
| Icon background | `#0E2D25` |
| Paper | `#F4F1EA` |
| Ink | `#1C2421` |
| Copper | `#B8863A` |

## Build

Debug APK:

```bash
./gradlew assembleDebug
```

The file is `app/build/outputs/apk/debug/app-debug.apk`.

Unit tests:

```bash
./gradlew testDebugUnitTest
```

A tag named `0.0.1` builds the release APK, the Play AAB, and native debug symbols, then publishes them on GitHub. See [PUBLISHING.md](PUBLISHING.md).

NAS-Sync is open source under the [Apache License 2.0](LICENSE).

## Use

1. Open the menu in the top right, choose **NAS Settings**, and enter the destination server details.
2. Tap **Test connection** while the phone is on Wi-Fi.
3. Create a pipeline. Pick a phone folder such as `DCIM/Camera`, and optionally a folder on the share such as `Photos/Phone`.
4. Tap the play button on that pipeline when you want a sync.
