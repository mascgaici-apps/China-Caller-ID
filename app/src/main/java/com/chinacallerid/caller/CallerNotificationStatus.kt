package com.chinacallerid.caller

import android.app.NotificationManager

/** Human-readable notification state for diagnostics; never attempts to change user settings. */
internal object CallerNotificationStatus {
    fun describe(appNotificationsEnabled: Boolean?, channelImportance: Int?): String = when {
        appNotificationsEnabled == null -> "状态不可读取"
        !appNotificationsEnabled -> "应用通知总开关已关闭"
        channelImportance == NotificationManager.IMPORTANCE_NONE -> "来电归属地通知渠道已关闭"
        channelImportance == null -> "通知渠道尚未创建（首次有效来电时创建）"
        channelImportance <= NotificationManager.IMPORTANCE_MIN -> "已允许，但通知提醒级别为最低"
        channelImportance == NotificationManager.IMPORTANCE_LOW -> "已允许，但通知可能不发出声音或弹出提醒"
        channelImportance == NotificationManager.IMPORTANCE_DEFAULT -> "已允许（默认提醒级别）"
        else -> "已允许（高优先级提醒）"
    }
}
