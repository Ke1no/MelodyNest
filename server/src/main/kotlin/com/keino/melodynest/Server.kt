package com.keino.melodynest

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.*
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.autohead.AutoHeadResponse
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.partialcontent.PartialContent
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class Song(
    val name: String, val lyric: String, val src: String, val length: String, val artist: String? = null
)

@Serializable
data class Playlist(val id: Int, val songs: List<Song>)

fun main() {
    val songs = File(System.getenv("MELODYNEST_SONGS_DIR") ?: "songs")
    val port = System.getenv("MELODYNEST_PORT")?.toInt() ?: 18080
    embeddedServer(Netty, host = "127.0.0.1", port = port) { musicServer(songs, port) }.start(wait = true)
}

fun Application.musicServer(songs: File, port: Int = 18080) {
    install(ContentNegotiation) { json() }
    install(AutoHeadResponse)
    install(PartialContent)
    fun resource(name: String) = checkNotNull(Playlist::class.java.getResource("/$name")).readText()
    val feed = Json.parseToJsonElement(resource("feed.json"))
    val playlists = Json.decodeFromString<List<Playlist>>(resource("playlists.json")).map { list ->
        list.copy(songs = list.songs.map { it.copy(src = "http://10.0.2.2:$port" + it.src) })
    }
    val byId = playlists.associateBy { it.id }
    // Keep the user's local files outside Gradle resources, jars and APKs.
    val folder = songs.canonicalFile
    val allowed = playlists.flatMap { it.songs }.map { it.src.substringAfterLast('/') }.toSet()
    log.info("Local audio: ${allowed.count { folder.resolve(it).isFile }}/${allowed.size} files available")
    routing {
        get("/") { call.respondText("MelodyNest") }
        get("/feed") { call.respond(feed) }
        get("/playlists") { call.respond(playlists) }
        get("/playlist/{id}") {
            val id = call.parameters["id"]?.toIntOrNull()
                ?: return@get call.respond(HttpStatusCode.BadRequest)
            val playlist = byId[id] ?: return@get call.respond(HttpStatusCode.NotFound)
            call.respond(playlist)
        }
        get("/songs/{file}") {
            val name = call.parameters["file"]?.takeIf { it in allowed }
                ?: return@get call.respond(HttpStatusCode.NotFound)
            val file = folder.resolve(name).canonicalFile
            if (file.parentFile != folder || !file.isFile) return@get call.respond(HttpStatusCode.NotFound)
            call.respondFile(file)
        }
    }
}
