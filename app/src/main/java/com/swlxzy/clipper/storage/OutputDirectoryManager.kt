package com.swlxzy.clipper.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

class OutputDirectoryManager(private val context: Context) {

    fun takePersistablePermission(treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(treeUri, flags)
    }

    fun hasValidPermission(treeUriString: String?): Boolean {
        if (treeUriString.isNullOrBlank()) return false
        val uri = try {
            Uri.parse(treeUriString)
        } catch (_: Exception) {
            return false
        }
        val persisted = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isWritePermission && it.isReadPermission
        }
        if (!persisted) return false
        val doc = DocumentFile.fromTreeUri(context, uri)
        return doc != null && doc.exists() && doc.canWrite()
    }

    fun getDisplayName(treeUriString: String?): String? {
        if (treeUriString.isNullOrBlank()) return null
        return try {
            val uri = Uri.parse(treeUriString)
            DocumentFile.fromTreeUri(context, uri)?.name ?: uri.lastPathSegment
        } catch (_: Exception) {
            null
        }
    }
}
