package com.choom.app.core.model

enum class SourceType {
    MEDIA_STORE,
    SAF_TREE
}

enum class SourceAvailability {
    AVAILABLE,
    PERMISSION_REQUIRED,
    REVOKED,
    DETACHED
}

enum class TrackAvailability {
    AVAILABLE,
    MISSING
}
