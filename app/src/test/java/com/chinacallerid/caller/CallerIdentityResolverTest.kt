package com.chinacallerid.caller

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallerIdentityResolverTest {
    private val today = LocalDate.of(2026, 12, 14)
    private fun record(
        category: CallerIdentityCategory,
        trust: CallerIdentityTrust = CallerIdentityTrust.VERIFIED_SOURCE,
        confidence: Int = 90,
        expiresOn: LocalDate? = null,
        name: String = "测试标签"
    ) = CallerIdentityRecord(
        number = "4001234567",
        displayName = name,
        category = category,
        trust = trust,
        confidence = confidence,
        source = CallerIdentitySource("测试来源", "https://example.invalid/source", today.minusDays(1)),
        expiresOn = expiresOn
    )

    @Test fun verifiedRiskWarningTakesPrecedence() {
        val result = CallerIdentityResolver.resolve(
            "4001234567",
            listOf(
                record(CallerIdentityCategory.ENTERPRISE, name = "某企业"),
                record(CallerIdentityCategory.RISK_WARNING, confidence = 98, name = "已核实风险")
            ),
            on = today
        )
        assertEquals(CallerIdentityLabel.Risk("已核实风险", "测试来源"), result)
    }

    @Test fun communityRiskReportIsNeverPresentedAsVerifiedWarning() {
        val result = CallerIdentityResolver.resolve(
            "4001234567",
            listOf(record(
                CallerIdentityCategory.RISK_WARNING,
                trust = CallerIdentityTrust.COMMUNITY_REPORTED,
                confidence = 100
            )),
            on = today
        )
        assertNull(result)
    }

    @Test fun lowConfidenceRiskRecordIsNotShown() {
        val result = CallerIdentityResolver.resolve(
            "4001234567",
            listOf(record(CallerIdentityCategory.RISK_WARNING, confidence = 94)),
            on = today
        )
        assertNull(result)
    }

    @Test fun expiredRecordIsIgnored() {
        val result = CallerIdentityResolver.resolve(
            "4001234567",
            listOf(record(CallerIdentityCategory.COURIER, expiresOn = today.minusDays(1))),
            on = today
        )
        assertNull(result)
    }

    @Test fun preferenceCanHideOneIdentityCategory() {
        val result = CallerIdentityResolver.resolve(
            "4001234567",
            listOf(record(CallerIdentityCategory.COURIER)),
            CallerIdentityPreferences(showCourier = false),
            today
        )
        assertNull(result)
    }

    @Test fun matchingIsExactAndDoesNotInferFromPrefix() {
        val result = CallerIdentityResolver.resolve(
            "4001234568",
            listOf(record(CallerIdentityCategory.ENTERPRISE)),
            on = today
        )
        assertNull(result)
    }

    @Test fun officialSeedDirectoryContainsKnownCourierAndCarrierHotlines() {
        assertEquals("顺丰速运", CallerIdentityDirectory.resolve(
            "95338", CallerIdentityPreferences()
        )?.let { (it as CallerIdentityLabel.Organization).text })
        assertEquals("中国移动客服", CallerIdentityDirectory.resolve(
            "10086", CallerIdentityPreferences()
        )?.let { (it as CallerIdentityLabel.Organization).text })
        assertNull(CallerIdentityDirectory.resolve("13800138000", CallerIdentityPreferences()))
    }


    @Test fun curatedHotlineRecordsExpireAfterOneYearWithoutReverification() {
        assertEquals(
            true,
            CallerIdentityDirectory.records.all { it.expiresOn == today.plusDays(365) }
        )
        assertNull(
            CallerIdentityDirectory.resolve(
                "95338",
                CallerIdentityPreferences(),
                today.plusDays(366)
            )
        )
    }

    @Test fun verifiedOrganizationNeedsMinimumConfidence() {
        val result = CallerIdentityResolver.resolve(
            "4001234567",
            listOf(record(CallerIdentityCategory.ENTERPRISE, confidence = 79)),
            on = today
        )
        assertNull(result)
    }
}
