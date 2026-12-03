package com.choom.app.core.database

import androidx.room.TypeConverter
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.core.model.TrackAvailability

class ChoomTypeConverters {
    @TypeConverter
    fun fromSourceType(value: SourceType): String = value.name

    @TypeConverter
    fun toSourceType(value: String): SourceType = SourceType.valueOf(value)

    @TypeConverter
    fun fromSourceAvailability(value: SourceAvailability): String = value.name

    @TypeConverter
    fun toSourceAvailability(value: String): SourceAvailability = SourceAvailability.valueOf(value)

    @TypeConverter
    fun fromTrackAvailability(value: TrackAvailability): String = value.name

    @TypeConverter
    fun toTrackAvailability(value: String): TrackAvailability = TrackAvailability.valueOf(value)
}
