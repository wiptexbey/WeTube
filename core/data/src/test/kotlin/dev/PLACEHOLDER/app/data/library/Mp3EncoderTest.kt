package dev.PLACEHOLDER.app.data.library

import dev.PLACEHOLDER.app.data.download.Mp3Encoder
import java.io.ByteArrayOutputStream
import java.nio.ShortBuffer
import kotlin.math.sin
import org.junit.Assert.assertTrue
import org.junit.Test

class Mp3EncoderTest {
    @Test fun stereoEncodingHandlesManyUnevenPcmBuffers() {
        val output = ByteArrayOutputStream()
        val samples = ShortArray(44_100 * 10 * 2) { index ->
            (sin((index / 2) * 440.0 * 2 * Math.PI / 44_100) * 10_000).toInt().toShort()
        }
        val started = System.nanoTime()
        Mp3Encoder(44_100, 2, output).use { encoder ->
            var offset = 0
            while (offset < samples.size) {
                val count = minOf(2048, samples.size - offset)
                encoder.encode(ShortBuffer.wrap(samples, offset, count))
                offset += count
            }
            encoder.finish()
        }
        val bytes = output.toByteArray()
        println("MP3_10_SECONDS_MS=" + (System.nanoTime() - started) / 1_000_000)
        assertTrue(bytes.size in 190_000..220_000)
    }

    @Test fun encodesPcmAsMpegLayerThreeFrames() {
        val output = ByteArrayOutputStream()
        val pcm = ShortArray(22_050) { index ->
            (sin(index * 440.0 * 2 * Math.PI / 44_100) * 10_000).toInt().toShort()
        }
        Mp3Encoder(44_100, 1, output).use { encoder ->
            encoder.encode(ShortBuffer.wrap(pcm))
            encoder.finish()
        }
        val bytes = output.toByteArray()
        assertTrue(bytes.size > 4_000)
        assertTrue(bytes[0].toInt() and 0xff == 0xff)
        assertTrue(bytes[1].toInt() and 0xe6 == 0xe2)
    }
}
