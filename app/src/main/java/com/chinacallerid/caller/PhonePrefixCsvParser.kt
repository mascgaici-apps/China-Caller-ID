package com.chinacallerid.caller

/** Small strict RFC-4180-style single-record parser for the generated five-column asset. */
internal object PhonePrefixCsvParser {
    fun parse(line: String): List<String>? {
        val fields = mutableListOf<String>()
        val value = StringBuilder()
        var quoted = false
        var closedQuote = false
        var atFieldStart = true
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                quoted && ch == '"' && i + 1 < line.length && line[i + 1] == '"' -> {
                    value.append('"'); i++
                }
                quoted && ch == '"' -> { quoted = false; closedQuote = true }
                quoted -> value.append(ch)
                closedQuote && ch != ',' -> return null
                ch == ',' -> {
                    fields += value.toString()
                    value.setLength(0)
                    atFieldStart = true
                    closedQuote = false
                }
                atFieldStart && ch == '"' -> {
                    quoted = true
                    atFieldStart = false
                }
                ch == '"' -> return null
                else -> {
                    value.append(ch)
                    atFieldStart = false
                }
            }
            i++
        }
        if (quoted) return null
        fields += value.toString()
        return fields.takeIf { it.size == 5 }
    }
}
