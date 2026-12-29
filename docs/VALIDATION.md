# Build and device checks

Run from the project root with JDK 17 or 21 and Android SDK 35. On Windows use `.\gradlew.bat` in place of `./gradlew`.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :server:test :app:lintDebug :app:assembleDebugAndroidTest
```

The local tests validate the bundled tracks, malformed server responses, album ID matching, shared favorites across shelves, audio URL rules and seek boundaries. Ktor tests check the entire catalog and ranged reads using temporary test bytes. No course audio is required for these checks.

## Emulator

With one Android emulator running, use the following commands to install both debug packages and run tests. If several devices are connected, pass `-s SERIAL` to each adb command after `adb`.

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.keino.minispotify.test/androidx.test.runner.AndroidJUnitRunner
```

The standard suite checks the four album cards, opens Still Fantasy through Favorites, exercises playback with the separate test sound and verifies a v1 to v2 Room migration in a separate test database.

To also verify the local course audio, start [Ktor](AUDIO.md) with all 15 files available and run the opt-in suite.

```sh
adb shell am instrument -w -e course true com.keino.minispotify.test/androidx.test.runner.AndroidJUnitRunner
```

The extra test checks that each song loads, reports its expected duration, starts playing and continues after a seek to the midpoint. The duration assertions use the local course recordings. Update the metadata when substituting files of different lengths.

## Manual checks

| Interaction | Expected result |
| --- | --- |
| Open Still Fantasy from Top mixes and save it, then open it from Made for you | Both entries have the same filled heart. Only one album appears in Favorites. |
| Save a track, remove its album, close and reopen the app | The saved track remains in Favorites. |
| Start a track and move between tabs | A single player stays above the navigation bar. The current track stays highlighted. |
| Pause and drag the slider, resume and rotate the device | The player keeps the chosen position. In landscape, the album header and tracks appear side by side. |
| Press Home and open the app again | Playback is paused. Close removes the bar and the selected row highlight. |
| Install with Ktor stopped and the emulator offline | Feed and Albums show Hexagonal, Still Fantasy, Dangerous and Kite with their covers. Still Fantasy lists 夜的第七章, 听妈妈的话 and 菊花台. |
| Save Still Fantasy and 听妈妈的话 offline, restart, then connect to Ktor and refresh Feed | Albums shows seven unique entries. Both hearts stay filled and the saved song plays from the local folder. |
| Stop Ktor and reopen a featured album | The track list remains available. Other albums keep their header and offer a retry. |
| Tap a featured track before connecting, then choose Play test sound (4s) from the Feed menu | The song needs the local library. Only the separate test action plays the bundled audio. |
