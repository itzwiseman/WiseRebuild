package com.wiserebuild.app.engine

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.RandomAccessFile
import java.util.zip.CRC32

/**
 * Rescue has one job: turn a file with a dead central directory back into an archive. These tests
 * cut the directory off a real archive and check that what comes back is byte-for-byte what went
 * in, that a corrupted entry is counted rather than silently written, and that garbage fails with
 * a sentence instead of an empty ZIP.
 */
class ArchiveSalvageEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `rescue rebuilds entries after the central directory is truncated`() {
        val source = File(tempFolder.root, "broken.zip")
        val expected = mapOf(
            "first.txt" to "the first entry".toByteArray(),
            "deep/second.bin" to ByteArray(8192) { (it % 199).toByte() }
        )
        writeZip(source, expected)
        truncateCentralDirectory(source)

        val target = File(tempFolder.root, "rescued.zip")
        val result = ArchiveSalvageEngine.salvage(source, target)
        println(
            "salvage: source=${source.length()} recovered=${result.recoveredEntries} " +
                "skipped=${result.skippedEntries} output=${result.bytesWritten}"
        )

        assertEquals(2, result.recoveredEntries)
        val rescued = readZip(target)
        assertEquals(expected.keys, rescued.keys)
        for ((name, bytes) in expected) {
            assertArrayEquals("entry $name differs", bytes, rescued[name])
        }
    }

    @Test
    fun `rescue skips an entry whose stored bytes no longer match their checksum`() {
        val source = File(tempFolder.root, "corrupt.zip")
        val goodBytes = "good entry".toByteArray()
        val storedName = "stored.bin"
        val storedBytes = ByteArray(256) { 3 }
        val storedCrc = CRC32().apply { update(storedBytes) }.value

        ZipArchiveOutputStream(source).use { out ->
            val good = ZipArchiveEntry("good.txt")
            good.size = goodBytes.size.toLong()
            good.method = java.util.zip.ZipEntry.DEFLATED
            out.putArchiveEntry(good)
            out.write(goodBytes)
            out.closeArchiveEntry()

            val stored = ZipArchiveEntry(storedName)
            stored.size = storedBytes.size.toLong()
            stored.crc = storedCrc
            stored.method = java.util.zip.ZipEntry.STORED
            out.putArchiveEntry(stored)
            out.write(storedBytes)
            out.closeArchiveEntry()
        }

        // Flip one byte inside the stored entry's data, which sits right after its local header.
        val dataOffset = storedDataOffset(source, storedName)
        RandomAccessFile(source, "rw").use { raf ->
            raf.seek(dataOffset)
            val original = raf.readByte()
            raf.seek(dataOffset)
            raf.writeByte(original + 1)
        }
        truncateCentralDirectory(source)

        val result = ArchiveSalvageEngine.salvage(source, File(tempFolder.root, "rescued.zip"))

        assertEquals(1, result.recoveredEntries)
        assertTrue(result.skippedEntries >= 1)
        val rescued = readZip(result.outputFile)
        assertEquals(setOf("good.txt"), rescued.keys)
        assertArrayEquals(goodBytes, rescued["good.txt"])
    }

    @Test
    fun `rescue fails with a message when there are no local headers`() {
        val source = File(tempFolder.root, "garbage.bin")
        source.writeBytes(ByteArray(4096) { 0x2A })

        val thrown = runCatching {
            ArchiveSalvageEngine.salvage(source, File(tempFolder.root, "rescued.zip"))
        }.exceptionOrNull()

        assertTrue(thrown is ArchiveSalvageEngine.SalvageException)
        assertTrue(File(tempFolder.root, "rescued.zip").exists().not())
    }

    /** Drops the central directory and the EOCD, leaving only local headers and payloads. */
    private fun truncateCentralDirectory(file: File) {
        val eocdOffset = findEocdOffset(file)
        RandomAccessFile(file, "r").use { raf ->
            raf.seek(eocdOffset + 16)
            val cdOffset = readIntLe(raf)
            RandomAccessFile(file, "rw").use { writer ->
                writer.setLength(cdOffset)
            }
        }
    }

    private fun findEocdOffset(file: File): Long {
        RandomAccessFile(file, "r").use { raf ->
            val length = raf.length()
            val window = minOf(length, 66_000L).toInt()
            val bytes = ByteArray(window)
            raf.seek(length - window)
            raf.readFully(bytes)
            for (index in window - 22 downTo 0) {
                if (bytes[index] == 0x50.toByte() &&
                    bytes[index + 1] == 0x4b.toByte() &&
                    bytes[index + 2] == 0x05.toByte() &&
                    bytes[index + 3] == 0x06.toByte()
                ) {
                    return length - window + index
                }
            }
        }
        error("No EOCD in the fixture archive")
    }

    private fun readIntLe(raf: RandomAccessFile): Long {
        val b0 = raf.read()
        val b1 = raf.read()
        val b2 = raf.read()
        val b3 = raf.read()
        return (b0.toLong() and 0xFF) or
            ((b1.toLong() and 0xFF) shl 8) or
            ((b2.toLong() and 0xFF) shl 16) or
            ((b3.toLong() and 0xFF) shl 24)
    }

    /** Finds a stored entry's data by walking its own local header. */
    private fun storedDataOffset(file: File, entryName: String): Long {
        RandomAccessFile(file, "r").use { raf ->
            var position = 0L
            val header = ByteArray(30)
            while (position + 30 <= raf.length()) {
                raf.seek(position)
                if (raf.read() != 0x50 || raf.read() != 0x4b || raf.read() != 0x03 || raf.read() != 0x04) {
                    position++
                    continue
                }
                raf.seek(position)
                raf.readFully(header)
                val nameLength = (header[26].toInt() and 0xFF) or ((header[27].toInt() and 0xFF) shl 8)
                val extraLength = (header[28].toInt() and 0xFF) or ((header[29].toInt() and 0xFF) shl 8)
                val nameBytes = ByteArray(nameLength)
                raf.seek(position + 30)
                raf.readFully(nameBytes)
                if (String(nameBytes) == entryName) {
                    return position + 30 + nameLength + extraLength
                }
                position += 30 + nameLength + extraLength
            }
        }
        error("Entry $entryName not found")
    }

    private fun writeZip(file: File, entries: Map<String, ByteArray>) {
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
        org.apache.commons.compress.archivers.zip.ZipFile.builder().setFile(file).get().use { zip ->
            zip.entries.toList()
                .filter { !it.isDirectory }
                .associate { it.name to zip.getInputStream(it).readBytes() }
        }
}
