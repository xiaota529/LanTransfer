package com.xiaota.lantransfer.data.database

import androidx.room.TypeConverter
import com.xiaota.lantransfer.data.models.ConnectionType

class Converters {
    
    @TypeConverter
    fun fromConnectionType(connectionType: ConnectionType): String {
        return connectionType.name
    }
    
    @TypeConverter
    fun toConnectionType(connectionType: String): ConnectionType {
        return ConnectionType.valueOf(connectionType)
    }
}
