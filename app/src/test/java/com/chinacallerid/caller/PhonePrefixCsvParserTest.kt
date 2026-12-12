package com.chinacallerid.caller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhonePrefixCsvParserTest {
    @Test fun parsesOrdinaryFiveColumnRecord() {
        assertEquals(listOf("1380013", "北京", "北京", "中国联通", ""), PhonePrefixCsvParser.parse("1380013,北京,北京,中国联通,"))
    }

    @Test fun preservesQuotedCommaAndEscapedQuote() {
        assertEquals(listOf("1380013", "某省,自治区", "某市", "运营商", "虚拟\\\"品牌"),
            PhonePrefixCsvParser.parse("1380013,\"某省,自治区\",某市,运营商,\"虚拟\"\"品牌\""))
    }

    @Test fun rejectsWrongColumnCount() {
        assertNull(PhonePrefixCsvParser.parse("1380013,北京,北京,中国联通"))
        assertNull(PhonePrefixCsvParser.parse("1380013,北京,北京,中国联通,,extra"))
    }

    @Test fun rejectsMalformedQuotesAndTrailingCharacters() {
        assertNull(PhonePrefixCsvParser.parse("1380013,\"北京,北京,中国联通,"))
        assertNull(PhonePrefixCsvParser.parse("1380013,\"北京\"x,北京,中国联通,"))
    }
}
