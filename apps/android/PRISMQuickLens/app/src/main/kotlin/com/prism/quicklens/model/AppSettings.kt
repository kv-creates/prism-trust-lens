package com.prism.quicklens.model

data class AppSettings(
    val offlineModeEnabled: Boolean = true,
    val onlineVerificationEnabled: Boolean = false,
    val floatingLensEnabled: Boolean = false,
    val language: String = "en",
    val capturePermissionExplained: Boolean = false,
)

