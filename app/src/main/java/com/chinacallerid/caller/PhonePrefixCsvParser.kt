package com.chinacallerid.caller

/** Strict single-record parser and validator for the generated five-column asset. */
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
                    value.append('"')
                    i++
                }
                quoted && ch == '"' -> {
                    quoted = false
                    closedQuote = true
                }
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
        return fields.takeIf { it.size == COLUMN_COUNT }
    }

    fun isValidRecord(fields: List<String>): Boolean =
        fields.size == COLUMN_COUNT &&
            fields[0].length == PREFIX_LENGTH &&
            fields[0][0] == '1' &&
            fields[0].all { it in '0'..'9' } &&
            fields[1].isNotBlank() &&
            fields[2].isNotBlank() &&
            fields[3].isNotBlank()
            // virtual operator (column 5) is legitimately empty for ordinary operators.

    private const val COLUMN_COUNT = 5
    private const val PREFIX_LENGTH = 7
}
