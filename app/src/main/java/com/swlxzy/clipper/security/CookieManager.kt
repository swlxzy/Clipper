package com.swlxzy.clipper.security

import android.content.Context
import android.net.Uri
import java.io.File
import java.nio.charset.StandardCharsets

class CookieManager(
    private val context: Context,
    private val secureStorage: SecureStorage = SecureStorage()
) {

    private val encryptedFile: File
        get() = File(File(context.filesDir, "secure"), "cookies.enc")

    fun hasCookies(): Boolean = encryptedFile.isFile && encryptedFile.length() > 0L

    fun importFromUri(uri: Uri): Result<Unit> {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(IllegalArgumentException("Cannot read cookies file"))
            val text = String(bytes, StandardCharsets.UTF_8)
            if (!isValidNetscapeCookies(text)) {
                return Result.failure(IllegalArgumentException("Invalid Netscape cookies.txt format"))
            }
            secureStorage.encryptToFile(bytes, encryptedFile)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteCookies() {
        if (encryptedFile.exists()) {
            encryptedFile.delete()
        }
    }

    /**
     * Decrypts cookies into a temporary file for a single yt-dlp invocation.
     * Caller MUST delete the returned file in a finally block.
     */
    fun createTempDecryptedFile(): File? {
        if (!hasCookies()) return null
        return try {
            val plain = secureStorage.decryptFromFile(encryptedFile)
            val tempDir = File(context.cacheDir, "cookie_tmp").apply { mkdirs() }
            val tempFile = File.createTempFile("ck_", ".txt", tempDir)
            tempFile.writeBytes(plain)
            tempFile
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun isValidNetscapeCookies(content: String): Boolean {
            val lines = content.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()
            if (lines.isEmpty()) return false

            val hasHeader = lines.any {
                it.startsWith("# Netscape HTTP Cookie File", ignoreCase = true) ||
                    it.startsWith("# HTTP Cookie File", ignoreCase = true)
            }
            val hasValidRow = lines.any { line ->
                !line.startsWith("#") && line.split("\t").size >= 7
            }
            return hasHeader || hasValidRow
        }
    }
}
