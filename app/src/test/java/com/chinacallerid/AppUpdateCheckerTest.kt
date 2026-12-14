package com.chinacallerid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppUpdateCheckerTest {
    @Test
    fun comparesDottedVersionsNumerically() {
        assertTrue(AppUpdateChecker.isNewerVersion("0.10.0", "0.9.9"))
        assertTrue(AppUpdateChecker.isNewerVersion("1.0.0", "0.99.99"))
        assertFalse(AppUpdateChecker.isNewerVersion("0.2.0", "0.2.0"))
        assertFalse(AppUpdateChecker.isNewerVersion("0.2.0", "0.3.0"))
        assertFalse(AppUpdateChecker.isNewerVersion("0.2", "0.2.0"))
    }

    @Test
    fun parsesPublishedReleaseAndExpectedApkAsset() {
        val release = AppUpdateChecker.parseLatestRelease(releaseJson())
        assertEquals("0.3.0", release.versionName)
        assertEquals("China Caller ID 0.3.0", release.title)
        assertEquals("https://github.com/mascgaici-apps/China-Caller-ID/releases/download/v0.3.0/china-caller-id.apk", release.apkUrl)
        assertEquals("a".repeat(64), release.apkSha256)
        assertEquals("修复与改进", release.notes)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDraftRelease() {
        AppUpdateChecker.parseLatestRelease(releaseJson().replace("\"draft\":false", "\"draft\":true"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsReleaseWithoutExpectedApk() {
        AppUpdateChecker.parseLatestRelease(releaseJson().replace("china-caller-id.apk", "other.apk"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonGitHubDownloadUrl() {
        AppUpdateChecker.parseLatestRelease(
            releaseJson().replace(
                "https://github.com/mascgaici-apps/China-Caller-ID/releases/download/",
                "https://example.com/releases/download/"
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsApkAssetWithUnexpectedContentType() {
        AppUpdateChecker.parseLatestRelease(
            releaseJson().replace(
                "application/vnd.android.package-archive",
                "application/octet-stream"
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonStandardDownloadPort() {
        AppUpdateChecker.parseLatestRelease(
            releaseJson().replace("https://github.com/", "https://github.com:8443/")
        )
    }


    @Test(expected = IllegalArgumentException::class)
    fun rejectsApkAssetFromDifferentReleaseTag() {
        AppUpdateChecker.parseLatestRelease(
            releaseJson().replace(
                "/releases/download/v0.3.0/china-caller-id.apk",
                "/releases/download/v9.9.9/china-caller-id.apk"
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsApkAssetUrlWithQueryOrFragment() {
        AppUpdateChecker.parseLatestRelease(
            releaseJson().replace(
                "/releases/download/v0.3.0/china-caller-id.apk",
                "/releases/download/v0.3.0/china-caller-id.apk?source=untrusted"
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsReleasePageForDifferentTag() {
        AppUpdateChecker.parseLatestRelease(
            releaseJson().replace(
                "/releases/tag/v0.3.0",
                "/releases/tag/v9.9.9"
            )
        )
    }


    @Test(expected = IllegalArgumentException::class)
    fun rejectsReleaseWithoutApkDigest() {
        AppUpdateChecker.parseLatestRelease(
            releaseJson().replace("\"digest\":\"sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\",", "")
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMalformedApkDigest() {
        AppUpdateChecker.parseLatestRelease(
            releaseJson().replace("\"digest\":\"sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\"", "\"digest\":\"md5:abcd\"")
        )
    }

    private fun releaseJson(): String = """
        {
          "tag_name":"v0.3.0",
          "name":"China Caller ID 0.3.0",
          "body":"修复与改进",
          "draft":false,
          "prerelease":false,
          "html_url":"https://github.com/mascgaici-apps/China-Caller-ID/releases/tag/v0.3.0",
          "assets":[{
            "name":"china-caller-id.apk",
            "browser_download_url":"https://github.com/mascgaici-apps/China-Caller-ID/releases/download/v0.3.0/china-caller-id.apk",
            "content_type":"application/vnd.android.package-archive",
            "digest":"sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
            "size":123456
          }]
        }
    """.trimIndent()
}
