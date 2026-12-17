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
        number,
        type,
        confidence,
        VirtualNumberSource(
            sourceName,
            "https://example.invalid/verified-number-type",
            authorized,
            verifiedOn
        ),
        expiresOn
    )

    @Test fun verifiedVirtualNumberIsClassifiedFromExactRecord() {
        assertEquals(
            VirtualNumberResolution.VerifiedVirtual("已授权测试数据源"),
            VirtualNumberResolver.resolve("4001234567", listOf(record()), today)
        )
    }

    @Test fun verifiedOrdinarySubscriberIsNotClassifiedAsVirtual() {
        assertEquals(
            VirtualNumberResolution.VerifiedSubscriber("已授权测试数据源"),
            VirtualNumberResolver.resolve(
                "4001234567",
                listOf(record(type = VirtualNumberType.ORDINARY_SUBSCRIBER)),
                today
            )
        )
    }

    @Test fun unknownAndMvnoNumbersRemainUnknownWithoutEvidence() {
        listOf("4001234567", "17012345678", "17112345678").forEach { number ->
            assertEquals(
                VirtualNumberResolution.Unknown,
                VirtualNumberDirectory.resolve(number, today)
            )
        }
    }

    @Test fun matchingIsExactAndNeverUsesPrefixRecords() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve("4001234568", listOf(record()), today)
        )
    }

    @Test fun lowConfidenceOrUnauthorizedEvidenceRemainsUnknown() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve("4001234567", listOf(record(confidence = 94)), today)
        )
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve("4001234567", listOf(record(authorized = false)), today)
        )
    }

    @Test fun expiredOrNotYetVerifiedEvidenceRemainsUnknown() {
        assertEquals(
            VirtualNumberResolution.Unknown,
            VirtualNumberResolver.resolve(
                "4001234567",
                listOf(record(expiresOn = today.minusDays(1))),
                today
            )
        )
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
