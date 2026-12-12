package com.chinacallerid.caller

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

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

/** Local prefix store populated from the pinned, MIT-licensed upstream dataset during CI. */
class CallerRegionDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {
    private val appContext = context.applicationContext

    override fun onCreate(db: SQLiteDatabase) {
        createTable(db)
        importBundledCsv(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE prefixes ADD COLUMN virtual_operator TEXT NOT NULL DEFAULT ''")
            importBundledCsv(db)
        }
    }

    fun lookup(rawNumber: String?): CallerRegion? {
        val national = PhoneNumberNormalizer.toNationalNumber(rawNumber) ?: return null
        readableDatabase.rawQuery(
            """SELECT prefix, province, city, carrier, virtual_operator FROM prefixes
               WHERE ? LIKE prefix || '%' ORDER BY LENGTH(prefix) DESC LIMIT 1""",
            arrayOf(national)
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return CallerRegion(
                cursor.getString(0), cursor.getString(1), cursor.getString(2),
                cursor.getString(3), cursor.getString(4)
            )
        }
    }

    private fun createTable(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE prefixes (
            prefix TEXT PRIMARY KEY NOT NULL,
            province TEXT NOT NULL,
            city TEXT NOT NULL,
            carrier TEXT NOT NULL,
            virtual_operator TEXT NOT NULL DEFAULT ''
        )""".trimIndent())
        db.execSQL("CREATE INDEX idx_prefix_length ON prefixes(prefix)")
    }

    private fun importBundledCsv(db: SQLiteDatabase) {
        try {
            appContext.assets.open("phone_prefixes.csv").bufferedReader(Charsets.UTF_8).useLines { lines ->
                db.beginTransaction()
                try {
                    lines.drop(1).forEach { line ->
                        val fields = line.split(',')
                        if (fields.size >= 5 && fields[0].length == 7 && fields[0].all(Char::isDigit)) {
                            db.execSQL(
                                """INSERT OR REPLACE INTO prefixes
                                   (prefix,province,city,carrier,virtual_operator) VALUES(?,?,?,?,?)""",
                                arrayOf(fields[0], fields[1], fields[2], fields[3], fields[4])
                            )
                        }
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        } catch (_: Exception) {
            // An empty database is safe; call handling must never fail because data is absent.
        }
    }

    companion object {
        private const val DB_NAME = "caller_regions.db"
        private const val DB_VERSION = 2
    }
}
