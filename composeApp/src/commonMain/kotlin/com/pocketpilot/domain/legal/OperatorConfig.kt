package com.pocketpilot.domain.legal

data class OperatorConfig(
    val legalOperatorName: String = UNRESOLVED_LEGAL_NAME,
    val entityType: String = UNRESOLVED_ENTITY_TYPE,
    val principalAddress: String = UNRESOLVED_ADDRESS,
    val supportEmail: String = UNRESOLVED_SUPPORT_EMAIL,
    val privacyEmail: String = UNRESOLVED_PRIVACY_EMAIL,
    val grievanceOfficer: String = UNRESOLVED_GRIEVANCE_OFFICER,
    val grievanceEmail: String = UNRESOLVED_GRIEVANCE_EMAIL,
    val securityContact: String = UNRESOLVED_SECURITY_EMAIL,
    val websiteUrl: String = UNRESOLVED_WEBSITE_URL,
    val privacyUrl: String = UNRESOLVED_PRIVACY_URL,
    val termsUrl: String = UNRESOLVED_TERMS_URL,
    val accountDeletionUrl: String = UNRESOLVED_DELETION_URL,
    val jurisdiction: String = "India (subject to legal counsel review)",
    val operatingRegions: String = "India & Global (local-first)",
    val minimumUserAge: Int = 18,
    val cloudVendors: String = "Self-hosted Ktor / PostgreSQL (optional)",
    val aiProviders: String = "Local deterministic engine (Cloud LLM unconfigured unless self-hosted)",
    val analyticsServices: String = "None",
    val dataHostingLocations: String = "On-device SQLDelight; user-selected server region if sync enabled",
    val retentionPolicy: String = "Retained locally until deleted; cloud sync records deleted on DELETE /api/v1/account",
) {
    companion object {
        const val UNRESOLVED_LEGAL_NAME = "[OWNER_LEGAL_OPERATOR_NAME_REQUIRED]"
        const val UNRESOLVED_ENTITY_TYPE = "[OWNER_ENTITY_TYPE_REQUIRED]"
        const val UNRESOLVED_ADDRESS = "[OWNER_PRINCIPAL_ADDRESS_REQUIRED]"
        const val UNRESOLVED_SUPPORT_EMAIL = "[OWNER_SUPPORT_EMAIL_REQUIRED]"
        const val UNRESOLVED_PRIVACY_EMAIL = "[OWNER_PRIVACY_EMAIL_REQUIRED]"
        const val UNRESOLVED_GRIEVANCE_OFFICER = "[OWNER_GRIEVANCE_OFFICER_REQUIRED]"
        const val UNRESOLVED_GRIEVANCE_EMAIL = "[OWNER_GRIEVANCE_EMAIL_REQUIRED]"
        const val UNRESOLVED_SECURITY_EMAIL = "[OWNER_SECURITY_EMAIL_REQUIRED]"
        const val UNRESOLVED_WEBSITE_URL = "[OWNER_WEBSITE_URL_REQUIRED]"
        const val UNRESOLVED_PRIVACY_URL = "[OWNER_PRIVACY_URL_REQUIRED]"
        const val UNRESOLVED_TERMS_URL = "[OWNER_TERMS_URL_REQUIRED]"
        const val UNRESOLVED_DELETION_URL = "[OWNER_ACCOUNT_DELETION_URL_REQUIRED]"
    }
}

data class ReleaseReadinessResult(
    val isReadyForPublicRelease: Boolean,
    val missingFields: List<String>,
)

object ReleaseReadinessChecker {
    fun evaluate(config: OperatorConfig = OperatorConfig()): ReleaseReadinessResult {
        val checks = listOf(
            "Legal operator name" to config.legalOperatorName,
            "Entity type" to config.entityType,
            "Principal contact address" to config.principalAddress,
            "Support email" to config.supportEmail,
            "Privacy email" to config.privacyEmail,
            "Grievance officer" to config.grievanceOfficer,
            "Grievance email" to config.grievanceEmail,
            "Security contact" to config.securityContact,
            "Website URL" to config.websiteUrl,
            "Privacy Policy URL" to config.privacyUrl,
            "Terms of Service URL" to config.termsUrl,
            "Account Deletion URL" to config.accountDeletionUrl,
        )
        val missing = checks
            .filter { (_, v) -> v.isBlank() || v.startsWith("[OWNER_") }
            .map { it.first }
        return ReleaseReadinessResult(
            isReadyForPublicRelease = missing.isEmpty(),
            missingFields = missing,
        )
    }
}
