# Audio sources

The APK includes cover art and track information for the four featured albums. Their recordings stay on your machine. For a quick offline playback check, open the Feed menu and select **Play test sound (4s)**. This plays `demo_tone.wav`, also used by the optional mock API. A missing album recording never falls back to this sound.

The local Ktor library reads MP3s directly from disk. It only serves the filenames listed in [playlists.json](../server/src/main/resources/playlists.json). Keep the recordings in a private folder. Do not add them to source control.

Choose one location, in descending priority.

1. Set the environment variable `MELODYNEST_SONGS_DIR` to the folder with your authorized files.
2. For `:server:run`, add a line such as `melodynest.songsDir=D:/Music/MelodyNest` to the ignored root `local.properties`.
3. Place your files in the ignored `server/songs` folder.

Restart Ktor after changing the configuration. The server logs the number of available files. It binds only to loopback and supports HTTP byte ranges. The listed times match the local course files in whole seconds. Playback uses Media3's measured duration.

A debug build can play the local catalog from the emulator host. External audio addresses must use HTTPS. The release build uses the bundled library and does not start a local connection.
