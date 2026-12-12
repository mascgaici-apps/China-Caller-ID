package com.chinacallerid.diagnostics

import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager

object NetworkDiagnostics {
    fun networkTypeLabel(type: Int?): String = when (type) {
        null -> "不可读取（权限或系统限制）"
        TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
        TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
        TelephonyManager.NETWORK_TYPE_UMTS,
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSPAP -> "3G"
        TelephonyManager.NETWORK_TYPE_GSM,
        TelephonyManager.NETWORK_TYPE_GPRS,
        TelephonyManager.NETWORK_TYPE_EDGE -> "2G"
        TelephonyManager.NETWORK_TYPE_UNKNOWN -> "未知"
        else -> "其他网络类型（代码 $type）"
    }

    fun overrideNetworkTypeLabel(type: Int?): String = when (type) {
        null -> "尚未取得（需 Android 12+ 且已授权电话状态权限）"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA ->
            "NR NSA（LTE 主连接 + 5G NR 双连接标识）"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE ->
            "NR NSA mmWave（LTE 主连接 + 毫米波 5G NR 双连接标识）"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED ->
            "NR Advanced（系统标记的增强 5G）"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA ->
            "LTE 载波聚合（不是 5G 连接证明）"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO ->
            "LTE Advanced Pro（不是 5G 连接证明）"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE -> "无覆盖标记"
        else -> "其他覆盖类型（代码 $type）"
    }

    /**
     * Assess the strongest public Android signal available. NR can be reported as
     * the actual data/display network type (SA) or as an override on an LTE anchor (NSA).
     */
    fun connectionAssessment(
        dataNetworkType: Int?,
        displayInfoNetworkType: Int?,
        overrideNetworkType: Int?
    ): String {
        val hasNrOverride = overrideNetworkType in setOf(
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED
        )
        if (hasNrOverride) {
            return "判断：Android 当前回报了 NR 覆盖标记；即使主数据网络类型显示 LTE，也可能处于 NSA 5G 场景。"
        }
        if (displayInfoNetworkType == TelephonyManager.NETWORK_TYPE_NR ||
            dataNetworkType == TelephonyManager.NETWORK_TYPE_NR
        ) {
            return "判断：Android 当前回报的数据或显示网络类型为 NR，符合 5G NR（可能为 SA）信号；仍需结合运营商网络状态确认。"
        }
        if (dataNetworkType == null && displayInfoNetworkType == null && overrideNetworkType == null) {
            return "判断：当前没有可用的网络回调数据，不能据此认定有或没有 5G。"
        }
        return "判断：当前回报未显示 NR 网络类型或覆盖标记；这仍不能单独证明设备不具备 5G 注册能力。"
    }

    fun buildReport(
        model: String, manufacturer: String, androidRelease: String, buildDisplay: String,
        dataNetworkType: Int?, simOperator: String?, networkOperator: String?,
        phoneStatePermission: Boolean, displayInfoNetworkType: Int? = null,
        overrideNetworkType: Int? = null, subscriptionSummary: String = "未采集",
        radioVersion: String? = null
    ): String = buildString {
        appendLine("设备诊断")
        appendLine("厂商：$manufacturer")
        appendLine("型号：$model")
        appendLine("Android：$androidRelease")
        appendLine("Build：$buildDisplay")
        appendLine()
        appendLine("SIM / 网络")
        appendLine("读取电话状态权限：${if (phoneStatePermission) "已授权" else "未授权"}")
        appendLine("SIM 运营商：${simOperator?.takeIf { it.isNotBlank() } ?: "不可读取"}")
        appendLine("当前网络运营商：${networkOperator?.takeIf { it.isNotBlank() } ?: "不可读取"}")
        appendLine("数据网络类型：${networkTypeLabel(dataNetworkType)}")
        appendLine("TelephonyDisplayInfo 网络类型：${networkTypeLabel(displayInfoNetworkType)}")
        appendLine("NSA / 5G 覆盖标记：${overrideNetworkTypeLabel(overrideNetworkType)}")
        appendLine("基带版本：${radioVersion?.takeIf { it.isNotBlank() } ?: "系统未提供"}")
        appendLine("SIM 卡与默认数据卡：")
        appendLine(subscriptionSummary)
        appendLine(connectionAssessment(dataNetworkType, displayInfoNetworkType, overrideNetworkType))
        appendLine("提示：TelephonyDisplayInfo 主要用于网络显示与运营商标记，不是基带完整状态或频段测量值。")
        appendLine()
        appendLine("5G 适配检查")
        val profile = DeviceRadioProfiles.forModel(model)
        if (profile != null) {
            appendLine("三星公开规格列出的 NR 频段：${profile.publishedNrBands.joinToString(", ").uppercase()}")
            appendLine("中国大陆常被关注但该规格未列出的频段：${profile.unlistedChinaBands.joinToString(", ").uppercase()}")
            appendLine("与联通终端白皮书频段的初步交集：N1、N3、N5、N8、N28、N41、N78（频段交集不代表网络一定允许注册）。")
        } else {
            appendLine("没有该型号的内置频段档案；不会对未知型号推断频段。")
        }
        appendLine("SA/NSA 与频段组合：公共 API 无法在所有设备上完整读取，需要现场诊断。")
        appendLine("CSC：请在设置 > 关于手机 > 软件信息中核对服务提供商软件版本。")
        appendLine()
        appendLine("说明：本工具不修改基带、频段、CSC 或网络模式。5G 可用性还取决于固件配置、SA/NSA 组合、SIM 套餐、覆盖和运营商侧策略。")
    }
}
