package com.keino.minispotify

import com.keino.minispotify.data.*
import com.keino.minispotify.playback.PlaybackState
import com.keino.minispotify.playback.allowedAudio
import org.junit.Assert.*
import org.junit.Test

class PlayerTest {
    @Test fun onlyLocalCourseHttpIsAllowedInDebug() {
        val demo = DemoCatalog.tracks.first()
        val course = demo.copy(albumId = "course-1", audioUrl = "${COURSE_URL}songs/test.mp3")
        assertTrue(allowedAudio(demo, false))
        assertTrue(allowedAudio(demo.copy(audioUrl = "https://example.com/song.mp3"), false))
        assertTrue(allowedAudio(course, true))
        assertFalse(allowedAudio(course, false))
        listOf("file:///music.mp3", "http://example.com/songs/test.mp3", "${COURSE_URL}other/test.mp3",
            "http://10.0.2.2:1234/songs/test.mp3", "bad url").forEach {
            assertFalse(allowedAudio(course.copy(audioUrl = it), true))
        }
    }

    @Test fun unknownDurationAndErrorsCannotBeScrubbed() {
        val state = PlaybackState(seekable = true)
        assertNull(state.seekTarget(120))
        val ready = state.copy(durationMs = 4000)
        assertEquals(0L, ready.seekTarget(-20))
        assertEquals(2350L, ready.seekTarget(2350))
        assertEquals(4000L, ready.seekTarget(7000))
        assertNull(ready.copy(error = "offline").seekTarget(0))
        assertNull(ready.copy(seekable = false).seekTarget(10))
    }

    @Test fun timeLabelsUseElapsedMinutes() {
        assertEquals("0:00", timeLabel(-1))
        assertEquals("0:04", timeLabel(4000))
        assertEquals("3:09", timeLabel(189999))
        assertEquals("62:01", timeLabel(3721000))
    }
}
