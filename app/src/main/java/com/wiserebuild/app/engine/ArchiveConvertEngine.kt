package com.wiserebuild.app.engine

import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.sevenz.SevenZMethod
import org.apache.commons.compress.archivers.sevenz.SevenZMethodConfiguration
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipFile
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.util.zip.Deflater

/**
 * Converts an archive between container formats by streaming its entries, never by unpacking
 * the whole thing to disk first.
 *
 * The two targets that matter on Android are ZIP and 7z: ZIP opens in every file manager and
 * installer, 7z is what people compress with and then cannot open. TAR is read-only here — it can
 * be a source, never a destination, because an uncompressed tar is what you convert *away* from.
 *
 * Memory ceiling is one buffer. Each entry is read from the source decoder straight into the
 * target encoder, so converting a 6 GB archive costs 256 KB of heap plus the target file.
 */
object ArchiveConvertEngine {

    enum class TargetFormat(val extension: String, val label: String) {
        ZIP("zip", "ZIP"),
        SEVEN_Z("7z", "7z")
    }

    data class ConvertResult(
        val entriesWritten: Int,
        val bytesRead: Long,
        val bytesWritten: Long,
        val outputFile: File
    )

    class ConvertException(message: String, cause: Throwable? = null) : Exception(message, cause)

    private const val BUFFER_BYTES = 256 * 1024

    /** Everything the converter needs to know about an entry, independent of container. */
    private class SourceEntry(
        val name: String,
        val isDirectory: Boolean,
        val size: Long,
        val modifiedMillis: Long
    )

    /** Sequential source: one entry at a time, read through [stream] while it is current. */
    private interface EntrySource : Closeable {
        fun nextEntry(): SourceEntry?
        fun read(buffer: ByteArray): Int
    }

    fun convert(
        source: File,
        sourceFormat: String,
        target: File,
        targetFormat: TargetFormat,
        password: String? = null,
        maxMemoryLimitKb: Int? = null,
        shouldContinue: () -> Boolean = { true },
        onEntry: (index: Int, name: String) -> Unit = { _, _ -> }
    ): ConvertResult {
        require(source.exists()) { "The source archive is missing." }
        if (target.exists()) target.delete()
        target.parentFile?.mkdirs()

        val reader = openSource(source, sourceFormat, password, maxMemoryLimitKb)
        var entries = 0
        var bytesRead = 0L

        try {
            when (targetFormat) {
                TargetFormat.ZIP -> ZipArchiveOutputStream(target).use { out ->
                    out.setUseZip64(org.apache.commons.compress.archivers.zip.Zip64Mode.AsNeeded)
                    out.setLevel(Deflater.DEFAULT_COMPRESSION)
                    reader.use { src ->
                        val buffer = ByteArray(BUFFER_BYTES)
                        while (true) {
                            if (!shouldContinue()) throw ConvertException("Conversion cancelled.")
                            val entry = src.nextEntry() ?: break
                            entries++
                            onEntry(entries, entry.name)

                            val zipEntry = ZipArchiveEntry(entry.name)
                            zipEntry.time = entry.modifiedMillis
                            if (entry.isDirectory) {
                                zipEntry.size = 0L
                                zipEntry.method = java.util.zip.ZipEntry.STORED
                                out.putArchiveEntry(zipEntry)
                                out.closeArchiveEntry()
                                continue
                            }
                            // Size is known from the source header; CRC is not, so the compressor
                            // writes it into the descriptor. The output is a real file, so the
                            // stream can seek back and patch the local header on close.
                            if (entry.size >= 0L) zipEntry.size = entry.size
                            zipEntry.method = java.util.zip.ZipEntry.DEFLATED
                            out.putArchiveEntry(zipEntry)
                            while (true) {
                                if (!shouldContinue()) throw ConvertException("Conversion cancelled.")
                                val read = src.read(buffer)
                                if (read <= 0) break
                                out.write(buffer, 0, read)
                                bytesRead += read
                            }
                            out.closeArchiveEntry()
                        }
                    }
                    out.finish()
                }

                TargetFormat.SEVEN_Z -> SevenZOutputFile(target).use { out ->
                    out.setContentMethods(listOf(SevenZMethodConfiguration(SevenZMethod.LZMA2)))
                    reader.use { src ->
                        val buffer = ByteArray(BUFFER_BYTES)
                        while (true) {
                            if (!shouldContinue()) throw ConvertException("Conversion cancelled.")
                            val entry = src.nextEntry() ?: break
                            entries++
                            onEntry(entries, entry.name)

                            val sevenEntry = SevenZArchiveEntry()
                            sevenEntry.name = entry.name
                            sevenEntry.setLastModifiedDate(java.util.Date(entry.modifiedMillis))
                            if (entry.isDirectory) {
                                sevenEntry.setDirectory(true)
                                sevenEntry.setHasStream(false)
                                out.putArchiveEntry(sevenEntry)
                                out.closeArchiveEntry()
                                continue
                            }
                            if (entry.size < 0L) {
                                // 7z stores the size in its own header, so an entry whose size the
                                // source never declared cannot be written without a temp file.
                                throw ConvertException(
                                    "The source does not declare a size for '${entry.name}', so it cannot be written as 7z."
                                )
                            }
                            sevenEntry.size = entry.size
                            sevenEntry.setHasStream(true)
                            out.putArchiveEntry(sevenEntry)
                            var written = 0L
                            while (true) {
                                if (!shouldContinue()) throw ConvertException("Conversion cancelled.")
                                val read = src.read(buffer)
                                if (read <= 0) break
                                out.write(buffer, 0, read)
                                written += read
                                bytesRead += read
                            }
                            if (written != entry.size) {
                                throw ConvertException(
                                    "'${entry.name}' was ${entry.size} bytes in the header but $written came out of the decoder."
                                )
                            }
                            out.closeArchiveEntry()
                        }
                    }
                    out.finish()
                }
            }
        } catch (e: ConvertException) {
            runCatching { target.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { target.delete() }
            throw ConvertException("Could not convert the archive: ${e.message ?: e.javaClass.simpleName}", e)
        }

        // A conversion that produced nothing is a failure even if no exception was thrown.
        if (!target.exists() || target.length() < 22L) {
            runCatching { target.delete() }
            throw ConvertException("The converted archive came out empty.")
        }

        return ConvertResult(
            entriesWritten = entries,
            bytesRead = bytesRead,
            bytesWritten = target.length(),
            outputFile = target
        )
    }

    private fun openSource(
        source: File,
        format: String,
        password: String?,
        maxMemoryLimitKb: Int?
    ): EntrySource {
        return when (format.uppercase()) {
            "ZIP", "APK" -> ZipSource(source, password)
            "SEVEN_Z", "7Z" -> SevenZSource(source, password, maxMemoryLimitKb)
            "TAR" -> TarSource(source)
            else -> throw ConvertException("$format archives cannot be converted yet.")
        }
    }

    private class ZipSource(source: File, password: String?) : EntrySource {
        private val zip: ZipFile = ZipFile.builder().setFile(source).get()
        private val iterator: Iterator<ZipArchiveEntry> = zip.entries.toList().iterator()
        private var current: ZipArchiveEntry? = null
        private var stream: java.io.InputStream? = null
        override fun nextEntry(): SourceEntry? {
            stream?.close()
            stream = null
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (entry.isDirectory) {
                    current = entry
                    return SourceEntry(entry.name, true, 0L, entry.time.takeIf { it > 0L } ?: 0L)
                }
                if (entry.generalPurposeBit?.usesEncryption() == true || entry.method == 99) {
                    throw ConvertException(
                        "'${entry.name}' is encrypted. Remove the password before converting."
                    )
                }
                current = entry
                stream = zip.getInputStream(entry)
                return SourceEntry(entry.name, false, entry.size, entry.time.takeIf { it > 0L } ?: 0L)
            }
            return null
        }

        override fun read(buffer: ByteArray): Int = stream?.read(buffer) ?: -1

        override fun close() {
            stream?.close()
            zip.close()
        }
    }

    private class SevenZSource(
        source: File,
        password: String?,
        maxMemoryLimitKb: Int?
    ) : EntrySource {
        private val seven: SevenZFile = SevenZFile.builder().apply {
            setFile(source)
            if (!password.isNullOrEmpty()) setPassword(password.toCharArray())
            if (maxMemoryLimitKb != null && maxMemoryLimitKb > 0) setMaxMemoryLimitKb(maxMemoryLimitKb)
        }.get()
        private var currentIsDirectory = false

        override fun nextEntry(): SourceEntry? {
            while (true) {
                val entry = seven.nextEntry ?: return null
                val name = entry.name.replace('\\', '/').trimStart('/')
                if (entry.isDirectory || name.endsWith("/")) {
                    currentIsDirectory = true
                    return SourceEntry(if (name.endsWith("/")) name else "$name/", true, 0L, entry.lastModifiedDate?.time ?: 0L)
                }
                currentIsDirectory = false
                return SourceEntry(name, false, entry.size, entry.lastModifiedDate?.time ?: 0L)
            }
        }

        override fun read(buffer: ByteArray): Int = if (currentIsDirectory) -1 else seven.read(buffer)

        override fun close() {
            runCatching { seven.close() }
        }
    }

    private class TarSource(source: File) : EntrySource {
        private val input = TarArchiveInputStream(FileInputStream(source))
        private var currentIsDirectory = false

        override fun nextEntry(): SourceEntry? {
            while (true) {
                val entry: TarArchiveEntry = input.nextEntry ?: return null
                val name = entry.name.replace('\\', '/').trimStart('/')
                if (name.isEmpty()) continue
                if (entry.isDirectory || name.endsWith("/")) {
                    currentIsDirectory = true
                    return SourceEntry(
                        if (name.endsWith("/")) name else "$name/",
                        true,
                        0L,
                        entry.modTime?.time ?: 0L
                    )
                }
                currentIsDirectory = false
                return SourceEntry(name, false, entry.size, entry.modTime?.time ?: 0L)
            }
        }

        override fun read(buffer: ByteArray): Int = if (currentIsDirectory) -1 else input.read(buffer)

        override fun close() {
            runCatching { input.close() }
        }
    }
}
