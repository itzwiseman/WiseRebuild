package com.wiserebuild.app

import com.wiserebuild.app.engine.RebuildCompressEngine
import com.wiserebuild.app.engine.WiseRebuildEngine
import com.wiserebuild.app.engine.SpaceLabEngine
import com.wiserebuild.app.engine.ZipParser
import com.wiserebuild.app.model.ArchiveFormat
import com.wiserebuild.app.model.CompressionSettings
import com.wiserebuild.app.model.CompressionStatus
import com.wiserebuild.app.model.ExtractionStatus
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ExampleUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testZipParserAndRebuildInPlaceExtraction() = runBlocking {
        val root = tempFolder.newFolder("rebuild_test")
        val zipFile = File(root, "test_archive.zip")

        // 1. Create a zip archive with multiple entries
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            val entry1 = ZipEntry("doc1.txt")
            zos.putNextEntry(entry1)
            zos.write("WiseRebuild progressive in-place extractor for mobile".toByteArray())
            zos.closeEntry()

            val entry2 = ZipEntry("nested/doc2.txt")
            zos.putNextEntry(entry2)
            zos.write("Saves up to 50% duplicate disk space during large file unpacks!".toByteArray())
            zos.closeEntry()

            val entry3 = ZipEntry("binary.dat")
            zos.putNextEntry(entry3)
            zos.write(ByteArray(4096) { it.toByte() })
            zos.closeEntry()
        }

        assertTrue(zipFile.exists())
        val initialSize = zipFile.length()
        assertTrue(initialSize > 0)

        // 2. Parse Central Directory
        val entries = ZipParser.parseArchive(zipFile)
        assertEquals(3, entries.size)
        val names = entries.map { it.path }
        assertTrue(names.contains("doc1.txt"))
        assertTrue(names.contains("nested/doc2.txt"))
        assertTrue(names.contains("binary.dat"))

        // 3. Test Storage Summary Calculation
        val summary = SpaceLabEngine.computeArchiveSummary(zipFile, 1024L * 1024L * 100L)
        assertNotNull(summary)
        assertTrue(summary.standardPeakSpaceRequired > summary.rebuildPeakSpaceRequired)
        assertTrue(summary.spaceSavedWithRebuild > 0)

        // 4. Test Rebuild In-Place Reverse Truncation Extraction
        val outputDir = File(root, "extracted_output")
        val progressList = WiseRebuildEngine.extractArchive(zipFile, outputDir, isRebuildMode = true).toList()

        val lastProgress = progressList.last()
        assertEquals(ExtractionStatus.COMPLETED, lastProgress.status)
        assertEquals(3, lastProgress.completedEntries)
        assertTrue(lastProgress.isCrcValid)

        // Verify extracted files exist and match content
        val extractedFile1 = File(outputDir, "doc1.txt")
        assertTrue(extractedFile1.exists())
        assertEquals("WiseRebuild progressive in-place extractor for mobile", extractedFile1.readText())

        val extractedFile2 = File(outputDir, "nested/doc2.txt")
        assertTrue(extractedFile2.exists())
        assertEquals("Saves up to 50% duplicate disk space during large file unpacks!", extractedFile2.readText())

        val extractedFile3 = File(outputDir, "binary.dat")
        assertTrue(extractedFile3.exists())
        assertEquals(4096, extractedFile3.length())

        // In Rebuild mode, the original zip file was truncated down to 0 and deleted
        assertTrue(!zipFile.exists() || zipFile.length() == 0L)
    }

    @Test
    fun testEncryptedZipAndTarInPlaceRoundTrip() = runBlocking {
        val root = tempFolder.newFolder("encrypted_and_tar_test")
        val srcFile1 = File(root, "secret_note.txt").apply {
            writeText("Top secret encrypted payload inside ZipCrypto container!")
        }
        val srcFile2 = File(root, "tar_payload.txt").apply {
            writeText("POSIX UStar TAR reverse block truncation test payload!")
        }

        // 1. Test Password-Protected ZIP Compression & In-Place Extraction
        val encryptedZip = File(root, "encrypted.zip")
        val zipCompressList = RebuildCompressEngine.compressFiles(
            itemsToCompress = listOf(srcFile1),
            targetArchiveFile = encryptedZip,
            settings = CompressionSettings(
                archiveName = "encrypted.zip",
                format = ArchiveFormat.ZIP,
                password = "wiserebuild_password_123"
            )
        ).toList()
        assertEquals(CompressionStatus.COMPLETED, zipCompressList.last().status)
        assertTrue(encryptedZip.exists())

        val parsedEnc = ZipParser.parseArchive(encryptedZip)
        assertEquals(1, parsedEnc.size)
        assertTrue(parsedEnc.first().isEncrypted)

        val encOutDir = File(root, "enc_out")
        val encExtractList = WiseRebuildEngine.extractArchive(
            archiveFile = encryptedZip,
            targetDir = encOutDir,
            isRebuildMode = true,
            password = "wiserebuild_password_123"
        ).toList()
        assertEquals(ExtractionStatus.COMPLETED, encExtractList.last().status)
        assertEquals(
            "Top secret encrypted payload inside ZipCrypto container!",
            File(encOutDir, "secret_note.txt").readText()
        )

        // 2. Test TAR Creation & Reverse 512-byte Block Truncation Extraction
        val tarFile = File(root, "bundle.tar")
        val tarCompressList = RebuildCompressEngine.compressFiles(
            itemsToCompress = listOf(srcFile1, srcFile2),
            targetArchiveFile = tarFile,
            settings = CompressionSettings(
                archiveName = "bundle.tar",
                format = ArchiveFormat.TAR
            )
        ).toList()
        assertEquals(CompressionStatus.COMPLETED, tarCompressList.last().status)
        assertTrue(tarFile.exists())

        val tarOutDir = File(root, "tar_out")
        val tarExtractList = WiseRebuildEngine.extractArchive(
            archiveFile = tarFile,
            targetDir = tarOutDir,
            isRebuildMode = true
        ).toList()
        assertEquals(ExtractionStatus.COMPLETED, tarExtractList.last().status)
        assertEquals(
            "POSIX UStar TAR reverse block truncation test payload!",
            File(tarOutDir, "tar_payload.txt").readText()
        )
        assertTrue(!tarFile.exists() || tarFile.length() == 0L)
    }

    @Test
    fun testFilePreviewAndSingleEntryExtraction() {
        val root = tempFolder.newFolder("preview_test")
        val zipFile = File(root, "preview_archive.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("notes/readme.txt"))
            zos.write("Previewable text inside ZIP".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("bin/header.bin"))
            zos.write(byteArrayOf(0x00, 0x01, 0x02, 0x03, 0x7F, 0x45, 0x4C, 0x46))
            zos.closeEntry()
        }

        val textPreview = com.wiserebuild.app.data.StorageHelper.readZipEntryPreview(zipFile, "notes/readme.txt")
        assertTrue(!textPreview.isBinary)
        assertTrue(textPreview.contentPreview.contains("Previewable text inside ZIP"))

        val binPreview = com.wiserebuild.app.data.StorageHelper.readZipEntryPreview(zipFile, "bin/header.bin")
        assertTrue(binPreview.isBinary)
        assertTrue(binPreview.contentPreview.contains("HEX / ASCII INSPECTOR"))

        val singleOutDir = File(root, "single_out")
        val singleExtracted = com.wiserebuild.app.data.StorageHelper.extractSingleZipEntry(zipFile, "notes/readme.txt", singleOutDir)
        assertNotNull(singleExtracted)
        assertEquals("Previewable text inside ZIP", singleExtracted!!.readText())
    }

    @Test
    fun testExtractedFolderAutoExpansionTargetsExactOutputFolder() = runBlocking {
        val root = tempFolder.newFolder("extracted_folder_selection_test")

        // 1. Existing folder: Demo_Archive_extracted
        val demoDir = File(root, "Demo_Archive_extracted").apply { mkdirs() }
        File(demoDir, "demo.txt").writeText("Previously extracted demo archive")

        // Similar folder name: A (1)_extracted
        val similarDir = File(root, "A (1)_extracted").apply { mkdirs() }
        File(similarDir, "a1.txt").writeText("Previously extracted A (1)")

        // Newly extracted archive: A (10).zip -> A (10)_extracted
        val a10Zip = File(root, "A (10).zip")
        ZipOutputStream(FileOutputStream(a10Zip)).use { zos ->
            zos.putNextEntry(ZipEntry("inside_a10.txt"))
            zos.write("Unpacked from A (10).zip".toByteArray())
            zos.closeEntry()
        }

        val a10Dir = File(root, "A (10)_extracted")
        val progressList = WiseRebuildEngine.extractArchive(
            archiveFile = a10Zip,
            targetDir = a10Dir,
            isRebuildMode = false
        ).toList()
        val finalProgress = progressList.last()
        assertEquals(ExtractionStatus.COMPLETED, finalProgress.status)
        assertTrue(File(a10Dir, "inside_a10.txt").exists())

        val demoEntry = com.wiserebuild.app.data.ExtractedFolderEntry(
            id = "primary:Download/Demo_Archive_extracted",
            name = "Demo_Archive_extracted",
            isSaf = true,
            localFile = demoDir,
            totalSizeBytes = 33L
        )
        val similarEntry = com.wiserebuild.app.data.ExtractedFolderEntry(
            id = "primary:Download/A (1)_extracted",
            name = "A (1)_extracted",
            isSaf = true,
            localFile = similarDir,
            totalSizeBytes = 25L
        )
        val a10Entry = com.wiserebuild.app.data.ExtractedFolderEntry(
            id = "primary:Download/A (10)_extracted",
            name = "A (10)_extracted",
            isSaf = true,
            localFile = a10Dir,
            totalSizeBytes = 24L
        )

        val completedTarget = com.wiserebuild.app.ui.CompletedExtractionTarget(
            completionId = 2L,
            folderDocumentId = "primary:Download/A (10)_extracted",
            canonicalDirPath = a10Dir.canonicalPath,
            absoluteDirPath = a10Dir.absolutePath,
            outputDirectory = finalProgress.outputDirectory,
            folderName = a10Dir.name
        )

        // 2. Before folder-list refresh completes (when only Demo_Archive_extracted and A (1)_extracted are present):
        // Must return null and NEVER fall back to Demo_Archive_extracted (firstOrNull).
        val beforeRefresh = com.wiserebuild.app.ui.screens.resolveTargetExtractedFolder(
            extractedFolders = listOf(demoEntry, similarEntry),
            completedTarget = completedTarget,
            fallbackOutputDirectory = finalProgress.outputDirectory
        )
        org.junit.Assert.assertNull(beforeRefresh)

        // 3. After folder-list refresh completes across all list positions (first, middle, last):
        val listOrderings = listOf(
            listOf(demoEntry, a10Entry),                 // Exact bug report scenario: Demo first, A (10) second
            listOf(demoEntry, a10Entry, similarEntry),   // Target in middle
            listOf(demoEntry, similarEntry, a10Entry),   // Target last
            listOf(a10Entry, demoEntry, similarEntry)    // Target first
        )

        for (folders in listOrderings) {
            val matched = com.wiserebuild.app.ui.screens.resolveTargetExtractedFolder(
                extractedFolders = folders,
                completedTarget = completedTarget,
                fallbackOutputDirectory = finalProgress.outputDirectory
            )
            assertNotNull(matched)
            assertEquals("primary:Download/A (10)_extracted", matched!!.id)
            assertEquals("A (10)_extracted", matched.name)

            assertTrue(com.wiserebuild.app.ui.screens.isExtractedFolderExpanded(a10Entry, matched.id, folders))
            assertEquals(false, com.wiserebuild.app.ui.screens.isExtractedFolderExpanded(demoEntry, matched.id, folders))
            assertEquals(false, com.wiserebuild.app.ui.screens.isExtractedFolderExpanded(similarEntry, matched.id, folders))
        }
    }

    @Test
    fun testAppLanguageAndAccentModels() {
        assertEquals("", com.wiserebuild.app.model.AppLanguage.SYSTEM.tag)
        assertEquals("System Default", com.wiserebuild.app.model.AppLanguage.SYSTEM.label)
        assertEquals("System Default", com.wiserebuild.app.model.AppLanguage.SYSTEM.nativeName)
        assertEquals("en", com.wiserebuild.app.model.AppLanguage.ENGLISH.tag)
        assertEquals("English", com.wiserebuild.app.model.AppLanguage.ENGLISH.label)
        assertEquals("English", com.wiserebuild.app.model.AppLanguage.ENGLISH.nativeName)
        assertEquals("es", com.wiserebuild.app.model.AppLanguage.SPANISH.tag)
        assertEquals("Español", com.wiserebuild.app.model.AppLanguage.SPANISH.nativeName)
        assertEquals("fr", com.wiserebuild.app.model.AppLanguage.FRENCH.tag)
        assertEquals("Français", com.wiserebuild.app.model.AppLanguage.FRENCH.nativeName)
        assertEquals("de", com.wiserebuild.app.model.AppLanguage.GERMAN.tag)
        assertEquals("Deutsch", com.wiserebuild.app.model.AppLanguage.GERMAN.nativeName)
        assertEquals("it", com.wiserebuild.app.model.AppLanguage.ITALIAN.tag)
        assertEquals("Italiano", com.wiserebuild.app.model.AppLanguage.ITALIAN.nativeName)
        assertEquals("pt-BR", com.wiserebuild.app.model.AppLanguage.PORTUGUESE_BR.tag)
        assertEquals("Português (Brasil)", com.wiserebuild.app.model.AppLanguage.PORTUGUESE_BR.nativeName)
        assertEquals("pt-PT", com.wiserebuild.app.model.AppLanguage.PORTUGUESE_PT.tag)
        assertEquals("Português (Portugal)", com.wiserebuild.app.model.AppLanguage.PORTUGUESE_PT.nativeName)
        assertEquals("nl", com.wiserebuild.app.model.AppLanguage.DUTCH.tag)
        assertEquals("Nederlands", com.wiserebuild.app.model.AppLanguage.DUTCH.nativeName)
        assertEquals("ru", com.wiserebuild.app.model.AppLanguage.RUSSIAN.tag)
        assertEquals("Русский", com.wiserebuild.app.model.AppLanguage.RUSSIAN.nativeName)
        assertEquals("uk", com.wiserebuild.app.model.AppLanguage.UKRAINIAN.tag)
        assertEquals("Українська", com.wiserebuild.app.model.AppLanguage.UKRAINIAN.nativeName)
        assertEquals("pl", com.wiserebuild.app.model.AppLanguage.POLISH.tag)
        assertEquals("Polski", com.wiserebuild.app.model.AppLanguage.POLISH.nativeName)
        assertEquals("cs", com.wiserebuild.app.model.AppLanguage.CZECH.tag)
        assertEquals("Čeština", com.wiserebuild.app.model.AppLanguage.CZECH.nativeName)
        assertEquals("ro", com.wiserebuild.app.model.AppLanguage.ROMANIAN.tag)
        assertEquals("Română", com.wiserebuild.app.model.AppLanguage.ROMANIAN.nativeName)
        assertEquals("hu", com.wiserebuild.app.model.AppLanguage.HUNGARIAN.tag)
        assertEquals("Magyar", com.wiserebuild.app.model.AppLanguage.HUNGARIAN.nativeName)
        assertEquals("el", com.wiserebuild.app.model.AppLanguage.GREEK.tag)
        assertEquals("Ελληνικά", com.wiserebuild.app.model.AppLanguage.GREEK.nativeName)
        assertEquals("tr", com.wiserebuild.app.model.AppLanguage.TURKISH.tag)
        assertEquals("Türkçe", com.wiserebuild.app.model.AppLanguage.TURKISH.nativeName)
        assertEquals("ja", com.wiserebuild.app.model.AppLanguage.JAPANESE.tag)
        assertEquals("日本語", com.wiserebuild.app.model.AppLanguage.JAPANESE.nativeName)
        assertEquals("ko", com.wiserebuild.app.model.AppLanguage.KOREAN.tag)
        assertEquals("한국어", com.wiserebuild.app.model.AppLanguage.KOREAN.nativeName)
        assertEquals("zh-CN", com.wiserebuild.app.model.AppLanguage.CHINESE_SIMPLIFIED.tag)
        assertEquals("简体中文", com.wiserebuild.app.model.AppLanguage.CHINESE_SIMPLIFIED.nativeName)
        assertEquals("zh-TW", com.wiserebuild.app.model.AppLanguage.CHINESE_TRADITIONAL.tag)
        assertEquals("繁體中文", com.wiserebuild.app.model.AppLanguage.CHINESE_TRADITIONAL.nativeName)
        assertEquals("id", com.wiserebuild.app.model.AppLanguage.INDONESIAN.tag)
        assertEquals("Bahasa Indonesia", com.wiserebuild.app.model.AppLanguage.INDONESIAN.nativeName)
        assertEquals("ms", com.wiserebuild.app.model.AppLanguage.MALAY.tag)
        assertEquals("Bahasa Melayu", com.wiserebuild.app.model.AppLanguage.MALAY.nativeName)
        assertEquals("vi", com.wiserebuild.app.model.AppLanguage.VIETNAMESE.tag)
        assertEquals("Tiếng Việt", com.wiserebuild.app.model.AppLanguage.VIETNAMESE.nativeName)
        assertEquals("th", com.wiserebuild.app.model.AppLanguage.THAI.tag)
        assertEquals("ไทย", com.wiserebuild.app.model.AppLanguage.THAI.nativeName)
        assertEquals("fil", com.wiserebuild.app.model.AppLanguage.FILIPINO.tag)
        assertEquals("Filipino", com.wiserebuild.app.model.AppLanguage.FILIPINO.nativeName)
        assertEquals("ar", com.wiserebuild.app.model.AppLanguage.ARABIC.tag)
        assertEquals("العربية", com.wiserebuild.app.model.AppLanguage.ARABIC.nativeName)
        assertTrue(com.wiserebuild.app.model.AppLanguage.ARABIC.isRtl)
        assertEquals("he", com.wiserebuild.app.model.AppLanguage.HEBREW.tag)
        assertEquals("עברית", com.wiserebuild.app.model.AppLanguage.HEBREW.nativeName)
        assertTrue(com.wiserebuild.app.model.AppLanguage.HEBREW.isRtl)
        assertEquals("fa", com.wiserebuild.app.model.AppLanguage.PERSIAN.tag)
        assertEquals("فارسی", com.wiserebuild.app.model.AppLanguage.PERSIAN.nativeName)
        assertTrue(com.wiserebuild.app.model.AppLanguage.PERSIAN.isRtl)
        assertEquals("sv", com.wiserebuild.app.model.AppLanguage.SWEDISH.tag)
        assertEquals("Svenska", com.wiserebuild.app.model.AppLanguage.SWEDISH.nativeName)
        assertEquals("da", com.wiserebuild.app.model.AppLanguage.DANISH.tag)
        assertEquals("Dansk", com.wiserebuild.app.model.AppLanguage.DANISH.nativeName)
        assertEquals("nb", com.wiserebuild.app.model.AppLanguage.NORWEGIAN_BOKMAL.tag)
        assertEquals("Norsk bokmål", com.wiserebuild.app.model.AppLanguage.NORWEGIAN_BOKMAL.nativeName)
        assertEquals("fi", com.wiserebuild.app.model.AppLanguage.FINNISH.tag)
        assertEquals("Suomi", com.wiserebuild.app.model.AppLanguage.FINNISH.nativeName)
        assertEquals(false, com.wiserebuild.app.model.AppLanguage.ENGLISH.isRtl)

        assertEquals(com.wiserebuild.app.model.AppLanguage.SYSTEM, com.wiserebuild.app.model.AppLanguage.fromSavedValue(null))
        assertEquals(com.wiserebuild.app.model.AppLanguage.SYSTEM, com.wiserebuild.app.model.AppLanguage.fromSavedValue(""))
        assertEquals(com.wiserebuild.app.model.AppLanguage.SYSTEM, com.wiserebuild.app.model.AppLanguage.fromSavedValue("SYSTEM"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.ENGLISH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("ENGLISH"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.ENGLISH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("en"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.ENGLISH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("en-US"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.SPANISH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("es-ES"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.FRENCH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("fr-FR"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.GERMAN, com.wiserebuild.app.model.AppLanguage.fromSavedValue("de-DE"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.ITALIAN, com.wiserebuild.app.model.AppLanguage.fromSavedValue("it-IT"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.PORTUGUESE_BR, com.wiserebuild.app.model.AppLanguage.fromSavedValue("pt-BR"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.PORTUGUESE_BR, com.wiserebuild.app.model.AppLanguage.fromSavedValue("pt_BR"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.PORTUGUESE_BR, com.wiserebuild.app.model.AppLanguage.fromSavedValue("pt"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.PORTUGUESE_PT, com.wiserebuild.app.model.AppLanguage.fromSavedValue("pt-PT"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.PORTUGUESE_PT, com.wiserebuild.app.model.AppLanguage.fromSavedValue("pt_PT"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.PORTUGUESE_PT, com.wiserebuild.app.model.AppLanguage.fromSavedValue("pt-AO"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.PORTUGUESE_PT, com.wiserebuild.app.model.AppLanguage.fromSavedValue("pt-MZ"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.DUTCH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("nl-NL"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.RUSSIAN, com.wiserebuild.app.model.AppLanguage.fromSavedValue("ru-RU"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.UKRAINIAN, com.wiserebuild.app.model.AppLanguage.fromSavedValue("uk-UA"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.POLISH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("pl-PL"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.CZECH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("cs-CZ"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.ROMANIAN, com.wiserebuild.app.model.AppLanguage.fromSavedValue("ro-RO"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.HUNGARIAN, com.wiserebuild.app.model.AppLanguage.fromSavedValue("hu-HU"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.GREEK, com.wiserebuild.app.model.AppLanguage.fromSavedValue("el-GR"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.TURKISH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("tr-TR"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.JAPANESE, com.wiserebuild.app.model.AppLanguage.fromSavedValue("ja-JP"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.KOREAN, com.wiserebuild.app.model.AppLanguage.fromSavedValue("ko-KR"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.CHINESE_SIMPLIFIED, com.wiserebuild.app.model.AppLanguage.fromSavedValue("zh-CN"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.CHINESE_SIMPLIFIED, com.wiserebuild.app.model.AppLanguage.fromSavedValue("zh-Hans-CN"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.CHINESE_SIMPLIFIED, com.wiserebuild.app.model.AppLanguage.fromSavedValue("zh-Hans-SG"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.CHINESE_SIMPLIFIED, com.wiserebuild.app.model.AppLanguage.fromSavedValue("zh"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.CHINESE_TRADITIONAL, com.wiserebuild.app.model.AppLanguage.fromSavedValue("zh-TW"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.CHINESE_TRADITIONAL, com.wiserebuild.app.model.AppLanguage.fromSavedValue("zh-Hant-TW"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.CHINESE_TRADITIONAL, com.wiserebuild.app.model.AppLanguage.fromSavedValue("zh-Hant-HK"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.CHINESE_TRADITIONAL, com.wiserebuild.app.model.AppLanguage.fromSavedValue("zh-HK"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.CHINESE_TRADITIONAL, com.wiserebuild.app.model.AppLanguage.fromSavedValue("zh-MO"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.INDONESIAN, com.wiserebuild.app.model.AppLanguage.fromSavedValue("id-ID"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.INDONESIAN, com.wiserebuild.app.model.AppLanguage.fromSavedValue("in-ID"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.MALAY, com.wiserebuild.app.model.AppLanguage.fromSavedValue("ms-MY"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.VIETNAMESE, com.wiserebuild.app.model.AppLanguage.fromSavedValue("vi-VN"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.THAI, com.wiserebuild.app.model.AppLanguage.fromSavedValue("th-TH"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.FILIPINO, com.wiserebuild.app.model.AppLanguage.fromSavedValue("fil-PH"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.FILIPINO, com.wiserebuild.app.model.AppLanguage.fromSavedValue("tl-PH"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.ARABIC, com.wiserebuild.app.model.AppLanguage.fromSavedValue("ar-SA"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.HEBREW, com.wiserebuild.app.model.AppLanguage.fromSavedValue("he-IL"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.HEBREW, com.wiserebuild.app.model.AppLanguage.fromSavedValue("iw-IL"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.PERSIAN, com.wiserebuild.app.model.AppLanguage.fromSavedValue("fa-IR"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.SWEDISH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("sv-SE"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.DANISH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("da-DK"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.NORWEGIAN_BOKMAL, com.wiserebuild.app.model.AppLanguage.fromSavedValue("nb-NO"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.NORWEGIAN_BOKMAL, com.wiserebuild.app.model.AppLanguage.fromSavedValue("no-NO"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.NORWEGIAN_BOKMAL, com.wiserebuild.app.model.AppLanguage.fromSavedValue("nn-NO"))
        assertEquals(com.wiserebuild.app.model.AppLanguage.FINNISH, com.wiserebuild.app.model.AppLanguage.fromSavedValue("fi-FI"))

        // Unsupported languages return null from matchSupportedLanguage
        org.junit.Assert.assertNull(com.wiserebuild.app.model.AppLanguage.matchSupportedLanguage("hi-IN"))
        org.junit.Assert.assertNull(com.wiserebuild.app.model.AppLanguage.matchSupportedLanguage("sw-KE"))
        org.junit.Assert.assertNull(com.wiserebuild.app.model.AppLanguage.matchSupportedLanguage("bn-BD"))
        org.junit.Assert.assertNull(com.wiserebuild.app.model.AppLanguage.matchSupportedLanguage(""))
        org.junit.Assert.assertNull(com.wiserebuild.app.model.AppLanguage.matchSupportedLanguage(null))

        // Picker list visibility when device language is supported vs unsupported
        assertEquals(33, com.wiserebuild.app.model.AppLanguage.filterByQuery("", includeSystemDefault = true).size)
        assertEquals(32, com.wiserebuild.app.model.AppLanguage.filterByQuery("", includeSystemDefault = false).size)
        assertEquals(
            false,
            com.wiserebuild.app.model.AppLanguage.filterByQuery("", includeSystemDefault = false)
                .contains(com.wiserebuild.app.model.AppLanguage.SYSTEM)
        )
        assertTrue(
            com.wiserebuild.app.model.AppLanguage.filterByQuery("system", includeSystemDefault = false).isEmpty()
        )

        // Default language resolution & manual selection preservation
        // 1. Fresh install with supported device language -> SYSTEM
        assertEquals(
            com.wiserebuild.app.model.AppLanguage.SYSTEM,
            com.wiserebuild.app.data.LanguageHelper.resolveEffectiveLanguageForState(
                hasUserSavedPreference = false,
                savedPreferenceRaw = null,
                systemLanguageTag = "es-MX"
            )
        )
        // 2. Fresh install with unsupported device language -> ENGLISH
        assertEquals(
            com.wiserebuild.app.model.AppLanguage.ENGLISH,
            com.wiserebuild.app.data.LanguageHelper.resolveEffectiveLanguageForState(
                hasUserSavedPreference = false,
                savedPreferenceRaw = null,
                systemLanguageTag = "hi-IN"
            )
        )
        // 3. Device language later becomes supported (without manual override) -> SYSTEM available & active
        assertEquals(
            com.wiserebuild.app.model.AppLanguage.SYSTEM,
            com.wiserebuild.app.data.LanguageHelper.resolveEffectiveLanguageForState(
                hasUserSavedPreference = false,
                savedPreferenceRaw = null,
                systemLanguageTag = "ja-JP"
            )
        )
        // 4. Existing user's manually selected language is NEVER overridden (whether device is supported or unsupported)
        assertEquals(
            com.wiserebuild.app.model.AppLanguage.SPANISH,
            com.wiserebuild.app.data.LanguageHelper.resolveEffectiveLanguageForState(
                hasUserSavedPreference = true,
                savedPreferenceRaw = "SPANISH",
                systemLanguageTag = "hi-IN"
            )
        )
        assertEquals(
            com.wiserebuild.app.model.AppLanguage.SPANISH,
            com.wiserebuild.app.data.LanguageHelper.resolveEffectiveLanguageForState(
                hasUserSavedPreference = true,
                savedPreferenceRaw = "SPANISH",
                systemLanguageTag = "de-DE"
            )
        )
        assertEquals(
            com.wiserebuild.app.model.AppLanguage.ENGLISH,
            com.wiserebuild.app.data.LanguageHelper.resolveEffectiveLanguageForState(
                hasUserSavedPreference = true,
                savedPreferenceRaw = "ENGLISH",
                systemLanguageTag = "fr-FR"
            )
        )
        // 5. User who selected SYSTEM falls back to ENGLISH if device becomes unsupported, and returns to SYSTEM when supported
        assertEquals(
            com.wiserebuild.app.model.AppLanguage.ENGLISH,
            com.wiserebuild.app.data.LanguageHelper.resolveEffectiveLanguageForState(
                hasUserSavedPreference = true,
                savedPreferenceRaw = "SYSTEM",
                systemLanguageTag = "hi-IN"
            )
        )
        assertEquals(
            com.wiserebuild.app.model.AppLanguage.SYSTEM,
            com.wiserebuild.app.data.LanguageHelper.resolveEffectiveLanguageForState(
                hasUserSavedPreference = true,
                savedPreferenceRaw = "SYSTEM",
                systemLanguageTag = "pt-PT"
            )
        )

        // LanguageHelper testing override hook verification
        try {
            com.wiserebuild.app.data.LanguageHelper.systemLanguageTagOverrideForTesting = "hi-IN"
            assertEquals(false, com.wiserebuild.app.data.LanguageHelper.isDeviceLanguageSupported())
            com.wiserebuild.app.data.LanguageHelper.systemLanguageTagOverrideForTesting = "zh-Hant-HK"
            assertTrue(com.wiserebuild.app.data.LanguageHelper.isDeviceLanguageSupported())
            assertEquals(
                com.wiserebuild.app.model.AppLanguage.CHINESE_TRADITIONAL,
                com.wiserebuild.app.data.LanguageHelper.matchDeviceSystemLanguage()
            )
        } finally {
            com.wiserebuild.app.data.LanguageHelper.systemLanguageTagOverrideForTesting = null
        }

        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.ENGLISH),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("english")
        )
        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.SPANISH),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("español")
        )
        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.JAPANESE),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("日本語")
        )
        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.KOREAN),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("한국어")
        )
        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.CHINESE_SIMPLIFIED),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("简体中文")
        )
        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.CHINESE_TRADITIONAL),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("繁體中文")
        )
        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.ARABIC),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("العربية")
        )
        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.HEBREW),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("עברית")
        )
        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.PERSIAN),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("فارسی")
        )
        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.NORWEGIAN_BOKMAL),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("Norsk bokmål")
        )
        assertEquals(
            listOf(com.wiserebuild.app.model.AppLanguage.SYSTEM),
            com.wiserebuild.app.model.AppLanguage.filterByQuery("system")
        )
        assertTrue(com.wiserebuild.app.model.AppLanguage.filterByQuery("nonexistent_lang").isEmpty())

        assertEquals("Blue", com.wiserebuild.app.model.AppAccentPalette.OCEAN.label)
        assertEquals("Hyper blue", com.wiserebuild.app.model.AppAccentPalette.OCEAN.subtitle)
        assertEquals("Signature green", com.wiserebuild.app.model.AppAccentPalette.EMERALD.subtitle)
        assertEquals("Signal", com.wiserebuild.app.model.AppAccentPalette.SIGNAL.label)
        assertEquals("Bench lime", com.wiserebuild.app.model.AppAccentPalette.SIGNAL.subtitle)
    }

    @Test
    fun testAllLocaleStringsCompleteAndPlaceholdersMatch() {
        val resRoot = listOf(
            File("src/main/res"),
            File("app/src/main/res")
        ).firstOrNull { it.exists() }
        assertNotNull("Could not locate src/main/res directory", resRoot)

        fun parseStringMap(file: File): Map<String, String> {
            assertTrue("Missing file: ${file.path}", file.exists())
            val doc = javax.xml.parsers.DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(file)
            val nodes = doc.getElementsByTagName("string")
            val result = linkedMapOf<String, String>()
            for (i in 0 until nodes.length) {
                val elem = nodes.item(i) as org.w3c.dom.Element
                val key = elem.getAttribute("name")
                val value = elem.textContent
                result[key] = value
            }
            return result
        }

        val placeholderRegex = Regex("""%(\d+\$[sd]|%)""")
        fun extractPlaceholders(text: String): Set<String> =
            placeholderRegex.findAll(text).map { it.value }.toSet()

        val baseMap = parseStringMap(File(resRoot!!, "values/strings.xml"))
        assertTrue("Expected >380 strings in base strings.xml", baseMap.size > 380)

        val locales = listOf(
            "values-es",
            "values-fr",
            "values-de",
            "values-it",
            "values-pt-rBR",
            "values-pt-rPT",
            "values-nl",
            "values-ru",
            "values-uk",
            "values-pl",
            "values-cs",
            "values-ro",
            "values-hu",
            "values-el",
            "values-tr",
            "values-ja",
            "values-ko",
            "values-zh-rCN",
            "values-zh-rTW",
            "values-in",
            "values-ms",
            "values-vi",
            "values-th",
            "values-b+fil",
            "values-tl",
            "values-ar",
            "values-iw",
            "values-fa",
            "values-sv",
            "values-da",
            "values-nb",
            "values-fi"
        )
        for (localeDir in locales) {
            val localeMap = parseStringMap(File(resRoot, "$localeDir/strings.xml"))
            val missingKeys = baseMap.keys - localeMap.keys
            val extraKeys = localeMap.keys - baseMap.keys
            assertTrue("Missing keys in $localeDir: $missingKeys", missingKeys.isEmpty())
            assertTrue("Extra keys in $localeDir: $extraKeys", extraKeys.isEmpty())

            for ((key, baseVal) in baseMap) {
                val locVal = localeMap.getValue(key)
                assertTrue("Empty translation for $key in $localeDir", locVal.isNotBlank())
                assertEquals(
                    "Placeholder mismatch for key '$key' in $localeDir",
                    extractPlaceholders(baseVal),
                    extractPlaceholders(locVal)
                )
            }
        }
    }

    @Test
    fun `test extracted directory tree hierarchy sorting lazy expansion duplicate filenames and 10k files`() {
        val rootDir = File(System.getProperty("java.io.tmpdir"), "wiserebuild_tree_test_${System.currentTimeMillis()}").apply {
            deleteRecursively()
            mkdirs()
        }
        try {
            // Create mixed root files and subfolders (including an empty subfolder and duplicate filenames across directories)
            File(rootDir, "zebra.txt").writeText("Zebra root file")
            File(rootDir, "alpha.txt").writeText("Alpha root file")

            val docsDir = File(rootDir, "docs").apply { mkdirs() }
            val assetsDir = File(rootDir, "Assets").apply { mkdirs() }
            val emptyDir = File(rootDir, "empty_folder").apply { mkdirs() }

            // Duplicate filenames in different directories
            File(docsDir, "readme.md").writeText("Docs readme content")
            File(assetsDir, "readme.md").writeText("Assets readme content")
            val nestedDeepDir = File(docsDir, "guides").apply { mkdirs() }
            File(nestedDeepDir, "setup.txt").writeText("Deep setup guide")

            // 1. Direct children of rootDir must contain ONLY level-1 entries, sorted folders first then files alphabetically
            val rootChildren = com.wiserebuild.app.data.StorageHelper.listLocalDirectoryDirectChildren(rootDir)
            assertEquals(5, rootChildren.size)
            assertEquals(listOf("Assets", "docs", "empty_folder", "alpha.txt", "zebra.txt"), rootChildren.map { it.name })
            assertEquals(listOf(true, true, true, false, false), rootChildren.map { it.isDirectory })

            val rootFolderEntry = com.wiserebuild.app.data.ExtractedFolderEntry(
                id = rootDir.absolutePath,
                name = rootDir.name,
                isSaf = false,
                localFile = rootDir,
                totalSizeBytes = 100L,
                children = rootChildren,
                totalFileCount = 5
            )

            // 2. Immediately after extraction, expandedSubfolderIds is empty -> only root children are visible (nested folders collapsed)
            val initialNodes = com.wiserebuild.app.ui.screens.buildVisibleExtractedTreeNodes(
                rootFolder = rootFolderEntry,
                expandedSubfolderIds = emptySet(),
                subfolderCache = emptyMap()
            )
            assertEquals(5, initialNodes.size)
            assertTrue(initialNodes.all { it.depth == 0 })

            // 3. Expand "docs" and "Assets" independently and verify duplicate filenames ("readme.md") have unique keys & IDs
            val docsEntry = rootChildren.first { it.name == "docs" }
            val assetsEntry = rootChildren.first { it.name == "Assets" }
            val emptyFolderEntry = rootChildren.first { it.name == "empty_folder" }

            val docsChildren = com.wiserebuild.app.data.StorageHelper.listLocalDirectoryDirectChildren(
                dir = docsDir,
                parentRelativePath = docsEntry.relativePath
            )
            // Inside docs: "guides" (folder) first, then "readme.md" (file)
            assertEquals(listOf("guides", "readme.md"), docsChildren.map { it.name })
            assertEquals(listOf(true, false), docsChildren.map { it.isDirectory })

            val assetsChildren = com.wiserebuild.app.data.StorageHelper.listLocalDirectoryDirectChildren(
                dir = assetsDir,
                parentRelativePath = assetsEntry.relativePath
            )
            val emptyChildren = com.wiserebuild.app.data.StorageHelper.listLocalDirectoryDirectChildren(
                dir = emptyDir,
                parentRelativePath = emptyFolderEntry.relativePath
            )
            assertTrue(emptyChildren.isEmpty())

            val cache = mapOf(
                docsEntry.id to docsChildren,
                assetsEntry.id to assetsChildren,
                emptyFolderEntry.id to emptyChildren
            )

            val expandedNodes = com.wiserebuild.app.ui.screens.buildVisibleExtractedTreeNodes(
                rootFolder = rootFolderEntry,
                expandedSubfolderIds = setOf(docsEntry.id, assetsEntry.id, emptyFolderEntry.id),
                subfolderCache = cache
            )

            // Verify all uniqueKeys are distinct even with two "readme.md" files in different folders
            val uniqueKeys = expandedNodes.map { it.uniqueKey }
            assertEquals(uniqueKeys.size, uniqueKeys.toSet().size)

            val readmeNodes = expandedNodes.filter { it.entry?.name == "readme.md" }
            assertEquals(2, readmeNodes.size)
            assertTrue(readmeNodes[0].entry!!.id != readmeNodes[1].entry!!.id)
            assertTrue(readmeNodes[0].uniqueKey != readmeNodes[1].uniqueKey)
            assertTrue(readmeNodes.all { it.depth == 1 })

            // Verify empty_folder produces an indented EMPTY_SUBFOLDER_NOTICE node at depth 1
            val emptyNoticeNode = expandedNodes.firstOrNull {
                it.nodeType == com.wiserebuild.app.ui.screens.TreeNodeType.EMPTY_SUBFOLDER_NOTICE
            }
            assertNotNull(emptyNoticeNode)
            assertEquals(1, emptyNoticeNode!!.depth)
            assertEquals(emptyFolderEntry.id, emptyNoticeNode.parentSubfolderId)

            // Verify "guides" nested inside "docs" is still collapsed (so "setup.txt" is not yet in visible nodes)
            assertTrue(expandedNodes.none { it.entry?.name == "setup.txt" })

            // 4. Verify 10,000+ files across nested directories build & sort smoothly
            val largeSubfolderEntries = (1..10_500).map { idx ->
                com.wiserebuild.app.data.ExtractedFileEntry(
                    id = "${rootDir.absolutePath}/large_batch/file_$idx.dat",
                    name = "file_%05d.dat".format(idx),
                    sizeBytes = 64L,
                    mimeType = "application/octet-stream",
                    isDirectory = false,
                    relativePath = "large_batch/file_%05d.dat".format(idx),
                    parentId = "${rootDir.absolutePath}/large_batch"
                )
            }
            val largeFolder = com.wiserebuild.app.data.ExtractedFolderEntry(
                id = "${rootDir.absolutePath}/large_batch",
                name = "large_batch_extracted",
                isSaf = false,
                totalSizeBytes = 10_500L * 64L,
                children = largeSubfolderEntries,
                totalFileCount = 10_500
            )
            val largeVisible = com.wiserebuild.app.ui.screens.buildVisibleExtractedTreeNodes(
                rootFolder = largeFolder,
                expandedSubfolderIds = emptySet(),
                subfolderCache = emptyMap()
            )
            assertEquals(10_500, largeVisible.size)
            assertEquals("file_00001.dat", largeVisible.first().entry?.name)
            assertEquals("file_10500.dat", largeVisible.last().entry?.name)

            // 5. Verify collapsing a 10,500-file folder bounds closing preview nodes to visible viewport max (16)
            // and marks them as isClosing = true so reverse slide/fade animations never compose large subtrees
            val closingLargeVisible = com.wiserebuild.app.ui.screens.buildVisibleExtractedTreeNodes(
                rootFolder = largeFolder,
                expandedSubfolderIds = emptySet(),
                subfolderCache = emptyMap(),
                isRootClosing = true
            )
            assertEquals(16, closingLargeVisible.size)
            assertTrue(closingLargeVisible.all { it.isClosing })

            // 6. Verify collapsing a subfolder marks its children as isClosing = true while keeping sibling folders unaffected
            val subfolderClosingNodes = com.wiserebuild.app.ui.screens.buildVisibleExtractedTreeNodes(
                rootFolder = rootFolderEntry,
                expandedSubfolderIds = setOf(assetsEntry.id),
                subfolderCache = cache,
                closingSubfolderIds = setOf(docsEntry.id)
            )
            val docsChildClosingNodes = subfolderClosingNodes.filter { it.parentFolderId == docsEntry.id }
            assertEquals(2, docsChildClosingNodes.size)
            assertTrue(docsChildClosingNodes.all { it.isClosing })
            val assetsChildOpenNodes = subfolderClosingNodes.filter { it.parentFolderId == assetsEntry.id }
            assertEquals(1, assetsChildOpenNodes.size)
            assertTrue(assetsChildOpenNodes.none { it.isClosing })
        } finally {
            rootDir.deleteRecursively()
        }
    }
}
