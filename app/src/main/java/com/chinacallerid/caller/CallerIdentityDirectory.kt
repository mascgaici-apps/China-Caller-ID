package com.chinacallerid.caller

import java.time.LocalDate

/**
 * Provenance-aware identity records. The directory is deliberately separate from
 * the prefix-based region database: an identity must never be inferred from a prefix.
 */
enum class CallerIdentityCategory {
    ENTERPRISE,
    COURIER,
    TELECOM_OPERATOR,
    RISK_WARNING
}

enum class CallerIdentityTrust {
    VERIFIED_SOURCE,
    COMMUNITY_REPORTED,
    USER_TAGGED
}

data class CallerIdentitySource(
    val name: String,
    val reference: String,
    val lastVerified: LocalDate
) {
    init {
        require(name.isNotBlank()) { "Source name is required" }
        require(reference.isNotBlank()) { "A traceable source reference is required" }
    }
}

data class CallerIdentityRecord(
    /** Exact normalized number or explicitly maintained service-number alias. */
    val number: String,
    val displayName: String,
    val category: CallerIdentityCategory,
    val trust: CallerIdentityTrust,
    val confidence: Int,
    val source: CallerIdentitySource,
    val expiresOn: LocalDate? = null
) {
    init {
        require(number.isNotBlank()) { "Number key is required" }
        require(displayName.isNotBlank()) { "Display name is required" }
        require(confidence in 0..100) { "Confidence must be between 0 and 100" }
    }

    fun isCurrent(on: LocalDate): Boolean =
        (expiresOn == null || !on.isAfter(expiresOn)) &&
            !on.isBefore(source.lastVerified)
}

data class CallerIdentityPreferences(
    val showEnterprise: Boolean = true,
    val showCourier: Boolean = true,
    val showTelecomOperator: Boolean = true,
    val showRiskWarnings: Boolean = true
)

sealed class CallerIdentityLabel {
    data class Risk(val text: String, val sourceName: String) : CallerIdentityLabel()
    data class Organization(
        val text: String,
        val category: CallerIdentityCategory,
        val sourceName: String
    ) : CallerIdentityLabel()
}

/**
 * Resolves only exact-number records with traceable, current provenance.
 * Risk labels are intentionally stricter than ordinary organization labels.
 */
object CallerIdentityResolver {
    private const val MIN_ORGANIZATION_CONFIDENCE = 80
    private const val MIN_VERIFIED_RISK_CONFIDENCE = 95

    fun resolve(
        number: String,
        records: Iterable<CallerIdentityRecord>,
        preferences: CallerIdentityPreferences = CallerIdentityPreferences(),
        on: LocalDate = LocalDate.now()
    ): CallerIdentityLabel? {
        val candidates = records.asSequence()
            .filter { it.number == number && it.isCurrent(on) }
            .toList()

        val risk = candidates
            .filter {
                it.category == CallerIdentityCategory.RISK_WARNING &&
                    it.trust == CallerIdentityTrust.VERIFIED_SOURCE &&
                    it.confidence >= MIN_VERIFIED_RISK_CONFIDENCE
            }
            .maxByOrNull { it.confidence }
        if (preferences.showRiskWarnings && risk != null) {
            return CallerIdentityLabel.Risk(risk.displayName, risk.source.name)
        }

        val organization = candidates
            .filter { it.trust == CallerIdentityTrust.VERIFIED_SOURCE &&
                it.confidence >= MIN_ORGANIZATION_CONFIDENCE &&
                when (it.category) {
                    CallerIdentityCategory.ENTERPRISE -> preferences.showEnterprise
                    CallerIdentityCategory.COURIER -> preferences.showCourier
                    CallerIdentityCategory.TELECOM_OPERATOR -> preferences.showTelecomOperator
                    CallerIdentityCategory.RISK_WARNING -> false
                }
            }
            .maxWithOrNull(
                compareBy<CallerIdentityRecord> { it.confidence }
                    .thenBy { categoryPriority(it.category) }
            ) ?: return null

        return CallerIdentityLabel.Organization(
            organization.displayName,
            organization.category,
            organization.source.name
        )
    }

    private fun categoryPriority(category: CallerIdentityCategory): Int = when (category) {
        CallerIdentityCategory.ENTERPRISE -> 3
        CallerIdentityCategory.COURIER -> 2
        CallerIdentityCategory.TELECOM_OPERATOR -> 1
        CallerIdentityCategory.RISK_WARNING -> 0
    }
}
