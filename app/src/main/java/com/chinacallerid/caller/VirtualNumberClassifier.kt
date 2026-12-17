package com.chinacallerid.caller

import java.time.LocalDate

/**
 * Classification of the number itself. This is deliberately independent from
 * CallerRegion.virtualOperator, which describes a carrier brand/MVNO rather
 * than whether a subscriber number is VoIP, cloud, relay, or virtual.
 */
enum class VirtualNumberType {
    VIRTUAL_SERVICE,
    ORDINARY_SUBSCRIBER
}

data class VirtualNumberSource(
    val name: String,
    val reference: String,
    val authorized: Boolean,
    val lastVerified: LocalDate
) {
    init {
        require(name.isNotBlank()) { "Source name is required" }
        require(reference.isNotBlank()) { "A traceable source reference is required" }
    }
}

data class VirtualNumberRecord(
    /** Canonical digits-only number; this is an exact-number record, never a prefix. */
    val number: String,
    val type: VirtualNumberType,
    val confidence: Int,
    val source: VirtualNumberSource,
    val expiresOn: LocalDate
) {
    init {
        require(number.matches(Regex("[0-9]{5,15}"))) { "Number must be canonical digits only" }
        require(confidence in 0..100) { "Confidence must be between 0 and 100" }
        require(!expiresOn.isBefore(source.lastVerified)) {
            "Expiry cannot precede source verification"
        }
    }

    fun isCurrent(on: LocalDate): Boolean =
        source.authorized &&
            confidence >= VirtualNumberResolver.MIN_CONFIDENCE &&
            !on.isBefore(source.lastVerified) &&
            !on.isAfter(expiresOn)
}

/** Unknown is intentionally the default: absence of evidence is not proof of either type. */
sealed class VirtualNumberResolution {
    object Unknown : VirtualNumberResolution()
    data class VerifiedVirtual(val sourceName: String) : VirtualNumberResolution()
    data class VerifiedSubscriber(val sourceName: String) : VirtualNumberResolution()
}

object VirtualNumberResolver {
    const val MIN_CONFIDENCE = 95

    /**
     * Resolves only exact canonical-number records. Any current low-confidence,
     * unauthorized, or conflicting evidence suppresses a definitive result.
     * Expired records are not used. No carrier, prefix, or number-format rules
     * are consulted.
     */
    fun resolve(
        canonicalNumber: String?,
        records: Iterable<VirtualNumberRecord>,
        on: LocalDate = LocalDate.now()
    ): VirtualNumberResolution {
        if (canonicalNumber == null ||
            !canonicalNumber.matches(Regex("[0-9]{5,15}"))
        ) return VirtualNumberResolution.Unknown

        val matching = records.filter { it.number == canonicalNumber }
        if (matching.isEmpty()) return VirtualNumberResolution.Unknown

        val current = matching.filter {
            !on.isBefore(it.source.lastVerified) && !on.isAfter(it.expiresOn)
        }
        if (current.isEmpty()) return VirtualNumberResolution.Unknown

        // A current record that is not both authorized and high-confidence is
        // uncertainty, not permission to choose a more convenient competing record.
        if (current.any {
                !it.source.authorized || it.confidence < MIN_CONFIDENCE
            }
        ) return VirtualNumberResolution.Unknown

        val types = current.map { it.type }.distinct()
        if (types.size != 1) return VirtualNumberResolution.Unknown

        val best = current.maxByOrNull { it.confidence } ?: return VirtualNumberResolution.Unknown
        return when (best.type) {
            VirtualNumberType.VIRTUAL_SERVICE ->
                VirtualNumberResolution.VerifiedVirtual(best.source.name)
            VirtualNumberType.ORDINARY_SUBSCRIBER ->
                VirtualNumberResolution.VerifiedSubscriber(best.source.name)
        }
    }
}

/**
 * No virtual-number feed has been approved yet. Keep this empty until a
 * licensed/official source, refresh policy, privacy review, and device tests
 * are completed. Never seed guesses from 170/171 or other carrier allocations.
 */
object VirtualNumberDirectory {
    val records: List<VirtualNumberRecord> = emptyList()

    fun resolve(canonicalNumber: String?, on: LocalDate = LocalDate.now()) =
        VirtualNumberResolver.resolve(canonicalNumber, records, on)
}
