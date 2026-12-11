package dev.PLACEHOLDER.app.data.library

import dev.PLACEHOLDER.app.data.download.DownloadTransfer
import dev.PLACEHOLDER.app.data.download.nextDownloadRanges
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketException
import java.net.URL
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadTransferTest {
    @Test fun songSizedFilesUseThirtyTwoVerifiedRangesWithoutCorruption() {
        val bothRanges = CountDownLatch(32)
        val body = media().copyOf(3 * 1024 * 1024)
        val file = transfer(body, serveRanges = true) {
            bothRanges.countDown()
            assertTrue(bothRanges.await(5, TimeUnit.SECONDS))
        }
        assertEquals(0L, bothRanges.count)
        assertArrayEquals(body, file.readBytes())
    }

    @Test fun mediumFilesUseThirtyTwoVerifiedLanesWithoutCorruption() {
        val ready = CountDownLatch(32)
        val body = media().copyOf(8 * 1024 * 1024)
        val file = transfer(body, serveRanges = true) { ready.countDown(); assertTrue(ready.await(5, TimeUnit.SECONDS)) }
        assertEquals(0L, ready.count)
        assertArrayEquals(body, file.readBytes())
    }

    @Test fun thirtyTwoConcurrentRangesProduceTheExactOriginalFile() {
        val ready = CountDownLatch(32)
        val body = ByteArray(96 * 1024 * 1024) { (it * 31 + (it ushr 20)).toByte() }
        "ftyp".toByteArray().copyInto(body, 4)
        val file = transfer(body, serveRanges = true) { ready.countDown(); assertTrue(ready.await(10, TimeUnit.SECONDS)) }
        assertEquals(0L, ready.count)
        assertArrayEquals(body, file.readBytes())
    }

    @Test fun largeDownloadsHaveThirtyTwoBoundedGapFreeLanes() {
        val mib = 1024L * 1024
        assertEquals(32, dev.PLACEHOLDER.app.data.download.downloadLaneCount(3 * mib))
        assertEquals(32, dev.PLACEHOLDER.app.data.download.downloadLaneCount(8 * mib))
        assertEquals(32, dev.PLACEHOLDER.app.data.download.downloadLaneCount(32 * mib))
        assertEquals(32, dev.PLACEHOLDER.app.data.download.downloadLaneCount(128 * mib))
        val ranges = nextDownloadRanges(0, 128 * mib, 32)
        assertEquals(32, ranges.size)
        assertEquals(0L, ranges.first().first)
        assertEquals(128 * mib - 1, ranges.last().last)
        assertTrue(ranges.zipWithNext().all { (a, b) -> a.last + 1 == b.first })
    }

    @get:Rule val temporary = TemporaryFolder()

    @Test fun unknownLengthTrackCanBeReusedAfterItsResponseCompletes() = runBlocking<Unit> {
        val directory = temporary.newFolder()
        val file = directory.resolve("track.part")
        val metadata = directory.resolve("track.json")
        val bytes = media().copyOf(512)
        val requests = AtomicInteger()
        val transfer = DownloadTransfer { uri ->
            object : Response(uri.toURL(), bytes, false, requests, null, null, {}) {
                override fun getContentLengthLong() = -1L
            }
        }
        repeat(2) {
            transfer.fetch("https://media.test/track", file, metadata, "a".repeat(64)) { _, _ -> }
        }
        assertEquals(1, requests.get())
        assertArrayEquals(bytes, file.readBytes())
    }

    @Test fun largeTransfersUseWiderRangesAndOneRequestForSmallTails() {
        val mib = 1024L * 1024
        val total = 19 * mib
        assertEquals(listOf(0L until 3 * mib / 2, 3 * mib / 2 until 3 * mib), nextDownloadRanges(0, 3 * mib))
        assertEquals(listOf(0L until mib), nextDownloadRanges(0, mib))
        assertEquals(
            listOf(0L until 8 * mib, 8 * mib until 16 * mib),
            nextDownloadRanges(0, total),
        )
        assertEquals(listOf(16 * mib until total), nextDownloadRanges(16 * mib, total))
        assertEquals(
            listOf(16 * mib until 24 * mib, 24 * mib until 32 * mib, 32 * mib until 40 * mib),
            nextDownloadRanges(16 * mib, 47 * mib, lanes = 3),
        )
    }

    @Test fun responseCloseFailureKeepsTheCompleteTrack() {
        val directory = temporary.newFolder()
        val file = directory.resolve("track.part")
        val metadata = directory.resolve("track.json")
        val bytes = media().copyOf(512)
        val requests = AtomicInteger()
        val transfer = DownloadTransfer { uri ->
            object : Response(uri.toURL(), bytes, false, requests, null, null, {}) {
                override fun getInputStream(): InputStream = object : ByteArrayInputStream(bytes) {
                    override fun close() { throw SocketException("Connection reset") }
                }
            }
        }
        assertThrows(SocketException::class.java) {
            runBlocking { transfer.fetch("https://media.test/track", file, metadata, "a".repeat(64)) { _, _ -> } }
        }
        runBlocking {
            transfer.fetch("https://media.test/track", file, metadata, "a".repeat(64)) { _, _ -> }
        }
        assertEquals(1, requests.get())
        assertArrayEquals(bytes, file.readBytes())
    }

    @Test fun verifiedRangesRunConcurrentlyAndAssembleInByteOrder() {
        val bothRanges = CountDownLatch(2)
        val body = media()
        val file = transfer(body, serveRanges = true) {
            bothRanges.countDown()
            assertTrue(bothRanges.await(5, TimeUnit.SECONDS))
        }
        assertEquals(0L, bothRanges.count)
        assertArrayEquals(body, file.readBytes())
    }

    @Test fun ignoredRangesFallBackToOneCompleteResponse() {
        val body = media()
        val fullRequests = AtomicInteger()
        val file = transfer(body, serveRanges = false, fullRequests = fullRequests) {
            error("A response that ignored Range must never be read as a file segment")
        }
        assertArrayEquals(body, file.readBytes())
        assertEquals(2, fullRequests.get()) // Probe is closed; fallback opens a fresh full response.
    }

    @Test fun rangeRequestsDoNotCompeteWithAnUnusedFullResponse() = runBlocking<Unit> {
        val body = media().copyOf(3 * 1024 * 1024)
        val closed = java.util.concurrent.atomic.AtomicBoolean(false)
        val directory = temporary.newFolder()
        val file = directory.resolve("track.part")
        val transfer = DownloadTransfer { uri ->
            object : Response(uri.toURL(), body, true, AtomicInteger(), null, null,
                { assertTrue(closed.get()) }) {
                override fun disconnect() {
                    if (getRequestProperty("Range") == null) closed.set(true)
                }
            }
        }
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            transfer.fetch("https://media.test/track", file, directory.resolve("track.json"), "a".repeat(64)) { _, _ -> }
        }
        assertArrayEquals(body, file.readBytes())
    }

    @Test fun successfulPrefixIsRetainedWhenTheSecondRangeFails() {
        val body = media()
        val requested = Collections.synchronizedList(mutableListOf<String>())
        val split = body.size / 2
        val file = transfer(body, serveRanges = true, requested = requested,
            rejectRangeStartingAt = split) {}
        assertArrayEquals(body, file.readBytes())
        assertTrue("bytes=$split-" in requested)
    }

    @Test fun aNewTransferResumesBytesSavedAfterASocketFailure() {
        val body = media().copyOf(512 * 1024)
        val prefix = 64 * 1024
        val directory = temporary.newFolder()
        val file = directory.resolve("track.part")
        val metadata = directory.resolve("track.json")
        val selection = "a".repeat(64)
        val requested = mutableListOf<String>()
        val fullRequests = AtomicInteger()

        assertThrows(SocketException::class.java) {
            runBlocking(Dispatchers.IO) {
                DownloadTransfer { uri ->
                    object : Response(uri.toURL(), body, true, fullRequests, requested, null, {}) {
                        override fun getInputStream(): InputStream = object : InputStream() {
                            private var sent = false
                            override fun read(): Int = error("Expected buffered reads")
                            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                                if (sent) throw SocketException("Connection reset")
                                sent = true
                                body.copyInto(buffer, offset, 0, prefix)
                                return prefix
                            }
                        }
                    }
                }.fetch("https://media.test/file", file, metadata, selection) { _, _ -> }
            }
        }
        assertEquals(prefix.toLong(), file.length())

        runBlocking(Dispatchers.IO) {
            DownloadTransfer { uri ->
                Response(uri.toURL(), body, true, fullRequests, requested, null, {})
            }.fetch("https://media.test/file", file, metadata, selection) { _, _ -> }
        }
        assertEquals(listOf("bytes=$prefix-"), requested)
        assertEquals(1, fullRequests.get())
        assertArrayEquals(body, file.readBytes())
    }

    private fun transfer(
        body: ByteArray,
        serveRanges: Boolean,
        fullRequests: AtomicInteger = AtomicInteger(),
        requested: MutableList<String>? = null,
        rejectRangeStartingAt: Int? = null,
        onRangeRead: () -> Unit,
    ) =
        runBlocking(Dispatchers.IO) {
            val directory = temporary.newFolder()
            DownloadTransfer { uri ->
                Response(uri.toURL(), body, serveRanges, fullRequests, requested,
                    rejectRangeStartingAt, onRangeRead)
            }.fetch(
                "https://media.test/file", directory.resolve("track.part"),
                directory.resolve("track.json"), "a".repeat(64),
            ) { _, _ -> }
        }

    private fun media(): ByteArray = ByteArray(9 * 1024 * 1024) { (it * 31).toByte() }.apply {
        "ftyp".toByteArray().copyInto(this, 4)
    }

    private open class Response(
        url: URL,
        private val bytes: ByteArray,
        private val serveRanges: Boolean,
        private val fullRequests: AtomicInteger,
        private val observed: MutableList<String>?,
        private val rejectRangeStartingAt: Int?,
        private val onRangeRead: () -> Unit,
    ) : HttpURLConnection(url) {
        private val requested = Regex("bytes=(\\d+)-(\\d*)")
        private fun range(): IntRange? = getRequestProperty("Range")
            ?.let(requested::matchEntire)?.destructured?.let { (start, end) ->
                start.toInt()..(end.toIntOrNull() ?: bytes.lastIndex)
            }

        private var responded = false

        override fun getResponseCode(): Int {
            if (!responded) {
                if (range() == null) fullRequests.incrementAndGet()
                getRequestProperty("Range")?.let { observed?.add(it) }
                responded = true
            }
            if (range()?.first == rejectRangeStartingAt && rejectRangeStartingAt != null &&
                getRequestProperty("Range")?.endsWith("-") == false
            ) return 503
            return if (serveRanges && range() != null) 206 else 200
        }
        override fun getContentType() = "video/mp4"
        override fun getContentLengthLong() = bytes.size.toLong()
        override fun getHeaderField(name: String) = when (name) {
            "ETag" -> "\"stable\""
            "Content-Range" -> range()?.let { "bytes ${it.first}-${it.last}/${bytes.size}" }
            else -> null
        }
        override fun getInputStream(): InputStream {
            val range = range() ?: return ByteArrayInputStream(bytes)
            onRangeRead()
            return ByteArrayInputStream(bytes, range.first, range.last - range.first + 1)
        }
        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun connect() = Unit
    }
}
