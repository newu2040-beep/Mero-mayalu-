package com.example.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

sealed interface MediaUploadResult {
    data class Success(
        val dataUri: String,
        val width: Int,
        val height: Int,
        val sizeBytes: Int
    ) : MediaUploadResult

    data class Error(
        val messageEn: String,
        val messageNe: String
    ) : MediaUploadResult
}

sealed interface VideoUploadResult {
    data class Success(
        val dataUri: String,
        val durationSec: Int,
        val sizeBytes: Int,
        val thumbnailBitmap: Bitmap?
    ) : VideoUploadResult

    data class Error(
        val messageEn: String,
        val messageNe: String
    ) : VideoUploadResult
}

data class PreparedMediaUpload(
    val stagedFile: File,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val thumbnailDataUri: String,
    val thumbnailBytes: ByteArray,
    val inlineFallbackDataUri: String = ""
)

sealed interface PreparedMediaResult {
    data class Success(val media: PreparedMediaUpload) : PreparedMediaResult
    data class Error(val messageEn: String, val messageNe: String) : PreparedMediaResult
}

sealed interface WallpaperImportResult {
    data class Success(val localPath: String, val width: Int, val height: Int) : WallpaperImportResult
    data class Error(val messageEn: String, val messageNe: String) : WallpaperImportResult
}

object MediaFormatters {
    fun formatDuration(durationMs: Long): String {
        val totalSec = (durationMs.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, secs)
        } else {
            "%d:%02d".format(minutes, secs)
        }
    }

    fun formatDurationSec(seconds: Int): String = formatDuration(seconds.coerceAtLeast(0) * 1000L)

    fun computeDisplayAspectRatio(
        width: Int,
        height: Int,
        minRatio: Float = 0.45f,
        maxRatio: Float = 2.4f
    ): Float? {
        if (width <= 0 || height <= 0) return null
        val raw = width.toFloat() / height.toFloat()
        return raw.coerceIn(minRatio, maxRatio)
    }

    fun sanitizeFileName(rawName: String?, defaultPrefix: String, extension: String): String {
        val base = rawName.orEmpty()
            .substringAfterLast('/')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
        val cleanExt = extension.trimStart('.').ifBlank { "bin" }
        return if (base.isBlank()) {
            "${defaultPrefix}_${System.currentTimeMillis()}.$cleanExt"
        } else if (base.contains('.')) {
            base
        } else {
            "$base.$cleanExt"
        }
    }

    fun extensionForMime(mimeType: String?, fallback: String): String {
        val normalized = mimeType?.lowercase()?.substringBefore(';')?.trim().orEmpty()
        return when (normalized) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            "image/gif" -> "gif"
            "video/mp4" -> "mp4"
            "video/quicktime" -> "mov"
            "video/webm" -> "webm"
            "video/3gpp" -> "3gp"
            "video/x-matroska" -> "mkv"
            "audio/mp4", "audio/m4a", "audio/aac" -> "m4a"
            "audio/mpeg" -> "mp3"
            "audio/ogg" -> "ogg"
            "audio/wav" -> "wav"
            "application/pdf" -> "pdf"
            "text/plain" -> "txt"
            "text/csv", "text/comma-separated-values" -> "csv"
            "text/markdown" -> "md"
            "text/html" -> "html"
            "application/json" -> "json"
            "application/xml", "text/xml" -> "xml"
            "application/zip", "application/x-zip-compressed" -> "zip"
            "application/vnd.rar", "application/x-rar-compressed" -> "rar"
            "application/x-7z-compressed" -> "7z"
            "application/msword" -> "doc"
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "docx"
            "application/vnd.ms-excel" -> "xls"
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> "xlsx"
            "application/vnd.ms-powerpoint" -> "ppt"
            "application/vnd.openxmlformats-officedocument.presentationml.presentation" -> "pptx"
            "application/vnd.oasis.opendocument.text" -> "odt"
            "application/vnd.oasis.opendocument.spreadsheet" -> "ods"
            "application/vnd.oasis.opendocument.presentation" -> "odp"
            "application/rtf", "text/rtf" -> "rtf"
            "application/epub+zip" -> "epub"
            "application/vnd.android.package-archive" -> "apk"
            else -> fallback
        }
    }

    fun guessMimeFromExtension(extension: String): String {
        return when (extension.trimStart('.').lowercase()) {
            "pdf" -> "application/pdf"
            "txt", "log" -> "text/plain"
            "csv" -> "text/csv"
            "md" -> "text/markdown"
            "html", "htm" -> "text/html"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "zip" -> "application/zip"
            "rar" -> "application/vnd.rar"
            "7z" -> "application/x-7z-compressed"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "odt" -> "application/vnd.oasis.opendocument.text"
            "ods" -> "application/vnd.oasis.opendocument.spreadsheet"
            "odp" -> "application/vnd.oasis.opendocument.presentation"
            "rtf" -> "application/rtf"
            "epub" -> "application/epub+zip"
            "apk" -> "application/vnd.android.package-archive"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "mov" -> "video/quicktime"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            else -> "application/octet-stream"
        }
    }

    fun formatFileSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> "${(safe / 1024L).coerceAtLeast(1L)} KB"
            else -> String.format(java.util.Locale.US, "%.1f MB", safe / (1024f * 1024f))
        }
    }
}

object MediaHelper {

    val SUPPORTED_IMAGE_MIMES = arrayOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "image/heic",
        "image/heif",
        "image/*"
    )

    val SUPPORTED_VIDEO_MIMES = arrayOf(
        "video/mp4",
        "video/quicktime",
        "video/3gpp",
        "video/webm",
        "video/*"
    )

    val SUPPORTED_DOCUMENT_MIMES = arrayOf("*/*")
    val SUPPORTED_STICKER_MIMES = arrayOf("image/png", "image/webp", "image/gif")

    private const val MAX_STORAGE_VIDEO_BYTES = 240L * 1024L * 1024L // 240 MB
    private const val MAX_DOCUMENT_BYTES = 240L * 1024L * 1024L // 240 MB
    const val MAX_STICKER_BYTES = 20L * 1024L * 1024L // 20 MB
    const val MAX_SCHEDULED_MEDIA_BYTES = 20L * 1024L * 1024L // 20 MB
    private const val MAX_INLINE_BYTES = 480_000

    suspend fun processImageUriWithResult(
        context: Context,
        uri: Uri,
        hd: Boolean = false
    ): MediaUploadResult = withContext(Dispatchers.IO) {
        runCatching {
            val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
            if (mime.isNotBlank() &&
                !mime.startsWith("image/") &&
                !mime.contains("octet-stream")
            ) {
                return@withContext MediaUploadResult.Error(
                    messageEn = "Unsupported file format ($mime). Please choose a JPG, PNG, WEBP, or HEIC image.",
                    messageNe = "असमर्थित फाइल ढाँचा ($mime)। कृपया JPG, PNG, WEBP वा HEIC फोटो छान्नुहोस्।"
                )
            }

            val rawBytes = readBytesFromUri(context, uri)
                ?: return@withContext MediaUploadResult.Error(
                    messageEn = "Could not read the selected image file. Please try again or pick another photo.",
                    messageNe = "छानिएको फोटो पढ्न सकिएन। कृपया पुनः प्रयास गर्नुहोस् वा अर्को फोटो छान्नुहोस्।"
                )

            if (rawBytes.isEmpty()) {
                return@withContext MediaUploadResult.Error(
                    messageEn = "The selected image file is empty.",
                    messageNe = "छानिएको फोटो फाइल खाली छ।"
                )
            }

            val maxDimension = if (hd) 1440 else 800
            val maxBytes = if (hd) 340_000 else 150_000

            val encoded = encodeBytesToDataUri(rawBytes, maxDimension, maxBytes)
                ?: return@withContext MediaUploadResult.Error(
                    messageEn = "Could not decode image. Supported formats: JPG, JPEG, PNG, WEBP, HEIC.",
                    messageNe = "फोटो प्रोसेस गर्न सकिएन। समर्थित ढाँचाहरू: JPG, JPEG, PNG, WEBP, HEIC।"
                )

            MediaUploadResult.Success(
                dataUri = encoded.first,
                width = encoded.second.first,
                height = encoded.second.second,
                sizeBytes = encoded.third
            )
        }.getOrElse {
            MediaUploadResult.Error(
                messageEn = "Failed to load image. Please tap Retry or select another photo.",
                messageNe = "फोटो लोड गर्न समस्या भयो। कृपया पुनः प्रयास गर्नुहोस्।"
            )
        }
    }

    /**
     * Prepares an original-quality image file for Firebase Storage upload while extracting true
     * EXIF-corrected natural dimensions and a sharp aspect-preserved preview thumbnail.
     */
    suspend fun prepareChatImageForUpload(
        context: Context,
        uri: Uri,
        hd: Boolean = true
    ): PreparedMediaResult = withContext(Dispatchers.IO) {
        runCatching {
            val mimeRaw = context.contentResolver.getType(uri)?.lowercase().orEmpty()
            if (mimeRaw.isNotBlank() && !mimeRaw.startsWith("image/") && !mimeRaw.contains("octet-stream")) {
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Unsupported file format ($mimeRaw). Please choose an image.",
                    messageNe = "असमर्थित फाइल ढाँचा ($mimeRaw)। कृपया फोटो छान्नुहोस्।"
                )
            }

            val uploadDir = File(context.cacheDir, "media_upload").apply { mkdirs() }
            val originalName = queryDisplayName(context, uri)
            val extFromName = originalName?.substringAfterLast('.', "")?.lowercase().orEmpty()
            val resolvedMime = when {
                mimeRaw.startsWith("image/") -> mimeRaw
                extFromName == "png" -> "image/png"
                extFromName == "webp" -> "image/webp"
                extFromName == "heic" -> "image/heic"
                else -> "image/jpeg"
            }
            val ext = MediaFormatters.extensionForMime(resolvedMime, extFromName.ifBlank { "jpg" })
            val stagedFile = File(uploadDir, "img_${UUID.randomUUID()}.$ext")

            val copiedBytes = copyUriToFile(context, uri, stagedFile)
            if (copiedBytes <= 0L || !stagedFile.exists()) {
                runCatching { stagedFile.delete() }
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Could not read the selected photo. Please pick another file.",
                    messageNe = "छानिएको फोटो पढ्न सकिएन। कृपया अर्को फोटो छान्नुहोस्।"
                )
            }

            val rawBytes = stagedFile.readBytes()
            val (uprightWidth, uprightHeight) = decodeUprightDimensions(rawBytes)
            val thumbResult = encodeBytesToDataUri(rawBytes, maxDimension = 560, maxBytes = 85_000)
            val fallbackDataUri = if (stagedFile.length() <= MAX_INLINE_BYTES) {
                val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                "data:$resolvedMime;base64,$b64"
            } else {
                encodeBytesToDataUri(
                    rawBytes,
                    maxDimension = if (hd) 1440 else 960,
                    maxBytes = 340_000
                )?.first.orEmpty()
            }

            val thumbBytes = thumbResult?.first
                ?.substringAfter("base64,", "")
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull() }
                ?: ByteArray(0)

            val finalWidth = if (uprightWidth > 0) uprightWidth else (thumbResult?.second?.first ?: 0)
            val finalHeight = if (uprightHeight > 0) uprightHeight else (thumbResult?.second?.second ?: 0)

            if (finalWidth <= 0 || finalHeight <= 0) {
                runCatching { stagedFile.delete() }
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Could not decode selected image.",
                    messageNe = "छानिएको फोटो खोल्न सकिएन।"
                )
            }

            PreparedMediaResult.Success(
                PreparedMediaUpload(
                    stagedFile = stagedFile,
                    fileName = MediaFormatters.sanitizeFileName(originalName, "MeroMayalu_Photo", ext),
                    mimeType = resolvedMime,
                    sizeBytes = stagedFile.length(),
                    width = finalWidth,
                    height = finalHeight,
                    durationMs = 0L,
                    thumbnailDataUri = thumbResult?.first.orEmpty(),
                    thumbnailBytes = thumbBytes,
                    inlineFallbackDataUri = fallbackDataUri
                )
            )
        }.getOrElse {
            PreparedMediaResult.Error(
                messageEn = "Failed to prepare photo for upload. Please try again.",
                messageNe = "फोटो पठाउन तयार गर्न सकिएन। कृपया पुनः प्रयास गर्नुहोस्।"
            )
        }
    }

    /**
     * Prepares a full, untruncated video clip for Firebase Storage upload (supports MP4, MOV,
     * WebM, 3GPP at any duration), correctly handling rotation metadata and generating a sharp
     * aspect-preserved first-frame thumbnail.
     */
    suspend fun prepareChatVideoForUpload(
        context: Context,
        uri: Uri
    ): PreparedMediaResult = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var stagedFile: File? = null
        try {
            val mimeRaw = context.contentResolver.getType(uri)?.lowercase().orEmpty()
            val originalName = queryDisplayName(context, uri)
            val extFromName = originalName?.substringAfterLast('.', "")?.lowercase().orEmpty()

            if (mimeRaw.isNotBlank() &&
                !mimeRaw.startsWith("video/") &&
                !mimeRaw.contains("octet-stream")
            ) {
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Unsupported video format ($mimeRaw). Choose MP4, MOV, WebM, or 3GP.",
                    messageNe = "असमर्थित भिडियो ढाँचा ($mimeRaw)। MP4, MOV, WebM वा 3GP छान्नुहोस्।"
                )
            }

            val resolvedMime = when {
                mimeRaw.startsWith("video/") -> mimeRaw
                extFromName == "mov" -> "video/quicktime"
                extFromName == "webm" -> "video/webm"
                extFromName == "3gp" || extFromName == "3gpp" -> "video/3gpp"
                else -> "video/mp4"
            }
            val ext = MediaFormatters.extensionForMime(resolvedMime, extFromName.ifBlank { "mp4" })
            val uploadDir = File(context.cacheDir, "media_upload").apply { mkdirs() }
            val outFile = File(uploadDir, "vid_${UUID.randomUUID()}.$ext")
            stagedFile = outFile

            val copiedBytes = copyUriToFile(context, uri, outFile)
            if (copiedBytes <= 0L || !outFile.exists()) {
                runCatching { outFile.delete() }
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Could not read selected video file.",
                    messageNe = "छानिएको भिडियो फाइल पढ्न सकिएन।"
                )
            }

            if (copiedBytes > MAX_STORAGE_VIDEO_BYTES) {
                runCatching { outFile.delete() }
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Video exceeds 240 MB limit. Please select a clip under 240 MB.",
                    messageNe = "भिडियो २४० MB भन्दा ठूलो छ। कृपया २४० MB भित्रको भिडियो छान्नुहोस्।"
                )
            }

            retriever.setDataSource(outFile.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0

            val (displayW, displayH) = if (rotation == 90 || rotation == 270) {
                rawH to rawW
            } else {
                rawW to rawH
            }

            val rawFrame = runCatching {
                retriever.getFrameAtTime(200_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull()

            // Verify thumbnail orientation matches display dimensions
            val orientedFrame = if (rawFrame != null && displayW > 0 && displayH > 0) {
                val frameLandscape = rawFrame.width > rawFrame.height
                val displayLandscape = displayW > displayH
                if (frameLandscape != displayLandscape && (rotation == 90 || rotation == 270)) {
                    val m = Matrix().apply { postRotate(rotation.toFloat()) }
                    Bitmap.createBitmap(rawFrame, 0, 0, rawFrame.width, rawFrame.height, m, true)
                } else {
                    rawFrame
                }
            } else {
                rawFrame
            }

            val (thumbDataUri, thumbBytes) = if (orientedFrame != null) {
                encodeBitmapToJpegDataUri(orientedFrame, maxDimension = 640, maxBytes = 90_000)
            } else {
                "" to ByteArray(0)
            }

            val finalW = if (displayW > 0) displayW else (orientedFrame?.width ?: 0)
            val finalH = if (displayH > 0) displayH else (orientedFrame?.height ?: 0)

            val inlineFallback = if (copiedBytes <= MAX_INLINE_BYTES) {
                val b64 = Base64.encodeToString(outFile.readBytes(), Base64.NO_WRAP)
                "data:$resolvedMime;base64,$b64"
            } else {
                ""
            }

            PreparedMediaResult.Success(
                PreparedMediaUpload(
                    stagedFile = outFile,
                    fileName = MediaFormatters.sanitizeFileName(originalName, "MeroMayalu_Video", ext),
                    mimeType = resolvedMime,
                    sizeBytes = copiedBytes,
                    width = finalW,
                    height = finalH,
                    durationMs = durationMs.coerceAtLeast(1000L),
                    thumbnailDataUri = thumbDataUri,
                    thumbnailBytes = thumbBytes,
                    inlineFallbackDataUri = inlineFallback
                )
            )
        } catch (e: Exception) {
            runCatching { stagedFile?.delete() }
            PreparedMediaResult.Error(
                messageEn = "Could not process selected video. Supported formats include MP4, MOV, WebM, and 3GP.",
                messageNe = "छानिएको भिडियो तयार गर्न सकिएन। समर्थित ढाँचा: MP4, MOV, WebM, 3GP।"
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Prepares any arbitrary document/file (PDF, DOCX, XLSX, PPTX, TXT, ZIP, APK, etc.) for chat upload.
     */
    suspend fun prepareChatDocumentForUpload(
        context: Context,
        uri: Uri
    ): PreparedMediaResult = withContext(Dispatchers.IO) {
        var stagedFile: File? = null
        try {
            val mimeRaw = context.contentResolver.getType(uri)?.lowercase()?.substringBefore(';')?.trim().orEmpty()
            val originalName = queryDisplayName(context, uri)
            val extFromName = originalName?.substringAfterLast('.', "")?.lowercase()
                ?.replace(Regex("[^a-z0-9]"), "")
                .orEmpty()
            val resolvedMime = when {
                mimeRaw.isNotBlank() && mimeRaw != "application/octet-stream" -> mimeRaw
                extFromName.isNotBlank() -> MediaFormatters.guessMimeFromExtension(extFromName)
                else -> "application/octet-stream"
            }
            val ext = MediaFormatters.extensionForMime(resolvedMime, extFromName.ifBlank { "bin" })
            val uploadDir = File(context.cacheDir, "media_upload").apply { mkdirs() }
            val outFile = File(uploadDir, "doc_${UUID.randomUUID()}.$ext")
            stagedFile = outFile

            val copiedBytes = copyUriToFile(context, uri, outFile)
            if (copiedBytes <= 0L || !outFile.exists()) {
                runCatching { outFile.delete() }
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Could not read selected document. Please choose another file.",
                    messageNe = "छानिएको फाइल पढ्न सकिएन। कृपया अर्को फाइल छान्नुहोस्।"
                )
            }

            if (copiedBytes > MAX_DOCUMENT_BYTES) {
                runCatching { outFile.delete() }
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Choose a file under 20 MB.",
                    messageNe = "२० MB भन्दा सानो फाइल छान्नुहोस्।"
                )
            }

            val inlineFallback = if (copiedBytes <= MAX_INLINE_BYTES) {
                val b64 = Base64.encodeToString(outFile.readBytes(), Base64.NO_WRAP)
                "data:$resolvedMime;base64,$b64"
            } else {
                ""
            }

            PreparedMediaResult.Success(
                PreparedMediaUpload(
                    stagedFile = outFile,
                    fileName = MediaFormatters.sanitizeFileName(originalName, "MeroMayalu_Document", ext),
                    mimeType = resolvedMime,
                    sizeBytes = copiedBytes,
                    width = 0,
                    height = 0,
                    durationMs = 0L,
                    thumbnailDataUri = "",
                    thumbnailBytes = ByteArray(0),
                    inlineFallbackDataUri = inlineFallback
                )
            )
        } catch (e: Exception) {
            runCatching { stagedFile?.delete() }
            PreparedMediaResult.Error(
                messageEn = "Could not prepare selected document. Please try again.",
                messageNe = "छानिएको फाइल तयार गर्न सकिएन। कृपया पुनः प्रयास गर्नुहोस्।"
            )
        }
    }

    /**
     * Validates binary file signature for sticker-compatible formats ONLY (PNG, WEBP, GIF).
     * Never accepts JPEG/HEIC or non-sticker assets so alpha transparency and animation stay genuine.
     */
    fun detectStickerMagicFormat(headerBytes: ByteArray): Pair<String, String>? {
        if (headerBytes.size < 6) return null
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (headerBytes.size >= 8 &&
            headerBytes[0] == 0x89.toByte() &&
            headerBytes[1] == 0x50.toByte() &&
            headerBytes[2] == 0x4E.toByte() &&
            headerBytes[3] == 0x47.toByte() &&
            headerBytes[4] == 0x0D.toByte() &&
            headerBytes[5] == 0x0A.toByte() &&
            headerBytes[6] == 0x1A.toByte() &&
            headerBytes[7] == 0x0A.toByte()
        ) {
            return "image/png" to "png"
        }
        // WEBP: "RIFF" .... "WEBP"
        if (headerBytes.size >= 12 &&
            headerBytes[0] == 'R'.code.toByte() &&
            headerBytes[1] == 'I'.code.toByte() &&
            headerBytes[2] == 'F'.code.toByte() &&
            headerBytes[3] == 'F'.code.toByte() &&
            headerBytes[8] == 'W'.code.toByte() &&
            headerBytes[9] == 'E'.code.toByte() &&
            headerBytes[10] == 'B'.code.toByte() &&
            headerBytes[11] == 'P'.code.toByte()
        ) {
            return "image/webp" to "webp"
        }
        // GIF: GIF87a / GIF89a
        if (headerBytes[0] == 'G'.code.toByte() &&
            headerBytes[1] == 'I'.code.toByte() &&
            headerBytes[2] == 'F'.code.toByte() &&
            headerBytes[3] == '8'.code.toByte() &&
            (headerBytes[4] == '7'.code.toByte() || headerBytes[4] == '9'.code.toByte()) &&
            headerBytes[5] == 'a'.code.toByte()
        ) {
            return "image/gif" to "gif"
        }
        return null
    }

    /**
     * Validates and stages a custom sticker from the device gallery (PNG, WEBP, GIF only).
     * Preserves original transparency (alpha channel), animated frames, dimensions, and crispness.
     */
    suspend fun prepareChatStickerForUpload(
        context: Context,
        uri: Uri
    ): PreparedMediaResult = withContext(Dispatchers.IO) {
        var stagedFile: File? = null
        try {
            val mimeRaw = context.contentResolver.getType(uri)?.lowercase()?.substringBefore(';')?.trim().orEmpty()
            val originalName = queryDisplayName(context, uri)
            val uploadDir = File(context.cacheDir, "media_upload").apply { mkdirs() }
            val probeFile = File(uploadDir, "stk_probe_${UUID.randomUUID()}.bin")
            stagedFile = probeFile

            val copiedBytes = copyUriToFile(context, uri, probeFile)
            if (copiedBytes <= 0L || !probeFile.exists()) {
                runCatching { probeFile.delete() }
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Could not read selected sticker file.",
                    messageNe = "छानिएको स्टिकर फाइल पढ्न सकिएन।"
                )
            }
            if (copiedBytes > MAX_STICKER_BYTES) {
                runCatching { probeFile.delete() }
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Choose a sticker file under 20 MB.",
                    messageNe = "२० MB भन्दा सानो स्टिकर फाइल छान्नुहोस्।"
                )
            }

            val rawBytes = probeFile.readBytes()
            val detected = detectStickerMagicFormat(rawBytes)
            if (detected == null || (mimeRaw.isNotBlank() && mimeRaw.startsWith("image/") && mimeRaw !in setOf("image/png", "image/webp", "image/gif") && mimeRaw != "application/octet-stream")) {
                runCatching { probeFile.delete() }
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Choose a valid sticker image (PNG, WEBP, or GIF).",
                    messageNe = "कृपया स्टिकरको लागि मान्य PNG, WEBP वा GIF फाइल मात्र छान्नुहोस्।"
                )
            }

            val (resolvedMime, ext) = detected
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) {
                runCatching { probeFile.delete() }
                return@withContext PreparedMediaResult.Error(
                    messageEn = "Choose a valid sticker image (PNG, WEBP, or GIF).",
                    messageNe = "कृपया स्टिकरको लागि मान्य PNG, WEBP वा GIF फाइल मात्र छान्नुहोस्।"
                )
            }

            val finalFile = File(uploadDir, "stk_${UUID.randomUUID()}.$ext")
            if (!probeFile.renameTo(finalFile)) {
                probeFile.copyTo(finalFile, overwrite = true)
                probeFile.delete()
            }
            stagedFile = finalFile

            val inlineFallback = if (rawBytes.size <= MAX_INLINE_BYTES) {
                val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                "data:$resolvedMime;base64,$b64"
            } else {
                ""
            }

            PreparedMediaResult.Success(
                PreparedMediaUpload(
                    stagedFile = finalFile,
                    fileName = MediaFormatters.sanitizeFileName(originalName, "MeroMayalu_Sticker", ext),
                    mimeType = resolvedMime,
                    sizeBytes = finalFile.length(),
                    width = width,
                    height = height,
                    durationMs = 0L,
                    thumbnailDataUri = "",
                    thumbnailBytes = ByteArray(0),
                    inlineFallbackDataUri = inlineFallback
                )
            )
        } catch (e: Exception) {
            runCatching { stagedFile?.delete() }
            PreparedMediaResult.Error(
                messageEn = "Choose a valid sticker image (PNG, WEBP, or GIF).",
                messageNe = "कृपया स्टिकरको लागि मान्य PNG, WEBP वा GIF फाइल मात्र छान्नुहोस्।"
            )
        }
    }

    /**
     * Validates a gallery image for Homepage Wallpaper: strictly vertical/portrait only (`height > width`),
     * normalizes EXIF orientation cleanly, caps max dimension to 2400px for crisp rendering without memory bloat,
     * and saves to persistent app storage (`filesDir/wallpapers/`).
     */
    suspend fun prepareHomepageWallpaperFromGallery(
        context: Context,
        uri: Uri,
        previousWallpaperPath: String = ""
    ): WallpaperImportResult = withContext(Dispatchers.IO) {
        try {
            val rawBytes = readBytesFromUri(context, uri)
                ?: return@withContext WallpaperImportResult.Error(
                    messageEn = "Could not read selected photo. Please try another image.",
                    messageNe = "छानिएको फोटो पढ्न सकिएन। कृपया अर्को फोटो छान्नुहोस्।"
                )
            if (rawBytes.isEmpty()) {
                return@withContext WallpaperImportResult.Error(
                    messageEn = "Selected photo file is empty.",
                    messageNe = "छानिएको फोटो फाइल खाली छ।"
                )
            }
            val (uprightW, uprightH) = decodeUprightDimensions(rawBytes)
            if (uprightW <= 0 || uprightH <= 0) {
                return@withContext WallpaperImportResult.Error(
                    messageEn = "Could not decode selected photo.",
                    messageNe = "छानिएको फोटो खोल्न सकिएन।"
                )
            }
            if (uprightH <= uprightW) {
                return@withContext WallpaperImportResult.Error(
                    messageEn = "Please select a vertical/portrait photo for the homepage wallpaper.",
                    messageNe = "कृपया होमपेज वालपेपरका लागि ठाडो (Portrait) फोटो मात्र छान्नुहोस्।"
                )
            }

            // Downsample safely only if huge (> 2400px longest side) while preserving full portrait crispness
            val maxDim = 2400
            var sampleSize = 1
            while (max(uprightW / sampleSize, uprightH / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@withContext WallpaperImportResult.Error(
                    messageEn = "Could not decode selected photo.",
                    messageNe = "छानिएको फोटो खोल्न सकिएन।"
                )
            val upright = applyExifOrientation(rawBitmap, rawBytes)
            val largest = max(upright.width, upright.height)
            val finalBitmap = if (largest > maxDim) {
                val scale = maxDim.toFloat() / largest.toFloat()
                val m = Matrix().apply { postScale(scale, scale) }
                Bitmap.createBitmap(upright, 0, 0, upright.width, upright.height, m, true).also {
                    if (it !== upright) upright.recycle()
                }
            } else {
                upright
            }

            val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
            val destFile = File(dir, "homepage_wallpaper_${UUID.randomUUID()}.jpg")
            FileOutputStream(destFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                out.flush()
            }
            val finalW = finalBitmap.width
            val finalH = finalBitmap.height
            finalBitmap.recycle()

            if (previousWallpaperPath.isNotBlank() && previousWallpaperPath != destFile.absolutePath) {
                deleteWallpaperFile(previousWallpaperPath)
            }
            WallpaperImportResult.Success(
                localPath = destFile.absolutePath,
                width = finalW,
                height = finalH
            )
        } catch (e: Exception) {
            WallpaperImportResult.Error(
                messageEn = "Failed to import homepage wallpaper. Please try another portrait photo.",
                messageNe = "होमपेज वालपेपर सेट गर्न सकिएन। कृपया अर्को ठाडो फोटो छान्नुहोस्।"
            )
        }
    }

    fun deleteWallpaperFile(path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    /**
     * Stages a copy of a photo/video/voice file inside persistent `filesDir/scheduled_media/`
     * so background delivery survives Android cache cleanup until scheduled send completes.
     */
    fun stageScheduledMediaFile(
        context: Context,
        sourceFile: File,
        schedId: String,
        extension: String
    ): File? = runCatching {
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return null
        val dir = File(context.filesDir, "scheduled_media").apply { mkdirs() }
        val cleanExt = extension.trimStart('.').ifBlank { "bin" }
        val dest = File(dir, "sched_${schedId}.$cleanExt")
        if (sourceFile.absolutePath != dest.absolutePath) {
            sourceFile.copyTo(dest, overwrite = true)
        }
        dest.takeIf { it.exists() && it.length() > 0L }
    }.getOrNull()

    fun deleteScheduledMediaFile(path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    /**
     * Backward-compatible small inline video result wrapper (used only if caller needs legacy API).
     */
    suspend fun processVideoUriWithResult(
        context: Context,
        uri: Uri
    ): VideoUploadResult = when (val prepared = prepareChatVideoForUpload(context, uri)) {
        is PreparedMediaResult.Error -> VideoUploadResult.Error(prepared.messageEn, prepared.messageNe)
        is PreparedMediaResult.Success -> {
            val thumbBitmap = decodeDataUriBitmap(prepared.media.thumbnailDataUri)
            val fallback = prepared.media.inlineFallbackDataUri
            runCatching { prepared.media.stagedFile.delete() }
            if (fallback.isNotBlank()) {
                VideoUploadResult.Success(
                    dataUri = fallback,
                    durationSec = (prepared.media.durationMs / 1000L).toInt().coerceAtLeast(1),
                    sizeBytes = prepared.media.sizeBytes.toInt(),
                    thumbnailBitmap = thumbBitmap
                )
            } else {
                VideoUploadResult.Error(
                    messageEn = "Choose a video clip under 20 MB.",
                    messageNe = "२० MB भन्दा सानो भिडियो क्लिप छान्नुहोस्।"
                )
            }
        }
    }

    suspend fun compressUriToDataUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 800,
        maxBytes: Int = 150_000
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = readBytesFromUri(context, uri) ?: return@withContext null
            encodeBytesToDataUri(rawBytes, maxDimension, maxBytes)?.first
        }.getOrNull()
    }

    suspend fun compressUriHdDataUri(
        context: Context,
        uri: Uri
    ): String? = compressUriToDataUri(
        context = context,
        uri = uri,
        maxDimension = 1440,
        maxBytes = 340_000
    )

    fun decodeDataUriBitmap(dataUri: String): Bitmap? {
        if (dataUri.isBlank()) return null
        return runCatching {
            val cleanB64 = dataUri.substringAfter("base64,", dataUri)
            val bytes = Base64.decode(cleanB64, Base64.DEFAULT)
            decodeUprightBitmap(bytes)
        }.getOrNull()
    }

    fun decodeUprightBitmap(rawBytes: ByteArray): Bitmap? {
        if (rawBytes.isEmpty()) return null
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
        return applyExifOrientation(decoded, rawBytes)
    }

    fun decodeUprightDimensions(rawBytes: ByteArray): Pair<Int, Int> {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        var w = boundsOpts.outWidth
        var h = boundsOpts.outHeight
        if (w <= 0 || h <= 0) return 0 to 0
        val orientation = readExifOrientation(rawBytes)
        if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
            orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
            orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            orientation == ExifInterface.ORIENTATION_TRANSVERSE
        ) {
            val tmp = w
            w = h
            h = tmp
        }
        return w to h
    }

    private fun readExifOrientation(rawBytes: ByteArray): Int = runCatching {
        ByteArrayInputStream(rawBytes).use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    fun applyExifOrientation(bitmap: Bitmap, rawBytes: ByteArray): Bitmap {
        val orientation = readExifOrientation(rawBytes)
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return runCatching {
            val oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (oriented !== bitmap) bitmap.recycle()
            oriented
        }.getOrDefault(bitmap)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()

    private fun copyUriToFile(context: Context, uri: Uri, destFile: File): Long {
        var total = 0L
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        total += read
                    }
                    output.flush()
                }
            }
        }
        if (total > 0L) return total
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                java.io.FileInputStream(pfd.fileDescriptor).use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            total += read
                        }
                        output.flush()
                    }
                }
            }
        }
        return total
    }

    private fun readBytesFromUri(context: Context, uri: Uri): ByteArray? {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.isNotEmpty()) return bytes
            }
        }
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                java.io.FileInputStream(pfd.fileDescriptor).use { stream ->
                    val bytes = stream.readBytes()
                    if (bytes.isNotEmpty()) return bytes
                }
            }
        }
        return null
    }

    private fun encodeBitmapToJpegDataUri(
        sourceBitmap: Bitmap,
        maxDimension: Int,
        maxBytes: Int
    ): Pair<String, ByteArray> {
        val largest = max(sourceBitmap.width, sourceBitmap.height)
        val scaled = if (largest > maxDimension) {
            val ratio = maxDimension.toFloat() / largest.toFloat()
            val matrix = Matrix().apply { postScale(ratio, ratio) }
            Bitmap.createBitmap(sourceBitmap, 0, 0, sourceBitmap.width, sourceBitmap.height, matrix, true)
        } else {
            sourceBitmap
        }

        val opaqueBitmap = if (scaled.hasAlpha()) {
            val canvasBitmap = Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(canvasBitmap)
            canvas.drawColor(Color.rgb(253, 245, 247))
            canvas.drawBitmap(scaled, 0f, 0f, null)
            canvasBitmap
        } else {
            scaled
        }

        var quality = 88
        var outputBytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            opaqueBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            outputBytes = out.toByteArray()
            quality -= 10
        } while (outputBytes.size > maxBytes && quality >= 38)

        val b64 = Base64.encodeToString(outputBytes, Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64" to outputBytes
    }

    private fun encodeBytesToDataUri(
        rawBytes: ByteArray,
        maxDimension: Int,
        maxBytes: Int
    ): Triple<String, Pair<Int, Int>, Int>? {
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        while (
            max(boundsOpts.outWidth / sampleSize, boundsOpts.outHeight / sampleSize) > maxDimension * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decodedRaw = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return null
        val decoded = applyExifOrientation(decodedRaw, rawBytes)

        val largest = max(decoded.width, decoded.height)
        val scaled = if (largest > maxDimension) {
            val ratio = maxDimension.toFloat() / largest.toFloat()
            val matrix = Matrix().apply { postScale(ratio, ratio) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else {
            decoded
        }

        // Composite transparent PNG / WEBP onto a warm white canvas so alpha never turns black in JPEG
        val opaqueBitmap = if (scaled.hasAlpha()) {
            val canvasBitmap = Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(canvasBitmap)
            canvas.drawColor(Color.rgb(253, 245, 247))
            canvas.drawBitmap(scaled, 0f, 0f, null)
            canvasBitmap
        } else {
            scaled
        }

        var quality = 88
        var outputBytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            opaqueBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            outputBytes = out.toByteArray()
            quality -= 10
        } while (outputBytes.size > maxBytes && quality >= 38)

        val finalW = opaqueBitmap.width
        val finalH = opaqueBitmap.height
        val b64 = Base64.encodeToString(outputBytes, Base64.NO_WRAP)
        val dataUri = "data:image/jpeg;base64,$b64"
        return Triple(dataUri, finalW to finalH, outputBytes.size)
    }
}

data class RecordedVoiceNote(
    val base64Audio: String,
    val durationSec: Int,
    val waveform: List<Int>,
    val audioFile: File? = null,
    val durationMs: Long = durationSec * 1000L
)

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: android.media.MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L
    private val amplitudes = mutableListOf<Int>()

    fun start(): Boolean {
        cancel()
        return runCatching {
            val uploadDir = File(context.cacheDir, "media_upload").apply { mkdirs() }
            val file = File(uploadDir, "voice_note_${UUID.randomUUID()}.m4a")
            outputFile = file
            val mr = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                android.media.MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                android.media.MediaRecorder()
            }
            mr.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96000)
            mr.setAudioSamplingRate(44100)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            startTimeMs = System.currentTimeMillis()
            amplitudes.clear()
            true
        }.getOrDefault(false)
    }

    fun pollAmplitude(): Int {
        val raw = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        val norm = ((raw / 32767f) * 100f).roundToInt().coerceIn(12, 100)
        amplitudes.add(norm)
        return norm
    }

    fun stopAndEncode(): RecordedVoiceNote? {
        val mr = recorder ?: return null
        recorder = null
        val durationMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(1000L)
        val durationSec = (durationMs / 1000L).toInt().coerceAtLeast(1)
        return runCatching {
            mr.stop()
            mr.release()
            val file = outputFile ?: return null
            outputFile = null
            if (!file.exists() || file.length() <= 0L) return null
            val bytes = file.readBytes()
            val b64 = if (bytes.size <= 480_000) {
                "data:audio/mp4;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            } else {
                ""
            }
            val sampledWaveform = if (amplitudes.isEmpty()) {
                listOf(25, 45, 70, 50, 80, 60, 40, 30)
            } else {
                amplitudes.takeLast(28)
            }
            RecordedVoiceNote(
                base64Audio = b64,
                durationSec = durationSec,
                waveform = sampledWaveform,
                audioFile = file,
                durationMs = durationMs
            )
        }.getOrNull()
    }

    fun cancel() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        runCatching { outputFile?.delete() }
        outputFile = null
        amplitudes.clear()
    }
}

class VoiceNotePlayer(private val context: Context) {
    private var mediaPlayer: android.media.MediaPlayer? = null
    private var tempFile: File? = null

    fun play(messageId: String, base64Audio: String, onFinished: () -> Unit) {
        stop()
        runCatching {
            val cleanB64 = base64Audio.substringAfter("base64,", base64Audio)
            val bytes = Base64.decode(cleanB64, Base64.DEFAULT)
            val file = File(context.cacheDir, "play_${messageId.hashCode()}.m4a")
            file.writeBytes(bytes)
            tempFile = file
            val mp = android.media.MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                    onFinished()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onFinished()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
        }.onFailure {
            stop()
            onFinished()
        }
    }

    fun stop() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { tempFile?.delete() }
        tempFile = null
    }
}
