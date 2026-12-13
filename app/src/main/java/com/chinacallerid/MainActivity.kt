package com.chinacallerid

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import android.telephony.SubscriptionManager
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.chinacallerid.caller.CallerNotificationStatus
import com.chinacallerid.caller.CallerRegionNotification
import com.chinacallerid.caller.CallerRegionOverlayService
import com.chinacallerid.diagnostics.NetworkDiagnostics
import com.chinacallerid.diagnostics.DisplayInfoCallbackPolicy

class MainActivity : Activity() {
    private lateinit var report: TextView
    private lateinit var overlayDisplaySwitch: Switch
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
            text = "号码归属地自动悬浮显示 · 中国联通 5G 诊断"
            textSize = 15f
            setPadding(0, 8, 0, 20)
        })
        overlayDisplaySwitch = Switch(this).apply {
            text = "号码归属地悬浮显示"
            textSize = 16f
            isChecked = com.chinacallerid.caller.OverlayDisplaySettings.isEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, enabled ->
                com.chinacallerid.caller.OverlayDisplaySettings.setEnabled(this@MainActivity, enabled)
            }
        }
        content.addView(overlayDisplaySwitch, matchWidth())
        content.addView(Button(this).apply {
            text = "检查归属地显示服务"
            setOnClickListener {
                val enabled = isOverlayAccessibilityEnabled()
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("归属地显示服务")
                    .setMessage(
                        if (enabled) "号码界面识别服务已启用。当前版本使用 Android 无障碍专用悬浮层，不再依赖普通应用悬浮窗权限。"
                        else "请先启用号码界面识别服务。当前版本使用 Android 无障碍专用悬浮层，不需要单独授予“显示在其他应用上层”权限。"
                    )
                    .setPositiveButton("知道了", null)
                    .show()
            }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "启用号码界面识别服务"
            setOnClickListener { explainAndOpenAccessibilitySettings() }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "后台常驻与省电设置"
            setOnClickListener {
                runCatching {
                    startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }.onFailure {
                    runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
                        .onFailure {
                            Toast.makeText(this@MainActivity, "无法打开系统设置。", Toast.LENGTH_LONG).show()
                        }
                }
            }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "授权网络诊断与通知权限"
            setOnClickListener { requestAppPermissions() }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "刷新设备与网络诊断"
            setOnClickListener { refreshReport() }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "查看归属地识别诊断"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("归属地显示链路诊断")
                    .setMessage(com.chinacallerid.caller.CallerRegionOverlayDiagnostics.report(this@MainActivity))
                    .setPositiveButton("知道了", null)
                    .setNeutralButton("分享诊断") { _, _ ->
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "China Caller ID 识别链路诊断")
                            putExtra(Intent.EXTRA_TEXT, com.chinacallerid.caller.CallerRegionOverlayDiagnostics.report(this@MainActivity))
                        }
                        startActivity(Intent.createChooser(send, "分享识别诊断"))
                    }
                    .setNegativeButton("重置计数") { _, _ ->
                        com.chinacallerid.caller.CallerRegionOverlayDiagnostics.reset(this@MainActivity)
                        Toast.makeText(this@MainActivity, "识别诊断计数已重置。", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "启用来电筛选角色（通知辅助）"
            setOnClickListener { requestScreeningRole() }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "分享诊断报告"
            setOnClickListener {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "China Caller ID 网络诊断")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        report.text.toString() + "\n\n" +
                            com.chinacallerid.caller.CallerRegionOverlayDiagnostics.report(this@MainActivity)
                    )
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
        syncOverlayDisplaySwitch()
        isStarted = true
        registerSubscriptionsChangedListener()
        registerDefaultDataSubscriptionReceiver()
        startDisplayInfoListener()
        refreshReport()
    }

    override fun onStop() {
        isStarted = false
        unregisterDefaultDataSubscriptionReceiver()
        unregisterSubscriptionsChangedListener()
        stopDisplayInfoListener()
        super.onStop()
    }

    private fun syncOverlayDisplaySwitch() {
        if (!::overlayDisplaySwitch.isInitialized) return
        val enabled = com.chinacallerid.caller.OverlayDisplaySettings.isEnabled(this)
        if (overlayDisplaySwitch.isChecked != enabled) {
            // Refresh the UI from Quick Settings without writing the same
            // preference back or emitting a redundant change broadcast.
            overlayDisplaySwitch.setOnCheckedChangeListener(null)
            overlayDisplaySwitch.isChecked = enabled
            overlayDisplaySwitch.setOnCheckedChangeListener { _, checked ->
                com.chinacallerid.caller.OverlayDisplaySettings.setEnabled(this, checked)
            }
        }
    }

    private fun explainAndOpenAccessibilitySettings() {
        AlertDialog.Builder(this)
            .setTitle("启用号码界面识别")
            .setMessage("此服务仅在代码限定的三星/Android 电话拨号器、联系人、短信和系统来电界面中，读取当前可见的号码文字及其屏幕位置，用于在本机查询归属地并显示标签。它不会读取其他应用的页面，不会上传屏幕内容或号码，也不会执行点击、拨号、接听、拒接或挂断操作。Android 要求你在无障碍设置中手动启用此服务。请仅在你理解并接受此权限用途后开启。")
            .setNegativeButton("暂不") { dialog, _ -> dialog.dismiss() }
            .setPositiveButton("打开无障碍设置") { _, _ ->
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .show()
    }

    private fun isOverlayAccessibilityEnabled(): Boolean {
        val expected = ComponentName(this, CallerRegionOverlayService::class.java)
            .flattenToString()
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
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
        } catch (_: IllegalStateException) {
        }
    }

    private fun unregisterSubscriptionsChangedListener() {
        val listener = subscriptionsChangedListener ?: return
        runCatching { subscriptionManager?.removeOnSubscriptionsChangedListener(listener) }
        subscriptionsChangedListener = null
        subscriptionManager = null
    }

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
        } catch (_: IllegalStateException) {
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
        ) { manager, subscriptionId -> manager.createForSubscriptionId(subscriptionId) } ?: run {
            callbackSubscriptionId = SubscriptionManager.INVALID_SUBSCRIPTION_ID
            displayNetworkType = null
            overrideNetworkType = null
            return
        }
        val listenerSubscriptionId = defaultDataSubscriptionId
        val listenerGeneration = ++displayCallbackGeneration
        val callback = object : TelephonyCallback(), TelephonyCallback.DisplayInfoListener {
            override fun onDisplayInfoChanged(info: TelephonyDisplayInfo) {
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
        displayCallbackGeneration++
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val callback = telephonyCallback as? TelephonyCallback
            if (callback != null) {
                callbackTelephonyManager?.let { registeredManager ->
                    runCatching { registeredManager.unregisterTelephonyCallback(callback) }
                }
            }
        }
        telephonyCallback = null
        callbackTelephonyManager = null
        callbackSubscriptionId = SubscriptionManager.INVALID_SUBSCRIPTION_ID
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
                    } else if (AppUpdateChecker.isNewerVersion(currentVersion, release.versionName)) {
                        Toast.makeText(
                            this,
                            "当前安装版本为 $currentVersion，高于最新正式发布版本 ${release.versionName}。当前安装的可能是尚未发布到正式更新通道的测试构建。",
                            Toast.LENGTH_LONG
                        ).show()
                    } else if (!AppUpdateChecker.isNewerVersion(release.versionName, currentVersion)) {
                        Toast.makeText(this, "当前已是最新正式版本（$currentVersion）。", Toast.LENGTH_LONG).show()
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
                        this, "检查更新失败：${error.message ?: "网络或 GitHub 暂时不可用"}",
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
                    this@MainActivity, Environment.DIRECTORY_DOWNLOADS,
                    "China-Caller-ID-${release.versionName}.apk"
                )
            }
            downloadManager.enqueue(request)
        }.onSuccess {
            Toast.makeText(this, "已开始下载。下载完成后，点击系统下载通知安装更新。", Toast.LENGTH_LONG).show()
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
            report.text = "来电筛选角色已启用。\n\n" + report.text
        } else {
            report.text = "即将请求 Android 来电筛选角色。授予后仍会放行所有来电；此角色仅用于通知辅助，不是悬浮显示的必要条件。\n\n" + report.text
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
                base, defaultDataSubscriptionId, SubscriptionManager.INVALID_SUBSCRIPTION_ID
            ) { manager, subscriptionId -> manager.createForSubscriptionId(subscriptionId) }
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
        val phoneStateGranted = checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        appendLine("权限与功能状态")
        appendLine("电话状态诊断权限：${if (phoneStateGranted) "已授权" else "未授权"}")
        appendLine("归属地显示层：Android 无障碍专用悬浮层（不依赖普通悬浮窗权限）")
        val overlayEnabled = isOverlayAccessibilityEnabled()
        appendLine("号码界面识别服务：${if (overlayEnabled) "已启用" else "未启用（需在无障碍设置中手动开启）"}")
        val serviceConnected = com.chinacallerid.caller.CallerRegionServiceRuntime.isConnected
        appendLine("当前服务连接：${if (serviceConnected) "Android 已实际绑定，无障碍服务正在运行" else if (overlayEnabled) "设置中已启用，但当前尚未观察到系统绑定；可重新进入无障碍设置检查" else "未运行；需先启用号码界面识别服务"}")
        appendLine("后台运行：${if (serviceConnected) "由 Android 无障碍服务托管；划掉应用任务不会主动停止" else "当前未确认服务处于运行状态"}")
        appendLine("开机恢复机制：${if (overlayEnabled) "已启用 Android 无障碍服务的系统重绑定机制；重启后仍需以此处实际绑定状态为准" else "未就绪；请先手动启用号码界面识别服务"}")
        appendLine("低功耗策略：事件触发式识别；空闲时不进行定时轮询或持续唤醒。")
        val powerManager = getSystemService(PowerManager::class.java)
        val batteryOptimizationIgnored = powerManager?.isIgnoringBatteryOptimizations(packageName) == true
        appendLine("电池优化：${if (batteryOptimizationIgnored) "已豁免" else "系统电池优化仍可能限制后台恢复；可打开下方设置检查"}")
        appendLine("注意：强行停止应用或关闭无障碍服务会停止识别；厂商省电策略仍可能影响服务恢复。")
        if (Build.VERSION.SDK_INT >= 33) {
            val notificationsGranted = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            appendLine("通知运行时权限：${if (notificationsGranted) "已授权" else "未授权"}")
        } else {
            appendLine("通知运行时权限：当前 Android 版本不单独提供")
        }
        val notificationManager = getSystemService(NotificationManager::class.java)
        val appNotificationsEnabled = runCatching { notificationManager?.areNotificationsEnabled() }.getOrNull()
        val callerChannelImportance = runCatching {
            notificationManager?.getNotificationChannel(CallerRegionNotification.CHANNEL_ID)?.importance
        }.getOrNull()
        appendLine("来电归属地通知状态：${CallerNotificationStatus.describe(appNotificationsEnabled, callerChannelImportance)}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            val screeningStatus = when {
                roleManager == null -> "系统服务不可用"
                !roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) -> "系统不支持"
                roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) -> "已启用"
                else -> "未启用"
            }
            appendLine("来电筛选角色（仅通知辅助）：$screeningStatus")
        }
    }

    private fun buildSubscriptionSummary(hasPhoneStatePermission: Boolean): String {
        if (!hasPhoneStatePermission ||
            checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED
        ) return "未授权电话状态权限，无法读取 SIM 卡槽信息。"
        val manager = getSystemService(SubscriptionManager::class.java)
            ?: return "系统未提供 SIM 订阅管理服务。"
        val activeSubscriptions = runCatching { manager.activeSubscriptionInfoList }.getOrNull()
            ?: return "当前无法读取有效 SIM 卡信息。"
        if (activeSubscriptions.isEmpty()) return "未检测到已启用的 SIM 卡。"
        val defaultDataSubscriptionId = SubscriptionManager.getDefaultDataSubscriptionId()
        val baseTelephonyManager = getSystemService(TelephonyManager::class.java)
            ?: return "系统未提供电话网络服务，无法读取各 SIM 卡网络信息。"
        return buildString {
            activeSubscriptions.sortedBy { it.simSlotIndex }.forEach { info ->
                val perSimManager = SubscriptionTelephonyManagerSelector.select(
                    baseTelephonyManager, info.subscriptionId, SubscriptionManager.INVALID_SUBSCRIPTION_ID
                ) { manager, subscriptionId -> manager.createForSubscriptionId(subscriptionId) }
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
