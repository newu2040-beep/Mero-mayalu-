package com.example.core.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.core.domain.ChatMessage
import com.example.core.util.MediaFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

sealed interface MediaDownloadState {
    data object Idle : MediaDownloadState
    data class Progress(val fraction: Float) : MediaDownloadState
    data class Saved(
        val folderLabel: String,
        val fileName: String,
        val alreadyExisted: Boolean = false
    ) : MediaDownloadState
    data class Error(val messageEn: String, val messageNe: String) : MediaDownloadState
}

object MediaStoreDownloadHelper {

    fun targetCollectionUri(type: String): Uri = when (type) {
        "IMAGE", "STICKER" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        "VIDEO" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        "DOCUMENT" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Files.getContentUri("external")
        }
        else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
    }

    fun targetFolderLabel(type: String): String = when (type) {
        "IMAGE", "STICKER" -> "Pictures/Mero Mayalu"
        "VIDEO" -> "Movies/Mero Mayalu"
        "DOCUMENT" -> "Downloads/Mero Mayalu"
        else -> "Music/Mero Mayalu"
    }

    fun buildDownloadFileName(message: ChatMessage): String {
        val extFromFileName = message.mediaFileName.substringAfterLast('.', "").lowercase()
        val defaultExt = when (message.type) {
            "IMAGE" -> MediaFormatters.extensionForMime(message.mediaMimeType, extFromFileName.ifBlank { "jpg" })
            "STICKER" -> MediaFormatters.extensionForMime(message.mediaMimeType, extFromFileName.ifBlank { "png" })
            "VIDEO" -> MediaFormatters.extensionForMime(message.mediaMimeType, extFromFileName.ifBlank { "mp4" })
            "DOCUMENT" -> MediaFormatters.extensionForMime(message.mediaMimeType, extFromFileName.ifBlank { "bin" })
            else -> MediaFormatters.extensionForMime(message.mediaMimeType, extFromFileName.ifBlank { "m4a" })
        }
        val cleanId = message.id.replace(Regex("[^a-zA-Z0-9_-]"), "").take(10).ifBlank { "media" }
        val base = message.mediaFileName.substringBeforeLast('.')
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .trim('_')
            .take(28)
            .ifBlank {
                when (message.type) {
                    "IMAGE" -> "MeroMayalu_Photo"
                    "STICKER" -> "MeroMayalu_Sticker"
                    "VIDEO" -> "MeroMayalu_Video"
                    "DOCUMENT" -> "MeroMayalu_Doc"
                    else -> "MeroMayalu_Voice"
                }
            }
        return "${base}_${cleanId}.$defaultExt"
    }

    suspend fun saveMessageMediaToDevice(
        context: Context,
        message: ChatMessage,
        conversationIdHint: String = "",
        onProgress: (Float) -> Unit
    ): MediaDownloadState = withContext(Dispatchers.IO) {
        if (message.type !in setOf("IMAGE", "STICKER", "VIDEO", "VOICE", "DOCUMENT")) {
            return@withContext MediaDownloadState.Error(
                messageEn = "Only photos, stickers, videos, documents, and audio notes can be saved.",
                messageNe = "फोटो, स्टिकर, भिडियो, फाइल र आवाज सन्देश मात्र सेभ गर्न सकिन्छ।"
            )
        }

        val targetName = buildDownloadFileName(message)
        val collectionUri = targetCollectionUri(message.type)
        val relativePath = when (message.type) {
            "IMAGE", "STICKER" -> "${Environment.DIRECTORY_PICTURES}/Mero Mayalu"
            "VIDEO" -> "${Environment.DIRECTORY_MOVIES}/Mero Mayalu"
            "DOCUMENT" -> "${Environment.DIRECTORY_DOWNLOADS}/Mero Mayalu"
            else -> "${Environment.DIRECTORY_MUSIC}/Mero Mayalu"
        }

        if (message.type == "DOCUMENT" && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            onProgress(0.08f)
            val sourceResult = MeroStorageMediaManager.resolvePlayableLocalFile(
                context = context,
                message = message,
                conversationIdHint = conversationIdHint
            ) { p ->
                onProgress((0.08f + p * 0.78f).coerceIn(0.08f, 0.86f))
            }
            val sourceFile = sourceResult.getOrNull()
                ?: return@withContext MediaDownloadState.Error(
                    messageEn = "Could not download file. Check your connection and retry.",
                    messageNe = "फाइल डाउनलोड गर्न सकिएन। इन्टरनेट जाँच गरी पुनः प्रयास गर्नुहोस्।"
                )
            return@withContext saveDocumentPreQ(
                context = context,
                sourceFile = sourceFile,
                displayName = targetName,
                folderLabel = targetFolderLabel(message.type),
                onProgress = onProgress
            )
        }

        // Prevent duplicate downloads when file with same deterministic name already exists in MediaStore
        if (alreadyExistsInMediaStore(context, collectionUri, targetName)) {
            return@withContext MediaDownloadState.Saved(
                folderLabel = targetFolderLabel(message.type),
                fileName = targetName,
                alreadyExisted = true
            )
        }

        onProgress(0.08f)
        val sourceResult = MeroStorageMediaManager.resolvePlayableLocalFile(
            context = context,
            message = message,
            conversationIdHint = conversationIdHint
        ) { p ->
            onProgress((0.08f + p * 0.78f).coerceIn(0.08f, 0.86f))
        }
        val sourceFile = sourceResult.getOrNull()
            ?: return@withContext MediaDownloadState.Error(
                messageEn = "Could not download file. Check your connection and retry.",
                messageNe = "फाइल डाउनलोड गर्न सकिएन। इन्टरनेट जाँच गरी पुनः प्रयास गर्नुहोस्।"
            )

        val mime = message.mediaMimeType.ifBlank {
            when (message.type) {
                "IMAGE" -> "image/jpeg"
                "STICKER" -> "image/png"
                "VIDEO" -> "video/mp4"
                "DOCUMENT" -> MediaFormatters.guessMimeFromExtension(
                    message.mediaFileName.substringAfterLast('.', "")
                )
                else -> "audio/mp4"
            }
        }

        saveFileViaMediaStore(
            context = context,
            sourceFile = sourceFile,
            collectionUri = collectionUri,
            relativePath = relativePath,
            folderLabel = targetFolderLabel(message.type),
            displayName = targetName,
            mimeType = mime,
            onProgress = onProgress
        )
    }

    @Suppress("DEPRECATION")
    private fun saveDocumentPreQ(
        context: Context,
        sourceFile: File,
        displayName: String,
        folderLabel: String,
        onProgress: (Float) -> Unit
    ): MediaDownloadState {
        val publicDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Mero Mayalu"
        )
        val targetDir = if (publicDir.exists() || publicDir.mkdirs()) {
            publicDir
        } else {
            File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
                "Mero Mayalu"
            ).apply { mkdirs() }
        }
        val dest = File(targetDir, displayName)
        if (dest.exists() && dest.length() > 0L) {
            return MediaDownloadState.Saved(
                folderLabel = folderLabel,
                fileName = displayName,
                alreadyExisted = true
            )
        }
        return try {
            sourceFile.copyTo(dest, overwrite = true)
            onProgress(1f)
            MediaDownloadState.Saved(
                folderLabel = folderLabel,
                fileName = displayName,
                alreadyExisted = false
            )
        } catch (_: Exception) {
            MediaDownloadState.Error(
                messageEn = "Failed to save file to $folderLabel. Please try again.",
                messageNe = "$folderLabel मा फाइल सेभ गर्न सकिएन। कृपया पुनः प्रयास गर्नुहोस्।"
            )
        }
    }

    suspend fun openDocumentWithViewer(
        context: Context,
        message: ChatMessage,
        conversationIdHint: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val sourceFile = MeroStorageMediaManager.resolvePlayableLocalFile(
            context = context,
            message = message,
            conversationIdHint = conversationIdHint
        ).getOrElse {
            return@withContext Result.failure(IllegalStateException("Could not download document."))
        }
        val mime = message.mediaMimeType.ifBlank {
            MediaFormatters.guessMimeFromExtension(sourceFile.extension)
        }
        withContext(Dispatchers.Main) {
            runCatching {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    sourceFile
                )
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(viewIntent, message.mediaFileName.ifBlank { "Open Document" }).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }.recoverCatching {
                val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        sourceFile
                    )
                    setDataAndType(uri, "*/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
            }
        }
    }

    private fun alreadyExistsInMediaStore(
        context: Context,
        collectionUri: Uri,
        displayName: String
    ): Boolean = runCatching {
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
        val args = arrayOf(displayName)
        context.contentResolver.query(collectionUri, projection, selection, args, null)?.use { c ->
            c.moveToFirst()
        } ?: false
    }.getOrDefault(false)

    private fun saveFileViaMediaStore(
        context: Context,
        sourceFile: File,
        collectionUri: Uri,
        relativePath: String,
        folderLabel: String,
        displayName: String,
        mimeType: String,
        onProgress: (Float) -> Unit
    ): MediaDownloadState {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        var insertedUri: Uri? = null
        return try {
            insertedUri = resolver.insert(collectionUri, values)
                ?: return MediaDownloadState.Error(
                    messageEn = "Could not save file to $folderLabel.",
                    messageNe = "$folderLabel मा फाइल सेभ गर्न सकिएन।"
                )

            val total = sourceFile.length().coerceAtLeast(1L)
            resolver.openOutputStream(insertedUri, "w")?.use { output ->
                FileInputStream(sourceFile).use { input ->
                    val buf = ByteArray(64 * 1024)
                    var written = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        written += read
                        onProgress((0.86f + 0.14f * (written.toFloat() / total.toFloat())).coerceIn(0.86f, 1f))
                    }
                    output.flush()
                }
            } ?: error("Could not write file")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val publish = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(insertedUri, publish, null, null)
            }

            MediaDownloadState.Saved(
                folderLabel = folderLabel,
                fileName = displayName,
                alreadyExisted = false
            )
        } catch (e: Exception) {
            insertedUri?.let { uri -> runCatching { resolver.delete(uri, null, null) } }
            MediaDownloadState.Error(
                messageEn = "Failed to save file to $folderLabel. Please check permissions and retry.",
                messageNe = "$folderLabel मा फाइल सेभ गर्न सकिएन। कृपया अनुमति जाँच गरी पुनः प्रयास गर्नुहोस्।"
            )
        }
    }
}
