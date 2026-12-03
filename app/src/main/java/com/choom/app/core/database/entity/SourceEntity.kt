package com.choom.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "type")
    val type: SourceType,
    @ColumnInfo(name = "label")
    val label: String,
    @ColumnInfo(name = "tree_uri")
    val treeUri: String?,
    @ColumnInfo(name = "volume_id")
    val volumeId: String?,
    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean,
    @ColumnInfo(name = "availability")
    val availability: SourceAvailability,
    @ColumnInfo(name = "last_scan_ms")
    val lastScanMs: Long?
)
