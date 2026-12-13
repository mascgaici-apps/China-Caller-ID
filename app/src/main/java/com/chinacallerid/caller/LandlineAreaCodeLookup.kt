package com.chinacallerid.caller

import android.content.Context

/**
 * Offline fixed-line area-code lookup. The bundled directory is matched longest
 * first because provincial-level 3-digit and city-level 4-digit codes coexist.
 */
object LandlineAreaCodeLookup {
    @Volatile private var cachedCodes: Map<String, String>? = null

    fun lookup(context: Context, rawNumber: String?): String? {
        val number = PhoneNumberNormalizer.toLandlineLookupNumber(rawNumber) ?: return null
        val codes = cachedCodes ?: synchronized(this) {
            cachedCodes ?: loadCodes(context.applicationContext).also { cachedCodes = it }
        }
        return lookupNormalized(number, codes)
    }

    internal fun lookupNormalized(number: String, codes: Map<String, String>): String? {
        if (number.length !in 7..12 || !number.startsWith('0')) return null
        val code = codes.keys.sortedByDescending { it.length }
            .firstOrNull { number.startsWith(it) } ?: return null
        val subscriberDigits = number.length - code.length
        if (subscriberDigits !in 3..8) return null
        val cities = codes[code].orEmpty()
        if (cities.isBlank()) return null
        return "$cities · 座机区号 $code"
    }

    private fun loadCodes(context: Context): Map<String, String> {
        val result = linkedMapOf<String, String>()
        context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).useLines { lines ->
            val iterator = lines.iterator()
            check(iterator.hasNext() && iterator.next() == "code,cities") {
                "Landline area-code asset has an invalid header"
            }
            var lineNumber = 1
            while (iterator.hasNext()) {
                val line = iterator.next()
                lineNumber++
                if (line.isBlank()) continue
                val fields = line.split(',', limit = 2)
                check(fields.size == 2 && fields[0].matches(Regex("0[0-9]{2,3}")) && fields[1].isNotBlank()) {
                    "Invalid landline area-code row at line $lineNumber"
                }
                check(result.put(fields[0], fields[1]) == null) {
                    "Duplicate landline area code at line $lineNumber"
                }
            }
        }
        check(result.size >= MIN_EXPECTED_CODES) {
            "Landline area-code directory is incomplete: only ${result.size} entries"
        }
        return result
    }

    private const val ASSET_NAME = "landline_area_codes.csv"
    private const val MIN_EXPECTED_CODES = 300
}
