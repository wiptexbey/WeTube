package dev.PLACEHOLDER.app.media

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.text.Cue
import androidx.media3.common.util.Consumer
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleParser
import dev.PLACEHOLDER.app.model.WORD_TIMED_CAPTION_MIME

@UnstableApi
class CaptionParserFactory : SubtitleParser.Factory {
    private val standard = DefaultSubtitleParserFactory()
    override fun supportsFormat(format: Format) = format.sampleMimeType == WORD_TIMED_CAPTION_MIME || standard.supportsFormat(format)
    override fun getCueReplacementBehavior(format: Format) =
        if (format.sampleMimeType == WORD_TIMED_CAPTION_MIME) Format.CUE_REPLACEMENT_BEHAVIOR_REPLACE else standard.getCueReplacementBehavior(format)
    override fun create(format: Format): SubtitleParser =
        if (format.sampleMimeType == WORD_TIMED_CAPTION_MIME) WordTimedParser() else standard.create(format)
}

@UnstableApi
private class WordTimedParser : SubtitleParser {
    override fun getCueReplacementBehavior() = Format.CUE_REPLACEMENT_BEHAVIOR_REPLACE
    override fun parse(data: ByteArray, offset: Int, length: Int, options: SubtitleParser.OutputOptions, output: Consumer<CuesWithTiming>) {
        require(length <= 2 * 1024 * 1024)
        val captions = json3Captions(String(data, offset, length, Charsets.UTF_8))
        val cut = if (options.startTimeUs == C.TIME_UNSET) 0L else options.startTimeUs
        fun emit(caption: TimedCaption, clip: Boolean) {
            val start = if (clip) maxOf(caption.startMs * 1000, cut) else caption.startMs * 1000
            val end = caption.endMs * 1000
            if (end > start) output.accept(CuesWithTiming(listOf(Cue.Builder().setText(caption.text).build()), start, end - start))
        }
        captions.filter { it.endMs * 1000 > cut }.forEach { emit(it, true) }
        if (options.outputAllCues) captions.filter { it.endMs * 1000 <= cut }.forEach { emit(it, false) }
    }
}
