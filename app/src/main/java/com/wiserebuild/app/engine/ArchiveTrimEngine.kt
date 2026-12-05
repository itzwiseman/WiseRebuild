package com.wiserebuild.app.engine

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipFile
import org.apache.commons.compress.archivers.zip.ZipShort
import java.io.File

/**
 * Rewrites a ZIP without some of its entries, copying compressed bytes rather than inflating
 * and deflating them again.
 *
 * `addRawArchiveEntry` is the whole trick: each kept entry keeps its original compressed stream,
 * CRC, method and extra fields, so trimming a 4 GB archive costs a copy of the bytes that survive,
 * not a decompress-and-recompress. Encrypted entries copy verbatim too — their AES extra field is
 * carried across, so a password still opens the result.
 *
 * The source is never touched. The caller passes a destination file and replaces nothing.
 */
object ArchiveTrimEngine {

    // Zip64 extended information extra field. The constant in commons-compress is package-private,
    // so the header id is spelled here and compared by value.
    private val ZIP64_HEADER_ID = ZipShort(0x0001)

    data class TrimResult(
        val keptEntries: Int,
        val removedEntries: Int,
        val bytesWritten: Long,
        val outputFile: File
    )

    class TrimException(message: String, cause: Throwable? = null) : Exception(message, cause)

    /**
     * @param removePaths exact entry paths to drop.
     * @param removeDirectoryPrefixes directory paths (with or without a trailing slash) whose
     *   whole subtree should be dropped.
     */
    fun trim(
        source: File,
        destination: File,
        removePaths: Set<String>,
        removeDirectoryPrefixes: Set<String> = emptySet(),
        onProgress: (kept: Int, total: Int) -> Unit = { _, _ -> }
    ): TrimResult {
        require(source.exists()) { "Source archive is missing" }
        destination.parentFile?.mkdirs()
        if (destination.exists()) destination.delete()

        val prefixes = removeDirectoryPrefixes.map { if (it.endsWith("/")) it else "$it/" }

        var kept = 0
        var removed = 0
        var total = 0

        try {
            ZipFile.builder().setFile(source).get().use { zip ->
                val all = zip.entries.toList()
                total = all.size
                ZipArchiveOutputStream(destination).use { out ->
                    for (entry in all) {
                        if (entry.isDirectory && entry.name == "/") continue
                        val drop = entry.name in removePaths || prefixes.any { entry.name.startsWith(it) }
                        if (drop) {
                            removed++
                            continue
                        }

                        val copy = ZipArchiveEntry(entry.name)
                        // ZipArchiveEntry rejects a negative size, and entries that were written
                        // with a data descriptor report -1 until they are read. Leaving the field
                        // at its unknown default lets the output stream decide the framing.
                        if (entry.size >= 0L) copy.size = entry.size
                        copy.compressedSize = entry.compressedSize
                        copy.crc = entry.crc
                        copy.method = entry.method
                        entry.time?.let { copy.time = it }
                        copy.unixMode = entry.unixMode
                        copy.externalAttributes = entry.externalAttributes
                        copy.internalAttributes = entry.internalAttributes
                        copy.generalPurposeBit = entry.generalPurposeBit
                        // Zip64 extras are stripped and rebuilt by the output stream, so copying
                        // one across would state the old sizes twice.
                        entry.extraFields?.forEach { extra ->
                            if (extra.headerId != ZIP64_HEADER_ID) {
                                copy.addExtraField(extra)
                            }
                        }

                        zip.getRawInputStream(entry).use { raw ->
                            out.addRawArchiveEntry(copy, raw)
                        }
                        kept++
                        onProgress(kept, total)
                    }
                    out.finish()
                }
            }
        } catch (e: Exception) {
            runCatching { destination.delete() }
            throw TrimException("Could not rewrite the archive: ${e.message}", e)
        }

        // A trim that removed everything is almost always a selection mistake, and an empty ZIP
        // is not a useful result. Fail loudly instead of writing a 22-byte file.
        if (kept == 0) {
            runCatching { destination.delete() }
            throw TrimException("Nothing left after trimming — every entry was selected.")
        }

        // A trim that lost the archive's tail must not be handed back as a success.
        val written = destination.length()
        if (kept > 0 && written <= 22L) {
            runCatching { destination.delete() }
            throw TrimException("The rewritten archive came out empty.")
        }
        verify(destination, kept)

        return TrimResult(
            keptEntries = kept,
            removedEntries = removed,
            bytesWritten = written,
            outputFile = destination
        )
    }

    /** Reopens the result and confirms the central directory lists exactly what we wrote. */
    private fun verify(file: File, expectedEntries: Int) {
        try {
            ZipFile.builder().setFile(file).get().use { zip ->
                val listed = zip.entries.toList().size
                if (listed != expectedEntries) {
                    throw TrimException("Verification failed: wrote $expectedEntries entries, read back $listed.")
                }
            }
        } catch (e: TrimException) {
            runCatching { file.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { file.delete() }
            throw TrimException("Verification failed: ${e.message}", e)
        }
    }
}
