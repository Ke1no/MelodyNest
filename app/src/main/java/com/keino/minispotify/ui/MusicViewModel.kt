package com.keino.minispotify.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keino.minispotify.BuildConfig
import com.keino.minispotify.data.*
import com.keino.minispotify.playback.PlaybackManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MusicState(
    val catalog: Catalog = BundledCatalog.catalog,
    val sections: List<Section> = emptyList(),
    val loading: Boolean = false,
    val mock: Boolean = false,
    val error: String? = null
) {
    val bundled = sections.isEmpty() && !mock
    val albums = (sections.flatMap { it.albums } + catalog.albums).distinctBy { it.id }
}

data class Library(val albums: List<Album> = emptyList(), val tracks: List<Track> = emptyList()) {
    val albumIds = albums.map { it.id }.toSet()
    val trackIds = tracks.map { it.id }.toSet()
}

@HiltViewModel
class MusicViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val player: PlaybackManager
) : ViewModel() {
    private val mutable = MutableStateFlow(MusicState())
    val state = mutable.asStateFlow()
    val library = combine(repository.favoriteAlbums, repository.favorites, ::Library)
        .catch { mutable.update { it.copy(error = "Could not read favorites.") } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Library())
    val playback = player.status
    val selected = playback.map { it.track?.id }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        if (BuildConfig.DEBUG) refresh(automatic = true)
    }

    fun refresh(mock: Boolean = false, automatic: Boolean = false) {
        if (mutable.value.loading) return
        mutable.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                if (mock) {
                    val catalog = repository.refreshMock()
                    mutable.update { it.copy(catalog = catalog, loading = false, mock = true) }
                } else {
                    val sections = repository.sections()
                    mutable.update { it.copy(sections = sections, loading = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                val message = when {
                    automatic -> null // The bundled library is usable without a server.
                    mock -> "Couldn’t refresh the mock catalog on port 3001."
                    else -> "Couldn’t load albums. Check the Ktor server on port ${BuildConfig.COURSE_PORT}."
                }
                mutable.update { it.copy(loading = false, error = message) }
            }
        }
    }

    fun dismissError() = mutable.update { it.copy(error = null) }

    fun favorite(track: Track) = save {
        repository.setFavorite(track, track.id !in library.value.trackIds)
    }

    fun favorite(album: Album) = save {
        repository.setFavorite(album, album.id !in library.value.albumIds)
    }

    private fun save(write: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutable.update { it.copy(error = "Could not update favorites.") }
            }
        }
    }

    fun play(track: Track, album: Album?) {
        if (track.albumId.startsWith(COURSE_PREFIX) && mutable.value.sections.isEmpty()) {
            val message = if (BuildConfig.DEBUG) "Start the local music server and tap Refresh to play."
                else "This album requires the local music server in the debug app."
            mutable.update { it.copy(error = message) }
            return
        }
        if (playback.value.track == track) player.toggle() else player.play(track, album)
    }

    fun toggle() = player.toggle()
    fun seekTo(ms: Long) = player.seekTo(ms)
    fun clear() = player.clear()
    fun pause() = player.pause()

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
