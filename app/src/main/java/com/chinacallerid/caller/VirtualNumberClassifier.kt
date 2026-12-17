package com.chinacallerid.caller

import java.time.LocalDate

/** Number type is separate from CallerRegion.virtualOperator (carrier/MVNO identity). */
enum class VirtualNumberType { VIRTUAL_SERVICE, ORDINARY_SUBSCRIBER }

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
    /** Canonical digits-only exact number; never a prefix allocation. */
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
}

sealed class VirtualNumberResolution {
    object Unknown : VirtualNumberResolution()
    data class VerifiedVirtual(val sourceName: String) : VirtualNumberResolution()
    data class VerifiedSubscriber(val sourceName: String) : VirtualNumberResolution()
}

object VirtualNumberResolver {
    const val MIN_CONFIDENCE = 95

    /**
     * Unknown is the safe default. Exact matching only; no carrier, prefix, or
     * number-format inference. Current weak/unauthorized or conflicting evidence
     * suppresses a definitive result.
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
        if (current.any { !it.source.authorized || it.confidence < MIN_CONFIDENCE }) {
            return VirtualNumberResolution.Unknown
        }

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

/** No data source has been approved; remain empty until licensed/official data is reviewed. */
object VirtualNumberDirectory {
    val records: List<VirtualNumberRecord> = emptyList()

    fun resolve(canonicalNumber: String?, on: LocalDate = LocalDate.now()) =
        VirtualNumberResolver.resolve(canonicalNumber, records, on)
}
