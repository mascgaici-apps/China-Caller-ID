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


/**
 * Small, explicitly curated offline seed directory.
 * Exact service hotlines only; no mobile-prefix identity inference.
 */
object CallerIdentityDirectory {
    private val verifiedOn = LocalDate.of(2026, 12, 14)
    val records: List<CallerIdentityRecord> = listOf(
        service("10086", "中国移动客服", CallerIdentityCategory.TELECOM_OPERATOR, "工信系统办事指南", "https://tjca.miit.gov.cn/bsfw/bszn/art/2026/art_4cdc69ee883e409990033d44b49e0fab.html"),
        service("10010", "中国联通客服", CallerIdentityCategory.TELECOM_OPERATOR, "工信系统办事指南", "https://tjca.miit.gov.cn/bsfw/bszn/art/2026/art_4cdc69ee883e409990033d44b49e0fab.html"),
        service("10000", "中国电信客服", CallerIdentityCategory.TELECOM_OPERATOR, "工信系统办事指南", "https://tjca.miit.gov.cn/bsfw/bszn/art/2026/art_4cdc69ee883e409990033d44b49e0fab.html"),
        service("10099", "中国广电客服", CallerIdentityCategory.TELECOM_OPERATOR, "工信系统办事指南", "https://ynca.miit.gov.cn/bsfw/bszn/art/2026/art_692b2bbf49ea4a93bb7e7a9c313ab351.html"),
        service("95338", "顺丰速运", CallerIdentityCategory.COURIER, "上海市政府快递服务指南", "https://english.shanghai.gov.cn/en-Individuals-DailyLife-HomeServices/20260813/cbbbbc32668144818eb7b4a6cf39716c.html"),
        service("950616", "京东物流", CallerIdentityCategory.COURIER, "上海市政府快递服务指南", "https://english.shanghai.gov.cn/en-Individuals-DailyLife-HomeServices/20260813/cbbbbc32668144818eb7b4a6cf39716c.html"),
        service("11183", "中国邮政 EMS", CallerIdentityCategory.COURIER, "上海市政府快递服务指南", "https://english.shanghai.gov.cn/en-Individuals-DailyLife-HomeServices/20260813/cbbbbc32668144818eb7b4a6cf39716c.html"),
        service("11185", "中国邮政", CallerIdentityCategory.COURIER, "上海市政府快递服务指南", "https://english.shanghai.gov.cn/en-Individuals-DailyLife-HomeServices/20260813/cbbbbc32668144818eb7b4a6cf39716c.html"),
        service("95311", "中通快递", CallerIdentityCategory.COURIER, "上海市政府快递服务指南", "https://english.shanghai.gov.cn/en-Individuals-DailyLife-HomeServices/20260813/cbbbbc32668144818eb7b4a6cf39716c.html"),
        service("95554", "圆通速递", CallerIdentityCategory.COURIER, "上海市政府快递服务指南", "https://english.shanghai.gov.cn/en-Individuals-DailyLife-HomeServices/20260813/cbbbbc32668144818eb7b4a6cf39716c.html"),
        service("95543", "申通快递", CallerIdentityCategory.COURIER, "上海市政府快递服务指南", "https://english.shanghai.gov.cn/en-Individuals-DailyLife-HomeServices/20260813/cbbbbc32668144818eb7b4a6cf39716c.html"),
        service("95546", "韵达快递", CallerIdentityCategory.COURIER, "上海市政府快递服务指南", "https://english.shanghai.gov.cn/en-Individuals-DailyLife-HomeServices/20260813/cbbbbc32668144818eb7b4a6cf39716c.html"),
        service("95353", "德邦快递", CallerIdentityCategory.COURIER, "上海市政府快递服务指南", "https://english.shanghai.gov.cn/en-Individuals-DailyLife-HomeServices/20260813/cbbbbc32668144818eb7b4a6cf39716c.html"),
        service("956025", "极兔速递", CallerIdentityCategory.COURIER, "四川省邮政管理局寄递企业热线", "https://sc.spb.gov.cn/scsyzglj/c100057/c100058/202607/184f732084e34f87b1d5d3e4d8be4246.shtml"),
        service("956160", "菜鸟速递", CallerIdentityCategory.COURIER, "四川省邮政管理局寄递企业热线", "https://sc.spb.gov.cn/scsyzglj/c100057/c100058/202607/184f732084e34f87b1d5d3e4d8be4246.shtml")
    )

    private fun service(number: String, name: String, category: CallerIdentityCategory, sourceName: String, reference: String) =
        CallerIdentityRecord(
            number = number,
            displayName = name,
            category = category,
            trust = CallerIdentityTrust.VERIFIED_SOURCE,
            confidence = 100,
            source = CallerIdentitySource(sourceName, reference, verifiedOn),
            expiresOn = verifiedOn.plusDays(365)
        )

    fun resolve(
        number: String,
        preferences: CallerIdentityPreferences,
        on: LocalDate = LocalDate.now()
    ): CallerIdentityLabel? =
        CallerIdentityResolver.resolve(number, records, preferences, on)

    fun isKnownServiceNumber(number: String): Boolean = records.any { it.number == number }
}
