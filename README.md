# MelodyNest

[![Verify MelodyNest](https://github.com/Ke1no/MelodyNest/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/Ke1no/MelodyNest/actions/workflows/verify.yml)

MelodyNest is an Android music player built with **Kotlin, Jetpack Compose, Room and Media3**. Browse albums, save tracks and control playback from a mini-player that stays visible across screens.

The app opens with an offline catalog. Select **Morning Notes**, add it to **Favorites** and switch tabs to see how the player and library share state. All three sample tracks use the same four-second [demo tone](docs/AUDIO.md).

[Architecture](docs/ARCHITECTURE.md) · [Build and emulator checks](docs/VALIDATION.md) · [Mock API](mock-api/README.md)

<p align="center">
  <img src="docs/assets/melodynest-feed.png" width="320" alt="MelodyNest on an Android emulator with track cards, favorite buttons and a mini-player above the tab bar">
</p>

## How it works

- **Playback.** One ViewModel owns the Media3 player across Feed, Albums and Favorites. Playback pauses when the activity stops.
- **Favorites.** Room stores track metadata locally. Compose observes changes through Kotlin Flow so the library stays in sync across screens.
- **Catalog refresh.** Retrofit fetches tracks and albums from an optional local API. The repository checks IDs and album references before replacing the current catalog.

<details>
<summary>Run and test in Android Studio</summary>

Open the repository root with JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Sync Gradle and run the `app` module on an API 26+ emulator or device. The bundled catalog works without a server.

```sh
./gradlew assembleDebug testDebugUnitTest
```

On Windows, use `.\gradlew.bat`. The [build workflow](https://github.com/Ke1no/MelodyNest/actions/workflows/verify.yml) attaches a debug APK to successful runs. To test **Refresh mock API**, start the [local server](mock-api/README.md) first.

</details>
