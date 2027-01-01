package com.example.data

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import com.example.model.MediaItemType
import com.example.model.TrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Zero-permission local audio scanner using Android's Storage Access Framework (OpenDocumentTree).
 * Never requires READ_EXTERNAL_STORAGE or READ_MEDIA_AUDIO.
 */
object LocalAudioScanner {

    private val audioExtensions = setOf("mp3", "m4a", "flac", "wav", "ogg", "opus", "aac", "webm")

    suspend fun scanTreeUri(context: Context, treeUriString: String): List<TrackItem> =
        withContext(Dispatchers.IO) {
            if (treeUriString.isBlank()) return@withContext emptyList()
            runCatching {
                val treeUri = Uri.parse(treeUriString)
                val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val out = mutableListOf<TrackItem>()
                scanDirectory(context, treeUri, rootDocId, out, depth = 0)
                out.sortedBy { it.title.lowercase() }
            }.getOrDefault(emptyList())
        }

    private fun scanDirectory(
        context: Context,
        treeUri: Uri,
        parentDocId: String,
        out: MutableList<TrackItem>,
        depth: Int
    ) {
        if (depth > 3 || out.size >= 400) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        var cursor: Cursor? = null
        try {
            cursor = context.contentResolver.query(childrenUri, projection, null, null, null)
            while (cursor != null && cursor.moveToNext() && out.size < 400) {
                val docId = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                val mime = cursor.getString(2).orEmpty()
                // Skip Android MediaStore trashed items (.trashed-*) and hidden dot-files/folders
                if (name.startsWith(".") || name.lowercase().startsWith(".trashed")) continue
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    scanDirectory(context, treeUri, docId, out, depth + 1)
                } else {
                    val ext = name.substringAfterLast('.', "").lowercase()
                    if (mime.startsWith("audio/") || ext in audioExtensions) {
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val cleanTitle = name.substringBeforeLast('.')
                        val artistPart = if (cleanTitle.contains(" - ")) {
                            cleanTitle.substringBefore(" - ").trim()
                        } else {
                            "Local Folder"
                        }
                        val titlePart = if (cleanTitle.contains(" - ")) {
                            cleanTitle.substringAfter(" - ").trim()
                        } else {
                            cleanTitle
                        }
                        out.add(
                            TrackItem(
                                id = "local_${docId.hashCode()}",
                                title = titlePart.ifBlank { name },
                                artist = artistPart,
                                album = "Local Storage",
                                thumbnailUrl = "",
                                durationSec = 0L,
                                isVideo = false,
                                type = MediaItemType.SONG,
                                subtitle = ext.uppercase().ifBlank { "AUDIO" },
                                localPath = fileUri.toString()
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Permission may have been revoked; gracefully stop scanning this branch
        } finally {
            cursor?.close()
        }
    }
}
