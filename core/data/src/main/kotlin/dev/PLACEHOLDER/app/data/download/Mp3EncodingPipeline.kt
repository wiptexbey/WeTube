package dev.PLACEHOLDER.app.data.download

import java.io.OutputStream
import java.nio.ShortBuffer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel

/** Three reusable PCM blocks overlap decoding and encoding without retaining the song in RAM. */
internal class Mp3EncodingPipeline(scope: CoroutineScope, sampleRate: Int, private val channels: Int, output: OutputStream) {
    init { require(channels in 1..2) }
    private class Block(var samples: ShortArray = ShortArray(4096), var count: Int = 0)
    private val free = Channel<Block>(3).apply { repeat(3) { trySend(Block()) } }
    private val pending = Channel<Block>(2)
    private val writer = scope.async(Dispatchers.Default) {
        Mp3Encoder(sampleRate, channels, output).use { encoder ->
            for (block in pending) {
                try { encoder.encode(ShortBuffer.wrap(block.samples, 0, block.count)) }
                finally { free.trySend(block) }
            }
            encoder.finish()
        }
    }
    suspend fun submit(pcm: ShortBuffer) {
        require(pcm.remaining() % channels == 0)
        val block = free.receive()
        var sent = false
        try {
            block.count = pcm.remaining()
            if (block.samples.size < block.count) block.samples = ShortArray(block.count)
            pcm.get(block.samples, 0, block.count)
            pending.send(block)
            sent = true
        } finally { if (!sent) free.trySend(block) }
    }
    suspend fun finish() { pending.close(); writer.await() }
    fun cancel() { pending.cancel(); writer.cancel(); free.cancel() }
}
