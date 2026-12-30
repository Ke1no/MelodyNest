# MelodyNest

[![Verify MelodyNest](https://github.com/Ke1no/MelodyNest/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/Ke1no/MelodyNest/actions/workflows/verify.yml)

MelodyNest is a Kotlin Android music player with a local Ktor catalog. Browse album shelves, open a track list and save albums or individual tracks. The same Media3 player stays available across Feed, Albums and Favorites.

**[Download MelodyNest 1.1 APK](https://github.com/Ke1no/MelodyNest/releases/download/v1.1/MelodyNest-1.1.apk)** for Android 8.0 or newer. [Release notes](https://github.com/Ke1no/MelodyNest/releases/tag/v1.1)

The signed APK lets you browse four albums and save favorites offline. To try playback, open **Feed → ⋮ → Play test sound (4s)**. Full songs require the debug build and your own [local audio library](docs/AUDIO.md).

[Windows 中文启动说明](START-HERE.md) · [Architecture](docs/ARCHITECTURE.md) · [Verification](docs/VALIDATION.md) · [Audio setup](docs/AUDIO.md)

<p align="center">
  <img src="docs/assets/melodynest-albums.png" width="300" alt="MelodyNest Albums tab showing Hexagonal, Still Fantasy, Dangerous and Kite from a local library, with 听妈妈的话 by Jay Chou paused in the mini-player">
</p>

## Run the app

Open the repository root in Android Studio with JDK 17 or 21, Android SDK 35 and Build Tools 35.0.0. Run **app** on an API 26+ Android emulator. Even on a first launch offline, Feed and Albums show **Hexagonal**, **Still Fantasy**, **Dangerous** and **Kite**. Browse the four covers and 11 track entries or save favorites without a server.

To play your recordings, set up [your audio folder](docs/AUDIO.md) and start the local server. On Windows double-click [Start-Server.cmd](Start-Server.cmd). On macOS or Linux run `./gradlew :server:run`. The debug build loads all seven albums on launch. Tap Refresh on Feed if the server starts later. The same favorites work in both catalogs.

The server listens on `127.0.0.1:18080`. Debug builds use the emulator's `10.0.2.2` host alias. The optional [JSON mock API](mock-api/README.md) is independent of Ktor.

## Build and check

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :server:test
```

On Windows use `.\gradlew.bat`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
