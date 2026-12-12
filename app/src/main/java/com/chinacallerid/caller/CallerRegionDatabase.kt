package com.chinacallerid.caller

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.database.sqlite.SQLiteStatement
import java.io.InputStream

data class CallerRegion(
    val prefix: String,
    val province: String,
    val city: String,
    val carrier: String,
    val virtualOperator: String
) {
    fun displayName(): String {
        val operator = if (virtualOperator.isBlank()) carrier else "$carrier（$virtualOperator）"
        return listOf(province, city, operator).filter { it.isNotBlank() }.joinToString(" · ")
    }
}

/** Process-wide database; the application warms it away from the UI thread. */
class CallerRegionDatabase internal constructor(
    context: Context,
    databaseName: String,
    private val minExpectedRows: Int,
    private val assetStreamProvider: () -> InputStream
) : SQLiteOpenHelper(context.applicationContext, databaseName, null, DB_VERSION) {

    private val appContext = context.applicationContext

    @Volatile
    private var validated = false

    override fun onCreate(db: SQLiteDatabase) {
        createSchema(db)
        importBundledCsv(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE prefixes ADD COLUMN virtual_operator TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 3) {
            createMetadataTable(db)
            if (rowCount(db) == 0L) {
                importBundledCsv(db)
            } else {
                putMetadata(db, "dataset_state", "legacy-preserved")
                putMetadata(db, "dataset_rows", rowCount(db).toString())
                putMetadata(db, "dataset_format", "2")
            }
        }
    }

    fun lookup(rawNumber: String?): CallerRegion? {
        ensureReady()
        val national = PhoneNumberNormalizer.toNationalNumber(rawNumber) ?: return null
        readableDatabase.rawQuery(
            "SELECT prefix, province, city, carrier, virtual_operator FROM prefixes WHERE prefix = ? LIMIT 1",
            arrayOf(national.take(7))
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return CallerRegion(
                cursor.getString(0), cursor.getString(1), cursor.getString(2),
                cursor.getString(3), cursor.getString(4)
            )
        }
    }

    /**
     * Validate once per process. Keep the state on this database instance so the
     * synchronization lock and the validated flag have the same ownership.
     * A failed check leaves validated=false, allowing the next lookup to retry.
     */
    private fun ensureReady() {
        if (validated) return
        synchronized(this) {
            if (validated) return
            val database = writableDatabase
            validateDatabase(database)
            validated = true
        }
    }

    /** Fail visibly on an incomplete or damaged index; never silently replace user data. */
    private fun validateDatabase(db: SQLiteDatabase) {
        val integrity = db.rawQuery("PRAGMA quick_check(1)", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else "no-result"
        }
        check(integrity == "ok") {
            "Caller-region database integrity check failed: $integrity"
        }

        val metadata = mutableMapOf<String, String>()
        db.rawQuery(
            "SELECT key, value FROM database_metadata WHERE key IN ('dataset_state','dataset_rows','dataset_format')",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) metadata[cursor.getString(0)] = cursor.getString(1)
        }
        val actualRows = db.rawQuery("SELECT COUNT(*) FROM prefixes", null).use { cursor ->
            check(cursor.moveToFirst()) { "Caller-region row count is unavailable" }
            cursor.getLong(0)
        }
        val recordedRows = metadata["dataset_rows"]?.toLongOrNull()
        check(recordedRows != null && recordedRows == actualRows) {
            "Caller-region database row count mismatch: recorded=$recordedRows actual=$actualRows"
        }
        check(metadata["dataset_state"]?.let { it == "bundled" || it == "legacy-preserved" } == true) {
            "Caller-region database metadata is missing or invalid"
        }
        check(metadata["dataset_format"] == "2") {
            "Caller-region database format metadata is missing or unsupported"
        }
    }

    private fun createSchema(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE prefixes (
            prefix TEXT PRIMARY KEY NOT NULL,
            province TEXT NOT NULL,
            city TEXT NOT NULL,
            carrier TEXT NOT NULL,
            virtual_operator TEXT NOT NULL DEFAULT ''
        )""".trimIndent())
        createMetadataTable(db)
    }

    private fun createMetadataTable(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS database_metadata (
            key TEXT PRIMARY KEY NOT NULL,
            value TEXT NOT NULL
        )""".trimIndent())
    }

    /** Runs inside SQLiteOpenHelper's create/upgrade transaction; any malformed row aborts it. */
    private fun importBundledCsv(db: SQLiteDatabase) {
        val insert: SQLiteStatement = db.compileStatement(
            """INSERT OR IGNORE INTO prefixes
               (prefix,province,city,carrier,virtual_operator) VALUES(?,?,?,?,?)"""
        )
        var imported = 0
        try {
            assetStreamProvider().bufferedReader(Charsets.UTF_8).useLines { lines ->
                val iterator = lines.iterator()
                check(iterator.hasNext() && iterator.next() == CSV_HEADER) {
                    "Caller-region asset has an invalid or missing header"
                }
                var lineNumber = 1
                while (iterator.hasNext()) {
                    val line = iterator.next()
                    lineNumber++
                    if (line.isBlank()) continue
                    val fields = PhonePrefixCsvParser.parse(line)
                        ?: error("Malformed caller-region CSV at line $lineNumber")
                    check(PhonePrefixCsvParser.isValidRecord(fields)) {
                        "Invalid caller-region fields at line $lineNumber"
                    }
                    insert.clearBindings()
                    fields.forEachIndexed { index, value -> insert.bindString(index + 1, value) }
                    if (insert.executeInsert() >= 0L) imported++
                }
            }
        } finally {
            insert.close()
        }
        check(imported >= minExpectedRows) {
            "Caller-region asset import incomplete: only $imported unique rows"
        }
        check(rowCount(db) == imported.toLong()) {
            "Caller-region database row count does not match imported rows"
        }
        putMetadata(db, "dataset_state", "bundled")
        putMetadata(db, "dataset_rows", imported.toString())
        putMetadata(db, "dataset_format", "2")
    }

    private fun putMetadata(db: SQLiteDatabase, key: String, value: String) {
        db.execSQL(
            "INSERT OR REPLACE INTO database_metadata(key,value) VALUES(?,?)",
            arrayOf(key, value)
        )
    }

    private fun rowCount(db: SQLiteDatabase): Long =
        db.rawQuery("SELECT COUNT(*) FROM prefixes", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        }

    companion object {
        private const val DB_NAME = "caller_regions.db"
        private const val DB_VERSION = 3
        private const val ASSET_NAME = "phone_prefixes.csv"
        private const val MIN_EXPECTED_ROWS = 500_000
        private const val CSV_HEADER = "prefix,province,city,carrier,virtual_operator"

        @Volatile private var instance: CallerRegionDatabase? = null

        fun getInstance(context: Context): CallerRegionDatabase =
            instance ?: synchronized(this) {
                instance ?: CallerRegionDatabase(
                    context, DB_NAME, MIN_EXPECTED_ROWS
                ) { context.applicationContext.assets.open(ASSET_NAME) }.also { instance = it }
            }

        fun initialize(context: Context) {
            getInstance(context).ensureReady()
        }
    }
}
