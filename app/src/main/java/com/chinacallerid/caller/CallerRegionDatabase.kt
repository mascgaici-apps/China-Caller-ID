package com.chinacallerid.caller

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class CallerRegion(
    val prefix: String,
    val province: String,
    val city: String,
    val carrier: String
) {
    fun displayName(): String = listOf(province, city, carrier).filter { it.isNotBlank() }.joinToString(" · ")
}

/**
 * Local prefix database. The bundled CSV intentionally contains only a header until a
 * redistributable, verified mainland-China prefix dataset is selected.
 */
class CallerRegionDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE prefixes (
            prefix TEXT PRIMARY KEY NOT NULL,
            province TEXT NOT NULL,
            city TEXT NOT NULL,
            carrier TEXT NOT NULL
        )""".trimIndent())
        importBundledCsv(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Future schema migrations are explicit; never discard user data here.
        }
    }

    fun lookup(rawNumber: String?): CallerRegion? {
        val national = PhoneNumberNormalizer.toNationalNumber(rawNumber) ?: return null
        readableDatabase.rawQuery(
            """SELECT prefix, province, city, carrier FROM prefixes
               WHERE ? LIKE prefix || '%' ORDER BY LENGTH(prefix) DESC LIMIT 1""",
            arrayOf(national)
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return CallerRegion(cursor.getString(0), cursor.getString(1), cursor.getString(2), cursor.getString(3))
        }
    }

    private fun importBundledCsv(db: SQLiteDatabase) {
        try {
            context.assets.open("phone_prefixes.csv").bufferedReader(Charsets.UTF_8).useLines { lines ->
                db.beginTransaction()
                try {
                    lines.drop(1).forEach { line ->
                        val fields = line.split(',')
                        if (fields.size >= 4 && fields[0].all(Char::isDigit)) {
                            db.execSQL(
                                "INSERT OR REPLACE INTO prefixes(prefix,province,city,carrier) VALUES(?,?,?,?)",
                                arrayOf(fields[0], fields[1], fields[2], fields[3])
                            )
                        }
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        } catch (_: Exception) {
            // Empty database is a safe state; call handling must never fail because data is absent.
        }
    }

    companion object {
        private const val DB_NAME = "caller_regions.db"
        private const val DB_VERSION = 1
    }
}
