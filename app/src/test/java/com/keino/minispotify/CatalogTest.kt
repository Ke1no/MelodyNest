package com.keino.minispotify

import com.keino.minispotify.data.*
import com.keino.minispotify.ui.MusicState
import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    private val catalog = BundledCatalog.catalog

    @Test fun firstLaunchHasFourAlbumsAndTheirOwnTrackLists() {
        val initial = MusicState()
        assertTrue(initial.bundled)
        assertEquals(listOf("Hexagonal", "Still Fantasy", "Dangerous", "Kite"), initial.albums.map { it.title })
        assertEquals(listOf("Leessang", "Jay Chou", "Michael Jackson", "Stefanie Sun"),
            initial.albums.map { it.artist })
        assertEquals(listOf(1, 2, 3, 4), initial.albums.map { it.courseId })
        assertEquals(listOf(6, 3, 1, 1), initial.albums.map { BundledCatalog.songs(it)?.size })
        assertTrue(validCatalog(catalog.tracks))
        assertEquals(11, catalog.tracks.size)
        for (track in catalog.tracks) {
            assertEquals(catalog.albums.single { it.id == track.albumId }.artist, track.artist)
            assertTrue(courseAudioUrl(requireNotNull(track.audioUrl)))
        }
    }

    @Test fun duplicateIdsAreRejected() {
        val track = catalog.tracks.first()
        assertFalse(validCatalog(listOf(track, track)))
    }

    @Test fun soloPerformerOverridesTheAlbumCredit() {
        val album = Album("course-7", "Blackpink in Your Area", "Blackpink", courseId = 7)
        val solo = CourseSong("Solo", "${COURSE_URL}songs/solo.mp3", "2:57", artist = "Jennie")
        val playlist = CoursePlaylist(7, listOf(solo))
        assertEquals("Jennie", playlist.tracksFor(album).single().artist)
    }

    @Test fun favoriteRoundTripPreservesMetadata() {
        val track = catalog.tracks.first()
        assertEquals(track, Favorite.from(track).track())
    }
}
