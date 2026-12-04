package com.choom.app.core.design.theme

/**
 * Stable persistence identifiers for CHOOM's two complete visual identities.
 */
enum class ThemeId(val storageId: String, val displayName: String) {
    NEO_BRUTALISM(storageId = "neo_brutalism", displayName = "Neo-Brutalism"),
    CYBERPUNK(storageId = "cyberpunk", displayName = "Cyberpunk");

    companion object {
        fun fromStorageId(id: String?): ThemeId =
            entries.firstOrNull { it.storageId == id } ?: NEO_BRUTALISM
    }
}
