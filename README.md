# Glass Home

A liquid-glass home screen for Android TV / Google TV, packaged as a skill for Claude Code. [Polski](README.pl.md)

![Home screen](screenshots/home.png)

## Features

- Glass app icons, lime glow and spring zoom on the selected one
- Big clock, date and a greeting
- Flowing wallpaper (stops when you open an app)
- Glass bottom menu: Home, Wi-Fi, Settings, Wallpaper, Play Store
- Icons rise in one after another when you press Home
- Hold OK on an app to open it, see its info or uninstall it
- English and Polish
- No internet permission, no third-party libraries

| Bottom menu | App options |
|---|---|
| ![Bottom menu](screenshots/menu.png) | ![App options](screenshots/options.png) |

## Quick start

### 1. Turn on developer mode on the box

Menu names vary a little between devices.

1. Open **Settings → System → About**.
2. Press OK on **Android TV OS build** 7 times, until it says you are a developer.
3. Go back to **Settings → System → Developer options**.
4. Turn on **USB debugging** and, if there is such an option, **network debugging**.
5. Note the box's IP address under **Settings → Network & internet**. The computer and the box must be on the same network.
6. When the TV asks whether to allow debugging, accept.

A **USB A-A** cable is worth having as a rescue path if the network connection stops working.

### 2. Paste this prompt into Claude Code

```text
Clone https://github.com/slawcioooo/glass-home-tv into my skills folder (~/.claude/skills/glass-home), read SKILL.md and install the Glass Home launcher on my Android TV / Google TV box.

Find the box on my network (or ask me for its IP address). Check that it is possible and that there is enough free space. If tools are missing (adb, JDK, Android SDK), tell me what is missing and how big it is, and install only after I agree.

Ask for my first name for the greeting. Run one step at a time and check the result of each. Before every change on the box, tell me what you will do and how to undo it. Disable the old home screen only after the new one works and I agree. Write to me in my language.
```

### 3. When you are done

Turn USB and network debugging off on the box.

## Use it as a skill

```powershell
git clone https://github.com/slawcioooo/glass-home-tv "$env:USERPROFILE\.claude\skills\glass-home"
```

Then ask Claude Code: *"Install Glass Home on my TV box."* The box needs USB or network debugging turned on.

## Use it by hand

Follow [SKILL.md](SKILL.md): it covers building, installing, and restoring the stock home screen.

**Warning:** replacing the stock launcher means disabling system packages. If you do it in the wrong order, the TV is left without a home screen. Have a USB A-A cable ready and follow the steps one by one. Use at your own risk.

## Tested on

Xiaomi TV Box S 2nd Gen (MiTV-AFKR0), Android 11. Other devices are untested. The build script runs on Windows.

## Licence

Code: [MIT](LICENSE). Font and images: see [NOTICE.md](NOTICE.md). App icons and names visible in the screenshots belong to their owners; this project is not affiliated with them.
