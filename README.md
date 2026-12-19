# NAS Sync

Manual, one-way sync from an Android phone to a Samba share on your NAS.

The app does not watch folders, schedule jobs, or sync in the background. A saved pipeline runs only when you tap its play button, and only while the phone is connected to Wi-Fi.

## What it does

- Stores the NAS host, share, username, and password. The password is encrypted with a key held in the Android Keystore.
- Lets you save folder pipelines: a folder on the phone, a folder on the share, and a few filters.
- Copies new or changed files from the phone to the NAS. It does not download from the NAS, and it does not delete files on the NAS when they disappear from the phone.
- Requires a local Wi-Fi connection before a sync or connection test. Mobile data is refused.
- If the NAS cannot be reached, the app shows a prompt that the sync destination is offline.
- Shows a notification only while a sync you started is running, so a large copy can finish if the screen turns off. The notification goes away when the run ends.

## Requirements

- Android 8.0 or newer
- A NAS Samba/SMB2 or SMB3 share that accepts username and password login
- The phone connected to Wi-Fi that can reach the NAS

## Build

Install JDK 17 or newer and the Android SDK, then:

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Install it on a phone with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Use

1. Open NAS settings. Enter the NAS address, share name, username, and password.
2. Tap **Test connection** while the phone is on Wi-Fi.
3. Create a pipeline. Pick a phone folder such as `DCIM/Camera`, and optionally a folder on the share such as `Photos/Phone`.
4. Tap the play button on that pipeline when you want a sync.

Photos and videos only is on by default. Turn it off to copy every file in the folder. Hidden files are skipped by default.

A file is uploaded when it is missing on the NAS, the size differs, or the phone copy is newer. A matching file is skipped.

## Sync behavior

Each pipeline is independent, similar to a saved folder pair you can run again later. There is no automatic trigger when you join Wi-Fi, and there is no background worker.

If the phone leaves Wi-Fi during a run, the sync stops. If the NAS stops responding, the run stops and the app reports that the destination is offline.
