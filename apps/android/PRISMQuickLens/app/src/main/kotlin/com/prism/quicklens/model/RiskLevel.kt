package com.prism.quicklens.model

enum class RiskLevel(val label: String, val color: Int, val description: String) {
    LOW_RISK("LOW_RISK", 0xFF10B981.toInt(), "Low risk indicators detected"),
    MEDIUM_RISK("MEDIUM_RISK", 0xFFF59E0B.toInt(), "Medium risk indicators detected"),
    HIGH_RISK("HIGH_RISK", 0xFFEF4444.toInt(), "High risk indicators detected"),
    UNVERIFIED("UNVERIFIED", 0xFF64748B.toInt(), "Could not be verified"),
}

enum class OverallState(
    val label: String,
    val color: Int,
) {
    HIGH_RISK("HIGH RISK", 0xFFEF4444.toInt()),
    MISLEADING_CONTRADICTED("MISLEADING / CONTRADICTED", 0xFFF59E0B.toInt()),
    EVIDENCE_SUPPORTS("EVIDENCE SUPPORTS", 0xFF10B981.toInt()),
    UNVERIFIED("UNVERIFIED", 0xFF64748B.toInt()),
}

enum class ContentType {
    TEXT, IMAGE, VIDEO, AUDIO, SCREENSHOT, URL, QR_CODE
}

enum class MediaAuthenticityStatus {
    NOT_ASSESSED, AUTHENTIC, MANIPULATED, SUSPICIOUS
}

enum class ClaimVerificationStatus {
    NOT_CHECKED, MATCHES_FOUND, NO_MATCH, UNAVAILABLE, SUPPORTED, CONTRADICTED, MISLEADING, UNVERIFIABLE
}

enum class ProvenanceStatus {
    NOT_CHECKED, CREDENTIALS_PRESENT, CREDENTIALS_ABSENT, NOT_APPLICABLE
}
