package com.chinacallerid.caller

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VirtualNumberResolverTest {
    private val today = LocalDate.of(2026, 12, 17)

    private fun record(
        number: String = "4001234567",
        type: VirtualNumberType = VirtualNumberType.VIRTUAL_SERVICE,
        confidence: Int = 99,
        authorized: Boolean = true,
        verifiedOn: LocalDate = today.minusDays(2),
        expiresOn: LocalDate = today.plusDays(30),
        sourceName: String = "已授权测试数据源"
    ) = VirtualNumberRecord(
        number = number,
        type = type,
        confidence = confidence,
        source = VirtualNumberSource(
            sourceName,
            "https://example.invalid/verified-number-type",
            authorized,
            verifiedOn
        ),
        expiresOn = expiresOn
    )

    @Test fun verifiedVirtualNumberIsClassifiedOnlyFromExactRecord() {
        assertEquals(
            VirtualNumberResolution.VerifiedVirtual("已授权测试数据源"),
            VirtualNumberResolver.resolve("4001234567", listOf(record()), today)
        )
    }

    @Test fun verifiedOrdinarySubscriberHasNoVirtualClassification() {
        assertEquals(
            VirtualNumberResolution.VerifiedSubscriber("已授权测试数据源"),
            VirtualNumberResolver.resolve(
                "4001234567",
                listOf(record(type = VirtualNumberType.ORDINARY_SUBSCRIBER)),
                today
            )
        )
    }

    @Test fun unknownNumberRemainsUnknown() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve("4001234567", emptyList(), today)
        )
    }

    @Test fun mvnoAllocationAloneDoesNotClassify170Or171AsVirtual() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberDirectory.resolve("17012345678", today)
        )
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberDirectory.resolve("17112345678", today)
        )
    }

    @Test fun matchingIsExactAndNeverUsesPrefixRecords() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve("4001234568", listOf(record()), today)
        )
    }

    @Test fun lowConfidenceRecordRemainsUnknown() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve(
                "4001234567",
                listOf(record(confidence = 94)),
                today
            )
        )
    }

    @Test fun unauthorizedSourceRemainsUnknown() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve(
                "4001234567",
                listOf(record(authorized = false)),
                today
            )
        )
    }

    @Test fun expiredRecordRemainsUnknown() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve(
                "4001234567",
                listOf(record(expiresOn = today.minusDays(1))),
                today
            )
        )
    }

    @Test fun notYetVerifiedRecordRemainsUnknown() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve(
                "4001234567",
                listOf(record(verifiedOn = today.plusDays(1))),
                today
            )
        )
    }

    @Test fun conflictingCurrentSourcesRemainUnknown() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve(
                "4001234567",
                listOf(
                    record(),
                    record(
                        type = VirtualNumberType.ORDINARY_SUBSCRIBER,
                        sourceName = "另一个已授权来源"
                    )
                ),
                today
            )
        )
    }

    @Test fun malformedNumbersRemainUnknown() {
        listOf("", "400-123-4567", "+864001234567", "abc", "1234").forEach { malformed ->
            assertEquals(
                VirtualNumberResolution.Unknown,
                VirtualNumberResolver.resolve(malformed, listOf(record()), today)
            )
        }
        assertTrue(VirtualNumberDirectory.records.isEmpty())
    }
}
