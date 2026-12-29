package com.keino.minispotify.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.*
import com.keino.minispotify.BuildConfig
import com.keino.minispotify.data.Album
import com.keino.minispotify.data.Track
import com.keino.minispotify.data.playerSample

internal val Ink = Color(0xFF0D1515)
internal val Mint = Color(0xFF92E5BE)
internal val Paper = Color(0xFFF3F6EE)
internal val Muted = Color(0xFFA8BCB7)
internal val Edge = 20.dp

private val colors = darkColorScheme(
    primary = Mint, onPrimary = Ink, background = Ink, onBackground = Paper,
    surface = Color(0xFF162221), onSurface = Paper, onSurfaceVariant = Muted,
    secondaryContainer = Color(0xFF254A40), onSecondaryContainer = Mint
)

@Composable
fun MusicApp(model: MusicViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val library by model.library.collectAsStateWithLifecycle()
    val selected by model.selected.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val detail = entry?.destination?.hasRoute<Album>() == true
    val snackbar = remember { SnackbarHostState() }
    val open: (Album) -> Unit = { album -> nav.navigate(album) { launchSingleTop = true } }
    val play: (Track) -> Unit = { track ->
        val album = state.albums.find { it.id == track.albumId }
            ?: library.albums.find { it.id == track.albumId }
        model.play(track, album)
    }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(it, withDismissAction = true, duration = SnackbarDuration.Short)
            model.dismissError()
        }
    }

    MaterialTheme(colorScheme = colors) {
        Scaffold(
            modifier = Modifier.background(Brush.verticalGradient(
                listOf(Color(0xFF1E3833), Ink, Ink), endY = 1100f
            )),
            containerColor = Color.Transparent,
            contentColor = Paper,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                Column(Modifier.navigationBarsPadding().windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))) {
                    PlayerBar(model)
                    if (!detail) {
                        NavigationBar(
                            containerColor = Color(0xFF131F1E),
                            windowInsets = WindowInsets(0)
                        ) {
                            listOf("Feed", "Albums", "Favorites").forEach { label ->
                                val path = label.lowercase()
                                NavigationBarItem(
                                    selected = entry?.destination?.route == path,
                                    onClick = {
                                        nav.navigate(path) {
                                            popUpTo("feed") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        when (path) {
                                            "feed" -> Icon(Icons.Default.Home, null)
                                            "albums" -> RecordIcon()
                                            else -> Icon(Icons.Default.Favorite, null)
                                        }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }
        ) { padding ->
            NavHost(nav, startDestination = "feed", modifier = Modifier.padding(padding).fillMaxSize()) {
                composable("feed") {
                    Column {
                        BrandHeader(state, onRefresh = { model.refresh() },
                            onMock = { model.refresh(mock = true) }, onSample = { play(playerSample) })
                        Feed(state, library, selected, open, play, model::favorite)
                    }
                }
                composable("albums") { AlbumGrid(state.albums, library.albumIds, open) }
                composable("favorites") {
                    Favorites(library, state.albums, selected, open, play, model::favorite)
                }
                composable<Album> {
                    val playlist: PlaylistViewModel = hiltViewModel()
                    val tracks by playlist.state.collectAsStateWithLifecycle()
                    Playlist(
                        playlist.album, tracks, library, selected,
                        back = { if (nav.currentDestination?.hasRoute<Album>() == true) nav.popBackStack() },
                        retry = playlist::retry, saveAlbum = { model.favorite(playlist.album) },
                        play = { model.play(it, playlist.album) }, saveTrack = model::favorite
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandHeader(
    state: MusicState, onRefresh: () -> Unit, onMock: () -> Unit, onSample: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = Edge, end = 6.dp).heightIn(min = 62.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WaveMark(Modifier.size(28.dp))
        Spacer(Modifier.width(9.dp))
        Text("MelodyNest", fontWeight = FontWeight.Bold, fontSize = 21.sp, letterSpacing = (-0.7).sp)
        Spacer(Modifier.weight(1f))
        if (BuildConfig.DEBUG) {
            if (state.loading) {
                CircularProgressIndicator(Modifier.padding(14.dp).size(20.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Refresh albums") }
            }
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Catalog options") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Play test sound (4s)") },
                    onClick = { menu = false; onSample() }
                )
                if (BuildConfig.DEBUG) DropdownMenuItem(
                    text = { Text("Refresh mock API") }, enabled = !state.loading,
                    onClick = { menu = false; onMock() }
                )
            }
        }
    }
}
