package com.chinacallerid.caller

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CallerRegionDatabaseImportTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun malformedFirstInstallImportRollsBackAndCanBeRetriedWithCorrectedAsset() {
        val databaseName = "caller_regions_import_retry.db"
        context.deleteDatabase(databaseName)

        val malformedCsv = """
            prefix,province,city,carrier,virtual_operator
            1380013,广东省,深圳市,中国联通,
            1390013,"损坏,北京,中国移动,
        """.trimIndent()
        val failedHelper = helper(databaseName, malformedCsv)
        val firstAttempt = runCatching { failedHelper.writableDatabase }
        failedHelper.close()
        assertTrue("Malformed asset must abort initial database creation", firstAttempt.isFailure)

        context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null).use { db ->
            assertEquals("Failed onCreate must roll back the database version", 0, db.version)
            db.rawQuery(
                "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name IN ('prefixes','database_metadata')",
                null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Schema creation must roll back with the import", 0, cursor.getInt(0))
            }
        }

        val correctedCsv = """
            prefix,province,city,carrier,virtual_operator
            1380013,广东省,深圳市,中国联通,
            1390013,北京市,北京市,中国移动,
        """.trimIndent()
        val retryHelper = helper(databaseName, correctedCsv)
        try {
            val db = retryHelper.writableDatabase
            assertEquals(3, db.version)
            db.rawQuery("SELECT COUNT(*) FROM prefixes", null).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(2, cursor.getInt(0))
            }
            db.rawQuery(
                "SELECT value FROM database_metadata WHERE key='dataset_state'",
                null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("bundled", cursor.getString(0))
            }
            val lookup = retryHelper.lookup("13800138000")
            assertEquals("广东省", lookup?.province)
            assertEquals("深圳市", lookup?.city)
        } finally {
            retryHelper.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun duplicatePrefixAbortsImportInsteadOfSilentlyDroppingARecord() {
        val databaseName = "caller_regions_duplicate_prefix.db"
        context.deleteDatabase(databaseName)
        val duplicateCsv = """
            prefix,province,city,carrier,virtual_operator
            1380013,广东省,深圳市,中国联通,
            1380013,北京市,北京市,中国移动,
        """.trimIndent()

        val helper = helper(databaseName, duplicateCsv)
        try {
            val result = runCatching { helper.writableDatabase }
            assertTrue("Duplicate prefixes must abort the import transaction", result.isFailure)
        } finally {
            helper.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun helper(databaseName: String, csv: String) =
        CallerRegionDatabase(
            context,
            databaseName,
            2
        ) { ByteArrayInputStream(csv.toByteArray(Charsets.UTF_8)) }
}
