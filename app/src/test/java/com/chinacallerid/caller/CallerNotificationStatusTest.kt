package com.chinacallerid.caller

import android.app.NotificationManager
import org.junit.Assert.assertEquals
import org.junit.Test

class CallerNotificationStatusTest {
    @Test fun reportsUnavailableState() {
        assertEquals("状态不可读取", CallerNotificationStatus.describe(null, null))
    }

    @Test fun reportsAppWideNotificationsDisabled() {
        assertEquals(
            "应用通知总开关已关闭",
            CallerNotificationStatus.describe(false, NotificationManager.IMPORTANCE_HIGH)
        )
    }

    @Test fun reportsChannelNotCreatedYet() {
        assertEquals(
            "通知渠道尚未创建（首次有效来电时创建）",
            CallerNotificationStatus.describe(true, null)
        )
    }

    @Test fun reportsUserDisabledChannel() {
        assertEquals(
            "来电归属地通知渠道已关闭",
            CallerNotificationStatus.describe(true, NotificationManager.IMPORTANCE_NONE)
        )
    }

    @Test fun reportsLowImportanceWithoutClaimingNotificationsAreBlocked() {
        assertEquals(
            "已允许，但通知可能不发出声音或弹出提醒",
            CallerNotificationStatus.describe(true, NotificationManager.IMPORTANCE_LOW)
        )
    }

    @Test fun reportsDefaultAndHighImportance() {
        assertEquals(
            "已允许（默认提醒级别）",
            CallerNotificationStatus.describe(true, NotificationManager.IMPORTANCE_DEFAULT)
        )
        assertEquals(
            "已允许（高优先级提醒）",
            CallerNotificationStatus.describe(true, NotificationManager.IMPORTANCE_HIGH)
        )
    }
}
