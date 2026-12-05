package com.wiserebuild.app.engine

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipFile
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.util.zip.CRC32
import java.util.zip.Inflater

/**
 * Rebuilds a ZIP from its local file headers when the central directory is gone.
 *
 * This is the failure mode that eats archives: the file is complete, every byte of every entry
 * is on disk, but the directory at the tail was truncated or overwritten, so every library
 * refuses to open it. A local header still sits in front of each entry, so the data is walkable.
 *
 * What survives: stored and deflated entries, with or without a data descriptor, verified against
 * the CRC and size in their own headers. What does not: encrypted entries (no password to test
 * against), entries whose decoder fails, and anything whose checksum disagrees — those are
 * counted, not written, because a rescued archive with silent corruption is worse than none.
 *
 * The source is opened read-only and never modified. Output is a new ZIP.
 */
object ArchiveSalvageEngine {

    data class SalvageResult(
        val recoveredEntries: Int,
        val skippedEntries: Int,
        val bytesWritten: Long,
        val outputFile: File
    )

    class SalvageException(message: String, cause: Throwable? = null) : Exception(message, cause)

    private const val LOCAL_HEADER_SIGNATURE = 0x04034b50
    private const val DATA_DESCRIPTOR_SIGNATURE = 0x08074b50
    private const val MAX_ENTRIES = 20_000
    private const val MAX_NAME_BYTES = 4_096
    private const val MAX_ENTRY_BYTES = 8L * 1024L * 1024L * 1024L
    private const val SCAN_CHUNK = 1 shl 20
    private const val IO_CHUNK = 128 * 1024
    private const val IN_MEMORY_ENTRY_LIMIT = 32L * 1024L * 1024L

    fun salvage(
        source: File,
        destination: File,
        shouldContinue: () -> Boolean = { true },
        onEntry: (index: Int, name: String) -> Unit = { _, _ -> }
    ): SalvageResult {
        require(source.exists()) { "The damaged archive is missing." }
        if (destination.exists()) destination.delete()
        destination.parentFile?.mkdirs()

        var recovered = 0
        var skipped = 0
        var scanPos = 0L
        val scandata = SourceScanner(source)
        val tempEntry = File(destination.parentFile ?: source.parentFile, ".salvage_entry.tmp")

        try {
            ZipArchiveOutputStream(destination).use { out ->
                scandata.use { scanner ->
                    while (recovered + skipped < MAX_ENTRIES) {
                        if (!shouldContinue()) throw SalvageException("Rescue cancelled.")
                        val headerPos = scanner.findHeader(scanPos) ?: break
                        val header = scanner.readHeader(headerPos)
                        if (header == null) {
                            scanPos = headerPos + 4
                            continue
                        }

                        val name = header.name
                        if (name.isBlank() || name.contains("..") || name.startsWith("/")) {
                            skipped++
                            scanPos = headerPos + 4
                            continue
                        }

                        if (header.isEncrypted) {
                            skipped++
                            scanPos = header.dataStart + header.compressedSize.coerceAtLeast(0L).coerceAtLeast(1L)
                            continue
                        }

                        if (header.isDirectory) {
                            val entry = ZipArchiveEntry(if (name.endsWith("/")) name else "$name/")
                            entry.time = header.modifiedMillis
                            entry.size = 0L
                            entry.method = java.util.zip.ZipEntry.STORED
                            out.putArchiveEntry(entry)
                            out.closeArchiveEntry()
                            recovered++
                            onEntry(recovered, name)
                            scanPos = header.dataStart
                            continue
                        }

                        val extracted = when (header.method) {
                            java.util.zip.ZipEntry.STORED -> extractStored(scanner, header, tempEntry, shouldContinue)
                            java.util.zip.ZipEntry.DEFLATED -> extractDeflated(scanner, header, tempEntry, shouldContinue)
                            else -> null
                        }

                        if (extracted == null) {
                            skipped++
                            scanPos = if (header.compressedSize > 0L) {
                                header.dataStart + header.compressedSize
                            } else {
                                header.dataStart + 1
                            }
                            continue
                        }

                        val entry = ZipArchiveEntry(name)
                        entry.time = header.modifiedMillis
                        entry.size = extracted.size
                        entry.crc = extracted.crc
                        entry.method = java.util.zip.ZipEntry.DEFLATED
                        out.putArchiveEntry(entry)
                        if (extracted.inMemory != null) {
                            out.write(extracted.inMemory)
                        } else {
                            extracted.file!!.inputStream().use { input ->
                                val buffer = ByteArray(IO_CHUNK)
                                while (true) {
                                    if (!shouldContinue()) throw SalvageException("Rescue cancelled.")
                                    val read = input.read(buffer)
                                    if (read <= 0) break
                                    out.write(buffer, 0, read)
                                }
                            }
                        }
                        out.closeArchiveEntry()
                        recovered++
                        onEntry(recovered, name)
                        scanPos = extracted.nextScanPosition
                    }
                }
                out.finish()
            }
        } catch (e: SalvageException) {
            runCatching { destination.delete() }
            runCatching { tempEntry.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { destination.delete() }
            runCatching { tempEntry.delete() }
            throw SalvageException("Rescue failed: ${e.message ?: e.javaClass.simpleName}", e)
        } finally {
            runCatching { tempEntry.delete() }
        }

        if (recovered == 0) {
            runCatching { destination.delete() }
            throw SalvageException(
                "No readable entries were found. The local headers are gone too, so there is nothing to rebuild."
            )
        }

        verify(destination, recovered)

        return SalvageResult(
            recoveredEntries = recovered,
            skippedEntries = skipped,
            bytesWritten = destination.length(),
            outputFile = destination
        )
    }

    private class ExtractedEntry(
        val size: Long,
        val crc: Long,
        val inMemory: ByteArray?,
        val file: File?,
        val nextScanPosition: Long
    )

    private fun extractStored(
        scanner: SourceScanner,
        header: LocalHeader,
        spillFile: File,
        shouldContinue: () -> Boolean
    ): ExtractedEntry? {
        val size = header.compressedSize
        if (size <= 0L || size > MAX_ENTRY_BYTES) return null
        if (header.uncompressedSize > 0L && header.uncompressedSize != size) return null

        val crc = CRC32()
        val buffer = ByteArray(IO_CHUNK)
        val inMemory = if (size <= IN_MEMORY_ENTRY_LIMIT) ByteArray(size.toInt()) else null
        var memoryOffset = 0
        if (inMemory == null) spillFile.delete()

        var readTotal = 0L
        var position = header.dataStart
        val output = if (inMemory == null) spillFile.outputStream() else null
        try {
            output?.use { sink ->
                while (readTotal < size) {
                    if (!shouldContinue()) return null
                    val want = minOf(buffer.size.toLong(), size - readTotal).toInt()
                    val read = scanner.readAt(position, buffer, want)
                    if (read <= 0) return null
                    crc.update(buffer, 0, read)
                    sink.write(buffer, 0, read)
                    readTotal += read
                    position += read
                }
            }
            if (inMemory != null) {
                while (readTotal < size) {
                    if (!shouldContinue()) return null
                    val want = minOf(buffer.size.toLong(), size - readTotal).toInt()
                    val read = scanner.readAt(position, buffer, want)
                    if (read <= 0) return null
                    crc.update(buffer, 0, read)
                    System.arraycopy(buffer, 0, inMemory, memoryOffset, read)
                    memoryOffset += read
                    readTotal += read
                    position += read
                }
            }
        } catch (_: Exception) {
            output?.let { runCatching { it.close() } }
            return null
        }

        if (header.crc != 0L && crc.value != header.crc) return null
        return ExtractedEntry(size, crc.value, inMemory, if (inMemory == null) spillFile else null, position)
    }

    private fun extractDeflated(
        scanner: SourceScanner,
        header: LocalHeader,
        spillFile: File,
        shouldContinue: () -> Boolean
    ): ExtractedEntry? {
        val inflater = Inflater(true)
        val compressedBuffer = ByteArray(IO_CHUNK)
        val outputBuffer = ByteArray(IO_CHUNK)
        val crc = CRC32()
        var position = header.dataStart
        var producedTotal = 0L
        var bytesConsumed = 0L

        val inMemory = if (header.uncompressedSize in 1..IN_MEMORY_ENTRY_LIMIT) {
            ByteArray(header.uncompressedSize.toInt())
        } else {
            null
        }
        var memoryOffset = 0
        if (inMemory == null) spillFile.delete()
        val sink = if (inMemory == null) spillFile.outputStream() else null

        try {
            while (true) {
                if (!shouldContinue()) return null
                // The last entry in a file has nothing behind it, so the buffer that fed it is
                // fully consumed by the time its final block ends: needsInput() is true while
                // finished() is also true. Asking for input first made the walk look past the
                // declared compressed size and drop the entry. The end of the stream wins.
                if (inflater.finished()) break
                if (inflater.needsInput()) {
                    if (header.compressedSize > 0L && position >= header.dataStart + header.compressedSize) return null
                    val want = compressedBuffer.size
                    val read = scanner.readAt(position, compressedBuffer, want)
                    if (read <= 0) return null
                    inflater.setInput(compressedBuffer, 0, read)
                    position += read
                }
                val produced = try {
                    inflater.inflate(outputBuffer)
                } catch (_: Exception) {
                    return null
                }
                if (produced > 0) {
                    crc.update(outputBuffer, 0, produced)
                    if (sink != null) {
                        sink.write(outputBuffer, 0, produced)
                    } else {
                        if (memoryOffset + produced > inMemory!!.size) return null
                        System.arraycopy(outputBuffer, 0, inMemory, memoryOffset, produced)
                        memoryOffset += produced
                    }
                    producedTotal += produced
                    if (producedTotal > MAX_ENTRY_BYTES) return null
                    continue
                }
                if (inflater.finished()) break
                if (inflater.needsDictionary()) return null
                if (inflater.needsInput()) continue
                return null
            }
            bytesConsumed = inflater.bytesRead
        } catch (_: Exception) {
            return null
        } finally {
            runCatching { sink?.close() }
            runCatching { inflater.end() }
        }

        if (header.uncompressedSize > 0L && producedTotal != header.uncompressedSize) return null
        if (header.crc != 0L && crc.value != header.crc) return null

        var nextScan = header.dataStart + if (bytesConsumed > 0L) bytesConsumed else header.compressedSize.coerceAtLeast(0L)
        // Step over the data descriptor so the scan does not have to chew through it.
        val descriptorHead = ByteArray(4)
        if (scanner.readAt(nextScan, descriptorHead, 4) == 4) {
            val descriptor = ByteBuffer.wrap(descriptorHead).order(ByteOrder.LITTLE_ENDIAN).int
            if (descriptor == DATA_DESCRIPTOR_SIGNATURE) {
                nextScan += 16L
            } else if (header.flags and 0x0008 != 0) {
                nextScan += 12L
            }
        }

        val materialized = if (inMemory != null) inMemory.copyOf(memoryOffset) else null
        return ExtractedEntry(
            size = producedTotal,
            crc = crc.value,
            inMemory = materialized,
            file = if (materialized == null) spillFile else null,
            nextScanPosition = nextScan.coerceAtMost(scanner.length)
        )
    }

    private fun verify(file: File, expectedEntries: Int) {
        try {
            ZipFile.builder().setFile(file).get().use { zip ->
                val listed = zip.entries.toList().size
                if (listed != expectedEntries) {
                    throw SalvageException("Rescue wrote $expectedEntries entries but read back $listed.")
                }
            }
        } catch (e: SalvageException) {
            runCatching { file.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { file.delete() }
            throw SalvageException("The rescued archive did not read back cleanly: ${e.message}", e)
        }
    }

    private class LocalHeader(
        val name: String,
        val method: Int,
        val flags: Int,
        val crc: Long,
        val compressedSize: Long,
        val uncompressedSize: Long,
        val dataStart: Long,
        val modifiedMillis: Long
    ) {
        val isEncrypted: Boolean get() = flags and 0x0001 != 0
        val isDirectory: Boolean get() = name.endsWith("/")
    }

    /**
     * Cursor over the raw file: finds the next local-header signature without reading the whole
     * archive into memory, and reads entry payloads from arbitrary offsets.
     */
    private class SourceScanner(source: File) : AutoCloseable {
        private val file = RandomAccessFile(source, "r")
        private val channel: FileChannel = file.channel
        val length: Long = channel.size()

        private val window = ByteArray(SCAN_CHUNK)
        private var windowStart = 0L
        private var windowLength = 0

        fun readAt(position: Long, destination: ByteArray, count: Int): Int {
            if (count <= 0) return 0
            val buffer = ByteBuffer.wrap(destination, 0, count)
            var total = 0
            while (buffer.hasRemaining()) {
                val read = channel.read(buffer, position + total)
                if (read <= 0) break
                total += read
            }
            return total
        }

        fun findHeader(from: Long): Long? {
            var position = from.coerceAtLeast(0L)
            while (position + 4 <= length) {
                if (!ensureWindow(position)) return null
                val offsetInWindow = (position - windowStart).toInt()
                var index = offsetInWindow
                val limit = windowLength
                while (index + 4 <= limit) {
                    if (window[index] == 0x50.toByte() &&
                        window[index + 1] == 0x4b.toByte() &&
                        window[index + 2] == 0x03.toByte() &&
                        window[index + 3] == 0x04.toByte()
                    ) {
                        return windowStart + index
                    }
                    index++
                }
                position = windowStart + limit
            }
            return null
        }

        private fun ensureWindow(position: Long): Boolean {
            if (position >= windowStart && position + 4 <= windowStart + windowLength) return true
            val start = position
            if (start >= length) return false
            val count = minOf(SCAN_CHUNK.toLong(), length - start).toInt()
            val read = readAt(start, window, count)
            if (read <= 0) return false
            windowStart = start
            windowLength = read
            return true
        }

        fun readHeader(headerPos: Long): LocalHeader? {
            val fixed = ByteArray(30)
            if (readAt(headerPos, fixed, 30) != 30) return null
            val buffer = ByteBuffer.wrap(fixed).order(ByteOrder.LITTLE_ENDIAN)
            val signature = buffer.int
            if (signature != LOCAL_HEADER_SIGNATURE) return null
            buffer.short // version needed
            val flags = buffer.short.toInt() and 0xFFFF
            val method = buffer.short.toInt() and 0xFFFF
            val modTime = buffer.short.toInt() and 0xFFFF
            val modDate = buffer.short.toInt() and 0xFFFF
            val crc = buffer.int.toLong() and 0xFFFFFFFFL
            val compressed = buffer.int.toLong() and 0xFFFFFFFFL
            val uncompressed = buffer.int.toLong() and 0xFFFFFFFFL
            val nameLength = buffer.short.toInt() and 0xFFFF
            val extraLength = buffer.short.toInt() and 0xFFFF

            if (nameLength == 0 || nameLength > MAX_NAME_BYTES) return null

            val nameBytes = ByteArray(nameLength)
            if (readAt(headerPos + 30, nameBytes, nameLength) != nameLength) return null
            val charset = if (flags and 0x0800 != 0) Charsets.UTF_8 else Charsets.ISO_8859_1
            val name = String(nameBytes, charset).replace('\\', '/').trimStart('/')
            if (name.isEmpty()) return null
            if (name.any { it.code < 0x20 }) return null

            val dataStart = headerPos + 30 + nameLength + extraLength
            if (dataStart > length) return null

            return LocalHeader(
                name = name,
                method = method,
                flags = flags,
                crc = crc,
                compressedSize = if (compressed == 0xFFFFFFFFL) -1L else compressed,
                uncompressedSize = if (uncompressed == 0xFFFFFFFFL) -1L else uncompressed,
                dataStart = dataStart,
                modifiedMillis = dosTimeToMillis(modDate, modTime)
            )
        }

        override fun close() {
            runCatching { channel.close() }
            runCatching { file.close() }
        }
    }

    private fun dosTimeToMillis(dosDate: Int, dosTime: Int): Long {
        if (dosDate == 0) return System.currentTimeMillis()
        val year = ((dosDate shr 9) and 0x7F) + 1980
        val month = ((dosDate shr 5) and 0x0F).coerceIn(1, 12)
        val day = (dosDate and 0x1F).coerceIn(1, 31)
        val hour = (dosTime shr 11) and 0x1F
        val minute = (dosTime shr 5) and 0x3F
        val second = (dosTime and 0x1F) * 2
        return try {
            java.util.Calendar.getInstance().apply {
                clear()
                set(year, month - 1, day, hour, minute, second)
            }.timeInMillis
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }
}
