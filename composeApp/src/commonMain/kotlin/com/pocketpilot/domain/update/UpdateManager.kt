package com.pocketpilot.domain.update

import kotlinx.serialization.Serializable

enum class UpdateSeverity {
    OPTIONAL,
    RECOMMENDED,
    REQUIRED,
    ;

    companion object {
        fun fromString(raw: String): UpdateSeverity =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: OPTIONAL
    }
}

@Serializable
data class UpdateMetadata(
    val latestVersion: String,
    val minimumSupportedVersion: String,
    val versionCode: Int,
    val releaseNotes: String,
    val releaseDate: String,
    val severity: String = "OPTIONAL",
    val storeUrl: String,
)

@Serializable
data class RemoteConfigState(
    val configVersion: Int = 1,
    val maintenanceMessage: String? = null,
    val minimumSupportedVersion: String = "0.1.0",
    val enableCloudSyncUi: Boolean = true,
    val enableCloudAiUi: Boolean = true,
)

sealed interface UpdateCheckResult {
    data class UpToDate(val installedVersion: String, val channelLabel: String) : UpdateCheckResult
    data class UpdateAvailable(
        val installedVersion: String,
        val metadata: UpdateMetadata,
        val severity: UpdateSeverity,
        val channelLabel: String,
    ) : UpdateCheckResult
    data class NotAvailable(val installedVersion: String, val reason: String, val channelLabel: String) : UpdateCheckResult
    data class Error(val installedVersion: String, val message: String) : UpdateCheckResult
}

expect object PlatformUpdateProvider {
    fun installedVersion(): String
    fun channelLabel(): String
    fun isStoreManagedUpdateSupported(): Boolean
    fun supportSummary(): String
}

object UpdateManager {

    const val APP_VERSION: String = "0.1.0"

    fun parseVersionParts(raw: String): List<Int>? {
        val clean = raw.trim().removePrefix("v").substringBefore("-")
        if (clean.isEmpty()) return null
        val parts = clean.split(".")
        if (parts.isEmpty() || parts.size > 4) return null
        val nums = parts.map { it.toIntOrNull() ?: return null }
        if (nums.any { it < 0 }) return null
        return nums
    }

    fun compareVersions(a: String, b: String): Int? {
        val pa = parseVersionParts(a) ?: return null
        val pb = parseVersionParts(b) ?: return null
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    fun isValidMetadata(meta: UpdateMetadata): Boolean {
        if (parseVersionParts(meta.latestVersion) == null) return false
        if (parseVersionParts(meta.minimumSupportedVersion) == null) return false
        if (meta.versionCode <= 0) return false
        val url = meta.storeUrl.trim()
        // Require https:// (or localhost http:// for local testing only); reject javascript:/file:/data:
        val safeScheme = url.startsWith("https://") || url.startsWith("http://localhost")
        return safeScheme
    }

    fun evaluateUpdate(
        installedVersion: String = PlatformUpdateProvider.installedVersion(),
        metadata: UpdateMetadata?,
        channelLabel: String = PlatformUpdateProvider.channelLabel(),
    ): UpdateCheckResult {
        if (metadata == null) {
            return UpdateCheckResult.NotAvailable(
                installedVersion = installedVersion,
                reason = PlatformUpdateProvider.supportSummary(),
                channelLabel = channelLabel,
            )
        }
        if (!isValidMetadata(metadata)) {
            return UpdateCheckResult.Error(installedVersion, "Rejected malformed or insecure update metadata.")
        }
        val cmpLatest = compareVersions(installedVersion, metadata.latestVersion)
            ?: return UpdateCheckResult.Error(installedVersion, "Invalid installed version format.")
        val cmpMin = compareVersions(installedVersion, metadata.minimumSupportedVersion) ?: 0

        if (cmpLatest >= 0) {
            return UpdateCheckResult.UpToDate(installedVersion, channelLabel)
        }
        val severity = if (cmpMin < 0) {
            UpdateSeverity.REQUIRED
        } else {
            UpdateSeverity.fromString(metadata.severity)
        }
        return UpdateCheckResult.UpdateAvailable(
            installedVersion = installedVersion,
            metadata = metadata,
            severity = severity,
            channelLabel = channelLabel,
        )
    }
}
