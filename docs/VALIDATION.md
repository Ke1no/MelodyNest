# Build and emulator checks

[Verify MelodyNest](https://github.com/Ke1no/MelodyNest/actions/workflows/verify.yml) builds the debug APK and runs the JVM tests with JDK 17. [CatalogTest](../app/src/test/java/com/keino/minispotify/CatalogTest.kt) checks track IDs, album references and the conversion between a track and a stored favorite.

```sh
./gradlew assembleDebug testDebugUnitTest
```

The [Android preview workflow](https://github.com/Ke1no/MelodyNest/actions/workflows/capture-preview.yml) starts an API 35 emulator. The [capture script](../scripts/capture_preview.py) installs the APK, launches the app, checks the feed and Favorites labels and saves a screenshot. The [README image](assets/melodynest-feed.png) comes from [this emulator run](https://github.com/Ke1no/MelodyNest/actions/runs/40437934443).

The emulator check covers startup and feed visibility. Playback, navigation and favorites persistence across app restarts require separate device testing.
