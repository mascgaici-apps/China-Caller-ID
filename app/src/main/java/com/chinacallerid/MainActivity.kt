package com.chinacallerid

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import android.telephony.SubscriptionManager
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.chinacallerid.caller.CallerNotificationStatus
import com.chinacallerid.caller.CallerRegionNotification
import com.chinacallerid.diagnostics.NetworkDiagnostics
import com.chinacallerid.diagnostics.DisplayInfoCallbackPolicy

class MainActivity : Activity() {
    private lateinit var report: TextView
    private var telephonyCallback: Any? = null
    private var isStarted = false
    private var callbackTelephonyManager: TelephonyManager? = null
    private var callbackSubscriptionId: Int = SubscriptionManager.INVALID_SUBSCRIPTION_ID
    private var displayCallbackGeneration: Long = 0L
    private var subscriptionManager: SubscriptionManager? = null
    private var subscriptionsChangedListener: SubscriptionManager.OnSubscriptionsChangedListener? = null
    private var defaultDataReceiverRegistered = false
    private val defaultDataSubscriptionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshDisplayInfoSubscription()
        }
    }
    private var displayNetworkType: Int? = null
    private var overrideNetworkType: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        content.addView(TextView(this).apply { text = "China Caller ID"; textSize = 26f })
        content.addView(TextView(this).apply {
            text = "来电归属地 · 中国联通 5G 诊断"
            textSize = 15f
            setPadding(0, 8, 0, 20)
        })
        content.addView(Button(this).apply {
            text = "授权网络诊断与通知权限"
            setOnClickListener { requestAppPermissions() }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "刷新设备与网络诊断"
            setOnClickListener { refreshReport() }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "启用来电筛选角色"
            setOnClickListener { requestScreeningRole() }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "分享诊断报告"
            setOnClickListener {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "China Caller ID 网络诊断")
                    putExtra(Intent.EXTRA_TEXT, report.text.toString())
                }
                startActivity(Intent.createChooser(send, "分享诊断报告"))
            }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "检查软件更新"
            setOnClickListener { checkForUpdates(this) }
        }, matchWidth())
        report = TextView(this).apply { textSize = 14f; setTextIsSelectable(true) }
        content.addView(report, matchWidth())
        val root = ScrollView(this).apply {
            addView(content)
            if (Build.VERSION.SDK_INT >= 35) {
                // Android 15+ enforces edge-to-edge for apps targeting API 35.
                // Keep the scrollable content clear of system bars and display cutouts.
                setOnApplyWindowInsetsListener { view, insets ->
                    val safeInsets = insets.getInsets(
                        WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                    )
                    view.setPadding(
                        safeInsets.left, safeInsets.top,
                        safeInsets.right, safeInsets.bottom
                    )
                    insets
                }
                window.decorView.post { window.decorView.requestApplyInsets() }
            }
        }
        setContentView(root)
        refreshReport()
    }

    override fun onStart() {
        super.onStart()
        isStarted = true
        registerSubscriptionsChangedListener()
        registerDefaultDataSubscriptionReceiver()
        startDisplayInfoListener()
        // Refresh permission/role and SIM state when returning from system settings.
        refreshReport()
    }

    override fun onStop() {
        isStarted = false
        unregisterDefaultDataSubscriptionReceiver()
        unregisterSubscriptionsChangedListener()
        stopDisplayInfoListener()
        super.onStop()
    }

    private fun registerSubscriptionsChangedListener() {
        if (subscriptionsChangedListener != null) return
        val manager = getSystemService(SubscriptionManager::class.java) ?: return
        val listener = object : SubscriptionManager.OnSubscriptionsChangedListener() {
            override fun onSubscriptionsChanged() {
                refreshDisplayInfoSubscription()
            }
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                manager.addOnSubscriptionsChangedListener(mainExecutor, listener)
            } else {
                @Suppress("DEPRECATION")
                manager.addOnSubscriptionsChangedListener(listener)
            }
            subscriptionManager = manager
            subscriptionsChangedListener = listener
        } catch (_: SecurityException) {
            // Manual diagnostics remain available if the vendor denies listener registration.
        } catch (_: IllegalStateException) {
            // Ignore vendor callbacks rejected during activity teardown.
        }
    }

    private fun unregisterSubscriptionsChangedListener() {
        val listener = subscriptionsChangedListener ?: return
        runCatching { subscriptionManager?.removeOnSubscriptionsChangedListener(listener) }
        subscriptionsChangedListener = null
        subscriptionManager = null
    }

    /**
     * Subscription-list callbacks do not necessarily fire when only the preferred
     * mobile-data SIM changes. Observe the system's dedicated protected broadcast too.
     */
    private fun registerDefaultDataSubscriptionReceiver() {
        if (defaultDataReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED)
            addAction(SubscriptionManager.ACTION_DEFAULT_SUBSCRIPTION_CHANGED)
        }
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(defaultDataSubscriptionReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(defaultDataSubscriptionReceiver, filter)
            }
            defaultDataReceiverRegistered = true
        } catch (_: SecurityException) {
            // The diagnostic screen still refreshes when manually opened or resumed.
        } catch (_: IllegalStateException) {
            // Ignore registration rejected during activity teardown.
        }
    }

    private fun unregisterDefaultDataSubscriptionReceiver() {
        if (!defaultDataReceiverRegistered) return
        runCatching { unregisterReceiver(defaultDataSubscriptionReceiver) }
        defaultDataReceiverRegistered = false
    }

    private fun refreshDisplayInfoSubscription() {
        runOnUiThread {
            if (!isStarted) return@runOnUiThread
            val selectedSubscriptionId = SubscriptionManager.getDefaultDataSubscriptionId()
            if (selectedSubscriptionId != callbackSubscriptionId) {
                stopDisplayInfoListener()
                displayNetworkType = null
                overrideNetworkType = null
                startDisplayInfoListener()
            }
            refreshReport()
        }
    }

    private fun startDisplayInfoListener() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return
        val defaultDataSubscriptionId = SubscriptionManager.getDefaultDataSubscriptionId()
        if (telephonyCallback != null && callbackSubscriptionId == defaultDataSubscriptionId) return
        if (telephonyCallback != null) stopDisplayInfoListener()
        val baseTelephonyManager = getSystemService(TelephonyManager::class.java) ?: return
        val callbackManager = SubscriptionTelephonyManagerSelector.select(
            baseTelephonyManager,
            defaultDataSubscriptionId,
            SubscriptionManager.INVALID_SUBSCRIPTION_ID
        ) { manager, subscriptionId ->
            manager.createForSubscriptionId(subscriptionId)
        } ?: run {
            // Without a valid subscription-specific manager, do not attach the
            // default-data callback to an arbitrary SIM.
            callbackSubscriptionId = SubscriptionManager.INVALID_SUBSCRIPTION_ID
            displayNetworkType = null
            overrideNetworkType = null
            return
        }
        val listenerSubscriptionId = defaultDataSubscriptionId
        val listenerGeneration = ++displayCallbackGeneration
        val callback = object : TelephonyCallback(), TelephonyCallback.DisplayInfoListener {
            override fun onDisplayInfoChanged(info: TelephonyDisplayInfo) {
                // Unregistering cannot retract a callback already queued on the executor.
                // Also reject callbacks belonging to the previous default-data SIM.
                if (!DisplayInfoCallbackPolicy.shouldApply(
                        isStarted, callbackSubscriptionId, listenerSubscriptionId,
                        displayCallbackGeneration, listenerGeneration
                    )
                ) return
                displayNetworkType = info.networkType
                overrideNetworkType = info.overrideNetworkType
                refreshReport()
            }
        }
        try {
            callbackManager.registerTelephonyCallback(mainExecutor, callback)
            telephonyCallback = callback
            callbackTelephonyManager = callbackManager
            callbackSubscriptionId = defaultDataSubscriptionId
        } catch (_: SecurityException) {
            telephonyCallback = null
            callbackTelephonyManager = null
            callbackSubscriptionId = SubscriptionManager.INVALID_SUBSCRIPTION_ID
            displayNetworkType = null
            overrideNetworkType = null
        } catch (_: IllegalStateException) {
            telephonyCallback = null
            callbackTelephonyManager = null
            callbackSubscriptionId = SubscriptionManager.INVALID_SUBSCRIPTION_ID
            displayNetworkType = null
            overrideNetworkType = null
        }
    }

    private fun stopDisplayInfoListener() {
        // Invalidate already-queued callbacks before unregistering the old listener.
        displayCallbackGeneration++
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val callback = telephonyCallback as? TelephonyCallback
            if (callback != null) {
                // The exact manager used during registration is retained with the callback.
                // If it is absent, there is no safe manager to unregister against.
                callbackTelephonyManager?.let { registeredManager ->
                    runCatching { registeredManager.unregisterTelephonyCallback(callback) }
                }
            }
        }
        telephonyCallback = null
        callbackTelephonyManager = null
        callbackSubscriptionId = SubscriptionManager.INVALID_SUBSCRIPTION_ID
        // Never carry the previous SIM's 5G indicator across pause/resume or SIM switches.
        displayNetworkType = null
        overrideNetworkType = null
    }


    private fun checkForUpdates(button: Button) {
        button.isEnabled = false
        button.text = "正在检查 GitHub 版本…"
        Thread({
            val result = runCatching { AppUpdateChecker.fetchLatestRelease() }
            runOnUiThread {
                button.isEnabled = true
                button.text = "检查软件更新"
                if (isFinishing || isDestroyed) return@runOnUiThread
                result.onSuccess { release ->
                    val currentVersion = runCatching {
                        if (Build.VERSION.SDK_INT >= 33) {
                            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0)).versionName
                        } else {
                            @Suppress("DEPRECATION")
                            packageManager.getPackageInfo(packageName, 0).versionName
                        }
                    }.getOrNull().orEmpty()
                    if (currentVersion.isBlank()) {
                        Toast.makeText(this, "无法读取当前软件版本。", Toast.LENGTH_LONG).show()
                    } else if (!AppUpdateChecker.isNewerVersion(release.versionName, currentVersion)) {
                        Toast.makeText(this, "当前已是最新版本（$currentVersion）。", Toast.LENGTH_LONG).show()
                    } else {
                        val notes = release.notes.ifBlank { "本次更新未提供版本说明。" }
                        AlertDialog.Builder(this)
                            .setTitle("发现新版本 ${release.versionName}")
                            .setMessage("${release.title}\n\n$notes")
                            .setNegativeButton("稍后") { dialog, _ -> dialog.dismiss() }
                            .setNeutralButton("版本页面") { _, _ ->
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.releaseUrl)))
                            }
                            .setPositiveButton("下载更新") { _, _ -> downloadUpdate(release) }
                            .show()
                    }
                }.onFailure { error ->
                    Toast.makeText(
                        this,
                        "检查更新失败：${error.message ?: "网络或 GitHub 暂时不可用"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }, "github-update-check").apply { isDaemon = true }.start()
    }

    private fun downloadUpdate(release: GithubAppRelease) {
        val downloadManager = getSystemService(DownloadManager::class.java)
        if (downloadManager == null) {
            Toast.makeText(this, "系统下载服务不可用。", Toast.LENGTH_LONG).show()
            return
        }
        runCatching {
            val request = DownloadManager.Request(Uri.parse(release.apkUrl)).apply {
                setTitle("China Caller ID ${release.versionName}")
                setDescription("正在下载正式签名更新包")
                setMimeType("application/vnd.android.package-archive")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalFilesDir(
                    this@MainActivity,
                    Environment.DIRECTORY_DOWNLOADS,
                    "China-Caller-ID-${release.versionName}.apk"
                )
            }
            downloadManager.enqueue(request)
        }.onSuccess {
            Toast.makeText(
                this,
                "已开始下载。下载完成后，点击系统下载通知安装更新。",
                Toast.LENGTH_LONG
            ).show()
        }.onFailure { error ->
            Toast.makeText(this, "无法开始下载：${error.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = 12 }

    private fun requestAppPermissions() {
        val requested = mutableListOf(Manifest.permission.READ_PHONE_STATE)
        if (Build.VERSION.SDK_INT >= 33) requested += Manifest.permission.POST_NOTIFICATIONS
        val missing = requested.distinct().filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            startDisplayInfoListener()
            report.text = "所需诊断与通知权限已授权。\n\n" + report.text
        } else {
            requestPermissions(missing.toTypedArray(), REQUEST_PERMISSIONS)
        }
    }

    private fun requestScreeningRole() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            report.text = "此 Android 版本不支持来电筛选角色。\n\n" + report.text
            return
        }
        val manager = getSystemService(RoleManager::class.java)
        if (manager == null) {
            report.text = "系统来电筛选角色服务不可用。\n\n" + report.text
            return
        }
        if (!manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            report.text = "系统未提供来电筛选角色。\n\n" + report.text
        } else if (manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
            report.text = "来电筛选角色已启用。请注意：系统可能会改变其他来电筛选应用的角色状态。\n\n" + report.text
        } else {
            report.text = "即将请求 Android 来电筛选角色。授予后仍会放行所有来电；请先确认不会影响你正在使用的骚扰拦截服务。\n\n" + report.text
            startActivityForResult(manager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), REQUEST_CALL_SCREENING)
        }
    }

    @Deprecated("Legacy callback retained for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CALL_SCREENING) {
            refreshReport()
            val outcome = if (resultCode == RESULT_OK) "来电筛选角色已授予。" else "未授予来电筛选角色。"
            report.text = "$outcome\n\n" + report.text
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSIONS) {
            refreshReport()
            if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                registerSubscriptionsChangedListener()
            }
            startDisplayInfoListener()
        }
    }

    private fun refreshReport() {
        val baseTelephonyManager = getSystemService(TelephonyManager::class.java)
        val defaultDataSubscriptionId = SubscriptionManager.getDefaultDataSubscriptionId()
        val tm = baseTelephonyManager?.let { base ->
            SubscriptionTelephonyManagerSelector.select(
                base,
                defaultDataSubscriptionId,
                SubscriptionManager.INVALID_SUBSCRIPTION_ID
            ) { manager, subscriptionId ->
                manager.createForSubscriptionId(subscriptionId)
            }
        }
        val permission = checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        val dataType = if (permission) tm?.let { runCatching { it.dataNetworkType }.getOrNull() } else null
        val sim = if (permission) tm?.let { runCatching { it.simOperatorName }.getOrNull() } else null
        val network = if (permission) tm?.let { runCatching { it.networkOperatorName }.getOrNull() } else null
        val subscriptionSummary = buildSubscriptionSummary(permission)
        val radioVersion = runCatching { Build.getRadioVersion() }.getOrNull()
        val diagnostics = NetworkDiagnostics.buildReport(
            Build.MODEL, Build.MANUFACTURER, Build.VERSION.RELEASE, Build.DISPLAY,
            dataType, sim, network, permission, displayNetworkType, overrideNetworkType,
            subscriptionSummary, radioVersion
        )
        report.text = buildString {
            appendLine(buildPermissionStatusSummary())
            appendLine()
            append(diagnostics)
        }
    }

    private fun buildPermissionStatusSummary(): String = buildString {
        val phoneStateGranted =
            checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        appendLine("权限与功能状态")
        appendLine("电话状态诊断权限：${if (phoneStateGranted) "已授权" else "未授权"}")
        if (Build.VERSION.SDK_INT >= 33) {
            val notificationsGranted =
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            appendLine("通知运行时权限：${if (notificationsGranted) "已授权" else "未授权（归属地通知无法显示）"}")
        } else {
            appendLine("通知运行时权限：当前 Android 版本不单独提供")
        }
        val notificationManager = getSystemService(NotificationManager::class.java)
        val appNotificationsEnabled = runCatching {
            notificationManager?.areNotificationsEnabled()
        }.getOrNull()
        val callerChannelImportance = runCatching {
            notificationManager?.getNotificationChannel(CallerRegionNotification.CHANNEL_ID)?.importance
        }.getOrNull()
        appendLine(
            "来电归属地通知状态：${
                CallerNotificationStatus.describe(appNotificationsEnabled, callerChannelImportance)
            }"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            val screeningStatus = when {
                roleManager == null -> "系统服务不可用"
                !roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) -> "系统不支持"
                roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) -> "已启用"
                else -> "未启用"
            }
            appendLine("来电筛选角色：$screeningStatus")
            if (screeningStatus == "已启用") {
                append("来电会先放行，再进行后台归属地查询；不会主动拦截来电。")
            } else {
                append("启用后才能执行来电归属地查询；授予角色前请确认不会影响其他来电筛选应用。")
            }
        } else {
            append("来电筛选角色：当前 Android 版本不支持")
        }
    }

    private fun buildSubscriptionSummary(hasPhoneStatePermission: Boolean): String {
        // Permission may have been revoked after refreshReport() computed its snapshot.
        // Re-check immediately before the protected SubscriptionManager access.
        if (!hasPhoneStatePermission ||
            checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED
        ) return "未授权电话状态权限，无法读取 SIM 卡槽信息。"
        val subscriptionManager = getSystemService(SubscriptionManager::class.java)
            ?: return "系统未提供 SIM 订阅管理服务。"
        val activeSubscriptions = runCatching {
            subscriptionManager.activeSubscriptionInfoList
        }.getOrNull() ?: return "当前无法读取有效 SIM 卡信息。"
        if (activeSubscriptions.isEmpty()) return "未检测到已启用的 SIM 卡。"

        val defaultDataSubscriptionId = SubscriptionManager.getDefaultDataSubscriptionId()
        val baseTelephonyManager = getSystemService(TelephonyManager::class.java)
            ?: return "系统未提供电话网络服务，无法读取各 SIM 卡网络信息。"
        return buildString {
            activeSubscriptions.sortedBy { it.simSlotIndex }.forEach { info ->
                val perSimManager = SubscriptionTelephonyManagerSelector.select(
                    baseTelephonyManager,
                    info.subscriptionId,
                    SubscriptionManager.INVALID_SUBSCRIPTION_ID
                ) { manager, subscriptionId ->
                    manager.createForSubscriptionId(subscriptionId)
                }
                val operator = runCatching { perSimManager?.simOperatorName }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: info.carrierName?.toString()?.takeIf { it.isNotBlank() } ?: "未知运营商"
                val registeredNetwork = runCatching { perSimManager?.networkOperatorName }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: "不可读取"
                val networkType = runCatching { perSimManager?.dataNetworkType }.getOrNull()
                appendLine("SIM 卡槽 ${info.simSlotIndex + 1}：$operator")
                appendLine("默认移动数据卡：${if (info.subscriptionId == defaultDataSubscriptionId) "是" else "否"}")
                appendLine("该卡数据网络：${NetworkDiagnostics.networkTypeLabel(networkType)}")
                appendLine("该卡注册运营商：$registeredNetwork")
            }
        }.trimEnd()
    }

    companion object {
        private const val ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED =
            "android.intent.action.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED"
        private const val REQUEST_CALL_SCREENING = 1001
        private const val REQUEST_PERMISSIONS = 1002
    }
}
