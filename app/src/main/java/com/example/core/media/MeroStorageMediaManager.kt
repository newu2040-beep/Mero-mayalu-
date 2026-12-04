package com.example.core.media

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.R
import com.example.core.domain.ChatMessage
import com.example.core.util.MediaFormatters
import com.example.core.util.PreparedMediaUpload
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class UploadedMediaPaths(
    val mediaUrl: String = "",
    val mediaStoragePath: String = "",
    val thumbnailUrl: String = "",
    val thumbnailStoragePath: String = "",
    val mediaChunkCount: Int = 0
)

object MeroStorageMediaManager {

    private const val FIRESTORE_DB_ID = "ai-studio-android-meromaya-8007eefe-5c12-4d68-9ad9-2f9a4054ec4d"
    private const val ALT_BUCKET_URL = "gs://gen-lang-client-0371773990.appspot.com"
    private const val CHUNK_URL_PREFIX = "firestore-chunks://"
    private const val CHUNK_SIZE_BYTES = 512 * 1024 // 512 KB binary Blob -> safely below 1 MiB Firestore doc limit
    const val MAX_CHUNK_FALLBACK_BYTES = 20L * 1024L * 1024L // 20 MB (40 chunks max)

    private val storage by lazy { Firebase.storage }
    private val altStorage: FirebaseStorage? by lazy {
        runCatching { Firebase.storage(ALT_BUCKET_URL) }.getOrNull()
    }

    private fun firestoreDb(context: Context? = null): FirebaseFirestore {
        val dbId = runCatching { context?.applicationContext?.getString(R.string.firestore_database_id) }
            .getOrNull()
            ?.takeIf { !it.isNullOrBlank() }
            ?: FIRESTORE_DB_ID
        return FirebaseFirestore.getInstance(dbId)
    }

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    fun cacheDir(context: Context): File =
        File(context.cacheDir, "mero_media_cache").apply { mkdirs() }

    fun findCachedMediaFile(context: Context, messageId: String): File? {
        if (messageId.isBlank()) return null
        val dir = cacheDir(context)
        return dir.listFiles()?.firstOrNull { file ->
            file.name.startsWith("${messageId}_media.") &&
                !file.name.endsWith(".part") &&
                file.exists() &&
                file.length() > 0L
        }
    }

    fun cacheLocalMediaCopy(
        context: Context,
        messageId: String,
        ext: String,
        sourceFile: File
    ): File? {
        if (messageId.isBlank() || !sourceFile.exists() || sourceFile.length() <= 0L) return null
        return runCatching {
            val cleanExt = ext.trim().lowercase().ifBlank { "mp4" }
            val dest = File(cacheDir(context), "${messageId}_media.$cleanExt")
            if (sourceFile.canonicalPath != dest.canonicalPath) {
                sourceFile.copyTo(dest, overwrite = true)
            }
            dest
        }.getOrNull()
    }

    /**
     * Uploads original photo/video/audio (plus crisp thumbnail if non-empty) to Firebase Storage
     * with live progress callbacks, returning download URLs and storage paths.
     *
     * If Firebase Storage bucket is not provisioned (404 / "Object does not exist at location"),
     * automatically falls back to lossless Firestore binary Blob chunks (up to 20 MB) so videos
     * and photos upload, display, download, and play reliably in full quality.
     */
    suspend fun uploadMessageMedia(
        context: Context? = null,
        conversationId: String,
        messageId: String,
        senderUid: String,
        memberUids: List<String> = emptyList(),
        prepared: PreparedMediaUpload,
        onProgress: (Float) -> Unit = {}
    ): Result<UploadedMediaPaths> = withContext(Dispatchers.IO) {
        if (!prepared.stagedFile.exists() || prepared.stagedFile.length() <= 0L) {
            return@withContext Result.failure(
                IllegalStateException("Selected file could not be read.")
            )
        }

        // Refresh auth token before storage upload so newly signed-in sessions never fail auth checks
        runCatching { Firebase.auth.currentUser?.getIdToken(true)?.await() }

        val fallbackFromName = prepared.fileName.substringAfterLast('.', "").lowercase()
        val defaultExt = when {
            prepared.mimeType.startsWith("video/") -> "mp4"
            prepared.mimeType.startsWith("image/") -> "jpg"
            prepared.mimeType.startsWith("audio/") -> "m4a"
            else -> fallbackFromName.ifBlank { "bin" }
        }
        val ext = MediaFormatters.extensionForMime(
            mimeType = prepared.mimeType,
            fallback = fallbackFromName.ifBlank { defaultExt }
        )
        val mediaStoragePath = "conversations/$conversationId/media/$messageId/original.$ext"
        val thumbStoragePath = "conversations/$conversationId/media/$messageId/thumb.jpg"

        val storageResult = tryUploadViaFirebaseStorageBuckets(
            mediaStoragePath = mediaStoragePath,
            thumbStoragePath = thumbStoragePath,
            senderUid = senderUid,
            prepared = prepared,
            onProgress = onProgress
        )
        if (storageResult.isSuccess) {
            return@withContext storageResult
        }

        val err = storageResult.exceptionOrNull()
        val isBucketOrObject404 = isStorageObjectOrBucketMissing(err)
        if (isBucketOrObject404 && memberUids.size == 2) {
            val sizeBytes = prepared.stagedFile.length()
            if (sizeBytes <= MAX_CHUNK_FALLBACK_BYTES) {
                val chunkResult = uploadMediaAsFirestoreChunks(
                    context = context,
                    conversationId = conversationId,
                    messageId = messageId,
                    senderUid = senderUid,
                    memberUids = memberUids,
                    file = prepared.stagedFile,
                    onProgress = onProgress
                )
                if (chunkResult.isSuccess) {
                    val count = chunkResult.getOrThrow()
                    return@withContext Result.success(
                        UploadedMediaPaths(
                            mediaUrl = "$CHUNK_URL_PREFIX$conversationId/$messageId",
                            mediaStoragePath = "",
                            thumbnailUrl = "",
                            thumbnailStoragePath = "",
                            mediaChunkCount = count
                        )
                    )
                }
                return@withContext Result.failure(
                    IllegalStateException("Could not send file. Check your connection and try again.")
                )
            }
            val friendlyLimitMsg = when {
                prepared.mimeType.startsWith("video/") -> "Choose a video clip under 20 MB."
                prepared.mimeType.startsWith("image/") -> "Choose a photo under 20 MB."
                else -> "Choose a file under 20 MB."
            }
            return@withContext Result.failure(IllegalStateException(friendlyLimitMsg))
        }

        Result.failure(
            IllegalStateException("Could not send file. Check your connection and try again.")
        )
    }

    private suspend fun tryUploadViaFirebaseStorageBuckets(
        mediaStoragePath: String,
        thumbStoragePath: String,
        senderUid: String,
        prepared: PreparedMediaUpload,
        onProgress: (Float) -> Unit
    ): Result<UploadedMediaPaths> {
        val candidates = listOfNotNull(storage, altStorage).distinctBy { it.app.options.storageBucket to it.reference.bucket }
        var lastError: Throwable? = null

        for (bucketClient in candidates) {
            val uploadedPaths = mutableListOf<String>()
            try {
                onProgress(0.05f)
                val mediaRef = bucketClient.reference.child(mediaStoragePath)
                val metadata = StorageMetadata.Builder()
                    .setContentType(prepared.mimeType.ifBlank { "application/octet-stream" })
                    .setCustomMetadata("senderUid", senderUid)
                    .setCustomMetadata("fileName", prepared.fileName)
                    .build()

                try {
                    val uploadTask = mediaRef.putFile(Uri.fromFile(prepared.stagedFile), metadata)
                    uploadTask.addOnProgressListener { snap ->
                        val total = snap.totalByteCount.coerceAtLeast(1L)
                        val fraction = (snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0.05f, 0.90f)
                        onProgress(fraction)
                    }
                    uploadTask.await()
                } catch (putFileErr: Exception) {
                    if (isStorageObjectOrBucketMissing(putFileErr)) {
                        throw putFileErr
                    }
                    // Retry once with putStream if file URI upload encountered a transient stream error
                    FileInputStream(prepared.stagedFile).use { stream ->
                        val streamTask = mediaRef.putStream(stream, metadata)
                        streamTask.addOnProgressListener { snap ->
                            val total = prepared.stagedFile.length().coerceAtLeast(1L)
                            val fraction = (snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0.05f, 0.90f)
                            onProgress(fraction)
                        }
                        streamTask.await()
                    }
                }

                uploadedPaths.add(mediaStoragePath)
                val mediaUrl = fetchDownloadUrlWithRetry(mediaRef)

                var thumbUrl = ""
                var finalThumbPath = ""
                if (prepared.thumbnailBytes.isNotEmpty()) {
                    val thumbRef = bucketClient.reference.child(thumbStoragePath)
                    val thumbMeta = StorageMetadata.Builder()
                        .setContentType("image/jpeg")
                        .setCustomMetadata("senderUid", senderUid)
                        .build()
                    runCatching {
                        thumbRef.putBytes(prepared.thumbnailBytes, thumbMeta).await()
                        uploadedPaths.add(thumbStoragePath)
                        thumbUrl = fetchDownloadUrlWithRetry(thumbRef)
                        finalThumbPath = thumbStoragePath
                    }
                }

                onProgress(1f)
                return Result.success(
                    UploadedMediaPaths(
                        mediaUrl = mediaUrl,
                        mediaStoragePath = mediaStoragePath,
                        thumbnailUrl = thumbUrl,
                        thumbnailStoragePath = finalThumbPath,
                        mediaChunkCount = 0
                    )
                )
            } catch (e: Exception) {
                lastError = e
                uploadedPaths.forEach { path ->
                    runCatching { bucketClient.reference.child(path).delete().await() }
                }
            }
        }
        return Result.failure(lastError ?: IllegalStateException("Could not upload file. Please try again."))
    }

    private suspend fun fetchDownloadUrlWithRetry(ref: com.google.firebase.storage.StorageReference): String {
        val backoffMs = listOf(0L, 350L, 800L)
        var lastErr: Exception? = null
        for (wait in backoffMs) {
            if (wait > 0L) delay(wait)
            try {
                return ref.downloadUrl.await().toString()
            } catch (e: Exception) {
                lastErr = e
            }
        }
        throw lastErr ?: IllegalStateException("Could not obtain downloadUrl")
    }

    private fun isStorageObjectOrBucketMissing(err: Throwable?): Boolean {
        return generateSequence(err) { it.cause }.any { node ->
            val storageHit = node is StorageException && (
                node.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND ||
                    node.errorCode == StorageException.ERROR_BUCKET_NOT_FOUND ||
                    node.httpResultCode == 404
                )
            val msg = node.message.orEmpty()
            storageHit ||
                msg.contains("Object does not exist at location", ignoreCase = true) ||
                msg.contains("404", ignoreCase = true) ||
                msg.contains("bucket", ignoreCase = true)
        }
    }

    private suspend fun uploadMediaAsFirestoreChunks(
        context: Context?,
        conversationId: String,
        messageId: String,
        senderUid: String,
        memberUids: List<String>,
        file: File,
        onProgress: (Float) -> Unit
    ): Result<Int> {
        val db = firestoreDb(context)
        val totalLen = file.length().coerceAtLeast(1L)
        val totalChunks = ((totalLen + CHUNK_SIZE_BYTES - 1L) / CHUNK_SIZE_BYTES).toInt().coerceIn(1, 64)
        val chunksRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(messageId)
            .collection("mediaChunks")

        return try {
            onProgress(0.06f)
            FileInputStream(file).use { input ->
                val buffer = ByteArray(CHUNK_SIZE_BYTES)
                var index = 0
                while (index < totalChunks) {
                    val bytesRead = readExactUpTo(input, buffer)
                    if (bytesRead <= 0) break
                    val payloadBytes = if (bytesRead == buffer.size) buffer else buffer.copyOf(bytesRead)
                    val chunkDoc = mapOf(
                        "senderUid" to senderUid,
                        "memberUids" to memberUids,
                        "index" to index,
                        "totalChunks" to totalChunks,
                        "data" to Blob.fromBytes(payloadBytes),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    chunksRef.document(index.toString().padStart(4, '0')).set(chunkDoc).await()
                    index++
                    val fraction = (0.06f + (index.toFloat() / totalChunks.toFloat()) * 0.86f).coerceIn(0.06f, 0.92f)
                    onProgress(fraction)
                }
            }
            Result.success(totalChunks)
        } catch (e: Exception) {
            runCatching { deleteMessageChunks(conversationId, messageId, context) }
            Result.failure(e)
        }
    }

    private fun readExactUpTo(input: FileInputStream, buffer: ByteArray): Int {
        var totalRead = 0
        while (totalRead < buffer.size) {
            val read = input.read(buffer, totalRead, buffer.size - totalRead)
            if (read <= 0) break
            totalRead += read
        }
        return totalRead
    }

    /**
     * Uploads a voice note recorded file for long (> 60s) or downloadable audio, falling back
     * cleanly if primary storage is unavailable.
     */
    suspend fun uploadVoiceFile(
        context: Context? = null,
        conversationId: String,
        messageId: String,
        senderUid: String,
        memberUids: List<String> = emptyList(),
        audioFile: File,
        onProgress: (Float) -> Unit = {}
    ): Result<UploadedMediaPaths> = withContext(Dispatchers.IO) {
        val storagePath = "conversations/$conversationId/media/$messageId/voice.m4a"
        runCatching { Firebase.auth.currentUser?.getIdToken(true)?.await() }
        val candidates = listOfNotNull(storage, altStorage).distinctBy { it.reference.bucket }
        var lastError: Throwable? = null
        for (client in candidates) {
            try {
                val ref = client.reference.child(storagePath)
                val meta = StorageMetadata.Builder()
                    .setContentType("audio/mp4")
                    .setCustomMetadata("senderUid", senderUid)
                    .build()
                val task = ref.putFile(Uri.fromFile(audioFile), meta)
                task.addOnProgressListener { snap ->
                    val total = snap.totalByteCount.coerceAtLeast(1L)
                    onProgress((snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0.05f, 0.95f))
                }
                task.await()
                val url = fetchDownloadUrlWithRetry(ref)
                onProgress(1f)
                return@withContext Result.success(
                    UploadedMediaPaths(
                        mediaUrl = url,
                        mediaStoragePath = storagePath
                    )
                )
            } catch (e: Exception) {
                lastError = e
                runCatching { client.reference.child(storagePath).delete().await() }
            }
        }
        if (isStorageObjectOrBucketMissing(lastError) &&
            memberUids.size == 2 &&
            audioFile.exists() &&
            audioFile.length() in 1L..MAX_CHUNK_FALLBACK_BYTES
        ) {
            val chunkResult = uploadMediaAsFirestoreChunks(
                context = context,
                conversationId = conversationId,
                messageId = messageId,
                senderUid = senderUid,
                memberUids = memberUids,
                file = audioFile,
                onProgress = onProgress
            )
            if (chunkResult.isSuccess) {
                return@withContext Result.success(
                    UploadedMediaPaths(
                        mediaUrl = "$CHUNK_URL_PREFIX$conversationId/$messageId",
                        mediaStoragePath = "",
                        mediaChunkCount = chunkResult.getOrThrow()
                    )
                )
            }
        }
        Result.failure(IllegalStateException("Choose a shorter voice note and try again."))
    }

    suspend fun deleteMessageAssets(mediaStoragePath: String, thumbnailStoragePath: String) {
        withContext(Dispatchers.IO) {
            val clients = listOfNotNull(storage, altStorage)
            if (mediaStoragePath.isNotBlank()) {
                clients.forEach { client ->
                    runCatching { client.reference.child(mediaStoragePath).delete().await() }
                }
            }
            if (thumbnailStoragePath.isNotBlank()) {
                clients.forEach { client ->
                    runCatching { client.reference.child(thumbnailStoragePath).delete().await() }
                }
            }
        }
    }

    suspend fun deleteMessageChunks(
        conversationId: String,
        messageId: String,
        context: Context? = null
    ) {
        if (conversationId.isBlank() || messageId.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatching {
                val db = firestoreDb(context)
                val chunksRef = db.collection("conversations")
                    .document(conversationId)
                    .collection("messages")
                    .document(messageId)
                    .collection("mediaChunks")
                val docs = chunksRef.get().await().documents
                if (docs.isNotEmpty()) {
                    val batch = db.batch()
                    docs.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
        }
    }

    fun deleteLocalCachedFilesForMessage(context: Context, messageId: String) {
        if (messageId.isBlank()) return
        val dir = cacheDir(context)
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith("${messageId}_") || file.name.startsWith("play_${messageId.hashCode()}")) {
                runCatching { file.delete() }
            }
        }
        context.cacheDir.listFiles()?.forEach { file ->
            if (file.name.contains(messageId) || file.name.startsWith("play_${messageId.hashCode()}")) {
                runCatching { file.delete() }
            }
        }
    }

    fun clearAllMediaCache(context: Context) {
        runCatching { cacheDir(context).deleteRecursively() }
    }

    /**
     * Resolves a ChatMessage's media to a local File inside cacheDir/mero_media_cache for crisp,
     * reliable playback or download, reading from:
     * 1) Local cache (${messageId}_media.*)
     * 2) Firestore binary chunk subcollection (firestore-chunks:// or mediaChunkCount > 0)
     * 3) Firebase Storage download URL (via OkHttp) or StorageReference.getFile
     * 4) Inline Base64 mediaData
     */
    suspend fun resolvePlayableLocalFile(
        context: Context,
        message: ChatMessage,
        conversationIdHint: String = "",
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            findCachedMediaFile(context, message.id)?.let { existing ->
                onProgress(1f)
                return@runCatching existing
            }

            val dir = cacheDir(context)
            val ext = when (message.type) {
                "IMAGE" -> MediaFormatters.extensionForMime(
                    message.mediaMimeType,
                    message.mediaFileName.substringAfterLast('.', "jpg").ifBlank { "jpg" }
                )
                "STICKER" -> MediaFormatters.extensionForMime(
                    message.mediaMimeType,
                    message.mediaFileName.substringAfterLast('.', "png").ifBlank { "png" }
                )
                "VOICE" -> MediaFormatters.extensionForMime(message.mediaMimeType, "m4a")
                "VIDEO" -> MediaFormatters.extensionForMime(
                    message.mediaMimeType,
                    message.mediaFileName.substringAfterLast('.', "mp4").ifBlank { "mp4" }
                )
                "DOCUMENT" -> MediaFormatters.extensionForMime(
                    message.mediaMimeType,
                    message.mediaFileName.substringAfterLast('.', "bin").lowercase().ifBlank { "bin" }
                )
                else -> message.mediaFileName.substringAfterLast('.', "bin").lowercase().ifBlank { "bin" }
            }
            val cached = File(dir, "${message.id}_media.$ext")

            // 2. Binary chunk reconstruction fallback
            val chunkTarget = parseChunkTarget(message.mediaUrl, conversationIdHint, message.id)
            if (message.mediaUrl.startsWith(CHUNK_URL_PREFIX) || (message.mediaChunkCount > 0 && chunkTarget != null)) {
                val (cid, mid) = chunkTarget ?: error("Media is unavailable.")
                val db = firestoreDb(context)
                val snap = db.collection("conversations")
                    .document(cid)
                    .collection("messages")
                    .document(mid)
                    .collection("mediaChunks")
                    .get()
                    .await()

                val orderedDocs = snap.documents.sortedBy { doc ->
                    doc.getLong("index")?.toInt() ?: doc.id.toIntOrNull() ?: Int.MAX_VALUE
                }
                if (orderedDocs.isEmpty()) {
                    error("Media has expired or is no longer available.")
                }
                val tmp = File(dir, "${message.id}_media.$ext.part")
                if (tmp.exists()) tmp.delete()
                BufferedOutputStream(FileOutputStream(tmp), 64 * 1024).use { out ->
                    val total = orderedDocs.size.coerceAtLeast(1)
                    orderedDocs.forEachIndexed { idx, doc ->
                        val blob = doc.getBlob("data") ?: error("Could not load file.")
                        out.write(blob.toBytes())
                        onProgress(((idx + 1).toFloat() / total.toFloat()).coerceIn(0.05f, 0.99f))
                    }
                    out.flush()
                }
                if (tmp.exists() && tmp.length() > 0L) {
                    if (cached.exists()) cached.delete()
                    tmp.renameTo(cached)
                    onProgress(1f)
                    return@runCatching cached
                }
            }

            // 3. Direct HTTPS URL via OkHttp
            if (message.mediaUrl.startsWith("http://") || message.mediaUrl.startsWith("https://")) {
                val tmp = File(dir, "${message.id}_media.$ext.part")
                val ok = runCatching {
                    downloadUrlToFile(message.mediaUrl, tmp, onProgress)
                    tmp.exists() && tmp.length() > 0L
                }.getOrDefault(false)
                if (ok) {
                    if (cached.exists()) cached.delete()
                    tmp.renameTo(cached)
                    onProgress(1f)
                    return@runCatching cached
                } else {
                    runCatching { tmp.delete() }
                }
            }

            // 4. Storage Reference SDK fallback
            if (message.mediaStoragePath.isNotBlank()) {
                val tmp = File(dir, "${message.id}_media.$ext.part")
                val clients = listOfNotNull(storage, altStorage)
                for (client in clients) {
                    val downloaded = runCatching {
                        client.reference.child(message.mediaStoragePath).getFile(tmp).await()
                        tmp.exists() && tmp.length() > 0L
                    }.getOrDefault(false)
                    if (downloaded) {
                        if (cached.exists()) cached.delete()
                        tmp.renameTo(cached)
                        onProgress(1f)
                        return@runCatching cached
                    } else {
                        runCatching { tmp.delete() }
                    }
                }
            }

            // 5. Inline Base64 fallback
            if (message.mediaData.isNotBlank()) {
                val cleanB64 = message.mediaData.substringAfter("base64,", message.mediaData)
                val bytes = Base64.decode(cleanB64, Base64.DEFAULT)
                if (bytes.isNotEmpty()) {
                    cached.writeBytes(bytes)
                    onProgress(1f)
                    return@runCatching cached
                }
            }

            error("Media content unavailable")
        }
    }

    private fun parseChunkTarget(mediaUrl: String, fallbackConvId: String, msgId: String): Pair<String, String>? {
        if (mediaUrl.startsWith(CHUNK_URL_PREFIX)) {
            val parts = mediaUrl.removePrefix(CHUNK_URL_PREFIX).split('/').filter { it.isNotBlank() }
            if (parts.size >= 2) return parts[0] to parts[1]
        }
        if (fallbackConvId.isNotBlank() && msgId.isNotBlank()) {
            return fallbackConvId to msgId
        }
        return null
    }

    suspend fun downloadRemoteImageBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            return@withContext null
        }
        runCatching {
            val request = Request.Builder().url(url).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                response.body?.bytes()
            }
        }.getOrNull()
    }

    private fun downloadUrlToFile(url: String, destFile: File, onProgress: (Float) -> Unit) {
        val request = Request.Builder().url(url).build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Could not download media.")
            }
            val body = response.body ?: error("Could not download media.")
            val contentLen = body.contentLength()
            body.byteStream().use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        if (contentLen > 0L) {
                            onProgress((copied.toFloat() / contentLen.toFloat()).coerceIn(0.05f, 0.99f))
                        }
                    }
                    output.flush()
                }
            }
            onProgress(1f)
        }
    }
}
