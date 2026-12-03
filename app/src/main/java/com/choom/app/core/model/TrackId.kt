package com.choom.app.core.model

import java.util.UUID

/**
 * Immutable application-level identifier for a logical track.
 * URIs are storage references in track_locations, never permanent track identity.
 */
@JvmInline
value class TrackId(val value: String) {
    init {
        require(value.isNotBlank()) { "TrackId cannot be blank" }
    }

    companion object {
        fun generate(): TrackId = TrackId(UUID.randomUUID().toString())
    }
}
