package com.keino.minispotify.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.keino.minispotify.data.Album
import com.keino.minispotify.data.MusicRepository
import com.keino.minispotify.data.Track
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlaylistState(
    val songs: List<Track> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false
)

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MusicRepository
) : ViewModel() {
    val album = savedStateHandle.toRoute<Album>()
    private val mutable = MutableStateFlow(PlaylistState())
    val state = mutable.asStateFlow()

    init { load() }

    fun retry() {
        if (state.value.failed) load()
    }

    private fun load() {
        mutable.value = PlaylistState()
        viewModelScope.launch {
            try {
                mutable.value = PlaylistState(repository.songs(album), loading = false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutable.value = PlaylistState(loading = false, failed = true)
            }
        }
    }
}
