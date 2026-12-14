package com.chinacallerid.caller

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Stores aggregate, privacy-safe overlay diagnostics.
 *
 * Phone-number text, normalized numbers, contact names and screen contents are
 * deliberately never persisted. Only counters, event categories and package IDs
 * for explicitly supported phone-related packages are retained locally. Package
 * names from all other applications are discarded before persistence.
 */
internal object CallerRegionOverlayDiagnostics {
    private const val PREFS = "caller_region_overlay_diagnostics"

    fun recordEvent(context: Context, eventType: Int, packageName: String?, supported: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong("events_total", prefs.getLong("events_total", 0) + 1)
            .putLong(if (supported) "events_supported" else "events_other", prefs.getLong(if (supported) "events_supported" else "events_other", 0) + 1)
            .putInt("last_event_type", eventType)
            .putString("last_event_package", if (supported) packageName?.take(160).orEmpty() else "")
            .putLong("last_event_at", System.currentTimeMillis())
            .apply()
    }

    fun recordScan(
        context: Context,
        windowCount: Int,
        supportedWindowCount: Int,
        scannedNodeCount: Int,
        candidateCount: Int
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong("scans_total", prefs.getLong("scans_total", 0) + 1)
            .putInt("last_window_count", windowCount)
            .putInt("last_supported_window_count", supportedWindowCount)
            .putInt("last_scanned_node_count", scannedNodeCount)
            .putInt("last_candidate_count", candidateCount)
            .putLong("last_scan_at", System.currentTimeMillis())
            .apply()
    }

    fun recordLookup(context: Context, found: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = if (found) "lookup_found" else "lookup_missed"
        prefs.edit().putLong(key, prefs.getLong(key, 0) + 1).apply()
    }

    fun recordOverlay(context: Context, result: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = when (result) {
            "added" -> "overlay_added"
            "updated" -> "overlay_updated"
            "add_failed" -> "overlay_add_failed"
            "update_failed" -> "overlay_update_failed"
            "placement_rejected" -> "overlay_placement_rejected"
            else -> return
        }
        prefs.edit().putLong(key, prefs.getLong(key, 0) + 1).apply()
    }

    fun report(context: Context): String {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        fun count(key: String) = p.getLong(key, 0)
        fun value(key: String) = p.getInt(key, 0)
        fun time(key: String): String {
            val timestamp = p.getLong(key, 0)
            return if (timestamp == 0L) "尚无" else SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
        }
        return buildString {
            appendLine("归属地悬浮层诊断（本机聚合数据）")
            appendLine("最近扫描：${time("last_scan_at")}")
            appendLine("扫描总数：${count("scans_total")}")
            appendLine("最近窗口数：${value("last_window_count")}；支持窗口数：${value("last_supported_window_count")}")
            appendLine("最近遍历节点数：${value("last_scanned_node_count")}；识别候选数：${value("last_candidate_count")}")
            appendLine("归属地查询成功：${count("lookup_found")}；未命中：${count("lookup_missed")}")
            appendLine("悬浮层新增：${count("overlay_added")}；位置更新：${count("overlay_updated")}")
            appendLine("新增失败：${count("overlay_add_failed")}；更新失败：${count("overlay_update_failed")}；安全位置拒绝：${count("overlay_placement_rejected")}")
            appendLine("无障碍事件总数：${count("events_total")}；支持包事件：${count("events_supported")}；其他包事件：${count("events_other")}")
            appendLine("最近事件：类型 ${p.getInt("last_event_type", 0)}；包名 ${p.getString("last_event_package", "无")}")
            appendLine("最近事件时间：${time("last_event_at")}")
            appendLine()
            append("隐私说明：报告不包含电话号码、联系人姓名、短信内容或屏幕文字。")
        }
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
