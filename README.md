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
