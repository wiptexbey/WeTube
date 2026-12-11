package dev.PLACEHOLDER.app.data.library

import dev.PLACEHOLDER.app.data.download.Mp3Encoder
import dev.PLACEHOLDER.app.data.download.Mp3EncodingPipeline
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.io.IOException
import java.nio.ShortBuffer
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class Mp3EncodingPipelineTest {
    @Test fun reusableBlocksPreserveAllSamplesAndTheirOrder() = runBlocking {
        val pcm = ShortArray(44_100 * 2) { (sin((it / 2) * 440.0 * 2 * Math.PI / 44_100) * 10_000).toInt().toShort() }
        val expected = ByteArrayOutputStream()
        Mp3Encoder(44_100, 2, expected).use { it.encode(ShortBuffer.wrap(pcm)); it.finish() }
        val output = ByteArrayOutputStream()
        withTimeout(5_000) { coroutineScope {
            val pipeline = Mp3EncodingPipeline(this, 44_100, 2, output)
            try {
                var offset = 0
                while (offset < pcm.size) {
                    val count = minOf(2048, pcm.size - offset)
                    pipeline.submit(ShortBuffer.wrap(pcm, offset, count))
                    offset += count
                }
                pipeline.finish()
            } finally { pipeline.cancel() }
        } }
        assertArrayEquals(expected.toByteArray(), output.toByteArray())
    }
    @Test fun failedOutputCancelsTheProducerInsteadOfHanging() {
        assertThrows(IOException::class.java) {
            runBlocking { withTimeout(5_000) { coroutineScope {
                val target = object : OutputStream() { override fun write(value: Int) { throw IOException("disk full") } }
                val pipeline = Mp3EncodingPipeline(this, 44_100, 2, target)
                try {
                    repeat(1000) { pipeline.submit(ShortBuffer.wrap(ShortArray(2048))) }
                    pipeline.finish()
                } finally { pipeline.cancel() }
            } } }
        }
    }
}
