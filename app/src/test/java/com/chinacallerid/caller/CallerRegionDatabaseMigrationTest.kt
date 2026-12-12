package com.chinacallerid.caller

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CallerRegionDatabaseMigrationTest {

    @Test
    fun upgradesVersionOneDatabaseAndPreservesExistingRows() {
        val context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("caller_regions.db")

        context.openOrCreateDatabase("caller_regions.db", Context.MODE_PRIVATE, null).use { db ->
            db.execSQL(
                """CREATE TABLE prefixes (
                    prefix TEXT PRIMARY KEY NOT NULL,
                    province TEXT NOT NULL,
                    city TEXT NOT NULL,
                    carrier TEXT NOT NULL
                )""".trimIndent()
            )
            db.execSQL(
                "INSERT INTO prefixes(prefix,province,city,carrier) VALUES(?,?,?,?)",
                arrayOf("1380013", "广东省", "深圳市", "中国联通")
            )
            db.version = 1
        }

        CallerRegionDatabase.initialize(context)
        val result = CallerRegionDatabase.getInstance(context).lookup("13800138000")

        assertNotNull(result)
        assertEquals("广东省", result?.province)
        assertEquals("深圳市", result?.city)
        assertEquals("中国联通", result?.carrier)
        assertEquals("", result?.virtualOperator)

        context.openOrCreateDatabase("caller_regions.db", Context.MODE_PRIVATE, null).use { db ->
            assertEquals(3, db.version)
            db.rawQuery(
                "SELECT value FROM database_metadata WHERE key = ?",
                arrayOf("dataset_state")
            ).use { cursor ->
                assertEquals(true, cursor.moveToFirst())
                assertEquals("legacy-preserved", cursor.getString(0))
            }
            db.rawQuery(
                "SELECT value FROM database_metadata WHERE key = ?",
                arrayOf("dataset_rows")
            ).use { cursor ->
                assertEquals(true, cursor.moveToFirst())
                assertEquals("1", cursor.getString(0))
            }
            db.rawQuery(
                "SELECT value FROM database_metadata WHERE key = ?",
                arrayOf("dataset_format")
            ).use { cursor ->
                assertEquals(true, cursor.moveToFirst())
                assertEquals("2", cursor.getString(0))
            }
        }
    }
}
