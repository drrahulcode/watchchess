# Watch6 Chess (Wear OS)

A standalone, touch-playable Chess app built with **Kotlin** and **Jetpack Compose for Wear OS**, sized for the circular **Samsung Galaxy Watch 6** (Wear OS 4+).

## Features
- **Circular-screen layout:** 8x8 board sized to fit safely inside the round bezel with top status bar and bottom `Undo`, `AI / 2P`, and `Reset` controls.
- **Full core rules:** Legal move highlighting, check/checkmate/stalemate detection, auto-queen promotion, and undo history.
- **Built-in AI:** Fast local opponent (material + center control + blunder check) plus 2-player Pass & Play mode.
- **Auto-built APK:** GitHub Actions compiles `app-debug.apk` on every push.

## Push to GitHub & Build APK
1. Unzip this archive and upload/push all files to a new GitHub repository.
2. Open the **Actions** tab on GitHub and wait for **Build Wear OS APK** to finish.
3. Download the `watch6-chess-apk` artifact (`app-debug.apk`).
4. On your Galaxy Watch 6: **Settings -> About watch -> Software information -> tap Software version 5 times** to enable Developer Options.
5. Go to **Settings -> Developer options -> ADB debugging (On) -> Wireless debugging (On)** and note the IP/port.
6. Install from your computer:

```bash
adb pair <WATCH_IP>:<PAIR_PORT>
adb connect <WATCH_IP>:<CONNECT_PORT>
adb install app-debug.apk
```
