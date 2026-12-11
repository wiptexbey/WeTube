package dev.PLACEHOLDER.app.data.repository
import dev.PLACEHOLDER.app.model.VideoItem
import java.text.Normalizer
import java.util.Locale
private val marks = Regex("\\p{M}+")
private val punctuation = Regex("[^\\p{L}\\p{N}]+")
private val versionSuffix = Regex("(?i)\\s*[-–]\\s*(?:\\d{4}\\s+)?(?:remaster(?:ed)?|radio edit|single version|album version|official audio|official video|lyrics?|audio version).*${'$'}")
private val versionBracket = Regex("(?i)\\s*[\\[(][^\\])]*(?:remaster|radio edit|single version|album version|official audio|official video|lyrics?|audio only)[^\\])]*[\\])]")
internal fun musicCreatorKey(video: VideoItem): String = normalizeMusicText(video.channel.replace(Regex("(?i)\\s*-\\s*Topic${'$'}|VEVO${'$'}"), ""))
private fun normalizeMusicText(text: String): String = Normalizer.normalize(text.lowercase(Locale.ROOT).replace('ı','i'),Normalizer.Form.NFD)
    .replace(marks, "").replace(punctuation, " ").trim()
fun musicSongKey(video: VideoItem): String {
    val artist=musicCreatorKey(video)
    var title=video.title.replace(versionBracket, "").replace(versionSuffix, "")
    if (title.contains(" - ") && normalizeMusicText(title.substringBefore(" - ")) == artist) title=title.substringAfter(" - ")
    val normalized=normalizeMusicText(title)
    return if (normalized.isBlank()) video.id else "$artist:$normalized"
}
