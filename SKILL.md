---
name: glass-home
description: Install and customise Glass Home, a liquid-glass launcher for Android TV / Google TV, over ADB. Use when the user wants a new home screen for a Xiaomi TV Box or similar device, wants to debloat it safely, or has lost the home screen after disabling the stock launcher.
---

# Glass Home: launcher for Android TV / Google TV

`launcher/` is a small Java app (no Gradle, no third-party libraries). Tested only on a Xiaomi TV Box S 2nd Gen (MiTV-AFKR0, Android 11, 1920x1080). The build script is for Windows PowerShell; the APK needs Android 11 (API 30) or newer.

## Two rules for the agent

**1. Use the user's language.** Write everything meant for the user in the language they use with you: questions, progress notes, warnings, summaries and any file you make for them. The launcher follows the device language and ships English and Polish. For another language, add `launcher/res/values-<code>/strings.xml` with all the strings before building.

**2. Check free space before replacing the launcher.** Run `adb shell df -h /data` before installing anything. Treat less than 500 MB free as not enough: an install has failed with about 160 MB free ("not enough space"). In that case stop and change nothing. Tell the user how much is free and that they need to free some up, for example by uninstalling unused apps. Clear caches (`adb shell pm trim-caches 999G`) or remove anything only if they agree, then measure again.

## Before touching the device

1. Ask the user before anything that changes the device. Say what will happen and how to undo it.
2. Have a recovery path that does not depend on the screen: a USB A-A cable with ADB, or confirmed network ADB. A box without a home screen may not connect to Wi-Fi or accept the remote.
3. Run one step at a time and read the output of each. Never paste the whole sequence as one batch: a failed install followed by `pm disable-user` leaves the device with no home screen.
4. Check free space (rule 2 above).

## Build

```powershell
.\launcher\build.ps1 -JavaHome <jdk-17> -AndroidSdk <android-sdk>
```

Set the user's first name in `launcher/res/values/config.xml` (`owner_name`) before building, or leave it empty. Keep `launcher/debug.keystore` after the first build: an APK signed with a different key cannot update the installed launcher, and uninstalling the only home app is dangerous.

## Install, in this order

```powershell
adb connect <box-ip>:5555
adb install -r launcher\build\glasshome.apk                 # must print Success
adb shell am start -n home.glass.tv/.MainActivity           # look at the TV or take a screenshot
adb shell cmd package set-home-activity --user 0 home.glass.tv/.MainActivity
```

On Google TV the stock launcher keeps the Home button until it is disabled. Do this only after the steps above succeeded and the user agreed. Disable both packages; with only the first, Home opens a setup recovery screen:

```powershell
adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
adb shell pm disable-user --user 0 com.google.android.tungsten.setupwraith
adb shell input keyevent KEYCODE_HOME
adb shell "dumpsys activity activities | grep mResumedActivity"   # expect home.glass.tv
```

Then reboot and check Home again.

## Restore the stock home screen

```powershell
adb shell pm enable com.google.android.apps.tv.launcherx
adb shell pm enable com.google.android.tungsten.setupwraith
adb shell cmd package set-home-activity --user 0 com.google.android.apps.tv.launcherx/.home.HomeActivity
```

## Things that bite

- Installing any other app with a HOME intent filter clears the default home. Run `set-home-activity` again.
- System updates can re-enable the stock launcher.
- `aapt2` on Windows stores asset paths with backslashes; `build.ps1` adds assets with `aapt` instead.
- `javac` on Windows needs `-encoding utf-8`.
- Debloat only reversibly (`pm disable-user --user 0 <pkg>`), and keep a list of what was disabled. No root, no flashing.
- When finished, ask the user to turn USB and network debugging off.

## Customise

All UI is in `launcher/src/home/glass/tv/MainActivity.java`.

| What | Where |
|---|---|
| Accent colour | `LIME`, `INK` |
| Icons per row | `COLS` |
| Apps listed first | `rank()` |
| Apps hidden from the grid | `inDock()` |
| Bottom menu | `addDock(...)` calls |
| Wallpapers | `launcher/assets/wall1.jpg`, `wall2.jpg` (1920x1080) |
| Text | `launcher/res/values*/strings.xml` |

After a change, build, `adb install -r`, run `set-home-activity`, and check a screenshot (`adb shell screencap -p /sdcard/s.png`).
