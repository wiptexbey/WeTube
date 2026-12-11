package dev.PLACEHOLDER.app.data.download

import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.MPEGMode
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.MPGLib
import java.io.Closeable
import java.io.OutputStream
import java.nio.ShortBuffer

internal class Mp3Encoder(
    sampleRate: Int,
    private val channels: Int,
    private val output: OutputStream,
) : Closeable {
    private val lame = Lame()
    private val flags = lame.lame_init()
    private val left = IntArray(1152)
    private val right = IntArray(1152)
    private val encoded = ByteArray(9_000)

    init {
        require(channels in 1..2) { "MP3 yalnızca mono veya stereo sesi destekliyor." }
        val gain = GainAnalysis()
        val bits = BitStream()
        val presets = Presets()
        val quantizer = Quantize()
        val quantizerTables = QuantizePVT()
        val reservoir = Reservoir()
        val huffman = Takehiro()
        val vbr = VBRTag()
        val version = Version()
        val tags = ID3Tag()
        val decoder = MPGLib()
        lame.setModules(gain, bits, presets, quantizerTables, quantizer, vbr, version, tags, decoder)
        bits.setModules(gain, decoder, version, vbr)
        tags.setModules(bits, version)
        presets.setModules(lame)
        quantizer.setModules(bits, reservoir, quantizerTables, huffman)
        quantizerTables.setModules(huffman, reservoir, lame.enc.psy)
        reservoir.setModules(bits)
        huffman.setModules(quantizerTables)
        vbr.setModules(lame, bits, version)
        flags.num_channels = channels
        flags.in_samplerate = sampleRate
        flags.mode = if (channels == 1) MPEGMode.MONO else MPEGMode.JOINT_STEREO
        flags.brate = if (channels == 1) 96 else 160
        flags.quality = 5
        flags.bWriteVbrTag = false
        flags.write_id3tag_automatic = false
        flags.findReplayGain = false
        if (lame.lame_init_params(flags) != 0) {
            lame.lame_close(flags)
            throw DownloadFailure("Bu ses örnekleme hızı MP3 için desteklenmiyor.")
        }
    }

    fun encode(samples: ShortBuffer) {
        require(samples.remaining() % channels == 0)
        while (samples.hasRemaining()) {
            val frames = minOf(left.size, samples.remaining() / channels)
            repeat(frames) { index ->
                left[index] = samples.get().toInt() shl 16
                right[index] = if (channels == 2) samples.get().toInt() shl 16 else left[index]
            }
            write(lame.lame_encode_buffer_int(flags, left, right, frames, encoded, 0, encoded.size))
        }
    }

    fun finish() = write(lame.lame_encode_flush(flags, encoded, 0, encoded.size))

    private fun write(count: Int) {
        if (count < 0) throw DownloadFailure("Ses MP3 biçimine dönüştürülemedi.")
        output.write(encoded, 0, count)
    }

    override fun close() {
        lame.lame_close(flags)
    }
}
