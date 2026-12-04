package com.example.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val publishedAt: String,
    val currentVersionLabel: String,
    val latestVersionLabel: String,
    val isUpdateAvailable: Boolean
)

object GitHubUpdateManager {

    const val TARGET_RELEASE_URL =
        "https://github.com/newu2040-beep/Mero-mayalu-/releases/tag/debug-apk-build-1-1"
    const val RELEASES_PAGE_URL = TARGET_RELEASE_URL
    const val DIRECT_LATEST_APK_URL =
        "https://github.com/newu2040-beep/Mero-mayalu-/releases/latest/download/app-debug.apk"
    private const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/newu2040-beep/Mero-mayalu-/releases/latest"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun fetchLatestRelease(
        currentVersionName: String,
        currentVersionCode: Int
    ): Result<GitHubReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(LATEST_RELEASE_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "MeroMayalu-Android/$currentVersionName")
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful || rawBody.isBlank()) {
                    throw IllegalStateException("GitHub release check failed (HTTP ${response.code}).")
                }
                parseReleaseJson(
                    rawJson = rawBody,
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode
                )
            }
        }
    }

    fun parseReleaseJson(
        rawJson: String,
        currentVersionName: String,
        currentVersionCode: Int
    ): GitHubReleaseInfo {
        val json = JSONObject(rawJson)
        val tagName = json.optString("tag_name", "").trim()
        val releaseName = json.optString("name", tagName).trim().ifBlank { tagName }
        val body = json.optString("body", "").trim()
        val htmlUrl = json.optString("html_url", RELEASES_PAGE_URL)
            .trim()
            .ifBlank { RELEASES_PAGE_URL }
        val publishedAt = json.optString("published_at", "").trim()

        var apkUrl = DIRECT_LATEST_APK_URL
        var apkSize = 0L
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "").trim()
                if (assetName.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                    apkUrl = downloadUrl
                    apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                    break
                }
            }
        }

        val remoteLabel = extractDisplayVersionLabel(tagName, releaseName)
        val isNewer = isRemoteReleaseNewer(
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode,
            remoteTag = tagName,
            remoteTitle = releaseName
        )

        return GitHubReleaseInfo(
            tagName = tagName,
            releaseName = releaseName,
            releaseNotes = body,
            releasePageUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            publishedAt = publishedAt,
            currentVersionLabel = currentVersionName,
            latestVersionLabel = remoteLabel,
            isUpdateAvailable = isNewer
        )
    }

    fun extractDisplayVersionLabel(tagName: String, releaseName: String): String {
        val semVerRegex = Regex("""v?(\d+(?:\.\d+){1,2}(?:\s+[A-Za-z0-9]+)?)""")
        semVerRegex.find(releaseName)?.groupValues?.getOrNull(1)?.let { return "v$it" }
        semVerRegex.find(tagName)?.groupValues?.getOrNull(1)?.let { return "v$it" }
        return tagName.ifBlank { releaseName.ifBlank { "Latest" } }
    }

    /**
     * Compares installed semantic version (e.g. "7.1 Elite") and versionCode against
     * remote GitHub release tag/title (e.g. "v7.2", "v8.0", or "debug-apk-build-15-1").
     */
    fun isRemoteReleaseNewer(
        currentVersionName: String,
        currentVersionCode: Int,
        remoteTag: String,
        remoteTitle: String
    ): Boolean {
        val currentSemVer = parseSemanticTuple(currentVersionName)
        val remoteSemVer = parseSemanticTuple(remoteTitle) ?: parseSemanticTuple(remoteTag)
        if (remoteSemVer != null && currentSemVer != null) {
            val cmp = compareTuples(remoteSemVer, currentSemVer)
            if (cmp != 0) return cmp > 0
        }
        val remoteBuildNum = extractCiBuildNumber(remoteTag) ?: extractCiBuildNumber(remoteTitle)
        if (remoteBuildNum != null && remoteBuildNum > currentVersionCode) {
            return true
        }
        return false
    }

    fun parseSemanticTuple(raw: String): Triple<Int, Int, Int>? {
        val match = Regex("""(?<![\d.])(\d+)\.(\d+)(?:\.(\d+))?(?![\d.])""").find(raw) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: 0
        val patch = match.groupValues[3].toIntOrNull() ?: 0
        return Triple(major, minor, patch)
    }

    private fun extractCiBuildNumber(raw: String): Int? {
        val match = Regex("""build-(\d+)(?:-\d+)?""", RegexOption.IGNORE_CASE).find(raw)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun compareTuples(a: Triple<Int, Int, Int>, b: Triple<Int, Int, Int>): Int {
        if (a.first != b.first) return a.first.compareTo(b.first)
        if (a.second != b.second) return a.second.compareTo(b.second)
        return a.third.compareTo(b.third)
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        val target = url.trim().ifBlank { TARGET_RELEASE_URL }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
