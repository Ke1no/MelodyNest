package com.keino.minispotify.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keino.minispotify.data.*

@Composable
private fun Heading(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier.semantics { heading() }, fontWeight = FontWeight.Bold,
        fontSize = 25.sp, lineHeight = 31.sp, letterSpacing = (-.7).sp)
}

@Composable
internal fun Feed(
    state: MusicState, library: Library, selected: String?, open: (Album) -> Unit,
    play: (Track) -> Unit, save: (Track) -> Unit
) {
    if (state.bundled) {
        AlbumGrid(state.albums, library.albumIds, open, title = "Featured albums") {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Label("Tracks", state.catalog.tracks.size, inset = 0.dp)
            }
            items(state.catalog.tracks, key = Track::id, span = { GridItemSpan(maxLineSpan) }) { track ->
                TrackRow(track, selected == track.id, track.id in library.trackIds, play, save,
                    album = state.albums.find { it.id == track.albumId }, inset = 0.dp)
            }
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)) {
        items(state.sections) { section ->
            Heading(section.title, Modifier.padding(horizontal = Edge))
            LazyRow(contentPadding = PaddingValues(Edge, 14.dp, Edge, 28.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(section.albums, key = Album::id) { album ->
                    AlbumCard(album, album.id in library.albumIds, Modifier.width(156.dp), open)
                }
            }
        }
        if (state.mock) item {
            Heading("From your server", Modifier.padding(horizontal = Edge))
            LazyRow(contentPadding = PaddingValues(Edge, 14.dp, Edge, 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(state.catalog.albums, key = Album::id) { album ->
                    AlbumCard(album, album.id in library.albumIds, Modifier.width(174.dp), open)
                }
            }
            Label("All tracks")
        }
        if (state.mock) items(state.catalog.tracks, key = Track::id) { track ->
            TrackRow(track, selected == track.id, track.id in library.trackIds, play, save,
                album = state.catalog.albums.find { it.id == track.albumId })
        }
    }
}

@Composable
private fun AlbumCard(album: Album, saved: Boolean, modifier: Modifier, open: (Album) -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable { open(album) }) {
        Box {
            Artwork(album, Modifier.fillMaxWidth())
            if (saved) Icon(Icons.Default.Favorite, "Saved album", Modifier.align(Alignment.TopEnd)
                .padding(8.dp).background(Ink.copy(alpha = .78f), CircleShape).padding(6.dp).size(16.dp),
                tint = Mint)
        }
        Text(album.title, Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 16.sp, lineHeight = 21.sp)
        Text(album.artist, fontSize = 13.sp, lineHeight = 18.sp, color = Muted,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun AlbumGrid(
    albums: List<Album>, saved: Set<String>, open: (Album) -> Unit,
    title: String = "Albums", footer: LazyGridScope.() -> Unit = {}
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < 600.dp
        val compact = phone && maxHeight < 565.dp
        val inset = if (compact && maxWidth >= 375.dp) 32.dp else Edge
        Column {
            Heading(title, Modifier.padding(horizontal = inset, vertical = if (compact) 8.dp else Edge))
            LazyVerticalGrid(
                columns = if (phone) GridCells.Fixed(2) else GridCells.Adaptive(140.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(inset, 0.dp, inset, 16.dp)
            ) {
                items(albums, key = Album::id) { album ->
                    AlbumCard(album, album.id in saved,
                        Modifier.fillMaxWidth().padding(bottom = if (compact) 14.dp else 20.dp), open)
                }
                footer()
            }
        }
    }
}

@Composable
internal fun Favorites(
    library: Library, albums: List<Album>, selected: String?, open: (Album) -> Unit, play: (Track) -> Unit,
    save: (Track) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(vertical = Edge)) {
        item { Heading("Favorites", Modifier.padding(horizontal = Edge)) }
        if (library.albums.isEmpty() && library.tracks.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(horizontal = Edge, vertical = 72.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.FavoriteBorder, null, Modifier.size(48.dp), tint = Mint)
                Text("Your library is empty", Modifier.padding(top = 18.dp), fontWeight = FontWeight.Bold)
                Text("Tap a heart on an album or a track to save it.", Modifier.padding(top = 6.dp),
                    color = Muted, fontSize = 14.sp)
            }
        }
        if (library.albums.isNotEmpty()) {
            item { Spacer(Modifier.height(16.dp)); Label("Albums", library.albums.size) }
            items(library.albums, key = { "album/${it.id}" }) { album ->
                Row(Modifier.fillMaxWidth().clickable { open(album) }
                    .padding(horizontal = Edge, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Artwork(album, Modifier.size(66.dp), 8.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(album.title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                        Text(album.artist, color = Muted, fontSize = 14.sp)
                    }
                    Icon(Icons.Default.Favorite, "Saved album", tint = Mint, modifier = Modifier.size(20.dp))
                }
            }
        }
        if (library.tracks.isNotEmpty()) {
            item { Spacer(Modifier.height(16.dp)); Label("Tracks", library.tracks.size) }
            items(library.tracks, key = { "track/${it.id}" }) { track ->
                TrackRow(track, selected == track.id, true, play, save,
                    album = library.albums.find { it.id == track.albumId }
                        ?: albums.find { it.id == track.albumId })
            }
        }
    }
}

@Composable
internal fun Playlist(
    album: Album, state: PlaylistState, library: Library, selected: String?,
    back: () -> Unit, retry: () -> Unit, saveAlbum: () -> Unit,
    play: (Track) -> Unit, saveTrack: (Track) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("ALBUM", color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 2.sp)
            Heart(album.id in library.albumIds, "album", saveAlbum)
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 640.dp
            val compact = maxHeight < 380.dp
            Row {
                if (wide) {
                    Column(Modifier.weight(.4f).verticalScroll(rememberScrollState())) {
                        AlbumHeader(album, compact)
                    }
                }
                LazyColumn(Modifier.weight(.6f), contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp)) {
                    if (!wide) item { AlbumHeader(album, compact = false) }
                    when {
                        state.loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = Edge)) }
                        state.failed -> item {
                            Column(Modifier.padding(horizontal = Edge)) {
                                Text("Couldn’t load tracks. Check the music server.", color = Muted)
                                Button(onClick = retry, modifier = Modifier.padding(top = 12.dp)) { Text("Try again") }
                            }
                        }
                        state.songs.isEmpty() -> item { Text("No tracks available", Modifier.padding(Edge), color = Muted) }
                        else -> {
                            item { Label("Tracks", state.songs.size) }
                            itemsIndexed(state.songs, key = { _, track -> track.id }) { index, track ->
                                TrackRow(track, selected == track.id, track.id in library.trackIds,
                                    play, saveTrack, number = index + 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumHeader(album: Album, compact: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Edge),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val size = if (compact) 104.dp else 178.dp
        Box(Modifier.width(size * 1.38f), contentAlignment = Alignment.CenterStart) {
            Vinyl(Modifier.align(Alignment.CenterEnd).size(size * .93f))
            Artwork(album, Modifier.size(size), 14.dp)
        }
        Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
        Heading(album.title)
        Text(listOfNotNull(album.artist, album.year).joinToString("  /  "), color = Muted,
            modifier = Modifier.padding(top = 3.dp), fontSize = 15.sp)
        if (!album.description.isNullOrBlank()) {
            var expanded by rememberSaveable(album.id) { mutableStateOf(false) }
            val collapsed = compact && !expanded
            Text(
                if (collapsed) "About ${album.artist}" else album.description,
                Modifier.padding(top = if (compact) 6.dp else 14.dp)
                    .clickable(onClickLabel = if (expanded) "Collapse" else "Read more") { expanded = !expanded },
                color = if (collapsed) Mint else Muted, fontSize = 13.sp, lineHeight = 18.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun Label(title: String, count: Int? = null, inset: Dp = Edge) {
    Row(Modifier.padding(horizontal = inset, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title.uppercase(), color = Mint, fontSize = 12.sp, letterSpacing = 1.6.sp,
            fontWeight = FontWeight.Bold)
        if (count != null) Text("  $count", color = Muted, fontSize = 12.sp)
        HorizontalDivider(Modifier.padding(start = 14.dp), color = Paper.copy(alpha = .12f))
    }
}

@Composable
private fun TrackRow(
    track: Track, current: Boolean, saved: Boolean,
    play: (Track) -> Unit, save: (Track) -> Unit,
    album: Album? = null, number: Int? = null, inset: Dp = Edge
) {
    Row(
        Modifier.fillMaxWidth().background(if (current) Mint.copy(alpha = .08f) else Color.Transparent)
            .semantics { selected = current }
            .clickable(onClickLabel = if (current) "Toggle playback" else "Play") { play(track) }
            .padding(start = inset, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (number == null) {
            Artwork(album, Modifier.size(48.dp), 8.dp)
            Spacer(Modifier.width(12.dp))
        } else {
            Box(Modifier.width(34.dp)) {
                if (current) WaveMark(Modifier.size(20.dp))
                else Text(number.toString().padStart(2, '0'), color = Muted, fontSize = 14.sp)
            }
        }
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(track.title, color = if (current) Mint else Paper, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(timeLabel(track.durationSeconds * 1000L), fontSize = 13.sp, color = Muted)
        Heart(saved, track.title) { save(track) }
    }
}

@Composable
private fun Heart(saved: Boolean, item: String, toggle: () -> Unit) {
    IconToggleButton(checked = saved, onCheckedChange = { toggle() }) {
        Icon(
            if (saved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            if (saved) "Remove $item from favorites" else "Save $item to favorites",
            tint = if (saved) Mint else Muted
        )
    }
}
