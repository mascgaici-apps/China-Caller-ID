package com.chinacallerid.caller

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CallerRegionDatabaseMigrationTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Before
    fun resetDatabaseSingleton() {
        clearSingleton()
        context.deleteDatabase(DB_NAME)
    }

    @After
    fun closeDatabaseSingleton() {
        clearSingleton()
    }

    @Test
    fun retriesDatabaseValidationAfterMetadataMismatchIsCorrected() {
        createVersionThreeDatabaseWithIncorrectRowMetadata()

        val firstAttempt = runCatching { CallerRegionDatabase.initialize(context) }
        assertTrue("Initialization must reject inconsistent metadata", firstAttempt.isFailure)

        context.openOrCreateDatabase(DB_NAME, Context.MODE_PRIVATE, null).use { db ->
            db.execSQL(
                "UPDATE database_metadata SET value = ? WHERE key = ?",
                arrayOf("1", "dataset_rows")
            )
        }

        // A failed validation must not poison the process-wide validated flag.
        CallerRegionDatabase.initialize(context)
        val result = CallerRegionDatabase.getInstance(context).lookup("13800138000")
        assertNotNull(result)
        assertEquals("广东省", result?.province)
        assertEquals("深圳市", result?.city)
    }

    private fun createVersionThreeDatabaseWithIncorrectRowMetadata() {
        context.openOrCreateDatabase(DB_NAME, Context.MODE_PRIVATE, null).use { db ->
            db.execSQL(
                """CREATE TABLE prefixes (
                    prefix TEXT PRIMARY KEY NOT NULL,
                    province TEXT NOT NULL,
                    city TEXT NOT NULL,
                    carrier TEXT NOT NULL,
                    virtual_operator TEXT NOT NULL DEFAULT ''
                )""".trimIndent()
            )
            db.execSQL(
                """CREATE TABLE database_metadata (
                    key TEXT PRIMARY KEY NOT NULL,
                    value TEXT NOT NULL
                )""".trimIndent()
            )
            db.execSQL(
                "INSERT INTO prefixes(prefix,province,city,carrier,virtual_operator) VALUES(?,?,?,?,?)",
                arrayOf("1380013", "广东省", "深圳市", "中国联通", "")
            )
            db.execSQL(
                "INSERT INTO database_metadata(key,value) VALUES(?,?)",
                arrayOf("dataset_state", "legacy-preserved")
            )
            db.execSQL(
                "INSERT INTO database_metadata(key,value) VALUES(?,?)",
                arrayOf("dataset_rows", "2")
            )
            db.execSQL(
                "INSERT INTO database_metadata(key,value) VALUES(?,?)",
                arrayOf("dataset_format", "2")
            )
            db.version = 3
        }
    }

    @Test
    fun upgradesVersionOneDatabaseAndPreservesExistingRows() {
        createLegacyDatabase(version = 1, includeVirtualOperator = false)
        assertMigratedLegacyRow(expectedVirtualOperator = "")
    }

    @Test
    fun upgradesVersionTwoDatabaseAndPreservesExistingRows() {
        createLegacyDatabase(version = 2, includeVirtualOperator = true)
        assertMigratedLegacyRow(expectedVirtualOperator = "联通")
    }

    private fun createLegacyDatabase(version: Int, includeVirtualOperator: Boolean) {
        context.openOrCreateDatabase(DB_NAME, Context.MODE_PRIVATE, null).use { db ->
            val virtualOperatorColumn = if (includeVirtualOperator) {
                ", virtual_operator TEXT NOT NULL DEFAULT ''"
            } else {
                ""
            }
            db.execSQL(
                """CREATE TABLE prefixes (
                    prefix TEXT PRIMARY KEY NOT NULL,
                    province TEXT NOT NULL,
                    city TEXT NOT NULL,
                    carrier TEXT NOT NULL$virtualOperatorColumn
                )""".trimIndent()
            )
            if (includeVirtualOperator) {
                db.execSQL(
                    "INSERT INTO prefixes(prefix,province,city,carrier,virtual_operator) VALUES(?,?,?,?,?)",
                    arrayOf("1380013", "广东省", "深圳市", "中国联通", "联通")
                )
            } else {
                db.execSQL(
                    "INSERT INTO prefixes(prefix,province,city,carrier) VALUES(?,?,?,?)",
                    arrayOf("1380013", "广东省", "深圳市", "中国联通")
                )
            }
            db.version = version
        }
    }

    private fun assertMigratedLegacyRow(expectedVirtualOperator: String) {
        CallerRegionDatabase.initialize(context)
        val result = CallerRegionDatabase.getInstance(context).lookup("13800138000")

        assertNotNull(result)
        assertEquals("广东省", result?.province)
        assertEquals("深圳市", result?.city)
        assertEquals("中国联通", result?.carrier)
        assertEquals(expectedVirtualOperator, result?.virtualOperator)

        context.openOrCreateDatabase(DB_NAME, Context.MODE_PRIVATE, null).use { db ->
            assertEquals(3, db.version)
            assertMetadata(db, "dataset_state", "legacy-preserved")
            assertMetadata(db, "dataset_rows", "1")
            assertMetadata(db, "dataset_format", "2")
        }
    }

    private fun assertMetadata(
        db: android.database.sqlite.SQLiteDatabase,
        key: String,
        expected: String
    ) {
        db.rawQuery(
            "SELECT value FROM database_metadata WHERE key = ?",
            arrayOf(key)
        ).use { cursor ->
            assertTrue("Missing metadata key: $key", cursor.moveToFirst())
            assertEquals(expected, cursor.getString(0))
        }
    }

    private fun clearSingleton() {
        // Kotlin stores the companion property's backing field on the outer class.
        val instanceField = CallerRegionDatabase::class.java
            .getDeclaredField("instance")
            .apply { isAccessible = true }
        (instanceField.get(null) as? CallerRegionDatabase)?.close()
        instanceField.set(null, null)
    }

    companion object {
        private const val DB_NAME = "caller_regions.db"
    }
}
