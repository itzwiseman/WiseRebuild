package com.wiserebuild.app.engine

import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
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

/**
 * Conversion is the engine most likely to be trusted with someone's only copy of an archive, so
 * every direction is checked end to end: entry names, entry bytes, and that a round trip through
 * 7z comes back to the same content it started with.
 */
class ArchiveConvertEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `zip converts to 7z with identical entries`() {
        val source = File(tempFolder.root, "source.zip")
        val expected = mapOf(
            "one.txt" to "first entry".toByteArray(),
            "nested/two.bin" to ByteArray(4096) { (it % 251).toByte() },
            "empty.txt" to ByteArray(0)
        )
        writeZip(source, expected)
        val target = File(tempFolder.root, "converted.7z")

        val result = ArchiveConvertEngine.convert(
            source = source,
            sourceFormat = "ZIP",
            target = target,
            targetFormat = ArchiveConvertEngine.TargetFormat.SEVEN_Z
        )

        assertEquals(3, result.entriesWritten)
        assertTrue(result.bytesWritten > 0L)
        assertContentEquals(expected, read7z(target))
    }

    @Test
    fun `7z converts back to zip with identical entries`() {
        val source = File(tempFolder.root, "source.zip")
        val expected = mapOf(
            "alpha.log" to "alpha".toByteArray(),
            "beta/data.bin" to ByteArray(1024) { (it % 97).toByte() }
        )
        writeZip(source, expected)

        val sevenZ = File(tempFolder.root, "middle.7z")
        ArchiveConvertEngine.convert(
            source = source,
            sourceFormat = "ZIP",
            target = sevenZ,
            targetFormat = ArchiveConvertEngine.TargetFormat.SEVEN_Z
        )

        val backToZip = File(tempFolder.root, "back.zip")
        ArchiveConvertEngine.convert(
            source = sevenZ,
            sourceFormat = "SEVEN_Z",
            target = backToZip,
            targetFormat = ArchiveConvertEngine.TargetFormat.ZIP
        )

        assertContentEquals(expected, readZip(backToZip))
    }

    @Test
    fun `tar converts to zip`() {
        val source = File(tempFolder.root, "source.tar")
        val payload = "tar payload".toByteArray()
        TarArchiveOutputStream(source.outputStream()).use { out ->
            val entry = TarArchiveEntry("inside/note.txt")
            entry.size = payload.size.toLong()
            out.putArchiveEntry(entry)
            out.write(payload)
            out.closeArchiveEntry()
        }

        val target = File(tempFolder.root, "converted.zip")
        val result = ArchiveConvertEngine.convert(
            source = source,
            sourceFormat = "TAR",
            target = target,
            targetFormat = ArchiveConvertEngine.TargetFormat.ZIP
        )

        assertEquals(1, result.entriesWritten)
        assertContentEquals(mapOf("inside/note.txt" to payload), readZip(target))
    }

    @Test
    fun `directory entries survive a zip to 7z conversion`() {
        val source = File(tempFolder.root, "dirs.zip")
        ZipArchiveOutputStream(source).use { out ->
            val dir = ZipArchiveEntry("folder/")
            dir.size = 0L
            dir.method = java.util.zip.ZipEntry.STORED
            out.putArchiveEntry(dir)
            out.closeArchiveEntry()

            val file = ZipArchiveEntry("folder/file.txt")
            val bytes = "inside".toByteArray()
            file.size = bytes.size.toLong()
            file.method = java.util.zip.ZipEntry.DEFLATED
            out.putArchiveEntry(file)
            out.write(bytes)
            out.closeArchiveEntry()
        }

        val target = File(tempFolder.root, "dirs.7z")
        ArchiveConvertEngine.convert(
            source = source,
            sourceFormat = "ZIP",
            target = target,
            targetFormat = ArchiveConvertEngine.TargetFormat.SEVEN_Z
        )

        val names = mutableListOf<String>()
        SevenZFile.builder().setFile(target).get().use { seven ->
            while (true) {
                val entry = seven.nextEntry ?: break
                names.add(entry.name)
                if (!entry.isDirectory) seven.read(ByteArray(entry.size.toInt().coerceAtLeast(1)))
            }
        }

        assertTrue(names.contains("folder/"))
        assertTrue(names.contains("folder/file.txt"))
    }

    private fun assertContentEquals(expected: Map<String, ByteArray>, actual: Map<String, ByteArray>) {
        assertEquals(expected.keys, actual.keys)
        for ((name, bytes) in expected) {
            assertArrayEquals("entry $name differs", bytes, actual[name])
        }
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
        ZipFile.builder().setFile(file).get().use { zip ->
            zip.entries.toList()
                .filter { !it.isDirectory }
                .associate { it.name to zip.getInputStream(it).readBytes() }
        }

    private fun read7z(file: File): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        SevenZFile.builder().setFile(file).get().use { seven ->
            while (true) {
                val entry = seven.nextEntry ?: break
                if (entry.isDirectory) continue
                val bytes = ByteArray(entry.size.toInt())
                var offset = 0
                while (offset < bytes.size) {
                    val read = seven.read(bytes, offset, bytes.size - offset)
                    if (read <= 0) break
                    offset += read
                }
                result[entry.name] = bytes
            }
        }
        return result
    }
}
