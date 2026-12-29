package com.keino.minispotify

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.keino.minispotify.data.Album
import com.keino.minispotify.data.MusicDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UpgradeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val name = "melodynest-migration-test.db"

    @get:Rule val helper = MigrationTestHelper(instrumentation, MusicDatabase::class.java)

    @Test fun upgradePreservesTracksAndPersistsAlbums() = runBlocking {
        val context = instrumentation.targetContext
        helper.createDatabase(name, 1).apply {
            execSQL("INSERT INTO favorites VALUES ('a','b','Song','Artist',9,NULL)")
            close()
        }
        val album = Album("course-2", "Still Fantasy", "Jay Chou", courseId = 2)
        fun database() = Room.databaseBuilder(context, MusicDatabase::class.java, name).build()
        val first = database()
        try {
            val dao = first.favorites()
            assertEquals("Song", dao.observe().first().single().title)
            assertTrue(dao.observeAlbums().first().isEmpty())
            dao.saveAlbum(album)
            dao.saveAlbum(album)
        } finally { first.close() }

        val second = database()
        try {
            val dao = second.favorites()
            assertEquals(listOf(album), dao.observeAlbums().first())
            dao.deleteAlbum(album.id)
            assertTrue(dao.observeAlbums().first().isEmpty())
            assertEquals("a", dao.observe().first().single().id)
        } finally {
            second.close()
            context.deleteDatabase(name)
        }
    }
}
