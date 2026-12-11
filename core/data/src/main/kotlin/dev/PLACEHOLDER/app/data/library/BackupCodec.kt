package dev.PLACEHOLDER.app.data.library

import dev.PLACEHOLDER.app.model.VideoItem
import java.net.URI
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

data class BackupVideo(val video: VideoItem, val saved: Boolean = false, val watchedAt: Long = 0)
data class BackupFollow(val url: String, val name: String)
data class BackupPlaylist(val id: String, val name: String, val videoIds: List<String>)
data class LibraryBackup(
    val videos: List<BackupVideo> = emptyList(),
    val follows: List<BackupFollow> = emptyList(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val progress: Map<String, Long> = emptyMap(),
)

fun validateOrder(existing: List<String>, requested: List<String>): List<String> {
    require(
        requested.size == existing.size && requested.toSet().size == requested.size &&
            requested.toSet() == existing.toSet(),
    ) { "Sıralama bütün videoları bir kez içermeli." }
    return requested
}

internal fun requirePublicUrl(value: String): String {
    val uri = runCatching {
        URI(value)
    }.getOrElse { throw IllegalArgumentException("Geçersiz bağlantı") }
    val host = uri.host?.lowercase().orEmpty()
    require(
        value.length <= 3000 && uri.scheme == "https" && uri.userInfo == null && uri.port == -1 &&
            (host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be"),
    ) {
        "Yalnızca HTTPS YouTube bağlantıları destekleniyor."
    }
    return value
}

object BackupCodec {
    fun encode(backup: LibraryBackup): String = buildJsonObject {
        put("version", 1)
        put(
            "videos",
            JsonArray(
                backup.videos.map { item ->
                    buildJsonObject {
                        val v = item.video
                        put("id", v.id)
                        put("title", v.title)
                        put("channel", v.channel)
                        put("url", v.url)
                        v.thumbnailUrl?.let { put("thumbnailUrl", it) }
                        put("duration", v.durationSeconds)
                        put("views", v.viewCount)
                        put("saved", item.saved)
                        put("watchedAt", item.watchedAt)
                    }
                },
            ),
        )
        put(
            "follows",
            JsonArray(
                backup.follows.map {
                    buildJsonObject {
                        put("url", it.url)
                        put("name", it.name)
                    }
                },
            ),
        )
        put(
            "playlists",
            JsonArray(
                backup.playlists.map { p ->
                    buildJsonObject {
                        put("id", p.id)
                        put("name", p.name)
                        put("videos", JsonArray(p.videoIds.map(::JsonPrimitive)))
                    }
                },
            ),
        )
        put("progress", JsonObject(backup.progress.mapValues { JsonPrimitive(it.value) }))
    }.toString()

    fun decode(value: String): LibraryBackup = try {
        require(value.length <= 5_000_000) { "Yedek çok büyük." }
        val root = Json.parseToJsonElement(value).jsonObject
        require(root["version"]?.jsonPrimitive?.intOrNull == 1) { "Desteklenmeyen yedek sürümü." }
        require(
            root.keys.all {
                it in setOf("version", "videos", "follows", "playlists", "progress", "localProfile")
            },
        ) { "Desteklenmeyen yedek alanı." }
        root["localProfile"]?.let { value ->
            require(value is JsonObject && value.keys.all { it in setOf("name", "photo") })
            value.text("name", 50)
            value["photo"]?.let { require(it.jsonPrimitive.content.length <= 700_000) }
        }
        fun array(key: String, max: Int): List<JsonObject> {
            val a = root[key] ?: return emptyList()
            require(a is JsonArray && a.size <= max)
            return a.map { it.jsonObject }
        }
        val videos = array("videos", 5000).map { o ->
            val id = o.text("id", 200).also(::requireId)
            val thumbnail = o["thumbnailUrl"]?.jsonPrimitive?.contentOrNull?.also {
                val uri = URI(it)
                require(it.length <= 3000 && uri.scheme == "https" && uri.userInfo == null)
            }
            BackupVideo(
                VideoItem(
                    id,
                    o.text("title", 500),
                    o.text("channel", 200, allowBlank = true),
                    requirePublicUrl(o.text("url", 3000)),
                    thumbnail,
                    o.number("duration", 0).also {
                        require(it >= -1)
                    },
                    o.number("views", -1).also { require(it >= -1) },
                ),
                o["saved"]?.jsonPrimitive?.booleanOrNull ?: false,
                o.number("watchedAt", 0).also {
                    require(it >= 0)
                },
            )
        }
        require(videos.distinctBy { it.video.id }.size == videos.size)
        val ids = videos.map { it.video.id }.toSet()
        val follows = array("follows", 1000).map {
            BackupFollow(requirePublicUrl(it.text("url", 3000)), it.text("name", 200))
        }
        require(follows.distinctBy { it.url }.size == follows.size)
        val playlists = array("playlists", 1000).map { o ->
            val entries = o["videos"] as? JsonArray ?: error("Eksik liste videoları")
            require(entries.size <= 5000)
            val items = entries.map {
                it.jsonPrimitive.content
            }.also { require(it.distinct().size == it.size && it.all(ids::contains)) }
            BackupPlaylist(o.text("id", 200).also(::requireId), o.text("name", 100), items)
        }
        require(playlists.distinctBy { it.id }.size == playlists.size)
        val progressObject = root["progress"]?.jsonObject ?: JsonObject(emptyMap())
        require(progressObject.size <= 5000)
        val progress = progressObject.mapValues { (id, p) ->
            require(id in ids)
            (p.jsonPrimitive.longOrNull ?: error("Geçersiz konum")).also { require(it >= 0) }
        }
        LibraryBackup(videos, follows, playlists, progress)
    } catch (error: Exception) {
        throw IllegalArgumentException(error.message ?: "Geçersiz yedek.", error)
    }

    private fun requireId(id: String) {
        require(id.matches(Regex("[A-Za-z0-9_-]{1,200}")))
    }
    private fun JsonObject.text(key: String, max: Int, allowBlank: Boolean = false): String =
        (this[key]?.jsonPrimitive?.contentOrNull ?: error("Eksik alan: $key")).also {
            require((allowBlank || it.isNotBlank()) && it.length <= max)
        }
    private fun JsonObject.number(key: String, default: Long): Long =
        this[key]?.jsonPrimitive?.longOrNull ?: default
}
