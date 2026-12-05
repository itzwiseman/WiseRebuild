package com.wiserebuild.app.engine

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipFile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.CRC32

/**
 * Trim is the one engine that rewrites an archive the user already trusts, so these tests pin the
 * three things that matter: the entries that survive are byte-identical, the ones selected are
 * gone, and the source file is never touched.
 */
class ArchiveTrimEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `trim drops a file and a whole directory, keeping the rest byte-identical`() {
        val source = File(tempFolder.root, "source.zip")
        writeZip(
            source,
            listOf(
                "keep.txt" to "keep me".toByteArray(),
                "drop.txt" to "drop me".toByteArray(),
                "dir/a.txt" to "nested a".toByteArray(),
                "dir/sub/b.txt" to "nested b".toByteArray()
            )
        )
        val originalSize = source.length()
        val destination = File(tempFolder.root, "trimmed.zip")

        val result = ArchiveTrimEngine.trim(
            source = source,
            destination = destination,
            removePaths = setOf("drop.txt"),
            removeDirectoryPrefixes = setOf("dir")
        )

        assertEquals(1, result.keptEntries)
        assertEquals(3, result.removedEntries)
        assertEquals(originalSize, source.length())

        val kept = readZip(destination)
        assertEquals(setOf("keep.txt"), kept.keys)
        assertArrayEquals("keep me".toByteArray(), kept["keep.txt"])
    }

    @Test
    fun `trim without a trailing slash on the prefix still drops the subtree`() {
        val source = File(tempFolder.root, "source.zip")
        writeZip(
            source,
            listOf(
                "assets/one.bin" to ByteArray(64) { 1 },
                "assets/deep/two.bin" to ByteArray(64) { 2 },
                "readme.md" to "text".toByteArray()
            )
        )

        val result = ArchiveTrimEngine.trim(
            source = source,
            destination = File(tempFolder.root, "trimmed.zip"),
            removePaths = emptySet(),
            removeDirectoryPrefixes = setOf("assets/")
        )

        assertEquals(1, result.keptEntries)
        assertEquals(setOf("readme.md"), readZip(result.outputFile).keys)
    }

    @Test
    fun `trim refuses to write an empty archive when everything is selected`() {
        val source = File(tempFolder.root, "source.zip")
        writeZip(source, listOf("only.txt" to "x".toByteArray()))

        val thrown = runCatching {
            ArchiveTrimEngine.trim(
                source = source,
                destination = File(tempFolder.root, "trimmed.zip"),
                removePaths = setOf("only.txt")
            )
        }.exceptionOrNull()

        assertTrue(thrown is ArchiveTrimEngine.TrimException)
        assertTrue(File(tempFolder.root, "trimmed.zip").exists().not())
    }

    @Test
    fun `trim preserves stored entries as stored entries`() {
        val source = File(tempFolder.root, "stored.zip")
        val payload = "not compressed".toByteArray()
        val crc = CRC32().apply { update(payload) }.value
        ZipArchiveOutputStream(source).use { out ->
            val entry = ZipArchiveEntry("stored.txt")
            entry.method = java.util.zip.ZipEntry.STORED
            entry.size = payload.size.toLong()
            entry.crc = crc
            out.putArchiveEntry(entry)
            out.write(payload)
            out.closeArchiveEntry()

            val second = ZipArchiveEntry("dropped.txt")
            second.method = java.util.zip.ZipEntry.STORED
            second.size = 1L
            second.crc = CRC32().apply { update(byteArrayOf(7)) }.value
            out.putArchiveEntry(second)
            out.write(byteArrayOf(7))
            out.closeArchiveEntry()
        }

        val result = ArchiveTrimEngine.trim(
            source = source,
            destination = File(tempFolder.root, "trimmed.zip"),
            removePaths = setOf("dropped.txt")
        )

        assertEquals(1, result.keptEntries)
        ZipFile.builder().setFile(result.outputFile).get().use { zip ->
            val entry = zip.entries.toList().single()
            assertEquals(java.util.zip.ZipEntry.STORED, entry.method)
            assertArrayEquals(payload, zip.getInputStream(entry).readBytes())
        }
    }

    private fun writeZip(file: File, entries: List<Pair<String, ByteArray>>) {
        ZipArchiveOutputStream(file).use { out ->
            for ((name, bytes) in entries) {
                val entry = ZipArchiveEntry(name)
                entry.size = bytes.size.toLong()
                entry.method = java.util.zip.ZipEntry.DEFLATED
                out.putArchiveEntry(entry)
                out.write(bytes)
                out.closeArchiveEntry()
            }
        }
    }

    private fun readZip(file: File): Map<String, ByteArray> =
        ZipFile.builder().setFile(file).get().use { zip ->
            zip.entries.toList()
                .filter { !it.isDirectory }
                .associate { it.name to zip.getInputStream(it).readBytes() }
        }
}
