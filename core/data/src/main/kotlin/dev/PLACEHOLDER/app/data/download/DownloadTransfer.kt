package dev.PLACEHOLDER.app.data.download

import java.io.File
import java.io.EOFException
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Sidecars contain format fingerprints, entity validators and byte counts, never stream URLs. */
internal class DownloadTransfer(
    private val open: (URI) -> HttpURLConnection = { it.toURL().openConnection() as HttpURLConnection },
) {

    suspend fun fetch(
        url: String,
        file: File,
        metadataFile: File,
        selectionKey: String,
        allowRanges: Boolean = true,
        progress: suspend (Long, Long) -> Unit,
    ): File {
        var metadata = runCatching {
            ResumeMetadata.decode(metadataFile.readText(), selectionKey)
        }.getOrNull()
        if (metadata != null && metadata.downloadedBytes == metadata.totalBytes &&
            file.length() == metadata.totalBytes
        ) {
            if (runCatching { validateHeader(file) }.isSuccess) {
                progress(metadata.totalBytes, metadata.totalBytes)
                return file
            }
            file.delete()
            metadataFile.delete()
            metadata = null
        }
        var offset = metadata?.downloadedBytes ?: 0
        if (metadata?.validator == null || file.length() < offset) {
            metadata = null
            offset = 0
        }
        val connection = connection(url, offset, metadata?.validator)
        try {
            val validator = connection.validator()
            val status = connection.responseCode
            if (status != 200 && status != 206 && status != 416) {
                throw DownloadHttpFailure(status)
            }
            val start = try {
                resumeResponse(
                    offset,
                    status,
                    connection.getHeaderField("Content-Range"),
                    metadata?.validator,
                    validator,
                )
            } catch (_: IllegalArgumentException) {
                // A changed entity cannot be appended to an old partial file. Retry starts cleanly.
                file.delete()
                metadataFile.delete()
                if (offset > 0) {
                    connection.disconnect()
                    return fetch(url, file, metadataFile, selectionKey, false, progress)
                }
                throw DownloadFailure("Medya sunucusu geçersiz bir dosya aralığı gönderdi.")
            }
            val total = if (status ==
                206
            ) {
                connection.getHeaderField("Content-Range").substringAfter('/').toLong()
            } else {
                connection.contentLengthLong
            }
            if (start > 0 && metadata?.totalBytes != total) {
                metadataFile.delete()
                connection.disconnect()
                return fetch(url, file, metadataFile, selectionKey, false, progress)
            }
            if (total != -1L && total !in
                8..20_000_000_000L
            ) {
                throw DownloadFailure("Dosya boyutu doğrulanamıyor veya çok büyük.")
            }
            val mime = connection.contentType?.substringBefore(';')?.lowercase()
            if (mime !in
                listOf(null, "audio/mp4", "video/mp4", "application/mp4", "application/octet-stream")
            ) {
                throw DownloadFailure("Sunucu desteklenen MP4 dosyası döndürmedi.")
            }
            if (start == 0L || total < 0) metadataFile.delete()
            if (allowRanges && validator != null && total - start >= 2 * MIB &&
                !connection.getHeaderField("Accept-Ranges").equals("none", ignoreCase = true)
            ) {
                // Do not leave an unused full-file response competing with range requests.
                connection.disconnect()
                val finished = try {
                    fetchRanges(url, file, metadataFile, selectionKey, validator, start, total, progress)
                    true
                } catch (_: IOException) {
                    false
                } catch (_: DownloadFailure) {
                    false
                }
                if (finished) return file
                return fetch(url, file, metadataFile, selectionKey, false, progress)
            }
            var count = start
            RandomAccessFile(file, "rw").use { output ->
                output.setLength(start)
                output.seek(start)
                fun persist(expectedSize: Long = total) {
                    if (expectedSize < 8) return
                    output.fd.sync()
                    checkpoint(metadataFile, ResumeMetadata(selectionKey, validator, expectedSize, count))
                }
                progress(count, total)
                try {
                    connection.inputStream.use { input ->
                        val buffer = ByteArray(128 * 1024)
                        var lastPersisted = System.nanoTime()
                        var lastProgress = lastPersisted
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            if (count + read > (if (total < 0) 20_000_000_000L else total)) {
                                throw DownloadFailure("Dosya boyutu uyuşmuyor.")
                            }
                            output.write(buffer, 0, read)
                            count += read
                            val now = System.nanoTime()
                            if (now - lastPersisted >= 8_000_000_000L) {
                                persist()
                                lastPersisted = now
                            }
                            if (now - lastProgress >= 1_000_000_000L) {
                                progress(count, total)
                                lastProgress = now
                            }
                        }
                    }
                } catch (interrupted: Exception) {
                    if ((interrupted is IOException || interrupted is CancellationException) &&
                        count > start && (count == total || (validator != null && count < total))
                    ) {
                        runCatching { persist() }.exceptionOrNull()?.let(interrupted::addSuppressed)
                    }
                    throw interrupted
                }
                if (total >= 0 && count !=
                    total
                ) {
                    persist()
                    throw EOFException("Download response was incomplete")
                }
                persist(if (total < 0) count else total)
            }
            try {
                validateHeader(file)
            } catch (invalid: DownloadFailure) {
                file.delete()
                metadataFile.delete()
                throw invalid
            }
            progress(count, count)
            return file
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun fetchRanges(
        url: String,
        file: File,
        metadataFile: File,
        selectionKey: String,
        validator: String,
        start: Long,
        total: Long,
        progress: suspend (Long, Long) -> Unit,
    ) {
        RandomAccessFile(file, "rw").use { output ->
            output.setLength(start)
            var committed = start
            val bytes = AtomicLong(start)
            val reportedAt = AtomicLong(System.nanoTime())
            val buffers = Array(32) { ByteArray(64 * 1024) }
            var maxLanes = 32
            while (committed < total) {
                val lanes = minOf(maxLanes, downloadLaneCount(total - committed))
                val ranges = nextDownloadRanges(committed, total, lanes, chunkBytes = MIB)
                val failures = coroutineScope {
                    ranges.mapIndexed { index, range ->
                        async {
                            try {
                                rangeSlots.withPermit {
                                    copyRange(url, file, range, total, validator, buffers[index]) { count ->
                                        val current = bytes.addAndGet(count)
                                        val previous = reportedAt.get()
                                        val now = System.nanoTime()
                                        if (now - previous >= 1_000_000_000L &&
                                            reportedAt.compareAndSet(previous, now)
                                        ) progress(current, total)
                                    }
                                }
                                null
                            } catch (error: IOException) {
                                error
                            } catch (error: DownloadFailure) {
                                error
                            }
                        }
                    }.awaitAll()
                }
                val failedIndex = failures.indexOfFirst { it != null }
                val verified = if (failedIndex < 0) ranges.last().last + 1 else ranges[failedIndex].first
                if (verified > committed) {
                    if (verified == total) validateHeader(file)
                    output.fd.sync()
                    checkpoint(metadataFile, ResumeMetadata(selectionKey, validator, total, verified))
                    committed = verified
                }
                if (failedIndex >= 0) {
                    output.setLength(committed)
                    val failure = requireNotNull(failures[failedIndex])
                    if (lanes <= 2 || failure is DownloadHttpFailure) throw failure
                    maxLanes = maxOf(2, lanes / 2)
                    bytes.set(committed)
                }
            }
            progress(total, total)
        }
    }

    private suspend fun copyRange(
        url: String,
        file: File,
        range: LongRange,
        total: Long,
        validator: String,
        buffer: ByteArray,
        onBytes: suspend (Long) -> Unit,
    ) {
        val request = connection(url, range.first, validator, range.last)
        try {
            if (request.responseCode in listOf(401, 403)) throw DownloadHttpFailure(request.responseCode)
            if (!matchesDownloadRange(
                    request.responseCode, request.getHeaderField("Content-Range"),
                    request.validator(), range, total, validator,
                )
            ) throw DownloadFailure("Sunucu paralel dosya aralıklarını desteklemiyor.")
            RandomAccessFile(file, "rw").use { output ->
                output.seek(range.first)
                request.inputStream.use { input ->
                    var remaining = range.last - range.first + 1
                    while (remaining > 0) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer, 0, minOf(remaining, buffer.size.toLong()).toInt())
                        if (count < 0) throw IOException("Incomplete download range")
                        output.write(buffer, 0, count)
                        remaining -= count
                        onBytes(count.toLong())
                    }
                    if (input.read() != -1) throw IOException("Download range exceeded")
                }
            }
        } finally {
            request.disconnect()
        }
    }

    private fun checkpoint(file: File, metadata: ResumeMetadata) {
        val temporary = File(file.path + ".tmp")
        temporary.writeText(metadata.encode())
        RandomAccessFile(temporary, "rw").use { it.fd.sync() }
        Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING,
            StandardCopyOption.ATOMIC_MOVE)
    }

    private fun validateHeader(file: File) {
        RandomAccessFile(file, "r").use { input ->
            if (input.length() < 8) throw DownloadFailure("Medya dosyası eksik.")
            input.seek(4)
            val marker = ByteArray(4)
            input.readFully(marker)
            if (!marker.contentEquals(
                    "ftyp".toByteArray(),
                )
            ) {
                throw DownloadFailure("Geçersiz MP4 dosyası.")
            }
        }
    }

    private fun HttpURLConnection.validator(): String? = ResumeMetadata.safeValidator(
        getHeaderField("ETag")?.takeUnless { it.startsWith("W/") }
            ?: getHeaderField("Last-Modified"),
    )

    private fun connection(
        value: String,
        offset: Long,
        validator: String?,
        last: Long? = null,
    ): HttpURLConnection {
        var address = value
        repeat(6) {
            val uri = URI(address)
            if (uri.scheme != "https" || uri.userInfo != null ||
                uri.host == null
            ) {
                throw DownloadFailure("Güvenli medya bağlantısı bulunamadı.")
            }
            val connection = open(uri)
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 20_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("Accept-Encoding", "identity")
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            if ((offset > 0 || last != null) && validator != null) {
                connection.setRequestProperty("Range", "bytes=$offset-${last ?: ""}")
                connection.setRequestProperty("If-Range", validator)
            }
            try {
                if (connection.responseCode in listOf(301, 302, 303, 307, 308)) {
                    address = uri.resolve(connection.getHeaderField("Location") ?: "").toString()
                    connection.disconnect()
                } else {
                    return connection
                }
            } catch (error: Exception) {
                connection.disconnect()
                throw error
            }
        }
        throw DownloadFailure("Çok fazla yönlendirme.")
    }

    companion object {
        private val rangeSlots = Semaphore(32)
    }
}

private const val MIB = 1024L * 1024

internal fun nextDownloadRanges(start: Long, total: Long, lanes: Int = 2, chunkBytes: Long = 8 * MIB): List<LongRange> {
    val batchBytes = minOf(total - start, lanes * chunkBytes)
    val end = start + batchBytes
    if (lanes <= 2 && batchBytes <= 4 * MIB && (start > 0 || batchBytes < 2 * MIB)) return listOf(start until end)
    return List(lanes) { lane ->
        val from = start + batchBytes * lane / lanes
        val until = start + batchBytes * (lane + 1) / lanes
        from until until
    }
}

internal fun matchesDownloadRange(
    status: Int,
    contentRange: String?,
    receivedValidator: String?,
    range: LongRange,
    total: Long,
    expectedValidator: String,
): Boolean = status == 206 && receivedValidator == expectedValidator &&
    contentRange == "bytes ${range.first}-${range.last}/$total"

internal fun downloadLaneCount(bytes: Long): Int = if (bytes >= 2 * MIB) 32 else 1
