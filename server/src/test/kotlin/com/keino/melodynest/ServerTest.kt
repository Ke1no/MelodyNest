package com.keino.melodynest

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.*
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.test.*

class ServerTest {
    @get:Rule val songs = TemporaryFolder()

    @Test fun everyAlbumHasAPlaylist() = testApplication {
        application { musicServer(songs.root) }
        val feed = Json.parseToJsonElement(client.get("/feed").bodyAsText()).jsonArray
        val ids = feed.flatMap { section ->
            section.jsonObject.getValue("albums").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.int }
        }
        val lists = Json.decodeFromString<List<Playlist>>(client.get("/playlists").bodyAsText())
        assertEquals(ids.toSet(), lists.map { it.id }.toSet())
        assertEquals(15, lists.sumOf { it.songs.size })
        for (list in lists) {
            val result = client.get("/playlist/${list.id}")
            assertEquals(list, Json.decodeFromString<Playlist>(result.bodyAsText()))
        }
        assertEquals(HttpStatusCode.NotFound, client.get("/playlist/9999").status)
        assertEquals(HttpStatusCode.BadRequest, client.get("/playlist/x").status)
    }

    @Test fun localAudioSupportsSeekingAndOnlyCatalogFilesAreServed() = testApplication {
        val bytes = ByteArray(512) { it.toByte() }
        songs.newFile("夜的第七章.mp3").writeBytes(bytes)
        songs.newFile("other.mp3").writeBytes(bytes)
        application { musicServer(songs.root) }

        val url = "/songs/夜的第七章.mp3"
        assertEquals(HttpStatusCode.OK, client.head(url).status)
        val response = client.get(url) { header(HttpHeaders.Range, "bytes=200-249") }
        assertEquals(HttpStatusCode.PartialContent, response.status)
        assertEquals("bytes 200-249/512", response.headers[HttpHeaders.ContentRange])
        assertContentEquals(bytes.copyOfRange(200, 250), response.readBytes())
        assertEquals(HttpStatusCode.NotFound, client.get("/songs/other.mp3").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/songs/solo.mp3").status)
    }
}
