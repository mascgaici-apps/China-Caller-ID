package com.chinacallerid

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

internal data class GithubAppRelease(
    val versionName: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val apkSha256: String,
    val releaseUrl: String
)

internal object AppUpdateChecker {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/mascgaici-apps/China-Caller-ID/releases/latest"
    private const val APK_ASSET_NAME = "china-caller-id.apk"
    private const val EXPECTED_DOWNLOAD_PATH =
        "/mascgaici-apps/China-Caller-ID/releases/download/"

    fun fetchLatestRelease(): GithubAppRelease {
        val connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "China-Caller-ID-Android")
            instanceFollowRedirects = false
        }
        try {
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("GitHub 返回 HTTP $status")
            }
            val payload = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return parseLatestRelease(payload)
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseLatestRelease(payload: String): GithubAppRelease {
        val release = JSONObject(payload)
        require(!release.optBoolean("draft", true)) { "最新 Release 尚未发布" }
        require(!release.optBoolean("prerelease", true)) { "最新 Release 是预发布版本" }

        val tag = release.optString("tag_name")
        val version = VERSION_TAG.matchEntire(tag)?.groupValues?.get(1)
            ?: throw IllegalArgumentException("Release 标签版本号格式无效")
        val assets = release.optJSONArray("assets")
            ?: throw IllegalArgumentException("Release 没有 APK 附件")
        var apkUrl: String? = null
        var apkSha256: String? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            if (asset.optString("name") != APK_ASSET_NAME) continue
            val candidate = asset.optString("browser_download_url")
            val uri = runCatching { URI(candidate) }.getOrNull() ?: continue
            val digest = asset.optString("digest")
                .removePrefix("sha256:")
                .takeIf { it.matches(SHA256_HEX) }
                ?: continue
            if (uri.scheme == "https" &&
                uri.host == "github.com" &&
                uri.port == -1 &&
                uri.rawUserInfo == null &&
                uri.rawPath == "$EXPECTED_DOWNLOAD_PATH$tag/$APK_ASSET_NAME" &&
                uri.rawQuery == null &&
                uri.rawFragment == null &&
                asset.optString("content_type") == "application/vnd.android.package-archive" &&
                asset.optLong("size", 0L) > 0L
            ) {
                apkUrl = candidate
                apkSha256 = digest.lowercase()
                break
            }
        }
        val downloadUrl = apkUrl
            ?: throw IllegalArgumentException("Release 缺少有效的正式 APK 附件")
        val expectedSha256 = apkSha256
            ?: throw IllegalArgumentException("Release 缺少有效的 APK SHA-256 摘要")
        val releaseUrl = release.optString("html_url")
        val releaseUri = runCatching { URI(releaseUrl) }.getOrNull()
        require(
            releaseUri?.scheme == "https" &&
                releaseUri.host == "github.com" &&
                releaseUri.port == -1 &&
                releaseUri.rawUserInfo == null &&
                releaseUri.rawPath == "/mascgaici-apps/China-Caller-ID/releases/tag/$tag" &&
                releaseUri.rawQuery == null &&
                releaseUri.rawFragment == null
        ) { "Release 页面地址无效" }
        return GithubAppRelease(
            versionName = version,
            title = release.optString("name").ifBlank { "China Caller ID $version" },
            notes = release.optString("body").take(12_000),
            apkUrl = downloadUrl,
            apkSha256 = expectedSha256,
            releaseUrl = releaseUrl
        )
    }

    internal fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = parseVersionParts(latest)
        val currentParts = parseVersionParts(current)
        val length = maxOf(latestParts.size, currentParts.size)
        for (index in 0 until length) {
            val left = latestParts.getOrElse(index) { 0 }
            val right = currentParts.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        require(VERSION_TAG.matches(version)) { "版本号格式无效" }
        return version.split('.').map(String::toInt)
    }

    private val VERSION_TAG = Regex("^v?(\\d+(?:\\.\\d+){1,3})$")
    private val SHA256_HEX = Regex("^[0-9a-fA-F]{64}$")
}
