# Architecture

```mermaid
flowchart TD
  UI[Compose screens] --> Main[Activity MusicViewModel]
  Detail[Album route] --> Playlist[PlaylistViewModel]
  Main --> Repo[MusicRepository]
  Playlist --> Repo
  Repo --> Room[Room music.db]
  Repo --> API[Retrofit]
  API --> Ktor[Loopback Ktor server]
  API --> Mock[Optional JSON mock API]
  Main --> Playback[PlaybackManager]
  Playback --> Media3[Media3 ExoPlayer]
  Media3 --> Ktor
```

## Albums and library

The Android build copies only [feed.json](../server/src/main/resources/feed.json) and [playlists.json](../server/src/main/resources/playlists.json) from the Ktor resources. On launch, `BundledCatalog` reads the first shelf and its 11 tracks. Each card, album header, favorite and player uses the same packaged JPEG for a featured album. The covers come from the four image links in the feed. The year for [Hexagonal](https://www.genie.co.kr/detail/albumInfo?axnm=79981373) follows the album release listing.

The debug build also requests `GET /feed`. Once it connects, three shelves take the place of the featured grid on Feed. Albums shows seven distinct records. Both sources use the same album IDs and URL-encoded track IDs. Navigation Compose carries a typed `Album` argument. A destination-scoped `PlaylistViewModel` restores its header from `SavedStateHandle`. It reads the bundled list offline and requests `GET /playlist/{id}` after connection. A network interruption falls back to the packaged list when available.

Room exposes favorites through two flows. Version 2 adds `favorite_albums` keyed by album ID. An automatic migration preserves the version 1 `favorites` table for tracks. Saving an album keeps its metadata. Removing it leaves individually saved tracks in place. The Android application ID and database name match the earlier GitHub build.

## Playback

Hilt scopes `PlaybackManager` to the activity's `MusicViewModel`. The bottom player sits outside the navigation host and appears after track selection. Media3 events update playing, buffering, error, seekability and completion state. A main-thread callback samples the position every 250 ms while playing. Scrubbing keeps a local preview until release. Closing the bar removes media and callbacks. The activity pauses on backgrounding and keeps playing across configuration changes.

## Data sources

The Ktor module reads JSON resources and serves allowlisted local files. The app normalizes non-ASCII song paths and validates album references before showing results. The optional JSON API loads only when selected from the debug menu. A failed refresh retains the previous catalog. Previously saved sample albums can still open from Favorites.
