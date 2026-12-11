package dev.PLACEHOLDER.app.data.download

import dev.PLACEHOLDER.app.model.MP3_DOWNLOAD
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal class DownloadReceipt(private val directory: File, private val key: String, private val quality: Int) {
    private val receipt = directory.resolve("$key.ready")

    fun record(prepared: File) {
        val length = prepared.length()
        require(length > 0 && validName(prepared.name))
        RandomAccessFile(prepared, "rw").use { it.fd.sync() }
        val temporary = directory.resolve("$key.ready.tmp")
        temporary.writeText("$quality\n${prepared.name}\n$length")
        RandomAccessFile(temporary, "rw").use { it.fd.sync() }
        moveDownloadFile(temporary, receipt)
    }

    fun recover(complete: File): File? {
        val lines = try {
            if (!receipt.isFile || receipt.length() !in 1..256) return null
            receipt.readLines()
        } catch (_: IOException) {
            return null
        }
        if (lines.size != 3 || lines[0].toIntOrNull() != quality || !validName(lines[1])) return null
        val length = lines[2].toLongOrNull()?.takeIf { it > 0 } ?: return null
        val prepared = directory.resolve(lines[1])
        val candidate = if (prepared.exists()) prepared else complete
        return candidate.takeIf { it.isFile && it.length() == length }
    }

    fun discard() {
        receipt.delete()
    }

    private fun validName(name: String): Boolean = if (quality == MP3_DOWNLOAD) name == "$key.mp3.part"
    else name == "$key.video.part" || name == "$key.mux.part"
}

internal fun moveDownloadFile(from: File, to: File) {
    Files.move(from.toPath(), to.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
}
