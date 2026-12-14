package com.chinacallerid

import android.app.DownloadManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.widget.Toast

/**
 * Bridges a completed DownloadManager transfer into Android's package installer.
 * The OS still owns the final confirmation and installation decision.
 */
class AppUpdateDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        if (downloadId <= 0L) return

        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        if (preferences.getLong(KEY_DOWNLOAD_ID, -1L) != downloadId) return
        val expectedSha256 = preferences.getString(KEY_EXPECTED_SHA256, null)
        preferences.edit()
            .remove(KEY_DOWNLOAD_ID)
            .remove(KEY_EXPECTED_SHA256)
            .apply()

        val pendingResult = goAsync()
        Thread({
            try {
                val manager = context.getSystemService(DownloadManager::class.java)
                    ?: throw IllegalStateException("系统下载服务不可用")
                val query = manager.query(DownloadManager.Query().setFilterById(downloadId))
                    ?: throw IllegalStateException("无法读取下载任务")
                val downloadedUri = query.use { cursor ->
                    if (!cursor.moveToFirst()) throw IllegalStateException("下载任务不存在")
                    val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    if (statusIndex < 0 || cursor.getInt(statusIndex) != DownloadManager.STATUS_SUCCESSFUL) {
                        throw IllegalStateException("更新包下载未成功")
                    }
                    manager.getUriForDownloadedFile(downloadId)
                        ?: throw IllegalStateException("找不到已下载的 APK 文件")
                }
                val digest = expectedSha256
                    ?: throw SecurityException("缺少更新包完整性校验信息")
                context.contentResolver.openInputStream(downloadedUri)?.use { input ->
                    ApkDigestVerifier.verify(input, digest)
                } ?: throw IllegalStateException("无法读取更新包进行完整性校验")
                installDownloadedApk(context, downloadedUri)
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    "更新包已下载，但无法启动系统安装：${error.message ?: "未知错误"}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                pendingResult.finish()
            }
        }, "caller-id-package-install").apply { isDaemon = true }.start()
    }

    private fun installDownloadedApk(context: Context, apkUri: Uri) {
        val installer = context.packageManager.packageInstaller
        val parameters = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            .apply { setAppPackageName(EXPECTED_PACKAGE) }
        val sessionId = installer.createSession(parameters)
        try {
            installer.openSession(sessionId).use { session ->
                val input = context.contentResolver.openInputStream(apkUri)
                    ?: throw IllegalStateException("无法读取下载的 APK")
                input.use { source ->
                    session.openWrite("base.apk", 0, -1).use { destination ->
                        source.copyTo(destination)
                        session.fsync(destination)
                    }
                }
                val callback = Intent(context, AppUpdateInstallStatusReceiver::class.java)
                val mutabilityFlag =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or mutabilityFlag
                val pendingIntent = PendingIntent.getBroadcast(context, sessionId, callback, flags)
                session.commit(pendingIntent.intentSender)
            }
        } catch (error: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            throw error
        }
    }

    companion object {
        const val PREFERENCES = "caller_id_update"
        const val KEY_DOWNLOAD_ID = "pending_download_id"
        const val KEY_EXPECTED_SHA256 = "expected_apk_sha256"
        private const val EXPECTED_PACKAGE = "com.chinacallerid"
    }
}

/** Receives PackageInstaller's result and launches its mandatory confirmation UI. */
class AppUpdateInstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT) as? Intent
                }
                confirmation?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (confirmation != null) {
                    runCatching { context.startActivity(confirmation) }.onFailure {
                        Toast.makeText(context, "请从系统安装确认界面完成更新。", Toast.LENGTH_LONG).show()
                    }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Toast.makeText(context, "China Caller ID 更新安装成功。", Toast.LENGTH_LONG).show()
            }
            else -> {
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    ?.takeIf { it.isNotBlank() } ?: "系统未能完成安装"
                Toast.makeText(context, "更新安装未完成：$message", Toast.LENGTH_LONG).show()
            }
        }
    }
}
