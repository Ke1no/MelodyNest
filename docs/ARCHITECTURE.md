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

The debug feed requests `GET /feed`. The course catalog has three sections and seven distinct albums. An album can appear on multiple shelves. Navigation Compose carries a typed `Album` argument. A destination-scoped `PlaylistViewModel` restores the header from `SavedStateHandle` and loads `GET /playlist/{id}` when a course album opens. The album can still be saved or removed if that request fails.

Room exposes favorites through two flows. Version 2 adds `favorite_albums` keyed by album ID. An automatic migration preserves the version 1 `favorites` table for tracks. Saving an album keeps its metadata. Removing it leaves individually saved tracks in place. The Android application ID and database name match the earlier GitHub build.

## Playback

Hilt scopes `PlaybackManager` to the activity's `MusicViewModel`. The bottom player sits outside the navigation host and appears after track selection. Media3 events update playing, buffering, error, seekability and completion state. A main-thread callback samples the position every 250 ms while playing. Scrubbing keeps a local preview until release. Closing the bar removes media and callbacks. The activity pauses on backgrounding and keeps playing across configuration changes.

## Data sources

The Ktor module reads JSON resources and serves allowlisted local files. The app normalizes non-ASCII song paths and validates album references before showing results. The bundled samples remain available when Ktor is absent. The optional JSON API replaces the sample section only after both of its responses validate. A failed refresh retains the previous catalog.
