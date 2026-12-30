package com.example.indofriendly.data.local

import com.example.indofriendly.data.model.AiEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.Date

class HistoryFileStorageTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sampleEntry(id: Int = 1) = AiEntry(
        id = id,
        topic = "CULTURE",
        question = "What is salim?",
        answer = "Salim is a respectful greeting to elders.",
        answerPreview = "Salim is a respectful greeting...",
        personalNote = "Remember when visiting host family",
        createdAt = "2026-12-30 10:00:00",
        updatedAt = "2026-12-30 10:05:00"
    )

    @Test fun exportAndReadBack_writesExpectedFilenameAndContent() {
        val storage = HistoryFileStorage(tempFolder.root)
        val result = storage.exportEntries(
            studentName = "Aisha Khan",
            entries = listOf(sampleEntry()),
            now = Date(1798624800000L)
        )
        assertTrue(result.isSuccess)
        val fileName = result.getOrThrow()
        assertTrue(fileName.startsWith("IndoFriendly_AI_History_"))
        assertTrue(fileName.endsWith(".txt"))

        val files = storage.listExportedFiles()
        assertEquals(1, files.size)
        assertEquals(fileName, files[0].fileName)

        val content = storage.readExportedFile(fileName).getOrThrow()
        assertTrue(content.contains("Student: Aisha Khan"))
        assertTrue(content.contains("What is salim?"))
        assertTrue(content.contains("Salim is a respectful greeting to elders."))
        assertTrue(content.contains("Remember when visiting host family"))
    }

    @Test fun exportEmptyList_createsNoFile() {
        val storage = HistoryFileStorage(tempFolder.root)
        val result = storage.exportEntries("Aisha Khan", emptyList())
        assertTrue(result.isFailure)
        assertTrue(storage.listExportedFiles().isEmpty())
    }

    @Test fun readMissingFile_failsCleanly() {
        val storage = HistoryFileStorage(tempFolder.root)
        assertTrue(storage.readExportedFile("missing.txt").isFailure)
    }
}
