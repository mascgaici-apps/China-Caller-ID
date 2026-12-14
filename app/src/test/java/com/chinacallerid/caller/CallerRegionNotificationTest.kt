package com.chinacallerid.caller

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CallerRegionNotificationTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Test
    fun createsHighImportanceChannelWhenMissing() {
        assertTrue(CallerRegionNotification.ensureChannel(manager))

        val channel = manager.getNotificationChannel(CallerRegionNotification.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel!!.importance)
    }

    @Test
    fun preservesExistingUserSelectedChannelImportance() {
        manager.createNotificationChannel(
            NotificationChannel(
                CallerRegionNotification.CHANNEL_ID,
                "来电归属地",
                NotificationManager.IMPORTANCE_LOW
            )
        )

        assertTrue(CallerRegionNotification.ensureChannel(manager))
        assertEquals(
            NotificationManager.IMPORTANCE_LOW,
            manager.getNotificationChannel(CallerRegionNotification.CHANNEL_ID)!!.importance
        )
    }

    @Test
    fun doesNotPostWhenUserDisabledChannel() {
        manager.createNotificationChannel(
            NotificationChannel(
                CallerRegionNotification.CHANNEL_ID,
                "来电归属地",
                NotificationManager.IMPORTANCE_NONE
            )
        )

        assertFalse(CallerRegionNotification.ensureChannel(manager))
    }

    @Test
    fun lockScreenNotificationShowsRegionWithoutPhoneNumber() {
        manager.createNotificationChannel(
            NotificationChannel(
                CallerRegionNotification.CHANNEL_ID,
                "来电归属地",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        val region = CallerRegion("0755123", "广东省", "深圳市", "中国联通", "")
        val notification = CallerRegionNotification.build(context, region)

        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
        assertNotNull(notification.publicVersion)
        assertEquals("来电归属地", notification.publicVersion!!.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("广东省 · 深圳市 · 中国联通", notification.publicVersion!!.extras.getString(Notification.EXTRA_TEXT))
        assertFalse(notification.publicVersion!!.extras.getString(Notification.EXTRA_TEXT)!!.contains("0755123"))
        assertEquals(Notification.CATEGORY_CALL, notification.category)
        assertEquals("来电归属地", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("广东省 · 深圳市 · 中国联通", notification.extras.getString(Notification.EXTRA_TEXT))
        assertTrue(notification.extras.getString(Notification.EXTRA_TEXT)!!.contains("深圳市"))
        assertFalse(notification.extras.getString(Notification.EXTRA_TEXT)!!.contains("0755123"))
    }
}
