package com.chinacallerid.caller

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.database.sqlite.SQLiteStatement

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

/**
 * Process-wide database instance. The application warms it on a background thread so the
 * first incoming call normally does not pay the one-time asset import cost.
 */
class CallerRegionDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val appContext = context.applicationContext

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
            // Preserve a usable legacy database. Only rebuild from the bundled asset if it is empty.
            if (rowCount(db) == 0L) {
                importBundledCsv(db)
            } else {
                putMetadata(db, "dataset_state", "legacy-preserved")
            }
        }
    }

    fun lookup(rawNumber: String?): CallerRegion? {
        val national = PhoneNumberNormalizer.toNationalNumber(rawNumber) ?: return null
        val prefix = national.take(7)
        readableDatabase.rawQuery(
            "SELECT prefix, province, city, carrier, virtual_operator FROM prefixes WHERE prefix = ? LIMIT 1",
            arrayOf(prefix)
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return CallerRegion(
                cursor.getString(0), cursor.getString(1), cursor.getString(2),
                cursor.getString(3), cursor.getString(4)
            )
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

    /**
     * Called only from SQLiteOpenHelper's onCreate/onUpgrade transaction. A failed import throws,
     * allowing SQLiteOpenHelper to roll back rather than silently keeping a partial database.
     */
    private fun importBundledCsv(db: SQLiteDatabase) {
        val insert: SQLiteStatement = db.compileStatement(
            """INSERT OR REPLACE INTO prefixes
               (prefix,province,city,carrier,virtual_operator) VALUES(?,?,?,?,?)"""
        )
        var imported = 0
        appContext.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.drop(1).forEach { line ->
                if (line.isBlank()) return@forEach
                val fields = line.split(',', limit = 5)
                if (fields.size != 5 || fields[0].length != 7 || !fields[0].all(Char::isDigit)) {
                    return@forEach
                }
                insert.clearBindings()
                fields.forEachIndexed { index, value -> insert.bindString(index + 1, value) }
                if (insert.executeInsert() >= 0L) imported++
            }
        }
        check(imported >= MIN_EXPECTED_ROWS) {
            "Caller-region asset import incomplete: only $imported valid rows"
        }
        putMetadata(db, "dataset_state", "bundled")
        putMetadata(db, "dataset_rows", imported.toString())
        putMetadata(db, "dataset_format", "1")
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
        private const val MIN_EXPECTED_ROWS = 100_000

        @Volatile private var instance: CallerRegionDatabase? = null

        fun getInstance(context: Context): CallerRegionDatabase =
            instance ?: synchronized(this) {
                instance ?: CallerRegionDatabase(context).also { instance = it }
            }

        fun initialize(context: Context) {
            getInstance(context).writableDatabase
        }
    }
}
