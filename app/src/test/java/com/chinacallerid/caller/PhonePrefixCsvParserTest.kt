package com.chinacallerid.caller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhonePrefixCsvParserTest {
    @Test fun parsesOrdinaryFiveColumnRecord() {
        val fields = PhonePrefixCsvParser.parse("1380013,北京,北京,中国联通,")
        assertEquals(listOf("1380013", "北京", "北京", "中国联通", ""), fields)
        assertTrue(PhonePrefixCsvParser.isValidRecord(fields!!))
    }

    @Test fun preservesQuotedCommaAndEscapedQuote() {
        val fields = PhonePrefixCsvParser.parse("1380013,\"某省,自治区\",某市,运营商,\"虚拟\"\"品牌\"")
        assertEquals(listOf("1380013", "某省,自治区", "某市", "运营商", "虚拟\"品牌"), fields)
        assertTrue(PhonePrefixCsvParser.isValidRecord(fields!!))
    }

    @Test fun rejectsWrongColumnCountAndMalformedQuotes() {
        assertNull(PhonePrefixCsvParser.parse("1380013,北京,北京,中国联通"))
        assertNull(PhonePrefixCsvParser.parse("1380013,北京,北京,中国联通,,extra"))
        assertNull(PhonePrefixCsvParser.parse("1380013,\"北京,北京,中国联通,"))
        assertNull(PhonePrefixCsvParser.parse("1380013,\"北京\"x,北京,中国联通,"))
    }

    @Test fun rejectsQuotesInsideUnquotedFieldsAndNonCommaAfterClosingQuote() {
        assertNull(PhonePrefixCsvParser.parse("1380013,北\"京,北京,中国联通,"))
        assertNull(PhonePrefixCsvParser.parse("1380013,\"北京\" ,北京,中国联通,"))
        assertNull(PhonePrefixCsvParser.parse("1380013,北京,北京,中国联通,\"品牌\"尾"))
    }

    @Test fun validatesPrefixAndRequiredFieldsButAllowsEmptyVirtualOperator() {
        assertTrue(PhonePrefixCsvParser.isValidRecord(listOf("1380013", "北京", "北京", "中国联通", "")))
        assertFalse(PhonePrefixCsvParser.isValidRecord(listOf("13800A3", "北京", "北京", "中国联通", "")))
        assertFalse(PhonePrefixCsvParser.isValidRecord(listOf("2380013", "北京", "北京", "中国联通", "")))
        assertFalse(PhonePrefixCsvParser.isValidRecord(listOf("0380013", "北京", "北京", "中国联通", "")))
        assertFalse(PhonePrefixCsvParser.isValidRecord(listOf("1380013", "", "北京", "中国联通", "")))
        assertFalse(PhonePrefixCsvParser.isValidRecord(listOf("1380013", "北京", "北京", "", "")))
        assertFalse(PhonePrefixCsvParser.isValidRecord(listOf("1380013", "北京", "北京", "中国联通")))
    }
}
