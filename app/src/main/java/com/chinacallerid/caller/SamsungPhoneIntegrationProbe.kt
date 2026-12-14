package com.chinacallerid.caller

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * Read-only capability probe for Samsung's native dialer and telephony settings packages.
 * It never launches hidden activities, changes system settings, or requests privileged access.
 */
object SamsungPhoneIntegrationProbe {
    private val targets = listOf(
        "com.samsung.android.dialer" to "三星电话",
        "com.samsung.android.app.telephonyui" to "三星通话设置组件",
        "com.android.phone" to "Android 电话服务"
    )

    fun inspect(context: Context): String = buildString {
        appendLine("设备：${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Android：${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}")
        appendLine("探测方式：只读取已安装软件包公开的 Activity 信息，不调用隐藏接口。")
        appendLine()
        var foundAnyExportedCandidate = false
        for ((packageName, label) in targets) {
            appendLine("【$label】")
            try {
                val packageInfo = if (Build.VERSION.SDK_INT >= 33) {
                    context.packageManager.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
                }
                appendLine("包名：$packageName")
                appendLine("版本：${packageInfo.versionName ?: "未知"}")
                val activities = packageInfo.activities.orEmpty()
                val exported = activities.filter { it.exported }
                val likelySettings = exported.filter {
                    val name = it.name.lowercase()
                    name.contains("setting") || name.contains("call") ||
                        name.contains("telephony") || name.contains("phone")
                }
                if (likelySettings.isNotEmpty()) {
                    foundAnyExportedCandidate = true
                    likelySettings.forEach { activity ->
                        appendLine("可见导出候选：${activity.name}")
                        appendLine("所需权限：${activity.permission ?: "无声明权限（仍可能受系统策略限制）"}")
                    }
                } else {
                    appendLine("未发现名称明显与通话设置相关的导出 Activity。")
                }
                appendLine("Activity 总数：${activities.size}；导出数：${exported.size}")
            } catch (_: PackageManager.NameNotFoundException) {
                appendLine("未安装或系统未向本应用公开此软件包。")
            } catch (error: SecurityException) {
                appendLine("读取受系统限制：${error.javaClass.simpleName}")
            }
            appendLine()
        }
        appendLine("判断：即使发现导出 Activity，也只代表系统允许外部启动该页面，不代表允许第三方往三星电话设置中新增“来电归属地”开关。")
        appendLine("当前 Android / One UI 没有已确认的公开第三方扩展点可把自定义开关注入三星原生电话设置。若没有官方扩展接口或系统签名授权，不能安全地直接改写其设置界面。")
        if (!foundAnyExportedCandidate) {
            appendLine("本机未发现可直接尝试的通话设置导出入口；下一步需要结合设备实际包清单和三星系统版本继续确认。")
        }
    }
}
