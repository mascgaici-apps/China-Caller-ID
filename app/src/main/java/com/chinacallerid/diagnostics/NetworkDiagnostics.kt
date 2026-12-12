package com.chinacallerid.diagnostics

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

    fun buildReport(
        model: String, manufacturer: String, androidRelease: String, buildDisplay: String,
        dataNetworkType: Int?, simOperator: String?, networkOperator: String?,
        phoneStatePermission: Boolean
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
        appendLine()
        appendLine("5G 适配检查")
        appendLine(if (model.equals("SM-F731N", true)) "检测到目标型号 SM-F731N。" else "当前设备不是指定目标型号 SM-F731N。")
        appendLine("目标运营商：中国联通（仍需结合 SIM、套餐、覆盖和网络侧配置判断）")
        appendLine("SA/NSA 与频段组合：公共 API 无法在所有设备上完整读取，需要现场诊断。")
        appendLine("CSC：请在设置 > 关于手机 > 软件信息中核对服务提供商软件版本。")
        appendLine()
        appendLine("说明：本工具不修改基带、频段、CSC 或网络模式。显示 LTE 不足以单独证明硬件不支持 5G。")
    }
}
