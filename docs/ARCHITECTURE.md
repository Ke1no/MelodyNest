# Architecture

```mermaid
flowchart TD
  UI[Compose screens] --> VM[MusicViewModel]
  VM --> Repo[MusicRepository]
  Repo --> Room[Room favorites]
  Repo --> Retrofit[Retrofit catalog API]
  VM --> Playback[PlaybackManager]
  Playback --> Media3[Media3 ExoPlayer]
```

## Player lifecycle

Hilt scopes `PlaybackManager` to the shared `MusicViewModel`. The mini-player sits outside the navigation host so changing the current screen preserves the player. The activity pauses playback when it stops. Clearing the ViewModel releases ExoPlayer.

## Library state

The app opens with three sample tracks and two albums. A user-triggered refresh requests both collections from the [mock API](../mock-api/README.md). If either request fails or the catalog contains invalid references, the UI shows an error and keeps the previous catalog.

Room stores each favorite's full track metadata. A Flow exposes saved tracks ordered by title, independent of the remote catalog. Tracks without an audio URL play the [bundled sample](AUDIO.md). Remote audio URLs must use HTTPS.
