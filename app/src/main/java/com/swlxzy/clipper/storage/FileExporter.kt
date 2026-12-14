package com.swlxzy.clipper.storage

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.swlxzy.clipper.data.model.ClipResult
import com.swlxzy.clipper.util.FilenameSanitizer
import java.io.File
import java.io.FileInputStream

class FileExporter(private val context: Context) {

    sealed class ExportOutcome {
        data class Success(val result: ClipResult) : ExportOutcome()
        data class Failure(val errorMessage: String, val preservedTempPath: String) : ExportOutcome()
    }

    fun exportToSafDirectory(
        tempClipFile: File,
        treeUriString: String,
        videoTitle: String
    ): ExportOutcome {
        if (!tempClipFile.isFile || tempClipFile.length() == 0L) {
            return ExportOutcome.Failure("Temp clip file is missing or empty", tempClipFile.absolutePath)
        }

        val treeUri = Uri.parse(treeUriString)
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
            ?: return ExportOutcome.Failure("SAF tree directory unavailable", tempClipFile.absolutePath)

        if (!rootDoc.canWrite()) {
            return ExportOutcome.Failure("No write permission for SAF directory", tempClipFile.absolutePath)
        }

        var index = 1
        var targetName = FilenameSanitizer.buildClipFilename(videoTitle, index)
        while (rootDoc.findFile(targetName) != null) {
            index++
            targetName = FilenameSanitizer.buildClipFilename(videoTitle, index)
        }

        val destDoc = rootDoc.createFile("video/mp4", targetName)
            ?: return ExportOutcome.Failure("Failed to create destination file", tempClipFile.absolutePath)

        return try {
            context.contentResolver.openOutputStream(destDoc.uri)?.use { out ->
                FileInputStream(tempClipFile).use { input ->
                    val buffer = ByteArray(65536)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
            } ?: return ExportOutcome.Failure("Could not open output stream", tempClipFile.absolutePath)

            // Verify exported file size before deleting temp file
            val exportedSize = destDoc.length()
            if (exportedSize <= 0L) {
                return ExportOutcome.Failure("Exported file verification failed (0 bytes)", tempClipFile.absolutePath)
            }

            tempClipFile.delete()
            ExportOutcome.Success(
                ClipResult(
                    outputFilename = targetName,
                    outputUriString = destDoc.uri.toString()
                )
            )
        } catch (e: Exception) {
            // Preserve tempClipFile so user can recover it on export failure
            ExportOutcome.Failure(e.message ?: "Export failed", tempClipFile.absolutePath)
        }
    }
}
