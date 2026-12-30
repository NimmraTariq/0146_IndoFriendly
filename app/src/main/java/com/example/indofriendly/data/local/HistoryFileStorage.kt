package com.example.indofriendly.data.local

import com.example.indofriendly.data.model.AiEntry
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Metadata displayed on the Exported Files screen (FR-023). */
data class ExportedFileItem(
    val fileName: String,
    val formattedDate: String,
    val lastModifiedMillis: Long
)

/**
 * Saves and reads exported AI history UTF-8 text files inside app-private exports/ folder
 * (UC-08, FR-021 to FR-023, SRS 6.6, NFR-012). No runtime storage permission is required.
 */
class HistoryFileStorage(private val appFilesDir: File) {

    private val exportsDir: File
        get() = File(appFilesDir, "exports")

    /**
     * Writes the provided entries to exports/IndoFriendly_AI_History_<yyyyMMdd_HHmmss>.txt.
     * Uses a temp file + rename so a failed write never keeps a partial file (FR-022, NFR-012).
     */
    fun exportEntries(
        studentName: String,
        entries: List<AiEntry>,
        now: Date = Date()
    ): Result<String> {
        if (entries.isEmpty()) {
            return Result.failure(IllegalArgumentException("No entries to export"))
        }

        val dir = exportsDir
        if (!dir.exists() && !dir.mkdirs()) {
            return Result.failure(IOException("Export failed"))
        }

        val fileStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(now)
        val displayTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(now)
        val targetFile = uniqueTargetFile(dir, "IndoFriendly_AI_History_$fileStamp")
        val tempFile = File(dir, ".${targetFile.name}.tmp")

        return try {
            val content = buildExportText(studentName, displayTime, entries)
            tempFile.writeText(content, Charsets.UTF_8)
            if (!tempFile.renameTo(targetFile)) {
                tempFile.delete()
                return Result.failure(IOException("Export failed"))
            }
            Result.success(targetFile.name)
        } catch (e: Exception) {
            tempFile.delete()
            targetFile.delete()
            Result.failure(e)
        }
    }

    /** Lists exported .txt files newest first (FR-023). */
    fun listExportedFiles(): List<ExportedFileItem> {
        val dir = exportsDir
        if (!dir.exists() || !dir.isDirectory) return emptyList()

        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return dir.listFiles { file ->
            file.isFile && file.name.endsWith(".txt") && !file.name.startsWith(".")
        }
            .orEmpty()
            .sortedWith(
                compareByDescending<File> { it.lastModified() }
                    .thenByDescending { it.name }
            )
            .map { file ->
                ExportedFileItem(
                    fileName = file.name,
                    formattedDate = formatter.format(Date(file.lastModified())),
                    lastModifiedMillis = file.lastModified()
                )
            }
    }

    /** Reads one exported UTF-8 text file back for in-app viewing (FR-023). */
    fun readExportedFile(fileName: String): Result<String> {
        if (fileName.contains("/") || fileName.contains("\\") || fileName.contains("..")) {
            return Result.failure(IOException("Cannot open file"))
        }
        val file = File(exportsDir, fileName)
        if (!file.exists() || !file.isFile || !file.canRead()) {
            return Result.failure(IOException("Cannot open file"))
        }
        return try {
            Result.success(file.readText(Charsets.UTF_8))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun uniqueTargetFile(dir: File, baseName: String): File {
        var candidate = File(dir, "$baseName.txt")
        var suffix = 1
        while (candidate.exists()) {
            candidate = File(dir, "${baseName}_$suffix.txt")
            suffix++
        }
        return candidate
    }

    private fun buildExportText(
        studentName: String,
        exportTime: String,
        entries: List<AiEntry>
    ): String = buildString {
        appendLine("IndoFriendly - AI History Export")
        appendLine("Student: ${studentName.ifBlank { "International Student" }}")
        appendLine("Exported: $exportTime")
        appendLine("Entries: ${entries.size}")
        appendLine("========================================")
        appendLine()

        entries.forEachIndexed { index, entry ->
            appendLine("#${index + 1} | ${entry.createdAt} | ${entry.topic}")
            appendLine("Question:")
            appendLine(entry.question)
            appendLine()
            appendLine("Answer:")
            appendLine(entry.answer)
            appendLine()
            appendLine("Personal Note:")
            appendLine(entry.personalNote?.takeIf { it.isNotBlank() } ?: "–")
            appendLine("----------------------------------------")
            appendLine()
        }
    }
}
